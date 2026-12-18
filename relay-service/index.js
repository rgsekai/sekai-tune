import express from "express";
import { initializeApp, cert } from "firebase-admin/app";
import { getFirestore } from "firebase-admin/firestore";
import { getMessaging } from "firebase-admin/messaging";

// ==========================================
// 1. Firebase Admin Initialization
// ==========================================
function initFirebase() {
  const serviceAccountEnv = process.env.FIREBASE_SERVICE_ACCOUNT_JSON;
  if (!serviceAccountEnv) {
    console.error("FATAL: FIREBASE_SERVICE_ACCOUNT_JSON environment variable is not set.");
    process.exit(1);
  }

  let serviceAccount;
  try {
    // Try parsing as raw JSON string first
    serviceAccount = JSON.parse(serviceAccountEnv);
  } catch (_err) {
    try {
      // If parsing fails, try Base64 decoding then parsing
      const decoded = Buffer.from(serviceAccountEnv, "base64").toString("utf-8");
      serviceAccount = JSON.parse(decoded);
    } catch (e) {
      console.error("FATAL: Could not parse FIREBASE_SERVICE_ACCOUNT_JSON as JSON or Base64-encoded JSON:", e.message);
      process.exit(1);
    }
  }

  initializeApp({
    credential: cert(serviceAccount),
  });

  console.log("Firebase Admin successfully initialized for project:", serviceAccount.project_id || "default");
}

initFirebase();
const db = getFirestore();
const messaging = getMessaging();

const app = express();
app.use(express.json());

// ==========================================
// 2. Authentication & Rate Limiting
// ==========================================
const RELAY_API_KEY = process.env.RELAY_API_KEY || "";
if (!RELAY_API_KEY) {
  console.warn("WARNING: RELAY_API_KEY environment variable is not set. All authenticated requests will fail!");
}

/**
 * Security Model Note:
 * This service uses a shared API secret (X-Relay-Key) between the Sekai Tune Android client
 * and this relay service to prevent arbitrary third parties from triggering notifications.
 * While a static key embedded in the APK is not a replacement for full per-user OAuth tokens,
 * combined with server-side per-target rate limiting, it provides sufficient protection for
 * this personal-scale deployment.
 */
function requireRelayKey(req, res, next) {
  const clientKey = req.headers["x-relay-key"];
  if (!RELAY_API_KEY || !clientKey || clientKey !== RELAY_API_KEY) {
    return res.status(401).json({ error: "Unauthorized: Invalid or missing X-Relay-Key" });
  }
  next();
}

// In-memory rate limiting: max 10 requests per targetUid per 60 seconds
const rateLimitMap = new Map(); // targetUid -> [timestamps]

function checkRateLimit(targetUid) {
  const now = Date.now();
  const windowMs = 60 * 1000;
  const maxRequests = 10;

  const timestamps = (rateLimitMap.get(targetUid) || []).filter(t => now - t < windowMs);
  if (timestamps.length >= maxRequests) {
    return false;
  }
  timestamps.push(now);
  rateLimitMap.set(targetUid, timestamps);
  return true;
}

// Cleanup rate limit map every 10 minutes
setInterval(() => {
  const now = Date.now();
  for (const [uid, timestamps] of rateLimitMap.entries()) {
    const valid = timestamps.filter(t => now - t < 60 * 1000);
    if (valid.length === 0) {
      rateLimitMap.delete(uid);
    } else {
      rateLimitMap.set(uid, valid);
    }
  }
}, 10 * 60 * 1000);

