/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music

import android.Manifest
import android.annotation.SuppressLint
import android.app.ForegroundServiceStartNotAllowedException
import android.app.LocaleManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.LocaleList
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastAny
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.core.util.Consumer
import androidx.core.view.WindowCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.coroutineScope
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.crossfade
import coil3.toBitmap
import com.gungun.innertube.YouTube
import com.gungun.innertube.models.SongItem
import com.gungun.innertube.models.WatchEndpoint
import com.gungun.innertube.utils.parseCookieString
import com.gungun.music.constants.AccountNameKey
import com.gungun.music.constants.AppBarHeight
import com.gungun.music.constants.AppLanguageKey
import com.gungun.music.constants.CheckForUpdatesKey
import com.gungun.music.constants.DarkModeKey
import com.gungun.music.constants.DefaultOpenTabKey
import com.gungun.music.constants.DismissedKmpUpdateKey
import com.gungun.music.constants.DismissedStandaloneUpdateKey
import com.gungun.music.constants.DensityScaleKey
import com.gungun.music.constants.DisableScreenshotKey
import com.gungun.music.constants.DynamicThemeKey
import com.gungun.music.constants.EnableHighRefreshRateKey
import com.gungun.music.constants.EnableLandscapeScalingKey
import com.gungun.music.constants.ExperimentalLyricsKey
import com.gungun.music.constants.ForceBottomNavBarKey
import com.gungun.music.constants.InnerTubeCookieKey
import com.gungun.music.constants.LastSeenVersionKey
import com.gungun.music.constants.LocalProfileAvatarUriKey
import com.gungun.music.constants.LocalProfileNameKey
import com.gungun.music.constants.WelcomeSeenKey
import com.gungun.music.constants.LyricsProviderOrderKey
import com.gungun.music.constants.MiniPlayerBottomSpacing
import com.gungun.music.constants.MiniPlayerHeight
import com.gungun.music.constants.MusicGenresKey
import com.gungun.music.constants.MusicLanguagesKey
import com.gungun.music.constants.NavigationBarAnimationSpec
import com.gungun.music.constants.NavigationBarHeight
import com.gungun.music.constants.PauseListenHistoryKey
import com.gungun.music.constants.PauseSearchHistoryKey
import com.gungun.music.constants.PreferredLyricsProvider
import com.gungun.music.constants.PreferredLyricsProviderKey
import com.gungun.music.constants.PureBlackKey
import com.gungun.music.constants.SYSTEM_DEFAULT
import com.gungun.music.constants.SelectedThemeColorKey
import com.gungun.music.constants.SimpMusicMigrationDoneKey
import com.gungun.music.constants.SlimNavBarHeight
import com.gungun.music.constants.SlimNavBarKey
import com.gungun.music.constants.StopMusicOnTaskClearKey
import com.gungun.music.constants.UpdateNotificationsEnabledKey
import com.gungun.music.constants.UseNewMiniPlayerDesignKey
import com.gungun.music.constants.VideoThumbnailMigrationDoneKey
import com.gungun.music.db.MusicDatabase
import com.gungun.music.db.entities.SearchHistory
import com.gungun.music.extensions.toEnum
import com.gungun.music.lyrics.LyricsProviderRegistry
import com.gungun.music.models.toMediaMetadata
import com.gungun.music.playback.DownloadUtil
import com.gungun.music.playback.MusicService
import com.gungun.music.playback.MusicService.MusicBinder
import com.gungun.music.playback.PlayerConnection
import com.gungun.music.playback.queues.YouTubeQueue
import com.gungun.music.ui.component.AppNavigationBar
import com.gungun.music.ui.component.AppNavigationRail
import com.gungun.music.ui.component.BottomSheetMenu
import com.gungun.music.ui.component.BottomSheetPage
import com.gungun.music.ui.component.GungunWordmark
import com.gungun.music.ui.component.LocalBottomSheetPageState
import com.gungun.music.ui.component.LocalMenuState
import com.gungun.music.ui.component.LocalProfileAvatar
import com.gungun.music.ui.component.isFullscreenModalRoute
import com.gungun.music.ui.component.isGlobalUtilityRoute
import com.gungun.music.ui.component.rememberBottomSheetState
import com.gungun.music.ui.component.resolveSelectedMainTabRoute
import com.gungun.music.ui.component.shouldShowBottomNavigation
import com.gungun.music.ui.component.shimmer.ShimmerTheme
import com.gungun.music.ui.menu.YouTubeSongMenu
import com.gungun.music.ui.player.BottomSheetPlayer
import com.gungun.music.ui.screens.Screens
import com.gungun.music.ui.screens.navigationBuilder
import com.gungun.music.ui.screens.WelcomeScreen
import com.gungun.music.ui.screens.settings.ChangelogScreen
import com.gungun.music.ui.screens.settings.DarkMode
import com.gungun.music.ui.screens.settings.NavigationTab
import com.gungun.music.ui.theme.ColorSaver
import com.gungun.music.ui.theme.DefaultThemeColor
import com.gungun.music.ui.theme.GungunAtmosphericBackdrop
import com.gungun.music.ui.theme.GungunTheme
import com.gungun.music.ui.theme.LocalGungunGlass
import com.gungun.music.ui.theme.LEGACY_PINK_DEFAULT_ARGB
import com.gungun.music.ui.theme.PlayerColorExtractor
import com.gungun.music.ui.theme.TimeOfDayPeriod
import com.gungun.music.ui.theme.extractThemeColor
import com.gungun.music.ui.theme.gungunAdaptiveTopBar
import com.gungun.music.ui.theme.gungunTopAppBarColors
import com.gungun.music.ui.theme.resolveSelectedThemeColor
import com.gungun.music.ui.utils.appBarScrollBehavior
import com.gungun.music.ui.utils.resetHeightOffset
import com.gungun.music.utils.ReleaseInfo
import com.gungun.music.utils.SearchRoutes
import com.gungun.music.utils.SyncUtils
import com.gungun.music.utils.ArtistNameAliases
import com.gungun.music.utils.Updater
import com.gungun.music.utils.dataStore
import com.gungun.music.utils.safeDataStoreEdit
import com.gungun.music.utils.get
import com.gungun.music.utils.rememberEnumPreference
import com.gungun.music.utils.rememberPreference
import com.gungun.music.utils.reportException
import com.gungun.music.utils.setAppLocale
import com.gungun.music.viewmodels.HomeViewModel
import com.gungun.music.widget.PlaylistWidgetReceiver
import com.valentinilk.shimmer.LocalShimmerTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject

private data class AvailableUpdate(
    val release: ReleaseInfo,
    val downloadUrl: String,
    val isKmp: Boolean,
) {
    val dismissalKey = if (isKmp) DismissedKmpUpdateKey else DismissedStandaloneUpdateKey
}

