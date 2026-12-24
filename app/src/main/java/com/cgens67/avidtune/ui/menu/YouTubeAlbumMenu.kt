package com.cgens67.avidtune.ui.menu

import android.annotation.SuppressLint
import android.content.Intent
import androidx.compose.foundation.Image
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import androidx.navigation.NavController
import com.cgens67.innertube.YouTube
import com.cgens67.innertube.models.AlbumItem
import com.cgens67.avidtune.LocalAudioExportManager
import com.cgens67.avidtune.LocalDatabase
import com.cgens67.avidtune.LocalDownloadUtil
import com.cgens67.avidtune.LocalPlayerConnection
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.ListItemHeight
import com.cgens67.avidtune.constants.ListThumbnailSize
import com.cgens67.avidtune.db.entities.Song
import com.cgens67.avidtune.extensions.toMediaItem
import com.cgens67.avidtune.playback.ExoDownloadService
import com.cgens67.avidtune.playback.queues.YouTubeAlbumRadio
import com.cgens67.avidtune.ui.component.AlbumArtistsDialog
import com.cgens67.avidtune.ui.component.ListDialog
import com.cgens67.avidtune.ui.component.ListItem
import com.cgens67.avidtune.ui.component.SongListItem
import com.cgens67.avidtune.ui.component.YouTubeListItem
import com.cgens67.avidtune.ui.component.MenuItemData
import com.cgens67.avidtune.ui.component.MenuGroup
import com.cgens67.avidtune.ui.component.NewAction
import com.cgens67.avidtune.ui.component.NewActionGrid
import com.cgens67.avidtune.ui.component.extractAlbumTrackArtists
import com.cgens67.avidtune.ui.component.isVariousArtistsName
import com.cgens67.avidtune.ui.component.resolveDominantAlbumTrackArtist
import com.cgens67.avidtune.utils.reportException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("MutableCollectionMutableState")
@Composable
fun ColumnScope.YouTubeAlbumMenu(
    albumItem: AlbumItem,
    navController: NavController,
    onDismiss: () -> Unit,
    fallbackArtistId: String? = null,
    fallbackArtistName: String? = null,
) {
    val context = LocalContext.current
    val database = LocalDatabase.current
    val downloadUtil = LocalDownloadUtil.current
    val audioExportManager = LocalAudioExportManager.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val album by database.albumWithSongs(albumItem.id).collectAsState(initial = null)
    val coroutineScope = rememberCoroutineScope()

    var isFetchingAlbum by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        database.album(albumItem.id).collect { existingAlbum ->
            if (existingAlbum == null) {
                isFetchingAlbum = true
                YouTube
                    .album(albumItem.id)
                    .onSuccess { albumPage ->
                        database.transaction {
                            insert(albumPage)
                        }
                    }.onFailure {
                        reportException(it)
                    }
                isFetchingAlbum = false
            }
        }
    }

    var downloadState by remember {
        mutableIntStateOf(Download.STATE_STOPPED)
    }

    LaunchedEffect(album) {
        val songs = album?.songs?.map { it.id } ?: return@LaunchedEffect
        downloadUtil.downloads.collect { downloads ->
            downloadState =
                if (songs.all { downloads[it]?.state == Download.STATE_COMPLETED }) {
                    Download.STATE_COMPLETED
                } else if (songs.all {
                        downloads[it]?.state == Download.STATE_QUEUED ||
                                downloads[it]?.state == Download.STATE_DOWNLOADING ||
                                downloads[it]?.state == Download.STATE_COMPLETED
                    }
                ) {
                    Download.STATE_DOWNLOADING
                } else {
                    Download.STATE_STOPPED
                }
        }
    }

    var showChoosePlaylistDialog by rememberSaveable {
        mutableStateOf(false)
    }

    var showErrorPlaylistAddDialog by rememberSaveable {
        mutableStateOf(false)
    }

    val notAddedList by remember {
        mutableStateOf(mutableListOf<Song>())
    }

    AddToPlaylistDialog(
        isVisible = showChoosePlaylistDialog,
        onGetSong = { playlist ->
            coroutineScope.launch(Dispatchers.IO) {
                playlist.playlist.browseId?.let { playlistId ->
                    album?.album?.playlistId?.let { addPlaylistId ->
                        YouTube.addPlaylistToPlaylist(playlistId, addPlaylistId)
                    }
                }
            }
            album?.songs?.map { it.id }.orEmpty()
        },
        onDismiss = { showChoosePlaylistDialog = false }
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
                        Image(
                            painter = painterResource(R.drawable.close),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onBackground),
                            modifier = Modifier.size(ListThumbnailSize),
                        )
                    },
                    modifier =
                        Modifier
                            .clickable { showErrorPlaylistAddDialog = false },
                )
            }

            items(notAddedList) { song ->
                SongListItem(song = song)
            }
        }
    }

    var showSelectArtistDialog by rememberSaveable {
        mutableStateOf(false)
    }

    var showAlbumArtistsDialog by rememberSaveable {
        mutableStateOf(false)
    }

    val variousArtistsLabel = stringResource(R.string.various_artists)
    val albumSongs = album?.songs.orEmpty()
    val albumTrackArtists = remember(albumSongs, albumItem.title, variousArtistsLabel) {
        extractAlbumTrackArtists(
            songs = albumSongs,
            albumTitle = albumItem.title,
            localizedVariousLabel = variousArtistsLabel,
        )
    }
    val dominantTrackArtist = remember(albumTrackArtists, albumSongs.size) {
        resolveDominantAlbumTrackArtist(albumTrackArtists, albumSongs.size)
    }

    val itemListedArtists = albumItem.artists.orEmpty().map { it.name to it.id }
    val fetchedListedArtists = album?.artists.orEmpty().map { it.name to it.id }
    val itemNonVarious = itemListedArtists.filterNot { isVariousArtistsName(it.first, variousArtistsLabel) }
    val fetchedNonVarious = fetchedListedArtists.filterNot { isVariousArtistsName(it.first, variousArtistsLabel) }
    val rawListedArtists = itemListedArtists.ifEmpty { fetchedListedArtists }
    val nonVariousListed = when {
        fetchedNonVarious.size > itemNonVarious.size -> fetchedNonVarious.map { (name, id) ->
            val resolvedId = id.takeIf { it.isNotBlank() }
                ?: itemNonVarious.firstOrNull { it.first.equals(name, ignoreCase = true) }?.second?.takeIf { it.isNotBlank() }
                ?: albumTrackArtists.firstOrNull { it.name.equals(name, ignoreCase = true) }?.id?.takeIf { it.isNotBlank() }
            name to resolvedId
        }
        itemNonVarious.isNotEmpty() -> itemNonVarious.map { (name, id) ->
            val resolvedId = id?.takeIf { it.isNotBlank() }
                ?: fetchedNonVarious.firstOrNull { it.first.equals(name, ignoreCase = true) }?.second?.takeIf { it.isNotBlank() }
                ?: albumTrackArtists.firstOrNull { it.name.equals(name, ignoreCase = true) }?.id?.takeIf { it.isNotBlank() }
            name to resolvedId
        }
        else -> emptyList()
    }
    val fallbackPair = if (
        !fallbackArtistName.isNullOrBlank() &&
        !isVariousArtistsName(fallbackArtistName, variousArtistsLabel)
    ) {
        val resolvedFallbackId = fallbackArtistId?.takeIf { it.isNotBlank() }
            ?: nonVariousListed.firstOrNull { it.first.equals(fallbackArtistName, ignoreCase = true) }?.second?.takeIf { it.isNotBlank() }
            ?: albumTrackArtists.firstOrNull { it.name.equals(fallbackArtistName, ignoreCase = true) }?.id?.takeIf { it.isNotBlank() }
        fallbackArtistName to resolvedFallbackId
    } else {
        null
    }
    val effectiveArtists = when {
        nonVariousListed.isNotEmpty() -> nonVariousListed
        fallbackPair != null -> listOf(fallbackPair)
        dominantTrackArtist != null -> listOf(dominantTrackArtist.name to dominantTrackArtist.id)
        else -> emptyList()
    }

    if (showSelectArtistDialog) {
        val selectableArtists = effectiveArtists.ifEmpty {
            album?.artists.orEmpty().map { it.name to it.id }
        }
        ListDialog(
            onDismiss = { showSelectArtistDialog = false },
        ) {
            items(
                items = selectableArtists,
                key = { (name, id) -> id?.takeIf { it.isNotBlank() } ?: "name:$name" },
            ) { (artistName, artistId) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier
                            .height(ListItemHeight)
                            .clickable {
                                if (isVariousArtistsName(artistName, variousArtistsLabel)) {
                                    showSelectArtistDialog = false
                                    showAlbumArtistsDialog = true
                                } else if (!artistId.isNullOrBlank()) {
                                    navController.navigate("artist/$artistId")
                                    showSelectArtistDialog = false
                                    onDismiss()
                                } else {
                                    showSelectArtistDialog = false
                                    showAlbumArtistsDialog = true
                                }
                            }
                            .padding(horizontal = 12.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier =
                            Modifier
                                .fillParentMaxWidth()
                                .height(ListItemHeight)
                                .padding(horizontal = 24.dp),
                    ) {
                        Text(
                            text = artistName,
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

    if (showAlbumArtistsDialog) {
        AlbumArtistsDialog(
            artists = albumTrackArtists,
            albumTitle = albumItem.title,
            isLoading = isFetchingAlbum && albumSongs.isEmpty(),
            onArtistClick = { entry ->
                showAlbumArtistsDialog = false
                onDismiss()
                if (entry.id.isNotBlank()) {
                    navController.navigate("artist/${entry.id}")
                }
            },
            onDismiss = { showAlbumArtistsDialog = false },
        )
    }

    YouTubeListItem(
        item = albumItem,
        badges = {},
        trailingContent = {
            IconButton(
                onClick = {
                    database.query {
                        album?.album?.toggleLike()?.let(::update)
                    }
                },
            ) {
                Icon(
                    painter = painterResource(if (album?.album?.bookmarkedAt != null) R.drawable.favorite else R.drawable.favorite_border),
                    tint = if (album?.album?.bookmarkedAt != null) MaterialTheme.colorScheme.error else LocalContentColor.current,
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
                            playerConnection.playQueue(YouTubeAlbumRadio(albumItem.playlistId))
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
                            val intent = Intent().apply {
                                action = Intent.ACTION_SEND
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, albumItem.shareLink)
                            }
                            context.startActivity(Intent.createChooser(intent, null))
                            onDismiss()
                        }
                    )
                ),
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 16.dp)
            )
        }

        // Grupo: Ver artista
        if (rawListedArtists.isNotEmpty() || albumTrackArtists.isNotEmpty() || fallbackPair != null) {
            item {
                MenuGroup(
                    items = listOf(
                        MenuItemData(
                            title = { Text(text = stringResource(R.string.view_artist)) },
                            description = {
                                val descriptionText = when {
                                    effectiveArtists.isNotEmpty() -> effectiveArtists.joinToString { it.first }
                                    else -> variousArtistsLabel
                                }
                                Text(
                                    text = descriptionText,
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
                                when {
                                    effectiveArtists.size == 1 -> {
                                        val singleId = effectiveArtists[0].second
                                        if (!singleId.isNullOrBlank()) {
                                            navController.navigate("artist/$singleId")
                                            onDismiss()
                                        } else {
                                            showAlbumArtistsDialog = true
                                        }
                                    }
                                    effectiveArtists.size > 1 -> {
                                        showSelectArtistDialog = true
                                    }
                                    else -> {
                                        showAlbumArtistsDialog = true
                                    }
                                }
                            }
                        )
                    )
                )
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }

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
                            album
                                ?.songs
                                ?.map { it.toMediaItem() }
                                ?.let(playerConnection::playNext)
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
                            album
                                ?.songs
                                ?.map { it.toMediaItem() }
                                ?.let(playerConnection::addToQueue)
                            onDismiss()
                        }
                    )
                )
            )
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }

        // Grupo: Descarga
        item {
            MenuGroup(
                items = listOf(
                    when (downloadState) {
                        Download.STATE_COMPLETED -> {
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
                                    album?.songs?.forEach { song ->
                                        DownloadService.sendRemoveDownload(
                                            context,
                                            ExoDownloadService::class.java,
                                            song.id,
                                            false,
                                        )
                                    }
                                }
                            )
                        }

                        Download.STATE_QUEUED, Download.STATE_DOWNLOADING -> {
                            MenuItemData(
                                title = { Text(text = stringResource(R.string.downloading)) },
                                icon = {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(24.dp),
                                        strokeWidth = 2.dp
                                    )
                                },
                                onClick = {
                                    album?.songs?.forEach { song ->
                                        DownloadService.sendRemoveDownload(
                                            context,
                                            ExoDownloadService::class.java,
                                            song.id,
                                            false,
                                        )
                                    }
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
                                    album?.songs?.forEach { song ->
                                        val downloadRequest =
                                            DownloadRequest
                                                .Builder(song.id, song.id.toUri())
                                                .setCustomCacheKey(song.id)
                                                .setData(song.song.title.toByteArray())
                                                .build()
                                        DownloadService.sendAddDownload(
                                            context,
                                            ExoDownloadService::class.java,
                                            downloadRequest,
                                            false,
                                        )
                                    }
                                }
                            )
                        }
                    },
                    MenuItemData(
                        title = { Text(text = stringResource(R.string.batch_export_to_device)) },
                        icon = {
                            Icon(
                                painter = painterResource(R.drawable.download),
                                contentDescription = null,
                                modifier = Modifier.size(24.dp)
                            )
                        },
                        onClick = {
                            val albumSongs = album?.songs
                            if (!albumSongs.isNullOrEmpty()) {
                                audioExportManager.openBatchExport(
                                    title = albumItem.title,
                                    songs = albumSongs,
                                    subfolderDefault = albumItem.title,
                                    preserveTrackNumbers = true,
                                )
                                onDismiss()
                            }
                        }
                    )
                )
            )
        }
    }
}