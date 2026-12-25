/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.ui.screens.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.gungun.music.LocalNavController
import com.gungun.music.constants.AlbumViewTypeKey
import com.gungun.music.constants.LibraryViewType
import com.gungun.music.utils.rememberEnumPreference

@Composable
fun LibraryScreen() {
    val navController = LocalNavController.current
    var libraryViewType by rememberEnumPreference(AlbumViewTypeKey, LibraryViewType.GRID)

    Box(modifier = Modifier.fillMaxSize()) {
        LibraryMixScreen(
            navController = navController,
            viewType = libraryViewType,
            onViewTypeChange = { libraryViewType = it },
        )
    }
}
