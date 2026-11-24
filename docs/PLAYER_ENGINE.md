# Gungun (গুনগুন) Music — Player Engine Deep Dive

## 1. Overview

Gungun Music features a playback engine built on top of **AndroidX Media3 (ExoPlayer)** and **InnerTubeX**. This engine resolves, caches, decodes, and renders adaptive audio streams from YouTube Music while maintaining battery efficiency and audio quality.

---

## 2. Playback Architecture & Lifecycle

```
[UI / User Action] ──► [PlayerViewModel]
                              │
                              ▼
                      [MusicService (Foreground)]
                              │
                    ┌─────────┴─────────┐
                    ▼                   ▼
            [MediaSession]         [ExoPlayer]
                    │                   │
            [System Notif,        [Audio Sink,
             Bluetooth, Auto]      DSP Pipeline]
```

### Key Components

- **`MusicService`**:
  - Bound and started Android Foreground Service holding `ExoPlayer` instance and `MediaSession`.
  - Survives activity destruction, allowing continuous playback when the user switches apps or locks the screen.
- **`MediaSession`**:
  - Publishes playback state, seek position, and metadata (`MediaMetadataCompat`) to Android System UI.
  - Handles external transport controls from lock screen seekbar, Bluetooth headphones, smartwatches, and Android Auto.

---

## 3. Stream Extraction & Cipher Deobfuscation

YouTube Music audio streams require dynamic cipher decryption and Proof-of-Origin (PoToken) token generation:

1. **Stream Resolution (`InnerTubeXPlayer.kt`)**:
   - Queries YouTube Music InnerTube endpoint for stream URLs.
   - Evaluates audio formats (Opus 160kbps, AAC 128kbps, AAC 256kbps).
2. **Cipher Decryption**:
   - Evaluates JavaScript signature deobfuscation algorithms using `YouTubeCipherService` and `zemer-cipher`.
3. **PoToken Generation**:
   - Computes dynamic client playback nonces and PoTokens to prevent throttling and HTTP 403 Forbidden errors.

---

## 4. Audio Effects & DSP Pipeline

Gungun configures audio processors within the ExoPlayer audio rendering pipeline:

- **Loudness Normalization**:
  Calculates track gain values and adjusts digital pre-amp level to avoid jarring volume spikes between loud and quiet tracks.
- **Silence Skipping**:
  Enables `SonicAudioProcessor` and silence threshold detection to seamlessly skip dead air at the beginning and ends of songs.
- **Pitch and Tempo Scaling**:
  Utilizes high-quality time-stretching algorithms that preserve vocal frequency characteristics when altering playback speed.
