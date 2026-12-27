/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.ui.component

import com.gungun.music.ui.screens.Screens

private val FULLSCREEN_MODAL_ROUTES = setOf(
    "wrapped",
    "login",
    "switch_channel",
)

private val GLOBAL_UTILITY_ROUTES = setOf(
    "settings",
    "account",
    "equalizer",
    "eq_wizard",
    "spotify_import",
)

private val HOME_CHILD_ROUTES = setOf(
    "trending_now",
    "charts_screen",
    "new_release",
    "mood_and_genres",
)

private val HOME_CHILD_PREFIXES = listOf(
    "discover/",
    "browse/",
    "youtube_browse/",
)

private val LIBRARY_CHILD_ROUTES = setOf(
    "history",
    "stats",
    "followed_artists",
    "recognition_history",
)

private val LIBRARY_CHILD_PREFIXES = listOf(
    "local_playlist/",
    "auto_playlist/",
    "top_playlist/",
    "cache_playlist/",
)

/**
 * Determines whether the persistent bottom navigation bar should be visible.
 * Always keeps bottom navigation visible across main and secondary app screens,
 * hiding only on fullscreen modal flows or while the on-screen keyboard is active.
 */
fun shouldShowBottomNavigation(
    currentRoute: String?,
    isImeVisible: Boolean,
): Boolean {
    if (isImeVisible) return false
    if (currentRoute == null) return true
    if (currentRoute in FULLSCREEN_MODAL_ROUTES) return false
    if (currentRoute == "recognition" || currentRoute.startsWith("recognition?")) return false
    return true
}

/**
 * Determines whether a screen allows showing the top-level chrome rail / scaffold chrome
 * (excluding fullscreen modal routes such as wrapped, login, or audio recognition).
 */
fun isFullscreenModalRoute(currentRoute: String?): Boolean {
    if (currentRoute == null) return false
    return currentRoute in FULLSCREEN_MODAL_ROUTES ||
        currentRoute == "recognition" ||
        currentRoute.startsWith("recognition?")
}

/**
 * Returns true if [currentRoute] is a global utility destination (e.g. Settings or Equalizer)
 * that should not be saved onto a bottom-navigation tab's restored back stack.
 */
fun isGlobalUtilityRoute(currentRoute: String?): Boolean {
    if (currentRoute == null) return false
    return currentRoute in GLOBAL_UTILITY_ROUTES || currentRoute.startsWith("settings/")
}

/**
 * Resolves which top-level tab (`home`, `search_input`, `library`) should be highlighted
 * for the active [currentRoute], preserving [lastMainTabRoute] across shared detail pages
 * like albums, artists, online playlists, or settings.
 */
fun resolveSelectedMainTabRoute(
    currentRoute: String?,
    lastMainTabRoute: String = Screens.Home.route,
): String {
    val fallback = normalizeMainTabRoute(lastMainTabRoute)
    if (currentRoute.isNullOrBlank()) return fallback

    return when {
        currentRoute == Screens.Home.route ||
            currentRoute in HOME_CHILD_ROUTES ||
            HOME_CHILD_PREFIXES.any { currentRoute.startsWith(it) } -> Screens.Home.route

        currentRoute == Screens.Search.route ||
            currentRoute.startsWith("search/") -> Screens.Search.route

        currentRoute == Screens.Library.route ||
            currentRoute in LIBRARY_CHILD_ROUTES ||
            LIBRARY_CHILD_PREFIXES.any { currentRoute.startsWith(it) } -> Screens.Library.route

        else -> fallback
    }
}

private fun normalizeMainTabRoute(route: String?): String =
    when (route) {
        Screens.Search.route -> Screens.Search.route
        Screens.Library.route -> Screens.Library.route
        else -> Screens.Home.route
    }
