package com.cgens67.innertube.pages

import com.cgens67.innertube.models.Artist
import com.cgens67.innertube.models.BrowseEndpoint.BrowseEndpointContextSupportedConfigs.BrowseEndpointContextMusicConfig.Companion.MUSIC_PAGE_TYPE_ARTIST
import com.cgens67.innertube.models.BrowseEndpoint.BrowseEndpointContextSupportedConfigs.BrowseEndpointContextMusicConfig.Companion.MUSIC_PAGE_TYPE_LIBRARY_ARTIST
import com.cgens67.innertube.models.BrowseEndpoint.BrowseEndpointContextSupportedConfigs.BrowseEndpointContextMusicConfig.Companion.MUSIC_PAGE_TYPE_USER_CHANNEL
import com.cgens67.innertube.models.Menu
import com.cgens67.innertube.models.MusicResponsiveListItemRenderer.FlexColumn
import com.cgens67.innertube.models.Run
import com.cgens67.innertube.models.splitBySeparator
import com.cgens67.innertube.utils.parseTime

object PageHelper {
    private val LIBRARY_ADD_ICONS = setOf("LIBRARY_ADD", "BOOKMARK_BORDER")
    private val LIBRARY_SAVED_ICONS = setOf("LIBRARY_SAVED", "BOOKMARK", "LIBRARY_REMOVE")
    private val ALL_LIBRARY_ICONS = LIBRARY_ADD_ICONS + LIBRARY_SAVED_ICONS

    private val VIEW_PLAY_SUFFIX_REGEX = Regex(
        """(?i)\d+[\d.,\s]*[kmb万萬亿億千]?\s*(?:次?\s*(?:播放|观看|觀看|收听|收聽)|views|plays|reproducciones|visualizaciones|vistas|aufrufe|vues|reproduções|escuchas|ecoutes|écoutes|visualizzazioni|weergaven|wyświetlenia|odtworzeń|zhlédnutí|visninger|katselukertaa|visningar|просмотров|прослушиваний|переглядів|회|回|次|再生|播放)"""
    )

    private val VIEW_PLAY_PREFIX_REGEX = Regex(
        """(?i)^(?:播放(?:次数|量)?|观看(?:次数|量)?|收听(?:次数)?|播放次數|觀看次數|收聽次數|再生(?:回数)?|시청|조회|재생|views?|plays?)\s*[:：]\s*\d+(?:[.,]\d+)?\s*[kmb万萬亿億千]*$"""
    )

    private val ARTIST_CONJUNCTION_TOKENS = setOf(
        "and", "&", "•", "·", "|", "/", ";", ",", "，", "、",
        "和", "与", "與", "及", "以及",
        "feat", "feat.", "ft", "ft.", "featuring", "with", "x"
    )

    private val PUNCTUATION_ONLY_REGEX = Regex("""^[\p{Punct}\s•·、，,：:]+$""")

    private val ARTIST_SPLIT_REGEX = Regex(
        """[,，、\s]+(?:和|与|與|及|以及)[,，、\s]+|^(?:和|与|與|及|以及)[,，、\s]+|[,，、\s]+(?:和|与|與|及|以及)$|,?\s*&\s*|,?\s+(?i:and)\s+|\s+(?i:feat\.?|ft\.?|featuring)\s+|,+\s+|\s*，\s*|\s*、\s*|,\s*[/;]\s*|\s*[/;]\s*|,?\s+(?i:x)\s+"""
    )

    private val PRESERVED_ARTIST_NAMES = setOf(
        "tyler, the creator",
        "earth, wind & fire",
        "earth, wind and fire",
        "kool & the gang",
        "kool and the gang",
        "simon & garfunkel",
        "simon and garfunkel",
        "crosby, stills, nash & young",
        "crosby, stills, nash and young",
        "crosby, stills & nash",
        "crosby, stills and nash",
        "hall & oates",
        "hall and oates",
        "brooks & dunn",
        "above & beyond",
        "tom petty and the heartbreakers",
        "tom petty & the heartbreakers",
        "huey lewis & the news",
        "huey lewis and the news",
        "kc & the sunshine band",
        "kc and the sunshine band",
        "bob marley & the wailers",
        "bob marley and the wailers",
        "sly & the family stone",
        "sly and the family stone",
        "marina and the diamonds",
        "mumford & sons",
        "mumford and sons",
        "of monsters and men",
        "king gizzard & the lizard wizard",
        "king gizzard and the lizard wizard",
        "joan jett & the blackhearts",
        "joan jett and the blackhearts",
        "the mamas & the papas",
        "the mamas and the papas",
        "blood, sweat & tears",
        "blood, sweat and tears",
        "iron & wine",
        "iron and wine",
        "fitz and the tantrums",
        "hootie & the blowfish",
        "hootie and the blowfish"
    )

