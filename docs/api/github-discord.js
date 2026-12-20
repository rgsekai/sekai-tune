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

function buildAuthor(payload) {
  const name = payload.sender?.login || 'GitHub';
  const icon_url = payload.sender?.avatar_url;
  return icon_url ? { name, icon_url } : { name };
}

function formatGitHubEvent(event, payload) {
  const repo = payload.repository?.full_name || 'repo';
  const repoShort = payload.repository?.name || repo;
  const actor = payload.sender?.login || 'someone';
  const action = payload.action || '';
  const author = buildAuthor(payload);

  if (event === 'status') {
    const state = String(payload.state || '').toLowerCase();
    if (state !== 'failure' && state !== 'error') return null;
    const ctx = payload.context || 'Status check';
    const desc = firstLine(payload.description || '');
    return {
      embeds: [
        {
          author,
          title: `[${repoShort}] ${ctx} ${state}`,
          description: desc || undefined,
          url: payload.target_url,
          color: 0xda3633,
        },
      ],
    };
  }

  if (event === 'deployment' || event === 'deployment_status') {
    const state = String(payload.deployment_status?.state || '').toLowerCase();
    if (state !== 'failure' && state !== 'error') return null;
    const env = payload.deployment?.environment || 'deployment';
    return {
      embeds: [
        {
          author,
          title: `[${repoShort}] ${env} ${state}`,
          url: payload.deployment_status?.target_url,
          color: 0xda3633,
        },
      ],
    };
  }

  if (
    event === 'check_run' ||
    event === 'check_suite' ||
    event === 'page_build' ||
    event === 'workflow_job' ||
    event === 'workflow_run' ||
    event === 'create' ||
    event === 'delete'
  ) {
    return null;
  }

  if (actor === 'vercel[bot]' || actor === 'dependabot[bot]') {
    if (event === 'issue_comment' || event === 'push') {
      return null;
    }
    if (event === 'pull_request' && action === 'closed' && !payload.pull_request?.merged) {
      return null;
    }
  }

  if (event === 'ping') {
    return {
      embeds: [
        {
          author,
          title: `[${repoShort}] Webhook connected`,
          description: `Listening for events on ${repo}`,
          url: payload.repository?.html_url,
          color: 0x2ea44f,
        },
      ],
    };
  }

  if (event === 'push') {
    const branch = String(payload.ref || '').replace(/^refs\/heads\//, '') || 'main';
    const commits = Array.isArray(payload.commits) ? payload.commits : [];
    const head = payload.head_commit || commits[commits.length - 1];
    if (!head && payload.deleted) {
      return {
        embeds: [
          {
            author,
            title: `🗑️ [${repoShort}:${branch}] Branch deleted`,
            color: 0xda3633,
          },
        ],
      };
    }
    const count = Math.max(commits.length, 1);
    const commitLines =
      commits.length > 0
        ? commits
            .slice(0, 5)
            .map((c) => `\`${String(c.id || '').slice(0, 7)}\` ${firstLine(c.message, 100)}`)
            .join('\n') + (commits.length > 5 ? `\n+${commits.length - 5} more commits` : '')
        : `\`${String(head?.id || payload.after || '').slice(0, 7)}\` ${firstLine(head?.message || 'New push', 120)}`;
    const url = commits.length === 1 ? head?.url || payload.compare : payload.compare || head?.url;
    return {
      embeds: [
        {
          author,
          title: `📌 [${repoShort}:${branch}] ${count} new ${count === 1 ? 'commit' : 'commits'}`,
          description: commitLines,
          url: url || payload.repository?.html_url,
          color: 0x5865f2,
        },
      ],
    };
  }

  if (event === 'issues' || event === 'pull_request') {
    const item = event === 'issues' ? payload.issue : payload.pull_request;
    const isPr = event === 'pull_request';
    const verb = isPr && payload.pull_request?.merged ? 'merged' : action;
    const kind = isPr ? 'Pull request' : 'Issue';
    const num = item?.number || '';
    const title = firstLine(item?.title || '', 150);
    const color =
      verb === 'closed'
        ? 0xda3633
        : verb === 'merged'
          ? 0x8957e5
          : 0x238636;
    const icon = isPr ? '⬇️' : '🐛';
    return {
      embeds: [
        {
          author,
          title: `${icon} [${repoShort}] ${kind} ${verb}: #${num}`,
          description: title,
          url: item?.html_url,
          color,
        },
      ],
    };
  }

  if (event === 'issue_comment' || event === 'pull_request_review_comment') {
    const rawBody = String(payload.comment?.body || '');
    if (rawBody.trimStart().startsWith('[vc]:')) return null;
    const num = payload.issue?.number || payload.pull_request?.number || '';
    const snippet = firstLine(rawBody, 160);
    return {
      embeds: [
        {
          author,
          title: `💬 [${repoShort}] New comment on #${num}`,
          description: snippet,
          url: payload.comment?.html_url,
          color: 0x1f6feb,
        },
      ],
    };
  }

  if (event === 'release') {
    const tag = payload.release?.tag_name || payload.release?.name || '';
    return {
      embeds: [
        {
          author,
          title: `🚀 [${repoShort}] Release ${tag} ${action}`,
          description: firstLine(payload.release?.name || '', 140) || undefined,
          url: payload.release?.html_url,
          color: 0x8957e5,
        },
      ],
    };
  }

  if (event === 'star' || event === 'watch') {
    const stars = payload.repository?.stargazers_count;
    return {
      embeds: [
        {
          author,
          title: `⭐ [${repoShort}] New star from ${actor}`,
          description: typeof stars === 'number' ? `Total stars: ★ ${stars}` : undefined,
          url: payload.repository?.html_url,
          color: 0xe3b341,
        },
      ],
    };
  }

  if (event === 'fork') {
    const forkName = payload.forkee?.full_name || '';
    return {
      embeds: [
        {
          author,
          title: `🍴 [${repoShort}] Forked by ${actor}`,
          description: forkName ? `Fork: ${forkName}` : undefined,
          url: payload.forkee?.html_url || payload.repository?.html_url,
          color: 0x5865f2,
        },
      ],
    };
  }

  return {
    embeds: [
      {
        author,
        title: `[${repoShort}] ${event}${action ? ` (${action})` : ''}`,
        description: `Triggered by ${actor}`,
        url: payload.repository?.html_url,
        color: 0x5865f2,
      },
    ],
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
