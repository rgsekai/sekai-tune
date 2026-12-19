// Deployed under docs/api/github-discord.js
// Usage in GitHub Webhook Payload URL:
//   https://sekaitune.vercel.app/api/github-discord?id=WEBHOOK_ID&token=WEBHOOK_TOKEN

function readRawBody(req) {
  return new Promise((resolve, reject) => {
    if (typeof req.body === 'string') {
      resolve(req.body);
      return;
    }
    if (req.body && typeof req.body === 'object') {
      resolve(JSON.stringify(req.body));
      return;
    }
    const chunks = [];
    req.on('data', (c) => chunks.push(c));
    req.on('end', () => resolve(Buffer.concat(chunks).toString('utf8')));
    req.on('error', reject);
  });
}

function firstLine(str, maxLen = 140) {
  const line = String(str || '').split(/\r?\n/)[0].trim();
  return line.length > maxLen ? line.slice(0, maxLen - 1) + '…' : line;
}

function formatGitHubEvent(event, payload) {
  const repo = payload.repository?.full_name || 'repo';
  const repoShort = payload.repository?.name || repo;
  const actor = payload.sender?.login || 'someone';
  const action = payload.action || '';

  if (event === 'ping') {
    return {
      content: `✅ Connected to \`${repo}\``,
      embeds: payload.repository?.html_url
        ? [{ title: `Open ${repo}`, url: payload.repository.html_url, color: 0x2ea44f }]
        : [],
    };
  }

  if (event === 'push') {
    const branch = String(payload.ref || '').replace(/^refs\/heads\//, '') || 'main';
    const commits = Array.isArray(payload.commits) ? payload.commits : [];
    const head = payload.head_commit || commits[commits.length - 1];
    if (!head && payload.deleted) {
      return {
        content: `🗑️ ${actor} deleted branch \`${branch}\` on \`${repoShort}\``,
        embeds: [],
      };
    }
    const sha = String(head?.id || payload.after || '').slice(0, 7);
    const msg = firstLine(head?.message || 'New push');
    const countNote = commits.length > 1 ? ` (+${commits.length - 1} more)` : '';
    const url = head?.url || payload.compare || payload.repository?.html_url;
    return {
      content: `\`${sha}\` - ${msg}${countNote}`,
      embeds: url
        ? [{ title: `${repoShort}:${branch} • ${actor}`, url, color: 0x5865f2 }]
        : [],
    };
  }

  if (event === 'issues' || event === 'pull_request') {
    const item = event === 'issues' ? payload.issue : payload.pull_request;
    const label = event === 'issues' ? 'Issue' : payload.pull_request?.merged ? 'PR merged' : 'PR';
    const verb = event === 'pull_request' && payload.pull_request?.merged ? 'merged' : action;
    const num = item?.number || '';
    const title = firstLine(item?.title || '');
    const url = item?.html_url;
    return {
      content: `${actor} ${verb} ${label} #${num}: ${title}`,
      embeds: url ? [{ title: `${repoShort} • ${label} #${num}`, url, color: 0x238636 }] : [],
    };
  }

  if (event === 'issue_comment' || event === 'pull_request_review_comment') {
    const num = payload.issue?.number || payload.pull_request?.number || '';
    const snippet = firstLine(payload.comment?.body || '', 120);
    const url = payload.comment?.html_url;
    return {
      content: `💬 ${actor} on #${num}: ${snippet}`,
      embeds: url ? [{ title: `${repoShort} • Comment #${num}`, url, color: 0x1f6feb }] : [],
    };
  }

  if (event === 'release') {
    const tag = payload.release?.tag_name || payload.release?.name || '';
    const url = payload.release?.html_url;
    return {
      content: `🚀 Release \`${tag}\` ${action} on \`${repoShort}\``,
      embeds: url ? [{ title: `${repoShort} • Release ${tag}`, url, color: 0x8957e5 }] : [],
    };
  }

  if (event === 'star' || event === 'watch') {
    const stars = payload.repository?.stargazers_count;
    const starText = typeof stars === 'number' ? ` (★ ${stars})` : '';
    return {
      content: `⭐ ${actor} starred \`${repoShort}\`${starText}`,
      embeds: payload.repository?.html_url
        ? [{ title: `Open ${repo}`, url: payload.repository.html_url, color: 0xe3b341 }]
        : [],
    };
  }

  if (event === 'fork') {
    const forkName = payload.forkee?.full_name || '';
    return {
      content: `🍴 ${actor} forked \`${repoShort}\`${forkName ? ` → ${forkName}` : ''}`,
      embeds: payload.forkee?.html_url
        ? [{ title: `Open ${forkName || repo}`, url: payload.forkee.html_url, color: 0x5865f2 }]
        : [],
    };
  }

  if (event === 'workflow_run') {
    const wf = payload.workflow_run?.name || 'Workflow';
    const conclusion = payload.workflow_run?.conclusion || payload.workflow_run?.status || action;
    const url = payload.workflow_run?.html_url;
    const icon = conclusion === 'success' ? '✅' : conclusion === 'failure' ? '❌' : '⚙️';
    return {
      content: `${icon} ${wf}: ${conclusion} (${repoShort})`,
      embeds: url ? [{ title: `${repoShort} • ${wf}`, url, color: conclusion === 'failure' ? 0xda3633 : 0x238636 }] : [],
    };
  }

  if (event === 'status') {
    const state = String(payload.state || '').toLowerCase();
    if (state !== 'failure' && state !== 'error') return null;
    const ctx = payload.context || 'Status check';
    const desc = firstLine(payload.description || '');
    return {
      content: `❌ ${ctx} ${state} on \`${repoShort}\`${desc ? `: ${desc}` : ''}`,
      embeds: payload.target_url ? [{ title: `View details`, url: payload.target_url, color: 0xda3633 }] : [],
    };
  }

  if (event === 'deployment' || event === 'deployment_status') {
    const state = String(payload.deployment_status?.state || '').toLowerCase();
    if (state !== 'failure' && state !== 'error') return null;
    const env = payload.deployment?.environment || 'deployment';
    return {
      content: `❌ ${env} ${state} on \`${repoShort}\``,
      embeds: payload.deployment_status?.target_url
        ? [{ title: `View deployment`, url: payload.deployment_status.target_url, color: 0xda3633 }]
        : [],
    };
  }

  if (event === 'check_run' || event === 'check_suite' || event === 'page_build') {
    return null;
  }

  return {
    content: `🔔 ${event}${action ? ` (${action})` : ''} on \`${repoShort}\` by ${actor}`,
    embeds: payload.repository?.html_url
      ? [{ title: `Open ${repo}`, url: payload.repository.html_url, color: 0x5865f2 }]
      : [],
  };
}

module.exports = async (req, res) => {
  if (req.method !== 'POST') {
    res.status(405).json({ error: 'Method not allowed' });
    return;
  }

  const id = String(req.query?.id || '').trim();
  const token = String(req.query?.token || '').trim();
  if (!/^\d+$/.test(id) || !/^[A-Za-z0-9._-]+$/.test(token)) {
    res.status(400).json({ error: 'Missing or invalid Discord webhook id/token query params.' });
    return;
  }

  let rawBody = '';
  try {
    rawBody = await readRawBody(req);
  } catch {
    res.status(400).json({ error: 'Failed to read request body' });
    return;
  }

  let payload;
  try {
    payload = JSON.parse(rawBody || '{}');
  } catch {
    res.status(400).json({ error: 'Invalid JSON payload' });
    return;
  }

  const event = String(req.headers['x-github-event'] || 'unknown').trim();
  const formatted = formatGitHubEvent(event, payload);
  if (!formatted) {
    res.status(200).json({ ok: true, skipped: true });
    return;
  }

  const discordUrl = `https://discord.com/api/webhooks/${id}/${token}`;
  try {
    const resp = await fetch(discordUrl, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'User-Agent': 'SekaiTune-GitHub-Discord/1.0',
      },
      body: JSON.stringify({
        username: 'GitHub',
        avatar_url: 'https://github.githubassets.com/images/modules/logos_page/GitHub-Mark.png',
        content: String(formatted.content || '').slice(0, 1900),
        embeds: formatted.embeds || [],
      }),
    });
    if (!resp.ok) {
      const errText = await resp.text();
      res.status(502).json({ error: `Discord returned ${resp.status}: ${errText}` });
      return;
    }
    res.status(200).json({ ok: true });
  } catch (err) {
    res.status(500).json({ error: err.message });
  }
};
