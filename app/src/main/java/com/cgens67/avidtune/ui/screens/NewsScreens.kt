@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalFoundationApi::class,
)

package com.cgens67.avidtune.ui.screens

import android.content.res.Configuration
import android.net.Uri
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.focus.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.datastore.preferences.core.edit
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.cgens67.avidtune.LocalPlayerAwareWindowInsets
import com.cgens67.avidtune.R
import com.cgens67.avidtune.rememberAppSystemBarsInsets
import com.cgens67.avidtune.constants.NewsLastReadTimestampKey
import com.cgens67.avidtune.ui.component.IconButton as AppIconButton
import com.cgens67.avidtune.ui.utils.backToMain
import com.cgens67.avidtune.utils.TranslationHelper
import com.cgens67.avidtune.utils.dataStore
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.engine.cio.endpoint
import io.ktor.client.request.get
import io.ktor.client.request.headers
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.*
import timber.log.Timber
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// ==========================================
// MODELS & REPOSITORIES
// ==========================================

@Serializable
data class NewsItem(
    @SerialName("id") val id: String = "",
    @SerialName("Title") val title: String,
    @SerialName("Description") val description: String = "",
    @SerialName("ImageURL")
    @Serializable(with = NewsImageUrlsSerializer::class)
    val imageUrls: List<String> = emptyList(),
    @SerialName("Important") val important: Boolean = false,
    @SerialName("Author") val author: String,
    @SerialName("Date") val timestamp: Long = 0L,
) {
    val stableKey: String
        get() = id.ifEmpty { "$timestamp|$author|$title" }
}

object NewsImageUrlsSerializer : KSerializer<List<String>> {
    private val delegate = ListSerializer(String.serializer())
    override val descriptor: SerialDescriptor = delegate.descriptor
    override fun deserialize(decoder: Decoder): List<String> {
        val jsonDecoder = decoder as? JsonDecoder ?: return delegate.deserialize(decoder)
        return when (val element = jsonDecoder.decodeJsonElement()) {
            JsonNull -> emptyList()
            is JsonArray -> element.mapNotNull { item ->
                (item as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
            }
            is JsonPrimitive -> element.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }?.let(::listOf) ?: emptyList()
            else -> emptyList()
        }
    }
    override fun serialize(encoder: Encoder, value: List<String>) {
        delegate.serialize(encoder, value)
    }
}

enum class NewsSortOption(@androidx.annotation.StringRes val displayNameRes: Int) {
    LATEST(R.string.sort_latest),
    OLDEST(R.string.sort_oldest),
    IMPORTANT_FIRST(R.string.sort_important_first)
}

@Singleton
class NewsRepository @Inject constructor() {
    private val client = HttpClient(CIO) {
        engine {
            requestTimeout = 15000
            endpoint { connectTimeout = 15000 }
        }
    }
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }
    @Volatile private var metadataCache: List<NewsItem>? = null

    suspend fun fetchNews(): List<NewsItem> {
        val response = client.get(METADATA_URL) {
            headers {
                append(HttpHeaders.CacheControl, "no-cache, no-store, must-revalidate")
                append(HttpHeaders.Pragma, "no-cache")
                append(HttpHeaders.Expires, "0")
            }
        }
        val items = json.decodeFromString<List<NewsItem>>(response.bodyAsText())
        metadataCache = items
        return items
    }

    suspend fun fetchNewsContent(id: String): String {
        return client.get("$CONTENT_BASE_URL$id") {
            headers {
                append(HttpHeaders.CacheControl, "no-cache, no-store, must-revalidate")
                append(HttpHeaders.Pragma, "no-cache")
                append(HttpHeaders.Expires, "0")
            }
        }.bodyAsText()
    }

    private val _isTranslationEnabled = MutableStateFlow(false)
    val isTranslationEnabled: StateFlow<Boolean> = _isTranslationEnabled.asStateFlow()

    private val _translatedTitles = MutableStateFlow<Map<String, String>>(emptyMap())
    val translatedTitles: StateFlow<Map<String, String>> = _translatedTitles.asStateFlow()

    private val _translatedDescriptions = MutableStateFlow<Map<String, String>>(emptyMap())
    val translatedDescriptions: StateFlow<Map<String, String>> = _translatedDescriptions.asStateFlow()

    private val _translatedBodies = MutableStateFlow<Map<String, String>>(emptyMap())
    val translatedBodies: StateFlow<Map<String, String>> = _translatedBodies.asStateFlow()

    @Volatile private var cachedTargetLang: String? = null

    fun ensureTranslationLanguage(targetLang: String) {
        if (cachedTargetLang != targetLang) {
            cachedTargetLang = targetLang
            _translatedTitles.value = emptyMap()
            _translatedDescriptions.value = emptyMap()
            _translatedBodies.value = emptyMap()
        }
    }

    fun setTranslationEnabled(enabled: Boolean) {
        _isTranslationEnabled.value = enabled
    }

    fun putListTranslations(
        targetLang: String,
        titles: Map<String, String>,
        descriptions: Map<String, String>,
    ) {
        ensureTranslationLanguage(targetLang)
        if (titles.isNotEmpty()) {
            _translatedTitles.update { it + titles }
        }
        if (descriptions.isNotEmpty()) {
            _translatedDescriptions.update { it + descriptions }
        }
    }

    fun putArticleTranslation(
        targetLang: String,
        key: String,
        title: String?,
        body: String,
    ) {
        ensureTranslationLanguage(targetLang)
        if (!title.isNullOrBlank()) {
            _translatedTitles.update { it + (key to title) }
        }
        if (body.isNotBlank()) {
            _translatedBodies.update { it + (key to body) }
        }
    }

    fun getCachedItem(id: String): NewsItem? = metadataCache?.find { it.id == id }

    private companion object {
        const val METADATA_URL = "https://raw.githubusercontent.com/cgens67/avidtune-news/main/metadata.json"
        const val CONTENT_BASE_URL = "https://raw.githubusercontent.com/cgens67/avidtune-news/main/content/"
    }
}

