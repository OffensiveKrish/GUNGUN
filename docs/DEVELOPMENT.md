# Gungun (গুনগুন) Music — Development Guide

Welcome to the Gungun Music developer documentation. This document establishes engineering guidelines, architecture patterns, and contribution best practices.

---

## 1. Code Style & Engineering Standards

- **Kotlin Best Practices**: Use idiomatic Kotlin features (data classes, sealed interfaces, extension functions, coroutines, and Flow).
- **Immutability First**: State exposed by ViewModels should always be immutable (`StateFlow<T>`), keeping mutable primitives (`MutableStateFlow<T>`) private.
- **Separation of Concerns**:
  - UI Composables should only render state and forward user events via lambdas.
  - ViewModels handle business logic and dispatch asynchronous operations to dedicated repositories.
  - Repositories mediate between Room Database and the InnerTube network client.

---

## 2. Jetpack Compose Guidelines

- **Recomposition Optimization**:
  - Always mark model collections with `@Immutable` or `@Stable` to prevent redundant recompositions.
  - Use `remember` and `derivedStateOf` for expensive computations inside Composable functions.
  - Use `key` inside `LazyColumn` and `LazyRow` items to maintain list scroll positions and prevent layout jank.
- **Material 3 Theming**:
  - Avoid hardcoded color values (`Color.Red`, `Color.White`). Always reference semantic colors from `MaterialTheme.colorScheme` (`primary`, `surface`, `onSurface`, `surfaceVariant`, `outline`).

---

## 3. Localization & Strings

- **Default English Strings**:
  All new user-facing strings must be defined in `app/src/main/res/values/gungun_strings.xml`.
- **String Keys**:
  Follow standard snake_case naming conventions: `home_trending_title`, `player_queue_empty`, `action_listen_together`.
- **Regional Languages**:
  Translations are organized under `app/src/main/res/values-<lang>/gungun_strings.xml`.

---

## 4. Room Database & Schema Migrations

- The database definition resides in `com.gungun.music.db.AppDatabase`.
- When modifying database entities (`Song`, `Artist`, `Album`, `Playlist`, `History`):
  1. Increment the database `version` in `@Database`.
  2. Implement a targeted `Migration(from, to)` in `AppDatabase.kt`.
  3. Verify that user data is preserved across migrations.

---

## 5. Adding New Indian Languages

To add or update regional Indian language support:
1. Update `com.gungun.music.models.MusicLanguages`:
   ```kotlin
   MusicLanguage("code", "English Name", "Native Script")
   ```
2. Update the query generation logic in `HomeViewModel.getCategoriesForLanguage` to define localized category feeds.
