@file:OptIn(ExperimentalCoroutinesApi::class)

package com.cgens67.avidtune.viewmodels

import android.content.Context
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.exoplayer.offline.Download
import com.cgens67.innertube.YouTube
import com.cgens67.avidtune.constants.AlbumFilter
import com.cgens67.avidtune.constants.AlbumFilterKey
import com.cgens67.avidtune.constants.AlbumSortDescendingKey
import com.cgens67.avidtune.constants.AlbumSortType
import com.cgens67.avidtune.constants.AlbumSortTypeKey
import com.cgens67.avidtune.constants.ArtistFilter
import com.cgens67.avidtune.constants.ArtistFilterKey
import com.cgens67.avidtune.constants.ArtistSongSortDescendingKey
import com.cgens67.avidtune.constants.ArtistSongSortType
import com.cgens67.avidtune.constants.ArtistSongSortTypeKey
import com.cgens67.avidtune.constants.ArtistSortDescendingKey
import com.cgens67.avidtune.constants.ArtistSortType
import com.cgens67.avidtune.constants.ArtistSortTypeKey
import com.cgens67.avidtune.constants.LibraryFilter
import com.cgens67.avidtune.constants.PlaylistSortDescendingKey
import com.cgens67.avidtune.constants.PlaylistSortType
import com.cgens67.avidtune.constants.PlaylistSortTypeKey
import com.cgens67.avidtune.constants.PodcastSortDescendingKey
import com.cgens67.avidtune.constants.PodcastSortTypeKey
import com.cgens67.avidtune.constants.SongFilter
import com.cgens67.avidtune.constants.SongFilterKey
import com.cgens67.avidtune.constants.SongSortDescendingKey
import com.cgens67.avidtune.constants.SongSortType
import com.cgens67.avidtune.constants.SongSortTypeKey
import com.cgens67.avidtune.constants.TopSize
import com.cgens67.avidtune.db.MusicDatabase
import com.cgens67.avidtune.extensions.reversed
import com.cgens67.avidtune.extensions.toEnum
import com.cgens67.avidtune.playback.DownloadUtil
import com.cgens67.avidtune.utils.SyncUtils
import com.cgens67.avidtune.utils.dataStore
import com.cgens67.avidtune.utils.reportException
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.Collator
import java.time.Duration
import java.time.LocalDateTime
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class LibrarySongsViewModel
@Inject
constructor(
    @ApplicationContext context: Context,
    database: MusicDatabase,
    downloadUtil: DownloadUtil,
    private val syncUtils: SyncUtils,
) : ViewModel() {
    val allSongs =
        context.dataStore.data
            .map {
                Triple(
                    it[SongFilterKey].toEnum(SongFilter.LIKED),
                    it[SongSortTypeKey].toEnum(SongSortType.CREATE_DATE),
                    (it[SongSortDescendingKey] ?: true),
                )
            }.distinctUntilChanged()
            .flatMapLatest { (filter, sortType, descending) ->
                when (filter) {
                    SongFilter.LIBRARY -> database.songs(sortType, descending).flowOn(Dispatchers.IO)
                    SongFilter.LIKED -> database.likedSongs(sortType, descending).flowOn(Dispatchers.IO)
                    SongFilter.DOWNLOADED ->
                        downloadUtil.downloads
                            .map { downloads ->
                                downloads.filterValues { it.state == Download.STATE_COMPLETED }
                                    .mapValues { it.value.updateTimeMs }
                            }
                            .distinctUntilChanged()
                            .flatMapLatest { completedTimes ->
                                val ids = completedTimes.keys.toList()
                                if (ids.isEmpty()) {
                                    flowOf(emptyList())
                                } else {
                                    val chunks = ids.chunked(500)
                                    val songsFlow = if (chunks.size == 1) {
                                        database.songsByIds(chunks.first())
                                    } else {
                                        combine(chunks.map { database.songsByIds(it) }) { lists ->
                                            lists.flatMap { it }
                                        }
                                    }
                                    songsFlow.map { downloaded ->
                                        when (sortType) {
                                            SongSortType.CREATE_DATE -> downloaded.sortedBy {
                                                completedTimes[it.id] ?: 0L
                                            }

                                            SongSortType.NAME -> downloaded.sortedBy { it.song.title }
                                            SongSortType.ARTIST -> {
                                                val collator = Collator.getInstance(Locale.getDefault())
                                                collator.strength = Collator.PRIMARY
                                                downloaded
                                                    .sortedWith(
                                                        compareBy(collator) { song ->
                                                            song.artists.joinToString("") { it.name }
                                                        },
                                                    ).groupBy { it.album?.title }
                                                    .flatMap { (_, songsByAlbum) ->
                                                        songsByAlbum.sortedBy { album ->
                                                            album.artists.joinToString("") { it.name }
                                                        }
                                                    }
                                            }

                                            SongSortType.PLAY_TIME -> downloaded.sortedBy { it.song.totalPlayTime }
                                        }.reversed(descending)
                                    }
                                }
                            }.flowOn(Dispatchers.IO)
                }
            }.stateIn(viewModelScope, SharingStarted.Lazily, null)

    fun syncLikedSongs() {
        viewModelScope.launch(Dispatchers.IO) { syncUtils.syncLikedSongs() }
    }

    fun syncLibrarySongs() {
        viewModelScope.launch(Dispatchers.IO) { syncUtils.syncLibrarySongs() }
    }
}

