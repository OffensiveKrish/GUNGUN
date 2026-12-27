---v2026.12.3
# Gungun Music v2026.12.3 — Unified Theme, Adaptive Glass Headers & System Defaults

## What's New
- **Unified Theme & Dynamic Color System**: Centralized **System Default**, **Light**, **Dark**, and **Pure Black** modes across the entire app (defaulting to **System Default** on first install, including light-mode `#FAF8FA` splash screen and theme-aware `WelcomeScreen`). Replaced legacy pink default (`0xFFD92B5A`) with **Gungun Purple** (`0xFF8B5CF6`) with automatic one-time migration while preserving Gungun's original logo colors.
- **Dynamic Album-Art Theme**: Dedicated toggle in **Theme & Colors** and **Appearance** with a bounded 64-entry LRU cache and Gungun Purple fallback. `Player`, `MiniPlayer`, and `Queue` dynamically follow song artwork when ON and strictly follow the chosen Theme & Color Palette when OFF (`BLUR` remains explicit). Added instant mode-switch backdrop updates, reduced-motion support, and live glass mockup preview.
- **Adaptive Glass Headers & Chrome**: Shared `gungunTopAppBarColors()` / `Modifier.gungunAdaptiveTopBar()` across 47 in-app `TopAppBar` screens with transparent `Scaffold`s and status-bar scroll scrim. Aligned compact `56.dp` frosted-glass Mini-Player with persistent Bottom Navigation.
- **Home Discovery, Library, Settings & Preferences**: Dedicated discovery sections and View All routes with language/genre personalization; removed the unnecessary search bar from the 17-language picker dialog; streamlined Library and Settings with local-only profile setup; restored native lock-screen ribbon-note icon (`R.drawable.small_icon`) and **Show Like on media card** toggle without any overlay permission.

**Full changelog**: https://github.com/OffensiveKrish/GUNGUN/compare/v2026.12.2...v2026.12.3

---v2026.12.2
# Gungun Music v2026.12.2 — Final Release (Native Language Browse & 17 Approved Languages)

## What's New
- **Fast Native Language Browse (`HomeViewModel`, `HomeScreen`)**: Replaced burst `youtubei/v1/search` requests (which hit Google automated-query rate limits and hung for 60s+) with YouTube Music's native `FEmusic_moods_and_genres_category` browse endpoint for 12 approved languages (`hi`, `bn`, `en`, `ta`, `te`, `pa`, `ml`, `kn`, `mr`, `gu`, `bho`, `bgc`), instant in-memory section caching, lightweight `10s`-timed fallback for the remaining 5 (`as`, `or`, `ur`, `sa`, `raj`), and direct `youtube_browse/...` navigation on "View all". Verified live with Bengali loading **Songs**, **Featured playlists**, and **Community playlists** in seconds.
- **Strict 17-Language Content Selection**: Restricted content-language selection across Mobile and TV (`WelcomeScreen`, `MultiSelectLanguageDialog`, `ContentSettings`) strictly to the 17 approved languages (`hi`, `bn`, `en`, `ta`, `te`, `pa`, `ml`, `kn`, `mr`, `gu`, `bho`, `as`, `or`, `ur`, `sa`, `raj`, `bgc`), removing all foreign languages, state presets, country names, flags, and regional names, and sanitizing saved codes at every read/write boundary.
- **Tests**: Updated `MusicLanguagesDefaultTest` to verify exact 17-language list and order, `sanitize()`, display formatting, and approved-only `defaultForRegion()`.

**Full changelog**: https://github.com/OffensiveKrish/GUNGUN/compare/v2026.12.1...v2026.12.2

---v2026.12.1
# Gungun Music v2026.12.1 — Language Feed Fix & Indian State Quick-Picker

