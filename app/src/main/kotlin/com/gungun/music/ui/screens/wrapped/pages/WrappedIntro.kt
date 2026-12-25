/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.ui.screens.wrapped.pages

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gungun.music.R
import com.gungun.music.ui.screens.wrapped.WrappedConstants
import kotlinx.coroutines.delay

@Composable
fun WrappedIntro(onNext: () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    val year = remember { WrappedConstants.YEAR }
    LaunchedEffect(Unit) {
        delay(120)
        visible = true
    }

    val infiniteTransition = rememberInfiniteTransition(label = "recapIntroBg")
    val drift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "recapDrift",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF170D1A), Color(0xFF0A090F), Color(0xFF050408)),
                ),
            ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c1 = Offset(size.width * (0.3f + 0.35f * drift), size.height * 0.28f)
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFFFF2D65).copy(alpha = 0.28f), Color.Transparent), c1, size.width * 0.8f),
                center = c1,
                radius = size.width * 0.8f,
            )
            val c2 = Offset(size.width * (0.76f - 0.3f * drift), size.height * 0.70f)
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFF8B5CF6).copy(alpha = 0.22f), Color.Transparent), c2, size.width * 0.75f),
                center = c2,
                radius = size.width * 0.75f,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(650)) + slideInVertically(tween(650)) { -24 },
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(116.dp)
                        .clip(RoundedCornerShape(32.dp))
                        .background(Color(0xFF111015))
                        .border(
                            1.dp,
                            Brush.linearGradient(listOf(Color(0xFFFF2D65).copy(alpha = 0.6f), Color(0xFFFF6E4E).copy(alpha = 0.4f))),
                            RoundedCornerShape(32.dp),
                        ),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.gungun_music_symbol),
                        contentDescription = stringResource(id = R.string.wrapped_logo_content_description),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(76.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(700, delayMillis = 150)) + slideInVertically(tween(700, delayMillis = 150)) { 24 },
            ) {
                Text(
                    text = stringResource(R.string.recap_badge_label),
                    style = MaterialTheme.typography.labelLarge.copy(
                        letterSpacing = 1.6.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = Color(0xFFFF7A5C),
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(750, delayMillis = 250)) + slideInVertically(tween(750, delayMillis = 250)) { 28 },
            ) {
                Text(
                    text = "$year",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 64.sp,
                        lineHeight = 68.sp,
                        fontWeight = FontWeight.ExtraBold,
                        brush = Brush.horizontalGradient(listOf(Color.White, Color(0xFFFFD6E0), Color(0xFFFFB29E))),
                    ),
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(750, delayMillis = 360)) + slideInVertically(tween(750, delayMillis = 360)) { 20 },
            ) {
                Text(
                    text = stringResource(id = R.string.wrapped_intro_title),
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(750, delayMillis = 460)),
            ) {
                Text(
                    text = stringResource(id = R.string.wrapped_intro_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color(0xFFB9B5C7),
                    textAlign = TextAlign.Center,
                )
            }
        }

        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(700, delayMillis = 650)) + slideInVertically(tween(700, delayMillis = 650)) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 28.dp, vertical = 48.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(Color(0xFFFF2D65), Color(0xFFFF6E4E))))
                    .clickable(onClick = onNext),
            ) {
                Text(
                    text = stringResource(id = R.string.wrapped_intro_button),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
            }
        }
    }
}
