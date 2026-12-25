# Gungun (গুনগুন) Music v2026.12.1

Fixes language-based content loading on Home, adds zero-permission region- and locale-aware default music languages, and introduces a one-tap **Indian State quick-picker** covering all **28 Indian states and 8 union territories**.

## What's New
- **Fixed Language-Based Content Loading (`HomeViewModel`, `MainActivity`)**:
  - Clears stale `languageFeedSections` immediately when languages change and protects state updates with a `languageFeedGeneration` guard.
  - Prevents `load()` from cancelling and restarting an identical in-flight fetch started by `init`, and removes the duplicate `MusicLanguagesKey` write on onboarding finish.
  - Syncs `YouTube.locale` before reloading Home on `AppLanguageKey` / `ContentLanguageKey` / `ContentCountryKey` changes.
  - Logs `searchSummary` errors with `Timber.w`, scales the category cap dynamically (`max(12, count * 2)`, capped at 24), and falls back to `YouTube.search(..., FILTER_SONG)` if `searchSummary` fails or filters down to zero items.
- **Prominent Language Shelves & Feedback (`HomeScreen`)**:
  - Moves selected language shelves to weight `102f` (right after Speed Dial and Recently Played) using float sort keys so multi-section groups never interleave below `MoodAndGenres`.
  - Adds inline **Loading music for …** progress and **Retry** cards so language switches always give clear feedback.
- **Region- & Locale-Aware Default Fallback (`MusicLanguages.defaultForRegion`)**:
  - Replaces the hardcoded `hi` + `bn` default with country + device-language fallback (zero location permissions or IP lookups).
  - For `IN`, pairs a supported regional Indian device language with `hi`, or defaults to `hi` + `en`; supports `BD`, `PK`, `NP`, `LK`, `JP`, `KR`, `ID`, `TR`, `IT`, Spanish/French/German/Portuguese/Russian/Chinese/Arabic regions, English regions, and unknown-region fallback.
- **Indian State Quick-Picker (`INDIAN_STATE_PRESETS`)**:
  - Adds presets for all **28 Indian states and 8 union territories** inside both `MultiSelectLanguageDialog` (Home `अA` button & Settings → Content → Music Languages) and `WelcomeScreen` Page 2.
  - Adds `as`, `or`, `raj`, and `bgc` pills to `WelcomeScreen` so every state's selected languages highlight cleanly.

## Download
- `Gungun-Music-Release-v2026.12.1.apk` — Official signed universal release build (`com.gungun.music`, R8 minified — updates existing installs in-place)
  - Size: `23,812,939` bytes
  - SHA-256: `064049f04e245ebdc0d24407cf0d04c4e1d91af14b0f00c134f3748c005dc356`

## Verification
- `:innertube:test`: 37/37 passed
- `:app:testFossDebugUnitTest`: 213/213 passed
- Builds: `:app:assembleFossRelease` and `:app:compileGmsDebugKotlin` succeeded
- Updated in-place on `moto g57 power` (`ZD222W4BW3`); live UI check pending screen unlock.

**Full Changelog**: https://github.com/OffensiveKrish/GUNGUN/compare/v2026.12.0...v2026.12.1
