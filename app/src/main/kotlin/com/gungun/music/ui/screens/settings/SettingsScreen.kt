/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.ui.screens.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.gungun.innertube.YouTube
import com.gungun.innertube.utils.parseCookieString
import com.gungun.music.App
import com.gungun.music.BuildConfig
import com.gungun.music.LocalPlayerAwareWindowInsets
import com.gungun.music.LocalPlayerConnection
import com.gungun.music.R
import com.gungun.music.constants.AccountChannelHandleKey
import com.gungun.music.constants.AccountEmailKey
import com.gungun.music.constants.AccountNameKey
import com.gungun.music.constants.AudioQuality
import com.gungun.music.constants.AudioQualityKey
import com.gungun.music.constants.EnableGoogleCastKey
import com.gungun.music.constants.InnerTubeCookieKey
import com.gungun.music.constants.LocalProfileAvatarUriKey
import com.gungun.music.constants.LocalProfileNameKey
import com.gungun.music.constants.LocalProfileTaglineKey
import com.gungun.music.constants.MusicGenresKey
import com.gungun.music.constants.MusicLanguagesKey
import com.gungun.music.constants.PureBlackKey
import com.gungun.music.constants.UpdateNotificationsEnabledKey
import com.gungun.music.models.MusicGenres
import com.gungun.music.models.MusicLanguages
import com.gungun.music.ui.component.IconButton
import com.gungun.music.ui.component.LocalProfileAvatar
import com.gungun.music.ui.component.PersonalizationPromptDialog
import com.gungun.music.ui.theme.LocalGungunGlass
import com.gungun.music.ui.theme.LocalIsDarkTheme
import com.gungun.music.ui.utils.backToMain
import com.gungun.music.utils.Updater
import com.gungun.music.utils.rememberEnumPreference
import com.gungun.music.utils.rememberPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import com.gungun.music.ui.theme.gungunAdaptiveTopBar
import com.gungun.music.ui.theme.gungunTopAppBarColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavController,
    latestVersionName: String,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val coroutineScope = rememberCoroutineScope()

    val hasAndroidAuto = remember {
        try {
            context.packageManager.getPackageInfo("com.google.android.projection.gearhead", 0)
            true
        } catch (_: Exception) {
            false
        }
    }

    val (innerTubeCookie) = rememberPreference(InnerTubeCookieKey, "")
    val (accountName) = rememberPreference(AccountNameKey, "")
    val (accountEmail) = rememberPreference(AccountEmailKey, "")
    val (accountChannelHandle) = rememberPreference(AccountChannelHandleKey, "")
    val isLoggedIn = remember(innerTubeCookie) {
        "SAPISID" in parseCookieString(innerTubeCookie)
    }

    val (localProfileName, onLocalProfileNameChange) = rememberPreference(LocalProfileNameKey, "")
    val (localProfileTagline, onLocalProfileTaglineChange) = rememberPreference(LocalProfileTaglineKey, "")
    val (localProfileAvatarUri, onLocalProfileAvatarUriChange) = rememberPreference(LocalProfileAvatarUriKey, "")

    var accountAvatarUrl by remember { mutableStateOf<String?>(null) }
    var fetchedAccountName by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(isLoggedIn) {
        if (isLoggedIn) {
            val info = withContext(Dispatchers.IO) { YouTube.accountInfo().getOrNull() }
            accountAvatarUrl = info?.thumbnailUrl
            fetchedAccountName = info?.name?.takeIf { it.isNotBlank() }
        } else {
            accountAvatarUrl = null
            fetchedAccountName = null
        }
    }

    val (musicLanguages, onMusicLanguagesChange) = rememberPreference(MusicLanguagesKey, emptySet())
    val (musicGenres, onMusicGenresChange) = rememberPreference(MusicGenresKey, emptySet())
    val (audioQuality, onAudioQualityChange) = rememberEnumPreference(AudioQualityKey, AudioQuality.AUTO)
    val (updateNotifications, onUpdateNotificationsChange) = rememberPreference(UpdateNotificationsEnabledKey, true)
    val (enableGoogleCast, onEnableGoogleCastChange) = rememberPreference(EnableGoogleCastKey, true)
    val (pureBlackPref) = rememberPreference(PureBlackKey, false)

    val playerConnection = LocalPlayerConnection.current

    var showProfileDialog by rememberSaveable { mutableStateOf(false) }
    var showLangGenreDialog by rememberSaveable { mutableStateOf(false) }
    var showAudioQualityDialog by rememberSaveable { mutableStateOf(false) }
    var showConnectedDevicesDialog by rememberSaveable { mutableStateOf(false) }
    var showHelpSupportDialog by rememberSaveable { mutableStateOf(false) }
    var showLogoutConfirmDialog by rememberSaveable { mutableStateOf(false) }

    val isDarkTheme = LocalIsDarkTheme.current
    val pureBlack = pureBlackPref && isDarkTheme
    val glass = LocalGungunGlass.current
    val colorScheme = MaterialTheme.colorScheme
    val accentColor = colorScheme.primary
    val pageBackgroundColor = if (pureBlack) Color.Black else Color.Transparent
    val cardContainerColor =
        if (pureBlack) {
            Color(0xFF0E0E10)
        } else {
            glass.cardSurfaceColor
        }
    val cardBorderColor = glass.glassBorderColor

    val dialogContainerColor =
        if (pureBlack) {
            Color(0xFF101013)
        } else {
            glass.dialogSurfaceColor
        }
    val dialogBorderColor = glass.glassBorderColor

    if (showProfileDialog) {
        LocalProfileSetupDialog(
            initialName = localProfileName.ifBlank {
                if (isLoggedIn) (fetchedAccountName ?: accountName) else ""
            },
            initialTagline = localProfileTagline,
            initialAvatarUri = localProfileAvatarUri.ifBlank {
                if (isLoggedIn) accountAvatarUrl.orEmpty() else ""
            },
            isLoggedIn = isLoggedIn,
            accentColor = accentColor,
            isDarkTheme = isDarkTheme,
            dialogContainerColor = dialogContainerColor,
            dialogBorderColor = dialogBorderColor,
            cardContainerColor = cardContainerColor,
            cardBorderColor = cardBorderColor,
            onDismiss = { showProfileDialog = false },
            onSave = { name, tagline, avatarUri ->
                coroutineScope.launch(Dispatchers.IO) {
                    cleanupUnusedLocalAvatars(context, keepUri = avatarUri)
                }
                onLocalProfileNameChange(name)
                onLocalProfileTaglineChange(tagline)
                onLocalProfileAvatarUriChange(avatarUri)
                showProfileDialog = false
            },
            onOpenYouTubeSync = {
                showProfileDialog = false
                navController.navigate(if (isLoggedIn) "account" else "login")
            },
        )
    }

    if (showLangGenreDialog) {
        PersonalizationPromptDialog(
            initialLanguages = musicLanguages,
            initialGenres = musicGenres,
            promptLanguages = true,
            promptGenres = true,
            titleText = stringResource(R.string.settings_lang_genre_title),
            directSaveInTabs = true,
            onDismiss = { showLangGenreDialog = false },
            onSave = { pickedLanguages, pickedGenres ->
                onMusicLanguagesChange(MusicLanguages.sanitize(pickedLanguages))
                onMusicGenresChange(MusicGenres.sanitize(pickedGenres))
                showLangGenreDialog = false
            },
        )
    }

    if (showAudioQualityDialog) {
        SettingsPopupDialog(
            onDismiss = { showAudioQualityDialog = false },
            iconRes = R.drawable.equalizer,
            title = stringResource(R.string.audio_quality),
            subtitle = stringResource(R.string.settings_audio_quality_subtitle),
            accentColor = accentColor,
            isDarkTheme = isDarkTheme,
            containerColor = dialogContainerColor,
            borderColor = dialogBorderColor,
        ) {
            AudioQuality.entries.forEach { quality ->
                val isSelected = quality == audioQuality
                val label = when (quality) {
                    AudioQuality.AUTO -> stringResource(R.string.audio_quality_auto)
                    AudioQuality.HIGH -> stringResource(R.string.audio_quality_high)
                    AudioQuality.LOW -> stringResource(R.string.audio_quality_low)
                }
                val description = when (quality) {
                    AudioQuality.AUTO -> stringResource(R.string.audio_quality_auto_desc)
                    AudioQuality.HIGH -> stringResource(R.string.audio_quality_high_desc)
                    AudioQuality.LOW -> stringResource(R.string.audio_quality_low_desc)
                }
                Surface(
                    onClick = {
                        onAudioQualityChange(quality)
                        showAudioQualityDialog = false
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) accentColor.copy(alpha = 0.14f) else cardContainerColor,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) accentColor.copy(alpha = 0.7f) else cardBorderColor,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    accentColor.copy(alpha = if (isSelected) 0.22f else 0.12f),
                                ),
                        ) {
                            Icon(
                                painter = painterResource(
                                    if (isSelected) R.drawable.radio_button_checked else R.drawable.radio_button_unchecked,
                                ),
                                contentDescription = null,
                                tint = if (isSelected) accentColor else colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                color = colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = description,
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant,
                            )
                        }
                        if (isSelected) {
                            Icon(
                                painter = painterResource(R.drawable.check),
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showConnectedDevicesDialog) {
        SettingsPopupDialog(
            onDismiss = { showConnectedDevicesDialog = false },
            iconRes = R.drawable.cast,
            title = stringResource(R.string.settings_connected_devices),
            subtitle = stringResource(R.string.settings_connected_devices_desc),
            accentColor = accentColor,
            isDarkTheme = isDarkTheme,
            containerColor = dialogContainerColor,
            borderColor = dialogBorderColor,
        ) {
            SettingsSwitchCardRow(
                iconRes = R.drawable.cast,
                title = stringResource(R.string.google_cast),
                subtitle = stringResource(R.string.google_cast_description),
                checked = enableGoogleCast,
                accentColor = accentColor,
                containerColor = cardContainerColor,
                borderColor = cardBorderColor,
                onCheckedChange = onEnableGoogleCastChange,
            )
            SettingsCardRow(
                iconRes = R.drawable.bluetooth,
                title = stringResource(R.string.settings_bluetooth_audio),
                subtitle = stringResource(R.string.settings_bluetooth_audio_desc),
                accentColor = accentColor,
                containerColor = cardContainerColor,
                borderColor = cardBorderColor,
                onClick = {
                    showConnectedDevicesDialog = false
                    runCatching {
                        context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                    }
                },
            )
            SettingsCardRow(
                iconRes = R.drawable.sync,
                title = stringResource(R.string.integrations),
                subtitle = "Discord, Last.fm, Spotify",
                accentColor = accentColor,
                containerColor = cardContainerColor,
                borderColor = cardBorderColor,
                onClick = {
                    showConnectedDevicesDialog = false
                    navController.navigate("settings/integrations")
                },
            )
            if (hasAndroidAuto) {
                SettingsCardRow(
                    iconRes = R.drawable.ic_android_auto,
                    title = stringResource(R.string.android_auto),
                    subtitle = stringResource(R.string.android_auto_visible_sections),
                    accentColor = accentColor,
                    containerColor = cardContainerColor,
                    borderColor = cardBorderColor,
                    onClick = {
                        showConnectedDevicesDialog = false
                        navController.navigate("settings/android_auto")
                    },
                )
            }
        }
    }

    if (showHelpSupportDialog) {
        SettingsPopupDialog(
            onDismiss = { showHelpSupportDialog = false },
            iconRes = R.drawable.info,
            title = stringResource(R.string.settings_help_support),
            subtitle = stringResource(R.string.settings_help_support_desc),
            accentColor = accentColor,
            isDarkTheme = isDarkTheme,
            containerColor = dialogContainerColor,
            borderColor = dialogBorderColor,
        ) {
            SettingsCardRow(
                iconRes = R.drawable.info,
                title = stringResource(R.string.feedback_and_bug_report),
                subtitle = stringResource(R.string.feedback_and_bug_report_desc),
                accentColor = accentColor,
                containerColor = cardContainerColor,
                borderColor = cardBorderColor,
                onClick = {
                    showHelpSupportDialog = false
                    runCatching {
                        uriHandler.openUri("mailto:krishsamanta1997@gmail.com?subject=GUNGUN%20Feedback%20%26%20Bug%20Report")
                    }
                },
            )
            SettingsCardRow(
                iconRes = R.drawable.language,
                title = stringResource(R.string.settings_github_issues),
                subtitle = "github.com/OffensiveKrish/GUNGUN",
                accentColor = accentColor,
                containerColor = cardContainerColor,
                borderColor = cardBorderColor,
                onClick = {
                    showHelpSupportDialog = false
                    runCatching {
                        uriHandler.openUri("https://github.com/OffensiveKrish/GUNGUN/issues")
                    }
                },
            )
        }
    }

    if (showLogoutConfirmDialog) {
        SettingsPopupDialog(
            onDismiss = { showLogoutConfirmDialog = false },
            iconRes = R.drawable.logout,
            title = stringResource(R.string.action_logout),
            subtitle = null,
            accentColor = colorScheme.error,
            isDarkTheme = isDarkTheme,
            containerColor = dialogContainerColor,
            borderColor = colorScheme.error.copy(alpha = 0.35f),
            buttons = {
                TextButton(onClick = { showLogoutConfirmDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        showLogoutConfirmDialog = false
                        coroutineScope.launch {
                            App.forgetAccount(context)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.error,
                        contentColor = colorScheme.onError,
                    ),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.action_logout),
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
        ) {
            Text(
                text = stringResource(R.string.settings_logout_confirm_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
            )
        }
    }

    val cleanLangNames = remember(musicLanguages) {
        val codes = MusicLanguages.sanitize(musicLanguages)
        MusicLanguages.SUPPORTED.filter { it.code in codes }.map { it.name }
    }
    val cleanGenreNames = remember(musicGenres) {
        val ids = MusicGenres.sanitize(musicGenres)
        MusicGenres.SUPPORTED.filter { it.id in ids }.map { it.label }
    }
    val prefSummary = remember(cleanLangNames, cleanGenreNames) {
        val langPart = cleanLangNames.take(3).joinToString(", ")
        val genrePart = cleanGenreNames.take(3).joinToString(", ")
        listOf(langPart, genrePart).filter { it.isNotBlank() }.joinToString(" • ")
    }
    val fallbackEmptyPrefText = stringResource(R.string.settings_lang_genre_empty)

    val audioQualityLabel = when (audioQuality) {
        AudioQuality.AUTO -> stringResource(R.string.audio_quality_auto)
        AudioQuality.HIGH -> stringResource(R.string.audio_quality_high)
        AudioQuality.LOW -> stringResource(R.string.audio_quality_low)
    }

    val displayUserName =
        localProfileName.trim().ifBlank {
            if (isLoggedIn) {
                (fetchedAccountName ?: accountName).trim()
            } else {
                ""
            }
        }.ifBlank { stringResource(R.string.settings_profile_default_name) }

    val displayUserSubtitle =
        localProfileTagline.trim().ifBlank {
            if (isLoggedIn) {
                accountEmail.ifBlank { accountChannelHandle }.ifBlank { stringResource(R.string.settings_profile_default_subtitle) }
            } else {
                stringResource(R.string.settings_profile_default_subtitle)
            }
        }

    val resolvedAvatarModel =
        localProfileAvatarUri.takeIf { it.isNotBlank() }
            ?: accountAvatarUrl.takeIf { isLoggedIn && !it.isNullOrBlank() }

    Scaffold(
        containerColor = pageBackgroundColor,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.settings),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = navController::navigateUp,
                        onLongClick = navController::backToMain,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.arrow_back),
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                },
                colors = gungunTopAppBarColors(),
                modifier = Modifier.gungunAdaptiveTopBar(),
            )
        },
        modifier = Modifier
            .fillMaxSize()
            .background(pageBackgroundColor),
    ) { paddingValues ->
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(top = paddingValues.calculateTopPadding())
                .windowInsetsPadding(
                    LocalPlayerAwareWindowInsets.current.only(
                        WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
                    ),
                )
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(4.dp))

            // 1. Local Profile Card (no login required)
            Surface(
                onClick = { showProfileDialog = true },
                shape = RoundedCornerShape(20.dp),
                color = cardContainerColor,
                border = BorderStroke(1.dp, cardBorderColor),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    LocalProfileAvatar(
                        displayName = displayUserName,
                        avatarModel = resolvedAvatarModel,
                        accentColor = accentColor,
                        showEditBadge = true,
                        hasCustomName = localProfileName.isNotBlank() || isLoggedIn,
                    )

                    Spacer(Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayUserName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = displayUserSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Icon(
                        painter = painterResource(R.drawable.navigate_next),
                        contentDescription = null,
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // 2. Featured Language & Genre Preferences Card (adapts seamlessly to active app theme)
            val featuredBrush = Brush.linearGradient(
                listOf(
                    colorScheme.primaryContainer,
                    colorScheme.secondaryContainer.copy(alpha = 0.92f),
                ),
            )
            Surface(
                onClick = { showLangGenreDialog = true },
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
                color = Color.Transparent,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(featuredBrush),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.music_note),
                        contentDescription = null,
                        tint = colorScheme.onPrimaryContainer.copy(alpha = 0.10f),
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 44.dp)
                            .size(56.dp),
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.language),
                            contentDescription = null,
                            tint = colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_lang_genre_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = prefSummary.ifBlank { fallbackEmptyPrefText },
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = colorScheme.onPrimaryContainer.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, colorScheme.onPrimaryContainer.copy(alpha = 0.22f)),
                        ) {
                            Text(
                                text = stringResource(R.string.settings_manage),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            painter = painterResource(R.drawable.navigate_next),
                            contentDescription = null,
                            tint = colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // 3. Audio Quality
            SettingsCardRow(
                iconRes = R.drawable.equalizer,
                title = stringResource(R.string.audio_quality),
                subtitle = audioQualityLabel,
                accentColor = accentColor,
                containerColor = cardContainerColor,
                borderColor = cardBorderColor,
                onClick = { showAudioQualityDialog = true },
            )

            // 4. Playback Settings
            SettingsCardRow(
                iconRes = R.drawable.play,
                title = stringResource(R.string.settings_playback),
                subtitle = stringResource(R.string.settings_playback_desc),
                accentColor = accentColor,
                containerColor = cardContainerColor,
                borderColor = cardBorderColor,
                onClick = { navController.navigate("settings/player") },
            )

            // 5. Appearance & Theme
            SettingsCardRow(
                iconRes = R.drawable.palette,
                title = stringResource(R.string.appearance),
                subtitle = stringResource(R.string.settings_appearance_desc),
                accentColor = accentColor,
                containerColor = cardContainerColor,
                borderColor = cardBorderColor,
                onClick = { navController.navigate("settings/appearance") },
            )

            // 6. Downloads & Storage
            SettingsCardRow(
                iconRes = R.drawable.download,
                title = stringResource(R.string.settings_downloads_storage),
                subtitle = stringResource(R.string.settings_downloads_storage_desc),
                accentColor = accentColor,
                containerColor = cardContainerColor,
                borderColor = cardBorderColor,
                onClick = { navController.navigate("settings/storage") },
            )

            // 7. Content
            SettingsCardRow(
                iconRes = R.drawable.tune,
                title = stringResource(R.string.content),
                subtitle = stringResource(R.string.settings_content_desc),
                accentColor = accentColor,
                containerColor = cardContainerColor,
                borderColor = cardBorderColor,
                onClick = { navController.navigate("settings/content") },
            )

            // 8. History
            SettingsCardRow(
                iconRes = R.drawable.history,
                title = stringResource(R.string.history),
                subtitle = stringResource(R.string.history_desc),
                accentColor = accentColor,
                containerColor = cardContainerColor,
                borderColor = cardBorderColor,
                onClick = { navController.navigate("history") },
            )

            // 9. AI lyrics translation
            SettingsCardRow(
                iconRes = R.drawable.translate,
                title = stringResource(R.string.ai_lyrics_translation),
                subtitle = stringResource(R.string.settings_ai_lyrics_desc),
                accentColor = accentColor,
                containerColor = cardContainerColor,
                borderColor = cardBorderColor,
                onClick = { navController.navigate("settings/ai") },
            )

            // 10. Backup and restore
            SettingsCardRow(
                iconRes = R.drawable.restore,
                title = stringResource(R.string.backup_restore),
                subtitle = stringResource(R.string.settings_backup_restore_desc),
                accentColor = accentColor,
                containerColor = cardContainerColor,
                borderColor = cardBorderColor,
                onClick = { navController.navigate("settings/backup_restore") },
            )

            // 8. Notifications
            SettingsSwitchCardRow(
                iconRes = R.drawable.notification,
                title = stringResource(R.string.settings_notifications),
                subtitle = stringResource(R.string.settings_notifications_desc),
                checked = updateNotifications,
                accentColor = accentColor,
                containerColor = cardContainerColor,
                borderColor = cardBorderColor,
                onCheckedChange = { enabled ->
                    onUpdateNotificationsChange(enabled)
                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        val nm = context.getSystemService(android.app.NotificationManager::class.java)
                        if (nm?.areNotificationsEnabled() == false) {
                            runCatching {
                                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                }
                                context.startActivity(intent)
                            }
                        }
                    }
                },
            )

            // 9. Privacy & Security
            SettingsCardRow(
                iconRes = R.drawable.security,
                title = stringResource(R.string.settings_privacy_security),
                subtitle = stringResource(R.string.settings_privacy_security_desc),
                accentColor = accentColor,
                containerColor = cardContainerColor,
                borderColor = cardBorderColor,
                onClick = { navController.navigate("settings/privacy") },
            )

            // 10. Connected Devices
            SettingsCardRow(
                iconRes = R.drawable.cast,
                title = stringResource(R.string.settings_connected_devices),
                subtitle = stringResource(R.string.settings_connected_devices_desc),
                accentColor = accentColor,
                containerColor = cardContainerColor,
                borderColor = cardBorderColor,
                onClick = { showConnectedDevicesDialog = true },
            )

            // 11. Help & Support
            SettingsCardRow(
                iconRes = R.drawable.info,
                title = stringResource(R.string.settings_help_support),
                subtitle = stringResource(R.string.settings_help_support_desc),
                accentColor = accentColor,
                containerColor = cardContainerColor,
                borderColor = cardBorderColor,
                onClick = { showHelpSupportDialog = true },
            )

            // 12. About Gungun
            val aboutSubtitle =
                if (latestVersionName.isNotBlank() &&
                    Updater.isUpdateAvailable(BuildConfig.BASE_VERSION_NAME, latestVersionName)
                ) {
                    stringResource(R.string.update_available_compare, latestVersionName, BuildConfig.BASE_VERSION_NAME)
                } else {
                    stringResource(R.string.settings_app_version_fmt, BuildConfig.BASE_VERSION_NAME)
                }
            SettingsCardRow(
                iconRes = R.drawable.info,
                title = stringResource(R.string.settings_about_gungun),
                subtitle = aboutSubtitle,
                accentColor = accentColor,
                containerColor = cardContainerColor,
                borderColor = cardBorderColor,
                onClick = { navController.navigate("settings/about") },
            )

            // Optional Log Out action only shown when user explicitly has an active YouTube session
            if (isLoggedIn) {
                Surface(
                    onClick = { showLogoutConfirmDialog = true },
                    shape = RoundedCornerShape(16.dp),
                    color = cardContainerColor,
                    border = BorderStroke(1.dp, colorScheme.error.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 15.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.logout),
                            contentDescription = null,
                            tint = colorScheme.error,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.action_logout),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.error,
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SettingsPopupDialog(
    onDismiss: () -> Unit,
    iconRes: Int,
    title: String,
    subtitle: String?,
    accentColor: Color,
    isDarkTheme: Boolean,
    containerColor: Color,
    borderColor: Color,
    buttons: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val headerTint = accentColor.copy(alpha = if (isDarkTheme) 0.16f else 0.10f)
    val dividerColor = colorScheme.outlineVariant.copy(alpha = if (isDarkTheme) 0.28f else 0.45f)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
        ),
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = containerColor,
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .heightIn(max = 680.dp)
                .imePadding(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(headerTint, containerColor, containerColor),
                        ),
                    ),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 12.dp, top = 16.dp, bottom = 14.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(accentColor.copy(alpha = 0.16f)),
                    ) {
                        Icon(
                            painter = painterResource(iconRes),
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Spacer(Modifier.height(1.dp))
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        onClick = onDismiss,
                        shape = CircleShape,
                        color = colorScheme.onSurface.copy(alpha = 0.08f),
                        modifier = Modifier.size(32.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(R.drawable.close),
                                contentDescription = stringResource(R.string.close),
                                tint = colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                HorizontalDivider(color = dividerColor)

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    content = content,
                )

                if (buttons != null) {
                    HorizontalDivider(color = dividerColor)
                    Row(
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        content = buttons,
                    )
                }
            }
        }
    }
}