## What's New
- **Fixed Language-Based Content Loading**: Clears stale `languageFeedSections` immediately on language changes with a `languageFeedGeneration` guard, stops `load()` from cancelling active identical fetches started by `init`, removes the duplicate `MusicLanguagesKey` write in onboarding finish, syncs `YouTube.locale` before reloading Home on language/country changes, logs `searchSummary` failures via `Timber.w`, scales the category cap (`max(12, count * 2)`, capped at 24), and adds a `YouTube.search(..., FILTER_SONG)` fallback when `searchSummary` fails or returns empty.
- **Prominent Language Shelves & Feedback**: Promotes selected language shelves right below Speed Dial and Recently Played (`102f`) using float sort keys so multi-section groups never interleave below `MoodAndGenres`, and adds inline **Loading music for …** progress and **Retry** cards.
- **Region- & Locale-Aware Default Fallback**: Added `MusicLanguages.defaultForRegion(countryCode, localeLanguage)` so empty preferences fall back by country/device language instead of hardcoded `hi` + `bn` — with zero location permissions or IP lookups.
- **Indian State Quick-Picker**: Added `INDIAN_STATE_PRESETS` covering all **28 Indian states and 8 union territories** and a horizontal **Quick pick by Indian state** chip row inside both `MultiSelectLanguageDialog` (`अA` button & Settings) and `WelcomeScreen` Page 2 (including `as`, `or`, `raj`, `bgc` pills).
- **Tests**: Added `MusicLanguagesDefaultTest` covering regional fallback and all 36 Indian state/UT presets.

**Full changelog**: https://github.com/OffensiveKrish/GUNGUN/compare/v2026.12.0...v2026.12.1

---v2026.12.0
# Gungun Music v2026.12.0 — December 2026 Release

Single consolidated release covering everything since `v2026.11.2`:

## What's New
- **Redesigned Gungun Music Recap**: Rebuilt `RecapDesignSystem`, `WrappedScreen`, and all Recap pages with drifting rose/coral/violet/amber/indigo glows, story progress bars, glass stat cards with tabular numerals, glowing artwork frames, ranked Top 5 leaderboards, animated equalizer pulse, status-bar & cutout clearance, `48.dp` circular Back/Mute controls, `ConclusionPage` summary stat tiles, `manager.dispose()` cleanup, a branded empty state when listening history is still building, dynamic skipping of empty categories, and per-year `wrapped_seen_year` tracking. Removed unused legacy Recap helpers (`AnimatedBackground.kt`, `AnimatedDecorativeElement.kt`, `AutoResizingText.kt`).
- **New First-Time Onboarding (`WelcomeScreen`)**: 3-page welcome flow with Gungun Music branding, interactive music language picker (`MusicLanguagesKey`), Skip / Next / Get Started controls, zero 1-frame Home flash, and `WelcomeSeenKey` persistence.
- **Rebranded Recap & Legacy MetroList Scrub**: Replaced old cover artwork with **Gungun Music Recap 2026** covers, dynamic `WrappedConstants.YEAR`, renamed Settings header, removed `metrolistdiscord` / `__metrolist_search_query__` / `METROLIST_*` fallbacks, and scrubbed legacy references across 34 locale XML files.
- **Redesigned Now Playing & Real-Time FFT Beat Visualizer**: 23-bar real-time PCM FFT beat visualizer (`BeatSpectrumAudioProcessor`, zero mic permissions), song-adaptive dynamic palette theming, unclipped rounded artwork shadow, single horizontal `Title + Artist | Queue | Favourite | More` row, ergonomic thumb-zone controls, and removed duplicate bottom toolbar.
- **New Gungun Music Brand Identity**: Sculptural 3D folded coral-to-orange musical note emblem matched to `Gungun Video` on `#111015` obsidian launcher/splash backgrounds across all icon densities, adaptive/monochrome layers, TV banner, docs, and in-app brand badges.
- **Removed Legacy Features & Gapless Playback**: Removed `Listen Together`, Home Quick Access pill row, Account popup dialog, Home top-bar Account icon, and Library filter chip row / 5 legacy tab screens; preserved all gapless track skipping & background playback improvements.

**Full changelog**: https://github.com/OffensiveKrish/GUNGUN/compare/v2026.11.2...v2026.12.0

---v2026.11.0
# KMP status update
Gungun-KMP remains in alpha, but tester feedback has been very positive. To try it, join our Discord and donate at least $1 to support development.

## Highlights
- Migrated networking to InnerTubeX with automatic client fallback (@nyxiereal)
- Reduced memory use and background work in large libraries, History, Cache, Android Auto, and audio processing (@makro17 @nyxiereal)
- Repaired older-version upgrades, Android Auto browsing, artist metadata, and YouTube channel switching (@nyxiereal)
- Improved login, account loading, uploads, downloads, caching, metadata editing, and playlist sync (@nyxiereal)
- Restored the classic app icon (@nyxiereal)

