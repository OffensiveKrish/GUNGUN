# Gungun (গুনগুন) Music — Privacy Policy & Principles

## 1. Core Privacy Philosophy

Gungun Music is built with strict privacy-first principles:

- **No Trackers**: Zero third-party telemetry, behavioral tracking, or analytics SDKs (no Google Analytics, Firebase Analytics, or Crashlytics).
- **No Ads**: 100% ad-free experience.
- **No Mandatory Account**: Full access to search, discover, stream, and cache music without signing into any account.

---

## 2. Permissions & Data Handling

### A. Microphone (`RECORD_AUDIO`)
- **Purpose**: Used strictly for the optional ambient music recognition feature.
- **Handling**: Audio samples are processed in volatile memory to compute acoustic hashes and are discarded immediately. Audio is never recorded to disk, uploaded to private servers, or stored.

### B. Storage (`READ_MEDIA_AUDIO` / Scoped Storage)
- **Purpose**: Indexing and playing locally stored audio tracks and exporting user-created playlists.
- **Handling**: Reads only user-selected media folders. Playlists are exported directly to public `Documents/GungunExports/` without accessing unrelated personal files.

### C. Optional YouTube Account Login
- **Purpose**: Allows users to synchronize their personal YouTube Music playlists, subscribed artists, and library.
- **Handling**: Authentication cookies are stored locally in the application's private DataStore. Credentials are never transmitted to any server other than official Google authentication endpoints.

---

## 3. Network Communication

Network requests originating from Gungun Music connect exclusively to:
- Official YouTube Music endpoints for audio streaming and metadata.
- Configured lyric providers (LRCLIB, KuGou) for lyrics.
- Official GitHub repository endpoints for update checks (in FOSS flavor).