@Composable
private fun LocalProfileSetupDialog(
    initialName: String,
    initialTagline: String,
    initialAvatarUri: String,
    isLoggedIn: Boolean,
    accentColor: Color,
    isDarkTheme: Boolean,
    dialogContainerColor: Color,
    dialogBorderColor: Color,
    cardContainerColor: Color,
    cardBorderColor: Color,
    onDismiss: () -> Unit,
    onSave: (name: String, tagline: String, avatarUri: String) -> Unit,
    onOpenYouTubeSync: () -> Unit,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val colorScheme = MaterialTheme.colorScheme
    var nameInput by rememberSaveable { mutableStateOf(initialName) }
    var taglineInput by rememberSaveable { mutableStateOf(initialTagline) }
    var avatarUri by rememberSaveable { mutableStateOf(initialAvatarUri) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val persisted = copyAvatarToInternalFile(context, uri)
                if (persisted != null) {
                    avatarUri = persisted
                }
            }
        }
    }

    SettingsPopupDialog(
        onDismiss = onDismiss,
        iconRes = R.drawable.person,
        title = stringResource(R.string.settings_profile_edit_title),
        subtitle = stringResource(R.string.settings_profile_edit_subtitle),
        accentColor = accentColor,
        isDarkTheme = isDarkTheme,
        containerColor = dialogContainerColor,
        borderColor = dialogBorderColor,
        buttons = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = {
                    onSave(nameInput.trim(), taglineInput.trim(), avatarUri.trim())
                },
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.save),
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = cardContainerColor,
            border = BorderStroke(1.dp, cardBorderColor),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                LocalProfileAvatar(
                    displayName = nameInput.ifBlank { stringResource(R.string.settings_profile_default_name) },
                    avatarModel = avatarUri.ifBlank { null },
                    accentColor = accentColor,
                    showEditBadge = false,
                    hasCustomName = nameInput.isNotBlank(),
                    sizeDp = 56,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = nameInput.ifBlank { stringResource(R.string.settings_profile_default_name) },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = taglineInput.ifBlank { stringResource(R.string.settings_profile_default_subtitle) },
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    FilledTonalButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_profile_choose_photo),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    if (avatarUri.isNotBlank()) {
                        Text(
                            text = stringResource(R.string.settings_profile_remove_photo),
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.error,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { avatarUri = "" }
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = nameInput,
            onValueChange = { nameInput = it },
            label = { Text(stringResource(R.string.settings_profile_name_label)) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = accentColor,
                unfocusedBorderColor = cardBorderColor,
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = taglineInput,
            onValueChange = { taglineInput = it },
            label = { Text(stringResource(R.string.settings_profile_tagline_label)) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = accentColor,
                unfocusedBorderColor = cardBorderColor,
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        SettingsCardRow(
            iconRes = R.drawable.sync,
            title = if (isLoggedIn) {
                stringResource(R.string.account)
            } else {
                stringResource(R.string.settings_profile_youtube_optional)
            },
            subtitle = if (isLoggedIn) {
                stringResource(R.string.settings_profile_youtube_connected_desc)
            } else {
                stringResource(R.string.settings_profile_youtube_sync_desc)
            },
            accentColor = accentColor,
            containerColor = cardContainerColor,
            borderColor = cardBorderColor,
            onClick = onOpenYouTubeSync,
        )
    }
}

private suspend fun copyAvatarToInternalFile(
    context: Context,
    sourceUri: Uri,
): String? = withContext(Dispatchers.IO) {
    runCatching {
        val targetFile = File(context.filesDir, "local_profile_avatar_${System.currentTimeMillis()}.jpg")
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            targetFile.outputStream().use { output ->
                input.copyTo(output)
            }
        } ?: return@withContext null
        Uri.fromFile(targetFile).toString()
    }.getOrNull()
}

private fun cleanupUnusedLocalAvatars(
    context: Context,
    keepUri: String,
) {
    val keepName = runCatching { Uri.parse(keepUri).lastPathSegment }.getOrNull()
    context.filesDir
        .listFiles { _, name ->
            name.startsWith("local_profile_avatar_") &&
                name.endsWith(".jpg") &&
                name != keepName
        }?.forEach { it.delete() }
}

@Composable
private fun SettingsCardRow(
    iconRes: Int,
    title: String,
    subtitle: String,
    accentColor: Color,
    containerColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.14f)),
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(1.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                painter = painterResource(R.drawable.navigate_next),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun SettingsSwitchCardRow(
    iconRes: Int,
    title: String,
    subtitle: String,
    checked: Boolean,
    accentColor: Color,
    containerColor: Color,
    borderColor: Color,
    onCheckedChange: (Boolean) -> Unit,
) {
    Surface(
        onClick = { onCheckedChange(!checked) },
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.14f)),
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(1.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedTrackColor = accentColor,
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        }
    }
}
