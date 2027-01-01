@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.cgens67.avidtune.ui.screens.settings

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.navigation.NavController
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.AnimateLyricsKey
import com.cgens67.avidtune.constants.EnableAvidLyricsKey
import com.cgens67.avidtune.constants.EnableBetterLyricsKey
import com.cgens67.avidtune.constants.EnableBiniLyricsKey
import com.cgens67.avidtune.constants.EnableGeniusKey
import com.cgens67.avidtune.constants.EnableInstrumentalIndicatorKey
import com.cgens67.avidtune.constants.EnableKugouKey
import com.cgens67.avidtune.constants.EnableLrcLibKey
import com.cgens67.avidtune.constants.EnableLrcRedKey
import com.cgens67.avidtune.constants.EnableLyricsPlusKey
import com.cgens67.avidtune.constants.EnableLyricsRomanizationKey
import com.cgens67.avidtune.constants.EnableMusixmatchKey
import com.cgens67.avidtune.constants.EnableNetEaseKey
import com.cgens67.avidtune.constants.EnablePaxsenixKey
import com.cgens67.avidtune.constants.EnableSimpMusicKey
import com.cgens67.avidtune.constants.EnableUnisonKey
import com.cgens67.avidtune.constants.InstrumentalIndicatorDelaySecondsKey
import com.cgens67.avidtune.constants.LyricsClickKey
import com.cgens67.avidtune.constants.LyricsProviderOrderKey
import com.cgens67.avidtune.constants.LyricsRomanizeCyrillicByLineKey
import com.cgens67.avidtune.constants.LyricsRomanizeLanguagesKey
import com.cgens67.avidtune.constants.LyricsTextPositionKey
import com.cgens67.avidtune.constants.ShowLyricsTranslatePromptKey
import com.cgens67.avidtune.lyrics.LyricsRomanizer
import com.cgens67.avidtune.ui.component.EnumListPreference
import com.cgens67.avidtune.ui.component.PreferenceEntry
import com.cgens67.avidtune.ui.component.ProviderSelectionBottomSheet
import com.cgens67.avidtune.ui.component.SettingsGeneralCategory
import com.cgens67.avidtune.ui.component.SettingsPage
import com.cgens67.avidtune.ui.component.SwitchPreference
import com.cgens67.avidtune.ui.component.ToggleOptionItem
import com.cgens67.avidtune.ui.component.highlightSetting
import com.cgens67.avidtune.utils.rememberEnumPreference
import com.cgens67.avidtune.utils.rememberPreference
import kotlinx.coroutines.launch
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import kotlin.math.roundToInt

enum class LyricsPosition {
    LEFT,
    CENTER,
    RIGHT,
}

