package com.cgens67.avidtune.viewmodels

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.datasource.cache.SimpleCache
import com.cgens67.avidtune.constants.CachedSongSortDescendingKey
import com.cgens67.avidtune.constants.CachedSongSortType
import com.cgens67.avidtune.constants.CachedSongSortTypeKey
import com.cgens67.avidtune.db.MusicDatabase
import com.cgens67.avidtune.db.entities.Song
import com.cgens67.avidtune.di.PlayerCache
import com.cgens67.avidtune.extensions.reversed
import com.cgens67.avidtune.extensions.toEnum
import com.cgens67.avidtune.utils.dataStore
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.Collator
import java.util.Locale
import javax.inject.Inject

private const val MIN_PLAYABLE_CACHED_BYTES = 32L * 1024L

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CachePlaylistViewModel @Inject constructor(
    @ApplicationContext context: Context,
    private val database: MusicDatabase,
    @PlayerCache private val playerCache: SimpleCache,
) : ViewModel() {

    private val cachedMetaFlow = MutableStateFlow<Map<String, Long>?>(null)

    private val sortPreferenceFlow =
        context.dataStore.data
            .map { prefs ->
                prefs[CachedSongSortTypeKey].toEnum(CachedSongSortType.TIME_ENTERED) to
                    (prefs[CachedSongSortDescendingKey] ?: true)
            }
            .distinctUntilChanged()

    private val rawCachedSongsFlow =
        cachedMetaFlow
            .flatMapLatest { meta ->
                when {
                    meta == null -> flowOf(null)
                    meta.isEmpty() -> flowOf(emptyList())
                    else -> {
                        val chunks = meta.keys.toList().chunked(500)
                        if (chunks.size == 1) {
                            database.songsByIds(chunks.first())
                        } else {
                            combine(chunks.map { database.songsByIds(it) }) { lists ->
                                lists.flatMap { it }
                            }
                        }
                    }
                }
            }

    val cachedSongs: StateFlow<List<Song>?> =
        combine(
            rawCachedSongsFlow,
            cachedMetaFlow,
            sortPreferenceFlow,
        ) { songs, meta, (sortType, descending) ->
            if (songs == null || meta == null) return@combine null
            sortCachedSongs(
                songs = songs,
                enteredTimestamps = meta,
                sortType = sortType,
                descending = descending,
            )
        }
            .flowOn(Dispatchers.IO)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        refreshCachedSongs()
    }

    fun refreshCachedSongs() {
        viewModelScope.launch(Dispatchers.IO) {
            val meta = runCatching {
                playerCache.keys.mapNotNull { rawKey ->
                    val id = rawKey.toString()
                    val cachedBytes = runCatching {
                        playerCache.getCachedBytes(id, 0L, Long.MAX_VALUE)
                    }.getOrDefault(0L)
                    if (cachedBytes < MIN_PLAYABLE_CACHED_BYTES) {
                        null
                    } else {
                        val lastTouch = runCatching {
                            playerCache.getCachedSpans(id).maxOfOrNull { it.lastTouchTimestamp }
                        }.getOrNull() ?: 0L
                        id to lastTouch
                    }
                }.toMap()
            }.getOrDefault(emptyMap())
            cachedMetaFlow.value = meta
        }
    }

    private fun sortCachedSongs(
        songs: List<Song>,
        enteredTimestamps: Map<String, Long>,
        sortType: CachedSongSortType,
        descending: Boolean,
    ): List<Song> {
        if (songs.isEmpty()) return emptyList()
        val collator = Collator.getInstance(Locale.getDefault()).apply {
            strength = Collator.PRIMARY
        }

        return when (sortType) {
            CachedSongSortType.TIME_ENTERED ->
                songs.sortedWith(
                    compareBy<Song> { enteredTimestamps[it.id] ?: 0L }
                        .thenBy(collator) { it.song.title }
                        .thenBy { it.id }
                ).reversed(descending)

            CachedSongSortType.NAME ->
                songs.sortedWith(
                    compareBy<Song, String>(collator) { it.song.title }
                        .thenBy(collator) { it.artists.joinToString(", ") { a -> a.name } }
                        .thenBy { it.id }
                ).reversed(descending)

            CachedSongSortType.ARTIST ->
                songs.sortedWith(
                    compareBy<Song, String>(collator) { it.artists.joinToString(", ") { a -> a.name } }
                        .thenBy(collator) { it.album?.title ?: it.song.albumName.orEmpty() }
                        .thenBy(collator) { it.song.title }
                        .thenBy { it.id }
                ).reversed(descending)

            CachedSongSortType.ALBUM -> {
                val withAlbum = songs.filter { !(it.album?.title ?: it.song.albumName).isNullOrBlank() }
                    .sortedWith(
                        compareBy<Song, String>(collator) { it.album?.title ?: it.song.albumName.orEmpty() }
                            .thenBy(collator) { it.artists.joinToString(", ") { a -> a.name } }
                            .thenBy(collator) { it.song.title }
                            .thenBy { it.id }
                    )
                    .reversed(descending)
                val withoutAlbum = songs.filter { (it.album?.title ?: it.song.albumName).isNullOrBlank() }
                    .sortedWith(
                        compareBy<Song, String>(collator) { it.artists.joinToString(", ") { a -> a.name } }
                            .thenBy(collator) { it.song.title }
                            .thenBy { it.id }
                    )
                    .reversed(descending)
                withAlbum + withoutAlbum
            }
        }
    }
}
