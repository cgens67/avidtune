package com.cgens67.avidtune.viewmodels

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cgens67.innertube.YouTube
import com.cgens67.innertube.models.filterExplicit
import com.cgens67.innertube.models.filterVideoSongs
import com.cgens67.innertube.pages.SearchSummaryPage
import com.cgens67.avidtune.constants.HideExplicitKey
import com.cgens67.avidtune.constants.HideMusicVideosKey
import com.cgens67.avidtune.models.ItemsPage
import com.cgens67.avidtune.utils.dataStore
import com.cgens67.avidtune.utils.get
import com.cgens67.avidtune.utils.reportException
import com.cgens67.avidtune.aicontentfilter.FilterAiContentUseCase
import com.cgens67.avidtune.aicontentfilter.LoadAiContentFilterPolicyUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class OnlineSearchViewModel
@Inject
constructor(
    @ApplicationContext val context: Context,
    savedStateHandle: SavedStateHandle,
    private val loadAiContentFilterPolicy: LoadAiContentFilterPolicyUseCase,
    private val filterAiContent: FilterAiContentUseCase
) : ViewModel() {
    val query = savedStateHandle.get<String>("query")!!
    val filter = MutableStateFlow<YouTube.SearchFilter?>(null)
    var summaryPage by mutableStateOf<SearchSummaryPage?>(null)
    var summaryError by mutableStateOf<String?>(null)
    val viewStateMap = mutableStateMapOf<String, ItemsPage?>()
    val viewErrorMap = mutableStateMapOf<String, String?>()
    private val retryTrigger = MutableStateFlow(0)

    init {
        viewModelScope.launch {
            val policy = loadAiContentFilterPolicy()
            combine(filter, retryTrigger) { activeFilter, _ -> activeFilter }.collect { filter ->
                if (filter == null) {
                    if (summaryPage == null) {
                        summaryError = null
                        YouTube
                            .searchSummary(query)
                            .onSuccess { result ->
                                summaryError = null
                                val filteredSummaries = result.summaries.mapNotNull { summary ->
                                    val filteredItems = filterAiContent(summary.items, policy)
                                    if (filteredItems.isEmpty()) null
                                    else summary.copy(items = filteredItems)
                                }
                                summaryPage = SearchSummaryPage(filteredSummaries)
                                    .filterExplicit(context.dataStore.get(HideExplicitKey, false))
                                    .filterMusicVideos(context.dataStore.get(HideMusicVideosKey, false))
                            }.onFailure {
                                reportException(it)
                                Timber.tag("OnlineSearchVM").e(it, "Search summary failed for query=%s", query)
                                summaryError = it.localizedMessage ?: it.message ?: "Unknown error"
                            }
                    }
                } else {
                    if (viewStateMap[filter.value] == null) {
                        viewErrorMap[filter.value] = null
                        YouTube
                            .search(query, filter)
                            .onSuccess { result ->
                                viewErrorMap[filter.value] = null
                                val filteredItems = filterAiContent(result.items, policy)
                                viewStateMap[filter.value] =
                                    ItemsPage(
                                        filteredItems
                                            .distinctBy { it.id }
                                            .filterExplicit(context.dataStore.get(HideExplicitKey, false))
                                            .filterVideoSongs(context.dataStore.get(HideMusicVideosKey, false)),
                                        result.continuation,
                                    )
                            }.onFailure {
                                reportException(it)
                                Timber.tag("OnlineSearchVM").e(it, "Filtered search failed for query=%s filter=%s", query, filter.value)
                                viewErrorMap[filter.value] = it.localizedMessage ?: it.message ?: "Unknown error"
                            }
                    }
                }
            }
        }
    }

    fun retry() {
        val currentFilter = filter.value
        if (currentFilter == null) {
            summaryError = null
        } else {
            viewErrorMap[currentFilter.value] = null
        }
        retryTrigger.value += 1
    }

    fun loadMore() {
        val filter = filter.value?.value
        viewModelScope.launch {
            val policy = loadAiContentFilterPolicy()
            if (filter == null) return@launch
            val viewState = viewStateMap[filter] ?: return@launch
            val continuation = viewState.continuation
            if (continuation != null) {
                val searchResult =
                    YouTube.searchContinuation(continuation)
                        .onFailure {
                            reportException(it)
                            Timber.tag("OnlineSearchVM").e(it, "Search continuation failed for query=%s filter=%s", query, filter)
                        }
                        .getOrNull() ?: return@launch
                val filteredItems = filterAiContent(searchResult.items, policy)
                viewStateMap[filter] = ItemsPage(
                    (viewState.items + filteredItems).distinctBy { it.id }
                        .filterExplicit(context.dataStore.get(HideExplicitKey, false))
                        .filterVideoSongs(context.dataStore.get(HideMusicVideosKey, false)),
                    searchResult.continuation
                )
            }
        }
    }
}