@HiltViewModel
class LibraryArtistsViewModel
@Inject
constructor(
    @ApplicationContext context: Context,
    database: MusicDatabase,
    private val syncUtils: SyncUtils,
) : ViewModel() {
    val allArtists =
        context.dataStore.data
            .map {
                Triple(
                    it[ArtistFilterKey].toEnum(ArtistFilter.LIKED),
                    it[ArtistSortTypeKey].toEnum(ArtistSortType.CREATE_DATE),
                    it[ArtistSortDescendingKey] ?: true,
                )
            }.distinctUntilChanged()
            .flatMapLatest { (filter, sortType, descending) ->
                when (filter) {
                    ArtistFilter.LIBRARY -> database.artists(sortType, descending).flowOn(Dispatchers.IO)
                    ArtistFilter.LIKED -> database.artistsBookmarked(sortType, descending).flowOn(Dispatchers.IO)
                }
            }.stateIn(viewModelScope, SharingStarted.Lazily, null)

    fun sync() {
        viewModelScope.launch(Dispatchers.IO) { syncUtils.syncArtistsSubscriptions() }
    }

    init {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                allArtists.filterNotNull().collect { artists ->
                    artists
                        .map { it.artist }
                        .filter {
                            it.thumbnailUrl == null || Duration.between(
                                it.lastUpdateTime,
                                LocalDateTime.now()
                            ) > Duration.ofDays(10)
                        }.forEach { artist ->
                            YouTube.artist(artist.id).onSuccess { artistPage ->
                                database.query {
                                    update(artist, artistPage)
                                }
                            }.onFailure {
                                reportException(it)
                            }
                        }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                reportException(e)
            }
        }
    }
}

@HiltViewModel
class LibraryAlbumsViewModel
@Inject
constructor(
    @ApplicationContext context: Context,
    database: MusicDatabase,
    private val syncUtils: SyncUtils,
) : ViewModel() {
    val allAlbums =
        context.dataStore.data
            .map {
                Triple(
                    it[AlbumFilterKey].toEnum(AlbumFilter.LIKED),
                    it[AlbumSortTypeKey].toEnum(AlbumSortType.CREATE_DATE),
                    it[AlbumSortDescendingKey] ?: true,
                )
            }.distinctUntilChanged()
            .flatMapLatest { (filter, sortType, descending) ->
                when (filter) {
                    AlbumFilter.LIBRARY -> database.albums(sortType, descending).flowOn(Dispatchers.IO)
                    AlbumFilter.LIKED -> database.albumsLiked(sortType, descending).flowOn(Dispatchers.IO)
                }
            }.stateIn(viewModelScope, SharingStarted.Lazily, null)

    fun sync() {
        viewModelScope.launch(Dispatchers.IO) { syncUtils.syncLikedAlbums() }
    }

    init {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                allAlbums.filterNotNull().collect { albums ->
                    albums
                        .filter {
                            it.album.songCount == 0
                        }.forEach { album ->
                            YouTube
                                .album(album.id)
                                .onSuccess { albumPage ->
                                    database.query {
                                        update(album.album, albumPage, album.artists)
                                    }
                                }.onFailure {
                                    reportException(it)
                                    if (it.message?.contains("NOT_FOUND") == true) {
                                        database.query {
                                            delete(album.album)
                                        }
                                    }
                                }
                        }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                reportException(e)
            }
        }
    }
}