sealed interface NewsUiState {
    data object Loading : NewsUiState
    data class Success(val items: List<NewsItem>) : NewsUiState
    data object Empty : NewsUiState
    data class Error(val message: String) : NewsUiState
}

@dagger.hilt.android.lifecycle.HiltViewModel
class NewsViewModel @Inject constructor(
    private val repository: NewsRepository,
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: android.content.Context,
) : ViewModel() {
    private val _rawItems = MutableStateFlow<List<NewsItem>>(emptyList())
    private val _loadState = MutableStateFlow<NewsUiState>(NewsUiState.Loading)
    val searchQuery = MutableStateFlow("")
    val sortOption = MutableStateFlow(NewsSortOption.LATEST)
    val filterImportant = MutableStateFlow(false)

    val uiState: StateFlow<NewsUiState> = combine(
        _loadState, 
        searchQuery, 
        _rawItems,
        sortOption,
        filterImportant
    ) { loadState, query, items, sort, importantOnly ->
        when (loadState) {
            is NewsUiState.Loading -> NewsUiState.Loading
            is NewsUiState.Error -> loadState
            is NewsUiState.Empty -> NewsUiState.Empty
            is NewsUiState.Success -> {
                var filtered = items
                if (query.isNotBlank()) {
                    val q = query.trim().lowercase()
                    filtered = filtered.filter { it.title.lowercase().contains(q) || it.author.lowercase().contains(q) }
                }
                if (importantOnly) {
                    filtered = filtered.filter { it.important }
                }
                filtered = when (sort) {
                    NewsSortOption.LATEST -> filtered.sortedByDescending { it.timestamp }
                    NewsSortOption.OLDEST -> filtered.sortedBy { it.timestamp }
                    NewsSortOption.IMPORTANT_FIRST -> filtered.sortedWith(compareByDescending<NewsItem> { it.important }.thenByDescending { it.timestamp })
                }
                if (filtered.isEmpty()) NewsUiState.Empty else NewsUiState.Success(filtered)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NewsUiState.Loading)

    val hasUnreadNews: StateFlow<Boolean> = combine(
        _rawItems,
        context.dataStore.data.map { prefs -> prefs[NewsLastReadTimestampKey] ?: 0L }
    ) { items, lastRead ->
        items.isNotEmpty() && items.maxOf { it.timestamp } > lastRead
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    init { fetchNews() }

    fun fetchNews() {
        viewModelScope.launch {
            _loadState.value = NewsUiState.Loading
            runCatching { repository.fetchNews().sortedByDescending { it.timestamp } }
                .onSuccess { items ->
                    _rawItems.value = items
                    _loadState.value = if (items.isEmpty()) NewsUiState.Empty else NewsUiState.Success(items)
                }
                .onFailure { error -> _loadState.value = NewsUiState.Error(error.message ?: context.getString(R.string.error_unknown)) }
        }
    }

    val isTranslationEnabled: StateFlow<Boolean> = repository.isTranslationEnabled
    val translatedTitles: StateFlow<Map<String, String>> = repository.translatedTitles
    val translatedDescriptions: StateFlow<Map<String, String>> = repository.translatedDescriptions

    private val _isTranslating = MutableStateFlow(false)
    val isTranslating: StateFlow<Boolean> = _isTranslating.asStateFlow()

    private val _translationFailed = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val translationFailed: SharedFlow<Unit> = _translationFailed.asSharedFlow()

    private val translatingKeys = mutableSetOf<String>()

    fun setTranslationEnabled(enabled: Boolean) {
        repository.setTranslationEnabled(enabled)
    }

    fun translateItems(items: List<NewsItem>, enableWhenDone: Boolean = false) {
        if (items.isEmpty()) return
        val targetLang = TranslationHelper.getDefaultTargetLanguage()
        repository.ensureTranslationLanguage(targetLang)
        val cachedTitles = repository.translatedTitles.value
        val missing = items.filter {
            !cachedTitles.containsKey(it.stableKey) && translatingKeys.add(it.stableKey)
        }
        if (missing.isEmpty()) {
            if (enableWhenDone && items.any { cachedTitles.containsKey(it.stableKey) }) {
                repository.setTranslationEnabled(true)
            }
            return
        }
        viewModelScope.launch {
            _isTranslating.value = true
            try {
                val newTitles = mutableMapOf<String, String>()
                val newDescs = mutableMapOf<String, String>()
                var anySuccess = false
                for (news in missing) {
                    val tTitle = TranslationHelper.translate(news.title, targetLang)
                    if (!tTitle.isNullOrBlank()) {
                        newTitles[news.stableKey] = tTitle
                        anySuccess = true
                    }
                    if (news.description.isNotBlank()) {
                        val tDesc = TranslationHelper.translate(news.description, targetLang)
                        if (!tDesc.isNullOrBlank()) {
                            newDescs[news.stableKey] = tDesc
                        }
                    }
                }
                if (anySuccess) {
                    repository.putListTranslations(targetLang, newTitles, newDescs)
                    if (enableWhenDone) {
                        repository.setTranslationEnabled(true)
                    }
                } else if (enableWhenDone) {
                    _translationFailed.tryEmit(Unit)
                }
            } finally {
                translatingKeys.removeAll(missing.map { it.stableKey }.toSet())
                _isTranslating.value = translatingKeys.isNotEmpty()
            }
        }
    }

    fun markAllRead() {
        val latest = _rawItems.value.maxOfOrNull { it.timestamp } ?: return
        viewModelScope.launch {
            context.dataStore.edit { prefs ->
                prefs[NewsLastReadTimestampKey] = latest
            }
        }
    }
}

sealed interface ViewNewsUiState {
    data object Loading : ViewNewsUiState
    data class Success(val content: String) : ViewNewsUiState
    data class Error(val message: String) : ViewNewsUiState
}

@dagger.hilt.android.lifecycle.HiltViewModel
class ViewNewsViewModel @Inject constructor(
    private val repository: NewsRepository,
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: android.content.Context,
    savedStateHandle: androidx.lifecycle.SavedStateHandle,
) : ViewModel() {
    val newsId: String = savedStateHandle.get<String>("newsId") ?: ""
    val newsItem: NewsItem? = repository.getCachedItem(newsId)
    val articleKey: String = newsItem?.stableKey ?: newsId
    private val _contentState = MutableStateFlow<ViewNewsUiState>(ViewNewsUiState.Loading)
    val contentState: StateFlow<ViewNewsUiState> = _contentState.asStateFlow()

    val isTranslationEnabled: StateFlow<Boolean> = repository.isTranslationEnabled
    val translatedTitles: StateFlow<Map<String, String>> = repository.translatedTitles
    val translatedBodies: StateFlow<Map<String, String>> = repository.translatedBodies

    private val _isTranslating = MutableStateFlow(false)
    val isTranslating: StateFlow<Boolean> = _isTranslating.asStateFlow()

    private val _translationFailed = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val translationFailed: SharedFlow<Unit> = _translationFailed.asSharedFlow()

    init { loadContent() }

    fun loadContent() {
        viewModelScope.launch {
            _contentState.value = ViewNewsUiState.Loading
            runCatching { repository.fetchNewsContent(newsId) }
                .onSuccess { _contentState.value = ViewNewsUiState.Success(it) }
                .onFailure { _contentState.value = ViewNewsUiState.Error(it.message ?: context.getString(R.string.error_unknown)) }
        }
    }

    fun setTranslationEnabled(enabled: Boolean) {
        repository.setTranslationEnabled(enabled)
    }

    fun translateArticle(rawBody: String, enableWhenDone: Boolean = false) {
        if (rawBody.isBlank() || _isTranslating.value) return
        val targetLang = TranslationHelper.getDefaultTargetLanguage()
        repository.ensureTranslationLanguage(targetLang)
        if (!repository.translatedBodies.value[articleKey].isNullOrBlank()) {
            if (enableWhenDone) repository.setTranslationEnabled(true)
            return
        }
        viewModelScope.launch {
            _isTranslating.value = true
            try {
                val existingTitle = repository.translatedTitles.value[articleKey]
                val newTitle = existingTitle?.takeIf { it.isNotBlank() }
                    ?: newsItem?.title?.takeIf { it.isNotBlank() }?.let {
                        TranslationHelper.translate(it, targetLang)
                    }
                val newBody = TranslationHelper.translate(rawBody, targetLang)
                if (!newBody.isNullOrBlank()) {
                    repository.putArticleTranslation(targetLang, articleKey, newTitle, newBody)
                    if (enableWhenDone) repository.setTranslationEnabled(true)
                } else if (enableWhenDone) {
                    _translationFailed.tryEmit(Unit)
                }
            } finally {
                _isTranslating.value = false
            }
        }
    }
}

// ==========================================
// ANIMATED BACKGROUND & SHARED UI
// ==========================================

@Composable
fun AnimatedNewsBackground(modifier: Modifier = Modifier) {
    val isDark = isSystemInDarkTheme()
    val infiniteTransition = rememberInfiniteTransition(label = "mesh_bg")
    
    val rotation1 by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(40000, easing = LinearEasing), RepeatMode.Restart),
        label = "rot1"
    )
    val rotation2 by infiniteTransition.animateFloat(
        initialValue = 360f, targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(55000, easing = LinearEasing), RepeatMode.Restart),
        label = "rot2"
    )

    val color1 = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.15f else 0.25f)
    val color2 = MaterialTheme.colorScheme.tertiary.copy(alpha = if (isDark) 0.12f else 0.2f)

    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Canvas(modifier = Modifier.fillMaxSize().blur(80.dp)) {
            val w = size.width
            val h = size.height
            val r1 = w * 0.8f
            val r2 = w * 0.9f
            
            val cx1 = w/2 + cos(rotation1 * PI / 180).toFloat() * (w * 0.2f)
            val cy1 = h/3 + sin(rotation1 * PI / 180).toFloat() * (h * 0.1f)
            
            val cx2 = w/2 + cos(rotation2 * PI / 180).toFloat() * (w * 0.3f)
            val cy2 = h * 0.7f + sin(rotation2 * PI / 180).toFloat() * (h * 0.15f)

            drawCircle(color = color1, radius = r1, center = Offset(cx1, cy1))
            drawCircle(color = color2, radius = r2, center = Offset(cx2, cy2))
        }
    }
}