// ==========================================
// 3. Helper: Fetch Tokens & Dispatch FCM
// ==========================================
async function sendNotificationToUser(targetUid, { title, body, data = {} }) {
  console.log(`[Relay] Fetching FCM tokens from users/${targetUid}/fcmTokens...`);
  const tokensSnapshot = await db
    .collection("users")
    .doc(targetUid)
    .collection("fcmTokens")
    .get();

  if (tokensSnapshot.empty) {
    console.log(`[Relay] No registered FCM tokens found for targetUid: ${targetUid}`);
    return { sentCount: 0, removedCount: 0, warning: "No tokens found for user" };
  }

  const tokenDocs = tokensSnapshot.docs;
  console.log(`[Relay] Found ${tokenDocs.length} FCM token(s) for targetUid: ${targetUid}`);
  tokenDocs.forEach((doc, idx) => {
    const rawToken = doc.data().token || "";
    const truncated = rawToken.length > 14
      ? `${rawToken.substring(0, 7)}...${rawToken.substring(rawToken.length - 7)}`
      : rawToken;
    console.log(`[Relay]   Token #${idx + 1} (docId: ${doc.id}): ${truncated}`);
  });

  const messages = tokenDocs.map(doc => {
    const token = doc.data().token;
    return {
      token,
      // DATA-ONLY payload: No top-level notification object.
      // This ensures message routing is always delivered directly to BuddyMessagingService.onMessageReceived()
      // in both foreground and background, preventing duplicate OS notifications while the app is active.
      data: {
        title,
        body,
        ...data,
      },
      android: {
        priority: "high",
      },
    };
  });

  console.log(`[Relay] Dispatching data-only FCM payload via messaging.sendEach (${messages.length} message(s))...`);
  const response = await messaging.sendEach(messages);
  let sentCount = 0;
  const deadDocIds = [];

  response.responses.forEach((resp, idx) => {
    if (resp.success) {
      sentCount++;
      console.log(`[Relay]   Message #${idx + 1} sent successfully. MessageId: ${resp.messageId}`);
    } else {
      const errCode = resp.error?.code;
      const errMsg = resp.error?.message;
      console.warn(`[Relay]   Message #${idx + 1} FAILED (docId: ${tokenDocs[idx].id}): [${errCode}] ${errMsg}`);
      if (
        errCode === "messaging/registration-token-not-registered" ||
        errCode === "messaging/invalid-registration-token"
      ) {
        deadDocIds.push(tokenDocs[idx].id);
      }
    }
  });

  // Clean up stale tokens asynchronously
  if (deadDocIds.length > 0) {
    console.log(`[Relay] Cleaning up ${deadDocIds.length} invalid FCM tokens for user ${targetUid}`);
    const batch = db.batch();
    deadDocIds.forEach(id => {
      const ref = db.collection("users").doc(targetUid).collection("fcmTokens").doc(id);
      batch.delete(ref);
    });
    batch.commit().catch(err => console.error("[Relay] Error pruning dead tokens:", err));
  }

  return { sentCount, totalCount: messages.length, removedCount: deadDocIds.length };
}

// ==========================================
// 4. API Endpoints
// ==========================================

// Health check
app.get("/", (req, res) => {
  res.json({
    status: "ok",
    service: "sekai-tune-relay-service",
    timestamp: new Date().toISOString(),
  });
});

// Notify: New Buddy Request
app.post("/notify/buddy-request", requireRelayKey, async (req, res) => {
  try {
    const { targetUid, fromDisplayName } = req.body || {};
    if (!targetUid || typeof targetUid !== "string") {
      return res.status(400).json({ error: "Missing or invalid targetUid" });
    }

    if (!checkRateLimit(targetUid)) {
      return res.status(429).json({ error: "Too many notifications sent to this recipient. Please try again later." });
    }

    const senderName = fromDisplayName && typeof fromDisplayName === "string" ? fromDisplayName.trim() : null;
    const bodyText = senderName ? `${senderName} sent you a buddy request` : "You have a new buddy request";

    console.log(`[Relay] Sending buddy request push to targetUid: ${targetUid} from: ${senderName}`);
    const result = await sendNotificationToUser(targetUid, {
      title: "Sekai Tune",
      body: bodyText,
      data: {
        type: "buddy_request",
        fromDisplayName: senderName || "",
      },
    });

    res.json({ success: true, ...result });
  } catch (err) {
    console.error("[Relay] Error in /notify/buddy-request:", err);
    res.status(500).json({ error: "Internal server error", message: err.message });
  }
});

