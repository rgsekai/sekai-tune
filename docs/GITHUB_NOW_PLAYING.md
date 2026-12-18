# Sekai Tune Live Now Playing Guide (GitHub, Notion, Web & Self-Hosted)

Display what you are currently listening to (or your last played track) across **GitHub**, **Notion**, **personal websites / OBS overlays**, and **your own self-hosted server** — no GitHub OAuth or passwords required.

---

## ✨ What It Shows

- **While playing:** Displays **NOW PLAYING** with animated equalizer bars, album artwork, track title, artist, and album.
- **When paused or idle:** Automatically switches to **LAST PLAYED** so your profile or page always looks clean.
- **Themes:** Supports both **Dark** (`?theme=dark`, default) and **Light** (`?theme=light`).

---

## 🚀 Step 1: Enable in Sekai Tune

1. Open **Sekai Tune** on your phone.
2. Go to **Settings → Account → GitHub Profile**.
3. Turn on **Share Now Playing to GitHub**.
4. *(Optional)* Toggle **Light card theme** if you prefer a light background.
5. *(Optional)* **Sign in with Google** in the **Permanent ID (Optional)** card if you want one permanent Firebase UID that keeps working across uninstalls/reinstalls. Without signing in, Sekai Tune uses a device-local `st_...` ID (which is also included in **Backup and restore**).

---

## 📌 Step 2: Embed Anywhere

### 1. GitHub Profile `README.md` (SVG)
1. Tap **Copy Markdown** in Sekai Tune.
2. Paste it into your GitHub profile repository (`<username>/<username>/README.md`):
   ```markdown
   ![Sekai Tune Now Playing](https://sekai-tune.onrender.com/now-playing/YOUR_ID.svg?theme=dark)
   ```

### 2. Notion (Live Auto-Updating Card)
Notion's `/image` block caches images aggressively, so use Notion's **`/embed`** block for live updates every 6 seconds:
1. In Notion, type `/embed` and press **Enter**.
2. Paste one of these URLs (replace `YOUR_ID` with your ID from Sekai Tune):
   - **Dark theme:** `https://sekaitune.vercel.app/card.html?id=YOUR_ID&theme=dark`
   - **Light theme:** `https://sekaitune.vercel.app/card.html?id=YOUR_ID&theme=light`
3. Click **Embed link** and resize the block.

### 3. Websites, Portfolios & Shareable Full-Screen Player
- **Live Full-Screen Phone Player:** Open or iframe `https://sekaitune.vercel.app/?id=YOUR_ID`
- **Live JSON API (CORS-enabled):** Fetch `https://sekai-tune.onrender.com/now-playing/YOUR_ID.json` from any website, custom startpage, or OBS Browser Source overlay.
  ```json
  {
    "uid": "YOUR_ID",
    "title": "Track Title",
    "artist": "Artist Name",
    "album": "Album Name",
    "artworkUrl": "https://...",
    "durationSec": 215,
    "isPlaying": true,
    "activelyPlaying": true,
    "updatedAt": 1734450000000
  }
  ```

---

## 🛠️ Step 3 (Optional): Self-Host Your Own Service (What, Why, Where & How)

Want 100% control over your own server and quotas without compiling a custom APK? You have **two ways** to self-host:

### Option A: Deploy `relay-service/` from this repo (Recommended)
- **What you need:** Your own free **Render** account + your own free **Firebase** project (you cannot use Sekai Tune's Firebase because `FIREBASE_SERVICE_ACCOUNT_JSON` is private).
- **Why Firebase is needed here:** `relay-service/index.js` stores `github_now_playing/{uid}` in Cloud Firestore so your last-played track is not lost when Render's free tier sleeps after 15 minutes of inactivity.
- **Where & How:** Follow [`relay-service/README.md`](../relay-service/README.md) to deploy `relay-service/` on Render with `RELAY_API_KEY` and your own `FIREBASE_SERVICE_ACCOUNT_JSON`.

### Option B: Build a Firebase-Free Custom Server (No Firebase Needed)
- **What you need:** Any Node/Express server, VPS, Vercel function, or Cloudflare Worker + KV/SQLite/JSON storage.
- **Why it works:** Sekai Tune simply sends a standard HTTPS `POST /now-playing` JSON request to whatever base URL you enter, so you don't need Firebase at all if your own server stores the latest track itself.
- **How:** Implement `POST /now-playing` (to save the track) and `GET /now-playing/:uid.svg` (and optionally `GET /now-playing/:uid.json` with CORS) on your server.

### Connect Your Custom Server in Sekai Tune
1. Open **Settings → Account → GitHub Profile** in Sekai Tune.
2. Scroll to **Custom Self-Hosted Service** and turn on **Use custom server**.
3. Enter your **Server Base URL** (`https://...`) and optional **`X-Relay-Key`**, then tap **Save Custom Server**.
4. **Copy Markdown** and **Copy SVG URL** will automatically use your custom server URL.

### `POST /now-playing` JSON Payload
```json
{
  "uid": "your_profile_id",
  "title": "Track Title",
  "artist": "Artist Name",
  "album": "Album Name",
  "artworkUrl": "https://...",
  "durationSec": 215,
  "isPlaying": true
}
```

---

## 🔒 How Sekai Tune Keeps You Safe

- **Off by default:** Nothing is shared until you explicitly enable **Share Now Playing to GitHub**.
- **No GitHub credentials:** Sekai Tune never asks for your GitHub username, password, or OAuth token.
- **Minimal metadata only:** When using the shared service, only your profile ID and current/last track metadata (`title`, `artist`, `album`, `artworkUrl`, `durationSec`, `isPlaying`, `updatedAt`) are stored in Firestore (`github_now_playing/{uid}`).
- **Custom servers stay 100% private:** Your custom Server Base URL and `X-Relay-Key` are stored **only on your device** in Android DataStore — they are never sent to Sekai Tune's servers, and all playback updates go directly from your phone to your own server.
- **Safe Backups:** Sensitive keys (`github_now_playing_custom_api_key`, `firebase_google_email`) are classified under `ACCOUNT_PREF_KEYS` so they are excluded when you create a settings-only backup to share with others.

See [`PRIVACY.md`](../PRIVACY.md) for full details.
