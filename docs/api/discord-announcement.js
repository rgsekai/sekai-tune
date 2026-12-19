// Deployed under docs/api/discord-announcement.js -> https://sekaitune.vercel.app/api/discord-announcement
const crypto = require('crypto');
const { normalizeEmojis } = require('./_emoji');
const {
  DEFAULT_EXPIRE_HOURS: POLL_DEFAULT_EXPIRE_HOURS,
  getActivePollState,
  createPoll,
  disablePoll,
  formatResultsBar,
} = require('./_poll_store');

const REPO_OWNER = 'rgsekai';
const REPO_NAME = 'sekai-tune';
const FILE_PATH = 'docs/announcement.json';
const DEFAULT_EXPIRE_HOURS = 48;

// Ed25519 SPKI DER prefix (12 bytes) + 32-byte raw public key
const ED25519_SPKI_PREFIX = Buffer.from('302a300506032b6570032100', 'hex');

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

function verifyDiscordSignature(rawBody, headers, publicKeyHex) {
  const signature = headers['x-signature-ed25519'];
  const timestamp = headers['x-signature-timestamp'];
  if (!signature || !timestamp || !publicKeyHex) return false;

  try {
    const rawKey = Buffer.from(publicKeyHex.trim(), 'hex');
    if (rawKey.length !== 32) return false;
    const keyObject = crypto.createPublicKey({
      key: Buffer.concat([ED25519_SPKI_PREFIX, rawKey]),
      format: 'der',
      type: 'spki',
    });
    const message = Buffer.from(String(timestamp) + rawBody, 'utf8');
    const sigBuf = Buffer.from(String(signature), 'hex');
    return crypto.verify(null, message, keyObject, sigBuf);
  } catch {
    return false;
  }
}