@Composable
fun LyricsSettings(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    highlightKey: String? = null,
) {
    // Lyrics provider states
    val (enableAvidLyrics, onEnableAvidLyricsChange) = rememberPreference(
        key = EnableAvidLyricsKey,
        defaultValue = true
    )
    val (enableLyricsPlus, onEnableLyricsPlusChange) = rememberPreference(
        key = EnableLyricsPlusKey,
        defaultValue = true
    )
    val (enableBetterLyrics, onEnableBetterLyricsChange) = rememberPreference(
        key = EnableBetterLyricsKey,
        defaultValue = true
    )
    val (enableSimpMusic, onEnableSimpMusicChange) = rememberPreference(
        key = EnableSimpMusicKey,
        defaultValue = true
    )
    val (enablePaxsenix, onEnablePaxsenixChange) = rememberPreference(
        key = EnablePaxsenixKey,
        defaultValue = true
    )
    val (enableBiniLyrics, onEnableBiniLyricsChange) = rememberPreference(
        key = EnableBiniLyricsKey,
        defaultValue = true
    )
    val (enableLrcRed, onEnableLrcRedChange) = rememberPreference(
        key = EnableLrcRedKey,
        defaultValue = true
    )
    val (enableMusixmatch, onEnableMusixmatchChange) = rememberPreference(
        key = EnableMusixmatchKey,
        defaultValue = true
    )
    val (enableLrclib, onEnableLrclibChange) = rememberPreference(
        key = EnableLrcLibKey,
        defaultValue = true
    )
    val (enableKugou, onEnableKugouChange) = rememberPreference(
        key = EnableKugouKey,
        defaultValue = true
    )
    val (enableNetEase, onEnableNetEaseChange) = rememberPreference(
        key = EnableNetEaseKey,
        defaultValue = true
    )
    val (enableUnison, onEnableUnisonChange) = rememberPreference(
        key = EnableUnisonKey,
        defaultValue = true
    )
    val (enableGenius, onEnableGeniusChange) = rememberPreference(
        key = EnableGeniusKey,
        defaultValue = true
    )

    val defaultOrder = listOf(
        "AvidLyrics",
        "LyricsPlus",
        "Paxsenix",
        "BiniLyrics",
        "LrcRed",
        "BetterLyrics",
        "SimpMusic",
        "Musixmatch",
        "LrcLib",
        "Kugou",
        "NetEase",
        "Unison",
        "Genius",
        "YouTube Subtitle",
        "YouTube Music"
    )
    val (providerOrderStr, onProviderOrderChange) = rememberPreference(
        LyricsProviderOrderKey,
        defaultOrder.joinToString(",")
    )
    val currentOrder = remember(providerOrderStr) {
        providerOrderStr.split(",").filter { it.isNotBlank() }.let { saved ->
            val missing = defaultOrder.filter { it !in saved }
            saved + missing
        }
    }
    var showLyricsProvidersSheet by remember { mutableStateOf(false) }
    var showReorderDialog by remember { mutableStateOf(false) }

    // Display & playback states
    val (lyricsPosition, onLyricsPositionChange) = rememberEnumPreference(
        LyricsTextPositionKey,
        defaultValue = LyricsPosition.CENTER
    )
    val (lyricsClick, onLyricsClickChange) = rememberPreference(LyricsClickKey, defaultValue = true)
    val (animateLyrics, onAnimateLyricsChange) = rememberPreference(
        AnimateLyricsKey,
        defaultValue = true
    )
    val (enableInstrumentalIndicator, onEnableInstrumentalIndicatorChange) = rememberPreference(
        EnableInstrumentalIndicatorKey,
        defaultValue = true
    )
    val (instrumentalIndicatorDelaySeconds, onInstrumentalIndicatorDelaySecondsChange) = rememberPreference(
        InstrumentalIndicatorDelaySecondsKey,
        defaultValue = 10
    )
    var showInstrumentalDelayDialog by remember { mutableStateOf(false) }

    // Translation & romanization states
    val (showLyricsTranslatePrompt, onShowLyricsTranslatePromptChange) = rememberPreference(
        ShowLyricsTranslatePromptKey,
        defaultValue = true
    )
    val (enableLyricsRomanization, onEnableLyricsRomanizationChange) = rememberPreference(
        key = EnableLyricsRomanizationKey,
        defaultValue = false
    )
    val (romanizeCyrillicByLine, onRomanizeCyrillicByLineChange) = rememberPreference(
        key = LyricsRomanizeCyrillicByLineKey,
        defaultValue = false
    )
    val (romanizeLanguagesStr, onRomanizeLanguagesChange) = rememberPreference(
        key = LyricsRomanizeLanguagesKey,
        defaultValue = LyricsRomanizer.DEFAULT_ROMANIZE_LANGUAGES
    )
    val parsedRomanizeLanguages = remember(romanizeLanguagesStr) {
        LyricsRomanizer.parseLanguages(romanizeLanguagesStr)
    }
    var showRomanizeLanguagesSheet by remember { mutableStateOf(false) }

    if (showLyricsProvidersSheet) {
        val lyricsProviderItems = listOf(
            ToggleOptionItem(
                id = "avid",
                title = stringResource(R.string.enable_avid_lyrics),
                description = stringResource(R.string.enable_avid_lyrics_desc),
                enabled = enableAvidLyrics,
            ),
            ToggleOptionItem(
                id = "lyrics_plus",
                title = stringResource(R.string.enable_lyrics_plus),
                description = stringResource(R.string.enable_lyrics_plus_desc),
                enabled = enableLyricsPlus,
            ),
            ToggleOptionItem(
                id = "better_lyrics",
                title = stringResource(R.string.enable_better_lyrics),
                description = stringResource(R.string.enable_better_lyrics_desc),
                enabled = enableBetterLyrics,
            ),
            ToggleOptionItem(
                id = "simpmusic",
                title = stringResource(R.string.enable_simpmusic),
                description = stringResource(R.string.enable_simpmusic_desc),
                enabled = enableSimpMusic,
            ),
            ToggleOptionItem(
                id = "paxsenix",
                title = stringResource(R.string.enable_paxsenix),
                description = stringResource(R.string.enable_paxsenix_desc),
                enabled = enablePaxsenix,
            ),
            ToggleOptionItem(
                id = "binilyrics",
                title = stringResource(R.string.enable_binilyrics),
                description = stringResource(R.string.enable_binilyrics_desc),
                enabled = enableBiniLyrics,
            ),
            ToggleOptionItem(
                id = "lrc_red",
                title = stringResource(R.string.enable_lrc_red),
                description = stringResource(R.string.enable_lrc_red_desc),
                enabled = enableLrcRed,
            ),
            ToggleOptionItem(
                id = "musixmatch",
                title = stringResource(R.string.enable_musixmatch),
                description = stringResource(R.string.enable_musixmatch_desc),
                enabled = enableMusixmatch,
            ),
            ToggleOptionItem(
                id = "lrclib",
                title = stringResource(R.string.enable_lrclib),
                description = stringResource(R.string.enable_lrclib_desc),
                enabled = enableLrclib,
            ),
            ToggleOptionItem(
                id = "kugou",
                title = stringResource(R.string.enable_kugou),
                description = stringResource(R.string.enable_kugou_desc),
                enabled = enableKugou,
            ),
            ToggleOptionItem(
                id = "netease",
                title = stringResource(R.string.enable_netease),
                description = stringResource(R.string.enable_netease_desc),
                enabled = enableNetEase,
            ),
            ToggleOptionItem(
                id = "unison",
                title = stringResource(R.string.enable_unison),
                description = stringResource(R.string.enable_unison_desc),
                enabled = enableUnison,
            ),
            ToggleOptionItem(
                id = "genius",
                title = stringResource(R.string.enable_genius),
                description = stringResource(R.string.enable_genius_desc),
                enabled = enableGenius,
            ),
        )
        ProviderSelectionBottomSheet(
            title = stringResource(R.string.lyrics_providers),
            subtitle = stringResource(R.string.lyrics_providers_desc),
            headerIconRes = R.drawable.lyrics,
            items = lyricsProviderItems,
            showSearch = true,
            onDismiss = { showLyricsProvidersSheet = false },
            onSave = { updated ->
                updated["avid"]?.let { if (it != enableAvidLyrics) onEnableAvidLyricsChange(it) }
                updated["lyrics_plus"]?.let { if (it != enableLyricsPlus) onEnableLyricsPlusChange(it) }
                updated["better_lyrics"]?.let { if (it != enableBetterLyrics) onEnableBetterLyricsChange(it) }
                updated["simpmusic"]?.let { if (it != enableSimpMusic) onEnableSimpMusicChange(it) }
                updated["paxsenix"]?.let { if (it != enablePaxsenix) onEnablePaxsenixChange(it) }
                updated["binilyrics"]?.let { if (it != enableBiniLyrics) onEnableBiniLyricsChange(it) }
                updated["lrc_red"]?.let { if (it != enableLrcRed) onEnableLrcRedChange(it) }
                updated["musixmatch"]?.let { if (it != enableMusixmatch) onEnableMusixmatchChange(it) }
                updated["lrclib"]?.let { if (it != enableLrclib) onEnableLrclibChange(it) }
                updated["kugou"]?.let { if (it != enableKugou) onEnableKugouChange(it) }
                updated["netease"]?.let { if (it != enableNetEase) onEnableNetEaseChange(it) }
                updated["unison"]?.let { if (it != enableUnison) onEnableUnisonChange(it) }
                updated["genius"]?.let { if (it != enableGenius) onEnableGeniusChange(it) }
                showLyricsProvidersSheet = false
            }
        )
    }

    if (showReorderDialog) {
        ReorderLyricsProvidersBottomSheet(
            currentOrder = currentOrder,
            defaultOrder = defaultOrder,
            onDismiss = { showReorderDialog = false },
            onSave = { newOrder ->
                onProviderOrderChange(newOrder.joinToString(","))
                showReorderDialog = false
            }
        )
    }

    if (showRomanizeLanguagesSheet) {
        RomanizationLanguagesBottomSheet(
            languages = parsedRomanizeLanguages,
            onDismiss = { showRomanizeLanguagesSheet = false },
            onSave = { updated ->
                onRomanizeLanguagesChange(
                    updated.entries.joinToString(",") { (lang, enabled) -> "$lang:$enabled" }
                )
                showRomanizeLanguagesSheet = false
            }
        )
    }

    if (showInstrumentalDelayDialog) {
        InstrumentalIndicatorDelayDialog(
            initialSeconds = instrumentalIndicatorDelaySeconds.coerceIn(3, 30),
            onDismiss = { showInstrumentalDelayDialog = false },
            onSave = { seconds ->
                onInstrumentalIndicatorDelaySecondsChange(seconds.coerceIn(3, 30))
                showInstrumentalDelayDialog = false
            },
        )
    }

    SettingsPage(
        title = stringResource(R.string.lyrics),
        navController = navController,
        scrollBehavior = scrollBehavior,
        highlightKey = highlightKey,
    ) {
        SettingsGeneralCategory(
            title = stringResource(R.string.lyrics_category_providers),
            items = listOf(
                {
                    val enabledCount = listOf(
                        enableAvidLyrics,
                        enableLyricsPlus,
                        enableBetterLyrics,
                        enableSimpMusic,
                        enablePaxsenix,
                        enableBiniLyrics,
                        enableLrcRed,
                        enableMusixmatch,
                        enableLrclib,
                        enableKugou,
                        enableNetEase,
                        enableUnison,
                        enableGenius,
                    ).count { it }
                    PreferenceEntry(
                        modifier = Modifier.highlightSetting(
                            "lyrics_providers",
                            "lyrics_avid",
                            "lyrics_plus",
                            "lyrics_better",
                            "lyrics_simpmusic",
                            "lyrics_paxsenix",
                            "lyrics_binilyrics",
                            "lyrics_lrcred",
                            "lyrics_musixmatch",
                            "lyrics_lrclib",
                            "lyrics_kugou",
                            "lyrics_netease",
                            "lyrics_unison",
                            "lyrics_genius",
                        ),
                        title = { Text(stringResource(R.string.lyrics_providers)) },
                        description = "${stringResource(R.string.lyrics_providers_desc)} ($enabledCount/13)",
                        icon = { Icon(painterResource(R.drawable.lyrics), null) },
                        onClick = { showLyricsProvidersSheet = true }
                    )
                },
                {
                    PreferenceEntry(
                        modifier = Modifier.highlightSetting("lyrics_priority"),
                        title = { Text(stringResource(R.string.lyrics_provider_priority)) },
                        description = stringResource(R.string.lyrics_provider_priority_desc),
                        icon = { Icon(painterResource(R.drawable.list), null) },
                        onClick = { showReorderDialog = true }
                    )
                },
            )
        )

        SettingsGeneralCategory(
            title = stringResource(R.string.lyrics_category_display),
            items = listOf(
                {
                    EnumListPreference(
                        modifier = Modifier.highlightSetting("lyrics_text_position"),
                        title = { Text(stringResource(R.string.lyrics_text_position)) },
                        icon = { Icon(painterResource(R.drawable.format_align_center), null) },
                        selectedValue = lyricsPosition,
                        onValueSelected = onLyricsPositionChange,
                        valueText = {
                            when (it) {
                                LyricsPosition.LEFT -> stringResource(R.string.left)
                                LyricsPosition.CENTER -> stringResource(R.string.center)
                                LyricsPosition.RIGHT -> stringResource(R.string.right)
                            }
                        },
                    )
                },
                {
                    SwitchPreference(
                        modifier = Modifier.highlightSetting("lyrics_click_change"),
                        title = { Text(stringResource(R.string.lyrics_click_change)) },
                        icon = { Icon(painterResource(R.drawable.touch_app), null) },
                        checked = lyricsClick,
                        onCheckedChange = onLyricsClickChange,
                    )
                },
                {
                    SwitchPreference(
                        modifier = Modifier.highlightSetting("animate_lyrics"),
                        title = { Text(stringResource(R.string.animate_lyrics)) },
                        description = stringResource(R.string.animate_lyrics_desc),
                        icon = { Icon(painterResource(R.drawable.slow_motion_video), null) },
                        checked = animateLyrics,
                        onCheckedChange = onAnimateLyricsChange,
                    )
                },
                {
                    SwitchPreference(
                        modifier = Modifier.highlightSetting(
                            *(if (enableInstrumentalIndicator) {
                                arrayOf("enable_instrumental_indicator")
                            } else {
                                arrayOf("enable_instrumental_indicator", "instrumental_indicator_delay")
                            })
                        ),
                        title = { Text(stringResource(R.string.enable_instrumental_indicator)) },
                        description = stringResource(R.string.enable_instrumental_indicator_desc),
                        icon = { Icon(painterResource(R.drawable.ic_instrumental_indicator), null) },
                        checked = enableInstrumentalIndicator,
                        onCheckedChange = onEnableInstrumentalIndicatorChange,
                    )
                },
                {
                    AnimatedVisibility(visible = enableInstrumentalIndicator) {
                        Column {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 76.dp, end = 20.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                            )
                            PreferenceEntry(
                                modifier = Modifier.highlightSetting("instrumental_indicator_delay"),
                                title = { Text(stringResource(R.string.instrumental_indicator_delay)) },
                                description = stringResource(
                                    R.string.instrumental_indicator_delay_desc,
                                    instrumentalIndicatorDelaySeconds.coerceIn(3, 30),
                                ),
                                icon = { Icon(painterResource(R.drawable.ic_instrumental_delay), null) },
                                onClick = { showInstrumentalDelayDialog = true },
                            )
                        }
                    }
                },
            )
        )

        SettingsGeneralCategory(
            title = stringResource(R.string.lyrics_category_translation_romanization),
            items = listOf(
                {
                    SwitchPreference(
                        modifier = Modifier.highlightSetting("show_lyrics_translate_prompt"),
                        title = { Text(stringResource(R.string.show_lyrics_translate_prompt)) },
                        description = stringResource(R.string.show_lyrics_translate_prompt_desc),
                        icon = { Icon(painterResource(R.drawable.translate), null) },
                        checked = showLyricsTranslatePrompt,
                        onCheckedChange = onShowLyricsTranslatePromptChange,
                    )
                },
                {
                    SwitchPreference(
                        modifier = Modifier.highlightSetting("romanization_enable"),
                        title = { Text(stringResource(R.string.romanization_enable)) },
                        description = stringResource(R.string.romanization_enable_desc),
                        icon = { Icon(painterResource(R.drawable.auto_awesome), null) },
                        checked = enableLyricsRomanization,
                        onCheckedChange = onEnableLyricsRomanizationChange,
                    )
                },
                {
                    SwitchPreference(
                        modifier = Modifier.highlightSetting("romanization_cyrillic"),
                        title = { Text(stringResource(R.string.romanization_cyrillic_per_line)) },
                        description = stringResource(R.string.romanization_cyrillic_per_line_desc),
                        icon = { Icon(painterResource(R.drawable.text_fields), null) },
                        checked = romanizeCyrillicByLine,
                        onCheckedChange = onRomanizeCyrillicByLineChange,
                    )
                },
                {
                    val enabledCount = parsedRomanizeLanguages.count { it.value }
                    val totalCount = parsedRomanizeLanguages.size
                    PreferenceEntry(
                        modifier = Modifier.highlightSetting("romanization_languages"),
                        title = { Text(stringResource(R.string.romanization_languages)) },
                        description = "${stringResource(R.string.romanization_languages_desc)} ($enabledCount/$totalCount)",
                        icon = { Icon(painterResource(R.drawable.language), null) },
                        onClick = { showRomanizeLanguagesSheet = true }
                    )
                },
            )
        )
    }
}

