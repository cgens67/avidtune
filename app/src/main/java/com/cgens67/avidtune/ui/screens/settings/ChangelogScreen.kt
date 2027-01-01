@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.cgens67.avidtune.ui.screens.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.view.TextureView
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import coil.compose.AsyncImage
import com.cgens67.avidtune.BuildConfig
import com.cgens67.avidtune.LocalPlayerAwareWindowInsets
import com.cgens67.avidtune.R
import com.cgens67.avidtune.ui.component.AnimatedArtworkHelper
import com.cgens67.avidtune.ui.component.LocaleManager
import com.cgens67.avidtune.utils.TranslationHelper
import com.cgens67.avidtune.utils.Updater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Cache
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale
import java.util.concurrent.TimeUnit

// --- Data Models ---

data class CommitData(
    val sha: String,
    val message: String,
    val authorName: String,
    val authorAvatarUrl: String?,
    val authorLogin: String?,
    val date: String,
    val htmlUrl: String
)

data class ChangelogSection(val title: String, val items: List<String>)

data class ReleaseMetadata(
    val tagName: String,
    val name: String,
    val date: String,
    val changelogUrl: String?,
    val isPrerelease: Boolean,
    val rawDate: String,
    val body: String,
    val assetUrls: Map<String, String> = emptyMap()
)

data class CachedChangelogData(
    val sections: List<ChangelogSection>,
    val image: String?,
    val description: String?,
    val warning: String?,
    val isTranslated: Boolean = false,
    val isNativeLanguage: Boolean = false,
    val originalSections: List<ChangelogSection>? = null,
    val originalDescription: String? = null,
    val originalWarning: String? = null,
    val translatedSections: List<ChangelogSection>? = null,
    val translatedDescription: String? = null,
    val translatedWarning: String? = null
)

// --- Utils ---

fun getEffectiveLanguage(context: Context): String {
    val code = runCatching {
        LocaleManager.getInstance(context).getEffectiveLanguageCode()
    }.getOrNull()?.takeIf { it.isNotBlank() && it != "system_default" && it != "system" }
        ?: Locale.getDefault().toLanguageTag()
    return code
}

fun getLocalizedChangelogCandidates(context: Context): List<String> {
    val langCode = getEffectiveLanguage(context)
    val lower = langCode.lowercase()
    val candidates = mutableListOf<String>()

    when {
        lower.startsWith("zh-cn") || lower == "zh" || lower.startsWith("zh-hans") -> {
            candidates.add("changelog_cn.json")
            candidates.add("changelog_zh-cn.json")
            candidates.add("changelog_zh_cn.json")
            candidates.add("changelog_zh.json")
        }
        lower.startsWith("zh-tw") || lower.startsWith("zh-hk") || lower.startsWith("zh-hant") -> {
            candidates.add("changelog_tw.json")
            candidates.add("changelog_zh-tw.json")
            candidates.add("changelog_zh_tw.json")
            candidates.add("changelog_hk.json")
            candidates.add("changelog_zh.json")
        }
        lower.contains("-") -> {
            val base = lower.substringBefore("-")
            val fullUnderscore = lower.replace("-", "_")
            candidates.add("changelog_${lower}.json")
            candidates.add("changelog_${fullUnderscore}.json")
            candidates.add("changelog_${base}.json")
        }
        else -> {
            candidates.add("changelog_${lower}.json")
        }
    }
    return candidates.distinct()
}

fun getTimeAgo(context: Context, dateString: String?): String {
    if (dateString.isNullOrBlank()) return context.getString(R.string.unknown)
    return try {
        val zdt = ZonedDateTime.parse(dateString)
        val now = ZonedDateTime.now(ZoneId.systemDefault())
        val duration = Duration.between(zdt, now)
        
        val seconds = duration.seconds
        when {
            seconds < 0 -> context.getString(R.string.just_now)
            seconds < 60 -> context.getString(R.string.seconds_ago, seconds)
            seconds < 120 -> context.getString(R.string.one_minute_ago)
            seconds < 3600 -> context.getString(R.string.minutes_ago, seconds / 60)
            seconds < 7200 -> context.getString(R.string.one_hour_ago)
            seconds < 86400 -> context.getString(R.string.hours_ago, seconds / 3600)
            seconds < 172800 -> context.getString(R.string.one_day_ago)
            seconds < 2592000 -> context.getString(R.string.days_ago, seconds / 86400)
            seconds < 5184000 -> context.getString(R.string.one_month_ago)
            seconds < 31536000 -> context.getString(R.string.months_ago, seconds / 2592000)
            seconds < 63072000 -> context.getString(R.string.one_year_ago)
            else -> context.getString(R.string.years_ago, seconds / 31536000)
        }
    } catch (e: Exception) {
        dateString ?: ""
    }
}

fun getBetaTarget(tagName: String): String? {
    val base = tagName.removePrefix("v")
    if (base.contains("-")) {
        return base.substringBefore("-")
    }
    return null
}

fun normalizeVersionString(version: String): String {
    return version.trim()
        .lowercase()
        .replace(" ", "")
        .removePrefix("v.")
        .removePrefix("v")
        .replace("..", ".")
}

fun matchesVersion(tagName: String, query: String): Boolean {
    val cleanQuery = query.trim().lowercase().replace(" ", "")
    if (cleanQuery.isBlank()) return false
    if (cleanQuery == "v" || cleanQuery == "v.") return false

    if (tagName.lowercase().replace(" ", "").contains(cleanQuery)) return true

    val normTag = normalizeVersionString(tagName)
    val normQuery = normalizeVersionString(cleanQuery)

    if (normQuery.isNotEmpty() && normTag.contains(normQuery)) return true

    return false
}

private fun parseChangelogJson(jsonStr: String): Pair<List<ChangelogSection>, Triple<String?, String?, String?>> {
    val changelogData = JSONObject(jsonStr)

    val desc = changelogData.optString("description", "").takeIf { it.isNotBlank() }
    val imageUrl = changelogData.optString("image", "").takeIf { it.isNotBlank() }
    val warning = changelogData.optString("warning", "").takeIf { it.isNotBlank() }
    val changelogArray = changelogData.optJSONArray("changelog")

    val sections = mutableListOf<ChangelogSection>()
    if (changelogArray != null) {
        for (i in 0 until changelogArray.length()) {
            val sectionObj = changelogArray.optJSONObject(i)
            if (sectionObj != null) {
                val title = sectionObj.optString("title", "")
                val itemsArray = sectionObj.optJSONArray("items")
                val items = mutableListOf<String>()
                if (itemsArray != null) {
                    for (j in 0 until itemsArray.length()) {
                        items.add(itemsArray.getString(j))
                    }
                }
                if (title.isNotBlank() || items.isNotEmpty()) {
                    sections.add(ChangelogSection(title, items))
                }
            } else {
                val item = changelogArray.optString(i, "")
                if (item.isNotBlank()) {
                    if (sections.isEmpty() || sections[0].title.isNotBlank()) {
                        sections.add(0, ChangelogSection("", mutableListOf()))
                    }
                    (sections[0].items as MutableList<String>).add(item)
                }
            }
        }
    }
    return sections to Triple(imageUrl, desc, warning)
}

