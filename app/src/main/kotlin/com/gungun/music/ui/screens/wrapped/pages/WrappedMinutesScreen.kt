/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.ui.screens.wrapped.pages

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.gungun.music.R
import com.gungun.music.ui.screens.wrapped.MessagePair
import com.gungun.music.ui.screens.wrapped.components.RecapAccent
import com.gungun.music.ui.screens.wrapped.components.RecapStatHeroPage

@Composable
fun WrappedMinutesScreen(
    messagePair: MessagePair?,
    totalMinutes: Long,
    isVisible: Boolean,
) {
    RecapStatHeroPage(
        eyebrow = stringResource(R.string.recap_eyebrow_time),
        title = messagePair?.tease.orEmpty(),
        targetValue = totalMinutes,
        unitLabel = stringResource(R.string.recap_unit_minutes),
        subtitle = messagePair?.reveal.orEmpty(),
        accent = RecapAccent.RoseCoral,
        isVisible = isVisible,
        useBoldMarkup = true,
    )
}
