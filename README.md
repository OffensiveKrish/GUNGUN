<div align="center">

<img src="assets/ic_launcher.png" alt="Gungun (গুনগুন) Music Logo" width="120" />

# Gungun (গুনগুন) Music

### Premium Indian & Global Music Streaming Application for Android
*Every Mood Has a Melody.*

[![Latest Release](https://img.shields.io/github/v/release/OffensiveKrish/GUNGUN?style=for-the-badge&color=2563eb)](https://github.com/OffensiveKrish/GUNGUN/releases)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg?style=for-the-badge)](LICENSE)
[![Security Policy](https://img.shields.io/badge/Security-Policy-success?style=for-the-badge)](SECURITY.md)

</div>

---

## 🎵 About Gungun Music

**Gungun (গুনগুন) Music** is a fast, elegant, and ad-free music streaming application for Android built with Jetpack Compose and Material 3 design. It brings you seamless access to millions of songs, albums, and playlists worldwide with a rich, distraction-free listening experience.

> [!NOTE]
> **Open Source & Free** — Gungun Music is 100% Free and Open Source Software (FOSS), distributed under the GNU General Public License v3.0 (GPLv3).

---

## 📥 Download

Get the official, signed Android APK directly from our GitHub Releases:

| Package | Download Link | Description |
| :--- | :--- | :--- |
| **Release APK** | [**Download Gungun Release APK (v2026.11.3)**](https://github.com/OffensiveKrish/GUNGUN/releases/latest/download/Gungun-Music-Release-v2026.11.3.apk) | Recommended for all users (Optimized) |
| **Debug APK** | [**Download Gungun Debug APK (v2026.11.3)**](https://github.com/OffensiveKrish/GUNGUN/releases/latest/download/Gungun-Music-Debug-v2026.11.3.apk) | Testing and development build |

All releases and version history can be found on the [GitHub Releases Page](https://github.com/OffensiveKrish/GUNGUN/releases).

---

## ✨ Features

- **Gungun Resonance Identity**: Minimalist geometric soundwave "G" mark on an Aurora Rose-Crimson gradient with adaptive, monochrome, TV banner, vector splash, dark-mode splash, and wordmark branding.
- **Personalized Home & Discovery**: Time-of-day greeting hero, Quick Access hub (Charts, New Releases, Moods & Genres, Identify, History, Listen Together, Languages), always-visible mood filter chips, Speed Dial grid, Recently Played history, Daily Discover, and New Releases.
- **Ad-Free Music Streaming**: Seamless audio and video streaming from YouTube Music.
- **Background & Offline Playback**: Listen with your screen off, cache tracks, and download for offline listening.
- **Indian Regional Discovery**: Native language filters for 17+ Indian languages (Bengali, Hindi, Tamil, Telugu, Punjabi, Malayalam, Kannada, Marathi, Gujarati, Bhojpuri, Assamese, Odia, Urdu, Sanskrit, Rajasthani, Haryanvi, and English).
- **Curated Categorized Feeds**: Top Charts, Trending Songs, New Releases, Retro 90s, Bhakti & Devotional, and Romantic Melodies.
- **Material 3 Interface**: Beautiful dynamic theming adapting to your wallpaper and custom color palettes.
- **Real-Time Synchronized Lyrics**: Word-by-word synced lyrics and multi-language translation.
- **Audio Controls**: Built-in equalizer, audio normalization, tempo & pitch adjustment, crossfade, and silence skipping.
- **Music Recognition**: Identify songs playing around you instantly using ambient audio fingerprinting.
- **Listen Together**: Stream and enjoy music synchronously with friends in real-time.
- **Library & Playlists**: Manage local and cloud playlists, import collections, and sync your music library.
- **Sleep Timer**: Set automatic playback timers for peaceful bedtime listening.

---

## 📚 Documentation Index

Explore our comprehensive technical and operational documentation:

- 🏗️ **[Architecture Overview](docs/ARCHITECTURE.md)**: Clean architecture, data flow, reactive StateFlow, and module separation.
- 📋 **[Feature Inventory](docs/FEATURES.md)**: Complete guide to all features, audio capabilities, and discovery mechanisms.
- 🛠️ **[Build & Compilation Guide](docs/BUILD_GUIDE.md)**: Prerequisites, Gradle build commands, signing, and flavors (`foss`, `gms`, `izzy`).
- 💻 **[Development Guide](docs/DEVELOPMENT.md)**: Coding standards, Compose recomposition rules, database migrations, and strings.
- 🎵 **[Player Engine Deep Dive](docs/PLAYER_ENGINE.md)**: Media3/ExoPlayer architecture, cipher deobfuscation, PoToken, and DSP pipeline.
- 🎨 **[Brand Guidelines](docs/BRANDING.md)**: Official name, native Bengali script, logo assets, and design principles.
- 📱 **[Android Compatibility](docs/ANDROID_COMPATIBILITY.md)**: Android 8.0 through Android 15 compatibility, foreground services, and permissions.
- 🔒 **[Privacy Policy](docs/PRIVACY.md)**: Zero trackers, no mandatory accounts, and transparent permissions.
- 🤝 **[Contributing Guidelines](CONTRIBUTING.md)**: How to submit bug reports, feature requests, and Pull Requests.
- 📝 **[Changelog](changelog.md)**: Release history and version highlights.

---

## 📋 Requirements

- **Operating System**: Android 8.0 (API 26) or higher
- **Internet Connection**: Required for online streaming and synchronization

---

## 🛠️ Building from Source

To build Gungun Music locally:

1. **Clone the repository**:
   ```bash
   git clone https://github.com/OffensiveKrish/GUNGUN.git
   cd GUNGUN
   git submodule update --init --recursive
   ```

2. **Build with Gradle**:
   ```bash
   ./gradlew :app:assembleFossRelease
   ```

3. The generated APK will be located at:
   `app/build/outputs/apk/universalFoss/release/app-universal-foss-release.apk`

---

## 📄 License & Project Details

- **License**: [GNU General Public License v3.0 (GPLv3)](LICENSE)
- **Author & Maintainer**: [Krishnendu Samanta (@OffensiveKrish)](https://github.com/OffensiveKrish)
- **Email**: [krishsamanta1997@gmail.com](mailto:krishsamanta1997@gmail.com)
- **Security Policy**: [SECURITY.md](SECURITY.md)

---

## ⚖️ Disclaimer

Gungun Music is an independent open-source client. This project is **not affiliated with, funded, authorized, endorsed by, or in any way associated** with YouTube, Google LLC, or any of their affiliates or subsidiaries. All trademarks, service marks, and trade names are the property of their respective owners.

---

<div align="center">

**Developed with ❤️ by [Krishnendu Samanta (OffensiveKrish)](https://github.com/OffensiveKrish)**  
*Gungun (গুনগুন) Music — Every Mood Has a Melody.*

</div>