// Notify: Together Online Session Invite
app.post("/notify/invite", requireRelayKey, async (req, res) => {
  try {
    const { targetUid, hostDisplayName, sessionCode } = req.body || {};
    if (!targetUid || typeof targetUid !== "string") {
      return res.status(400).json({ error: "Missing or invalid targetUid" });
    }

    if (!checkRateLimit(targetUid)) {
      return res.status(429).json({ error: "Too many notifications sent to this recipient. Please try again later." });
    }

    const hostName = (hostDisplayName && typeof hostDisplayName === "string" && hostDisplayName.trim()) || "A buddy";
    const code = (sessionCode && typeof sessionCode === "string") ? sessionCode.trim() : "";

    console.log(`[Relay] Sending session invite push from '${hostName}' to targetUid: ${targetUid}`);
    const result = await sendNotificationToUser(targetUid, {
      title: "Together Online",
      body: `${hostName} invited you to a Together session`,
      data: {
        type: "together_invite",
        hostDisplayName: hostName,
        sessionCode: code,
      },
    });

    res.json({ success: true, ...result });
  } catch (err) {
    console.error("[Relay] Error in /notify/invite:", err);
    res.status(500).json({ error: "Internal server error", message: err.message });
  }
});

// ==========================================
// 5. GitHub Profile Now Playing (SVG Card)
// ==========================================
const OWNER_UID = (process.env.OWNER_UID || "TwDPVPNcw8bxwq1De8s2MlE5ETi1").trim();
const NOW_PLAYING_DAILY_BUDGET = Math.max(100, Number(process.env.NOW_PLAYING_DAILY_BUDGET) || 12000);

const nowPlayingRateLimitMap = new Map();
const nowPlayingLastWriteMap = new Map(); // uid -> last write timestamp (for percentage cooldowns)
let quotaDayKey = "";
let dailyNonOwnerWrites = 0;
let dailyOwnerWrites = 0;
let cacheHits = 0;
let cacheMisses = 0;
let svgRequests = 0;
let jsonRequests = 0;

function getPacificDayKey() {
  return new Intl.DateTimeFormat("en-CA", { timeZone: "America/Los_Angeles" }).format(new Date());
}

function resetDailyQuotaIfNeeded() {
  const today = getPacificDayKey();
  if (today !== quotaDayKey) {
    quotaDayKey = today;
    dailyNonOwnerWrites = 0;
    dailyOwnerWrites = 0;
    cacheHits = 0;
    cacheMisses = 0;
    svgRequests = 0;
    jsonRequests = 0;
    nowPlayingLastWriteMap.clear();
  }
}

function getQuotaSnapshot(uid) {
  if (uid && uid === OWNER_UID) {
    return { tier: "unlimited", usedPercent: 0, cooldownSec: 0, retryAfterSec: 0, isOwner: true };
  }
  resetDailyQuotaIfNeeded();
  const ratio = dailyNonOwnerWrites / NOW_PLAYING_DAILY_BUDGET;
  const usedPercent = Math.min(100, Math.round(ratio * 100));
  const now = Date.now();
  const lastWrite = uid ? (nowPlayingLastWriteMap.get(uid) || 0) : 0;

  let tier = "open";
  let cooldownSec = 0;
  if (ratio >= 1) {
    tier = "limit_reached";
  } else if (ratio >= 0.9) {
    tier = "cooldown_5m";
    cooldownSec = 300;
  } else if (ratio >= 0.7) {
    tier = "cooldown_2m";
    cooldownSec = 120;
  }

  let retryAfterSec = 0;
  if (cooldownSec > 0 && lastWrite > 0 && (now - lastWrite) < cooldownSec * 1000) {
    retryAfterSec = Math.ceil((cooldownSec * 1000 - (now - lastWrite)) / 1000);
  }

  return { tier, usedPercent, cooldownSec, retryAfterSec, isOwner: false };
}