// ==========================================
// NEWS LIST SCREEN
// ==========================================

@Composable
fun NewsScreen(
    navController: NavController,
    viewModel: NewsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val sortOption by viewModel.sortOption.collectAsState()
    val filterImportant by viewModel.filterImportant.collectAsState()
    var isSearchActive by rememberSaveable { mutableStateOf(false) }

    val listState = rememberLazyStaggeredGridState()
    val isScrolled by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 20 } }
    
    val haptic = LocalHapticFeedback.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    val context = LocalContext.current
    val isTranslated by viewModel.isTranslationEnabled.collectAsState()
    val isTranslating by viewModel.isTranslating.collectAsState()
    val translatedTitles by viewModel.translatedTitles.collectAsState()
    val translatedDescriptions by viewModel.translatedDescriptions.collectAsState()
    val failedText = stringResource(R.string.translation_failed)

    LaunchedEffect(Unit) {
        viewModel.translationFailed.collect {
            android.widget.Toast.makeText(context, failedText, android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(isTranslated, uiState) {
        if (isTranslated && uiState is NewsUiState.Success) {
            viewModel.translateItems((uiState as NewsUiState.Success).items, enableWhenDone = false)
        }
    }

    val toggleListTranslation: () -> Unit = {
        if (isTranslated) {
            viewModel.setTranslationEnabled(false)
        } else {
            val itemsToTranslate = (uiState as? NewsUiState.Success)?.items.orEmpty()
            viewModel.translateItems(itemsToTranslate, enableWhenDone = true)
        }
    }

    LaunchedEffect(uiState) {
        if (uiState is NewsUiState.Success) viewModel.markAllRead()
    }
    
    LaunchedEffect(isSearchActive) {
        if (isSearchActive) {
            delay(100)
            focusRequester.requestFocus()
        } else {
            focusManager.clearFocus()
            keyboardController?.hide()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedNewsBackground()

            // List Content
            when (val state = uiState) {
                is NewsUiState.Loading -> NewsLoadingState(Modifier.fillMaxSize())
                is NewsUiState.Error -> NewsErrorState(state.message, viewModel::fetchNews, Modifier.fillMaxSize())
                is NewsUiState.Empty -> NewsEmptyState(searchQuery.isNotBlank() || filterImportant, Modifier.fillMaxSize())
                is NewsUiState.Success -> {
                    val sysTop = rememberAppSystemBarsInsets().asPaddingValues().calculateTopPadding()
                    
                    LazyVerticalStaggeredGrid(
                        columns = StaggeredGridCells.Adaptive(320.dp),
                        state = listState,
                        contentPadding = PaddingValues(
                            top = sysTop + 90.dp, // Enough space to clear the floating header
                            bottom = 32.dp, // Adapted so it doesn't get covered by the mini-player via windowInsetsPadding below
                            start = 16.dp, 
                            end = 16.dp
                        ),
                        verticalItemSpacing = 24.dp,
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(
                                LocalPlayerAwareWindowInsets.current
                                    .only(WindowInsetsSides.Bottom)
                                    .union(WindowInsets.ime)
                            )
                    ) {
                        item(span = StaggeredGridItemSpan.FullLine) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp, top = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Sort Dropdown
                                var sortExpanded by remember { mutableStateOf(false) }
                                Box {
                                    Surface(
                                        onClick = { sortExpanded = true },
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.list), 
                                                contentDescription = null, 
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = stringResource(R.string.sort_prefix, stringResource(sortOption.displayNameRes)),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                fontWeight = FontWeight.Medium
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Icon(
                                                imageVector = Icons.Default.KeyboardArrowDown, 
                                                contentDescription = null, 
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                    }

                                    MaterialTheme(shapes = MaterialTheme.shapes.copy(extraSmall = RoundedCornerShape(16.dp))) {
                                        DropdownMenu(
                                            expanded = sortExpanded, 
                                            onDismissRequest = { sortExpanded = false },
                                            modifier = Modifier.widthIn(min = 172.dp)
                                        ) {
                                            NewsSortOption.entries.forEach { option ->
                                                val isSelected = sortOption == option
                                                DropdownMenuItem(
                                                    text = { 
                                                        Text(
                                                            text = stringResource(option.displayNameRes),
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                            color = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
                                                        ) 
                                                    },
                                                    trailingIcon = {
                                                        Icon(
                                                            painter = painterResource(if (isSelected) R.drawable.radio_button_checked else R.drawable.radio_button_unchecked),
                                                            contentDescription = null,
                                                            tint = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    },
                                                    onClick = { 
                                                        viewModel.sortOption.value = option
                                                        sortExpanded = false 
                                                    },
                                                    modifier = Modifier
                                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                                                )
                                            }
                                        }
                                    }
                                }

                                // Important Filter Toggle
                                Surface(
                                    onClick = { viewModel.filterImportant.value = !filterImportant },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (filterImportant) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        if (filterImportant) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        } else {
                                            Icon(
                                                painter = painterResource(R.drawable.info),
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.important),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (filterImportant) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }

                        itemsIndexed(
                            items = state.items,
                            key = { _, i -> i.stableKey },
                            span = { index, _ ->
                                if (index == 0 && searchQuery.isBlank() && !filterImportant && sortOption == NewsSortOption.LATEST) StaggeredGridItemSpan.FullLine
                                else StaggeredGridItemSpan.SingleLane
                            }
                        ) { index, item ->
                            val isInitial = remember { index < 8 }
                            var visible by remember { mutableStateOf(!isInitial) }
                            
                            LaunchedEffect(Unit) { 
                                if (isInitial) {
                                    delay(index * 50L) 
                                    visible = true
                                }
                            }
                            
                            val alpha by animateFloatAsState(
                                targetValue = if (visible) 1f else 0f, 
                                animationSpec = tween(350), 
                                label = "alpha"
                            )

                            val cardModifier = Modifier
                                .animateItem(
                                    fadeInSpec = null,
                                    fadeOutSpec = null,
                                )
                                .graphicsLayer {
                                    this.alpha = alpha
                                    this.clip = false
                                }

                            val isFullyLoaded = visible && alpha >= 0.99f

                            val displayItem = if (isTranslated) {
                                item.copy(
                                    title = translatedTitles[item.stableKey] ?: item.title,
                                    description = translatedDescriptions[item.stableKey] ?: item.description,
                                )
                            } else {
                                item
                            }

                            if (index == 0 && searchQuery.isBlank() && !filterImportant && sortOption == NewsSortOption.LATEST) {
                                FeaturedNewsCard(
                                    item = displayItem, 
                                    onNavigate = { navController.navigate("view_news/${Uri.encode(item.id)}") }, 
                                    modifier = cardModifier,
                                    isFullyVisible = isFullyLoaded
                                )
                            } else {
                                EnhancedNewsCard(
                                    item = displayItem, 
                                    onNavigate = { navController.navigate("view_news/${Uri.encode(item.id)}") }, 
                                    modifier = cardModifier,
                                    isFullyVisible = isFullyLoaded
                                )
                            }
                        }
                    }
                }
            }

            // Floating Header / Search
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = rememberAppSystemBarsInsets().asPaddingValues().calculateTopPadding() + 8.dp)
                    .padding(horizontal = 16.dp)
                    .align(Alignment.TopCenter)
            ) {
                val headerAlpha by animateFloatAsState(targetValue = if (isScrolled && !isSearchActive) 0.95f else 1f, label = "bg_alpha")
                val headerElevation by animateDpAsState(targetValue = if (isScrolled) 8.dp else 0.dp, label = "elevation")
                
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = headerAlpha),
                    shadowElevation = headerElevation,
                    modifier = Modifier.fillMaxWidth().height(56.dp)
                ) {
                    AnimatedContent(
                        targetState = isSearchActive,
                        transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(200)) },
                        label = "searchBarAnim"
                    ) { active ->
                        if (active) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp)
                            ) {
                                AppIconButton(
                                    onClick = { isSearchActive = false; viewModel.searchQuery.value = "" },
                                    onLongClick = {}
                                ) {
                                    Icon(painterResource(R.drawable.arrow_back), null)
                                }
                                Spacer(Modifier.width(8.dp))
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { viewModel.searchQuery.value = it },
                                    textStyle = MaterialTheme.typography.titleMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus(); keyboardController?.hide() }),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    modifier = Modifier.weight(1f).focusRequester(focusRequester),
                                    decorationBox = { inner ->
                                        Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.fillMaxSize()) {
                                            if (searchQuery.isEmpty()) {
                                                Text(
                                                    text = stringResource(R.string.search_news_placeholder), 
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant, 
                                                    style = MaterialTheme.typography.titleMedium
                                                )
                                            }
                                            inner()
                                        }
                                    }
                                )
                                if (searchQuery.isNotEmpty()) {
                                    AppIconButton(
                                        onClick = { viewModel.searchQuery.value = "" },
                                        onLongClick = {}
                                    ) {
                                        Icon(painterResource(R.drawable.close), null)
                                    }
                                }
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp)
                            ) {
                                AppIconButton(
                                    onClick = { navController.navigateUp() },
                                    onLongClick = { navController.backToMain() }
                                ) {
                                    Icon(painterResource(R.drawable.arrow_back), null)
                                }
                                Text(
                                    text = stringResource(R.string.news),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AppIconButton(
                                        onClick = { if (!isTranslating) toggleListTranslation() },
                                        onLongClick = {},
                                        modifier = Modifier.testTag("news_translate_button"),
                                    ) {
                                        if (isTranslating) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        } else {
                                            Icon(
                                                painter = painterResource(R.drawable.translate),
                                                contentDescription = stringResource(
                                                    if (isTranslated) R.string.news_show_original else R.string.Translate
                                                ),
                                                tint = if (isTranslated) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                    AppIconButton(
                                        onClick = { isSearchActive = true },
                                        onLongClick = {}
                                    ) {
                                        Icon(Icons.Default.Search, contentDescription = stringResource(R.string.search))
                                    }
                                    AppIconButton(
                                        onClick = { viewModel.fetchNews(); haptic.performHapticFeedback(HapticFeedbackType.LongPress) },
                                        onLongClick = {}
                                    ) {
                                        Icon(painterResource(R.drawable.sync), contentDescription = stringResource(R.string.refetch))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// FEATURED & STANDARD CARDS
// ==========================================

@Composable
fun FeaturedNewsCard(
    item: NewsItem, 
    onNavigate: () -> Unit, 
    modifier: Modifier = Modifier,
    isFullyVisible: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (isPressed) 0.95f else 1f, spring(stiffness = Spring.StiffnessMedium), label = "scale")
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    
    // Ken Burns Effect
    val infiniteTransition = rememberInfiniteTransition(label = "ken_burns")
    val imgScale by infiniteTransition.animateFloat(
        initialValue = 1f, targetValue = 1.15f,
        animationSpec = infiniteRepeatable(tween(20000, easing = LinearEasing), RepeatMode.Reverse),
        label = "img_scale"
    )

    val cardElevation by animateDpAsState(
        targetValue = if (isFullyVisible) 8.dp else 0.dp,
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "featuredElevation"
    )

    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(if (isLandscape) 2.5f else 0.8f) // Adapt height if landscape
            .scale(scale)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onNavigate),
        shape = RoundedCornerShape(32.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = cardElevation),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (item.imageUrls.isNotEmpty()) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current).data(item.imageUrls.first()).crossfade(true).build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = imgScale; scaleY = imgScale }
                )
            }
            
            // Gradient Overlay
            Box(
                modifier = Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f), Color.Black),
                        startY = 100f
                    )
                )
            )

            // Content
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Bottom
            ) {
                if (item.important) {
                    Surface(color = MaterialTheme.colorScheme.error, shape = CircleShape, modifier = Modifier.padding(bottom = 12.dp)) {
                        Text(stringResource(R.string.important).uppercase(), color = MaterialTheme.colorScheme.onError, fontWeight = FontWeight.Bold, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                    }
                }
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(12.dp))
                if (item.description.isNotBlank()) {
                    Text(
                        text = item.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.7f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(16.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = Color.White.copy(alpha = 0.2f), shape = CircleShape) {
                        Text(item.author, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun EnhancedNewsCard(
    item: NewsItem, 
    onNavigate: () -> Unit, 
    modifier: Modifier = Modifier,
    isFullyVisible: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (isPressed) 0.95f else 1f, spring(stiffness = Spring.StiffnessMedium), label = "scale")
    
    val infiniteTransition = rememberInfiniteTransition(label = "ken_burns_small")
    val imgScale by infiniteTransition.animateFloat(
        initialValue = 1f, targetValue = 1.1f,
        animationSpec = infiniteRepeatable(tween(15000, easing = LinearEasing), RepeatMode.Reverse),
        label = "img_scale2"
    )

    val cardElevation by animateDpAsState(
        targetValue = if (isFullyVisible) 8.dp else 0.dp,
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "enhancedElevation"
    )

    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onNavigate),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = cardElevation),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column {
            if (item.imageUrls.isNotEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f/9f).clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current).data(item.imageUrls.first()).crossfade(true).build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = imgScale; scaleY = imgScale }
                    )
                    if (item.important) {
                        Surface(color = MaterialTheme.colorScheme.error, shape = CircleShape, modifier = Modifier.align(Alignment.TopEnd).padding(12.dp)) {
                            Text(stringResource(R.string.important).uppercase(), color = MaterialTheme.colorScheme.onError, fontWeight = FontWeight.Bold, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                        }
                    }
                }
            }

            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(8.dp))
                if (item.description.isNotBlank()) {
                    Text(
                        text = item.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(12.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(item.author, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    
                    val formattedDate = remember(item.timestamp) {
                        if (item.timestamp == 0L) ""
                        else DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).format(LocalDateTime.ofInstant(Instant.ofEpochSecond(item.timestamp), ZoneId.systemDefault()))
                    }
                    Text(formattedDate, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

// ==========================================
// VIEW NEWS SCREEN (PARALLAX READER)
// ==========================================

@Composable
fun ViewNewsScreen(
    navController: NavController,
    viewModel: ViewNewsViewModel = hiltViewModel(),
) {
    val contentState by viewModel.contentState.collectAsState()
    val newsItem = viewModel.newsItem
    val scrollState = rememberScrollState()

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val headerHeight = if (isLandscape) 200.dp else 350.dp
    val horizontalContentPadding = if (isLandscape) 64.dp else 24.dp
    val context = LocalContext.current
    val isTranslated by viewModel.isTranslationEnabled.collectAsState()
    val isTranslating by viewModel.isTranslating.collectAsState()
    val translatedTitles by viewModel.translatedTitles.collectAsState()
    val translatedBodies by viewModel.translatedBodies.collectAsState()
    val translatedTitle = translatedTitles[viewModel.articleKey]
    val translatedBody = translatedBodies[viewModel.articleKey]
    val failedText = stringResource(R.string.translation_failed)

    LaunchedEffect(Unit) {
        viewModel.translationFailed.collect {
            android.widget.Toast.makeText(context, failedText, android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(isTranslated, contentState) {
        val rawBody = (contentState as? ViewNewsUiState.Success)?.content
        if (isTranslated && !rawBody.isNullOrBlank() && translatedBody.isNullOrBlank()) {
            viewModel.translateArticle(rawBody, enableWhenDone = false)
        }
    }

    val toggleArticleTranslation: () -> Unit = {
        if (isTranslated) {
            viewModel.setTranslationEnabled(false)
        } else {
            val rawBody = (contentState as? ViewNewsUiState.Success)?.content
            if (!rawBody.isNullOrBlank()) {
                viewModel.translateArticle(rawBody, enableWhenDone = true)
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0,0,0,0)
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedNewsBackground() // Consistent background
            
            AnimatedContent(
                targetState = contentState,
                transitionSpec = { fadeIn(tween(400)) togetherWith fadeOut(tween(400)) },
                label = "view_content"
            ) { state ->
                when (state) {
                    is ViewNewsUiState.Loading -> NewsLoadingState(Modifier.fillMaxSize())
                    is ViewNewsUiState.Error -> NewsErrorState(state.message, viewModel::loadContent, Modifier.fillMaxSize())
                    is ViewNewsUiState.Success -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Bottom))
                                .verticalScroll(scrollState)
                                .padding(bottom = 32.dp)
                        ) {
                            // Parallax Header
                            if (newsItem != null && newsItem.imageUrls.isNotEmpty()) {
                                Box(modifier = Modifier.fillMaxWidth().height(headerHeight).clip(RoundedCornerShape(bottomStart = 40.dp, bottomEnd = 40.dp))) {
                                    val parallaxOffset = scrollState.value * 0.5f
                                    AsyncImage(
                                        model = ImageRequest.Builder(LocalContext.current).data(newsItem.imageUrls.first()).crossfade(true).build(),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize().graphicsLayer { translationY = parallaxOffset }
                                    )
                                    Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f)), startY = 100f)))
                                    
                                    Column(modifier = Modifier.align(Alignment.BottomStart).padding(24.dp)) {
                                        if (newsItem.important) {
                                            Surface(color = MaterialTheme.colorScheme.error, shape = CircleShape, modifier = Modifier.padding(bottom = 12.dp)) {
                                                Text(stringResource(R.string.important).uppercase(), color = MaterialTheme.colorScheme.onError, fontWeight = FontWeight.Bold, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                            }
                                        }
                                        Text(
                                            text = if (isTranslated) translatedTitle ?: newsItem.title else newsItem.title,
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.Black,
                                            color = Color.White,
                                        )
                                        Spacer(Modifier.height(12.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Surface(color = Color.White.copy(alpha = 0.2f), shape = CircleShape) {
                                                Text(newsItem.author, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            val date = remember(newsItem.timestamp) { if (newsItem.timestamp == 0L) "" else DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).format(LocalDateTime.ofInstant(Instant.ofEpochSecond(newsItem.timestamp), ZoneId.systemDefault())) }
                                            Text(date, color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                                        }
                                    }
                                }
                            } else {
                                // Text only header
                                Column(modifier = Modifier.fillMaxWidth().padding(top = rememberAppSystemBarsInsets().asPaddingValues().calculateTopPadding() + 60.dp, start = 24.dp, end = 24.dp, bottom = 24.dp)) {
                                    Text(
                                        text = if (isTranslated) translatedTitle ?: newsItem?.title.orEmpty() else newsItem?.title.orEmpty(),
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Black,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    Spacer(Modifier.height(16.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = CircleShape) {
                                            Text(newsItem?.author ?: "", color = MaterialTheme.colorScheme.onPrimaryContainer, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(24.dp))
                            
                            // Article Body
                            AdvancedMarkdownText(
                                markdown = if (isTranslated) translatedBody ?: state.content else state.content,
                                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 28.sp),
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f),
                                modifier = Modifier.fillMaxWidth().padding(horizontal = horizontalContentPadding)
                            )
                        }
                    }
                }
            }

            // Glassmorphism Back Button
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = rememberAppSystemBarsInsets().asPaddingValues().calculateTopPadding() + 16.dp, start = 16.dp)
                    .size(48.dp)
            ) {
                AppIconButton(
                    onClick = navController::navigateUp,
                    onLongClick = { navController.backToMain() },
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(painterResource(R.drawable.arrow_back), contentDescription = stringResource(R.string.back), tint = MaterialTheme.colorScheme.onSurface)
                }
            }

            // Glassmorphism Translate Button
            if (contentState is ViewNewsUiState.Success) {
                Surface(
                    onClick = toggleArticleTranslation,
                    enabled = !isTranslating,
                    shape = CircleShape,
                    color = if (isTranslated) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f)
                    } else {
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)
                    },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = rememberAppSystemBarsInsets().asPaddingValues().calculateTopPadding() + 16.dp, end = 16.dp)
                        .heightIn(min = 48.dp)
                        .testTag("view_news_translate_button"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        if (isTranslating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        } else {
                            Icon(
                                painter = painterResource(R.drawable.translate),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = if (isTranslated) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = when {
                                isTranslating -> stringResource(R.string.translating)
                                isTranslated -> stringResource(R.string.news_show_original)
                                else -> stringResource(R.string.Translate)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isTranslated) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

// ==========================================
// SHARED UI HELPERS (Loading, Empty, Error)
// ==========================================

@Composable
private fun NewsLoadingState(modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, strokeWidth = 3.dp, modifier = Modifier.size(48.dp))
    }
}

@Composable
private fun NewsEmptyState(isSearching: Boolean, modifier: Modifier = Modifier) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    
    val scale by animateFloatAsState(if (visible) 1f else 0.8f, spring(stiffness = Spring.StiffnessMediumLow), label = "")
    val alpha by animateFloatAsState(if (visible) 1f else 0f, tween(400), label = "")

    Column(
        modifier = modifier.graphicsLayer { scaleX = scale; scaleY = scale; this.alpha = alpha },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.size(80.dp)) {
            Box(contentAlignment = Alignment.Center) { Icon(painterResource(if (isSearching) R.drawable.search else R.drawable.newspaper), null, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        Spacer(Modifier.height(24.dp))
        Text(stringResource(if (isSearching) R.string.no_results_found else R.string.no_news_available), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(if (isSearching) R.string.try_different_keywords else R.string.check_back_later), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f))
    }
}

@Composable
private fun NewsErrorState(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.size(80.dp)) {
            Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Clear, null, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.error) }
        }
        Spacer(Modifier.height(24.dp))
        Text(stringResource(R.string.something_went_wrong), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(8.dp))
        Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 32.dp))
        Spacer(Modifier.height(32.dp))
        ElevatedButton(onClick = onRetry) { Text(stringResource(R.string.action_retry)) }
    }
}

