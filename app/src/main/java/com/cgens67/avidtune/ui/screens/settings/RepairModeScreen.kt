@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)

package com.cgens67.avidtune.ui.screens.settings

import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.navigation.NavController
import com.cgens67.avidtune.LocalDatabase
import com.cgens67.avidtune.LocalDownloadUtil
import com.cgens67.avidtune.LocalPlayerAwareWindowInsets
import com.cgens67.avidtune.LocalPlayerConnection
import com.cgens67.avidtune.R
import com.cgens67.avidtune.rememberAppSystemBarsInsets
import com.cgens67.avidtune.ui.component.IconButton as AppIconButton
import com.cgens67.avidtune.ui.utils.backToMain
import com.cgens67.avidtune.utils.AudioCacheRepairMode
import com.cgens67.avidtune.utils.RepairModeManager
import com.cgens67.avidtune.utils.RepairOptions
import com.cgens67.avidtune.utils.RepairResult
import com.cgens67.avidtune.utils.RepairStepId
import com.cgens67.avidtune.utils.RepairStepState
import com.cgens67.avidtune.utils.RepairStepStatus
import com.cgens67.avidtune.utils.SavedRepairLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.text.NumberFormat
import java.util.Date
import java.util.Locale

private object RepairShapes {
    val HeroContainer: Dp = 32.dp
    val GroupOuter: Dp = 24.dp
    val RowInner: Dp = 4.dp
    val RowGap: Dp = 2.dp
    val LogBlock: Dp = 16.dp
    val ButtonPressed: Dp = 14.dp
    val PrimaryButtonHeight: Dp = 56.dp
}

private data class RepairInfoRow(
    @DrawableRes val iconRes: Int,
    @StringRes val labelRes: Int,
)

private val KeptSafeRows = listOf(
    RepairInfoRow(R.drawable.library_music, R.string.repair_mode_safe_library),
    RepairInfoRow(R.drawable.download, R.string.repair_mode_safe_downloads),
    RepairInfoRow(R.drawable.lyrics, R.string.repair_mode_safe_lyrics),
    RepairInfoRow(R.drawable.person, R.string.repair_mode_safe_account),
)

private sealed interface RepairScreenState {
    data object Ready : RepairScreenState
    data class Running(
        val steps: List<RepairStepState>,
        val progress: Float,
    ) : RepairScreenState
    data class Complete(
        val result: RepairResult,
    ) : RepairScreenState
}

@Composable
private fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    val appAnimationsDisabled = LocalAnimationsDisabled.current
    val systemScale = remember(context) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            )
        } catch (_: Exception) {
            1f
        }
    }
    return appAnimationsDisabled || systemScale == 0f
}

private fun segmentedShape(index: Int, count: Int): RoundedCornerShape {
    val outer = RepairShapes.GroupOuter
    val inner = RepairShapes.RowInner
    return when {
        count <= 1 -> RoundedCornerShape(outer)
        index == 0 -> RoundedCornerShape(
            topStart = outer,
            topEnd = outer,
            bottomStart = inner,
            bottomEnd = inner,
        )
        index == count - 1 -> RoundedCornerShape(
            topStart = inner,
            topEnd = inner,
            bottomStart = outer,
            bottomEnd = outer,
        )
        else -> RoundedCornerShape(inner)
    }
}