    private fun String.normalizeArtistToken(): String =
        replace('\u00a0', ' ')
            .replace("\u200b", "")
            .trim()

    fun isViewsOrPlaysText(raw: String): Boolean {
        val text = raw.normalizeArtistToken()
        if (text.isEmpty() || text.isDurationText()) return false
        return VIEW_PLAY_PREFIX_REGEX.matches(text) ||
            VIEW_PLAY_SUFFIX_REGEX.containsMatchIn(text) ||
            text.endsWith("views", ignoreCase = true) ||
            text.endsWith("plays", ignoreCase = true) ||
            (text.contains("播放") && text.any { it.isDigit() })
    }

    fun isArtistConjunctionToken(raw: String): Boolean {
        val text = raw.normalizeArtistToken().lowercase()
        return text.isEmpty() || text in ARTIST_CONJUNCTION_TOKENS || PUNCTUATION_ONLY_REGEX.matches(text)
    }

    fun isInvalidArtistToken(raw: String): Boolean {
        val text = raw.normalizeArtistToken()
        if (text.isEmpty()) return true
        if (isArtistConjunctionToken(text)) return true
        if (isViewsOrPlaysText(text)) return true
        if (text.isDurationText()) return true
        return false
    }

    fun splitArtistNames(raw: String): List<String> {
        val trimmed = raw.normalizeArtistToken()
        if (trimmed.isEmpty()) return emptyList()
        if (PRESERVED_ARTIST_NAMES.contains(trimmed.lowercase())) {
            return listOf(trimmed)
        }
        return trimmed.split(ARTIST_SPLIT_REGEX)
            .map { it.normalizeArtistToken().trim(',', '，', '、', ';', ' ') }
            .filter { !isInvalidArtistToken(it) }
    }

    data class LibraryFeedbackTokens(
        val addToken: String?,
        val removeToken: String?,
    )

    fun isLibraryIcon(iconType: String?): Boolean {
        if (iconType == null) return false
        if (iconType == "KEEP" || iconType == "KEEP_OFF") return false
        return iconType in ALL_LIBRARY_ICONS || iconType.startsWith("LIBRARY_")
    }

    fun isAddLibraryIcon(iconType: String?): Boolean = iconType in LIBRARY_ADD_ICONS
    fun isSavedLibraryIcon(iconType: String?): Boolean = iconType in LIBRARY_SAVED_ICONS

    fun extractRuns(
        columns: List<FlexColumn>,
        typeLike: String,
    ): List<Run> {
        val filteredRuns = mutableListOf<Run>()
        for (column in columns) {
            val runs = column.musicResponsiveListItemFlexColumnRenderer.text?.runs ?: continue
            for (run in runs) {
                val typeStr =
                    run.navigationEndpoint
                        ?.watchEndpoint
                        ?.watchEndpointMusicSupportedConfigs
                        ?.watchEndpointMusicConfig
                        ?.musicVideoType
                        ?: run.navigationEndpoint
                            ?.browseEndpoint
                            ?.browseEndpointContextSupportedConfigs
                            ?.browseEndpointContextMusicConfig
                            ?.pageType
                        ?: continue

                if (typeLike in typeStr) {
                    filteredRuns.add(run)
                }
            }
        }
        return filteredRuns
    }

