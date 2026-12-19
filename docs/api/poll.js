// Deployed under docs/api/poll.js -> https://sekaitune.vercel.app/api/poll
const { getActivePollState, castVote } = require('./_poll_store');

module.exports = async (req, res) => {
  res.setHeader('Cache-Control', 'no-store');
  res.setHeader('Access-Control-Allow-Origin', '*');
  res.setHeader('Access-Control-Allow-Methods', 'GET, POST, OPTIONS');
  res.setHeader('Access-Control-Allow-Headers', 'Content-Type');

  if (req.method === 'OPTIONS') {
    res.status(204).end();
    return;
  }

  try {
    if (req.method === 'GET') {
      const state = await getActivePollState(Date.now());
      res.status(200).json(state);
      return;
    }

    if (req.method === 'POST') {
      let body = req.body;
      if (typeof body === 'string') {
        body = JSON.parse(body || '{}');
      } else if (!body || typeof body !== 'object') {
        const chunks = [];
        for await (const c of req) chunks.push(c);
        const raw = Buffer.concat(chunks).toString('utf8');
        body = raw ? JSON.parse(raw) : {};
      }

      const pollId = String(body.pollId || '').trim();
      const optionIndex = Number(body.optionIndex);
      const installId = String(body.installId || '').trim();

      const result = await castVote(pollId, optionIndex, installId);
      res.status(result.ok ? 200 : 400).json(result);
      return;
    }

    res.status(405).json({ error: 'Method not allowed' });
  } catch (err) {
    res.status(500).json({ error: err.message });
  }
};
