package com.cgens67.avidtune

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.provider.Settings
import android.util.Log
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastAny
import androidx.compose.ui.util.fastFirstOrNull
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.core.util.Consumer
import androidx.core.view.WindowCompat
import androidx.datastore.preferences.core.edit
import androidx.graphics.shapes.Morph
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import com.cgens67.avidtune.constants.AppBarHeight
import com.cgens67.avidtune.constants.AppFont
import com.cgens67.avidtune.constants.AppFontKey
import com.cgens67.avidtune.constants.AppTextSize
import com.cgens67.avidtune.constants.AppTextSizeKey
import com.cgens67.avidtune.constants.CustomThemeColorKey
import com.cgens67.avidtune.constants.DarkModeKey
import com.cgens67.avidtune.constants.DefaultOpenTabKey
import com.cgens67.avidtune.constants.DisableLiquidGlassKey
import com.cgens67.avidtune.constants.DisableScreenshotKey
import com.cgens67.avidtune.constants.DynamicThemeKey
import com.cgens67.avidtune.constants.LastSeenVersionCodeKey
import com.cgens67.avidtune.constants.MiniPlayerHeight
import com.cgens67.avidtune.constants.NavigationBarAnimationSpec
import com.cgens67.avidtune.constants.NavigationBarHeight
import com.cgens67.avidtune.constants.PauseSearchHistoryKey
import com.cgens67.avidtune.constants.PlayerBackgroundStyle
import com.cgens67.avidtune.constants.PlayerBackgroundStyleKey
import com.cgens67.avidtune.constants.PureBlackKey
import com.cgens67.avidtune.constants.SearchSource
import com.cgens67.avidtune.constants.SearchSourceKey
import com.cgens67.avidtune.constants.HideSystemBarsKey
import com.cgens67.avidtune.constants.SlimNavBarKey
import com.cgens67.avidtune.constants.StopMusicOnTaskClearKey
import com.cgens67.avidtune.constants.UseSystemFontKey
import com.cgens67.avidtune.db.MusicDatabase
import com.cgens67.avidtune.db.entities.SearchHistory
import com.cgens67.avidtune.extensions.toEnum
import com.cgens67.avidtune.models.toMediaMetadata
import com.cgens67.avidtune.playback.AudioExportManager
import com.cgens67.avidtune.playback.AudioExportService
import com.cgens67.avidtune.playback.DownloadUtil
import com.cgens67.avidtune.playback.MusicService
import com.cgens67.avidtune.playback.MusicService.MusicBinder
import com.cgens67.avidtune.playback.PlayerConnection
import com.cgens67.avidtune.playback.queues.YouTubeQueue
import com.cgens67.avidtune.ui.component.AudioExportSheetHost
import com.cgens67.avidtune.ui.component.AvatarPreferenceManager
import com.cgens67.avidtune.ui.component.AvatarSelection
import com.cgens67.avidtune.ui.component.BottomSheetMenu
import com.cgens67.avidtune.ui.component.BottomSheetPage
import com.cgens67.avidtune.ui.component.FloatingNavigationToolbar
import com.cgens67.avidtune.ui.component.IconButton
import com.cgens67.avidtune.ui.component.LocalBottomSheetPageState
import com.cgens67.avidtune.ui.component.LocalFloatingToolbarBackdrop
import com.cgens67.avidtune.ui.component.LocalMenuState
import com.cgens67.avidtune.ui.component.Lyrics
import com.cgens67.avidtune.ui.component.SwitchPreference
import com.cgens67.avidtune.ui.component.TopSearch
import com.cgens67.avidtune.ui.component.rememberBottomSheetState
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.cgens67.avidtune.ui.component.shimmer.ShimmerTheme
import com.cgens67.avidtune.ui.menu.YouTubeSongMenu
import com.cgens67.avidtune.ui.player.BottomSheetPlayer
import com.cgens67.avidtune.ui.player.toComposePath
import com.cgens67.avidtune.ui.screens.Screens
import com.cgens67.avidtune.ui.screens.navigationBuilder
import com.cgens67.avidtune.ui.screens.search.LocalSearchScreen
import com.cgens67.avidtune.ui.screens.search.OnlineSearchScreen
import com.cgens67.avidtune.ui.screens.settings.DarkMode
import com.cgens67.avidtune.ui.screens.settings.NavigationTab
import com.cgens67.avidtune.ui.screens.settings.ThemePalettes
import com.cgens67.avidtune.ui.theme.AvidTuneTheme
import com.cgens67.avidtune.ui.theme.ColorSaver
import com.cgens67.avidtune.ui.theme.DefaultThemeColor
import com.cgens67.avidtune.ui.theme.ThemeSeedPalette
import com.cgens67.avidtune.ui.theme.ThemeSeedPaletteCodec
import com.cgens67.avidtune.ui.theme.extractThemeColor
import com.cgens67.avidtune.ui.utils.appBarScrollBehavior
import com.cgens67.avidtune.ui.utils.backToMain
import com.cgens67.avidtune.ui.utils.resetHeightOffset
import com.cgens67.avidtune.utils.SyncUtils
import com.cgens67.avidtune.utils.Updater
import com.cgens67.avidtune.utils.dataStore
import com.cgens67.avidtune.utils.get
import com.cgens67.avidtune.utils.rememberEnumPreference
import com.cgens67.avidtune.utils.rememberPreference
import com.cgens67.avidtune.utils.reportException
import com.cgens67.avidtune.viewmodels.NewReleaseViewModel
import com.cgens67.innertube.YouTube
import com.cgens67.innertube.models.SongItem
import com.cgens67.innertube.models.WatchEndpoint
import com.valentinilk.shimmer.LocalShimmerTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import timber.log.Timber
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder
import javax.inject.Inject