@Composable
private fun getLyricsProviderDescription(providerName: String): String? {
    return when (providerName) {
        "AvidLyrics" -> stringResource(R.string.enable_avid_lyrics_desc)
        "LyricsPlus" -> stringResource(R.string.enable_lyrics_plus_desc)
        "BetterLyrics" -> stringResource(R.string.enable_better_lyrics_desc)
        "SimpMusic" -> stringResource(R.string.enable_simpmusic_desc)
        "Paxsenix" -> stringResource(R.string.enable_paxsenix_desc)
        "BiniLyrics" -> stringResource(R.string.enable_binilyrics_desc)
        "LrcRed" -> stringResource(R.string.enable_lrc_red_desc)
        "Musixmatch" -> stringResource(R.string.enable_musixmatch_desc)
        "LrcLib" -> stringResource(R.string.enable_lrclib_desc)
        "Kugou" -> stringResource(R.string.enable_kugou_desc)
        "NetEase" -> stringResource(R.string.enable_netease_desc)
        "Unison" -> stringResource(R.string.enable_unison_desc)
        "Genius" -> stringResource(R.string.enable_genius_desc)
        "YouTube Subtitle" -> stringResource(R.string.enable_yt_subtitle_desc)
        "YouTube Music" -> stringResource(R.string.enable_yt_music_lyrics_desc)
        else -> null
    }
}

