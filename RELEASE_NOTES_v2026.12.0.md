# Gungun (গুনগুন) Music v2026.12.0 — December 2026 Release

Single consolidated **December 2026** release containing everything shipped today: the redesigned **Gungun Music Recap**, first-time **Gungun Music** onboarding flow, redesigned **Now Playing** screen with real-time PCM FFT beat visualizer and song-adaptive dynamic palette theming, the new sculptural 3D coral **Gungun Music** logo & obsidian launcher icon, legacy MetroList branding removal, legacy feature cleanups, and gapless playback architecture.

## What's New
- **Redesigned Gungun Music Recap (`RecapDesignSystem`, `WrappedScreen`, all Recap pages)**:
  - Unified dark plum/navy/black design system with drifting rose/coral/violet/amber/indigo radial glows, crisp eyebrow pills, translucent glass stat cards with tabular numerals (`tnum`), glowing artwork frames, ranked Top 5 leaderboard rows, and an animated equalizer pulse.
  - Added top story progress bars, `48.dp` circular Back/Mute controls, `statusBarsPadding()` + `displayCutoutPadding()` clearance (preventing status-bar/cutout overlap), `ConclusionPage` summary stat tiles, and `manager.dispose()` lifecycle cleanup.
  - **Branded Empty State & Dynamic Slide Filtering**: When there is no qualifying listening history yet this year (tracks played 30s+), Recap shows a single **Your 2026 Recap is waiting** screen explaining how listening history builds it — instead of empty zero/broken slides. Populated Recaps automatically skip empty categories (minutes/songs/albums/artists).
  - **Per-Year Recap Seen Tracking**: Replaced the global `wrapped_seen` boolean with `wrapped_seen_year` so dismissing one year's Recap never hides future years.
  - Removed 3 unused legacy Recap helper files (`AnimatedBackground.kt`, `AnimatedDecorativeElement.kt`, `AutoResizingText.kt`) and fixed redundant conversion warnings in `AlbumPages.kt`.
- **New First-Time Onboarding Experience (`WelcomeScreen`)**:
  - 3-page swipeable welcome flow with Gungun Music branding, ambient aurora glows, pulsing soundwave bars, interactive music language selector (`MusicLanguagesKey`), Skip / Next / Get Started controls, zero 1-frame Home flash on first launch, and `WelcomeSeenKey` persistence.
- **Rebranded Gungun Music Recap & Legacy MetroList Scrub**:
  - Separated Recap from first-time launch (auto-shows at year-end Dec/Jan only after onboarding is complete **and** the user has real listening history, with a dismiss `×` button).
  - Replaced both `"METROLIST WRAPPED 2025"` cover assets with **Gungun Music Recap 2026** artwork (`wrapped_playlistv1.png`, `wrapped_playlistv2.png`), made `WrappedConstants.YEAR` dynamic, renamed Settings → Content header to **Gungun Music Recap**, and removed the hardcoded `"2-p9DM2Xvsc"` track ID.
  - Removed `metrolistdiscord` deep link scheme, `__metrolist_search_query__` prefix, and `METROLIST_*` build env var fallbacks, and scrubbed legacy `MetroList` / `MO Agamy` / `মেট্রোলিস্ট` / `متروليست` / `2025` values across **34 locale XML files**.
- **Redesigned Now Playing Screen & Real-Time FFT Beat Visualizer**:
  - Header (`Minimize | "Now Playing" | Cast / Media Output`), clean rounded square artwork with unclipped shadow, **23-bar real-time PCM FFT beat visualizer** (`BeatSpectrumAudioProcessor` — zero mic permissions, zero audio modification, 60–120 Hz canvas interpolation + subtle bass-onset Play/Pause pulse), **song-adaptive dynamic palette theming**, single horizontal `Title + Artist | Queue | Favourite | More` row, and ergonomic thumb-zone controls (`52dp` bottom clearance).
  - Removed duplicate bottom toolbar (`Lyrics` / `Hide lyrics`, `Download`, and `Sleep timer` remain in `More`).
- **New Gungun Music Brand Identity**:
  - Sculptural 3D folded coral-to-orange musical note emblem matched optically to `Gungun Video` on `#111015` obsidian launcher/splash backgrounds across all icon densities, adaptive/monochrome layers, TV banner, docs, and in-app brand badges.
- **Legacy Feature Cleanups & Gapless Playback**:
  - Removed `Listen Together`, Home Quick Access pill row, Account popup dialog, Home top-bar Account icon, and Library filter chip row / legacy tab screens (Library now renders unified `LibraryMixScreen`).
  - Preserved `StreamSingleFlight`, adjacent-track prefetching, `playQueue()` generation guards, pre-buffered crossfade, cached hot-path preferences, `STATE_ENDED` fix, and tuned `DefaultLoadControl`.

## Download
- `Gungun-Music-Release-v2026.12.0.apk` — Official signed universal release build (`com.gungun.music`, R8 minified — updates existing installs in-place)
  - Size: `23,795,191` bytes
  - SHA-256: `588962197f9dd272c6750e73389dcfefad3cb4a4479817259c459fed160a7941`

## Verification
- `:innertube:test`: 37/37 passed
- `:app:testFossDebugUnitTest`: 208/208 passed
- Builds: `:app:assembleFossRelease` and `:app:compileGmsDebugKotlin` succeeded
- Updated in-place on `moto g57 power` (`ZD222W4BW3`) with zero `AndroidRuntime:E` / `FATAL:E` crashes; verified Home Recap banner card visually.

**Full Changelog**: https://github.com/OffensiveKrish/GUNGUN/compare/v2026.11.2...v2026.12.0
