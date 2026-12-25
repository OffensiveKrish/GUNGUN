/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.ui.screens.wrapped.pages

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gungun.music.R
import com.gungun.music.db.entities.Album
import com.gungun.music.ui.screens.wrapped.WrappedConstants
import com.gungun.music.ui.screens.wrapped.components.RecapAccent
import com.gungun.music.ui.screens.wrapped.components.RecapEyebrowPill
import com.gungun.music.ui.screens.wrapped.components.RecapLeaderboardRow
import com.gungun.music.ui.screens.wrapped.components.RecapSpotlightPage
import com.gungun.music.ui.screens.wrapped.components.RecapStatHeroPage
import com.gungun.music.ui.screens.wrapped.components.formatRecapMinutes
import kotlinx.coroutines.delay

@Composable
fun WrappedTotalAlbumsScreen(
    uniqueAlbumCount: Int,
    isVisible: Boolean,
) {
    RecapStatHeroPage(
        eyebrow = stringResource(R.string.recap_eyebrow_albums),
        title = stringResource(R.string.wrapped_total_albums_title),
        targetValue = uniqueAlbumCount.toLong(),
        unitLabel = stringResource(R.string.recap_unit_albums),
        subtitle = stringResource(R.string.wrapped_total_albums_subtitle),
        accent = RecapAccent.CoralAmber,
        isVisible = isVisible,
    )
}

@Composable
fun WrappedTopAlbumScreen(
    topAlbum: Album?,
    isVisible: Boolean,
) {
    RecapSpotlightPage(
        eyebrow = stringResource(R.string.recap_eyebrow_top_album, WrappedConstants.YEAR),
        headline = stringResource(R.string.wrapped_top_album_title),
        title = topAlbum?.title ?: stringResource(id = R.string.wrapped_no_data),
        subtitle = topAlbum?.artists?.joinToString(", ") { it.name }?.ifBlank { null },
        imageUrl = topAlbum?.thumbnailUrl,
        imageContentDescription = stringResource(R.string.album_art_for, topAlbum?.title.orEmpty()),
        statPillText = formatRecapMinutes(topAlbum?.timeListened),
        accent = RecapAccent.CoralAmber,
        isVisible = isVisible,
        isCircular = false,
        fallbackIconRes = R.drawable.album,
    )
}

@Composable
fun WrappedTop5AlbumsScreen(
    topAlbums: List<Album>,
    isVisible: Boolean,
) {
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(isVisible) {
        if (isVisible) {
            delay(100)
            visible = true
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 92.dp)
                .widthIn(max = 540.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(420)) + slideInVertically(tween(420)) { -16 },
            ) {
                RecapEyebrowPill(
                    text = stringResource(R.string.recap_eyebrow_top_5_albums),
                    accentColor = RecapAccent.CoralAmber.primary,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(480, delayMillis = 80)) + slideInVertically(tween(480, delayMillis = 80)) { 18 },
            ) {
                Text(
                    text = stringResource(R.string.wrapped_top_5_albums_title),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 36.sp,
                    ),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(modifier = Modifier.height(26.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                topAlbums.forEachIndexed { index, album ->
                    val artistSubtitle = album.artists.joinToString(", ") { it.name }
                    AnimatedVisibility(
                        visible = visible,
                        enter = fadeIn(tween(420, delayMillis = 160 + index * 90)) +
                            slideInVertically(tween(420, delayMillis = 160 + index * 90)) { 28 },
                    ) {
                        RecapLeaderboardRow(
                            rank = index + 1,
                            title = album.title,
                            subtitle = artistSubtitle,
                            imageUrl = album.thumbnailUrl,
                            imageContentDescription = stringResource(R.string.album_art_for, album.title),
                            accent = RecapAccent.CoralAmber,
                            isCircular = false,
                            trailingPill = formatRecapMinutes(album.timeListened),
                            fallbackIconRes = R.drawable.album,
                        )
                    }
                }
            }
        }
    }
}
