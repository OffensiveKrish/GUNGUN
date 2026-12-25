/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.ui.screens.wrapped

import java.time.LocalDate

object WrappedConstants {
    val YEAR: Int
        get() = LocalDate.now().year
    val PLAYLIST_NAME: String
        get() = "Gungun Music $YEAR Recap"
}
