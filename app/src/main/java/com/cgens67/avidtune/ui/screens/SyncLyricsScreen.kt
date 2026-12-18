package com.cgens67.avidtune.ui.screens

import android.annotation.SuppressLint
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.cgens67.avidtune.LocalDatabase
import com.cgens67.avidtune.LocalPlayerConnection
import com.cgens67.avidtune.R
import com.cgens67.avidtune.rememberAppSystemBarsInsets
import com.cgens67.avidtune.db.entities.LyricsEntity
import com.cgens67.avidtune.extensions.togglePlayPause
import com.cgens67.avidtune.playback.PlayerConnection
import com.cgens67.avidtune.ui.utils.fadingEdge
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.max

@Composable
private fun SyncedBackground(thumbnailUrl: String?) {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        if (!thumbnailUrl.isNullOrEmpty()) {
            AsyncImage(
                model = thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(100.dp)
                    .background(Color.Black.copy(alpha = 0.5f))
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.3f),
                            Color.Black.copy(alpha = 0.7f),
                            Color.Black.copy(alpha = 0.95f)
                        )
                    )
                )
        )
    }
}

@Composable
private fun LivePositionText(playerConnection: PlayerConnection) {
    var position by remember { mutableLongStateOf(playerConnection.player.currentPosition) }
    val isPlaying by playerConnection.isPlaying.collectAsState()

    LaunchedEffect(isPlaying) {
        position = playerConnection.player.currentPosition
        if (isPlaying) {
            while (isActive) {
                delay(150)
                position = playerConnection.player.currentPosition
            }
        }
    }

    Text(
        text = com.cgens67.avidtune.utils.makeTimeString(position),
        style = MaterialTheme.typography.displayMedium,
        fontWeight = FontWeight.Bold,
        color = Color.White,
        fontFamily = FontFamily.Monospace
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SyncLyricsScreen(
    navController: NavController
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val database = LocalDatabase.current
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val rawLyricsEntity by playerConnection.currentLyrics.collectAsState(initial = null)

    val lyricsText = remember(rawLyricsEntity) {
        rawLyricsEntity?.lyrics.orEmpty()
    }

    SyncLyricsContent(
        lyricsText = lyricsText,
        playerConnection = playerConnection,
        onDismiss = { navController.navigateUp() },
        onSave = { syncedLyrics ->
            if (mediaMetadata != null) {
                database.query {
                    upsert(
                        LyricsEntity(
                            id = mediaMetadata!!.id,
                            lyrics = syncedLyrics,
                        )
                    )
                }
            }
            navController.navigateUp()
        }
    )
}

@Composable
fun SyncLyricsScreen(
    lyricsText: String,
    playerConnection: PlayerConnection,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        SyncLyricsContent(
            lyricsText = lyricsText,
            playerConnection = playerConnection,
            onDismiss = onDismiss,
            onSave = onSave
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SyncLyricsContent(
    lyricsText: String,
    playerConnection: PlayerConnection,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()

    val plainLines = remember(lyricsText) {
        val clean = if (lyricsText.startsWith("[provider:")) {
            lyricsText.substringAfter('\n')
        } else {
            lyricsText
        }
        clean.lines()
            .map { it.replace(Regex("\\[\\d\\d:\\d\\d\\.\\d{2,3}\\]"), "").trim() }
            .filter { it.isNotEmpty() }
    }

    val timestamps = remember { mutableStateMapOf<Int, Long>() }
    var currentIndex by remember { mutableIntStateOf(0) }
    val isPlaying by playerConnection.isPlaying.collectAsState()

    val listState = rememberLazyListState()

    LaunchedEffect(currentIndex) {
        if (currentIndex in plainLines.indices) {
            coroutineScope.launch {
                listState.animateScrollToItem(max(0, currentIndex - 2))
            }
        }
    }

    BackHandler(onBack = onDismiss)

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        SyncedBackground(thumbnailUrl = mediaMetadata?.thumbnailUrl)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(rememberAppSystemBarsInsets())
        ) {
            // Top Bar
            CenterAlignedTopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = {
                    Text(
                        stringResource(R.string.sync_lyrics),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painterResource(R.drawable.arrow_back),
                                contentDescription = stringResource(R.string.back),
                                tint = Color.White
                            )
                        }
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            val providerLine = if (lyricsText.startsWith("[provider:")) {
                                lyricsText.substringBefore('\n') + "\n"
                            } else ""

                            val syncedText = plainLines.mapIndexed { index, line ->
                                val time = timestamps[index]
                                if (time != null) {
                                    val min = time / 60000
                                    val sec = (time % 60000) / 1000
                                    val ms = (time % 1000) / 10
                                    String.format(Locale.US, "[%02d:%02d.%02d]%s", min, sec, ms, line)
                                } else {
                                    line
                                }
                            }.joinToString("\n")

                            onSave(providerLine + syncedText.trimStart('\n'))
                        },
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text(
                            stringResource(R.string.save),
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color.Transparent
                )
            )

            // Lyrics List with edge fading
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .fadingEdge(vertical = 48.dp),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                itemsIndexed(
                    items = plainLines,
                    key = { index, _ -> index }
                ) { index, line ->
                    val isCurrent = index == currentIndex
                    val isSynced = timestamps.containsKey(index)
                    val time = timestamps[index]

                    val scale by animateFloatAsState(
                        targetValue = if (isCurrent) 1.05f else 1f,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "scale"
                    )
                    val alpha by animateFloatAsState(
                        targetValue = if (isCurrent) 1f else if (isSynced) 0.5f else 0.3f,
                        animationSpec = tween(300),
                        label = "alpha"
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .scale(scale)
                            .alpha(alpha)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (isCurrent) Color.White.copy(alpha = 0.15f) else Color.Transparent
                            )
                            .clickable {
                                if (isSynced) {
                                    playerConnection.player.seekTo(time!!)
                                } else {
                                    currentIndex = index
                                }
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimatedVisibility(
                            visible = isSynced,
                            enter = fadeIn(tween(300)) + expandHorizontally(spring(stiffness = Spring.StiffnessMedium)),
                            exit = fadeOut(tween(300)) + shrinkHorizontally(spring(stiffness = Spring.StiffnessMedium))
                        ) {
                            Text(
                                text = if (isSynced) {
                                    val min = time!! / 60000
                                    val sec = (time % 60000) / 1000
                                    val ms = (time % 1000) / 10
                                    String.format(Locale.US, "[%02d:%02d.%02d]", min, sec, ms)
                                } else "",
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.bodyMedium,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .padding(end = 12.dp)
                                    .width(96.dp)
                            )
                        }

                        Text(
                            text = line.ifBlank { "..." },
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Bottom Panel Controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.3f), RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                    .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())
                    .padding(horizontal = 24.dp, vertical = 24.dp)
            ) {
                Box(modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    LivePositionText(playerConnection = playerConnection)
                }

                Spacer(Modifier.height(24.dp))

                // Playback Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // -2s Seek Back
                    val seekBackInteractionSource = remember { MutableInteractionSource() }
                    val seekBackIsPressed by seekBackInteractionSource.collectIsPressedAsState()
                    val seekBackScale by animateFloatAsState(if (seekBackIsPressed) 0.9f else 1f, spring(stiffness = Spring.StiffnessMedium), label = "seekBackScale")

                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .scale(seekBackScale)
                            .background(Color.White.copy(alpha = 0.15f), CircleShape)
                            .clickable(
                                interactionSource = seekBackInteractionSource,
                                indication = androidx.compose.material3.ripple(bounded = false)
                            ) {
                                playerConnection.player.seekTo(maxOf(0L, playerConnection.player.currentPosition - 2000L))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.seek_back_2s),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }

                    // Play/Pause
                    val playPauseInteractionSource = remember { MutableInteractionSource() }
                    val playPauseIsPressed by playPauseInteractionSource.collectIsPressedAsState()
                    val playPauseScale by animateFloatAsState(if (playPauseIsPressed) 0.9f else 1f, spring(stiffness = Spring.StiffnessMedium), label = "playPauseScale")

                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .scale(playPauseScale)
                            .background(MaterialTheme.colorScheme.primary, CircleShape)
                            .clickable(
                                interactionSource = playPauseInteractionSource,
                                indication = androidx.compose.material3.ripple(bounded = false)
                            ) {
                                playerConnection.togglePlayPause()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(if (isPlaying) R.drawable.pause else R.drawable.play),
                            contentDescription = if (isPlaying) stringResource(R.string.media3_controls_pause_description) else stringResource(R.string.play),
                            modifier = Modifier.size(36.dp),
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }

                    // Undo
                    val undoInteractionSource = remember { MutableInteractionSource() }
                    val undoIsPressed by undoInteractionSource.collectIsPressedAsState()
                    val undoScale by animateFloatAsState(if (undoIsPressed) 0.9f else 1f, spring(stiffness = Spring.StiffnessMedium), label = "undoScale")

                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .scale(undoScale)
                            .background(Color.White.copy(alpha = 0.15f), CircleShape)
                            .clickable(
                                interactionSource = undoInteractionSource,
                                indication = androidx.compose.material3.ripple(bounded = false),
                                enabled = currentIndex > 0
                            ) {
                                if (currentIndex > 0) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    currentIndex--
                                    timestamps.remove(currentIndex)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.skip_previous),
                            contentDescription = stringResource(R.string.undo),
                            tint = if (currentIndex > 0) Color.White else Color.White.copy(alpha = 0.3f),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(Modifier.height(32.dp))

                // Big Sync Button
                val syncInteractionSource = remember { MutableInteractionSource() }
                val syncIsPressed by syncInteractionSource.collectIsPressedAsState()
                val syncScale by animateFloatAsState(if (syncIsPressed) 0.95f else 1f, spring(stiffness = Spring.StiffnessMedium), label = "syncScale")
                val isSyncEnabled = currentIndex < plainLines.size

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp)
                        .scale(syncScale)
                        .clip(RoundedCornerShape(24.dp))
                        .background(if (isSyncEnabled) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.2f))
                        .clickable(
                            interactionSource = syncInteractionSource,
                            indication = androidx.compose.material3.ripple(),
                            enabled = isSyncEnabled
                        ) {
                            if (isSyncEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                timestamps[currentIndex] = playerConnection.player.currentPosition
                                currentIndex++
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.sync_next_line),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 2.sp,
                        color = if (isSyncEnabled) MaterialTheme.colorScheme.onPrimary else Color.White.copy(alpha = 0.5f)
                    )
                }
            }
        }
    }
}
