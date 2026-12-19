// Vercel Serverless Function (CommonJS) that proxies streak-stats.demolab.com
// and adds continuous circular ring-fill + number count-up animations with a 25s hold.

async function fetchWithTimeout(url, timeoutMs = 4500) {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);
  try {
    return await fetch(url, {
      headers: {
        "User-Agent": "sekaitune-streak-card/1.0",
        Accept: "image/svg+xml,text/plain,*/*",
      },
      signal: controller.signal,
    });
  } finally {
    clearTimeout(timer);
  }
}

function buildSteppedCounter(idPrefix, targetVal, x, y, attrs) {
  const steps = Math.min(8, Math.max(2, targetVal));
  const values = [];
  for (let i = 0; i <= steps; i++) {
    values.push(Math.round((targetVal * i) / steps));
  }
  const unique = [...new Set(values)];
  const n = unique.length;
  // 29s total cycle: 0..2s count up (0%..6.9%), 2s..27s hold (25s), 27s..29s reset
  const upEnd = 6.9;
  const holdEnd = 93.1;
  let css = "";
  let texts = "";

  unique.forEach((val, idx) => {
    const cls = `${idPrefix}_s${idx}`;
    if (idx < n - 1) {
      const startPct = ((upEnd * idx) / (n - 1)).toFixed(2);
      const endPct = ((upEnd * (idx + 1)) / (n - 1)).toFixed(2);
      const s1 = Math.max(0, Number(startPct) - 0.01).toFixed(2);
      const e1 = (Number(endPct) + 0.01).toFixed(2);
      css += `
@keyframes ${cls} {
  0%, ${s1}% { opacity: 0; }
  ${startPct}%, ${endPct}% { opacity: 1; }
  ${e1}%, 100% { opacity: 0; }
}
.${cls} { opacity: 0; animation: ${cls} 29s linear infinite; }`;
    } else {
      const startPct = ((upEnd * (n - 2)) / (n - 1)).toFixed(2);
      const s1 = Math.max(0, Number(startPct) - 0.01).toFixed(2);
      css += `
@keyframes ${cls} {
  0%, ${s1}% { opacity: 0; }
  ${upEnd.toFixed(2)}%, ${holdEnd.toFixed(2)}% { opacity: 1; }
  97%, 100% { opacity: 0; }
}
.${cls} { opacity: 0; animation: ${cls} 29s linear infinite; }`;
    }
    texts += `<text x='${x}' y='${y}' ${attrs} class='${cls}'>${val}</text>`;
  });

  return { css, texts };
}

function animateStreakSvg(svg) {
  let css = `
@keyframes streakRingLoop {
  0% { stroke-dashoffset: 252; opacity: 0.4; }
  7% { stroke-dashoffset: 0; opacity: 1; }
  93% { stroke-dashoffset: 0; opacity: 1; }
  100% { stroke-dashoffset: 252; opacity: 0.4; }
}
.streak-ring-loop {
  stroke-dasharray: 252;
  transform-box: fill-box;
  transform-origin: center;
  transform: rotate(-90deg);
  animation: streakRingLoop 29s cubic-bezier(0.22, 1, 0.36, 1) infinite;
}
`;

  // Animate the center streak ring
  let out = svg.replace(
    /(<circle[^>]*stroke='#1F6FEB'[^>]*)(style='[^']*')([^>]*>)/,
    "$1class='streak-ring-loop'$3"
  );

  // Replace static numbers (Total Contributions, Current Streak, Longest Streak) with stepped counters
  let counterIdx = 0;
  out = out.replace(
    /<text([^>]*font-size='28px'[^>]*)>\s*(\d+)\s*<\/text>/g,
    (full, attrs, numStr) => {
      const target = parseInt(numStr, 10);
      if (!Number.isFinite(target) || target <= 0) return full;
      const cleanAttrs = attrs
        .replace(/(?<![\w-])style='[^']*'/g, "")
        .replace(/(?<![\w-])class='[^']*'/g, "")
        .replace(/(?<![\w-])x='[^']*'/g, "")
        .replace(/(?<![\w-])y='[^']*'/g, "")
        .trim();
      const xMatch = attrs.match(/(?<![\w-])x='([^']*)'/);
      const yMatch = attrs.match(/(?<![\w-])y='([^']*)'/);
      const x = xMatch ? xMatch[1] : "0";
      const y = yMatch ? yMatch[1] : "32";
      const { css: cCss, texts } = buildSteppedCounter(
        `st${counterIdx++}`,
        target,
        x,
        y,
        cleanAttrs
      );
      css += cCss;
      return texts;
    }
  );

  if (out.includes("</style>")) {
    out = out.replace("</style>", `${css}\n</style>`);
  } else {
    out = out.replace(/(<svg[^>]*>)/, `$1<style>${css}</style>`);
  }
  return out;
}

module.exports = async function handler(req, res) {
  const query = req.query || {};
  const user = String(query.user || "rgsekai").trim() || "rgsekai";
  const theme = String(query.theme || "github-dark-blue").trim();
  const background = String(query.background || "0d1117").trim();

  const upstreamUrl =
    `https://streak-stats.demolab.com?user=${encodeURIComponent(user)}` +
    `&theme=${encodeURIComponent(theme)}&hide_border=true&background=${encodeURIComponent(background)}`;

  try {
    const upstream = await fetchWithTimeout(upstreamUrl, 5000);
    if (!upstream.ok) {
      res.status(upstream.status).send("Failed to fetch streak card");
      return;
    }
    const rawSvg = await upstream.text();
    const animatedSvg = animateStreakSvg(rawSvg);
    res.setHeader("Content-Type", "image/svg+xml; charset=utf-8");
    res.setHeader("Cache-Control", "public, max-age=300, s-maxage=300");
    res.status(200).send(animatedSvg);
  } catch (e) {
    res.status(502).send("Upstream streak card error");
  }
};
