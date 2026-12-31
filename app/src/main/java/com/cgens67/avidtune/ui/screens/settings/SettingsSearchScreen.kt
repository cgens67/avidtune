@file:OptIn(
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalMaterial3Api::class,
)

package com.cgens67.avidtune.ui.screens.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.cgens67.avidtune.R
import com.cgens67.avidtune.ui.component.IconButton
import com.cgens67.avidtune.ui.component.TopSearch

class SettingsSearchHistoryState(
    context: Context,
) {
    private val prefs = context.getSharedPreferences("settings_search_history", Context.MODE_PRIVATE)

    var history by mutableStateOf(
        prefs.getStringSet("history", emptySet())?.toList() ?: emptyList()
    )
        private set

    fun saveSearch(query: String) {
        if (query.isBlank()) return
        val newHistory = (listOf(query) + history).distinct().take(10)
        history = newHistory
        prefs.edit().putStringSet("history", newHistory.toSet()).apply()
    }

    fun clearHistory() {
        history = emptyList()
        prefs.edit().putStringSet("history", emptySet()).apply()
    }

    fun removeItem(query: String) {
        val newHistory = history.filter { it != query }
        history = newHistory
        prefs.edit().putStringSet("history", newHistory.toSet()).apply()
    }
}

@Composable
fun rememberSettingsSearchHistoryState(): SettingsSearchHistoryState {
    val context = LocalContext.current
    return remember(context) { SettingsSearchHistoryState(context) }
}

@Composable
fun SettingsSearchScreen(
    query: TextFieldValue,
    onQueryChange: (TextFieldValue) -> Unit,
    onActivateSearch: () -> Unit,
    onResetSearch: () -> Unit,
    onBackToMain: () -> Unit,
    showSearchBar: Boolean,
    focusRequester: FocusRequester,
    baseContentState: SettingsContentState,
    quickActions: List<SettingsQuickAction>,
    integrations: List<SettingsIntegrationAction>,
    groups: List<SettingsGroup>,
    navController: NavController,
    isDownloadHappening: Boolean,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val historyState = rememberSettingsSearchHistoryState()

    val queryText = query.text.trim()
    val internalItems = buildInternalItems(
        navController = navController,
        resetSearch = {
            if (queryText.isNotBlank()) {
                historyState.saveSearch(queryText)
            }
            onResetSearch()
        },
        isDownloadHappening = isDownloadHappening,
    )

    val searchResultsTitle = stringResource(R.string.search_results)
    val filteredQuickActions = if (queryText.isBlank()) emptyList() else filterQuickActions(quickActions, queryText)
    val filteredIntegrations = if (queryText.isBlank()) emptyList() else filterIntegrations(integrations, queryText)
    val filteredGroups = if (queryText.isBlank()) emptyList() else filterSettingsGroups(groups, queryText, searchResultsTitle)
    val filteredInternalItems = if (queryText.isBlank()) emptyList() else filterInternalItems(internalItems, queryText)

    val hasSearchResults by remember(
        filteredQuickActions,
        filteredGroups,
        filteredIntegrations,
        filteredInternalItems,
    ) {
        derivedStateOf {
            filteredQuickActions.isNotEmpty() ||
                filteredGroups.isNotEmpty() ||
                filteredIntegrations.isNotEmpty() ||
                filteredInternalItems.isNotEmpty()
        }
    }

    val internalGroup = if (filteredInternalItems.isNotEmpty()) {
        SettingsGroup(
            title = stringResource(R.string.internal_settings),
            items = filteredInternalItems,
        )
    } else null

    val searchState = baseContentState.copy(
        isSearchActive = true,
        searchQuery = queryText,
        searchHistory = historyState.history,
        hasSearchResults = hasSearchResults,
        quickActions = filteredQuickActions,
        integrations = filteredIntegrations,
        groups = filteredGroups,
        internalGroup = internalGroup,
        onSearchHistoryItemClick = { clickedQuery ->
            onQueryChange(TextFieldValue(clickedQuery))
            focusManager.clearFocus()
            historyState.saveSearch(clickedQuery)
        },
        onRemoveSearchHistoryItem = { item -> historyState.removeItem(item) },
        onClearSearchHistory = { historyState.clearHistory() },
    )

    TopSearch(
        query = query,
        onQueryChange = onQueryChange,
        onSearch = {
            focusManager.clearFocus()
            historyState.saveSearch(query.text.trim())
        },
        active = showSearchBar,
        onActiveChange = { active ->
            if (active) {
                onActivateSearch()
            } else {
                onResetSearch()
            }
        },
        placeholder = { Text(text = stringResource(R.string.search)) },
        leadingIcon = {
            IconButton(
                onClick = onResetSearch,
                onLongClick = {
                    if (queryText.isBlank()) {
                        onBackToMain()
                    }
                },
            ) {
                Icon(
                    painterResource(R.drawable.arrow_back),
                    contentDescription = null,
                )
            }
        },
        trailingIcon = {
            Row {
                if (query.text.isNotBlank()) {
                    IconButton(
                        onClick = { onQueryChange(TextFieldValue()) },
                        onLongClick = {},
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.close),
                            contentDescription = null,
                        )
                    }
                }
            }
        },
        focusRequester = focusRequester,
        modifier = modifier,
    ) {
        AdaptiveSettingsLayout(
            state = searchState,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

// --- SEARCH & FILTER LOGIC ---

fun filterQuickActions(
    actions: List<SettingsQuickAction>,
    query: String,
): List<SettingsQuickAction> {
    if (query.isBlank()) return emptyList()
    return actions.filter { it.label.contains(query, ignoreCase = true) }
}

fun filterSettingsGroups(
    groups: List<SettingsGroup>,
    query: String,
    searchResultsTitle: String,
): List<SettingsGroup> {
    if (query.isBlank()) return emptyList()
    val allMatchedItems = groups.flatMap { it.items }.filter { matchesQuery(it, query) }
        .sortedBy { it.title.indexOf(query, ignoreCase = true).let { idx -> if (idx < 0) 1000 else idx } }

    if (allMatchedItems.isEmpty()) return emptyList()

    return listOf(SettingsGroup(title = searchResultsTitle, items = allMatchedItems))
}

fun matchesQuery(
    item: SettingsItem,
    query: String,
): Boolean {
    if (item.title.contains(query, ignoreCase = true)) return true
    if (item.subtitle?.contains(query, ignoreCase = true) == true) return true
    if (item.badge?.contains(query, ignoreCase = true) == true) return true
    return item.keywords.any { keyword ->
        keyword.contains(query, ignoreCase = true) ||
            query.contains(keyword, ignoreCase = true)
    }
}

fun filterInternalItems(
    items: List<SettingsItem>,
    query: String,
): List<SettingsItem> {
    if (query.isBlank()) return emptyList()
    return items.filter { matchesQuery(it, query) }
}

fun filterIntegrations(
    integrations: List<SettingsIntegrationAction>,
    query: String,
): List<SettingsIntegrationAction> {
    if (query.isBlank()) return emptyList()
    return integrations.filter { it.label.contains(query, ignoreCase = true) }
}

// --- SEARCH UI SECTIONS ---

internal fun LazyListScope.SearchHistorySection(state: SettingsContentState, pad: Dp) {
    if (state.searchHistory.isNotEmpty()) {
        item(key = "search_history_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = pad, vertical = 8.dp)
                    .animateItem(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.search_history),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                TextButton(onClick = state.onClearSearchHistory) {
                    Text(stringResource(R.string.clear_search_history))
                }
            }
        }
        items(state.searchHistory, key = { "history_$it" }) { historyItem ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = pad, vertical = 4.dp)
                    .animateItem()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { state.onSearchHistoryItemClick(historyItem) },
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(R.drawable.history),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = historyItem,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { state.onRemoveSearchHistoryItem(historyItem) },
                        onLongClick = {},
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.close),
                            contentDescription = stringResource(R.string.delete),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
        item(key = "search_history_spacer") {
            Spacer(modifier = Modifier.height(16.dp).animateItem())
        }
    }
}

