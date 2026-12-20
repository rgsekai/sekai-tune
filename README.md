<div align="center">

  <img src="docs/assets/hero-banner.svg" width="100%" alt="Sekai Tune — Open-Source YouTube Music Client">

  <p>
    <strong>Sekai Tune is an open-source, privacy-focused YouTube Music client for Android built with Jetpack Compose and Material 3 design.</strong>
  </p>

  ![Sekai Tune Now Playing](https://sekainest.sekainest.workers.dev/now-playing/TwDPVPNcw8bxwq1De8s2MlE5ETi1.svg?theme=dark)
  <br />
  <sub>Show your live playback on <b>GitHub, Notion, websites</b>, or your own <b>custom self-hosted service</b> — see the <a href="docs/GITHUB_NOW_PLAYING.md">Live Now Playing Setup &amp; Privacy Guide</a>.</sub>

</div>

<img src="docs/assets/divider-wave.svg" width="100%" alt="">

## 📥 Download

<p align="center">
  <a href="https://github.com/rgsekai/sekai-tune/releases/latest">
    <img src="docs/assets/get-it-on-github.png" alt="Get it on GitHub" height="60">
  </a>
  <a href="https://rookieenough.github.io/Orion-Data/redirect.html?id=sekai-tune">
    <img src="docs/assets/orion-badge.png" alt="Get it on Orion Store" height="60">
  </a>
</p>

<p align="center">
  <a href="https://github.com/rgsekai/sekai-tune/releases/latest/download/app-gms-mobile-universal-release.apk"><img src="https://img.shields.io/badge/APK-Universal_(GMS)-0284C7?style=for-the-badge&logo=android&logoColor=white" alt="Download Universal APK"></a>
  <a href="https://github.com/rgsekai/sekai-tune/releases/latest/download/app-gms-mobile-arm64-release.apk"><img src="https://img.shields.io/badge/APK-ARM64_(GMS)-D97706?style=for-the-badge&logo=android&logoColor=white" alt="Download ARM64 APK"></a>
  <a href="https://github.com/rgsekai/sekai-tune/releases/latest/download/app-foss-mobile-universal-release.apk"><img src="https://img.shields.io/badge/APK-FOSS_(No_GMS)-0D9488?style=for-the-badge&logo=android&logoColor=white" alt="Download FOSS APK"></a>
</p>

When installing the APK, Android may display a Google Play Protect prompt stating *"App scan recommended"* for apps installed outside the Play Store; tapping **"Scan app"** is completely normal.

> [!WARNING]  
> **Note:** The official repository releases above and Orion Store are the only trusted download sources. We are not responsible for any modified or unofficial packages distributed elsewhere.

<img src="docs/assets/divider-wave.svg" width="100%" alt="">

## 📸 Showcase

<div align="center">

  <img src="docs/assets/home_screen.jpg" width="32%" alt="Sekai Tune Home Screen and Quick Picks">
  <img src="docs/assets/player.jpg" width="32%" alt="Sekai Tune Now Playing Player Screen">
  <img src="docs/assets/lyrics.jpg" width="32%" alt="Sekai Tune Live Synced Lyrics and Translation">
  <img src="docs/assets/song_menu.jpg" width="32%" alt="Sekai Tune Song Options and Actions Menu">
  <img src="docs/assets/queue.jpg" width="32%" alt="Sekai Tune Audio Queue and Management">
  <img src="docs/assets/new_releases.jpg" width="32%" alt="Sekai Tune Explore New Releases and Discover">

</div>

<img src="docs/assets/divider-wave.svg" width="100%" alt="">

## ✨ Features

*Enjoy fast streaming with no ads inside the app, live synced lyrics, customizable audio effects, and rich personalization without tracking or bloat.*

<p align="center">
  <img src="docs/assets/feature-bento.svg" width="100%" alt="Sekai Tune Key Features">
</p>

<details>
<summary><b>🎵 Playback &amp; Library</b></summary>

- **Clean Audio Streaming:** Background playback with no ads inside the app, streaming cache, and persistent audio queues.
- **YouTube Music Integration:** Sign in to sync your playlists, subscriptions, history, and liked songs.
- **Local Audio Support:** Seamless playback for local audio files and offline downloaded tracks.
- **Multi-Account Support:** Switch between multiple accounts quickly without data loss.
- **Lightweight & Fast:** Snappy startup and low memory footprint.

</details>

<details>
<summary><b>🎛️ Audio Controls &amp; DSP</b></summary>

- **Loudness Normalization:** Built-in EBU R128 volume matching across all tracks.
- **Playback Tuning:** Adjust tempo, pitch, and playback speed in real time.
- **Crossfading:** Smooth audio transitions between consecutive songs.
- **System DSP:** Integrated system equalizer intents and spatial audio support.

</details>

<details>
<summary><b>🎤 Lyrics &amp; Music Discovery</b></summary>

- **Live Synced Lyrics:** Line-by-line and word-by-word synced lyrics powered by BetterLyrics, LrcLib, KuGou, and SimpMusic.
- **AI Translation &amp; Romanization:** Instant translation and romanization for non-native lyrics.
- **Music Recognition:** Identify songs playing nearby with integrated Shazam recognition (no raw audio uploaded).
- **Listening Statistics:** In-depth playback analytics, top tracks, and history logs.

</details>

<details>
<summary><b>👥 Together Online &amp; Social</b></summary>

- **Together Online:** Host or join shared listening rooms with friends in real time.
- **Buddy List:** Add friends directly from sessions and send room invites with push notifications.
- **Spotify Library Import:** Import playlists and followed artists from your Spotify account.
- **Animated Canvas:** Rich animated video canvas artwork from Spotify, Apple Music, and TIDAL.
- **GitHub Profile Now Playing:** Show your live or last played track as a dynamic SVG card on your GitHub README ([Setup Guide](docs/GITHUB_NOW_PLAYING.md)).

</details>

<details>
<summary><b>🎨 Interface &amp; Theming</b></summary>

- **Material 3 Design:** Full Material You theme with dynamic colors extracted from active album artwork.
- **Liquid Glass Theme:** Real-time customizable frosted glass surfaces, depth blur, and chromatic refraction.
- **Player Customization:** 9 player layouts and 8 customizable player background styles.
- **Responsive UI:** Tailored views for phones, foldable devices, and tablets.

</details>

<details>
<summary><b>⚙️ Customization &amp; Widgets</b></summary>

- **Playback Widgets:** Clean Material 3 and Liquid Glass widgets for your home screen.
- **Gesture Controls:** Customizable swipe actions and quick controls.
- **Local Backup &amp; Restore:** Export and import full library and settings backups as a local ZIP file.
- **In-App Updater:** Automated release checking and seamless direct updates.

</details>

<img src="docs/assets/divider-wave.svg" width="100%" alt="">

<details>
<summary><b>🛠️ Building from Source</b></summary>

<br>

### Prerequisites
- **JDK 21** (e.g. Eclipse Temurin or OpenJDK 21)
- **Android SDK** with platform tools (compileSdk 37, minSdk 26)
- **Android Studio Ladybug / Meerkat** or newer (optional)

### Build Commands
Clone the repository and compile using Gradle:

```bash
# Clone the repository
git clone https://github.com/rgsekai/sekai-tune.git
cd sekai-tune

# Build universal release APK (GMS variant)
./gradlew assembleGmsMobileUniversalRelease

# Build ARM64 release APK (GMS variant)
./gradlew assembleGmsMobileArm64Release

# Build FOSS universal release APK (Google-free variant)
./gradlew assembleFossMobileUniversalRelease
```

> [!NOTE]  
> Firebase features (Together Online and Buddy List) require `google-services.json` in the `app/` directory. Push notifications and session invitations rely on the optional relay configuration (`RELAY_SERVICE_URL` and `RELAY_SERVICE_API_KEY` in `local.properties` or environment variables).

</details>

<img src="docs/assets/divider-wave.svg" width="100%" alt="">

## 🧩 Addons & Lossless Audio

<p align="left">
  <a href="docs/SEKAI_TUNE_ADDON_DEVELOPER_GUIDE.md"><img src="https://img.shields.io/badge/Developer-Addon_Guide-00C853?style=for-the-badge&logo=gitbook&logoColor=white" alt="Addon Developer Guide"></a>
</p>

Sekai Tune supports custom audio provider addons to stream high-quality and lossless audio (such as FLAC and Hi-Res formats). By adding custom audio sources in **Settings > Sources**, you can unlock higher fidelity playback and integrate personal or remote music libraries.

Sekai Tune's addon protocol is **fully compatible with third-party client addons (such as BitChord addons)** as well as custom self-hosted REST providers.

> [!NOTE]  
> **Disclaimer:** Sekai Tune itself does not host, provide, distribute, or operate any media files, audio streams, or third-party addons. Users are solely responsible for any custom or external addons they choose to configure.

Want to build or host your own addon? Check out our complete guide:
👉 [**Sekai Tune Addon Developer Guide**](docs/SEKAI_TUNE_ADDON_DEVELOPER_GUIDE.md)

<img src="docs/assets/divider-wave.svg" width="100%" alt="">

## 🔒 Privacy

<p align="left">
  <a href="PRIVACY.md"><img src="https://img.shields.io/badge/Privacy-Notice-5C6BC0?style=for-the-badge&logo=shield&logoColor=white" alt="Privacy Notice"></a>
</p>

Sekai Tune is built with privacy as a foundational principle:
- Most core app data (library, playback history, settings, and credentials) remains strictly on your device with zero telemetry or third-party analytics.
- Google Firebase is used strictly for online real-time features (Together Online, display name, profile picture, and Buddy List); your app settings, API keys, and account sessions stay local and are never uploaded to Firebase.

For complete details on data handling and external endpoints, read our [Privacy Notice](PRIVACY.md).

<img src="docs/assets/divider-wave.svg" width="100%" alt="">

## 💖 Support the Project

Sekai Tune is free, open-source software developed in personal time. If you enjoy the app and want to support ongoing maintenance:

<p align="left">
  <a href="https://buymeacoffee.com/rgsekai" target="_blank">
    <img src="https://cdn.buymeacoffee.com/buttons/v2/default-yellow.png" alt="Buy Me A Coffee" height="42" width="150">
  </a>
</p>

<img src="docs/assets/divider-wave.svg" width="100%" alt="">

## 🌍 Globalization

Sekai Tune belongs to everyone. Help us localize the experience for your region.

<p align="left">
  <a href="https://hosted.weblate.org/engage/sekai-tune/">
    <img src="https://img.shields.io/badge/Translate-Weblate-144D3F?style=for-the-badge&logo=weblate&logoColor=white" alt="Translate on Weblate">
  </a>
</p>

> **How to translate:** Open [Weblate](https://hosted.weblate.org/engage/sekai-tune/), pick a component and language (or start a new one), and submit your translations — Weblate syncs them back via pull requests. Please read the [translation guidelines](CONTRIBUTING.md#translating) before contributing.

<p align="center">
  <a href="https://hosted.weblate.org/engage/sekai-tune/">
    <img src="docs/assets/translation-status.svg" width="100%" alt="Translation status">
  </a>
</p>

<img src="docs/assets/divider-wave.svg" width="100%" alt="">

## 🌐 Community & Social Media

Follow updates and projects on GitHub:

<p align="center">
  <a href="https://github.com/rgsekai"><img src="docs/assets/profile-card.svg" width="100%" alt="GitHub Profile — Rinku (@rgsekai)"></a>
</p>

<img src="docs/assets/divider-wave.svg" width="100%" alt="">

<details>
<summary><b>📜 Open-Source Acknowledgments</b></summary>

<br>

Sekai Tune is built on the shoulders of the open-source community:

* **[ArchiveTune](https://github.com/ArchiveTune/ArchiveTune)** & **[InnerTune](https://github.com/z-huang/InnerTune)** — The foundational upstream music player architecture this app is forked and developed from.
* **[Echo Music](https://github.com/brahmkshatriya/echo)** and **[Mochy](https://github.com/realidkroo/Mochy-Music)** — Design and feature inspiration.
* **[SimpMusic](https://github.com/maxrave-dev/SimpMusic)** — Lyrics API provider implementation.
* **[BetterLyrics](https://github.com/BetterLyrics/BetterLyrics)** — Word-by-word synced lyrics, unison, and artwork integration.
* **[Material Color Utilities](https://github.com/material-foundation/material-color-utilities)** — Dynamic theming extraction.
* **[Read You](https://github.com/Ashinch/ReadYou)** and **[Seal](https://github.com/JunkFood02/Seal)** — UI component design inspiration.
* **[Laya](https://github.com/impin2rex/Laya)** (by Pintu Das) & **[BitChord](https://github.com/kushagrasinghx/BitChord)** (by Kushagra Singh) — The Windows desktop version in `desktop/` is based on Laya, which is a fork of BitChord (both licensed under GPL-3.0 with copyright notices preserved).
* **Translators, beta testers, and contributors** who continue to test, translate, and improve Sekai Tune.

</details>

<img src="docs/assets/divider-wave.svg" width="100%" alt="">

## 📄 License

<p align="left">
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0-blue?style=for-the-badge&logo=gnu&logoColor=white" alt="License: GPL-3.0"></a>
</p>

This project is licensed under the **GNU General Public License v3.0** (GPL-3.0). See the [LICENSE](LICENSE) file for complete license terms.

<img src="docs/assets/divider-wave.svg" width="100%" alt="">

## ⚖️ Legal Disclaimer

Sekai Tune is an independent, third-party client.
- It is **not** affiliated with, endorsed by, or sponsored by Google LLC or YouTube.
- It does not bypass YouTube's technical copy protections.
- Users are encouraged to support artists by purchasing music and subscriptions through official channels.
