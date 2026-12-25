/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.ui.screens.wrapped.pages

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.gungun.music.R
import com.gungun.music.ui.screens.wrapped.components.RecapAccent
import com.gungun.music.ui.screens.wrapped.components.RecapStatHeroPage

@Composable
fun WrappedTotalSongsScreen(
    uniqueSongCount: Int,
    isVisible: Boolean,
) {
    RecapStatHeroPage(
        eyebrow = stringResource(R.string.recap_eyebrow_songs),
        title = stringResource(id = R.string.wrapped_total_songs_title),
        targetValue = uniqueSongCount.toLong(),
        unitLabel = stringResource(R.string.recap_unit_songs),
        subtitle = stringResource(id = R.string.wrapped_total_songs_subtitle),
        accent = RecapAccent.VioletRose,
        isVisible = isVisible,
    )
}