function checkPercentageQuota(uid) {
  if (uid === OWNER_UID) {
    return { allowed: true, isOwner: true };
  }
  resetDailyQuotaIfNeeded();
  const ratio = dailyNonOwnerWrites / NOW_PLAYING_DAILY_BUDGET;
  if (ratio >= 1) {
    return { allowed: false, status: 429, error: "Daily Now Playing quota reached. Resets at midnight PT." };
  }

  const now = Date.now();
  const lastWrite = nowPlayingLastWriteMap.get(uid) || 0;
  let cooldownMs = 0;
  if (ratio >= 0.9) {
    cooldownMs = 5 * 60 * 1000;
  } else if (ratio >= 0.7) {
    cooldownMs = 2 * 60 * 1000;
  }

  if (cooldownMs > 0 && (now - lastWrite) < cooldownMs) {
    const retryAfterSec = Math.ceil((cooldownMs - (now - lastWrite)) / 1000);
    return {
      allowed: false,
      status: 429,
      error: `High usage mode (${Math.round(ratio * 100)}% of daily budget). Try again in ${retryAfterSec}s.`,
    };
  }
  return { allowed: true, isOwner: false };
}

function recordNonOwnerWrite(uid) {
  resetDailyQuotaIfNeeded();
  dailyNonOwnerWrites += 1;
  nowPlayingLastWriteMap.set(uid, Date.now());
}

function checkNowPlayingRateLimit(uid) {
  const now = Date.now();
  const windowMs = 60 * 1000;
  const maxRequests = 30;
  const timestamps = (nowPlayingRateLimitMap.get(uid) || []).filter(t => now - t < windowMs);
  if (timestamps.length >= maxRequests) {
    return false;
  }
  timestamps.push(now);
  nowPlayingRateLimitMap.set(uid, timestamps);
  return true;
}

