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

- **Symbol**: The **Gungun Music Note Mark** — a sculptural 3D folded coral-to-orange musical note matching the Gungun ecosystem brand identity (`Gungun Video` sibling lockup).
- **Palette**:
  - Coral Rose Highlight: `#FF2D65`
  - Warm Coral Orange: `#FF6E4E`
  - Obsidian Icon Base: `#110E14`
  - Primary Accent (`DefaultThemeColor`): `#D92B5A`
- **Wordmark**: `assets/gungun_music_logo.png` (full dark banner), `assets/gungun_music_logo_dark.png` (transparent, white text), `assets/gungun_music_logo_light.png` (transparent, dark text), and in-app `GungunBrandBadge` + `GungunWordmark` (`ui/component/GungunBrandLogo.kt`).

---

## 4. Brand Assets & Repository Paths

| Asset | Path in Repository | Description |
| :--- | :--- | :--- |
| **Primary Logo Banner** | `assets/gungun_music_logo.png` | Full 1200x420 dark banner (`Gungun` + `MUSIC` pill) |
| **Dark/Light Transparent Logos** | `assets/gungun_music_logo_dark.png` / `_light.png` | 1200x420 transparent wordmark lockups |
| **Isolated Symbol** | `assets/gungun_music_symbol.png` & `res/drawable/gungun_music_symbol.png` | 3D folded coral musical note RGBA |
| **Icon Master (1024x1024)** | `assets/gungun_music_icon_1024.png` | Obsidian dark icon with subtle coral radial glow |
| **Official Application Icon** | `fastlane/metadata/android/en-US/images/icon.png` | High-resolution master squircle icon (512x512) |
| **Splash Logo** | `app/src/main/res/drawable/ic_launcher_foreground.png` | Full-color note centered on `#110E14` splash |
| **Adaptive Icon Foreground** | `app/src/main/res/drawable/ic_launcher_foreground.png` | Android adaptive icon layer (432x432 RGBA) |
| **Adaptive Icon Background** | `app/src/main/res/drawable/ic_launcher_background_v31.xml` | Adaptive icon obsidian + coral glow vector background |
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
