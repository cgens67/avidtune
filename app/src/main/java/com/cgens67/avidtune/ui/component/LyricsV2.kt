package com.cgens67.avidtune.ui.component

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cgens67.avidtune.LocalDatabase
import com.cgens67.avidtune.LocalPlayerConnection
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.AnimateLyricsKey
import com.cgens67.avidtune.constants.EnableLyricsRomanizationKey
import com.cgens67.avidtune.constants.LyricsClickKey
import com.cgens67.avidtune.constants.LyricsRomanizeCyrillicByLineKey
import com.cgens67.avidtune.constants.LyricsRomanizeLanguagesKey
import com.cgens67.avidtune.constants.LyricsScrollKey
import com.cgens67.avidtune.constants.LyricsTextPositionKey
import com.cgens67.avidtune.lyrics.LyricsRomanizer
import com.cgens67.avidtune.db.entities.LyricsEntity
import com.cgens67.avidtune.db.entities.LyricsEntity.Companion.LYRICS_NOT_FOUND
import com.cgens67.avidtune.di.LyricsHelperEntryPoint
import com.cgens67.avidtune.lyrics.LyricsEntry
import com.cgens67.avidtune.lyrics.LyricsUtils.findCurrentLineIndex
import com.cgens67.avidtune.lyrics.LyricsUtils.parseLyrics
import com.cgens67.avidtune.models.MediaMetadata
import com.cgens67.avidtune.models.toMediaMetadata
import com.cgens67.avidtune.ui.screens.settings.LyricsPosition
import com.cgens67.avidtune.ui.utils.fadingEdge
import com.cgens67.avidtune.utils.TranslationHelper
import com.cgens67.avidtune.utils.rememberEnumPreference
import com.cgens67.avidtune.utils.rememberPreference
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import kotlin.math.abs

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LyricsV2(
    mediaMetadata: MediaMetadata?,
    showLyrics: Boolean = true,
    positionProvider: () -> Long?,
    modifier: Modifier = Modifier,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    showRomanized: Boolean? = null,
    translateTrigger: Int = 0,
    onTranslatedStateChange: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    val database = LocalDatabase.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val coroutineScope = rememberCoroutineScope()
    val currentPositionProvider by rememberUpdatedState(positionProvider)

    val songId = mediaMetadata?.id

    var lyricsCache by remember { mutableStateOf<Map<String, LyricsEntity>>(emptyMap()) }
    var currentLyricsEntity by remember(songId) {
        mutableStateOf<LyricsEntity?>(lyricsCache[songId])
    }
    var isLoadingLyrics by remember(songId) { mutableStateOf(false) }

    val rawLyricsEntity by playerConnection.currentLyrics.collectAsState(initial = null)
    val activeLyricsEntity = rawLyricsEntity?.takeIf { it.id == songId } ?: currentLyricsEntity

    // Sharing and line selection states
    var isSelectionModeActive by remember(songId) { mutableStateOf(false) }
    val selectedIndices = remember(songId) { mutableStateListOf<Int>() }
    var showMaxSelectionToast by remember { mutableStateOf(false) }
    val maxSelectionLimit = 5
    var showShareDialog by remember { mutableStateOf(false) }
    var shareDialogData by remember { mutableStateOf<Triple<String, String, String>?>(null) }

    var isAutoScrollEnabled by rememberSaveable { mutableStateOf(true) }

    BackHandler(enabled = isSelectionModeActive) {
        isSelectionModeActive = false
        selectedIndices.clear()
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

    LaunchedEffect(songId) {
        val metadata = mediaMetadata ?: return@LaunchedEffect
        val id = songId ?: return@LaunchedEffect

        isSelectionModeActive = false
        selectedIndices.clear()
        isAutoScrollEnabled = true

        if (lyricsCache.containsKey(id)) {
            currentLyricsEntity = lyricsCache[id]
            val text = currentLyricsEntity?.lyrics?.trim()
            if (!text.isNullOrBlank() && text != LYRICS_NOT_FOUND && text.startsWith("[provider:")) {
                return@LaunchedEffect
            }
        }

        isLoadingLyrics = true

        withContext(Dispatchers.IO) {
            try {
                val existingLyrics = try {
                    database.getLyrics(id)
                } catch (e: Throwable) {
                    null
                }

                val dbSong = try { database.song(id).firstOrNull() } catch (e: Throwable) { null }
                val resolvedDuration = if (metadata.duration > 0) {
                    if (metadata.duration > 10000) metadata.duration / 1000 else metadata.duration
                } else if (dbSong != null && dbSong.song.duration > 0) {
                    dbSong.song.duration
                } else {
                    val pDur = (playerConnection.player.duration / 1000).toInt()
                    if (pDur > 0) pDur else -1
                }

                val resolvedArtists = if (metadata.artists.isNotEmpty() && metadata.artists.any { it.name.isNotBlank() }) {
                    metadata.artists
                } else if (dbSong != null && dbSong.artists.isNotEmpty()) {
                    dbSong.artists.map { MediaMetadata.Artist(it.id, it.name) }
                } else {
                    metadata.artists
                }

                val resolvedMetadata = metadata.copy(
                    artists = resolvedArtists,
                    duration = resolvedDuration
                )

                if (existingLyrics != null && existingLyrics.lyrics != LYRICS_NOT_FOUND && existingLyrics.lyrics.isNotBlank()) {
                    val text = existingLyrics.lyrics.trim()
                    withContext(Dispatchers.Main) {
                        currentLyricsEntity = existingLyrics
                        lyricsCache = lyricsCache + (id to existingLyrics)
                    }

                    if (!text.startsWith("[provider:")) {
                        try {
                            val entryPoint = EntryPointAccessors.fromApplication(
                                context.applicationContext,
                                LyricsHelperEntryPoint::class.java
                            )
                            val lyricsHelper = entryPoint.lyricsHelper()
                            val fetchedResult = lyricsHelper.getLyrics(resolvedMetadata)

                            val fetchedLyrics = fetchedResult.lyrics
                            val pName = fetchedResult.providerName

                            if (fetchedLyrics.isNotBlank() && fetchedLyrics != LYRICS_NOT_FOUND) {
                                val textToSave = "[provider:$pName]\n$fetchedLyrics"
                                val upgradedEntity = LyricsEntity(id, textToSave)
                                database.query {
                                    upsert(upgradedEntity)
                                }
                                withContext(Dispatchers.Main) {
                                    currentLyricsEntity = upgradedEntity
                                    lyricsCache = lyricsCache + (id to upgradedEntity)
                                }
                            }
                        } catch (e: Throwable) {
                            Timber.e(e, "Error upgrading lyrics in LyricsV2")
                        }
                    }
                } else {
                    try {
                        val entryPoint = EntryPointAccessors.fromApplication(
                            context.applicationContext,
                            LyricsHelperEntryPoint::class.java
                        )
                        val lyricsHelper = entryPoint.lyricsHelper()
                        val fetchedResult = lyricsHelper.getLyrics(resolvedMetadata)

                        val fetchedLyrics = fetchedResult.lyrics
                        val pName = fetchedResult.providerName

                        val textToSave = if (fetchedLyrics.isNotBlank() && fetchedLyrics != LYRICS_NOT_FOUND) {
                            "[provider:$pName]\n$fetchedLyrics"
                        } else {
                            LYRICS_NOT_FOUND
                        }

                        val entity = LyricsEntity(id, textToSave)
                        database.query {
                            upsert(entity)
                        }

                        withContext(Dispatchers.Main) {
                            currentLyricsEntity = entity
                            lyricsCache = lyricsCache + (id to entity)
                        }
                    } catch (e: Throwable) {
                        Timber.e(e, "Error fetching lyrics in LyricsV2")
                        val errorEntity = LyricsEntity(id, LYRICS_NOT_FOUND)
                        withContext(Dispatchers.Main) {
                            currentLyricsEntity = errorEntity
                            lyricsCache = lyricsCache + (id to errorEntity)
                        }
                    }
                }
            } catch (e: Exception) {
                Timber.e(e, "Exception in LyricsV2 lyrics loader")
                val errorEntity = LyricsEntity(id, LYRICS_NOT_FOUND)
                withContext(Dispatchers.Main) {
                    currentLyricsEntity = errorEntity
                    lyricsCache = lyricsCache + (id to errorEntity)
                }
            } finally {
                withContext(Dispatchers.Main) {
                    isLoadingLyrics = false
                }
            }
        }
    }

    val lyricsTextPosition by rememberEnumPreference(LyricsTextPositionKey, LyricsPosition.CENTER)
    val changeLyrics by rememberPreference(LyricsClickKey, true)
    val scrollLyrics by rememberPreference(LyricsScrollKey, true)
    val animateLyrics by rememberPreference(AnimateLyricsKey, true)
    val enableLyricsRomanization by rememberPreference(EnableLyricsRomanizationKey, false)
    val romanizeCyrillicByLine by rememberPreference(LyricsRomanizeCyrillicByLineKey, false)
    val romanizeLanguagesStr by rememberPreference(
        LyricsRomanizeLanguagesKey,
        LyricsRomanizer.DEFAULT_ROMANIZE_LANGUAGES,
    )
    val enabledRomanizationLanguages = remember(romanizeLanguagesStr) {
        LyricsRomanizer.enabledLanguageSet(romanizeLanguagesStr)
    }
    val isRomanizationVisible = showRomanized ?: enableLyricsRomanization
    val currentSkipSegments by playerConnection.currentSkipSegments.collectAsState()
    val sponsorBlockEnabled by playerConnection.sponsorBlockEnabled.collectAsState()

    val rawLyricsText = activeLyricsEntity?.lyrics
    val isNotFound = remember(rawLyricsText) {
        rawLyricsText != null && (
            rawLyricsText == LYRICS_NOT_FOUND ||
            rawLyricsText.isBlank()
        )
    }

    val originalLyrics = remember(rawLyricsText) {
        var text = rawLyricsText?.trim()
        if (text != null && text.startsWith("[provider:")) {
            text = text.substringAfter('\n').trim()
        }
        text
    }

    val lyricsOffsetMs = remember(rawLyricsText) {
        val raw = rawLyricsText.orEmpty()
        Regex("\\[offset:(-?\\d+)\\]").find(raw)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
    }

    val lyricsProviderName = remember(rawLyricsText) {
        val text = rawLyricsText?.trim()
        if (text != null && text.startsWith("[provider:")) {
            text.substringBefore('\n').trim().removePrefix("[provider:").removeSuffix("]")
        } else {
            null
        }
    }

    val isSynced = remember(originalLyrics) {
        !originalLyrics.isNullOrEmpty() && (
            "\\[\\d\\d:\\d\\d\\.\\d{2,3}\\]".toRegex().containsMatchIn(originalLyrics) ||
            "<\\d\\d:\\d\\d\\.\\d{2,3}>".toRegex().containsMatchIn(originalLyrics)
        )
    }

    val lines = remember(originalLyrics, isNotFound) {
        if (originalLyrics.isNullOrEmpty() || isNotFound) {
            emptyList()
        } else if (isSynced) {
            listOf(LyricsEntry.HEAD_LYRICS_ENTRY) + parseLyrics(originalLyrics)
        } else {
            originalLyrics.lines().mapIndexed { index, line ->
                LyricsEntry(index * 100L, line)
            }
        }
    }

    var translatedLines by remember(songId) { mutableStateOf<List<LyricsEntry>?>(null) }
    var showTranslated by remember(songId) { mutableStateOf(false) }
    var isTranslating by remember(songId) { mutableStateOf(false) }
    var showTranslatePrompt by remember(songId) { mutableStateOf(false) }
    var translationPromptText by remember(songId) { mutableStateOf("") }
    var isScriptConversionPrompt by remember(songId) { mutableStateOf(false) }

    val displayedLines = remember(lines, translatedLines, showTranslated) {
        if (showTranslated && translatedLines != null) translatedLines!! else lines
    }

    LaunchedEffect(showTranslated, songId) {
        onTranslatedStateChange(showTranslated)
    }

    val toggleTranslation = {
        if (!isTranslating) {
            if (showTranslated) {
                showTranslated = false
            } else if (translatedLines != null) {
                showTranslated = true
            } else {
                coroutineScope.launch {
                    isTranslating = true
                    showTranslatePrompt = false

                    val effectiveCode = runCatching {
                        LocaleManager.getInstance(context).getEffectiveLanguageCode()
                    }.getOrNull()
                    val locale = java.util.Locale.getDefault()
                    val rawUserLang = when {
                        !effectiveCode.isNullOrBlank() &&
                            effectiveCode != "system" &&
                            effectiveCode != "SYSTEM_DEFAULT" &&
                            effectiveCode != "system_default" -> effectiveCode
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
                        val itemsToTranslate = lines.map { it.text }.filter { it.isNotBlank() }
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
    }

    var handledTranslateTrigger by remember(songId) { mutableIntStateOf(translateTrigger) }
    LaunchedEffect(translateTrigger) {
        if (translateTrigger > handledTranslateTrigger) {
            handledTranslateTrigger = translateTrigger
            toggleTranslation()
        }
    }

    LaunchedEffect(lines) {
        translatedLines = null
        showTranslated = false
        showTranslatePrompt = false
        translationPromptText = ""
        isScriptConversionPrompt = false

        if (lines.isNotEmpty() && originalLyrics != LYRICS_NOT_FOUND) {
            val fullText = lines.mapNotNull { it.text }.filter { it.isNotBlank() }.joinToString("\n")
            val textOnly = fullText.take(500)
            if (textOnly.isNotBlank()) {
                val effectiveCode = runCatching {
                    LocaleManager.getInstance(context).getEffectiveLanguageCode()
                }.getOrNull()
                val locale = java.util.Locale.getDefault()
                val userLang = when {
                    !effectiveCode.isNullOrBlank() &&
                        effectiveCode != "system" &&
                        effectiveCode != "SYSTEM_DEFAULT" &&
                        effectiveCode != "system_default" -> effectiveCode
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

    var romanizedLines by remember(
        songId,
        lines,
        enabledRomanizationLanguages,
        romanizeCyrillicByLine,
    ) { mutableStateOf<List<String>?>(null) }

    LaunchedEffect(
        isRomanizationVisible,
        lines,
        enabledRomanizationLanguages,
        romanizeCyrillicByLine,
    ) {
        if (isRomanizationVisible && romanizedLines == null && lines.isNotEmpty()) {
            romanizedLines = LyricsRomanizer.romanizeLines(
                lines = lines.map { it.text },
                enabledLanguages = enabledRomanizationLanguages,
                cyrillicByLine = romanizeCyrillicByLine,
            )
        }
    }

    var currentMainLineIndex by remember(songId) { mutableIntStateOf(-1) }
    var previousMainLineIndex by remember(songId) { mutableIntStateOf(-1) }
    val lazyListState = rememberLazyListState()
    val isPlaying by playerConnection.isPlaying.collectAsState()

    // Sync position tracking
    LaunchedEffect(songId, originalLyrics, lyricsOffsetMs, currentSkipSegments, sponsorBlockEnabled, isPlaying, displayedLines) {
        if (originalLyrics.isNullOrEmpty() || !isSynced) {
            currentMainLineIndex = -1
            return@LaunchedEffect
        }

        fun updateCurrentLine() {
            val basePosition = currentPositionProvider() ?: playerConnection.player.currentPosition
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
                displayedLines,
                basePosition - sponsorBlockOffset + lyricsOffsetMs
            )
            var mainIdx = rawIndex
            while (mainIdx >= 0 && displayedLines.getOrNull(mainIdx)?.isBackground == true) {
                mainIdx--
            }
            currentMainLineIndex = mainIdx
        }

        updateCurrentLine()
        if (isPlaying) {
            while (isActive) {
                delay(50)
                updateCurrentLine()
            }
        }
    }

    suspend fun scrollToCenter(targetIndex: Int, animate: Boolean = true) {
        if (targetIndex !in displayedLines.indices) return
        val viewportHeight = lazyListState.layoutInfo.viewportEndOffset - lazyListState.layoutInfo.viewportStartOffset
        val center = lazyListState.layoutInfo.viewportStartOffset + (viewportHeight / 2)
        var itemInfo = lazyListState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == targetIndex }

        if (itemInfo == null) {
            val centerOffset = if (viewportHeight > 0) -(viewportHeight / 2) else 0
            lazyListState.scrollToItem(targetIndex, centerOffset)
            delay(20)
            itemInfo = lazyListState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == targetIndex }
        }

        if (itemInfo != null) {
            val itemCenter = itemInfo.offset + itemInfo.size / 2
            val offset = itemCenter - center
            if (abs(offset) > 10) {
                lazyListState.animateScrollBy(
                    value = offset.toFloat(),
                    animationSpec = if (animate && animateLyrics) tween(800, easing = FastOutSlowInEasing) else tween(1)
                )
            }
        }
    }

    // Auto-scroll to current lyric line
    LaunchedEffect(currentMainLineIndex, isAutoScrollEnabled) {
        if (!isSynced || !scrollLyrics || currentMainLineIndex == -1 || isSelectionModeActive || !isAutoScrollEnabled) return@LaunchedEffect
        if (currentMainLineIndex != previousMainLineIndex) {
            previousMainLineIndex = currentMainLineIndex

            if (lazyListState.layoutInfo.viewportEndOffset <= 0) {
                delay(50)
            }

            scrollToCenter(currentMainLineIndex)
        }
    }

    LaunchedEffect(songId) {
        currentMainLineIndex = -1
        previousMainLineIndex = -1
        isAutoScrollEnabled = true
        if (lines.isNotEmpty()) {
            lazyListState.scrollToItem(0)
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
                return super.onPostScroll(consumed, available, source)
            }

            override suspend fun onPostFling(
                consumed: Velocity,
                available: Velocity
            ): Velocity {
                isAutoScrollEnabled = false
                return super.onPostFling(consumed, available)
            }
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        if (displayedLines.isEmpty()) {
            if (isLoadingLyrics || activeLyricsEntity == null) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    CircularProgressIndicator(
                        color = textColor.copy(alpha = 0.8f),
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(32.dp)
                    )
                    Text(
                        text = stringResource(R.string.loading_lyrics),
                        style = MaterialTheme.typography.titleMedium,
                        color = textColor.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Text(
                    text = stringResource(R.string.lyrics_not_found),
                    style = MaterialTheme.typography.titleMedium,
                    color = textColor.copy(alpha = 0.6f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(24.dp)
                )
            }
        } else {
            val animatedTopPadding by animateDpAsState(
                targetValue = if (showTranslatePrompt && !isTranslating && !showTranslated) 144.dp else 100.dp,
                animationSpec = tween(250),
                label = "lyricsTopPadding"
            )
            val lyricsContentAlpha by animateFloatAsState(
                targetValue = if (isTranslating) 0.45f else 1f,
                animationSpec = tween(250),
                label = "lyricsContentAlpha"
            )
            LazyColumn(
                state = lazyListState,
                contentPadding = PaddingValues(
                    top = animatedTopPadding,
                    bottom = 120.dp,
                    start = 8.dp,
                    end = 8.dp
                ),
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(lyricsContentAlpha)
                    .fadingEdge(vertical = 48.dp)
                    .nestedScroll(nestedScrollConnection)
            ) {
                itemsIndexed(displayedLines, key = { idx, item -> "$idx-${item.time}" }) { index, item ->
                    val isSelected = selectedIndices.contains(index)
                    val isAssociatedBg = item.isBackground &&
                            currentMainLineIndex >= 0 &&
                            index > currentMainLineIndex &&
                            displayedLines.subList(currentMainLineIndex + 1, index + 1).all { it.isBackground }
                    val isActiveLine = (index == currentMainLineIndex || isAssociatedBg) && isSynced
                    val distance = if (isActiveLine) 0 else abs(index - currentMainLineIndex)

                    LyricsLine(
                        entry = item,
                        romanizedText = if (isRomanizationVisible) romanizedLines?.getOrNull(index) else null,
                        isSynced = isSynced,
                        isActive = isActiveLine,
                        distanceFromCurrent = distance,
                        lyricsTextPosition = lyricsTextPosition,
                        textColor = textColor,
                        textSize = 28f,
                        lineSpacing = 6f,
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
                                var targetTime = item.time - lyricsOffsetMs
                                if (sponsorBlockEnabled) {
                                    for (segment in currentSkipSegments) {
                                        if (targetTime >= segment.first) {
                                            targetTime += (segment.second - segment.first)
                                        }
                                    }
                                }
                                isAutoScrollEnabled = true
                                playerConnection.player.seekTo(targetTime.coerceAtLeast(0L))
                                coroutineScope.launch {
                                    scrollToCenter(index)
                                }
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
                        isAutoScrollActive = isAutoScrollEnabled && !isSelectionModeActive,
                        animateLyrics = animateLyrics,
                        lyricsOffset = lyricsOffsetMs,
                        currentSkipSegments = currentSkipSegments,
                        sponsorBlockEnabled = sponsorBlockEnabled,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (!lyricsProviderName.isNullOrBlank() && originalLyrics != LYRICS_NOT_FOUND) {
                    item(key = "provider_credit") {
                        Text(
                            text = stringResource(R.string.lyrics_provided_by, lyricsProviderName),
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

        val isDarkBackdrop = textColor.luminance() > 0.5f
        val overlayContainerColor = if (isDarkBackdrop) {
            Color(0xFF16161C).copy(alpha = 0.86f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.95f)
        }
        val overlayContentColor = if (isDarkBackdrop) {
            Color.White
        } else {
            MaterialTheme.colorScheme.onSurface
        }
        val overlaySecondaryColor = if (isDarkBackdrop) {
            Color.White.copy(alpha = 0.68f)
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
        val overlayBorder = if (isDarkBackdrop) {
            BorderStroke(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.24f),
                        Color.White.copy(alpha = 0.08f)
                    )
                )
            )
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
        }

        // Translating Loading Pill Overlay (always visible even when scrolled mid-song)
        AnimatedVisibility(
            visible = isTranslating && displayedLines.isNotEmpty(),
            enter = slideInVertically { -it } + fadeIn(tween(220)) + scaleIn(initialScale = 0.92f),
            exit = slideOutVertically { -it } + fadeOut(tween(180)) + scaleOut(targetScale = 0.92f),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp, start = 16.dp, end = 16.dp)
        ) {
            Surface(
                modifier = Modifier.testTag("lyrics_v2_translating_indicator"),
                shape = CircleShape,
                color = overlayContainerColor,
                border = overlayBorder,
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LoadingIndicator(
                        color = if (isDarkBackdrop) Color.White else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = stringResource(R.string.translating),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = overlayContentColor
                    )
                }
            }
        }

        // Translation / Simplified<->Traditional Chinese Prompt Banner
        AnimatedVisibility(
            visible = showTranslatePrompt && !isTranslating && !showTranslated && displayedLines.isNotEmpty(),
            enter = slideInVertically { -it } + fadeIn(tween(240)),
            exit = slideOutVertically { -it } + fadeOut(tween(180)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .testTag("lyrics_v2_translate_prompt"),
                shape = RoundedCornerShape(22.dp),
                color = overlayContainerColor,
                border = overlayBorder,
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(
                                    color = if (isDarkBackdrop) {
                                        Color.White.copy(alpha = 0.14f)
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.translate),
                                contentDescription = null,
                                tint = if (isDarkBackdrop) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = translationPromptText,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = overlayContentColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { showTranslatePrompt = false },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("lyrics_v2_translate_dismiss")
                        ) {
                            Text(
                                text = stringResource(R.string.dismiss),
                                color = overlaySecondaryColor,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Button(
                            onClick = { toggleTranslation() },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isDarkBackdrop) Color.White else MaterialTheme.colorScheme.primary,
                                contentColor = if (isDarkBackdrop) Color(0xFF141418) else MaterialTheme.colorScheme.onPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 18.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("lyrics_v2_translate_confirm")
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.translate),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(
                                    if (isScriptConversionPrompt) R.string.convert else R.string.Translate
                                ),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Auto-scroll Floating Pill
        AnimatedVisibility(
            visible = !isAutoScrollEnabled && isSynced && !isSelectionModeActive,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp)
        ) {
            Box(modifier = Modifier.padding(16.dp)) {
                AutoScrollFloatingPill(
                    onClick = {
                        coroutineScope.launch {
                            scrollToCenter(currentMainLineIndex)
                        }
                        isAutoScrollEnabled = true
                    }
                )
            }
        }

        // Floating Action Bar for Selection Mode (Cancel & Share Dock)
        AnimatedVisibility(
            visible = isSelectionModeActive,
            enter = fadeIn(tween(300)) + slideInVertically(tween(300)) { it },
            exit = fadeOut(tween(300)) + slideOutVertically(tween(300)) { it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp)
        ) {
            Box(modifier = Modifier.padding(16.dp)) {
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
                                mediaMetadata?.title ?: "",
                                mediaMetadata?.artists?.joinToString { it.name } ?: ""
                            )
                            showShareDialog = true
                        }
                        isSelectionModeActive = false
                        selectedIndices.clear()
                    }
                )
            }
        }
    }

    if (showShareDialog && shareDialogData != null) {
        ShareLyricsDialog(
            lyricsText = shareDialogData!!.first,
            songTitle = shareDialogData!!.second,
            artists = shareDialogData!!.third,
            mediaMetadata = mediaMetadata,
            onDismiss = {
                showShareDialog = false
                shareDialogData = null
            }
        )
    }
}
