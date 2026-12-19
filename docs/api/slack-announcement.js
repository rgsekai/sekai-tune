// Deployed under docs/api/slack-announcement.js -> https://sekaitune.vercel.app/api/slack-announcement
const crypto = require('crypto');
const { normalizeEmojis } = require('./_emoji');

const REPO_OWNER = 'rgsekai';
const REPO_NAME = 'sekai-tune';
const FILE_PATH = 'docs/announcement.json';
const DEFAULT_EXPIRE_HOURS = 48;

function readRawBody(req) {
  return new Promise((resolve, reject) => {
    if (typeof req.body === 'string') {
      resolve(req.body);
      return;
    }
    const chunks = [];
    req.on('data', (chunk) => chunks.push(chunk));
    req.on('end', () => resolve(Buffer.concat(chunks).toString('utf8')));
    req.on('error', reject);
  });
}

function verifySlackSignature(rawBody, headers, signingSecret) {
  const timestamp = headers['x-slack-request-timestamp'];
  const signature = headers['x-slack-signature'];
  if (!timestamp || !signature || !signingSecret) return false;

  const nowSec = Math.floor(Date.now() / 1000);
  if (Math.abs(nowSec - Number(timestamp)) > 300) return false;

  const baseString = `v0:${timestamp}:${rawBody}`;
  const expected =
    'v0=' +
    crypto.createHmac('sha256', signingSecret).update(baseString, 'utf8').digest('hex');

  const a = Buffer.from(expected, 'utf8');
  const b = Buffer.from(String(signature), 'utf8');
  if (a.length !== b.length) return false;
  return crypto.timingSafeEqual(a, b);
}

async function githubRequest(url, token, options = {}) {
  const res = await fetch(url, {
    ...options,
    headers: {
      Authorization: `Bearer ${token}`,
      Accept: 'application/vnd.github+json',
      'User-Agent': 'SekaiTune-Slack-Announcement/1.0',
      'Content-Type': 'application/json',
      ...(options.headers || {}),
    },
  });
  const text = await res.text();
  let json = null;
  try {
    json = text ? JSON.parse(text) : null;
  } catch {
    json = { raw: text };
  }
  if (!res.ok) {
    throw new Error(`GitHub API ${res.status}: ${JSON.stringify(json)}`);
  }
  return json;
}

module.exports = async (req, res) => {
  if (req.method !== 'POST') {
    res.status(405).json({ error: 'Method not allowed' });
    return;
  }

  const signingSecret = (process.env.SLACK_SIGNING_SECRET || '').trim();
  const githubToken = (process.env.GITHUB_TOKEN || '').trim();
  if (!signingSecret || !githubToken) {
    res.status(200).json({
      response_type: 'ephemeral',
      text: 'Server is missing `SLACK_SIGNING_SECRET` or `GITHUB_TOKEN` in Vercel Environment Variables.',
    });
    return;
  }

  let rawBody = '';
  try {
    rawBody = await readRawBody(req);
  } catch (err) {
    res.status(400).json({ error: 'Failed to read request body' });
    return;
  }

  // If Vercel pre-parsed urlencoded body as an object, reconstruct only when rawBody wasn't streamed
  if (!rawBody && req.body && typeof req.body === 'object') {
    rawBody = new URLSearchParams(req.body).toString();
  }

  if (!verifySlackSignature(rawBody, req.headers, signingSecret)) {
    res.status(401).json({ error: 'Invalid Slack signature' });
    return;
  }

  const params = new URLSearchParams(rawBody);
  const text = normalizeEmojis((params.get('text') || '').trim());
  const userId = (params.get('user_id') || '').trim();
  const userName = (params.get('user_name') || 'unknown').trim();
  const userMention = userId ? `<@${userId}>` : `@${userName}`;

  if (!text || text.toLowerCase() === 'help') {
    res.status(200).json({
      response_type: 'ephemeral',
      text:
        '*Sekai Tune In-App Announcement Usage:*\n' +
        '• `/announce Title | Your message here` — Send a popup (expires in 48h)\n' +
        '• `/announce Your message here` — Send with default title `Sekai Tune`\n' +
        '• `/announce off` — Disable the current announcement immediately',
    });
    return;
  }

  const nowMs = Date.now();
  const expireHours = Number(process.env.ANNOUNCEMENT_EXPIRE_HOURS || DEFAULT_EXPIRE_HOURS) || DEFAULT_EXPIRE_HOURS;
  let payload;
  let actionSummary;

  if (text.toLowerCase() === 'off' || text.toLowerCase() === 'clear') {
    payload = {
      id: '',
      enabled: false,
      title: '',
      message: '',
      dismissText: 'Dismiss',
      actionText: '',
      actionUrl: '',
      createdAt: nowMs,
      expiresAt: 0,
    };
    actionSummary = `Announcement disabled by ${userMention}.`;
  } else {
    let title = 'Sekai Tune';
    let message = text;
    if (text.includes('|')) {
      const idx = text.indexOf('|');
      const parsedTitle = text.slice(0, idx).trim();
      const parsedMsg = text.slice(idx + 1).trim();
      if (parsedTitle && parsedMsg) {
        title = parsedTitle;
        message = parsedMsg;
      }
    }
    const id = `msg-${nowMs}`;
    const expiresAt = nowMs + Math.round(expireHours * 3600 * 1000);
    payload = {
      id,
      enabled: true,
      title,
      message,
      dismissText: 'Dismiss',
      actionText: '',
      actionUrl: '',
      createdAt: nowMs,
      expiresAt,
    };
    const expireIso = new Date(expiresAt).toISOString().replace('T', ' ').slice(0, 16) + ' UTC';
    actionSummary =
      `*In-App Announcement Published* by ${userMention}\n` +
      `*Title:* ${title}\n` +
      `*Message:* ${message}\n` +
      `*ID:* \`${id}\` | *Expires:* ${expireIso} (${expireHours}h)`;
  }

  try {
    const apiBase = `https://api.github.com/repos/${REPO_OWNER}/${REPO_NAME}/contents/${FILE_PATH}`;
    let existingSha;
    try {
      const existing = await githubRequest(`${apiBase}?ref=main`, githubToken);
      existingSha = existing.sha;
    } catch {
      existingSha = undefined;
    }

    const contentBase64 = Buffer.from(JSON.stringify(payload, null, 2) + '\n', 'utf8').toString('base64');
    await githubRequest(apiBase, githubToken, {
      method: 'PUT',
      body: JSON.stringify({
        message: payload.enabled
          ? `chore(announcement): publish ${payload.id} via Slack`
          : 'chore(announcement): disable announcement via Slack',
        content: contentBase64,
        branch: 'main',
        ...(existingSha ? { sha: existingSha } : {}),
      }),
    });

    res.status(200).json({
      response_type: 'in_channel',
      text: actionSummary,
    });
  } catch (err) {
    res.status(200).json({
      response_type: 'ephemeral',
      text: `Failed to update announcement: ${err.message}`,
    });
  }
};
