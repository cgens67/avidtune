@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)

package com.cgens67.avidtune.ui.screens.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.media3.common.Player
import androidx.navigation.NavController
import com.cgens67.avidtune.LocalPlayerConnection
import com.cgens67.avidtune.R
import com.cgens67.avidtune.rememberAppSystemBarsInsets
import com.cgens67.avidtune.constants.AudioFadingKey
import com.cgens67.avidtune.constants.AudioNormalizationKey
import com.cgens67.avidtune.constants.AudioQuality
import com.cgens67.avidtune.constants.AudioQualityKey
import com.cgens67.avidtune.constants.AutoSkipNextOnErrorKey
import com.cgens67.avidtune.constants.CrossfadeCurve
import com.cgens67.avidtune.constants.CrossfadeCurveKey
import com.cgens67.avidtune.constants.CrossfadeCustomCurve
import com.cgens67.avidtune.constants.CrossfadeCustomCurveKey
import com.cgens67.avidtune.constants.CrossfadeDurationKey
import com.cgens67.avidtune.constants.CrossfadeEnabledKey
import com.cgens67.avidtune.constants.CrossfadeGaplessKey
import com.cgens67.avidtune.constants.CrossfadeManualSkipKey
import com.cgens67.avidtune.constants.EnableSaavnStreamingKey
import com.cgens67.avidtune.constants.PersistentQueueKey
import com.cgens67.avidtune.constants.PlaybackClientOrderKey
import com.cgens67.avidtune.constants.SaavnAudioQuality
import com.cgens67.avidtune.constants.SaavnAudioQualityKey
import com.cgens67.avidtune.constants.SeekIncrementKey
import com.cgens67.avidtune.constants.ShowMusicVideosKey
import com.cgens67.avidtune.constants.SkipSilenceKey
import com.cgens67.avidtune.constants.AbLoopEnabledKey
import com.cgens67.avidtune.constants.SponsorBlockCategoriesKey
import com.cgens67.avidtune.constants.SponsorBlockEnabledKey
import com.cgens67.avidtune.constants.StopMusicOnTaskClearKey
import com.cgens67.avidtune.models.SponsorBlock
import com.cgens67.avidtune.models.SponsorBlockCategory
import com.cgens67.avidtune.local.LocalAudioTagReader
import com.cgens67.avidtune.local.LocalMediaItem
import com.cgens67.avidtune.local.LocalMediaManager
import com.cgens67.avidtune.local.LocalMediaTechnicalDetails
import com.cgens67.avidtune.local.isLocalMediaId
import com.cgens67.avidtune.local.unwrapLocalMediaUri
import com.cgens67.avidtune.playback.PlayerConnection
import com.cgens67.avidtune.ui.component.CrossfadeCurvePreview
import com.cgens67.avidtune.ui.component.EnumListPreference
import com.cgens67.avidtune.ui.component.ListPreference
import com.cgens67.avidtune.ui.component.PreferenceEntry
import com.cgens67.avidtune.ui.component.SettingsGeneralCategory
import com.cgens67.avidtune.ui.component.SettingsPage
import com.cgens67.avidtune.ui.component.SwitchPreference
import com.cgens67.avidtune.ui.component.highlightSetting
import com.cgens67.avidtune.utils.YTPlayerUtils
import com.cgens67.avidtune.utils.rememberEnumPreference
import com.cgens67.avidtune.utils.rememberPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerSettings(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    highlightKey: String? = null,
) {
    val (audioQuality, onAudioQualityChange) = rememberEnumPreference(
        AudioQualityKey,
        defaultValue = AudioQuality.AUTO
    )
    val (enableSaavnStreaming, onEnableSaavnChange) = rememberPreference(
        EnableSaavnStreamingKey,
        defaultValue = false
    )
    val (saavnAudioQuality, onSaavnAudioQualityChange) = rememberEnumPreference(
        SaavnAudioQualityKey,
        defaultValue = SaavnAudioQuality.HIGH
    )
    var showSaavnDisclaimerDialog by remember { mutableStateOf(false) }

    val (showMusicVideos, onShowMusicVideosChange) = rememberPreference(
        ShowMusicVideosKey,
        defaultValue = true
    )
    val (seekIncrement, onSeekIncrementChange) = rememberPreference(
        SeekIncrementKey,
        defaultValue = 5
    )
    val (persistentQueue, onPersistentQueueChange) = rememberPreference(
        PersistentQueueKey,
        defaultValue = true
    )
    val (skipSilence, onSkipSilenceChange) = rememberPreference(
        SkipSilenceKey,
        defaultValue = false
    )
    val (sponsorBlockEnabled, onSponsorBlockEnabledChange) = rememberPreference(
        SponsorBlockEnabledKey,
        defaultValue = true
    )
    val (sponsorBlockCategoriesRaw, onSponsorBlockCategoriesRawChange) = rememberPreference(
        SponsorBlockCategoriesKey,
        defaultValue = SponsorBlock.serializeEnabledCategories(SponsorBlock.DEFAULT_ENABLED_CATEGORIES)
    )
    val selectedSponsorBlockCategories = remember(sponsorBlockCategoriesRaw) {
        SponsorBlock.parseEnabledCategories(sponsorBlockCategoriesRaw)
    }
    var showSponsorBlockCategoriesSheet by remember { mutableStateOf(false) }
    val (abLoopEnabled, onAbLoopEnabledChange) = rememberPreference(
        AbLoopEnabledKey,
        defaultValue = true
    )
    val (audioFading, onAudioFadingChange) = rememberPreference(
        AudioFadingKey,
        defaultValue = false
    )
    val (crossfadeEnabled, onCrossfadeEnabledChange) = rememberPreference(
        CrossfadeEnabledKey,
        defaultValue = false
    )
    val (crossfadeDuration, onCrossfadeDurationChange) = rememberPreference(
        CrossfadeDurationKey,
        defaultValue = 6f
    )
    val (crossfadeGapless, onCrossfadeGaplessChange) = rememberPreference(
        CrossfadeGaplessKey,
        defaultValue = true
    )
    val (crossfadeManualSkip, onCrossfadeManualSkipChange) = rememberPreference(
        CrossfadeManualSkipKey,
        defaultValue = false
    )
    val (crossfadeCurve, onCrossfadeCurveChange) = rememberEnumPreference(
        CrossfadeCurveKey,
        defaultValue = CrossfadeCurve.EASE_OUT_QUAD
    )
    val (crossfadeCustomCurveRaw, onCrossfadeCustomCurveRawChange) = rememberPreference(
        CrossfadeCustomCurveKey,
        defaultValue = CrossfadeCustomCurve.DEFAULT.encode()
    )
    val crossfadeCustomCurve = remember(crossfadeCustomCurveRaw) {
        CrossfadeCustomCurve.decode(crossfadeCustomCurveRaw)
    }
    val (audioNormalization, onAudioNormalizationChange) = rememberPreference(
        AudioNormalizationKey,
        defaultValue = true
    )
    val (autoSkipNextOnError, onAutoSkipNextOnErrorChange) = rememberPreference(
        AutoSkipNextOnErrorKey,
        defaultValue = false
    )
    val (stopMusicOnTaskClear, onStopMusicOnTaskClearChange) = rememberPreference(
        StopMusicOnTaskClearKey,
        defaultValue = false
    )

    val (showNerdStats, onShowNerdStatsChange) = rememberPreference(
        key = booleanPreferencesKey("dev_show_nerd_stats"),
        defaultValue = false
    )

    val defaultClientOrder = YTPlayerUtils.DEFAULT_CLIENT_FALLBACK_CHAIN
    val allClientKeys = (YTPlayerUtils.AVAILABLE_CLIENTS.keys + YTPlayerUtils.SPECIAL_PLAYBACK_SOURCES)

    val (clientOrderStr, onClientOrderChange) = rememberPreference(
        PlaybackClientOrderKey,
        defaultClientOrder.joinToString(",")
    )

    val currentClientOrder = remember(clientOrderStr, enableSaavnStreaming) {
        val saved = clientOrderStr.split(",").map { it.trim().uppercase() }.filter { it.isNotBlank() }
        val validSaved = saved.filter { it in allClientKeys }
        val missing = defaultClientOrder.filter { it !in validSaved }
        val merged = (validSaved + missing).distinct()
        if (enableSaavnStreaming) {
            listOf(YTPlayerUtils.CLIENT_JIOSAAVN) + merged.filterNot { it == YTPlayerUtils.CLIENT_JIOSAAVN }
        } else {
            merged
        }
    }
    var showClientReorderDialog by remember { mutableStateOf(false) }

    val playerConnection = LocalPlayerConnection.current

    if (showSponsorBlockCategoriesSheet) {
        SponsorBlockCategoriesSheet(
            selectedCategories = selectedSponsorBlockCategories,
            onSelectionChange = { updated ->
                onSponsorBlockCategoriesRawChange(SponsorBlock.serializeEnabledCategories(updated))
            },
            onDismiss = { showSponsorBlockCategoriesSheet = false },
        )
    }

    if (showSaavnDisclaimerDialog) {
        Dialog(
            onDismissRequest = { showSaavnDisclaimerDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                shape = RoundedCornerShape(32.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 420.dp),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(MaterialShapes.Cookie4Sided.toShape())
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.music_note),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(26.dp),
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                        ) {
                            Text(
                                text = stringResource(R.string.jiosaavn_quality_badge),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.jiosaavn_warning_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.info),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(20.dp),
                            )
                            Text(
                                text = stringResource(R.string.jiosaavn_warning_message),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.jiosaavn_fallback_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedButton(
                            onClick = { showSaavnDisclaimerDialog = false },
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("jiosaavn_cancel_enable"),
                        ) {
                            Text(
                                text = stringResource(android.R.string.cancel),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Button(
                            onClick = {
                                onEnableSaavnChange(true)
                                val pinnedTop = listOf(YTPlayerUtils.CLIENT_JIOSAAVN) +
                                    currentClientOrder.filterNot { it == YTPlayerUtils.CLIENT_JIOSAAVN }
                                onClientOrderChange(pinnedTop.joinToString(","))
                                showSaavnDisclaimerDialog = false
                            },
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("jiosaavn_confirm_enable"),
                        ) {
                            Text(
                                text = stringResource(R.string.jiosaavn_enable_confirm),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showClientReorderDialog) {
        ReorderPlaybackClientsBottomSheet(
            currentOrder = currentClientOrder,
            defaultOrder = defaultClientOrder,
            isSaavnEnabled = enableSaavnStreaming,
            onDismiss = { showClientReorderDialog = false },
            onSave = { newOrder ->
                val sanitized = if (enableSaavnStreaming) {
                    listOf(YTPlayerUtils.CLIENT_JIOSAAVN) + newOrder.filterNot { it == YTPlayerUtils.CLIENT_JIOSAAVN }
                } else {
                    newOrder
                }
                onClientOrderChange(sanitized.joinToString(","))
                showClientReorderDialog = false
            }
        )
    }

    SettingsPage(
        title = stringResource(R.string.player_and_audio),
        navController = navController,
        scrollBehavior = scrollBehavior,
        highlightKey = highlightKey
    ) {
        SettingsGeneralCategory(
            title = stringResource(R.string.player),
            items = listOf(
                {
                    EnumListPreference(
                        modifier = Modifier.highlightSetting("audio_quality"),
                        title = { Text(stringResource(R.string.audio_quality)) },
                        icon = { Icon(painterResource(R.drawable.graphic_eq), null) },
                        selectedValue = audioQuality,
                        onValueSelected = onAudioQualityChange,
                        valueText = {
                            when (it) {
                                AudioQuality.AUTO -> stringResource(R.string.audio_quality_auto)
                                AudioQuality.HIGH -> stringResource(R.string.audio_quality_high)
                                AudioQuality.MEDIUM -> stringResource(R.string.audio_quality_medium)
                                AudioQuality.LOW -> stringResource(R.string.audio_quality_low)
                            }
                        }
                    )
                },
                {
                    Column {
                        SwitchPreference(
                            title = { Text(stringResource(R.string.enable_jiosaavn)) },
                            description = stringResource(R.string.enable_jiosaavn_desc),
                            icon = { Icon(painterResource(R.drawable.music_note), null) },
                            checked = enableSaavnStreaming,
                            onCheckedChange = { checked ->
                                if (checked) {
                                    showSaavnDisclaimerDialog = true
                                } else {
                                    onEnableSaavnChange(false)
                                    val movedToBottom = currentClientOrder.filterNot { it == YTPlayerUtils.CLIENT_JIOSAAVN } +
                                        YTPlayerUtils.CLIENT_JIOSAAVN
                                    onClientOrderChange(movedToBottom.joinToString(","))
                                }
                            },
                            modifier = Modifier
                                .highlightSetting(
                                    *(if (enableSaavnStreaming) arrayOf("enable_jiosaavn") else arrayOf("enable_jiosaavn", "jiosaavn_quality"))
                                )
                                .testTag("jiosaavn_enable_switch")
                        )
                        AnimatedVisibility(
                            visible = enableSaavnStreaming,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 76.dp, end = 20.dp),
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                                )
                                EnumListPreference(
                                    modifier = Modifier.highlightSetting("jiosaavn_quality"),
                                    title = { Text(stringResource(R.string.jiosaavn_audio_quality)) },
                                    icon = { Icon(painterResource(R.drawable.tune), null) },
                                    selectedValue = saavnAudioQuality,
                                    onValueSelected = onSaavnAudioQualityChange,
                                    valueText = {
                                        when (it) {
                                            SaavnAudioQuality.HIGH -> stringResource(R.string.saavn_quality_high)
                                            SaavnAudioQuality.MEDIUM -> stringResource(R.string.saavn_quality_medium)
                                            SaavnAudioQuality.LOW -> stringResource(R.string.saavn_quality_low)
                                        }
                                    }
                                )
                            }
                        }
                    }
                },
                {
                    SwitchPreference(
                        modifier = Modifier.highlightSetting("show_music_videos"),
                        title = { Text(stringResource(R.string.show_music_videos)) },
                        description = stringResource(R.string.show_music_videos_desc),
                        icon = { Icon(painterResource(R.drawable.play), null) },
                        checked = showMusicVideos,
                        onCheckedChange = onShowMusicVideosChange
                    )
                },
                {
                    PreferenceEntry(
                        modifier = Modifier.highlightSetting("playback_fallback_priority"),
                        title = { Text(stringResource(R.string.playback_fallback_priority)) },
                        description = stringResource(R.string.playback_fallback_priority_desc),
                        icon = { Icon(painterResource(R.drawable.list), null) },
                        onClick = { showClientReorderDialog = true }
                    )
                },
                {
                    ListPreference(
                        modifier = Modifier.highlightSetting("double_tap_to_seek"),
                        title = { Text(stringResource(R.string.double_tap_to_seek)) },
                        icon = { Icon(painterResource(R.drawable.touch_app), null) },
                        selectedValue = seekIncrement,
                        values = listOf(5, 10, 15, 30),
                        valueText = { pluralStringResource(R.plurals.seconds, it, it) },
                        onValueSelected = onSeekIncrementChange
                    )
                },
                {
                    SwitchPreference(
                        modifier = Modifier.highlightSetting("skip_silence"),
                        title = { Text(stringResource(R.string.skip_silence)) },
                        icon = { Icon(painterResource(R.drawable.ic_skip_silence), null) },
                        checked = skipSilence,
                        onCheckedChange = onSkipSilenceChange
                    )
                },
                {
                    SwitchPreference(
                        modifier = Modifier.highlightSetting("enable_sponsorblock"),
                        title = { Text(stringResource(R.string.enable_sponsorblock)) },
                        description = stringResource(R.string.enable_sponsorblock_desc),
                        icon = { Icon(painterResource(R.drawable.block), null) },
                        checked = sponsorBlockEnabled,
                        onCheckedChange = onSponsorBlockEnabledChange
                    )
                },
                {
                    val totalCategories = SponsorBlockCategory.entries.size
                    val selectedCount = selectedSponsorBlockCategories.size
                    val categoriesSummary = when (selectedCount) {
                        0 -> stringResource(R.string.sponsorblock_categories_desc_none)
                        totalCategories -> stringResource(R.string.sponsorblock_categories_desc_all, totalCategories)
                        else -> stringResource(R.string.sponsorblock_categories_desc_count, selectedCount, totalCategories)
                    }
                    PreferenceEntry(
                        modifier = Modifier
                            .highlightSetting("sponsorblock_categories")
                            .testTag("settings_sponsorblock_categories"),
                        title = { Text(stringResource(R.string.sponsorblock_categories)) },
                        description = categoriesSummary,
                        icon = { Icon(painterResource(R.drawable.tune), null) },
                        isEnabled = sponsorBlockEnabled,
                        onClick = { showSponsorBlockCategoriesSheet = true }
                    )
                },
                {
                    SwitchPreference(
                        modifier = Modifier
                            .highlightSetting("ab_loop")
                            .testTag("settings_ab_loop_switch"),
                        title = { Text(stringResource(R.string.ab_loop_setting_title)) },
                        description = stringResource(R.string.ab_loop_setting_desc),
                        icon = { Icon(painterResource(R.drawable.repeat), null) },
                        checked = abLoopEnabled,
                        onCheckedChange = onAbLoopEnabledChange
                    )
                },
                {
                    SwitchPreference(
                        modifier = Modifier.highlightSetting("premium_audio_fading"),
                        title = { Text(stringResource(R.string.premium_audio_fading)) },
                        description = stringResource(R.string.premium_audio_fading_desc),
                        icon = { Icon(painterResource(R.drawable.graphic_eq), null) },
                        checked = audioFading,
                        onCheckedChange = onAudioFadingChange
                    )
                },
                {
                    Column {
                        var sliderDuration by remember(crossfadeDuration) {
                            mutableFloatStateOf(crossfadeDuration.coerceIn(0.5f, 12f))
                        }
                        val formattedDuration = remember(sliderDuration) {
                            val snapped = (sliderDuration * 2f).roundToInt() / 2f
                            if (snapped % 1f == 0f) "${snapped.toInt()}s"
                            else String.format(Locale.US, "%.1fs", snapped)
                        }
                        SwitchPreference(
                            title = { Text(stringResource(R.string.crossfade)) },
                            description = stringResource(R.string.crossfade_desc),
                            icon = { Icon(painterResource(R.drawable.line_curve), null) },
                            checked = crossfadeEnabled,
                            onCheckedChange = onCrossfadeEnabledChange,
                            modifier = Modifier
                                .highlightSetting(
                                    *(if (crossfadeEnabled) {
                                        arrayOf("crossfade")
                                    } else {
                                        arrayOf(
                                            "crossfade",
                                            "crossfade_duration",
                                            "crossfade_gapless",
                                            "crossfade_manual_skip",
                                            "crossfade_curve",
                                        )
                                    })
                                )
                                .testTag("crossfade_enable_switch")
                        )
                        AnimatedVisibility(
                            visible = crossfadeEnabled,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 76.dp, end = 20.dp),
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .highlightSetting("crossfade_duration")
                                        .padding(horizontal = 20.dp, vertical = 12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.waves),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Spacer(Modifier.width(20.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.crossfade_duration),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = stringResource(R.string.crossfade_duration_desc),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = formattedDuration,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Slider(
                                        value = sliderDuration,
                                        onValueChange = { raw ->
                                            val snapped = (raw * 2f).roundToInt() / 2f
                                            sliderDuration = snapped.coerceIn(0.5f, 12f)
                                        },
                                        onValueChangeFinished = {
                                            onCrossfadeDurationChange(sliderDuration.coerceIn(0.5f, 12f))
                                        },
                                        valueRange = 0.5f..12f,
                                        steps = 22,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 44.dp)
                                            .testTag("crossfade_duration_slider")
                                    )
                                }
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 76.dp, end = 20.dp),
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                                )
                                SwitchPreference(
                                    modifier = Modifier
                                        .highlightSetting("crossfade_gapless")
                                        .testTag("crossfade_gapless_switch"),
                                    title = { Text(stringResource(R.string.crossfade_gapless)) },
                                    description = stringResource(R.string.crossfade_gapless_desc),
                                    icon = { Icon(painterResource(R.drawable.album), null) },
                                    checked = crossfadeGapless,
                                    onCheckedChange = onCrossfadeGaplessChange
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 76.dp, end = 20.dp),
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                                )
                                SwitchPreference(
                                    modifier = Modifier
                                        .highlightSetting("crossfade_manual_skip")
                                        .testTag("crossfade_manual_skip_switch"),
                                    title = { Text(stringResource(R.string.crossfade_manual_skip)) },
                                    description = stringResource(R.string.crossfade_manual_skip_desc),
                                    icon = { Icon(painterResource(R.drawable.skip_next), null) },
                                    checked = crossfadeManualSkip,
                                    onCheckedChange = onCrossfadeManualSkipChange
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 76.dp, end = 20.dp),
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                                )
                                EnumListPreference(
                                    modifier = Modifier.highlightSetting("crossfade_curve"),
                                    title = { Text(stringResource(R.string.crossfade_curve)) },
                                    icon = { Icon(painterResource(R.drawable.tune), null) },
                                    selectedValue = crossfadeCurve,
                                    onValueSelected = onCrossfadeCurveChange,
                                    valueText = {
                                        when (it) {
                                            CrossfadeCurve.EQUAL_POWER -> stringResource(R.string.crossfade_curve_entry_equal_power)
                                            CrossfadeCurve.EASE_OUT_QUAD -> stringResource(R.string.crossfade_curve_entry_ease_out_quad)
                                            CrossfadeCurve.EASE_OUT_CUBIC -> stringResource(R.string.crossfade_curve_entry_ease_out_cubic)
                                            CrossfadeCurve.SMOOTHSTEP -> stringResource(R.string.crossfade_curve_entry_smoothstep)
                                            CrossfadeCurve.CUSTOM -> stringResource(R.string.crossfade_curve_entry_custom)
                                        }
                                    }
                                )
                                CrossfadeCurvePreview(
                                    curve = crossfadeCurve,
                                    durationSeconds = sliderDuration,
                                    customCurve = crossfadeCustomCurve,
                                    onCustomCurveChange = { updated ->
                                        onCrossfadeCustomCurveRawChange(updated.encode())
                                    },
                                    onCustomizeClick = {
                                        val seeded = CrossfadeCustomCurve.fromPreset(crossfadeCurve)
                                        onCrossfadeCustomCurveRawChange(seeded.encode())
                                        onCrossfadeCurveChange(CrossfadeCurve.CUSTOM)
                                    },
                                    modifier = Modifier
                                        .padding(horizontal = 20.dp, vertical = 8.dp)
                                        .padding(bottom = 8.dp)
                                )
                                Text(
                                    text = stringResource(R.string.crossfade_together_note),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 14.dp)
                                )
                            }
                        }
                    }
                },
                {
                    SwitchPreference(
                        modifier = Modifier.highlightSetting("audio_normalization"),
                        title = { Text(stringResource(R.string.audio_normalization)) },
                        icon = { Icon(painterResource(R.drawable.volume_up), null) },
                        checked = audioNormalization,
                        onCheckedChange = onAudioNormalizationChange
                    )
                },
            )
        )

        SettingsGeneralCategory(
            title = stringResource(R.string.queue),
            items = listOf(
                {
                    SwitchPreference(
                        modifier = Modifier.highlightSetting("persistent_queue"),
                        title = { Text(stringResource(R.string.persistent_queue)) },
                        description = stringResource(R.string.persistent_queue_desc),
                        icon = { Icon(painterResource(R.drawable.queue_music), null) },
                        checked = persistentQueue,
                        onCheckedChange = onPersistentQueueChange
                    )
                },
                {
                    SwitchPreference(
                        modifier = Modifier.highlightSetting("auto_skip_next_on_error"),
                        title = { Text(stringResource(R.string.auto_skip_next_on_error)) },
                        description = stringResource(R.string.auto_skip_next_on_error_desc),
                        icon = { Icon(painterResource(R.drawable.skip_next), null) },
                        checked = autoSkipNextOnError,
                        onCheckedChange = onAutoSkipNextOnErrorChange
                    )
                },
            )
        )

        SettingsGeneralCategory(
            title = stringResource(R.string.misc),
            items = listOf(
                {
                    SwitchPreference(
                        modifier = Modifier.highlightSetting("stop_music_on_task_clear"),
                        title = { Text(stringResource(R.string.stop_music_on_task_clear)) },
                        icon = { Icon(painterResource(R.drawable.clear_all), null) },
                        checked = stopMusicOnTaskClear,
                        onCheckedChange = onStopMusicOnTaskClearChange
                    )
                },
                {
                    SwitchPreference(
                        modifier = Modifier.highlightSetting("show_nerd_stats"),
                        title = { Text(stringResource(R.string.show_nerd_stats)) },
                        description = stringResource(R.string.show_nerd_stats_desc),
                        icon = { Icon(painterResource(R.drawable.info), null) },
                        checked = showNerdStats,
                        onCheckedChange = onShowNerdStatsChange
                    )
                }
            )
        )

        AnimatedVisibility(
            visible = showNerdStats && playerConnection != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Spacer(modifier = Modifier.height(8.dp))
                NerdStatsSection(playerConnection = playerConnection)
            }
        }
    }
}

