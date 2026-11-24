# Gungun (গুনগুন) Music — Build & Compilation Guide

This document outlines prerequisites, environment configuration, build variants, and steps to build Gungun Music from source.

---

## 1. Prerequisites

- **Java Development Kit (JDK)**: JDK 21 (Temurin, Azul Zulu, or OpenJDK 21 recommended).
- **Android SDK**:
  - `compileSdk`: 35
  - `minSdk`: 26 (Android 8.0 Oreo)
  - `targetSdk`: 35 (Android 15)
  - Android Build Tools 35.0.0
  - Android NDK (if building custom native libraries)
- **Git**: Latest version with submodule support.

---

## 2. Cloning the Repository

```bash
git clone https://github.com/OffensiveKrish/GUNGUN.git
cd GUNGUN
git submodule update --init --recursive
```

---

## 3. Product Flavors

Gungun Music supports three distinct build flavors:

| Flavor | Description | Google Services Included |
| :--- | :--- | :---: |
| **`foss`** *(Recommended)* | 100% Free and Open Source build. No proprietary Google Play Services dependencies. Includes in-app updater. | ❌ No |
| **`gms`** | Includes Google Cast (Chromecast) and Google Play Services integration. | ✅ Yes |
| **`izzy`** | Tailored for IzzyOnDroid F-Droid repository distribution without in-app self-updater. | ❌ No |

---

## 4. Building with Gradle

### A. Debug Builds (For Local Testing)

To build a debug APK with the persistent debug keystore:

```bash
# Generate the debug keystore if not already present
keytool -genkeypair -v -keystore app/persistent-debug.keystore \
  -storepass android -keypass android -alias androiddebugkey \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -dname "CN=Gungun Debug,O=Gungun,C=IN"

# Assemble FOSS Debug APK
./gradlew :app:assembleFossDebug
```

Output APK will be located at:
`app/build/outputs/apk/universalFoss/debug/app-universal-foss-debug.apk`

---

### B. Release Builds (For Production)

To assemble an unsigned or release-signed APK:

```bash
./gradlew :app:assembleFossRelease
```

Output APK:
`app/build/outputs/apk/universalFoss/release/app-universal-foss-release.apk`

---

## 5. Environment Variables & Customization

The build process dynamically respects the following optional environment variables:

| Variable | Description | Default |
| :--- | :--- | :--- |
| `GUNGUN_APPLICATION_ID` | Overrides the Android `applicationId` | `com.gungun.music` |
| `GUNGUN_APP_NAME` | Overrides the visible application title | `Gungun Music` |
| `GUNGUN_BUILD_COMMIT` | 7-character Git commit hash to embed in the app | Automatically detected via Git |
| `GUNGUN_DEBUG_KEYSTORE_PATH` | Path to custom debug keystore | `app/persistent-debug.keystore` |
| `GUNGUN_DEBUG_KEYSTORE_PASSWORD`| Keystore password | `android` |
| `GUNGUN_DEBUG_KEY_ALIAS` | Key alias | `androiddebugkey` |
| `GUNGUN_DEBUG_KEY_PASSWORD` | Key password | `android` |

---

## 6. GitHub Actions CI/CD Build Verification

GitHub Actions workflows are located in `.github/workflows/`:
- **`build.yml`**: Nightly and automated CI builds across all flavors.
- **`build_pr.yml`**: Smoke test and compilation verification for incoming Pull Requests.
- **`release.yml`**: Official production release builder and asset packager.
