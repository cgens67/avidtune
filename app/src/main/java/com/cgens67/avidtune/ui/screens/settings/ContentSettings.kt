@file:OptIn(ExperimentalMaterial3Api::class)

package com.cgens67.avidtune.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.cgens67.avidtune.NotificationPermissionPreference
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.AiContentFilterEnabledKey
import com.cgens67.avidtune.constants.AiContentFilterIncludeModerateKey
import com.cgens67.avidtune.constants.ContentCountryKey
import com.cgens67.avidtune.constants.ContentLanguageKey
import com.cgens67.avidtune.constants.CountryCodeToName
import com.cgens67.avidtune.constants.DescriptionProviderOrderKey
import com.cgens67.avidtune.constants.EnableAppleMusicDescriptionsKey
import com.cgens67.avidtune.constants.EnableAvidDescriptionsKey
import com.cgens67.avidtune.constants.EnableDescriptionsKey
import com.cgens67.avidtune.constants.EnableWikipediaDescriptionsKey
import com.cgens67.avidtune.constants.EnableYouTubeMusicDescriptionsKey
import com.cgens67.avidtune.constants.HideExplicitKey
import com.cgens67.avidtune.constants.HideMusicVideosKey
import com.cgens67.avidtune.constants.HistoryDuration
import com.cgens67.avidtune.constants.LanguageCodeToName
import com.cgens67.avidtune.constants.ProxyEnabledKey
import com.cgens67.avidtune.constants.ProxyTypeKey
import com.cgens67.avidtune.constants.ProxyUrlKey
import com.cgens67.avidtune.constants.QuickPicks
import com.cgens67.avidtune.constants.QuickPicksKey
import com.cgens67.avidtune.constants.SYSTEM_DEFAULT
import com.cgens67.avidtune.constants.ShareLinkFormat
import com.cgens67.avidtune.constants.ShareLinkFormatKey
import com.cgens67.avidtune.constants.TopSize
import com.cgens67.avidtune.ui.component.EditTextPreference
import com.cgens67.avidtune.ui.component.ListPreference
import com.cgens67.avidtune.ui.component.PreferenceEntry
import com.cgens67.avidtune.ui.component.ProviderSelectionBottomSheet
import com.cgens67.avidtune.ui.component.SettingsGeneralCategory
import com.cgens67.avidtune.ui.component.SettingsPage
import com.cgens67.avidtune.ui.component.SliderPreference
import com.cgens67.avidtune.ui.component.SwitchPreference
import com.cgens67.avidtune.ui.component.ToggleOptionItem
import com.cgens67.avidtune.ui.component.highlightSetting
import com.cgens67.avidtune.utils.AvidDescriptionProvider
import com.cgens67.avidtune.utils.rememberEnumPreference
import com.cgens67.avidtune.utils.rememberPreference
import kotlinx.coroutines.launch
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import java.net.Proxy
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContentSettings(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    highlightKey: String? = null,
) {
    val (contentLanguage, onContentLanguageChange) = rememberPreference(
        key = ContentLanguageKey,
        defaultValue = "system"
    )
    val (contentCountry, onContentCountryChange) = rememberPreference(
        key = ContentCountryKey,
        defaultValue = "system"
    )
    val (hideExplicit, onHideExplicitChange) = rememberPreference(
        key = HideExplicitKey,
        defaultValue = false
    )
    val (hideMusicVideos, onHideMusicVideosChange) = rememberPreference(
        key = HideMusicVideosKey,
        defaultValue = false
    )
    val (proxyEnabled, onProxyEnabledChange) = rememberPreference(
        key = ProxyEnabledKey,
        defaultValue = false
    )
    val (proxyType, onProxyTypeChange) = rememberEnumPreference(
        key = ProxyTypeKey,
        defaultValue = Proxy.Type.HTTP
    )
    val (proxyUrl, onProxyUrlChange) = rememberPreference(
        key = ProxyUrlKey,
        defaultValue = "host:port"
    )
    val (lengthTop, onLengthTopChange) = rememberPreference(
        key = TopSize,
        defaultValue = "50"
    )
    val (historyDuration, onHistoryDurationChange) = rememberPreference(
        key = HistoryDuration,
        defaultValue = 30f
    )
    val (quickPicks, onQuickPicksChange) = rememberEnumPreference(
        key = QuickPicksKey,
        defaultValue = QuickPicks.QUICK_PICKS
    )

    // Share link format
    val (shareFormat, onShareFormatChange) = rememberEnumPreference(
        key = ShareLinkFormatKey,
        defaultValue = ShareLinkFormat.ASK
    )

    // Descriptions settings states
    val (enableDescriptions, onEnableDescriptionsChange) = rememberPreference(
        key = EnableDescriptionsKey,
        defaultValue = true
    )
    val (enableAvidDescriptions, onEnableAvidDescriptionsChange) = rememberPreference(
        key = EnableAvidDescriptionsKey,
        defaultValue = true
    )
    val (enableAppleMusicDescriptions, onEnableAppleMusicDescriptionsChange) = rememberPreference(
        key = EnableAppleMusicDescriptionsKey,
        defaultValue = true
    )
    val (enableWikipediaDescriptions, onEnableWikipediaDescriptionsChange) = rememberPreference(
        key = EnableWikipediaDescriptionsKey,
        defaultValue = true
    )
    val (enableYouTubeMusicDescriptions, onEnableYouTubeMusicDescriptionsChange) = rememberPreference(
        key = EnableYouTubeMusicDescriptionsKey,
        defaultValue = true
    )

    val defaultDescriptionOrder = AvidDescriptionProvider.defaultProviders
    val (descriptionOrderStr, onDescriptionOrderChange) = rememberPreference(
        DescriptionProviderOrderKey,
        defaultDescriptionOrder.joinToString(",")
    )
    val currentDescriptionOrder = remember(descriptionOrderStr) {
        descriptionOrderStr.split(",").filter { it.isNotBlank() }.let { saved ->
            val missing = defaultDescriptionOrder.filter { it !in saved }
            saved + missing
        }
    }
    var showDescriptionReorderDialog by remember { mutableStateOf(false) }
    var showDescriptionProvidersSheet by remember { mutableStateOf(false) }

    val (aiContentFilterEnabled, onAiContentFilterEnabledChange) = rememberPreference(
        key = AiContentFilterEnabledKey,
        defaultValue = false
    )
    val (aiContentFilterIncludeModerate, onAiContentFilterIncludeModerateChange) = rememberPreference(
        key = AiContentFilterIncludeModerateKey,
        defaultValue = false
    )

    if (showDescriptionProvidersSheet) {
        ProviderSelectionBottomSheet(
            title = stringResource(R.string.description_providers),
            subtitle = stringResource(R.string.description_providers_desc),
            headerIconRes = R.drawable.description,
            items = listOf(
                ToggleOptionItem(
                    id = "avid",
                    title = stringResource(R.string.provider_avid_descriptions),
                    description = stringResource(R.string.avid_descriptions_desc),
                    enabled = enableAvidDescriptions,
                ),
                ToggleOptionItem(
                    id = "apple_music",
                    title = stringResource(R.string.provider_apple_music),
                    description = stringResource(R.string.apple_music_desc),
                    enabled = enableAppleMusicDescriptions,
                ),
                ToggleOptionItem(
                    id = "wikipedia",
                    title = stringResource(R.string.provider_wikipedia),
                    description = stringResource(R.string.wikipedia_desc),
                    enabled = enableWikipediaDescriptions,
                ),
                ToggleOptionItem(
                    id = "ytm",
                    title = stringResource(R.string.provider_youtube_music),
                    description = stringResource(R.string.ytm_desc),
                    enabled = enableYouTubeMusicDescriptions,
                ),
            ),
            showSearch = false,
            onDismiss = { showDescriptionProvidersSheet = false },
            onSave = { updated ->
                updated["avid"]?.let { if (it != enableAvidDescriptions) onEnableAvidDescriptionsChange(it) }
                updated["apple_music"]?.let { if (it != enableAppleMusicDescriptions) onEnableAppleMusicDescriptionsChange(it) }
                updated["wikipedia"]?.let { if (it != enableWikipediaDescriptions) onEnableWikipediaDescriptionsChange(it) }
                updated["ytm"]?.let { if (it != enableYouTubeMusicDescriptions) onEnableYouTubeMusicDescriptionsChange(it) }
                showDescriptionProvidersSheet = false
            }
        )
    }

    if (showDescriptionReorderDialog) {
        ReorderDescriptionProvidersBottomSheet(
            currentOrder = currentDescriptionOrder,
            defaultOrder = defaultDescriptionOrder,
            onDismiss = { showDescriptionReorderDialog = false },
            onSave = { newOrder ->
                onDescriptionOrderChange(newOrder.joinToString(","))
                showDescriptionReorderDialog = false
            }
        )
    }

    SettingsPage(
        title = stringResource(R.string.content),
        navController = navController,
        scrollBehavior = scrollBehavior,
        highlightKey = highlightKey
    ) {
        // General settings
        SettingsGeneralCategory(
            title = stringResource(R.string.general),
            items = listOf(
                {
                    ListPreference(
                        modifier = Modifier.highlightSetting("content_language"),
                        title = { Text(stringResource(R.string.content_language)) },
                        icon = { Icon(painterResource(R.drawable.language), null) },
                        selectedValue = contentLanguage,
                        values = listOf(SYSTEM_DEFAULT) + LanguageCodeToName.keys.toList(),
                        valueText = {
                            LanguageCodeToName.getOrElse(it) { stringResource(R.string.system_default) }
                        },
                        onValueSelected = onContentLanguageChange,
                    )
                },
                {
                    ListPreference(
                        modifier = Modifier.highlightSetting("content_country"),
                        title = { Text(stringResource(R.string.content_country)) },
                        icon = { Icon(painterResource(R.drawable.location_on), null) },
                        selectedValue = contentCountry,
                        values = listOf(SYSTEM_DEFAULT) + CountryCodeToName.keys.toList(),
                        valueText = {
                            CountryCodeToName.getOrElse(it) { stringResource(R.string.system_default) }
                        },
                        onValueSelected = onContentCountryChange,
                    )
                },

                // Share link format preference
                {
                    ListPreference(
                        modifier = Modifier.highlightSetting("share_song_as"),
                        title = { Text(stringResource(R.string.share_song_as)) },
                        icon = { Icon(painterResource(R.drawable.share), null) },
                        selectedValue = shareFormat,
                        values = listOf(
                            ShareLinkFormat.AVIDTUNE,
                            ShareLinkFormat.YOUTUBE_MUSIC,
                            ShareLinkFormat.ASK
                        ),
                        valueText = {
                            when (it) {
                                ShareLinkFormat.AVIDTUNE -> stringResource(R.string.share_format_avidtune)
                                ShareLinkFormat.YOUTUBE_MUSIC -> stringResource(R.string.share_format_youtube_music)
                                ShareLinkFormat.ASK -> stringResource(R.string.share_format_ask)
                            }
                        },
                        onValueSelected = onShareFormatChange
                    )
                },

                // Hide explicit content
                {
                    SwitchPreference(
                        modifier = Modifier.highlightSetting("hide_explicit"),
                        title = { Text(stringResource(R.string.hide_explicit)) },
                        icon = { Icon(painterResource(R.drawable.explicit), null) },
                        checked = hideExplicit,
                        onCheckedChange = onHideExplicitChange,
                    )
                },

                // Hide music videos
                {
                    SwitchPreference(
                        modifier = Modifier.highlightSetting("hide_music_videos"),
                        title = { Text(stringResource(R.string.hide_music_videos)) },
                        icon = { Icon(painterResource(R.drawable.play), null) },
                        checked = hideMusicVideos,
                        onCheckedChange = onHideMusicVideosChange,
                    )
                },

                { NotificationPermissionPreference(modifier = Modifier.highlightSetting("notification_permission")) },
            )
        )
        
        // AI Content Filter settings
        SettingsGeneralCategory(
            title = stringResource(R.string.ai_content_filter),
            items = listOf(
                {
                    SwitchPreference(
                        modifier = Modifier.highlightSetting(
                            *(if (aiContentFilterEnabled) arrayOf("ai_filter") else arrayOf("ai_filter", "ai_filter_moderate"))
                        ),
                        title = { Text(stringResource(R.string.enable_ai_content_filter)) },
                        description = stringResource(R.string.ai_content_filter_desc),
                        icon = { Icon(painterResource(R.drawable.security), null) },
                        checked = aiContentFilterEnabled,
                        onCheckedChange = onAiContentFilterEnabledChange,
                    )
                },
                {
                    AnimatedVisibility(visible = aiContentFilterEnabled) {
                        Column {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 76.dp, end = 20.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                            )
                            SwitchPreference(
                                modifier = Modifier.highlightSetting("ai_filter_moderate"),
                                title = { Text(stringResource(R.string.include_moderate_confidence)) },
                                description = stringResource(R.string.include_moderate_confidence_desc),
                                icon = { Icon(painterResource(R.drawable.info), null) },
                                checked = aiContentFilterIncludeModerate,
                                onCheckedChange = onAiContentFilterIncludeModerateChange,
                            )
                        }
                    }
                }
            )
        )

        // Descriptions provider settings
        SettingsGeneralCategory(
            title = stringResource(R.string.description),
            items = listOf(
                {
                    SwitchPreference(
                        modifier = Modifier.highlightSetting(
                            *(if (enableDescriptions) {
                                arrayOf("descriptions")
                            } else {
                                arrayOf("descriptions", "description_providers", "description_avid", "description_apple", "description_wikipedia", "description_ytm", "description_priority")
                            })
                        ),
                        title = { Text(stringResource(R.string.descriptions_title)) },
                        description = stringResource(R.string.descriptions_desc),
                        icon = { Icon(painterResource(R.drawable.info), null) },
                        checked = enableDescriptions,
                        onCheckedChange = onEnableDescriptionsChange
                    )
                },
                {
                    AnimatedVisibility(visible = enableDescriptions) {
                        Column {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 76.dp, end = 20.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                            )
                            val enabledDescriptionCount = listOf(
                                enableAvidDescriptions,
                                enableAppleMusicDescriptions,
                                enableWikipediaDescriptions,
                                enableYouTubeMusicDescriptions,
                            ).count { it }
                            PreferenceEntry(
                                modifier = Modifier.highlightSetting(
                                    "description_providers",
                                    "description_avid",
                                    "description_apple",
                                    "description_wikipedia",
                                    "description_ytm",
                                ),
                                title = { Text(stringResource(R.string.description_providers)) },
                                description = "${stringResource(R.string.description_providers_desc)} ($enabledDescriptionCount/4)",
                                icon = { Icon(painterResource(R.drawable.description), null) },
                                onClick = { showDescriptionProvidersSheet = true }
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 76.dp, end = 20.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                            )
                            PreferenceEntry(
                                modifier = Modifier.highlightSetting("description_priority"),
                                title = { Text(stringResource(R.string.description_provider_priority)) },
                                description = stringResource(R.string.description_provider_priority_desc),
                                icon = { Icon(painterResource(R.drawable.list), null) },
                                onClick = { showDescriptionReorderDialog = true }
                            )
                        }
                    }
                }
            )
        )

        // Proxy settings
        SettingsGeneralCategory(
            title = stringResource(R.string.proxy),
            items = listOf(
                {
                    SwitchPreference(
                        modifier = Modifier.highlightSetting(
                            *(if (proxyEnabled) arrayOf("enable_proxy") else arrayOf("enable_proxy", "proxy_type", "proxy_url"))
                        ),
                        title = { Text(stringResource(R.string.enable_proxy)) },
                        icon = { Icon(painterResource(R.drawable.wifi_proxy), null) },
                        checked = proxyEnabled,
                        onCheckedChange = onProxyEnabledChange,
                    )
                },
                {
                    if (proxyEnabled) {
                        Column {
                            ListPreference(
                                modifier = Modifier.highlightSetting("proxy_type"),
                                title = { Text(stringResource(R.string.proxy_type)) },
                                selectedValue = proxyType,
                                values = listOf(Proxy.Type.HTTP, Proxy.Type.SOCKS),
                                valueText = { it.name },
                                onValueSelected = onProxyTypeChange,
                            )
                            EditTextPreference(
                                modifier = Modifier.highlightSetting("proxy_url"),
                                title = { Text(stringResource(R.string.proxy_url)) },
                                value = proxyUrl,
                                onValueChange = onProxyUrlChange,
                            )
                        }
                    }
                }
            )
        )

        // Misc settings
        SettingsGeneralCategory(
            title = stringResource(R.string.misc),
            items = listOf(
                {
                    EditTextPreference(
                        modifier = Modifier.highlightSetting("top_length"),
                        title = { Text(stringResource(R.string.top_length)) },
                        icon = { Icon(painterResource(R.drawable.trending_up), null) },
                        value = lengthTop,
                        isInputValid = { it.toIntOrNull()?.let { num -> num > 0 } == true },
                        onValueChange = onLengthTopChange,
                    )
                },
                {
                    ListPreference(
                        modifier = Modifier.highlightSetting("quick_picks"),
                        title = { Text(stringResource(R.string.set_quick_picks)) },
                        icon = { Icon(painterResource(R.drawable.home_outlined), null) },
                        selectedValue = quickPicks,
                        values = listOf(QuickPicks.QUICK_PICKS, QuickPicks.LAST_LISTEN),
                        valueText = {
                            when (it) {
                                QuickPicks.QUICK_PICKS -> stringResource(R.string.quick_picks)
                                QuickPicks.LAST_LISTEN -> stringResource(R.string.last_song_listened)
                            }
                        },
                        onValueSelected = onQuickPicksChange,
                    )
                },
                {
                    SliderPreference(
                        modifier = Modifier.highlightSetting("history_duration"),
                        title = { Text(stringResource(R.string.history_duration)) },
                        icon = { Icon(painterResource(R.drawable.history), null) },
                        value = historyDuration,
                        onValueChange = onHistoryDurationChange,
                        dialogTitle = stringResource(R.string.history_duration),
                        valueText = {
                            Text(
                                text = pluralStringResource(
                                    R.plurals.seconds,
                                    it.roundToInt(),
                                    it.roundToInt()
                                ),
                                style = androidx.compose.material3.MaterialTheme.typography.bodyLarge,
                            )
                        }
                    )
                },
            )
        )
    }
}

