package com.gungun.music.ui.component

import com.gungun.music.ui.screens.Screens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationStateHelperTest {

    @Test
    fun `bottom navigation stays visible across main tabs and secondary screens`() {
        val visibleRoutes = listOf(
            null,
            Screens.Home.route,
            Screens.Search.route,
            Screens.Library.route,
            "search/arijit",
            "charts_screen",
            "new_release",
            "discover/trending",
            "mood_and_genres",
            "album/MPREb_123",
            "artist/UC_abc?isPodcastChannel=false",
            "online_playlist/VL123",
            "local_playlist/uuid-1",
            "auto_playlist/liked",
            "history",
            "stats",
            "settings",
            "settings/appearance",
            "equalizer",
            "account",
        )

        visibleRoutes.forEach { route ->
            assertTrue(
                "Expected bottom nav visible for route=$route when IME is hidden",
                shouldShowBottomNavigation(currentRoute = route, isImeVisible = false),
            )
        }
    }

    @Test
    fun `bottom navigation hides whenever keyboard IME is visible`() {
        val routes = listOf(
            null,
            Screens.Home.route,
            Screens.Search.route,
            Screens.Library.route,
            "search/lata",
            "settings",
            "local_playlist/p1",
        )

        routes.forEach { route ->
            assertFalse(
                "Expected bottom nav hidden for route=$route when IME is visible",
                shouldShowBottomNavigation(currentRoute = route, isImeVisible = true),
            )
        }
    }

    @Test
    fun `bottom navigation hides only on fullscreen modal routes`() {
        assertFalse(shouldShowBottomNavigation("wrapped", isImeVisible = false))
        assertFalse(shouldShowBottomNavigation("login", isImeVisible = false))
        assertFalse(shouldShowBottomNavigation("switch_channel", isImeVisible = false))
        assertFalse(shouldShowBottomNavigation("recognition", isImeVisible = false))
        assertFalse(shouldShowBottomNavigation("recognition?autoStart=true", isImeVisible = false))
        assertTrue(shouldShowBottomNavigation("recognition_history", isImeVisible = false))
    }

    @Test
    fun `active tab resolves top-level and child routes accurately`() {
        assertEquals(Screens.Home.route, resolveSelectedMainTabRoute("home", Screens.Library.route))
        assertEquals(Screens.Home.route, resolveSelectedMainTabRoute("charts_screen", Screens.Library.route))
        assertEquals(Screens.Home.route, resolveSelectedMainTabRoute("new_release", Screens.Search.route))
        assertEquals(Screens.Home.route, resolveSelectedMainTabRoute("discover/top_playlists", Screens.Library.route))

        assertEquals(Screens.Search.route, resolveSelectedMainTabRoute("search_input", Screens.Home.route))
        assertEquals(Screens.Search.route, resolveSelectedMainTabRoute("search/hindi%20songs", Screens.Home.route))

        assertEquals(Screens.Library.route, resolveSelectedMainTabRoute("library", Screens.Home.route))
        assertEquals(Screens.Library.route, resolveSelectedMainTabRoute("history", Screens.Home.route))
        assertEquals(Screens.Library.route, resolveSelectedMainTabRoute("local_playlist/abc", Screens.Home.route))
        assertEquals(Screens.Library.route, resolveSelectedMainTabRoute("auto_playlist/liked", Screens.Home.route))
    }

    @Test
    fun `shared detail routes keep the user last active tab highlighted`() {
        assertEquals(Screens.Library.route, resolveSelectedMainTabRoute("album/A1", Screens.Library.route))
        assertEquals(Screens.Search.route, resolveSelectedMainTabRoute("artist/R1", Screens.Search.route))
        assertEquals(Screens.Home.route, resolveSelectedMainTabRoute("settings", Screens.Home.route))
        assertEquals(Screens.Library.route, resolveSelectedMainTabRoute("settings/content", Screens.Library.route))
        assertEquals(Screens.Home.route, resolveSelectedMainTabRoute("settings", "unknown_route"))
    }

    @Test
    fun `global utility routes are identified so tab switches never restore settings`() {
        assertTrue(isGlobalUtilityRoute("settings"))
        assertTrue(isGlobalUtilityRoute("settings/appearance"))
        assertTrue(isGlobalUtilityRoute("account"))
        assertTrue(isGlobalUtilityRoute("equalizer"))
        assertTrue(isGlobalUtilityRoute("eq_wizard"))
        assertTrue(isGlobalUtilityRoute("spotify_import"))

        assertFalse(isGlobalUtilityRoute(Screens.Home.route))
        assertFalse(isGlobalUtilityRoute(Screens.Search.route))
        assertFalse(isGlobalUtilityRoute(Screens.Library.route))
        assertFalse(isGlobalUtilityRoute("history"))
        assertFalse(isGlobalUtilityRoute("charts_screen"))
    }
}