@Suppress("DEPRECATION", "ASSIGNED_BUT_NEVER_ACCESSED_VARIABLE")
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var database: MusicDatabase

    @Inject
    lateinit var downloadUtil: DownloadUtil

    @Inject
    lateinit var syncUtils: SyncUtils

    @Inject
    lateinit var audioExportManager: AudioExportManager

    private var playerConnection by mutableStateOf<PlayerConnection?>(null)
    private var isServiceBound = false
    private val serviceConnection =
        object : ServiceConnection {
            override fun onServiceConnected(
                name: ComponentName?,
                service: IBinder?,
            ) {
                if (service is MusicBinder) {
                    playerConnection?.dispose()
                    playerConnection =
                        PlayerConnection(this@MainActivity, service, database, lifecycleScope)
                }
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                playerConnection?.dispose()
                playerConnection = null
            }
        }

    private var latestVersionName by mutableStateOf(BuildConfig.VERSION_NAME)
    private var pendingTogetherLink by mutableStateOf<String?>(null)
    private var pendingUpdateFromNotification by mutableStateOf<com.cgens67.avidtune.utils.AvailableUpdate?>(null)

    override fun onStart() {
        super.onStart()
        val serviceIntent = Intent(this, MusicService::class.java)
        isServiceBound = try {
            bindService(
                serviceIntent,
                serviceConnection,
                Context.BIND_AUTO_CREATE
            )
        } catch (e: Exception) {
            reportException(e)
            false
        }
    }

    override fun onStop() {
        if (isServiceBound) {
            runCatching { unbindService(serviceConnection) }
            isServiceBound = false
        }
        super.onStop()
    }

    override fun onDestroy() {
        val shouldStopMusic = dataStore.get(StopMusicOnTaskClearKey, false) &&
            isFinishing &&
            (playerConnection?.isPlaying?.value == true || MusicService.instance?.player?.isPlaying == true)
        if (isServiceBound) {
            runCatching { unbindService(serviceConnection) }
            isServiceBound = false
        }
        playerConnection?.dispose()
        playerConnection = null
        if (shouldStopMusic) {
            runCatching { stopService(Intent(this, MusicService::class.java)) }
        }
        super.onDestroy()
    }

    override fun attachBaseContext(newBase: Context) {
        val localeContext = com.cgens67.avidtune.ui.component.LocaleManager.getInstance(newBase).applyLocaleToContext(newBase)
        
        var appTextSizeStr = com.cgens67.avidtune.constants.AppTextSize.SYSTEM.name
        try {
            val savedSize = kotlinx.coroutines.runBlocking {
                localeContext.dataStore.data.first()[com.cgens67.avidtune.constants.AppTextSizeKey]
            }
            if (savedSize != null) {
                appTextSizeStr = savedSize
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        
        val appTextSize = try { 
            com.cgens67.avidtune.constants.AppTextSize.valueOf(appTextSizeStr) 
        } catch(e: Exception) { 
            com.cgens67.avidtune.constants.AppTextSize.SYSTEM 
        }
        
        val config = android.content.res.Configuration(localeContext.resources.configuration)
        if (appTextSize != com.cgens67.avidtune.constants.AppTextSize.SYSTEM) {
            config.fontScale = when (appTextSize) {
                com.cgens67.avidtune.constants.AppTextSize.SMALL -> 0.85f
                com.cgens67.avidtune.constants.AppTextSize.MEDIUM -> 1.0f
                com.cgens67.avidtune.constants.AppTextSize.LARGE -> 1.15f
                com.cgens67.avidtune.constants.AppTextSize.EXTRA_LARGE -> 1.3f
                else -> config.fontScale
            }
        }
        
        super.attachBaseContext(localeContext.createConfigurationContext(config))
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    @SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
    @OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)
        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_LTR
        WindowCompat.setDecorFitsSystemWindows(window, false)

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

        intent?.let {
            handlevideoIdIntent(it)
            handleExportSheetIntent(it)
            handleUpdateNotificationIntent(it)
        }

        setContent {
            val enableUpdateBottomSheet by rememberPreference(
                com.cgens67.avidtune.constants.EnableUpdateBottomSheetKey,
                defaultValue = true,
            )
            val enableUpdateNotifications by rememberPreference(
                com.cgens67.avidtune.constants.EnableUpdateNotificationsKey,
                defaultValue = false,
            )
            val updateChannel by rememberEnumPreference(
                com.cgens67.avidtune.constants.UpdateChannelKey,
                defaultValue = com.cgens67.avidtune.constants.UpdateChannel.STABLE,
            )
            var startupUpdateToShow by remember { mutableStateOf<com.cgens67.avidtune.utils.AvailableUpdate?>(null) }
            var checkedStartupUpdate by rememberSaveable { mutableStateOf(false) }

            LaunchedEffect(enableUpdateNotifications) {
                com.cgens67.avidtune.utils.UpdateNotificationManager.syncBackgroundWorker(
                    this@MainActivity,
                    enableUpdateNotifications,
                )
            }

            LaunchedEffect(Unit) {
                if (System.currentTimeMillis() - Updater.lastCheckTime > 86400000L) {
                    Updater.getLatestVersionName().onSuccess {
                        latestVersionName = it
                    }
                }
            }

            LaunchedEffect(checkedStartupUpdate) {
                if (!checkedStartupUpdate) {
                    checkedStartupUpdate = true
                    val prefs = withContext(Dispatchers.IO) { this@MainActivity.dataStore.data.first() }
                    val storedChannel = com.cgens67.avidtune.utils.UpdateNotificationManager.parseChannel(
                        prefs[com.cgens67.avidtune.constants.UpdateChannelKey]
                    )
                    val found = withContext(Dispatchers.IO) {
                        com.cgens67.avidtune.utils.UpdateNotificationManager.checkForAvailableUpdate(
                            channel = storedChannel,
                            currentVersion = BuildConfig.VERSION_NAME,
                        )
                    }
                    if (found != null) {
                        if (!found.isBeta) {
                            latestVersionName = found.version
                        }
                        com.cgens67.avidtune.utils.UpdateNotificationManager.notifyIfNeeded(
                            this@MainActivity,
                            found,
                        )
                        val sheetEnabled = prefs[com.cgens67.avidtune.constants.EnableUpdateBottomSheetKey] ?: true
                        val dismissedVersion = prefs[com.cgens67.avidtune.constants.DismissedUpdateVersionKey].orEmpty()
                        if (sheetEnabled && found.version != dismissedVersion && pendingUpdateFromNotification == null) {
                            startupUpdateToShow = found
                        }
                    }
                }
            }

            var showFullscreenLyrics by remember { mutableStateOf(false) }
            var showFullscreenVideo by rememberSaveable { mutableStateOf(false) }
            var pendingOpenTogetherScreen by rememberSaveable { mutableStateOf(false) }

            val activePendingTogether = pendingTogetherLink
            val activePlayerConn = playerConnection
            LaunchedEffect(activePendingTogether, activePlayerConn) {
                if (!activePendingTogether.isNullOrBlank() && activePlayerConn != null) {
                    val decoded = com.cgens67.avidtune.together.TogetherLink.decode(activePendingTogether)
                    val currentState = activePlayerConn.service.togetherSessionState.value
                    val alreadyInSession = decoded != null && (
                        (currentState is com.cgens67.avidtune.together.TogetherSessionState.Hosting && currentState.sessionId == decoded.sessionId) ||
                            (currentState is com.cgens67.avidtune.together.TogetherSessionState.Joined && currentState.sessionId == decoded.sessionId)
                        )
                    pendingOpenTogetherScreen = true
                    if (!alreadyInSession) {
                        val prefs = withContext(Dispatchers.IO) { this@MainActivity.dataStore.data.first() }
                        val displayName = prefs[com.cgens67.avidtune.together.TogetherDisplayNameKey]
                            ?.takeIf { it.isNotBlank() }
                            ?: Build.MODEL
                        val relayUrl = prefs[com.cgens67.avidtune.together.TogetherRelayServerKey]
                            ?.takeIf { it.isNotBlank() }
                            ?: com.cgens67.avidtune.together.DEFAULT_RELAY_SERVER
                        val avatar = withContext(Dispatchers.IO) {
                            com.cgens67.avidtune.ui.component.AvatarUtils.getAvatarSource(
                                AvatarPreferenceManager(this@MainActivity).getAvatarSelection.first()
                            )
                        }
                        val joinTarget = com.cgens67.avidtune.together.TogetherLink.extractPinFromInput(activePendingTogether)
                            ?: activePendingTogether
                        activePlayerConn.service.togetherManager.joinTogether(
                            inputLink = joinTarget,
                            displayName = displayName,
                            avatar = avatar,
                            relayServerUrl = relayUrl
                        )
                    }
                    pendingTogetherLink = null
                }
            }

            val enableDynamicTheme by rememberPreference(DynamicThemeKey, defaultValue = true)
            val (customThemeColor) = rememberPreference(CustomThemeColorKey, defaultValue = ThemePalettes.Default.id)
            val darkTheme by rememberEnumPreference(DarkModeKey, defaultValue = DarkMode.AUTO)

            val pureBlack by rememberPreference(PureBlackKey, defaultValue = false)
            val isSystemInDarkTheme = isSystemInDarkTheme()
            val useDarkTheme =
                remember(darkTheme, isSystemInDarkTheme) {
                    if (darkTheme == DarkMode.AUTO) isSystemInDarkTheme else darkTheme == DarkMode.ON
                }
            LaunchedEffect(useDarkTheme) {
                setSystemBarAppearance(useDarkTheme)
            }

            var themeColor by rememberSaveable(stateSaver = ColorSaver) { mutableStateOf(DefaultThemeColor) }
            var seedPalette by remember { mutableStateOf<ThemeSeedPalette?>(null) }
            
            val useSystemFont by rememberPreference(UseSystemFontKey, defaultValue = false)
            val appFontStr by rememberPreference(AppFontKey, defaultValue = "")
            
            val appFont = remember(useSystemFont, appFontStr) {
                AppFont.fromPreference(appFontStr, useSystemFont)
            }

            LaunchedEffect(playerConnection, enableDynamicTheme, useDarkTheme, customThemeColor) {
                val connection = playerConnection
                if (!enableDynamicTheme) {
                    val decodedPalette = ThemeSeedPaletteCodec.decodeFromPreference(customThemeColor)
                    if (decodedPalette != null) {
                        seedPalette = decodedPalette
                        themeColor = decodedPalette.primary
                    } else {
                        val palette = ThemePalettes.findById(customThemeColor, useDarkTheme)
                            ?: ThemePalettes.findByPrimaryColor(customThemeColor, useDarkTheme)
                            ?: ThemePalettes.Default
                        seedPalette = ThemeSeedPalette(palette.primary, palette.secondary, palette.tertiary, palette.neutral)
                        themeColor = palette.primary
                    }
                    return@LaunchedEffect
                }
                
                seedPalette = null
                
                if (connection == null) {
                    themeColor = DefaultThemeColor
                    return@LaunchedEffect
                }
                
                connection.service.currentMediaMetadata.collectLatest { song ->
                    themeColor =
                        if (song != null) {
                            withContext(Dispatchers.IO) {
                                val result =
                                    imageLoader.execute(
                                        ImageRequest
                                            .Builder(this@MainActivity)
                                            .data(song.thumbnailUrl)
                                            .allowHardware(false)
                                            .build(),
                                    )
                                (result.drawable as? BitmapDrawable)?.bitmap?.extractThemeColor()
                                    ?: DefaultThemeColor
                            }
                        } else {
                            DefaultThemeColor
                        }
                }
            }

            AvidTuneTheme(
                darkTheme = useDarkTheme,
                pureBlack = pureBlack,
                themeColor = themeColor,
                seedPalette = seedPalette,
                appFont = appFont,
            ) {
                var pendingCrashReport by rememberSaveable {
                    mutableStateOf<com.cgens67.avidtune.utils.CrashReport?>(null)
                }

                LaunchedEffect(Unit) {
                    if (pendingCrashReport == null) {
                        val report = withContext(Dispatchers.IO) {
                            com.cgens67.avidtune.utils.CrashHandler.consumePendingCrash(this@MainActivity)
                        }
                        if (report != null) {
                            pendingCrashReport = report
                            com.cgens67.avidtune.utils.LogManager.logCrash(
                                timestamp = report.timestamp,
                                tag = "CrashHandler",
                                message = "${report.exceptionName}: ${report.message}",
                                stackTrace = report.stackTrace,
                            )
                        }
                    }
                }

                pendingCrashReport?.let { report ->
                    com.cgens67.avidtune.ui.component.CrashLogDialog(
                        report = report,
                        onDismiss = { pendingCrashReport = null },
                    )
                }

                var showUpdateChangelog by rememberSaveable { mutableStateOf(false) }

                LaunchedEffect(Unit) {
                    val prefs = dataStore.data.first()
                    val lastSeen = prefs[LastSeenVersionCodeKey] ?: 0
                    if (lastSeen < BuildConfig.VERSION_CODE) {
                        showUpdateChangelog = true
                        dataStore.edit { it[LastSeenVersionCodeKey] = BuildConfig.VERSION_CODE }
                    }
                }

                if (showUpdateChangelog) {
                    Dialog(
                        onDismissRequest = { showUpdateChangelog = false },
                        properties = DialogProperties(usePlatformDefaultWidth = false)
                    ) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth(0.9f)
                                .fillMaxHeight(0.85f),
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Text(
                                    text = stringResource(R.string.release_notes) + " v${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(24.dp)
                                )
                                androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    CompositionLocalProvider(
                                        LocalPlayerAwareWindowInsets provides WindowInsets(0, 0, 0, 0)
                                    ) {
                                        com.cgens67.avidtune.ui.screens.settings.ReleasesContent(
                                            versionTag = BuildConfig.VERSION_NAME,
                                            refreshTrigger = 0,
                                            isBetaTab = BuildConfig.VERSION_NAME.contains("-")
                                        )
                                    }
                                }
                                androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    androidx.compose.material3.Button(
                                        onClick = { showUpdateChangelog = false },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(stringResource(android.R.string.ok))
                                    }
                                }
                            }
                        }
                    }
                }

                BoxWithConstraints(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.surface),
                ) {
                    val focusManager = LocalFocusManager.current
                    val currentDensity = LocalDensity.current
                    val (hideSystemBars) = rememberPreference(HideSystemBarsKey, defaultValue = false)
                    val windowsInsets = if (hideSystemBars) {
                        WindowInsets.displayCutout.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                    } else {
                        WindowInsets.systemBars
                    }
                    val bottomInset = with(currentDensity) { windowsInsets.getBottom(currentDensity).toDp() }
                    val bottomInsetDp = windowsInsets.asPaddingValues().calculateBottomPadding()

                    val navController = rememberNavController()
                    val navBackStackEntry by navController.currentBackStackEntryAsState()
                    val (previousTab) = rememberSaveable { mutableStateOf("home") }

                    val navigationItems = remember { Screens.MainScreens }
                    val (slimNav) = rememberPreference(SlimNavBarKey, defaultValue = false)
                    val defaultOpenTab =
                        remember {
                            dataStore[DefaultOpenTabKey].toEnum(defaultValue = NavigationTab.HOME)
                        }
                    val tabOpenedFromShortcut =
                        remember {
                            when (intent?.action) {
                                ACTION_LIBRARY -> NavigationTab.LIBRARY
                                ACTION_EXPLORE -> NavigationTab.EXPLORE
                                else -> null
                            }
                        }

                    val topLevelScreens =
                        listOf(
                            Screens.Home.route,
                            Screens.Explore.route,
                            Screens.Library.route,
                            "settings",
                        )

                    val (query, onQueryChange) =
                        rememberSaveable(stateSaver = TextFieldValue.Saver) {
                            mutableStateOf(TextFieldValue())
                        }

                    var active by rememberSaveable {
                        mutableStateOf(false)
                    }

                    val onActiveChange: (Boolean) -> Unit = { newActive ->
                        active = newActive
                        if (!newActive) {
                            focusManager.clearFocus()
                            if (navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route }) {
                                onQueryChange(TextFieldValue())
                            }
                        }
                    }

                    var searchSource by rememberEnumPreference(SearchSourceKey, SearchSource.ONLINE)

                    val searchBarFocusRequester = remember { FocusRequester() }

                    val onSearch: (String) -> Unit = {
                        if (it.isNotEmpty()) {
                            onActiveChange(false)
                            navController.navigate("search/${URLEncoder.encode(it, "UTF-8")}")
                            if (dataStore[PauseSearchHistoryKey] != true) {
                                database.query {
                                    insert(SearchHistory(query = it))
                                }
                            }
                        }
                    }

                    var openSearchImmediately: Boolean by remember {
                        mutableStateOf(intent?.action == ACTION_SEARCH)
                    }

                    val shouldShowSearchBar =
                        remember(active, navBackStackEntry) {
                            active ||
                                    navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route } ||
                                    navBackStackEntry?.destination?.route?.startsWith("search/") == true
                        }

                    LaunchedEffect(pendingOpenTogetherScreen, navController) {
                        if (pendingOpenTogetherScreen) {
                            pendingOpenTogetherScreen = false
                            navController.navigate("music_together") { launchSingleTop = true }
                        }
                    }

                    val shouldShowNavigationBar =
                        remember(navBackStackEntry, active) {
                            val route = navBackStackEntry?.destination?.route
                            (route == null ||
                                    navigationItems.fastAny { it.route == route } &&
                                    !active) && route != "music_together" && route != "setup_wizard"
                        }

                    val navigationBarHeight by animateDpAsState(
                        targetValue = if (shouldShowNavigationBar) NavigationBarHeight else 0.dp,
                        animationSpec = NavigationBarAnimationSpec,
                        label = "",
                    )

                    val playerBottomSheetState =
                        rememberBottomSheetState(
                            dismissedBound = 0.dp,
                            collapsedBound = bottomInset + (if (shouldShowNavigationBar) NavigationBarHeight else 0.dp) + MiniPlayerHeight,
                            expandedBound = maxHeight,
                        )

                    val targetBottomPadding = bottomInset +
                        (if (shouldShowNavigationBar) NavigationBarHeight else 0.dp) +
                        (if (!playerBottomSheetState.isDismissed) MiniPlayerHeight else 0.dp)

                    val animatedBottomPadding by animateDpAsState(
                        targetValue = targetBottomPadding,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "animatedBottomPadding"
                    )

                    val playerAwareWindowInsets =
                        remember(
                            animatedBottomPadding,
                            windowsInsets,
                        ) {
                            windowsInsets
                                .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
                                .add(WindowInsets(top = AppBarHeight, bottom = animatedBottomPadding))
                        }

                    appBarScrollBehavior(
                        canScroll = {
                            navBackStackEntry?.destination?.route?.startsWith("search/") == false &&
                                    (playerBottomSheetState.isCollapsed || playerBottomSheetState.isDismissed)
                        }
                    )

                    val searchBarScrollBehavior =
                        appBarScrollBehavior(
                            canScroll = {
                                navBackStackEntry?.destination?.route?.startsWith("search/") == false &&
                                        (playerBottomSheetState.isCollapsed || playerBottomSheetState.isDismissed)
                            },
                        )
                    val topAppBarScrollBehavior =
                        appBarScrollBehavior(
                            canScroll = {
                                navBackStackEntry?.destination?.route?.startsWith("search/") == false &&
                                        (playerBottomSheetState.isCollapsed || playerBottomSheetState.isDismissed)
                            },
                        )

                    LaunchedEffect(navBackStackEntry) {
                        if (navBackStackEntry?.destination?.route?.startsWith("search/") == true) {
                            val searchQuery =
                                withContext(Dispatchers.IO) {
                                    if (navBackStackEntry
                                            ?.arguments
                                            ?.getString(
                                                "query",
                                            )!!
                                            .contains(
                                                "%",
                                            )
                                    ) {
                                        navBackStackEntry?.arguments?.getString(
                                            "query",
                                        )!!
                                    } else {
                                        URLDecoder.decode(
                                            navBackStackEntry?.arguments?.getString("query")!!,
                                            "UTF-8"
                                        )
                                    }
                                }
                            onQueryChange(
                                TextFieldValue(
                                    searchQuery,
                                    TextRange(searchQuery.length)
                                )
                            )
                        } else if (navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route }) {
                            onQueryChange(TextFieldValue())
                        }
                        searchBarScrollBehavior.state.resetHeightOffset()
                        topAppBarScrollBehavior.state.resetHeightOffset()

                        if (navBackStackEntry?.destination?.route == "sync_lyrics") {
                            showFullscreenLyrics = false
                            if (playerBottomSheetState.isExpanded) {
                                playerBottomSheetState.collapseSoft()
                            }
                        }
                    }

                    LaunchedEffect(active) {
                        if (active) {
                            searchBarScrollBehavior.state.resetHeightOffset()
                            topAppBarScrollBehavior.state.resetHeightOffset()
                            searchBarFocusRequester.requestFocus()
                        }
                    }

                    val currentMediaMetadataForSheet by remember(playerConnection) {
                        playerConnection?.mediaMetadata ?: kotlinx.coroutines.flow.MutableStateFlow(null)
                    }.collectAsState()

                    LaunchedEffect(playerConnection, playerBottomSheetState, currentMediaMetadataForSheet?.id) {
                        val player = playerConnection?.player ?: return@LaunchedEffect
                        if (player.currentMediaItem == null) {
                            if (!playerBottomSheetState.isDismissed) {
                                playerBottomSheetState.dismiss()
                            }
                        } else if (
                            playerBottomSheetState.isDismissed ||
                            playerBottomSheetState.targetAnchor == com.cgens67.avidtune.ui.component.DISMISSED_ANCHOR
                        ) {
                            playerBottomSheetState.collapseSoft()
                        }
                    }

                    DisposableEffect(playerConnection, playerBottomSheetState) {
                        val player =
                            playerConnection?.player ?: return@DisposableEffect onDispose { }
                        val listener =
                            object : Player.Listener {
                                override fun onMediaItemTransition(
                                    mediaItem: MediaItem?,
                                    reason: Int,
                                ) {
                                    if (mediaItem != null &&
                                        (playerBottomSheetState.isDismissed ||
                                            playerBottomSheetState.targetAnchor == com.cgens67.avidtune.ui.component.DISMISSED_ANCHOR)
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

                    LaunchedEffect(navBackStackEntry, active) {
                        val route = navBackStackEntry?.destination?.route
                        shouldShowTopBar =
                            !active && route in topLevelScreens && route != "settings" && route != "music_together" && route != "setup_wizard"
                    }

                    val coroutineScope = rememberCoroutineScope()
                    var sharedSong: SongItem? by remember {
                        mutableStateOf(null)
                    }

                    DisposableEffect(Unit) {
                        val listener =
                            Consumer<Intent> { intent ->
                                val uri = intent.data ?: intent.extras?.getString(Intent.EXTRA_TEXT)
                                    ?.toUri() ?: return@Consumer
                                if (isTogetherUri(uri)) {
                                    pendingTogetherLink = uri.toString()
                                    return@Consumer
                                }
                                when (val path = uri.pathSegments.firstOrNull()) {
                                    "playlist" ->
                                        uri.getQueryParameter("list")?.let { playlistId ->
                                            if (playlistId.startsWith("OLAK5uy_")) {
                                                coroutineScope.launch {
                                                    YouTube
                                                        .albumSongs(playlistId)
                                                        .onSuccess { songs ->
                                                            songs.firstOrNull()?.album?.id?.let { browseId ->
                                                                navController.navigate("album/$browseId")
                                                            }
                                                        }.onFailure {
                                                            reportException(it)
                                                        }
                                                }
                                            } else {
                                                navController.navigate("online_playlist/$playlistId")
                                            }
                                        }

                                    "browse" ->
                                        uri.lastPathSegment?.let { browseId ->
                                            navController.navigate("album/$browseId")
                                        }

                                    "channel", "c" ->
                                        uri.lastPathSegment?.let { artistId ->
                                            navController.navigate("artist/$artistId")
                                        }

                                    else -> {
                                        val parsed = parseSongAndTimestamp(uri)
                                        if (parsed != null) {
                                            val (videoId, timestampMs) = parsed
                                            coroutineScope.launch {
                                                runCatching {
                                                    withContext(Dispatchers.IO) {
                                                        resolveDeepLinkQueue(videoId, timestampMs)
                                                    }
                                                }.onSuccess { queue ->
                                                    playerConnection?.playQueue(queue)
                                                }.onFailure {
                                                    reportException(it)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                        addOnNewIntentListener(listener)
                        onDispose { removeOnNewIntentListener(listener) }
                    }

                    val currentTitle = remember(navBackStackEntry) {
                        when (navBackStackEntry?.destination?.route) {
                            Screens.Home.route -> R.string.home
                            Screens.Explore.route -> R.string.explore
                            Screens.Library.route -> R.string.filter_library
                            else -> null
                        }
                    }
                    val baseBg = if (pureBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainer

                    val configuration = LocalConfiguration.current
                    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
                    val shouldShowBottomNav = !isLandscape
                    val disableLiquidGlass by rememberPreference(DisableLiquidGlassKey, defaultValue = false)
                    val surfaceColorForBackdrop = MaterialTheme.colorScheme.surface
                    val rawBackdropState = rememberLayerBackdrop {
                        drawRect(surfaceColorForBackdrop)
                        drawContent()
                    }
                    val backdropState = if (!disableLiquidGlass && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        rawBackdropState
                    } else {
                        null
                    }
                    val showLandscapeNavRail by remember(isLandscape, shouldShowNavigationBar, showFullscreenLyrics) {
                        derivedStateOf {
                            isLandscape && shouldShowNavigationBar &&
                                !playerBottomSheetState.isExpandedOrExpanding &&
                                !playerBottomSheetState.isExpanded &&
                                (playerBottomSheetState.progress.takeIf { !it.isNaN() } ?: 0f) <= 0.5f &&
                                !showFullscreenLyrics
                        }
                    }

                    CompositionLocalProvider(
                        LocalDatabase provides database,
                        LocalContentColor provides contentColorFor(MaterialTheme.colorScheme.surface),
                        LocalPlayerConnection provides playerConnection,
                        LocalHideSystemBars provides hideSystemBars,
                        LocalPlayerAwareWindowInsets provides playerAwareWindowInsets,
                        LocalDownloadUtil provides downloadUtil,
                        LocalShimmerTheme provides ShimmerTheme,
                        LocalSyncUtils provides syncUtils,
                        LocalFloatingToolbarBackdrop provides backdropState,
                        LocalAudioExportManager provides audioExportManager,
                        com.cgens67.avidtune.ui.player.LocalIsFullscreenVideoActive provides showFullscreenVideo,
                    ) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            AnimatedVisibility(
                                visible = showLandscapeNavRail,
                                enter = expandHorizontally() + slideInHorizontally { -it } + fadeIn(),
                                exit = shrinkHorizontally() + slideOutHorizontally { -it } + fadeOut()
                            ) {
                                NavigationRail(
                                    modifier = Modifier.zIndex(1f).windowInsetsPadding(windowsInsets.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical)),
                                    containerColor = MaterialTheme.colorScheme.surface,
                                ) {
                                    Spacer(modifier = Modifier.height(32.dp))
                                    navigationItems.forEach { screen ->
                                        val selected = navBackStackEntry?.destination?.hierarchy?.any { it.route == screen.route } == true
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = {
                                                if (!selected) {
                                                    navigateToScreen(navController, screen)
                                                } else {
                                                    navController.currentBackStackEntry?.savedStateHandle?.set("scrollToTop", true)
                                                    coroutineScope.launch {
                                                        try {
                                                            searchBarScrollBehavior.state.resetHeightOffset()
                                                        } catch (e: Exception) {
                                                            Log.e("ScrollBehavior", "Error resetting scroll", e)
                                                        }
                                                    }
                                                }
                                            },
                                            icon = {
                                                Icon(
                                                    painter = painterResource(if (selected) screen.iconIdActive else screen.iconIdInactive),
                                                    contentDescription = stringResource(screen.titleId)
                                                )
                                            },
                                            label = {
                                                Text(stringResource(screen.titleId))
                                            },
                                            colors = NavigationRailItemDefaults.colors(
                                                selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                                indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                    }
                                }
                            }

                            Box(modifier = Modifier.weight(1f)) {
                                Scaffold(
                                    contentWindowInsets = windowsInsets,
                                    topBar = {
                                        val playerBackground by rememberEnumPreference(
                                            key = PlayerBackgroundStyleKey,
                                            defaultValue = PlayerBackgroundStyle.DEFAULT
                                        )

                                        if (shouldShowTopBar) {
                                            val surfaceColor = if (pureBlack) Color.Black else MaterialTheme.colorScheme.surface
                                            val appBarHeightPx = with(LocalDensity.current) { AppBarHeight.toPx() }
                                            var headerHeightPx by remember { mutableIntStateOf(0) }
                                            LaunchedEffect(searchBarScrollBehavior, headerHeightPx) {
                                                if (headerHeightPx > 0) {
                                                    val limit = -headerHeightPx.toFloat()
                                                    val state = searchBarScrollBehavior.state
                                                    if (state.heightOffsetLimit != limit) {
                                                        state.heightOffsetLimit = limit
                                                        state.heightOffset = state.heightOffset.coerceIn(limit, 0f)
                                                    }
                                                }
                                            }

                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .onSizeChanged { size ->
                                                        if (size.height > 0) headerHeightPx = size.height
                                                    }
                                                    .offset {
                                                        IntOffset(
                                                            x = 0,
                                                            y = searchBarScrollBehavior.state.heightOffset.roundToInt()
                                                        )
                                                    }
                                            ) {
                                                // Gradient fallback only when liquid glass backdrop is disabled/unavailable
                                                if (backdropState == null) {
                                                    val topBarHeight = AppBarHeight +
                                                        with(LocalDensity.current) {
                                                            windowsInsets.getTop(LocalDensity.current).toDp()
                                                        }
                                                    Box(
                                                        modifier = Modifier
                                                            .offset {
                                                                val raw = searchBarScrollBehavior.state.heightOffset
                                                                val clamped = raw.coerceAtLeast(-appBarHeightPx)
                                                                IntOffset(x = 0, y = (clamped - raw).roundToInt())
                                                            }
                                                            .fillMaxWidth()
                                                            .height(topBarHeight)
                                                            .background(
                                                                Brush.verticalGradient(
                                                                    colors = listOf(
                                                                        surfaceColor.copy(alpha = 0.92f),
                                                                        surfaceColor.copy(alpha = 0.78f),
                                                                        surfaceColor.copy(alpha = 0.50f),
                                                                        Color.Transparent
                                                                    )
                                                                )
                                                            )
                                                    )
                                                }

                                                val safeSelectedValue = when {
                                                    playerBackground == PlayerBackgroundStyle.BLUR &&
                                                        Build.VERSION.SDK_INT < Build.VERSION_CODES.S -> {
                                                        PlayerBackgroundStyle.DEFAULT
                                                    }
                                                    else -> playerBackground
                                                }

                                                if (safeSelectedValue == PlayerBackgroundStyle.BLUR) {
                                                    val playerConnection = LocalPlayerConnection.current

                                                    playerConnection?.let { connection ->
                                                        val mediaMetadata by connection.mediaMetadata.collectAsState()

                                                        mediaMetadata?.thumbnailUrl?.let { imageUrl ->
                                                            AsyncImage(
                                                                model = ImageRequest.Builder(LocalContext.current)
                                                                    .data(imageUrl)
                                                                    .size(96, 96)
                                                                    .allowHardware(true)
                                                                    .build(),
                                                                contentDescription = null,
                                                                contentScale = ContentScale.FillBounds,
                                                                modifier = Modifier
                                                                    .matchParentSize()
                                                                    .blur(35.dp)
                                                                    .alpha(0.6f)
                                                                    .graphicsLayer {
                                                                        compositingStrategy = CompositingStrategy.Offscreen
                                                                    }
                                                                    .drawWithContent {
                                                                        drawContent()
                                                                        drawRect(
                                                                            brush = Brush.verticalGradient(
                                                                                colors = listOf(
                                                                                    Color.Black.copy(alpha = 0.5f),
                                                                                    Color.Transparent
                                                                                ),
                                                                                startY = 0f,
                                                                                endY = size.height * 0.6f
                                                                            ),
                                                                            blendMode = BlendMode.DstIn
                                                                        )
                                                                    },
                                                                onError = { error ->
                                                                    Log.w(
                                                                        "PlayerBackground",
                                                                        "Error loading background image: ${error.result.throwable.message}"
                                                                    )
                                                                }
                                                            )
                                                        }
                                                    }
                                                }

                                                TopAppBar(
                                                    windowInsets = windowsInsets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                                                    title = {
                                                        TopAppBarBrand()
                                                    },
                                                    actions = {
                                                        val context = LocalContext.current
                                                        val newReleaseViewModel: NewReleaseViewModel = hiltViewModel()
                                                        val hasNewReleases by newReleaseViewModel.hasNewReleases.collectAsState()
                                                        val hasUpdateAvailable = remember(latestVersionName) {
                                                            isNewerVersion(latestVersionName, BuildConfig.VERSION_NAME)
                                                        }
                                                        val avatarManager = remember { AvatarPreferenceManager(context) }
                                                        val currentSelection by avatarManager.getAvatarSelection.collectAsState(initial = AvatarSelection.Default)
                                                        var overflowMenuExpanded by rememberSaveable { mutableStateOf(false) }

                                                        Row(
                                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            TranslucentTopAppBarIconButton(
                                                                onClick = { onActiveChange(true) }
                                                            ) {
                                                                Icon(
                                                                    painter = painterResource(R.drawable.search),
                                                                    contentDescription = stringResource(R.string.search)
                                                                )
                                                            }

                                                            Box {
                                                                TranslucentTopAppBarIconButton(
                                                                    onClick = { overflowMenuExpanded = !overflowMenuExpanded }
                                                                ) {
                                                                    BadgedBox(
                                                                        badge = {
                                                                            if (hasNewReleases || hasUpdateAvailable) {
                                                                                Badge()
                                                                            }
                                                                        }
                                                                    ) {
                                                                        Icon(
                                                                            painter = painterResource(R.drawable.more_horiz),
                                                                            contentDescription = stringResource(R.string.more_options)
                                                                        )
                                                                    }
                                                                }

                                                                DropdownMenu(
                                                                    expanded = overflowMenuExpanded,
                                                                    onDismissRequest = { overflowMenuExpanded = false },
                                                                    shape = RoundedCornerShape(20.dp),
                                                                    containerColor = if (pureBlack) {
                                                                        MaterialTheme.colorScheme.surfaceContainerLow
                                                                    } else {
                                                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                                                    }
                                                                ) {
                                                                    val itemShape = RoundedCornerShape(14.dp)
                                                                    Row(
                                                                        modifier = Modifier
                                                                            .fillMaxWidth()
                                                                            .widthIn(min = 188.dp)
                                                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                                                            .graphicsLayer {
                                                                                shape = itemShape
                                                                                clip = true
                                                                                compositingStrategy = CompositingStrategy.Offscreen
                                                                            }
                                                                            .clip(itemShape)
                                                                            .clickable {
                                                                                overflowMenuExpanded = false
                                                                                try {
                                                                                    navController.navigate("settings")
                                                                                } catch (e: Exception) {
                                                                                    e.printStackTrace()
                                                                                    Toast.makeText(
                                                                                        context,
                                                                                        R.string.navigation_error,
                                                                                        Toast.LENGTH_SHORT
                                                                                    ).show()
                                                                                }
                                                                            }
                                                                            .heightIn(min = 48.dp)
                                                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                                                        verticalAlignment = Alignment.CenterVertically,
                                                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                                    ) {
                                                                        when (val sel = currentSelection) {
                                                                            is AvatarSelection.Custom -> {
                                                                                AsyncImage(
                                                                                    model = ImageRequest.Builder(context)
                                                                                        .data(sel.uri.toUri())
                                                                                        .crossfade(true)
                                                                                        .error(R.drawable.person)
                                                                                        .placeholder(R.drawable.person)
                                                                                        .build(),
                                                                                    contentDescription = null,
                                                                                    contentScale = ContentScale.Crop,
                                                                                    modifier = Modifier
                                                                                        .size(24.dp)
                                                                                        .clip(CircleShape)
                                                                                )
                                                                            }
                                                                            is AvatarSelection.DiceBear -> {
                                                                                AsyncImage(
                                                                                    model = ImageRequest.Builder(context)
                                                                                        .data(sel.url)
                                                                                        .crossfade(true)
                                                                                        .error(R.drawable.person)
                                                                                        .placeholder(R.drawable.person)
                                                                                        .build(),
                                                                                    contentDescription = null,
                                                                                    contentScale = ContentScale.Crop,
                                                                                    modifier = Modifier
                                                                                        .size(24.dp)
                                                                                        .clip(CircleShape)
                                                                                )
                                                                            }
                                                                            else -> {
                                                                                Icon(
                                                                                    painter = painterResource(R.drawable.person),
                                                                                    contentDescription = null,
                                                                                    modifier = Modifier.size(24.dp)
                                                                                )
                                                                            }
                                                                        }
                                                                        Text(
                                                                            text = stringResource(R.string.settings),
                                                                            style = MaterialTheme.typography.labelLarge,
                                                                            color = MaterialTheme.colorScheme.onSurface,
                                                                            modifier = Modifier.weight(1f)
                                                                        )
                                                                        if (hasUpdateAvailable) {
                                                                            Icon(
                                                                                painter = painterResource(R.drawable.update),
                                                                                contentDescription = stringResource(R.string.update_available),
                                                                                tint = MaterialTheme.colorScheme.primary,
                                                                                modifier = Modifier.size(18.dp)
                                                                            )
                                                                        }
                                                                    }

                                                                    HorizontalDivider(
                                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                                                    )

                                                                    Row(
                                                                        modifier = Modifier
                                                                            .fillMaxWidth()
                                                                            .widthIn(min = 188.dp)
                                                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                                                            .graphicsLayer {
                                                                                shape = itemShape
                                                                                clip = true
                                                                                compositingStrategy = CompositingStrategy.Offscreen
                                                                            }
                                                                            .clip(itemShape)
                                                                            .clickable {
                                                                                overflowMenuExpanded = false
                                                                                try {
                                                                                    newReleaseViewModel.markNewReleasesAsSeen()
                                                                                    navController.navigate("new_release")
                                                                                } catch (e: Exception) {
                                                                                    e.printStackTrace()
                                                                                    Toast.makeText(
                                                                                        context,
                                                                                        R.string.navigation_error,
                                                                                        Toast.LENGTH_SHORT
                                                                                    ).show()
                                                                                }
                                                                            }
                                                                            .heightIn(min = 48.dp)
                                                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                                                        verticalAlignment = Alignment.CenterVertically,
                                                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                                    ) {
                                                                        Icon(
                                                                            painter = painterResource(R.drawable.notification_on),
                                                                            contentDescription = null,
                                                                            modifier = Modifier.size(22.dp)
                                                                        )
                                                                        Text(
                                                                            text = stringResource(R.string.new_release_albums),
                                                                            style = MaterialTheme.typography.labelLarge,
                                                                            color = MaterialTheme.colorScheme.onSurface,
                                                                            modifier = Modifier.weight(1f)
                                                                        )
                                                                        if (hasNewReleases) {
                                                                            Badge()
                                                                        }
                                                                    }

                                                                    Row(
                                                                        modifier = Modifier
                                                                            .fillMaxWidth()
                                                                            .widthIn(min = 188.dp)
                                                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                                                            .graphicsLayer {
                                                                                shape = itemShape
                                                                                clip = true
                                                                                compositingStrategy = CompositingStrategy.Offscreen
                                                                            }
                                                                            .clip(itemShape)
                                                                            .clickable {
                                                                                overflowMenuExpanded = false
                                                                                navController.navigate("music_together") { launchSingleTop = true }
                                                                            }
                                                                            .heightIn(min = 48.dp)
                                                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                                                        verticalAlignment = Alignment.CenterVertically,
                                                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                                    ) {
                                                                        Icon(
                                                                            painter = painterResource(R.drawable.group),
                                                                            contentDescription = null,
                                                                            modifier = Modifier.size(22.dp)
                                                                        )
                                                                        Text(
                                                                            text = stringResource(R.string.music_together),
                                                                            style = MaterialTheme.typography.labelLarge,
                                                                            color = MaterialTheme.colorScheme.onSurface,
                                                                            modifier = Modifier.weight(1f)
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    },
                                                    scrollBehavior = null,
                                                    colors = TopAppBarDefaults.topAppBarColors(
                                                        containerColor = Color.Transparent,
                                                        scrolledContainerColor = Color.Transparent,
                                                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                                                        actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        navigationIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                )
                                            }
                                        }

                                        val isSearchRoute =
                                            navBackStackEntry?.destination?.route?.startsWith("search/") == true

                                        androidx.compose.animation.AnimatedVisibility(
                                            visible = active || isSearchRoute,
                                            enter = fadeIn(animationSpec = tween(220)) +
                                                    expandVertically(
                                                        animationSpec = spring(
                                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                                            stiffness = Spring.StiffnessMediumLow
                                                        ),
                                                        expandFrom = Alignment.Top
                                                    ) +
                                                    scaleIn(
                                                        initialScale = 0.96f,
                                                        transformOrigin = TransformOrigin(0.5f, 0f),
                                                        animationSpec = spring(
                                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                                            stiffness = Spring.StiffnessMediumLow
                                                        )
                                                    ),
                                            exit = fadeOut(animationSpec = tween(180)) +
                                                   shrinkVertically(
                                                       animationSpec = tween(180),
                                                       shrinkTowards = Alignment.Top
                                                   ) +
                                                   scaleOut(
                                                       targetScale = 0.96f,
                                                       transformOrigin = TransformOrigin(0.5f, 0f),
                                                       animationSpec = tween(180)
                                                   ),
                                            modifier = Modifier
                                                .align(Alignment.TopCenter)
                                                .fillMaxWidth()
                                        ) {
                                            TopSearch(
                                                query = query,
                                                onQueryChange = onQueryChange,
                                                onSearch = onSearch,
                                                active = active,
                                                onActiveChange = onActiveChange,
                                                windowInsets = windowsInsets.union(WindowInsets.ime),
                                                placeholder = {
                                                    Text(
                                                        text = stringResource(
                                                            when (searchSource) {
                                                                SearchSource.LOCAL -> R.string.search_library
                                                                SearchSource.ONLINE -> R.string.search_yt_music
                                                            }
                                                        ),
                                                    )
                                                },
                                                leadingIcon = {
                                                    IconButton(
                                                        onClick = {
                                                            when {
                                                                active -> onActiveChange(false)
                                                                !navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route } -> {
                                                                    navController.navigateUp()
                                                                }

                                                                else -> onActiveChange(true)
                                                            }
                                                        },
                                                        onLongClick = {
                                                            when {
                                                                active -> {}
                                                                !navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route } -> {
                                                                    navController.backToMain()
                                                                }
                                                                else -> {}
                                                            }
                                                        },
                                                    ) {
                                                        Icon(
                                                            painterResource(
                                                                if (active ||
                                                                    !navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route }
                                                                ) {
                                                                    R.drawable.arrow_back
                                                                } else {
                                                                    R.drawable.search
                                                                },
                                                            ),
                                                            contentDescription = null,
                                                        )
                                                    }
                                                },
                                                trailingIcon = {
                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        if (active) {
                                                            if (query.text.isNotEmpty()) {
                                                                IconButton(
                                                                    onClick = {
                                                                        onQueryChange(TextFieldValue(""))
                                                                    },
                                                                    onLongClick = {}
                                                                ) {
                                                                    Icon(
                                                                        painter = painterResource(R.drawable.close),
                                                                        contentDescription = null,
                                                                    )
                                                                }
                                                            }
                                                            IconButton(
                                                                onClick = {
                                                                    searchSource =
                                                                        if (searchSource == SearchSource.ONLINE) {
                                                                            SearchSource.LOCAL
                                                                        } else {
                                                                            SearchSource.ONLINE
                                                                        }
                                                                },
                                                                onLongClick = {}
                                                            ) {
                                                                Icon(
                                                                    painter = painterResource(
                                                                        when (searchSource) {
                                                                            SearchSource.LOCAL -> R.drawable.library_music
                                                                            SearchSource.ONLINE -> R.drawable.language
                                                                        }
                                                                    ),
                                                                    contentDescription = stringResource(
                                                                        when (searchSource) {
                                                                            SearchSource.LOCAL -> R.string.search_online
                                                                            SearchSource.ONLINE -> R.string.search_library
                                                                        }
                                                                    ),
                                                                )
                                                            }
                                                        }
                                                    }
                                                },
                                                modifier = Modifier
                                                    .focusRequester(searchBarFocusRequester)
                                                    .fillMaxWidth(),
                                                focusRequester = searchBarFocusRequester
                                            ) {
                                                Crossfade(
                                                    targetState = searchSource,
                                                    label = "search_content_transition",
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .padding(
                                                            bottom = if (!playerBottomSheetState.isDismissed) {
                                                                MiniPlayerHeight
                                                            } else {
                                                                0.dp
                                                            }
                                                        )
                                                        .windowInsetsPadding(windowsInsets.only(WindowInsetsSides.Bottom)),
                                                ) { currentSearchSource ->
                                                    when (currentSearchSource) {
                                                        SearchSource.LOCAL -> LocalSearchScreen(
                                                            query = query.text,
                                                            navController = navController,
                                                            onDismiss = { onActiveChange(false) },
                                                            pureBlack = pureBlack,
                                                        )

                                                        SearchSource.ONLINE -> OnlineSearchScreen(
                                                            query = query.text,
                                                            onQueryChange = onQueryChange,
                                                            navController = navController,
                                                            onSearch = { searchQuery ->
                                                                try {
                                                                    val encodedQuery = URLEncoder.encode(
                                                                        searchQuery,
                                                                        "UTF-8"
                                                                    )
                                                                    navController.navigate("search/$encodedQuery")

                                                                    if (dataStore[PauseSearchHistoryKey] != true) {
                                                                        database.query {
                                                                            insert(SearchHistory(query = searchQuery))
                                                                        }
                                                                    }
                                                                } catch (e: Exception) {
                                                                    Log.e(
                                                                        "SearchNavigation",
                                                                        "Error navigating to search: ${e.message}",
                                                                        e
                                                                    )
                                                                }
                                                            },
                                                            onDismiss = { onActiveChange(false) },
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    },
                                    bottomBar = {
                                        Box {
                                            if (navBackStackEntry?.destination?.route != "setup_wizard") {
                                                BottomSheetPlayer(
                                                    state = playerBottomSheetState,
                                                    navController = navController,
                                                    onOpenFullscreenLyrics = {
                                                        showFullscreenLyrics = true
                                                    },
                                                    onOpenFullscreenVideo = {
                                                        showFullscreenVideo = true
                                                    },
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }

                                            SimpleAnimatedVisibility(
                                                visible = showFullscreenLyrics,
                                                enter = slideInVertically(
                                                    initialOffsetY = { it },
                                                    animationSpec = tween(300)
                                                ) + fadeIn(animationSpec = tween(300)),
                                                exit = slideOutVertically(
                                                    targetOffsetY = { it },
                                                    animationSpec = tween(300)
                                                ) + fadeOut(animationSpec = tween(300))
                                            ) {
                                                val playerConnection = LocalPlayerConnection.current
                                                val mediaMetadata by playerConnection?.mediaMetadata?.collectAsState()
                                                    ?: return@SimpleAnimatedVisibility

                                                if (mediaMetadata != null) {
                                                    Lyrics(
                                                        sliderPositionProvider = { null },
                                                        onNavigateBack = {
                                                            showFullscreenLyrics = false
                                                        },
                                                        navController = navController,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                } else {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .background(MaterialTheme.colorScheme.background),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(stringResource(R.string.no_track_playing))
                                                    }
                                                }
                                            }

                                            if (shouldShowBottomNav) {
                                                FloatingNavigationToolbar(
                                                    items = navigationItems,
                                                    pureBlack = pureBlack,
                                                    slimNav = slimNav,
                                                    isSelected = { screen ->
                                                        navBackStackEntry?.destination?.hierarchy?.any {
                                                            it.route == screen.route
                                                        } == true
                                                    },
                                                    onItemClick = { screen, isSelected ->
                                                        if (isSelected) {
                                                            navController.currentBackStackEntry?.savedStateHandle?.set(
                                                                "scrollToTop",
                                                                true
                                                            )
                                                            coroutineScope.launch {
                                                                try {
                                                                    searchBarScrollBehavior.state.resetHeightOffset()
                                                                } catch (e: Exception) {
                                                                    Log.e(
                                                                        "ScrollBehavior",
                                                                        "Error resetting scroll",
                                                                        e
                                                                    )
                                                                }
                                                            }
                                                        } else {
                                                            try {
                                                                navigateToScreen(
                                                                    navController,
                                                                    screen
                                                                )
                                                            } catch (e: Exception) {
                                                                Log.e(
                                                                    "Navigation",
                                                                    "Error navigating to screen",
                                                                    e
                                                                )
                                                            }
                                                        }
                                                    },
                                                    modifier = Modifier
                                                        .align(Alignment.BottomCenter)
                                                        .offset {
                                                            if (navigationBarHeight == 0.dp) {
                                                                IntOffset(
                                                                    x = 0,
                                                                    y = (bottomInset + NavigationBarHeight).roundToPx(),
                                                                )
                                                            } else {
                                                                val slideOffset =
                                                                    (bottomInset + NavigationBarHeight) *
                                                                            playerBottomSheetState.progress.coerceIn(
                                                                                0f,
                                                                                1f
                                                                            )
                                                                val hideOffset =
                                                                    (bottomInset + NavigationBarHeight) *
                                                                            (1 - navigationBarHeight / NavigationBarHeight)
                                                                IntOffset(
                                                                    x = 0,
                                                                    y = (slideOffset + hideOffset).roundToPx(),
                                                                )
                                                            }
                                                        }
                                                        .padding(bottom = 12.dp)
                                                )

                                                if (!hideSystemBars && bottomInsetDp > 0.dp) {
                                                    Box(
                                                        modifier = Modifier
                                                            .drawBehind {
                                                                if (playerBottomSheetState.progress <= 0f) {
                                                                    drawRect(baseBg)
                                                                }
                                                            }
                                                            .fillMaxWidth()
                                                            .align(Alignment.BottomCenter)
                                                            .height(bottomInsetDp)
                                                    )
                                                }
                                            } else if (!hideSystemBars && bottomInsetDp > 0.dp) {
                                                Box(
                                                    modifier = Modifier
                                                        .drawBehind {
                                                            if (playerBottomSheetState.progress <= 0f) {
                                                                drawRect(baseBg)
                                                            }
                                                        }
                                                        .fillMaxWidth()
                                                        .align(Alignment.BottomCenter)
                                                        .height(bottomInsetDp)
                                                )
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(MaterialTheme.colorScheme.surface)
                                ) {
                                    var transitionDirection =
                                        AnimatedContentTransitionScope.SlideDirection.Left

                                    if (navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route }) {
                                        if (navigationItems.fastAny { it.route == previousTab }) {
                                            val curIndex = navigationItems.indexOf(
                                                navigationItems.fastFirstOrNull {
                                                    it.route == navBackStackEntry?.destination?.route
                                                }
                                            )

                                            val prevIndex = navigationItems.indexOf(
                                                navigationItems.fastFirstOrNull {
                                                    it.route == previousTab
                                                }
                                            )

                                            if (prevIndex > curIndex)
                                                AnimatedContentTransitionScope.SlideDirection.Right.also {
                                                    transitionDirection = it
                                                }
                                        }
                                    }

                                    Box(modifier = Modifier.fillMaxSize()) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .let { mod -> if (backdropState != null) mod.layerBackdrop(backdropState) else mod }
                                                .background(MaterialTheme.colorScheme.surface),
                                        ) {
                                            NavHost(
                                                navController = navController,
                                                startDestination = when (tabOpenedFromShortcut ?: defaultOpenTab) {
                                                    NavigationTab.HOME -> Screens.Home
                                                    NavigationTab.EXPLORE -> Screens.Explore
                                                    NavigationTab.LIBRARY -> Screens.Library
                                                }.route,

                                                enterTransition = {
                                                    if (initialState.destination.route in topLevelScreens && targetState.destination.route in topLevelScreens) {
                                                        fadeIn(animationSpec = tween(300, easing = FastOutSlowInEasing))
                                                    } else {
                                                        slideInHorizontally(
                                                            initialOffsetX = { it },
                                                            animationSpec = tween(350, easing = FastOutSlowInEasing)
                                                        ) + fadeIn(animationSpec = tween(300, easing = LinearEasing))
                                                    }
                                                },

                                                exitTransition = {
                                                    if (initialState.destination.route in topLevelScreens && targetState.destination.route in topLevelScreens) {
                                                        fadeOut(animationSpec = tween(300, easing = FastOutSlowInEasing))
                                                    } else {
                                                        slideOutHorizontally(
                                                            targetOffsetX = { -it / 4 },
                                                            animationSpec = tween(350, easing = FastOutSlowInEasing)
                                                        ) + fadeOut(animationSpec = tween(300, easing = LinearEasing))
                                                    }
                                                },

                                                popEnterTransition = {
                                                    if ((initialState.destination.route in topLevelScreens || initialState.destination.route?.startsWith("search/") == true) && targetState.destination.route in topLevelScreens) {
                                                        fadeIn(animationSpec = tween(300, easing = FastOutSlowInEasing))
                                                    } else {
                                                        slideInHorizontally(
                                                            initialOffsetX = { -it / 4 },
                                                            animationSpec = tween(350, easing = FastOutSlowInEasing)
                                                        ) + fadeIn(animationSpec = tween(300, easing = LinearEasing))
                                                    }
                                                },

                                                popExitTransition = {
                                                    if ((initialState.destination.route in topLevelScreens || initialState.destination.route?.startsWith("search/") == true) && targetState.destination.route in topLevelScreens) {
                                                        fadeOut(animationSpec = tween(300, easing = FastOutSlowInEasing))
                                                    } else {
                                                        slideOutHorizontally(
                                                            targetOffsetX = { it },
                                                            animationSpec = tween(350, easing = FastOutSlowInEasing)
                                                        ) + fadeOut(animationSpec = tween(200, easing = LinearEasing))
                                                    }
                                                },

                                                modifier = Modifier.nestedScroll(
                                                    if (navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route } ||
                                                        navBackStackEntry?.destination?.route?.startsWith("search/") == true
                                                    ) {
                                                        searchBarScrollBehavior.nestedScrollConnection
                                                    } else {
                                                        topAppBarScrollBehavior.nestedScrollConnection
                                                    }
                                                )
                                            ) {
                                                navigationBuilder(
                                                    navController,
                                                    topAppBarScrollBehavior,
                                                    latestVersionName
                                                )
                                            }
                                        }

                                        if (shouldShowTopBar && backdropState != null && !backdropState.graphicsLayer.isReleased) {
                                            val topBarSurfaceColor = if (pureBlack) Color.Black else MaterialTheme.colorScheme.surface
                                            val topBarAppBarHeightPx = with(LocalDensity.current) { AppBarHeight.toPx() }
                                            val statusBarTopDp = with(LocalDensity.current) {
                                                windowsInsets.getTop(LocalDensity.current).toDp()
                                            }
                                            val fadeTailDp = 24.dp
                                            val topBarGlassHeight = statusBarTopDp + AppBarHeight + fadeTailDp
                                            val topBarGlassTint = if (pureBlack) {
                                                Color.Black.copy(alpha = 0.14f)
                                            } else {
                                                topBarSurfaceColor.copy(alpha = 0.16f)
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopCenter)
                                                    .fillMaxWidth()
                                                    .height(topBarGlassHeight)
                                                    .graphicsLayer {
                                                        compositingStrategy = CompositingStrategy.Offscreen
                                                    }
                                                    .drawWithContent {
                                                        drawContent()
                                                        val statusBarTopPx = statusBarTopDp.toPx()
                                                        val fadeTailPx = fadeTailDp.toPx()
                                                        val scrollOffset = searchBarScrollBehavior.state.heightOffset
                                                            .coerceIn(-topBarAppBarHeightPx, 0f)
                                                        val visibleBottomY = (statusBarTopPx + topBarAppBarHeightPx + scrollOffset + fadeTailPx)
                                                            .coerceIn(statusBarTopPx + fadeTailPx, size.height)
                                                        val fadeStartFraction = ((statusBarTopPx + (topBarAppBarHeightPx + scrollOffset) * 0.40f) / visibleBottomY)
                                                            .coerceIn(0.15f, 0.72f)
                                                        val midFraction1 = fadeStartFraction + (1f - fadeStartFraction) * 0.40f
                                                        val midFraction2 = fadeStartFraction + (1f - fadeStartFraction) * 0.74f

                                                        drawRect(
                                                            brush = Brush.verticalGradient(
                                                                0.0f to Color.Black,
                                                                fadeStartFraction to Color.Black,
                                                                midFraction1 to Color.Black.copy(alpha = 0.60f),
                                                                midFraction2 to Color.Black.copy(alpha = 0.20f),
                                                                1.0f to Color.Transparent,
                                                                startY = 0f,
                                                                endY = visibleBottomY,
                                                            ),
                                                            blendMode = BlendMode.DstIn,
                                                        )
                                                    }
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .matchParentSize()
                                                        .drawBackdrop(
                                                            backdrop = backdropState,
                                                            shape = { RoundedCornerShape(0.dp) },
                                                            effects = {
                                                                colorControls(saturation = 1.15f)
                                                                blur(12.dp.toPx())
                                                            },
                                                            highlight = { null },
                                                            shadow = { null },
                                                            onDrawSurface = { drawRect(topBarGlassTint) },
                                                        )
                                                        .background(
                                                            Brush.verticalGradient(
                                                                colors = listOf(
                                                                    topBarSurfaceColor.copy(alpha = 0.58f),
                                                                    topBarSurfaceColor.copy(alpha = 0.36f),
                                                                    topBarSurfaceColor.copy(alpha = 0.16f),
                                                                    Color.Transparent,
                                                                )
                                                            )
                                                        )
                                                )
                                            }
                                        }
                                    }
                                }

                                BottomSheetMenu(
                                    state = LocalMenuState.current
                                )

                                BottomSheetPage(
                                    state = LocalBottomSheetPageState.current
                                )

                                AudioExportSheetHost(audioExportManager = audioExportManager)

                                val activeUpdatePrompt = pendingUpdateFromNotification ?: startupUpdateToShow
                                if (activeUpdatePrompt != null) {
                                    val isFromNotification = pendingUpdateFromNotification != null
                                    com.cgens67.avidtune.ui.screens.settings.UpdateDownloadDialog(
                                        latestVersion = activeUpdatePrompt.version,
                                        isBeta = activeUpdatePrompt.isBeta,
                                        onSkipVersion = if (!isFromNotification) {
                                            {
                                                lifecycleScope.launch {
                                                    this@MainActivity.dataStore.edit { settings ->
                                                        settings[com.cgens67.avidtune.constants.DismissedUpdateVersionKey] =
                                                            activeUpdatePrompt.version
                                                    }
                                                }
                                            }
                                        } else {
                                            null
                                        },
                                        onDismiss = {
                                            pendingUpdateFromNotification = null
                                            startupUpdateToShow = null
                                        },
                                    )
                                }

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
                                                        navController = navController,
                                                        onDismiss = { sharedSong = null },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        com.cgens67.avidtune.ui.player.HideSystemBars(showFullscreenVideo || hideSystemBars)

                        AnimatedVisibility(
                            visible = showFullscreenVideo,
                            enter = fadeIn(tween(220)) + scaleIn(
                                initialScale = 0.94f,
                                animationSpec = tween(220),
                            ),
                            exit = fadeOut(tween(200)) + scaleOut(
                                targetScale = 0.94f,
                                animationSpec = tween(200),
                            ),
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(200f),
                        ) {
                            com.cgens67.avidtune.ui.player.FullscreenVideoPlayer(
                                onExitFullscreen = { showFullscreenVideo = false },
                                active = showFullscreenVideo,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        LaunchedEffect(shouldShowSearchBar, openSearchImmediately) {
                            if (shouldShowSearchBar && openSearchImmediately) {
                                onActiveChange(true)
                                try {
                                    delay(100)
                                    searchBarFocusRequester.requestFocus()
                                } catch (_: Exception) {
                                }
                                openSearchImmediately = false
                            }
                        }
                    }
                }
            }
        }
    }

    private fun navigateToScreen(
        navController: NavHostController,
        screen: Screens
    ) {
        navController.navigate(screen.route) {
            popUpTo(navController.graph.startDestinationId) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    private fun parseSongAndTimestamp(uri: Uri): Pair<String, Long>? {
        val host = uri.host?.lowercase() ?: ""
        var videoId: String? = null
        var timestampMs: Long = 0L

        when {
            host == "avidtune.vercel.app" -> {
                val segments = uri.pathSegments.filter { it.isNotBlank() && it != "listen" && it != "listen.html" }
                if (segments.isNotEmpty()) {
                    videoId = segments[0]
                    if (segments.size > 1) {
                        val sec = segments[1].toLongOrNull() ?: parseTimeToSeconds(segments[1])
                        timestampMs = sec * 1000L
                    }
                }
                if (timestampMs == 0L) {
                    val tParam = uri.getQueryParameter("t")?.let { it.toLongOrNull() ?: parseTimeToSeconds(it) } ?: 0L
                    timestampMs = tParam * 1000L
                }
            }
            uri.scheme?.lowercase() == "avidtune" -> {
                videoId = uri.getQueryParameter("v") ?: uri.lastPathSegment
                val tParam = uri.getQueryParameter("t")?.let { it.toLongOrNull() ?: parseTimeToSeconds(it) } ?: 0L
                timestampMs = tParam * 1000L
            }
            uri.pathSegments.firstOrNull() == "watch" -> {
                videoId = uri.getQueryParameter("v")
                val tParam = uri.getQueryParameter("t")?.let { it.toLongOrNull() ?: parseTimeToSeconds(it) } ?: 0L
                timestampMs = tParam * 1000L
            }
            uri.pathSegments.firstOrNull() == "live" || uri.pathSegments.firstOrNull() == "shorts" -> {
                videoId = uri.pathSegments.getOrNull(1)
                val tParam = uri.getQueryParameter("t")?.let { it.toLongOrNull() ?: parseTimeToSeconds(it) } ?: 0L
                timestampMs = tParam * 1000L
            }
            host == "youtu.be" -> {
                videoId = uri.pathSegments.firstOrNull()
                val tParam = uri.getQueryParameter("t")?.let { it.toLongOrNull() ?: parseTimeToSeconds(it) } ?: 0L
                timestampMs = tParam * 1000L
            }
            else -> {
                videoId = com.cgens67.innertube.utils.YouTubeUrlParser.extractVideoId(uri.toString())
                val tParam = uri.getQueryParameter("t")?.let { it.toLongOrNull() ?: parseTimeToSeconds(it) } ?: 0L
                timestampMs = tParam * 1000L
            }
        }

        return if (!videoId.isNullOrBlank()) videoId to timestampMs else null
    }

    private suspend fun resolveDeepLinkQueue(videoId: String, timestampMs: Long): YouTubeQueue {
        val queueItem = YouTube.queue(listOf(videoId)).getOrNull()?.firstOrNull()
        if (queueItem != null) {
            return YouTubeQueue(
                endpoint = WatchEndpoint(videoId = queueItem.id),
                preloadItem = queueItem.toMediaMetadata(),
                startPosition = timestampMs
            )
        }
        val mediaInfo = YouTube.getMediaInfo(videoId).getOrNull()
        val videoDetails = com.cgens67.avidtune.utils.YTPlayerUtils
            .playerResponseForMetadata(videoId)
            .getOrNull()
            ?.videoDetails
        val title = mediaInfo?.title?.takeIf { it.isNotBlank() }
            ?: videoDetails?.title?.takeIf { it.isNotBlank() }
            ?: videoId
        val authorName = mediaInfo?.author?.takeIf { it.isNotBlank() }
            ?: videoDetails?.author?.takeIf { it.isNotBlank() }
        val authorId = mediaInfo?.authorId?.takeIf { it.isNotBlank() }
            ?: videoDetails?.channelId?.takeIf { it.isNotBlank() }
        val durationSec = if (videoDetails?.isLive == true) {
            -1
        } else {
            videoDetails?.lengthSeconds?.toIntOrNull()?.takeIf { it > 0 } ?: -1
        }
        val thumbUrl = videoDetails?.thumbnail?.thumbnails?.lastOrNull()?.url
            ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
        val fallbackMeta = com.cgens67.avidtune.models.MediaMetadata(
            id = videoId,
            title = title,
            artists = listOfNotNull(
                authorName?.let {
                    com.cgens67.avidtune.models.MediaMetadata.Artist(id = authorId, name = it)
                }
            ),
            duration = durationSec,
            thumbnailUrl = thumbUrl,
        )
        return YouTubeQueue(
            endpoint = WatchEndpoint(videoId = videoId),
            preloadItem = fallbackMeta,
            startPosition = timestampMs
        )
    }

    private fun parseTimeToSeconds(value: String): Long {
        var total = 0L
        val mMatch = Regex("""(\d+)m""").find(value)
        val sMatch = Regex("""(\d+)s""").find(value)
        if (mMatch != null) total += (mMatch.groupValues[1].toLongOrNull() ?: 0L) * 60
        if (sMatch != null) total += (sMatch.groupValues[1].toLongOrNull() ?: 0L)
        return if (total > 0L) total else value.toLongOrNull() ?: 0L
    }

    private fun isTogetherUri(uri: Uri): Boolean =
        uri.scheme?.equals("avidtune", ignoreCase = true) == true &&
            uri.host?.equals("together", ignoreCase = true) == true

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handlevideoIdIntent(intent)
        handleExportSheetIntent(intent)
        handleUpdateNotificationIntent(intent)
    }

    private fun handleUpdateNotificationIntent(intent: Intent) {
        val version = intent.getStringExtra(
            com.cgens67.avidtune.utils.UpdateNotificationManager.EXTRA_OPEN_UPDATE_VERSION
        )?.takeIf { it.isNotBlank() } ?: return
        val isBeta = intent.getBooleanExtra(
            com.cgens67.avidtune.utils.UpdateNotificationManager.EXTRA_OPEN_UPDATE_IS_BETA,
            false,
        )
        pendingUpdateFromNotification = com.cgens67.avidtune.utils.AvailableUpdate(
            version = version,
            isBeta = isBeta,
        )
        intent.removeExtra(com.cgens67.avidtune.utils.UpdateNotificationManager.EXTRA_OPEN_UPDATE_VERSION)
        intent.removeExtra(com.cgens67.avidtune.utils.UpdateNotificationManager.EXTRA_OPEN_UPDATE_IS_BETA)
    }

    private fun handleExportSheetIntent(intent: Intent) {
        if (intent.action == AudioExportService.ACTION_OPEN_EXPORT_SHEET) {
            val targetType = intent.getStringExtra(AudioExportService.EXTRA_EXPORT_TARGET)
            val songId = intent.getStringExtra(AudioExportService.EXTRA_EXPORT_SONG_ID)
            audioExportManager.reopenFromNotification(targetType = targetType, songId = songId)
        }
    }

    private fun handlevideoIdIntent(intent: Intent) {
        val uri = intent.data ?: intent.extras?.getString(Intent.EXTRA_TEXT)?.toUri() ?: return
        if (isTogetherUri(uri)) {
            pendingTogetherLink = uri.toString()
            return
        }
        val parsed = parseSongAndTimestamp(uri) ?: return
        val (videoId, timestampMs) = parsed

        lifecycleScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    resolveDeepLinkQueue(videoId, timestampMs)
                }
            }.onSuccess { queue ->
                playerConnection?.playQueue(queue)
            }.onFailure {
                reportException(it)
            }
        }
    }

    @SuppressLint("ObsoleteSdkInt")
    private fun setSystemBarAppearance(isDark: Boolean) {
        WindowCompat.getInsetsController(window, window.decorView.rootView).apply {
            isAppearanceLightStatusBars = !isDark
            isAppearanceLightNavigationBars = !isDark
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            window.statusBarColor =
                (if (isDark) Color.Transparent else Color.Black.copy(alpha = 0.2f)).toArgb()
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            window.navigationBarColor =
                (if (isDark) Color.Transparent else Color.Black.copy(alpha = 0.2f)).toArgb()
        }
    }

    companion object {
        const val ACTION_SEARCH = "com.cgens67.avidtune.action.SEARCH"
        const val ACTION_EXPLORE = "com.cgens67.avidtune.action.EXPLORE"
        const val ACTION_LIBRARY = "com.cgens67.avidtune.action.LIBRARY"
    }
}

val LocalDatabase = staticCompositionLocalOf<MusicDatabase> { error("No database provided") }
val LocalPlayerConnection =
    staticCompositionLocalOf<PlayerConnection?> { error("No PlayerConnection provided") }
val LocalHideSystemBars =
    compositionLocalOf { false }
val LocalPlayerAwareWindowInsets =
    compositionLocalOf<WindowInsets> { error("No WindowInsets provided") }
val LocalDownloadUtil = staticCompositionLocalOf<DownloadUtil> { error("No DownloadUtil provided") }
val LocalSyncUtils = staticCompositionLocalOf<SyncUtils> { error("No SyncUtils provided") }
val LocalAudioExportManager = staticCompositionLocalOf<AudioExportManager> { error("No AudioExportManager provided") }

@Composable
fun rememberAppSystemBarsInsets(): WindowInsets {
    return if (LocalHideSystemBars.current) {
        WindowInsets.displayCutout.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    } else {
        WindowInsets.systemBars
    }
}

@Composable
fun NotificationPermissionPreference(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var permissionGranted by remember { mutableStateOf(false) }

    val checkNotificationPermission = remember {
        {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                val notificationManager =
                    context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                notificationManager?.areNotificationsEnabled() ?: true
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        permissionGranted = isGranted
        if (!isGranted) {
            Log.d("NotificationPermission", "Permiso de notificaciones denegado")
        }
    }

    LaunchedEffect(Unit) {
        permissionGranted = checkNotificationPermission()
    }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionGranted = checkNotificationPermission()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    SwitchPreference(
        modifier = modifier,
        title = { Text(stringResource(R.string.notification)) },
        icon = {
            Icon(
                painter = painterResource(
                    id = if (permissionGranted) R.drawable.notification_on
                    else R.drawable.notification_off
                ),
                contentDescription = stringResource(
                    if (permissionGranted) R.string.notifications_enabled
                    else R.string.notifications_disabled
                )
            )
        },
        checked = permissionGranted,
        onCheckedChange = { checked ->
            when {
                checked && !permissionGranted -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        openNotificationSettings(context)
                    }
                }

                !checked && permissionGranted -> {
                    openNotificationSettings(context)
                }
            }
        }
    )
}

private fun openNotificationSettings(context: Context) {
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }
    }

    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Log.e("NotificationSettings", "No se pudo abrir configuración de notificaciones", e)
        context.startActivity(Intent(Settings.ACTION_SETTINGS))
    }
}

suspend fun checkForUpdates(): String? =
    com.cgens67.avidtune.utils.Updater.fetchLatestReleaseTag(includePrerelease = false)

fun isNewerVersion(remoteVersion: String, currentVersion: String): Boolean =
    com.cgens67.avidtune.utils.UpdateNotificationManager.isNewerVersion(remoteVersion, currentVersion)

@Composable
fun ProfileIconWithUpdateBadge(
    currentVersion: String,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val avatarManager = remember { AvatarPreferenceManager(context) }
    val currentSelection by avatarManager.getAvatarSelection.collectAsState(initial = AvatarSelection.Default)
    val updateChannel by rememberEnumPreference(
        com.cgens67.avidtune.constants.UpdateChannelKey,
        defaultValue = com.cgens67.avidtune.constants.UpdateChannel.STABLE,
    )
    var showUpdateBadge by remember { mutableStateOf(false) }
    val updatedOnClick = rememberUpdatedState(onProfileClick)

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.85f else 1f,
        animationSpec = spring<Float>(stiffness = Spring.StiffnessMedium),
        label = "press_scale"
    )

    LaunchedEffect(currentVersion, updateChannel) {
        try {
            val found = withContext(Dispatchers.IO) {
                com.cgens67.avidtune.utils.UpdateNotificationManager.checkForAvailableUpdate(
                    channel = updateChannel,
                    currentVersion = currentVersion,
                )
            }
            showUpdateBadge = found != null
        } catch (e: Exception) {
            Timber.tag("ProfileIcon").e("Error checking for updates: ${e.message}")
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .scale(pressScale)
            .clip(CircleShape)
            .clickable(
                indication = null,
                interactionSource = interactionSource
            ) {
                try {
                    updatedOnClick.value()
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            when (currentSelection) {
                is AvatarSelection.Custom -> {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data((currentSelection as AvatarSelection.Custom).uri.toUri())
                            .crossfade(true)
                            .error(R.drawable.person)
                            .placeholder(R.drawable.person)
                            .build(),
                        contentDescription = stringResource(R.string.custom_avatar),
                        modifier = modifier
                            .size(28.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                }

                is AvatarSelection.DiceBear -> {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data((currentSelection as AvatarSelection.DiceBear).url)
                            .crossfade(true)
                            .error(R.drawable.person)
                            .placeholder(R.drawable.person)
                            .build(),
                        contentDescription = stringResource(R.string.dicebear_avatar),
                        modifier = modifier
                            .size(28.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                }

                else -> {
                    Icon(
                        painter = painterResource(R.drawable.person),
                        contentDescription = stringResource(R.string.default_avatar),
                        modifier = modifier
                    )
                }
            }
        }

        if (showUpdateBadge) {
            val infiniteTransition = rememberInfiniteTransition(label = "badge_animation")
            val scale by infiniteTransition.animateFloat(
                initialValue = 1f,
                targetValue = 1.15f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1000, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "scale"
            )
            val alpha by infiniteTransition.animateFloat(
                initialValue = 0.6f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1000, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "alpha"
            )
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(28.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .scale(scale)
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.3f * alpha),
                                    Color.Transparent
                                )
                            ),
                            shape = CircleShape
                        )
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            shape = CircleShape
                        )
                )

                Icon(
                    painter = painterResource(R.drawable.update),
                    contentDescription = stringResource(R.string.update_available),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(18.dp)
                        .align(Alignment.Center)
                        .scale(scale)
                        .alpha(alpha)
                )
            }
        }
    }
}

@Composable
fun SimpleAnimatedVisibility(
    visible: Boolean,
    enter: androidx.compose.animation.EnterTransition,
    exit: androidx.compose.animation.ExitTransition,
    content: @Composable androidx.compose.animation.AnimatedVisibilityScope.() -> Unit
) {
    androidx.compose.animation.AnimatedVisibility(
        visible = visible,
        enter = enter,
        exit = exit,
        content = content
    )
}

private const val TopAppBarIconButtonContainerAlpha = 0.48f

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private class TopAppBarMorphShape(
    private val morph: Morph,
    private val progress: Float,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val path = morph.toComposePath(progress = progress)
        path.transform(Matrix().apply { scale(x = size.width, y = size.height) })
        val bounds = path.getBounds()
        val boundsCenter = Offset(bounds.left + bounds.width / 2f, bounds.top + bounds.height / 2f)
        val sizeCenter = Offset(size.width / 2f, size.height / 2f)
        path.translate(sizeCenter - boundsCenter)
        return Outline.Generic(path)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TopAppBarBrand() {
    val playerConnection = LocalPlayerConnection.current
    val isPlaying = playerConnection?.isPlaying?.collectAsState()?.value == true
    val morph = remember { Morph(MaterialShapes.Circle, MaterialShapes.Cookie9Sided) }
    val morphProgress by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "brandBadgeMorph",
    )
    val badgeColor by animateColorAsState(
        targetValue = if (isPlaying) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.primaryContainer
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "brandBadgeColor",
    )
    val badgeContentColor by animateColorAsState(
        targetValue = if (isPlaying) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onPrimaryContainer
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "brandBadgeContentColor",
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.semantics(mergeDescendants = true) { heading() },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(TopAppBarMorphShape(morph, morphProgress))
                .background(badgeColor),
        ) {
            Icon(
                painter = painterResource(R.drawable.avidtune),
                contentDescription = null,
                tint = badgeContentColor,
                modifier = Modifier.size(26.dp),
            )
        }
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleLargeEmphasized.copy(
                fontWeight = FontWeight.SemiBold,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TranslucentTopAppBarIconButton(
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    androidx.compose.material3.IconButton(
        onClick = onClick,
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(
                alpha = TopAppBarIconButtonContainerAlpha,
            ),
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        content = content,
    )
}