@Composable
fun SettingsSearchEmpty(
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(SettingsDimensions.GroupCardCornerRadius),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.search),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp),
                )
            }

            Text(
                text = stringResource(R.string.no_results_found),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Text(
                text = stringResource(R.string.try_different_search_term),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// --- SEARCHABLE INTERNAL ITEMS ---

@Composable
private fun buildInternalItems(
    navController: NavController,
    resetSearch: () -> Unit,
    isDownloadHappening: Boolean = false,
): List<SettingsItem> {
    val context = LocalContext.current
    fun navigateHighlighted(route: String, highlightKey: String) {
        resetSearch()
        navController.navigate("$route?highlight=$highlightKey")
    }

    return listOf(
        // Account
        SettingsItem(
            icon = painterResource(R.drawable.person),
            title = stringResource(R.string.login),
            keywords = listOf("account", "login", "google", "sign in"),
            onClick = { navigateHighlighted("settings/account", "google_login") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.token),
            title = stringResource(R.string.advanced_login),
            keywords = listOf("advanced", "login", "token", "cookie"),
            onClick = { navigateHighlighted("settings/account", "advanced_login") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.person),
            title = stringResource(R.string.use_login_for_browse),
            keywords = listOf("use", "login", "browse", "account"),
            onClick = { navigateHighlighted("settings/account", "use_login_for_browse") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.cached),
            title = stringResource(R.string.ytm_sync),
            keywords = listOf("youtube", "music", "sync", "ytm", "playlists"),
            onClick = { navigateHighlighted("settings/account", "ytm_sync") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.discord),
            title = stringResource(R.string.discord_integration),
            keywords = listOf("discord", "integration", "rpc"),
            onClick = { navigateHighlighted("settings/integrations", "discord_integration") }
        ),

        // Appearance
        SettingsItem(
            icon = painterResource(R.drawable.palette),
            title = stringResource(R.string.enable_dynamic_theme),
            keywords = listOf("dynamic", "theme", "color", "material you"),
            onClick = { navigateHighlighted("settings/appearance", "dynamic_theme") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.palette),
            title = stringResource(R.string.color_palette),
            keywords = listOf("color", "palette", "custom theme"),
            onClick = { resetSearch(); navController.navigate("settings/appearance/palette") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.dark_mode),
            title = stringResource(R.string.dark_theme),
            keywords = listOf("dark", "light", "theme", "mode", "amoled"),
            onClick = { navigateHighlighted("settings/appearance", "dark_theme") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.contrast),
            title = stringResource(R.string.pure_black),
            keywords = listOf("pitch", "black", "amoled", "oled", "dark"),
            onClick = { navigateHighlighted("settings/appearance", "pure_black") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.text_fields),
            title = stringResource(R.string.app_font),
            keywords = listOf("font", "system", "text", "typeface", "sf pro", "google sans", "space grotesk"),
            onClick = { navigateHighlighted("settings/appearance", "app_font") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.format_align_left),
            title = stringResource(R.string.app_text_size),
            keywords = listOf("text", "size", "large", "small", "font"),
            onClick = { navigateHighlighted("settings/appearance", "app_text_size") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.language),
            title = stringResource(R.string.app_language),
            keywords = listOf("app", "language", "locale", "translation"),
            onClick = { navigateHighlighted("settings/appearance", "app_language") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.play),
            title = stringResource(R.string.player_design),
            keywords = listOf("player", "design", "version", "classic", "modern", "expressive", "v1", "v2", "v3"),
            onClick = { navigateHighlighted("settings/appearance", "player_design") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.gradient),
            title = stringResource(R.string.player_background_style),
            keywords = listOf("player", "background", "style", "blur", "gradient", "apple music", "immersive", "mesh"),
            onClick = { navigateHighlighted("settings/appearance", "player_background_style") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.play),
            title = stringResource(R.string.mini_player_style),
            keywords = listOf("mini", "player", "style", "apple", "modern", "default"),
            onClick = { navigateHighlighted("settings/appearance", "mini_player_style") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.line_curve),
            title = stringResource(R.string.shape_and_corners),
            keywords = listOf("thumbnail", "corner", "radius", "shape", "curve"),
            onClick = { navigateHighlighted("settings/appearance", "shape_and_corners") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.palette),
            title = stringResource(R.string.player_buttons_style),
            keywords = listOf("player", "buttons", "style", "primary", "tertiary"),
            onClick = { navigateHighlighted("settings/appearance", "player_buttons_style") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.sliders),
            title = stringResource(R.string.player_slider_style),
            keywords = listOf("player", "slider", "style", "squiggly", "slim", "expanding"),
            onClick = { navigateHighlighted("settings/appearance", "player_slider_style") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.swipe),
            title = stringResource(R.string.enable_swipe_thumbnail),
            keywords = listOf("swipe", "thumbnail", "gesture"),
            onClick = { navigateHighlighted("settings/appearance", "enable_swipe_thumbnail") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.format_align_center),
            title = stringResource(R.string.player_text_alignment),
            keywords = listOf("player", "text", "alignment", "center", "sided"),
            onClick = { navigateHighlighted("settings/appearance", "player_text_alignment") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.format_align_center),
            title = stringResource(R.string.lyrics_text_position),
            keywords = listOf("lyrics", "text", "position", "alignment"),
            onClick = { navigateHighlighted("settings/lyrics", "lyrics_text_position") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.touch_app),
            title = stringResource(R.string.lyrics_click_change),
            keywords = listOf("lyrics", "click", "change", "seek"),
            onClick = { navigateHighlighted("settings/lyrics", "lyrics_click_change") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.translate),
            title = stringResource(R.string.show_lyrics_translate_prompt),
            keywords = listOf("lyrics", "prompt", "translate", "chinese", "simplified", "traditional"),
            onClick = { navigateHighlighted("settings/lyrics", "show_lyrics_translate_prompt") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.ic_instrumental_indicator),
            title = stringResource(R.string.enable_instrumental_indicator),
            keywords = listOf("lyrics", "instrumental", "indicator", "gap", "break", "pause", "dots"),
            onClick = { navigateHighlighted("settings/lyrics", "enable_instrumental_indicator") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.ic_instrumental_delay),
            title = stringResource(R.string.instrumental_indicator_delay),
            keywords = listOf("lyrics", "instrumental", "indicator", "delay", "time", "seconds", "gap"),
            onClick = { navigateHighlighted("settings/lyrics", "instrumental_indicator_delay") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.artist),
            title = stringResource(R.string.turn_on_artist_canvas),
            keywords = listOf("artist", "canvas", "video", "background"),
            onClick = { navigateHighlighted("settings/appearance", "artist_canvas") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.ic_motion_canvas),
            title = stringResource(R.string.artist_canvas_providers),
            keywords = listOf("artist", "canvas", "provider", "providers", "avidcanvas", "apple", "music"),
            onClick = { navigateHighlighted("settings/appearance", "artist_canvas_providers") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.ic_avidcanvas),
            title = stringResource(R.string.enable_avidcanvas_artist_canvas),
            keywords = listOf("avidcanvas", "artist", "canvas", "video", "background"),
            onClick = { navigateHighlighted("settings/appearance", "avidcanvas") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.ic_motion_canvas),
            title = stringResource(R.string.enable_apple_music_artist_canvas),
            keywords = listOf("apple", "music", "artist", "canvas", "video", "background"),
            onClick = { navigateHighlighted("settings/appearance", "apple_music_canvas") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.list),
            title = stringResource(R.string.artist_canvas_provider_priority),
            keywords = listOf("artist", "canvas", "provider", "priority", "order"),
            onClick = { navigateHighlighted("settings/appearance", "artist_canvas_priority") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.slow_motion_video),
            title = stringResource(R.string.enable_animated_artwork),
            keywords = listOf("animated", "artwork", "cover", "album", "video", "loop", "avidtune"),
            onClick = { navigateHighlighted("settings/appearance", "animated_artwork") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.delete),
            title = stringResource(R.string.clear_animated_artwork_cache),
            keywords = listOf("clear", "delete", "animated", "artwork", "cache", "cover"),
            onClick = { navigateHighlighted("settings/appearance", "clear_animated_artwork_cache") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.nav_bar),
            title = stringResource(R.string.default_open_tab),
            keywords = listOf("default", "open", "tab", "home", "explore", "library"),
            onClick = { navigateHighlighted("settings/appearance", "default_open_tab") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.tab),
            title = stringResource(R.string.default_lib_chips),
            keywords = listOf("default", "library", "chips", "filter"),
            onClick = { navigateHighlighted("settings/appearance", "default_lib_chips") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.nav_bar),
            title = stringResource(R.string.slim_navbar),
            keywords = listOf("slim", "navbar", "navigation", "bar"),
            onClick = { navigateHighlighted("settings/appearance", "slim_navbar") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.fullscreen),
            title = stringResource(R.string.hide_system_bars),
            keywords = listOf("hide", "system", "bars", "status", "navigation", "fullscreen", "immersive", "edge"),
            onClick = { navigateHighlighted("settings/appearance", "hide_system_bars") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.grid_view),
            title = stringResource(R.string.grid_cell_size),
            keywords = listOf("grid", "cell", "size", "large", "small"),
            onClick = { navigateHighlighted("settings/appearance", "grid_cell_size") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.person),
            title = stringResource(R.string.avatar_selection),
            keywords = listOf("avatar", "profile", "picture", "dicebear", "custom"),
            onClick = { navigateHighlighted("settings/appearance", "avatar_selection") }
        ),

        // Player & Audio
        SettingsItem(
            icon = painterResource(R.drawable.graphic_eq),
            title = stringResource(R.string.audio_quality),
            keywords = listOf("audio", "quality", "high", "low", "auto"),
            onClick = { navigateHighlighted("settings/player", "audio_quality") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.music_note),
            title = stringResource(R.string.enable_jiosaavn),
            keywords = listOf("jiosaavn", "saavn", "320kbps", "160kbps", "96kbps", "quality", "streaming"),
            onClick = { navigateHighlighted("settings/player", "enable_jiosaavn") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.tune),
            title = stringResource(R.string.jiosaavn_audio_quality),
            keywords = listOf("jiosaavn", "saavn", "audio", "quality", "320kbps", "160kbps", "96kbps"),
            onClick = { navigateHighlighted("settings/player", "jiosaavn_quality") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.play),
            title = stringResource(R.string.show_music_videos),
            keywords = listOf("music", "videos", "mv", "video", "player"),
            onClick = { navigateHighlighted("settings/player", "show_music_videos") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.equalizer),
            title = stringResource(R.string.equalizer),
            keywords = listOf("equalizer", "eq", "bass", "treble", "dolby", "dirac", "audio", "effects"),
            onClick = { resetSearch(); navController.navigate("settings/equalizer") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.list),
            title = stringResource(R.string.playback_fallback_priority),
            keywords = listOf("playback", "client", "priority", "fallback", "visionos", "web_remix", "tvhtml5", "stream"),
            onClick = { navigateHighlighted("settings/player", "playback_fallback_priority") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.touch_app),
            title = stringResource(R.string.double_tap_to_seek),
            keywords = listOf("double", "tap", "seek", "forward", "rewind"),
            onClick = { navigateHighlighted("settings/player", "double_tap_to_seek") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.ic_skip_silence),
            title = stringResource(R.string.skip_silence),
            keywords = listOf("skip", "silence", "audio"),
            onClick = { navigateHighlighted("settings/player", "skip_silence") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.block),
            title = stringResource(R.string.enable_sponsorblock),
            keywords = listOf("sponsor", "block", "skip", "sponsorblock"),
            onClick = { navigateHighlighted("settings/player", "enable_sponsorblock") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.tune),
            title = stringResource(R.string.sponsorblock_categories),
            keywords = listOf("sponsor", "block", "skip", "categories", "non-music", "self-promotion", "merch", "intro", "outro", "interaction", "sponsorblock"),
            onClick = { navigateHighlighted("settings/player", "sponsorblock_categories") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.repeat),
            title = stringResource(R.string.ab_loop_setting_title),
            keywords = listOf("a-b", "ab", "loop", "repeat", "section", "segment", "marker", "seek"),
            onClick = { navigateHighlighted("settings/player", "ab_loop") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.graphic_eq),
            title = stringResource(R.string.premium_audio_fading),
            keywords = listOf("premium", "audio", "fading", "fade"),
            onClick = { navigateHighlighted("settings/player", "premium_audio_fading") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.line_curve),
            title = stringResource(R.string.crossfade),
            keywords = listOf("crossfade", "fade", "transition", "blend", "gapless", "curve", "custom", "overlap", "mix"),
            onClick = { navigateHighlighted("settings/player", "crossfade") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.volume_up),
            title = stringResource(R.string.audio_normalization),
            keywords = listOf("audio", "normalization", "volume", "loudness"),
            onClick = { navigateHighlighted("settings/player", "audio_normalization") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.queue_music),
            title = stringResource(R.string.persistent_queue),
            keywords = listOf("persistent", "queue", "save", "restore"),
            onClick = { navigateHighlighted("settings/player", "persistent_queue") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.skip_next),
            title = stringResource(R.string.auto_skip_next_on_error),
            keywords = listOf("auto", "skip", "error", "next"),
            onClick = { navigateHighlighted("settings/player", "auto_skip_next_on_error") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.clear_all),
            title = stringResource(R.string.stop_music_on_task_clear),
            keywords = listOf("stop", "music", "task", "clear", "kill"),
            onClick = { navigateHighlighted("settings/player", "stop_music_on_task_clear") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.info),
            title = stringResource(R.string.show_nerd_stats),
            keywords = listOf("nerd", "stats", "info", "technical"),
            onClick = { navigateHighlighted("settings/player", "show_nerd_stats") }
        ),

        // Performance
        SettingsItem(
            icon = painterResource(R.drawable.play),
            title = stringResource(R.string.minimal_player_design),
            keywords = listOf("minimal", "player", "design", "performance"),
            onClick = { navigateHighlighted("settings/performance", "minimal_player_design") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.image),
            title = stringResource(R.string.cover_resolution),
            keywords = listOf("cover", "resolution", "quality", "performance"),
            onClick = { navigateHighlighted("settings/performance", "cover_resolution") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.image),
            title = stringResource(R.string.disable_blur_effects),
            keywords = listOf("disable", "blur", "effects", "performance"),
            onClick = { navigateHighlighted("settings/performance", "disable_blur_effects") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.auto_awesome),
            title = stringResource(R.string.disable_liquid_glass),
            keywords = listOf("disable", "liquid", "glass", "navigation", "bar", "effects", "performance"),
            onClick = { navigateHighlighted("settings/performance", "disable_liquid_glass") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.slow_motion_video),
            title = stringResource(R.string.animate_lyrics),
            keywords = listOf("animate", "lyrics", "smooth", "performance"),
            onClick = { navigateHighlighted("settings/lyrics", "animate_lyrics") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.playlist_add),
            title = stringResource(R.string.auto_load_more),
            keywords = listOf("auto", "load", "more", "queue", "network"),
            onClick = { navigateHighlighted("settings/performance", "auto_load_more") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.similar),
            title = stringResource(R.string.enable_similar_content),
            keywords = listOf("enable", "similar", "content", "recommendations"),
            onClick = { navigateHighlighted("settings/performance", "enable_similar_content") }
        ),

        // Content
        SettingsItem(
            icon = painterResource(R.drawable.language),
            title = stringResource(R.string.content_language),
            keywords = listOf("content", "language", "locale"),
            onClick = { navigateHighlighted("settings/content", "content_language") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.location_on),
            title = stringResource(R.string.content_country),
            keywords = listOf("content", "country", "region"),
            onClick = { navigateHighlighted("settings/content", "content_country") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.share),
            title = stringResource(R.string.share_song_as),
            keywords = listOf("share", "link", "format", "avidtune", "youtube music", "ask"),
            onClick = { navigateHighlighted("settings/content", "share_song_as") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.explicit),
            title = stringResource(R.string.hide_explicit),
            keywords = listOf("hide", "explicit", "content", "nsfw"),
            onClick = { navigateHighlighted("settings/content", "hide_explicit") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.play),
            title = stringResource(R.string.hide_music_videos),
            keywords = listOf("hide", "music", "videos", "omv"),
            onClick = { navigateHighlighted("settings/content", "hide_music_videos") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.notification_on),
            title = stringResource(R.string.notification),
            keywords = listOf("notification", "permission", "alert"),
            onClick = { navigateHighlighted("settings/content", "notification_permission") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.security),
            title = stringResource(R.string.enable_ai_content_filter),
            keywords = listOf("ai", "content", "filter", "moderate", "strict"),
            onClick = { navigateHighlighted("settings/content", "ai_filter") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.info),
            title = stringResource(R.string.include_moderate_confidence),
            keywords = listOf("ai", "content", "filter", "moderate", "confidence"),
            onClick = { navigateHighlighted("settings/content", "ai_filter_moderate") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.info),
            title = stringResource(R.string.descriptions_title),
            keywords = listOf("descriptions", "album", "artist", "bio", "summary"),
            onClick = { navigateHighlighted("settings/content", "descriptions") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.description),
            title = stringResource(R.string.description_providers),
            keywords = listOf("description", "descriptions", "provider", "providers", "sources", "aviddescriptions", "apple", "wikipedia", "youtube"),
            onClick = { navigateHighlighted("settings/content", "description_providers") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.info),
            title = stringResource(R.string.provider_avid_descriptions),
            keywords = listOf("aviddescriptions", "avid", "descriptions", "provider"),
            onClick = { navigateHighlighted("settings/content", "description_avid") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.info),
            title = stringResource(R.string.provider_apple_music),
            keywords = listOf("apple", "music", "descriptions", "provider"),
            onClick = { navigateHighlighted("settings/content", "description_apple") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.language),
            title = stringResource(R.string.provider_wikipedia),
            keywords = listOf("wikipedia", "descriptions", "provider", "bio"),
            onClick = { navigateHighlighted("settings/content", "description_wikipedia") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.play),
            title = stringResource(R.string.provider_youtube_music),
            keywords = listOf("youtube", "music", "descriptions", "provider"),
            onClick = { navigateHighlighted("settings/content", "description_ytm") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.list),
            title = stringResource(R.string.description_provider_priority),
            keywords = listOf("description", "descriptions", "provider", "priority", "order"),
            onClick = { navigateHighlighted("settings/content", "description_priority") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.wifi_proxy),
            title = stringResource(R.string.enable_proxy),
            keywords = listOf("proxy", "network", "connection"),
            onClick = { navigateHighlighted("settings/content", "enable_proxy") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.wifi_proxy),
            title = stringResource(R.string.proxy_type),
            keywords = listOf("proxy", "type", "network", "connection"),
            onClick = { navigateHighlighted("settings/content", "proxy_type") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.wifi_proxy),
            title = stringResource(R.string.proxy_url),
            keywords = listOf("proxy", "url", "network", "connection"),
            onClick = { navigateHighlighted("settings/content", "proxy_url") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.lyrics),
            title = stringResource(R.string.lyrics_providers),
            keywords = listOf("lyrics", "provider", "providers", "sources", "enable", "disable"),
            onClick = { navigateHighlighted("settings/lyrics", "lyrics_providers") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.lyrics),
            title = stringResource(R.string.enable_avid_lyrics),
            keywords = listOf("avidlyrics", "avid", "lyrics", "provider"),
            onClick = { navigateHighlighted("settings/lyrics", "lyrics_avid") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.lyrics),
            title = stringResource(R.string.enable_lyrics_plus),
            keywords = listOf("lyrics", "plus", "provider", "ttml"),
            onClick = { navigateHighlighted("settings/lyrics", "lyrics_plus") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.lyrics),
            title = stringResource(R.string.enable_better_lyrics),
            keywords = listOf("better", "lyrics", "provider", "ttml"),
            onClick = { navigateHighlighted("settings/lyrics", "lyrics_better") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.lyrics),
            title = stringResource(R.string.enable_simpmusic),
            keywords = listOf("simpmusic", "lyrics", "provider"),
            onClick = { navigateHighlighted("settings/lyrics", "lyrics_simpmusic") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.lyrics),
            title = stringResource(R.string.enable_paxsenix),
            keywords = listOf("paxsenix", "lyrics", "provider"),
            onClick = { navigateHighlighted("settings/lyrics", "lyrics_paxsenix") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.lyrics),
            title = stringResource(R.string.enable_binilyrics),
            keywords = listOf("binilyrics", "bini", "lyrics", "provider"),
            onClick = { navigateHighlighted("settings/lyrics", "lyrics_binilyrics") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.lyrics),
            title = stringResource(R.string.enable_lrc_red),
            keywords = listOf("lrcred", "lrc.red", "apple", "ttml", "isrc", "lyrics", "provider"),
            onClick = { navigateHighlighted("settings/lyrics", "lyrics_lrcred") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.lyrics),
            title = stringResource(R.string.enable_musixmatch),
            keywords = listOf("musixmatch", "richsync", "lyrics", "provider"),
            onClick = { navigateHighlighted("settings/lyrics", "lyrics_musixmatch") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.lyrics),
            title = stringResource(R.string.enable_lrclib),
            keywords = listOf("lrclib", "lyrics", "provider", "synced"),
            onClick = { navigateHighlighted("settings/lyrics", "lyrics_lrclib") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.lyrics),
            title = stringResource(R.string.enable_kugou),
            keywords = listOf("kugou", "lyrics", "provider"),
            onClick = { navigateHighlighted("settings/lyrics", "lyrics_kugou") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.lyrics),
            title = stringResource(R.string.enable_netease),
            keywords = listOf("netease", "cloud", "music", "lyrics", "provider"),
            onClick = { navigateHighlighted("settings/lyrics", "lyrics_netease") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.lyrics),
            title = stringResource(R.string.enable_unison),
            keywords = listOf("unison", "community", "lyrics", "provider"),
            onClick = { navigateHighlighted("settings/lyrics", "lyrics_unison") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.lyrics),
            title = stringResource(R.string.enable_genius),
            keywords = listOf("genius", "lyrics", "provider"),
            onClick = { navigateHighlighted("settings/lyrics", "lyrics_genius") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.list),
            title = stringResource(R.string.lyrics_provider_priority),
            keywords = listOf("lyrics", "provider", "priority", "order"),
            onClick = { navigateHighlighted("settings/lyrics", "lyrics_priority") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.auto_awesome),
            title = stringResource(R.string.romanization_enable),
            keywords = listOf("romanize", "romanization", "lyrics", "transliteration", "romaji", "pinyin"),
            onClick = { navigateHighlighted("settings/lyrics", "romanization_enable") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.text_fields),
            title = stringResource(R.string.romanization_cyrillic_per_line),
            keywords = listOf("romanize", "romanization", "cyrillic", "russian", "ukrainian", "lyrics"),
            onClick = { navigateHighlighted("settings/lyrics", "romanization_cyrillic") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.language),
            title = stringResource(R.string.romanization_languages),
            keywords = listOf("romanize", "romanization", "languages", "japanese", "korean", "chinese", "lyrics"),
            onClick = { navigateHighlighted("settings/lyrics", "romanization_languages") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.trending_up),
            title = stringResource(R.string.top_length),
            keywords = listOf("top", "length", "size", "playlist"),
            onClick = { navigateHighlighted("settings/content", "top_length") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.home_outlined),
            title = stringResource(R.string.set_quick_picks),
            keywords = listOf("quick", "picks", "home", "last listened"),
            onClick = { navigateHighlighted("settings/content", "quick_picks") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.history),
            title = stringResource(R.string.history_duration),
            keywords = listOf("history", "duration", "scrobble", "time"),
            onClick = { navigateHighlighted("settings/content", "history_duration") }
        ),

        // Storage
        SettingsItem(
            icon = painterResource(R.drawable.download),
            title = stringResource(R.string.downloaded_songs),
            keywords = listOf("downloaded", "songs", "storage", "clear"),
            onClick = { navigateHighlighted("settings/storage", "downloaded_songs") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.music_note),
            title = stringResource(R.string.song_cache),
            keywords = listOf("song", "cache", "storage", "clear"),
            onClick = { navigateHighlighted("settings/storage", "song_cache") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.slow_motion_video),
            title = stringResource(R.string.animated_artwork_cache),
            keywords = listOf("animated", "artwork", "cache", "storage", "clear", "delete", "cover"),
            onClick = { navigateHighlighted("settings/storage", "animated_artwork_cache") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.image),
            title = stringResource(R.string.image_cache),
            keywords = listOf("image", "cache", "storage", "clear"),
            onClick = { navigateHighlighted("settings/storage", "image_cache") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.storage),
            title = stringResource(R.string.max_cache_size),
            keywords = listOf("max", "cache", "size", "limit", "storage", "unlimited"),
            onClick = { navigateHighlighted("settings/storage", "max_cache_size") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.update),
            title = stringResource(R.string.update_files),
            keywords = listOf("update", "files", "apk", "storage", "clear", "downloads"),
            onClick = { navigateHighlighted("settings/storage", "update_files") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.download),
            title = stringResource(R.string.ongoing_downloads),
            showUpdateIndicator = isDownloadHappening,
            keywords = listOf("ongoing", "downloads", "export", "pause", "resume", "cancel", "transfers"),
            onClick = { resetSearch(); navController.navigate("ongoing_downloads") }
        ),

        // Privacy
        SettingsItem(
            icon = painterResource(R.drawable.history),
            title = stringResource(R.string.pause_listen_history),
            keywords = listOf("pause", "listen", "history", "privacy"),
            onClick = { navigateHighlighted("settings/privacy", "pause_listen_history") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.delete_history),
            title = stringResource(R.string.clear_listen_history),
            keywords = listOf("clear", "listen", "history", "privacy"),
            onClick = { navigateHighlighted("settings/privacy", "clear_listen_history") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.search_off),
            title = stringResource(R.string.pause_search_history),
            keywords = listOf("pause", "search", "history", "privacy"),
            onClick = { navigateHighlighted("settings/privacy", "pause_search_history") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.clear_all),
            title = stringResource(R.string.clear_search_history),
            keywords = listOf("clear", "search", "history", "privacy"),
            onClick = { navigateHighlighted("settings/privacy", "clear_search_history") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.screenshot),
            title = stringResource(R.string.disable_screenshot),
            keywords = listOf("disable", "screenshot", "privacy", "secure"),
            onClick = { navigateHighlighted("settings/privacy", "disable_screenshot") }
        ),

        // Backup & Restore
        SettingsItem(
            icon = painterResource(R.drawable.cloud_lock),
            title = stringResource(R.string.cloud_upload_title),
            keywords = listOf("cloud", "upload", "backup", "sync"),
            onClick = { navigateHighlighted("settings/backup_restore", "cloud_upload") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.backup),
            title = stringResource(R.string.backup),
            keywords = listOf("backup", "export", "data"),
            onClick = { navigateHighlighted("settings/backup_restore", "backup") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.restore),
            title = stringResource(R.string.restore),
            keywords = listOf("restore", "import", "data"),
            onClick = { navigateHighlighted("settings/backup_restore", "restore") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.replay),
            title = stringResource(R.string.visitor_data_title),
            keywords = listOf("visitor", "data", "reset", "clear"),
            onClick = { navigateHighlighted("settings/backup_restore", "visitor_data") }
        ),

        // Discord
        SettingsItem(
            icon = painterResource(R.drawable.discord),
            title = stringResource(R.string.enable_discord_rpc),
            keywords = listOf("discord", "rpc", "rich presence", "status"),
            onClick = { navigateHighlighted("settings/discord", "discord_rpc") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.info),
            title = stringResource(R.string.discord_use_details),
            keywords = listOf("discord", "details", "status"),
            onClick = { navigateHighlighted("settings/discord", "discord_details") }
        ),

        // Integrations
        SettingsItem(
            icon = painterResource(R.drawable.extension),
            title = stringResource(R.string.integrations),
            keywords = listOf("integration", "integrations", "discord", "lastfm", "last.fm", "listenbrainz", "scrobble"),
            onClick = { resetSearch(); navController.navigate("settings/integrations") }
        ),

        // Last.fm
        SettingsItem(
            icon = painterResource(R.drawable.ic_lastfm),
            title = stringResource(R.string.lastfm),
            keywords = listOf("lastfm", "last.fm", "librefm", "scrobble", "scrobbling", "now playing"),
            onClick = { navigateHighlighted("settings/lastfm", "lastfm") }
        ),

        // ListenBrainz
        SettingsItem(
            icon = painterResource(R.drawable.ic_listenbrainz),
            title = stringResource(R.string.listenbrainz_integration),
            keywords = listOf("listenbrainz", "musicbrainz", "scrobble", "scrobbling", "now playing"),
            onClick = { navigateHighlighted("settings/listenbrainz", "listenbrainz") }
        ),

        // Developer
        SettingsItem(
            icon = painterResource(R.drawable.bug_report),
            title = stringResource(R.string.developer_settings),
            keywords = listOf("developer", "dev", "debug", "test", "update", "notification", "waveform"),
            onClick = { resetSearch(); navController.navigate("settings/developer") }
        ),

        // General
        SettingsItem(
            icon = painterResource(R.drawable.link),
            title = stringResource(R.string.open_supported_links),
            keywords = listOf("open", "supported", "links", "default"),
            onClick = {
                resetSearch()
                val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Intent(Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS).apply {
                        data = Uri.parse("package:${context.packageName}")
                    }
                } else {
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.parse("package:${context.packageName}")
                    }
                }
                try {
                    context.startActivity(intent)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.link),
            title = stringResource(R.string.enable_cast_support),
            keywords = listOf("cast", "chromecast", "speaker", "tv", "multi device"),
            onClick = { navigateHighlighted("settings/multi_device", "enable_cast") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.car),
            title = stringResource(R.string.auto_resume_car_connect),
            keywords = listOf("android auto", "car", "resume", "driving"),
            onClick = { navigateHighlighted("settings/multi_device", "auto_resume_car") }
        ),
        SettingsItem(
            icon = painterResource(R.drawable.schedule),
            title = stringResource(R.string.show_watch_quick_actions),
            keywords = listOf("wear", "watch", "smartwatch", "wear os"),
            onClick = { navigateHighlighted("settings/multi_device", "show_watch_actions") }
        )
    )
}
