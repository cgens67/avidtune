package com.cgens67.avidtune.viewmodels

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cgens67.innertube.YouTube
import com.cgens67.innertube.models.BrowseEndpoint
import com.cgens67.innertube.models.filterExplicit
import com.cgens67.innertube.models.filterVideoSongs
import com.cgens67.avidtune.constants.HideExplicitKey
import com.cgens67.avidtune.constants.HideMusicVideosKey
import com.cgens67.avidtune.models.ItemsPage
import com.cgens67.avidtune.utils.dataStore
import com.cgens67.avidtune.utils.get
import com.cgens67.avidtune.utils.reportException
import com.cgens67.avidtune.aicontentfilter.FilterAiContentUseCase
import com.cgens67.avidtune.aicontentfilter.LoadAiContentFilterPolicyUseCase
import com.cgens67.avidtune.db.MusicDatabase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class ArtistItemsViewModel
@Inject
constructor(
    @ApplicationContext val context: Context,
    database: MusicDatabase,
    savedStateHandle: SavedStateHandle,
    private val loadAiContentFilterPolicy: LoadAiContentFilterPolicyUseCase,
    private val filterAiContent: FilterAiContentUseCase
) : ViewModel() {
    private val artistId = savedStateHandle.get<String>("artistId")
    private val browseId = savedStateHandle.get<String>("browseId")!!
    private val params = savedStateHandle.get<String>("params")

    val title = MutableStateFlow("")
    val artistName = MutableStateFlow<String?>(null)
    val itemsPage = MutableStateFlow<ItemsPage?>(null)

    init {
        viewModelScope.launch {
            artistId?.let { id ->
                launch(Dispatchers.IO) {
                    val localName = database.artist(id).firstOrNull()?.artist?.name
                    if (!localName.isNullOrBlank()) {
                        artistName.value = localName
                    } else {
                        val remoteName = YouTube.artist(id).getOrNull()?.artist?.title
                        if (!remoteName.isNullOrBlank()) {
                            artistName.value = remoteName
                        }
                    }
                }
            }
            val policy = loadAiContentFilterPolicy()
            YouTube
                .artistItems(
                    BrowseEndpoint(
                        browseId = browseId,
                        params = params,
                    ),
                ).onSuccess { artistItemsPage ->
                    title.value = artistItemsPage.title
                    itemsPage.value =
                        ItemsPage(
                            items = filterAiContent(artistItemsPage.items, policy)
                                .distinctBy { it.id }
                                .filterExplicit(context.dataStore.get(HideExplicitKey, false))
                                .filterVideoSongs(context.dataStore.get(HideMusicVideosKey, false)),
                            continuation = artistItemsPage.continuation,
                        )
                }.onFailure {
                    reportException(it)
                }
        }
    }

    fun loadMore() {
        viewModelScope.launch {
            val policy = loadAiContentFilterPolicy()
            val oldItemsPage = itemsPage.value ?: return@launch
            val continuation = oldItemsPage.continuation ?: return@launch
            YouTube
                .artistItemsContinuation(continuation)
                .onSuccess { artistItemsContinuationPage ->
                    itemsPage.update {
                        val filteredItems = filterAiContent(artistItemsContinuationPage.items, policy)
                        ItemsPage(
                            items =
                                (oldItemsPage.items + filteredItems)
                                    .distinctBy { it.id }
                                    .filterExplicit(context.dataStore.get(HideExplicitKey, false))
                                    .filterVideoSongs(context.dataStore.get(HideMusicVideosKey, false)),
                            continuation = artistItemsContinuationPage.continuation,
                        )
                    }
                }.onFailure {
                    reportException(it)
                }
        }
    }
}