// ==========================================
// MARKDOWN PARSER
// ==========================================

@Composable
fun AdvancedMarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyMedium,
    color: Color = MaterialTheme.colorScheme.onSurface
) {
    val surfaceVariantColor = MaterialTheme.colorScheme.surfaceVariant
    val cleanedMarkdown = cleanMarkdown(markdown)
    val lines = cleanedMarkdown.lines()
    var inList by remember { mutableStateOf(false) }
    val listItems = remember { mutableListOf<String>() }

    Column(modifier = modifier) {
        for (line in lines) {
            val trimmedLine = line.trim()
            when {
                trimmedLine.matches(Regex("^#{1,6}\\s+.*")) -> {
                    if (inList) { ListContainer(listItems.toList(), surfaceVariantColor); listItems.clear(); inList = false }
                    val level = trimmedLine.takeWhile { it == '#' }.length
                    val text = trimmedLine.substring(level).trim()
                    HeaderText(text = text, level = level)
                }
                trimmedLine.matches(Regex("^[-*+]\\s+.*")) || trimmedLine.matches(Regex("^\\d+\\.\\s+.*")) -> {
                    val content = if (trimmedLine.matches(Regex("^[-*+]\\s+.*"))) trimmedLine.substring(2).trim() else trimmedLine.substringAfter(". ").trim()
                    if (!inList) { inList = true; listItems.clear() }
                    listItems.add(content)
                }
                trimmedLine.startsWith("> ") -> {
                    if (inList) { ListContainer(listItems.toList(), surfaceVariantColor); listItems.clear(); inList = false }
                    BlockQuote(trimmedLine.substring(2), surfaceVariantColor)
                }
                trimmedLine.isEmpty() -> {
                    if (inList) { ListContainer(listItems.toList(), surfaceVariantColor); listItems.clear(); inList = false }
                    Spacer(modifier = Modifier.height(8.dp))
                }
                else -> {
                    if (inList) { ListContainer(listItems.toList(), surfaceVariantColor); listItems.clear(); inList = false }
                    FormattedText(trimmedLine, style = style, color = color, surfaceVariantColor = surfaceVariantColor)
                }
            }
        }
        if (inList && listItems.isNotEmpty()) ListContainer(listItems.toList(), surfaceVariantColor)
    }
}