@Composable
private fun getPlaybackClientDisplayName(clientName: String): String {
    val cleanKey = clientName.trim().substringBefore(" (").substringBefore("__").trim().uppercase()
    return when (cleanKey) {
        "WEB_REMIX" -> stringResource(R.string.client_name_web_remix)
        "TVHTML5_SIMPLY" -> stringResource(R.string.client_name_tvhtml5_simply)
        "WEB_CREATOR" -> stringResource(R.string.client_name_web_creator)
        "WEB_KIDS" -> stringResource(R.string.client_name_web_kids)
        "ANDROID_KIDS" -> stringResource(R.string.client_name_android_kids)
        "IOS_PRODUCER" -> stringResource(R.string.client_name_ios_producer)
        "TVHTML5_SAMSUNG" -> stringResource(R.string.client_name_tvhtml5_samsung)
        "VISIONOS" -> stringResource(R.string.client_name_visionos)
        YTPlayerUtils.CLIENT_ALTERNATIVE_STREAMS -> stringResource(R.string.client_name_alternative_streams)
        YTPlayerUtils.CLIENT_JIOSAAVN -> stringResource(R.string.client_name_jiosaavn)
        else -> YTPlayerUtils.AVAILABLE_CLIENTS[cleanKey]?.friendlyName
            ?: YTPlayerUtils.AVAILABLE_CLIENTS[cleanKey]?.clientName
            ?: clientName
    }
}