@Composable
private fun getDescriptionProviderDescription(providerName: String): String? {
    return when (providerName) {
        "AvidDescriptions" -> stringResource(R.string.avid_descriptions_desc)
        "Apple Music" -> stringResource(R.string.apple_music_desc)
        "Wikipedia" -> stringResource(R.string.wikipedia_desc)
        "YouTube Music" -> stringResource(R.string.ytm_desc)
        else -> null
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReorderDescriptionProvidersBottomSheet(
    currentOrder: List<String>,
    defaultOrder: List<String>,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit
) {
    val list = remember { currentOrder.toMutableStateList() }
    val lazyListState = rememberLazyListState()
    val reorderableState = rememberReorderableLazyListState(lazyListState) { from, to ->
        val item = list.removeAt(from.index)
        list.add(to.index, item)
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()
    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset = Offset(0f, available.y)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
                    Text(
                        text = stringResource(R.string.description_provider_priority),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.description_provider_priority_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = {
                        list.clear()
                        list.addAll(defaultOrder)
                    },
                    modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.replay),
                        contentDescription = stringResource(R.string.reset),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider()

            LazyColumn(
                state = lazyListState,
                contentPadding = PaddingValues(vertical = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .heightIn(max = 500.dp)
                    .nestedScroll(nestedScrollConnection)
            ) {
                items(list, key = { it }) { item ->
                    ReorderableItem(reorderableState, key = item) { isDragging ->
                        val elevation by animateDpAsState(if (isDragging) 8.dp else 0.dp, label = "elevation")
                        val index = list.indexOf(item)

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            tonalElevation = elevation,
                            shadowElevation = elevation,
                            shape = RoundedCornerShape(12.dp),
                            color = if (isDragging) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .background(
                                            if (index == 0) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surfaceVariant,
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${index + 1}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (index == 0) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Spacer(Modifier.width(16.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    val displayName = when (item) {
                                        "AvidDescriptions" -> stringResource(R.string.provider_avid_descriptions)
                                        "Apple Music" -> stringResource(R.string.provider_apple_music)
                                        "Wikipedia" -> stringResource(R.string.provider_wikipedia)
                                        "YouTube Music" -> stringResource(R.string.provider_youtube_music)
                                        else -> item
                                    }
                                    Text(
                                        text = displayName,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (index == 0) FontWeight.Bold else FontWeight.SemiBold
                                    )
                                    val desc = getDescriptionProviderDescription(item)
                                    if (!desc.isNullOrBlank()) {
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = desc,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Icon(
                                    painter = painterResource(R.drawable.drag_handle),
                                    contentDescription = stringResource(R.string.drag_to_reorder),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .draggableHandle()
                                        .padding(8.dp)
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = {
                        coroutineScope.launch {
                            sheetState.hide()
                            onDismiss()
                        }
                    }
                ) {
                    Text(stringResource(android.R.string.cancel))
                }
                Spacer(Modifier.width(12.dp))
                Button(
                    onClick = {
                        coroutineScope.launch {
                            sheetState.hide()
                            onSave(list)
                        }
                    }
                ) {
                    Text(stringResource(R.string.save))
                }
            }
        }
    }
}
