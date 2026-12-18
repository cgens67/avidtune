package com.cgens67.avidtune.ui.menu

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.cgens67.innertube.YouTube
import com.cgens67.innertube.models.SongItem
import com.cgens67.avidtune.LocalAudioExportManager
import com.cgens67.avidtune.LocalDatabase
import com.cgens67.avidtune.LocalDownloadUtil
import com.cgens67.avidtune.LocalPlayerConnection
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.ListItemHeight
import com.cgens67.avidtune.constants.ListThumbnailSize
import com.cgens67.avidtune.constants.ThumbnailCornerRadius
import com.cgens67.avidtune.db.entities.SongEntity
import com.cgens67.avidtune.extensions.toMediaItem
import com.cgens67.avidtune.models.MediaMetadata
import com.cgens67.avidtune.models.toMediaMetadata
import com.cgens67.avidtune.models.toSong
import com.cgens67.avidtune.playback.ExoDownloadService
import com.cgens67.avidtune.playback.queues.YouTubeQueue
import com.cgens67.avidtune.ui.component.ListDialog
import com.cgens67.avidtune.ui.component.ListItem
import com.cgens67.avidtune.ui.component.LocalBottomSheetPageState
import com.cgens67.avidtune.ui.component.MenuItemData
import com.cgens67.avidtune.ui.component.MenuGroup
import com.cgens67.avidtune.ui.component.NewAction
import com.cgens67.avidtune.ui.component.NewActionGrid
import com.cgens67.avidtune.utils.ShareUtils
import com.cgens67.avidtune.utils.joinByBullet
import com.cgens67.avidtune.utils.makeTimeString
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDateTime

