@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)

package com.cgens67.avidtune.ui.screens.library

import android.view.TextureView
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.cgens67.avidtune.LocalDatabase
import com.cgens67.avidtune.LocalPlayerAwareWindowInsets
import com.cgens67.avidtune.LocalPlayerConnection
import com.cgens67.avidtune.R
import com.cgens67.avidtune.local.LOCAL_LIKED_ROUTE
import com.cgens67.avidtune.local.LinkedFolder
import com.cgens67.avidtune.local.LocalMediaItem
import com.cgens67.avidtune.local.LocalMediaManager
import com.cgens67.avidtune.local.localAlbumRoute
import com.cgens67.avidtune.local.localArtistRoute
import com.cgens67.avidtune.playback.queues.ListQueue
import com.cgens67.avidtune.ui.component.IconButton as AppIconButton
import com.cgens67.avidtune.ui.component.LocalBottomSheetPageState
import com.cgens67.avidtune.ui.menu.ShowMediaInfo
import com.cgens67.avidtune.ui.screens.settings.formatStorageSize
import com.cgens67.avidtune.ui.utils.backToMain
import com.cgens67.avidtune.utils.makeTimeString
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private enum class LocalExplorerTab {
    ALL,
    AUDIO,
    VIDEO,
    FOLDERS,
}

private enum class LocalExplorerSort {
    RECENT,
    NAME,
    ARTIST,
    SIZE,
    DURATION,
}

private data class ExplorerFolderSummary(
    val path: String,
    val name: String,
    val itemCount: Int,
    val audioCount: Int,
    val videoCount: Int,
    val totalBytes: Long,
    val previewArtUri: String?,
    val linkedTreeUri: String?,
)

