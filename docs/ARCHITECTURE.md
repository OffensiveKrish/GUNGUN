# Gungun (গুনগুন) Music — Architecture Overview

## 1. High-Level System Architecture

Gungun Music is architected as a modern, reactive, offline-first Android application adhering to official Android Clean Architecture guidelines and Material 3 design principles.

```
┌─────────────────────────────────────────────────────────────┐
│                      UI Layer (Compose)                     │
│  Activities, Navigation, Compose Screens, UI State, Themes  │
└──────────────────────────────┬──────────────────────────────┘
                               │ Observes State / Dispatches Events
┌──────────────────────────────▼──────────────────────────────┐
│                    ViewModel & Domain Layer                 │
│   HomeViewModel, PlayerViewModel, SearchViewModel, Flows    │
└──────────────┬──────────────────────────────┬───────────────┘
               │                              │
┌──────────────▼──────────────┐┌──────────────▼───────────────┐
│     Audio & Playback Engine ││         Data Layer           │
│ Media3, ExoPlayer, Service, ││ Room DB, DataStore, Repos,   │
│ AudioFocus, MediaSession    ││ Cache, Scoped Storage        │
└──────────────┬──────────────┘└──────────────┬───────────────┘
               │                              │
┌──────────────▼──────────────────────────────▼───────────────┐
│              Network & Streaming (InnerTubeX)               │
│ YouTube Music API, Cipher Resolution, Lyrics, ListenTogether│
└─────────────────────────────────────────────────────────────┘
```

---

## 2. Multi-Module Project Structure

The project is structured into targeted Gradle modules to enforce separation of concerns, improve build times, and isolate networking logic:

- **`:app`**: The primary Android application module containing:
  - Jetpack Compose UI screens, menus, dialogs, and components.
  - ViewModels orchestrating state and business logic.
  - `MusicService` for background playback and `MediaSession` integration.
  - Room database entities, DAOs, migrations, and DataStore preferences.
  - Local playlist management, music recognition, and Discord presence.
- **`:innertube`**: Dedicated Kotlin module providing the client facade for YouTube Music APIs:
  - InnerTube API request models and response parsers.
  - YouTube client context spoofing (Web, Web Remix, Android, TV).
  - Cipher deobfuscation and token provider hooks.

---

## 3. UI Layer (Jetpack Compose & Material 3)

The UI is built 100% with Jetpack Compose using Material Design 3 components:

- **Single Activity Architecture**: `MainActivity` serves as the single host window utilizing AndroidX Navigation Compose.
- **Dynamic Theming**:
  - Full support for Android 12+ Monet Dynamic Colors extracted from the user's wallpaper.
  - 19 customizable preset color palettes.
  - True pure AMOLED black mode, dark mode, light mode, and system follow.
- **Adaptive Mini-Player & Full-Screen Player**:
  - Expandable bottom sheet mini-player with drag-to-expand gestures.
  - Synchronized real-time lyric display with word-by-word highlight.
  - Dynamic gradient backdrops matching the active album artwork.

---

## 4. ViewModel & State Architecture

All screens follow unidirectional data flow (UDF) powered by Kotlin Coroutines and StateFlow:

- **Immutable UI State**: State exposed via `StateFlow` ensures thread safety and predictable UI recomposition.
- **Coroutines & Dispatchers**:
  - `Dispatchers.Main.immediate` for immediate UI event updates.
  - `Dispatchers.IO` for database transactions, file operations, and network queries.
  - `Dispatchers.Default` for CPU-intensive tasks such as lyric parsing and cipher resolution.

---

## 5. Audio & Media Playback Architecture

The playback engine is powered by **AndroidX Media3 (ExoPlayer)**:

- **Foreground Playback Service (`MusicService`)**:
  - Runs as an Android Foreground Service with `foregroundServiceType="mediaPlayback"`.
  - Maintains a persistent `MediaSession` allowing seamless system controls (Android 13+ Notification controls, lock screen, Android Auto, smartwatch, and Bluetooth car head-units).
- **Audio Processing Pipeline**:
  - **Loudness Normalization**: Dynamic track gain alignment to prevent volume jumps between tracks.
  - **Silence Skipping**: Seamless transition between audio tracks by skipping introductory and trailing silence.
  - **Audio Pitch & Tempo**: Custom playback speed adjustment without distorting audio clarity.
  - **Hardware Equalizer**: Direct integration with system audio effects and third-party equalizers (Wavelet, Poweramp EQ).

---

## 6. Indian Language & Content Discovery Engine

Gungun features a native multi-language Indian content aggregation engine:

- **Multi-Select Language Architecture**: Users select any combination of Indian regional languages (Hindi, Bengali, Tamil, Telugu, Punjabi, Malayalam, Kannada, Marathi, Gujarati, Bhojpuri, Assamese, Odia, Urdu, Sanskrit, Rajasthani, Haryanvi, and English).
- **Dynamic Language Feed Categorization**:
  - Queries are dispatched concurrently per selected language code.
  - Content sections are synthesized: *Top Charts*, *Trending Songs*, *Top Playlists*, *New Releases*, *Evergreen 90s*, *Bhakti & Devotional*, *Retro Golden Classics*, and *Romantic Melodies*.
  - Feeds are cached in-memory using `ConcurrentHashMap` with thread-safe UI updates.

---

## 7. Storage, Caching & Data Persistence

- **Room Database (`AppDatabase`)**:
  - Stores user library, favorite tracks, saved albums, artist subscriptions, custom playlists, and listening history.
  - Automatically handles SQLite schema migrations across app updates.
- **Two-Tier Cache**:
  - **Song Cache**: High-performance LRU cache storing decoded media chunks for instant playback resumption and offline playback.
  - **Coil Image Cache**: Disk and memory cache storing album art, artist avatars, and playlist covers.
- **Scoped Storage**:
  - Backups and exported playlists are written to public `Documents/GungunExports/` complying with Android Scoped Storage guidelines.
