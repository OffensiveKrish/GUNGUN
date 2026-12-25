/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.ui.screens.wrapped.pages

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gungun.music.R
import com.gungun.music.ui.screens.wrapped.LocalWrappedManager
import com.gungun.music.ui.screens.wrapped.PlaylistCreationState
import com.gungun.music.ui.screens.wrapped.WrappedConstants
import com.gungun.music.ui.screens.wrapped.components.RecapAccent
import com.gungun.music.ui.screens.wrapped.components.RecapEyebrowPill
import com.gungun.music.ui.screens.wrapped.components.RecapPalette
import kotlinx.coroutines.delay
import kotlin.random.Random

@Composable
fun PlaylistPage(isVisible: Boolean = true) {
    val manager = LocalWrappedManager.current
    val state by manager.state.collectAsStateWithLifecycle()
    val playlistCreationState = state.playlistCreationState
    val year = remember { WrappedConstants.YEAR }

    val (playlistImageRes, playlistImageName) = remember {
        if (Random.nextBoolean()) {
            Pair(R.drawable.wrapped_playlistv1, "wrapped_playlistv1")
        } else {
            Pair(R.drawable.wrapped_playlistv2, "wrapped_playlistv2")
        }
    }

    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(isVisible) {
        if (isVisible) {
            delay(80)
            shown = true
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 92.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.Center),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AnimatedVisibility(
                visible = shown,
                enter = fadeIn(tween(420)) + slideInVertically(tween(420)) { -16 },
            ) {
                RecapEyebrowPill(
                    text = stringResource(R.string.recap_eyebrow_playlist, year),
                    accentColor = RecapAccent.RoseCoral.primary,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            AnimatedVisibility(
                visible = shown,
                enter = fadeIn(tween(480, delayMillis = 90)) + slideInVertically(tween(480, delayMillis = 90)) { 18 },
            ) {
                Text(
                    text = stringResource(R.string.wrapped_playlist_ready),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 36.sp,
                    ),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(modifier = Modifier.height(26.dp))

            AnimatedVisibility(
                visible = shown,
                enter = fadeIn(tween(560, delayMillis = 170)) + scaleIn(initialScale = 0.90f, animationSpec = tween(560, delayMillis = 170)),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(268.dp)
                            .clip(RoundedCornerShape(30.dp))
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        RecapPalette.Rose.copy(alpha = 0.32f),
                                        RecapPalette.Violet.copy(alpha = 0.16f),
                                        Color.Transparent,
                                    ),
                                ),
                            ),
                    )
                    Image(
                        painter = painterResource(id = playlistImageRes),
                        contentDescription = stringResource(R.string.album_cover_desc),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(236.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(24.dp)),
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            AnimatedVisibility(
                visible = shown,
                enter = fadeIn(tween(480, delayMillis = 270)),
            ) {
                Text(
                    text = stringResource(R.string.wrapped_playlist_title, year.toString()),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                    ),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(modifier = Modifier.height(30.dp))

            AnimatedVisibility(
                visible = shown,
                enter = fadeIn(tween(480, delayMillis = 360)) + slideInVertically(tween(480, delayMillis = 360)) { 18 },
            ) {
                val isSaved = playlistCreationState is PlaylistCreationState.Success
                val isCreating = playlistCreationState is PlaylistCreationState.Creating

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSaved) {
                                Brush.horizontalGradient(
                                    listOf(RecapPalette.CardSurface, Color(0xFF1F1B2E)),
                                )
                            } else {
                                RecapPalette.PrimaryGradient
                            },
                        )
                        .border(
                            width = if (isSaved) 1.dp else 0.dp,
                            color = if (isSaved) RecapPalette.Rose.copy(alpha = 0.45f) else Color.Transparent,
                            shape = CircleShape,
                        )
                        .clickable(enabled = playlistCreationState is PlaylistCreationState.Idle) {
                            manager.createPlaylist(playlistImageName)
                        },
                ) {
                    when {
                        isCreating -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = Color.White,
                                strokeWidth = 2.5.dp,
                            )
                        }

                        isSaved -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    painter = painterResource(R.drawable.check),
                                    contentDescription = null,
                                    tint = RecapPalette.Peach,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.wrapped_playlist_saved),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                )
                            }
                        }

                        else -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    painter = painterResource(R.drawable.playlist_play),
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.wrapped_create_playlist),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
