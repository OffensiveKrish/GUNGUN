# Gungun (গুনগুন) Music v2026.12.3

Unified glassmorphism & dynamic theme release with adaptive headers across all screens, a compact aligned Mini-Player, personalized Home discovery with dedicated View All pages, streamlined Library and Settings, and System-theme defaults on first install.

## What's New

### Unified Theme & Dynamic Color System
- **Centralized Theme Engine (`Theme.kt`, `PlayerColorExtractor.kt`, `GungunGlass.kt`)**: Supports **System Default**, **Light**, **Dark**, and **Pure Black** modes across the entire application, defaulting to **System Default** on first install.
- **Gungun Purple Default (Legacy Pink Removed)**: Replaced the old pink default (`0xFFD92B5A`) with **Gungun Purple** (`0xFF8B5CF6`) and automatically migrates existing installs holding `0xFFD92B5A` to Gungun Purple. The original Gungun brand emblem and logo colors remain unchanged.
- **Dynamic Album-Art Theme**: Added a dedicated toggle in both **Theme & Colors** and **Appearance** (always accessible, even when a custom palette is selected), backed by a bounded 64-entry LRU cache and pure-Kotlin HSV normalization with Gungun Purple fallback when artwork is unavailable.
- **Synchronized Players & Backgrounds (`Player.kt`, `MiniPlayer.kt`, `Queue.kt`)**:
  - When **Dynamic Album-Art Theme** is **ON**, `Follow theme` (`DEFAULT`) and `GRADIENT` styles follow the playing song's extracted palette dynamically across all pages, Mini-Player, Full-Screen Player, and Queue.
  - When **Dynamic Album-Art Theme** is **OFF**, no album-art backdrop or song-extracted gradient overrides `DEFAULT` or `GRADIENT` — the entire app, Mini-Player, and Full-Screen Player strictly follow the chosen **Theme & Color Palette**. Explicit `BLUR` retains blurred artwork with adaptive Light/Dark scrims.
- **Theme & Colors Screen (`ThemeScreen.kt`)**: Added labeled **System / Light / Dark / Pure Black** controls, **Gungun Purple** as the first palette swatch, glass card styling, and a live atmospheric glass mockup preview.
- **First-Install System Theme (`WelcomeScreen.kt`, `values-v31/styles.xml`)**: Light-mode Android 12+ splash background updated from `#110E14` to `#FAF8FA` (dark mode keeps `#110E14`), and first-launch onboarding now follows the device's Light/Dark theme and `GungunTheme`.
- **Smooth Transitions & Accessibility**: Added reduced-motion awareness and immediate base-background updates on Light ↔ Dark mode switches to prevent dark-background/light-card flashes.

### Adaptive Glass Headers & Compact Player Chrome
- **All-Page Adaptive `TopAppBar` Headers**: Shared `gungunTopAppBarColors()` and `Modifier.gungunAdaptiveTopBar()` applied across 47 in-app `TopAppBar` screens (leaving standalone `CrashActivity` untouched) with transparent `Scaffold` containers, crisp `0.75.dp` glass bottom hairlines, higher opacity against scroll bleed-through, and a status-bar adaptive scrim in `MainActivity`.
- **Time-Aware Glassmorphism (`HomeGreetingBanner.kt`, `GungunGlass.kt`)**: Morning, Afternoon, Evening, and Night atmospheric backdrops and greeting scenes harmonized with the active theme palette.
- **Mini-Player & Bottom Navigation (`Dimensions.kt`, `MiniPlayer.kt`, `AppNavigation.kt`)**: Resized the floating Mini-Player capsule to `56.dp` aligned with Bottom Navigation (`16.dp` horizontal padding, `480.dp` max width) with frosted opacity preventing background text bleed-through. Persistent Home / Search / Library navigation auto-hides only when the keyboard is open.

### Home Discovery, Library, Settings & Preferences
- **Personalized Home Discovery & View All Pages**: Dedicated **Trending Now (Songs)**, **New Releases (Songs)**, **Top Charts**, **Top Playlists**, **Top Genres & Moods**, **Podcasts**, **Top Artists**, **Top Albums**, **Recently Played**, and **Radio** sections with section-specific View All routes and language/genre personalization.
- **Cleaner Language & Genre Preferences (`PersonalizationPickers.kt`)**: Removed the unnecessary search bar from the 17-language picker dialog so `Select all`, `Clear all`, and 3 full rows of language cards display cleanly.
- **Streamlined Library & Settings (`LibraryMixScreen.kt`, `LibraryOrganizer.kt`, `SettingsScreen.kt`, `SearchScreen.kt`)**: Organized personal collections (`Liked Songs`, `Downloads`, `Recently Played`, `My Playlists`, `Songs`, `Albums`, `Artists`, `Saved Podcasts`, `My Top 50`) with search/sort/filter and followed artists view; local profile setup (no login required); top-level Settings access for `Content`, `History`, `AI lyrics translation`, and `Backup and restore`; and search history **Clear all**.
- **Native Lock-Screen Media Card (`MusicService.kt`, `PlayerSettings.kt`)**: Restored Gungun's folded ribbon-note icon (`R.drawable.small_icon`) on Android's native SystemUI media card with a **Show Like on media card** toggle. No overlay activity or `SYSTEM_ALERT_WINDOW` permission is used.

## Download
- `Gungun-Music-Release-v2026.12.3.apk` — Official signed universal release build (`com.gungun.music`, `versionCode 2026123`, R8 minified — updates existing installs in-place)
  - Size: `24,009,195` bytes
  - SHA-256: `65f26ccfe84ae96f546e41829926d257643ca6cbff2465752f8b3fc19b983fda`

## Verification
- Unit tests (`:innertube:testDebugUnitTest` + `:app:testFossDebugUnitTest`): **58 suites, 300/300 passed** (run prior to version-code-only bump from `2026.12.2` to `2026.12.3`)
- Builds: `:app:compileGmsDebugKotlin` and `:app:assembleFossRelease` (`v2026.12.3`) succeeded
- Verified live on `moto g57 power` (`ZD222W4BW3`, Android 17): Home (Dark Teal & Light Purple), Settings, Appearance, About & Support, Theme & Colors (Light/Dark instant switch), Full-Screen Player (Light), Language & Genre Preferences (no search bar), `SYSTEM_ALERT_WINDOW` / `LockScreenPlayerActivity` absent from package manifest, and zero `AndroidRuntime` crashes in `logcat`.

**Full Changelog**: https://github.com/OffensiveKrish/GUNGUN/compare/v2026.12.2...v2026.12.3
