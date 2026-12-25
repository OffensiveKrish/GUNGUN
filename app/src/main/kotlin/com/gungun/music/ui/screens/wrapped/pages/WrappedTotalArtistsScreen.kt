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
fun WrappedTotalArtistsScreen(
    uniqueArtistCount: Int,
    isVisible: Boolean,
) {
    RecapStatHeroPage(
        eyebrow = stringResource(R.string.recap_eyebrow_artists),
        title = stringResource(id = R.string.wrapped_total_artists_title),
        targetValue = uniqueArtistCount.toLong(),
        unitLabel = stringResource(R.string.recap_unit_artists),
        subtitle = stringResource(id = R.string.wrapped_total_artists_subtitle),
        accent = RecapAccent.IndigoViolet,
        isVisible = isVisible,
    )
}