@HiltViewModel
class LibraryPlaylistsViewModel
@Inject
constructor(
    @ApplicationContext context: Context,
    database: MusicDatabase,
    private val syncUtils: SyncUtils,
) : ViewModel() {
    val allPlaylists =
        context.dataStore.data
            .map {
                it[PlaylistSortTypeKey].toEnum(PlaylistSortType.CREATE_DATE) to (it[PlaylistSortDescendingKey]
                    ?: true)
            }.distinctUntilChanged()
            .flatMapLatest { (sortType, descending) ->
                database.playlists(sortType, descending)
            }.stateIn(viewModelScope, SharingStarted.Lazily, null)

    fun sync() {
        viewModelScope.launch(Dispatchers.IO) { syncUtils.syncSavedPlaylists() }
    }

    val topValue =
        context.dataStore.data
            .map { it[TopSize] ?: "50" }
            .distinctUntilChanged()
}

@HiltViewModel
class LibraryPodcastsViewModel
@Inject
constructor(
    @ApplicationContext context: Context,
    database: MusicDatabase,
    private val syncUtils: SyncUtils,
) : ViewModel() {
    val allPodcasts =
        context.dataStore.data
            .map {
                it[PodcastSortTypeKey].toEnum(PlaylistSortType.CREATE_DATE) to (it[PodcastSortDescendingKey]
                    ?: true)
            }.distinctUntilChanged()
            .flatMapLatest { (sortType, descending) ->
                database.podcasts(sortType, descending)
            }.stateIn(viewModelScope, SharingStarted.Lazily, null)

    fun sync() {
        viewModelScope.launch(Dispatchers.IO) { syncUtils.syncSavedPodcasts() }
    }
}

@HiltViewModel
class ArtistSongsViewModel
@Inject
constructor(
    @ApplicationContext context: Context,
    database: MusicDatabase,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val artistId = savedStateHandle.get<String>("artistId")!!
    val artist =
        database
            .artist(artistId)
            .stateIn(viewModelScope, SharingStarted.Lazily, null)

    val songs =
        context.dataStore.data
            .map {
                it[ArtistSongSortTypeKey].toEnum(ArtistSongSortType.CREATE_DATE) to (it[ArtistSongSortDescendingKey]
                    ?: true)
            }.distinctUntilChanged()
            .flatMapLatest { (sortType, descending) ->
                database.artistSongs(artistId, sortType, descending)
            }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
}

@HiltViewModel
class LibraryMixViewModel
@Inject
constructor(
    @ApplicationContext context: Context,
    database: MusicDatabase,
) : ViewModel() {
    val topValue =
        context.dataStore.data
            .map { it[TopSize] ?: "50" }
            .distinctUntilChanged()
    var artists =
        database
            .artistsBookmarked(
                ArtistSortType.CREATE_DATE,
                true,
            ).stateIn(viewModelScope, SharingStarted.Lazily, null)
    var albums = database.albumsLiked(AlbumSortType.CREATE_DATE, true)
        .stateIn(viewModelScope, SharingStarted.Lazily, null)
    var playlists = combine(
        database.playlists(PlaylistSortType.CREATE_DATE, true),
        database.podcasts(PlaylistSortType.CREATE_DATE, true),
    ) { playlists, podcasts ->
        playlists + podcasts
    }.stateIn(viewModelScope, SharingStarted.Lazily, null)

    init {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                albums.filterNotNull().collect { albums ->
                    albums
                        .filter {
                            it.album.songCount == 0
                        }.forEach { album ->
                            YouTube
                                .album(album.id)
                                .onSuccess { albumPage ->
                                    database.query {
                                        update(album.album, albumPage, album.artists)
                                    }
                                }.onFailure {
                                    reportException(it)
                                    if (it.message?.contains("NOT_FOUND") == true) {
                                        database.query {
                                            delete(album.album)
                                        }
                                    }
                                }
                        }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                reportException(e)
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                artists.filterNotNull().collect { artists ->
                    artists
                        .map { it.artist }
                        .filter {
                            it.thumbnailUrl == null ||
                                    Duration.between(
                                        it.lastUpdateTime,
                                        LocalDateTime.now(),
                                    ) > Duration.ofDays(10)
                        }.forEach { artist ->
                            YouTube.artist(artist.id).onSuccess { artistPage ->
                                database.query {
                                    update(artist, artistPage)
                                }
                            }.onFailure {
                                reportException(it)
                            }
                        }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                reportException(e)
            }
        }
    }
}

@HiltViewModel
class LibraryViewModel
@Inject
constructor() : ViewModel() {
    private val curScreen = mutableStateOf(LibraryFilter.LIBRARY)
    val filter: MutableState<LibraryFilter> = curScreen
}