async function githubRequest(url, token, options = {}) {
  const res = await fetch(url, {
    ...options,
    headers: {
      Authorization: `Bearer ${token}`,
      Accept: 'application/vnd.github+json',
      'User-Agent': 'SekaiTune-Discord-Announcement/1.0',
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

function getOption(options, name) {
  if (!Array.isArray(options)) return undefined;
  const found = options.find((o) => o && o.name === name);
  return found ? found.value : undefined;
}

module.exports = async (req, res) => {
  if (req.method !== 'POST') {
    res.status(405).json({ error: 'Method not allowed' });
    return;
  }

  const publicKey = (process.env.DISCORD_PUBLIC_KEY || '').trim();
  const githubToken = (process.env.GITHUB_TOKEN || '').trim();

  let rawBody = '';
  try {
    rawBody = await readRawBody(req);
  } catch {
    res.status(400).json({ error: 'Failed to read request body' });
    return;
  }
  if (!rawBody && req.body && typeof req.body === 'object') {
    rawBody = JSON.stringify(req.body);
  }

  if (!verifyDiscordSignature(rawBody, req.headers, publicKey)) {
    res.status(401).json({ error: 'Invalid Discord signature' });
    return;
  }

  let interaction;
  try {
    interaction = JSON.parse(rawBody);
  } catch {
    res.status(400).json({ error: 'Invalid JSON' });
    return;
  }

  // Type 1: Discord PING verification
  if (interaction.type === 1) {
    res.status(200).json({ type: 1 });
    return;
  }

  // Type 2: Slash Command (/announce or /poll)
  if (interaction.type !== 2) {
    res.status(400).json({ error: 'Unsupported interaction type' });
    return;
  }

  const commandName = interaction.data?.name || 'announce';
  const options = interaction.data?.options || [];
  const userId = interaction.member?.user?.id || interaction.user?.id || '';
  const userMention = userId ? `<@${userId}>` : 'user';

  if (commandName === 'poll') {
    const showResults = Boolean(getOption(options, 'results'));
    const disableFlag = Boolean(getOption(options, 'disable'));
    const questionInput = normalizeEmojis(String(getOption(options, 'question') || '').trim());
    const optionsInput = normalizeEmojis(String(getOption(options, 'options') || '').trim());
    const titleInput = normalizeEmojis(String(getOption(options, 'title') || 'Community Poll').trim() || 'Community Poll');
    const expireHoursRaw = getOption(options, 'expire_hours');
    const expireHours =
      typeof expireHoursRaw === 'number' && expireHoursRaw >= 0
        ? expireHoursRaw
        : POLL_DEFAULT_EXPIRE_HOURS;

    try {
      if (showResults) {
        const { poll, counts, totalVotes } = await getActivePollState(Date.now(), { includeExpired: true });
        if (!poll) {
          res.status(200).json({ type: 4, data: { flags: 64, content: 'No poll found.' } });
          return;
        }
        const lines = poll.options.map((opt, idx) => `• **${opt}**: \`${formatResultsBar(counts[idx] || 0, totalVotes)}\``);
        const statusLabel = poll.enabled && (poll.expiresAt === 0 || Date.now() < poll.expiresAt) ? 'Active' : 'Closed/Expired';
        res.status(200).json({
          type: 4,
          data: {
            content:
              `**Poll Results (${statusLabel})** — ${totalVotes} total votes\n` +
              `**${poll.question}**\n` +
              lines.join('\n') +
              `\n*ID:* \`${poll.id}\``,
          },
        });
        return;
      }

      if (disableFlag || questionInput.toLowerCase() === 'off' || questionInput.toLowerCase() === 'clear') {
        await disablePoll();
        res.status(200).json({ type: 4, data: { content: `Poll disabled by ${userMention}.` } });
        return;
      }

      const parsedOptions = optionsInput
        .split('|')
        .map((s) => s.trim())
        .filter(Boolean);
      if (!questionInput || parsedOptions.length < 2) {
        res.status(200).json({
          type: 4,
          data: {
            flags: 64,
            content: 'Provide `question` and at least 2 `options` separated by `|` (e.g. `Lyrics Sync | Equalizer | Sleep Timer`), or set `results: True` / `disable: True`.',
          },
        });
        return;
      }

      const poll = await createPoll({
        title: titleInput,
        question: questionInput,
        options: parsedOptions,
        expireHours,
      });
      const expireIso =
        poll.expiresAt > 0
          ? new Date(poll.expiresAt).toISOString().replace('T', ' ').slice(0, 16) + ' UTC'
          : 'Never';
      res.status(200).json({
        type: 4,
        data: {
          content:
            `**In-App Poll Published** by ${userMention}\n` +
            `**Question:** ${poll.question}\n` +
            `**Options:** ${poll.options.map((o, i) => `${i + 1}. ${o}`).join(' | ')}\n` +
            `**ID:** \`${poll.id}\` | **Expires:** ${expireIso} (${expireHours}h)`,
        },
      });
    } catch (err) {
      res.status(200).json({ type: 4, data: { flags: 64, content: `Poll error: ${err.message}` } });
    }
    return;
  }

  if (!githubToken) {
    res.status(200).json({
      type: 4,
      data: {
        flags: 64,
        content: 'Server is missing `GITHUB_TOKEN` in Vercel Environment Variables.',
      },
    });
    return;
  }

  const messageInput = normalizeEmojis(String(getOption(options, 'message') || '').trim());
  const titleInput = normalizeEmojis(String(getOption(options, 'title') || 'Sekai Tune').trim() || 'Sekai Tune');
  const disableFlag = Boolean(getOption(options, 'disable'));
  const expireHoursRaw = getOption(options, 'expire_hours');
  const expireHours =
    typeof expireHoursRaw === 'number' && expireHoursRaw >= 0
      ? expireHoursRaw
      : DEFAULT_EXPIRE_HOURS;
  const actionText = String(getOption(options, 'action_text') || '').trim();
  const actionUrl = String(getOption(options, 'action_url') || '').trim();
  const nowMs = Date.now();

  const isDisable =
    disableFlag ||
    messageInput.toLowerCase() === 'off' ||
    messageInput.toLowerCase() === 'clear';

  if (!isDisable && !messageInput) {
    res.status(200).json({
      type: 4,
      data: {
        flags: 64,
        content: 'Please provide a `message` (or set `disable: True` / `message: off` to clear).',
      },
    });
    return;
  }

  let payload;
  let replyText;

  if (isDisable) {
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
    replyText = `Announcement disabled by ${userMention}.`;
  } else {
    const id = `msg-${nowMs}`;
    const expiresAt = expireHours > 0 ? nowMs + Math.round(expireHours * 3600 * 1000) : 0;
    payload = {
      id,
      enabled: true,
      title: titleInput,
      message: messageInput,
      dismissText: 'Dismiss',
      actionText,
      actionUrl,
      createdAt: nowMs,
      expiresAt,
    };
    const expireIso =
      expiresAt > 0
        ? new Date(expiresAt).toISOString().replace('T', ' ').slice(0, 16) + ' UTC'
        : 'Never';
    replyText =
      `**In-App Announcement Published** by ${userMention}\n` +
      `**Title:** ${titleInput}\n` +
      `**Message:** ${messageInput}\n` +
      `**ID:** \`${id}\` | **Expires:** ${expireIso} (${expireHours}h)`;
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
          ? `chore(announcement): publish ${payload.id} via Discord`
          : 'chore(announcement): disable announcement via Discord',
        content: contentBase64,
        branch: 'main',
        ...(existingSha ? { sha: existingSha } : {}),
      }),
    });

    res.status(200).json({
      type: 4,
      data: {
        content: replyText,
      },
    });
  } catch (err) {
    res.status(200).json({
      type: 4,
      data: {
        flags: 64,
        content: `Failed to update announcement: ${err.message}`,
      },
    });
  }
};
