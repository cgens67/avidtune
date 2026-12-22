@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)

package com.cgens67.avidtune.ui.screens.library

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.cgens67.avidtune.LocalDatabase
import com.cgens67.avidtune.LocalPlayerAwareWindowInsets
import com.cgens67.avidtune.LocalPlayerConnection
import com.cgens67.avidtune.R
import com.cgens67.avidtune.db.MusicDatabase
import com.cgens67.avidtune.local.LocalMediaItem
import com.cgens67.avidtune.local.LocalMediaManager
import com.cgens67.avidtune.local.localAlbumRoute
import com.cgens67.avidtune.local.localArtistRoute
import com.cgens67.avidtune.playback.queues.ListQueue
import com.cgens67.avidtune.ui.component.AlbumArtistsDialog
import com.cgens67.avidtune.ui.component.AlbumTrackArtistEntry
import com.cgens67.avidtune.ui.component.IconButton as AppIconButton
import com.cgens67.avidtune.ui.component.LocalBottomSheetPageState
import com.cgens67.avidtune.ui.component.isVariousArtistsName
import com.cgens67.avidtune.ui.menu.ShowMediaInfo
import com.cgens67.avidtune.ui.screens.settings.formatStorageSize
import com.cgens67.avidtune.ui.utils.backToMain
import com.cgens67.avidtune.utils.makeTimeString
import com.cgens67.innertube.pages.PageHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class LocalLikedSort {
    LIKED_ORDER,
    NAME,
    ARTIST,
    DURATION,
}

internal suspend fun toggleLocalSongLike(
    database: MusicDatabase,
    item: LocalMediaItem,
) {
    withContext(Dispatchers.IO) {
        database.transaction {
            val existing = getSongById(item.playbackMediaId)
            if (existing != null) {
                update(existing.song.toggleLike())
            } else {
                insert(LocalMediaManager.toMediaMetadata(item)) { it.toggleLike() }
            }
        }
    }
}

internal fun splitLocalArtistTokens(raw: String): List<String> {
    if (raw.isBlank()) return emptyList()
    return PageHelper.splitArtistNames(raw)
        .ifEmpty { listOf(raw.trim()) }
        .filter { it.isNotBlank() }
}

private fun matchesLocalArtist(item: LocalMediaItem, targetArtist: String): Boolean {
    val cleanTarget = targetArtist.trim()
    if (cleanTarget.isEmpty()) return false
    if (item.artist.trim().equals(cleanTarget, ignoreCase = true)) return true
    if (item.albumArtist.trim().equals(cleanTarget, ignoreCase = true)) return true
    val tokens = splitLocalArtistTokens(item.artist) + splitLocalArtistTokens(item.albumArtist)
    return tokens.any { it.equals(cleanTarget, ignoreCase = true) }
}

