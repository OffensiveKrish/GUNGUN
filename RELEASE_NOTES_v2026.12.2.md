# Gungun (গুনগুন) Music v2026.12.2 — Final Release

Final release delivering fast, rate-limit-free **native language browsing** and strict **17-language** content selection across Mobile and TV.

## What's New
- **Fast Native Language Browse (`HomeViewModel`, `HomeScreen`)**:
  - Replaced burst `youtubei/v1/search` queries (which triggered Google rate limits/CAPTCHAs and hung on 60s timeouts) with YouTube Music's **native `FEmusic_moods_and_genres_category` browse endpoint** (`YouTube.browse`), loading curated shelves in **1 fast request** per language.
  - Native browse enabled for 12 approved languages (`hi`, `bn`, `en`, `ta`, `te`, `pa`, `ml`, `kn`, `mr`, `gu`, `bho`, `bgc`) with instant in-memory section caching (`languageBrowseCache`), plus lightweight `10s`-timed fallback for the remaining 5 (`as`, `or`, `ur`, `sa`, `raj`).
  - Removed the `.take(8)` cap so all 17 languages can load cleanly, and wired `onViewAllClick` to open native `youtube_browse/...` pages directly.
- **Strict 17-Language Content Selection (`MusicLanguages`, `MultiSelectLanguageDialog`, `WelcomeScreen`, `ContentSettings`, `MainActivity`)**:
  - Shows **only** the 17 approved languages in exact order:
    1. Hindi – हिन्दी
    2. Bengali – বাংলা
    3. English
    4. Tamil – தமிழ்
    5. Telugu – తెలుగు
    6. Punjabi – ਪੰਜਾਬੀ
    7. Malayalam – മലയാളം
    8. Kannada – ಕನ್ನಡ
    9. Marathi – मराठी
    10. Gujarati – ગુજરાતી
    11. Bhojpuri – भोजपुरी
    12. Assamese – অসমীয়া
    13. Odia – ଓଡ଼ିଆ
    14. Urdu – اردو
    15. Sanskrit – संस्कृतम्
    16. Rajasthani – राजस्थानी
    17. Haryanvi – हरियाणवी
  - Removed all foreign languages, country names, flags, state names, and regional presets.
  - Added `MusicLanguages.sanitize()` at every DataStore read/write boundary and restricted `defaultForRegion()` strictly to approved codes.
  - Updated `WelcomeScreen` Page 2 to display all 17 approved languages (including Sanskrit) with TV/D-pad focus rings preserved.

## Download
- `Gungun-Music-Release-v2026.12.2.apk` — Official signed universal release build (`com.gungun.music`, R8 minified — updates existing installs in-place)
  - Size: `23,812,463` bytes
  - SHA-256: `eadb4f693b3e1daf27640c57c0d549e6fe0943bfdc2306e76c1f0583315cc58c`

## Verification
- `:innertube:test`: 37/37 passed
- `:app:testFossDebugUnitTest`: 212/212 passed
- Builds: `:app:assembleFossRelease` and `:app:compileGmsDebugKotlin` succeeded
- Native Bengali browse verified live on `moto g57 power` (`ZD222W4BW3`): loaded **Songs**, **Featured playlists**, and **Community playlists** right below Recently played in seconds with zero crashes.
- Updated in-place on `moto g57 power` (`ZD222W4BW3`) to `v2026.12.2`.

**Full Changelog**: https://github.com/OffensiveKrish/GUNGUN/compare/v2026.12.1...v2026.12.2
