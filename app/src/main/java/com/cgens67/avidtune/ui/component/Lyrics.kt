package com.cgens67.avidtune.ui.component

import android.annotation.SuppressLint
import android.content.Intent
import android.content.res.Configuration
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import com.cgens67.avidtune.rememberAppSystemBarsInsets
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.navigation.NavController
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.cgens67.avidtune.LocalDatabase
import com.cgens67.avidtune.LocalPlayerConnection
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.AnimateLyricsKey
import com.cgens67.avidtune.constants.AppleMusicLyricsBlurKey
import com.cgens67.avidtune.constants.DarkModeKey
import com.cgens67.avidtune.constants.DisableBlurKey
import com.cgens67.avidtune.constants.EnableInstrumentalIndicatorKey
import com.cgens67.avidtune.constants.EnableLyricsRomanizationKey
import com.cgens67.avidtune.constants.InstrumentalIndicatorDelaySecondsKey
import com.cgens67.avidtune.constants.LyricsClickKey
import com.cgens67.avidtune.constants.LyricsRomanizeCyrillicByLineKey
import com.cgens67.avidtune.constants.LyricsRomanizeLanguagesKey
import com.cgens67.avidtune.constants.LyricsScrollKey
import com.cgens67.avidtune.constants.LyricsTextPositionKey
import com.cgens67.avidtune.lyrics.LyricsRomanizer
import com.cgens67.avidtune.constants.PlayerBackgroundStyle
import com.cgens67.avidtune.constants.PlayerBackgroundStyleKey
import com.cgens67.avidtune.constants.ShowLyricsTranslatePromptKey
import com.cgens67.avidtune.constants.SliderStyle
import com.cgens67.avidtune.constants.SliderStyleKey
import com.cgens67.avidtune.constants.SwipeThumbnailKey
import com.cgens67.avidtune.db.entities.LyricsEntity
import com.cgens67.avidtune.db.entities.LyricsEntity.Companion.LYRICS_NOT_FOUND
import com.cgens67.avidtune.lyrics.LyricsEntry
import com.cgens67.avidtune.lyrics.LyricsResult
import com.cgens67.avidtune.lyrics.LyricsUtils.findCurrentLineIndex
import com.cgens67.avidtune.lyrics.LyricsUtils.parseLyrics
import com.cgens67.avidtune.models.MediaMetadata
import com.cgens67.avidtune.playback.PlayerConnection
import com.cgens67.avidtune.ui.menu.LyricsMenu
import com.cgens67.avidtune.ui.screens.settings.DarkMode
import com.cgens67.avidtune.ui.screens.settings.LyricsPosition
import com.cgens67.avidtune.ui.utils.fadingEdge
import com.cgens67.avidtune.utils.ComposeToImage
import com.cgens67.avidtune.utils.TranslationHelper
import com.cgens67.avidtune.utils.makeTimeString
import com.cgens67.avidtune.utils.rememberEnumPreference
import com.cgens67.avidtune.utils.rememberPreference
import androidx.compose.runtime.CompositionLocalProvider
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.absoluteValue
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.time.Duration.Companion.seconds

