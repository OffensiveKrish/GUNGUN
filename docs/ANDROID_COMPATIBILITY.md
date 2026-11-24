# Gungun (গুনগুন) Music — Android Platform Compatibility

## 1. Platform Targets & SDK Matrix

| Property | Value | Platform Name |
| :--- | :---: | :--- |
| **`compileSdk`** | **35** | Android 15 |
| **`targetSdk`** | **35** | Android 15 |
| **`minSdk`** | **26** | Android 8.0 (Oreo) |

---

## 2. Android 13+ (API 33) Compliance

- **Granular Media Permissions**:
  Replaces legacy `READ_EXTERNAL_STORAGE` with `android.permission.READ_MEDIA_AUDIO` when indexing local audio files.
- **Runtime Notification Permission**:
  Explicitly requests `android.permission.POST_NOTIFICATIONS` before displaying playback notifications and music recognition updates.
- **Modern Media Controls**:
  Direct integration with System UI media notification player featuring squiggly progress bar and dynamic theme tinting.
- **Per-App Language Preferences**:
  Supports native Android 13 per-app language settings alongside internal regional music language preferences.

---

## 3. Android 14+ (API 34) Foreground Services

Android 14 requires explicit `foregroundServiceType` declarations for all background services:

- **`MusicService`**: Declared with `android:foregroundServiceType="mediaPlayback"`.
- **`RecognitionForegroundService`**: Declared with `android:foregroundServiceType="microphone"`, ensuring transparent microphone access when identifying ambient songs.

---

## 4. Android 15 (API 35) Modernization

- **Edge-to-Edge by Default**: Fully utilizes edge-to-edge layouts using Jetpack Compose `WindowInsets` to respect status bars, navigation bars, and display cutouts.
- **16KB Page Size Compatibility**: All native libraries and components are verified for 16KB memory page alignment required by modern Android 15 hardware.
