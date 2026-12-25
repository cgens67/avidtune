@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalFoundationApi::class,
)

package com.cgens67.avidtune.ui.player

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.cgens67.avidtune.LocalDatabase
import com.cgens67.avidtune.LocalPlayerConnection
import com.cgens67.avidtune.R
import com.cgens67.avidtune.db.entities.LyricsEntity
import com.cgens67.avidtune.db.entities.LyricsEntity.Companion.LYRICS_NOT_FOUND
import com.cgens67.avidtune.di.LyricsHelperEntryPoint
import com.cgens67.avidtune.lyrics.LyricsEntry
import com.cgens67.avidtune.lyrics.LyricsUtils
import com.cgens67.avidtune.models.MediaMetadata
import com.cgens67.avidtune.rememberAppSystemBarsInsets
import com.cgens67.avidtune.ui.utils.fadingEdge
import com.cgens67.avidtune.ui.utils.resize
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber

private const val V4_INSTRUMENTAL_GAP_MS = 8_000L

private data class WaveParsedLyrics(
    val provider: String?,
    val offsetMs: Long,
    val isSynced: Boolean,
    val syncedLines: List<LyricsEntry>,
    val plainLines: List<String>,
)

@Composable
internal fun LyricsV4(
    mediaMetadata: MediaMetadata?,
    waveColors: WaveThemeColors,
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    isLive: Boolean,
    controlsEnabled: Boolean,
    onSeekTo: (Long) -> Unit,
    onTogglePlayPause: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onClose() }

    val context = LocalContext.current
    val database = LocalDatabase.current
    val playerConnection = LocalPlayerConnection.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val appSystemBarsInsets = rememberAppSystemBarsInsets()

    val songId = mediaMetadata?.id
    var lyricsCache by remember { mutableStateOf<Map<String, LyricsEntity>>(emptyMap()) }
    var currentLyricsEntity by remember(songId) { mutableStateOf(lyricsCache[songId]) }
    var isLoadingLyrics by remember(songId) { mutableStateOf(false) }

    val observedLyrics by (playerConnection?.currentLyrics?.collectAsState(initial = null)
        ?: remember { mutableStateOf<LyricsEntity?>(null) })
    val activeLyricsEntity = observedLyrics?.takeIf { it.id == songId } ?: currentLyricsEntity

    var scrubbedPosition by remember { mutableStateOf<Long?>(null) }
    val displayPos = scrubbedPosition ?: positionMs

    LaunchedEffect(songId) {
        val metadata = mediaMetadata ?: return@LaunchedEffect
        val id = songId ?: return@LaunchedEffect

        val cached = lyricsCache[id]
        if (cached != null) {
            currentLyricsEntity = cached
            val cachedText = cached.lyrics.trim()
            if (cachedText.isNotBlank() && cachedText != LYRICS_NOT_FOUND && cachedText.startsWith("[provider:")) {
                return@LaunchedEffect
            }
        }

        isLoadingLyrics = true
        withContext(Dispatchers.IO) {
            try {
                val existingLyrics = try {
                    database.getLyrics(id)
                } catch (_: Throwable) {
                    null
                }

                val dbSong = try {
                    database.song(id).firstOrNull()
                } catch (_: Throwable) {
                    null
                }

                val resolvedDuration = when {
                    metadata.duration > 10_000 -> metadata.duration / 1000
                    metadata.duration > 0 -> metadata.duration
                    dbSong != null && dbSong.song.duration > 0 -> dbSong.song.duration
                    else -> {
                        val playerSec = ((playerConnection?.player?.duration ?: 0L) / 1000L).toInt()
                        if (playerSec > 0) playerSec else -1
                    }
                }

                val resolvedArtists = when {
                    metadata.artists.isNotEmpty() && metadata.artists.any { it.name.isNotBlank() } -> metadata.artists
                    dbSong != null && dbSong.artists.isNotEmpty() -> dbSong.artists.map {
                        MediaMetadata.Artist(it.id, it.name)
                    }
                    else -> metadata.artists
                }

                val resolvedMetadata = metadata.copy(
                    artists = resolvedArtists,
                    duration = resolvedDuration,
                )

                val existingText = existingLyrics?.lyrics?.trim().orEmpty()
                if (existingLyrics != null && existingText.isNotBlank() && existingText != LYRICS_NOT_FOUND) {
                    withContext(Dispatchers.Main) {
                        currentLyricsEntity = existingLyrics
                        lyricsCache = lyricsCache + (id to existingLyrics)
                    }

                    if (!existingText.startsWith("[provider:")) {
                        try {
                            val entryPoint = EntryPointAccessors.fromApplication(
                                context.applicationContext,
                                LyricsHelperEntryPoint::class.java,
                            )
                            val fetched = entryPoint.lyricsHelper().getLyrics(resolvedMetadata)
                            if (fetched.lyrics.isNotBlank() && fetched.lyrics != LYRICS_NOT_FOUND) {
                                val upgraded = LyricsEntity(id, "[provider:${fetched.providerName}]\n${fetched.lyrics}")
                                database.query { upsert(upgraded) }
                                withContext(Dispatchers.Main) {
                                    currentLyricsEntity = upgraded
                                    lyricsCache = lyricsCache + (id to upgraded)
                                }
                            }
                        } catch (e: Throwable) {
                            Timber.e(e, "LyricsV4 failed upgrading lyrics provider")
                        }
                    }
                } else {
                    try {
                        val entryPoint = EntryPointAccessors.fromApplication(
                            context.applicationContext,
                            LyricsHelperEntryPoint::class.java,
                        )
                        val fetched = entryPoint.lyricsHelper().getLyrics(resolvedMetadata)
                        val textToSave = if (fetched.lyrics.isNotBlank() && fetched.lyrics != LYRICS_NOT_FOUND) {
                            "[provider:${fetched.providerName}]\n${fetched.lyrics}"
                        } else {
                            LYRICS_NOT_FOUND
                        }
                        val entity = LyricsEntity(id, textToSave)
                        database.query { upsert(entity) }
                        withContext(Dispatchers.Main) {
                            currentLyricsEntity = entity
                            lyricsCache = lyricsCache + (id to entity)
                        }
                    } catch (e: Throwable) {
                        Timber.e(e, "LyricsV4 failed fetching lyrics")
                        val fallback = LyricsEntity(id, LYRICS_NOT_FOUND)
                        withContext(Dispatchers.Main) {
                            currentLyricsEntity = fallback
                            lyricsCache = lyricsCache + (id to fallback)
                        }
                    }
                }
            } catch (e: Exception) {
                Timber.e(e, "LyricsV4 unexpected error")
            } finally {
                withContext(Dispatchers.Main) {
                    isLoadingLyrics = false
                }
            }
        }
    }

    val parsed = remember(activeLyricsEntity?.lyrics) {
        parseWaveLyrics(activeLyricsEntity?.lyrics)
    }

    val effectiveTimeMs = (displayPos - (parsed?.offsetMs ?: 0L)).coerceAtLeast(0L)
    val currentLineIndex = remember(parsed?.syncedLines, effectiveTimeMs) {
        val lines = parsed?.syncedLines ?: return@remember -1
        if (lines.isEmpty()) return@remember -1
        var idx = -1
        for (i in lines.indices) {
            if (lines[i].time <= effectiveTimeMs + 120L) {
                idx = i
            } else {
                break
            }
        }
        idx
    }

    val listState = rememberLazyListState()
    var autoScrollEnabled by remember(songId) { mutableStateOf(true) }
    var lastProgrammaticScrollTime by remember { mutableLongStateOf(0L) }

    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && autoScrollEnabled) {
                    if (System.currentTimeMillis() - lastProgrammaticScrollTime > 350L) {
                        autoScrollEnabled = false
                    }
                }
                return Offset.Zero
            }
        }
    }

    LaunchedEffect(currentLineIndex, autoScrollEnabled, parsed?.isSynced) {
        if (parsed?.isSynced != true || !autoScrollEnabled) return@LaunchedEffect
        val targetIndex = currentLineIndex.coerceAtLeast(0)
        if (targetIndex in parsed.syncedLines.indices) {
            lastProgrammaticScrollTime = System.currentTimeMillis()
            val viewportHeight = listState.layoutInfo.viewportSize.height
            val centerOffset = if (viewportHeight > 0) -(viewportHeight / 3) else -220
            listState.animateScrollToItem(
                index = targetIndex,
                scrollOffset = centerOffset,
            )
        }
    }

    val backdropBrush = remember(waveColors.backdropTop, waveColors.backdropBottom) {
        if (waveColors.backdropTop != Color.Transparent) {
            Brush.verticalGradient(listOf(waveColors.backdropTop, waveColors.backdropBottom))
        } else {
            Brush.verticalGradient(
                listOf(
                    Color(0xFF0E0D0B).copy(alpha = 0.86f),
                    Color(0xFF090807).copy(alpha = 0.93f),
                )
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backdropBrush),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(appSystemBarsInsets)
                .widthIn(max = 600.dp)
                .align(Alignment.Center),
        ) {
            // Compact Wave v4 Lyrics header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 10.dp, top = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(mediaMetadata?.thumbnailUrl?.resize(256, 256))
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .crossfade(true)
                        .build(),
                    contentDescription = stringResource(R.string.cover_art),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(waveColors.pillInactive),
                )
                Spacer(Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Text(
                        text = mediaMetadata?.title.orEmpty(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = waveColors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val artistName = mediaMetadata?.artists?.joinToString(", ") { it.name }.orEmpty()
                        if (artistName.isNotBlank()) {
                            Text(
                                text = artistName,
                                style = MaterialTheme.typography.bodySmall,
                                color = waveColors.secondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                        }
                        if (!parsed?.provider.isNullOrBlank()) {
                            Surface(
                                color = waveColors.pillInactive,
                                shape = CircleShape,
                            ) {
                                Text(
                                    text = parsed.provider,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = waveColors.secondaryText,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.width(4.dp))
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("lyrics_v4_close_button"),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.close),
                        contentDescription = stringResource(R.string.close),
                        tint = waveColors.primaryText,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            // Lyrics body
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                when {
                    isLoadingLyrics && parsed == null -> {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularWavyProgressIndicator(
                                color = waveColors.waveActive,
                                trackColor = waveColors.waveTrack,
                                modifier = Modifier.size(44.dp),
                            )
                            Text(
                                text = stringResource(R.string.loading),
                                style = MaterialTheme.typography.bodyMedium,
                                color = waveColors.secondaryText,
                            )
                        }
                    }

                    parsed == null || (parsed.syncedLines.isEmpty() && parsed.plainLines.isEmpty()) -> {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                color = waveColors.pillInactive,
                                shape = CircleShape,
                                modifier = Modifier.size(64.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        painter = painterResource(R.drawable.music_note),
                                        contentDescription = null,
                                        tint = waveColors.secondaryText,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.v4_no_lyrics),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = waveColors.primaryText,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    parsed.isSynced -> {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(
                                start = 20.dp,
                                end = 20.dp,
                                top = 36.dp,
                                bottom = 120.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .nestedScroll(nestedScrollConnection)
                                .fadingEdge(top = 28.dp, bottom = 36.dp),
                        ) {
                            itemsIndexed(
                                items = parsed.syncedLines,
                                key = { idx, entry -> "${entry.time}_$idx" },
                            ) { index, entry ->
                                val prevTime = if (index == 0) 0L else parsed.syncedLines[index - 1].time
                                val gapMs = entry.time - prevTime
                                val showInstrumentalBefore = gapMs >= V4_INSTRUMENTAL_GAP_MS
                                val isInstrumentalActive = showInstrumentalBefore &&
                                    effectiveTimeMs in (prevTime + 600L) until (entry.time - 200L)

                                if (showInstrumentalBefore) {
                                    WaveInstrumentalRow(
                                        isActive = isInstrumentalActive,
                                        isPlaying = isPlaying,
                                        waveColors = waveColors,
                                        modifier = Modifier.padding(bottom = 10.dp),
                                    )
                                }

                                val distance = if (currentLineIndex >= 0) {
                                    kotlin.math.abs(index - currentLineIndex)
                                } else {
                                    index + 1
                                }
                                val isActive = index == currentLineIndex
                                val isPast = currentLineIndex >= 0 && index < currentLineIndex

                                WaveSyncedLyricLine(
                                    entry = entry,
                                    isActive = isActive,
                                    isPast = isPast,
                                    distance = distance,
                                    currentTimeMs = effectiveTimeMs,
                                    waveColors = waveColors,
                                    enabled = controlsEnabled,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val seekTarget = (entry.time + parsed.offsetMs).coerceAtLeast(0L)
                                        onSeekTo(seekTarget)
                                        autoScrollEnabled = true
                                    },
                                )
                            }
                        }

                        // Floating "Jump to current" pill when user scrolls away
                        val jumpSpatial = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
                        val jumpEffects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
                        androidx.compose.animation.AnimatedVisibility(
                            visible = !autoScrollEnabled && currentLineIndex >= 0,
                            enter = fadeIn(jumpEffects) + scaleIn(jumpSpatial, initialScale = 0.78f),
                            exit = fadeOut(jumpEffects) + scaleOut(jumpSpatial, targetScale = 0.78f),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 14.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = waveColors.pillActive,
                                shadowElevation = 8.dp,
                                onClick = {
                                    autoScrollEnabled = true
                                    coroutineScope.launch {
                                        lastProgrammaticScrollTime = System.currentTimeMillis()
                                        val viewportHeight = listState.layoutInfo.viewportSize.height
                                        val centerOffset = if (viewportHeight > 0) -(viewportHeight / 3) else -220
                                        listState.animateScrollToItem(
                                            index = currentLineIndex.coerceAtLeast(0),
                                            scrollOffset = centerOffset,
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("lyrics_v4_jump_button"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 20.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    WaveMiniBars(
                                        isPlaying = isPlaying,
                                        color = waveColors.pillActiveText,
                                        modifier = Modifier.size(width = 16.dp, height = 14.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.v4_jump_to_current),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = waveColors.pillActiveText,
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .fadingEdge(top = 24.dp, bottom = 32.dp)
                                .padding(horizontal = 24.dp, vertical = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            parsed.plainLines.forEach { line ->
                                Text(
                                    text = line,
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontSize = 22.sp,
                                        lineHeight = 31.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = waveColors.primaryText.copy(alpha = 0.88f),
                                )
                            }
                            Spacer(Modifier.height(48.dp))
                        }
                    }
                }
            }

            // Bottom pinned Wave scrubber + Play/Pause dock
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                WaveScrubberWithTimes(
                    positionMs = displayPos,
                    durationMs = durationMs,
                    isPlaying = isPlaying,
                    isLive = isLive,
                    waveColors = waveColors,
                    enabled = controlsEnabled,
                    onScrubChange = { scrubbedPosition = it },
                    onScrubFinished = { finalPos ->
                        onSeekTo(finalPos)
                        scrubbedPosition = null
                    },
                    modifier = Modifier.weight(1f),
                )

                val playInteraction = remember { MutableInteractionSource() }
                val playPressed by playInteraction.collectIsPressedAsState()
                val playScale by animateFloatAsState(
                    targetValue = if (playPressed) 0.90f else 1f,
                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                    label = "lyricsV4PlayScale",
                )
                val playCorner by animateDpAsState(
                    targetValue = when {
                        playPressed -> 14.dp
                        isPlaying -> 18.dp
                        else -> 27.dp
                    },
                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                    label = "lyricsV4PlayCorner",
                )
                val playFastSpatial = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
                val playFastEffects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
                val playShape = RoundedCornerShape(playCorner)

                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .scale(playScale)
                        .shadow(elevation = 8.dp, shape = playShape, clip = false)
                        .clip(playShape)
                        .background(waveColors.podSurface)
                        .border(0.5.dp, waveColors.podIcon.copy(alpha = 0.08f), playShape)
                        .clickable(
                            interactionSource = playInteraction,
                            indication = androidx.compose.material3.ripple(),
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                onTogglePlayPause()
                            },
                        )
                        .testTag("lyrics_v4_play_pause_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(
                        targetState = isPlaying,
                        transitionSpec = {
                            (scaleIn(playFastSpatial, initialScale = 0.62f) + fadeIn(playFastEffects)) togetherWith
                                (scaleOut(playFastSpatial, targetScale = 0.62f) + fadeOut(playFastEffects))
                        },
                        label = "lyricsV4PlayIconMorph",
                    ) { playing ->
                        Icon(
                            painter = painterResource(if (playing) R.drawable.pause else R.drawable.play),
                            contentDescription = stringResource(if (playing) R.string.pause_action else R.string.play),
                            tint = waveColors.podIcon,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WaveSyncedLyricLine(
    entry: LyricsEntry,
    isActive: Boolean,
    isPast: Boolean,
    distance: Int,
    currentTimeMs: Long,
    waveColors: WaveThemeColors,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val targetAlpha = when {
        isActive -> 1f
        isPast -> (0.44f - (distance - 1) * 0.08f).coerceAtLeast(0.22f)
        else -> (0.52f - (distance - 1) * 0.09f).coerceAtLeast(0.24f)
    }
    val alpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "v4LyricAlpha",
    )
    val scale by animateFloatAsState(
        targetValue = if (isActive) 1f else 0.94f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "v4LyricScale",
    )
    val accentBarWidth by animateDpAsState(
        targetValue = if (isActive) 4.dp else 0.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "v4LyricBarWidth",
    )
    val accentBarAlpha by animateFloatAsState(
        targetValue = if (isActive) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "v4LyricBarAlpha",
    )
    val textColor by animateColorAsState(
        targetValue = if (isActive) waveColors.primaryText else waveColors.primaryText.copy(alpha = 0.78f),
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "v4LyricColor",
    )

    val displayText = remember(entry, isActive, currentTimeMs / 60L, waveColors.primaryText, waveColors.waveActive) {
        val words = entry.words
        if (isActive && !words.isNullOrEmpty()) {
            val nowSec = currentTimeMs / 1000.0
            buildAnnotatedString {
                words.forEachIndexed { idx, word ->
                    val isSung = nowSec >= word.startTime
                    val isCurrent = nowSec in word.startTime..word.endTime
                    val color = when {
                        isCurrent -> waveColors.waveActive
                        isSung -> waveColors.primaryText
                        else -> waveColors.primaryText.copy(alpha = 0.42f)
                    }
                    pushStyle(
                        SpanStyle(
                            color = color,
                            fontWeight = if (isCurrent || isSung) FontWeight.Bold else FontWeight.SemiBold,
                        )
                    )
                    append(word.text)
                    pop()
                    if (word.hasTrailingSpace && !word.text.endsWith(" ") && idx < words.lastIndex) {
                        append(" ")
                    }
                }
            }
        } else {
            buildAnnotatedString { append(entry.text) }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(accentBarWidth)
                .height(if (entry.isBackground) 20.dp else 28.dp)
                .alpha(accentBarAlpha)
                .clip(CircleShape)
                .background(waveColors.waveActive),
        )
        if (accentBarWidth > 0.dp) {
            Spacer(Modifier.width(12.dp))
        }
        Text(
            text = displayText,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = if (entry.isBackground) 19.sp else 25.sp,
                lineHeight = if (entry.isBackground) 26.sp else 33.sp,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                fontStyle = if (entry.isBackground) FontStyle.Italic else FontStyle.Normal,
                letterSpacing = (-0.3).sp,
            ),
            color = textColor,
            modifier = Modifier
                .weight(1f)
                .alpha(alpha)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = TransformOrigin(0f, 0.5f)
                },
        )
    }
}

@Composable
private fun WaveInstrumentalRow(
    isActive: Boolean,
    isPlaying: Boolean,
    waveColors: WaveThemeColors,
    modifier: Modifier = Modifier,
) {
    val bgAlpha by animateFloatAsState(
        targetValue = if (isActive) 1f else 0.45f,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "v4InstrumentalAlpha",
    )
    Surface(
        shape = CircleShape,
        color = waveColors.pillInactive.copy(alpha = 0.72f * bgAlpha),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            WaveMiniBars(
                isPlaying = isActive && isPlaying,
                color = if (isActive) waveColors.waveActive else waveColors.secondaryText,
                modifier = Modifier.size(width = 18.dp, height = 14.dp),
            )
            Text(
                text = stringResource(R.string.v4_instrumental),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = if (isActive) waveColors.primaryText else waveColors.secondaryText,
            )
        }
    }
}

private fun parseWaveLyrics(raw: String?): WaveParsedLyrics? {
    if (raw.isNullOrBlank()) return null
    val trimmed = raw.trim()
    if (trimmed == LYRICS_NOT_FOUND) return null

    var provider: String? = null
    var offsetMs = 0L
    val bodyLines = mutableListOf<String>()

    trimmed.lines().forEach { line ->
        val t = line.trim()
        when {
            t.startsWith("[provider:") && t.endsWith("]") -> {
                provider = t.removePrefix("[provider:").removeSuffix("]").trim().ifBlank { null }
            }
            t.startsWith("[offset:") && t.endsWith("]") -> {
                offsetMs = t.removePrefix("[offset:").removeSuffix("]").trim().toLongOrNull() ?: 0L
            }
            else -> bodyLines.add(line)
        }
    }

    val body = bodyLines.joinToString("\n").trim()
    if (body.isBlank() || body == LYRICS_NOT_FOUND) return null

    val synced = LyricsUtils.parseLyrics(body).filter { it.text.isNotBlank() }
    return if (synced.isNotEmpty()) {
        WaveParsedLyrics(
            provider = provider,
            offsetMs = offsetMs,
            isSynced = true,
            syncedLines = synced,
            plainLines = emptyList(),
        )
    } else {
        val plain = body.lines().map { it.trim() }.filter { it.isNotEmpty() }
        WaveParsedLyrics(
            provider = provider,
            offsetMs = offsetMs,
            isSynced = false,
            syncedLines = emptyList(),
            plainLines = plain,
        )
    }
}
