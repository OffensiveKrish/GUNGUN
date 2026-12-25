# Gungun (গুনগুন) Music v2026.11.3

*Every Mood Has a Melody.*

A major visual identity, homepage UX, accessibility, playback reliability, and engineering release for Gungun Music.

## Highlights

### 1. New Brand Identity — Gungun Resonance Mark
- Original minimalist geometric open **"G"** cradling two rounded vertical soundwave bars on the **Gungun Aurora** gradient (`#F23A60` → `#9F1239` → `#26092C`).
- Integrated across adaptive icons, round & legacy icons, Android 13+ monochrome themed icon, notification silhouette, Android TV banner, vector API 31+ splash screen, in-app vector `GungunWordmark` / `GungunBrandBadge`, Fastlane icon, and GitHub Pages favicon.
- Added night-mode splash & window backgrounds (`values-night/styles.xml`, `values-night-v31/styles.xml`) to eliminate the white cold-start flash in dark mode.

### 2. Redesigned Homepage (Real App Data Only)
- Personalized time-of-day greeting hero with account name when signed in.
- Quick Access hub for **Charts**, **New Releases**, **Moods & Genres**, **Identify**, **History**, **Listen Together**, and **Music Languages**.
- Always-visible mood/activity filter chips with an **All** reset chip and subtle loading bar.
- Restored **Speed Dial** grid (previously unreachable) and added **Recently Played** (from Room history) and **New Releases** shelves.
- Curated section hierarchy so language feeds no longer bury core personal shelves.
- Honest offline / load-failure card with **Retry** and **Open Library** actions.
- Replaced aggressive auto-popup language dialog on first launch with easy pill & top-bar access.

### 3. Explore, Search, Library & Detail Screens
- Color-accented **Mood & Genres** category cards inside a proper `Scaffold` with `TopAppBar` and error/retry state.
- **Charts**: added Play All buttons, removed dead "View All" pills, and added error/retry state.
- **New Releases**, **History**, **Account** (including Podcasts tab), **Library Mix**, **Artist**, and **Album** screens now display proper empty/error/retry states instead of infinite shimmers or blank views.
- Unified **NavigationTitle** component: localized labels, explicit Play All button, and View All pill shown only when a destination exists.

### 4. Bug Fixes, Playback & Accessibility
- **ArtistScreen & AlbumScreen**: fixed queue `startIndex` mismatch when explicit or video tracks are filtered out.
- **Player & MiniPlayer**: safe slider duration ranges, disabled wavy/squiggly sliders for Listen Together guests, fixed `SLIM` slider state mutation during composition, preserved standard `REPEAT_MODE_ONE` playback, and switched `LegacyMiniPlayer` / `CommunityPlaylistCard` from `isSystemInDarkTheme()` to `LocalIsDarkTheme.current`.
- **Updater & About**: fixed version comparison to use GitHub release `tagName` instead of release title, added universal APK download fallback, wired About toggles to real DataStore preferences, removed fake timestamp & premature "up to date" banner, and localized all About/Settings strings.
- **MainActivity**: fixed `LastSeenVersionKey` race condition blocking upgrade changelogs.
- **App.kt**: guarded `Timber.DebugTree()` behind `BuildConfig.DEBUG` and fixed `zh-TW` locale detection.
- **Settings**: fixed proxy dialog mutating `proxyType` on Cancel; aligned `GridItemsSizeKey` default to `BIG`.
- **Accessibility**: preserved standard `onClick` semantics in `AppNavigationBar`/`AppNavigationRail` (removed 15-second hold hack), added `contentDescription` + `Role.Button` to `ResizableIconButton`, and populated missing content descriptions across navigation, search, home, history, artist, album, and player.

### 5. Gapless Track Skipping & Uninterrupted Background Playback
- **Adjacent-Track Stream Preloading**: background prefetcher resolves stream URLs and loudness metadata for the next, previous, and after-next tracks ahead of time so skipping feels instant.
- **Single-Flight Request Deduplication** (`StreamSingleFlight`): deduplicates concurrent stream extractions; cancelling a background prefetch never aborts an active track skip.
- **Rapid-Skip Race-Condition Fix**: `playQueue()` cancels stale in-flight loads and guards mutations with a monotonic generation counter so only the latest selected track/queue plays.
- **Pre-Buffered Crossfade & Clean Manual Skips**: waits for the secondary player to reach `STATE_READY` before swapping (no silent buffering cut), fixes listener leaks, and tears down crossfade immediately on manual skip.
- **Zero Hot-Path Blocking & Audio Focus Resilience**: caches playback DataStore flags in memory, fixes `STATE_ENDED` early-return when `sleepTimer` is null, preserves playback intent on transient focus loss during buffering, and tunes `DefaultLoadControl` (`40s–60s` buffer, `500ms` start, `1500ms` rebuffer).
- **Guard Bounds**: protects `PlayerConnection.updateCanSkipPreviousAndNext()` against transient out-of-range timeline indices during rapid skips.

## Verification
- Unit tests (`:app:testFossDebugUnitTest` and `:innertube:test`) updated and verified (including fixed `UpdaterTest` + version tag comparison tests).
- Universal release & debug APK builds verified.

## Assets
- `Gungun-Music-Release-v2026.11.3.apk` — Optimized universal release build (R8 minified, recommended)
- `Gungun-Music-Debug-v2026.11.3.apk` — Debug build (`com.gungun.music.debug`)

**Full Changelog**: https://github.com/OffensiveKrish/GUNGUN/compare/v2026.11.2...v2026.11.3