@Composable
private fun romanizationLanguageLabel(language: String): String =
    when (language) {
        "Japanese" -> stringResource(R.string.romanization_lang_japanese)
        "Korean" -> stringResource(R.string.romanization_lang_korean)
        "Chinese" -> stringResource(R.string.romanization_lang_chinese)
        "Arabic" -> stringResource(R.string.romanization_lang_arabic)
        "Hindi" -> stringResource(R.string.romanization_lang_hindi)
        "Punjabi" -> stringResource(R.string.romanization_lang_punjabi)
        "Thai" -> stringResource(R.string.romanization_lang_thai)
        "Russian" -> stringResource(R.string.romanization_lang_russian)
        "Ukrainian" -> stringResource(R.string.romanization_lang_ukrainian)
        "Serbian" -> stringResource(R.string.romanization_lang_serbian)
        "Bulgarian" -> stringResource(R.string.romanization_lang_bulgarian)
        "Belarusian" -> stringResource(R.string.romanization_lang_belarusian)
        "Kyrgyz" -> stringResource(R.string.romanization_lang_kyrgyz)
        "Macedonian" -> stringResource(R.string.romanization_lang_macedonian)
        else -> language
    }

private fun romanizationLanguageMeta(language: String): Pair<String, String> =
    when (language) {
        "Japanese" -> "あ" to "日本語"
        "Korean" -> "가" to "한국어"
        "Chinese" -> "中" to "中文"
        "Arabic" -> "ع" to "العربية"
        "Hindi" -> "अ" to "हिन्दी"
        "Punjabi" -> "ਅ" to "ਪੰਜਾਬੀ"
        "Thai" -> "ก" to "ภาษาไทย"
        "Russian" -> "Я" to "Русский"
        "Ukrainian" -> "Ї" to "Українська"
        "Serbian" -> "Ђ" to "Српски"
        "Bulgarian" -> "Ж" to "Български"
        "Belarusian" -> "Ў" to "Беларуская"
        "Kyrgyz" -> "Ң" to "Кыргызча"
        "Macedonian" -> "Ѓ" to "Македонски"
        else -> language.take(1).uppercase() to language
    }

