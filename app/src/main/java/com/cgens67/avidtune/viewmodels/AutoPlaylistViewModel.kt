package com.cgens67.avidtune.viewmodels

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.exoplayer.offline.Download
import com.cgens67.avidtune.constants.SongSortDescendingKey
import com.cgens67.avidtune.constants.SongSortType
import com.cgens67.avidtune.constants.SongSortTypeKey
import com.cgens67.avidtune.db.MusicDatabase
import com.cgens67.avidtune.extensions.reversed
import com.cgens67.avidtune.extensions.toEnum
import com.cgens67.avidtune.playback.DownloadUtil
import com.cgens67.avidtune.utils.SyncUtils
import com.cgens67.avidtune.utils.dataStore
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AutoPlaylistViewModel
@Inject
constructor(
    @ApplicationContext context: Context,
    database: MusicDatabase,
    downloadUtil: DownloadUtil,
    savedStateHandle: SavedStateHandle,
    private val syncUtils: SyncUtils,
) : ViewModel() {
    val playlist = savedStateHandle.get<String>("playlist")!!

    @OptIn(ExperimentalCoroutinesApi::class)
    val likedSongs =
        context.dataStore.data
            .map {
                it[SongSortTypeKey].toEnum(SongSortType.CREATE_DATE) to (it[SongSortDescendingKey]
                    ?: true)
            }
            .distinctUntilChanged()
            .flatMapLatest { (sortType, descending) ->
                when (playlist) {
                    "liked" -> database.likedSongs(sortType, descending).flowOn(Dispatchers.IO)
                    "downloaded" -> downloadUtil.downloads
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
                                songsFlow.map { songs ->
                                    when (sortType) {
                                        SongSortType.CREATE_DATE -> songs.sortedBy {
                                            completedTimes[it.id] ?: 0L
                                        }
                                        SongSortType.NAME -> songs.sortedBy { it.song.title }
                                        SongSortType.ARTIST -> songs.sortedBy { song ->
                                            song.artists.joinToString(separator = "") { it.name }
                                        }
                                        SongSortType.PLAY_TIME -> songs.sortedBy { it.song.totalPlayTime }
                                    }.reversed(descending)
                                }
                            }
                        }.flowOn(Dispatchers.IO)

                    else -> MutableStateFlow(emptyList())
                }
            }.stateIn(viewModelScope, SharingStarted.Lazily, null)

    fun syncLikedSongs() {
        viewModelScope.launch(Dispatchers.IO) { syncUtils.syncLikedSongs() }
    }
}
