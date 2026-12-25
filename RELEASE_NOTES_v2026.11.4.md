# Gungun (গুনগুন) Music v2026.11.4

This release updates `v2026.11.4` with the redesigned Now Playing screen, real-time PCM FFT beat visualizer, song-adaptive dynamic palette theming, and the new **Gungun Music** 3D folded coral music-note logo with obsidian launcher icon background — while keeping all legacy feature removals and gapless playback improvements.

## What's New in This Build
- **Redesigned Now Playing Screen**:
  - Clean top header with `Minimize` button on the left, centered `Now Playing`, and working `Cast / Media Output` selector on the right (FOSS & Izzy open Android Media Output / Cast / Bluetooth settings; GMS uses Google Cast `MediaRouteButton`).
  - Large centered rounded square artwork (`24dp` radius) constrained to container width and height, with clean unclipped soft drop shadow.
  - Real-time **23-bar FFT Beat Visualizer** powered by a passive, zero-modification ExoPlayer `AudioProcessor` (`BeatSpectrumAudioProcessor`) running a 512-point Hann-windowed Radix-2 FFT at ~30 fps with stereo tilt, adaptive peak AGC, smooth 60–120 Hz interpolation inside `Canvas`, and a subtle bass-onset pulse on the Play/Pause button. Zero microphone permissions required and zero FFT overhead when Now Playing isn't observed.
  - **Song-Adaptive Dynamic Theme Colors**: Automatically extracts artwork `Palette` colors per track (cached, smoothly cross-faded) to tint the backdrop glow, artwork border/shadow, visualizer bars, liked heart, progress slider, Play/Pause circle, active Shuffle/Repeat indicators, and Queue accents — falling back to deep navy-black + purple for neutral/missing art.
  - Single horizontal **Song Information Row** with Title (2-line ellipsis truncation) & Artist on the left and `48dp` `Queue | Favourite | More` buttons on the right.
  - Full-width seek bar with tabular timestamps and ergonomic playback controls (`Shuffle | Previous | prominent Play/Pause | Next | Repeat`) lifted `52dp` above the bottom gesture bar.
  - Removed the duplicate bottom `Lyrics / Queue / Download / More` dock; `Lyrics` / `Hide lyrics`, `Download`, and `Sleep timer` remain accessible inside `More` (`PlayerMenu`), and Queue opens from the Song Info Row with a solid opaque bottom bar.
- **New Gungun Music Brand Identity**:
  - Replaced logo and app icons across the entire repo with the sculptural 3D folded coral-to-orange musical note paired with the `Gungun` wordmark and `MUSIC` badge (matching `Gungun Video`'s dark ecosystem aesthetic).
  - Updated primary banner, transparent dark/light lockups, adaptive foregrounds, Android 12+ obsidian `#110E14` launcher & splash backgrounds (`drawable-v31` + `drawable` + `values`), speckle-cleaned monochrome/notification silhouettes, legacy `mipmap-*` webp/png sets, TV banner, Play Store/Fastlane icon, docs logo, favicon, and in-app brand composables (`GungunBrandLogo.kt`, `WrappedIntro.kt`).

## Removed Legacy Features (Retained)
- **Listen Together**: Completely removed (sources, tests, protobuf, UI screens/dialogs/settings, routes, deep links, DI providers, drawables, strings).
- **Quick Access Pill Row**: Removed from the Home greeting hero.
- **Account Popup Dialog**: Removed `AccountSettingsDialog`, `AccountSettings`, and `AccountSettingsViewModel`.
- **Top Bar Account Icon**: Removed from Home top bar, keeping `Search | अA | Settings`.
- **Library Filter Chip Row & Legacy Tab Screens**: Removed in favor of the unified `LibraryMixScreen`.

## Retained Highlights
- **Gapless Track Skipping & Uninterrupted Background Playback**: `StreamSingleFlight` request deduplication, adjacent-track prefetching, `playQueue()` generation guards, pre-buffered crossfade, cached hot-path preferences, `STATE_ENDED` fix, audio-focus buffering intent fix, and tuned `DefaultLoadControl` buffering.
- **Redesigned Home, Explore, Library & Detail Screens**: Greeting hero, always-visible mood filter chips, Speed Dial grid, Recently Played history, New Releases shelf, honest offline/empty/error retry states, accessibility labels, and honest updater/settings behavior.

## Downloads
- `Gungun-Music-Release-v2026.11.4.apk` — Optimized universal release build (R8 minified, recommended)
- `Gungun-Music-Debug-v2026.11.4.apk` — Debug build (`com.gungun.music.debug`)

## Verification
- `:innertube:test`: 37/37 passed
- `:app:testFossDebugUnitTest`: 208/208 passed
- Builds: `:app:assembleFossDebug`, `:app:assembleFossRelease`, `:app:compileGmsDebugKotlin` succeeded
- Live Android check (`moto g57 power` / `ZD222W4BW3`): verified launcher icon, Home logo, artwork shadow fix, real-time beat visualizer, song-to-song dynamic color shifting, More menu, Queue sheet, and uninterrupted background playback with zero crashes.

**Full Changelog**: https://github.com/OffensiveKrish/GUNGUN/compare/v2026.11.2...v2026.11.4
