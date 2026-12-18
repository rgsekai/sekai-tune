# GitHub Profile Now Playing Guide

Display what you are currently listening to (or your last played track) on your GitHub profile `README.md` with a live, dynamic **Sekai Tune** SVG card — no GitHub login or OAuth required.

---

## ✨ What It Shows

- **While playing:** Displays **NOW PLAYING** with animated equalizer bars, album artwork, track title, artist, and album.
- **When paused or idle:** Automatically switches to **LAST PLAYED** so your profile always looks clean.
- **Themes:** Supports both **Dark** (`?theme=dark`, default) and **Light** (`?theme=light`) GitHub themes.

---

## 🚀 How to Set It Up

### 1. Enable it in Sekai Tune
1. Open **Sekai Tune** on your phone.
2. Go to **Settings → Account → GitHub Profile**.
3. Turn on **Share Now Playing to GitHub**.
4. *(Optional)* Toggle **Light card theme** if you prefer a light background.

### 2. Copy your Markdown
1. On the same screen, tap **Copy Markdown**.
2. It copies a snippet like:
   ```markdown
   ![Sekai Tune Now Playing](https://sekai-tune.onrender.com/now-playing/YOUR_ID.svg?theme=dark)
   ```

### 3. Add it to your GitHub Profile `README.md`
1. Open your GitHub profile repository (`https://github.com/<your-username>/<your-username>`).
   > Don't have one yet? Create a new public repository with the exact same name as your GitHub username and add a `README.md` file.
2. Edit `README.md`, paste the copied Markdown wherever you want the card to appear, and commit your changes.

Play any track in Sekai Tune and refresh your GitHub profile!

---

## 🎨 Customization

You can switch themes anytime by changing the `?theme=` query parameter in the URL:

- Dark theme: `?theme=dark`
- Light theme: `?theme=light`

---

## ℹ️ Good to Know

- **First-load delay (cold start):** If the relay service on Render has been idle, the very first load after ~15 minutes of inactivity can take 30–50 seconds while the server wakes up.
- **Image caching:** GitHub proxies README images through `camo.githubusercontent.com`. The card sends `Cache-Control: no-cache, no-store, must-revalidate, max-age=0` headers so GitHub refreshes it on profile visits.
- **Self-built APKs:** Official releases come preconfigured. If you compile Sekai Tune from source yourself, set `RELAY_SERVICE_URL` and `RELAY_SERVICE_API_KEY` in `local.properties` (see [`relay-service/README.md`](../relay-service/README.md)).

---

## 🛠️ Self-Hosting Your Own Service (No Shared Limits)

Want 100% control over your own server and quotas without compiling a custom APK?

1. Deploy [`relay-service/`](../relay-service/README.md) on your own free Render, Railway, or VPS account (or build your own server implementing `POST /now-playing` and `GET /now-playing/:uid.svg`).
2. In Sekai Tune, open **Settings → Account → GitHub Profile**.
3. Scroll to **Custom Self-Hosted Service**, turn on **Use custom server**, enter your **Server Base URL** and optional **`X-Relay-Key`**, and tap **Save Custom Server**.
4. **Copy Markdown** will automatically use your custom server URL.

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

## 🔒 Privacy

This feature is **off by default**. When enabled, only your generated profile ID (or Firebase UID) and current/last track metadata (title, artist, album, cover art URL, duration, play state, and timestamp) are stored so the SVG card can be rendered. No GitHub username, token, email, or password is ever collected. See [`PRIVACY.md`](../PRIVACY.md) for full details.
