@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class
)

package com.cgens67.avidtune.ui.menu

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Timeline
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.cgens67.avidtune.LocalAudioExportManager
import com.cgens67.avidtune.LocalDatabase
import com.cgens67.avidtune.LocalDownloadUtil
import com.cgens67.avidtune.LocalPlayerConnection
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.ListItemHeight
import com.cgens67.avidtune.constants.ListThumbnailSize
import com.cgens67.avidtune.constants.ThumbnailCornerRadius
import com.cgens67.avidtune.db.entities.AlbumEntity
import com.cgens67.avidtune.db.entities.ArtistEntity
import com.cgens67.avidtune.db.entities.Song
import com.cgens67.avidtune.models.MediaMetadata
import com.cgens67.avidtune.playback.ExoDownloadService
import com.cgens67.avidtune.playback.queues.YouTubeQueue
import com.cgens67.avidtune.ui.component.AbLoopBottomSheet
import com.cgens67.avidtune.ui.component.BottomSheetState
import com.cgens67.avidtune.ui.component.DeviceOutputBottomSheet
import com.cgens67.avidtune.ui.component.ListDialog
import com.cgens67.avidtune.ui.component.ListItem
import com.cgens67.avidtune.ui.component.MenuItemData
import com.cgens67.avidtune.ui.component.MenuGroup
import com.cgens67.avidtune.ui.component.NewAction
import com.cgens67.avidtune.ui.component.NewActionGrid
import com.cgens67.avidtune.ui.component.formatAbLoopSummary
import com.cgens67.avidtune.ui.player.MusicVideoEngine
import com.cgens67.avidtune.ui.player.VideoQualitySheet
import com.cgens67.avidtune.ui.screens.CommentSheet
import com.cgens67.avidtune.utils.ShareUtils
import com.cgens67.avidtune.utils.joinByBullet
import com.cgens67.avidtune.utils.makeTimeString
import com.cgens67.innertube.YouTube
import com.cgens67.innertube.models.WatchEndpoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import kotlin.math.roundToInt

