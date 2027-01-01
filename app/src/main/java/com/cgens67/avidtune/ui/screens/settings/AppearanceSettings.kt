@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.cgens67.avidtune.ui.screens.settings

import android.content.Context
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SheetState
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.datastore.preferences.core.edit
import androidx.navigation.NavController
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.AppFont
import com.cgens67.avidtune.constants.AppFontKey
import com.cgens67.avidtune.constants.AppTextSize
import com.cgens67.avidtune.constants.AppTextSizeKey
import com.cgens67.avidtune.constants.AnimatedArtworkProviderOrderKey
import com.cgens67.avidtune.constants.ArtistCanvasProviderOrderKey
import com.cgens67.avidtune.constants.ChipSortTypeKey
import com.cgens67.avidtune.constants.DarkModeKey
import com.cgens67.avidtune.constants.DefaultOpenTabKey
import com.cgens67.avidtune.constants.DynamicThemeKey
import com.cgens67.avidtune.constants.EnableAnimatedArtworkKey
import com.cgens67.avidtune.constants.EnableAppleMusicCanvasKey
import com.cgens67.avidtune.constants.EnableAppleMusicMotionArtworkKey
import com.cgens67.avidtune.constants.EnableArtistCanvasKey
import com.cgens67.avidtune.constants.EnableAvidAnimatedArtworkKey
import com.cgens67.avidtune.constants.EnableAvidCanvasKey
import com.cgens67.avidtune.constants.EnableTidalMotionArtworkKey
import com.cgens67.avidtune.constants.GridItemSize
import com.cgens67.avidtune.constants.GridItemsSizeKey
import com.cgens67.avidtune.constants.LibraryFilter
import com.cgens67.avidtune.constants.MiniPlayerStyle
import com.cgens67.avidtune.constants.MiniPlayerStyleKey
import com.cgens67.avidtune.constants.PlayerBackgroundStyle
import com.cgens67.avidtune.constants.PlayerBackgroundStyleKey
import com.cgens67.avidtune.constants.PlayerButtonsStyle
import com.cgens67.avidtune.constants.PlayerButtonsStyleKey
import com.cgens67.avidtune.constants.PlayerTextAlignmentKey
import com.cgens67.avidtune.constants.PlayerVersion
import com.cgens67.avidtune.constants.PlayerVersionKey
import com.cgens67.avidtune.constants.PureBlackKey
import com.cgens67.avidtune.constants.ColoredPlayerSliderKey
import com.cgens67.avidtune.constants.SliderStyle
import com.cgens67.avidtune.constants.SliderStyleKey
import com.cgens67.avidtune.constants.HideSystemBarsKey
import com.cgens67.avidtune.constants.SlimNavBarKey
import com.cgens67.avidtune.constants.SwipeThumbnailKey
import com.cgens67.avidtune.constants.UseSystemFontKey
import com.cgens67.avidtune.ui.component.AvatarSelector
import com.cgens67.avidtune.ui.component.DefaultDialog
import com.cgens67.avidtune.ui.component.EnumListPreference
import com.cgens67.avidtune.ui.component.LanguagePreference
import com.cgens67.avidtune.ui.component.ListPreference
import com.cgens67.avidtune.ui.component.PlayerSliderTrack
import com.cgens67.avidtune.ui.component.PreferenceEntry
import com.cgens67.avidtune.ui.component.SettingsGeneralCategory
import com.cgens67.avidtune.ui.component.SettingsPage
import com.cgens67.avidtune.ui.component.SlimPlayerSlider
import com.cgens67.avidtune.ui.component.SwitchPreference
import com.cgens67.avidtune.ui.component.ThumbnailCornerRadiusSelectorButton
import com.cgens67.avidtune.ui.component.WavyPlayerSlider
import com.cgens67.avidtune.ui.component.highlightSetting
import com.cgens67.avidtune.ui.theme.googleSansFontFamily
import com.cgens67.avidtune.ui.theme.interFontFamily
import com.cgens67.avidtune.ui.theme.spaceGroteskFontFamily
import com.cgens67.avidtune.utils.dataStore
import com.cgens67.avidtune.utils.rememberEnumPreference
import com.cgens67.avidtune.utils.rememberPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import timber.log.Timber