## New features
- Choose whether songs are added to the start or end of playlists (@nyxiereal)
- Added Zemer lyrics for Jewish music (@alltechdev)
- Added detailed, copyable playback error reports (@nyxiereal)
- Added a unified update prompt for standalone and KMP releases (@nyxiereal)
- Added Inception AI models and improved lyric translation output (@nyxiereal)
- Restored universal x86 and x86_64 support (@nyxiereal)

## Fixes and improvements
- Fixed missing or cropped artwork and improved timed and Cyrillic lyrics (@RizkLee @GameOn223 @Cocoa2219 @nyxiereal)
- Preserved manual metadata edits during refreshes and corrected Cache Playlist contents (@nyxiereal)
- Fixed repeat and shuffle with crossfade, Listen Together stutter, and paused queues restarting at the end (@nyxiereal)
- Fixed per-song volume normalization and improved playback recovery (@nyxiereal)
- Fixed dismissed media controls reappearing and several startup crashes (@nyxiereal)
- Protected local likes from incomplete sync responses and improved uploaded-song handling (@nyxiereal)
- Updated dependencies and CI (@nyxiereal)

New contributors: @RizkLee (#4277), @GameOn223 (#4269), and @makro17 (#4270)

**Full changelog**: https://github.com/OffensiveKrish/GUNGUN/compare/v13.6.3...v13.7.0

---v13.6.3

This is a hotfix release to fix borked lyrics and media controller. We apologize for the inconvenience.  

~ Gungun Team

---v13.6.2
# THE FUTURE OF GUNGUN
Gungun KMP is almost ready. We are ironing out the remaining bugs and preparing for release, but it is still at least a couple of weeks away.

# Major changes
- Fixed playback issues caused by changes that also broke official apps (@nyxiereal)
- Fixed playlist sync duplication and out-of-memory crashes (@kairosci)
- Improved automatic player configuration updates for future YouTube changes (@mostafaalagamy @nyxiereal)

## Notable new features
- Added handling for KMP updates and migrations (@nyxiereal)

## Other improvements
- Improved Android Auto voice search matching and radio queue generation (@FireLion137)
- Added an Android Auto search limit and optimized local searches to prevent out-of-memory crashes (@FireLion137)
- Fixed podcast playback errors (@kairosci)
- Fixed crossfade timing at non-default playback speeds (@kairosci)
- Fixed the app lingering in the background after it was closed (@kairosci)
- Fixed sleep timer dialog layouts and menus containing long translated text (@kairosci)
- Fixed the persistent shuffle setting not working (@SimoneFelici)
- Dimmed the repeat button when repeat is disabled (@arpitagarwal1301)
- Rounded the corners of exported lyrics images (@arpitagarwal1301)
- Updated dependencies (@nyxiereal)

## New Contributors
* @SimoneFelici made their first contribution in https://github.com/OffensiveKrish/GUNGUN/pull/4102
* @arpitagarwal1301 made their first contribution in https://github.com/OffensiveKrish/GUNGUN/pull/4178

**Full Changelog**: https://github.com/OffensiveKrish/GUNGUN/compare/v13.6.1...v13.6.2

---v13.6.1
# THE FUTURE OF GUNGUN
The new Kotlin Multiplatform version of Gungun is now in a good state, and we are aiming to release it within the next month. Until then, the current app will remain in maintenance mode and receive bug fixes and minor improvements.

# Major changes
- Improved playback reliability and recovery from YouTube player failures (@alltechdev @JASK625 @kairosci @mostafaalagamy @nyxiereal)
- Fixed black screens, startup crashes, and playback freezes (@kairosci @mostafaalagamy @nyxiereal)
- Improved Listen Together synchronization (@nyxiereal)

## Notable new features
- Added refreshed branding and an optional dynamic app icon (@mostafaalagamy)
- Added predictive back support and improved landscape scaling (@HansHolz09 @kairosci)

## Other improvements
- Fixed login, logout, and backup restoration issues (@mostafaalagamy @kairosci @nyxiereal)
- Fixed incorrect artist names, song durations, podcast metadata, and missing artwork (@alltechdev @kairosci @mostafaalagamy @nyxiereal)
- Fixed Android Auto freezes and playback delays (@kairosci)
- Fixed foreground service ANRs and multiple other crashes (@kairosci @mostafaalagamy)
- Fixed sleep timer crashes and restored saved defaults (@johannesbrauer @mostafaalagamy)
- Improved library sync performance and YouTube player compatibility (@mostafaalagamy @nyxiereal)

## New Contributors
* @HansHolz09 made their first contribution in https://github.com/OffensiveKrish/GUNGUN/pull/3837

**Full Changelog**: https://github.com/OffensiveKrish/GUNGUN/compare/v13.6.0...v13.6.1

---v13.5.0
# MAINTENANCE MODE
Gungun is currently in maintenance mode. This means we will only be fixing bugs and making minor improvements. Please do not submit PRs for new features or major changes, as they will not be accepted.

# Major changes
- Rewrote the Discord RPC integration again (@adrielGGmotion @nyxiereal)
- Fixed random playback issues and pauses (@DanielSchmerber @isotjs)
- Fixed liked songs, playlists, albums, search results, etc. not displaying properly (@adrielGGmotion @nyxiereal)

## Notable new features
- Added a toggle for automatic radio queue generation (@FireLion137)
- Added automatic tablet UI scaling (@kairosci)
- Toggle from repeat(1) to repeat(all) after song change (@sunjeetkajla)

## Other improvements
- Fixe covers not loading sometimes (@Arjuanto)
- Artist names are now split properly, and are now clickable (@kairosci)
- Fixed multiple crashes (@kairosci @nyxiereal)
- Improved audio normalization (@kairosci)
- Fixed search results not being combined properly (@kairosci)
- Fixed 'High quality' option not choosing the highest quality option (@kairosci)
- Fixed history sync not working (@kairosci)

## New Contributors
- @DanielSchmerber made their first contribution in https://github.com/OffensiveKrish/GUNGUN/pull/3777
- @Arjuanto made their first contribution in https://github.com/OffensiveKrish/GUNGUN/pull/3780

---v13.4.3
# MAINTENANCE MODE
Gungun is currently in maintenance mode. This means we will only be fixing bugs and making minor improvements. Please do not submit PRs for new features or major changes, as they will not be accepted.

# Major changes
- Rewrote the Discord RPC integration (@adrielGGmotion)
- Improved the look of playlist screens (@adrielGGmotion)
- Added a new playlist widget (@David-2765 @AntonioDionisio05)

## Notable new features
- Added proper apple music lyrics support (@adrielGGmotion)
- Added a normalization level selector (@Jeff0945)
- Added the ability to hide monthly/weekly most playlists (@isotjs)

## Other improvements
- Improve overall performance and stability (@adrielGGmotion @nyxiereal)
- Fixed devnagari lyrics not being displayed properly (@cloud-zip)
- Improve lyrics fetching speed (@nyxiereal)
- Fixed crashes and some memory leaks (@nyxiereal)
- Fixed images being low resolution for some users (@adrielGGmotion)
- Handle playlist paging properly (@kairosci)
- Multiple smaller improvements by @kairosci <3

## New Contributors
- @Jeff0945 made their first contribution in https://github.com/OffensiveKrish/GUNGUN/pull/3358

---v13.4.2
# MAINTENANCE MODE
Gungun is currently in maintenance mode. This means we will only be fixing bugs and making minor improvements. Please do not submit PRs for new features or major changes, as they will not be accepted.

# Major changes
- Fixed random crashes and some memory leaks (@nyxiereal)
- Fixed issues with uploading songs to YouTube (@kairosci)
- Fixed playback for uploaded songs (@punkscience)

## Notable new features
- EQ screen redesign and guided AutoEQ profile import (@ndellagrotte)
- Automatically create database backups before updates (@nyxiereal)

## Other improvements
- Improved support for Android Auto (@cmeka)
- Brought back the copy lyrics button for experimental lyrics (@nyxiereal)
- Fixed the re-sync button for experimental lyrics (@nyxiereal)
- Fixed listen together not working (@nyxiereal)
- Added back support for choosing an account upon login (@nyxiereal)
- Implemented concurrent fetching, fix lyrics fetch ordering, and optimize LyricsPlus server selection (@ibratabian17)
- Corrected the play-next shuffle order (@johannesbrauer)
- Improved the Android Auto icon (@ThatOneCalculator)

## New Contributors
- @ndellagrotte made their first contribution in https://github.com/OffensiveKrish/GUNGUN/pull/3487
- @cmeka made their first contribution in https://github.com/OffensiveKrish/GUNGUN/pull/3534
- @punkscience made their first contribution in https://github.com/OffensiveKrish/GUNGUN/pull/3517

---v13.4.1
# MAINTENANCE MODE
Gungun is currently in maintenance mode. This means we will only be fixing bugs and making minor improvements. Please do not submit PRs for new features or major changes, as they will not be accepted.

# Major changes
- Fixed cached songs showing up in the downloads playlist (@nyxiereal)
- Fixed multiple playback issues and prepared for YouTube's player changes (@mostafaalagamy @nyxiereal)

## Notable new features
- Added the ability to paste URLs to the search to play them directly (@nyxiereal)
- Added a search bar to the Library screen (@isotjs)
- Added a setting to bind pitch and speed together (@sasha-melech)
- Added support for Gemini voice playback (@FireLion137)
- Added an option choose the highest possible audio quality (@nyxiereal @kairosci)
- Added a button to create a playlist from the Library screen (@SunjeetKajla)

## Other improvements
- Moved the resync button to the lyrics menu (@nyxiereal)
- Properly reset player on IO errors (@kairosci)
- Multiple improvements to lyrics fetching and parsing (@kairosci @nyxiereal @ibratabian17)
- Made autoplay disablable from the settings (@kairosci)
- Fixed foreground/background service crashes (@kairosci)
- Fixed Play next not working (@johannesbrauer)
- Properly handle database updates on download removal (@kairosci)
- Use lyricsplus caching to lower server load (@binimum)
- Performance optimizations (@stopper2408)
- Prefetch lyrics for the next song if currently viewing lyrics (@nyxiereal)
- Fixed multiple issues with Listen Together (@nyxiereal)
- Fixed multiple issues with the experimental lyrics (@nyxiereal)
- Fixed pause music on task clear not working (@nyxiereal)

## New Contributors
* @ibratabian17 made their first contribution in https://github.com/OffensiveKrish/GUNGUN/pull/3474
* @sasha-melech made their first contribution in https://github.com/OffensiveKrish/GUNGUN/pull/3301
* @FireLion137 made their first contribution in https://github.com/OffensiveKrish/GUNGUN/pull/3500
* @binimum made their first contribution in https://github.com/OffensiveKrish/GUNGUN/pull/3493
* @stopper2408 made their first contribution in https://github.com/OffensiveKrish/GUNGUN/pull/3506
* @SunjeetKajla made their first contribution in https://github.com/OffensiveKrish/GUNGUN/pull/3505

**Full Changelog**: https://github.com/OffensiveKrish/GUNGUN/compare/v13.4.0...v13.4.1
---v13.4.0
# MAINTENANCE MODE
Gungun is currently in maintenance mode. This means we will only be fixing bugs and making minor improvements. Please do not submit PRs for new features or major changes, as they will not be accepted.

No, this is not an April Fools joke, even though this update is being released on April 1st.

We are working on something big for the future of Gungun - this is not the end of the project.

# Major changes
- Multiple playback fixes and reliability improvements (@alltechdev)
- Revamped the entire Lyrics engine, improving lyric accuracy and usability (@adrielGGmotion)
- Fixed multiple crash issues (@kairosci, @nyxiereal)
- Multiple improvements to Android Auto support (@andker87)
- Fixed multiple grammar and text inconsistency issues in the project (@TheRebo)

## Notable new features
- Added support for treating cached songs as offline songs (@kairosci)
- Added music alarm scheduling (@0xarchit)
- Added miniplayer styles (@johannesbrauer)
- Added a button to copy all song lyrics to the clipboard (@kairosci)
- Added a time transfer feature to move listening time between songs in the stats page (@finley-webber)
- Added customization support for the AI prompt used for translations (@nyxiereal)
- Added a notification-based music recognition for the QS tile shortcut (@isotjs)

## Other improvements
- Fixed incorrect artist order for multi-artist songs (@AntonioDionisio05)
- Fixed playtime in the stats page not being fully visible (@David-2765)
- Improved radio to start seamlessly when initiated from the currently playing track (@luigiwwmf)
- Improved the UI for tablets (@adrielGGmotion)
- Improved the About Screen layout (@adrielGGmotion)
- Fixed ghost adds on playlists (@johannesbrauer)
- Improved search focus and navigation behavior (@saivijaychandan)
- Added album navigation on song title click regardless of play source (@gergesh)
- Prevented UI state reset when switching apps (@mostafaalagamy)
- Restored the Daily Discover title in the Home screen (@mostafaalagamy)
- Fixed listen together audio choppiness (@nyxiereal)
- Redesigned romanization and account settings (@omardotdev)
- Improved the design of the sleep timer dialog (@johannesbrauer)
- Redesigned some components to use Material 3 Expressive (@johannesbrauer)
- Fixed links in the README (@Lolen10 @nyxiereal)

## New Contributors
* @AntonioDionisio05 made their first contribution in https://github.com/OffensiveKrish/GUNGUN/pull/3255
* @David-2765 made their first contribution in https://github.com/OffensiveKrish/GUNGUN/pull/3271
* @luigiwwmf made their first contribution in https://github.com/OffensiveKrish/GUNGUN/pull/3293
* @gergesh made their first contribution in https://github.com/OffensiveKrish/GUNGUN/pull/3300
* @Lolen10 made their first contribution in https://github.com/OffensiveKrish/GUNGUN/pull/3328

**Full Changelog**: https://github.com/OffensiveKrish/GUNGUN/compare/v13.3.0...v13.3.1
---v13.3.0
# Major changes
- Implemented song upload and delete functionality (@alltechdev)
- Multiple playback fixes and reliability improvements (@alltechdev, @mostafaalagamy)
- Fixed proguard rules causing issues with Reproducible Builds (@nyxiereal)
- Fixed proguard rules removing Listen Together protobuf classes (@mostafaalagamy)
- Added a playlist export option to the playlist context menu (@nyxiereal)

## Notable new features
- Added a Play all action for the stats page (@isotjs)
- Added a quick settings tile for recognizing music (@nyxiereal)
- Added automatic sleep timer options and integrated fade-out volume handling (@isotjs)
- Added a profile search filter (@alltechdev)
- Added channel subscriptions for podcasts and artists (@alltechdev)

## Other improvements
- Fixed cached images not clearing properly and cached covers not showing when offline (@nyxiereal)
- Removed useless and stale strings from the codebase (@nyxiereal)
- Refined the song details view (@omardotdev)
- Added support for Mistral AI models (@nyxiereal)
- Redesigned the lastfm integration settings (@omardotdev)
- Fixed importing csv files crashing the app (@nyxiereal)
- Prevent guest playback while in listen together (@nyxiereal)
- Fixed podcasts not working for logged-out users (@alltechdev)
- Updated dependencies (@nyxiereal)

## New Contributors
* @isotjs made their first contribution in https://github.com/OffensiveKrish/GUNGUN/pull/3090

**Full Changelog**: https://github.com/OffensiveKrish/GUNGUN/compare/v13.2.1...v13.3.0
---v13.2.1
>[!WARNING]
>Listen Together doesn't work in v13.2.1! Use v13.2.0 if you need it.

## Hot Fixes
- Fix interface lag issue
- Fix navigate local playlists pinned in speed dial
- Removed "cache songs only after playback has started" option

**Full Changelog**: https://github.com/OffensiveKrish/GUNGUN/compare/v13.2.0...v13.2.1
---v13.2.0
# Major changes
- Fixed playback breaking due to YouTube's February 2026 n-transform changes (@alltechdev)
- Added full podcast library support (@mostafaalagamy & @alltechdev)
- Redesigned loading, Changelog, and About screens (@adrielGGmotion)
- Improved app startup time via parallelized home screen loading (@mostafaalagamy)

## Notable new features
- Added an option to cache songs only after playback has started (@kairosci)
- Added a music recognizer home screen widget (@mostafaalagamy)
- Rewrote music recognizer in pure Kotlin, removing NDK dependency and reducing APK size (@mostafaalagamy)
- Overhauled lyrics: added LyricsPlus provider, AI lyric fixes, untranslation support, and provider priority settings (@nyxiereal)
- Changed listen together to use protobuf, lowering latency and improving reliability (@nyxiereal)
- Added auto-approve setting for listen together song requests (@nyxiereal)
- Added an option to persist the sleep timer default value (@johannesbrauer)
- Added a dialog on logout to keep or clear library data (@alltechdev)

## Other improvements
- Fixed backup restore causing playback errors due to stale auth credentials (@alltechdev)
- The CSV import dialog is now scrollable (@kairosci)
- Fixed Android 15 foreground service crashes (@kairosci)
- Fixed a crash on the About screen on some devices (@mostafaalagamy)
- Fixed home screen playlist navigation routing to wrong screen (@mostafaalagamy)
- Fixed crash when creating local playlists (@mostafaalagamy)

## New Contributors
* @johannesbrauer made their first contribution in https://github.com/OffensiveKrish/GUNGUN/pull/2991

**Full Changelog**: https://github.com/OffensiveKrish/GUNGUN/compare/v13.1.1...v13.2.0