private suspend fun translateChangelogData(
    original: CachedChangelogData,
    targetLang: String
): CachedChangelogData = withContext(Dispatchers.IO) {
    val texts = mutableListOf<String>()
    val descIdx = if (!original.description.isNullOrBlank()) {
        texts.add(original.description)
        texts.lastIndex
    } else -1

    val warnIdx = if (!original.warning.isNullOrBlank()) {
        texts.add(original.warning)
        texts.lastIndex
    } else -1

    data class ItemRef(val sectionIndex: Int, val itemIndex: Int, val textIndex: Int)
    val titleIndices = mutableMapOf<Int, Int>()
    val itemRefs = mutableListOf<ItemRef>()

    original.sections.forEachIndexed { sIdx, section ->
        if (section.title.isNotBlank()) {
            texts.add(section.title)
            titleIndices[sIdx] = texts.lastIndex
        }
        section.items.forEachIndexed { iIdx, item ->
            if (item.isNotBlank()) {
                texts.add(item)
                itemRefs.add(ItemRef(sIdx, iIdx, texts.lastIndex))
            }
        }
    }

    if (texts.isEmpty()) return@withContext original

    val delimiter = "\n---§---\n"
    val combinedText = texts.joinToString(delimiter)
    val translatedCombined = TranslationHelper.translate(combinedText, targetLang)

    val translatedList = if (translatedCombined != null) {
        val split = translatedCombined.split(Regex("""\s*---§---\s*"""))
        if (split.size == texts.size) {
            split
        } else null
    } else null

    val translatedDesc = if (descIdx != -1) {
        translatedList?.getOrNull(descIdx)
            ?: original.description?.let { TranslationHelper.translate(it, targetLang) }
            ?: original.description
    } else original.description

    val translatedWarning = if (warnIdx != -1) {
        translatedList?.getOrNull(warnIdx)
            ?: original.warning?.let { TranslationHelper.translate(it, targetLang) }
            ?: original.warning
    } else original.warning

    val translatedSections = original.sections.mapIndexed { sIdx, section ->
        val tIdx = titleIndices[sIdx]
        val transTitle = if (tIdx != null) {
            translatedList?.getOrNull(tIdx) ?: section.title
        } else section.title

        val transItems = section.items.mapIndexed { iIdx, item ->
            val ref = itemRefs.find { it.sectionIndex == sIdx && it.itemIndex == iIdx }
            if (ref != null) {
                translatedList?.getOrNull(ref.textIndex) ?: item
            } else item
        }

        ChangelogSection(transTitle, transItems)
    }

    CachedChangelogData(
        sections = translatedSections,
        image = original.image,
        description = translatedDesc,
        warning = translatedWarning,
        isTranslated = true,
        isNativeLanguage = false,
        originalSections = original.originalSections ?: original.sections,
        originalDescription = original.originalDescription ?: original.description,
        originalWarning = original.originalWarning ?: original.warning,
        translatedSections = translatedSections,
        translatedDescription = translatedDesc,
        translatedWarning = translatedWarning
    )
}

// --- Empty Search Results Component ---

@Composable
fun EmptySearchResultsView(
    modifier: Modifier = Modifier,
    title: String = stringResource(R.string.no_results_found),
    subtitle: String = stringResource(R.string.try_another_term)
) {
    var visible by remember(title, subtitle) { mutableStateOf(false) }
    LaunchedEffect(title, subtitle) {
        visible = true
    }

    val iconScale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.4f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "emptyIconScale"
    )

    val contentAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
        label = "emptyContentAlpha"
    )

    val contentOffsetY by animateDpAsState(
        targetValue = if (visible) 0.dp else 16.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "emptyContentOffsetY"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = contentAlpha
                translationY = contentOffsetY.toPx()
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .scale(iconScale)
                .background(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.search),
                contentDescription = null,
                modifier = Modifier.size(28.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

// --- Main Screen ---

@Composable
fun ChangelogScreen(
    onDismiss: () -> Unit = {},
    versionTag: String = BuildConfig.VERSION_NAME
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var refreshTrigger by remember { mutableIntStateOf(0) }
    var isSearchActive by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    BackHandler(enabled = isSearchActive) {
        isSearchActive = false
        searchQuery = ""
    }

    val appSystemBars = com.cgens67.avidtune.rememberAppSystemBarsInsets()
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = appSystemBars,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        topBar = {
            AnimatedContent(
                targetState = isSearchActive,
                transitionSpec = {
                    fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) togetherWith
                            fadeOut(spring(stiffness = Spring.StiffnessMediumLow))
                },
                label = "changelogTopBar"
            ) { searching ->
                if (searching) {
                    SearchBar(
                        inputField = {
                            SearchBarDefaults.InputField(
                                query = searchQuery,
                                onQueryChange = { searchQuery = it },
                                onSearch = { isSearchActive = false },
                                expanded = false,
                                onExpandedChange = {},
                                placeholder = {
                                    Text(text = stringResource(R.string.search))
                                },
                                leadingIcon = {
                                    IconButton(
                                        onClick = {
                                            searchQuery = ""
                                            isSearchActive = false
                                        }
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.arrow_back),
                                            contentDescription = stringResource(R.string.back)
                                        )
                                    }
                                },
                                trailingIcon = if (searchQuery.isNotEmpty()) {
                                    {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(
                                                painter = painterResource(R.drawable.close),
                                                contentDescription = stringResource(R.string.clear)
                                            )
                                        }
                                    }
                                } else null
                            )
                        },
                        expanded = false,
                        onExpandedChange = {},
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(appSystemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                            .padding(horizontal = 16.dp)
                            .padding(top = 8.dp, bottom = 4.dp)
                    ) {}
                } else {
                    LargeTopAppBar(
                        windowInsets = appSystemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                        title = { 
                            Text(
                                text = stringResource(R.string.Changelog),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold
                            ) 
                        },
                        navigationIcon = {
                            IconButton(onClick = onDismiss) {
                                Icon(painterResource(R.drawable.arrow_back), null)
                            }
                        },
                        actions = {
                            IconButton(onClick = { isSearchActive = true }) {
                                Icon(
                                    painter = painterResource(R.drawable.search),
                                    contentDescription = stringResource(R.string.search)
                                )
                            }
                            IconButton(onClick = { refreshTrigger++ }) {
                                Icon(
                                    painter = painterResource(R.drawable.sync),
                                    contentDescription = stringResource(R.string.action_retry)
                                )
                            }
                        },
                        colors = TopAppBarDefaults.largeTopAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ),
                        scrollBehavior = scrollBehavior
                    )
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(stringResource(R.string.tab_releases), fontWeight = FontWeight.SemiBold) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(stringResource(R.string.beta_releases), fontWeight = FontWeight.SemiBold) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text(stringResource(R.string.tab_commits), fontWeight = FontWeight.SemiBold) }
                )
            }

            if (selectedTab == 0 || selectedTab == 1) {
                ReleasesContent(
                    versionTag = versionTag,
                    refreshTrigger = refreshTrigger,
                    isBetaTab = selectedTab == 1,
                    searchQuery = searchQuery
                )
            } else {
                CommitsContent(
                    refreshTrigger = refreshTrigger,
                    searchQuery = searchQuery
                )
            }
        }
    }
}

// --- Releases Content ---