@Suppress("DEPRECATION", "ASSIGNED_BUT_NEVER_ACCESSED_VARIABLE")
@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    companion object {
        private const val ACTION_SEARCH = "com.gungun.music.action.SEARCH"
        private const val ACTION_LIBRARY = "com.gungun.music.action.LIBRARY"
        const val ACTION_RECOGNITION = "com.gungun.music.action.RECOGNITION"
        const val ACTION_OPEN_WIDGET_TARGET = "com.gungun.music.action.OPEN_WIDGET_TARGET"
        const val EXTRA_AUTO_START_RECOGNITION = "auto_start_recognition"
        const val EXTRA_WIDGET_TARGET_TYPE = "widget_target_type"
        const val EXTRA_WIDGET_TARGET_ID = "widget_target_id"
    }

    @Inject
    lateinit var database: MusicDatabase

    @Inject
    lateinit var downloadUtil: DownloadUtil

    @Inject
    lateinit var syncUtils: SyncUtils

    private lateinit var navController: NavHostController
    private var pendingIntent: Intent? = null
    private var latestVersionName by mutableStateOf(BuildConfig.BASE_VERSION_NAME)

    // Keep PlayerConnection as regular property - NOT mutableStateOf to prevent UI recomposition
    // when it becomes null during onStop. Only update the snapshot for Compose when needed.
    private var playerConnection: PlayerConnection? = null

    // This is the snapshot we pass to Compose - changes here trigger recomposition
    private var playerConnectionSnapshot by mutableStateOf<PlayerConnection?>(null)

    private var isServiceBound = false

    private val serviceConnection =
        object : ServiceConnection {
            override fun onServiceConnected(
                name: ComponentName?,
                service: IBinder?,
            ) {
                if (service is MusicBinder) {
                    playerConnection = PlayerConnection(this@MainActivity, service, database, lifecycleScope)
                    playerConnectionSnapshot = playerConnection
                }
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                playerConnection?.dispose()
                // DO NOT null out playerConnection here - keep it for when service reconnects
                // DO NOT update playerConnectionSnapshot - this is the key to preventing recomposition
            }
        }

    private fun safeUnbindService(source: String) {
        if (!isServiceBound) return
        try {
            unbindService(serviceConnection)
        } catch (e: IllegalArgumentException) {
            Timber.tag("MainActivity").w(e, "Service was not bound when attempting to unbind in $source")
        } finally {
            isServiceBound = false
            playerConnection?.dispose()
            // DO NOT null out playerConnection here - keep it for reconnection
            // DO NOT update playerConnectionSnapshot - this prevents UI recomposition
        }
    }

    override fun onStart() {
        super.onStart()
        // Request notification permission on Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1000)
            }
        }

        // Start the playback service explicitly once so it can outlive binding.
        // Re-issuing startForegroundService() while an existing service instance is already
        // running can trigger "did not then call startForeground" on some Android 9 devices
        // when the framework expects a fresh foreground promotion for that start request.
        if (!MusicService.isRunning) {
            val serviceIntent = Intent(this, MusicService::class.java)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    ContextCompat.startForegroundService(this, serviceIntent)
                } else {
                    startService(serviceIntent)
                }
            } catch (e: ForegroundServiceStartNotAllowedException) {
                Timber.w(e, "Cannot start foreground service from background")
            } catch (e: IllegalStateException) {
                Timber.w(e, "Failed to start foreground service")
            }
        }

        // Bind to service - if already bound, this is a no-op but ensures we stay connected
        if (!isServiceBound) {
            bindService(
                Intent(this, MusicService::class.java),
                serviceConnection,
                BIND_AUTO_CREATE,
            )
            isServiceBound = true
        }
    }

    override fun onStop() {
        // Keep the service binding and PlayerConnection alive while the Activity is
        // backgrounded so playback controls remain immediately responsive when returning.
        // Full teardown happens in onDestroy() via safeUnbindService().
        super.onStop()
    }

    override fun onDestroy() {
        super.onDestroy()
        val stopServiceOnClear = dataStore.get(StopMusicOnTaskClearKey, false) && isFinishing

        // Full cleanup - only on actual destroy
        playerConnection?.dispose()
        playerConnection = null
        playerConnectionSnapshot = null

        // Unbind before stopService: a started+bound service does not stop until all clients unbind.
        safeUnbindService("onDestroy()")

        if (stopServiceOnClear) {
            stopService(Intent(this, MusicService::class.java))
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (::navController.isInitialized) {
            handleWidgetTargetIntent(intent, navController)
            handleDeepLinkIntent(intent, navController)
        } else {
            pendingIntent = intent
        }
    }

    @SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_LTR
        WindowCompat.setDecorFitsSystemWindows(window, false)

        val initialAppLang = dataStore[AppLanguageKey]
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = getSystemService(LocaleManager::class.java)
            val targetLocales = if (initialAppLang == null || initialAppLang == SYSTEM_DEFAULT || initialAppLang.isEmpty()) {
                LocaleList.getEmptyLocaleList()
            } else {
                LocaleList.forLanguageTags(initialAppLang)
            }
            if (localeManager != null && localeManager.applicationLocales != targetLocales) {
                localeManager.applicationLocales = targetLocales
            }
        }
        val targetLocale = if (initialAppLang == null || initialAppLang == SYSTEM_DEFAULT || initialAppLang.isEmpty()) {
            Locale.getDefault()
        } else {
            Locale.forLanguageTag(initialAppLang)
        }
        setAppLocale(this, targetLocale)

        lifecycleScope.launch {
            dataStore.data
                .map { it[AppLanguageKey] ?: SYSTEM_DEFAULT }
                .distinctUntilChanged()
                .collectLatest { lang ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val localeManager = getSystemService(LocaleManager::class.java)
                        val targetLocales = if (lang == SYSTEM_DEFAULT || lang.isEmpty()) {
                            LocaleList.getEmptyLocaleList()
                        } else {
                            LocaleList.forLanguageTags(lang)
                        }
                        if (localeManager != null && localeManager.applicationLocales != targetLocales) {
                            localeManager.applicationLocales = targetLocales
                        }
                    }
                    val loc = if (lang == SYSTEM_DEFAULT || lang.isEmpty()) {
                        Locale.getDefault()
                    } else {
                        Locale.forLanguageTag(lang)
                    }
                    setAppLocale(this@MainActivity, loc)
                }
        }

        lifecycleScope.launch {
            dataStore.data
                .map { it[DisableScreenshotKey] ?: false }
                .distinctUntilChanged()
                .collectLatest {
                    if (it) {
                        window.setFlags(
                            WindowManager.LayoutParams.FLAG_SECURE,
                            WindowManager.LayoutParams.FLAG_SECURE,
                        )
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }
        }

        // Defer migration and version tracking to avoid blocking first frame
        lifecycleScope.launch(Dispatchers.IO) {
            val preferences = dataStore.data.first()
            val currentVersion = BuildConfig.BASE_VERSION_NAME

            // SimpMusic Removal Migration
            if (preferences[SimpMusicMigrationDoneKey] != true) {
                safeDataStoreEdit { settings ->
                    val currentOrder = settings[LyricsProviderOrderKey] ?: ""
                    if (currentOrder.contains("SimpMusic")) {
                        val orderList =
                            currentOrder
                                .split(",")
                                .map { it.trim() }
                                .filter { it.isNotBlank() && it != "SimpMusic" }
                                .toMutableList()
                        if (orderList.isEmpty()) {
                            settings[LyricsProviderOrderKey] = ""
                        } else {
                            settings[LyricsProviderOrderKey] = orderList.joinToString(",")
                        }
                    }
                    if (settings[PreferredLyricsProviderKey] == "SIMPMUSIC") {
                        settings[PreferredLyricsProviderKey] = PreferredLyricsProvider.LRCLIB.name
                    }
                    settings[SimpMusicMigrationDoneKey] = true
                }
            }

            if (preferences[VideoThumbnailMigrationDoneKey] != true) {
                database.repairMissingVideoThumbnails()
                safeDataStoreEdit { settings ->
                    settings[VideoThumbnailMigrationDoneKey] = true
                }
            }
        }

        setContent {
            GungunApp(
                latestVersionName = latestVersionName,
                onLatestVersionNameChange = { latestVersionName = it },
                playerConnection = playerConnectionSnapshot,
                database = database,
                downloadUtil = downloadUtil,
                syncUtils = syncUtils,
            )
        }
    }

    @SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun GungunApp(
        latestVersionName: String,
        onLatestVersionNameChange: (String) -> Unit,
        playerConnection: PlayerConnection?,
        database: MusicDatabase,
        downloadUtil: DownloadUtil,
        syncUtils: SyncUtils,
    ) {
        var availableUpdate by remember { mutableStateOf<AvailableUpdate?>(null) }

        val enableDynamicTheme by rememberPreference(DynamicThemeKey, defaultValue = true)
        val enableHighRefreshRate by rememberPreference(EnableHighRefreshRateKey, defaultValue = true)

        LaunchedEffect(enableHighRefreshRate) {
            val window = this@MainActivity.window
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val layoutParams = window.attributes
                if (enableHighRefreshRate) {
                    layoutParams.preferredDisplayModeId = 0
                } else {
                    val modes = window.windowManager.defaultDisplay.supportedModes
                    val mode60 =
                        modes.firstOrNull { kotlin.math.abs(it.refreshRate - 60f) < 1f }
                            ?: modes.minByOrNull { kotlin.math.abs(it.refreshRate - 60f) }

                    if (mode60 != null) {
                        layoutParams.preferredDisplayModeId = mode60.modeId
                    }
                }
                window.attributes = layoutParams
            } else {
                val params = window.attributes
                if (enableHighRefreshRate) {
                    params.preferredRefreshRate = 0f
                } else {
                    params.preferredRefreshRate = 60f
                }
                window.attributes = params
            }
        }

        val darkTheme by rememberEnumPreference(DarkModeKey, defaultValue = DarkMode.AUTO)
        val isSystemInDarkTheme = isSystemInDarkTheme()
        val useDarkTheme =
            remember(darkTheme, isSystemInDarkTheme) {
                if (darkTheme == DarkMode.AUTO) isSystemInDarkTheme else darkTheme == DarkMode.ON
            }

        LaunchedEffect(useDarkTheme) {
            setSystemBarAppearance(useDarkTheme)
        }

        val enableLandscapeScaling by rememberPreference(EnableLandscapeScalingKey, defaultValue = false)
        val userDensityScale by rememberPreference(DensityScaleKey, defaultValue = 1f)
        val pureBlackEnabled by rememberPreference(PureBlackKey, defaultValue = false)
        val pureBlack =
            remember(pureBlackEnabled, useDarkTheme) {
                pureBlackEnabled && useDarkTheme
            }

        val (selectedThemeColorInt, onSelectedThemeColorIntChange) = rememberPreference(SelectedThemeColorKey, defaultValue = DefaultThemeColor.toArgb())
        LaunchedEffect(selectedThemeColorInt) {
            if (selectedThemeColorInt == LEGACY_PINK_DEFAULT_ARGB) {
                onSelectedThemeColorIntChange(DefaultThemeColor.toArgb())
            }
        }
        val selectedThemeColor = resolveSelectedThemeColor(selectedThemeColorInt)

        val showChangelog = rememberSaveable { mutableStateOf(false) }
        val showWelcome = rememberSaveable { mutableStateOf(false) }
        val welcomeChecked = rememberSaveable { mutableStateOf(false) }
        val showPersonalizationPrompt = rememberSaveable { mutableStateOf(false) }
        val promptNeedLanguages = rememberSaveable { mutableStateOf(false) }
        val promptNeedGenres = rememberSaveable { mutableStateOf(false) }
        val personalizationDismissed = rememberSaveable { mutableStateOf(false) }

        var themeColor by rememberSaveable(stateSaver = ColorSaver) {
            mutableStateOf(if (enableDynamicTheme) DefaultThemeColor else selectedThemeColor)
        }

        LaunchedEffect(playerConnection, enableDynamicTheme, selectedThemeColor) {
            if (!enableDynamicTheme) {
                themeColor = selectedThemeColor
                return@LaunchedEffect
            }
            if (playerConnection == null) {
                themeColor = DefaultThemeColor
                return@LaunchedEffect
            }

            playerConnection.service.currentMediaMetadata
                .distinctUntilChanged { old, new -> old?.id == new?.id && old?.thumbnailUrl == new?.thumbnailUrl }
                .collectLatest { song ->
                    val thumbUrl = song?.thumbnailUrl
                    if (!thumbUrl.isNullOrBlank()) {
                        val cached = PlayerColorExtractor.getCachedSeedColor(thumbUrl)
                        if (cached != null) {
                            withFrameNanos { }
                            themeColor = cached
                            return@collectLatest
                        }
                        withContext(Dispatchers.IO) {
                            try {
                                val result =
                                    imageLoader.execute(
                                        ImageRequest
                                            .Builder(this@MainActivity)
                                            .data(thumbUrl)
                                            .size(96, 96)
                                            .allowHardware(false)
                                            .memoryCachePolicy(CachePolicy.ENABLED)
                                            .diskCachePolicy(CachePolicy.ENABLED)
                                            .networkCachePolicy(CachePolicy.ENABLED)
                                            .crossfade(false)
                                            .build(),
                                    )
                                val extractedColor =
                                    result.image?.toBitmap()?.extractThemeColor(fallbackColor = DefaultThemeColor)
                                        ?: DefaultThemeColor
                                PlayerColorExtractor.cacheSeedColor(thumbUrl, extractedColor)
                                withFrameNanos { }
                                themeColor = extractedColor
                            } catch (e: Exception) {
                                withFrameNanos { }
                                themeColor = DefaultThemeColor
                            }
                        }
                    } else {
                        themeColor = DefaultThemeColor
                    }
                }
        }

        var currentTimePeriod by remember {
            mutableStateOf(
                TimeOfDayPeriod.fromHour(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)),
            )
        }
        LaunchedEffect(Unit) {
            while (true) {
                delay(60_000L)
                val updatedPeriod = TimeOfDayPeriod.fromHour(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
                if (updatedPeriod != currentTimePeriod) {
                    currentTimePeriod = updatedPeriod
                }
            }
        }

        GungunTheme(
            darkTheme = useDarkTheme,
            pureBlack = pureBlack,
            themeColor = themeColor,
            timePeriod = currentTimePeriod,
        ) {
            val view = androidx.compose.ui.platform.LocalView.current
            if (!view.isInEditMode) {
                androidx.compose.runtime.SideEffect {
                    val window = (view.context as? android.app.Activity)?.window ?: this@MainActivity.window
                    val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                    insetsController.isAppearanceLightStatusBars = !useDarkTheme
                    insetsController.isAppearanceLightNavigationBars = !useDarkTheme
                }
            }

            val currentDensity = LocalDensity.current
            val windowInfo = LocalWindowInfo.current
            val containerSize = windowInfo.containerDpSize
            val smallestDimensionDp = minOf(containerSize.width, containerSize.height)

            val landscapeDensityScale =
                remember(smallestDimensionDp, enableLandscapeScaling) {
                    if (enableLandscapeScaling) {
                        when {
                            smallestDimensionDp >= 840.dp -> 1.15f
                            smallestDimensionDp >= 720.dp -> 1.1f
                            smallestDimensionDp >= 600.dp -> 1.05f
                            else -> 1.0f
                        }
                    } else {
                        1.0f
                    }
                }
            val scaledDensity: Density = remember(currentDensity, landscapeDensityScale, userDensityScale) {
                Density(
                    density = currentDensity.density * landscapeDensityScale * userDensityScale,
                    fontScale = currentDensity.fontScale,
                )
            }

            CompositionLocalProvider(LocalDensity provides scaledDensity) {
            BoxWithConstraints(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(if (pureBlack) Color.Black else MaterialTheme.colorScheme.background),
            ) {
                GungunAtmosphericBackdrop(
                    pureBlack = pureBlack,
                    modifier = Modifier.matchParentSize(),
                )
                val density = LocalDensity.current
                val configuration = LocalWindowInfo.current
                val cutoutInsets = WindowInsets.displayCutout
                val windowsInsets = WindowInsets.systemBars
                val bottomInset = with(density) { windowsInsets.getBottom(density).toDp() }
                val bottomInsetDp = WindowInsets.systemBars.asPaddingValues().calculateBottomPadding()

                val navController = rememberNavController()

                LaunchedEffect(Unit) {
                    val prefs = dataStore.data.first()
                    val welcomeSeen = prefs[WelcomeSeenKey] ?: false
                    val lastSeenVersion = prefs[LastSeenVersionKey] ?: ""
                    val currentVersion = BuildConfig.BASE_VERSION_NAME
                    val hasLanguages = com.gungun.music.models.MusicLanguages.sanitize(prefs[MusicLanguagesKey] ?: emptySet()).isNotEmpty()
                    val hasGenres = com.gungun.music.models.MusicGenres.sanitize(prefs[MusicGenresKey] ?: emptySet()).isNotEmpty()
                    if (!welcomeSeen) {
                        showWelcome.value = true
                    } else {
                        if (lastSeenVersion.isEmpty()) {
                            safeDataStoreEdit { settings ->
                                settings[LastSeenVersionKey] = currentVersion
                            }
                        } else if (lastSeenVersion != currentVersion) {
                            showChangelog.value = true
                        }
                        if (!personalizationDismissed.value && (!hasLanguages || !hasGenres)) {
                            promptNeedLanguages.value = !hasLanguages
                            promptNeedGenres.value = !hasGenres
                            showPersonalizationPrompt.value = true
                        }
                    }
                    welcomeChecked.value = true
                }

                val homeViewModel: HomeViewModel = hiltViewModel()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val (previousTab, setPreviousTab) = rememberSaveable { mutableStateOf("home") }

                val navigationItems = Screens.MainScreens
                val routeIndexMap = remember(navigationItems) {
                    navigationItems.mapIndexed { i, s -> s.route to i }.toMap()
                }
                val (forceBottomNav) = rememberPreference(ForceBottomNavBarKey, defaultValue = false)
                val (slimNav) = rememberPreference(SlimNavBarKey, defaultValue = false)
                val (useNewMiniPlayerDesign) = rememberPreference(UseNewMiniPlayerDesignKey, defaultValue = true)
                val (defaultOpenTabInt) = rememberPreference(DefaultOpenTabKey, defaultValue = NavigationTab.HOME.name)
                val defaultOpenTab = remember(defaultOpenTabInt) {
                    try {
                        NavigationTab.valueOf(defaultOpenTabInt)
                    } catch (_: IllegalArgumentException) {
                        NavigationTab.HOME
                    }
                }
                val tabOpenedFromShortcut =
                    remember {
                        when (intent?.action) {
                            ACTION_SEARCH -> NavigationTab.SEARCH
                            ACTION_LIBRARY -> NavigationTab.LIBRARY
                            else -> null
                        }
                    }

                val topLevelScreens =
                    remember {
                        listOf(
                            Screens.Home.route,
                            Screens.Library.route,
                            "settings",
                        )
                    }

                val (query, onQueryChange) =
                    rememberSaveable(stateSaver = TextFieldValue.Saver) {
                        mutableStateOf(TextFieldValue())
                    }

                val onSearch: (String) -> Unit =
                    remember {
                        { searchQuery ->
                            if (searchQuery.isNotEmpty()) {
                                navController.navigate(SearchRoutes.resultRoute(searchQuery))

                                if (dataStore[PauseSearchHistoryKey] != true) {
                                    lifecycleScope.launch(Dispatchers.IO) {
                                        runCatching {
                                            database.insert(SearchHistory(query = searchQuery))
                                        }.onFailure { throwable ->
                                            Timber
                                                .tag("MainActivity")
                                                .w(throwable, "Failed to save search history for query: %s", searchQuery)
                                        }
                                    }
                                }
                            }
                        }
                    }

                val currentRoute by remember {
                    derivedStateOf { navBackStackEntry?.destination?.route }
                }

                val inSearchScreen by remember {
                    derivedStateOf { currentRoute?.startsWith("search/") == true }
                }

                val initialTabRoute =
                    when (tabOpenedFromShortcut ?: defaultOpenTab) {
                        NavigationTab.HOME -> Screens.Home.route
                        NavigationTab.SEARCH -> Screens.Search.route
                        NavigationTab.LIBRARY -> Screens.Library.route
                    }
                var lastMainTabRoute by rememberSaveable { mutableStateOf(initialTabRoute) }
                val selectedMainTabRoute =
                    remember(currentRoute, lastMainTabRoute) {
                        resolveSelectedMainTabRoute(
                            currentRoute = currentRoute,
                            lastMainTabRoute = lastMainTabRoute,
                        )
                    }
                LaunchedEffect(currentRoute) {
                    val resolvedTab =
                        resolveSelectedMainTabRoute(
                            currentRoute = currentRoute,
                            lastMainTabRoute = lastMainTabRoute,
                        )
                    if (resolvedTab != lastMainTabRoute) {
                        lastMainTabRoute = resolvedTab
                    }
                }

                val isImeVisible = WindowInsets.ime.getBottom(density) > 0
                val isFullscreenRoute = isFullscreenModalRoute(currentRoute)

                val shouldShowNavigationBar =
                    remember(currentRoute, isImeVisible) {
                        shouldShowBottomNavigation(
                            currentRoute = currentRoute,
                            isImeVisible = isImeVisible,
                        )
                    }

                val isLandscape = configuration.containerDpSize.width > configuration.containerDpSize.height
                val isTablet = configuration.containerDpSize.width >= 600.dp

                val showRail = !forceBottomNav && (isLandscape || isTablet) && !inSearchScreen
                val activeNavBarHeight = if (slimNav) SlimNavBarHeight else NavigationBarHeight

                val navPadding =
                    if (shouldShowNavigationBar && !showRail) {
                        activeNavBarHeight
                    } else {
                        0.dp
                    }

                val navigationBarHeight by animateDpAsState(
                    targetValue = if (shouldShowNavigationBar && !showRail) activeNavBarHeight else 0.dp,
                    animationSpec = if (isImeVisible) snap() else NavigationBarAnimationSpec,
                    label = "navBarHeight",
                )

                val playerBottomSheetState =
                    rememberBottomSheetState(
                        dismissedBound = 0.dp,
                        collapsedBound =
                            bottomInset +
                                (if (!showRail && shouldShowNavigationBar) navPadding else 0.dp) +
                                (if (useNewMiniPlayerDesign) MiniPlayerBottomSpacing else 0.dp) +
                                MiniPlayerHeight,
                        expandedBound = maxHeight,
                    )

                val playerReadyState =
                    playerConnection?.service?.isPlayerReady?.collectAsStateWithLifecycle()
                        ?: remember { mutableStateOf(false) }
                val playerReady by playerReadyState
                val activePlayerConnection = if (playerReady) playerConnection else null

                val playerAwareWindowInsets =
                    remember(
                        bottomInset,
                        shouldShowNavigationBar,
                        navPadding,
                        useNewMiniPlayerDesign,
                        playerBottomSheetState.isDismissed,
                        showRail,
                    ) {
                        var bottom = bottomInset
                        if (shouldShowNavigationBar && !showRail) {
                            bottom += navPadding
                        }
                        if (!playerBottomSheetState.isDismissed) {
                            bottom += MiniPlayerHeight
                            if (useNewMiniPlayerDesign) {
                                bottom += MiniPlayerBottomSpacing
                            }
                        }
                        windowsInsets
                            .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
                            .add(WindowInsets(top = AppBarHeight, bottom = bottom))
                    }
                appBarScrollBehavior(
                    canScroll = {
                        !inSearchScreen &&
                            (playerBottomSheetState.isCollapsed || playerBottomSheetState.isDismissed)
                    },
                )

                val topAppBarScrollBehavior =
                    appBarScrollBehavior(
                        canScroll = {
                            !inSearchScreen &&
                                (playerBottomSheetState.isCollapsed || playerBottomSheetState.isDismissed)
                        },
                    )

                // Navigation tracking
                LaunchedEffect(navBackStackEntry) {
                    if (inSearchScreen) {
                        val searchQuery =
                            SearchRoutes.decodeQuery(
                                navBackStackEntry?.arguments?.getString("query").orEmpty(),
                            )
                        onQueryChange(
                            TextFieldValue(
                                searchQuery,
                                TextRange(searchQuery.length),
                            ),
                        )
                    } else if (navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route }) {
                        onQueryChange(TextFieldValue())
                    }

                    // Reset scroll behavior for main navigation items
                    if (navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route }) {
                        if (navigationItems.fastAny { it.route == previousTab }) {
                            topAppBarScrollBehavior.state.resetHeightOffset()
                        }
                    }

                    topAppBarScrollBehavior.state.resetHeightOffset()

                    // Collapse player when navigating to equalizer
                    if (navBackStackEntry?.destination?.route == "equalizer" &&
                        playerBottomSheetState.isExpanded
                    ) {
                        playerBottomSheetState.collapseSoft()
                    }

                    // Track previous tab for animations
                    navController.currentBackStackEntry?.destination?.route?.let {
                        setPreviousTab(it)
                    }
                }

                LaunchedEffect(activePlayerConnection) {
                    val player = runCatching { activePlayerConnection?.player }.getOrNull()
                    if (player?.currentMediaItem == null) {
                        if (!playerBottomSheetState.isDismissed) {
                            playerBottomSheetState.dismiss()
                        }
                        return@LaunchedEffect
                    }

                    if (playerBottomSheetState.isDismissed) {
                        playerBottomSheetState.collapseSoft()
                    }
                }

                DisposableEffect(activePlayerConnection, playerBottomSheetState) {
                    val player = runCatching { activePlayerConnection?.player }.getOrNull()
                        ?: return@DisposableEffect onDispose { }
                    val listener =
                        object : Player.Listener {
                            override fun onMediaItemTransition(
                                mediaItem: MediaItem?,
                                reason: Int,
                            ) {
                                if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED &&
                                    mediaItem != null &&
                                    playerBottomSheetState.isDismissed
                                ) {
                                    playerBottomSheetState.collapseSoft()
                                }
                            }
                        }
                    player.addListener(listener)
                    onDispose {
                        player.removeListener(listener)
                    }
                }

                var shouldShowTopBar by rememberSaveable { mutableStateOf(false) }

                LaunchedEffect(navBackStackEntry) {
                    val currentRoute = navBackStackEntry?.destination?.route
                    shouldShowTopBar = currentRoute in topLevelScreens && currentRoute != "settings"
                }

                val coroutineScope = rememberCoroutineScope()
                var sharedSong: SongItem? by remember {
                    mutableStateOf(null)
                }
                val snackbarHostState = remember { SnackbarHostState() }

                LaunchedEffect(Unit) {
                    if (pendingIntent != null) {
                        handleWidgetTargetIntent(pendingIntent!!, navController)
                        handleRecognitionIntent(pendingIntent!!, navController)
                        handleDeepLinkIntent(pendingIntent!!, navController)
                        pendingIntent = null
                    } else {
                        handleWidgetTargetIntent(intent, navController)
                        handleRecognitionIntent(intent, navController)
                        handleDeepLinkIntent(intent, navController)
                    }
                }

                DisposableEffect(Unit) {
                    val listener =
                        Consumer<Intent> { intent ->
                            handleWidgetTargetIntent(intent, navController)
                            handleRecognitionIntent(intent, navController)
                            handleDeepLinkIntent(intent, navController)
                        }

                    addOnNewIntentListener(listener)
                    onDispose { removeOnNewIntentListener(listener) }
                }

                val currentTitleRes =
                    remember(navBackStackEntry) {
                        when (navBackStackEntry?.destination?.route) {
                            Screens.Home.route -> R.string.home
                            Screens.Search.route -> R.string.search
                            Screens.Library.route -> R.string.your_library
                            else -> null
                        }
                    }

                val (selectedMusicLanguages) = rememberPreference(
                    key = MusicLanguagesKey,
                    defaultValue = emptySet()
                )
                val (selectedMusicGenres) = rememberPreference(
                    key = MusicGenresKey,
                    defaultValue = emptySet()
                )
                val (localProfileName) = rememberPreference(LocalProfileNameKey, "")
                val (localProfileAvatarUri) = rememberPreference(LocalProfileAvatarUriKey, "")
                val (accountName) = rememberPreference(AccountNameKey, "")
                val (innerTubeCookie) = rememberPreference(InnerTubeCookieKey, "")
                val isAccountLoggedIn = remember(innerTubeCookie) { "SAPISID" in parseCookieString(innerTubeCookie) }
                val topBarProfileName =
                    localProfileName.trim().ifBlank {
                        if (isAccountLoggedIn) accountName.trim() else ""
                    }.ifBlank { stringResource(R.string.settings_profile_default_name) }
                val topBarProfileAvatarModel = localProfileAvatarUri.takeIf { it.isNotBlank() }
                val topBarHasCustomName =
                    localProfileName.isNotBlank() || (isAccountLoggedIn && accountName.isNotBlank())

                val pauseListenHistory by rememberPreference(PauseListenHistoryKey, defaultValue = false)
                val eventCount by database.eventCount().collectAsStateWithLifecycle(initialValue = 0)
                val showHistoryButton =
                    remember(pauseListenHistory, eventCount) {
                        !(pauseListenHistory && eventCount == 0)
                    }

                val glassTokens = LocalGungunGlass.current
                val baseBg = if (pureBlack) Color.Black else Color.Transparent
                val artistNameAliases by ArtistNameAliases.aliases.collectAsStateWithLifecycle()

                CompositionLocalProvider(
                    LocalDatabase provides database,
                    LocalNavController provides navController,
                    LocalContentColor provides if (pureBlack) Color.White else contentColorFor(MaterialTheme.colorScheme.surface),
                    LocalPlayerConnection provides playerConnection,
                    LocalPlayerAwareWindowInsets provides playerAwareWindowInsets,
                    LocalDownloadUtil provides downloadUtil,
                    LocalShimmerTheme provides ShimmerTheme,
                    LocalSyncUtils provides syncUtils,
                    LocalChangelogState provides showChangelog,
                    LocalArtistNameAliases provides artistNameAliases,
                ) {
                    if (showChangelog.value && !showWelcome.value) {
                        ChangelogScreen(
                            onDismiss = {
                                showChangelog.value = false
                                lifecycleScope.launch(Dispatchers.IO) {
                                    safeDataStoreEdit { settings ->
                                        settings[LastSeenVersionKey] = BuildConfig.BASE_VERSION_NAME
                                    }
                                }
                            },
                        )
                    }

                    val onNavigationTabClick: (Screens, Boolean) -> Unit =
                        remember(
                            navController,
                            coroutineScope,
                            topAppBarScrollBehavior,
                            playerBottomSheetState,
                        ) {
                            { screen: Screens, isSelected: Boolean ->
                                if (playerBottomSheetState.isExpanded) {
                                    playerBottomSheetState.collapseSoft()
                                }
                                val activeRoute = navController.currentBackStackEntry?.destination?.route
                                if (isSelected && activeRoute != screen.route) {
                                    val popped = navController.popBackStack(screen.route, inclusive = false)
                                    if (!popped) {
                                        navController.navigate(screen.route) {
                                            popUpTo(navController.graph.startDestinationId) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                    coroutineScope.launch {
                                        topAppBarScrollBehavior.state.resetHeightOffset()
                                    }
                                } else if (isSelected) {
                                    val targetEntry =
                                        try {
                                            if (screen == Screens.Search &&
                                                (activeRoute == SearchRoutes.ROUTE || activeRoute == "search_input")
                                            ) {
                                                navController.getBackStackEntry("search_input")
                                            } else {
                                                navController.currentBackStackEntry
                                            }
                                        } catch (e: Exception) {
                                            null
                                        }

                                    if (screen == Screens.Search) {
                                        val current = targetEntry?.savedStateHandle?.get<Int>("scrollToTopCount") ?: 0
                                        targetEntry?.savedStateHandle?.set("scrollToTopCount", current + 1)
                                    } else {
                                        targetEntry?.savedStateHandle?.set("scrollToTop", true)
                                    }

                                    coroutineScope.launch {
                                        topAppBarScrollBehavior.state.resetHeightOffset()
                                    }
                                } else {
                                    lastMainTabRoute = screen.route
                                    // Clear global utility destinations (like Settings) before saving/switching tabs
                                    // so returning to a tab doesn't unexpectedly restore Settings on top.
                                    while (isGlobalUtilityRoute(navController.currentBackStackEntry?.destination?.route)) {
                                        if (!navController.popBackStack()) break
                                    }
                                    navController.navigate(screen.route) {
                                        popUpTo(navController.graph.startDestinationId) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                    if (isGlobalUtilityRoute(navController.currentBackStackEntry?.destination?.route)) {
                                        navController.popBackStack(screen.route, inclusive = false)
                                    }
                                }
                            }
                        }

                    val onSearchLongClickAction: () -> Unit =
                        remember(navController) {
                            {
                                navController.navigate("recognition") {
                                    launchSingleTop = true
                                }
                            }
                        }

                    Scaffold(
                        containerColor = Color.Transparent,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        topBar = {
                            AnimatedVisibility(
                                visible = shouldShowTopBar,
                                enter = fadeIn(animationSpec = tween(durationMillis = 300)),
                                exit = fadeOut(animationSpec = tween(durationMillis = 200)),
                            ) {
                                Column(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .gungunAdaptiveTopBar(),
                                ) {
                                    Row {
                                        TopAppBar(
                                            title = {
                                                val currentRoute = navBackStackEntry?.destination?.route
                                                if (currentRoute == Screens.Home.route) {
                                                    GungunWordmark(
                                                        badgeSize = 30.dp,
                                                        modifier = Modifier.padding(start = 2.dp),
                                                    )
                                                } else {
                                                    Text(
                                                        text = currentTitleRes?.let { stringResource(it) } ?: "",
                                                        style = MaterialTheme.typography.titleLarge,
                                                    )
                                                }
                                            },
                                            actions = {
                                                IconButton(
                                                    onClick = {
                                                        navController.navigate(Screens.Search.route) {
                                                            launchSingleTop = true
                                                        }
                                                    },
                                                ) {
                                                    Icon(
                                                        painter = painterResource(R.drawable.search),
                                                        contentDescription = stringResource(R.string.search),
                                                        tint = MaterialTheme.colorScheme.onSurface,
                                                        modifier = Modifier.size(22.dp),
                                                    )
                                                }

                                                IconButton(
                                                    onClick = {
                                                        navController.navigate("settings") {
                                                            launchSingleTop = true
                                                        }
                                                    },
                                                ) {
                                                    LocalProfileAvatar(
                                                        displayName = topBarProfileName,
                                                        avatarModel = topBarProfileAvatarModel,
                                                        accentColor = if (pureBlack) MaterialTheme.colorScheme.primary else glassTokens.timePalette.orbitalGlow,
                                                        hasCustomName = topBarHasCustomName,
                                                        showStatusDot = true,
                                                        statusBorderColor = if (pureBlack) Color.Black else glassTokens.timePalette.skyStart,
                                                        sizeDp = 34,
                                                    )
                                                }
                                            },
                                            scrollBehavior = topAppBarScrollBehavior,
                                            colors = gungunTopAppBarColors(),
                                            modifier =
                                                Modifier.windowInsetsPadding(
                                                    if (showRail) {
                                                        WindowInsets(left = NavigationBarHeight)
                                                            .add(cutoutInsets.only(WindowInsetsSides.Start))
                                                    } else {
                                                        cutoutInsets.only(WindowInsetsSides.Start + WindowInsetsSides.End)
                                                    },
                                                ),
                                        )
                                    }
                                }
                            }
                        },
                        bottomBar = {
                            // Pre-calculate values for graphicsLayer to avoid reading state during composition
                            val navBarTotalHeight = bottomInset + activeNavBarHeight

                            if (!showRail && currentRoute != "wrapped") {
                                Box {
                                    if (activePlayerConnection != null) {
                                        BottomSheetPlayer(
                                            state = playerBottomSheetState,
                                            navController = navController,
                                            pureBlack = pureBlack,
                                        )
                                    }

                                    if (!isImeVisible && (navigationBarHeight > 0.dp || shouldShowNavigationBar)) {
                                        AppNavigationBar(
                                            navigationItems = navigationItems,
                                            currentRoute = currentRoute,
                                            selectedTabRoute = selectedMainTabRoute,
                                            onItemClick = onNavigationTabClick,
                                            pureBlack = pureBlack,
                                            slimNav = slimNav,
                                            onSearchLongClick = onSearchLongClickAction,
                                            modifier =
                                                Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .height(bottomInset + activeNavBarHeight)
                                                    // Use graphicsLayer instead of offset to avoid recomposition
                                                    // graphicsLayer runs during draw phase, not composition phase
                                                    .graphicsLayer {
                                                        val navBarHeightPx = navigationBarHeight.toPx()
                                                        val activeNavBarHeightPx = activeNavBarHeight.toPx().coerceAtLeast(1f)
                                                        val totalHeightPx = navBarTotalHeight.toPx()

                                                        if (navBarHeightPx <= 0f) {
                                                            translationY = totalHeightPx
                                                            alpha = 0f
                                                        } else {
                                                            // Read progress only during draw phase
                                                            val progress = playerBottomSheetState.progress.coerceIn(0f, 1f)
                                                            val slideOffset = totalHeightPx * progress
                                                            val hideOffset =
                                                                totalHeightPx * (1f - (navBarHeightPx / activeNavBarHeightPx).coerceIn(0f, 1f))
                                                            translationY = slideOffset + hideOffset
                                                            alpha = (navBarHeightPx / activeNavBarHeightPx).coerceIn(0f, 1f) * (1f - progress)
                                                        }
                                                    },
                                        )
                                    }

                                    Box(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .align(Alignment.BottomCenter)
                                                .height(bottomInsetDp)
                                                // Use graphicsLayer for background color changes
                                                .graphicsLayer {
                                                    val progress = playerBottomSheetState.progress
                                                    alpha =
                                                        if (progress > 0f ||
                                                            isImeVisible ||
                                                            (useNewMiniPlayerDesign && !shouldShowNavigationBar)
                                                        ) {
                                                            0f
                                                        } else {
                                                            1f
                                                        }
                                                }.background(baseBg),
                                    )
                                }
                            } else {
                                if (currentRoute != "wrapped") {
                                    if (activePlayerConnection != null) {
                                        BottomSheetPlayer(
                                            state = playerBottomSheetState,
                                            navController = navController,
                                            pureBlack = pureBlack,
                                        )
                                    }
                                }

                                Box(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .align(Alignment.BottomCenter)
                                            .height(bottomInsetDp)
                                            // Use graphicsLayer for background color changes
                                            .graphicsLayer {
                                                val progress = playerBottomSheetState.progress
                                                alpha =
                                                    if (progress > 0f ||
                                                        isImeVisible ||
                                                        (useNewMiniPlayerDesign && !shouldShowNavigationBar)
                                                    ) {
                                                        0f
                                                    } else {
                                                        1f
                                                    }
                                            }.background(baseBg),
                                )
                            }
                        },
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .nestedScroll(topAppBarScrollBehavior.nestedScrollConnection),
                    ) {
                        Row(Modifier.fillMaxSize()) {
                            if (showRail && !isFullscreenRoute) {
                                AppNavigationRail(
                                    navigationItems = navigationItems,
                                    currentRoute = currentRoute,
                                    selectedTabRoute = selectedMainTabRoute,
                                    onItemClick = onNavigationTabClick,
                                    pureBlack = pureBlack,
                                    onSearchLongClick = onSearchLongClickAction,
                                )
                            }
                            Box(Modifier.weight(1f)) {
                                // NavHost with animations (Material 3 Expressive style)
                                NavHost(
                                    navController = navController,
                                    startDestination =
                                        when (tabOpenedFromShortcut ?: defaultOpenTab) {
                                            NavigationTab.HOME -> Screens.Home
                                            NavigationTab.SEARCH -> Screens.Search
                                            NavigationTab.LIBRARY -> Screens.Library
                                        }.route,
                                    enterTransition = {
                                        val currentRouteIndex = routeIndexMap[targetState.destination.route] ?: -1
                                        val previousRouteIndex = routeIndexMap[initialState.destination.route] ?: -1

                                        if (currentRouteIndex == -1 || currentRouteIndex > previousRouteIndex) {
                                            slideInHorizontally { it / 8 } + fadeIn(tween(200))
                                        } else {
                                            slideInHorizontally { -it / 8 } + fadeIn(tween(200))
                                        }
                                    },
                                    exitTransition = {
                                        val currentRouteIndex = routeIndexMap[initialState.destination.route] ?: -1
                                        val targetRouteIndex = routeIndexMap[targetState.destination.route] ?: -1

                                        if (targetRouteIndex == -1 || targetRouteIndex > currentRouteIndex) {
                                            slideOutHorizontally { -it / 8 } + fadeOut(tween(200))
                                        } else {
                                            slideOutHorizontally { it / 8 } + fadeOut(tween(200))
                                        }
                                    },
                                    popEnterTransition = {
                                        val currentRouteIndex = routeIndexMap[targetState.destination.route] ?: -1
                                        val previousRouteIndex = routeIndexMap[initialState.destination.route] ?: -1

                                        if (previousRouteIndex != -1 && previousRouteIndex < currentRouteIndex) {
                                            slideInHorizontally { it / 8 } + fadeIn(tween(200))
                                        } else {
                                            slideInHorizontally { -it / 8 } + fadeIn(tween(200))
                                        }
                                    },
                                    popExitTransition = {
                                        val currentRouteIndex = routeIndexMap[initialState.destination.route] ?: -1
                                        val targetRouteIndex = routeIndexMap[targetState.destination.route] ?: -1

                                        if (currentRouteIndex != -1 && currentRouteIndex < targetRouteIndex) {
                                            slideOutHorizontally { -it / 8 } + fadeOut(tween(200))
                                        } else {
                                            slideOutHorizontally { it / 8 } + fadeOut(tween(200))
                                        }
                                    },
                                    modifier = Modifier.nestedScroll(topAppBarScrollBehavior.nestedScrollConnection),
                                ) {
                                    navigationBuilder(
                                        navController = navController,
                                        scrollBehavior = topAppBarScrollBehavior,
                                        latestVersionName = latestVersionName,
                                        activity = this@MainActivity,
                                        snackbarHostState = snackbarHostState,
                                    )
                                }
                                if (shouldShowTopBar) {
                                    Spacer(
                                        modifier =
                                            Modifier
                                                .align(Alignment.TopCenter)
                                                .fillMaxWidth()
                                                .windowInsetsTopHeight(WindowInsets.statusBars)
                                                .background(glassTokens.topBarBrush),
                                    )
                                }
                            }
                        }
                    }

                    BottomSheetMenu(
                        state = LocalMenuState.current,
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )

                    BottomSheetPage(
                        state = LocalBottomSheetPageState.current,
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )

                    sharedSong?.let { song ->
                        playerConnection?.let {
                            Dialog(
                                onDismissRequest = { sharedSong = null },
                                properties = DialogProperties(usePlatformDefaultWidth = false),
                            ) {
                                Surface(
                                    modifier = Modifier.padding(24.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    color = AlertDialogDefaults.containerColor,
                                    tonalElevation = AlertDialogDefaults.TonalElevation,
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        YouTubeSongMenu(
                                            song = song,
                                            onDismiss = { sharedSong = null },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (!showChangelog.value && !showWelcome.value && !showPersonalizationPrompt.value) {
                        availableUpdate?.let { update ->
                            val dismissUpdate: () -> Unit = {
                                availableUpdate = null
                                lifecycleScope.launch {
                                    safeDataStoreEdit {
                                        it[update.dismissalKey] = update.release.tagName
                                    }
                                }
                            }
                            AlertDialog(
                                onDismissRequest = dismissUpdate,
                                title = { Text(stringResource(R.string.update_available_title)) },
                                text = {
                                    Column(
                                        modifier =
                                            Modifier
                                                .heightIn(max = 480.dp)
                                                .verticalScroll(rememberScrollState()),
                                    ) {
                                        Text(
                                            text =
                                                stringResource(
                                                    if (update.isKmp) {
                                                        R.string.kmp_upgrade_title
                                                    } else {
                                                        R.string.update_available_message
                                                    },
                                                    update.release.versionName,
                                                ),
                                            style = MaterialTheme.typography.bodyMedium,
                                        )
                                        if (update.isKmp) {
                                            Text(
                                                text = stringResource(R.string.kmp_upgrade_warning),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.padding(top = 12.dp),
                                            )
                                        }
                                        Text(
                                            text = stringResource(R.string.changelog),
                                            style = MaterialTheme.typography.titleSmall,
                                            modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
                                        )
                                        Text(
                                            text = update.release.description.ifBlank { stringResource(R.string.changelog_empty) },
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                },
                                confirmButton = {
                                    TextButton(
                                        onClick = {
                                            dismissUpdate()
                                            startActivity(Intent(Intent.ACTION_VIEW, update.downloadUrl.toUri()))
                                        },
                                    ) {
                                        Text(
                                            stringResource(
                                                if (update.isKmp) R.string.kmp_upgrade_action else R.string.update_action,
                                            ),
                                        )
                                    }
                                },
                                dismissButton = {
                                    TextButton(onClick = dismissUpdate) {
                                        Text(stringResource(R.string.kmp_upgrade_later))
                                    }
                                },
                            )
                        }
                    }
                    // Prevent a 1-frame flash of the Home screen before first-launch onboarding appears.
                    if (!welcomeChecked.value) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(if (pureBlack) Color.Black else MaterialTheme.colorScheme.background),
                        )
                    }
                    if (showPersonalizationPrompt.value && !showWelcome.value && !showChangelog.value) {
                        com.gungun.music.ui.component.PersonalizationPromptDialog(
                            initialLanguages = selectedMusicLanguages,
                            initialGenres = selectedMusicGenres,
                            promptLanguages = promptNeedLanguages.value,
                            promptGenres = promptNeedGenres.value,
                            onDismiss = {
                                personalizationDismissed.value = true
                                showPersonalizationPrompt.value = false
                            },
                            onSave = { pickedLanguages, pickedGenres ->
                                val cleanLanguages = com.gungun.music.models.MusicLanguages.sanitize(pickedLanguages)
                                val cleanGenres = com.gungun.music.models.MusicGenres.sanitize(pickedGenres)
                                personalizationDismissed.value = true
                                showPersonalizationPrompt.value = false
                                lifecycleScope.launch(Dispatchers.IO) {
                                    safeDataStoreEdit { settings ->
                                        if (promptNeedLanguages.value) {
                                            settings[MusicLanguagesKey] = cleanLanguages
                                        }
                                        if (promptNeedGenres.value) {
                                            settings[MusicGenresKey] = cleanGenres
                                        }
                                    }
                                }
                            },
                        )
                    }

                    AnimatedVisibility(
                        visible = showWelcome.value,
                        enter = fadeIn(tween(240)),
                        exit = fadeOut(tween(340)),
                    ) {
                        WelcomeScreen(
                            initialLanguages = selectedMusicLanguages,
                            initialGenres = selectedMusicGenres,
                            onFinish = { pickedLanguages, pickedGenres ->
                                personalizationDismissed.value = true
                                showWelcome.value = false
                                lifecycleScope.launch(Dispatchers.IO) {
                                    safeDataStoreEdit { settings ->
                                        settings[WelcomeSeenKey] = true
                                        settings[LastSeenVersionKey] = BuildConfig.BASE_VERSION_NAME
                                        settings[MusicLanguagesKey] = com.gungun.music.models.MusicLanguages.sanitize(pickedLanguages)
                                        settings[MusicGenresKey] = com.gungun.music.models.MusicGenres.sanitize(pickedGenres)
                                    }
                                }
                            },
                        )
                    }
                }
            }
            }
        }
    }

    /**
     * Handles the ACTION_RECOGNITION intent sent from the Music Recognizer Widget.
     * Always navigates to the recognition screen to show the result.
     */
    private fun handleRecognitionIntent(
        intent: Intent,
        navController: NavHostController,
    ) {
        if (intent.action != ACTION_RECOGNITION) return
        val autoStart = intent.getBooleanExtra(EXTRA_AUTO_START_RECOGNITION, false)
        intent.action = null
        intent.removeExtra(EXTRA_AUTO_START_RECOGNITION)
        navController.navigate(if (autoStart) "recognition?autoStart=true" else "recognition") {
            launchSingleTop = true
        }
    }

    private sealed class WidgetTargetRoute(val route: String) {
        data class LocalPlaylist(val id: String) : WidgetTargetRoute("local_playlist/$id")
        data class OnlinePlaylist(val id: String) : WidgetTargetRoute("online_playlist/$id")
        data object LikedSongs : WidgetTargetRoute("auto_playlist/liked")
        data object DownloadedSongs : WidgetTargetRoute("auto_playlist/downloaded")
        data class TopSongs(val limit: String) : WidgetTargetRoute("top_playlist/$limit")
    }

    private fun handleWidgetTargetIntent(
        intent: Intent,
        navController: NavHostController,
    ) {
        if (intent.action != ACTION_OPEN_WIDGET_TARGET) return

        val targetType = intent.getStringExtra(EXTRA_WIDGET_TARGET_TYPE)
        val targetId = intent.getStringExtra(EXTRA_WIDGET_TARGET_ID)
        intent.action = null
        intent.removeExtra(EXTRA_WIDGET_TARGET_TYPE)
        intent.removeExtra(EXTRA_WIDGET_TARGET_ID)

        val normalizedTargetId = targetId?.takeIf { it.isNotBlank() }

        val targetRoute = when (targetType) {
            PlaylistWidgetReceiver.TARGET_TYPE_LOCAL ->
                normalizedTargetId?.let { WidgetTargetRoute.LocalPlaylist(it) }

            PlaylistWidgetReceiver.TARGET_TYPE_ONLINE ->
                normalizedTargetId?.let { WidgetTargetRoute.OnlinePlaylist(it) }

            PlaylistWidgetReceiver.TARGET_TYPE_LIKED ->
                WidgetTargetRoute.LikedSongs

            PlaylistWidgetReceiver.TARGET_TYPE_DOWNLOADED ->
                WidgetTargetRoute.DownloadedSongs

            PlaylistWidgetReceiver.TARGET_TYPE_TOP ->
                WidgetTargetRoute.TopSongs(normalizedTargetId ?: "50")

            else -> null
        } ?: return

        navController.navigate(targetRoute.route)
    }

    private fun handleDeepLinkIntent(
        intent: Intent,
        navController: NavHostController,
    ) {
        val uri = intent.data ?: intent.extras?.getString(Intent.EXTRA_TEXT)?.toUri() ?: return
        intent.data = null
        intent.removeExtra(Intent.EXTRA_TEXT)
        val coroutineScope = lifecycle.coroutineScope

        when (val path = uri.pathSegments.firstOrNull()) {
            "playlist" -> {
                val playlistId = uri.getQueryParameter("list")
                if (playlistId.isNullOrBlank() || playlistId.equals("null", ignoreCase = true)) {
                    Toast.makeText(this, R.string.playlist_unavailable, Toast.LENGTH_SHORT).show()
                    return
                }

                if (playlistId.startsWith("OLAK5uy_")) {
                    coroutineScope.launch(Dispatchers.IO) {
                        YouTube
                            .albumSongs(playlistId)
                            .onSuccess { songs ->
                                songs.firstOrNull()?.album?.id?.let { browseId ->
                                    withContext(Dispatchers.Main) {
                                        navController.navigate("album/$browseId")
                                    }
                                }
                            }.onFailure { reportException(it) }
                    }
                } else {
                    navController.navigate("online_playlist/$playlistId")
                }
            }

            "browse" -> {
                uri.lastPathSegment?.let { browseId ->
                    navController.navigate("album/$browseId")
                }
            }

            "channel", "c" -> {
                uri.lastPathSegment?.let { artistId ->
                    navController.navigate("artist/$artistId")
                }
            }

            "search" -> {
                uri.getQueryParameter("q")?.let {
                    navController.navigate(SearchRoutes.resultRoute(it))
                }
            }

            else -> {
                val videoId =
                    when {
                        path == "watch" -> uri.getQueryParameter("v")
                        uri.host == "youtu.be" -> uri.pathSegments.firstOrNull()
                        else -> null
                    }

                val playlistId = uri.getQueryParameter("list")

                if (videoId != null) {
                    coroutineScope.launch(Dispatchers.IO) {
                        YouTube
                            .queue(listOf(videoId), playlistId)
                            .onSuccess { queue ->
                                withContext(Dispatchers.Main) {
                                    playerConnection?.playQueue(
                                        YouTubeQueue(
                                            WatchEndpoint(videoId = queue.firstOrNull()?.id, playlistId = playlistId),
                                            queue.firstOrNull()?.toMediaMetadata(),
                                        ),
                                    )
                                }
                            }.onFailure {
                                reportException(it)
                            }
                    }
                } else if (playlistId != null) {
                    coroutineScope.launch(Dispatchers.IO) {
                        YouTube
                            .queue(null, playlistId)
                            .onSuccess { queue ->
                                val firstItem = queue.firstOrNull()
                                withContext(Dispatchers.Main) {
                                    playerConnection?.playQueue(
                                        YouTubeQueue(
                                            WatchEndpoint(videoId = firstItem?.id, playlistId = playlistId),
                                            firstItem?.toMediaMetadata(),
                                        ),
                                    )
                                }
                            }.onFailure {
                                reportException(it)
                            }
                    }
                }
            }
        }
    }

    @SuppressLint("ObsoleteSdkInt")
    private fun setSystemBarAppearance(isDark: Boolean) {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !isDark
            isAppearanceLightNavigationBars = !isDark
        }
        window.statusBarColor = Color.Transparent.toArgb()
        window.navigationBarColor = Color.Transparent.toArgb()
    }
}

val LocalDatabase = staticCompositionLocalOf<MusicDatabase> { error("No database provided") }
val LocalNavController = staticCompositionLocalOf<NavController> { error("No NavController provided") }
val LocalPlayerConnection = staticCompositionLocalOf<PlayerConnection?> { error("No PlayerConnection provided") }
val LocalPlayerAwareWindowInsets = compositionLocalOf<WindowInsets> { error("No WindowInsets provided") }
val LocalDownloadUtil = staticCompositionLocalOf<DownloadUtil> { error("No DownloadUtil provided") }
val LocalSyncUtils = staticCompositionLocalOf<SyncUtils> { error("No SyncUtils provided") }
val LocalChangelogState = staticCompositionLocalOf<MutableState<Boolean>> { error("No LocalChangelogState provided") }
val LocalArtistNameAliases = staticCompositionLocalOf<Map<String, String>> { emptyMap() }
val LocalIsPlayerExpanded = compositionLocalOf { false }
