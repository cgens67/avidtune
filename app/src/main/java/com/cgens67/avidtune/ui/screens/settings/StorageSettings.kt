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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.media3.exoplayer.offline.Download
import androidx.navigation.NavController
import coil.annotation.ExperimentalCoilApi
import coil.compose.AsyncImage
import coil.imageLoader
import com.cgens67.avidtune.LocalAudioExportManager
import com.cgens67.avidtune.LocalDownloadUtil
import com.cgens67.avidtune.LocalPlayerAwareWindowInsets
import com.cgens67.avidtune.LocalPlayerConnection
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.MaxImageCacheSizeKey
import com.cgens67.avidtune.constants.MaxSongCacheSizeKey
import com.cgens67.avidtune.constants.ThumbnailCornerRadius
import com.cgens67.avidtune.db.entities.Song
import com.cgens67.avidtune.extensions.reversed
import com.cgens67.avidtune.extensions.tryOrNull
import com.cgens67.avidtune.ui.component.IconButton as AppIconButton
import com.cgens67.avidtune.ui.component.ListPreference
import com.cgens67.avidtune.ui.component.LocalHighlightedSettingKey
import com.cgens67.avidtune.ui.component.SortHeader
import com.cgens67.avidtune.ui.component.highlightSetting
import com.cgens67.avidtune.ui.utils.backToMain
import com.cgens67.avidtune.utils.rememberPreference
import com.cgens67.avidtune.viewmodels.HistoryViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.Collator
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.sqrt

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
        defaultValue = -1,
    )

    var imageCacheSize by remember { mutableLongStateOf(imageDiskCache?.size ?: 0L) }
    var playerCacheSize by remember { mutableLongStateOf(tryOrNull { playerCache.cacheSpace } ?: 0L) }
    var downloadCacheSize by remember { mutableLongStateOf(tryOrNull { downloadCache.cacheSpace } ?: 0L) }
    var apkCacheSize by remember { mutableLongStateOf(0L) }

    var showCachedSongsSheet by remember { mutableStateOf(false) }

    LaunchedEffect(imageDiskCache) {
        while (isActive) {
            imageCacheSize = imageDiskCache?.size ?: 0L
            delay(500)
        }
    }
    LaunchedEffect(playerCache) {
        while (isActive) {
            playerCacheSize = tryOrNull { playerCache.cacheSpace } ?: 0L
            delay(500)
        }
    }
    LaunchedEffect(downloadCache) {
        while (isActive) {
            downloadCacheSize = tryOrNull { downloadCache.cacheSpace } ?: 0L
            delay(500)
        }
    }
    LaunchedEffect(Unit) {
        while (isActive) {
            val downloadDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            apkCacheSize = downloadDir?.listFiles { file -> file.extension == "apk" }?.sumOf { it.length() } ?: 0L
            delay(500)
        }
    }

    val totalUsedBytes = downloadCacheSize + playerCacheSize + imageCacheSize + apkCacheSize

    CompositionLocalProvider(LocalHighlightedSettingKey provides highlightKey) {
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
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
                playerCacheSize = playerCacheSize,
                imageCacheSize = imageCacheSize,
                apkCacheSize = apkCacheSize,
            )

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
                icon = R.drawable.download,
                usedSize = downloadCacheSize,
                maxSize = null,
                accentColor = MaterialTheme.colorScheme.primary,
                testTagPrefix = "storage_downloads",
                onClearClick = {
                    coroutineScope.launch(Dispatchers.IO) {
                        try {
                            downloadCache.keys.toList().forEach { key ->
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
                icon = R.drawable.music_note,
                usedSize = playerCacheSize,
                maxSize = if (maxSongCacheSize == -1) -1L else maxSongCacheSize * 1024L * 1024L,
                accentColor = MaterialTheme.colorScheme.secondary,
                testTagPrefix = "storage_song_cache",
                onManageClick = { showCachedSongsSheet = true },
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
                        title = { Text(stringResource(R.string.max_cache_size)) },
                        selectedValue = maxSongCacheSize,
                        values = listOf(-1, 128, 256, 512, 1024, 2048, 4096, 8192),
                        valueText = {
                            if (it == -1) stringResource(R.string.unlimited)
                            else formatStorageSize(it * 1024L * 1024L)
                        },
                        onValueSelected = onMaxSongCacheSizeChange,
                    )
                },
            )

            ExpressiveStorageCategoryCard(
                modifier = Modifier.highlightSetting("image_cache", cornerRadius = 28.dp),
                title = stringResource(R.string.image_cache),
                icon = R.drawable.image,
                usedSize = imageCacheSize,
                maxSize = if (maxImageCacheSize == -1) -1L else maxImageCacheSize * 1024L * 1024L,
                accentColor = MaterialTheme.colorScheme.tertiary,
                testTagPrefix = "storage_image_cache",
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
                        title = { Text(stringResource(R.string.max_cache_size)) },
                        selectedValue = maxImageCacheSize,
                        values = listOf(-1, 128, 256, 512, 1024, 2048, 4096, 8192),
                        valueText = {
                            if (it == -1) stringResource(R.string.unlimited)
                            else formatStorageSize(it * 1024L * 1024L)
                        },
                        onValueSelected = onMaxImageCacheSizeChange,
                    )
                },
            )

            ExpressiveStorageCategoryCard(
                modifier = Modifier.highlightSetting("update_files", cornerRadius = 28.dp),
                title = stringResource(R.string.update_files),
                icon = R.drawable.update,
                usedSize = apkCacheSize,
                maxSize = null,
                accentColor = MaterialTheme.colorScheme.error,
                testTagPrefix = "storage_update_files",
                onClearClick = {
                    coroutineScope.launch(Dispatchers.IO) {
                        try {
                            val downloadDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                            downloadDir?.listFiles { file -> file.extension == "apk" }?.forEach { it.delete() }
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                },
            )
        }
        }
    }

    if (showCachedSongsSheet) {
        CachedSongsBottomSheet(
            playerCache = playerCache,
            viewModel = viewModel,
            onDismiss = { showCachedSongsSheet = false },
        )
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
        targetValue = if (isPressed) 18.dp else 28.dp,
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
    val ctaCorner by animateDpAsState(
        targetValue = if (isPressed) 10.dp else 20.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "ongoingEntryCtaCorner",
    )
    val ctaScale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "ongoingEntryCtaScale",
    )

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
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(15.dp))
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
                        modifier = Modifier.size(24.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.ongoing_downloads),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = contentColor,
                    )
                    Text(
                        text = if (hasOngoing) {
                            stringResource(R.string.ongoing_downloads_active_count, activeCount, pausedCount)
                        } else {
                            stringResource(R.string.ongoing_downloads_subtitle)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor.copy(alpha = 0.8f),
                    )
                }

                Surface(
                    shape = RoundedCornerShape(ctaCorner),
                    color = if (hasOngoing) MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                    else MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.graphicsLayer {
                        scaleX = ctaScale
                        scaleY = ctaScale
                    },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.view_ongoing_downloads),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            painter = painterResource(R.drawable.chevron_right),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(16.dp),
                        )
                    }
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
    playerCacheSize: Long,
    imageCacheSize: Long,
    apkCacheSize: Long,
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
                        imageCacheSize = imageCacheSize,
                        apkCacheSize = apkCacheSize,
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
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LegendRow(
                        label = stringResource(R.string.downloaded_songs),
                        size = downloadCacheSize,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    LegendRow(
                        label = stringResource(R.string.song_cache),
                        size = playerCacheSize,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    LegendRow(
                        label = stringResource(R.string.image_cache),
                        size = imageCacheSize,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    LegendRow(
                        label = stringResource(R.string.update_files),
                        size = apkCacheSize,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpressiveStorageCategoryCard(
    title: String,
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
            verticalArrangement = Arrangement.spacedBy(14.dp),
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
                        text = if (hasFiniteLimit) {
                            stringResource(R.string.limit_info, formatStorageSize(usedSize), formatStorageSize(maxSize!!))
                        } else {
                            formatStorageSize(usedSize)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = 0.12f),
                ) {
                    Text(
                        text = formatStorageSize(usedSize),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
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
                            painter = painterResource(R.drawable.settings),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.manage),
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
                            CircleShape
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
    imageCacheSize: Long,
    apkCacheSize: Long,
    modifier: Modifier = Modifier,
) {
    var selectedSegmentIndex by remember { mutableStateOf(-1) }

    val total = downloadSize + songCacheSize + imageCacheSize + apkCacheSize
    val dTarget = if (total > 0L) downloadSize.toFloat() / total else 0f
    val sTarget = if (total > 0L) songCacheSize.toFloat() / total else 0f
    val iTarget = if (total > 0L) imageCacheSize.toFloat() / total else 0f
    val aTarget = if (total > 0L) apkCacheSize.toFloat() / total else 0f

    val dWeight by animateFloatAsState(
        targetValue = dTarget,
        animationSpec = tween(1200, easing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1.0f)),
        label = "dWeight",
    )
    val sWeight by animateFloatAsState(
        targetValue = sTarget,
        animationSpec = tween(1200, easing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1.0f)),
        label = "sWeight",
    )
    val iWeight by animateFloatAsState(
        targetValue = iTarget,
        animationSpec = tween(1200, easing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1.0f)),
        label = "iWeight",
    )
    val aWeight by animateFloatAsState(
        targetValue = aTarget,
        animationSpec = tween(1200, easing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1.0f)),
        label = "aWeight",
    )

    val dStroke by animateFloatAsState(
        targetValue = if (selectedSegmentIndex == 0) 22f else 14f,
        animationSpec = tween(350, easing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1.0f)),
        label = "dStroke",
    )
    val sStroke by animateFloatAsState(
        targetValue = if (selectedSegmentIndex == 1) 22f else 14f,
        animationSpec = tween(350, easing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1.0f)),
        label = "sStroke",
    )
    val iStroke by animateFloatAsState(
        targetValue = if (selectedSegmentIndex == 2) 22f else 14f,
        animationSpec = tween(350, easing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1.0f)),
        label = "iStroke",
    )
    val aStroke by animateFloatAsState(
        targetValue = if (selectedSegmentIndex == 3) 22f else 14f,
        animationSpec = tween(350, easing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1.0f)),
        label = "aStroke",
    )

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
    val quaternaryColor = MaterialTheme.colorScheme.error
    val outlineVariantColor = MaterialTheme.colorScheme.outlineVariant
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface

    val centerText = when (selectedSegmentIndex) {
        0 -> stringResource(R.string.downloaded_songs)
        1 -> stringResource(R.string.song_cache)
        2 -> stringResource(R.string.image_cache)
        3 -> stringResource(R.string.update_files)
        else -> stringResource(R.string.storage_used)
    }
    val centerValue = when (selectedSegmentIndex) {
        0 -> formatStorageSize(downloadSize)
        1 -> formatStorageSize(songCacheSize)
        2 -> formatStorageSize(imageCacheSize)
        3 -> formatStorageSize(apkCacheSize)
        else -> formatStorageSize(total)
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(rotationAngle, dWeight, sWeight, iWeight, aWeight) {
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

                            val totalW = dWeight + sWeight + iWeight + aWeight
                            if (totalW > 0f) {
                                val activeSegments = listOf(
                                    Triple(0, dWeight, dStroke),
                                    Triple(1, sWeight, sStroke),
                                    Triple(2, iWeight, iStroke),
                                    Triple(3, aWeight, aStroke),
                                ).filter { it.second > 0f }

                                val numSegments = activeSegments.size
                                val gapAngle = if (numSegments > 1) 14f else 0f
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
            val totalW = dWeight + sWeight + iWeight + aWeight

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
                    Triple(tertiaryColor, iWeight, iStroke),
                    Triple(quaternaryColor, aWeight, aStroke),
                ).filter { it.second > 0f }

                val numSegments = activeSegments.size
                val gapAngle = if (numSegments > 1) 14f else 0f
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
                    2 -> tertiaryColor
                    3 -> quaternaryColor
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
    size: Long,
    color: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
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
            )
        }
        Text(
            text = formatStorageSize(size),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private enum class StorageCacheSortType {
    TIME_ENTERED,
    ARTIST,
    ALBUM,
    NAME,
    SIZE,
}

@Composable
private fun CachedSongsBottomSheet(
    playerCache: androidx.media3.datasource.cache.Cache,
    viewModel: HistoryViewModel,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset = Offset(0f, available.y)
        }
    }
    val coroutineScope = rememberCoroutineScope()

    var sortType by remember { mutableStateOf(StorageCacheSortType.TIME_ENTERED) }
    var sortDescending by remember { mutableStateOf(true) }
    var refreshTrigger by remember { mutableIntStateOf(0) }
    var clearedAll by remember { mutableStateOf(false) }

    val cacheMetaMap by produceState<Map<String, Pair<Long, Long>>>(
        initialValue = emptyMap(),
        key1 = playerCache,
        key2 = refreshTrigger,
    ) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                playerCache.keys.mapNotNull { key ->
                    val id = key.toString()
                    val size = tryOrNull {
                        playerCache.getCachedBytes(id, 0, Long.MAX_VALUE)
                    } ?: 0L
                    if (size > 0L) {
                        val lastTouch = tryOrNull {
                            playerCache.getCachedSpans(id).maxOfOrNull { it.lastTouchTimestamp }
                        } ?: 0L
                        id to (size to lastTouch)
                    } else null
                }.toMap()
            }.getOrDefault(emptyMap())
        }
    }

    val dbSongs by remember(cacheMetaMap) {
        val ids = cacheMetaMap.keys.toList()
        if (ids.isEmpty()) {
            flowOf(emptyList())
        } else {
            val chunks = ids.chunked(500)
            if (chunks.size == 1) {
                viewModel.database.songsByIds(chunks.first())
            } else {
                combine(chunks.map { viewModel.database.songsByIds(it) }) { lists ->
                    lists.flatMap { it }
                }
            }
        }
    }.collectAsState(initial = emptyList())

    val displayedSongs = remember(dbSongs, cacheMetaMap, sortType, sortDescending, clearedAll) {
        if (clearedAll) return@remember emptyList()
        val collator = Collator.getInstance(Locale.getDefault()).apply {
            strength = Collator.PRIMARY
        }
        val items = dbSongs.mapNotNull { song ->
            val meta = cacheMetaMap[song.id] ?: return@mapNotNull null
            CachedSongInfo(song = song, size = meta.first, enteredAt = meta.second)
        }
        when (sortType) {
            StorageCacheSortType.TIME_ENTERED ->
                items.sortedWith(
                    compareBy<CachedSongInfo> { it.enteredAt }
                        .thenBy(collator) { it.song.song.title }
                        .thenBy { it.song.id }
                ).reversed(sortDescending)

            StorageCacheSortType.NAME ->
                items.sortedWith(
                    compareBy<CachedSongInfo, String>(collator) { it.song.song.title }
                        .thenBy(collator) { it.song.artists.joinToString(", ") { a -> a.name } }
                        .thenBy { it.song.id }
                ).reversed(sortDescending)

            StorageCacheSortType.ARTIST ->
                items.sortedWith(
                    compareBy<CachedSongInfo, String>(collator) { it.song.artists.joinToString(", ") { a -> a.name } }
                        .thenBy(collator) { it.song.album?.title ?: it.song.song.albumName.orEmpty() }
                        .thenBy(collator) { it.song.song.title }
                        .thenBy { it.song.id }
                ).reversed(sortDescending)

            StorageCacheSortType.ALBUM -> {
                val withAlbum = items.filter { !(it.song.album?.title ?: it.song.song.albumName).isNullOrBlank() }
                    .sortedWith(
                        compareBy<CachedSongInfo, String>(collator) { it.song.album?.title ?: it.song.song.albumName.orEmpty() }
                            .thenBy(collator) { it.song.artists.joinToString(", ") { a -> a.name } }
                            .thenBy(collator) { it.song.song.title }
                            .thenBy { it.song.id }
                    )
                    .reversed(sortDescending)
                val withoutAlbum = items.filter { (it.song.album?.title ?: it.song.song.albumName).isNullOrBlank() }
                    .sortedWith(
                        compareBy<CachedSongInfo, String>(collator) { it.song.artists.joinToString(", ") { a -> a.name } }
                            .thenBy(collator) { it.song.song.title }
                            .thenBy { it.song.id }
                    )
                    .reversed(sortDescending)
                withAlbum + withoutAlbum
            }

            StorageCacheSortType.SIZE ->
                items.sortedWith(
                    compareBy<CachedSongInfo> { it.size }
                        .thenBy(collator) { it.song.song.title }
                        .thenBy { it.song.id }
                ).reversed(sortDescending)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .width(32.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)),
                )
            }
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.cached_playlist),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = pluralStringResource(
                            R.plurals.n_song,
                            displayedSongs.size,
                            displayedSongs.size,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (displayedSongs.isNotEmpty()) {
                    FilledTonalIconButton(
                        onClick = {
                            coroutineScope.launch(Dispatchers.IO) {
                                try {
                                    playerCache.keys.toList().forEach { key ->
                                        tryOrNull { playerCache.removeResource(key) }
                                    }
                                    withContext(Dispatchers.Main) {
                                        clearedAll = true
                                        refreshTrigger++
                                    }
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            }
                        },
                        shapes = IconButtonDefaults.shapes(),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.75f),
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        ),
                        modifier = Modifier.testTag("clear_all_cached_songs_button"),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.delete),
                            contentDescription = stringResource(R.string.clear_all_downloads),
                        )
                    }
                }
            }

            if (displayedSongs.isNotEmpty()) {
                SortHeader(
                    sortType = sortType,
                    sortDescending = sortDescending,
                    onSortTypeChange = { sortType = it },
                    onSortDescendingChange = { sortDescending = it },
                    sortTypeText = { type ->
                        when (type) {
                            StorageCacheSortType.TIME_ENTERED -> R.string.sort_by_time_entered
                            StorageCacheSortType.ARTIST -> R.string.sort_by_artist
                            StorageCacheSortType.ALBUM -> R.string.sort_by_album
                            StorageCacheSortType.NAME -> R.string.sort_by_name
                            StorageCacheSortType.SIZE -> R.string.sort_by_size
                        }
                    },
                    modifier = Modifier
                        .padding(bottom = 8.dp)
                        .testTag("storage_cache_sort_header"),
                )
            } else {
                Spacer(modifier = Modifier.height(12.dp))
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .nestedScroll(nestedScrollConnection),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(displayedSongs, key = { it.song.id }) { songInfo ->
                    CachedSongItem(
                        songInfo = songInfo,
                        onDeleteClick = {
                            coroutineScope.launch(Dispatchers.IO) {
                                try {
                                    val keysToRemove = playerCache.keys.filter { key ->
                                        key.contains(songInfo.song.id)
                                    }

                                    keysToRemove.forEach { key ->
                                        tryOrNull { playerCache.removeResource(key) }
                                    }

                                    withContext(Dispatchers.Main) {
                                        refreshTrigger++
                                    }
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            }
                        },
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun CachedSongItem(
    songInfo: CachedSongInfo,
    onDeleteClick: () -> Unit,
) {
    val artistsText = songInfo.song.artists.joinToString(", ") { it.name }
    val albumTitle = songInfo.song.album?.title ?: songInfo.song.song.albumName
    val subtitleText = if (!albumTitle.isNullOrBlank()) {
        if (artistsText.isNotBlank()) "$artistsText • $albumTitle" else albumTitle
    } else {
        artistsText
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AsyncImage(
                model = songInfo.song.thumbnailUrl,
                contentDescription = null,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(ThumbnailCornerRadius)),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = songInfo.song.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitleText.isNotBlank()) {
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = formatStorageSize(songInfo.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                )
            }

            FilledTonalIconButton(
                onClick = onDeleteClick,
                shapes = IconButtonDefaults.shapes(),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                ),
            ) {
                Icon(
                    painter = painterResource(R.drawable.delete),
                    contentDescription = stringResource(R.string.clear_song_cache),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

private data class CachedSongInfo(
    val song: Song,
    val size: Long,
    val enteredAt: Long,
)

private fun formatStorageSize(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    var size = bytes.toDouble()
    var unitIndex = 0
    while (size >= 1024 && unitIndex < units.size - 1) {
        size /= 1024
        unitIndex++
    }

    return if (unitIndex == 0) {
        "$bytes B"
    } else {
        val formattedSize = String.format(java.util.Locale.US, "%.2f", size)
        val cleanSize = formattedSize.trimEnd('0').trimEnd('.')
        "$cleanSize ${units[unitIndex]}"
    }
}