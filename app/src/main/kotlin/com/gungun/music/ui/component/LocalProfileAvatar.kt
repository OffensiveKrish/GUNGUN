/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.gungun.music.R

@Composable
fun LocalProfileAvatar(
    displayName: String,
    avatarModel: String?,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    showEditBadge: Boolean = false,
    showStatusDot: Boolean = false,
    statusBorderColor: Color = MaterialTheme.colorScheme.surface,
    hasCustomName: Boolean = false,
    sizeDp: Int = 58,
) {
    val initial =
        remember(displayName, hasCustomName) {
            if (hasCustomName) displayName.trim().firstOrNull()?.uppercaseChar()?.toString() else null
        }

    Box(
        contentAlignment = Alignment.BottomEnd,
        modifier = modifier,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .size(sizeDp.dp)
                    .clip(CircleShape)
                    .border(
                        width = if (sizeDp <= 40) 1.6.dp else 2.dp,
                        color = accentColor.copy(alpha = 0.72f),
                        shape = CircleShape,
                    )
                    .background(MaterialTheme.colorScheme.primaryContainer),
        ) {
            if (!avatarModel.isNullOrBlank()) {
                AsyncImage(
                    model = avatarModel,
                    contentDescription = displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else if (!initial.isNullOrEmpty()) {
                Text(
                    text = initial,
                    style =
                        if (sizeDp <= 40) {
                            MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp)
                        } else {
                            MaterialTheme.typography.titleLarge
                        },
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            } else {
                Icon(
                    painter = painterResource(R.drawable.person),
                    contentDescription = displayName,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size((sizeDp * 0.50f).dp),
                )
            }
        }

        if (showEditBadge) {
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(accentColor),
            ) {
                Icon(
                    painter = painterResource(R.drawable.edit),
                    contentDescription = stringResource(R.string.edit),
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(12.dp),
                )
            }
        } else if (showStatusDot) {
            Box(
                modifier =
                    Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(statusBorderColor)
                        .padding(1.6.dp)
                        .clip(CircleShape)
                        .background(accentColor),
            )
        }
    }
}
