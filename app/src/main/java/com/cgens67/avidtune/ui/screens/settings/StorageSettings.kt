@file:OptIn(
    ExperimentalCoilApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)

package com.cgens67.avidtune.ui.screens.settings

import android.os.Environment
import androidx.compose.animation.core.CubicBezierEasing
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadService
import androidx.navigation.NavController
import coil.annotation.ExperimentalCoilApi
import coil.imageLoader
import com.cgens67.avidtune.LocalAudioExportManager
import com.cgens67.avidtune.LocalDownloadUtil
import com.cgens67.avidtune.LocalPlayerAwareWindowInsets
import com.cgens67.avidtune.LocalPlayerConnection
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.CacheOnlyOnWifiKey
import com.cgens67.avidtune.constants.MaxImageCacheSizeKey
import com.cgens67.avidtune.constants.MaxSongCacheSizeKey
import com.cgens67.avidtune.constants.MaxVideoCacheSizeKey
import com.cgens67.avidtune.extensions.tryOrNull
import com.cgens67.avidtune.playback.ExoDownloadService
import com.cgens67.avidtune.ui.component.AnimatedArtworkHelper
import com.cgens67.avidtune.ui.component.IconButton as AppIconButton
import com.cgens67.avidtune.ui.component.ListPreference
import com.cgens67.avidtune.ui.component.LocalHighlightedSettingKey
import com.cgens67.avidtune.ui.component.SwitchPreference
import com.cgens67.avidtune.ui.component.highlightSetting
import com.cgens67.avidtune.ui.player.MusicVideoEngine
import com.cgens67.avidtune.ui.utils.backToMain
import com.cgens67.avidtune.utils.RepairModeManager
import com.cgens67.avidtune.utils.rememberPreference
import com.cgens67.avidtune.viewmodels.HistoryViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.atan2
import kotlin.math.sqrt

private enum class StorageInspectSheet {
    DOWNLOADS,
    SONGS,
    VIDEOS,
    ANIMATED_ARTWORK,
    IMAGES,
    UPDATES,
}