private fun cleanMarkdown(markdown: String): String {
    var cleaned = markdown.replace(Regex("<[^>]+>"), "").replace(Regex("!\\[([^\\]]*)\\]\\([^)]*\\)"), "")
    cleaned = cleaned.replace(Regex("\\[([^\\]]+)\\]\\([^)]*\\)")) { it.groupValues[1] }
    return cleaned.replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">").replace("&#39;", "'").replace(Regex("\n{3,}"), "\n\n").trim()
}

@Composable
private fun HeaderText(text: String, level: Int) {
    val style = when (level) {
        1 -> MaterialTheme.typography.headlineLarge
        2 -> MaterialTheme.typography.headlineMedium
        3 -> MaterialTheme.typography.headlineSmall
        else -> MaterialTheme.typography.titleLarge
    }
    Text(text = text, style = style.copy(fontWeight = FontWeight.Black), color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 24.dp, bottom = 8.dp))
}

@Composable
private fun ListContainer(items: List<String>, surfaceVariantColor: Color) {
    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items.forEach { Row(verticalAlignment = Alignment.Top) { Surface(modifier = Modifier.padding(top = 8.dp).size(6.dp), shape = CircleShape, color = MaterialTheme.colorScheme.primary) {}; Spacer(Modifier.width(12.dp)); FormattedText(text = it, modifier = Modifier.weight(1f), surfaceVariantColor = surfaceVariantColor) } }
        }
    }
}