@Composable
fun AppearanceSettings(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    highlightKey: String? = null,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val (dynamicTheme, onDynamicThemeChange) = rememberPreference(
        DynamicThemeKey,
        defaultValue = true
    )
    val (playerTextAlignment, onPlayerTextAlignmentChange) =
        rememberEnumPreference(
            PlayerTextAlignmentKey,
            defaultValue = PlayerTextAlignment.SIDED,
        )

    val (darkMode, onDarkModeChange) = rememberEnumPreference(
        DarkModeKey,
        defaultValue = DarkMode.AUTO
    )

    val (playerVersion, onPlayerVersionChange) = rememberEnumPreference(
        PlayerVersionKey,
        defaultValue = PlayerVersion.V2
    )

    val (playerButtonsStyle, onPlayerButtonsStyleChange) = rememberEnumPreference(
        PlayerButtonsStyleKey,
        defaultValue = PlayerButtonsStyle.DEFAULT
    )
    val (playerBackground, onPlayerBackgroundChange) =
        rememberEnumPreference(
            PlayerBackgroundStyleKey,
            defaultValue = PlayerBackgroundStyle.DEFAULT,
        )
    val (pureBlack, onPureBlackChange) = rememberPreference(PureBlackKey, defaultValue = false)

    val (useSystemFont, _) = rememberPreference(UseSystemFontKey, defaultValue = false)
    val (appFontStr, onAppFontStrChange) = rememberPreference(AppFontKey, defaultValue = "")

    val appFont = remember(useSystemFont, appFontStr) {
        AppFont.fromPreference(appFontStr, useSystemFont)
    }

    val onAppFontChange: (AppFont) -> Unit = { newFont ->
        onAppFontStrChange(newFont.name)
    }

    val (appTextSize, _) = rememberEnumPreference(
        AppTextSizeKey,
        defaultValue = AppTextSize.SYSTEM
    )

    val (defaultOpenTab, onDefaultOpenTabChange) = rememberEnumPreference(
        DefaultOpenTabKey,
        defaultValue = NavigationTab.HOME
    )
    val (sliderStyle, onSliderStyleChange) = rememberEnumPreference(
        SliderStyleKey,
        defaultValue = SliderStyle.DEFAULT
    )
    val (coloredPlayerSlider, onColoredPlayerSliderChange) = rememberPreference(
        ColoredPlayerSliderKey,
        defaultValue = false
    )
    val (miniPlayerStyle, onMiniPlayerStyleChange) = rememberEnumPreference(
        MiniPlayerStyleKey,
        defaultValue = MiniPlayerStyle.DEFAULT
    )
    val (swipeThumbnail, onSwipeThumbnailChange) = rememberPreference(
        SwipeThumbnailKey,
        defaultValue = true
    )
    val (gridItemSize, onGridItemSizeChange) = rememberEnumPreference(
        GridItemsSizeKey,
        defaultValue = GridItemSize.BIG
    )

    val (enableArtistCanvas, onEnableArtistCanvasChange) = rememberPreference(
        EnableArtistCanvasKey,
        defaultValue = true
    )
    val (enableAppleMusicCanvas, onEnableAppleMusicCanvasChange) = rememberPreference(EnableAppleMusicCanvasKey, true)
    val (enableAvidCanvas, onEnableAvidCanvasChange) = rememberPreference(EnableAvidCanvasKey, true)
    val (enableAnimatedArtwork, onEnableAnimatedArtworkChange) = rememberPreference(EnableAnimatedArtworkKey, true)
    val (enableAvidAnimatedArtwork, onEnableAvidAnimatedArtworkChange) = rememberPreference(EnableAvidAnimatedArtworkKey, true)
    val (enableAppleMusicMotionArtwork, onEnableAppleMusicMotionArtworkChange) = rememberPreference(EnableAppleMusicMotionArtworkKey, true)
    val (enableTidalMotionArtwork, onEnableTidalMotionArtworkChange) = rememberPreference(EnableTidalMotionArtworkKey, true)
    val defaultAnimatedArtworkOrder = com.cgens67.avidtune.ui.component.AnimatedArtworkHelper.DEFAULT_PROVIDER_ORDER
    val (animatedArtworkProviderOrderStr, onAnimatedArtworkProviderOrderChange) = rememberPreference(
        AnimatedArtworkProviderOrderKey,
        defaultAnimatedArtworkOrder.joinToString(",")
    )
    val currentAnimatedArtworkOrder = remember(animatedArtworkProviderOrderStr) {
        val saved = animatedArtworkProviderOrderStr.split(",").filter { it in defaultAnimatedArtworkOrder }
        val missing = defaultAnimatedArtworkOrder.filter { it !in saved }
        (saved + missing).distinct()
    }
    var showAnimatedArtworkProvidersSheet by remember { mutableStateOf(false) }
    var showAnimatedArtworkReorderDialog by remember { mutableStateOf(false) }
    var animatedArtworkCacheSize by remember { androidx.compose.runtime.mutableLongStateOf(0L) }
    LaunchedEffect(enableAnimatedArtwork) {
        animatedArtworkCacheSize = withContext(Dispatchers.IO) {
            com.cgens67.avidtune.ui.component.AnimatedArtworkHelper.getDiskCacheSizeBytes(context)
        }
    }

    val defaultCanvasOrder = listOf("AvidCanvas", "Apple Music")
    val (canvasProviderOrderStr, onCanvasProviderOrderChange) = rememberPreference(ArtistCanvasProviderOrderKey, defaultCanvasOrder.joinToString(","))

    val currentCanvasOrder = remember(canvasProviderOrderStr) {
        val saved = canvasProviderOrderStr.split(",").filter { it.isNotBlank() }
        val missing = defaultCanvasOrder.filter { it !in saved }
        saved + missing
    }
    var showCanvasReorderDialog by remember { mutableStateOf(false) }
    var showCanvasProvidersSheet by remember { mutableStateOf(false) }

    val (slimNav, onSlimNavChange) = rememberPreference(SlimNavBarKey, defaultValue = false)
    val (hideSystemBars, onHideSystemBarsChange) = rememberPreference(HideSystemBarsKey, defaultValue = false)

    val isSystemInDarkTheme = isSystemInDarkTheme()
    val useDarkTheme =
        remember(darkMode, isSystemInDarkTheme) {
            if (darkMode == DarkMode.AUTO) isSystemInDarkTheme else darkMode == DarkMode.ON
        }

    LaunchedEffect(useDarkTheme) {
        if (!useDarkTheme && pureBlack) {
            onPureBlackChange(false)
        }
    }

    val (defaultChip, onDefaultChipChange) = rememberEnumPreference(
        key = ChipSortTypeKey,
        defaultValue = LibraryFilter.LIBRARY
    )

    var showSliderOptionDialog by rememberSaveable {
        mutableStateOf(false)
    }

    if (showSliderOptionDialog) {
        DefaultDialog(
            buttons = {
                TextButton(
                    onClick = { showSliderOptionDialog = false }
                ) {
                    Text(text = stringResource(android.R.string.cancel))
                }
            },
            onDismiss = {
                showSliderOptionDialog = false
            }
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .aspectRatio(1f)
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .border(
                                1.dp,
                                if (sliderStyle == SliderStyle.DEFAULT) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(16.dp)
                            )
                            .clickable {
                                onSliderStyleChange(SliderStyle.DEFAULT)
                                showSliderOptionDialog = false
                            }
                            .padding(16.dp)
                    ) {
                        var sliderValue by remember { mutableFloatStateOf(0.5f) }
                        Slider(
                            value = sliderValue,
                            valueRange = 0f..1f,
                            onValueChange = { sliderValue = it },
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = stringResource(R.string.default_),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .aspectRatio(1f)
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .border(
                                1.dp,
                                if (sliderStyle == SliderStyle.SQUIGGLY) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(16.dp)
                            )
                            .clickable {
                                onSliderStyleChange(SliderStyle.SQUIGGLY)
                                showSliderOptionDialog = false
                            }
                            .padding(16.dp)
                    ) {
                        var sliderValue by remember { mutableFloatStateOf(0.5f) }
                        WavyPlayerSlider(
                            value = sliderValue,
                            valueRange = 0f..1f,
                            onValueChange = { sliderValue = it },
                            isPlaying = true,
                            trackThickness = 5.dp,
                            amplitude = 2.5.dp,
                            wavelength = 24.dp,
                            thumbHeight = 16.dp,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = stringResource(R.string.squiggly),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .aspectRatio(1f)
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .border(
                                1.dp,
                                if (sliderStyle == SliderStyle.SLIM) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(16.dp)
                            )
                            .clickable {
                                onSliderStyleChange(SliderStyle.SLIM)
                                showSliderOptionDialog = false
                            }
                            .padding(16.dp)
                    ) {
                        var sliderValue by remember { mutableFloatStateOf(0.5f) }
                        SlimPlayerSlider(
                            value = sliderValue,
                            valueRange = 0f..1f,
                            onValueChange = { sliderValue = it },
                            thumbHeight = 16.dp,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = stringResource(R.string.slim),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .aspectRatio(1f)
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .border(
                                1.dp,
                                if (sliderStyle == SliderStyle.EXPANDING) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(16.dp)
                            )
                            .clickable {
                                onSliderStyleChange(SliderStyle.EXPANDING)
                                showSliderOptionDialog = false
                            }
                            .padding(16.dp)
                    ) {
                        val trackInteractionSource = remember { MutableInteractionSource() }
                        val isTrackDragged by trackInteractionSource.collectIsDraggedAsState()
                        val isTrackPressed by trackInteractionSource.collectIsPressedAsState()
                        val isTrackActive = isTrackDragged || isTrackPressed

                        val infiniteTransition = rememberInfiniteTransition(label = "expandingPreview")
                        val previewPhase by infiniteTransition.animateFloat(
                            initialValue = 0f,
                            targetValue = 1f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "previewPhase"
                        )

                        val animatedTrackHeight = if (isTrackActive) {
                            11.dp
                        } else {
                            lerp(3.dp, 11.dp, previewPhase)
                        }

                        val trackHeight by animateDpAsState(
                            targetValue = animatedTrackHeight,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "trackHeight"
                        )

                        var sliderValue by remember { mutableFloatStateOf(0.6f) }
                        val previewSliderState = com.cgens67.avidtune.ui.component.rememberSyncedSliderState(
                            value = sliderValue,
                            valueRange = 0f..1f,
                        )
                        Slider(
                            state = previewSliderState,
                            onValueChange = { newValue ->
                                previewSliderState.value = newValue
                                sliderValue = newValue
                            },
                            interactionSource = trackInteractionSource,
                            thumb = { Spacer(modifier = Modifier.size(0.dp)) },
                            track = { sliderState ->
                                PlayerSliderTrack(
                                    sliderState = sliderState,
                                    trackHeight = trackHeight,
                                    colors = SliderDefaults.colors()
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = stringResource(R.string.slider_expanding),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }

    if (showCanvasReorderDialog) {
        ReorderCanvasProvidersBottomSheet(
            currentOrder = currentCanvasOrder,
            onDismiss = { showCanvasReorderDialog = false },
            onSave = { newOrder ->
                onCanvasProviderOrderChange(newOrder.joinToString(","))
                com.cgens67.avidtune.ui.component.ArtistCanvasHelper.clearCache()
                showCanvasReorderDialog = false
            }
        )
    }

    if (showCanvasProvidersSheet) {
        com.cgens67.avidtune.ui.component.ProviderSelectionBottomSheet(
            title = stringResource(R.string.artist_canvas_providers),
            subtitle = stringResource(R.string.artist_canvas_providers_desc),
            headerIconRes = R.drawable.ic_motion_canvas,
            items = listOf(
                com.cgens67.avidtune.ui.component.ToggleOptionItem(
                    id = "avidcanvas",
                    title = stringResource(R.string.enable_avidcanvas_artist_canvas),
                    description = stringResource(R.string.enable_avidcanvas_artist_canvas_desc),
                    enabled = enableAvidCanvas,
                ),
                com.cgens67.avidtune.ui.component.ToggleOptionItem(
                    id = "apple_music_canvas",
                    title = stringResource(R.string.enable_apple_music_artist_canvas),
                    description = stringResource(R.string.enable_apple_music_artist_canvas_desc),
                    enabled = enableAppleMusicCanvas,
                ),
            ),
            showSearch = false,
            onDismiss = { showCanvasProvidersSheet = false },
            onSave = { updated ->
                var changed = false
                updated["avidcanvas"]?.let {
                    if (it != enableAvidCanvas) {
                        onEnableAvidCanvasChange(it)
                        changed = true
                    }
                }
                updated["apple_music_canvas"]?.let {
                    if (it != enableAppleMusicCanvas) {
                        onEnableAppleMusicCanvasChange(it)
                        changed = true
                    }
                }
                if (changed) {
                    com.cgens67.avidtune.ui.component.ArtistCanvasHelper.clearCache()
                }
                showCanvasProvidersSheet = false
            }
        )
    }

    if (showAnimatedArtworkReorderDialog) {
        ReorderCanvasProvidersBottomSheet(
            currentOrder = currentAnimatedArtworkOrder,
            title = stringResource(R.string.animated_artwork_provider_priority),
            subtitle = stringResource(R.string.animated_artwork_provider_priority_desc),
            displayNameFor = { item ->
                when (item) {
                    com.cgens67.avidtune.ui.component.AnimatedArtworkHelper.PROVIDER_AVID ->
                        stringResource(R.string.enable_avid_animated_artwork)
                    com.cgens67.avidtune.ui.component.AnimatedArtworkHelper.PROVIDER_APPLE_MUSIC ->
                        stringResource(R.string.enable_apple_music_motion_artwork)
                    com.cgens67.avidtune.ui.component.AnimatedArtworkHelper.PROVIDER_TIDAL ->
                        stringResource(R.string.enable_tidal_motion_artwork)
                    else -> item
                }
            },
            descriptionFor = { item ->
                when (item) {
                    com.cgens67.avidtune.ui.component.AnimatedArtworkHelper.PROVIDER_AVID ->
                        stringResource(R.string.enable_avid_animated_artwork_desc)
                    com.cgens67.avidtune.ui.component.AnimatedArtworkHelper.PROVIDER_APPLE_MUSIC ->
                        stringResource(R.string.enable_apple_music_motion_artwork_desc)
                    com.cgens67.avidtune.ui.component.AnimatedArtworkHelper.PROVIDER_TIDAL ->
                        stringResource(R.string.enable_tidal_motion_artwork_desc)
                    else -> null
                }
            },
            onDismiss = { showAnimatedArtworkReorderDialog = false },
            onSave = { newOrder ->
                onAnimatedArtworkProviderOrderChange(newOrder.joinToString(","))
                com.cgens67.avidtune.ui.component.AnimatedArtworkHelper.clearCache()
                showAnimatedArtworkReorderDialog = false
            }
        )
    }

    if (showAnimatedArtworkProvidersSheet) {
        com.cgens67.avidtune.ui.component.ProviderSelectionBottomSheet(
            title = stringResource(R.string.animated_artwork_providers),
            subtitle = stringResource(R.string.animated_artwork_providers_desc),
            headerIconRes = R.drawable.slow_motion_video,
            items = listOf(
                com.cgens67.avidtune.ui.component.ToggleOptionItem(
                    id = "avid_artwork",
                    title = stringResource(R.string.enable_avid_animated_artwork),
                    description = stringResource(R.string.enable_avid_animated_artwork_desc),
                    enabled = enableAvidAnimatedArtwork,
                ),
                com.cgens67.avidtune.ui.component.ToggleOptionItem(
                    id = "apple_music_motion",
                    title = stringResource(R.string.enable_apple_music_motion_artwork),
                    description = stringResource(R.string.enable_apple_music_motion_artwork_desc),
                    enabled = enableAppleMusicMotionArtwork,
                ),
                com.cgens67.avidtune.ui.component.ToggleOptionItem(
                    id = "tidal_motion",
                    title = stringResource(R.string.enable_tidal_motion_artwork),
                    description = stringResource(R.string.enable_tidal_motion_artwork_desc),
                    enabled = enableTidalMotionArtwork,
                ),
            ),
            showSearch = false,
            onDismiss = { showAnimatedArtworkProvidersSheet = false },
            onSave = { updated ->
                var changed = false
                updated["avid_artwork"]?.let {
                    if (it != enableAvidAnimatedArtwork) {
                        onEnableAvidAnimatedArtworkChange(it)
                        changed = true
                    }
                }
                updated["apple_music_motion"]?.let {
                    if (it != enableAppleMusicMotionArtwork) {
                        onEnableAppleMusicMotionArtworkChange(it)
                        changed = true
                    }
                }
                updated["tidal_motion"]?.let {
                    if (it != enableTidalMotionArtwork) {
                        onEnableTidalMotionArtworkChange(it)
                        changed = true
                    }
                }
                if (changed) {
                    com.cgens67.avidtune.ui.component.AnimatedArtworkHelper.clearCache()
                }
                showAnimatedArtworkProvidersSheet = false
            }
        )
    }

    SettingsPage(
        title = stringResource(R.string.appearance),
        navController = navController,
        scrollBehavior = scrollBehavior,
        highlightKey = highlightKey
    ) {
        SettingsGeneralCategory(
            title = stringResource(R.string.theme),
            items = listOf(
                {
                    SwitchPreference(
                        modifier = Modifier.highlightSetting(
                            *(if (!dynamicTheme) arrayOf("dynamic_theme") else arrayOf("dynamic_theme", "color_palette"))
                        ),
                        title = { Text(stringResource(R.string.enable_dynamic_theme)) },
                        icon = { Icon(painterResource(R.drawable.palette), null) },
                        checked = dynamicTheme,
                        onCheckedChange = onDynamicThemeChange,
                    )
                },
                {
                    AnimatedVisibility(visible = !dynamicTheme) {
                        PreferenceEntry(
                            modifier = Modifier.highlightSetting("color_palette"),
                            title = { Text(stringResource(R.string.color_palette)) },
                            description = stringResource(R.string.choose_custom_color_theme),
                            icon = { Icon(painterResource(R.drawable.palette), null) },
                            onClick = { navController.navigate("settings/appearance/palette") }
                        )
                    }
                },
                {
                    EnumListPreference(
                        modifier = Modifier.highlightSetting(
                            *(if (useDarkTheme) arrayOf("dark_theme") else arrayOf("dark_theme", "pure_black"))
                        ),
                        title = { Text(stringResource(R.string.dark_theme)) },
                        icon = { Icon(painterResource(R.drawable.dark_mode), null) },
                        selectedValue = darkMode,
                        onValueSelected = onDarkModeChange,
                        valueText = {
                            when (it) {
                                DarkMode.ON -> stringResource(R.string.dark_theme_on)
                                DarkMode.OFF -> stringResource(R.string.dark_theme_off)
                                DarkMode.AUTO -> stringResource(R.string.dark_theme_follow_system)
                            }
                        },
                    )
                },
                {
                    AnimatedVisibility(useDarkTheme) {
                        SwitchPreference(
                            modifier = Modifier.highlightSetting("pure_black"),
                            title = { Text(stringResource(R.string.pure_black)) },
                            icon = { Icon(painterResource(R.drawable.contrast), null) },
                            checked = pureBlack && useDarkTheme,
                            onCheckedChange = { newValue ->
                                if (useDarkTheme) {
                                    onPureBlackChange(newValue)
                                }
                            },
                            isEnabled = useDarkTheme
                        )
                    }
                },
                {
                    AppFontSelectorButton(
                        modifier = Modifier.highlightSetting("app_font"),
                        currentFont = appFont,
                        onFontSelected = { newFont ->
                            onAppFontChange(newFont)
                            coroutineScope.launch {
                                delay(100)
                                com.cgens67.avidtune.ui.component.LocaleManager.getInstance(context).restartApp(context)
                            }
                        }
                    )
                },
                {
                    EnumListPreference(
                        modifier = Modifier.highlightSetting("app_text_size"),
                        title = { Text(stringResource(R.string.app_text_size)) },
                        icon = { Icon(painterResource(R.drawable.format_align_left), null) },
                        selectedValue = appTextSize,
                        onValueSelected = { newValue ->
                            coroutineScope.launch {
                                context.dataStore.edit {
                                    it[AppTextSizeKey] = newValue.name
                                }
                                com.cgens67.avidtune.ui.component.LocaleManager.getInstance(context).restartApp(context)
                            }
                        },
                        valueText = {
                            when (it) {
                                AppTextSize.SMALL -> stringResource(R.string.text_size_small)
                                AppTextSize.SYSTEM -> stringResource(R.string.text_size_system)
                                AppTextSize.MEDIUM -> stringResource(R.string.text_size_medium)
                                AppTextSize.LARGE -> stringResource(R.string.text_size_large)
                                AppTextSize.EXTRA_LARGE -> stringResource(R.string.text_size_extra_large)
                            }
                        },
                    )
                }
            )
        )

        SettingsGeneralCategory(
            title = stringResource(R.string.app_language),
            items = listOf(
                { LanguagePreference(modifier = Modifier.highlightSetting("app_language")) }
            )
        )

        val availableBackgroundStyles = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            enumValues<PlayerBackgroundStyle>().toList()
        } else {
            enumValues<PlayerBackgroundStyle>().filter {
                it != PlayerBackgroundStyle.BLUR
            }
        }

        val safeSelectedValue = if (playerBackground == PlayerBackgroundStyle.BLUR &&
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S
        ) {
            PlayerBackgroundStyle.DEFAULT
        } else {
            playerBackground
        }

        SettingsGeneralCategory(
            title = stringResource(R.string.player),
            items = listOf(
                {
                    EnumListPreference(
                        modifier = Modifier.highlightSetting(
                            *(if (playerVersion != PlayerVersion.V3 && playerVersion != PlayerVersion.V4) arrayOf("player_design") else arrayOf("player_design", "player_buttons_style", "player_slider_style"))
                        ),
                        title = { Text(stringResource(R.string.player_design)) },
                        icon = { Icon(painterResource(R.drawable.play), null) },
                        selectedValue = playerVersion,
                        onValueSelected = onPlayerVersionChange,
                        valueText = {
                            when (it) {
                                PlayerVersion.V1 -> stringResource(R.string.player_design_classic)
                                PlayerVersion.V2 -> stringResource(R.string.player_design_modern)
                                PlayerVersion.V3 -> stringResource(R.string.player_design_expressive)
                                PlayerVersion.V4 -> stringResource(R.string.player_design_wave)
                            }
                        },
                    )
                },
                {
                    EnumListPreference(
                        modifier = Modifier.highlightSetting("player_background_style"),
                        title = { Text(stringResource(R.string.player_background_style)) },
                        icon = { Icon(painterResource(R.drawable.gradient), null) },
                        selectedValue = safeSelectedValue,
                        onValueSelected = onPlayerBackgroundChange,
                        valueText = {
                            when (it) {
                                PlayerBackgroundStyle.DEFAULT -> stringResource(R.string.follow_theme)
                                PlayerBackgroundStyle.GRADIENT -> stringResource(R.string.gradient)
                                PlayerBackgroundStyle.BLUR -> stringResource(R.string.player_background_blur)
                                PlayerBackgroundStyle.APPLE_MUSIC -> stringResource(R.string.apple_music)
                                PlayerBackgroundStyle.IMMERSIVE_ARTWORK -> stringResource(R.string.immersive_artwork)
                                PlayerBackgroundStyle.LIVE_MESH -> stringResource(R.string.live_mesh)
                            }
                        },
                        values = availableBackgroundStyles
                    )
                },
                {
                    EnumListPreference(
                        modifier = Modifier.highlightSetting("mini_player_style"),
                        title = { Text(stringResource(R.string.mini_player_style)) },
                        icon = { Icon(painterResource(R.drawable.play), null) },
                        selectedValue = miniPlayerStyle,
                        onValueSelected = onMiniPlayerStyleChange,
                        valueText = {
                            when (it) {
                                MiniPlayerStyle.DEFAULT -> stringResource(R.string.default_style)
                                MiniPlayerStyle.APPLE -> stringResource(R.string.mini_player_expressive_card)
                                MiniPlayerStyle.MODERN -> stringResource(R.string.mini_player_modern)
                                MiniPlayerStyle.VINYL_DISC -> stringResource(R.string.mini_player_vinyl)
                                MiniPlayerStyle.DOCKED_BAR -> stringResource(R.string.mini_player_docked)
                                MiniPlayerStyle.COMPACT_CAPSULE -> stringResource(R.string.mini_player_capsule)
                            }
                        },
                    )
                },
                {
                    ThumbnailCornerRadiusSelectorButton(
                        modifier = Modifier.highlightSetting("shape_and_corners", cornerRadius = 20.dp),
                        onRadiusSelected = { selectedRadius ->
                            Timber.tag("Thumbnail").d("Selected radius: $selectedRadius")
                        }
                    )
                },
                {
                    AnimatedVisibility(visible = playerVersion != PlayerVersion.V3 && playerVersion != PlayerVersion.V4) {
                        Column {
                            EnumListPreference(
                                modifier = Modifier.highlightSetting("player_buttons_style"),
                                title = { Text(stringResource(R.string.player_buttons_style)) },
                                icon = { Icon(painterResource(R.drawable.palette), null) },
                                selectedValue = playerButtonsStyle,
                                onValueSelected = onPlayerButtonsStyleChange,
                                valueText = {
                                    when (it) {
                                        PlayerButtonsStyle.DEFAULT -> stringResource(R.string.default_style)
                                        PlayerButtonsStyle.PRIMARY -> stringResource(R.string.secondary_color_style)
                                        PlayerButtonsStyle.TERTIARY -> stringResource(R.string.tertiary_color_style)
                                    }
                                },
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 76.dp, end = 20.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                            )
                            PreferenceEntry(
                                modifier = Modifier.highlightSetting("player_slider_style"),
                                title = { Text(stringResource(R.string.player_slider_style)) },
                                description =
                                    when (sliderStyle) {
                                        SliderStyle.DEFAULT -> stringResource(R.string.default_)
                                        SliderStyle.SQUIGGLY -> stringResource(R.string.squiggly)
                                        SliderStyle.SLIM -> stringResource(R.string.slim)
                                        SliderStyle.EXPANDING -> stringResource(R.string.slider_expanding)
                                    },
                                icon = { Icon(painterResource(R.drawable.sliders), null) },
                                onClick = {
                                    showSliderOptionDialog = true
                                },
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 76.dp, end = 20.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                            )
                            SwitchPreference(
                                modifier = Modifier.highlightSetting("colored_player_slider"),
                                title = { Text(stringResource(R.string.colored_player_slider)) },
                                description = stringResource(R.string.colored_player_slider_desc),
                                icon = { Icon(painterResource(R.drawable.format_color), null) },
                                checked = coloredPlayerSlider,
                                onCheckedChange = onColoredPlayerSliderChange,
                            )
                        }
                    }
                },
                {
                    SwitchPreference(
                        modifier = Modifier.highlightSetting("enable_swipe_thumbnail"),
                        title = { Text(stringResource(R.string.enable_swipe_thumbnail)) },
                        icon = { Icon(painterResource(R.drawable.swipe), null) },
                        checked = swipeThumbnail,
                        onCheckedChange = onSwipeThumbnailChange,
                    )
                },
                {
                    EnumListPreference(
                        modifier = Modifier.highlightSetting("player_text_alignment"),
                        title = { Text(stringResource(R.string.player_text_alignment)) },
                        icon = {
                            Icon(
                                painter = painterResource(
                                    when (playerTextAlignment) {
                                        PlayerTextAlignment.CENTER -> R.drawable.format_align_center
                                        PlayerTextAlignment.SIDED -> R.drawable.format_align_left
                                    }
                                ),
                                contentDescription = null,
                            )
                        },
                        selectedValue = playerTextAlignment,
                        onValueSelected = onPlayerTextAlignmentChange,
                        valueText = {
                            when (it) {
                                PlayerTextAlignment.SIDED -> stringResource(R.string.sided)
                                PlayerTextAlignment.CENTER -> stringResource(R.string.center)
                            }
                        },
                    )
                },
            )
        )

        SettingsGeneralCategory(
            title = stringResource(R.string.misc),
            items = listOf(
                {
                    SwitchPreference(
                        modifier = Modifier.highlightSetting(
                            *(if (enableArtistCanvas) {
                                arrayOf("artist_canvas")
                            } else {
                                arrayOf("artist_canvas", "artist_canvas_providers", "avidcanvas", "apple_music_canvas", "artist_canvas_priority")
                            })
                        ),
                        title = { Text(stringResource(R.string.turn_on_artist_canvas)) },
                        description = stringResource(R.string.turn_on_artist_canvas_desc),
                        icon = { Icon(painterResource(R.drawable.artist), null) },
                        checked = enableArtistCanvas,
                        onCheckedChange = onEnableArtistCanvasChange
                    )
                },
                {
                    AnimatedVisibility(visible = enableArtistCanvas) {
                        Column {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 76.dp, end = 20.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                            )
                            val enabledCanvasCount = listOf(enableAvidCanvas, enableAppleMusicCanvas).count { it }
                            PreferenceEntry(
                                modifier = Modifier.highlightSetting(
                                    "artist_canvas_providers",
                                    "avidcanvas",
                                    "apple_music_canvas",
                                ),
                                title = { Text(stringResource(R.string.artist_canvas_providers)) },
                                description = "${stringResource(R.string.artist_canvas_providers_desc)} ($enabledCanvasCount/2)",
                                icon = { Icon(painterResource(R.drawable.ic_motion_canvas), null) },
                                onClick = { showCanvasProvidersSheet = true }
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 76.dp, end = 20.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                            )
                            PreferenceEntry(
                                modifier = Modifier.highlightSetting("artist_canvas_priority"),
                                title = { Text(stringResource(R.string.artist_canvas_provider_priority)) },
                                description = stringResource(R.string.artist_canvas_provider_priority_desc),
                                icon = { Icon(painterResource(R.drawable.list), null) },
                                onClick = { showCanvasReorderDialog = true }
                            )
                        }
                    }
                },
                {
                    SwitchPreference(
                        modifier = Modifier.highlightSetting("animated_artwork"),
                        title = { Text(stringResource(R.string.enable_animated_artwork)) },
                        description = stringResource(R.string.enable_animated_artwork_desc),
                        icon = { Icon(painterResource(R.drawable.slow_motion_video), null) },
                        checked = enableAnimatedArtwork,
                        onCheckedChange = {
                            onEnableAnimatedArtworkChange(it)
                            com.cgens67.avidtune.ui.component.AnimatedArtworkHelper.clearCache()
                        }
                    )
                    AnimatedVisibility(visible = enableAnimatedArtwork || animatedArtworkCacheSize > 0L) {
                        Column {
                            if (enableAnimatedArtwork) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 76.dp, end = 20.dp),
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                                )
                                val enabledArtworkCount = listOf(
                                    enableAvidAnimatedArtwork,
                                    enableAppleMusicMotionArtwork,
                                    enableTidalMotionArtwork,
                                ).count { it }
                                PreferenceEntry(
                                    modifier = Modifier.highlightSetting(
                                        "animated_artwork_providers",
                                        "apple_music_motion",
                                        "tidal_motion",
                                    ),
                                    title = { Text(stringResource(R.string.animated_artwork_providers)) },
                                    description = "${stringResource(R.string.animated_artwork_providers_desc)} ($enabledArtworkCount/3)",
                                    icon = { Icon(painterResource(R.drawable.slow_motion_video), null) },
                                    onClick = { showAnimatedArtworkProvidersSheet = true }
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 76.dp, end = 20.dp),
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                                )
                                PreferenceEntry(
                                    modifier = Modifier.highlightSetting("animated_artwork_priority"),
                                    title = { Text(stringResource(R.string.animated_artwork_provider_priority)) },
                                    description = stringResource(R.string.animated_artwork_provider_priority_desc),
                                    icon = { Icon(painterResource(R.drawable.list), null) },
                                    onClick = { showAnimatedArtworkReorderDialog = true }
                                )
                            }
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 76.dp, end = 20.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                            )
                            PreferenceEntry(
                                modifier = Modifier.highlightSetting("clear_animated_artwork_cache"),
                                title = { Text(stringResource(R.string.clear_animated_artwork_cache)) },
                                description = formatStorageSize(animatedArtworkCacheSize),
                                icon = { Icon(painterResource(R.drawable.delete), null) },
                                onClick = {
                                    coroutineScope.launch(Dispatchers.IO) {
                                        com.cgens67.avidtune.ui.component.AnimatedArtworkHelper.clearDiskCache(context)
                                        withContext(Dispatchers.Main) {
                                            animatedArtworkCacheSize = 0L
                                            android.widget.Toast.makeText(
                                                context,
                                                context.getString(R.string.animated_artwork_cache_cleared),
                                                android.widget.Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                }
                            )
                        }
                    }
                },
                {
                    EnumListPreference(
                        modifier = Modifier.highlightSetting("default_open_tab"),
                        title = { Text(stringResource(R.string.default_open_tab)) },
                        icon = { Icon(painterResource(R.drawable.nav_bar), null) },
                        selectedValue = defaultOpenTab,
                        onValueSelected = onDefaultOpenTabChange,
                        valueText = {
                            when (it) {
                                NavigationTab.HOME -> stringResource(R.string.home)
                                NavigationTab.EXPLORE -> stringResource(R.string.explore)
                                NavigationTab.LIBRARY -> stringResource(R.string.filter_library)
                            }
                        },
                    )
                },
                {
                    ListPreference(
                        modifier = Modifier.highlightSetting("default_lib_chips"),
                        title = { Text(stringResource(R.string.default_lib_chips)) },
                        icon = { Icon(painterResource(R.drawable.tab), null) },
                        selectedValue = defaultChip,
                        values = listOf(
                            LibraryFilter.LIBRARY, LibraryFilter.PLAYLISTS, LibraryFilter.PODCASTS,
                            LibraryFilter.SONGS, LibraryFilter.ALBUMS, LibraryFilter.ARTISTS
                        ),
                        valueText = {
                            when (it) {
                                LibraryFilter.SONGS -> stringResource(R.string.songs)
                                LibraryFilter.ARTISTS -> stringResource(R.string.artists)
                                LibraryFilter.ALBUMS -> stringResource(R.string.albums)
                                LibraryFilter.PLAYLISTS -> stringResource(R.string.playlists)
                                LibraryFilter.PODCASTS -> stringResource(R.string.podcasts)
                                LibraryFilter.LIBRARY -> stringResource(R.string.filter_library)
                            }
                        },
                        onValueSelected = onDefaultChipChange,
                    )
                },
                {
                    SwitchPreference(
                        modifier = Modifier.highlightSetting("slim_navbar"),
                        title = { Text(stringResource(R.string.slim_navbar)) },
                        icon = { Icon(painterResource(R.drawable.nav_bar), null) },
                        checked = slimNav,
                        onCheckedChange = onSlimNavChange
                    )
                },
                {
                    SwitchPreference(
                        modifier = Modifier.highlightSetting("hide_system_bars"),
                        title = { Text(stringResource(R.string.hide_system_bars)) },
                        description = stringResource(R.string.hide_system_bars_desc),
                        icon = { Icon(painterResource(R.drawable.fullscreen), null) },
                        checked = hideSystemBars,
                        onCheckedChange = onHideSystemBarsChange
                    )
                },
                {
                    EnumListPreference(
                        modifier = Modifier.highlightSetting("grid_cell_size"),
                        title = { Text(stringResource(R.string.grid_cell_size)) },
                        icon = { Icon(painterResource(R.drawable.grid_view), null) },
                        selectedValue = gridItemSize,
                        onValueSelected = onGridItemSizeChange,
                        valueText = {
                            when (it) {
                                GridItemSize.SMALL -> stringResource(R.string.small)
                                GridItemSize.BIG -> stringResource(R.string.big)
                            }
                        },
                    )
                },
            )
        )

        AvatarSelector(
            modifier = Modifier
                .padding(vertical = 8.dp)
                .highlightSetting("avatar_selection", cornerRadius = 16.dp)
        )
    }
}

@Composable
fun AppFontSelectorButton(
    currentFont: AppFont,
    onFontSelected: (AppFont) -> Unit,
    modifier: Modifier = Modifier
) {
    var showBottomSheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState()

    PreferenceEntry(
        title = { Text(stringResource(R.string.app_font)) },
        description = when (currentFont) {
            AppFont.INTER -> stringResource(R.string.font_inter)
            AppFont.SYSTEM -> stringResource(R.string.font_system)
            AppFont.GOOGLE_SANS -> stringResource(R.string.font_google_sans)
            AppFont.SPACE_GROTESK -> stringResource(R.string.font_space_grotesk)
        },
        icon = { Icon(painterResource(R.drawable.text_fields), null) },
        onClick = { showBottomSheet = true },
        modifier = modifier
    )

    if (showBottomSheet) {
        AppFontBottomSheet(
            selectedFont = currentFont,
            onFontSelected = onFontSelected,
            onDismiss = { showBottomSheet = false },
            sheetState = sheetState
        )
    }
}

@Composable
fun AppFontBottomSheet(
    selectedFont: AppFont,
    onFontSelected: (AppFont) -> Unit,
    onDismiss: () -> Unit,
    sheetState: SheetState
) {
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
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = stringResource(R.string.app_font),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .nestedScroll(nestedScrollConnection),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                val fonts = AppFont.entries.toList()
                items(fonts) { font ->
                    val isSelected = font == selectedFont
                    val fontFamily = when (font) {
                        AppFont.INTER -> interFontFamily
                        AppFont.SYSTEM -> FontFamily.Default
                        AppFont.GOOGLE_SANS -> googleSansFontFamily
                        AppFont.SPACE_GROTESK -> spaceGroteskFontFamily
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                coroutineScope.launch {
                                    sheetState.hide()
                                }.invokeOnCompletion {
                                    onFontSelected(font)
                                    onDismiss()
                                }
                            }
                            .padding(horizontal = 24.dp, vertical = 14.dp)
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = null,
                            modifier = Modifier.padding(end = 16.dp)
                        )
                        Text(
                            text = when (font) {
                                AppFont.INTER -> stringResource(R.string.font_inter)
                                AppFont.SYSTEM -> stringResource(R.string.font_system)
                                AppFont.GOOGLE_SANS -> stringResource(R.string.font_google_sans)
                                AppFont.SPACE_GROTESK -> stringResource(R.string.font_space_grotesk)
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            fontFamily = fontFamily, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ReorderCanvasProvidersBottomSheet(
    currentOrder: List<String>,
    title: String = stringResource(R.string.artist_canvas_provider_priority),
    subtitle: String = stringResource(R.string.artist_canvas_provider_priority_desc),
    displayNameFor: @Composable (String) -> String = { item ->
        when (item) {
            "AvidCanvas" -> stringResource(R.string.enable_avidcanvas_artist_canvas)
            "Apple Music" -> stringResource(R.string.enable_apple_music_artist_canvas)
            else -> item
        }
    },
    descriptionFor: @Composable (String) -> String? = { item ->
        when (item) {
            "AvidCanvas" -> stringResource(R.string.enable_avidcanvas_artist_canvas_desc)
            "Apple Music" -> stringResource(R.string.enable_apple_music_artist_canvas_desc)
            else -> null
        }
    },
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
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 16.dp)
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
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

            HorizontalDivider()

            LazyColumn(
                state = lazyListState,
                contentPadding = PaddingValues(bottom = 80.dp, top = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp)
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
                                    val displayName = displayNameFor(item)
                                    Text(
                                        text = displayName,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (index == 0) FontWeight.Bold else FontWeight.SemiBold
                                    )
                                    val desc = descriptionFor(item)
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
        }
    }
}

enum class DarkMode {
    ON,
    OFF,
    AUTO,
}

enum class NavigationTab {
    HOME,
    EXPLORE,
    LIBRARY,
}

enum class PlayerTextAlignment {
    SIDED,
    CENTER,
}