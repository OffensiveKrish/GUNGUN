# Gungun (গুনগুন) Music v2026.11.4

This release delivers the redesigned first-time **Gungun Music** onboarding experience (mobile & Android TV remote ready), **Gungun Music Recap** rebrand with zero legacy MetroList branding, the redesigned Now Playing screen with real-time PCM FFT beat visualizer and song-adaptive dynamic palette theming, and the sculptural 3D coral **Gungun Music** logo & obsidian launcher icon.

## What's New
- **New First-Time Onboarding Experience (`WelcomeScreen`)**:
  - 3-page swipeable introduction featuring Gungun Music branding, drifting coral/sunset/violet ambient aurora glows, pulsing soundwave bars, and crisp modern typography.
  - Page 1 welcomes users to **Gungun Music** (`গুনগুন · Every Mood Has a Melody.`) with core highlights (`Ad-Free`, `Synced Lyrics`, `Offline Mode`, `17+ Languages`).
  - Page 2 lets users personalize their discovery with an interactive language picker (`Hindi`, `Bengali`, `English`, `Punjabi`, `Tamil`, `Telugu`, `Malayalam`, `Kannada`, `Marathi`, `Gujarati`, `Bhojpuri`, `Urdu`) saved directly to `MusicLanguagesKey`.
  - Page 3 showcases **Real-Time Beat Player**, **Playlists, Artists & Offline**, and **Personalized Yearly Recap**.
  - Includes **Skip**, **Next**, and **Get Started** controls, zero 1-frame Home flash on first launch, smooth fade transitions, and permanent `WelcomeSeenKey` persistence so returning users go straight to Home.
  - Full **Android TV & D-pad remote navigation** support: auto-focused primary CTA, visible focus rings with subtle lift on `Skip`, language pills, and `Next` / `Get Started`, `DPAD_LEFT` / `DPAD_RIGHT` page switching, and centered max-width layouts for widescreen displays.
- **Rebranded Gungun Music Recap (Legacy MetroList Removal)**:
  - Completely separated from first-time launch: the Recap card only auto-appears at year-end (Dec/Jan) after onboarding is complete **and** the user has real listening history (`totalPlayTimeMs > 0`), with a direct dismiss `×` button on the card.
  - Replaced both `"METROLIST WRAPPED 2025"` cover images with new **Gungun Music Recap 2026** artwork (`wrapped_playlistv1.png`, `wrapped_playlistv2.png`).
  - Switched `WrappedConstants.YEAR` dynamically to `LocalDate.now().year`, redesigned `WrappedIntro`, `ConclusionPage` (fixed full-color emblem), `PlaylistPage`, and the Home Recap card, renamed Settings → Content header to **Gungun Music Recap**, and removed the hardcoded `"2-p9DM2Xvsc"` track ID.
  - Removed `metrolistdiscord` deep link scheme, `__metrolist_search_query__` prefix, and `METROLIST_*` build env var fallbacks, and scrubbed legacy `MetroList` / `MO Agamy` / `মেট্রোলিস্ট` / `متروليست` / `2025` values across **34 locale XML files**.
- **Redesigned Now Playing Screen & Real-Time FFT Beat Visualizer**:
  - Header (`Minimize | "Now Playing" | Cast / Media Output`), clean rounded square artwork with unclipped shadow, **23-bar real-time PCM FFT beat visualizer** (`BeatSpectrumAudioProcessor` — zero mic permissions, zero audio modifications, 60–120 Hz canvas interpolation + subtle bass-onset Play/Pause pulse), **song-adaptive dynamic palette theming**, single horizontal `Title + Artist | Queue | Favourite | More` row, and ergonomic thumb-zone controls (`52dp` bottom clearance).
  - Duplicate bottom toolbar removed; `Lyrics` / `Hide lyrics`, `Download`, and `Sleep timer` stay accessible in `More` (`PlayerMenu`).
- **New Gungun Music Brand Identity**:
  - Sculptural 3D folded coral-to-orange musical note emblem matched optically to `Gungun Video` on `#111015` obsidian launcher/splash backgrounds across all icon densities, adaptive/monochrome layers, TV banner, docs, and in-app brand badges.

## Retained Highlights
- **Legacy Features Removed**: `Listen Together`, Home Quick Access pill row, Account popup dialog, Home top-bar Account icon, and Library filter chip row / legacy tab screens stay removed.
- **Gapless Track Skipping & Uninterrupted Background Playback**: `StreamSingleFlight`, adjacent-track prefetching, `playQueue()` generation guards, pre-buffered crossfade, cached hot-path preferences, `STATE_ENDED` fix, and tuned `DefaultLoadControl`.

## Download
- `Gungun-Music-Release-v2026.11.4.apk` — Official signed universal release build (`com.gungun.music`, R8 minified — updates existing installs in-place)

## Verification
- `:innertube:test`: 37/37 passed
- `:app:testFossDebugUnitTest`: 208/208 passed
- Builds: `:app:assembleFossRelease`, `:app:compileGmsDebugKotlin`, and unit test compilation succeeded
- Verified live on `moto g57 power` (`ZD222W4BW3`): onboarding pages, language personalization, `Get Started` transition into personalized Home (`HINDI Top Charts`), second launch skipping onboarding directly to Home, and zero crashes.

**Full Changelog**: https://github.com/OffensiveKrish/GUNGUN/compare/v2026.11.2...v2026.11.4
