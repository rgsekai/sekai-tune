// Vercel Serverless Function (CommonJS) for dynamic GitHub profile terminal SVG.
// Deployed under docs/api/profile-terminal.js -> https://sekaitune.vercel.app/api/profile-terminal

const REPO_CACHE_TTL_MS = 5 * 60 * 1000;
const repoCache = new Map();

function escapeXml(value) {
  return String(value ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&apos;');
}

async function fetchWithTimeout(url, options = {}, timeoutMs = 3500) {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);
  try {
    return await fetch(url, { ...options, signal: controller.signal });
  } finally {
    clearTimeout(timer);
  }
}

async function fetchProfileViews(viewsUrl) {
  try {
    const res = await fetchWithTimeout(
      viewsUrl,
      {
        headers: {
          'User-Agent': 'sekaitune-profile-terminal/1.0',
          Accept: 'image/svg+xml,text/plain,*/*',
        },
      },
      3500
    );
    if (!res.ok) return null;
    const text = await res.text();
    // Extract numeric text nodes from badge SVG (e.g. komarev.com or visitor-badge)
    const matches = [...text.matchAll(/>(\s*[\d,]+\s*)</g)]
      .map((m) => m[1].trim())
      .filter((v) => /^[\d,]+$/.test(v));
    return matches.length > 0 ? matches[matches.length - 1] : null;
  } catch {
    return null;
  }
}

async function fetchRepoStars(repo) {
  if (!repo || !/^[\w.-]+\/[\w.-]+$/.test(repo)) return null;

  const now = Date.now();
  const cached = repoCache.get(repo);
  if (cached && now - cached.fetchedAt < REPO_CACHE_TTL_MS) {
    return cached.stars;
  }

  try {
    const res = await fetchWithTimeout(
      `https://api.github.com/repos/${repo}`,
      {
        headers: {
          'User-Agent': 'sekaitune-profile-terminal/1.0',
          Accept: 'application/vnd.github+json',
        },
      },
      3500
    );
    if (!res.ok) return cached ? cached.stars : null;
    const data = await res.json();
    const stars = typeof data.stargazers_count === 'number' ? data.stargazers_count : null;
    if (stars !== null) {
      repoCache.set(repo, { stars, fetchedAt: now });
    }
    return stars;
  } catch {
    return cached ? cached.stars : null;
  }
}

const BINARY_GLOBE = [
  '       0000000       1',
  '     00001110000000  1',
  '   0000111111000000  0',
  '  001101111111000000 0',
  ' 0000011111111100000 0',
  ' 0000011111111100000 0',
  ' 0000011111111100000 0',
  ' 0000000111111100000 0',
  ' 0000000011111100000 0',
  ' 0000000011111110000 0',
  ' 0000000000001110000 0',
  '  00000000001111111  0',
  '  000000000001111111 0',
  '   00000000000000000 0',
  '    000111111111111  0',
  '     00000001111110  0',
  '       00000000000   1',
];

function renderBinaryGlobe(startX, startY, lineHeight) {
  return BINARY_GLOBE.map((row, idx) => {
    const y = startY + idx * lineHeight;
    const tspans = [...row]
      .map((ch) => {
        if (ch === ' ') return ' ';
        if (ch === '1') return '<tspan fill="#38bdf8" font-weight="600">1</tspan>';
        return '<tspan fill="#30363d">0</tspan>';
      })
      .join('');
    return `<text x="${startX}" y="${y}" font-family="ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace" font-size="11.5" xml:space="preserve">${tspans}</text>`;
  }).join('\n    ');
}

