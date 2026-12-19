// Deployed under docs/api/slack-poll.js -> https://sekaitune.vercel.app/api/slack-poll
const crypto = require('crypto');
const { normalizeEmojis } = require('./_emoji');
const {
  DEFAULT_EXPIRE_HOURS,
  getActivePollState,
  createPoll,
  disablePoll,
  formatResultsBar,
} = require('./_poll_store');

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
  return a.length === b.length && crypto.timingSafeEqual(a, b);
}

module.exports = async (req, res) => {
  if (req.method !== 'POST') {
    res.status(405).json({ error: 'Method not allowed' });
    return;
  }

  const signingSecret = (process.env.SLACK_SIGNING_SECRET || '').trim();
  let rawBody = '';
  try {
    rawBody = await readRawBody(req);
  } catch {
    res.status(400).json({ error: 'Failed to read request body' });
    return;
  }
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
        '*Sekai Tune In-App Poll Usage:*\n' +
        '• `/poll Question | Option 1 | Option 2 | Option 3` — Publish a poll (48h expiry, up to 6 options)\n' +
        '• `/poll results` — View live vote counts\n' +
        '• `/poll off` — Disable the current poll',
    });
    return;
  }

  try {
    if (text.toLowerCase() === 'off' || text.toLowerCase() === 'clear') {
      await disablePoll();
      res.status(200).json({
        response_type: 'in_channel',
        text: `Poll disabled by ${userMention}.`,
      });
      return;
    }

    if (text.toLowerCase() === 'results') {
      const { poll, counts, totalVotes } = await getActivePollState(Date.now(), { includeExpired: true });
      if (!poll) {
        res.status(200).json({ response_type: 'ephemeral', text: 'No poll found.' });
        return;
      }
      const lines = poll.options.map((opt, idx) => `• *${opt}*: \`${formatResultsBar(counts[idx] || 0, totalVotes)}\``);
      const statusLabel = poll.enabled && (poll.expiresAt === 0 || Date.now() < poll.expiresAt) ? 'Active' : 'Closed/Expired';
      res.status(200).json({
        response_type: 'in_channel',
        text:
          `*Poll Results (${statusLabel})* — ${totalVotes} total votes\n` +
          `*${poll.question}*\n` +
          lines.join('\n') +
          `\n_ID: \`${poll.id}\`_`,
      });
      return;
    }

    const parts = text.split('|').map((s) => s.trim()).filter(Boolean);
    if (parts.length < 3) {
      res.status(200).json({
        response_type: 'ephemeral',
        text: 'Please provide a question and at least 2 options separated by `|`:\n`/poll Which feature next? | Lyrics Sync | Equalizer | Sleep Timer`',
      });
      return;
    }

    const [question, ...options] = parts;
    const poll = await createPoll({
      title: 'Community Poll',
      question,
      options,
      expireHours: DEFAULT_EXPIRE_HOURS,
    });
    const expireIso = new Date(poll.expiresAt).toISOString().replace('T', ' ').slice(0, 16) + ' UTC';
    res.status(200).json({
      response_type: 'in_channel',
      text:
        `*In-App Poll Published* by ${userMention}\n` +
        `*Question:* ${poll.question}\n` +
        `*Options:* ${poll.options.map((o, i) => `${i + 1}. ${o}`).join(' | ')}\n` +
        `*ID:* \`${poll.id}\` | *Expires:* ${expireIso} (${DEFAULT_EXPIRE_HOURS}h)`,
    });
  } catch (err) {
    res.status(200).json({
      response_type: 'ephemeral',
      text: `Poll error: ${err.message}`,
    });
  }
};
