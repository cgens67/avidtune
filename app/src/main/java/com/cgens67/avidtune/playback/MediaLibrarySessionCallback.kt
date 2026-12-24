package com.cgens67.avidtune.playback

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.annotation.DrawableRes
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.offline.Download
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaLibraryService.MediaLibrarySession
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.MediaSessionConstants
import com.cgens67.avidtune.constants.SongSortType
import com.cgens67.avidtune.db.MusicDatabase
import com.cgens67.avidtune.db.entities.PlaylistEntity
import com.cgens67.avidtune.db.entities.Song
import com.cgens67.avidtune.extensions.toMediaItem
import com.cgens67.avidtune.extensions.toggleRepeatMode
import com.cgens67.avidtune.models.toMediaMetadata
import com.cgens67.innertube.YouTube
import com.cgens67.innertube.models.SongItem
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.guava.future
import kotlinx.coroutines.plus
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject

@UnstableApi
class MediaLibrarySessionCallback
@Inject
constructor(
    @ApplicationContext val context: Context,
    val database: MusicDatabase,
    val downloadUtil: DownloadUtil,
) : MediaLibrarySession.Callback {
    private val scope = CoroutineScope(Dispatchers.Main) + Job()
    lateinit var service: MusicService
    var toggleLike: () -> Unit = {}
    var toggleLibrary: () -> Unit = {}
    var getQueueItems: () -> List<MediaItem> = { emptyList() }
    var getPersistentQueue: suspend () -> MediaSession.MediaItemsWithStartPosition? = { null }
    var isAutoResumeEnabled: () -> Boolean = { true }
    var showWatchQuickActions: () -> Boolean = { true }

    private val _connectedExternalControllers = MutableStateFlow<Set<String>>(emptySet())
    val connectedExternalControllers: StateFlow<Set<String>> = _connectedExternalControllers.asStateFlow()

    private val searchResultsCache = ConcurrentHashMap<String, List<MediaItem>>()

    override fun onConnect(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
    ): MediaSession.ConnectionResult {
        val pkg = controller.packageName
        if (pkg.isNotBlank() && pkg != context.packageName) {
            _connectedExternalControllers.value = _connectedExternalControllers.value + pkg
        }
        val connectionResult = super.onConnect(session, controller)
        val isWearController = isWearPackage(pkg)
        val commandBuilder = connectionResult.availableSessionCommands.buildUpon()
        if (!isWearController || showWatchQuickActions()) {
            commandBuilder
                .add(MediaSessionConstants.CommandToggleLike)
                .add(MediaSessionConstants.CommandToggleLibrary)
                .add(MediaSessionConstants.CommandToggleShuffle)
                .add(MediaSessionConstants.CommandToggleRepeatMode)
        }
        return MediaSession.ConnectionResult.accept(
            commandBuilder.build(),
            connectionResult.availablePlayerCommands,
        )
    }

    override fun onDisconnected(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
    ) {
        val pkg = controller.packageName
        if (pkg.isNotBlank() && pkg != context.packageName) {
            _connectedExternalControllers.value = _connectedExternalControllers.value - pkg
        }
        super.onDisconnected(session, controller)
    }

    override fun onCustomCommand(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
        customCommand: SessionCommand,
        args: Bundle,
    ): ListenableFuture<SessionResult> {
        when (customCommand.customAction) {
            MediaSessionConstants.ACTION_TOGGLE_LIKE -> toggleLike()
            MediaSessionConstants.ACTION_TOGGLE_LIBRARY -> toggleLibrary()
            MediaSessionConstants.ACTION_TOGGLE_SHUFFLE -> session.player.shuffleModeEnabled =
                !session.player.shuffleModeEnabled

            MediaSessionConstants.ACTION_TOGGLE_REPEAT_MODE -> session.player.toggleRepeatMode()
        }
        return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
    }

    override fun onPlayerCommandRequest(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
        playerCommand: Int,
    ): Int {
        if (!::service.isInitialized) {
            return super.onPlayerCommandRequest(session, controller, playerCommand)
        }

        val handledWithCrossfade = when (playerCommand) {
            Player.COMMAND_SEEK_TO_NEXT, Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM ->
                service.manualSkipToNextWithCrossfade()
            Player.COMMAND_SEEK_TO_PREVIOUS, Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM ->
                service.manualSkipToPreviousWithCrossfade()
            else -> false
        }

        return if (handledWithCrossfade) {
            SessionResult.RESULT_INFO_SKIPPED
        } else {
            if (playerCommand == Player.COMMAND_SEEK_TO_NEXT ||
                playerCommand == Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM ||
                playerCommand == Player.COMMAND_SEEK_TO_PREVIOUS ||
                playerCommand == Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM
            ) {
                service.cancelCrossfadeIfActive()
            }
            super.onPlayerCommandRequest(session, controller, playerCommand)
        }
    }

    override fun onGetLibraryRoot(
        session: MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        params: MediaLibraryService.LibraryParams?,
    ): ListenableFuture<LibraryResult<MediaItem>> {
        val rootExtras = Bundle().apply {
            putBoolean(CONTENT_STYLE_SUPPORTED, true)
            putInt(CONTENT_STYLE_BROWSABLE_HINT, CONTENT_STYLE_LIST_ITEM)
            putInt(CONTENT_STYLE_PLAYABLE_HINT, CONTENT_STYLE_LIST_ITEM)
        }
        val libraryParams = MediaLibraryService.LibraryParams.Builder()
            .setExtras(rootExtras)
            .setOffline(params?.isOffline == true)
            .setRecent(params?.isRecent == true)
            .setSuggested(params?.isSuggested == true)
            .build()

        return Futures.immediateFuture(
            LibraryResult.ofItem(
                MediaItem
                    .Builder()
                    .setMediaId(MusicService.ROOT)
                    .setMediaMetadata(
                        MediaMetadata
                            .Builder()
                            .setTitle(context.getString(R.string.app_name))
                            .setIsPlayable(false)
                            .setIsBrowsable(true)
                            .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_MIXED)
                            .setExtras(rootExtras)
                            .build(),
                    ).build(),
                libraryParams,
            ),
        )
    }

    override fun onGetChildren(
        session: MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        parentId: String,
        page: Int,
        pageSize: Int,
        params: MediaLibraryService.LibraryParams?,
    ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> =
        scope.future(Dispatchers.IO) {
            val allItems = when (parentId) {
                MusicService.ROOT -> {
                    val queueItems = withContext(Dispatchers.Main) { getQueueItems() }
                    buildList {
                        add(
                            browsableMediaItem(
                                MusicService.QUICK_PICKS,
                                context.getString(R.string.quick_picks),
                                context.getString(R.string.auto_quick_picks_subtitle),
                                drawableUri(R.drawable.home),
                                MediaMetadata.MEDIA_TYPE_PLAYLIST,
                            )
                        )
                        if (queueItems.isNotEmpty()) {
                            add(
                                browsableMediaItem(
                                    MusicService.QUEUE,
                                    context.getString(R.string.queue),
                                    context.resources.getQuantityString(
                                        R.plurals.n_song,
                                        queueItems.size,
                                        queueItems.size
                                    ),
                                    drawableUri(R.drawable.playlist_play),
                                    MediaMetadata.MEDIA_TYPE_PLAYLIST,
                                )
                            )
                        }
                        add(
                            browsableMediaItem(
                                MusicService.SONG,
                                context.getString(R.string.songs),
                                null,
                                drawableUri(R.drawable.music_note),
                                MediaMetadata.MEDIA_TYPE_PLAYLIST,
                            )
                        )
                        add(
                            browsableMediaItem(
                                MusicService.ARTIST,
                                context.getString(R.string.artists),
                                null,
                                drawableUri(R.drawable.artist),
                                MediaMetadata.MEDIA_TYPE_FOLDER_ARTISTS,
                            )
                        )
                        add(
                            browsableMediaItem(
                                MusicService.ALBUM,
                                context.getString(R.string.albums),
                                null,
                                drawableUri(R.drawable.album),
                                MediaMetadata.MEDIA_TYPE_FOLDER_ALBUMS,
                                gridHint = true,
                            )
                        )
                        add(
                            browsableMediaItem(
                                MusicService.PLAYLIST,
                                context.getString(R.string.playlists),
                                null,
                                drawableUri(R.drawable.queue_music),
                                MediaMetadata.MEDIA_TYPE_FOLDER_PLAYLISTS,
                                gridHint = true,
                            )
                        )
                    }
                }

                MusicService.QUICK_PICKS -> {
                    val quickPicks = database.quickPicks().first()
                    val resolved = if (quickPicks.isNotEmpty()) {
                        quickPicks.take(50)
                    } else {
                        database.songsByPlayTimeAsc().first().asReversed().take(50)
                    }
                    resolved.map { it.toMediaItem(parentId) }
                }

                MusicService.QUEUE -> {
                    val queueItems = withContext(Dispatchers.Main) { getQueueItems() }
                    queueItems.mapIndexed { idx, item ->
                        val title = item.mediaMetadata.title?.toString().orEmpty()
                        val artist = item.mediaMetadata.artist?.toString().orEmpty()
                        MediaItem.Builder()
                            .setMediaId("${MusicService.QUEUE}/$idx/${item.mediaId}")
                            .setMediaMetadata(
                                MediaMetadata.Builder()
                                    .setTitle(title)
                                    .setSubtitle(artist)
                                    .setArtist(artist)
                                    .setArtworkUri(item.mediaMetadata.artworkUri)
                                    .setIsPlayable(true)
                                    .setIsBrowsable(false)
                                    .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                                    .build()
                            )
                            .build()
                    }
                }

                MusicService.SONG -> database.songsByCreateDateAsc().first()
                    .map { it.toMediaItem(parentId) }

                MusicService.ARTIST ->
                    database.artistsInAA().first().map { artist ->
                        browsableMediaItem(
                            "${MusicService.ARTIST}/${artist.id}",
                            artist.artist.name,
                            context.resources.getQuantityString(
                                R.plurals.n_song,
                                artist.songCount,
                                artist.songCount
                            ),
                            artist.artist.thumbnailUrl?.toUri(),
                            MediaMetadata.MEDIA_TYPE_ARTIST,
                        )
                    }

                MusicService.ALBUM ->
                    database.albumsInAA().first().map { album ->
                        browsableMediaItem(
                            "${MusicService.ALBUM}/${album.id}",
                            album.album.title,
                            album.artists.joinToString { it.name },
                            album.album.thumbnailUrl?.toUri(),
                            MediaMetadata.MEDIA_TYPE_ALBUM,
                        )
                    }

                MusicService.PLAYLIST -> {
                    val likedSongCount = database.likedSongsCount().first()
                    val downloadedSongCount = downloadUtil.downloads.value.size
                    listOf(
                        browsableMediaItem(
                            "${MusicService.PLAYLIST}/${PlaylistEntity.LIKED_PLAYLIST_ID}",
                            context.getString(R.string.liked_songs),
                            context.resources.getQuantityString(
                                R.plurals.n_song,
                                likedSongCount,
                                likedSongCount
                            ),
                            drawableUri(R.drawable.favorite),
                            MediaMetadata.MEDIA_TYPE_PLAYLIST,
                        ),
                        browsableMediaItem(
                            "${MusicService.PLAYLIST}/${PlaylistEntity.DOWNLOADED_PLAYLIST_ID}",
                            context.getString(R.string.downloaded_songs),
                            context.resources.getQuantityString(
                                R.plurals.n_song,
                                downloadedSongCount,
                                downloadedSongCount
                            ),
                            drawableUri(R.drawable.download),
                            MediaMetadata.MEDIA_TYPE_PLAYLIST,
                        ),
                    ) +
                        database.playlistsByCreateDateAsc().first().map { playlist ->
                            browsableMediaItem(
                                "${MusicService.PLAYLIST}/${playlist.id}",
                                playlist.playlist.name,
                                context.resources.getQuantityString(
                                    R.plurals.n_song,
                                    playlist.songCount,
                                    playlist.songCount
                                ),
                                playlist.thumbnails.firstOrNull()?.toUri(),
                                MediaMetadata.MEDIA_TYPE_PLAYLIST,
                            )
                        }
                }

                else ->
                    when {
                        parentId.startsWith("${MusicService.ARTIST}/") ->
                            database.artistSongsInAA(parentId.removePrefix("${MusicService.ARTIST}/"))
                                .first().map {
                                    it.toMediaItem(parentId)
                                }

                        parentId.startsWith("${MusicService.ALBUM}/") ->
                            database.albumSongs(parentId.removePrefix("${MusicService.ALBUM}/"))
                                .first().map {
                                    it.toMediaItem(parentId)
                                }

                        parentId.startsWith("${MusicService.PLAYLIST}/") ->
                            when (val playlistId =
                                parentId.removePrefix("${MusicService.PLAYLIST}/")) {
                                PlaylistEntity.LIKED_PLAYLIST_ID -> database.likedSongs(
                                    SongSortType.CREATE_DATE,
                                    true
                                )

                                PlaylistEntity.DOWNLOADED_PLAYLIST_ID -> {
                                    val downloads = downloadUtil.downloads.value
                                    database
                                        .allSongs()
                                        .flowOn(Dispatchers.IO)
                                        .map { songs ->
                                            songs.filter {
                                                downloads[it.id]?.state == Download.STATE_COMPLETED
                                            }
                                        }.map { songs ->
                                            songs
                                                .map { it to downloads[it.id] }
                                                .sortedBy { it.second?.updateTimeMs ?: 0L }
                                                .map { it.first }
                                        }
                                }

                                else ->
                                    database.playlistSongs(playlistId).map { list ->
                                        list.map { it.song }
                                    }
                            }.first().map {
                                it.toMediaItem(parentId)
                            }

                        else -> emptyList()
                    }
            }
            LibraryResult.ofItemList(paginate(allItems, page, pageSize), params)
        }

    override fun onGetItem(
        session: MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        mediaId: String,
    ): ListenableFuture<LibraryResult<MediaItem>> =
        scope.future(Dispatchers.IO) {
            val cleanId = mediaId.substringAfterLast("/")
            database.song(cleanId).first()?.toMediaItem()?.let {
                LibraryResult.ofItem(it, null)
            } ?: LibraryResult.ofError(SessionError.ERROR_UNKNOWN)
        }

    override fun onSearch(
        session: MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        query: String,
        params: MediaLibraryService.LibraryParams?,
    ): ListenableFuture<LibraryResult<Void>> =
        scope.future(Dispatchers.IO) {
            val results = performSearch(query)
            searchResultsCache[query.trim()] = results
            session.notifySearchResultChanged(browser, query, results.size, params)
            LibraryResult.ofVoid(params)
        }

    override fun onGetSearchResult(
        session: MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        query: String,
        page: Int,
        pageSize: Int,
        params: MediaLibraryService.LibraryParams?,
    ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> =
        scope.future(Dispatchers.IO) {
            val key = query.trim()
            val results = searchResultsCache[key] ?: performSearch(query).also {
                searchResultsCache[key] = it
            }
            LibraryResult.ofItemList(paginate(results, page, pageSize), params)
        }

    override fun onSetMediaItems(
        mediaSession: MediaSession,
        controller: MediaSession.ControllerInfo,
        mediaItems: MutableList<MediaItem>,
        startIndex: Int,
        startPositionMs: Long,
    ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> =
        scope.future {
            val defaultResult =
                MediaSession.MediaItemsWithStartPosition(emptyList(), startIndex, startPositionMs)
            val firstItem = mediaItems.firstOrNull() ?: return@future defaultResult

            val voiceQuery = firstItem.requestMetadata.searchQuery
            if (!voiceQuery.isNullOrBlank()) {
                val results = withContext(Dispatchers.IO) {
                    searchPlayableQueue(voiceQuery)
                }
                if (results.isNotEmpty()) {
                    return@future MediaSession.MediaItemsWithStartPosition(
                        results,
                        0,
                        startPositionMs,
                    )
                }
            }

            val path = firstItem.mediaId.split("/")
            when (path.firstOrNull()) {
                MusicService.QUICK_PICKS -> {
                    val songId = path.getOrNull(1) ?: return@future defaultResult
                    val quickPicks = withContext(Dispatchers.IO) {
                        database.quickPicks().first().ifEmpty {
                            database.songsByPlayTimeAsc().first().asReversed().take(50)
                        }
                    }
                    MediaSession.MediaItemsWithStartPosition(
                        quickPicks.map { it.toMediaItem() },
                        quickPicks.indexOfFirst { it.id == songId }.takeIf { it != -1 } ?: 0,
                        startPositionMs,
                    )
                }

                MusicService.QUEUE -> {
                    val targetIdx = path.getOrNull(1)?.toIntOrNull() ?: 0
                    val queueItems = getQueueItems()
                    if (queueItems.isEmpty()) defaultResult
                    else MediaSession.MediaItemsWithStartPosition(
                        queueItems,
                        targetIdx.coerceIn(0, queueItems.lastIndex),
                        startPositionMs,
                    )
                }

                MusicService.SEARCH -> {
                    val songId = path.getOrNull(1) ?: return@future defaultResult
                    val cachedMatches = searchResultsCache.values.firstOrNull { list ->
                        list.any { it.mediaId.substringAfterLast("/") == songId }
                    }
                    if (cachedMatches != null) {
                        val playable = withContext(Dispatchers.IO) {
                            cachedMatches.mapNotNull { item ->
                                val id = item.mediaId.substringAfterLast("/")
                                database.song(id).first()?.toMediaItem() ?: item.buildUpon().setMediaId(id).build()
                            }
                        }
                        val idx = playable.indexOfFirst { it.mediaId == songId }.takeIf { it != -1 } ?: 0
                        MediaSession.MediaItemsWithStartPosition(playable, idx, startPositionMs)
                    } else {
                        val songItem = withContext(Dispatchers.IO) {
                            database.song(songId).first()?.toMediaItem()
                                ?: YouTube.queue(listOf(songId)).getOrNull()?.firstOrNull()?.toMediaItem()
                        }
                        if (songItem != null) {
                            MediaSession.MediaItemsWithStartPosition(listOf(songItem), 0, startPositionMs)
                        } else {
                            defaultResult
                        }
                    }
                }

                MusicService.SONG -> {
                    val songId = path.getOrNull(1) ?: return@future defaultResult
                    val allSongs = database.songsByCreateDateAsc().first()
                    MediaSession.MediaItemsWithStartPosition(
                        allSongs.map { it.toMediaItem() },
                        allSongs.indexOfFirst { it.id == songId }.takeIf { it != -1 } ?: 0,
                        startPositionMs,
                    )
                }

                MusicService.ARTIST -> {
                    val songId = path.getOrNull(2) ?: return@future defaultResult
                    val artistId = path.getOrNull(1) ?: return@future defaultResult
                    val songs = database.artistSongsByCreateDateAsc(artistId).first()
                    MediaSession.MediaItemsWithStartPosition(
                        songs.map { it.toMediaItem() },
                        songs.indexOfFirst { it.id == songId }.takeIf { it != -1 } ?: 0,
                        startPositionMs,
                    )
                }

                MusicService.ALBUM -> {
                    val songId = path.getOrNull(2) ?: return@future defaultResult
                    val albumId = path.getOrNull(1) ?: return@future defaultResult
                    val albumWithSongs =
                        database.albumWithSongs(albumId).first() ?: return@future defaultResult
                    MediaSession.MediaItemsWithStartPosition(
                        albumWithSongs.songs.map { it.toMediaItem() },
                        albumWithSongs.songs.indexOfFirst { it.id == songId }.takeIf { it != -1 }
                            ?: 0,
                        startPositionMs,
                    )
                }

                MusicService.PLAYLIST -> {
                    val songId = path.getOrNull(2) ?: return@future defaultResult
                    val playlistId = path.getOrNull(1) ?: return@future defaultResult
                    val songs =
                        when (playlistId) {
                            PlaylistEntity.LIKED_PLAYLIST_ID -> database.likedSongs(
                                SongSortType.CREATE_DATE,
                                descending = true
                            )

                            PlaylistEntity.DOWNLOADED_PLAYLIST_ID -> {
                                val downloads = downloadUtil.downloads.value
                                database
                                    .allSongs()
                                    .flowOn(Dispatchers.IO)
                                    .map { songs ->
                                        songs.filter {
                                            downloads[it.id]?.state == Download.STATE_COMPLETED
                                        }
                                    }.map { songs ->
                                        songs
                                            .map { it to downloads[it.id] }
                                            .sortedBy { it.second?.updateTimeMs ?: 0L }
                                            .map { it.first }
                                    }
                            }

                            else ->
                                database.playlistSongs(playlistId).map { list ->
                                    list.map { it.song }
                                }
                        }.first()
                    MediaSession.MediaItemsWithStartPosition(
                        songs.map { it.toMediaItem() },
                        songs.indexOfFirst { it.id == songId }.takeIf { it != -1 } ?: 0,
                        startPositionMs,
                    )
                }

                else -> {
                    val rawId = path.lastOrNull() ?: return@future defaultResult
                    val dbSong = withContext(Dispatchers.IO) { database.song(rawId).first() }
                    if (dbSong != null) {
                        MediaSession.MediaItemsWithStartPosition(listOf(dbSong.toMediaItem()), 0, startPositionMs)
                    } else {
                        defaultResult
                    }
                }
            }
        }

    override fun onPlaybackResumption(
        mediaSession: MediaSession,
        controller: MediaSession.ControllerInfo,
    ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> =
        scope.future(Dispatchers.IO) {
            if (!isAutoResumeEnabled()) {
                return@future MediaSession.MediaItemsWithStartPosition(emptyList(), 0, 0L)
            }
            val saved = getPersistentQueue()
            if (saved != null && saved.mediaItems.isNotEmpty()) {
                return@future saved
            }
            val fallbackSongs = database.quickPicks().first().ifEmpty {
                database.songsByPlayTimeAsc().first().asReversed()
            }.take(20)
            MediaSession.MediaItemsWithStartPosition(
                fallbackSongs.map { it.toMediaItem() },
                0,
                0L,
            )
        }

    private suspend fun performSearch(query: String): List<MediaItem> {
        val clean = query.trim()
        if (clean.isBlank()) return emptyList()

        val localSongs = database.searchSongs(clean, 20).first().map {
            it.toMediaItem(MusicService.SEARCH)
        }
        val seenIds = localSongs.mapTo(HashSet()) { it.mediaId.substringAfterLast("/") }

        val onlineSongs = withTimeoutOrNull(4500L) {
            YouTube.search(clean, YouTube.SearchFilter.FILTER_SONG).getOrNull()?.items
                ?.filterIsInstance<SongItem>()
                ?.mapNotNull { songItem ->
                    if (!seenIds.add(songItem.id)) return@mapNotNull null
                    MediaItem.Builder()
                        .setMediaId("${MusicService.SEARCH}/${songItem.id}")
                        .setMediaMetadata(
                            MediaMetadata.Builder()
                                .setTitle(songItem.title)
                                .setSubtitle(songItem.artists.joinToString { it.name })
                                .setArtist(songItem.artists.joinToString { it.name })
                                .setArtworkUri(songItem.thumbnail.toUri())
                                .setIsPlayable(true)
                                .setIsBrowsable(false)
                                .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                                .build()
                        )
                        .build()
                }
                .orEmpty()
        }.orEmpty()

        return (localSongs + onlineSongs).take(40)
    }

    private suspend fun searchPlayableQueue(query: String): List<MediaItem> {
        val clean = query.trim()
        val localSongs = database.searchSongs(clean, 20).first()
        if (localSongs.isNotEmpty()) {
            return localSongs.map { it.toMediaItem() }
        }
        val onlineItems = withTimeoutOrNull(5000L) {
            YouTube.search(clean, YouTube.SearchFilter.FILTER_SONG).getOrNull()?.items
                ?.filterIsInstance<SongItem>()
                .orEmpty()
        }.orEmpty()
        return onlineItems.map { songItem ->
            val meta = songItem.toMediaMetadata()
            database.query { insert(meta) }
            meta.toMediaItem()
        }
    }

    private fun paginate(items: List<MediaItem>, page: Int, pageSize: Int): List<MediaItem> {
        if (pageSize <= 0 || pageSize == Int.MAX_VALUE) return items
        val start = (page * pageSize).coerceAtLeast(0)
        if (start >= items.size) return emptyList()
        val end = (start + pageSize).coerceAtMost(items.size)
        return items.subList(start, end)
    }

    private fun drawableUri(
        @DrawableRes id: Int,
    ) = Uri
        .Builder()
        .scheme(ContentResolver.SCHEME_ANDROID_RESOURCE)
        .authority(context.resources.getResourcePackageName(id))
        .appendPath(context.resources.getResourceTypeName(id))
        .appendPath(context.resources.getResourceEntryName(id))
        .build()

    private fun browsableMediaItem(
        id: String,
        title: String,
        subtitle: String?,
        iconUri: Uri?,
        mediaType: Int = MediaMetadata.MEDIA_TYPE_MUSIC,
        gridHint: Boolean = false,
    ): MediaItem {
        val extras = if (gridHint) {
            Bundle().apply {
                putInt(CONTENT_STYLE_BROWSABLE_HINT, CONTENT_STYLE_GRID_ITEM)
                putInt(CONTENT_STYLE_PLAYABLE_HINT, CONTENT_STYLE_LIST_ITEM)
            }
        } else {
            null
        }
        return MediaItem
            .Builder()
            .setMediaId(id)
            .setMediaMetadata(
                MediaMetadata
                    .Builder()
                    .setTitle(title)
                    .setSubtitle(subtitle)
                    .setArtist(subtitle)
                    .setArtworkUri(iconUri)
                    .setIsPlayable(false)
                    .setIsBrowsable(true)
                    .setMediaType(mediaType)
                    .setExtras(extras)
                    .build(),
            ).build()
    }

    private fun Song.toMediaItem(path: String) =
        MediaItem
            .Builder()
            .setMediaId("$path/$id")
            .setMediaMetadata(
                MediaMetadata
                    .Builder()
                    .setTitle(song.title)
                    .setSubtitle(artists.joinToString { it.name })
                    .setArtist(artists.joinToString { it.name })
                    .setArtworkUri(song.thumbnailUrl?.toUri())
                    .setIsPlayable(true)
                    .setIsBrowsable(false)
                    .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                    .build(),
            ).build()

    companion object {
        private const val CONTENT_STYLE_SUPPORTED = "android.media.browse.CONTENT_STYLE_SUPPORTED"
        private const val CONTENT_STYLE_BROWSABLE_HINT = "android.media.browse.CONTENT_STYLE_BROWSABLE_HINT"
        private const val CONTENT_STYLE_PLAYABLE_HINT = "android.media.browse.CONTENT_STYLE_PLAYABLE_HINT"
        private const val CONTENT_STYLE_LIST_ITEM = 1
        private const val CONTENT_STYLE_GRID_ITEM = 2

        fun isWearPackage(pkg: String): Boolean =
            pkg.contains("wear", ignoreCase = true) ||
                pkg.contains("watch", ignoreCase = true) ||
                pkg.contains("clockwork", ignoreCase = true)

        fun isAutoPackage(pkg: String): Boolean =
            pkg.contains("gearhead", ignoreCase = true) ||
                pkg.contains("android.car", ignoreCase = true) ||
                pkg.contains("auto", ignoreCase = true)
    }
}