@Composable
fun LocalMediaScreen(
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
    val likedLocalIds by database.likedLocalSongIds().collectAsState(initial = emptyList())
    val likedIdSet = remember(likedLocalIds) { likedLocalIds.toSet() }

    var allItems by remember { mutableStateOf<List<LocalMediaItem>>(emptyList()) }
    var linkedFolders by remember { mutableStateOf<List<LinkedFolder>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var isScanning by remember { mutableStateOf(false) }
    var hasAudioPermission by remember {
        mutableStateOf(LocalMediaManager.hasAudioReadPermission(context))
    }

    var activeTab by rememberSaveable { mutableStateOf(LocalExplorerTab.ALL) }
    var sortBy by rememberSaveable { mutableStateOf(LocalExplorerSort.RECENT) }
    var isGridView by rememberSaveable { mutableStateOf(false) }
    var searchVisible by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFolderPath by rememberSaveable { mutableStateOf<String?>(null) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var addMenuExpanded by remember { mutableStateOf(false) }
    var activeVideoItem by remember { mutableStateOf<LocalMediaItem?>(null) }

    val audioPermission = remember { LocalMediaManager.requiredAudioPermission() }
    val pillShapes = ButtonDefaults.shapes(
        shape = CircleShape,
        pressedShape = RoundedCornerShape(14.dp),
    )

    val refreshAllMedia: (Boolean) -> Unit = remember(context) {
        { showToast ->
            coroutineScope.launch {
                isScanning = true
                allItems = LocalMediaManager.scanAllLocalMedia(context)
                linkedFolders = LocalMediaManager.loadLinkedFolders(context)
                hasAudioPermission = LocalMediaManager.hasAudioReadPermission(context)
                isLoading = false
                isScanning = false
                if (showToast) {
                    Toast.makeText(context, R.string.local_files_scan_done, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val requestAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasAudioPermission = granted || LocalMediaManager.hasAudioReadPermission(context)
        refreshAllMedia(false)
        if (!granted) {
            Toast.makeText(context, R.string.local_files_permission_denied, Toast.LENGTH_LONG).show()
        }
    }

    val linkFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { treeUri ->
        if (treeUri != null) {
            coroutineScope.launch {
                isScanning = true
                allItems = LocalMediaManager.addLinkedFolder(context, treeUri)
                linkedFolders = LocalMediaManager.loadLinkedFolders(context)
                isScanning = false
            }
        }
    }

    val openFilesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) {
            coroutineScope.launch {
                isScanning = true
                allItems = LocalMediaManager.addPickedUris(context, uris)
                isScanning = false
            }
        }
    }

    val pickVideosLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(),
    ) { uris ->
        if (uris.isNotEmpty()) {
            coroutineScope.launch {
                isScanning = true
                allItems = LocalMediaManager.addPickedUris(context, uris, forceVideo = true)
                isScanning = false
            }
        }
    }

    LaunchedEffect(Unit) {
        val cached = LocalMediaManager.loadItems(context)
        linkedFolders = LocalMediaManager.loadLinkedFolders(context)
        if (cached.isNotEmpty()) {
            allItems = cached
            isLoading = false
        }
        hasAudioPermission = LocalMediaManager.hasAudioReadPermission(context)
        if (!hasAudioPermission && !LocalMediaManager.wasPermissionPrompted(context)) {
            LocalMediaManager.markPermissionPrompted(context)
            requestAudioPermissionLauncher.launch(audioPermission)
        } else {
            refreshAllMedia(false)
        }
    }

    BackHandler(enabled = selectedFolderPath != null || searchVisible) {
        when {
            searchVisible -> {
                searchVisible = false
                searchQuery = ""
            }
            selectedFolderPath != null -> {
                selectedFolderPath = null
            }
        }
    }

    val folderSummaries = remember(allItems, linkedFolders) {
        val linkedByPath = linkedFolders.associateBy { it.displayName }
        val grouped = allItems.groupBy {
            it.folderPath.ifBlank { it.folderName.ifBlank { "Device Storage" } }
        }
        val map = LinkedHashMap<String, ExplorerFolderSummary>()
        for ((path, items) in grouped) {
            val linked = items.firstOrNull { it.treeUriString != null }?.treeUriString
                ?: linkedByPath[path]?.uriString
            map[path] = ExplorerFolderSummary(
                path = path,
                name = items.firstOrNull()?.folderName?.ifBlank { path.substringAfterLast('/') }
                    ?: path.substringAfterLast('/'),
                itemCount = items.size,
                audioCount = items.count { !it.isVideo },
                videoCount = items.count { it.isVideo },
                totalBytes = items.sumOf { it.sizeBytes.coerceAtLeast(0L) },
                previewArtUri = items.firstOrNull { !it.artworkUriString.isNullOrBlank() }?.resolvedArtworkUri
                    ?: items.firstOrNull()?.resolvedArtworkUri,
                linkedTreeUri = linked,
            )
        }
        for (linked in linkedFolders) {
            if (linked.displayName !in map) {
                map[linked.displayName] = ExplorerFolderSummary(
                    path = linked.displayName,
                    name = linked.displayName,
                    itemCount = 0,
                    audioCount = 0,
                    videoCount = 0,
                    totalBytes = 0L,
                    previewArtUri = null,
                    linkedTreeUri = linked.uriString,
                )
            }
        }
        map.values.sortedWith(compareBy<ExplorerFolderSummary> { it.name.lowercase() })
    }

    val audioItems = remember(allItems) { allItems.filter { !it.isVideo } }

    val filteredItems = remember(allItems, activeTab, selectedFolderPath, searchQuery, sortBy) {
        val base = when {
            activeTab == LocalExplorerTab.FOLDERS && selectedFolderPath != null -> {
                allItems.filter {
                    it.folderPath.ifBlank { it.folderName.ifBlank { "Device Storage" } } == selectedFolderPath
                }
            }
            activeTab == LocalExplorerTab.AUDIO -> allItems.filter { !it.isVideo }
            activeTab == LocalExplorerTab.VIDEO -> allItems.filter { it.isVideo }
            else -> allItems
        }

        val query = searchQuery.trim()
        val searched = if (query.isEmpty()) {
            base
        } else {
            base.filter {
                it.title.contains(query, ignoreCase = true) ||
                    it.artist.contains(query, ignoreCase = true) ||
                    it.album.contains(query, ignoreCase = true) ||
                    it.folderPath.contains(query, ignoreCase = true) ||
                    it.formatBadge.contains(query, ignoreCase = true)
            }
        }

        when (sortBy) {
            LocalExplorerSort.RECENT -> searched.sortedByDescending { it.addedAtMs }
            LocalExplorerSort.NAME -> searched.sortedBy { it.title.lowercase() }
            LocalExplorerSort.ARTIST -> searched.sortedWith(
                compareBy<LocalMediaItem> { it.artist.ifBlank { "zzz" }.lowercase() }
                    .thenBy { it.title.lowercase() },
            )
            LocalExplorerSort.SIZE -> searched.sortedByDescending { it.sizeBytes }
            LocalExplorerSort.DURATION -> searched.sortedByDescending { it.durationSec }
        }
    }

    val filteredFolders = remember(folderSummaries, searchQuery) {
        val query = searchQuery.trim()
        if (query.isEmpty()) {
            folderSummaries
        } else {
            folderSummaries.filter {
                it.name.contains(query, ignoreCase = true) ||
                    it.path.contains(query, ignoreCase = true)
            }
        }
    }

    val localQueueTitle = stringResource(R.string.local_files)
    val playAudioQueue: (List<LocalMediaItem>, Int, Boolean) -> Unit = remember(playerConnection, localQueueTitle) {
        { queueSource, startIndex, shuffle ->
            val tracks = queueSource.filter { !it.isVideo }
            if (tracks.isNotEmpty()) {
                val ordered = if (shuffle) tracks.shuffled() else tracks
                val index = if (shuffle) 0 else startIndex.coerceIn(0, ordered.lastIndex)
                playerConnection?.playQueue(
                    ListQueue(
                        title = localQueueTitle,
                        items = ordered.map { LocalMediaManager.toAudioMediaItem(it) },
                        startIndex = index,
                    ),
                )
            }
        }
    }

    val handleItemClick: (LocalMediaItem) -> Unit = remember(filteredItems, audioItems, playerConnection, playAudioQueue) {
        { item ->
            if (item.isVideo) {
                if (playerConnection?.player?.isPlaying == true) {
                    playerConnection.player.pause()
                }
                activeVideoItem = item
            } else {
                val contextTracks = filteredItems.filter { !it.isVideo }.ifEmpty { audioItems }
                val idx = contextTracks.indexOfFirst { it.uriString == item.uriString }.coerceAtLeast(0)
                playAudioQueue(contextTracks, idx, false)
            }
        }
    }

    val playerAwareBottomPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (activeTab == LocalExplorerTab.FOLDERS && selectedFolderPath != null) {
                            selectedFolderPath!!.substringAfterLast('/')
                        } else {
                            stringResource(R.string.local_files)
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    AppIconButton(
                        onClick = {
                            if (activeTab == LocalExplorerTab.FOLDERS && selectedFolderPath != null) {
                                selectedFolderPath = null
                            } else {
                                navController.navigateUp()
                            }
                        },
                        onLongClick = navController::backToMain,
                        modifier = Modifier.testTag("local_files_back_button"),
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
                            .testTag("local_files_search_button"),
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
                                .testTag("local_files_sort_button"),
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
                                LocalExplorerSort.RECENT to R.string.local_files_sort_recent,
                                LocalExplorerSort.NAME to R.string.local_files_sort_name,
                                LocalExplorerSort.ARTIST to R.string.local_files_sort_artist,
                                LocalExplorerSort.SIZE to R.string.local_files_sort_size,
                                LocalExplorerSort.DURATION to R.string.local_files_sort_duration,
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

                    IconButton(
                        onClick = { isGridView = !isGridView },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("local_files_view_toggle"),
                    ) {
                        Icon(
                            imageVector = if (isGridView) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                            contentDescription = stringResource(
                                if (isGridView) R.string.local_files_view_list else R.string.local_files_view_grid,
                            ),
                        )
                    }

                    IconButton(
                        onClick = { refreshAllMedia(true) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("local_files_rescan_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.local_files_scan_audio),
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
        floatingActionButton = {
            val fabIconRotation by animateFloatAsState(
                targetValue = if (addMenuExpanded) 45f else 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
                label = "localFilesFabRotation",
            )
            Box(
                modifier = Modifier.padding(bottom = playerAwareBottomPadding),
            ) {
                FloatingActionButton(
                    onClick = { addMenuExpanded = true },
                    shape = RoundedCornerShape(20.dp),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    elevation = FloatingActionButtonDefaults.elevation(
                        defaultElevation = 2.dp,
                        pressedElevation = 4.dp,
                    ),
                    modifier = Modifier.testTag("local_files_fab"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.local_files_add_files),
                        modifier = Modifier.graphicsLayer { rotationZ = fabIconRotation },
                    )
                }

                DropdownMenu(
                    expanded = addMenuExpanded,
                    onDismissRequest = { addMenuExpanded = false },
                    shape = RoundedCornerShape(24.dp),
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.local_files_link_folder)) },
                        leadingIcon = {
                            Icon(Icons.Rounded.CreateNewFolder, contentDescription = null)
                        },
                        onClick = {
                            addMenuExpanded = false
                            linkFolderLauncher.launch(null)
                        },
                        modifier = Modifier.testTag("local_files_link_folder_button"),
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.local_files_pick_videos)) },
                        leadingIcon = {
                            Icon(Icons.Rounded.VideoFile, contentDescription = null)
                        },
                        onClick = {
                            addMenuExpanded = false
                            pickVideosLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly),
                            )
                        },
                        modifier = Modifier.testTag("local_files_pick_videos_button"),
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.local_files_add_files)) },
                        leadingIcon = {
                            Icon(Icons.Rounded.AudioFile, contentDescription = null)
                        },
                        onClick = {
                            addMenuExpanded = false
                            openFilesLauncher.launch(arrayOf("audio/*", "video/*"))
                        },
                        modifier = Modifier.testTag("local_files_add_button"),
                    )
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { paddingValues ->
        val listBottomPadding = playerAwareBottomPadding + 88.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = paddingValues.calculateTopPadding() + 4.dp,
                bottom = listBottomPadding,
                start = 16.dp,
                end = 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "scanning_indicator") {
                AnimatedVisibility(
                    visible = isScanning && !isLoading,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    Column(
                        modifier = Modifier.padding(bottom = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CircleShape),
                        )
                        Text(
                            text = stringResource(R.string.local_files_scanning),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item(key = "search_bar") {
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
                            .testTag("local_files_search_input"),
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

            item(key = "category_tabs") {
                val tabs = listOf(
                    Triple(LocalExplorerTab.ALL, R.string.local_files_filter_all, "local_files_filter_all"),
                    Triple(LocalExplorerTab.AUDIO, R.string.local_files_filter_audio, "local_files_filter_audio"),
                    Triple(LocalExplorerTab.VIDEO, R.string.local_files_filter_video, "local_files_filter_video"),
                    Triple(LocalExplorerTab.FOLDERS, R.string.local_files_filter_folders, "local_files_filter_folders"),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                ) {
                    tabs.forEachIndexed { index, (tab, labelRes, tag) ->
                        val shapes = when (index) {
                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            tabs.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        }
                        ToggleButton(
                            checked = activeTab == tab,
                            onCheckedChange = { checked ->
                                if (checked) {
                                    activeTab = tab
                                    if (tab != LocalExplorerTab.FOLDERS) {
                                        selectedFolderPath = null
                                    }
                                }
                            },
                            shapes = shapes,
                            colors = ToggleButtonDefaults.toggleButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .semantics { role = Role.RadioButton }
                                .testTag(tag),
                        ) {
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (activeTab == tab) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            if (!hasAudioPermission) {
                item(key = "permission_banner") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.local_files_permission_banner_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                                Text(
                                    text = stringResource(R.string.local_files_permission_banner_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                                )
                            }
                            Button(
                                onClick = { requestAudioPermissionLauncher.launch(audioPermission) },
                                shapes = pillShapes,
                                modifier = Modifier.testTag("local_files_grant_access_button"),
                            ) {
                                Text(stringResource(R.string.local_files_grant_access))
                            }
                        }
                    }
                }
            }

            if (activeTab == LocalExplorerTab.ALL || activeTab == LocalExplorerTab.AUDIO) {
                item(key = "local_liked_shortcut") {
                    Surface(
                        onClick = { navController.navigate(LOCAL_LIKED_ROUTE) },
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("local_files_liked_card"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.errorContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Favorite,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.local_liked_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = androidx.compose.ui.res.pluralStringResource(
                                        R.plurals.n_song,
                                        likedLocalIds.size,
                                        likedLocalIds.size,
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (activeTab == LocalExplorerTab.VIDEO) {
                item(key = "video_discovery_banner") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("local_files_video_discovery_card"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VideoFile,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                                Text(
                                    text = stringResource(R.string.local_files_video_discovery_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                            }
                            Text(
                                text = stringResource(R.string.local_files_video_discovery_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f),
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = {
                                        linkFolderLauncher.launch(LocalMediaManager.createInitialFolderUri("Movies"))
                                    },
                                    shapes = pillShapes,
                                    modifier = Modifier.testTag("local_files_link_movies_button"),
                                ) {
                                    Text(stringResource(R.string.local_files_link_folder))
                                }
                                FilledTonalButton(
                                    onClick = {
                                        pickVideosLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly),
                                        )
                                    },
                                    shapes = pillShapes,
                                    modifier = Modifier.testTag("local_files_video_pick_banner_button"),
                                ) {
                                    Text(stringResource(R.string.local_files_pick_videos))
                                }
                            }
                        }
                    }
                }
            }

            if (activeTab == LocalExplorerTab.FOLDERS && selectedFolderPath != null) {
                item(key = "folder_breadcrumb") {
                    val folderAudio = filteredItems.filter { !it.isVideo }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Surface(
                                onClick = { selectedFolderPath = null },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.testTag("local_files_breadcrumb_root"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Folder,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = stringResource(R.string.local_files_root_folders),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = selectedFolderPath!!,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        if (folderAudio.isNotEmpty()) {
                            Spacer(Modifier.width(8.dp))
                            FilledTonalButton(
                                onClick = { playAudioQueue(folderAudio, 0, false) },
                                shapes = pillShapes,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("local_files_play_folder_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.local_files_play_folder))
                            }
                        }
                    }
                }
            } else if (!isLoading) {
                val visibleCount = if (activeTab == LocalExplorerTab.FOLDERS) filteredFolders.size else filteredItems.size
                val visibleBytes = if (activeTab == LocalExplorerTab.FOLDERS) {
                    filteredFolders.sumOf { it.totalBytes.coerceAtLeast(0L) }
                } else {
                    filteredItems.sumOf { it.sizeBytes.coerceAtLeast(0L) }
                }
                val visiblePlayableAudio = if (activeTab == LocalExplorerTab.FOLDERS) {
                    emptyList()
                } else {
                    filteredItems.filter { !it.isVideo }
                }
                if (visibleCount > 0 || visiblePlayableAudio.isNotEmpty()) {
                    item(key = "explorer_summary_row") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            val summaryText = buildList {
                                add(stringResource(R.string.local_files_folder_count, visibleCount))
                                if (visibleBytes > 0L) add(formatStorageSize(visibleBytes))
                            }.joinToString(" • ")

                            Text(
                                text = summaryText,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )

                            if (visiblePlayableAudio.isNotEmpty()) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    FilledTonalButton(
                                        onClick = { playAudioQueue(visiblePlayableAudio, 0, false) },
                                        shapes = pillShapes,
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .height(40.dp)
                                            .testTag("local_files_play_all_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = stringResource(R.string.local_files_play_all),
                                            style = MaterialTheme.typography.labelLarge,
                                        )
                                    }

                                    FilledTonalIconButton(
                                        onClick = { playAudioQueue(visiblePlayableAudio, 0, true) },
                                        shapes = IconButtonDefaults.shapes(),
                                        modifier = Modifier
                                            .size(40.dp)
                                            .testTag("local_files_shuffle_button"),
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
                }
            }

            if (isLoading) {
                item(key = "loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }
            } else if (activeTab == LocalExplorerTab.FOLDERS && selectedFolderPath == null) {
                if (filteredFolders.isEmpty()) {
                    item(key = "empty_folders") {
                        ExplorerEmptyStateCard(
                            hasAnyMedia = allItems.isNotEmpty(),
                            pillShapes = pillShapes,
                            onLinkFolder = { linkFolderLauncher.launch(null) },
                            onGrantPermission = if (!hasAudioPermission) {
                                { requestAudioPermissionLauncher.launch(audioPermission) }
                            } else null,
                        )
                    }
                } else {
                    itemsIndexed(
                        items = filteredFolders,
                        key = { _, folder -> "folder_${folder.path}" },
                    ) { _, folder ->
                        ExplorerFolderRow(
                            folder = folder,
                            onClick = { selectedFolderPath = folder.path },
                            onUnlink = folder.linkedTreeUri?.let { treeUri ->
                                {
                                    coroutineScope.launch {
                                        allItems = LocalMediaManager.removeLinkedFolder(context, treeUri)
                                        linkedFolders = LocalMediaManager.loadLinkedFolders(context)
                                    }
                                }
                            },
                        )
                    }
                }
            } else if (filteredItems.isEmpty()) {
                item(key = "empty_files") {
                    ExplorerEmptyStateCard(
                        hasAnyMedia = allItems.isNotEmpty(),
                        pillShapes = pillShapes,
                        onLinkFolder = { linkFolderLauncher.launch(null) },
                        onGrantPermission = if (!hasAudioPermission) {
                            { requestAudioPermissionLauncher.launch(audioPermission) }
                        } else null,
                    )
                }
            } else if (isGridView) {
                val rows = filteredItems.chunked(2)
                itemsIndexed(
                    items = rows,
                    key = { _, pair -> "grid_${pair.joinToString("_") { it.uriString }}" },
                ) { _, pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        pair.forEach { item ->
                            val isActive = !item.isVideo && currentMediaMetadata?.id == item.playbackMediaId
                            val isLiked = !item.isVideo && item.playbackMediaId in likedIdSet
                            ExplorerGridCard(
                                item = item,
                                isActive = isActive,
                                isLiked = isLiked,
                                onClick = { handleItemClick(item) },
                                onToggleLike = if (!item.isVideo) {
                                    {
                                        coroutineScope.launch {
                                            toggleLocalSongLike(database, item)
                                        }
                                    }
                                } else null,
                                onPlayNext = if (!item.isVideo) {
                                    { playerConnection?.playNext(LocalMediaManager.toAudioMediaItem(item)) }
                                } else null,
                                onAddToQueue = if (!item.isVideo) {
                                    { playerConnection?.addToQueue(listOf(LocalMediaManager.toAudioMediaItem(item))) }
                                } else null,
                                onViewAlbum = if (!item.isVideo && item.album.isNotBlank()) {
                                    { navController.navigate(localAlbumRoute(item.album)) }
                                } else null,
                                onViewArtist = if (!item.isVideo && item.artist.isNotBlank()) {
                                    {
                                        val primary = splitLocalArtistTokens(item.artist).firstOrNull() ?: item.artist
                                        navController.navigate(localArtistRoute(primary))
                                    }
                                } else null,
                                onShowDetails = {
                                    bottomSheetPageState.show {
                                        ShowMediaInfo(item.playbackMediaId) { bottomSheetPageState.dismiss() }
                                    }
                                },
                                onRemove = {
                                    coroutineScope.launch {
                                        allItems = LocalMediaManager.removeItem(context, item.uriString)
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = filteredItems,
                    key = { _, item -> item.uriString },
                ) { _, item ->
                    val isActive = !item.isVideo && currentMediaMetadata?.id == item.playbackMediaId
                    val isLiked = !item.isVideo && item.playbackMediaId in likedIdSet
                    ExplorerListRow(
                        item = item,
                        isActive = isActive,
                        isLiked = isLiked,
                        onClick = { handleItemClick(item) },
                        onToggleLike = if (!item.isVideo) {
                            {
                                coroutineScope.launch {
                                    toggleLocalSongLike(database, item)
                                }
                            }
                        } else null,
                        onPlayNext = if (!item.isVideo) {
                            { playerConnection?.playNext(LocalMediaManager.toAudioMediaItem(item)) }
                        } else null,
                        onAddToQueue = if (!item.isVideo) {
                            { playerConnection?.addToQueue(listOf(LocalMediaManager.toAudioMediaItem(item))) }
                        } else null,
                        onViewAlbum = if (!item.isVideo && item.album.isNotBlank()) {
                            { navController.navigate(localAlbumRoute(item.album)) }
                        } else null,
                        onViewArtist = if (!item.isVideo && item.artist.isNotBlank()) {
                            {
                                val primary = splitLocalArtistTokens(item.artist).firstOrNull() ?: item.artist
                                navController.navigate(localArtistRoute(primary))
                            }
                        } else null,
                        onShowDetails = {
                            bottomSheetPageState.show {
                                ShowMediaInfo(item.playbackMediaId) { bottomSheetPageState.dismiss() }
                            }
                        },
                        onRemove = {
                            coroutineScope.launch {
                                allItems = LocalMediaManager.removeItem(context, item.uriString)
                            }
                        },
                    )
                }
            }
        }
    }

    activeVideoItem?.let { videoItem ->
        LocalVideoPlayerDialog(
            item = videoItem,
            onDismiss = { activeVideoItem = null },
        )
    }
}

@Composable
private fun ExplorerFolderRow(
    folder: ExplorerFolderSummary,
    onClick: () -> Unit,
    onUnlink: (() -> Unit)?,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("local_folder_${folder.name}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Folder,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(24.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = folder.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val linkedLabel = stringResource(R.string.local_files_linked_badge)
                val folderDetails = buildList {
                    add(stringResource(R.string.local_files_folder_count, folder.itemCount))
                    if (folder.totalBytes > 0L) add(formatStorageSize(folder.totalBytes))
                    if (folder.linkedTreeUri != null) add(linkedLabel)
                }.joinToString(" • ")

                Text(
                    text = folderDetails,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (onUnlink != null) {
                IconButton(
                    onClick = onUnlink,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LinkOff,
                        contentDescription = stringResource(R.string.local_files_unlink_folder),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ExplorerListRow(
    item: LocalMediaItem,
    isActive: Boolean,
    isLiked: Boolean,
    onClick: () -> Unit,
    onToggleLike: (() -> Unit)?,
    onPlayNext: (() -> Unit)?,
    onAddToQueue: (() -> Unit)?,
    onViewAlbum: (() -> Unit)?,
    onViewArtist: (() -> Unit)?,
    onShowDetails: () -> Unit,
    onRemove: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("local_media_item_${item.title}"),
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
            LocalMediaThumbnailBox(
                item = item,
                modifier = Modifier.size(48.dp),
                cornerRadius = 12,
            )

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

                val metadataLine = buildList {
                    val primary = item.artist.ifBlank { item.folderName }
                    if (primary.isNotBlank()) add(primary)
                    if (item.durationSec > 0) add(makeTimeString(item.durationSec * 1000L))
                    if (item.sizeBytes > 0L) add(formatStorageSize(item.sizeBytes))
                    if (item.formatBadge.isNotBlank()) add(item.formatBadge)
                }.joinToString(" • ")

                if (metadataLine.isNotBlank()) {
                    Text(
                        text = metadataLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (isActive) {
                Icon(
                    imageVector = Icons.Rounded.Equalizer,
                    contentDescription = stringResource(R.string.local_files_playing_now),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }

            onToggleLike?.let { toggle ->
                IconButton(
                    onClick = toggle,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = stringResource(R.string.action_like),
                        tint = if (isLiked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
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
                LocalMediaItemDropdownMenu(
                    expanded = menuExpanded,
                    onDismiss = { menuExpanded = false },
                    onPlayNext = onPlayNext,
                    onAddToQueue = onAddToQueue,
                    onViewArtist = onViewArtist,
                    onViewAlbum = onViewAlbum,
                    onShowDetails = onShowDetails,
                    onRemove = onRemove,
                )
            }
        }
    }
}

@Composable
private fun ExplorerGridCard(
    item: LocalMediaItem,
    isActive: Boolean,
    isLiked: Boolean,
    onClick: () -> Unit,
    onToggleLike: (() -> Unit)?,
    onPlayNext: (() -> Unit)?,
    onAddToQueue: (() -> Unit)?,
    onViewAlbum: (() -> Unit)?,
    onViewArtist: (() -> Unit)?,
    onShowDetails: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("local_media_grid_${item.title}"),
        shape = RoundedCornerShape(20.dp),
        border = if (isActive) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
        } else null,
        color = if (isActive) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.15f),
            ) {
                LocalMediaThumbnailBox(
                    item = item,
                    modifier = Modifier.fillMaxSize(),
                    cornerRadius = 14,
                )
                onToggleLike?.let { toggle ->
                    IconButton(
                        onClick = toggle,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(40.dp),
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = stringResource(R.string.action_like),
                            tint = if (isLiked) MaterialTheme.colorScheme.error else Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                if (item.durationSec > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Black.copy(alpha = 0.68f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp),
                    ) {
                        Text(
                            text = makeTimeString(item.durationSec * 1000L),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = buildList {
                            val label = item.artist.ifBlank { item.folderName }
                            if (label.isNotBlank()) add(label)
                            if (item.sizeBytes > 0L) add(formatStorageSize(item.sizeBytes))
                        }.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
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
                    LocalMediaItemDropdownMenu(
                        expanded = menuExpanded,
                        onDismiss = { menuExpanded = false },
                        onPlayNext = onPlayNext,
                        onAddToQueue = onAddToQueue,
                        onViewArtist = onViewArtist,
                        onViewAlbum = onViewAlbum,
                        onShowDetails = onShowDetails,
                        onRemove = onRemove,
                    )
                }
            }
        }
    }
}

@Composable
private fun LocalMediaThumbnailBox(
    item: LocalMediaItem,
    modifier: Modifier = Modifier,
    cornerRadius: Int = 12,
) {
    var hasArt by remember(item.resolvedArtworkUri) { mutableStateOf(false) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius.dp))
            .background(
                if (item.isVideo) {
                    MaterialTheme.colorScheme.tertiaryContainer
                } else {
                    MaterialTheme.colorScheme.secondaryContainer
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (!hasArt) {
            Icon(
                imageVector = if (item.isVideo) Icons.Rounded.VideoFile else Icons.Rounded.AudioFile,
                contentDescription = null,
                tint = if (item.isVideo) {
                    MaterialTheme.colorScheme.onTertiaryContainer
                } else {
                    MaterialTheme.colorScheme.onSecondaryContainer
                },
                modifier = Modifier.size(24.dp),
            )
        }

        AsyncImage(
            model = item.resolvedArtworkUri,
            contentDescription = item.title,
            contentScale = ContentScale.Crop,
            onSuccess = { hasArt = true },
            onError = { hasArt = false },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun LocalMediaItemDropdownMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onPlayNext: (() -> Unit)?,
    onAddToQueue: (() -> Unit)?,
    onViewArtist: (() -> Unit)?,
    onViewAlbum: (() -> Unit)?,
    onShowDetails: () -> Unit,
    onRemove: () -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
    ) {
        onPlayNext?.let { action ->
            DropdownMenuItem(
                text = { Text(stringResource(R.string.local_files_play_next)) },
                leadingIcon = {
                    Icon(painterResource(R.drawable.playlist_play), contentDescription = null)
                },
                onClick = {
                    onDismiss()
                    action()
                },
            )
        }
        onAddToQueue?.let { action ->
            DropdownMenuItem(
                text = { Text(stringResource(R.string.local_files_add_to_queue)) },
                leadingIcon = {
                    Icon(painterResource(R.drawable.playlist_add), contentDescription = null)
                },
                onClick = {
                    onDismiss()
                    action()
                },
            )
        }
        onViewArtist?.let { action ->
            DropdownMenuItem(
                text = { Text(stringResource(R.string.view_artist)) },
                leadingIcon = {
                    Icon(Icons.Rounded.Person, contentDescription = null)
                },
                onClick = {
                    onDismiss()
                    action()
                },
            )
        }
        onViewAlbum?.let { action ->
            DropdownMenuItem(
                text = { Text(stringResource(R.string.view_album)) },
                leadingIcon = {
                    Icon(Icons.Rounded.Album, contentDescription = null)
                },
                onClick = {
                    onDismiss()
                    action()
                },
            )
        }
        DropdownMenuItem(
            text = { Text(stringResource(R.string.local_files_details)) },
            leadingIcon = {
                Icon(Icons.Rounded.Info, contentDescription = null)
            },
            onClick = {
                onDismiss()
                onShowDetails()
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.local_files_remove_from_list)) },
            leadingIcon = {
                Icon(painterResource(R.drawable.delete), contentDescription = null)
            },
            onClick = {
                onDismiss()
                onRemove()
            },
        )
    }
}

@Composable
private fun ExplorerEmptyStateCard(
    hasAnyMedia: Boolean,
    pillShapes: androidx.compose.material3.ButtonShapes,
    onLinkFolder: () -> Unit,
    onGrantPermission: (() -> Unit)?,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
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
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
            Text(
                text = if (hasAnyMedia) {
                    stringResource(R.string.local_files_empty_filtered)
                } else {
                    stringResource(R.string.local_files_empty_title)
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.local_files_empty_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (!hasAnyMedia) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (onGrantPermission != null) {
                        Button(
                            onClick = onGrantPermission,
                            shapes = pillShapes,
                        ) {
                            Text(stringResource(R.string.local_files_grant_access))
                        }
                    }
                    FilledTonalButton(
                        onClick = onLinkFolder,
                        shapes = pillShapes,
                    ) {
                        Text(stringResource(R.string.local_files_link_folder))
                    }
                }
            }
        }
    }
}

@Composable
private fun LocalVideoPlayerDialog(
    item: LocalMediaItem,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val exoPlayer = remember(item.uriString) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(item.uri))
            prepare()
            playWhenReady = true
        }
    }

    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var hasError by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var videoAspect by remember { mutableFloatStateOf(16f / 9f) }
    var controlsVisible by remember { mutableStateOf(true) }
    var speedIndex by remember { mutableIntStateOf(1) }
    val speeds = remember { listOf(0.5f, 1.0f, 1.25f, 1.5f, 2.0f) }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (exoPlayer.duration > 0L) durationMs = exoPlayer.duration
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    videoAspect = (videoSize.width.toFloat() / videoSize.height.toFloat()).coerceIn(0.35f, 3.0f)
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                hasError = true
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    LaunchedEffect(exoPlayer) {
        while (isActive) {
            positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            if (exoPlayer.duration > 0L) durationMs = exoPlayer.duration
            delay(250L)
        }
    }

    LaunchedEffect(controlsVisible, isPlaying) {
        if (controlsVisible && isPlaying) {
            delay(3_500L)
            controlsVisible = false
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        BackHandler(onBack = onDismiss)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { controlsVisible = !controlsVisible },
        ) {
            AndroidView(
                factory = { ctx ->
                    TextureView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                        exoPlayer.setVideoTextureView(this)
                    }
                },
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .aspectRatio(videoAspect),
            )

            if (isBuffering && !hasError) {
                CircularProgressIndicator(
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center),
                )
            }

            if (hasError) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.local_video_error),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                    )
                    FilledTonalButton(onClick = onDismiss) {
                        Text(stringResource(R.string.close))
                    }
                }
            }

            AnimatedVisibility(
                visible = controlsVisible || !isPlaying,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.matchParentSize(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.42f))
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("local_video_close_button"),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.close),
                                contentDescription = stringResource(R.string.local_video_player_close),
                                tint = Color.White,
                            )
                        }
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp),
                        )
                        Surface(
                            onClick = {
                                speedIndex = (speedIndex + 1) % speeds.size
                                exoPlayer.playbackParameters = PlaybackParameters(speeds[speedIndex])
                            },
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.16f),
                        ) {
                            Text(
                                text = "${speeds[speedIndex]}x",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = {
                                exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                            },
                            modifier = Modifier.size(52.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.replay),
                                contentDescription = stringResource(R.string.local_video_rewind),
                                tint = Color.White,
                                modifier = Modifier.size(30.dp),
                            )
                        }

                        FilledTonalIconButton(
                            onClick = {
                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            },
                            modifier = Modifier
                                .size(68.dp)
                                .testTag("local_video_play_pause_button"),
                        ) {
                            Icon(
                                painter = painterResource(
                                    if (isPlaying) R.drawable.pause else R.drawable.play
                                ),
                                contentDescription = null,
                                modifier = Modifier.size(34.dp),
                            )
                        }

                        IconButton(
                            onClick = {
                                val target = (exoPlayer.currentPosition + 10_000L)
                                    .let { if (durationMs > 0L) it.coerceAtMost(durationMs) else it }
                                exoPlayer.seekTo(target)
                            },
                            modifier = Modifier.size(52.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.fast_forward),
                                contentDescription = stringResource(R.string.local_video_forward),
                                tint = Color.White,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter),
                    ) {
                        val safeDuration = durationMs.coerceAtLeast(1L)
                        Slider(
                            value = (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f),
                            onValueChange = { fraction ->
                                if (durationMs > 0L) {
                                    val seekPos = (fraction * durationMs).toLong()
                                    positionMs = seekPos
                                    exoPlayer.seekTo(seekPos)
                                }
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = Color.White.copy(alpha = 0.28f),
                            ),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = makeTimeString(positionMs),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.85f),
                            )
                            Text(
                                text = if (durationMs > 0L) makeTimeString(durationMs) else "--:--",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.85f),
                            )
                        }
                    }
                }
            }
        }
    }
}