@Composable
private fun BlockQuote(content: String, surfaceVariantColor: Color) {
    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Row {
            Box(modifier = Modifier.width(4.dp).height(40.dp).background(MaterialTheme.colorScheme.primary))
            FormattedText(text = content, modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic), color = MaterialTheme.colorScheme.onSurfaceVariant, surfaceVariantColor = surfaceVariantColor)
        }
    }
}

@Composable
private fun FormattedText(
    text: String, 
    modifier: Modifier = Modifier, 
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyMedium, 
    color: Color = MaterialTheme.colorScheme.onSurface,
    surfaceVariantColor: Color
) {
    val annotatedString = buildAnnotatedString {
        var currentIndex = 0
        val patterns = listOf(
            Regex("\\*\\*([^*]+)\\*\\*") to { m: MatchResult -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(m.groupValues[1]) } },
            Regex("(?<!\\*)\\*([^*]+)\\*(?!\\*)") to { m: MatchResult -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(m.groupValues[1]) } },
            Regex("`([^`]+)`") to { m: MatchResult -> withStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = surfaceVariantColor)) { append(" ${m.groupValues[1]} ") } }
        )
        val allMatches = patterns.flatMap { (p, h) -> p.findAll(text).map { Triple(it, h, 0) } }.sortedBy { it.first.range.first }
        for ((match, handler) in allMatches) {
            if (match.range.first >= currentIndex) {
                append(text.substring(currentIndex, match.range.first))
                handler(match)
                currentIndex = match.range.last + 1
            }
        }
        if (currentIndex < text.length) append(text.substring(currentIndex))
    }
    Text(text = annotatedString, style = style, color = color, modifier = modifier.padding(vertical = 4.dp))
}
