# Gungun (গুনগুন) Music v2026.11.4

This release replaces `v2026.11.3` and completely removes all five older features from the codebase, build configuration, resources, and app UI while retaining all brand, homepage, reliability, and gapless playback improvements.

## Removed Features
- **Listen Together**: Completely removed the entire feature (all `listentogether/` sources & tests, `listentogether.proto`, `ListenTogetherScreen`, `ListenTogetherSettings`, `ListenTogetherDialog`, `/listen` deep-link intent filter & notification receiver, DI providers, DataStore keys, navigation routes, guest playback guards & menu hooks, protobuf Gradle plugin/dependencies, ProGuard rules, unused `group*` drawables, and strings).
- **Quick Access Pill Row**: Removed the horizontal `Charts` / `New releases` / `Moods and Genres` / `Identify` / `History` / `Listen Together` / `Music Languages` pill row (`QuickAccessPill`) from the Home greeting hero.
- **Account Popup Dialog**: Removed `AccountSettingsDialog`, `AccountSettings`, and `AccountSettingsViewModel`.
- **Top Bar Account Icon**: Removed the account/person icon button from the Home top app bar (and the Home long-hold dialog trigger), restoring the consistent `Search` | `अA` | `Settings` top bar actions.
- **Library Filter Chip Row & Legacy Tab Screens**: Removed the `Playlists` / `Songs` / `Albums` / `Artists` / `Podcasts` filter chip row, the 5 separate legacy tab screens (`LibraryPlaylistsScreen`, `LibrarySongsScreen`, `LibraryAlbumsScreen`, `LibraryArtistsScreen`, `LibraryPodcastsScreen`), `LibraryFilter`, unused library tab ViewModels & preference keys, and the `Default library chips` setting. Library now opens directly to the unified `LibraryMixScreen`.

## Upgraded Player UI & Streamlined Player Menu
- **Redesigned Now Playing Player**: Ambient blurred artwork backdrop with dynamic palette accent glow (pure black AMOLED preserved when enabled), centered `Now Playing` header with collapse chevron + Cast + More, edge-to-edge rounded hero artwork (`ContentScale.Crop`, zero grey letterbox bars) with subtle glowing border, smooth animated center-mirrored waveform visualizer, single accent-ringed Favorite button, real clickable Album & codec/bitrate metadata pills, sleek thin gradient progress slider with crisp circular thumb, glowing gradient circular Play/Pause control, and a translucent 4-action bottom glass dock (`Lyrics`, `Queue`, `Download` with real progress/saved state, `More`).
- **Streamlined Player Menu**: Compact slim volume slider, quick actions (`Start radio`, `Add to playlist`, `Share`), core group (`View artist`, `View album`/`View podcast`, `Add to library`, `Sleep timer`, `Details`), and audio group (`Equalizer`, `Tempo & Pitch`). Removed `Pin to speed dial`, redundant `System equalizer`, and duplicate standalone `Download` section from the main menu.

## Retained Highlights
- **Gungun Resonance Brand Identity**: Original minimalist geometric open-"G" soundwave mark across adaptive/round/static/monochrome launcher icons, Android TV banner, vector splash screens (with dark-mode fix), Compose wordmark, and web favicon.
- **Gapless Track Skipping & Uninterrupted Background Playback**: `StreamSingleFlight` request deduplication, adjacent-track stream prefetching, `playQueue()` race-condition generation guards, pre-buffered crossfade, cached hot-path preferences, `STATE_ENDED` fix, audio-focus buffering intent fix, and tuned `DefaultLoadControl` buffering.
- **Redesigned Home, Explore, Library & Detail Screens**: Greeting hero, always-visible mood filter chips, Speed Dial grid, Recently Played history, New Releases shelf, honest offline/empty/error retry states, accessibility labels, and honest updater/settings behavior.

## Downloads
- `Gungun-Music-Release-v2026.11.4.apk` — Optimized universal release build (R8 minified, recommended)
- `Gungun-Music-Debug-v2026.11.4.apk` — Debug build (`com.gungun.music.debug`)

**Full Changelog**: https://github.com/OffensiveKrish/GUNGUN/compare/v2026.11.2...v2026.11.4