@Composable
fun RomanizationLanguagesBottomSheet(
    languages: Map<String, Boolean>,
    onDismiss: () -> Unit,
    onSave: (Map<String, Boolean>) -> Unit
) {
    var selectedMap by remember(languages) { mutableStateOf(languages) }
    var searchQuery by remember { mutableStateOf("") }
    val lazyListState = rememberLazyListState()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()
    val nestedScrollConnection = remember(sheetState) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset = if (available.y > 0f && sheetState.currentValue == SheetValue.Expanded) {
                Offset(0f, available.y)
            } else {
                Offset.Zero
            }
        }
    }
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val maxSheetHeight = (configuration.screenHeightDp * if (isLandscape) 0.85f else 0.78f).dp

    val enabledCount = selectedMap.values.count { it }
    val totalCount = selectedMap.size
    val allEnabled = totalCount > 0 && enabledCount == totalCount

    val allEntries = selectedMap.entries.toList()
    val filteredEntries = allEntries.filter { (lang, _) ->
        if (searchQuery.isBlank()) {
            true
        } else {
            val q = searchQuery.trim()
            val (_, nativeName) = romanizationLanguageMeta(lang)
            lang.contains(q, ignoreCase = true) || nativeName.contains(q, ignoreCase = true)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxSheetHeight)
                .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = if (isLandscape) 14.dp else 20.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.translate),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.romanization_languages),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.romanization_languages_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "$enabledCount/$totalCount",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                IconButton(
                    onClick = {
                        val target = !allEnabled
                        selectedMap = selectedMap.mapValues { target }
                    }
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    ) {
                        Icon(
                            painter = painterResource(if (allEnabled) R.drawable.deselect else R.drawable.select_all),
                            contentDescription = stringResource(
                                if (allEnabled) R.string.batch_export_deselect_all else R.string.select_all
                            ),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Search Bar
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.search),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.weight(1f),
                        decorationBox = { innerTextField ->
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.search),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                            }
                            innerTextField()
                        }
                    )
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            painter = painterResource(R.drawable.close),
                            contentDescription = stringResource(R.string.clear),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .clickable { searchQuery = "" }
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Language List
            if (filteredEntries.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .padding(vertical = 36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.search),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.no_results_found),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.try_another_term),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    state = lazyListState,
                    verticalArrangement = Arrangement.spacedBy(if (isLandscape) 8.dp else 3.dp),
                    contentPadding = PaddingValues(bottom = 4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .nestedScroll(nestedScrollConnection)
                ) {
                    if (isLandscape) {
                        items(
                            items = filteredEntries.chunked(2),
                            key = { row -> row.joinToString("_") { it.key } }
                        ) { rowEntries ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowEntries.forEach { (language, checked) ->
                                    RomanizationLanguageCard(
                                        language = language,
                                        checked = checked,
                                        shape = RoundedCornerShape(18.dp),
                                        compact = true,
                                        onToggle = { enabled ->
                                            selectedMap = selectedMap.toMutableMap().apply {
                                                this[language] = enabled
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (rowEntries.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = filteredEntries,
                            key = { _, item -> item.key }
                        ) { index, (language, checked) ->
                            val isFirst = index == 0
                            val isLast = index == filteredEntries.lastIndex
                            val shape = RoundedCornerShape(
                                topStart = if (isFirst) 20.dp else 6.dp,
                                topEnd = if (isFirst) 20.dp else 6.dp,
                                bottomStart = if (isLast) 20.dp else 6.dp,
                                bottomEnd = if (isLast) 20.dp else 6.dp
                            )
                            RomanizationLanguageCard(
                                language = language,
                                checked = checked,
                                shape = shape,
                                compact = false,
                                onToggle = { enabled ->
                                    selectedMap = selectedMap.toMutableMap().apply {
                                        this[language] = enabled
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Footer Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        coroutineScope.launch {
                            sheetState.hide()
                            onDismiss()
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text(
                        text = stringResource(android.R.string.cancel),
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Button(
                    onClick = {
                        coroutineScope.launch {
                            sheetState.hide()
                            onSave(selectedMap)
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text(
                        text = stringResource(R.string.save),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun RomanizationLanguageCard(
    language: String,
    checked: Boolean,
    shape: RoundedCornerShape,
    compact: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val (glyph, nativeName) = remember(language) { romanizationLanguageMeta(language) }

    val cardColor by animateColorAsState(
        targetValue = if (checked) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        animationSpec = tween(200),
        label = "romanization_card_bg"
    )
    val glyphBgColor by animateColorAsState(
        targetValue = if (checked) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        },
        animationSpec = tween(200),
        label = "romanization_glyph_bg"
    )
    val glyphTextColor by animateColorAsState(
        targetValue = if (checked) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(200),
        label = "romanization_glyph_fg"
    )

    Surface(
        onClick = { onToggle(!checked) },
        shape = shape,
        color = cardColor,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = if (compact) 10.dp else 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(glyphBgColor)
            ) {
                Text(
                    text = glyph,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = glyphTextColor
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = romanizationLanguageLabel(language),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = nativeName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.width(8.dp))

            Switch(
                checked = checked,
                onCheckedChange = onToggle,
                thumbContent = {
                    Icon(
                        painter = painterResource(id = if (checked) R.drawable.check else R.drawable.close),
                        contentDescription = null,
                        modifier = Modifier.size(SwitchDefaults.IconSize),
                        tint = if (checked) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    )
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.surface,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                    checkedBorderColor = MaterialTheme.colorScheme.primary,
                    uncheckedIconColor = MaterialTheme.colorScheme.surface,
                )
            )
        }
    }
}

@Composable
fun ReorderLyricsProvidersBottomSheet(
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
                        text = stringResource(R.string.lyrics_provider_priority),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.lyrics_provider_priority_desc),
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
                                        "AvidLyrics" -> stringResource(R.string.provider_avid_lyrics)
                                        "LyricsPlus" -> stringResource(R.string.provider_lyrics_plus)
                                        "BetterLyrics" -> stringResource(R.string.provider_better_lyrics)
                                        "SimpMusic" -> stringResource(R.string.provider_simpmusic)
                                        "Paxsenix" -> stringResource(R.string.provider_paxsenix)
                                        "BiniLyrics" -> stringResource(R.string.provider_binilyrics)
                                        "LrcRed" -> stringResource(R.string.provider_lrc_red)
                                        "Musixmatch" -> stringResource(R.string.provider_musixmatch)
                                        "LrcLib" -> stringResource(R.string.provider_lrclib)
                                        "Kugou" -> stringResource(R.string.provider_kugou)
                                        "NetEase" -> stringResource(R.string.provider_netease)
                                        "Unison" -> stringResource(R.string.provider_unison)
                                        "Genius" -> stringResource(R.string.provider_genius)
                                        "YouTube Subtitle" -> stringResource(R.string.provider_youtube_subtitle)
                                        "YouTube Music" -> stringResource(R.string.provider_youtube_music)
                                        else -> item
                                    }
                                    Text(
                                        text = displayName,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (index == 0) FontWeight.Bold else FontWeight.SemiBold
                                    )
                                    val desc = getLyricsProviderDescription(item)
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

@Composable
private fun InstrumentalIndicatorDelayDialog(
    initialSeconds: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit,
) {
    val defaultSeconds = 10
    val presets = listOf(5, 10, 15, 20)
    var sliderValue by remember(initialSeconds) { mutableFloatStateOf(initialSeconds.toFloat()) }
    val selectedSeconds = sliderValue.roundToInt().coerceIn(3, 30)
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 400.dp),
            shape = RoundedCornerShape(32.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(MaterialShapes.Cookie4Sided.toShape())
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_instrumental_delay),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(26.dp),
                    )
                }

                Spacer(Modifier.height(16.dp))

                Text(
                    text = stringResource(R.string.instrumental_indicator_delay),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(16.dp))

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        AnimatedContent(
                            targetState = selectedSeconds,
                            transitionSpec = { fadeIn(effectsSpec) togetherWith fadeOut(effectsSpec) },
                            label = "instrumentalDelayValue",
                        ) { seconds ->
                            Text(
                                text = stringResource(R.string.instrumental_indicator_delay_value, seconds),
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Text(
                            text = stringResource(R.string.instrumental_indicator_delay_desc, selectedSeconds),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                Slider(
                    value = sliderValue,
                    onValueChange = { sliderValue = it },
                    valueRange = 3f..30f,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.instrumental_indicator_delay_value, 3),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.instrumental_indicator_delay_value, 30),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                ) {
                    presets.forEachIndexed { index, preset ->
                        val shapes = when (index) {
                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            presets.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        }
                        ToggleButton(
                            checked = selectedSeconds == preset,
                            onCheckedChange = { sliderValue = preset.toFloat() },
                            shapes = shapes,
                            colors = ToggleButtonDefaults.colors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.instrumental_indicator_delay_value, preset),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.cancel),
                            maxLines = 1,
                        )
                    }

                    Button(
                        onClick = { onSave(selectedSeconds) },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.save),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }

                if (selectedSeconds != defaultSeconds) {
                    Spacer(Modifier.height(4.dp))
                    TextButton(
                        onClick = { sliderValue = defaultSeconds.toFloat() },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.reset),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