@Composable
fun LocalLikedScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val context = LocalContext.current
    val database = LocalDatabase.current
    val coroutineScope = rememberCoroutineScope()
    val playerConnection = LocalPlayerConnection.current
    val bottomSheetPageState = LocalBottomSheetPageState.current
    val currentMediaMetadata by (playerConnection?.mediaMetadata?.collectAsState()
        ?: remember { mutableStateOf(null) })

    val likedIds by database.likedLocalSongIds().collectAsState(initial = emptyList())
    val likedIdSet = remember(likedIds) { likedIds.toSet() }

    var allItems by remember { mutableStateOf<List<LocalMediaItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var sortBy by rememberSaveable { mutableStateOf(LocalLikedSort.LIKED_ORDER) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var searchVisible by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val cached = LocalMediaManager.loadItems(context)
        if (cached.isNotEmpty()) {
            allItems = cached
            isLoading = false
        }
        val scanned = LocalMediaManager.scanAllLocalMedia(context)
        allItems = scanned
        isLoading = false
        LocalMediaManager.itemsUpdates.collect { updated ->
            allItems = updated
        }
    }

    BackHandler(enabled = searchVisible) {
        searchVisible = false
        searchQuery = ""
    }

    val likedTracks = remember(allItems, likedIds, likedIdSet, searchQuery, sortBy) {
        val audioByPlaybackId = allItems
            .filter { !it.isVideo }
            .associateBy { it.playbackMediaId }
        val base = likedIds.mapNotNull { id -> audioByPlaybackId[id] }
            .ifEmpty {
                allItems.filter { !it.isVideo && it.playbackMediaId in likedIdSet }
            }

        val q = searchQuery.trim()
        val searched = if (q.isEmpty()) {
            base
        } else {
            base.filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.artist.contains(q, ignoreCase = true) ||
                    it.album.contains(q, ignoreCase = true)
            }
        }

        when (sortBy) {
            LocalLikedSort.LIKED_ORDER -> searched
            LocalLikedSort.NAME -> searched.sortedBy { it.title.lowercase() }
            LocalLikedSort.ARTIST -> searched.sortedWith(
                compareBy<LocalMediaItem> { it.artist.ifBlank { "zzz" }.lowercase() }
                    .thenBy { it.title.lowercase() },
            )
            LocalLikedSort.DURATION -> searched.sortedByDescending { it.durationSec }
        }
    }

    val likedQueueTitle = stringResource(R.string.local_liked_title)
    val playQueueAt: (Int, Boolean) -> Unit = remember(likedTracks, playerConnection, likedQueueTitle) {
        { startIdx, shuffle ->
            if (likedTracks.isNotEmpty()) {
                val ordered = if (shuffle) likedTracks.shuffled() else likedTracks
                val idx = if (shuffle) 0 else startIdx.coerceIn(0, ordered.lastIndex)
                playerConnection?.playQueue(
                    ListQueue(
                        title = likedQueueTitle,
                        items = ordered.map { LocalMediaManager.toAudioMediaItem(it) },
                        startIndex = idx,
                    ),
                )
            }
        }
    }

    val bottomPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding() + 24.dp
    val pillShapes = ButtonDefaults.shapes(
        shape = CircleShape,
        pressedShape = RoundedCornerShape(14.dp),
    )

    val appSystemBars = com.cgens67.avidtune.rememberAppSystemBarsInsets()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = appSystemBars,
        topBar = {
            TopAppBar(
                windowInsets = appSystemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                title = {
                    Text(
                        text = stringResource(R.string.local_liked_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    AppIconButton(
                        onClick = navController::navigateUp,
                        onLongClick = navController::backToMain,
                        modifier = Modifier.testTag("local_liked_back_button"),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.arrow_back),
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            searchVisible = !searchVisible
                            if (!searchVisible) searchQuery = ""
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("local_liked_search_button"),
                    ) {
                        Icon(
                            imageVector = if (searchVisible) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = stringResource(
                                if (searchVisible) R.string.local_files_clear_search else R.string.search,
                            ),
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { sortMenuExpanded = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("local_liked_sort_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Sort,
                                contentDescription = stringResource(R.string.local_files_sort_title),
                            )
                        }
                        DropdownMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false },
                            shape = RoundedCornerShape(20.dp),
                        ) {
                            val sortOptions = listOf(
                                LocalLikedSort.LIKED_ORDER to R.string.local_files_sort_recent,
                                LocalLikedSort.NAME to R.string.local_files_sort_name,
                                LocalLikedSort.ARTIST to R.string.local_files_sort_artist,
                                LocalLikedSort.DURATION to R.string.local_files_sort_duration,
                            )
                            sortOptions.forEach { (option, labelRes) ->
                                DropdownMenuItem(
                                    text = { Text(stringResource(labelRes)) },
                                    trailingIcon = if (sortBy == option) {
                                        { Icon(Icons.Rounded.Check, contentDescription = null) }
                                    } else null,
                                    onClick = {
                                        sortBy = option
                                        sortMenuExpanded = false
                                    },
                                )
                            }
                        }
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
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = paddingValues.calculateTopPadding() + 8.dp,
                bottom = bottomPadding,
                start = 16.dp,
                end = 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "liked_search") {
                AnimatedVisibility(
                    visible = searchVisible,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp)
                            .testTag("local_liked_search_input"),
                        placeholder = {
                            Text(
                                text = stringResource(R.string.local_files_search_hint),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null)
                        },
                        trailingIcon = if (searchQuery.isNotEmpty()) {
                            {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.local_files_clear_search),
                                    )
                                }
                            }
                        } else null,
                        singleLine = true,
                        shape = CircleShape,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            unfocusedBorderColor = Color.Transparent,
                        ),
                    )
                }
            }

            if (likedTracks.isNotEmpty()) {
                item(key = "liked_hero") {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.errorContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Favorite,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = pluralStringResource(R.plurals.n_song, likedTracks.size, likedTracks.size),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                val totalBytes = likedTracks.sumOf { it.sizeBytes.coerceAtLeast(0L) }
                                if (totalBytes > 0L) {
                                    Text(
                                        text = formatStorageSize(totalBytes),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            FilledTonalButton(
                                onClick = { playQueueAt(0, false) },
                                shapes = pillShapes,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .height(42.dp)
                                    .testTag("local_liked_play_all"),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.local_files_play_all))
                            }
                            FilledTonalIconButton(
                                onClick = { playQueueAt(0, true) },
                                shapes = IconButtonDefaults.shapes(),
                                modifier = Modifier
                                    .size(42.dp)
                                    .testTag("local_liked_shuffle"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shuffle,
                                    contentDescription = stringResource(R.string.local_files_shuffle),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (isLoading && allItems.isEmpty()) {
                item(key = "liked_loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }
            } else if (likedTracks.isEmpty()) {
                item(key = "liked_empty") {
                    LocalCollectionEmptyCard(
                        icon = Icons.Rounded.FavoriteBorder,
                        title = stringResource(R.string.local_liked_empty),
                        subtitle = stringResource(R.string.local_liked_empty_desc),
                    )
                }
            } else {
                itemsIndexed(
                    items = likedTracks,
                    key = { _, item -> item.uriString },
                ) { index, item ->
                    val isActive = currentMediaMetadata?.id == item.playbackMediaId
                    LocalTrackCollectionRow(
                        item = item,
                        trackBadge = null,
                        isActive = isActive,
                        isLiked = item.playbackMediaId in likedIdSet,
                        onClick = { playQueueAt(index, false) },
                        onToggleLike = {
                            coroutineScope.launch {
                                toggleLocalSongLike(database, item)
                            }
                        },
                        onPlayNext = {
                            playerConnection?.playNext(LocalMediaManager.toAudioMediaItem(item))
                        },
                        onAddToQueue = {
                            playerConnection?.addToQueue(listOf(LocalMediaManager.toAudioMediaItem(item)))
                        },
                        onViewAlbum = item.album.takeIf { it.isNotBlank() }?.let { albumTitle ->
                            { navController.navigate(localAlbumRoute(albumTitle)) }
                        },
                        onViewArtist = item.artist.takeIf { it.isNotBlank() }?.let { artist ->
                            {
                                val primary = splitLocalArtistTokens(artist).firstOrNull() ?: artist
                                navController.navigate(localArtistRoute(primary))
                            }
                        },
                        onShowDetails = {
                            bottomSheetPageState.show {
                                ShowMediaInfo(item.playbackMediaId) { bottomSheetPageState.dismiss() }
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun LocalAlbumScreen(
    albumName: String,
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val context = LocalContext.current
    val database = LocalDatabase.current
    val coroutineScope = rememberCoroutineScope()
    val playerConnection = LocalPlayerConnection.current
    val bottomSheetPageState = LocalBottomSheetPageState.current
    val currentMediaMetadata by (playerConnection?.mediaMetadata?.collectAsState()
        ?: remember { mutableStateOf(null) })

    val likedIds by database.likedLocalSongIds().collectAsState(initial = emptyList())
    val likedIdSet = remember(likedIds) { likedIds.toSet() }

    var allItems by remember { mutableStateOf<List<LocalMediaItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(albumName) {
        val cached = LocalMediaManager.loadItems(context)
        if (cached.isNotEmpty()) {
            allItems = cached
            isLoading = false
        } else {
            allItems = LocalMediaManager.scanAllLocalMedia(context)
            isLoading = false
        }
        LocalMediaManager.itemsUpdates.collect { updated ->
            allItems = updated
        }
    }

    val tracks = remember(allItems, albumName) {
        val target = albumName.trim()
        allItems.filter { !it.isVideo && it.album.trim().equals(target, ignoreCase = true) }
            .sortedWith(
                compareBy<LocalMediaItem> { if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE }
                    .thenBy { it.title.lowercase() },
            )
    }

    val variousArtistsLabel = stringResource(R.string.various_artists)
    val albumArtists = remember(tracks) {
        tracks.flatMap { track ->
            val preferred = track.albumArtist.ifBlank { track.artist }
            splitLocalArtistTokens(preferred)
        }.distinctBy { it.lowercase() }
    }
    val localTrackArtists = remember(tracks, variousArtistsLabel) {
        val counts = LinkedHashMap<String, Pair<String, Int>>()
        for (track in tracks) {
            val seenInTrack = HashSet<String>()
            for (rawName in splitLocalArtistTokens(track.artist)) {
                val clean = rawName.trim()
                if (clean.isEmpty() || isVariousArtistsName(clean, variousArtistsLabel)) continue
                val key = clean.lowercase()
                if (seenInTrack.add(key)) {
                    val prev = counts[key]
                    counts[key] = if (prev == null) clean to 1 else prev.first to (prev.second + 1)
                }
            }
        }
        counts.entries.map { (key, value) ->
            AlbumTrackArtistEntry(
                id = key,
                name = value.first,
                thumbnailUrl = null,
                trackCount = value.second,
            )
        }
    }
    var showLocalAlbumArtistsDialog by rememberSaveable { mutableStateOf(false) }

    if (showLocalAlbumArtistsDialog) {
        AlbumArtistsDialog(
            artists = localTrackArtists,
            albumTitle = albumName,
            onArtistClick = { entry ->
                showLocalAlbumArtistsDialog = false
                if (entry.name.isNotBlank()) {
                    navController.navigate(localArtistRoute(entry.name))
                }
            },
            onDismiss = { showLocalAlbumArtistsDialog = false },
        )
    }

    val playAlbumAt: (Int, Boolean) -> Unit = remember(tracks, playerConnection, albumName) {
        { startIdx, shuffle ->
            if (tracks.isNotEmpty()) {
                val ordered = if (shuffle) tracks.shuffled() else tracks
                val idx = if (shuffle) 0 else startIdx.coerceIn(0, ordered.lastIndex)
                playerConnection?.playQueue(
                    ListQueue(
                        title = albumName,
                        items = ordered.map { LocalMediaManager.toAudioMediaItem(it) },
                        startIndex = idx,
                    ),
                )
            }
        }
    }

    val bottomPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding() + 24.dp
    val pillShapes = ButtonDefaults.shapes(
        shape = CircleShape,
        pressedShape = RoundedCornerShape(14.dp),
    )

    val appSystemBars = com.cgens67.avidtune.rememberAppSystemBarsInsets()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = appSystemBars,
        topBar = {
            TopAppBar(
                windowInsets = appSystemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                title = {
                    Text(
                        text = albumName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    AppIconButton(
                        onClick = navController::navigateUp,
                        onLongClick = navController::backToMain,
                        modifier = Modifier.testTag("local_album_back_button"),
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
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = paddingValues.calculateTopPadding() + 8.dp,
                bottom = bottomPadding,
                start = 16.dp,
                end = 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (tracks.isNotEmpty()) {
                item(key = "local_album_hero") {
                    val coverUri = tracks.firstOrNull { !it.artworkUriString.isNullOrBlank() }?.resolvedArtworkUri
                    val yearText = tracks.firstNotNullOfOrNull { it.year.takeIf { y -> y.isNotBlank() } }
                    val totalDurationSec = tracks.sumOf { it.durationSec.coerceAtLeast(0) }

                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                LocalCollectionCoverBox(
                                    artworkUri = coverUri,
                                    fallbackIcon = Icons.Rounded.Album,
                                    modifier = Modifier.size(88.dp),
                                    cornerRadius = 20,
                                )

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.local_album_tracks),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = albumName,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val stats = buildList {
                                        if (yearText != null) add(yearText)
                                        add(pluralStringResource(R.plurals.n_song, tracks.size, tracks.size))
                                        if (totalDurationSec > 0) add(makeTimeString(totalDurationSec * 1000L))
                                    }.joinToString(" • ")
                                    Text(
                                        text = stats,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            if (albumArtists.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    albumArtists.forEach { artistName ->
                                        val isVarious = isVariousArtistsName(artistName, variousArtistsLabel)
                                        Surface(
                                            onClick = {
                                                if (isVarious && localTrackArtists.isNotEmpty()) {
                                                    showLocalAlbumArtistsDialog = true
                                                } else if (!isVarious) {
                                                    navController.navigate(localArtistRoute(artistName))
                                                }
                                            },
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Person,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                )
                                                Text(
                                                    text = artistName,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                FilledTonalButton(
                                    onClick = { playAlbumAt(0, false) },
                                    shapes = pillShapes,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("local_album_play_all"),
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.local_files_play_all))
                                }

                                FilledTonalButton(
                                    onClick = { playAlbumAt(0, true) },
                                    shapes = pillShapes,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("local_album_shuffle"),
                                ) {
                                    Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.local_files_shuffle))
                                }
                            }
                        }
                    }
                }
            }

            if (isLoading && tracks.isEmpty()) {
                item(key = "local_album_loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }
            } else if (tracks.isEmpty()) {
                item(key = "local_album_empty") {
                    LocalCollectionEmptyCard(
                        icon = Icons.Rounded.Album,
                        title = albumName,
                        subtitle = stringResource(R.string.local_files_album_unknown),
                    )
                }
            } else {
                itemsIndexed(
                    items = tracks,
                    key = { _, item -> item.uriString },
                ) { index, item ->
                    val isActive = currentMediaMetadata?.id == item.playbackMediaId
                    val trackNum = item.trackNumber.takeIf { it > 0 } ?: (index + 1)
                    LocalTrackCollectionRow(
                        item = item,
                        trackBadge = trackNum.toString(),
                        isActive = isActive,
                        isLiked = item.playbackMediaId in likedIdSet,
                        onClick = { playAlbumAt(index, false) },
                        onToggleLike = {
                            coroutineScope.launch {
                                toggleLocalSongLike(database, item)
                            }
                        },
                        onPlayNext = {
                            playerConnection?.playNext(LocalMediaManager.toAudioMediaItem(item))
                        },
                        onAddToQueue = {
                            playerConnection?.addToQueue(listOf(LocalMediaManager.toAudioMediaItem(item)))
                        },
                        onViewAlbum = null,
                        onViewArtist = item.artist.takeIf { it.isNotBlank() }?.let { artist ->
                            {
                                val primary = splitLocalArtistTokens(artist).firstOrNull() ?: artist
                                navController.navigate(localArtistRoute(primary))
                            }
                        },
                        onShowDetails = {
                            bottomSheetPageState.show {
                                ShowMediaInfo(item.playbackMediaId) { bottomSheetPageState.dismiss() }
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun LocalArtistScreen(
    artistName: String,
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val context = LocalContext.current
    val database = LocalDatabase.current
    val coroutineScope = rememberCoroutineScope()
    val playerConnection = LocalPlayerConnection.current
    val bottomSheetPageState = LocalBottomSheetPageState.current
    val currentMediaMetadata by (playerConnection?.mediaMetadata?.collectAsState()
        ?: remember { mutableStateOf(null) })

    val likedIds by database.likedLocalSongIds().collectAsState(initial = emptyList())
    val likedIdSet = remember(likedIds) { likedIds.toSet() }

    var allItems by remember { mutableStateOf<List<LocalMediaItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(artistName) {
        val cached = LocalMediaManager.loadItems(context)
        if (cached.isNotEmpty()) {
            allItems = cached
            isLoading = false
        } else {
            allItems = LocalMediaManager.scanAllLocalMedia(context)
            isLoading = false
        }
        LocalMediaManager.itemsUpdates.collect { updated ->
            allItems = updated
        }
    }

    val tracks = remember(allItems, artistName) {
        allItems.filter { !it.isVideo && matchesLocalArtist(it, artistName) }
            .sortedBy { it.title.lowercase() }
    }

    val artistAlbums = remember(tracks) {
        tracks.filter { it.album.isNotBlank() }
            .groupBy { it.album.trim() }
            .values
            .map { group ->
                val title = group.first().album.trim()
                val cover = group.firstOrNull { !it.artworkUriString.isNullOrBlank() }?.resolvedArtworkUri
                val year = group.firstNotNullOfOrNull { it.year.takeIf { y -> y.isNotBlank() } }
                Triple(title, cover, group.size to year)
            }
            .sortedBy { it.first.lowercase() }
    }

    val playArtistAt: (Int, Boolean) -> Unit = remember(tracks, playerConnection, artistName) {
        { startIdx, shuffle ->
            if (tracks.isNotEmpty()) {
                val ordered = if (shuffle) tracks.shuffled() else tracks
                val idx = if (shuffle) 0 else startIdx.coerceIn(0, ordered.lastIndex)
                playerConnection?.playQueue(
                    ListQueue(
                        title = artistName,
                        items = ordered.map { LocalMediaManager.toAudioMediaItem(it) },
                        startIndex = idx,
                    ),
                )
            }
        }
    }

    val bottomPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding() + 24.dp
    val pillShapes = ButtonDefaults.shapes(
        shape = CircleShape,
        pressedShape = RoundedCornerShape(14.dp),
    )

    val appSystemBars = com.cgens67.avidtune.rememberAppSystemBarsInsets()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = appSystemBars,
        topBar = {
            TopAppBar(
                windowInsets = appSystemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                title = {
                    Text(
                        text = artistName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    AppIconButton(
                        onClick = navController::navigateUp,
                        onLongClick = navController::backToMain,
                        modifier = Modifier.testTag("local_artist_back_button"),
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
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = paddingValues.calculateTopPadding() + 8.dp,
                bottom = bottomPadding,
                start = 16.dp,
                end = 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (tracks.isNotEmpty()) {
                item(key = "local_artist_hero") {
                    val coverUri = tracks.firstOrNull { !it.artworkUriString.isNullOrBlank() }?.resolvedArtworkUri
                    val totalDurationSec = tracks.sumOf { it.durationSec.coerceAtLeast(0) }

                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                LocalCollectionCoverBox(
                                    artworkUri = coverUri,
                                    fallbackIcon = Icons.Rounded.Person,
                                    modifier = Modifier.size(84.dp),
                                    cornerRadius = 42,
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.local_artist_tracks),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = artistName,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val stats = buildList {
                                        add(pluralStringResource(R.plurals.n_song, tracks.size, tracks.size))
                                        if (artistAlbums.isNotEmpty()) {
                                            add(pluralStringResource(R.plurals.n_album, artistAlbums.size, artistAlbums.size))
                                        }
                                        if (totalDurationSec > 0) add(makeTimeString(totalDurationSec * 1000L))
                                    }.joinToString(" • ")
                                    Text(
                                        text = stats,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                FilledTonalButton(
                                    onClick = { playArtistAt(0, false) },
                                    shapes = pillShapes,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("local_artist_play_all"),
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.local_files_play_all))
                                }

                                FilledTonalButton(
                                    onClick = { playArtistAt(0, true) },
                                    shapes = pillShapes,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("local_artist_shuffle"),
                                ) {
                                    Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.local_files_shuffle))
                                }
                            }
                        }
                    }
                }

                if (artistAlbums.isNotEmpty()) {
                    item(key = "local_artist_albums_section") {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.local_artist_albums),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(
                                    items = artistAlbums,
                                    key = { it.first },
                                ) { (albumTitle, coverUri, countYear) ->
                                    val (count, year) = countYear
                                    Surface(
                                        onClick = { navController.navigate(localAlbumRoute(albumTitle)) },
                                        shape = RoundedCornerShape(20.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        modifier = Modifier.width(142.dp),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            LocalCollectionCoverBox(
                                                artworkUri = coverUri,
                                                fallbackIcon = Icons.Rounded.Album,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(122.dp),
                                                cornerRadius = 14,
                                            )
                                            Text(
                                                text = albumTitle,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            val subtitle = buildList {
                                                if (year != null) add(year)
                                                add(pluralStringResource(R.plurals.n_song, count, count))
                                            }.joinToString(" • ")
                                            Text(
                                                text = subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isLoading && tracks.isEmpty()) {
                item(key = "local_artist_loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }
            } else if (tracks.isEmpty()) {
                item(key = "local_artist_empty") {
                    LocalCollectionEmptyCard(
                        icon = Icons.Rounded.Person,
                        title = artistName,
                        subtitle = stringResource(R.string.local_files_artist_unknown),
                    )
                }
            } else {
                itemsIndexed(
                    items = tracks,
                    key = { _, item -> item.uriString },
                ) { index, item ->
                    val isActive = currentMediaMetadata?.id == item.playbackMediaId
                    LocalTrackCollectionRow(
                        item = item,
                        trackBadge = null,
                        isActive = isActive,
                        isLiked = item.playbackMediaId in likedIdSet,
                        onClick = { playArtistAt(index, false) },
                        onToggleLike = {
                            coroutineScope.launch {
                                toggleLocalSongLike(database, item)
                            }
                        },
                        onPlayNext = {
                            playerConnection?.playNext(LocalMediaManager.toAudioMediaItem(item))
                        },
                        onAddToQueue = {
                            playerConnection?.addToQueue(listOf(LocalMediaManager.toAudioMediaItem(item)))
                        },
                        onViewAlbum = item.album.takeIf { it.isNotBlank() }?.let { albumTitle ->
                            { navController.navigate(localAlbumRoute(albumTitle)) }
                        },
                        onViewArtist = null,
                        onShowDetails = {
                            bottomSheetPageState.show {
                                ShowMediaInfo(item.playbackMediaId) { bottomSheetPageState.dismiss() }
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun LocalTrackCollectionRow(
    item: LocalMediaItem,
    trackBadge: String?,
    isActive: Boolean,
    isLiked: Boolean,
    onClick: () -> Unit,
    onToggleLike: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onViewAlbum: (() -> Unit)?,
    onViewArtist: (() -> Unit)?,
    onShowDetails: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("local_collection_item_${item.title}"),
        shape = RoundedCornerShape(18.dp),
        color = if (isActive) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = if (isActive) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
        } else null,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (trackBadge != null) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (isActive) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = trackBadge,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isActive) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            } else {
                LocalCollectionCoverBox(
                    artworkUri = item.resolvedArtworkUri,
                    fallbackIcon = Icons.Rounded.AudioFile,
                    modifier = Modifier.size(48.dp),
                    cornerRadius = 12,
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val subtitle = buildList {
                    val primary = item.artist.ifBlank { item.folderName }
                    if (primary.isNotBlank()) add(primary)
                    if (item.album.isNotBlank()) add(item.album)
                    if (item.durationSec > 0) add(makeTimeString(item.durationSec * 1000L))
                    if (item.formatBadge.isNotBlank()) add(item.formatBadge)
                }.joinToString(" • ")

                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            IconButton(
                onClick = onToggleLike,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = stringResource(R.string.action_like),
                    tint = if (isLiked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(R.string.more_options),
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    shape = RoundedCornerShape(20.dp),
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.local_files_play_next)) },
                        leadingIcon = { Icon(painterResource(R.drawable.playlist_play), contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onPlayNext()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.local_files_add_to_queue)) },
                        leadingIcon = { Icon(painterResource(R.drawable.playlist_add), contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onAddToQueue()
                        },
                    )
                    onViewArtist?.let { action ->
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.view_artist)) },
                            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                action()
                            },
                        )
                    }
                    onViewAlbum?.let { action ->
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.view_album)) },
                            leadingIcon = { Icon(Icons.Rounded.Album, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                action()
                            },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.local_files_details)) },
                        leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onShowDetails()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun LocalCollectionCoverBox(
    artworkUri: String?,
    fallbackIcon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    cornerRadius: Int = 12,
) {
    var hasArt by remember(artworkUri) { mutableStateOf(false) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        if (!hasArt) {
            Icon(
                imageVector = fallbackIcon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(28.dp),
            )
        }
        if (!artworkUri.isNullOrBlank()) {
            AsyncImage(
                model = artworkUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onSuccess = { hasArt = true },
                onError = { hasArt = false },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun LocalCollectionEmptyCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(56.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