@Composable
fun RepairModeScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val context = LocalContext.current
    val database = LocalDatabase.current
    val downloadUtil = LocalDownloadUtil.current
    val service = LocalPlayerConnection.current?.service
    val playerCache = service?.playerCache ?: downloadUtil.playerCache
    val coroutineScope = rememberCoroutineScope()
    val reducedMotion = rememberReducedMotion()

    var screenState by remember { mutableStateOf<RepairScreenState>(RepairScreenState.Ready) }
    var repairOptions by remember { mutableStateOf(RepairOptions()) }
    var savedLogs by remember { mutableStateOf<List<SavedRepairLog>>(emptyList()) }
    var expandedLogName by remember { mutableStateOf<String?>(null) }
    var showClearAllDialog by remember { mutableStateOf(false) }

    val isRunning = screenState is RepairScreenState.Running
    val dateFormat = remember {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.getDefault())
    }
    val numberFormat = remember { NumberFormat.getIntegerInstance(Locale.getDefault()) }

    val refreshSavedLogs: (selectFirst: Boolean) -> Unit = { selectFirst ->
        coroutineScope.launch(Dispatchers.IO) {
            val loaded = RepairModeManager.listSavedLogs(context)
            withContext(Dispatchers.Main) {
                savedLogs = loaded
                if (selectFirst) {
                    expandedLogName = loaded.firstOrNull()?.fileName
                } else if (expandedLogName != null && loaded.none { it.fileName == expandedLogName }) {
                    expandedLogName = null
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        refreshSavedLogs(false)
    }

    BackHandler(enabled = isRunning) {
        // Keep active cache refresh uninterrupted until completion.
    }

    val startRepair: () -> Unit = {
        val optionsSnapshot = repairOptions
        if (optionsSnapshot.hasAnySelected) {
            screenState = RepairScreenState.Running(
                steps = RepairStepId.entries.map { RepairStepState(it) },
                progress = 0.05f,
            )
            coroutineScope.launch {
                val result = RepairModeManager.runRepair(
                    context = context,
                    service = service,
                    downloadUtil = downloadUtil,
                    playerCache = playerCache,
                    database = database,
                    options = optionsSnapshot,
                    onProgress = { steps, fraction ->
                        screenState = RepairScreenState.Running(
                            steps = steps,
                            progress = fraction,
                        )
                    },
                )
                refreshSavedLogs(true)
                screenState = RepairScreenState.Complete(result)
            }
        }
    }

    val onClearAllLogs: () -> Unit = {
        showClearAllDialog = false
        RepairModeManager.clearAllLogs(context)
        refreshSavedLogs(false)
    }

    val onDeleteLog: (SavedRepairLog) -> Unit = { log ->
        if (RepairModeManager.deleteLog(log)) {
            Toast.makeText(
                context,
                context.getString(R.string.repair_logs_deleted),
                Toast.LENGTH_SHORT,
            ).show()
            refreshSavedLogs(false)
        }
    }

    val appSystemBars = rememberAppSystemBarsInsets()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = appSystemBars,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.repair_mode),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    AppIconButton(
                        onClick = { if (!isRunning) navController.navigateUp() },
                        onLongClick = { if (!isRunning) navController.backToMain() },
                        enabled = !isRunning,
                        modifier = Modifier.testTag("repair_mode_back_button"),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.arrow_back),
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
                windowInsets = appSystemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                modifier = Modifier.clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)),
                scrollBehavior = scrollBehavior,
            )
        },
    ) { paddingValues ->
        val bottomPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding() + 28.dp
        val topPadding = paddingValues.calculateTopPadding() + 8.dp

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpandedLayout = maxWidth >= 840.dp

            if (isExpandedLayout) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .weight(0.56f)
                            .fillMaxHeight(),
                        contentPadding = PaddingValues(top = topPadding, bottom = bottomPadding),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        repairFlowContent(
                            state = screenState,
                            options = repairOptions,
                            reducedMotion = reducedMotion,
                            numberFormat = numberFormat,
                            onOptionsChange = { repairOptions = it },
                            onStartRepair = startRepair,
                            onDone = { navController.navigateUp() },
                        )
                    }

                    LazyColumn(
                        modifier = Modifier
                            .weight(0.44f)
                            .fillMaxHeight(),
                        contentPadding = PaddingValues(top = topPadding, bottom = bottomPadding),
                    ) {
                        repairLogsContent(
                            savedLogs = savedLogs,
                            expandedLogName = expandedLogName,
                            isRunning = isRunning,
                            reducedMotion = reducedMotion,
                            dateFormat = dateFormat,
                            onToggleExpand = { fileName ->
                                expandedLogName = if (expandedLogName == fileName) null else fileName
                            },
                            onRequestClearAll = { showClearAllDialog = true },
                            onDeleteLog = onDeleteLog,
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 640.dp),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = topPadding,
                            bottom = bottomPadding,
                        ),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        repairFlowContent(
                            state = screenState,
                            options = repairOptions,
                            reducedMotion = reducedMotion,
                            numberFormat = numberFormat,
                            onOptionsChange = { repairOptions = it },
                            onStartRepair = startRepair,
                            onDone = { navController.navigateUp() },
                        )

                        item(key = "logs_section_spacer") {
                            Spacer(modifier = Modifier.height(4.dp))
                        }

                        repairLogsContent(
                            savedLogs = savedLogs,
                            expandedLogName = expandedLogName,
                            isRunning = isRunning,
                            reducedMotion = reducedMotion,
                            dateFormat = dateFormat,
                            onToggleExpand = { fileName ->
                                expandedLogName = if (expandedLogName == fileName) null else fileName
                            },
                            onRequestClearAll = { showClearAllDialog = true },
                            onDeleteLog = onDeleteLog,
                        )
                    }
                }
            }
        }
    }

    if (showClearAllDialog) {
        ClearAllLogsConfirmDialog(
            count = savedLogs.size,
            onDismiss = { showClearAllDialog = false },
            onConfirm = onClearAllLogs,
        )
    }
}

