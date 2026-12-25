# Gungun (গুনগুন) Music — Brand Identity & Guidelines

## 1. Brand Identity

- **Official Application Name**: Gungun Music
- **Native Bengali Name**: গুনগুন (Gungun)
- **Tagline**: *Every Mood Has a Melody.*
- **Lead Developer & Maintainer**: Krishnendu Samanta ([@OffensiveKrish](https://github.com/OffensiveKrish))
- **Email**: [krishsamanta1997@gmail.com](mailto:krishsamanta1997@gmail.com)
- **Official Repository**: [https://github.com/OffensiveKrish/GUNGUN](https://github.com/OffensiveKrish/GUNGUN)

---

## 2. Meaning & Cultural Context

"**Gungun**" (গুনগুন) is a musical Bengali expression denoting humming a melodious tune softly to oneself. The application is designed to be the ultimate companion for music lovers, blending contemporary global streaming technologies with Indian regional music discovery.

---

## 3. Visual Mark & Palette

- **Symbol**: The **Gungun Resonance Mark** — a minimalist geometric open **"G"** curving seamlessly into a horizontal center arm that cradles two rounded vertical soundwave bars.
- **Gradient (Gungun Aurora)**:
  - Rose Highlight: `#F23A60`
  - Brand Crimson: `#9F1239`
  - Deep Plum Base: `#26092C`
  - Primary Accent (`DefaultThemeColor`): `#D92B5A`
- **Wordmark**: Vector `GungunBrandBadge` paired with tight-tracked bold **"Gungun"** wordmark and a baseline-aligned rose resonance dot (`GungunWordmark` composable in `ui/component/GungunBrandLogo.kt`).

---

## 4. Brand Assets & Repository Paths

| Asset | Path in Repository | Description |
| :--- | :--- | :--- |
| **Official Application Icon** | `fastlane/metadata/android/en-US/images/icon.png` | High-resolution master squircle icon (512x512) |
| **In-App Vector Mark** | `app/src/main/res/drawable/ic_gungun_mark.xml` | Crisp 24dp vector mark (viewport 66x66) |
| **Splash Logo Vector** | `app/src/main/res/drawable/app_logo.xml` | 3-path VectorDrawable for light & dark API 31+ splash |
| **Adaptive Icon Foreground** | `app/src/main/res/drawable/ic_launcher_foreground.png` | Android adaptive icon layer (432x432 RGBA) |
| **Adaptive Icon Background** | `app/src/main/res/drawable/ic_launcher_background_v31.xml` | Adaptive icon Aurora gradient vector background |
| **Monochrome Themed Icon** | `app/src/main/res/drawable/ic_launcher_monochrome.png` | Android 13+ themed home screen icon |
| **Notification Silhouette** | `app/src/main/res/drawable/small_icon.png` | 96x96 white status-bar silhouette |
| **Wordmark PNGs** | `assets/app_brand_logo*.png` & `app/src/main/res/drawable/app_brand_logo*.png` | Light, dark, and default wordmarks |
| **TV Banner** | `app/src/main/res/mipmap-xhdpi/tv_banner.png` | Android TV leanback banner (320x180) |
| **Web Favicon** | `docs/favicon.png` | 64x64 favicon for GitHub Pages landing site |
| **Store Metadata (Fastlane)** | `fastlane/metadata/android/*/title.txt` | Standardized to "Gungun" |

---

## 5. Package Identifier & Domain Names

- **Android Application ID**: `com.gungun.music`
- **Official Deep Linking Host**: `gungun.app`
- **Discord OAuth Scheme**: `gungundiscord://`
- **Export Directory**: `Documents/GungunExports/`