@Composable
private fun getPlaybackClientDescription(clientName: String): String {
    return when (clientName.trim().uppercase()) {
        "WEB_REMIX" -> stringResource(R.string.client_desc_web_remix)
        "TVHTML5_SIMPLY" -> stringResource(R.string.client_desc_tvhtml5_simply)
        "WEB_CREATOR" -> stringResource(R.string.client_desc_web_creator)
        "WEB_KIDS" -> stringResource(R.string.client_desc_web_kids)
        "ANDROID_KIDS" -> stringResource(R.string.client_desc_android_kids)
        "IOS_PRODUCER" -> stringResource(R.string.client_desc_ios_producer)
        "TVHTML5_SAMSUNG" -> stringResource(R.string.client_desc_tvhtml5_samsung)
        "VISIONOS" -> stringResource(R.string.client_desc_visionos)
        YTPlayerUtils.CLIENT_ALTERNATIVE_STREAMS -> stringResource(R.string.client_desc_alternative_streams)
        YTPlayerUtils.CLIENT_JIOSAAVN -> stringResource(R.string.client_desc_jiosaavn)
        else -> YTPlayerUtils.AVAILABLE_CLIENTS[clientName]?.friendlyName
            ?: YTPlayerUtils.AVAILABLE_CLIENTS[clientName]?.clientName
            ?: stringResource(R.string.youtube_client)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReorderPlaybackClientsBottomSheet(
    currentOrder: List<String>,
    defaultOrder: List<String>,
    isSaavnEnabled: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit
) {
    val list = remember(currentOrder, isSaavnEnabled) {
        val initial = if (isSaavnEnabled) {
            listOf(YTPlayerUtils.CLIENT_JIOSAAVN) + currentOrder.filterNot { it == YTPlayerUtils.CLIENT_JIOSAAVN }
        } else {
            currentOrder
        }
        initial.toMutableStateList()
    }
    val lazyListState = rememberLazyListState()
    val reorderableState = rememberReorderableLazyListState(lazyListState) { from, to ->
        if (isSaavnEnabled && (from.index == 0 || to.index == 0)) {
            return@rememberReorderableLazyListState
        }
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
                        text = stringResource(R.string.playback_fallback_priority),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.playback_fallback_priority_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = {
                        list.clear()
                        if (isSaavnEnabled) {
                            list.add(YTPlayerUtils.CLIENT_JIOSAAVN)
                            list.addAll(defaultOrder.filterNot { it == YTPlayerUtils.CLIENT_JIOSAAVN })
                        } else {
                            list.addAll(defaultOrder)
                        }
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
                        val isLockedTop = isSaavnEnabled && item == YTPlayerUtils.CLIENT_JIOSAAVN && index == 0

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
                                    val displayName = getPlaybackClientDisplayName(item)
                                    Text(
                                        text = displayName,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (index == 0) FontWeight.Bold else FontWeight.SemiBold
                                    )
                                    val desc = if (isLockedTop) {
                                        stringResource(R.string.client_desc_jiosaavn_pinned)
                                    } else {
                                        getPlaybackClientDescription(item)
                                    }
                                    if (desc.isNotBlank()) {
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = desc,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isLockedTop) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                if (isLockedTop) {
                                    Icon(
                                        painter = painterResource(R.drawable.lock),
                                        contentDescription = stringResource(R.string.client_locked_top_desc),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .padding(8.dp)
                                            .testTag("jiosaavn_priority_lock_icon")
                                    )
                                } else {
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
private fun NerdStatsSection(playerConnection: PlayerConnection?) {
    if (playerConnection == null) return

    val context = LocalContext.current
    val currentFormat by playerConnection.currentFormat.collectAsState(initial = null)
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val playbackClient by playerConnection.currentPlaybackClient.collectAsState()
    val isLivePlayback by playerConnection.isLivePlayback.collectAsState()
    val player = playerConnection.player

    val isLocalTrack = remember(mediaMetadata?.id) { isLocalMediaId(mediaMetadata?.id) }
    val localUri = remember(mediaMetadata?.id) { unwrapLocalMediaUri(mediaMetadata?.id) }
    var localDetails by remember(mediaMetadata?.id) { mutableStateOf<LocalMediaTechnicalDetails?>(null) }
    var localCachedItem by remember(mediaMetadata?.id) { mutableStateOf<LocalMediaItem?>(null) }
    var isLocalLoading by remember(mediaMetadata?.id) { mutableStateOf(isLocalTrack) }

    LaunchedEffect(mediaMetadata?.id, isLocalTrack) {
        if (!isLocalTrack) {
            localDetails = null
            localCachedItem = null
            isLocalLoading = false
            return@LaunchedEffect
        }
        isLocalLoading = true
        try {
            withContext(Dispatchers.IO) {
                val items = runCatching { LocalMediaManager.loadItems(context) }.getOrDefault(emptyList())
                localCachedItem = items.firstOrNull {
                    it.playbackMediaId == mediaMetadata?.id || it.uriString == localUri?.toString()
                }
                if (localUri != null) {
                    localDetails = runCatching {
                        LocalAudioTagReader.inspectLocalMedia(context, localUri)
                    }.getOrNull()
                }
            }
        } finally {
            isLocalLoading = false
        }
    }

    var bufferPercentage by remember { mutableIntStateOf(0) }
    var bufferedPosition by remember { mutableLongStateOf(0L) }
    var currentPosition by remember { mutableLongStateOf(0L) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var playbackPitch by remember { mutableFloatStateOf(1.0f) }

    LaunchedEffect(Unit) {
        while (isActive) {
            bufferPercentage = player.bufferedPercentage
            bufferedPosition = player.bufferedPosition
            currentPosition = player.currentPosition
            playbackSpeed = player.playbackParameters.speed
            playbackPitch = player.playbackParameters.pitch
            delay(500)
        }
    }

    val cleanClientName = playbackClient?.let { raw ->
        val extracted = if (raw.contains("clientName=")) {
            raw.substringAfter("clientName=").substringBefore(",").substringBefore(")")
        } else {
            raw
        }.trim()
        val suffix = extracted.indexOf(" (").takeIf { it >= 0 }?.let { extracted.substring(it) }.orEmpty()
        getPlaybackClientDisplayName(extracted) + suffix
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(R.drawable.graphic_eq),
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Column {
                    Text(
                        text = stringResource(R.string.nerd_stats),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(R.string.nerd_stats_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            if (mediaMetadata != null) {
                NerdStatCard(
                    icon = R.drawable.music_note,
                    label = stringResource(R.string.track),
                    value = mediaMetadata?.title ?: stringResource(R.string.no_track_playing),
                    accentColor = MaterialTheme.colorScheme.primary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    NerdStatChip(
                        icon = R.drawable.play,
                        label = stringResource(R.string.playback_client),
                        value = if (isLocalTrack) {
                            stringResource(R.string.local_files)
                        } else {
                            cleanClientName ?: stringResource(R.string.unknown)
                        },
                        modifier = Modifier.weight(1f),
                        valueColor = MaterialTheme.colorScheme.primary
                    )

                    val isHlsLive = isLivePlayback || currentFormat?.mimeType.equals("application/x-mpegURL", ignoreCase = true)
                    val codecValue = when {
                        isHlsLive -> "HLS (${stringResource(R.string.live_badge)})"
                        isLocalTrack -> localDetails?.audioCodec?.takeIf { it.isNotBlank() }
                            ?: LocalAudioTagReader.inferCodecFromMime(
                                localDetails?.mimeType ?: localCachedItem?.mimeType
                            )
                            ?: localCachedItem?.formatBadge?.takeIf { it.isNotBlank() }
                            ?: stringResource(R.string.unknown)
                        else -> currentFormat?.mimeType?.substringAfter("/")?.uppercase()
                            ?: stringResource(R.string.unknown)
                    }
                    NerdStatChip(
                        icon = R.drawable.graphic_eq,
                        label = stringResource(R.string.codec),
                        value = codecValue,
                        modifier = Modifier.weight(1f)
                    )
                }

                val showLocalMetrics = isLocalTrack && (!isLocalLoading || localDetails != null || localCachedItem != null)
                if (currentFormat != null || showLocalMetrics) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val bitrateKbps = if (isLocalTrack) {
                            localDetails?.bitrateBps?.let { it / 1000 } ?: 0
                        } else {
                            currentFormat?.bitrate?.let { it / 1000 } ?: 0
                        }
                        NerdStatChip(
                            icon = R.drawable.graphic_eq,
                            label = stringResource(R.string.bitrate),
                            value = if (bitrateKbps > 0) stringResource(R.string.format_kbps, bitrateKbps) else stringResource(R.string.unknown),
                            modifier = Modifier.weight(1f)
                        )

                        val sampleRateKhz = if (isLocalTrack) {
                            localDetails?.sampleRateHz?.let { (it / 1000.0).roundToInt() } ?: 0
                        } else {
                            currentFormat?.sampleRate?.let { (it / 1000.0).roundToInt() } ?: 0
                        }
                        NerdStatChip(
                            icon = R.drawable.graphic_eq,
                            label = stringResource(R.string.sample_rate),
                            value = if (sampleRateKhz > 0) stringResource(R.string.format_khz, sampleRateKhz) else stringResource(R.string.unknown),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val sizeBytes = if (isLocalTrack) {
                            localDetails?.sizeBytes?.takeIf { it > 0L }
                                ?: localCachedItem?.sizeBytes?.takeIf { it > 0L }
                        } else {
                            currentFormat?.contentLength?.toLong()?.takeIf { it > 0L }
                        }
                        NerdStatChip(
                            icon = R.drawable.storage,
                            label = stringResource(R.string.size),
                            value = if (isLivePlayback) {
                                stringResource(R.string.streaming_live)
                            } else {
                                sizeBytes?.let {
                                    stringResource(R.string.format_mb, String.format(Locale.US, "%.2f", it / 1024.0 / 1024.0))
                                } ?: stringResource(R.string.unknown)
                            },
                            modifier = Modifier.weight(1f)
                        )

                        val pitchVal = String.format(Locale.US, "%.2fx", playbackPitch)
                        NerdStatChip(
                            icon = R.drawable.discover_tune,
                            label = stringResource(R.string.pitch),
                            value = pitchVal,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LinearWavyProgressIndicator(
                                modifier = Modifier.size(24.dp),
                            )
                            Text(
                                text = stringResource(R.string.loading_format_details),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                val bufferDuration = ((bufferedPosition - currentPosition) / 1000.0).roundToInt()
                val bufferProgress by animateFloatAsState(
                    targetValue = bufferPercentage / 100f,
                    animationSpec = tween(300),
                    label = "buffer"
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.buffer_health),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(R.string.buffer_health_stats, bufferPercentage, bufferDuration),
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    LinearWavyProgressIndicator(
                        progress = { bufferProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = when {
                            bufferPercentage > 70 -> Color(0xFF43B581)
                            bufferPercentage > 30 -> MaterialTheme.colorScheme.tertiary
                            else -> MaterialTheme.colorScheme.error
                        },
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val playbackStateText = when (player.playbackState) {
                        Player.STATE_IDLE -> stringResource(R.string.state_idle)
                        Player.STATE_BUFFERING -> stringResource(R.string.state_buffering)
                        Player.STATE_READY -> stringResource(R.string.state_ready)
                        Player.STATE_ENDED -> stringResource(R.string.state_ended)
                        else -> stringResource(R.string.unknown)
                    }

                    val stateColor = when (player.playbackState) {
                        Player.STATE_READY -> Color(0xFF43B581)
                        Player.STATE_BUFFERING -> MaterialTheme.colorScheme.tertiary
                        Player.STATE_IDLE -> MaterialTheme.colorScheme.outline
                        else -> MaterialTheme.colorScheme.error
                    }

                    NerdStatChip(
                        icon = R.drawable.info,
                        label = stringResource(R.string.state),
                        value = playbackStateText,
                        modifier = Modifier.weight(1f),
                        valueColor = stateColor
                    )

                    NerdStatChip(
                        icon = R.drawable.graphic_eq,
                        label = stringResource(R.string.speed),
                        value = stringResource(R.string.format_speed, playbackSpeed),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.token),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = stringResource(R.string.media_id),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = mediaMetadata?.id?.take(16)?.plus("...") ?: stringResource(R.string.n_a),
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.music_note),
                            contentDescription = null,
                            modifier = Modifier
                                .size(48.dp)
                                .alpha(0.5f),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(R.string.no_track_playing),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NerdStatCard(
    icon: Int,
    label: String,
    value: String,
    accentColor: Color
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = accentColor.copy(alpha = 0.1f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = accentColor.copy(alpha = 0.2f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(icon),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = accentColor
                    )
                }
            }
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun NerdStatChip(
    icon: Int,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SponsorBlockCategoriesSheet(
    selectedCategories: Set<String>,
    onSelectionChange: (Set<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var isDismissing by remember { mutableStateOf(false) }

    val dismissAnimated: () -> Unit = {
        if (!isDismissing) {
            isDismissing = true
            scope.launch {
                sheetState.hide()
            }.invokeOnCompletion {
                if (!sheetState.isVisible) {
                    onDismiss()
                } else {
                    isDismissing = false
                }
            }
        }
    }

    val categories = SponsorBlockCategory.entries
    val selectedCount = selectedCategories.size
    val totalCount = categories.size
    val actionButtonShapes = ButtonDefaults.shapes(
        shape = CircleShape,
        pressedShape = RoundedCornerShape(12.dp),
    )
    val primaryButtonShapes = ButtonDefaults.shapes(
        shape = CircleShape,
        pressedShape = RoundedCornerShape(14.dp),
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { BottomSheetDefaults.DragHandle() },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .windowInsetsPadding(
                    rememberAppSystemBarsInsets().only(
                        WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal
                    )
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Expressive header with icon badge, title, subtitle, and live count pill
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.fast_forward),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Text(
                        text = stringResource(R.string.sponsorblock_categories),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        AnimatedContent(
                            targetState = "$selectedCount/$totalCount",
                            transitionSpec = {
                                (fadeIn(tween(150)) + scaleIn(initialScale = 0.85f)) togetherWith
                                    (fadeOut(tween(120)) + scaleOut(targetScale = 0.85f))
                            },
                            label = "sbCount",
                        ) { countText ->
                            Text(
                                text = countText,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            )
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.sponsorblock_categories_sheet_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 2.dp),
                )
            }

            // Balanced quick-action pill buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalButton(
                    onClick = { onSelectionChange(SponsorBlock.ALL_CATEGORY_KEYS) },
                    enabled = selectedCount < totalCount,
                    shapes = actionButtonShapes,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("sb_select_all_button"),
                ) {
                    Text(
                        text = stringResource(R.string.sponsorblock_select_all),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = { onSelectionChange(emptySet()) },
                    enabled = selectedCount > 0,
                    shapes = actionButtonShapes,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("sb_clear_all_button"),
                ) {
                    Text(
                        text = stringResource(R.string.sponsorblock_clear_all),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // M3 Expressive connected segmented category group with morphing corners
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                categories.forEachIndexed { index, category ->
                    val isChecked = category.apiKey in selectedCategories
                    val isFirst = index == 0
                    val isLast = index == categories.lastIndex

                    val innerRadius by animateDpAsState(
                        targetValue = if (isChecked) 16.dp else 6.dp,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium,
                        ),
                        label = "sbItemInnerRadius",
                    )
                    val topCorner = if (isFirst) 24.dp else innerRadius
                    val bottomCorner = if (isLast) 24.dp else innerRadius
                    val itemShape = RoundedCornerShape(
                        topStart = topCorner,
                        topEnd = topCorner,
                        bottomStart = bottomCorner,
                        bottomEnd = bottomCorner,
                    )

                    val containerColor by animateColorAsState(
                        targetValue = if (isChecked) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        animationSpec = tween(durationMillis = 180),
                        label = "sbItemContainer",
                    )
                    val iconContainerColor by animateColorAsState(
                        targetValue = if (isChecked) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        animationSpec = tween(durationMillis = 180),
                        label = "sbIconContainer",
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (isChecked) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = tween(durationMillis = 180),
                        label = "sbIconTint",
                    )
                    val checkScale by animateFloatAsState(
                        targetValue = if (isChecked) 1f else 0.7f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium,
                        ),
                        label = "sbCheckScale",
                    )

                    val iconRes = when (category) {
                        SponsorBlockCategory.SPONSOR -> R.drawable.attach_money
                        SponsorBlockCategory.MUSIC_OFFTOPIC -> R.drawable.slow_motion_video
                        SponsorBlockCategory.SELFPROMO -> R.drawable.auto_awesome
                        SponsorBlockCategory.INTRO -> R.drawable.fast_forward
                        SponsorBlockCategory.OUTRO -> R.drawable.logout
                        SponsorBlockCategory.INTERACTION -> R.drawable.thumb_up
                    }

                    val toggle: () -> Unit = {
                        val updated = selectedCategories.toMutableSet()
                        if (isChecked) {
                            updated.remove(category.apiKey)
                        } else {
                            updated.add(category.apiKey)
                        }
                        onSelectionChange(updated)
                    }

                    Surface(
                        shape = itemShape,
                        color = containerColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(itemShape)
                            .toggleable(
                                value = isChecked,
                                role = Role.Checkbox,
                                onValueChange = { toggle() },
                            )
                            .testTag("sb_cat_${category.apiKey}"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 64.dp)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(iconContainerColor),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = painterResource(iconRes),
                                    contentDescription = null,
                                    tint = iconTint,
                                    modifier = Modifier.size(20.dp),
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = stringResource(category.labelRes),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = stringResource(category.descRes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color = if (isChecked) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.Transparent
                                },
                                border = if (isChecked) {
                                    null
                                } else {
                                    BorderStroke(1.8.dp, MaterialTheme.colorScheme.outline)
                                },
                                modifier = Modifier.size(24.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    androidx.compose.animation.AnimatedVisibility(
                                        visible = isChecked,
                                        enter = fadeIn(tween(120)) + scaleIn(
                                            initialScale = 0.5f,
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                stiffness = Spring.StiffnessMedium,
                                            ),
                                        ),
                                        exit = fadeOut(tween(90)) + scaleOut(targetScale = 0.5f),
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.check),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .scale(checkScale),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Button(
                onClick = dismissAnimated,
                shapes = primaryButtonShapes,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("sb_categories_done_button"),
            ) {
                Text(
                    text = stringResource(android.R.string.ok),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}