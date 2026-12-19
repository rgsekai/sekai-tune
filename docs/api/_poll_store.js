// Shared Upstash Redis helper for Sekai Tune Polls (prefixed with _ so Vercel does not expose it as a route)
const ACTIVE_POLL_KEY = 'poll:active';
const DEFAULT_EXPIRE_HOURS = 48;

function getRedisConfig() {
  const url = (process.env.UPSTASH_REDIS_REST_URL || '').trim().replace(/\/+$/, '');
  const token = (process.env.UPSTASH_REDIS_REST_TOKEN || '').trim();
  if (!url || !token) {
    throw new Error('Missing UPSTASH_REDIS_REST_URL or UPSTASH_REDIS_REST_TOKEN in Vercel.');
  }
  return { url, token };
}

async function redisCommand(command) {
  const { url, token } = getRedisConfig();
  const res = await fetch(url, {
    method: 'POST',
    headers: {
      Authorization: `Bearer ${token}`,
      'Content-Type': 'application/json',
    },
    body: JSON.stringify(command),
  });
  const data = await res.json();
  if (!res.ok || data.error) {
    throw new Error(data.error || `Upstash Redis error (${res.status})`);
  }
  return data.result;
}

function parseCountsFromHash(hashResult, optionCount) {
  const counts = new Array(optionCount).fill(0);
  if (Array.isArray(hashResult)) {
    for (let i = 0; i < hashResult.length; i += 2) {
      const idx = Number(hashResult[i]);
      const val = Number(hashResult[i + 1]);
      if (Number.isInteger(idx) && idx >= 0 && idx < optionCount && Number.isFinite(val)) {
        counts[idx] = val;
      }
    }
  } else if (hashResult && typeof hashResult === 'object') {
    for (const [k, v] of Object.entries(hashResult)) {
      const idx = Number(k);
      const val = Number(v);
      if (Number.isInteger(idx) && idx >= 0 && idx < optionCount && Number.isFinite(val)) {
        counts[idx] = val;
      }
    }
  }
  const totalVotes = counts.reduce((sum, n) => sum + n, 0);
  return { counts, totalVotes };
}

async function getActivePollState(nowMs = Date.now(), { includeExpired = false } = {}) {
  const raw = await redisCommand(['GET', ACTIVE_POLL_KEY]);
  if (!raw) return { poll: null, counts: [], totalVotes: 0 };

  let poll;
  try {
    poll = typeof raw === 'string' ? JSON.parse(raw) : raw;
  } catch {
    return { poll: null, counts: [], totalVotes: 0 };
  }

  if (!poll || !poll.enabled || !poll.id || !poll.question || !Array.isArray(poll.options) || poll.options.length < 2) {
    return { poll: null, counts: [], totalVotes: 0 };
  }

  if (!includeExpired && poll.expiresAt > 0 && nowMs >= poll.expiresAt) {
    return { poll: null, counts: [], totalVotes: 0 };
  }

  const hashResult = await redisCommand(['HGETALL', `poll:votes:${poll.id}`]);
  const { counts, totalVotes } = parseCountsFromHash(hashResult, poll.options.length);
  return { poll, counts, totalVotes };
}

async function createPoll({ title, question, options, expireHours = DEFAULT_EXPIRE_HOURS }) {
  const nowMs = Date.now();
  const cleanOptions = options.map((o) => String(o).trim()).filter(Boolean).slice(0, 6);
  if (cleanOptions.length < 2) {
    throw new Error('A poll needs at least 2 options.');
  }
  const hours = Number.isFinite(Number(expireHours)) && Number(expireHours) >= 0 ? Number(expireHours) : DEFAULT_EXPIRE_HOURS;
  const poll = {
    id: `poll-${nowMs}`,
    enabled: true,
    title: String(title || 'Community Poll').trim() || 'Community Poll',
    question: String(question || '').trim(),
    options: cleanOptions,
    createdAt: nowMs,
    expiresAt: hours > 0 ? nowMs + Math.round(hours * 3600 * 1000) : 0,
  };
  await redisCommand(['SET', ACTIVE_POLL_KEY, JSON.stringify(poll)]);
  return poll;
}

async function disablePoll() {
  await redisCommand(['SET', ACTIVE_POLL_KEY, JSON.stringify({ enabled: false })]);
}

async function castVote(pollId, optionIndex, installId) {
  const { poll } = await getActivePollState(Date.now());
  if (!poll || poll.id !== pollId) {
    return { ok: false, error: 'Poll is no longer active.', counts: [], totalVotes: 0, alreadyVoted: false };
  }
  if (!Number.isInteger(optionIndex) || optionIndex < 0 || optionIndex >= poll.options.length) {
    return { ok: false, error: 'Invalid option index.', counts: [], totalVotes: 0, alreadyVoted: false };
  }
  const voterKey = String(installId || '').trim();
  let alreadyVoted = false;
  if (voterKey) {
    const added = await redisCommand(['SADD', `poll:voters:${poll.id}`, voterKey]);
    if (Number(added) === 1) {
      await redisCommand(['HINCRBY', `poll:votes:${poll.id}`, String(optionIndex), 1]);
    } else {
      alreadyVoted = true;
    }
  } else {
    await redisCommand(['HINCRBY', `poll:votes:${poll.id}`, String(optionIndex), 1]);
  }

  const hashResult = await redisCommand(['HGETALL', `poll:votes:${poll.id}`]);
  const { counts, totalVotes } = parseCountsFromHash(hashResult, poll.options.length);
  return { ok: true, counts, totalVotes, alreadyVoted };
}

function formatResultsBar(count, total) {
  const pct = total > 0 ? Math.round((count / total) * 100) : 0;
  const filled = Math.round(pct / 10);
  const bar = '█'.repeat(filled) + '░'.repeat(10 - filled);
  return `${bar} ${pct}% (${count})`;
}

module.exports = {
  DEFAULT_EXPIRE_HOURS,
  getActivePollState,
  createPoll,
  disablePoll,
  castVote,
  formatResultsBar,
};