private fun LazyListScope.repairFlowContent(
    state: RepairScreenState,
    options: RepairOptions,
    reducedMotion: Boolean,
    numberFormat: NumberFormat,
    onOptionsChange: (RepairOptions) -> Unit,
    onStartRepair: () -> Unit,
    onDone: () -> Unit,
) {
    item(key = "repair_state_stage") {
        val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
        val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntOffset>()

        AnimatedContent(
            targetState = state,
            contentKey = { it::class },
            transitionSpec = {
                if (reducedMotion) {
                    fadeIn(snap()) togetherWith fadeOut(snap())
                } else {
                    (fadeIn(effectsSpec) + slideInVertically(spatialSpec) { it / 16 }) togetherWith
                        fadeOut(effectsSpec)
                }
            },
            label = "repairModeStage",
        ) { current ->
            when (current) {
                is RepairScreenState.Ready -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        ReadyHeroSection(
                            options = options,
                            onStartRepair = onStartRepair,
                        )

                        SelectableRefreshGroup(
                            options = options,
                            reducedMotion = reducedMotion,
                            onOptionsChange = onOptionsChange,
                        )

                        SegmentedInfoGroup(
                            title = stringResource(R.string.repair_mode_kept_safe),
                            headerShape = MaterialShapes.Clover4Leaf.toShape(),
                            headerIconRes = R.drawable.check_circle,
                            iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            iconTintColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            rows = KeptSafeRows,
                        )
                    }
                }

                is RepairScreenState.Running -> {
                    RunningStatusSection(
                        steps = current.steps,
                        progress = current.progress,
                        reducedMotion = reducedMotion,
                        numberFormat = numberFormat,
                    )
                }

                is RepairScreenState.Complete -> {
                    CompleteStatusSection(
                        result = current.result,
                        numberFormat = numberFormat,
                        onRunAgain = onStartRepair,
                        onDone = onDone,
                    )
                }
            }
        }
    }
}