    fun extractLibraryTokensFromMenuItems(menuItems: List<Menu.MenuRenderer.Item>?): LibraryFeedbackTokens {
        if (menuItems == null) return LibraryFeedbackTokens(null, null)

        var addToken: String? = null
        var removeToken: String? = null

        for (item in menuItems) {
            val toggleRenderer = item.toggleMenuServiceItemRenderer ?: continue
            val iconType = toggleRenderer.defaultIcon.iconType

            if (iconType == "KEEP" || iconType == "KEEP_OFF") continue
            if (!isLibraryIcon(iconType)) continue

            val defaultToken = toggleRenderer.defaultServiceEndpoint.feedbackEndpoint?.feedbackToken
            val toggledToken = toggleRenderer.toggledServiceEndpoint?.feedbackEndpoint?.feedbackToken

            when {
                isAddLibraryIcon(iconType) -> {
                    if (addToken == null) addToken = defaultToken
                    if (removeToken == null) removeToken = toggledToken
                }
                isSavedLibraryIcon(iconType) -> {
                    if (removeToken == null) removeToken = defaultToken
                    if (addToken == null) addToken = toggledToken
                }
            }
        }

        return LibraryFeedbackTokens(addToken, removeToken)
    }

    fun extractArtists(runs: List<Run>?): List<Artist> =
        runs.orEmpty().mapNotNull { run ->
            val endpoint = run.navigationEndpoint?.browseEndpoint ?: return@mapNotNull null
            val pageType = endpoint.browseEndpointContextSupportedConfigs?.browseEndpointContextMusicConfig?.pageType
            val cleanName = run.text.normalizeArtistToken()
            if (isInvalidArtistToken(cleanName) ||
                !(
                    pageType == MUSIC_PAGE_TYPE_ARTIST || pageType == MUSIC_PAGE_TYPE_LIBRARY_ARTIST ||
                        pageType == MUSIC_PAGE_TYPE_USER_CHANNEL || pageType == null && endpoint.browseId.startsWith("UC")
                )
            ) {
                null
            } else {
                Artist(cleanName, endpoint.browseId)
            }
        }

    fun extractArtistsFromSegments(runs: List<Run>?): List<Artist> {
        val rawRuns = runs.orEmpty()
        if (rawRuns.isEmpty()) return emptyList()
        val segments = rawRuns.splitBySeparator()
        for (seg in segments) {
            val found = extractArtists(seg)
            if (found.isNotEmpty()) return found
        }
        return extractArtists(rawRuns)
    }

    fun extractAlbumType(runs: List<Run>?): com.cgens67.innertube.models.AlbumType? {
        val rawRuns = runs.orEmpty()
        if (rawRuns.isEmpty()) return null
        val candidates = rawRuns.splitBySeparator().mapNotNull { seg ->
            if (seg.any { it.navigationEndpoint != null }) return@mapNotNull null
            seg.joinToString("") { it.text }.trim().lowercase()
        } + rawRuns.filter { it.navigationEndpoint == null }.map { it.text.trim().lowercase() }

        for (token in candidates) {
            when {
                token in SINGLE_LABELS || token.contains("single") || token.contains("单曲") || token.contains("單曲") ||
                    token.contains("sencillo") || token.contains("싱글") || token.contains("シングル") ->
                    return com.cgens67.innertube.models.AlbumType.SINGLE
                token in EP_LABELS || token == "ep" || token.startsWith("ep ") || token.contains("迷你专辑") ||
                    token.contains("迷你專輯") ->
                    return com.cgens67.innertube.models.AlbumType.EP
                token in ALBUM_LABELS || token == "album" || token.contains("专辑") || token.contains("專輯") ||
                    token.contains("álbum") || token.contains("앨범") || token.contains("アルバム") ->
                    return com.cgens67.innertube.models.AlbumType.ALBUM
            }
        }
        return null
    }

    private val SINGLE_LABELS = setOf("single", "singel", "sencillo", "单曲", "單曲", "シングル", "싱글")
    private val EP_LABELS = setOf("ep", "mini album", "迷你专辑", "迷你專輯", "ミニアルバム", "미니 앨범")
    private val ALBUM_LABELS = setOf("album", "álbum", "lp", "专辑", "專輯", "アルバム", "정규", "앨범")

    fun extractDuration(runs: List<Run>?): Int? =
        runs.orEmpty().firstNotNullOfOrNull { run ->
            run.text
                .trim()
                .takeIf { it.isDurationText() }
                ?.parseTime()
        }

    fun extractViews(runs: List<Run>?): String? =
        runs.orEmpty().firstNotNullOfOrNull { run ->
            val text = run.text.normalizeArtistToken()
            if (run.navigationEndpoint == null && isViewsOrPlaysText(text)) {
                text
            } else null
        }

    private fun String.isDurationText(): Boolean = matches(Regex("""\d{1,2}[:.,]\d{2}(?:[:.,]\d{2})?"""))
}