@SuppressLint("MutableCollectionMutableState")
@Composable
fun ColumnScope.YouTubeSongMenu(
    song: SongItem,
    navController: NavController,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val database = LocalDatabase.current
    val audioExportManager = LocalAudioExportManager.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val bottomSheetPageState = LocalBottomSheetPageState.current
    val librarySong by database.song(song.id).collectAsState(initial = null)
    val download by LocalDownloadUtil.current.getDownload(song.id).collectAsState(initial = null)
    val isLivePlayback by playerConnection.isLivePlayback.collectAsState()
    val currentLiveMetadata by playerConnection.mediaMetadata.collectAsState()
    val isLiveStream = playerConnection.service.isMediaLive(song.id) ||
        (isLivePlayback && currentLiveMetadata?.id == song.id)
    val coroutineScope = rememberCoroutineScope()
    val initialArtists =
        remember(song.artists, song.album) {
            song.artists.mapNotNull { artist ->
                val artistId = artist.id?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                if (
                    artistId.startsWith("MPSP") ||
                    artistId.startsWith("MPREb_") ||
                    artistId == song.album?.id
                ) {
                    return@mapNotNull null
                }
                MediaMetadata.Artist(id = artistId, name = artist.name)
            }
        }

    var resolvedPodcastArtists by remember(song.id) {
        mutableStateOf<List<MediaMetadata.Artist>>(emptyList())
    }

    LaunchedEffect(song.id, song.album?.id, initialArtists) {
        if (initialArtists.isEmpty() && (song.album?.id?.startsWith("MPSP") == true || song.artists.isEmpty())) {
            val info = withContext(Dispatchers.IO) {
                YouTube.getMediaInfo(song.id).getOrNull()
            }
            val authorId = info?.authorId?.takeIf {
                it.isNotBlank() &&
                    !it.startsWith("MPSP") &&
                    !it.startsWith("MPREb_") &&
                    it != song.album?.id
            }
            val songAlbum = song.album
            var authorName = info?.author?.trim()?.takeIf {
                it.isNotEmpty() && (songAlbum == null || !it.equals(songAlbum.name.trim(), ignoreCase = true))
            }
            if (authorName == null && songAlbum != null) {
                val parts = songAlbum.name.split(Regex("\\s*[|–—]\\s*|\\s+-\\s+"))
                if (parts.size >= 2) {
                    val candidate = parts.last().trim()
                    if (candidate.isNotEmpty() && !candidate.equals(songAlbum.name.trim(), ignoreCase = true)) {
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
        remember(song.artists, song.album) {
            val albumTitle = song.album?.name?.trim()
            song.artists.filter { artist ->
                val artistId = artist.id?.takeIf { it.isNotBlank() }
                if (artistId != null) {
                    !artistId.startsWith("MPSP") &&
                        !artistId.startsWith("MPREb_") &&
                        artistId != song.album?.id
                } else {
                    artist.name.isNotBlank() &&
                        (albumTitle == null || !artist.name.trim().equals(albumTitle, ignoreCase = true))
                }
            }.map { MediaMetadata.Artist(id = it.id, name = it.name) }
        }

    val artists =
        remember(initialArtists, resolvedPodcastArtists) {
            initialArtists.ifEmpty { resolvedPodcastArtists }
        }

    val displayArtists =
        remember(cleanedDisplayArtists, resolvedPodcastArtists) {
            cleanedDisplayArtists.ifEmpty { resolvedPodcastArtists }
        }

    var showChoosePlaylistDialog by rememberSaveable {
        mutableStateOf(false)
    }

    val notAddedList by remember {
        mutableStateOf(mutableListOf<MediaMetadata>())
    }

    AddToPlaylistDialog(
        isVisible = showChoosePlaylistDialog,
        onGetSong = { playlist ->
            database.transaction {
                insert(song.toMediaMetadata())
            }
            coroutineScope.launch(Dispatchers.IO) {
                playlist.playlist.browseId?.let { browseId ->
                    YouTube.addToPlaylist(browseId, song.id)
                }
            }
            listOf(song.id)
        },
        onDismiss = { showChoosePlaylistDialog = false }
    )

    var showSelectArtistDialog by rememberSaveable {
        mutableStateOf(false)
    }

    if (showSelectArtistDialog) {
        ListDialog(
            onDismiss = { showSelectArtistDialog = false },
        ) {
            items(artists) { artist ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier
                            .height(ListItemHeight)
                            .clickable {
                                navController.navigate("artist/${artist.id}")
                                showSelectArtistDialog = false
                                onDismiss()
                            }
                            .padding(horizontal = 12.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier =
                            Modifier
                                .fillParentMaxWidth()
                                .height(ListItemHeight)
                                .clickable {
                                    navController.navigate("artist/${artist.id}")
                                    showSelectArtistDialog = false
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
    }

    ListItem(
        title = song.title,
        subtitle =
            joinByBullet(
                displayArtists.joinToString { it.name },
                song.duration?.let { makeTimeString(it * 1000L) }
                    ?: if (isLiveStream) stringResource(R.string.live_badge) else null,
            ),
        thumbnailContent = {
            AsyncImage(
                model = song.thumbnail,
                contentDescription = null,
                modifier =
                    Modifier
                        .size(ListThumbnailSize)
                        .clip(RoundedCornerShape(ThumbnailCornerRadius)),
            )
        },
        trailingContent = {
            IconButton(
                onClick = {
                    database.transaction {
                        librarySong.let { librarySong ->
                            if (librarySong == null) {
                                insert(song.toMediaMetadata(), SongEntity::toggleLike)
                            } else {
                                update(librarySong.song.toggleLike())
                            }
                        }
                    }
                },
            ) {
                Icon(
                    painter = painterResource(if (librarySong?.song?.liked == true) R.drawable.favorite else R.drawable.favorite_border),
                    tint = if (librarySong?.song?.liked == true) MaterialTheme.colorScheme.error else LocalContentColor.current,
                    contentDescription = null,
                )
            }
        },
    )

    Spacer(modifier = Modifier.height(20.dp))

    HorizontalDivider()

    Spacer(modifier = Modifier.height(12.dp))

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f, fill = false),
        contentPadding = PaddingValues(
            start = 0.dp,
            top = 0.dp,
            end = 0.dp,
            bottom = 8.dp + com.cgens67.avidtune.rememberAppSystemBarsInsets().asPaddingValues().calculateBottomPadding(),
        ),
    ) {
        // Grid de acciones principales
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
                            playerConnection.playQueue(YouTubeQueue.radio(song.toMediaMetadata(), isRadio = true))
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
                                videoId = song.id,
                                title = song.title
                            )
                            onDismiss()
                        }
                    )
                ),
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 16.dp)
            )
        }

        // Grupo: Ver artista y álbum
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
                                        navController.navigate("artist/${artists[0].id}")
                                        onDismiss()
                                    } else {
                                        showSelectArtistDialog = true
                                    }
                                }
                            )
                        )
                    }

                    song.album?.let { album ->
                        add(
                            MenuItemData(
                                title = { Text(text = stringResource(R.string.view_album)) },
                                description = {
                                    Text(
                                        text = album.name,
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
                                    val destination = if (album.id.startsWith("MPSP")) {
                                        "online_playlist/${album.id}"
                                    } else {
                                        "album/${album.id}"
                                    }
                                    navController.navigate(destination)
                                    onDismiss()
                                }
                            )
                        )
                    }
                }
            )
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }

        // Grupo: Reproducción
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
                            playerConnection.playNext(song.toMediaItem())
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
                            playerConnection.addToQueue((song.toMediaItem()))
                            onDismiss()
                        }
                    )
                )
            )
        }

        if (!isLiveStream) {
            item { Spacer(modifier = Modifier.height(12.dp)) }

            // Grupo: Descarga
            item {
                MenuGroup(
                    items = listOf(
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
                                            song.id,
                                            false,
                                        )
                                    }
                                )
                            }

                            androidx.media3.exoplayer.offline.Download.STATE_QUEUED,
                            androidx.media3.exoplayer.offline.Download.STATE_DOWNLOADING -> {
                                MenuItemData(
                                    title = { Text(text = stringResource(R.string.downloading)) },
                                    icon = {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(24.dp),
                                            strokeWidth = 2.dp
                                        )
                                    },
                                    onClick = {
                                        DownloadService.sendRemoveDownload(
                                            context,
                                            ExoDownloadService::class.java,
                                            song.id,
                                            false,
                                        )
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
                                            insert(song.toMediaMetadata())
                                        }
                                        val downloadRequest =
                                            DownloadRequest
                                                .Builder(song.id, song.id.toUri())
                                                .setCustomCacheKey(song.id)
                                                .setData(song.title.toByteArray())
                                                .build()
                                        DownloadService.sendAddDownload(
                                            context,
                                            ExoDownloadService::class.java,
                                            downloadRequest,
                                            false,
                                        )
                                    }
                                )
                            }
                        },
                        MenuItemData(
                            title = { Text(text = stringResource(R.string.export_to_device)) },
                            icon = {
                                Icon(
                                    painter = painterResource(R.drawable.download),
                                    contentDescription = null,
                                    modifier = Modifier.size(24.dp)
                                )
                            },
                            onClick = {
                                audioExportManager.openSingleExport(song.toMediaMetadata().toSong())
                                onDismiss()
                            }
                        )
                    )
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }

        // Grupo: Biblioteca
        item {
            MenuGroup(
                items = listOf(
                    if (librarySong?.song?.inLibrary != null) {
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
                                    inLibrary(song.id, null)
                                }
                            }
                        )
                    } else {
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
                                    insert(song.toMediaMetadata())
                                    inLibrary(song.id, LocalDateTime.now())
                                }
                            }
                        )
                    },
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
                            onDismiss()
                            bottomSheetPageState.show {
                                ShowMediaInfo(song.id) {
                                    bottomSheetPageState.dismiss()
                                }
                            }
                        }
                    )
                )
            )
        }
    }
}