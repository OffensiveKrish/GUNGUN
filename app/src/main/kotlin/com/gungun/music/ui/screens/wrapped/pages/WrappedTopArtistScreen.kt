/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.ui.screens.wrapped.pages

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.gungun.music.R
import com.gungun.music.db.entities.Artist
import com.gungun.music.ui.screens.wrapped.WrappedConstants
import com.gungun.music.ui.screens.wrapped.components.RecapAccent
import com.gungun.music.ui.screens.wrapped.components.RecapSpotlightPage
import com.gungun.music.ui.screens.wrapped.components.formatRecapMinutes

@Composable
fun WrappedTopArtistScreen(
    topArtist: Artist?,
    isVisible: Boolean,
) {
    RecapSpotlightPage(
        eyebrow = stringResource(R.string.recap_eyebrow_top_artist, WrappedConstants.YEAR),
        headline = stringResource(id = R.string.wrapped_top_artist_title),
        title = topArtist?.artist?.name ?: stringResource(id = R.string.wrapped_no_data),
        subtitle = null,
        imageUrl = topArtist?.artist?.thumbnailUrl,
        imageContentDescription = stringResource(id = R.string.wrapped_top_artist_image_content_description),
        statPillText = formatRecapMinutes(topArtist?.timeListened?.toLong()),
        accent = RecapAccent.IndigoViolet,
        isVisible = isVisible,
        isCircular = true,
        fallbackIconRes = R.drawable.artist,
    )
}
