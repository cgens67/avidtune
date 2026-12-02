package com.cgens67.avidtune.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.datasource.cache.SimpleCache
import com.cgens67.avidtune.db.MusicDatabase
import com.cgens67.avidtune.db.entities.Song
import com.cgens67.avidtune.di.PlayerCache
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CachePlaylistViewModel @Inject constructor(
    private val database: MusicDatabase,
    @PlayerCache private val playerCache: SimpleCache,
) : ViewModel() {

    private val cachedIdsFlow = MutableStateFlow<Set<String>?>(null)

    val cachedSongs: StateFlow<List<Song>?> =
        cachedIdsFlow
            .flatMapLatest { ids ->
                when {
                    ids == null -> flowOf(null)
                    ids.isEmpty() -> flowOf(emptyList())
                    else -> {
                        val chunks = ids.toList().chunked(500)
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
            .flowOn(Dispatchers.IO)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        refreshCachedSongs()
    }

    fun refreshCachedSongs() {
        viewModelScope.launch(Dispatchers.IO) {
            val ids = runCatching {
                playerCache.keys.map { it.toString() }.toSet()
            }.getOrDefault(emptySet())
            cachedIdsFlow.value = ids
        }
    }
}