function renderTerminalSvg({
  username,
  name,
  languages,
  motto,
  creatorText,
  viewsText,
}) {
  const title = escapeXml(`${username}@github: ~`);
  const safeUser = escapeXml(`${name} (@${username})`);
  const safeLangs = escapeXml(languages);
  const safeCreator = escapeXml(creatorText);
  const safeViews = escapeXml(viewsText);
  const safeMotto = escapeXml(`"${motto}"`);

  const globeSvg = renderBinaryGlobe(36, 72, 13.5);

  return `<svg xmlns="http://www.w3.org/2000/svg" width="840" height="310" viewBox="0 0 840 310" role="img" aria-label="${title}">
  <defs>
    <linearGradient id="bgGrad" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0%" stop-color="#0d1117"/>
      <stop offset="100%" stop-color="#0b1320"/>
    </linearGradient>
    <style>
      .label { fill: #58a6ff; font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace; font-size: 13.5px; }
      .sep { fill: #6e7681; font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace; font-size: 13.5px; }
      .val { fill: #e6edf3; font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace; font-size: 13.5px; }
      .val-green { fill: #3fb950; font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace; font-size: 13.5px; font-weight: 600; }
      .val-accent { fill: #79c0ff; font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace; font-size: 13.5px; font-weight: 600; }
      .val-motto { fill: #3fb950; font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace; font-size: 13.5px; }
      .cursor { fill: #58a6ff; animation: blink 1.1s steps(2, start) infinite; }
      @keyframes blink { to { opacity: 0; } }
    </style>
  </defs>

  <!-- Terminal Window -->
  <rect x="1" y="1" width="838" height="308" rx="10" fill="url(#bgGrad)" stroke="#30363d" stroke-width="1.2"/>

  <!-- Title Bar -->
  <path d="M1 11C1 5.477 5.477 1 11 1H829C834.523 1 839 5.477 839 11V36H1V11Z" fill="#161b22"/>
  <line x1="1" y1="36" x2="839" y2="36" stroke="#21262d" stroke-width="1"/>
  <circle cx="22" cy="18.5" r="5.5" fill="#ff5f56"/>
  <circle cx="40" cy="18.5" r="5.5" fill="#ffbd2e"/>
  <circle cx="58" cy="18.5" r="5.5" fill="#27c93f"/>
  <text x="420" y="23" text-anchor="middle" fill="#8b949e" font-family="ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace" font-size="12.5">${title}</text>

  <!-- Binary Globe -->
  <g>
    ${globeSvg}
  </g>

  <!-- Vertical Divider -->
  <line x1="278" y1="62" x2="278" y2="276" stroke="#21262d" stroke-width="1"/>

  <!-- Terminal Info -->
  <text x="310" y="96"><tspan class="label">user</tspan><tspan class="sep">      : </tspan><tspan class="val">${safeUser}</tspan></text>
  <text x="310" y="126"><tspan class="label">languages</tspan><tspan class="sep"> : </tspan><tspan class="val">${safeLangs}</tspan></text>
  <text x="310" y="156"><tspan class="label">creator</tspan><tspan class="sep">   : </tspan><tspan class="val-accent">${safeCreator}</tspan></text>
  <text x="310" y="186"><tspan class="label">views</tspan><tspan class="sep">     : </tspan><tspan class="val-green">${safeViews}</tspan></text>
  <text x="310" y="216"><tspan class="label">motto</tspan><tspan class="sep">     : </tspan><tspan class="val-motto">${safeMotto}</tspan></text>

  <!-- Prompt -->
  <text x="310" y="256" font-family="ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace" font-size="14">
    <tspan fill="#3fb950">&gt;</tspan>
  </text>
  <rect class="cursor" x="326" y="244" width="8" height="14" rx="1"/>
</svg>`;
}

module.exports = async function handler(req, res) {
  const query = req.query || {};
  const username = String(query.username || 'rgsekai').trim() || 'rgsekai';
  const name = String(query.name || 'Rinku').trim() || 'Rinku';
  const languages = String(query.languages || 'Kotlin, JavaScript, Rust').trim();
  const motto = String(query.motto || 'Code for fun || Build for all').trim();
  const repo = String(query.repo || `${username}/sekai-tune`).trim();
  const creatorLabel = String(query.creatorLabel || 'Sekai Tune').trim();
  const viewsUrl = String(
    query.viewsUrl || `https://komarev.com/ghpvc/?username=${encodeURIComponent(username)}`
  ).trim();

  const [views, stars] = await Promise.all([
    fetchProfileViews(viewsUrl),
    fetchRepoStars(repo),
  ]);

  const creatorText = stars !== null ? `${creatorLabel} (★ ${stars})` : creatorLabel;
  const viewsText = views !== null ? views : '—';

  const svg = renderTerminalSvg({
    username,
    name,
    languages,
    motto,
    creatorText,
    viewsText,
  });

  res.setHeader('Content-Type', 'image/svg+xml; charset=utf-8');
  res.setHeader('Cache-Control', 'no-store, no-cache, must-revalidate, proxy-revalidate');
  res.setHeader('Pragma', 'no-cache');
  res.setHeader('Expires', '0');
  res.status(200).send(svg);
};