@RequiresApi(Build.VERSION_CODES.M)
@OptIn(
    ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class
)
@SuppressLint(
    "UnusedBoxWithConstraintsScope", "StringFormatInvalid",
    "LocalContextGetResourceValueCall"
)
@Composable
fun Lyrics(
    sliderPositionProvider: () -> Long?,
    onNavigateBack: (() -> Unit)? = null,
    mediaMetadata: com.cgens67.avidtune.models.MediaMetadata? = null,
    onBackClick: () -> Unit = {},
    @SuppressLint("ModifierParameter") modifier: Modifier = Modifier,
    backgroundAlpha: () -> Float = { 1f },
    navController: NavController? = null,
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val menuState = com.cgens67.avidtune.ui.component.LocalMenuState.current
    val density = LocalDensity.current
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val scope = rememberCoroutineScope()
    val database = LocalDatabase.current

    val currentSkipSegments by playerConnection.currentSkipSegments.collectAsState()
    val sponsorBlockEnabled by playerConnection.sponsorBlockEnabled.collectAsState()

    val isFullscreen = onNavigateBack != null
    val sliderStyle by rememberEnumPreference(SliderStyleKey, SliderStyle.DEFAULT)
    val lyricsTextPosition by rememberEnumPreference(LyricsTextPositionKey, LyricsPosition.CENTER)
    val changeLyrics by rememberPreference(LyricsClickKey, true)
    val scrollLyrics by rememberPreference(LyricsScrollKey, true)
    val animateLyrics by rememberPreference(AnimateLyricsKey, true)
    val disableBlur by rememberPreference(DisableBlurKey, false)
    val appleMusicLyricsBlur by rememberPreference(AppleMusicLyricsBlurKey, true)
    val enableInstrumentalIndicator by rememberPreference(EnableInstrumentalIndicatorKey, true)
    val instrumentalIndicatorDelaySeconds by rememberPreference(InstrumentalIndicatorDelaySecondsKey, 10)
    val instrumentalThresholdMs = instrumentalIndicatorDelaySeconds.coerceIn(3, 30) * 1000L
    val sharedTextMeasurer = rememberTextMeasurer(cacheSize = 256)
    val swipeThumbnail by rememberPreference(SwipeThumbnailKey, true)

    val currentMetadata = mediaMetadata ?: playerConnection.mediaMetadata.collectAsState().value
    val currentSongId = currentMetadata?.id

    var currentLineIndex by remember { mutableIntStateOf(-1) }
    var currentMainLineIndex by remember { mutableIntStateOf(-1) }
    var deferredCurrentMainLineIndex by remember(currentSongId) { mutableIntStateOf(0) }
    var previousMainLineIndex by remember(currentSongId) { mutableIntStateOf(0) }

    var lastPreviewTime by remember(currentSongId) { mutableLongStateOf(0L) }
    var isSeeking by remember { mutableStateOf(false) }
    var initialScrollDone by remember(currentSongId) { mutableStateOf(false) }
    var shouldScrollToFirstLine by remember(currentSongId) { mutableStateOf(true) }
    var isAppMinimized by rememberSaveable { mutableStateOf(false) }
    var cornerRadius by remember { mutableFloatStateOf(16f) }

    var isAutoScrollEnabled by rememberSaveable { mutableStateOf(true) }

    var isSelectionModeActive by remember(currentSongId) { mutableStateOf(false) }
    val selectedIndices = remember(currentSongId) { mutableStateListOf<Int>() }
    var showMaxSelectionToast by remember { mutableStateOf(false) }

    var showProgressDialog by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }
    var shareDialogData by remember { mutableStateOf<Triple<String, String, String>?>(null) }

    val lazyListState = rememberLazyListState()
    var isAnimating by remember { mutableStateOf(false) }
    val maxSelectionLimit = 5

    val canSkipPrevious by playerConnection.canSkipPrevious.collectAsState()
    val canSkipNext by playerConnection.canSkipNext.collectAsState()

    var lyricsCache by remember { mutableStateOf<Map<String, LyricsEntity>>(emptyMap()) }
    var currentLyricsEntity by remember(currentSongId) {
        mutableStateOf<LyricsEntity?>(lyricsCache[currentSongId])
    }
    var isLoadingLyrics by remember(currentSongId) { mutableStateOf(false) }

    val rawLyricsEntity by playerConnection.currentLyrics.collectAsState(initial = null)
    
    val activeLyricsEntity = rawLyricsEntity ?: currentLyricsEntity
    
    val originalLyrics = remember(activeLyricsEntity) { 
        var text = activeLyricsEntity?.lyrics?.trim()
        if (text != null && text.startsWith("[provider:")) {
            text = text.substringAfter('\n').trim()
        }
        text
    }

    val lyricsOffsetMs = remember(activeLyricsEntity) {
        val raw = activeLyricsEntity?.lyrics.orEmpty()
        Regex("\\[offset:(-?\\d+)\\]").find(raw)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
    }
    
    val lyricsProviderName = remember(activeLyricsEntity) {
        val text = activeLyricsEntity?.lyrics?.trim()
        if (text != null && text.startsWith("[provider:")) {
            text.substringBefore('\n').trim().removePrefix("[provider:").removeSuffix("]")
        } else {
            null
        }
    }

    val isSynced = remember(originalLyrics) {
        !originalLyrics.isNullOrEmpty() && "\\[\\d\\d:\\d\\d\\.\\d{2,3}\\]".toRegex().containsMatchIn(originalLyrics)
    }

    val lines = remember(originalLyrics, scope) {
        if (originalLyrics == null || originalLyrics == LYRICS_NOT_FOUND) {
            emptyList()
        } else if (isSynced) {
            val parsedLines = parseLyrics(originalLyrics)
            listOf(LyricsEntry.HEAD_LYRICS_ENTRY) + parsedLines
        } else {
            originalLyrics.lines().mapIndexed { index, line ->
                LyricsEntry(index * 100L, line)
            }
        }
    }

    var translatedLines by remember(currentSongId) { mutableStateOf<List<LyricsEntry>?>(null) }
    var showTranslated by remember(currentSongId) { mutableStateOf(false) }
    var showTranslatePrompt by remember(currentSongId) { mutableStateOf(false) }
    var translationPromptText by remember(currentSongId) { mutableStateOf("") }
    var isScriptConversionPrompt by remember(currentSongId) { mutableStateOf(false) }
    var isTranslating by remember(currentSongId) { mutableStateOf(false) }
    val showLyricsTranslatePrompt by rememberPreference(ShowLyricsTranslatePromptKey, true)
    
    val enableLyricsRomanization by rememberPreference(EnableLyricsRomanizationKey, false)
    val romanizeCyrillicByLine by rememberPreference(LyricsRomanizeCyrillicByLineKey, false)
    val romanizeLanguagesStr by rememberPreference(
        LyricsRomanizeLanguagesKey,
        LyricsRomanizer.DEFAULT_ROMANIZE_LANGUAGES,
    )
    val enabledRomanizationLanguages = remember(romanizeLanguagesStr) {
        LyricsRomanizer.enabledLanguageSet(romanizeLanguagesStr)
    }

    var showRomanized by remember(currentSongId, enableLyricsRomanization) {
        mutableStateOf(enableLyricsRomanization)
    }
    var romanizedLines by remember(
        currentSongId,
        lines,
        enabledRomanizationLanguages,
        romanizeCyrillicByLine,
    ) { mutableStateOf<List<String>?>(null) }

    LaunchedEffect(
        showRomanized,
        lines,
        enabledRomanizationLanguages,
        romanizeCyrillicByLine,
    ) {
        if (showRomanized && romanizedLines == null && lines.isNotEmpty() && originalLyrics != LYRICS_NOT_FOUND) {
            romanizedLines = LyricsRomanizer.romanizeLines(
                lines = lines.map { it.text },
                enabledLanguages = enabledRomanizationLanguages,
                cyrillicByLine = romanizeCyrillicByLine,
            )
        }
    }

    val displayedLines = if (showTranslated && translatedLines != null) translatedLines!! else lines

    val toggleTranslation = {
        if (showTranslated) {
            showTranslated = false
        } else if (translatedLines != null) {
            showTranslated = true
            showTranslatePrompt = false
        } else {
            scope.launch {
                isTranslating = true
                showTranslatePrompt = false

                val effectiveCode = runCatching {
                    LocaleManager.getInstance(context).getEffectiveLanguageCode()
                }.getOrNull()
                val locale = java.util.Locale.getDefault()
                val rawUserLang = when {
                    !effectiveCode.isNullOrBlank() && effectiveCode != "system" && effectiveCode != "SYSTEM_DEFAULT" && effectiveCode != "system_default" -> effectiveCode
                    locale.language.isNotBlank() -> locale.toLanguageTag()
                    else -> "en"
                }.replace('_', '-').lowercase()
                val userBase = rawUserLang.substringBefore('-')
                val isUserZhTw = userBase == "zh" && (
                    rawUserLang.contains("tw") ||
                    rawUserLang.contains("hk") ||
                    rawUserLang.contains("mo") ||
                    rawUserLang.contains("hant")
                )
                val isUserZhCn = userBase == "zh" && !isUserZhTw

                val fullLyricsText = lines.mapNotNull { it.text }.filter { it.isNotBlank() }.joinToString("\n")
                val isTradToSimp = isUserZhCn && (
                    translationPromptText == context.getString(R.string.translate_zh_tw_prompt) ||
                        TranslationHelper.isLikelyTraditionalChinese(fullLyricsText)
                )
                val isSimpToTrad = isUserZhTw && (
                    translationPromptText == context.getString(R.string.translate_zh_cn_prompt) ||
                        TranslationHelper.isLikelySimplifiedChinese(fullLyricsText)
                )

                if (isTradToSimp || isSimpToTrad) {
                    val convertedEntries = withContext(Dispatchers.Default) {
                        lines.map { entry ->
                            if (entry.text.isNotBlank()) {
                                val convertFn: (String) -> String = if (isSimpToTrad) {
                                    TranslationHelper::convertSimplifiedToTraditional
                                } else {
                                    TranslationHelper::convertTraditionalToSimplified
                                }
                                val newLineText = convertFn(entry.text)
                                val newWords = entry.words?.map { word ->
                                    word.copy(text = convertFn(word.text))
                                }
                                entry.copy(text = newLineText, words = newWords)
                            } else {
                                entry.copy(words = null)
                            }
                        }
                    }
                    translatedLines = convertedEntries
                    showTranslated = true
                } else {
                    val itemsToTranslate = mutableListOf<String>()
                    lines.forEach { entry ->
                        if (entry.text.isNotBlank()) {
                            itemsToTranslate.add(entry.text)
                        }
                    }

                    val textToTranslate = itemsToTranslate.joinToString("\n")
                    val targetLang = TranslationHelper.normalizeTargetLanguage(rawUserLang)
                    val translatedText = TranslationHelper.translate(textToTranslate, targetLang)

                    if (translatedText != null) {
                        val translatedSplit = translatedText.replace("\r", "").split("\n")
                        val newEntries = lines.toMutableList()

                        var transIdx = 0
                        for (i in newEntries.indices) {
                            val entry = newEntries[i]
                            if (entry.text.isNotBlank()) {
                                val newLineText = translatedSplit.getOrElse(transIdx++) { entry.text }
                                newEntries[i] = entry.copy(text = newLineText, words = null)
                            } else {
                                newEntries[i] = entry.copy(words = null)
                            }
                        }

                        translatedLines = newEntries
                        showTranslated = true
                    } else {
                        Toast.makeText(context, R.string.translation_failed, Toast.LENGTH_SHORT).show()
                    }
                }

                isTranslating = false
            }
        }
    }

    val toggleRomanization = {
        showRomanized = !showRomanized
    }

    val playbackState by playerConnection.playbackState.collectAsState()
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val currentSong by playerConnection.currentSong.collectAsState(initial = null)

    val playerBackground by rememberEnumPreference(
        key = PlayerBackgroundStyleKey,
        defaultValue = PlayerBackgroundStyle.DEFAULT
    )

    val darkTheme by rememberEnumPreference(DarkModeKey, defaultValue = DarkMode.AUTO)
    val isSystemInDarkTheme = isSystemInDarkTheme()
    val useDarkTheme = remember(darkTheme, isSystemInDarkTheme) {
        if (darkTheme == DarkMode.AUTO) isSystemInDarkTheme else darkTheme == DarkMode.ON
    }

    val expressiveAccent = when (playerBackground) {
        PlayerBackgroundStyle.DEFAULT -> MaterialTheme.colorScheme.primary
        else -> Color.White
    }
    val textColor = expressiveAccent

    val textBackgroundColor = when (playerBackground) {
        PlayerBackgroundStyle.DEFAULT -> MaterialTheme.colorScheme.onBackground
        PlayerBackgroundStyle.BLUR, 
        PlayerBackgroundStyle.GRADIENT, 
        PlayerBackgroundStyle.APPLE_MUSIC, 
        PlayerBackgroundStyle.IMMERSIVE_ARTWORK, 
        PlayerBackgroundStyle.LIVE_MESH -> Color.White
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    var gradientColors by remember { mutableStateOf<List<Color>>(emptyList()) }
    val gradientColorsCache = remember { mutableMapOf<String, List<Color>>() }

    LaunchedEffect(currentMetadata?.id, playerBackground) {
        if ((playerBackground == PlayerBackgroundStyle.GRADIENT || playerBackground == PlayerBackgroundStyle.APPLE_MUSIC || playerBackground == PlayerBackgroundStyle.IMMERSIVE_ARTWORK) && currentMetadata?.thumbnailUrl != null) {
            val cachedColors = gradientColorsCache[currentMetadata.id]
            if (cachedColors != null) {
                gradientColors = cachedColors
                return@LaunchedEffect
            }

            withContext(Dispatchers.IO) {
                try {
                    val fallbackColors = listOf(primaryColor, secondaryColor, tertiaryColor)
                    gradientColorsCache[currentMetadata.id] = fallbackColors
                    withContext(Dispatchers.Main) { gradientColors = fallbackColors }
                } catch (e: Exception) {
                    val fallbackColors = listOf(primaryColor, secondaryColor, tertiaryColor)
                    gradientColorsCache[currentMetadata.id] = fallbackColors
                    withContext(Dispatchers.Main) { gradientColors = fallbackColors }
                }
            }
        } else {
            gradientColors = emptyList()
        }
    }

    LaunchedEffect(currentSongId) {
        currentSongId?.let { songId ->
            if (lyricsCache.containsKey(songId)) {
                val cached = lyricsCache[songId]
                currentLyricsEntity = cached
                return@LaunchedEffect
            }

            isLoadingLyrics = true

            withContext(Dispatchers.IO) {
                try {
                    val existingLyrics = try {
                        database.getLyrics(songId)
                    } catch (e: Throwable) {
                        null
                    }

                    if (existingLyrics != null && existingLyrics.lyrics != LYRICS_NOT_FOUND) {
                        val newCache = lyricsCache.toMutableMap().apply {
                            put(songId, existingLyrics)
                        }
                        lyricsCache = newCache
                        currentLyricsEntity = existingLyrics

                        val text = existingLyrics.lyrics.trim()
                        if (!text.startsWith("[provider:")) {
                            scope.launch(Dispatchers.IO) {
                                try {
                                    val entryPoint = EntryPointAccessors.fromApplication(
                                        context.applicationContext,
                                        com.cgens67.avidtune.di.LyricsHelperEntryPoint::class.java
                                    )
                                    val lyricsHelper = entryPoint.lyricsHelper()
                                    val fetchedResult: LyricsResult? = currentMetadata?.let { lyricsHelper.getLyrics(it) }
                                    
                                    val fetchedLyrics = fetchedResult?.lyrics
                                    val pName = fetchedResult?.providerName

                                    if (!fetchedLyrics.isNullOrBlank() && fetchedLyrics != LYRICS_NOT_FOUND) {
                                        val textToSave = if (pName != null) "[provider:${pName}]\n$fetchedLyrics" else fetchedLyrics
                                        val upgradedEntity = LyricsEntity(songId, textToSave)
                                        try {
                                            database.query {
                                                upsert(upgradedEntity)
                                            }
                                        } catch (e: Throwable) {}

                                        currentLyricsEntity = upgradedEntity
                                        val upgradedCache = lyricsCache.toMutableMap().apply {
                                            put(songId, upgradedEntity)
                                        }
                                        lyricsCache = upgradedCache
                                    }
                                } catch (e: Throwable) {
                                }
                            }
                        }
                    } else {
                        try {
                            val entryPoint = EntryPointAccessors.fromApplication(
                                context.applicationContext,
                                com.cgens67.avidtune.di.LyricsHelperEntryPoint::class.java
                            )
                            val lyricsHelper = entryPoint.lyricsHelper()
                            val fetchedResult: LyricsResult? = currentMetadata?.let { lyricsHelper.getLyrics(it) }
                            
                            val fetchedLyrics = fetchedResult?.lyrics
                            val pName = fetchedResult?.providerName

                            val entity = if (!fetchedLyrics.isNullOrBlank() && fetchedLyrics != LYRICS_NOT_FOUND) {
                                val textToSave = if (pName != null) "[provider:${pName}]\n$fetchedLyrics" else fetchedLyrics
                                LyricsEntity(songId, textToSave)
                            } else {
                                LyricsEntity(songId, LYRICS_NOT_FOUND)
                            }

                            try {
                                database.query {
                                    upsert(entity)
                                }
                            } catch (e: Throwable) {}

                            val newCache = lyricsCache.toMutableMap().apply {
                                put(songId, entity)
                            }
                            lyricsCache = newCache
                            currentLyricsEntity = entity
                        } catch (e: Throwable) {
                            val errorEntity = LyricsEntity(songId, LYRICS_NOT_FOUND)
                            val newCache = lyricsCache.toMutableMap().apply {
                                put(songId, errorEntity)
                            }
                            lyricsCache = newCache
                            currentLyricsEntity = errorEntity
                        }
                    }
                } catch (e: Exception) {
                    val errorEntity = LyricsEntity(songId, LYRICS_NOT_FOUND)
                    val newCache = lyricsCache.toMutableMap().apply {
                        put(songId, errorEntity)
                    }
                    lyricsCache = newCache
                    currentLyricsEntity = errorEntity
                } finally {
                    isLoadingLyrics = false
                }
            }
        }
    }

    LaunchedEffect(lines, showLyricsTranslatePrompt) {
        isSelectionModeActive = false
        selectedIndices.clear()
        currentLineIndex = -1
        currentMainLineIndex = -1
        deferredCurrentMainLineIndex = 0
        previousMainLineIndex = 0
        initialScrollDone = false
        shouldScrollToFirstLine = true
        isAutoScrollEnabled = true
        translatedLines = null
        showTranslated = false
        showTranslatePrompt = false
        translationPromptText = ""
        isScriptConversionPrompt = false

        if (showLyricsTranslatePrompt && lines.isNotEmpty() && originalLyrics != LYRICS_NOT_FOUND) {
            val fullText = lines.mapNotNull { it.text }.filter { it.isNotBlank() }.joinToString("\n")
            val textOnly = fullText.take(500)
            if (textOnly.isNotBlank()) {
                val effectiveCode = runCatching {
                    LocaleManager.getInstance(context).getEffectiveLanguageCode()
                }.getOrNull()
                val locale = java.util.Locale.getDefault()
                val userLang = when {
                    !effectiveCode.isNullOrBlank() && effectiveCode != "system" && effectiveCode != "SYSTEM_DEFAULT" && effectiveCode != "system_default" -> effectiveCode
                    locale.language.isNotBlank() -> locale.toLanguageTag()
                    else -> "en"
                }.replace('_', '-').lowercase()
                val userBase = userLang.substringBefore('-')
                val isUserZhTw = userBase == "zh" && (
                    userLang.contains("tw") ||
                    userLang.contains("hk") ||
                    userLang.contains("mo") ||
                    userLang.contains("hant")
                )
                val isUserZhCn = userBase == "zh" && !isUserZhTw

                if (isUserZhCn && TranslationHelper.isLikelyTraditionalChinese(fullText)) {
                    translationPromptText = context.getString(R.string.translate_zh_tw_prompt)
                    isScriptConversionPrompt = true
                    showTranslatePrompt = true
                } else if (isUserZhTw && TranslationHelper.isLikelySimplifiedChinese(fullText)) {
                    translationPromptText = context.getString(R.string.translate_zh_cn_prompt)
                    isScriptConversionPrompt = true
                    showTranslatePrompt = true
                } else {
                    val detectedLang = TranslationHelper.detectLanguage(textOnly)
                    if (detectedLang != null && detectedLang != "und") {
                        val detectedLower = detectedLang.replace('_', '-').lowercase()
                        if (isUserZhCn && (detectedLower == "zh-tw" || detectedLower == "zh-hant")) {
                            translationPromptText = context.getString(R.string.translate_zh_tw_prompt)
                            isScriptConversionPrompt = true
                            showTranslatePrompt = true
                        } else if (isUserZhTw && (detectedLower == "zh-cn" || detectedLower == "zh-hans" || detectedLower == "zh")) {
                            translationPromptText = context.getString(R.string.translate_zh_cn_prompt)
                            isScriptConversionPrompt = true
                            showTranslatePrompt = true
                        } else if (!detectedLower.startsWith(userBase)) {
                            translationPromptText = context.getString(R.string.translate_lyrics_prompt)
                            isScriptConversionPrompt = false
                            showTranslatePrompt = true
                        }
                    }
                }
            }
        }
    }

    BackHandler(enabled = isSelectionModeActive || isFullscreen) {
        when {
            isSelectionModeActive -> {
                isSelectionModeActive = false
                selectedIndices.clear()
            }
            isFullscreen -> onNavigateBack?.invoke()
        }
    }

    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput) {
                    isAutoScrollEnabled = false
                }
                if (!isSelectionModeActive) {
                    lastPreviewTime = System.currentTimeMillis()
                }
                return super.onPostScroll(consumed, available, source)
            }

            override suspend fun onPostFling(
                consumed: androidx.compose.ui.unit.Velocity,
                available: androidx.compose.ui.unit.Velocity
            ): androidx.compose.ui.unit.Velocity {
                isAutoScrollEnabled = false
                if (!isSelectionModeActive) {
                    lastPreviewTime = System.currentTimeMillis()
                }
                return super.onPostFling(consumed, available)
            }
        }
    }

    LaunchedEffect(Unit) {
        if (isFullscreen) {
            cornerRadius = 16f
        }
    }

    LaunchedEffect(showMaxSelectionToast) {
        if (showMaxSelectionToast) {
            Toast.makeText(
                context,
                context.getString(R.string.max_selection_limit, maxSelectionLimit),
                Toast.LENGTH_SHORT
            ).show()
            showMaxSelectionToast = false
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                val visibleItemsInfo = lazyListState.layoutInfo.visibleItemsInfo
                val isCurrentLineVisible = visibleItemsInfo.any { it.index == currentMainLineIndex }
                if (isCurrentLineVisible) {
                    initialScrollDone = false
                }
                isAppMinimized = true
            } else if (event == Lifecycle.Event.ON_START) {
                isAppMinimized = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(originalLyrics, lyricsOffsetMs, currentSkipSegments, sponsorBlockEnabled, isPlaying, isAppMinimized) {
        if (originalLyrics.isNullOrEmpty() || !isSynced) {
            currentLineIndex = -1
            currentMainLineIndex = -1
            return@LaunchedEffect
        }

        fun updateCurrentLine() {
            val sliderPos = sliderPositionProvider()
            isSeeking = sliderPos != null
            val basePosition = sliderPos ?: playerConnection.player.currentPosition

            var sponsorBlockOffset = 0L
            if (sponsorBlockEnabled) {
                for (segment in currentSkipSegments) {
                    if (basePosition >= segment.second) {
                        sponsorBlockOffset += (segment.second - segment.first)
                    } else if (basePosition > segment.first) {
                        sponsorBlockOffset += (basePosition - segment.first)
                    }
                }
            }

            val rawIndex = findCurrentLineIndex(
                lines,
                basePosition - sponsorBlockOffset + lyricsOffsetMs
            )
            currentLineIndex = rawIndex

            var mainIdx = rawIndex
            while (mainIdx >= 0 && lines.getOrNull(mainIdx)?.isBackground == true) {
                mainIdx--
            }
            currentMainLineIndex = mainIdx
        }

        updateCurrentLine()
        if (isPlaying && !isAppMinimized) {
            while (isActive) {
                delay(50)
                updateCurrentLine()
            }
        }
    }

    LaunchedEffect(isSeeking, lastPreviewTime) {
        if (isSeeking) {
            lastPreviewTime = 0L
        } else if (lastPreviewTime != 0L) {
            delay(if (isFullscreen) 2.seconds else LyricsPreviewTime)
            lastPreviewTime = 0L
        }
    }

    suspend fun performSmoothPageScroll(targetIndex: Int, duration: Int = 1500) {
        if (isAnimating) return
        isAnimating = true
        try {
            val itemInfo = lazyListState.layoutInfo.visibleItemsInfo
                .firstOrNull { it.index == targetIndex }
            if (itemInfo != null) {
                val viewportHeight = lazyListState.layoutInfo.viewportEndOffset -
                        lazyListState.layoutInfo.viewportStartOffset
                val center = lazyListState.layoutInfo.viewportStartOffset + (viewportHeight / 2)
                val itemCenter = itemInfo.offset + itemInfo.size / 2
                val offset = itemCenter - center
                if (kotlin.math.abs(offset) > 10) {
                    if (animateLyrics) {
                        lazyListState.animateScrollBy(
                            value = offset.toFloat(),
                            animationSpec = tween(durationMillis = duration)
                        )
                    } else {
                        lazyListState.animateScrollBy(
                            value = offset.toFloat(),
                            animationSpec = tween(durationMillis = 1)
                        )
                    }
                }
            } else {
                lazyListState.scrollToItem(targetIndex)
            }
        } finally {
            isAnimating = false
        }
    }

    LaunchedEffect(currentMainLineIndex, lastPreviewTime, initialScrollDone, isAutoScrollEnabled) {
        if (!isSynced) return@LaunchedEffect

        if (currentMainLineIndex != -1) {
            deferredCurrentMainLineIndex = currentMainLineIndex
        }

        if (isAutoScrollEnabled) {
            if ((currentMainLineIndex == 0 && shouldScrollToFirstLine) || !initialScrollDone) {
                shouldScrollToFirstLine = false
                val initialCenterIndex = kotlin.math.max(0, currentMainLineIndex)
                performSmoothPageScroll(initialCenterIndex, 800)
                if (!isAppMinimized) {
                    initialScrollDone = true
                }
            } else if (currentMainLineIndex != -1) {
                if (isSeeking) {
                    val seekCenterIndex = kotlin.math.max(0, currentMainLineIndex - 1)
                    performSmoothPageScroll(seekCenterIndex, 500)
                } else if ((lastPreviewTime == 0L || currentMainLineIndex != previousMainLineIndex) && scrollLyrics) {
                    if (currentMainLineIndex != previousMainLineIndex) {
                        performSmoothPageScroll(currentMainLineIndex, 1500)
                    }
                }
            }
        }
        if (currentMainLineIndex > 0) {
            shouldScrollToFirstLine = true
        }
        previousMainLineIndex = currentMainLineIndex
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (isFullscreen) MaterialTheme.colorScheme.background else Color.Transparent)
    ) {
        if (isFullscreen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = backgroundAlpha() }
            ) {
                when (playerBackground) {
                    PlayerBackgroundStyle.BLUR -> {
                        currentMetadata?.let { metadata ->
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(metadata.thumbnailUrl)
                                    .size(if (disableBlur) 512 else 128)
                                    .allowHardware(true)
                                    .build(),
                                contentDescription = null,
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .let { if (!disableBlur) it.blur(if (useDarkTheme) 150.dp else 100.dp) else it }
                            )
                        }
                    }
                    PlayerBackgroundStyle.GRADIENT -> {
                        if (gradientColors.isNotEmpty()) {
                            val gradientColorStops = if (gradientColors.size >= 3) {
                                arrayOf(
                                    0.0f to gradientColors[0],
                                    0.5f to gradientColors[1],
                                    1.0f to gradientColors[2]
                                )
                            } else {
                                arrayOf(
                                    0.0f to gradientColors[0],
                                    0.6f to gradientColors[0].copy(alpha = 0.7f),
                                    1.0f to Color.Black
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Brush.verticalGradient(colorStops = gradientColorStops))
                            )
                        }
                    }
                    PlayerBackgroundStyle.APPLE_MUSIC -> {
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (gradientColors.isNotEmpty()) {
                                val color1 = gradientColors[0]
                                val color2 = gradientColors.getOrElse(1) { gradientColors[0].copy(alpha = 0.8f) }
                                val color3 = gradientColors.getOrElse(2) { gradientColors[0].copy(alpha = 0.6f) }

                                Canvas(modifier = Modifier
                                    .fillMaxSize()
                                    .let { if (!disableBlur) it.blur(32.dp) else it }
                                ) {
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            listOf(color1, color2, color3)
                                        )
                                    )

                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(color1, Color.Transparent),
                                            center = Offset(size.width * 0.2f, size.height * 0.2f),
                                            radius = size.width * 0.8f
                                        ),
                                        center = Offset(size.width * 0.2f, size.height * 0.2f),
                                        radius = size.width * 0.8f
                                    )

                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(color2, Color.Transparent),
                                            center = Offset(size.width * 0.8f, size.height * 0.5f),
                                            radius = size.width * 0.7f
                                        ),
                                        center = Offset(size.width * 0.8f, size.height * 0.5f),
                                        radius = size.width * 0.7f
                                    )

                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(color3, Color.Transparent),
                                            center = Offset(size.width * 0.3f, size.height * 0.8f),
                                            radius = size.width * 0.9f
                                        ),
                                        center = Offset(size.width * 0.3f, size.height * 0.8f),
                                        radius = size.width * 0.9f
                                    )
                                }
                            }
                        }
                    }
                    PlayerBackgroundStyle.IMMERSIVE_ARTWORK -> {
                        currentMetadata?.let { metadata ->
                            Box(modifier = Modifier.fillMaxSize()) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(metadata.thumbnailUrl)
                                        .size(128, 128)
                                        .crossfade(600)
                                        .allowHardware(false)
                                        .build(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .let { if (!disableBlur) it.blur(100.dp) else it }
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                0.00f to Color.Black.copy(alpha = 0.45f),
                                                0.55f to Color.Black.copy(alpha = 0.65f),
                                                1.00f to Color.Black.copy(alpha = 0.85f)
                                            )
                                        )
                                )
                            }
                        }
                    }
                    PlayerBackgroundStyle.LIVE_MESH -> {
                        currentMetadata?.let { metadata ->
                            var anchorRotation by remember { mutableFloatStateOf(0f) }
                            var fastRotation by remember { mutableFloatStateOf(35f) }
                            var slowRotation by remember { mutableFloatStateOf(140f) }
                            val isMeshAnimating = isPlaying && !isAppMinimized
                            LaunchedEffect(isMeshAnimating) {
                                if (!isMeshAnimating) return@LaunchedEffect
                                var lastNanos = 0L
                                while (true) {
                                    withFrameNanos { frameNanos ->
                                        if (lastNanos != 0L) {
                                            val dtSec = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                                            anchorRotation = (anchorRotation - dtSec * (360f / 80f)) % 360f
                                            fastRotation = (fastRotation + dtSec * (360f / 40f)) % 360f
                                            slowRotation = (slowRotation + dtSec * (360f / 60f)) % 360f
                                        }
                                        lastNanos = frameNanos
                                    }
                                }
                            }

                            val saturationMatrix = remember { ColorMatrix().apply { setToSaturation(1.8f) } }
                            
                            Box(modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = 3f; scaleY = 3f }) {
                                val imageRequest = remember(metadata.thumbnailUrl) {
                                    ImageRequest.Builder(context)
                                        .data(metadata.thumbnailUrl)
                                        .size(64, 64)
                                        .allowHardware(true)
                                        .build()
                                }
                                
                                val blurAmount = if (!disableBlur) 32.dp else 0.dp

                                AsyncImage(
                                    model = imageRequest,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    colorFilter = ColorFilter.colorMatrix(saturationMatrix),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .let { if (blurAmount > 0.dp) it.blur(blurAmount) else it }
                                        .graphicsLayer { rotationZ = anchorRotation }
                                )

                                AsyncImage(
                                    model = imageRequest,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    alignment = Alignment.TopStart,
                                    colorFilter = ColorFilter.colorMatrix(saturationMatrix),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .let { if (blurAmount > 0.dp) it.blur(blurAmount) else it }
                                        .graphicsLayer { 
                                            rotationZ = fastRotation
                                            alpha = 0.6f
                                        }
                                )

                                AsyncImage(
                                    model = imageRequest,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    alignment = Alignment.BottomEnd,
                                    colorFilter = ColorFilter.colorMatrix(saturationMatrix),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .let { if (blurAmount > 0.dp) it.blur(blurAmount) else it }
                                        .graphicsLayer { 
                                            rotationZ = slowRotation
                                            alpha = 0.5f
                                        }
                                )
                                
                                Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.2f)))
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.25f))
                                            )
                                        )
                                )
                            }
                        }
                    }
                    PlayerBackgroundStyle.DEFAULT -> {
                    }
                }

                if (playerBackground != PlayerBackgroundStyle.DEFAULT) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = if (useDarkTheme) 0.3f else 0.45f))
                    )
                }
            }
        }

        val appSystemBarsInsets = rememberAppSystemBarsInsets()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(appSystemBarsInsets.asPaddingValues())
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 16.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                BoxWithConstraints(
                    contentAlignment = Alignment.TopStart,
                    modifier = Modifier
                        .fillMaxSize()
                ) {
                    val isPromptOverlayVisible = showLyricsTranslatePrompt && showTranslatePrompt && !isTranslating && !showTranslated && displayedLines.isNotEmpty()
                    val baseTopPadding = if (isFullscreen) 64.dp else 100.dp
                    val animatedTopPadding by animateDpAsState(
                        targetValue = if (isPromptOverlayVisible) baseTopPadding + 48.dp else baseTopPadding,
                        animationSpec = tween(250),
                        label = "lyricsV1TopPadding"
                    )
                    val lyricsContentAlpha by animateFloatAsState(
                        targetValue = if (isTranslating) 0.45f else 1f,
                        animationSpec = tween(250),
                        label = "lyricsV1ContentAlpha"
                    )

                    val associatedMainIndices = remember(displayedLines) {
                        var lastMain = -1
                        IntArray(displayedLines.size) { idx ->
                            val line = displayedLines[idx]
                            if (!line.isBackground) {
                                lastMain = idx
                                idx
                            } else {
                                lastMain
                            }
                        }
                    }

                    val gapEndByIndex = remember(displayedLines) {
                        LongArray(displayedLines.size) { idx ->
                            val line = displayedLines[idx]
                            line.words?.maxOfOrNull { (it.endTime * 1000).toLong() } ?: (line.time + 3000L)
                        }
                    }

                    CompositionLocalProvider(
                        LocalLyricsAppleMusicBlur provides appleMusicLyricsBlur,
                        LocalLyricsDisableBlur provides disableBlur,
                        LocalLyricsTextMeasurer provides sharedTextMeasurer
                    ) {
                        LazyColumn(
                            state = lazyListState,
                            contentPadding = PaddingValues(
                                top = animatedTopPadding,
                                bottom = if (isFullscreen) 180.dp else 0.dp,
                                start = 8.dp,
                                end = 8.dp
                            ),
                            modifier = Modifier
                                .alpha(lyricsContentAlpha)
                                .fadingEdge(vertical = 32.dp)
                                .nestedScroll(nestedScrollConnection)
                        ) {
                            val displayedCurrentMainLineIndex =
                                if (isSeeking || isSelectionModeActive)
                                    deferredCurrentMainLineIndex
                                else
                                    currentMainLineIndex

                            if (isLoadingLyrics) {
                                item(key = "loading_lyrics") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 64.dp),
                                        contentAlignment = when (lyricsTextPosition) {
                                            LyricsPosition.LEFT -> Alignment.CenterStart
                                            LyricsPosition.CENTER -> Alignment.Center
                                            LyricsPosition.RIGHT -> Alignment.CenterEnd
                                        }
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(16.dp)
                                        ) {
                                            androidx.compose.material3.LoadingIndicator(
                                                color = expressiveAccent
                                            )
                                            Text(
                                                text = stringResource(R.string.loading_lyrics),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = expressiveAccent.copy(alpha = 0.7f)
                                            )
                                        }
                                    }
                                }
                            } else {
                                itemsIndexed(
                                    items = displayedLines,
                                    key = { index, item -> "$index-${item.time}" },
                                    contentType = { _, _ -> "lyric_line" }
                                ) { index, item ->
                                    val isSelected = selectedIndices.contains(index)

                                    val isAssociatedBg = item.isBackground &&
                                        displayedCurrentMainLineIndex >= 0 &&
                                        index > displayedCurrentMainLineIndex &&
                                        associatedMainIndices[index] == displayedCurrentMainLineIndex

                                    val isActiveLine = (index == displayedCurrentMainLineIndex || isAssociatedBg) && isSynced
                                    val distance = if (isActiveLine) 0 else kotlin.math.abs(index - displayedCurrentMainLineIndex)

                                    val romText = if (showRomanized) romanizedLines?.getOrNull(index) else null

                                    LyricsLine(
                                        entry = item,
                                        romanizedText = romText,
                                        isSynced = isSynced,
                                        isActive = isActiveLine,
                                        distanceFromCurrent = distance,
                                        lyricsTextPosition = lyricsTextPosition,
                                        textColor = expressiveAccent,
                                        textSize = 25f,
                                        lineSpacing = 4f,
                                        onClick = {
                                            if (isSelectionModeActive) {
                                                if (isSelected) {
                                                    selectedIndices.remove(index)
                                                    if (selectedIndices.isEmpty()) {
                                                        isSelectionModeActive = false
                                                    }
                                                } else {
                                                    if (selectedIndices.size < maxSelectionLimit) {
                                                        selectedIndices.add(index)
                                                    } else {
                                                        showMaxSelectionToast = true
                                                    }
                                                }
                                            } else if (isSynced && changeLyrics) {
                                                var targetVideoTime = item.time - lyricsOffsetMs
                                                if (sponsorBlockEnabled) {
                                                    for (segment in currentSkipSegments) {
                                                        if (targetVideoTime >= segment.first) {
                                                            targetVideoTime += (segment.second - segment.first)
                                                        }
                                                    }
                                                }
                                                playerConnection.player.seekTo(targetVideoTime)
                                                scope.launch {
                                                    performSmoothPageScroll(index, 1500)
                                                }
                                                lastPreviewTime = 0L
                                            }
                                        },
                                        onLongClick = {
                                            if (!isSelectionModeActive) {
                                                isSelectionModeActive = true
                                                selectedIndices.add(index)
                                            } else if (!isSelected && selectedIndices.size < maxSelectionLimit) {
                                                selectedIndices.add(index)
                                            } else if (!isSelected) {
                                                showMaxSelectionToast = true
                                            }
                                        },
                                        isSelected = isSelected,
                                        isSelectionModeActive = isSelectionModeActive,
                                        isAutoScrollActive = isAutoScrollEnabled,
                                        animateLyrics = animateLyrics,
                                        lyricsOffset = lyricsOffsetMs,
                                        currentSkipSegments = currentSkipSegments,
                                        sponsorBlockEnabled = sponsorBlockEnabled,
                                        modifier = Modifier
                                    )

                                    val nextItem = displayedLines.getOrNull(index + 1)
                                    if (enableInstrumentalIndicator && isSynced && nextItem != null && !item.isBackground && !nextItem.isBackground) {
                                        val itemEnd = gapEndByIndex[index]
                                        val gapDuration = nextItem.time - itemEnd

                                        if (gapDuration >= instrumentalThresholdMs) {
                                            GapIndicator(
                                                gapStart = itemEnd,
                                                gapEnd = nextItem.time,
                                                playerConnection = playerConnection,
                                                lyricsOffset = lyricsOffsetMs,
                                                color = expressiveAccent,
                                                isPlaying = isPlaying && !isAppMinimized,
                                                currentSkipSegments = currentSkipSegments,
                                                sponsorBlockEnabled = sponsorBlockEnabled
                                            )
                                        }
                                    }
                                }

                                if (originalLyrics != LYRICS_NOT_FOUND && !lyricsProviderName.isNullOrBlank()) {
                                    item(key = "provider_credit") {
                                        Text(
                                            text = stringResource(R.string.lyrics_provided_by, lyricsProviderName ?: ""),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = textColor.copy(alpha = 0.5f),
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 24.dp, bottom = 16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (originalLyrics == LYRICS_NOT_FOUND) {
                        Card(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .fillMaxWidth(0.8f)
                                .padding(vertical = 32.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f)
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.music_note),
                                    contentDescription = null,
                                    modifier = Modifier.size(32.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Text(
                                    text = stringResource(R.string.lyrics_not_found),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )

                                Text(
                                    text = stringResource(R.string.lyrics_not_available_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    val isDarkBackdrop = textColor.luminance() > 0.5f

                    if (isFullscreen) {
                        Surface(
                            onClick = { onNavigateBack?.invoke() },
                            shape = CircleShape,
                            color = textColor.copy(alpha = 0.14f),
                            contentColor = textColor,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(top = 4.dp)
                                .size(48.dp)
                                .testTag("lyrics_v1_back_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    painter = painterResource(R.drawable.arrow_back),
                                    contentDescription = stringResource(R.string.back),
                                    tint = textColor,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    LyricsTranslatingPillOverlay(
                        visible = isTranslating && displayedLines.isNotEmpty(),
                        isDarkBackdrop = isDarkBackdrop,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(
                                top = 4.dp,
                                start = if (isFullscreen) 56.dp else 8.dp,
                                end = if (isFullscreen) 56.dp else 8.dp
                            ),
                        tag = "lyrics_v1_translating_indicator"
                    )

                    LyricsTranslationPromptOverlay(
                        visible = showLyricsTranslatePrompt && showTranslatePrompt && !isTranslating && !showTranslated && displayedLines.isNotEmpty(),
                        promptText = translationPromptText,
                        isScriptConversionPrompt = isScriptConversionPrompt,
                        isDarkBackdrop = isDarkBackdrop,
                        onDismiss = { showTranslatePrompt = false },
                        onConfirm = { toggleTranslation() },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(
                                top = 4.dp,
                                start = if (isFullscreen) 56.dp else 4.dp,
                                end = if (isFullscreen) 56.dp else 4.dp
                            ),
                        promptTag = "lyrics_v1_translate_prompt",
                        dismissTag = "lyrics_v1_translate_dismiss",
                        confirmTag = "lyrics_v1_translate_confirm"
                    )
                }
            }
            LyricsFullscreenFooter(
                playerConnection = playerConnection,
                playbackState = playbackState,
                isPlaying = isPlaying,
                isFullscreen = isFullscreen,
                isAppMinimized = isAppMinimized,
                animateLyrics = animateLyrics,
                swipeThumbnail = swipeThumbnail,
                canSkipPrevious = canSkipPrevious,
                canSkipNext = canSkipNext,
                currentMetadata = currentMetadata,
                currentSongLiked = currentSong?.song?.liked == true,
                activeLyricsEntity = activeLyricsEntity,
                textBackgroundColor = textBackgroundColor,
                sliderStyle = sliderStyle,
                currentSkipSegments = currentSkipSegments,
                sponsorBlockEnabled = sponsorBlockEnabled,
                showTranslated = showTranslated,
                onToggleTranslation = { toggleTranslation() },
                showRomanized = showRomanized,
                onToggleRomanization = { toggleRomanization() },
                menuState = menuState,
                navController = navController,
            )
        }

        AnimatedVisibility(
            visible = !isAutoScrollEnabled && isSynced && !isSelectionModeActive,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 188.dp)
        ) {
            AutoScrollFloatingPill(
                onClick = {
                    scope.launch {
                        performSmoothPageScroll(currentLineIndex, 1500)
                    }
                    isAutoScrollEnabled = true
                },
                modifier = Modifier.padding(32.dp)
            )
        }

        AnimatedVisibility(
            visible = isSelectionModeActive,
            enter = fadeIn(tween(300)) + slideInVertically(tween(300)) { it },
            exit = fadeOut(tween(300)) + slideOutVertically(tween(300)) { it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 148.dp)
        ) {
            LyricsSelectionActionDock(
                selectedCount = selectedIndices.size,
                onCancel = {
                    isSelectionModeActive = false
                    selectedIndices.clear()
                },
                onShare = {
                    val sortedIndices = selectedIndices.sorted()
                    val selectedLyricsText = sortedIndices
                        .mapNotNull { displayedLines.getOrNull(it)?.text }
                        .filter { it.isNotBlank() }
                        .joinToString("\n")

                    if (selectedLyricsText.isNotBlank()) {
                        shareDialogData = Triple(
                            selectedLyricsText,
                            currentMetadata?.title ?: "",
                            currentMetadata?.artists?.joinToString { it.name } ?: ""
                        )
                        showShareDialog = true
                    }
                    isSelectionModeActive = false
                    selectedIndices.clear()
                },
                modifier = Modifier.padding(32.dp)
            )
        }
    }

    if (showProgressDialog) {
        BasicAlertDialog(onDismissRequest = { }) {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Box(modifier = Modifier.padding(32.dp)) {
                    Text(
                        text = stringResource(R.string.generating_image) + "\n" + stringResource(R.string.please_wait),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }

    if (showShareDialog && shareDialogData != null) {
        ShareLyricsDialog(
            lyricsText = shareDialogData!!.first,
            songTitle = shareDialogData!!.second,
            artists = shareDialogData!!.third,
            mediaMetadata = currentMetadata,
            onDismiss = {
                showShareDialog = false
                shareDialogData = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GapIndicator(
    gapStart: Long,
    gapEnd: Long,
    playerConnection: PlayerConnection,
    lyricsOffset: Long,
    color: Color,
    isPlaying: Boolean = true,
    currentSkipSegments: List<Pair<Long, Long>> = emptyList(),
    sponsorBlockEnabled: Boolean = false
) {
    val gapDuration = (gapEnd - gapStart).coerceAtLeast(0L)
    if (gapDuration <= 1000L) return

    fun computeSmoothPos(currentVideoPos: Long): Long {
        var sponsorBlockOffset = 0L
        if (sponsorBlockEnabled) {
            for (segment in currentSkipSegments) {
                if (currentVideoPos >= segment.second) {
                    sponsorBlockOffset += (segment.second - segment.first)
                } else if (currentVideoPos > segment.first) {
                    sponsorBlockOffset += (currentVideoPos - segment.first)
                }
            }
        }
        return currentVideoPos - sponsorBlockOffset + lyricsOffset
    }

    var smoothPosition by remember(playerConnection, gapStart, gapEnd, lyricsOffset, sponsorBlockEnabled, currentSkipSegments) {
        mutableLongStateOf(computeSmoothPos(playerConnection.player.currentPosition))
    }

    DisposableEffect(playerConnection, gapStart, gapEnd, lyricsOffset, sponsorBlockEnabled, currentSkipSegments) {
        fun syncPosition() {
            smoothPosition = computeSmoothPos(playerConnection.player.currentPosition)
        }
        syncPosition()
        val listener = object : Player.Listener {
            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int
            ) {
                syncPosition()
            }

            override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
                syncPosition()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                syncPosition()
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                syncPosition()
            }
        }
        playerConnection.player.addListener(listener)
        onDispose {
            playerConnection.player.removeListener(listener)
        }
    }

    LaunchedEffect(playerConnection, isPlaying, currentSkipSegments, sponsorBlockEnabled, gapStart, gapEnd, lyricsOffset) {
        val initialPos = computeSmoothPos(playerConnection.player.currentPosition)
        smoothPosition = initialPos

        val windowStart = gapStart - 1500L
        val windowEnd = gapEnd + 1500L
        var lastPlayerPos = playerConnection.player.currentPosition
        var lastUpdateTime = System.currentTimeMillis()

        if (isPlaying) {
            while (isActive) {
                val now = System.currentTimeMillis()
                val playerPos = playerConnection.player.currentPosition
                val actuallyPlaying = playerConnection.player.isPlaying
                if (playerPos != lastPlayerPos || !actuallyPlaying) {
                    lastPlayerPos = playerPos
                    lastUpdateTime = now
                }
                val elapsed = if (actuallyPlaying) (now - lastUpdateTime).coerceAtLeast(0L) else 0L
                val predictedPos = computeSmoothPos(lastPlayerPos + elapsed)

                if (actuallyPlaying && predictedPos in windowStart..windowEnd) {
                    withFrameMillis {
                        val fNow = System.currentTimeMillis()
                        val fPlayerPos = playerConnection.player.currentPosition
                        val fPlaying = playerConnection.player.isPlaying
                        if (fPlayerPos != lastPlayerPos || !fPlaying) {
                            lastPlayerPos = fPlayerPos
                            lastUpdateTime = fNow
                        }
                        val fElapsed = if (fPlaying) (fNow - lastUpdateTime).coerceAtLeast(0L) else 0L
                        smoothPosition = computeSmoothPos(lastPlayerPos + fElapsed)
                    }
                } else {
                    smoothPosition = predictedPos
                    delay(150L)
                }
            }
        } else {
            // Even when paused, keep indicator synced in case position changes without discontinuity callbacks.
            while (isActive) {
                val currentPos = computeSmoothPos(playerConnection.player.currentPosition)
                if (currentPos != smoothPosition) {
                    smoothPosition = currentPos
                }
                delay(250L)
            }
        }
    }

    val progress by remember(gapStart, gapEnd, gapDuration) {
        derivedStateOf {
            ((smoothPosition - gapStart).toFloat() / gapDuration.toFloat()).coerceIn(0f, 1f)
        }
    }
    val exitLeadMs = minOf(1200L, gapDuration / 2L)
    val isVisible by remember(gapStart, gapEnd, exitLeadMs) {
        derivedStateOf {
            smoothPosition in gapStart..(gapEnd - exitLeadMs)
        }
    }

    val smoothEasing = remember { CubicBezierEasing(0.42f, 0f, 0.58f, 1f) }

    AnimatedVisibility(
        visible = isVisible,
        enter = expandVertically(
            animationSpec = tween(durationMillis = 900, easing = smoothEasing),
            expandFrom = Alignment.Top,
            clip = false
        ) + fadeIn(
            animationSpec = tween(durationMillis = 1000, delayMillis = 180, easing = smoothEasing)
        ) + scaleIn(
            animationSpec = tween(durationMillis = 1000, delayMillis = 120, easing = smoothEasing),
            initialScale = 0.78f
        ),
        exit = fadeOut(
            animationSpec = tween(durationMillis = 700, easing = smoothEasing)
        ) + scaleOut(
            animationSpec = tween(durationMillis = 800, easing = smoothEasing),
            targetScale = 0.78f
        ) + shrinkVertically(
            animationSpec = tween(durationMillis = 850, delayMillis = 320, easing = smoothEasing),
            shrinkTowards = Alignment.Top,
            clip = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.material3.CircularWavyProgressIndicator(
                progress = { progress },
                color = color,
                trackColor = color.copy(alpha = 0.22f),
                amplitude = { 1f },
                modifier = Modifier.size(40.dp)
            )
        }
    }
}

private fun calculateAutoSwipeThreshold(swipeSensitivity: Float): Int {
    return (600 / (1f + exp(-(-11.44748 * swipeSensitivity + 9.04945)))).roundToInt()
}

val LyricsPreviewTime = 2.seconds
const val ANIMATE_SCROLL_DURATION = 300L

@Composable
fun AutoScrollFloatingPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "autoScrollScale"
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = CircleShape,
        color = Color(0xFF1E1E24).copy(alpha = 0.85f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
        shadowElevation = 16.dp,
        modifier = modifier
            .scale(scale)
            .height(44.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.sync),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
            }

            Text(
                text = stringResource(R.string.auto_scroll),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

@Composable
fun LyricsSelectionActionDock(
    selectedCount: Int,
    onCancel: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = Color(0xFF18181E).copy(alpha = 0.88f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
        shadowElevation = 20.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val cancelInteraction = remember { MutableInteractionSource() }
            val cancelPressed by cancelInteraction.collectIsPressedAsState()
            val cancelScale by animateFloatAsState(
                targetValue = if (cancelPressed) 0.93f else 1f,
                animationSpec = spring(stiffness = Spring.StiffnessMedium),
                label = "cancelScale"
            )

            Surface(
                onClick = onCancel,
                interactionSource = cancelInteraction,
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.12f),
                modifier = Modifier
                    .scale(cancelScale)
                    .size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.close),
                        contentDescription = stringResource(R.string.cancel),
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White.copy(alpha = 0.08f),
                modifier = Modifier.height(34.dp)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = pluralStringResource(R.plurals.n_selected, selectedCount, selectedCount),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.75f)
                    )
                }
            }

            val shareInteraction = remember { MutableInteractionSource() }
            val sharePressed by shareInteraction.collectIsPressedAsState()
            val shareScale by animateFloatAsState(
                targetValue = if (sharePressed) 0.94f else 1f,
                animationSpec = spring(stiffness = Spring.StiffnessMedium),
                label = "shareScale"
            )

            Surface(
                onClick = onShare,
                enabled = selectedCount > 0,
                interactionSource = shareInteraction,
                shape = RoundedCornerShape(18.dp),
                color = if (selectedCount > 0) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.15f),
                modifier = Modifier
                    .scale(shareScale)
                    .height(42.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.share),
                        contentDescription = null,
                        tint = if (selectedCount > 0) MaterialTheme.colorScheme.onPrimary else Color.White.copy(alpha = 0.4f),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.share),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (selectedCount > 0) MaterialTheme.colorScheme.onPrimary else Color.White.copy(alpha = 0.4f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LyricsFullscreenFooter(
    playerConnection: PlayerConnection,
    playbackState: Int,
    isPlaying: Boolean,
    isFullscreen: Boolean,
    isAppMinimized: Boolean,
    animateLyrics: Boolean,
    swipeThumbnail: Boolean,
    canSkipPrevious: Boolean,
    canSkipNext: Boolean,
    currentMetadata: MediaMetadata?,
    currentSongLiked: Boolean,
    activeLyricsEntity: LyricsEntity?,
    textBackgroundColor: Color,
    sliderStyle: SliderStyle,
    currentSkipSegments: List<Pair<Long, Long>>,
    sponsorBlockEnabled: Boolean,
    showTranslated: Boolean,
    onToggleTranslation: () -> Unit,
    showRomanized: Boolean,
    onToggleRomanization: () -> Unit,
    menuState: MenuState,
    navController: NavController?,
) {
    var position by rememberSaveable(playbackState) { mutableLongStateOf(playerConnection.player.currentPosition) }
    var duration by rememberSaveable(playbackState) { mutableLongStateOf(playerConnection.player.duration) }
    var sliderPosition by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(playbackState, isPlaying, isAppMinimized, isFullscreen) {
        if (isFullscreen && playbackState == Player.STATE_READY) {
            position = playerConnection.player.currentPosition
            duration = playerConnection.player.duration
            if (isPlaying && !isAppMinimized) {
                while (isActive) {
                    delay(150)
                    position = playerConnection.player.currentPosition
                    duration = playerConnection.player.duration
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 16.dp)
    ) {
        val coroutineScope = rememberCoroutineScope()
        val offsetXAnimatable = remember { Animatable(0f) }
        var dragStartTime by remember { mutableLongStateOf(0L) }
        var totalDragDistance by remember { mutableFloatStateOf(0f) }
        val layoutDirection = LocalLayoutDirection.current

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .pointerInput(swipeThumbnail) {
                        if (!swipeThumbnail) return@pointerInput
                        detectHorizontalDragGestures(
                            onDragStart = {
                                dragStartTime = System.currentTimeMillis()
                                totalDragDistance = 0f
                            },
                            onDragCancel = {
                                coroutineScope.launch {
                                    offsetXAnimatable.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessLow
                                        )
                                    )
                                }
                            },
                            onHorizontalDrag = { _, dragAmount ->
                                val adjustedDragAmount = if (layoutDirection == LayoutDirection.Rtl)
                                    -dragAmount else dragAmount
                                val allowLeft = adjustedDragAmount < 0 && canSkipNext
                                val allowRight = adjustedDragAmount > 0 && canSkipPrevious

                                if (allowLeft || allowRight) {
                                    totalDragDistance += adjustedDragAmount.absoluteValue
                                    coroutineScope.launch {
                                        offsetXAnimatable.snapTo(offsetXAnimatable.value + adjustedDragAmount)
                                    }
                                }
                            },
                            onDragEnd = {
                                val dragDuration = System.currentTimeMillis() - dragStartTime
                                val velocity = if (dragDuration > 0)
                                    totalDragDistance / dragDuration else 0f
                                val currentOffset = offsetXAnimatable.value

                                val minDistanceThreshold = 50f
                                val velocityThreshold = (0.73f * -8.25f) + 8.5f
                                val autoSwipeThreshold = (600 / (1f + exp(-(-11.44748 * 0.73f + 9.04945)))).roundToInt()

                                val shouldChangeSong = (
                                    currentOffset.absoluteValue > minDistanceThreshold &&
                                        velocity > velocityThreshold
                                    ) || (currentOffset.absoluteValue > autoSwipeThreshold)

                                if (shouldChangeSong) {
                                    val isRightSwipe = currentOffset > 0
                                    if (isRightSwipe && canSkipPrevious) {
                                        playerConnection.seekToPrevious()
                                    } else if (!isRightSwipe && canSkipNext) {
                                        playerConnection.seekToNext()
                                    }
                                }

                                coroutineScope.launch {
                                    offsetXAnimatable.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessLow
                                        )
                                    )
                                }
                            }
                        )
                    }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .offset { IntOffset(offsetXAnimatable.value.roundToInt(), 0) }
                        .fillMaxWidth()
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                if (playbackState == androidx.media3.common.Player.STATE_ENDED) {
                                    playerConnection.player.seekTo(0, 0)
                                    if (!playerConnection.player.playWhenReady) {
                                        playerConnection.togglePlayPause()
                                    }
                                } else {
                                    playerConnection.togglePlayPause()
                                }
                            }
                    ) {
                        currentMetadata?.let { metadata ->
                            AsyncImage(
                                model = metadata.thumbnailUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        val overlayAlphaState by androidx.compose.animation.core.animateFloatAsState(
                            targetValue = if (isPlaying) 0.4f else 0.4f,
                            label = "overlay_alpha",
                            animationSpec = if (animateLyrics) spring() else snap()
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = overlayAlphaState))
                        )

                        androidx.compose.animation.AnimatedVisibility(
                            visible = playbackState == androidx.media3.common.Player.STATE_ENDED || !isPlaying || isPlaying,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            Icon(
                                painter = painterResource(
                                    if (playbackState == androidx.media3.common.Player.STATE_ENDED) {
                                        R.drawable.replay
                                    } else if (isPlaying) {
                                        R.drawable.pause
                                    } else {
                                        R.drawable.play
                                    }
                                ),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.weight(1f)
                    ) {
                        currentMetadata?.let { metadata ->
                            Text(
                                text = metadata.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = textBackgroundColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = if (metadata.artists.isNotEmpty()) {
                                    metadata.artists.joinToString(", ") { it.name }
                                } else {
                                    stringResource(R.string.unknown)
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 14.sp
                                ),
                                color = textBackgroundColor.copy(alpha = 0.7f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (offsetXAnimatable.value.absoluteValue > 20f) {
                    if (offsetXAnimatable.value > 0 && canSkipPrevious) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(start = 8.dp)
                                .alpha((offsetXAnimatable.value.absoluteValue / 100f).coerceIn(0.2f, 0.6f))
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.skip_previous),
                                contentDescription = null,
                                tint = textBackgroundColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    if (offsetXAnimatable.value < 0 && canSkipNext) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 8.dp)
                                .alpha((offsetXAnimatable.value.absoluteValue / 100f).coerceIn(0.2f, 0.6f))
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.skip_next),
                                contentDescription = null,
                                tint = textBackgroundColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clickable {
                            playerConnection.toggleLike()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(
                            if (currentSongLiked)
                                R.drawable.favorite
                            else R.drawable.favorite_border
                        ),
                        contentDescription = if (currentSongLiked) stringResource(R.string.remove_from_library) else stringResource(R.string.add_to_library),
                        tint = if (currentSongLiked)
                            MaterialTheme.colorScheme.error
                        else
                            textBackgroundColor.copy(alpha = 0.8f),
                        modifier = Modifier.size(20.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clickable {
                            currentMetadata?.let { metadata ->
                                menuState.show {
                                    LyricsMenu(
                                        lyricsEntity = activeLyricsEntity,
                                        mediaMetadata = metadata,
                                        onDismiss = menuState::dismiss,
                                        isTranslated = showTranslated,
                                        onTranslateClick = onToggleTranslation,
                                        isRomanized = showRomanized,
                                        onRomanizeClick = onToggleRomanization,
                                        navController = navController
                                    )
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.more_horiz),
                        contentDescription = stringResource(R.string.more_options),
                        tint = textBackgroundColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        val sponsorFractions = remember(currentSkipSegments, duration, sponsorBlockEnabled) {
            if (!sponsorBlockEnabled || duration <= 0L) emptyList()
            else currentSkipSegments.map { (startMs, endMs) ->
                (startMs.toFloat() / duration).coerceIn(0f, 1f) to (endMs.toFloat() / duration).coerceIn(0f, 1f)
            }
        }

        val currentProgressFrac = if (duration > 0) ((sliderPosition ?: position).toFloat() / duration).coerceIn(0f, 1f) else 0f

        when (sliderStyle) {
            SliderStyle.DEFAULT -> {
                DefaultExpressivePlayerSlider(
                    value = (sliderPosition ?: position).toFloat(),
                    valueRange = 0f..(if (duration == C.TIME_UNSET) 0f else duration.toFloat()),
                    onValueChange = { sliderPosition = it.toLong() },
                    onValueChangeFinished = {
                        sliderPosition?.let {
                            playerConnection.player.seekTo(it)
                            position = it
                        }
                        sliderPosition = null
                    },
                    colors = SliderDefaults.colors(
                        activeTrackColor = textBackgroundColor,
                        inactiveTrackColor = textBackgroundColor.copy(alpha = 0.3f),
                        thumbColor = textBackgroundColor
                    ),
                    sponsorSegments = sponsorFractions,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            SliderStyle.SQUIGGLY -> {
                WavyPlayerSlider(
                    value = (sliderPosition ?: position).toFloat(),
                    valueRange = 0f..(if (duration == C.TIME_UNSET) 0f else duration.toFloat()),
                    onValueChange = { sliderPosition = it.toLong() },
                    onValueChangeFinished = {
                        sliderPosition?.let {
                            playerConnection.player.seekTo(it)
                            position = it
                        }
                        sliderPosition = null
                    },
                    isPlaying = isPlaying && animateLyrics,
                    colors = SliderDefaults.colors(
                        activeTrackColor = textBackgroundColor,
                        inactiveTrackColor = textBackgroundColor.copy(alpha = 0.3f),
                        thumbColor = textBackgroundColor
                    ),
                    sponsorSegments = sponsorFractions,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            SliderStyle.SLIM -> {
                SlimPlayerSlider(
                    value = (sliderPosition ?: position).toFloat(),
                    valueRange = 0f..(if (duration == C.TIME_UNSET) 0f else duration.toFloat()),
                    onValueChange = { sliderPosition = it.toLong() },
                    onValueChangeFinished = {
                        sliderPosition?.let {
                            playerConnection.player.seekTo(it)
                            position = it
                        }
                        sliderPosition = null
                    },
                    colors = SliderDefaults.colors(
                        activeTrackColor = textBackgroundColor,
                        inactiveTrackColor = textBackgroundColor.copy(alpha = 0.3f),
                        thumbColor = textBackgroundColor
                    ),
                    sponsorSegments = sponsorFractions,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            SliderStyle.EXPANDING -> {
                val trackInteractionSource = remember { MutableInteractionSource() }
                val isTrackDragged by trackInteractionSource.collectIsDraggedAsState()
                val isTrackPressed by trackInteractionSource.collectIsPressedAsState()
                val isTrackActive = isTrackDragged || isTrackPressed

                val trackHeight by animateDpAsState(
                    targetValue = if (isTrackActive) 12.dp else 6.dp,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
                    label = "trackScale"
                )

                val lyricsSliderRange = 0f..(if (duration == C.TIME_UNSET || duration <= 0L) 0f else duration.toFloat())
                val lyricsSliderState = rememberSyncedSliderState(
                    value = (sliderPosition ?: position).toFloat(),
                    valueRange = lyricsSliderRange,
                )
                Slider(
                    state = lyricsSliderState,
                    onValueChange = { newValue ->
                        lyricsSliderState.value = newValue
                        sliderPosition = newValue.toLong()
                    },
                    onValueChangeFinished = {
                        sliderPosition?.let { pos ->
                            playerConnection.player.seekTo(pos)
                            position = pos
                        }
                        sliderPosition = null
                    },
                    interactionSource = trackInteractionSource,
                    thumb = { Spacer(modifier = Modifier.size(0.dp)) },
                    track = { sliderState ->
                        PlayerSliderTrack(
                            sliderState = sliderState,
                            trackHeight = trackHeight,
                            colors = SliderDefaults.colors(
                                activeTrackColor = textBackgroundColor,
                                inactiveTrackColor = textBackgroundColor.copy(alpha = 0.3f),
                                thumbColor = textBackgroundColor
                            ),
                            sponsorSegments = sponsorFractions
                        )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = makeTimeString(sliderPosition ?: position),
                style = MaterialTheme.typography.labelMedium,
                color = textBackgroundColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Text(
                text = if (duration != C.TIME_UNSET) makeTimeString(duration) else "",
                style = MaterialTheme.typography.labelMedium,
                color = textBackgroundColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}