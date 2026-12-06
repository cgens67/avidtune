package com.cgens67.avidtune.viewmodels

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cgens67.avidtune.aicontentfilter.FilterAiContentUseCase
import com.cgens67.avidtune.aicontentfilter.LoadAiContentFilterPolicyUseCase
import com.cgens67.avidtune.constants.HideExplicitKey
import com.cgens67.avidtune.constants.HideMusicVideosKey
import com.cgens67.avidtune.constants.LastNewReleaseCheckKey
import com.cgens67.avidtune.db.MusicDatabase
import com.cgens67.avidtune.utils.dataStore
import com.cgens67.avidtune.utils.get
import com.cgens67.avidtune.utils.reportException
import com.cgens67.innertube.YouTube
import com.cgens67.innertube.models.AlbumItem
import com.cgens67.innertube.models.AlbumType
import com.cgens67.innertube.models.filterExplicit
import com.cgens67.innertube.models.filterVideoSongs
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class NewReleaseSort {
    RECOMMENDED,
    TITLE_ASC,
    ARTIST_ASC,
    YEAR_DESC,
}

@HiltViewModel
class NewReleaseViewModel
@Inject
constructor(
    @ApplicationContext val context: Context,
    private val database: MusicDatabase,
    private val loadAiContentFilterPolicy: LoadAiContentFilterPolicyUseCase,
    private val filterAiContent: FilterAiContentUseCase
) : ViewModel() {
    private val _newReleaseAlbums = MutableStateFlow<List<AlbumItem>>(emptyList())
    val newReleaseAlbums = _newReleaseAlbums.asStateFlow()

    private val _hasNewReleases = MutableStateFlow(false)
    val hasNewReleases = _hasNewReleases.asStateFlow()

    private val _selectedTypes = MutableStateFlow<Set<AlbumType>>(emptySet())
    val selectedTypes: StateFlow<Set<AlbumType>> = _selectedTypes.asStateFlow()

    private val _sortOption = MutableStateFlow(NewReleaseSort.RECOMMENDED)
    val sortOption: StateFlow<NewReleaseSort> = _sortOption.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _hasError = MutableStateFlow(false)
    val hasError: StateFlow<Boolean> = _hasError.asStateFlow()

    val typeCounts: StateFlow<Map<AlbumType, Int>> = _newReleaseAlbums
        .map { albums ->
            val counts = mutableMapOf(
                AlbumType.ALBUM to 0,
                AlbumType.EP to 0,
                AlbumType.SINGLE to 0,
            )
            albums.forEach { album ->
                val resolvedType = album.type ?: AlbumType.ALBUM
                counts[resolvedType] = (counts[resolvedType] ?: 0) + 1
            }
            counts.toMap()
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val filteredAlbums: StateFlow<List<AlbumItem>> = combine(
        _newReleaseAlbums,
        _selectedTypes,
        _sortOption,
    ) { albums, types, sort ->
        val filtered = if (types.isEmpty()) {
            albums
        } else {
            albums.filter { (it.type ?: AlbumType.ALBUM) in types }
        }
        when (sort) {
            NewReleaseSort.RECOMMENDED -> filtered
            NewReleaseSort.TITLE_ASC -> filtered.sortedBy { it.title.lowercase() }
            NewReleaseSort.ARTIST_ASC -> filtered.sortedBy {
                it.artists?.firstOrNull()?.name?.lowercase() ?: "\uffff"
            }
            NewReleaseSort.YEAR_DESC -> filtered.sortedByDescending { it.year ?: 0 }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _isLoading.value = true
            _hasError.value = false
            val policy = loadAiContentFilterPolicy()
            YouTube
                .newReleaseAlbums()
                .onSuccess { albums ->
                    val artists: MutableMap<Int, String> = mutableMapOf()
                    val favouriteArtists: MutableMap<Int, String> = mutableMapOf()
                    database.allArtistsByPlayTime().first().let { list ->
                        var favIndex = 0
                        for ((artistsIndex, artist) in list.withIndex()) {
                            artists[artistsIndex] = artist.id
                            if (artist.artist.bookmarkedAt != null) {
                                favouriteArtists[favIndex] = artist.id
                                favIndex++
                            }
                        }
                    }

                    val filteredAi = filterAiContent(albums, policy)

                    val sortedAlbums = filteredAi
                        .sortedBy { album ->
                            val artistIds = album.artists.orEmpty().mapNotNull { it.id }
                            val firstArtistKey =
                                artistIds.firstNotNullOfOrNull { artistId ->
                                    if (artistId in favouriteArtists.values) {
                                        favouriteArtists.entries.firstOrNull { it.value == artistId }?.key
                                    } else {
                                        artists.entries.firstOrNull { it.value == artistId }?.key
                                    }
                                } ?: Int.MAX_VALUE
                            firstArtistKey
                        }
                        .filterExplicit(context.dataStore.get(HideExplicitKey, false))
                        .filterVideoSongs(context.dataStore.get(HideMusicVideosKey, false))

                    _newReleaseAlbums.value = sortedAlbums
                    checkForNewReleases()
                }
                .onFailure {
                    _hasError.value = _newReleaseAlbums.value.isEmpty()
                    reportException(it)
                }
            _isLoading.value = false
        }
    }

    fun toggleType(type: AlbumType) {
        _selectedTypes.update { current ->
            val updated = if (type in current) current - type else current + type
            if (updated.size == AlbumType.entries.size) emptySet() else updated
        }
    }

    fun clearTypeFilters() {
        _selectedTypes.value = emptySet()
    }

    fun setSortOption(option: NewReleaseSort) {
        _sortOption.value = option
    }

    private suspend fun checkForNewReleases() {
        try {
            val lastCheckTime = context.dataStore.get(LastNewReleaseCheckKey, 0L)
            val currentTime = System.currentTimeMillis()

            if (lastCheckTime == 0L) {
                context.dataStore.updateData {
                    it.toMutablePreferences().apply {
                        set(LastNewReleaseCheckKey, currentTime)
                    }
                }
                _hasNewReleases.value = false
                return
            }

            val hasNewReleases = _newReleaseAlbums.value.isNotEmpty() &&
                (currentTime - lastCheckTime) > (24 * 60 * 60 * 1000)

            _hasNewReleases.value = hasNewReleases
        } catch (e: Exception) {
            reportException(e)
            _hasNewReleases.value = false
        }
    }

    fun markNewReleasesAsSeen() {
        viewModelScope.launch {
            try {
                context.dataStore.updateData {
                    it.toMutablePreferences().apply {
                        set(LastNewReleaseCheckKey, System.currentTimeMillis())
                    }
                }
                _hasNewReleases.value = false
            } catch (e: Exception) {
                reportException(e)
            }
        }
    }
}