@Composable
fun ReleasesContent(
    versionTag: String, 
    refreshTrigger: Int, 
    isBetaTab: Boolean,
    searchQuery: String = ""
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var currentVersionTag by remember { mutableStateOf("") }
    var availableReleases by remember { mutableStateOf<List<ReleaseMetadata>>(emptyList()) }
    var isFetchingOldReleases by remember { mutableStateOf(true) }
    var releasesFetchError by remember { mutableStateOf<String?>(null) }

    val allChangelogsData = remember { mutableStateMapOf<String, CachedChangelogData>() }
    val changelogFetchErrors = remember { mutableStateMapOf<String, String>() }
    val changelogLoadingStates = remember { mutableStateMapOf<String, Boolean>() }
    val translatingTags = remember { mutableStateMapOf<String, Boolean>() }

    val pullToRefreshState = rememberPullToRefreshState()
    
    val currentIsLoading = isFetchingOldReleases || (changelogLoadingStates[currentVersionTag] == true)
    val isRefreshing = currentIsLoading

    val scaleFraction = {
        if (isRefreshing) 1f
        else LinearOutSlowInEasing.transform(pullToRefreshState.distanceFraction).coerceIn(0f, 1f)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "highlight_transition")
    val highlightAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "highlight_alpha"
    )
    val highlightColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = highlightAlpha)
    val highlightTextColor = MaterialTheme.colorScheme.onPrimaryContainer

    val httpClient = remember(context) {
        val cacheSize = 10L * 1024 * 1024 // 10 MiB Cache size
        val cache = Cache(File(context.cacheDir, "github_api_cache"), cacheSize)
        
        OkHttpClient.Builder()
            .cache(cache)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    fun ensureChangelogFetched(tag: String, release: ReleaseMetadata?, bypassCache: Boolean = false) {
        if (tag.isBlank()) return
        if (changelogLoadingStates[tag] == true) return
        if (!bypassCache && allChangelogsData.containsKey(tag)) return

        changelogLoadingStates[tag] = true
        changelogFetchErrors.remove(tag)

        coroutineScope.launch(Dispatchers.IO) {
            try {
                val targetLang = getEffectiveLanguage(context)
                val normalizedLang = TranslationHelper.normalizeTargetLanguage(targetLang)
                val isEnglish = normalizedLang.startsWith("en", ignoreCase = true)
                val langCacheKey = if (isEnglish) "en" else normalizedLang

                val cachedData = if (!bypassCache) loadChangelogFromCache(context, tag, langCacheKey) else null
                if (cachedData != null) {
                    withContext(Dispatchers.Main) {
                        allChangelogsData[tag] = cachedData
                        changelogLoadingStates[tag] = false
                    }
                    return@launch
                }

                var fetchedSuccess = false

                // 1. If not English, attempt to fetch localized changelog from GitHub assets directly (zero Google Translate quota used)
                if (!isEnglish) {
                    val candidates = getLocalizedChangelogCandidates(context)
                    for (candidate in candidates) {
                        val candidateUrl = release?.assetUrls?.get(candidate.lowercase())
                            ?: "https://github.com/cgens67/AvidTune/releases/download/$tag/$candidate"

                        try {
                            val request = Request.Builder()
                                .url(candidateUrl)
                                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                                .build()

                            val response = httpClient.newCall(request).execute()
                            if (response.isSuccessful) {
                                val body = response.body?.string()
                                if (!body.isNullOrBlank()) {
                                    val (sections, meta) = parseChangelogJson(body)
                                    if (sections.isNotEmpty() || !meta.second.isNullOrBlank()) {
                                        val parsed = CachedChangelogData(
                                            sections = sections,
                                            image = meta.first,
                                            description = meta.second,
                                            warning = meta.third,
                                            isTranslated = false,
                                            isNativeLanguage = true,
                                            originalSections = sections,
                                            originalDescription = meta.second,
                                            originalWarning = meta.third
                                        )
                                        saveChangelogToCache(context, tag, langCacheKey, parsed)
                                        withContext(Dispatchers.Main) {
                                            allChangelogsData[tag] = parsed
                                            changelogLoadingStates[tag] = false
                                        }
                                        fetchedSuccess = true
                                        break
                                    }
                                }
                            }
                        } catch (e: Exception) {
                            // Try next candidate
                        }
                    }
                }

                if (fetchedSuccess) return@launch

                // 2. Fallback to default changelog.json (do NOT auto-translate across all releases; translation is done on-demand when requested)
                val defaultUrl = release?.assetUrls?.get("changelog.json")
                    ?: release?.changelogUrl
                    ?: "https://github.com/cgens67/AvidTune/releases/download/$tag/changelog.json"

                val request = Request.Builder()
                    .url(defaultUrl)
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                    .build()

                val response = httpClient.newCall(request).execute()

                if (response.isSuccessful) {
                    val changelogJson = response.body?.string() ?: "{}"
                    val (sections, meta) = parseChangelogJson(changelogJson)
                    val baseData = CachedChangelogData(
                        sections = sections,
                        image = meta.first,
                        description = meta.second,
                        warning = meta.third,
                        isTranslated = false,
                        isNativeLanguage = false,
                        originalSections = sections,
                        originalDescription = meta.second,
                        originalWarning = meta.third
                    )

                    saveChangelogToCache(context, tag, langCacheKey, baseData)
                    withContext(Dispatchers.Main) {
                        allChangelogsData[tag] = baseData
                        changelogLoadingStates[tag] = false
                    }
                } else {
                    val releaseBodyItems = release?.body
                        ?.lines()
                        ?.map { it.trim().removePrefix("- ").removePrefix("* ").trim() }
                        ?.filter { it.isNotBlank() }
                        .orEmpty()
                    val fallbackData = if (releaseBodyItems.isNotEmpty()) {
                        val fallbackSections = listOf(ChangelogSection("", releaseBodyItems))
                        CachedChangelogData(
                            sections = fallbackSections,
                            image = null,
                            description = null,
                            warning = null,
                            isTranslated = false,
                            isNativeLanguage = false,
                            originalSections = fallbackSections
                        )
                    } else {
                        loadChangelogFromCache(context, tag, langCacheKey)
                    }

                    if (fallbackData != null) {
                        withContext(Dispatchers.Main) {
                            allChangelogsData[tag] = fallbackData
                            changelogLoadingStates[tag] = false
                        }
                    } else {
                        withContext(Dispatchers.Main) {
                            changelogFetchErrors[tag] = if (response.code == 403) {
                                context.getString(R.string.github_api_rate_limit_exceeded)
                            } else {
                                "HTTP ${response.code}: ${response.message}\nURL: $defaultUrl"
                            }
                            changelogLoadingStates[tag] = false
                        }
                    }
                }
            } catch (e: Exception) {
                val staleData = loadChangelogFromCache(context, tag, getEffectiveLanguage(context).let {
                    val norm = TranslationHelper.normalizeTargetLanguage(it)
                    if (norm.startsWith("en", ignoreCase = true)) "en" else norm
                })
                if (staleData != null) {
                    withContext(Dispatchers.Main) {
                        allChangelogsData[tag] = staleData
                        changelogLoadingStates[tag] = false
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        changelogFetchErrors[tag] = context.getString(R.string.network_error_details, "${e.javaClass.simpleName} - ${e.message ?: context.getString(R.string.error_unknown)}")
                        changelogLoadingStates[tag] = false
                    }
                }
            }
        }
    }

    fun toggleTranslationForTag(tag: String) {
        val current = allChangelogsData[tag] ?: return
        if (current.isTranslated) {
            allChangelogsData[tag] = current.copy(
                sections = current.originalSections ?: current.sections,
                description = current.originalDescription ?: current.description,
                warning = current.originalWarning ?: current.warning,
                isTranslated = false
            )
        } else {
            if (current.translatedSections != null) {
                allChangelogsData[tag] = current.copy(
                    sections = current.translatedSections,
                    description = current.translatedDescription,
                    warning = current.translatedWarning,
                    isTranslated = true
                )
            } else {
                coroutineScope.launch {
                    translatingTags[tag] = true
                    try {
                        val targetLang = getEffectiveLanguage(context)
                        val normLang = TranslationHelper.normalizeTargetLanguage(targetLang)
                        val translated = translateChangelogData(current, normLang)
                        allChangelogsData[tag] = translated
                        saveChangelogToCache(context, tag, normLang, translated)
                    } catch (e: Exception) {
                        Toast.makeText(context, R.string.translation_failed, Toast.LENGTH_SHORT).show()
                    } finally {
                        translatingTags.remove(tag)
                    }
                }
            }
        }
    }

    fun fetchOldReleases(bypassCache: Boolean = false) {
        isFetchingOldReleases = true
        releasesFetchError = null
        coroutineScope.launch(Dispatchers.IO) {
            try {
                val cachedJson = if (!bypassCache) loadReleasesFromCache(context) else null
                val array = if (cachedJson != null && runCatching { JSONArray(cachedJson).length() > 10 }.getOrDefault(false)) {
                    JSONArray(cachedJson)
                } else {
                    val fetched = Updater.fetchReleasesJsonArray(httpClient, forceNetwork = bypassCache)
                    val resolvedArray = fetched.getOrNull() ?: loadReleasesFromCache(context, ignoreExpiry = true)?.let { JSONArray(it) }
                    if (resolvedArray != null) {
                        if (fetched.isSuccess) {
                            saveReleasesToCache(context, resolvedArray.toString())
                        }
                        resolvedArray
                    } else {
                        val err = fetched.exceptionOrNull()
                        withContext(Dispatchers.Main) {
                            isFetchingOldReleases = false
                            releasesFetchError = context.getString(
                                R.string.network_error_details,
                                err?.message ?: context.getString(R.string.error_unknown)
                            )
                        }
                        return@launch
                    }
                }

                val list = mutableListOf<ReleaseMetadata>()

                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val tagName = obj.getString("tag_name")
                    val name = obj.optString("name", tagName)
                    val publishedAt = obj.optString("published_at", "")
                    val isPrerelease = obj.optBoolean("prerelease", false)
                    val bodyText = obj.optString("body", "")
                    val formattedDate = getTimeAgo(context, publishedAt)

                    val assets = obj.optJSONArray("assets")
                    var changelogUrl: String? = null
                    val assetUrls = mutableMapOf<String, String>()
                    if (assets != null) {
                        for (j in 0 until assets.length()) {
                            val asset = assets.getJSONObject(j)
                            val assetName = asset.getString("name")
                            val browserUrl = asset.getString("browser_download_url")
                            assetUrls[assetName.lowercase()] = browserUrl
                            if (assetName.equals("changelog.json", ignoreCase = true)) {
                                changelogUrl = browserUrl
                            }
                        }
                    }

                    list.add(ReleaseMetadata(tagName, name, formattedDate, changelogUrl, isPrerelease, publishedAt, bodyText, assetUrls))
                }
                withContext(Dispatchers.Main) {
                    availableReleases = list
                    isFetchingOldReleases = false
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    isFetchingOldReleases = false
                    releasesFetchError = context.getString(R.string.network_error_details, e.message ?: context.getString(R.string.error_unknown))
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        fetchOldReleases(false)
    }

    val filteredReleases = availableReleases.filter { it.isPrerelease == isBetaTab }
    val allChangelogsValues = allChangelogsData.toMap()
    
    val searchFilteredReleases = remember(filteredReleases, searchQuery, allChangelogsValues) {
        if (searchQuery.isBlank()) {
            filteredReleases
        } else {
            filteredReleases.filter { release ->
                val changelogData = allChangelogsData[release.tagName]
                
                val changelogText = buildString {
                    changelogData?.sections?.forEach { section ->
                        append(section.title).append(" ")
                        section.items.forEach { append(it).append(" ") }
                    }
                    append(changelogData?.description.orEmpty())
                    append(release.body)
                }

                matchesVersion(release.tagName, searchQuery) ||
                release.name.contains(searchQuery, ignoreCase = true) ||
                changelogText.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    LaunchedEffect(isBetaTab, availableReleases) {
        if (filteredReleases.isNotEmpty()) {
            if (currentVersionTag.isBlank() || filteredReleases.none { it.tagName == currentVersionTag }) {
                val appVerMatchesTab = (versionTag.contains("-") == isBetaTab)
                currentVersionTag = if (appVerMatchesTab && filteredReleases.any { it.tagName == versionTag }) {
                    versionTag
                } else {
                    filteredReleases.first().tagName
                }
            }
        }
    }

    LaunchedEffect(searchFilteredReleases) {
        if (searchFilteredReleases.isNotEmpty() && searchFilteredReleases.none { it.tagName == currentVersionTag }) {
            currentVersionTag = searchFilteredReleases.first().tagName
        }
    }

    LaunchedEffect(currentVersionTag, refreshTrigger) {
        if (currentVersionTag.isNotBlank()) {
            val release = availableReleases.find { it.tagName == currentVersionTag }
            if (refreshTrigger > 0) {
                cleanupOldChangelogCache(context, currentVersionTag)
                ensureChangelogFetched(currentVersionTag, release, bypassCache = true)
            } else {
                ensureChangelogFetched(currentVersionTag, release, bypassCache = false)
            }
        }
    }

    LaunchedEffect(refreshTrigger) {
        if (refreshTrigger > 0) {
            fetchOldReleases(bypassCache = true)
        }
    }

    val currentChangelog = allChangelogsData[currentVersionTag]
    val currentHasError = releasesFetchError != null || changelogFetchErrors[currentVersionTag] != null
    val currentDetailedError = releasesFetchError ?: changelogFetchErrors[currentVersionTag]
    
    val changelogSections = currentChangelog?.sections ?: emptyList()
    val updateImage = currentChangelog?.image
    val updateDescription = currentChangelog?.description
    val updateWarning = currentChangelog?.warning

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pullToRefresh(
                state = pullToRefreshState,
                isRefreshing = isRefreshing,
                onRefresh = { 
                    fetchOldReleases(bypassCache = true)
                    if (currentVersionTag.isNotBlank()) {
                        val rel = availableReleases.find { it.tagName == currentVersionTag }
                        ensureChangelogFetched(currentVersionTag, rel, bypassCache = true) 
                    }
                }
            )
            .windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Bottom))
    ) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            if (searchFilteredReleases.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        searchFilteredReleases.forEachIndexed { index, release ->
                            ToggleButton(
                                checked = currentVersionTag == release.tagName,
                                onCheckedChange = {
                                    if (currentVersionTag != release.tagName) {
                                        currentVersionTag = release.tagName
                                    }
                                },
                                shapes = when {
                                    searchFilteredReleases.size == 1 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                    index == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                    index == searchFilteredReleases.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                }
                            ) {
                                Text(
                                    text = release.tagName,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                    if (currentIsLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .size(24.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                val currentRelease = searchFilteredReleases.find { it.tagName == currentVersionTag }
                
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        Text(
                            text = currentVersionTag,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (currentRelease != null) {
                            Text(
                                text = getTimeAgo(context, currentRelease.rawDate),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (currentRelease.isPrerelease) {
                                val target = getBetaTarget(currentRelease.tagName)
                                if (target != null) {
                                    Text(
                                        text = stringResource(R.string.pre_release_for, target),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    // Translate toggle button
                    if (currentChangelog != null) {
                        val isTranslating = translatingTags[currentVersionTag] == true
                        Surface(
                            onClick = { toggleTranslationForTag(currentVersionTag) },
                            enabled = !isTranslating,
                            shape = RoundedCornerShape(12.dp),
                            color = if (currentChangelog.isTranslated) MaterialTheme.colorScheme.primaryContainer 
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.clip(RoundedCornerShape(12.dp))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                if (isTranslating) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else {
                                    Icon(
                                        painter = painterResource(R.drawable.translate),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = if (currentChangelog.isTranslated) MaterialTheme.colorScheme.onPrimaryContainer 
                                               else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = when {
                                        isTranslating -> "${stringResource(R.string.Translate)}..."
                                        currentChangelog.isTranslated -> stringResource(R.string.show_original)
                                        else -> stringResource(R.string.Translate)
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (currentChangelog.isTranslated) MaterialTheme.colorScheme.onPrimaryContainer 
                                           else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else if (!isFetchingOldReleases && !currentIsLoading && !currentHasError) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp, horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmptySearchResultsView(
                        title = stringResource(R.string.no_results_found),
                        subtitle = stringResource(R.string.try_another_term)
                    )
                }
            }

            if (currentHasError && !currentIsLoading) {
                Box(modifier = Modifier.fillMaxWidth().heightIn(min = 400.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                        Icon(Icons.Default.Error, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(16.dp))
                        Text(stringResource(R.string.error_loading_changelog), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                        
                        currentDetailedError?.let { detail ->
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = detail, 
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                        
                        Spacer(Modifier.height(24.dp))
                        Button(onClick = { 
                            fetchOldReleases(bypassCache = true)
                            if (currentVersionTag.isNotBlank()) {
                                val rel = availableReleases.find { it.tagName == currentVersionTag }
                                ensureChangelogFetched(currentVersionTag, rel, bypassCache = true) 
                            }
                        }) {
                            Text(stringResource(R.string.action_retry))
                        }
                    }
                }
            } else if (searchFilteredReleases.isNotEmpty() && currentChangelog != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    updateImage?.let { imageUrl ->
                        Spacer(modifier = Modifier.height(8.dp))
                        ElevatedCard(
                            shape = MaterialTheme.shapes.extraLarge,
                            colors = CardDefaults.elevatedCardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ),
                            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ChangelogMediaPreview(
                                mediaUrl = imageUrl,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            updateDescription?.let { desc ->
                                val annotatedDesc = buildAnnotatedString {
                                    append(desc)
                                    if (searchQuery.isNotBlank()) {
                                        val matches = Regex(Regex.escape(searchQuery), RegexOption.IGNORE_CASE).findAll(desc)
                                        matches.forEach { match ->
                                            addStyle(SpanStyle(background = highlightColor, color = highlightTextColor), match.range.first, match.range.last + 1)
                                        }
                                    }
                                }
                                Text(
                                    text = annotatedDesc,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } ?: updateDescription?.let { desc ->
                        Spacer(Modifier.height(8.dp))
                        ElevatedCard(
                            shape = MaterialTheme.shapes.extraLarge,
                            colors = CardDefaults.elevatedCardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ),
                            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val annotatedDesc = buildAnnotatedString {
                                append(desc)
                                if (searchQuery.isNotBlank()) {
                                    val matches = Regex(Regex.escape(searchQuery), RegexOption.IGNORE_CASE).findAll(desc)
                                    matches.forEach { match ->
                                        addStyle(SpanStyle(background = highlightColor, color = highlightTextColor), match.range.first, match.range.last + 1)
                                    }
                                }
                            }
                            Text(
                                text = annotatedDesc,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }

                    if (changelogSections.isNotEmpty()) {
                        changelogSections.forEach { section ->
                            Spacer(Modifier.height(16.dp))
                            ElevatedCard(
                                shape = MaterialTheme.shapes.extraLarge,
                                colors = CardDefaults.elevatedCardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                ),
                                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(20.dp)) {
                                    if (section.title.isNotBlank()) {
                                        val annotatedTitle = buildAnnotatedString {
                                            append(section.title)
                                            if (searchQuery.isNotBlank()) {
                                                val matches = Regex(Regex.escape(searchQuery), RegexOption.IGNORE_CASE).findAll(section.title)
                                                matches.forEach { match ->
                                                    addStyle(SpanStyle(background = highlightColor, color = highlightTextColor), match.range.first, match.range.last + 1)
                                                }
                                            }
                                        }
                                        Text(
                                            text = annotatedTitle,
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(Modifier.height(12.dp))
                                    }

                                    section.items.forEach { item ->
                                        val urls = item.extractUrls()
                                        val itemTrimmed = item.trim()
                                        val annotatedText = buildAnnotatedString {
                                            append(itemTrimmed)
                                            urls.forEach { (range, url) ->
                                                addStringAnnotation("URL", url, range.first, range.last + 1)
                                                addStyle(SpanStyle(color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline), range.first, range.last + 1)
                                            }
                                            if (searchQuery.isNotBlank()) {
                                                val matches = Regex(Regex.escape(searchQuery), RegexOption.IGNORE_CASE).findAll(itemTrimmed)
                                                matches.forEach { match ->
                                                    addStyle(SpanStyle(background = highlightColor, color = highlightTextColor), match.range.first, match.range.last + 1)
                                                }
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.padding(vertical = 6.dp), 
                                            verticalAlignment = Alignment.Top, 
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Box(modifier = Modifier
                                                .padding(top = 8.dp)
                                                .size(6.dp)
                                                .background(MaterialTheme.colorScheme.primary, CircleShape))
                                            ClickableText(
                                                text = annotatedText,
                                                onClick = { offset ->
                                                    annotatedText.getStringAnnotations("URL", offset, offset).firstOrNull()?.let {
                                                        ContextCompat.startActivity(context, Intent(Intent.ACTION_VIEW, Uri.parse(it.item)), null)
                                                    }
                                                },
                                                style = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    updateWarning?.let { warning ->
                        Spacer(Modifier.height(24.dp))
                        Surface(color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f), shape = RoundedCornerShape(12.dp)) {
                            Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Icon(Icons.Default.Error, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                                val annotatedWarning = buildAnnotatedString {
                                    append(warning)
                                    if (searchQuery.isNotBlank()) {
                                        val matches = Regex(Regex.escape(searchQuery), RegexOption.IGNORE_CASE).findAll(warning)
                                        matches.forEach { match ->
                                            addStyle(SpanStyle(background = highlightColor, color = highlightTextColor), match.range.first, match.range.last + 1)
                                        }
                                    }
                                }
                                Text(annotatedWarning, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onErrorContainer)
                            }
                        }
                    }

                    Spacer(Modifier.height(32.dp))
                }
            }
        }

        Box(
            Modifier
                .align(Alignment.TopCenter)
                .graphicsLayer {
                    scaleX = scaleFraction()
                    scaleY = scaleFraction()
                }
        ) {
            PullToRefreshDefaults.LoadingIndicator(state = pullToRefreshState, isRefreshing = isRefreshing)
        }
    }
}

// --- Commits Content ---

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommitsContent(
    refreshTrigger: Int,
    searchQuery: String = ""
) {
    val context = LocalContext.current
    var commits by remember { mutableStateOf<List<CommitData>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    val isRefreshing = isLoading
    var hasError by remember { mutableStateOf(false) }
    var detailedError by remember { mutableStateOf<String?>(null) }
    val coroutineScope = rememberCoroutineScope()

    val pullToRefreshState = rememberPullToRefreshState()

    val scaleFraction = {
        if (isRefreshing) 1f
        else LinearOutSlowInEasing.transform(pullToRefreshState.distanceFraction).coerceIn(0f, 1f)
    }

    val httpClient = remember(context) {
        val cacheSize = 10L * 1024 * 1024 // 10 MiB Cache size
        val cache = Cache(File(context.cacheDir, "github_api_cache"), cacheSize)
        
        OkHttpClient.Builder()
            .cache(cache)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    fun fetchCommits(bypassCache: Boolean = false) {
        isLoading = true
        hasError = false
        detailedError = null
        coroutineScope.launch(Dispatchers.IO) {
            try {
                val cachedJson = if (!bypassCache) loadCommitsFromCache(context) else null
                val array = if (cachedJson != null) {
                    JSONArray(cachedJson)
                } else {
                    val fetched = Updater.fetchCommitsJsonArray(httpClient, forceNetwork = bypassCache)
                    val resolvedArray = fetched.getOrNull()
                        ?: if (!bypassCache) loadCommitsFromCache(context, ignoreExpiry = true)?.let { JSONArray(it) } else null
                    if (resolvedArray != null) {
                        if (fetched.isSuccess) {
                            saveCommitsToCache(context, resolvedArray.toString())
                        }
                        resolvedArray
                    } else {
                        val err = fetched.exceptionOrNull()
                        withContext(Dispatchers.Main) {
                            isLoading = false
                            if (commits.isEmpty()) {
                                hasError = true
                                detailedError = context.getString(
                                    R.string.network_error_details,
                                    err?.message ?: context.getString(R.string.error_unknown)
                                )
                            } else {
                                Toast.makeText(
                                    context,
                                    err?.message ?: context.getString(R.string.error_unknown),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                        return@launch
                    }
                }

                val list = mutableListOf<CommitData>()
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val sha = obj.getString("sha")
                    val htmlUrl = obj.getString("html_url")

                    val commitObj = obj.getJSONObject("commit")
                    val fullMessage = commitObj.getString("message")
                    val message = fullMessage.lines().firstOrNull { it.isNotBlank() } ?: fullMessage

                    val authorObj = commitObj.getJSONObject("author")
                    val authorName = authorObj.optString("name").takeIf { it.isNotEmpty() } ?: context.getString(R.string.unknown)
                    val rawDate = authorObj.optString("date", "")
                    val formattedDate = getTimeAgo(context, rawDate)

                    val authorLogin = if (!obj.isNull("author")) {
                        obj.getJSONObject("author").optString("login").takeIf { it.isNotBlank() }
                    } else null
                    val authorAvatarUrl = if (!obj.isNull("author")) {
                        obj.getJSONObject("author").optString("avatar_url").takeIf { it.isNotBlank() }
                    } else null

                    list.add(CommitData(sha, message, authorName, authorAvatarUrl, authorLogin, formattedDate, htmlUrl))
                }

                withContext(Dispatchers.Main) {
                    commits = list
                    isLoading = false
                    hasError = false
                }
            } catch (e: Exception) {
                Log.e("CommitScreen", "Error fetching commits: ${e.message}")
                withContext(Dispatchers.Main) {
                    hasError = true
                    detailedError = context.getString(R.string.network_error_details, e.message ?: context.getString(R.string.error_unknown))
                    isLoading = false
                }
            }
        }
    }

    val filteredCommits = remember(commits, searchQuery) {
        if (searchQuery.isBlank()) {
            commits
        } else {
            commits.filter { commit ->
                commit.message.contains(searchQuery, ignoreCase = true) ||
                commit.authorName.contains(searchQuery, ignoreCase = true) ||
                commit.sha.contains(searchQuery, ignoreCase = true) ||
                (commit.authorLogin?.contains(searchQuery, ignoreCase = true) == true)
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "highlight_transition")
    val highlightAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "highlight_alpha"
    )
    val highlightColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = highlightAlpha)
    val highlightTextColor = MaterialTheme.colorScheme.onPrimaryContainer

    LaunchedEffect(Unit) {
        fetchCommits(false)
    }

    LaunchedEffect(refreshTrigger) {
        if (refreshTrigger > 0) {
            fetchCommits(bypassCache = true)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pullToRefresh(
                state = pullToRefreshState,
                isRefreshing = isRefreshing,
                onRefresh = { fetchCommits(bypassCache = true) }
            )
            .windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Bottom))
    ) {
        when {
            hasError && !isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                        Icon(
                            Icons.Default.Error,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.error_loading_commits),
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold
                        )
                        
                        detailedError?.let { detail ->
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = detail, 
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                        
                        Spacer(Modifier.height(24.dp))
                        Button(onClick = { fetchCommits(bypassCache = true) }) {
                            Text(stringResource(R.string.action_retry))
                        }
                    }
                }
            }

            filteredCommits.isNotEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    filteredCommits.forEachIndexed { index, commit ->
                        CommitItem(
                            commit = commit,
                            onClick = {
                                ContextCompat.startActivity(
                                    context,
                                    Intent(Intent.ACTION_VIEW, Uri.parse(commit.htmlUrl)),
                                    null
                                )
                            },
                            searchQuery = searchQuery,
                            highlightColor = highlightColor,
                            highlightTextColor = highlightTextColor
                        )
                        if (index < filteredCommits.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 72.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }

            !isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 48.dp, horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmptySearchResultsView(
                        title = stringResource(R.string.no_results_found),
                        subtitle = stringResource(R.string.try_another_term)
                    )
                }
            }
        }

        Box(
            Modifier
                .align(Alignment.TopCenter)
                .graphicsLayer {
                    scaleX = scaleFraction()
                    scaleY = scaleFraction()
                }
        ) {
            PullToRefreshDefaults.LoadingIndicator(state = pullToRefreshState, isRefreshing = isRefreshing)
        }
    }
}

@Composable
fun CommitItem(
    commit: CommitData,
    onClick: () -> Unit,
    searchQuery: String = "",
    highlightColor: Color = Color.Transparent,
    highlightTextColor: Color = Color.Unspecified
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.history), 
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(20.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val annotatedMessage = buildAnnotatedString {
                append(commit.message)
                if (searchQuery.isNotBlank()) {
                    val matches = Regex(Regex.escape(searchQuery), RegexOption.IGNORE_CASE).findAll(commit.message)
                    matches.forEach { match ->
                        addStyle(SpanStyle(background = highlightColor, color = highlightTextColor), match.range.first, match.range.last + 1)
                    }
                }
            }
            Text(
                text = annotatedMessage,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val annotatedAuthor = buildAnnotatedString {
                    append(commit.authorName)
                    if (searchQuery.isNotBlank()) {
                        val matches = Regex(Regex.escape(searchQuery), RegexOption.IGNORE_CASE).findAll(commit.authorName)
                        matches.forEach { match ->
                            addStyle(SpanStyle(background = highlightColor, color = highlightTextColor), match.range.first, match.range.last + 1)
                        }
                    }
                }
                Text(
                    text = annotatedAuthor,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "·",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = commit.date,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(4.dp)
            ) {
                val shortSha = commit.sha.take(7)
                val annotatedSha = buildAnnotatedString {
                    append(shortSha)
                    if (searchQuery.isNotBlank()) {
                        val matches = Regex(Regex.escape(searchQuery), RegexOption.IGNORE_CASE).findAll(shortSha)
                        matches.forEach { match ->
                            addStyle(SpanStyle(background = highlightColor, color = highlightTextColor), match.range.first, match.range.last + 1)
                        }
                    }
                }
                Text(
                    text = annotatedSha,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        Spacer(Modifier.width(4.dp))

        if (commit.authorAvatarUrl != null) {
            AsyncImage(
                model = commit.authorAvatarUrl,
                contentDescription = commit.authorName,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = commit.authorName.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
        }
    }
}

// --- Cache Utils ---

private fun saveReleasesToCache(context: Context, json: String) {
    try {
        context.openFileOutput("releases_cache_v2.json", Context.MODE_PRIVATE).use { it.write(json.toByteArray()) }
        context.getSharedPreferences("changelog_prefs", Context.MODE_PRIVATE).edit().putLong("releases_cache_time_v2", System.currentTimeMillis()).apply()
    } catch (e: Exception) { Log.e("ChangelogCache", "Error saving releases cache", e) }
}

private fun loadReleasesFromCache(context: Context, ignoreExpiry: Boolean = false): String? {
    val prefs = context.getSharedPreferences("changelog_prefs", Context.MODE_PRIVATE)
    val time = prefs.getLong("releases_cache_time_v2", 0)
    if (!ignoreExpiry && System.currentTimeMillis() - time > 3600_000) return null // 1 hour expiration
    return try {
        val file = File(context.filesDir, "releases_cache_v2.json")
        if (!file.exists()) return null
        context.openFileInput("releases_cache_v2.json").use { it.bufferedReader().readText() }
    } catch (e: Exception) { null }
}

private fun saveCommitsToCache(context: Context, json: String) {
    try {
        context.openFileOutput("commits_cache.json", Context.MODE_PRIVATE).use { it.write(json.toByteArray()) }
        context.getSharedPreferences("changelog_prefs", Context.MODE_PRIVATE).edit().putLong("commits_cache_time", System.currentTimeMillis()).apply()
    } catch (e: Exception) { Log.e("ChangelogCache", "Error saving commits cache", e) }
}

private fun loadCommitsFromCache(context: Context, ignoreExpiry: Boolean = false): String? {
    val prefs = context.getSharedPreferences("changelog_prefs", Context.MODE_PRIVATE)
    val time = prefs.getLong("commits_cache_time", 0)
    if (!ignoreExpiry && System.currentTimeMillis() - time > 3600_000) return null // 1 hour expiration
    return try {
        val file = File(context.filesDir, "commits_cache.json")
        if (!file.exists()) return null
        context.openFileInput("commits_cache.json").use { it.bufferedReader().readText() }
    } catch (e: Exception) { null }
}

private fun cleanupOldChangelogCache(context: Context, currentVersionTag: String) {
    try {
        context.filesDir.listFiles { file -> file.name.startsWith("changelog_cache_") && file.name.endsWith(".json") }?.forEach { file ->
            if (file.name.startsWith("changelog_cache_${currentVersionTag}_") || file.name == "changelog_cache_${currentVersionTag}.json") {
                file.delete()
            }
        }
    } catch (e: Exception) { Log.e("ChangelogCache", "Error cleaning up cache", e) }
}

private fun parseSectionsFromArray(sectionsArray: JSONArray?): List<ChangelogSection> {
    val sections = mutableListOf<ChangelogSection>()
    if (sectionsArray != null) {
        for (i in 0 until sectionsArray.length()) {
            val sectionObj = sectionsArray.optJSONObject(i)
            if (sectionObj != null) {
                val title = sectionObj.optString("title", "")
                val itemsArray = sectionObj.optJSONArray("items")
                val items = mutableListOf<String>()
                if (itemsArray != null) {
                    for (j in 0 until itemsArray.length()) {
                        items.add(itemsArray.getString(j))
                    }
                }
                if (title.isNotBlank() || items.isNotEmpty()) {
                    sections.add(ChangelogSection(title, items))
                }
            } else {
                val item = sectionsArray.optString(i, "")
                if (item.isNotBlank()) {
                    if (sections.isEmpty() || sections[0].title.isNotBlank()) {
                        sections.add(0, ChangelogSection("", mutableListOf()))
                    }
                    (sections[0].items as MutableList<String>).add(item)
                }
            }
        }
    }
    return sections
}

private fun saveChangelogToCache(
    context: Context, 
    versionTag: String, 
    langSuffix: String,
    data: CachedChangelogData
) {
    try {
        val cacheData = JSONObject().apply {
            val sectionsArray = JSONArray()
            data.sections.forEach { section ->
                val sectionObj = JSONObject().apply {
                    put("title", section.title)
                    val itemsArray = JSONArray()
                    section.items.forEach { itemsArray.put(it) }
                    put("items", itemsArray)
                }
                sectionsArray.put(sectionObj)
            }
            put("sections", sectionsArray)
            put("image", data.image ?: "")
            put("description", data.description ?: "")
            put("warning", data.warning ?: "")
            put("isTranslated", data.isTranslated)
            put("isNativeLanguage", data.isNativeLanguage)

            if (data.originalSections != null) {
                val origArray = JSONArray()
                data.originalSections.forEach { section ->
                    val sectionObj = JSONObject().apply {
                        put("title", section.title)
                        val itemsArray = JSONArray()
                        section.items.forEach { itemsArray.put(it) }
                        put("items", itemsArray)
                    }
                    origArray.put(sectionObj)
                }
                put("originalSections", origArray)
                put("originalDescription", data.originalDescription ?: "")
                put("originalWarning", data.originalWarning ?: "")
            }
        }
        val fileName = "changelog_cache_${versionTag}_${langSuffix}.json"
        context.openFileOutput(fileName, Context.MODE_PRIVATE).use { it.write(cacheData.toString().toByteArray()) }
    } catch (e: Exception) { Log.e("ChangelogCache", "Error saving cache", e) }
}

private fun loadChangelogFromCache(
    context: Context, 
    versionTag: String, 
    langSuffix: String
): CachedChangelogData? {
    return try {
        val fileName = "changelog_cache_${versionTag}_${langSuffix}.json"
        val cacheFile = File(context.filesDir, fileName)
        if (!cacheFile.exists()) return null
        val cacheData = JSONObject(context.openFileInput(fileName).use { it.bufferedReader().readText() })

        val sectionsArray = cacheData.optJSONArray("sections")
        val sections = parseSectionsFromArray(sectionsArray)

        val origSectionsArray = cacheData.optJSONArray("originalSections")
        val origSections = if (origSectionsArray != null) parseSectionsFromArray(origSectionsArray) else null

        val isTranslated = cacheData.optBoolean("isTranslated", false)
        val isNative = cacheData.optBoolean("isNativeLanguage", false)

        val desc = cacheData.optString("description", null).takeIf { !it.isNullOrBlank() }
        val origDesc = cacheData.optString("originalDescription", null).takeIf { !it.isNullOrBlank() }
        val warning = cacheData.optString("warning", null).takeIf { !it.isNullOrBlank() }
        val origWarning = cacheData.optString("originalWarning", null).takeIf { !it.isNullOrBlank() }

        CachedChangelogData(
            sections = sections,
            image = cacheData.optString("image", null).takeIf { !it.isNullOrBlank() },
            description = desc,
            warning = warning,
            isTranslated = isTranslated,
            isNativeLanguage = isNative,
            originalSections = origSections,
            originalDescription = origDesc,
            originalWarning = origWarning,
            translatedSections = if (isTranslated) sections else null,
            translatedDescription = if (isTranslated) desc else null,
            translatedWarning = if (isTranslated) warning else null
        )
    } catch (e: Exception) { null }
}

fun String.extractUrls(): List<Pair<IntRange, String>> {
    val urlRegex = "(?i)\\b((?:https?://|www\\d{0,3}[.]|[a-z0-9.\\-]+[.][a-z]{2,4}/)(?:[^\\s()<>]+|\\(([^\\s()<>]+|(\\([^\\s()<>]+\\)))*\\))+(?:\\(([^\\s()<>]+|(\\([^\\s()<>]+\\)))*\\)|[^\\s`!()\\[\\]{};:'\".,<>?«»“”‘’]))".toRegex()
    return urlRegex.findAll(this).map { it.range to it.value }.toList()
}

internal fun isChangelogVideoUrl(url: String): Boolean {
    val cleanPath = url.trim().substringBefore('?').substringBefore('#').lowercase()
    return cleanPath.endsWith(".mp4") ||
        cleanPath.endsWith(".m3u8") ||
        cleanPath.endsWith(".webm") ||
        cleanPath.endsWith(".mov") ||
        cleanPath.endsWith(".mkv")
}

internal suspend fun fetchReleaseChangelog(
    context: Context,
    versionTag: String,
): CachedChangelogData? = withContext(Dispatchers.IO) {
    val cleanTag = versionTag.trim()
    if (cleanTag.isBlank()) return@withContext null

    val targetLang = getEffectiveLanguage(context)
    val normalizedLang = TranslationHelper.normalizeTargetLanguage(targetLang)
    val isEnglish = normalizedLang.startsWith("en", ignoreCase = true)
    val langCacheKey = if (isEnglish) "en" else normalizedLang

    val tagCandidates = buildList {
        add(cleanTag)
        if (cleanTag.startsWith("v", ignoreCase = true)) {
            add(cleanTag.drop(1))
        } else {
            add("v$cleanTag")
        }
    }.filter { it.isNotBlank() }.distinct()

    for (tag in tagCandidates) {
        val cached = loadChangelogFromCache(context, tag, langCacheKey)
        if (cached != null && (cached.sections.isNotEmpty() || !cached.image.isNullOrBlank() || !cached.description.isNullOrBlank() || !cached.warning.isNullOrBlank())) {
            return@withContext cached
        }
    }

    val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    val fileCandidates = buildList {
        if (!isEnglish) {
            addAll(getLocalizedChangelogCandidates(context))
        }
        add("changelog.json")
    }.distinct()

    for (tag in tagCandidates) {
        for (fileName in fileCandidates) {
            val url = "https://github.com/cgens67/AvidTune/releases/download/$tag/$fileName"
            val result = runCatching {
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36")
                    .build()
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@use null
                    val body = response.body?.string()?.takeIf { it.isNotBlank() } ?: return@use null
                    val (sections, meta) = parseChangelogJson(body)
                    if (sections.isNotEmpty() || !meta.first.isNullOrBlank() || !meta.second.isNullOrBlank() || !meta.third.isNullOrBlank()) {
                        val isNative = fileName != "changelog.json" && !isEnglish
                        val parsed = CachedChangelogData(
                            sections = sections,
                            image = meta.first,
                            description = meta.second,
                            warning = meta.third,
                            isTranslated = false,
                            isNativeLanguage = isNative,
                            originalSections = sections,
                            originalDescription = meta.second,
                            originalWarning = meta.third,
                        )
                        saveChangelogToCache(context, tag, langCacheKey, parsed)
                        parsed
                    } else {
                        null
                    }
                }
            }.getOrNull()
            if (result != null) {
                return@withContext result
            }
        }
    }

    null
}

internal suspend fun fetchReleasePreviewMedia(
    context: Context,
    versionTag: String,
): Pair<String?, String?> {
    val data = fetchReleaseChangelog(context, versionTag) ?: return null to null
    return data.image to data.description
}

@Composable
internal fun ChangelogMediaPreview(
    mediaUrl: String,
    modifier: Modifier = Modifier,
    maxHeight: Dp = Dp.Unspecified,
) {
    val trimmed = mediaUrl.trim()
    if (trimmed.isBlank()) return

    if (isChangelogVideoUrl(trimmed)) {
        ChangelogVideoBanner(
            videoUrl = trimmed,
            modifier = modifier,
            maxHeight = maxHeight,
        )
    } else {
        AsyncImage(
            model = trimmed,
            contentDescription = null,
            modifier = modifier
                .fillMaxWidth()
                .then(if (maxHeight != Dp.Unspecified) Modifier.heightIn(max = maxHeight) else Modifier)
                .clipToBounds(),
            contentScale = if (maxHeight != Dp.Unspecified) ContentScale.Fit else ContentScale.FillWidth,
        )
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
private fun ChangelogVideoBanner(
    videoUrl: String,
    modifier: Modifier = Modifier,
    maxHeight: Dp = Dp.Unspecified,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isLifecycleStarted by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> isLifecycleStarted = true
                Lifecycle.Event.ON_STOP -> isLifecycleStarted = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    var isVideoReady by remember(videoUrl) { mutableStateOf(false) }
    var hasError by remember(videoUrl) { mutableStateOf(false) }
    var videoAspect by remember(videoUrl) { mutableFloatStateOf(0f) }

    if (hasError) {
        return
    }

    val exoPlayer = remember(context) {
        val httpFactory = OkHttpDataSource.Factory(AnimatedArtworkHelper.mediaOkHttpClient)
        val upstreamFactory = DefaultDataSource.Factory(context, httpFactory)
        val cacheFactory = runCatching {
            CacheDataSource.Factory()
                .setCache(AnimatedArtworkHelper.getOrCreateDiskCache(context))
                .setUpstreamDataSourceFactory(upstreamFactory)
                .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
        }.getOrDefault(upstreamFactory)

        val mediaSourceFactory = DefaultMediaSourceFactory(cacheFactory)

        val trackSelector = DefaultTrackSelector(context).apply {
            setParameters(
                buildUponParameters()
                    .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                    .setTrackTypeDisabled(C.TRACK_TYPE_METADATA, true)
                    .setMaxVideoSize(1920, 1080)
                    .setForceHighestSupportedBitrate(true)
            )
        }

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(2000, 8000, 500, 1500)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        ExoPlayer.Builder(context)
            .setMediaSourceFactory(mediaSourceFactory)
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .setWakeMode(C.WAKE_MODE_NONE)
            .setHandleAudioBecomingNoisy(false)
            .build()
            .apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(C.USAGE_MEDIA)
                        .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                        .build(),
                    false,
                )
                volume = 0f
                repeatMode = Player.REPEAT_MODE_ONE
                videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT
            }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                val vs = exoPlayer.videoSize
                val w = vs.width * vs.pixelWidthHeightRatio
                if (w > 0f && vs.height > 0) {
                    videoAspect = (w / vs.height).coerceIn(0.4f, 3f)
                }
                isVideoReady = true
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                val w = videoSize.width * videoSize.pixelWidthHeightRatio
                if (w > 0f && videoSize.height > 0) {
                    videoAspect = (w / videoSize.height).coerceIn(0.4f, 3f)
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                hasError = true
                isVideoReady = false
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    LaunchedEffect(exoPlayer, videoUrl) {
        try {
            val cleanPath = videoUrl.substringBefore('?').substringBefore('#')
            val mimeType = when {
                cleanPath.endsWith(".m3u8", ignoreCase = true) -> MimeTypes.APPLICATION_M3U8
                cleanPath.endsWith(".mp4", ignoreCase = true) -> MimeTypes.VIDEO_MP4
                else -> null
            }
            val mediaItem = MediaItem.Builder()
                .setUri(videoUrl)
                .apply {
                    if (mimeType != null) setMimeType(mimeType)
                }
                .build()

            exoPlayer.stop()
            isVideoReady = false
            hasError = false
            videoAspect = 0f
            exoPlayer.setMediaItem(mediaItem)
            exoPlayer.prepare()
            exoPlayer.playWhenReady = isLifecycleStarted
        } catch (_: Exception) {
            hasError = true
        }
    }

    LaunchedEffect(exoPlayer, isLifecycleStarted) {
        exoPlayer.playWhenReady = isLifecycleStarted
    }

    val effectiveAspect = if (videoAspect > 0f) videoAspect else (16f / 9f)
    val videoAlpha by animateFloatAsState(
        targetValue = if (isVideoReady) 1f else 0f,
        animationSpec = tween(durationMillis = 350),
        label = "changelogVideoAlpha",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (maxHeight != Dp.Unspecified) Modifier.heightIn(max = maxHeight) else Modifier)
            .aspectRatio(effectiveAspect)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .clipToBounds(),
        contentAlignment = Alignment.Center,
    ) {
        if (!isVideoReady) {
            CircularWavyProgressIndicator(
                modifier = Modifier.size(32.dp),
            )
        }
        AndroidView(
            factory = { viewContext ->
                TextureView(viewContext).apply {
                    layoutParams = ViewGroup.LayoutParams(MATCH_PARENT, MATCH_PARENT)
                    isOpaque = false
                    alpha = 0f
                    exoPlayer.setVideoTextureView(this)
                }
            },
            update = { textureView ->
                if (textureView.alpha != videoAlpha) {
                    textureView.alpha = videoAlpha
                }
            },
            onRelease = { textureView ->
                exoPlayer.clearVideoTextureView(textureView)
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}