@Composable
fun ColumnScope.PlayerMenu(
    mediaMetadata: MediaMetadata?,
    navController: NavController,
    playerBottomSheetState: BottomSheetState,
    isQueueTrigger: Boolean? = false,
    onShowDetailsDialog: () -> Unit,
    onDismiss: () -> Unit,
) {
    mediaMetadata ?: return
    val context = LocalContext.current
    val database = LocalDatabase.current
    val audioExportManager = LocalAudioExportManager.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val playerVolume by playerConnection.service.playerVolume.collectAsState()
    val isMuted by playerConnection.isMuted.collectAsState()
    val librarySong by database.song(mediaMetadata.id).collectAsState(initial = null)
    val coroutineScope = rememberCoroutineScope()

    val download by LocalDownloadUtil.current.getDownload(mediaMetadata.id)
        .collectAsState(initial = null)
    val isLivePlayback by playerConnection.isLivePlayback.collectAsState()
    val currentLiveMetadata by playerConnection.mediaMetadata.collectAsState()
    val isLiveStream = playerConnection.service.isMediaLive(mediaMetadata.id) ||
        (isLivePlayback && currentLiveMetadata?.id == mediaMetadata.id)
    val abLoopEnabled by playerConnection.abLoopEnabled.collectAsState()
    val rawAbLoopState by playerConnection.abLoopState.collectAsState()
    val activeAbLoop = remember(rawAbLoopState, currentLiveMetadata?.id) {
        if (rawAbLoopState.mediaId == null || rawAbLoopState.mediaId == currentLiveMetadata?.id) rawAbLoopState
        else com.cgens67.avidtune.playback.AbLoopState()
    }

    var refetchIconDegree by remember { mutableFloatStateOf(0f) }
    val refetchRotation by animateFloatAsState(
        targetValue = refetchIconDegree,
        animationSpec = tween(durationMillis = 800),
        label = "playerMenuRefetchRotation"
    )

    val initialViewableArtists =
        remember(mediaMetadata.artists, mediaMetadata.album) {
            mediaMetadata.artists.filter { artist ->
                val artistId = artist.id?.takeIf { it.isNotBlank() } ?: return@filter false
                !artistId.startsWith("MPSP") &&
                    !artistId.startsWith("MPREb_") &&
                    artistId != mediaMetadata.album?.id
            }
        }

    var resolvedPodcastArtists by remember(mediaMetadata.id) {
        mutableStateOf<List<MediaMetadata.Artist>>(emptyList())
    }

    LaunchedEffect(mediaMetadata.id, mediaMetadata.album?.id, initialViewableArtists) {
        if (initialViewableArtists.isEmpty() && (mediaMetadata.album?.id?.startsWith("MPSP") == true || mediaMetadata.artists.isEmpty())) {
            val info = kotlinx.coroutines.withContext(Dispatchers.IO) {
                YouTube.getMediaInfo(mediaMetadata.id).getOrNull()
            }
            val authorId = info?.authorId?.takeIf {
                it.isNotBlank() &&
                    !it.startsWith("MPSP") &&
                    !it.startsWith("MPREb_") &&
                    it != mediaMetadata.album?.id
            }
            var authorName = info?.author?.trim()?.takeIf {
                it.isNotEmpty() && (mediaMetadata.album == null || !it.equals(mediaMetadata.album.title.trim(), ignoreCase = true))
            }
            if (authorName == null && mediaMetadata.album != null) {
                val parts = mediaMetadata.album.title.split(Regex("\\s*[|–—]\\s*|\\s+-\\s+"))
                if (parts.size >= 2) {
                    val candidate = parts.last().trim()
                    if (candidate.isNotEmpty() && !candidate.equals(mediaMetadata.album.title.trim(), ignoreCase = true)) {
                        authorName = candidate
                    }
                }
            }
            if (authorName == null) {
                authorName = info?.author?.trim()?.takeIf { it.isNotEmpty() }
            }
            resolvedPodcastArtists = if (authorName != null) {
                listOf(MediaMetadata.Artist(id = authorId, name = authorName))
            } else {
                emptyList()
            }
        } else {
            resolvedPodcastArtists = emptyList()
        }
    }

    val cleanedDisplayArtists =
        remember(mediaMetadata.artists, mediaMetadata.album) {
            val albumTitle = mediaMetadata.album?.title?.trim()
            mediaMetadata.artists.filter { artist ->
                val artistId = artist.id?.takeIf { it.isNotBlank() }
                if (artistId != null) {
                    !artistId.startsWith("MPSP") &&
                        !artistId.startsWith("MPREb_") &&
                        artistId != mediaMetadata.album?.id
                } else {
                    artist.name.isNotBlank() &&
                        (albumTitle == null || !artist.name.trim().equals(albumTitle, ignoreCase = true))
                }
            }
        }

    val artists =
        remember(initialViewableArtists, resolvedPodcastArtists) {
            initialViewableArtists.ifEmpty { resolvedPodcastArtists }
        }

    val displayArtists =
        remember(cleanedDisplayArtists, resolvedPodcastArtists) {
            cleanedDisplayArtists.ifEmpty { resolvedPodcastArtists }
        }

    val sleepTimerEnabled =
        remember(
            playerConnection.service.sleepTimer.triggerTime,
            playerConnection.service.sleepTimer.pauseWhenSongEnd
        ) {
            playerConnection.service.sleepTimer.isActive
        }

    var sleepTimerTimeLeft by remember {
        mutableLongStateOf(0L)
    }

    LaunchedEffect(sleepTimerEnabled) {
        if (sleepTimerEnabled) {
            while (isActive) {
                sleepTimerTimeLeft =
                    if (playerConnection.service.sleepTimer.pauseWhenSongEnd) {
                        playerConnection.player.duration - playerConnection.player.currentPosition
                    } else {
                        playerConnection.service.sleepTimer.triggerTime - System.currentTimeMillis()
                    }
                delay(1000L)
            }
        }
    }

    var showSleepTimerDialog by remember {
        mutableStateOf(false)
    }

    var sleepTimerValue by remember {
        mutableFloatStateOf(30f)
    }

    var showChoosePlaylistDialog by rememberSaveable {
        mutableStateOf(false)
    }

    var showErrorPlaylistAddDialog by rememberSaveable {
        mutableStateOf(false)
    }

    var showMediaInfoSheet by rememberSaveable {
        mutableStateOf(false)
    }

    if (showMediaInfoSheet) {
        MediaInfoBottomSheet(
            videoId = mediaMetadata.id,
            onDismiss = { showMediaInfoSheet = false }
        )
    }

    var showCommentsSheet by rememberSaveable {
        mutableStateOf(false)
    }

    if (showCommentsSheet) {
        CommentSheet(
            videoId = mediaMetadata.id,
            isLive = isLiveStream,
            onDismiss = { showCommentsSheet = false },
            onNavigateToLogin = {
                playerBottomSheetState.collapseSoft()
                onDismiss()
                navController.navigate("login")
            }
        )
    }

    var showDeviceOutputSheet by rememberSaveable {
        mutableStateOf(false)
    }

    if (showDeviceOutputSheet) {
        DeviceOutputBottomSheet(
            onDismiss = { showDeviceOutputSheet = false },
            onOpenSettings = {
                playerBottomSheetState.collapseSoft()
                onDismiss()
                navController.navigate("settings/multi_device")
            },
        )
    }

    val ecosystemStatus by playerConnection.service.multiDeviceController.ecosystemStatus.collectAsState()

    val videoEnabled by MusicVideoEngine.videoPlaybackEnabled.collectAsState()
    val detectedVideos by MusicVideoEngine.detectedVideoIds.collectAsState()
    val noPicIds by MusicVideoEngine.noPictureIds.collectAsState()
    val audioOnlyTracks by MusicVideoEngine.audioOnlyTracks.collectAsState()
    val videoQuality by MusicVideoEngine.quality.collectAsState()

    val isVideoTrack = mediaMetadata.isVideo || detectedVideos[mediaMetadata.id] == true
    val isAudioOnly = mediaMetadata.id in audioOnlyTracks
    val showsVideo = videoEnabled && isVideoTrack && mediaMetadata.id !in noPicIds && !isAudioOnly

    var showVideoQualitySheet by rememberSaveable {
        mutableStateOf(false)
    }

    if (showVideoQualitySheet) {
        VideoQualitySheet(onDismiss = { showVideoQualitySheet = false })
    }

    AddToPlaylistDialog(
        isVisible = showChoosePlaylistDialog,
        onGetSong = { playlist ->
            database.transaction {
                insert(mediaMetadata)
            }
            coroutineScope.launch(Dispatchers.IO) {
                playlist.playlist.browseId?.let { YouTube.addToPlaylist(it, mediaMetadata.id) }
            }
            listOf(mediaMetadata.id)
        },
        onDismiss = {
            showChoosePlaylistDialog = false
        }
    )

    if (showErrorPlaylistAddDialog) {
        ListDialog(
            onDismiss = {
                showErrorPlaylistAddDialog = false
                onDismiss()
            },
        ) {
            item {
                ListItem(
                    title = stringResource(R.string.already_in_playlist),
                    thumbnailContent = {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(ListThumbnailSize),
                        ) {
                            AsyncImage(
                                model = mediaMetadata.thumbnailUrl,
                                contentDescription = null,
                                modifier =
                                    Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(ThumbnailCornerRadius)),
                            )
                        }
                    },
                    subtitle =
                        joinByBullet(
                            displayArtists.joinToString { it.name },
                            if (isLiveStream || mediaMetadata.duration <= 0) {
                                stringResource(R.string.live_badge)
                            } else {
                                makeTimeString(mediaMetadata.duration * 1000L)
                            },
                        ),
                )
            }
        }
    }

    var showSelectArtistDialog by rememberSaveable {
        mutableStateOf(false)
    }

    if (showSelectArtistDialog) {
        ListDialog(
            onDismiss = { showSelectArtistDialog = false },
        ) {
            items(artists) { artist ->
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier =
                        Modifier
                            .fillParentMaxWidth()
                            .height(ListItemHeight)
                            .clickable {
                                if (com.cgens67.avidtune.local.isLocalMediaId(mediaMetadata.id)) {
                                    if (artist.name.isNotBlank()) {
                                        navController.navigate(com.cgens67.avidtune.local.localArtistRoute(artist.name))
                                    }
                                } else if (!artist.id.isNullOrBlank()) {
                                    navController.navigate("artist/${artist.id}")
                                }
                                showSelectArtistDialog = false
                                playerBottomSheetState.collapseSoft()
                                onDismiss()
                            }
                            .padding(horizontal = 24.dp),
                ) {
                    Text(
                        text = artist.name,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }

    var showPitchTempoSheet by rememberSaveable {
        mutableStateOf(false)
    }

    if (showPitchTempoSheet) {
        TempoPitchBottomSheet(
            onDismiss = { showPitchTempoSheet = false },
        )
    }

    var showAbLoopSheet by rememberSaveable {
        mutableStateOf(false)
    }

    if (showAbLoopSheet && abLoopEnabled) {
        AbLoopBottomSheet(
            onDismiss = { showAbLoopSheet = false },
        )
    }

    if (showSleepTimerDialog) {
        AlertDialog(
            properties = DialogProperties(usePlatformDefaultWidth = false),
            onDismissRequest = { showSleepTimerDialog = false },
            icon = {
                Icon(
                    painter = painterResource(R.drawable.bedtime),
                    contentDescription = null
                )
            },
            title = { Text(stringResource(R.string.sleep_timer)) },
            confirmButton = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val pillButtonShapes = ButtonDefaults.shapes(
                        shape = CircleShape,
                        pressedShape = RoundedCornerShape(14.dp),
                    )
                    if (sleepTimerEnabled) {
                        TextButton(
                            onClick = {
                                showSleepTimerDialog = false
                                playerConnection.service.sleepTimer.clear()
                            },
                            shapes = pillButtonShapes,
                        ) {
                            Text(stringResource(R.string.cancel_timer))
                        }
                    }

                    TextButton(
                        onClick = {
                            showSleepTimerDialog = false
                            if (!sleepTimerEnabled) {
                                playerConnection.service.sleepTimer.start(sleepTimerValue.roundToInt())
                            }
                        },
                        shapes = pillButtonShapes,
                    ) {
                        Text(
                            text = if (sleepTimerEnabled)
                                stringResource(android.R.string.ok)
                            else
                                stringResource(R.string.start_timer)
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSleepTimerDialog = false },
                    shapes = ButtonDefaults.shapes(
                        shape = CircleShape,
                        pressedShape = RoundedCornerShape(14.dp),
                    ),
                ) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (sleepTimerEnabled) {
                        Text(
                            text = stringResource(R.string.sleep_timer_active),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        Text(
                            text = if (playerConnection.service.sleepTimer.pauseWhenSongEnd) {
                                stringResource(R.string.end_of_song)
                            } else {
                                makeTimeString(sleepTimerTimeLeft)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 16.dp)
                        )
                    }

                    if (!sleepTimerEnabled) {
                        Text(
                            text = pluralStringResource(
                                R.plurals.minute,
                                sleepTimerValue.roundToInt(),
                                sleepTimerValue.roundToInt()
                            ),
                            style = MaterialTheme.typography.bodyLarge,
                        )

                        Slider(
                            value = sleepTimerValue,
                            onValueChange = { sleepTimerValue = it },
                            valueRange = 5f..120f,
                            steps = (120 - 5) / 5 - 1,
                        )

                        OutlinedButton(
                            onClick = {
                                showSleepTimerDialog = false
                                playerConnection.service.sleepTimer.start(-1)
                            },
                            shapes = ButtonDefaults.shapes(
                                shape = CircleShape,
                                pressedShape = RoundedCornerShape(14.dp),
                            ),
                        ) {
                            Text(stringResource(R.string.end_of_song))
                        }
                    }
                }
            },
        )
    }

    if (isQueueTrigger != true) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(top = 24.dp, bottom = 6.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(
                        if (isMuted) R.drawable.volume_off else R.drawable.volume_up
                    ),
                    contentDescription = null,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable {
                            playerConnection.toggleMute()
                        },
                )

                Slider(
                    value = if (isMuted) 0f else playerVolume,
                    onValueChange = { volume ->
                        playerConnection.setVolume(volume)
                    },
                    valueRange = 0f..1f,
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp),
                )
            }

            if (sleepTimerEnabled) {
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        painter = painterResource(R.drawable.bedtime),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )

                    Text(
                        text = if (playerConnection.service.sleepTimer.pauseWhenSongEnd) {
                            stringResource(R.string.end_of_song)
                        } else {
                            makeTimeString(sleepTimerTimeLeft)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )

                    FilledTonalIconButton(
                        onClick = { showSleepTimerDialog = true },
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.edit),
                            contentDescription = stringResource(R.string.sleep_timer),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(20.dp))

    HorizontalDivider()

    Spacer(modifier = Modifier.height(12.dp))

    LazyColumn(
        modifier = Modifier.weight(1f, fill = false),
        contentPadding = PaddingValues(
            start = 0.dp,
            top = 0.dp,
            end = 0.dp,
            bottom = 8.dp + com.cgens67.avidtune.rememberAppSystemBarsInsets().asPaddingValues().calculateBottomPadding(),
        ),
    ) {
        item {
            NewActionGrid(
                actions = listOf(
                    NewAction(
                        icon = {
                            Icon(
                                painter = painterResource(R.drawable.radio),
                                contentDescription = null,
                                modifier = Modifier.size(28.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        text = stringResource(R.string.start_radio),
                        onClick = {
                            playerConnection.playQueue(
                                YouTubeQueue(
                                    WatchEndpoint(videoId = mediaMetadata.id),
                                    mediaMetadata,
                                    isRadio = true
                                )
                            )
                            onDismiss()
                        }
                    ),
                    NewAction(
                        icon = {
                            Icon(
                                painter = painterResource(R.drawable.playlist_add),
                                contentDescription = null,
                                modifier = Modifier.size(28.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        text = stringResource(R.string.add_to_playlist),
                        onClick = { showChoosePlaylistDialog = true }
                    ),
                    NewAction(
                        icon = {
                            Icon(
                                painter = painterResource(R.drawable.share),
                                contentDescription = null,
                                modifier = Modifier.size(28.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        text = stringResource(R.string.share),
                        onClick = {
                            ShareUtils.shareSong(
                                context = context,
                                videoId = mediaMetadata.id,
                                title = mediaMetadata.title,
                                positionMs = if (isLiveStream) 0L else playerConnection.player.currentPosition
                            )
                            onDismiss()
                        }
                    )
                ),
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 16.dp)
            )
        }

        item {
            MenuGroup(
                items = buildList {
                    if (artists.isNotEmpty()) {
                        add(
                            MenuItemData(
                                title = { Text(text = stringResource(R.string.view_artist)) },
                                description = {
                                    Text(
                                        text = artists.joinToString { it.name },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                icon = {
                                    Icon(
                                        painter = painterResource(R.drawable.artist),
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp)
                                    )
                                },
                                onClick = {
                                    if (artists.size == 1) {
                                        val single = artists[0]
                                        if (com.cgens67.avidtune.local.isLocalMediaId(mediaMetadata.id)) {
                                            if (single.name.isNotBlank()) {
                                                navController.navigate(com.cgens67.avidtune.local.localArtistRoute(single.name))
                                                playerBottomSheetState.collapseSoft()
                                                onDismiss()
                                            }
                                        } else if (!single.id.isNullOrBlank()) {
                                            navController.navigate("artist/${single.id}")
                                            playerBottomSheetState.collapseSoft()
                                            onDismiss()
                                        }
                                    } else {
                                        showSelectArtistDialog = true
                                    }
                                }
                            )
                        )
                    }
                    val albumMeta = mediaMetadata.album
                    val canOpenAlbum = albumMeta != null && (
                        (com.cgens67.avidtune.local.isLocalMediaId(mediaMetadata.id) && albumMeta.title.isNotBlank()) ||
                            albumMeta.id.isNotBlank()
                        )
                    if (canOpenAlbum && albumMeta != null) {
                        add(
                            MenuItemData(
                                title = { Text(text = stringResource(R.string.view_album)) },
                                description = {
                                    Text(
                                        text = albumMeta.title,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                icon = {
                                    Icon(
                                        painter = painterResource(R.drawable.album),
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp)
                                    )
                                },
                                onClick = {
                                    val destination = when {
                                        com.cgens67.avidtune.local.isLocalMediaId(mediaMetadata.id) ->
                                            com.cgens67.avidtune.local.localAlbumRoute(albumMeta.title)
                                        albumMeta.id.startsWith("MPSP") ->
                                            "online_playlist/${albumMeta.id}"
                                        else ->
                                            "album/${albumMeta.id}"
                                    }
                                    navController.navigate(destination)
                                    playerBottomSheetState.collapseSoft()
                                    onDismiss()
                                }
                            )
                        )
                    }
                }
            )
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }

        item {
            MenuGroup(
                items = listOf(
                    MenuItemData(
                        title = { Text(text = stringResource(R.string.play_next)) },
                        icon = {
                            Icon(
                                painter = painterResource(R.drawable.playlist_play),
                                contentDescription = null,
                                modifier = Modifier.size(24.dp)
                            )
                        },
                        onClick = {
                            val items = playerConnection.player.currentTimeline.let { timeline ->
                                if (timeline.isEmpty) emptyList()
                                else listOf(timeline.getWindow(playerConnection.player.currentMediaItemIndex, Timeline.Window()).mediaItem)
                            }
                            if (items.isNotEmpty()) {
                                playerConnection.playNext(items)
                            }
                            onDismiss()
                        }
                    ),
                    MenuItemData(
                        title = { Text(text = stringResource(R.string.add_to_queue)) },
                        icon = {
                            Icon(
                                painter = painterResource(R.drawable.queue_music),
                                contentDescription = null,
                                modifier = Modifier.size(24.dp)
                            )
                        },
                        onClick = {
                            val items = playerConnection.player.currentTimeline.let { timeline ->
                                if (timeline.isEmpty) emptyList()
                                else listOf(timeline.getWindow(playerConnection.player.currentMediaItemIndex, Timeline.Window()).mediaItem)
                            }
                            if (items.isNotEmpty()) {
                                playerConnection.addToQueue(items)
                            }
                            onDismiss()
                        }
                    ),
                    // SET AS ALARM
                    MenuItemData(
                        title = { Text(text = stringResource(R.string.set_as_alarm)) },
                        icon = {
                            Icon(
                                painter = painterResource(R.drawable.schedule),
                                contentDescription = null,
                                modifier = Modifier.size(24.dp)
                            )
                        },
                        onClick = {
                            onDismiss()
                            navController.navigate("alarm_settings?songId=${mediaMetadata.id}")
                        }
                    )
                )
            )
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }

        item {
            MenuGroup(
                items = buildList {
                    if (!isLiveStream) {
                        add(
                            when (download?.state) {
                                androidx.media3.exoplayer.offline.Download.STATE_COMPLETED -> {
                                    MenuItemData(
                                        title = { Text(text = stringResource(R.string.remove_download)) },
                                        icon = {
                                            Icon(
                                                painter = painterResource(R.drawable.offline),
                                                contentDescription = null,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        },
                                        onClick = {
                                            DownloadService.sendRemoveDownload(
                                                context,
                                                ExoDownloadService::class.java,
                                                mediaMetadata.id,
                                                false,
                                            )
                                            onDismiss()
                                        }
                                    )
                                }

                                androidx.media3.exoplayer.offline.Download.STATE_QUEUED,
                                androidx.media3.exoplayer.offline.Download.STATE_DOWNLOADING -> {
                                    MenuItemData(
                                        title = { Text(text = stringResource(R.string.downloading)) },
                                        icon = {
                                            androidx.compose.material3.CircularProgressIndicator(
                                                modifier = Modifier.size(24.dp),
                                                strokeWidth = 2.dp
                                            )
                                        },
                                        onClick = {
                                            DownloadService.sendRemoveDownload(
                                                context,
                                                ExoDownloadService::class.java,
                                                mediaMetadata.id,
                                                false,
                                            )
                                            onDismiss()
                                        }
                                    )
                                }

                                else -> {
                                    MenuItemData(
                                        title = { Text(text = stringResource(R.string.download)) },
                                        icon = {
                                            Icon(
                                                painter = painterResource(R.drawable.download),
                                                contentDescription = null,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        },
                                        onClick = {
                                            database.transaction {
                                                insert(mediaMetadata)
                                            }
                                            val downloadRequest =
                                                DownloadRequest
                                                    .Builder(mediaMetadata.id, mediaMetadata.id.toUri())
                                                    .setCustomCacheKey(mediaMetadata.id)
                                                    .setData(mediaMetadata.title.toByteArray())
                                                    .build()
                                            DownloadService.sendAddDownload(
                                                context,
                                                ExoDownloadService::class.java,
                                                downloadRequest,
                                                false,
                                            )
                                            onDismiss()
                                        }
                                    )
                                }
                            }
                        )
                        add(
                            MenuItemData(
                                title = { Text(text = stringResource(R.string.export_to_device)) },
                                description = { Text(text = stringResource(R.string.download_as_audio_file)) },
                                icon = {
                                    Icon(
                                        painter = painterResource(R.drawable.download),
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp)
                                    )
                                },
                                onClick = {
                                    val exportSong = librarySong ?: Song(
                                        song = mediaMetadata.toSongEntity(),
                                        artists = mediaMetadata.artists.map { ArtistEntity(it.id ?: "", it.name) },
                                        album = mediaMetadata.album?.let { AlbumEntity(id = it.id, title = it.title, duration = 0, songCount = 0) }
                                    )
                                    audioExportManager.openSingleExport(exportSong)
                                    onDismiss()
                                }
                            )
                        )
                    }
                    add(
                        MenuItemData(
                            title = { Text(text = stringResource(R.string.refetch)) },
                            description = { Text(text = stringResource(R.string.refetch_audio_desc)) },
                            icon = {
                                Icon(
                                    painter = painterResource(R.drawable.sync),
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(24.dp)
                                        .graphicsLayer(rotationZ = refetchRotation)
                                )
                            },
                            modifier = Modifier.testTag("player_menu_refetch_audio"),
                            onClick = {
                                refetchIconDegree -= 360f
                                Toast.makeText(context, R.string.refetching_audio, Toast.LENGTH_SHORT).show()
                                playerConnection.refetchAudio(mediaMetadata.id)
                                onDismiss()
                            }
                        )
                    )
                }
            )
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }

        item {
            MenuGroup(
                items = buildList {
                    if (librarySong?.song?.inLibrary != null) {
                        add(
                            MenuItemData(
                                title = { Text(text = stringResource(R.string.remove_from_library)) },
                                icon = {
                                    Icon(
                                        painter = painterResource(R.drawable.library_add_check),
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp)
                                    )
                                },
                                onClick = {
                                    database.query {
                                        inLibrary(mediaMetadata.id, null)
                                    }
                                }
                            )
                        )
                    } else {
                        add(
                            MenuItemData(
                                title = { Text(text = stringResource(R.string.add_to_library)) },
                                icon = {
                                    Icon(
                                        painter = painterResource(R.drawable.library_add),
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp)
                                    )
                                },
                                onClick = {
                                    database.transaction {
                                        insert(mediaMetadata)
                                        inLibrary(mediaMetadata.id, LocalDateTime.now())
                                    }
                                }
                            )
                        )
                    }

                    add(
                        MenuItemData(
                            title = { Text(text = stringResource(R.string.details)) },
                            description = { Text(text = stringResource(R.string.details_desc)) },
                            icon = {
                                Icon(
                                    painter = painterResource(R.drawable.info),
                                    contentDescription = null,
                                    modifier = Modifier.size(24.dp)
                                )
                            },
                            onClick = {
                                showMediaInfoSheet = true
                            }
                        )
                    )

                    if (!com.cgens67.avidtune.local.isLocalMediaId(mediaMetadata.id)) {
                        add(
                            MenuItemData(
                                title = { Text(text = stringResource(if (isLiveStream) R.string.live_chat else R.string.comments)) },
                                icon = {
                                    Icon(
                                        painter = painterResource(R.drawable.chat_msg),
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp)
                                    )
                                },
                                onClick = {
                                    showCommentsSheet = true
                                }
                            )
                        )
                    }

                    if (isQueueTrigger != true) {
                        add(
                            MenuItemData(
                                title = {
                                    Text(
                                        text = stringResource(
                                            if (isVideoTrack && !isAudioOnly) R.string.switch_to_audio
                                            else R.string.switch_to_video
                                        )
                                    )
                                },
                                icon = {
                                    Icon(
                                        painter = painterResource(
                                            if (isVideoTrack && !isAudioOnly) R.drawable.music_note
                                            else R.drawable.play
                                        ),
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp)
                                    )
                                },
                                onClick = {
                                    if (isVideoTrack && isAudioOnly) {
                                        MusicVideoEngine.setAudioOnlyForTrack(mediaMetadata.id, false)
                                    } else if (isVideoTrack) {
                                        playerConnection.switchVersion(
                                            wantVideo = false,
                                            onNotFound = {
                                                MusicVideoEngine.setAudioOnlyForTrack(mediaMetadata.id, true)
                                            }
                                        )
                                    } else {
                                        playerConnection.switchVersion(
                                            wantVideo = true,
                                            onNotFound = {
                                                Toast.makeText(
                                                    context,
                                                    R.string.no_results_found,
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        )
                                    }
                                    onDismiss()
                                }
                            )
                        )
                        if (showsVideo && videoQuality.heights.size >= 2) {
                            add(
                                MenuItemData(
                                    title = { Text(text = stringResource(R.string.video_quality)) },
                                    icon = {
                                        Icon(
                                            painter = painterResource(R.drawable.tune),
                                            contentDescription = null,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    },
                                    onClick = { showVideoQualitySheet = true }
                                )
                            )
                        }
                        add(
                            MenuItemData(
                                title = { Text(text = stringResource(R.string.sleep_timer)) },
                                description = {
                                    Text(
                                        text = if (sleepTimerEnabled) {
                                            if (playerConnection.service.sleepTimer.pauseWhenSongEnd) {
                                                stringResource(R.string.end_of_song)
                                            } else {
                                                makeTimeString(sleepTimerTimeLeft)
                                            }
                                        } else {
                                            stringResource(R.string.sleep_timer_desc)
                                        }
                                    )
                                },
                                icon = {
                                    Icon(
                                        painter = painterResource(R.drawable.bedtime),
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp),
                                        tint = if (sleepTimerEnabled) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                },
                                onClick = {
                                    showSleepTimerDialog = true
                                }
                            )
                        )
                        if (abLoopEnabled && !isLiveStream) {
                            add(
                                MenuItemData(
                                    title = { Text(text = stringResource(R.string.ab_loop)) },
                                    description = {
                                        Text(
                                            text = if (activeAbLoop.hasAnyPoint) {
                                                formatAbLoopSummary(activeAbLoop)
                                            } else {
                                                stringResource(R.string.ab_loop_desc)
                                            }
                                        )
                                    },
                                    icon = {
                                        Icon(
                                            painter = painterResource(
                                                if (activeAbLoop.isActive) R.drawable.repeat_on else R.drawable.repeat
                                            ),
                                            contentDescription = null,
                                            modifier = Modifier.size(24.dp),
                                            tint = if (activeAbLoop.hasAnyPoint) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                    },
                                    modifier = Modifier.testTag("player_menu_ab_loop"),
                                    onClick = { showAbLoopSheet = true }
                                )
                            )
                        }
                        add(
                            MenuItemData(
                                title = { Text(text = stringResource(R.string.output_devices)) },
                                description = {
                                    Text(
                                        text = if (ecosystemStatus.isCasting && !ecosystemStatus.activeCastDeviceName.isNullOrBlank()) {
                                            stringResource(
                                                R.string.playback_destination_casting,
                                                ecosystemStatus.activeCastDeviceName!!
                                            )
                                        } else {
                                            ecosystemStatus.activeOutputName
                                                ?: stringResource(R.string.playback_destination_local)
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                icon = {
                                    Icon(
                                        painter = painterResource(
                                            if (ecosystemStatus.isCasting) R.drawable.waves else R.drawable.volume_up
                                        ),
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp),
                                        tint = if (ecosystemStatus.isCasting) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                },
                                onClick = {
                                    showDeviceOutputSheet = true
                                }
                            )
                        )
                        add(
                            MenuItemData(
                                title = { Text(text = stringResource(R.string.equalizer)) },
                                description = { Text(text = stringResource(R.string.in_app_audio_effects_and_eq)) },
                                icon = {
                                    Icon(
                                        painter = painterResource(R.drawable.equalizer),
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp)
                                    )
                                },
                                onClick = {
                                    playerBottomSheetState.collapseSoft()
                                    onDismiss()
                                    navController.navigate("settings/equalizer")
                                }
                            )
                        )
                        add(
                            MenuItemData(
                                title = { Text(text = stringResource(R.string.advanced)) },
                                description = { Text(text = stringResource(R.string.advanced_desc)) },
                                icon = {
                                    Icon(
                                        painter = painterResource(R.drawable.tune),
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp)
                                    )
                                },
                                onClick = {
                                    showPitchTempoSheet = true
                                }
                            )
                        )
                    }
                }
            )
        }
    }
}

@Composable
fun TempoPitchBottomSheet(onDismiss: () -> Unit) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val coroutineScope = rememberCoroutineScope()

    var tempo by remember {
        mutableFloatStateOf(playerConnection.player.playbackParameters.speed)
    }
    var pitch by remember {
        mutableFloatStateOf(playerConnection.player.playbackParameters.pitch)
    }

    var isMerged by rememberSaveable {
        mutableStateOf(false)
    }

    val updatePlaybackParameters = {
        playerConnection.player.playbackParameters =
            PlaybackParameters(tempo, pitch)
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val dismissWithAnimation = {
        coroutineScope.launch {
            sheetState.hide()
        }.invokeOnCompletion {
            onDismiss()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { BottomSheetDefaults.DragHandle() },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(com.cgens67.avidtune.rememberAppSystemBarsInsets().only(WindowInsetsSides.Bottom))
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.tempo_and_pitch),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
            ) {
                ToggleButton(
                    checked = !isMerged,
                    onCheckedChange = { if (it) isMerged = false },
                    modifier = Modifier
                        .weight(1f)
                        .semantics { role = Role.RadioButton },
                    shapes = ButtonGroupDefaults.connectedLeadingButtonShapes()
                ) {
                    Text(
                        text = stringResource(R.string.separate),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                ToggleButton(
                    checked = isMerged,
                    onCheckedChange = {
                        if (it) {
                            isMerged = true
                            pitch = tempo
                            updatePlaybackParameters()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .semantics { role = Role.RadioButton },
                    shapes = ButtonGroupDefaults.connectedTrailingButtonShapes()
                ) {
                    Text(
                        text = stringResource(R.string.merged),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            AnimatedContent(
                targetState = isMerged,
                transitionSpec = {
                    (fadeIn(animationSpec = tween(250)) + expandVertically(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)))
                        .togetherWith(
                            fadeOut(animationSpec = tween(200)) + shrinkVertically(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow))
                        )
                },
                label = "tempoPitchModeTransition"
            ) { merged ->
                if (merged) {
                    Column(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ContinuousValueAdjuster(
                            title = stringResource(R.string.tempo_and_pitch),
                            icon = R.drawable.speed,
                            value = tempo,
                            valueRange = 0.25f..3.0f,
                            onValueChange = {
                                tempo = it
                                pitch = it
                                updatePlaybackParameters()
                            },
                            valueText = { String.format(java.util.Locale.US, "%.2fx", it) },
                            buttonStep = 0.05f
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        ContinuousValueAdjuster(
                            title = stringResource(R.string.tempo),
                            icon = R.drawable.speed,
                            value = tempo,
                            valueRange = 0.25f..3.0f,
                            onValueChange = {
                                tempo = it
                                updatePlaybackParameters()
                            },
                            valueText = { String.format(java.util.Locale.US, "%.2fx", it) },
                            buttonStep = 0.05f
                        )

                        ContinuousValueAdjuster(
                            title = stringResource(R.string.pitch),
                            icon = R.drawable.discover_tune,
                            value = pitch,
                            valueRange = 0.25f..3.0f,
                            onValueChange = {
                                pitch = it
                                updatePlaybackParameters()
                            },
                            valueText = { String.format(java.util.Locale.US, "%.2fx", it) },
                            buttonStep = 0.05f
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            val actionButtonShapes = ButtonDefaults.shapes(
                shape = CircleShape,
                pressedShape = RoundedCornerShape(14.dp),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        tempo = 1f
                        pitch = 1f
                        updatePlaybackParameters()
                    },
                    shapes = actionButtonShapes,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.reset))
                }

                Button(
                    onClick = { dismissWithAnimation() },
                    shapes = actionButtonShapes,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(android.R.string.ok))
                }
            }
        }
    }
}

@Composable
fun ContinuousValueAdjuster(
    title: String,
    @DrawableRes icon: Int,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    valueText: (Float) -> String,
    buttonStep: Float,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp).padding(end = 8.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = valueText(value),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalIconButton(
                onClick = {
                    val newValue = kotlin.math.round((value - buttonStep) * 100) / 100f
                    onValueChange(newValue.coerceIn(valueRange))
                },
                shapes = IconButtonDefaults.shapes(),
            ) {
                Icon(
                    painter = painterResource(R.drawable.remove),
                    contentDescription = stringResource(R.string.decrease),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }

            Slider(
                value = value,
                onValueChange = { newValue ->
                    onValueChange(kotlin.math.round(newValue * 100) / 100f)
                },
                valueRange = valueRange,
                modifier = Modifier.weight(1f)
            )

            FilledTonalIconButton(
                onClick = {
                    val newValue = kotlin.math.round((value + buttonStep) * 100) / 100f
                    onValueChange(newValue.coerceIn(valueRange))
                },
                shapes = IconButtonDefaults.shapes(),
            ) {
                Icon(
                    painter = painterResource(R.drawable.add),
                    contentDescription = stringResource(R.string.increase),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}