@Composable
fun StorageSettings(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    viewModel: HistoryViewModel = hiltViewModel(),
    highlightKey: String? = null,
) {
    val context = LocalContext.current
    val downloadUtil = LocalDownloadUtil.current
    val audioExportManager = LocalAudioExportManager.current
    val service = LocalPlayerConnection.current?.service

    val imageDiskCache = context.imageLoader.diskCache
    val playerCache = service?.playerCache ?: downloadUtil.playerCache
    val downloadCache = service?.downloadCache ?: downloadUtil.downloadCache

    val downloadsMap by downloadUtil.downloads.collectAsState()
    val singleTasks by audioExportManager.singleTasks.collectAsState()
    val batchTask by audioExportManager.batchTask.collectAsState()

    val activeTransfersCount = remember(downloadsMap, singleTasks, batchTask) {
        val offlineActive = downloadsMap.values.count {
            it.state == Download.STATE_DOWNLOADING || it.state == Download.STATE_QUEUED || it.state == Download.STATE_RESTARTING
        }
        val exportActive = singleTasks.values.count { it.isActive } + if (batchTask?.isActive == true) 1 else 0
        offlineActive + exportActive
    }
    val pausedTransfersCount = remember(downloadsMap, singleTasks, batchTask) {
        val offlinePaused = downloadsMap.values.count { it.state == Download.STATE_STOPPED }
        val exportPaused = singleTasks.values.count { it.isPaused } + if (batchTask?.isPaused == true) 1 else 0
        offlinePaused + exportPaused
    }

    val coroutineScope = rememberCoroutineScope()
    val (maxImageCacheSize, onMaxImageCacheSizeChange) = rememberPreference(
        key = MaxImageCacheSizeKey,
        defaultValue = -1,
    )
    val (maxSongCacheSize, onMaxSongCacheSizeChange) = rememberPreference(
        key = MaxSongCacheSizeKey,
        defaultValue = 1024,
    )
    val (maxVideoCacheSize, onMaxVideoCacheSizeChange) = rememberPreference(
        key = MaxVideoCacheSizeKey,
        defaultValue = 128,
    )
    val (cacheOnlyOnWifi, onCacheOnlyOnWifiChange) = rememberPreference(
        key = CacheOnlyOnWifiKey,
        defaultValue = false,
    )

    var imageCacheSize by remember { mutableLongStateOf(imageDiskCache?.size ?: 0L) }
    var imageCacheCount by remember { mutableIntStateOf(0) }
    var playerCacheSize by remember { mutableLongStateOf(tryOrNull { playerCache.cacheSpace } ?: 0L) }
    var playerCacheCount by remember { mutableIntStateOf(0) }
    var videoCacheSize by remember { mutableLongStateOf(0L) }
    var videoCacheCount by remember { mutableIntStateOf(0) }
    var animatedArtworkCacheSize by remember { mutableLongStateOf(0L) }
    var animatedArtworkCacheCount by remember { mutableIntStateOf(0) }
    var downloadCacheSize by remember { mutableLongStateOf(tryOrNull { downloadCache.cacheSpace } ?: 0L) }
    var downloadCacheCount by remember { mutableIntStateOf(0) }
    var apkCacheSize by remember { mutableLongStateOf(0L) }
    var apkCacheCount by remember { mutableIntStateOf(0) }

    var activeInspectSheet by remember { mutableStateOf<StorageInspectSheet?>(null) }
    var savedRepairLogsCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val count = RepairModeManager.listSavedLogs(context).size
            withContext(Dispatchers.Main) {
                savedRepairLogsCount = count
            }
        }
    }

    LaunchedEffect(imageDiskCache, playerCache, downloadCache) {
        while (isActive) {
            withContext(Dispatchers.IO) {
                val imgSize = imageDiskCache?.size ?: 0L
                val imgFiles = context.cacheDir.resolve("coil")
                    .listFiles { f -> f.isFile && f.name.endsWith(".1") && f.length() > 0L }?.size ?: 0
                val pSize = tryOrNull { playerCache.cacheSpace } ?: 0L
                val pCount = tryOrNull { playerCache.keys.size } ?: 0
                val vSize = tryOrNull { MusicVideoEngine.getVideoCacheSizeBytes(context) } ?: 0L
                val vCount = tryOrNull { MusicVideoEngine.getVideoCacheEntries(context).size } ?: 0
                val artSize = tryOrNull { AnimatedArtworkHelper.getDiskCacheSizeBytes(context) } ?: 0L
                val artCount = tryOrNull { AnimatedArtworkHelper.getDiskCacheEntryCount(context) } ?: 0
                val dSize = tryOrNull { downloadCache.cacheSpace } ?: 0L
                val dCount = tryOrNull { downloadCache.keys.size } ?: 0
                val downloadDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                val apks = downloadDir?.listFiles { file -> file.isFile && file.extension.equals("apk", ignoreCase = true) }
                val aSize = apks?.sumOf { it.length() } ?: 0L
                val aCount = apks?.size ?: 0

                withContext(Dispatchers.Main) {
                    imageCacheSize = imgSize
                    imageCacheCount = imgFiles
                    playerCacheSize = pSize
                    playerCacheCount = pCount
                    videoCacheSize = vSize
                    videoCacheCount = vCount
                    animatedArtworkCacheSize = artSize
                    animatedArtworkCacheCount = artCount
                    downloadCacheSize = dSize
                    downloadCacheCount = dCount
                    apkCacheSize = aSize
                    apkCacheCount = aCount
                }
            }
            delay(700)
        }
    }

    val totalUsedBytes = downloadCacheSize + playerCacheSize + videoCacheSize + animatedArtworkCacheSize + imageCacheSize + apkCacheSize
    val videoAccentColor = lerp(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary, 0.52f)
    val animatedArtworkAccentColor = lerp(MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.tertiary, 0.5f)

    val appSystemBars = com.cgens67.avidtune.rememberAppSystemBarsInsets()
    CompositionLocalProvider(LocalHighlightedSettingKey provides highlightKey) {
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            contentWindowInsets = appSystemBars,
            topBar = {
                TopAppBar(
                    windowInsets = appSystemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                    title = {
                        Text(
                            text = stringResource(R.string.storage),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    },
                    navigationIcon = {
                        AppIconButton(
                            onClick = navController::navigateUp,
                            onLongClick = navController::backToMain,
                            modifier = Modifier.testTag("storage_back_button"),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.arrow_back),
                                contentDescription = stringResource(R.string.back),
                            )
                        }
                    },
                    scrollBehavior = scrollBehavior,
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f),
                    ),
                )
            },
            containerColor = MaterialTheme.colorScheme.background,
        ) { paddingValues ->
            val bottomPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding() + 24.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = paddingValues.calculateTopPadding() + 8.dp,
                        bottom = bottomPadding,
                    ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                OngoingDownloadsEntryCard(
                    activeCount = activeTransfersCount,
                    pausedCount = pausedTransfersCount,
                    onClick = { navController.navigate("ongoing_downloads") },
                )

                StorageDashboardCard(
                    totalUsedBytes = totalUsedBytes,
                    downloadCacheSize = downloadCacheSize,
                    downloadCount = downloadCacheCount,
                    playerCacheSize = playerCacheSize,
                    playerCount = playerCacheCount,
                    videoCacheSize = videoCacheSize,
                    videoCount = videoCacheCount,
                    animatedArtworkCacheSize = animatedArtworkCacheSize,
                    animatedArtworkCount = animatedArtworkCacheCount,
                    imageCacheSize = imageCacheSize,
                    imageCount = imageCacheCount,
                    apkCacheSize = apkCacheSize,
                    apkCount = apkCacheCount,
                    videoAccentColor = videoAccentColor,
                    animatedArtworkAccentColor = animatedArtworkAccentColor,
                    onLegendClick = { activeInspectSheet = it },
                )

                StorageRepairLinkRow(
                    savedLogsCount = savedRepairLogsCount,
                    onClick = { navController.navigate("repair_mode") },
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.storage_cache_behavior),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                        )
                        SwitchPreference(
                            modifier = Modifier.testTag("storage_cache_only_wifi_switch"),
                            title = { Text(stringResource(R.string.storage_cache_only_wifi)) },
                            description = stringResource(R.string.storage_cache_only_wifi_desc),
                            icon = {
                                Icon(
                                    painter = painterResource(R.drawable.wifi_proxy),
                                    contentDescription = null,
                                )
                            },
                            checked = cacheOnlyOnWifi,
                            onCheckedChange = onCacheOnlyOnWifiChange,
                        )
                        Text(
                            text = stringResource(R.string.storage_cache_limit_restart_note),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.manage_storage_categories),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 6.dp, top = 4.dp),
                )

                ExpressiveStorageCategoryCard(
                    modifier = Modifier.highlightSetting("downloaded_songs", cornerRadius = 28.dp),
                    title = stringResource(R.string.downloaded_songs),
                    description = stringResource(R.string.storage_desc_downloads),
                    itemCountText = stringResource(R.string.storage_count_songs, downloadCacheCount),
                    icon = R.drawable.download,
                    usedSize = downloadCacheSize,
                    maxSize = null,
                    accentColor = MaterialTheme.colorScheme.primary,
                    testTagPrefix = "storage_downloads",
                    onManageClick = { activeInspectSheet = StorageInspectSheet.DOWNLOADS },
                    onClearClick = {
                        coroutineScope.launch(Dispatchers.IO) {
                            try {
                                downloadCache.keys.toList().forEach { key ->
                                    tryOrNull {
                                        DownloadService.sendRemoveDownload(
                                            context,
                                            ExoDownloadService::class.java,
                                            key,
                                            false,
                                        )
                                    }
                                    tryOrNull { downloadCache.removeResource(key) }
                                }
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }
                    },
                )

                ExpressiveStorageCategoryCard(
                    modifier = Modifier.highlightSetting("song_cache", cornerRadius = 28.dp),
                    title = stringResource(R.string.song_cache),
                    description = stringResource(R.string.storage_desc_song_cache),
                    itemCountText = stringResource(R.string.storage_count_songs, playerCacheCount),
                    icon = R.drawable.music_note,
                    usedSize = playerCacheSize,
                    maxSize = when (maxSongCacheSize) {
                        -1 -> -1L
                        0 -> 0L
                        else -> maxSongCacheSize.toLong() * 1024L * 1024L
                    },
                    accentColor = MaterialTheme.colorScheme.secondary,
                    testTagPrefix = "storage_song_cache",
                    onManageClick = { activeInspectSheet = StorageInspectSheet.SONGS },
                    onClearClick = {
                        coroutineScope.launch(Dispatchers.IO) {
                            try {
                                playerCache.keys.toList().forEach { key ->
                                    tryOrNull { playerCache.removeResource(key) }
                                }
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }
                    },
                    limitSelectionContent = {
                        ListPreference(
                            modifier = Modifier.highlightSetting("max_cache_size"),
                            title = { Text(stringResource(R.string.max_song_cache_size)) },
                            selectedValue = maxSongCacheSize,
                            values = listOf(-1, 0, 128, 256, 512, 1024, 2048, 4096, 8192),
                            valueText = {
                                when (it) {
                                    -1 -> stringResource(R.string.unlimited)
                                    0 -> stringResource(R.string.storage_disabled)
                                    else -> formatCacheLimitOptionMb(it)
                                }
                            },
                            onValueSelected = onMaxSongCacheSizeChange,
                        )
                    },
                )

                ExpressiveStorageCategoryCard(
                    modifier = Modifier.highlightSetting("video_cache", cornerRadius = 28.dp),
                    title = stringResource(R.string.music_video_cache),
                    description = stringResource(R.string.storage_desc_video_cache),
                    itemCountText = stringResource(R.string.storage_count_videos, videoCacheCount),
                    icon = R.drawable.slow_motion_video,
                    usedSize = videoCacheSize,
                    maxSize = when (maxVideoCacheSize) {
                        -1 -> -1L
                        0 -> 0L
                        else -> maxVideoCacheSize.toLong() * 1024L * 1024L
                    },
                    accentColor = videoAccentColor,
                    testTagPrefix = "storage_video_cache",
                    onManageClick = { activeInspectSheet = StorageInspectSheet.VIDEOS },
                    onClearClick = {
                        coroutineScope.launch(Dispatchers.IO) {
                            MusicVideoEngine.clearVideoCache(context)
                        }
                    },
                    limitSelectionContent = {
                        ListPreference(
                            title = { Text(stringResource(R.string.max_cache_size)) },
                            selectedValue = maxVideoCacheSize,
                            values = listOf(-1, 0, 64, 128, 256, 512, 1024, 2048),
                            valueText = {
                                when (it) {
                                    -1 -> stringResource(R.string.unlimited)
                                    0 -> stringResource(R.string.storage_disabled)
                                    else -> formatCacheLimitOptionMb(it)
                                }
                            },
                            onValueSelected = { newLimit ->
                                onMaxVideoCacheSizeChange(newLimit)
                                coroutineScope.launch(Dispatchers.IO) {
                                    MusicVideoEngine.onVideoCacheLimitChanged(context)
                                }
                            },
                        )
                    },
                )

                ExpressiveStorageCategoryCard(
                    modifier = Modifier.highlightSetting("animated_artwork_cache", cornerRadius = 28.dp),
                    title = stringResource(R.string.animated_artwork_cache),
                    description = stringResource(R.string.storage_desc_animated_artwork_cache),
                    itemCountText = stringResource(R.string.storage_count_files, animatedArtworkCacheCount),
                    icon = R.drawable.slow_motion_video,
                    usedSize = animatedArtworkCacheSize,
                    maxSize = AnimatedArtworkHelper.MAX_DISK_CACHE_SIZE_BYTES,
                    accentColor = animatedArtworkAccentColor,
                    testTagPrefix = "storage_animated_artwork_cache",
                    onManageClick = { activeInspectSheet = StorageInspectSheet.ANIMATED_ARTWORK },
                    onClearClick = {
                        coroutineScope.launch(Dispatchers.IO) {
                            AnimatedArtworkHelper.clearDiskCache(context)
                            withContext(Dispatchers.Main) {
                                animatedArtworkCacheSize = 0L
                                animatedArtworkCacheCount = 0
                                android.widget.Toast.makeText(
                                    context,
                                    context.getString(R.string.animated_artwork_cache_cleared),
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    },
                )

                ExpressiveStorageCategoryCard(
                    modifier = Modifier.highlightSetting("image_cache", cornerRadius = 28.dp),
                    title = stringResource(R.string.image_cache),
                    description = stringResource(R.string.storage_desc_image_cache),
                    itemCountText = stringResource(R.string.storage_count_images, imageCacheCount),
                    icon = R.drawable.image,
                    usedSize = imageCacheSize,
                    maxSize = when (maxImageCacheSize) {
                        -1 -> -1L
                        0 -> 0L
                        else -> maxImageCacheSize.toLong() * 1024L * 1024L
                    },
                    accentColor = MaterialTheme.colorScheme.tertiary,
                    testTagPrefix = "storage_image_cache",
                    onManageClick = { activeInspectSheet = StorageInspectSheet.IMAGES },
                    onClearClick = {
                        coroutineScope.launch(Dispatchers.IO) {
                            try {
                                imageDiskCache?.clear()
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }
                    },
                    limitSelectionContent = {
                        ListPreference(
                            title = { Text(stringResource(R.string.max_image_cache_size)) },
                            selectedValue = maxImageCacheSize,
                            values = listOf(-1, 0, 128, 256, 512, 1024, 2048, 4096),
                            valueText = {
                                when (it) {
                                    -1 -> stringResource(R.string.unlimited)
                                    0 -> stringResource(R.string.storage_disabled)
                                    else -> formatCacheLimitOptionMb(it)
                                }
                            },
                            onValueSelected = onMaxImageCacheSizeChange,
                        )
                    },
                )

                ExpressiveStorageCategoryCard(
                    modifier = Modifier.highlightSetting("update_files", cornerRadius = 28.dp),
                    title = stringResource(R.string.update_files),
                    description = stringResource(R.string.storage_desc_update_files),
                    itemCountText = stringResource(R.string.storage_count_files, apkCacheCount),
                    icon = R.drawable.update,
                    usedSize = apkCacheSize,
                    maxSize = null,
                    accentColor = MaterialTheme.colorScheme.error,
                    testTagPrefix = "storage_update_files",
                    onManageClick = { activeInspectSheet = StorageInspectSheet.UPDATES },
                    onClearClick = {
                        coroutineScope.launch(Dispatchers.IO) {
                            try {
                                val downloadDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                                downloadDir?.listFiles { file ->
                                    file.isFile && file.extension.equals("apk", ignoreCase = true)
                                }?.forEach { it.delete() }
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }
                    },
                )
            }
        }
    }

    when (activeInspectSheet) {
        StorageInspectSheet.DOWNLOADS -> DownloadedSongsBottomSheet(
            downloadCache = downloadCache,
            downloadsMap = downloadsMap,
            viewModel = viewModel,
            onDismiss = { activeInspectSheet = null },
        )
        StorageInspectSheet.SONGS -> CachedSongsBottomSheet(
            playerCache = playerCache,
            viewModel = viewModel,
            onDismiss = { activeInspectSheet = null },
        )
        StorageInspectSheet.VIDEOS -> CachedVideosBottomSheet(
            viewModel = viewModel,
            onDismiss = { activeInspectSheet = null },
        )
        StorageInspectSheet.ANIMATED_ARTWORK -> AnimatedArtworkCacheBottomSheet(
            onCacheChanged = {
                coroutineScope.launch(Dispatchers.IO) {
                    val newSize = AnimatedArtworkHelper.getDiskCacheSizeBytes(context)
                    val newCount = AnimatedArtworkHelper.getDiskCacheEntryCount(context)
                    withContext(Dispatchers.Main) {
                        animatedArtworkCacheSize = newSize
                        animatedArtworkCacheCount = newCount
                    }
                }
            },
            onDismiss = { activeInspectSheet = null },
        )
        StorageInspectSheet.IMAGES -> ImageCacheGalleryBottomSheet(
            imageDiskCache = imageDiskCache,
            onDismiss = { activeInspectSheet = null },
        )
        StorageInspectSheet.UPDATES -> UpdateFilesBottomSheet(
            onDismiss = { activeInspectSheet = null },
        )
        null -> Unit
    }
}

@Composable
private fun StorageRepairLinkRow(
    savedLogsCount: Int,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val cardCorner by animateDpAsState(
        targetValue = if (isPressed) 20.dp else 28.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "repairEntryCardCorner",
    )
    val cardScale by animateFloatAsState(
        targetValue = if (isPressed) 0.985f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "repairEntryCardScale",
    )
    val cloverShape = remember { MaterialShapes.Clover4Leaf }

    Card(
        shape = RoundedCornerShape(cardCorner),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
            }
            .highlightSetting("repair_mode", cornerRadius = 28.dp)
            .clip(RoundedCornerShape(cardCorner))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick,
            )
            .testTag("storage_repair_mode_card"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(cloverShape.toShape())
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.sync),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(22.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.repair_mode),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (savedLogsCount > 0) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = stringResource(R.string.repair_mode_logs_count, savedLogsCount),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.repair_mode_entry_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            FilledTonalIconButton(
                onClick = onClick,
                shapes = IconButtonDefaults.shapes(),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            ) {
                Icon(
                    painter = painterResource(R.drawable.arrow_forward),
                    contentDescription = stringResource(R.string.repair_mode),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun OngoingDownloadsEntryCard(
    activeCount: Int,
    pausedCount: Int,
    onClick: () -> Unit,
) {
    val hasOngoing = activeCount > 0 || pausedCount > 0
    val containerColor = if (hasOngoing) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contentColor = if (hasOngoing) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val cardCorner by animateDpAsState(
        targetValue = if (isPressed) 20.dp else 28.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "ongoingEntryCardCorner",
    )
    val cardScale by animateFloatAsState(
        targetValue = if (isPressed) 0.985f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "ongoingEntryCardScale",
    )
    val badgeShape = remember(hasOngoing) {
        if (hasOngoing) MaterialShapes.SoftBurst else MaterialShapes.Cookie9Sided
    }

    Card(
        shape = RoundedCornerShape(cardCorner),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
            }
            .clip(RoundedCornerShape(cardCorner))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick,
            )
            .testTag("storage_ongoing_downloads_card"),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(badgeShape.toShape())
                        .background(
                            if (hasOngoing) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.secondaryContainer,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.download),
                        contentDescription = null,
                        tint = if (hasOngoing) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(22.dp),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = stringResource(R.string.ongoing_downloads),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (hasOngoing) {
                            stringResource(R.string.ongoing_downloads_active_count, activeCount, pausedCount)
                        } else {
                            stringResource(R.string.ongoing_downloads_subtitle)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor.copy(alpha = 0.8f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                FilledTonalIconButton(
                    onClick = onClick,
                    shapes = IconButtonDefaults.shapes(),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = if (hasOngoing) {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.arrow_forward),
                        contentDescription = stringResource(R.string.view_ongoing_downloads),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            if (activeCount > 0) {
                LinearWavyProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.4f),
                )
            }
        }
    }
}

@Composable
private fun StorageDashboardCard(
    totalUsedBytes: Long,
    downloadCacheSize: Long,
    downloadCount: Int,
    playerCacheSize: Long,
    playerCount: Int,
    videoCacheSize: Long,
    videoCount: Int,
    animatedArtworkCacheSize: Long,
    animatedArtworkCount: Int,
    imageCacheSize: Long,
    imageCount: Int,
    apkCacheSize: Long,
    apkCount: Int,
    videoAccentColor: Color,
    animatedArtworkAccentColor: Color,
    onLegendClick: (StorageInspectSheet) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.size(134.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedDonutChart(
                        downloadSize = downloadCacheSize,
                        songCacheSize = playerCacheSize,
                        videoCacheSize = videoCacheSize,
                        animatedArtworkCacheSize = animatedArtworkCacheSize,
                        imageCacheSize = imageCacheSize,
                        apkCacheSize = apkCacheSize,
                        videoAccentColor = videoAccentColor,
                        animatedArtworkAccentColor = animatedArtworkAccentColor,
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.total_managed_space),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Text(
                        text = formatStorageSize(totalUsedBytes),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 28.sp,
                    )

                    Text(
                        text = stringResource(R.string.storage_hero_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 6.dp),
                ) {
                    LegendRow(
                        label = stringResource(R.string.downloaded_songs),
                        countLabel = stringResource(R.string.storage_count_songs, downloadCount),
                        size = downloadCacheSize,
                        color = MaterialTheme.colorScheme.primary,
                        onClick = { onLegendClick(StorageInspectSheet.DOWNLOADS) },
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    )
                    LegendRow(
                        label = stringResource(R.string.song_cache),
                        countLabel = stringResource(R.string.storage_count_songs, playerCount),
                        size = playerCacheSize,
                        color = MaterialTheme.colorScheme.secondary,
                        onClick = { onLegendClick(StorageInspectSheet.SONGS) },
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    )
                    LegendRow(
                        label = stringResource(R.string.music_video_cache),
                        countLabel = stringResource(R.string.storage_count_videos, videoCount),
                        size = videoCacheSize,
                        color = videoAccentColor,
                        onClick = { onLegendClick(StorageInspectSheet.VIDEOS) },
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    )
                    LegendRow(
                        label = stringResource(R.string.animated_artwork_cache),
                        countLabel = stringResource(R.string.storage_count_files, animatedArtworkCount),
                        size = animatedArtworkCacheSize,
                        color = animatedArtworkAccentColor,
                        onClick = { onLegendClick(StorageInspectSheet.ANIMATED_ARTWORK) },
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    )
                    LegendRow(
                        label = stringResource(R.string.image_cache),
                        countLabel = stringResource(R.string.storage_count_images, imageCount),
                        size = imageCacheSize,
                        color = MaterialTheme.colorScheme.tertiary,
                        onClick = { onLegendClick(StorageInspectSheet.IMAGES) },
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    )
                    LegendRow(
                        label = stringResource(R.string.update_files),
                        countLabel = stringResource(R.string.storage_count_files, apkCount),
                        size = apkCacheSize,
                        color = MaterialTheme.colorScheme.error,
                        onClick = { onLegendClick(StorageInspectSheet.UPDATES) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpressiveStorageCategoryCard(
    title: String,
    description: String,
    itemCountText: String,
    icon: Int,
    usedSize: Long,
    maxSize: Long?,
    accentColor: Color,
    testTagPrefix: String,
    onClearClick: () -> Unit,
    onManageClick: (() -> Unit)? = null,
    limitSelectionContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val isDisabled = maxSize == 0L
    val hasFiniteLimit = maxSize != null && maxSize > 0L
    val targetFraction = if (hasFiniteLimit) {
        (usedSize.toFloat() / maxSize!!.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(500),
        label = "${testTagPrefix}_usage",
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(icon),
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(24.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = when {
                            isDisabled -> stringResource(R.string.storage_disabled)
                            hasFiniteLimit -> stringResource(
                                R.string.limit_info,
                                formatStorageSize(usedSize),
                                formatStorageSize(maxSize!!),
                            )
                            else -> formatStorageSize(usedSize)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = accentColor.copy(alpha = 0.12f),
                    ) {
                        Text(
                            text = formatStorageSize(usedSize),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Text(
                        text = itemCountText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                )
            }

            if (hasFiniteLimit) {
                LinearWavyProgressIndicator(
                    progress = { animatedFraction },
                    modifier = Modifier.fillMaxWidth(),
                    color = accentColor,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                )
            }

            limitSelectionContent?.let {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    it()
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            ) {
                if (onManageClick != null) {
                    FilledTonalButton(
                        onClick = onManageClick,
                        shapes = ButtonDefaults.shapes(
                            shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp, topEnd = 6.dp, bottomEnd = 6.dp),
                            pressedShape = RoundedCornerShape(12.dp),
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("${testTagPrefix}_manage"),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.visibility),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.storage_inspect),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                FilledTonalButton(
                    onClick = onClearClick,
                    shapes = ButtonDefaults.shapes(
                        shape = if (onManageClick != null) {
                            RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 20.dp, bottomEnd = 20.dp)
                        } else {
                            RoundedCornerShape(20.dp)
                        },
                        pressedShape = RoundedCornerShape(12.dp),
                    ),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("${testTagPrefix}_clear"),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.delete),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.clear),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun AnimatedDonutChart(
    downloadSize: Long,
    songCacheSize: Long,
    videoCacheSize: Long,
    animatedArtworkCacheSize: Long,
    imageCacheSize: Long,
    apkCacheSize: Long,
    videoAccentColor: Color,
    animatedArtworkAccentColor: Color,
    modifier: Modifier = Modifier,
) {
    var selectedSegmentIndex by remember { mutableIntStateOf(-1) }

    val total = downloadSize + songCacheSize + videoCacheSize + animatedArtworkCacheSize + imageCacheSize + apkCacheSize
    val dTarget = if (total > 0L) downloadSize.toFloat() / total else 0f
    val sTarget = if (total > 0L) songCacheSize.toFloat() / total else 0f
    val vTarget = if (total > 0L) videoCacheSize.toFloat() / total else 0f
    val artTarget = if (total > 0L) animatedArtworkCacheSize.toFloat() / total else 0f
    val iTarget = if (total > 0L) imageCacheSize.toFloat() / total else 0f
    val aTarget = if (total > 0L) apkCacheSize.toFloat() / total else 0f

    val easing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1.0f)
    val dWeight by animateFloatAsState(dTarget, tween(1200, easing = easing), label = "dWeight")
    val sWeight by animateFloatAsState(sTarget, tween(1200, easing = easing), label = "sWeight")
    val vWeight by animateFloatAsState(vTarget, tween(1200, easing = easing), label = "vWeight")
    val artWeight by animateFloatAsState(artTarget, tween(1200, easing = easing), label = "artWeight")
    val iWeight by animateFloatAsState(iTarget, tween(1200, easing = easing), label = "iWeight")
    val aWeight by animateFloatAsState(aTarget, tween(1200, easing = easing), label = "aWeight")

    val dStroke by animateFloatAsState(if (selectedSegmentIndex == 0) 22f else 14f, tween(350, easing = easing), label = "dStroke")
    val sStroke by animateFloatAsState(if (selectedSegmentIndex == 1) 22f else 14f, tween(350, easing = easing), label = "sStroke")
    val vStroke by animateFloatAsState(if (selectedSegmentIndex == 2) 22f else 14f, tween(350, easing = easing), label = "vStroke")
    val artStroke by animateFloatAsState(if (selectedSegmentIndex == 3) 22f else 14f, tween(350, easing = easing), label = "artStroke")
    val iStroke by animateFloatAsState(if (selectedSegmentIndex == 4) 22f else 14f, tween(350, easing = easing), label = "iStroke")
    val aStroke by animateFloatAsState(if (selectedSegmentIndex == 5) 22f else 14f, tween(350, easing = easing), label = "aStroke")

    var animationPlayed by remember { mutableStateOf(false) }
    val sweepProgress by animateFloatAsState(
        targetValue = if (animationPlayed) 1f else 0f,
        animationSpec = tween(durationMillis = 1500, easing = CubicBezierEasing(0.1f, 0.9f, 0.2f, 1.0f)),
        label = "sweepProgress",
    )
    val entryRotation by animateFloatAsState(
        targetValue = if (animationPlayed) 0f else -180f,
        animationSpec = tween(durationMillis = 1500, easing = CubicBezierEasing(0.1f, 0.9f, 0.2f, 1.0f)),
        label = "entryRotation",
    )

    LaunchedEffect(Unit) {
        animationPlayed = true
    }

    val infiniteTransition = rememberInfiniteTransition(label = "pieRotation")
    val idleRotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 40000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "idleRotation",
    )

    val rotationAngle = entryRotation + idleRotationAngle

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val errorColor = MaterialTheme.colorScheme.error
    val outlineVariantColor = MaterialTheme.colorScheme.outlineVariant
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface

    val centerText = when (selectedSegmentIndex) {
        0 -> stringResource(R.string.downloaded_songs)
        1 -> stringResource(R.string.song_cache)
        2 -> stringResource(R.string.music_video_cache)
        3 -> stringResource(R.string.animated_artwork_cache)
        4 -> stringResource(R.string.image_cache)
        5 -> stringResource(R.string.update_files)
        else -> stringResource(R.string.storage_used)
    }
    val centerValue = when (selectedSegmentIndex) {
        0 -> formatStorageSize(downloadSize)
        1 -> formatStorageSize(songCacheSize)
        2 -> formatStorageSize(videoCacheSize)
        3 -> formatStorageSize(animatedArtworkCacheSize)
        4 -> formatStorageSize(imageCacheSize)
        5 -> formatStorageSize(apkCacheSize)
        else -> formatStorageSize(total)
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(rotationAngle, dWeight, sWeight, vWeight, artWeight, iWeight, aWeight) {
                    detectTapGestures { offset ->
                        val centerX = size.width / 2f
                        val centerY = size.height / 2f
                        val x = offset.x
                        val y = offset.y

                        val distance = sqrt((x - centerX) * (x - centerX) + (y - centerY) * (y - centerY))
                        val outerRadius = size.width / 2f
                        val innerRadius = outerRadius - 40.dp.toPx()

                        if (distance in innerRadius..outerRadius) {
                            val rawAngle = Math.toDegrees(atan2((y - centerY).toDouble(), (x - centerX).toDouble())).toFloat()
                            val angle = (rawAngle + 360f) % 360f
                            val adjustedAngle = (angle - rotationAngle % 360f + 360f) % 360f

                            val totalW = dWeight + sWeight + vWeight + artWeight + iWeight + aWeight
                            if (totalW > 0f) {
                                val activeSegments = listOf(
                                    0 to dWeight,
                                    1 to sWeight,
                                    2 to vWeight,
                                    3 to artWeight,
                                    4 to iWeight,
                                    5 to aWeight,
                                ).filter { it.second > 0f }

                                val numSegments = activeSegments.size
                                val gapAngle = if (numSegments > 1) 12f else 0f
                                val availableSweep = 360f - (numSegments * gapAngle)

                                var currentAngle = 0f
                                var clickedIndex = -1

                                for (segment in activeSegments) {
                                    val sweep = (segment.second / totalW) * availableSweep
                                    val start = currentAngle + (gapAngle / 2f)
                                    val end = start + sweep
                                    if (adjustedAngle in start..end) {
                                        clickedIndex = segment.first
                                        break
                                    }
                                    currentAngle += sweep + gapAngle
                                }

                                selectedSegmentIndex = if (selectedSegmentIndex == clickedIndex) -1 else clickedIndex
                            }
                        } else {
                            selectedSegmentIndex = -1
                        }
                    }
                },
        ) {
            val totalW = dWeight + sWeight + vWeight + artWeight + iWeight + aWeight

            if (totalW == 0f) {
                drawArc(
                    color = outlineVariantColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round),
                )
            } else {
                val activeSegments = listOf(
                    Triple(primaryColor, dWeight, dStroke),
                    Triple(secondaryColor, sWeight, sStroke),
                    Triple(videoAccentColor, vWeight, vStroke),
                    Triple(animatedArtworkAccentColor, artWeight, artStroke),
                    Triple(tertiaryColor, iWeight, iStroke),
                    Triple(errorColor, aWeight, aStroke),
                ).filter { it.second > 0f }

                val numSegments = activeSegments.size
                val gapAngle = if (numSegments > 1) 12f else 0f
                val availableSweep = 360f - (numSegments * gapAngle)

                var currentAngle = rotationAngle

                activeSegments.forEach { (color, weight, strokeWidth) ->
                    val sweepAngle = (weight / totalW) * availableSweep * sweepProgress
                    val drawStartAngle = currentAngle + (gapAngle / 2f)

                    drawArc(
                        color = color,
                        startAngle = drawStartAngle,
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        style = Stroke(width = strokeWidth.dp.toPx(), cap = StrokeCap.Round),
                    )

                    currentAngle += sweepAngle + gapAngle
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp),
        ) {
            Text(
                text = centerText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = centerValue,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = when (selectedSegmentIndex) {
                    0 -> primaryColor
                    1 -> secondaryColor
                    2 -> videoAccentColor
                    3 -> animatedArtworkAccentColor
                    4 -> tertiaryColor
                    5 -> errorColor
                    else -> onSurfaceColor
                },
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun LegendRow(
    label: String,
    countLabel: String,
    size: Long,
    color: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(color),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "($countLabel)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = formatStorageSize(size),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Icon(
                painter = painterResource(R.drawable.chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}