function escapeXml(value) {
  return String(value ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

function truncateText(value, maxLength) {
  const str = String(value ?? "").trim();
  if (str.length <= maxLength) return str;
  return `${str.slice(0, maxLength - 1).trimEnd()}…`;
}

async function fetchArtworkDataUri(url) {
  if (!url || typeof url !== "string") return null;
  const trimmed = url.trim();
  if (!trimmed.startsWith("https://") && !trimmed.startsWith("http://")) return null;

  try {
    const resp = await fetch(trimmed, {
      signal: AbortSignal.timeout(2500),
      headers: { "User-Agent": "SekaiTune-Relay/1.0" },
    });
    if (!resp.ok) return null;

    const contentType = (resp.headers.get("content-type") || "image/jpeg").split(";")[0].trim();
    if (!contentType.startsWith("image/")) return null;

    const arrayBuffer = await resp.arrayBuffer();
    if (arrayBuffer.byteLength === 0 || arrayBuffer.byteLength > 1024 * 1024) return null;

    const base64 = Buffer.from(arrayBuffer).toString("base64");
    return `data:${contentType};base64,${base64}`;
  } catch (_err) {
    return null;
  }
}

function renderNowPlayingSvg({ data, artworkDataUri, theme = "dark" }) {
  const isLight = theme === "light";
  const bg = isLight ? "#ffffff" : "#0d1117";
  const cardBorder = isLight ? "#d0d7de" : "#30363d";
  const titleColor = isLight ? "#1f2328" : "#f0f6fc";
  const subtitleColor = isLight ? "#656d76" : "#8b949e";
  const mutedColor = isLight ? "#8c959f" : "#6e7681";
  const artBg = isLight ? "#f6f8fa" : "#161b22";
  const accentColor = "#1db954";
  const idleAccent = isLight ? "#656d76" : "#8b949e";

  const hasTrack = Boolean(data && data.title);
  const isStale = !data || !data.updatedAt || (Date.now() - Number(data.updatedAt)) > 15 * 60 * 1000;
  const isPlaying = Boolean(hasTrack && data.isPlaying === true && !isStale);

  const statusText = !hasTrack
    ? "SEKAI TUNE"
    : isPlaying
      ? "NOW PLAYING"
      : "LAST PLAYED";

  const titleText = escapeXml(truncateText(hasTrack ? data.title : "Nothing played yet", 32));
  const artistLine = hasTrack
    ? [data.artist, data.album].filter(v => typeof v === "string" && v.trim().length > 0).join(" • ")
    : "Play a track in Sekai Tune to update";
  const subtitleText = escapeXml(truncateText(artistLine, 42));

  const artworkBlock = artworkDataUri
    ? `<clipPath id="artClip"><rect x="18" y="22" width="84" height="84" rx="12" ry="12"/></clipPath>
       <image href="${artworkDataUri}" x="18" y="22" width="84" height="84" preserveAspectRatio="xMidYMid slice" clip-path="url(#artClip)"/>
       <rect x="18" y="22" width="84" height="84" rx="12" ry="12" fill="none" stroke="${cardBorder}" stroke-width="1"/>`
    : `<rect x="18" y="22" width="84" height="84" rx="12" ry="12" fill="${artBg}" stroke="${cardBorder}" stroke-width="1"/>
       <path d="M68 42v24.5a6.5 6.5 0 1 1-3-5.48V49.2l-14 3.5v17.8a6.5 6.5 0 1 1-3-5.48V46.5a2 2 0 0 1 1.51-1.94l16-4A2 2 0 0 1 68 42Z" fill="${subtitleColor}"/>`;

  const equalizerBlock = isPlaying
    ? `<g transform="translate(118, 28)">
         <rect x="0" y="4" width="2.5" height="8" rx="1" fill="${accentColor}">
           <animate attributeName="height" values="4;11;5;10;4" dur="0.9s" repeatCount="indefinite"/>
           <animate attributeName="y" values="8;1;7;2;8" dur="0.9s" repeatCount="indefinite"/>
         </rect>
         <rect x="4.5" y="2" width="2.5" height="10" rx="1" fill="${accentColor}">
           <animate attributeName="height" values="10;4;11;5;10" dur="0.75s" repeatCount="indefinite"/>
           <animate attributeName="y" values="2;8;1;7;2" dur="0.75s" repeatCount="indefinite"/>
         </rect>
         <rect x="9" y="5" width="2.5" height="7" rx="1" fill="${accentColor}">
           <animate attributeName="height" values="6;11;4;9;6" dur="1.05s" repeatCount="indefinite"/>
           <animate attributeName="y" values="6;1;8;3;6" dur="1.05s" repeatCount="indefinite"/>
         </rect>
       </g>`
    : `<circle cx="122" cy="34" r="3.5" fill="${idleAccent}"/>`;

  const statusX = isPlaying ? 135 : 131;
  const statusColor = isPlaying ? accentColor : idleAccent;

  return `<svg xmlns="http://www.w3.org/2000/svg" width="480" height="128" viewBox="0 0 480 128" role="img" aria-label="${titleText} - ${subtitleText}">
  <rect x="0.5" y="0.5" width="479" height="127" rx="16" ry="16" fill="${bg}" stroke="${cardBorder}" stroke-width="1"/>
  ${artworkBlock}
  ${equalizerBlock}
  <text x="${statusX}" y="38" font-family="-apple-system, BlinkMacSystemFont, 'Segoe UI', Helvetica, Arial, sans-serif" font-size="11" font-weight="700" letter-spacing="0.8" fill="${statusColor}">${statusText}</text>
  <text x="118" y="66" font-family="-apple-system, BlinkMacSystemFont, 'Segoe UI', Helvetica, Arial, sans-serif" font-size="18" font-weight="700" fill="${titleColor}">${titleText}</text>
  <text x="118" y="90" font-family="-apple-system, BlinkMacSystemFont, 'Segoe UI', Helvetica, Arial, sans-serif" font-size="13.5" font-weight="400" fill="${subtitleColor}">${subtitleText}</text>
  <text x="462" y="112" text-anchor="end" font-family="-apple-system, BlinkMacSystemFont, 'Segoe UI', Helvetica, Arial, sans-serif" font-size="10.5" font-weight="600" fill="${mutedColor}">Sekai Tune</text>
</svg>`;
}

// In-memory cache for GitHub Now Playing (reduces Firestore reads during live polling)
const nowPlayingCache = new Map(); // uid -> { data: object|null, cachedAt: number }
const NOW_PLAYING_CACHE_TTL_MS = 5 * 60 * 1000;
const NOW_PLAYING_MISS_TTL_MS = 60 * 1000;
const NOW_PLAYING_CACHE_MAX = 1000;

function setNowPlayingCache(uid, data) {
  if (nowPlayingCache.size >= NOW_PLAYING_CACHE_MAX && !nowPlayingCache.has(uid)) {
    const oldestKey = nowPlayingCache.keys().next().value;
    if (oldestKey !== undefined) nowPlayingCache.delete(oldestKey);
  }
  nowPlayingCache.set(uid, { data, cachedAt: Date.now() });
}

async function getNowPlayingData(uid) {
  resetDailyQuotaIfNeeded();
  const cached = nowPlayingCache.get(uid);
  if (cached) {
    const ttl = cached.data ? NOW_PLAYING_CACHE_TTL_MS : NOW_PLAYING_MISS_TTL_MS;
    if ((Date.now() - cached.cachedAt) < ttl) {
      cacheHits += 1;
      return cached.data;
    }
  }
  cacheMisses += 1;
  const docSnap = await db.collection("github_now_playing").doc(uid).get();
  const data = docSnap.exists ? (docSnap.data() || null) : null;
  setNowPlayingCache(uid, data);
  return data;
}

// Update Now Playing state for GitHub Profile card
app.post("/now-playing", requireRelayKey, async (req, res) => {
  try {
    const { uid, title, artist, album, artworkUrl, durationSec, isPlaying } = req.body || {};
    if (!uid || typeof uid !== "string" || !/^[a-zA-Z0-9_-]{1,128}$/.test(uid.trim())) {
      return res.status(400).json({ error: "Missing or invalid uid" });
    }
    const cleanUid = uid.trim();
    const isOwner = cleanUid === OWNER_UID;
    if (!isOwner && !checkNowPlayingRateLimit(cleanUid)) {
      return res.status(429).json({ error: "Rate limit exceeded for now-playing updates" });
    }
    const quota = checkPercentageQuota(cleanUid);
    if (!quota.allowed) {
      return res.status(quota.status).json({ error: quota.error, quota: getQuotaSnapshot(cleanUid) });
    }
    if (!title || typeof title !== "string" || !title.trim()) {
      return res.status(400).json({ error: "Missing or invalid title" });
    }

    const payload = {
      uid: cleanUid,
      title: title.trim().slice(0, 200),
      artist: typeof artist === "string" ? artist.trim().slice(0, 200) : "",
      album: typeof album === "string" ? album.trim().slice(0, 200) : "",
      artworkUrl: typeof artworkUrl === "string" ? artworkUrl.trim().slice(0, 1000) : "",
      durationSec: Number.isFinite(Number(durationSec)) ? Math.max(0, Math.round(Number(durationSec))) : 0,
      isPlaying: Boolean(isPlaying),
      updatedAt: Date.now(),
    };

    await db.collection("github_now_playing").doc(cleanUid).set(payload, { merge: true });
    if (isOwner) {
      resetDailyQuotaIfNeeded();
      dailyOwnerWrites += 1;
    } else {
      recordNonOwnerWrite(cleanUid);
    }
    setNowPlayingCache(cleanUid, payload);
    res.json({ success: true, quota: getQuotaSnapshot(cleanUid) });
  } catch (err) {
    console.error("[Relay] Error in POST /now-playing:", err);
    res.status(500).json({ error: "Internal server error", message: err.message });
  }
});

// Return current daily quota status for the Android settings UI (0 Firestore reads)
app.get("/now-playing-status", requireRelayKey, (req, res) => {
  const rawUid = typeof req.query.uid === "string" ? req.query.uid.trim() : "";
  res.json({ quota: getQuotaSnapshot(rawUid) });
});

// Owner-only aggregate relay stats (0 Firestore reads, never exposes any user UIDs)
app.get("/owner-stats", requireRelayKey, (req, res) => {
  const rawUid = typeof req.query.uid === "string" ? req.query.uid.trim() : "";
  if (!rawUid || rawUid !== OWNER_UID) {
    return res.status(403).json({ error: "Forbidden" });
  }
  resetDailyQuotaIfNeeded();
  const usedPercent = Math.min(100, Math.round((dailyNonOwnerWrites / NOW_PLAYING_DAILY_BUDGET) * 100));
  res.json({
    dayKey: quotaDayKey,
    dailyNonOwnerWrites,
    dailyBudget: NOW_PLAYING_DAILY_BUDGET,
    usedPercent,
    dailyOwnerWrites,
    cacheHits,
    cacheMisses,
    cacheEntries: nowPlayingCache.size,
    svgRequests,
    jsonRequests,
    uptimeMinutes: Math.floor(process.uptime() / 60),
  });
});

// Return JSON playback state for website/client widgets (with CORS)
app.get("/now-playing/:uid.json", async (req, res) => {
  try {
    const rawUid = (req.params.uid || "").trim();
    if (!rawUid || !/^[a-zA-Z0-9_-]{1,128}$/.test(rawUid)) {
      return res.status(400).set("Access-Control-Allow-Origin", "*").json({ error: "Invalid uid" });
    }

    resetDailyQuotaIfNeeded();
    jsonRequests += 1;
    const data = await getNowPlayingData(rawUid);
    res.set({
      "Access-Control-Allow-Origin": "*",
      "Cache-Control": "no-cache, no-store, must-revalidate, max-age=0",
      "Pragma": "no-cache",
      "Expires": "0",
    });

    if (!data) {
      return res.status(404).json({ error: "Not found" });
    }
    const updatedAt = Number(data.updatedAt) || 0;
    const isStale = !updatedAt || (Date.now() - updatedAt) > 15 * 60 * 1000;
    const activelyPlaying = Boolean(data.title && data.isPlaying === true && !isStale);

    res.json({
      uid: rawUid,
      title: data.title || "",
      artist: data.artist || "",
      album: data.album || "",
      artworkUrl: data.artworkUrl || "",
      durationSec: Number(data.durationSec) || 0,
      isPlaying: Boolean(data.isPlaying),
      activelyPlaying,
      updatedAt,
    });
  } catch (err) {
    console.error("[Relay] Error in GET /now-playing/:uid.json:", err);
    res.status(500).set("Access-Control-Allow-Origin", "*").json({ error: "Internal server error" });
  }
});

// Render dynamic SVG card for GitHub Profile README
app.get("/now-playing/:uid", async (req, res) => {
  try {
    const rawUid = (req.params.uid || "").replace(/\.svg$/i, "").trim();
    if (!rawUid || !/^[a-zA-Z0-9_-]{1,128}$/.test(rawUid)) {
      return res.status(400).send("Invalid uid");
    }

    const theme = req.query.theme === "light" ? "light" : "dark";
    resetDailyQuotaIfNeeded();
    svgRequests += 1;
    const data = await getNowPlayingData(rawUid);
    const artworkDataUri = data?.artworkUrl ? await fetchArtworkDataUri(data.artworkUrl) : null;
    const svg = renderNowPlayingSvg({ data, artworkDataUri, theme });

    res.set({
      "Content-Type": "image/svg+xml; charset=utf-8",
      "Cache-Control": "no-cache, no-store, must-revalidate, max-age=0",
      "Pragma": "no-cache",
      "Expires": "0",
    });
    res.status(200).send(svg);
  } catch (err) {
    console.error("[Relay] Error in GET /now-playing/:uid:", err);
    res.status(500).send("Internal server error");
  }
});

// Start Server
const PORT = process.env.PORT || 3000;
app.listen(PORT, () => {
  console.log(`Sekai Tune Relay Service running on port ${PORT}`);
});
