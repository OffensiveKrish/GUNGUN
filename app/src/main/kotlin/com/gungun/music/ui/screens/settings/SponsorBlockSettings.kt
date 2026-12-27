/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.ui.screens.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.gungun.music.LocalPlayerAwareWindowInsets
import com.gungun.music.R
import com.gungun.music.constants.EnableSponsorBlockKey
import com.gungun.music.constants.SponsorBlockShowToastKey
import com.gungun.music.constants.SponsorBlockSkipInteractionKey
import com.gungun.music.constants.SponsorBlockSkipIntroOutroKey
import com.gungun.music.constants.SponsorBlockSkipNonMusicKey
import com.gungun.music.constants.SponsorBlockSkipPreviewFillerKey
import com.gungun.music.constants.SponsorBlockSkipSelfPromoKey
import com.gungun.music.constants.SponsorBlockSkipSponsorKey
import com.gungun.music.ui.component.IconButton
import com.gungun.music.ui.component.Material3SettingsGroup
import com.gungun.music.ui.component.Material3SettingsItem
import com.gungun.music.ui.utils.backToMain
import com.gungun.music.utils.rememberPreference
import com.gungun.music.ui.theme.gungunAdaptiveTopBar
import com.gungun.music.ui.theme.gungunTopAppBarColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SponsorBlockSettings(
    navController: NavController
) {
    val (sponsorBlockEnabled, onSponsorBlockEnabledChange) = rememberPreference(
        EnableSponsorBlockKey,
        defaultValue = true
    )
    val (skipNonMusic, onSkipNonMusicChange) = rememberPreference(
        SponsorBlockSkipNonMusicKey,
        defaultValue = true
    )
    val (skipSponsor, onSkipSponsorChange) = rememberPreference(
        SponsorBlockSkipSponsorKey,
        defaultValue = true
    )
    val (skipSelfPromo, onSkipSelfPromoChange) = rememberPreference(
        SponsorBlockSkipSelfPromoKey,
        defaultValue = true
    )
    val (skipInteraction, onSkipInteractionChange) = rememberPreference(
        SponsorBlockSkipInteractionKey,
        defaultValue = true
    )
    val (skipIntroOutro, onSkipIntroOutroChange) = rememberPreference(
        SponsorBlockSkipIntroOutroKey,
        defaultValue = true
    )
    val (skipPreviewFiller, onSkipPreviewFillerChange) = rememberPreference(
        SponsorBlockSkipPreviewFillerKey,
        defaultValue = false
    )
    val (showToast, onShowToastChange) = rememberPreference(
        SponsorBlockShowToastKey,
        defaultValue = true
    )

    Column(
        Modifier
            .windowInsetsPadding(LocalPlayerAwareWindowInsets.current)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = stringResource(R.string.sponsorblock_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 16.dp, top = 8.dp)
        )

        // Master toggle group
        Material3SettingsGroup(
            title = stringResource(R.string.general),
            items = listOf(
                Material3SettingsItem(
                    title = { Text(stringResource(R.string.enable_sponsorblock)) },
                    description = { Text(stringResource(R.string.enable_sponsorblock_desc)) },
                    trailingContent = {
                        Switch(
                            checked = sponsorBlockEnabled,
                            onCheckedChange = onSponsorBlockEnabledChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (sponsorBlockEnabled) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onSponsorBlockEnabledChange(!sponsorBlockEnabled) }
                )
            )
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Categories Group
        Material3SettingsGroup(
            title = stringResource(R.string.sponsorblock_categories),
            items = listOf(
                Material3SettingsItem(
                    title = { Text(stringResource(R.string.sponsorblock_skip_non_music)) },
                    description = { Text(stringResource(R.string.sponsorblock_skip_non_music_desc)) },
                    trailingContent = {
                        Switch(
                            checked = skipNonMusic,
                            onCheckedChange = onSkipNonMusicChange,
                            enabled = sponsorBlockEnabled
                        )
                    },
                    enabled = sponsorBlockEnabled,
                    onClick = { if (sponsorBlockEnabled) onSkipNonMusicChange(!skipNonMusic) }
                ),
                Material3SettingsItem(
                    title = { Text(stringResource(R.string.sponsorblock_skip_sponsor)) },
                    description = { Text(stringResource(R.string.sponsorblock_skip_sponsor_desc)) },
                    trailingContent = {
                        Switch(
                            checked = skipSponsor,
                            onCheckedChange = onSkipSponsorChange,
                            enabled = sponsorBlockEnabled
                        )
                    },
                    enabled = sponsorBlockEnabled,
                    onClick = { if (sponsorBlockEnabled) onSkipSponsorChange(!skipSponsor) }
                ),
                Material3SettingsItem(
                    title = { Text(stringResource(R.string.sponsorblock_skip_selfpromo)) },
                    description = { Text(stringResource(R.string.sponsorblock_skip_selfpromo_desc)) },
                    trailingContent = {
                        Switch(
                            checked = skipSelfPromo,
                            onCheckedChange = onSkipSelfPromoChange,
                            enabled = sponsorBlockEnabled
                        )
                    },
                    enabled = sponsorBlockEnabled,
                    onClick = { if (sponsorBlockEnabled) onSkipSelfPromoChange(!skipSelfPromo) }
                ),
                Material3SettingsItem(
                    title = { Text(stringResource(R.string.sponsorblock_skip_interaction)) },
                    description = { Text(stringResource(R.string.sponsorblock_skip_interaction_desc)) },
                    trailingContent = {
                        Switch(
                            checked = skipInteraction,
                            onCheckedChange = onSkipInteractionChange,
                            enabled = sponsorBlockEnabled
                        )
                    },
                    enabled = sponsorBlockEnabled,
                    onClick = { if (sponsorBlockEnabled) onSkipInteractionChange(!skipInteraction) }
                ),
                Material3SettingsItem(
                    title = { Text(stringResource(R.string.sponsorblock_skip_intro_outro)) },
                    description = { Text(stringResource(R.string.sponsorblock_skip_intro_outro_desc)) },
                    trailingContent = {
                        Switch(
                            checked = skipIntroOutro,
                            onCheckedChange = onSkipIntroOutroChange,
                            enabled = sponsorBlockEnabled
                        )
                    },
                    enabled = sponsorBlockEnabled,
                    onClick = { if (sponsorBlockEnabled) onSkipIntroOutroChange(!skipIntroOutro) }
                ),
                Material3SettingsItem(
                    title = { Text(stringResource(R.string.sponsorblock_skip_preview_filler)) },
                    description = { Text(stringResource(R.string.sponsorblock_skip_preview_filler_desc)) },
                    trailingContent = {
                        Switch(
                            checked = skipPreviewFiller,
                            onCheckedChange = onSkipPreviewFillerChange,
                            enabled = sponsorBlockEnabled
                        )
                    },
                    enabled = sponsorBlockEnabled,
                    onClick = { if (sponsorBlockEnabled) onSkipPreviewFillerChange(!skipPreviewFiller) }
                )
            )
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Notifications Group
        Material3SettingsGroup(
            title = stringResource(R.string.general),
            items = listOf(
                Material3SettingsItem(
                    title = { Text(stringResource(R.string.sponsorblock_show_toast)) },
                    description = { Text(stringResource(R.string.sponsorblock_show_toast_desc)) },
                    trailingContent = {
                        Switch(
                            checked = showToast,
                            onCheckedChange = onShowToastChange,
                            enabled = sponsorBlockEnabled
                        )
                    },
                    enabled = sponsorBlockEnabled,
                    onClick = { if (sponsorBlockEnabled) onShowToastChange(!showToast) }
                )
            )
        )

        Spacer(modifier = Modifier.height(36.dp))
    }

    TopAppBar(
        title = { Text(stringResource(R.string.sponsorblock)) },
        navigationIcon = {
            IconButton(
                onClick = navController::navigateUp,
                onLongClick = navController::backToMain
            ) {
                Icon(
                    painterResource(R.drawable.arrow_back),
                    contentDescription = null
                )
            }
        },
        modifier = Modifier.gungunAdaptiveTopBar(),
        colors = gungunTopAppBarColors(),
    )
}