@Composable
private fun ReadyHeroSection(
    options: RepairOptions,
    onStartRepair: () -> Unit,
) {
    val cookie9 = MaterialShapes.Cookie9Sided.toShape()

    // Uses surfaceContainerHigh so it remains clearly elevated even in Pure Black AMOLED mode.
    Surface(
        shape = RoundedCornerShape(RepairShapes.HeroContainer),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(cookie9)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.sync),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(40.dp),
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.repair_mode_hero_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = stringResource(R.string.repair_mode_desc),
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.schedule),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.repair_mode_duration_note),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            Button(
                onClick = onStartRepair,
                enabled = options.hasAnySelected,
                shapes = ButtonDefaults.shapes(
                    shape = CircleShape,
                    pressedShape = RoundedCornerShape(RepairShapes.ButtonPressed),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = RepairShapes.PrimaryButtonHeight)
                    .testTag("repair_mode_start_button"),
            ) {
                Icon(
                    painter = painterResource(R.drawable.sync),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.repair_mode_start),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            if (!options.hasAnySelected) {
                Text(
                    text = stringResource(R.string.repair_mode_select_one_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun SelectableRefreshGroup(
    options: RepairOptions,
    reducedMotion: Boolean,
    onOptionsChange: (RepairOptions) -> Unit,
) {
    val totalCount = 5
    val allSelected = options.selectedCount == totalCount
    val sizeSpec = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntSize>()
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(MaterialShapes.Cookie4Sided.toShape())
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.cached),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Column {
                    Text(
                        text = stringResource(R.string.repair_mode_will_refresh),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    AnimatedContent(
                        targetState = options.selectedCount,
                        transitionSpec = {
                            if (reducedMotion) {
                                fadeIn(snap()) togetherWith fadeOut(snap())
                            } else {
                                fadeIn(effectsSpec) togetherWith fadeOut(effectsSpec)
                            }
                        },
                        label = "repairSelectedCount",
                    ) { count ->
                        Text(
                            text = stringResource(
                                R.string.repair_mode_selected_count,
                                count,
                                totalCount,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            val fastSpatialSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
            AnimatedVisibility(
                visible = !allSelected,
                enter = if (reducedMotion) {
                    fadeIn(snap())
                } else {
                    fadeIn(effectsSpec) +
                        scaleIn(fastSpatialSpec, initialScale = 0.85f) +
                        expandHorizontally(sizeSpec, expandFrom = Alignment.End)
                },
                exit = if (reducedMotion) {
                    fadeOut(snap())
                } else {
                    fadeOut(effectsSpec) +
                        scaleOut(fastSpatialSpec, targetScale = 0.85f) +
                        shrinkHorizontally(sizeSpec, shrinkTowards = Alignment.End)
                },
            ) {
                TextButton(
                    onClick = {
                        onOptionsChange(
                            options.copy(
                                resetStreamUrls = true,
                                clearAudioCache = true,
                                refreshFormatData = true,
                                clearImageAndArtworkCache = true,
                                clearTempCaches = true,
                            ),
                        )
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("repair_mode_select_all_button"),
                ) {
                    Text(
                        text = stringResource(R.string.repair_mode_select_all),
                        maxLines = 1,
                    )
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(RepairShapes.RowGap),
        ) {
            SelectableRepairOptionRow(
                iconRes = R.drawable.link,
                title = stringResource(R.string.repair_mode_refresh_urls),
                subtitle = stringResource(R.string.repair_mode_refresh_urls_desc),
                checked = options.resetStreamUrls,
                shape = segmentedShape(0, totalCount),
                testTag = "repair_option_urls",
                onCheckedChange = { onOptionsChange(options.copy(resetStreamUrls = it)) },
            )

            SelectableRepairOptionRow(
                iconRes = R.drawable.music_note,
                title = stringResource(R.string.repair_mode_refresh_chunks),
                subtitle = stringResource(R.string.repair_mode_refresh_chunks_desc),
                checked = options.clearAudioCache,
                shape = segmentedShape(1, totalCount),
                testTag = "repair_option_audio_cache",
                onCheckedChange = { onOptionsChange(options.copy(clearAudioCache = it)) },
                expandedContent = {
                    AnimatedVisibility(
                        visible = options.clearAudioCache,
                        enter = if (reducedMotion) fadeIn(snap()) else fadeIn(effectsSpec) + expandVertically(sizeSpec),
                        exit = if (reducedMotion) fadeOut(snap()) else fadeOut(effectsSpec) + shrinkVertically(sizeSpec),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant,
                                thickness = 0.5.dp,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                            ) {
                                val brokenSelected = options.audioCacheMode == AudioCacheRepairMode.BROKEN_ONLY
                                ToggleButton(
                                    checked = brokenSelected,
                                    onCheckedChange = {
                                        onOptionsChange(options.copy(audioCacheMode = AudioCacheRepairMode.BROKEN_ONLY))
                                    },
                                    shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                                    colors = ToggleButtonDefaults.colors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("repair_audio_mode_broken"),
                                ) {
                                    Text(
                                        text = stringResource(R.string.repair_mode_audio_mode_broken),
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                ToggleButton(
                                    checked = !brokenSelected,
                                    onCheckedChange = {
                                        onOptionsChange(options.copy(audioCacheMode = AudioCacheRepairMode.ALL_TEMPORARY))
                                    },
                                    shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
                                    colors = ToggleButtonDefaults.colors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("repair_audio_mode_all"),
                                ) {
                                    Text(
                                        text = stringResource(R.string.repair_mode_audio_mode_all),
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Text(
                                text = stringResource(
                                    if (options.audioCacheMode == AudioCacheRepairMode.BROKEN_ONLY) {
                                        R.string.repair_mode_audio_mode_broken_hint
                                    } else {
                                        R.string.repair_mode_audio_mode_all_hint
                                    },
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
            )

            SelectableRepairOptionRow(
                iconRes = R.drawable.cached,
                title = stringResource(R.string.repair_mode_refresh_formats),
                subtitle = stringResource(R.string.repair_mode_refresh_formats_desc),
                checked = options.refreshFormatData,
                shape = segmentedShape(2, totalCount),
                testTag = "repair_option_formats",
                onCheckedChange = { onOptionsChange(options.copy(refreshFormatData = it)) },
            )

            SelectableRepairOptionRow(
                iconRes = R.drawable.image,
                title = stringResource(R.string.repair_mode_refresh_artwork),
                subtitle = stringResource(R.string.repair_mode_refresh_artwork_desc),
                checked = options.clearImageAndArtworkCache,
                shape = segmentedShape(3, totalCount),
                testTag = "repair_option_artwork",
                onCheckedChange = { onOptionsChange(options.copy(clearImageAndArtworkCache = it)) },
            )

            SelectableRepairOptionRow(
                iconRes = R.drawable.update,
                title = stringResource(R.string.repair_mode_refresh_temp),
                subtitle = stringResource(R.string.repair_mode_refresh_temp_desc),
                checked = options.clearTempCaches,
                shape = segmentedShape(4, totalCount),
                testTag = "repair_option_temp",
                onCheckedChange = { onOptionsChange(options.copy(clearTempCaches = it)) },
            )
        }
    }
}

@Composable
private fun SelectableRepairOptionRow(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
    checked: Boolean,
    shape: RoundedCornerShape,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit,
    expandedContent: (@Composable () -> Unit)? = null,
) {
    val iconContainer = if (checked) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val iconTint = if (checked) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val titleColor = if (checked) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .toggleable(
                        value = checked,
                        role = Role.Checkbox,
                        onValueChange = onCheckedChange,
                    )
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp)
                    .testTag(testTag),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(iconContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(19.dp),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (checked) FontWeight.Medium else FontWeight.Normal,
                        color = titleColor,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Checkbox(
                    checked = checked,
                    onCheckedChange = null,
                )
            }

            if (expandedContent != null) {
                expandedContent()
            }
        }
    }
}

@Composable
private fun SegmentedInfoGroup(
    title: String,
    headerShape: Shape,
    @DrawableRes headerIconRes: Int,
    iconContainerColor: Color,
    iconTintColor: Color,
    rows: List<RepairInfoRow>,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier
                .padding(start = 6.dp)
                .semantics { heading() },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(headerShape)
                    .background(iconContainerColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(headerIconRes),
                    contentDescription = null,
                    tint = iconTintColor,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(RepairShapes.RowGap),
        ) {
            rows.forEachIndexed { index, row ->
                Surface(
                    shape = segmentedShape(index, rows.size),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(iconContainerColor),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(row.iconRes),
                                contentDescription = null,
                                tint = iconTintColor,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Text(
                            text = stringResource(row.labelRes),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RunningStatusSection(
    steps: List<RepairStepState>,
    progress: Float,
    reducedMotion: Boolean,
    numberFormat: NumberFormat,
) {
    val completedCount = steps.count {
        it.status == RepairStepStatus.DONE ||
            it.status == RepairStepStatus.SKIPPED ||
            it.status == RepairStepStatus.WARNING
    }
    val currentStepNumber = (completedCount + 1).coerceAtMost(steps.size)
    val clampedProgress = progress.coerceIn(0.05f, 1f)
    val stepCounterText = stringResource(
        R.string.repair_mode_step_progress,
        currentStepNumber,
        steps.size,
    )
    val percentText = "${numberFormat.format((clampedProgress * 100).toInt())}%"

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(RepairShapes.HeroContainer),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { liveRegion = LiveRegionMode.Polite },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (reducedMotion) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(MaterialShapes.Cookie9Sided.toShape())
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.sync),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                } else {
                    ContainedLoadingIndicator(
                        modifier = Modifier.size(72.dp),
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        indicatorColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = percentText,
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(R.string.repair_mode_running_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = stringResource(R.string.repair_mode_running_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }

                if (reducedMotion) {
                    LinearProgressIndicator(
                        progress = { clampedProgress },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    LinearWavyProgressIndicator(
                        progress = { clampedProgress },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                ) {
                    Text(
                        text = stepCounterText,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(RepairShapes.RowGap),
        ) {
            steps.forEachIndexed { index, step ->
                RepairStepRow(
                    step = step,
                    shape = segmentedShape(index, steps.size),
                )
            }
        }
    }
}

@Composable
private fun RepairStepRow(
    step: RepairStepState,
    shape: RoundedCornerShape,
) {
    val labelRes = when (step.id) {
        RepairStepId.STREAM_PAUSE -> R.string.repair_mode_step_pause
        RepairStepId.STREAM_URLS -> R.string.repair_mode_step_urls
        RepairStepId.AUDIO_CHUNKS -> R.string.repair_mode_step_chunks
        RepairStepId.FORMAT_DATA -> R.string.repair_mode_step_formats
        RepairStepId.IMAGE_AND_MEDIA_CACHE -> R.string.repair_mode_step_media
        RepairStepId.SAVE_LOG_AND_RESTORE -> R.string.repair_mode_step_log
    }
    val statusText = stringResource(
        when (step.status) {
            RepairStepStatus.PENDING -> R.string.repair_mode_status_pending
            RepairStepStatus.RUNNING -> R.string.repair_mode_status_running
            RepairStepStatus.DONE -> R.string.repair_mode_status_done
            RepairStepStatus.SKIPPED -> R.string.repair_mode_status_skipped
            RepairStepStatus.WARNING -> R.string.repair_mode_status_warning
        },
    )

    val containerColor = when (step.status) {
        RepairStepStatus.RUNNING -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val titleColor = when (step.status) {
        RepairStepStatus.RUNNING -> MaterialTheme.colorScheme.onPrimaryContainer
        RepairStepStatus.PENDING, RepairStepStatus.SKIPPED -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.onSurface
    }
    val detailColor = when (step.status) {
        RepairStepStatus.RUNNING -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = shape,
        color = containerColor,
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                stateDescription = statusText
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier.size(28.dp),
                contentAlignment = Alignment.Center,
            ) {
                when (step.status) {
                    RepairStepStatus.PENDING -> {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.outlineVariant),
                        )
                    }
                    RepairStepStatus.SKIPPED -> {
                        Box(
                            modifier = Modifier
                                .width(12.dp)
                                .height(2.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.outline),
                        )
                    }
                    RepairStepStatus.RUNNING -> {
                        CircularProgressIndicator(
                            strokeWidth = 2.5.dp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    RepairStepStatus.DONE -> {
                        Icon(
                            painter = painterResource(R.drawable.check_circle),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    RepairStepStatus.WARNING -> {
                        Icon(
                            painter = painterResource(R.drawable.info),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(labelRes),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (step.status == RepairStepStatus.RUNNING) {
                        FontWeight.SemiBold
                    } else {
                        FontWeight.Normal
                    },
                    color = titleColor,
                )
                if (!step.detail.isNullOrBlank()) {
                    Text(
                        text = step.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = detailColor,
                    )
                }
            }

            if (step.status == RepairStepStatus.WARNING) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            } else if (step.status == RepairStepStatus.SKIPPED) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CompleteStatusSection(
    result: RepairResult,
    numberFormat: NumberFormat,
    onRunAgain: () -> Unit,
    onDone: () -> Unit,
) {
    val context = LocalContext.current
    val titleRes = if (result.hadWarnings) {
        R.string.repair_mode_done_title_warnings
    } else {
        R.string.repair_mode_done_title
    }
    val badgeShape = if (result.hadWarnings) {
        MaterialShapes.SoftBurst.toShape()
    } else {
        MaterialShapes.Cookie12Sided.toShape()
    }
    val badgeBg = if (result.hadWarnings) {
        MaterialTheme.colorScheme.tertiaryContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val badgeFg = if (result.hadWarnings) {
        MaterialTheme.colorScheme.onTertiaryContainer
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(RepairShapes.HeroContainer),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { liveRegion = LiveRegionMode.Polite },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(badgeShape)
                        .background(badgeBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(
                            if (result.hadWarnings) R.drawable.info else R.drawable.check_circle,
                        ),
                        contentDescription = null,
                        tint = badgeFg,
                        modifier = Modifier.size(38.dp),
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(titleRes),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = stringResource(R.string.repair_mode_done_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }

                // Single 2x2 expressive metric grid with thin dividers — spacious even at large font scale
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SummaryMetric(
                            label = stringResource(R.string.repair_mode_stat_freed),
                            value = formatStorageSize(result.bytesFreed),
                            modifier = Modifier.weight(1f),
                        )
                        VerticalDivider(
                            modifier = Modifier.height(36.dp),
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                        SummaryMetric(
                            label = stringResource(R.string.repair_mode_stat_time),
                            value = formatRepairDuration(result.durationMs),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SummaryMetric(
                            label = stringResource(R.string.repair_mode_stat_urls),
                            value = numberFormat.format(result.streamUrlsReset),
                            modifier = Modifier.weight(1f),
                        )
                        VerticalDivider(
                            modifier = Modifier.height(36.dp),
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                        if (result.options.clearAudioCache &&
                            result.options.audioCacheMode == AudioCacheRepairMode.BROKEN_ONLY &&
                            result.audioChunksKept > 0
                        ) {
                            SummaryMetric(
                                label = stringResource(R.string.repair_mode_stat_kept),
                                value = numberFormat.format(result.audioChunksKept),
                                modifier = Modifier.weight(1f),
                            )
                        } else {
                            SummaryMetric(
                                label = stringResource(R.string.repair_mode_stat_chunks),
                                value = numberFormat.format(result.audioChunksRemoved),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.description),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = result.savedLog?.let {
                            stringResource(R.string.repair_mode_saved_to, it.fileName)
                        } ?: stringResource(R.string.repair_mode_saved_fallback),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        ConnectedLogActionGroup(
            onCopy = { RepairModeManager.copyLogToClipboard(context, result.logText) },
            onShare = { RepairModeManager.shareLog(context, result.savedLog, result.logText) },
            onGitHub = { RepairModeManager.openGitHubIssue(context, result.logText) },
            copyTag = "repair_mode_copy_log_button",
            shareTag = "repair_mode_share_log_button",
            githubTag = "repair_mode_github_issue_button",
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(
                onClick = onRunAgain,
                shapes = ButtonDefaults.shapes(
                    shape = CircleShape,
                    pressedShape = RoundedCornerShape(RepairShapes.ButtonPressed),
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .testTag("repair_mode_run_again_button"),
            ) {
                Text(
                    text = stringResource(R.string.repair_mode_run_again),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Button(
                onClick = onDone,
                shapes = ButtonDefaults.shapes(
                    shape = CircleShape,
                    pressedShape = RoundedCornerShape(RepairShapes.ButtonPressed),
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .testTag("repair_mode_done_button"),
            ) {
                Text(
                    text = stringResource(R.string.done),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SummaryMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ConnectedLogActionGroup(
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onGitHub: () -> Unit,
    copyTag: String? = null,
    shareTag: String? = null,
    githubTag: String? = null,
    modifier: Modifier = Modifier,
) {
    val leadingShape = ButtonDefaults.shapes(
        shape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp, topEnd = 6.dp, bottomEnd = 6.dp),
        pressedShape = RoundedCornerShape(RepairShapes.ButtonPressed),
    )
    val middleShape = ButtonDefaults.shapes(
        shape = RoundedCornerShape(6.dp),
        pressedShape = RoundedCornerShape(RepairShapes.ButtonPressed),
    )
    val trailingShape = ButtonDefaults.shapes(
        shape = RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 24.dp, bottomEnd = 24.dp),
        pressedShape = RoundedCornerShape(RepairShapes.ButtonPressed),
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        FilledTonalButton(
            onClick = onCopy,
            shapes = leadingShape,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .then(if (copyTag != null) Modifier.testTag(copyTag) else Modifier),
        ) {
            Icon(
                painter = painterResource(R.drawable.content_copy),
                contentDescription = null,
                modifier = Modifier.size(17.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.copy),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        FilledTonalButton(
            onClick = onShare,
            shapes = middleShape,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .then(if (shareTag != null) Modifier.testTag(shareTag) else Modifier),
        ) {
            Icon(
                painter = painterResource(R.drawable.share),
                contentDescription = null,
                modifier = Modifier.size(17.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.share),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        FilledTonalButton(
            onClick = onGitHub,
            shapes = trailingShape,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .then(if (githubTag != null) Modifier.testTag(githubTag) else Modifier),
        ) {
            Icon(
                painter = painterResource(R.drawable.github),
                contentDescription = null,
                modifier = Modifier.size(17.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.repair_mode_github_short),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun LazyListScope.repairLogsContent(
    savedLogs: List<SavedRepairLog>,
    expandedLogName: String?,
    isRunning: Boolean,
    reducedMotion: Boolean,
    dateFormat: DateFormat,
    onToggleExpand: (String) -> Unit,
    onRequestClearAll: () -> Unit,
    onDeleteLog: (SavedRepairLog) -> Unit,
) {
    item(key = "repair_logs_header") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            ) {
                Text(
                    text = stringResource(R.string.repair_logs_sheet_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.repair_logs_sheet_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (savedLogs.isNotEmpty() && !isRunning) {
                TextButton(
                    onClick = onRequestClearAll,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("repair_logs_clear_all_button"),
                ) {
                    Text(
                        text = stringResource(R.string.repair_logs_clear_all),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }

    if (savedLogs.isEmpty()) {
        item(key = "repair_logs_empty") {
            Surface(
                shape = RoundedCornerShape(RepairShapes.HeroContainer),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(MaterialShapes.Clover4Leaf.toShape())
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.description),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    Text(
                        text = stringResource(R.string.repair_logs_empty),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = stringResource(R.string.repair_logs_empty_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    } else {
        itemsIndexed(
            items = savedLogs,
            key = { _, log -> log.fileName },
        ) { index, log ->
            val isExpanded = expandedLogName == log.fileName
            val logText = remember(log.fileName, isExpanded) {
                if (isExpanded) RepairModeManager.readLogText(log) else ""
            }

            if (index > 0) {
                Spacer(modifier = Modifier.height(RepairShapes.RowGap))
            }

            SavedRepairLogRow(
                log = log,
                isExpanded = isExpanded,
                logText = logText,
                shape = segmentedShape(index, savedLogs.size),
                reducedMotion = reducedMotion,
                dateFormat = dateFormat,
                onToggleExpand = { onToggleExpand(log.fileName) },
                onDelete = { onDeleteLog(log) },
            )
        }
    }
}

@Composable
private fun SavedRepairLogRow(
    log: SavedRepairLog,
    isExpanded: Boolean,
    logText: String,
    shape: RoundedCornerShape,
    reducedMotion: Boolean,
    dateFormat: DateFormat,
    onToggleExpand: () -> Unit,
    onDelete: () -> Unit,
) {
    val context = LocalContext.current
    val expandedLabel = stringResource(
        if (isExpanded) R.string.repair_mode_state_expanded else R.string.repair_mode_state_collapsed,
    )
    val toggleLabel = stringResource(
        if (isExpanded) R.string.repair_mode_hide_log else R.string.repair_mode_show_log,
    )
    val spatialSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val sizeSpec = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntSize>()
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = if (reducedMotion) snap() else spatialSpec,
        label = "repairLogChevron",
    )

    Surface(
        shape = shape,
        color = if (isExpanded) {
            MaterialTheme.colorScheme.surfaceContainerHighest
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = if (reducedMotion) snap() else sizeSpec,
            ),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .clickable(onClick = onToggleExpand)
                    .semantics { stateDescription = expandedLabel }
                    .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp)
                    .testTag("repair_log_expand_${log.fileName}"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = dateFormat.format(Date(log.timestampMs)),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${log.fileName} • ${formatStorageSize(log.sizeBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                IconButton(
                    onClick = {
                        val text = RepairModeManager.readLogText(log)
                        if (text.isNotBlank()) {
                            RepairModeManager.copyLogToClipboard(context, text)
                        }
                    },
                    modifier = Modifier.testTag("repair_log_quick_copy_${log.fileName}"),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.content_copy),
                        contentDescription = stringResource(R.string.repair_log_copy),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .semantics { contentDescription = toggleLabel },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.expand_more),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer { rotationZ = chevronRotation },
                    )
                }
            }

            AnimatedVisibility(
                visible = isExpanded && logText.isNotBlank(),
                enter = if (reducedMotion) fadeIn(snap()) else fadeIn(effectsSpec) + expandVertically(sizeSpec),
                exit = if (reducedMotion) fadeOut(snap()) else fadeOut(effectsSpec) + shrinkVertically(sizeSpec),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        thickness = 0.5.dp,
                    )

                    Surface(
                        shape = RoundedCornerShape(RepairShapes.LogBlock),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(RepairShapes.LogBlock),
                            ),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(12.dp),
                        ) {
                            Text(
                                text = logText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    lineHeight = 16.sp,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    ConnectedLogActionGroup(
                        onCopy = { RepairModeManager.copyLogToClipboard(context, logText) },
                        onShare = { RepairModeManager.shareLog(context, log, logText) },
                        onGitHub = { RepairModeManager.openGitHubIssue(context, logText) },
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("repair_log_delete_${log.fileName}"),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.delete),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.repair_logs_delete_log),
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClearAllLogsConfirmDialog(
    count: Int,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 400.dp),
            shape = RoundedCornerShape(32.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(MaterialShapes.Cookie4Sided.toShape())
                        .background(MaterialTheme.colorScheme.errorContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.delete),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(30.dp),
                    )
                }

                Spacer(Modifier.height(16.dp))

                Text(
                    text = stringResource(R.string.repair_logs_clear_confirm_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(10.dp))

                Text(
                    text = stringResource(R.string.repair_logs_clear_confirm_body, count),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(22.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                    ) {
                        Text(text = stringResource(R.string.cancel))
                    }

                    Button(
                        onClick = onConfirm,
                        shapes = ButtonDefaults.shapes(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("repair_logs_confirm_clear_button"),
                    ) {
                        Text(text = stringResource(R.string.repair_logs_clear_all))
                    }
                }
            }
        }
    }
}

private fun formatRepairDuration(durationMs: Long): String {
    return if (durationMs < 1000L) {
        String.format(Locale.getDefault(), "%d ms", durationMs)
    } else {
        String.format(Locale.getDefault(), "%.1f s", durationMs / 1000f)
    }
}
