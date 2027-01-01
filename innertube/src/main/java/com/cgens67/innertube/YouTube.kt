package com.cgens67.innertube

import com.cgens67.innertube.models.AccountInfo
import com.cgens67.innertube.models.Album
import com.cgens67.innertube.models.AlbumItem
import com.cgens67.innertube.models.Artist
import com.cgens67.innertube.models.ArtistItem
import com.cgens67.innertube.models.BrowseEndpoint
import com.cgens67.innertube.models.EpisodeItem
import com.cgens67.innertube.models.GridRenderer
import com.cgens67.innertube.models.MediaInfo
import com.cgens67.innertube.models.MusicCarouselShelfRenderer
import com.cgens67.innertube.models.MusicMultiRowListItemRenderer
import com.cgens67.innertube.models.MusicResponsiveListItemRenderer
import com.cgens67.innertube.models.MusicShelfRenderer
import com.cgens67.innertube.models.MusicTwoRowItemRenderer
import com.cgens67.innertube.models.PlaylistItem
import com.cgens67.innertube.models.PodcastItem
import com.cgens67.innertube.models.Run
import com.cgens67.innertube.models.Runs
import com.cgens67.innertube.models.SearchSuggestions
import com.cgens67.innertube.models.SectionListRenderer
import com.cgens67.innertube.models.SongItem
import com.cgens67.innertube.models.WatchEndpoint
import com.cgens67.innertube.models.WatchEndpoint.WatchEndpointMusicSupportedConfigs.WatchEndpointMusicConfig.Companion.MUSIC_VIDEO_TYPE_ATV
import com.cgens67.innertube.models.YTItem
import com.cgens67.innertube.models.YouTubeAccount
import com.cgens67.innertube.models.YouTubeLocale
import com.metrolist.innertubex.models.YouTubeClient
import com.metrolist.innertubex.models.YouTubeClient.Companion.WEB
import com.metrolist.innertubex.models.YouTubeClient.Companion.WEB_REMIX
import com.cgens67.innertube.models.extractYouTubeAccounts
import com.cgens67.innertube.models.getContinuation
import com.cgens67.innertube.models.getItems
import com.cgens67.innertube.models.oddElements
import com.cgens67.innertube.models.splitBySeparator
import com.cgens67.innertube.utils.parseTime
import com.cgens67.innertube.models.response.AccountMenuResponse
import com.cgens67.innertube.models.response.BrowseResponse
import com.cgens67.innertube.models.response.CreatePlaylistResponse
import com.cgens67.innertube.models.response.EditPlaylistResponse
import com.cgens67.innertube.models.response.FeedbackResponse
import com.cgens67.innertube.models.response.GetQueueResponse
import com.cgens67.innertube.models.response.GetSearchSuggestionsResponse
import com.cgens67.innertube.models.response.GetTranscriptResponse
import com.cgens67.innertube.models.response.NextResponse
import com.cgens67.innertube.models.response.PlayerResponse
import com.cgens67.innertube.models.response.SearchResponse
import com.cgens67.innertube.pages.AlbumPage
import com.cgens67.innertube.pages.ArtistItemsContinuationPage
import com.cgens67.innertube.pages.ArtistItemsPage
import com.cgens67.innertube.pages.ArtistPage
import com.cgens67.innertube.pages.BrowseResult
import com.cgens67.innertube.pages.ChartsPage
import com.cgens67.innertube.pages.ExplorePage
import com.cgens67.innertube.pages.HistoryPage
import com.cgens67.innertube.pages.HomePage
import com.cgens67.innertube.pages.LibraryContinuationPage
import com.cgens67.innertube.pages.LibraryPage
import com.cgens67.innertube.pages.MoodAndGenres
import com.cgens67.innertube.pages.NewReleaseAlbumPage
import com.cgens67.innertube.pages.NextPage
import com.cgens67.innertube.pages.NextResult
import com.cgens67.innertube.pages.PageHelper
import com.cgens67.innertube.pages.PlaylistContinuationPage
import com.cgens67.innertube.pages.PlaylistPage
import com.cgens67.innertube.pages.PodcastPage
import com.cgens67.innertube.pages.RelatedPage
import com.cgens67.innertube.pages.SearchPage
import com.cgens67.innertube.pages.SearchResult
import com.cgens67.innertube.models.Thumbnail
import com.cgens67.innertube.models.Thumbnails
import com.cgens67.innertube.models.comment.CommentRenderer
import com.cgens67.innertube.models.comment.CommentResponse
import com.cgens67.innertube.models.comment.CommentThreadRenderer
import com.cgens67.innertube.models.comment.LiveChatMessage
import com.cgens67.innertube.models.comment.LiveChatPart
import com.cgens67.innertube.models.comment.LiveChatResult
import com.cgens67.innertube.models.comment.LiveChatSessionInfo
import com.cgens67.innertube.pages.SearchSuggestionPage
import com.cgens67.innertube.pages.SearchSummary
import com.cgens67.innertube.pages.SearchSummaryPage
import com.cgens67.innertube.pages.VersionCounterpartResult
import com.metrolist.innertubex.InnerTubeHttpException
import com.metrolist.innertubex.InnerTubeLogLevel
import com.metrolist.innertubex.InnerTubeLogger
import com.metrolist.innertubex.cipher.PlayerConfigRepository
import com.metrolist.innertubex.cipher.RemotePlayerConfigStore
import com.metrolist.innertubex.cipher.YouTubeCipherService
import com.metrolist.innertubex.extraction.InnerTubeExtractor
import com.metrolist.innertubex.extraction.TokenProvider
import com.metrolist.innertubex.extraction.YtConfigParserImpl
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import timber.log.Timber
import java.io.ByteArrayOutputStream
import java.io.FilterInputStream
import java.io.InputStream
import java.net.Proxy
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Base64
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object YouTube {
    private val innerTube = InnerTube()

    @OptIn(ExperimentalSerializationApi::class)
    private val youtubeJson = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = true
        coerceInputValues = true
    }

    private suspend inline fun <reified T> HttpResponse.decodeBody(operation: String): T {
        if (!status.isSuccess()) {
            bodyAsChannel().cancel(null)
            throw InnerTubeHttpException(operation, status)
        }
        return youtubeJson.decodeFromString<T>(bodyAsText())
    }

    data class SearchFilter(val value: String) {
        companion object {
            val FILTER_SONG = SearchFilter("EgWKAQIIAWoKEAkQBRAKEAMQBA%3D%3D")
            val FILTER_VIDEO = SearchFilter("EgWKAQIQAWoKEAkQChAFEAMQBA%3D%3D")
            val FILTER_ALBUM = SearchFilter("EgWKAQIYAWoKEAkQChAFEAMQBA%3D%3D")
            val FILTER_ARTIST = SearchFilter("EgWKAQIgAWoKEAkQChAFEAMQBA%3D%3D")
            val FILTER_COMMUNITY_PLAYLIST = SearchFilter("EgeKAQQoAEABagoQAxAEEAoQCRAF")
            val FILTER_FEATURED_PLAYLIST = SearchFilter("EgeKAQQoADgBagwQDhAKEAMQBRAJEAQ%3D")
        }
    }

    var locale: YouTubeLocale
        get() = innerTube.locale
        set(value) { innerTube.locale = value }
    var visitorData: String?
        get() = innerTube.visitorData
        set(value) { innerTube.visitorData = value }
    var dataSyncId: String?
        get() = innerTube.dataSyncId
        set(value) { innerTube.dataSyncId = value }
    var authUser: String
        get() = innerTube.authUser
        set(value) { innerTube.authUser = value }
    var cookie: String?
        get() = innerTube.cookie
        set(value) { innerTube.cookie = value }
    var proxy: Proxy?
        get() = innerTube.proxy
        set(value) { innerTube.proxy = value }
    var proxyAuth: String?
        get() = innerTube.proxyAuth
        set(value) { innerTube.proxyAuth = value }
    var useLoginForBrowse: Boolean
        get() = innerTube.useLoginForBrowse
        set(value) { innerTube.useLoginForBrowse = value }

    fun extractionTransport(): InnerTube.ExtractionTransport = innerTube.extractionTransport()

    private class ExtractionSession(
        val generation: Long,
        val configStore: RemotePlayerConfigStore,
        val cipherService: YouTubeCipherService,
        val configParser: YtConfigParserImpl,
    )

    private val extractionLock = Any()
    private val extractionDisposeScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile
    private var activeExtractionSession: ExtractionSession? = null
    @Volatile
    private var cachedExtractorKey: Pair<Long, TokenProvider?>? = null
    @Volatile
    private var cachedExtractor: InnerTubeExtractor? = null

    val innerTubeLogger: InnerTubeLogger = InnerTubeLogger { event ->
        val mediaSuffix = event.mediaId?.let { " [$it]" } ?: ""
        val message = "${event.tag}$mediaSuffix: ${event.message}"
        when (event.level) {
            InnerTubeLogLevel.ERROR -> Timber.tag("InnerTubeX").e(message)
            InnerTubeLogLevel.WARN -> Timber.tag("InnerTubeX").w(message)
            InnerTubeLogLevel.INFO -> Timber.tag("InnerTubeX").i(message)
            InnerTubeLogLevel.DEBUG -> Timber.tag("InnerTubeX").d(message)
        }
    }

    private fun currentExtractionSession(): Pair<InnerTube.ExtractionTransport, ExtractionSession> {
        val transport = extractionTransport()
        val existing = activeExtractionSession
        if (existing != null && existing.generation == transport.generation) {
            return transport to existing
        }
        val staleCipherService: YouTubeCipherService?
        val created = synchronized(extractionLock) {
            val latestTransport = extractionTransport()
            val inside = activeExtractionSession
            if (inside != null && inside.generation == latestTransport.generation) {
                return@synchronized latestTransport to inside
            }
            staleCipherService = inside?.cipherService
            val configStore = RemotePlayerConfigStore(
                latestTransport.httpClient,
                PlayerConfigRepository.disabled(),
                innerTubeLogger,
            )
            val cipherService = YouTubeCipherService(
                latestTransport.httpClient,
                configStore,
                innerTubeLogger,
            )
            val configParser = YtConfigParserImpl(
                latestTransport.httpClient,
                latestTransport.innerTube,
                configStore,
                innerTubeLogger,
                cipherService,
            )
            val session = ExtractionSession(
                generation = latestTransport.generation,
                configStore = configStore,
                cipherService = cipherService,
                configParser = configParser,
            )
            activeExtractionSession = session
            cachedExtractor = null
            cachedExtractorKey = null
            if (staleCipherService != null) {
                extractionDisposeScope.launch {
                    runCatching { staleCipherService.dispose() }
                }
            }
            latestTransport to session
        }
        return created
    }

    fun extractor(tokenProvider: TokenProvider? = null): InnerTubeExtractor {
        val (transport, session) = currentExtractionSession()
        val key = session.generation to tokenProvider
        val existing = cachedExtractor
        if (existing != null && cachedExtractorKey == key) {
            return existing
        }
        return synchronized(extractionLock) {
            val inside = cachedExtractor
            if (inside != null && cachedExtractorKey == key) {
                inside
            } else {
                InnerTubeExtractor(
                    configParser = session.configParser,
                    cipherService = session.cipherService,
                    innerTube = transport.innerTube,
                    tokenProvider = tokenProvider,
                    logger = innerTubeLogger,
                ).also {
                    cachedExtractor = it
                    cachedExtractorKey = key
                }
            }
        }
    }

    suspend fun getSignatureTimestamp(videoId: String): Int? =
        runCatching {
            currentExtractionSession().second.configStore.getSignatureTimestamp(videoId)
        }.getOrNull()

    suspend fun deobfuscateFormatUrl(
        videoId: String,
        url: String?,
        signatureCipher: String?,
        cipher: String?,
    ): String? = runCatching {
        val cipherService = currentExtractionSession().second.cipherService
        when {
            !url.isNullOrBlank() -> cipherService.processNParameter(videoId, url)
            !signatureCipher.isNullOrBlank() -> cipherService.deobfuscateSignatureCipher(videoId, signatureCipher)
            !cipher.isNullOrBlank() -> cipherService.deobfuscateSignatureCipher(videoId, cipher)
            else -> null
        }
    }.getOrNull()

    suspend fun prewarmExtraction() {
        runCatching {
            val cipherService = currentExtractionSession().second.cipherService
            cipherService.initialize()
            cipherService.prewarmEjs()
        }
    }

    suspend fun visitorData(): Result<String?> =
        runCatching {
            innerTube.fetchFreshVisitorData().also {
                if (it != null) visitorData = it
            }
        }

    suspend fun searchSuggestions(query: String): Result<SearchSuggestions> =
        runCatching {
            val response = innerTube.getSearchSuggestions(WEB_REMIX, query).decodeBody<GetSearchSuggestionsResponse>("getSearchSuggestions")
            SearchSuggestions(
                queries = response.contents?.getOrNull(0)?.searchSuggestionsSectionRenderer?.contents?.mapNotNull { content ->
                    content.searchSuggestionRenderer?.suggestion?.runs?.joinToString(separator = "") { it.text }
                }.orEmpty(),
                recommendedItems = response.contents?.getOrNull(1)?.searchSuggestionsSectionRenderer?.contents?.mapNotNull {
                    it.musicResponsiveListItemRenderer?.let { renderer -> SearchSuggestionPage.fromMusicResponsiveListItemRenderer(renderer) }
                }.orEmpty(),
            )
        }

    suspend fun searchSummary(query: String, recordSearchHistory: Boolean = false): Result<SearchSummaryPage> =
        runCatching {
            val response = innerTube.search(WEB_REMIX, query, setLogin = recordSearchHistory).decodeBody<SearchResponse>("searchSummary")
            val allSummaries = mutableListOf<SearchSummary>()

            response.contents?.tabbedSearchResultsRenderer?.tabs?.firstOrNull()?.tabRenderer?.content?.sectionListRenderer?.contents?.forEach { section ->
                if (section.musicCardShelfRenderer != null) {
                    val cardRenderer = section.musicCardShelfRenderer
                    val cardArtists = if (cardRenderer.onTap.browseEndpoint?.isArtistEndpoint == true) {
                        listOfNotNull(cardRenderer.title.runs?.firstOrNull()?.text?.let { name -> Artist(name, cardRenderer.onTap.browseEndpoint.browseId) })
                    } else {
                        PageHelper.extractArtists(cardRenderer.subtitle.runs)
                    }
                    val items = listOfNotNull(SearchSummaryPage.fromMusicCardShelfRenderer(cardRenderer)).plus(
                        cardRenderer.contents?.mapNotNull { it.musicResponsiveListItemRenderer }?.mapNotNull { renderer ->
                            SearchPage.toYTItem(renderer, cardArtists)
                        }.orEmpty(),
                    ).distinctBy { it.id }

                    if (items.isNotEmpty()) {
                        allSummaries.add(SearchSummary(title = cardRenderer.header?.musicCardShelfHeaderBasicRenderer?.title?.runs?.firstOrNull()?.text ?: YouTubeConstants.DEFAULT_TOP_RESULT, items = items))
                    }
                } else if (section.musicShelfRenderer != null) {
                    val items = section.musicShelfRenderer.contents?.getItems()?.mapNotNull { SearchPage.toYTItem(it) }?.distinctBy { it.id } ?: emptyList()
                    if (items.isEmpty()) return@forEach
                    val apiTitle = section.musicShelfRenderer.title?.runs?.firstOrNull()?.text
                    if (apiTitle != null) {
                        allSummaries.add(SearchSummary(title = apiTitle, items = items))
                    } else {
                        allSummaries.addAll(groupItemsByType(items))
                    }
                } else if (section.itemSectionRenderer != null) {
                    val items = section.itemSectionRenderer.contents?.mapNotNull { it.musicResponsiveListItemRenderer }?.mapNotNull { SearchPage.toYTItem(it) }?.distinctBy { it.id } ?: emptyList()
                    if (items.isNotEmpty()) {
                        allSummaries.addAll(groupItemsByType(items))
                    }
                }
            }

            val mergedSummaries = allSummaries.groupBy { it.title }.map { (title, sections) ->
                SearchSummary(title = title, items = sections.flatMap { it.items }.distinctBy { it.id })
            }.sortedBy { summary ->
                when (summary.title) {
                    YouTubeConstants.DEFAULT_TOP_RESULT -> 0
                    "Songs" -> 1
                    "Videos" -> 2
                    "Albums" -> 3
                    "Artists" -> 4
                    "Playlists" -> 5
                    "Podcasts" -> 6
                    "Episodes" -> 7
                    "Profiles" -> 8
                    else -> 9
                }
            }

            SearchSummaryPage(summaries = mergedSummaries)
        }

    private fun groupItemsByType(items: List<YTItem>): List<SearchSummary> {
        val grouped = items.groupBy { item ->
            when (item) {
                is EpisodeItem -> "Episodes"
                is PodcastItem -> "Podcasts"
                is AlbumItem -> "Albums"
                is ArtistItem -> if (item.isProfile) "Profiles" else "Artists"
                is PlaylistItem -> "Playlists"
                is SongItem -> when {
                    item.isEpisode -> "Episodes"
                    item.isVideoSong -> "Videos"
                    else -> "Songs"
                }
            }
        }

        val sectionOrder = listOf("Songs", "Videos", "Albums", "Artists", "Playlists", "Podcasts", "Episodes", "Profiles", YouTubeConstants.DEFAULT_OTHER_RESULTS)
        return sectionOrder.mapNotNull { sectionName ->
            grouped[sectionName]?.takeIf { it.isNotEmpty() }?.let { groupItems -> SearchSummary(title = sectionName, items = groupItems) }
        }
    }

    suspend fun search(query: String, filter: SearchFilter, recordSearchHistory: Boolean = false): Result<SearchResult> =
        runCatching {
            val response = innerTube.search(WEB_REMIX, query, filter.value, setLogin = recordSearchHistory).decodeBody<SearchResponse>("search")
            val searchItems = mutableListOf<YTItem>()
            var searchContinuation: String? = null

            response.contents?.tabbedSearchResultsRenderer?.tabs?.firstOrNull()?.tabRenderer?.content?.sectionListRenderer?.contents?.forEach { section ->
                if (section.musicShelfRenderer != null) {
                    val shelf = section.musicShelfRenderer
                    val items = shelf.contents?.getItems()?.mapNotNull { SearchPage.toYTItem(it) } ?: emptyList()
                    searchItems.addAll(items)
                    if (searchContinuation == null) searchContinuation = shelf.continuations?.getContinuation()
                } else if (section.itemSectionRenderer != null) {
                    val items = section.itemSectionRenderer.contents?.mapNotNull { it.musicResponsiveListItemRenderer }?.mapNotNull { SearchPage.toYTItem(it) } ?: emptyList()
                    searchItems.addAll(items)
                }
            }
            SearchResult(items = searchItems.distinctBy { it.id }, continuation = searchContinuation)
        }

    suspend fun searchContinuation(continuation: String, recordSearchHistory: Boolean = false): Result<SearchResult> =
        runCatching {
            val response = innerTube.search(WEB_REMIX, continuation = continuation, setLogin = recordSearchHistory).decodeBody<SearchResponse>("searchContinuation")
            val items = response.continuationContents?.musicShelfContinuation?.contents?.mapNotNull { content ->
                content.musicResponsiveListItemRenderer?.let { SearchPage.toYTItem(it) }
            } ?: emptyList()
            SearchResult(items = items, continuation = if (items.isEmpty()) null else response.continuationContents?.musicShelfContinuation?.continuations?.getContinuation())
        }

    private fun extractPlainTextAlbumArtist(runs: List<Run>?): List<Artist>? {
        val segments = runs.orEmpty().splitBySeparator()
        val yearRegex = Regex("^\\d{4}$")
        val albumTypeWords = setOf(
            "album", "álbum", "single", "singel", "sencillo", "ep", "lp", "mini album",
            "专辑", "專輯", "单曲", "單曲", "迷你专辑", "迷你專輯",
            "アルバム", "シングル", "앨범", "싱글", "정규",
        )
        for (segment in segments) {
            val text = segment.joinToString("") { it.text }.trim()
            if (text.isEmpty()) continue
            if (yearRegex.matches(text)) continue
            if (text.lowercase() in albumTypeWords) continue
            if (PageHelper.isInvalidArtistToken(text)) continue
            return listOf(Artist(text, null))
        }
        return null
    }

    suspend fun album(browseId: String, withSongs: Boolean = true): Result<AlbumPage> =
        runCatching {
            val response = innerTube.browse(WEB_REMIX, browseId).decodeBody<BrowseResponse>("album")
            if (browseId.contains("FEmusic_library_privately_owned_release_detail")) {
                val detailHeader = response.header?.musicDetailHeaderRenderer ?: error("Missing detail header for album $browseId")
                val playlistId = detailHeader.menu?.menuRenderer?.topLevelButtons?.firstOrNull()?.buttonRenderer?.navigationEndpoint?.watchPlaylistEndpoint?.playlistId
                    ?: error("Missing playlistId for album $browseId")
                val headerArtists = PageHelper.extractArtists(detailHeader.subtitle.runs).takeIf { it.isNotEmpty() }
                    ?: extractPlainTextAlbumArtist(detailHeader.subtitle.runs)
                val albumItem = AlbumItem(
                    browseId = browseId, playlistId = playlistId, title = detailHeader.title.runs?.firstOrNull()?.text ?: error("Missing title for album $browseId"),
                    artists = headerArtists,
                    year = detailHeader.subtitle.runs?.lastOrNull()?.text?.toIntOrNull(),
                    thumbnail = detailHeader.thumbnail.croppedSquareThumbnailRenderer?.thumbnail?.thumbnails?.lastOrNull()?.url.orEmpty(), explicit = false
                )
                return@runCatching AlbumPage(
                    album = albumItem,
                    songs = response.contents?.singleColumnBrowseResultsRenderer?.tabs?.firstOrNull()?.tabRenderer?.content?.sectionListRenderer?.contents?.firstOrNull()?.musicShelfRenderer?.contents?.getItems()?.mapNotNull { AlbumPage.getSong(it, albumItem) }?.toMutableList() ?: mutableListOf(),
                    otherVersions = emptyList(),
                )
            } else {
                val playlistId = response.microformat?.microformatDataRenderer?.urlCanonical?.substringAfterLast('=')
                    ?: error("Missing playlistId for album $browseId")
                val responsiveHeader = response.contents?.twoColumnBrowseResultsRenderer?.tabs?.firstOrNull()?.tabRenderer?.content?.sectionListRenderer?.contents?.firstOrNull()?.musicResponsiveHeaderRenderer
                    ?: error("Missing header for album $browseId")
                val headerArtists = responsiveHeader.straplineTextOne?.runs?.let { runs ->
                    PageHelper.extractArtists(runs).takeIf { it.isNotEmpty() }
                        ?: extractPlainTextAlbumArtist(runs)
                }
                val albumItem = AlbumItem(
                    browseId = browseId, playlistId = playlistId, title = responsiveHeader.title.runs?.firstOrNull()?.text ?: error("Missing title for album $browseId"),
                    artists = headerArtists,
                    year = responsiveHeader.subtitle.runs?.lastOrNull()?.text?.toIntOrNull(),
                    thumbnail = responsiveHeader.thumbnail?.musicThumbnailRenderer?.thumbnail?.thumbnails?.lastOrNull()?.url.orEmpty(), explicit = false
                )
                val albumSongsList = if (withSongs) albumSongs(playlistId, albumItem).getOrThrow() else emptyList()
                val performer = albumSongsList.firstOrNull()?.artists?.firstOrNull()?.takeIf { first -> first.name.isNotBlank() && albumSongsList.all { it.artists.firstOrNull()?.name == first.name } }
                val distinctLeadArtistCount = albumSongsList
                    .mapNotNull { it.artists.firstOrNull()?.name?.trim()?.lowercase()?.takeIf(String::isNotBlank) }
                    .distinct()
                    .size
                val resolvedAlbum = when {
                    performer != null && albumItem.artists?.any { it.name == performer.name } != true ->
                        albumItem.copy(artists = listOf(performer))
                    albumItem.artists.isNullOrEmpty() && distinctLeadArtistCount > 1 ->
                        albumItem.copy(artists = listOf(Artist("Various Artists", null)))
                    else -> albumItem
                }
                return@runCatching AlbumPage(
                    album = resolvedAlbum, songs = albumSongsList,
                    otherVersions = response.contents.twoColumnBrowseResultsRenderer.secondaryContents?.sectionListRenderer?.contents?.getOrNull(1)?.musicCarouselShelfRenderer?.contents?.mapNotNull { it.musicTwoRowItemRenderer }?.mapNotNull(NewReleaseAlbumPage::fromMusicTwoRowItemRenderer).orEmpty()
                )
            }
        }

    suspend fun albumSongs(playlistId: String, album: AlbumItem? = null): Result<List<SongItem>> =
        runCatching {
            var response = innerTube.browse(WEB_REMIX, "VL$playlistId").decodeBody<BrowseResponse>("albumSongs")
            val shelf = response.contents?.twoColumnBrowseResultsRenderer?.secondaryContents?.sectionListRenderer?.contents?.firstOrNull()
            val shelfContents = shelf?.musicPlaylistShelfRenderer?.contents ?: shelf?.musicShelfRenderer?.contents ?: emptyList()
            val songs = shelfContents.getItems().mapNotNull { AlbumPage.getSong(it, album) }.toMutableList()
            var continuation = shelfContents.getContinuation()
            val seenContinuations = mutableSetOf<String>()
            var requestCount = 0
            val maxRequests = 50

            while (continuation != null && requestCount < maxRequests) {
                if (continuation in seenContinuations) break
                seenContinuations.add(continuation)
                requestCount++
                response = innerTube.browse(client = WEB_REMIX, continuation = continuation).decodeBody<BrowseResponse>("albumSongsContinuation")
                songs += response.onResponseReceivedActions?.firstOrNull()?.appendContinuationItemsAction?.continuationItems?.getItems()?.mapNotNull { AlbumPage.getSong(it, album) }.orEmpty()
                continuation = response.continuationContents?.musicPlaylistShelfContinuation?.continuations?.getContinuation()
            }
            songs
        }

    suspend fun artist(browseId: String): Result<ArtistPage> =
        runCatching {
            val response = innerTube.browse(WEB_REMIX, browseId).decodeBody<BrowseResponse>("artist")
            fun mapRuns(runs: List<Run>?): List<Run>? = runs?.map { Run(text = it.text, navigationEndpoint = it.navigationEndpoint) }
            val descriptionRuns = response.contents?.sectionListRenderer?.contents?.firstOrNull { it.musicDescriptionShelfRenderer != null }?.musicDescriptionShelfRenderer?.description?.runs?.let(::mapRuns) ?: response.header?.musicImmersiveHeaderRenderer?.description?.runs?.let(::mapRuns)
            val isSubscribed = response.header?.musicImmersiveHeaderRenderer?.subscriptionButton?.subscribeButtonRenderer?.subscribed ?: response.header?.musicVisualHeaderRenderer?.subscriptionButton?.subscribeButtonRenderer?.subscribed ?: false
            val channelId = response.header?.musicImmersiveHeaderRenderer?.subscriptionButton?.subscribeButtonRenderer?.channelId ?: response.header?.musicVisualHeaderRenderer?.subscriptionButton?.subscribeButtonRenderer?.channelId

            ArtistPage(
                artist = ArtistItem(
                    id = browseId,
                    title = response.header?.musicImmersiveHeaderRenderer?.title?.runs?.firstOrNull()?.text ?: response.header?.musicVisualHeaderRenderer?.title?.runs?.firstOrNull()?.text ?: response.header?.musicHeaderRenderer?.title?.runs?.firstOrNull()?.text ?: error("Missing title for artist $browseId"),
                    thumbnail = response.header?.musicImmersiveHeaderRenderer?.thumbnail?.musicThumbnailRenderer?.getThumbnailUrl() ?: response.header?.musicVisualHeaderRenderer?.foregroundThumbnail?.musicThumbnailRenderer?.getThumbnailUrl() ?: response.header?.musicDetailHeaderRenderer?.thumbnail?.musicThumbnailRenderer?.getThumbnailUrl(),
                    channelId = channelId,
                    playEndpoint = response.contents?.singleColumnBrowseResultsRenderer?.tabs?.firstOrNull()?.tabRenderer?.content?.sectionListRenderer?.contents?.firstOrNull()?.musicShelfRenderer?.contents?.firstOrNull()?.musicResponsiveListItemRenderer?.overlay?.musicItemThumbnailOverlayRenderer?.content?.musicPlayButtonRenderer?.playNavigationEndpoint?.watchEndpoint,
                    shuffleEndpoint = response.header?.musicImmersiveHeaderRenderer?.playButton?.buttonRenderer?.navigationEndpoint?.watchEndpoint ?: response.contents?.singleColumnBrowseResultsRenderer?.tabs?.firstOrNull()?.tabRenderer?.content?.sectionListRenderer?.contents?.firstOrNull()?.musicShelfRenderer?.contents?.firstOrNull()?.musicResponsiveListItemRenderer?.navigationEndpoint?.watchPlaylistEndpoint,
                    radioEndpoint = response.header?.musicImmersiveHeaderRenderer?.startRadioButton?.buttonRenderer?.navigationEndpoint?.watchEndpoint,
                ),
                sections = response.contents?.singleColumnBrowseResultsRenderer?.tabs?.firstOrNull()?.tabRenderer?.content?.sectionListRenderer?.contents?.mapNotNull(ArtistPage::fromSectionListRendererContent).orEmpty(),
                description = descriptionRuns?.joinToString(separator = "") { it.text },
                subscriberCountText = response.header?.musicImmersiveHeaderRenderer?.subscriptionButton2?.subscribeButtonRenderer?.subscriberCountWithSubscribeText?.runs?.firstOrNull()?.text ?: response.header?.musicImmersiveHeaderRenderer?.subscriptionButton?.subscribeButtonRenderer?.longSubscriberCountText?.runs?.firstOrNull()?.text ?: response.header?.musicImmersiveHeaderRenderer?.subscriptionButton?.subscribeButtonRenderer?.shortSubscriberCountText?.runs?.firstOrNull()?.text,
                monthlyListenerCount = response.header?.musicImmersiveHeaderRenderer?.monthlyListenerCount?.runs?.firstOrNull()?.text,
                descriptionRuns = descriptionRuns,
                isSubscribed = isSubscribed,
            )
        }

    suspend fun artistItems(endpoint: BrowseEndpoint): Result<ArtistItemsPage> =
        runCatching {
            val response = innerTube.browse(WEB_REMIX, endpoint.browseId, endpoint.params).decodeBody<BrowseResponse>("artistItems")
            ArtistItemsPage.fromBrowseResponse(response)
        }

    suspend fun artistItemsContinuation(continuation: String): Result<ArtistItemsContinuationPage> =
        runCatching {
            val response = innerTube.browse(WEB_REMIX, continuation = continuation).decodeBody<BrowseResponse>("artistItemsContinuation")
            ArtistItemsPage.fromContinuationResponse(response)
        }

    suspend fun playlist(playlistId: String): Result<PlaylistPage> =
        runCatching {
            val browseId = when {
                playlistId.startsWith("MPSP") ||
                    playlistId.startsWith("VL") ||
                    playlistId.startsWith("FE") -> playlistId
                else -> "VL$playlistId"
            }
            val response = innerTube.browse(client = WEB_REMIX, browseId = browseId, setLogin = true).decodeBody<BrowseResponse>("playlist")
            val base = response.contents?.twoColumnBrowseResultsRenderer?.tabs?.firstOrNull()?.tabRenderer?.content?.sectionListRenderer?.contents?.firstOrNull()
                ?: response.contents?.singleColumnBrowseResultsRenderer?.tabs?.firstOrNull()?.tabRenderer?.content?.sectionListRenderer?.contents?.firstOrNull()
            val header = base?.musicResponsiveHeaderRenderer
                ?: base?.musicEditablePlaylistDetailHeaderRenderer?.header?.musicResponsiveHeaderRenderer
            val detailHeader = base?.musicEditablePlaylistDetailHeaderRenderer?.header?.musicDetailHeaderRenderer
                ?: response.header?.musicDetailHeaderRenderer
            val musicHeader = response.header?.musicHeaderRenderer
            val editable = base?.musicEditablePlaylistDetailHeaderRenderer != null
            val description: String? =
                header?.description?.musicDescriptionShelfRenderer?.description?.runs?.joinToString("") { it.text }
                    ?: detailHeader?.description?.runs?.joinToString("") { it.text }

            val secondarySectionList = response.contents?.twoColumnBrowseResultsRenderer?.secondaryContents?.sectionListRenderer
                ?: response.contents?.singleColumnBrowseResultsRenderer?.tabs?.firstOrNull()?.tabRenderer?.content?.sectionListRenderer
            val shelfSection = secondarySectionList?.contents?.firstOrNull {
                it.musicPlaylistShelfRenderer != null || it.musicShelfRenderer != null
            } ?: secondarySectionList?.contents?.firstOrNull()
            val shelfContents = shelfSection?.musicPlaylistShelfRenderer?.contents
                ?: shelfSection?.musicShelfRenderer?.contents
                ?: emptyList()
            val shelfContinuations = shelfSection?.musicPlaylistShelfRenderer?.continuations
                ?: shelfSection?.musicShelfRenderer?.continuations
            val rootContinuations = secondarySectionList?.continuations

            val playEndpoint = header?.buttons?.firstNotNullOfOrNull {
                it.musicPlayButtonRenderer?.playNavigationEndpoint?.anyWatchEndpoint
            }
            val shuffleEndpoint = header?.buttons?.firstNotNullOfOrNull { button ->
                button.menuRenderer?.items?.firstOrNull {
                    it.menuNavigationItemRenderer?.icon?.iconType == "MUSIC_SHUFFLE"
                }?.menuNavigationItemRenderer?.navigationEndpoint?.anyWatchEndpoint
            } ?: header?.buttons?.lastOrNull()?.menuRenderer?.items?.firstOrNull()?.menuNavigationItemRenderer?.navigationEndpoint?.anyWatchEndpoint
                ?: musicHeader?.buttons?.lastOrNull()?.menuRenderer?.items?.firstOrNull()?.menuNavigationItemRenderer?.navigationEndpoint?.anyWatchEndpoint
            val radioEndpoint = header?.buttons?.firstNotNullOfOrNull { button ->
                button.menuRenderer?.items?.find {
                    it.menuNavigationItemRenderer?.icon?.iconType == "MIX"
                }?.menuNavigationItemRenderer?.navigationEndpoint?.anyWatchEndpoint
            } ?: musicHeader?.buttons?.getOrNull(2)?.menuRenderer?.items?.find {
                it.menuNavigationItemRenderer?.icon?.iconType == "MIX"
            }?.menuNavigationItemRenderer?.navigationEndpoint?.anyWatchEndpoint

            val title = header?.title?.runs?.firstOrNull()?.text
                ?: detailHeader?.title?.runs?.firstOrNull()?.text
                ?: musicHeader?.title?.runs?.firstOrNull()?.text
                ?: ""
            val straplineArtist = (header?.straplineTextOne?.runs ?: musicHeader?.straplineTextOne?.runs)?.let { runs ->
                PageHelper.extractArtists(runs).firstOrNull()
                    ?: runs.firstOrNull {
                        it.text.isNotBlank() &&
                            it.navigationEndpoint?.browseEndpoint?.browseId?.startsWith("MPSP") != true &&
                            !PageHelper.isInvalidArtistToken(it.text) &&
                            !PodcastPage.isNonAuthorMetadata(it.text)
                    }?.let { run ->
                        Artist(run.text.trim(), run.navigationEndpoint?.browseEndpoint?.browseId)
                    }
            }
            val subtitleAuthor = PlaylistPage.ownerFromDetailSubtitle(header?.subtitle?.runs ?: detailHeader?.subtitle?.runs)
                ?.takeUnless { it.id == null && it.name.trim().equals(title.trim(), ignoreCase = true) }
            var author = if (playlistId.startsWith("MPSP")) {
                straplineArtist ?: subtitleAuthor
            } else {
                subtitleAuthor ?: straplineArtist
            }
            val songCountText = extractPlaylistCountText(
                (header?.secondSubtitle ?: detailHeader?.secondSubtitle ?: musicHeader?.secondSubtitle)?.runs
            )
            val thumbnail = header?.thumbnail?.musicThumbnailRenderer?.thumbnail?.thumbnails?.lastOrNull()?.url
                ?: detailHeader?.thumbnail?.musicThumbnailRenderer?.thumbnail?.thumbnails?.lastOrNull()?.url
                ?: musicHeader?.thumbnail?.musicThumbnailRenderer?.thumbnails?.lastOrNull()?.url
                ?: ""
            val isPodcastBrowse = playlistId.startsWith("MPSP")
            val podcastContext = if (isPodcastBrowse) {
                PodcastItem(
                    id = playlistId,
                    title = title,
                    author = author,
                    episodeCountText = songCountText,
                    thumbnail = thumbnail.ifEmpty { null },
                    playEndpoint = playEndpoint,
                    shuffleEndpoint = shuffleEndpoint,
                )
            } else {
                null
            }

            val rawParsedSongs = shelfContents.mapNotNull { content ->
                content.musicResponsiveListItemRenderer?.let {
                    PlaylistPage.fromMusicResponsiveListItemRenderer(it)
                } ?: content.musicMultiRowListItemRenderer?.let {
                    PodcastPage.fromMusicMultiRowListItemRenderer(it, podcastContext)?.asSongItem()
                }
            }

            if (isPodcastBrowse && author == null) {
                author = rawParsedSongs.firstOrNull { song ->
                    song.artists.any { artist ->
                        artist.id?.startsWith("MPSP") != true &&
                            (artist.id != null || !artist.name.trim().equals(title.trim(), ignoreCase = true))
                    }
                }?.artists?.firstOrNull { artist ->
                    artist.id?.startsWith("MPSP") != true &&
                        (artist.id != null || !artist.name.trim().equals(title.trim(), ignoreCase = true))
                } ?: rawParsedSongs.firstOrNull()?.id?.let { firstVideoId ->
                    runCatching { innerTube.getMediaInfo(firstVideoId).getOrNull() }
                        .getOrNull()
                        ?.let { info ->
                            info.author?.trim()
                                ?.takeIf { it.isNotEmpty() && !it.equals(title.trim(), ignoreCase = true) }
                                ?.let { Artist(it, info.authorId?.takeUnless { id -> id.startsWith("MPSP") }) }
                        }
                }
            }

            val parsedSongs = if (isPodcastBrowse) {
                val showAlbum = title.takeIf { it.isNotBlank() }?.let { Album(name = it, id = playlistId) }
                rawParsedSongs.map { song ->
                    val resolvedAlbum = song.album ?: showAlbum
                    val cleanedArtists = song.artists.filter { artist ->
                        artist.id?.startsWith("MPSP") != true &&
                            artist.id?.startsWith("MPREb_") != true &&
                            artist.id != resolvedAlbum?.id &&
                            (resolvedAlbum == null || artist.id != null || !artist.name.trim().equals(resolvedAlbum.name.trim(), ignoreCase = true))
                    }.ifEmpty {
                        listOfNotNull(author)
                    }
                    song.copy(
                        artists = cleanedArtists,
                        album = resolvedAlbum,
                        isEpisode = true,
                    )
                }
            } else {
                rawParsedSongs
            }

            val isPodcastCollection = isPodcastBrowse || parsedSongs.any { it.isEpisode }

            PlaylistPage(
                playlist = PlaylistItem(
                    id = playlistId,
                    title = title,
                    author = author,
                    songCountText = songCountText,
                    thumbnail = thumbnail,
                    playEndpoint = playEndpoint,
                    shuffleEndpoint = shuffleEndpoint,
                    radioEndpoint = radioEndpoint,
                    isEditable = editable,
                    isPodcast = isPodcastCollection,
                    description = description,
                    authorAvatarUrl = header?.facepile?.avatarStackViewModel?.avatars?.firstOrNull()?.avatarViewModel?.image?.sources?.firstOrNull()?.url
                ),
                songs = parsedSongs,
                songsContinuation = shelfContinuations?.getContinuation() ?: shelfContents.getContinuation(),
                continuation = rootContinuations?.getContinuation(),
            )
        }

    suspend fun playlistContinuation(continuation: String): Result<PlaylistContinuationPage> =
        runCatching {
            val response = innerTube.browse(client = WEB_REMIX, continuation = continuation, setLogin = true).decodeBody<BrowseResponse>("playlistContinuation")
            val contents = response.continuationContents?.sectionListContinuation?.contents?.mapNotNull { it.musicPlaylistShelfRenderer?.contents ?: it.musicShelfRenderer?.contents }?.flatten()
                ?: response.continuationContents?.musicPlaylistShelfContinuation?.contents
                ?: response.continuationContents?.musicShelfContinuation?.contents
                ?: response.onResponseReceivedActions.orEmpty().flatMap { it.appendContinuationItemsAction?.continuationItems.orEmpty() }
            val songs = contents.mapNotNull { content ->
                content.musicResponsiveListItemRenderer?.let {
                    PlaylistPage.fromMusicResponsiveListItemRenderer(it)
                } ?: content.musicMultiRowListItemRenderer?.let {
                    PodcastPage.fromMusicMultiRowListItemRenderer(it)?.asSongItem()
                }
            }
            PlaylistContinuationPage(
                songs = songs,
                continuation = response.continuationContents?.sectionListContinuation?.continuations?.getContinuation()
                    ?: response.continuationContents?.musicPlaylistShelfContinuation?.continuations?.getContinuation()
                    ?: response.continuationContents?.musicShelfContinuation?.continuations?.getContinuation()
                    ?: response.onResponseReceivedActions?.firstOrNull()?.appendContinuationItemsAction?.continuationItems?.getContinuation()
                    ?: contents.getContinuation()
            )
        }

    suspend fun library(browseId: String, params: String? = null): Result<LibraryPage> =
        runCatching {
            val response = innerTube.browse(client = WEB_REMIX, browseId = browseId, params = params, setLogin = true).decodeBody<BrowseResponse>("library")
            val isUploaded = browseId.contains("upload", ignoreCase = true) || browseId.contains("privately_owned", ignoreCase = true)
            val sectionContent = response.contents?.singleColumnBrowseResultsRenderer?.tabs?.firstOrNull()?.tabRenderer?.content?.sectionListRenderer?.contents?.firstOrNull()
                ?: response.contents?.twoColumnBrowseResultsRenderer?.secondaryContents?.sectionListRenderer?.contents?.firstOrNull()

            val items: List<YTItem>
            val continuation: String?

            when {
                sectionContent?.gridRenderer != null -> {
                    items = sectionContent.gridRenderer.items.mapNotNull { it.musicTwoRowItemRenderer?.let(LibraryPage::fromMusicTwoRowItemRenderer) }
                    continuation = sectionContent.gridRenderer.continuations?.getContinuation()
                }
                sectionContent?.musicShelfRenderer != null -> {
                    items = sectionContent.musicShelfRenderer.contents?.getItems()?.mapNotNull { LibraryPage.fromMusicResponsiveListItemRenderer(it, isUploaded) } ?: emptyList()
                    continuation = sectionContent.musicShelfRenderer.continuations?.getContinuation() ?: sectionContent.musicShelfRenderer.contents?.getContinuation()
                }
                sectionContent?.musicPlaylistShelfRenderer != null -> {
                    items = sectionContent.musicPlaylistShelfRenderer.contents.getItems().mapNotNull { LibraryPage.fromMusicResponsiveListItemRenderer(it, isUploaded) }
                    continuation = sectionContent.musicPlaylistShelfRenderer.continuations?.getContinuation() ?: sectionContent.musicPlaylistShelfRenderer.contents.getContinuation()
                }
                else -> {
                    items = emptyList()
                    continuation = null
                }
            }
            LibraryPage(items = items, continuation = continuation, isUploaded = isUploaded)
        }

    suspend fun libraryContinuation(continuation: String, isUploaded: Boolean = false): Result<LibraryContinuationPage> =
        runCatching {
            val response = innerTube.browse(client = WEB_REMIX, continuation = continuation, setLogin = true).decodeBody<BrowseResponse>("libraryContinuation")
            val items = when {
                response.continuationContents?.gridContinuation != null -> {
                    response.continuationContents.gridContinuation.items.mapNotNull {
                        it.musicTwoRowItemRenderer?.let(LibraryPage::fromMusicTwoRowItemRenderer)
                    }
                }
                response.continuationContents?.musicPlaylistShelfContinuation != null -> {
                    response.continuationContents.musicPlaylistShelfContinuation.contents.getItems().mapNotNull {
                        LibraryPage.fromMusicResponsiveListItemRenderer(it, isUploaded)
                    }
                }
                response.continuationContents?.musicShelfContinuation != null -> {
                    response.continuationContents.musicShelfContinuation.contents?.getItems()?.mapNotNull {
                        LibraryPage.fromMusicResponsiveListItemRenderer(it, isUploaded)
                    } ?: emptyList()
                }
                else -> {
                    val cont = response.onResponseReceivedActions?.firstOrNull()?.appendContinuationItemsAction?.continuationItems
                    cont?.getItems()?.mapNotNull { LibraryPage.fromMusicResponsiveListItemRenderer(it, isUploaded) } ?: emptyList()
                }
            }
            val nextContinuation = response.continuationContents?.gridContinuation?.continuations?.getContinuation()
                ?: response.continuationContents?.musicPlaylistShelfContinuation?.continuations?.getContinuation()
                ?: response.continuationContents?.musicShelfContinuation?.continuations?.getContinuation()
                ?: response.onResponseReceivedActions?.firstOrNull()?.appendContinuationItemsAction?.continuationItems?.getContinuation()

            LibraryContinuationPage(
                items = items,
                continuation = if (items.isEmpty()) null else nextContinuation
            )
        }

    suspend fun explore(): Result<ExplorePage> =
        runCatching {
            val response = innerTube.browse(WEB_REMIX, "FEmusic_explore").decodeBody<BrowseResponse>("explore")
            val sectionList = response.contents?.singleColumnBrowseResultsRenderer?.tabs?.firstOrNull()?.tabRenderer?.content?.sectionListRenderer?.contents
                ?: response.contents?.twoColumnBrowseResultsRenderer?.tabs?.firstOrNull()?.tabRenderer?.content?.sectionListRenderer?.contents
                ?: emptyList()

            val newReleaseAlbums = mutableListOf<AlbumItem>()
            val moodAndGenres = mutableListOf<MoodAndGenres.Item>()

            sectionList.forEach { content ->
                content.musicCarouselShelfRenderer?.let { carousel ->
                    carousel.contents.forEach { item ->
                        item.musicTwoRowItemRenderer?.let { renderer ->
                            NewReleaseAlbumPage.fromMusicTwoRowItemRenderer(renderer)?.let { newReleaseAlbums.add(it) }
                        }
                    }
                }
                content.gridRenderer?.let { _ ->
                    MoodAndGenres.fromSectionListRendererContent(content)?.let { moodAndGenres.addAll(it.items) }
                }
            }

            ExplorePage(
                newReleaseAlbums = newReleaseAlbums,
                moodAndGenres = moodAndGenres
            )
        }

    suspend fun home(): Result<HomePage> =
        runCatching {
            val response = innerTube.browse(WEB_REMIX, "FEmusic_home").decodeBody<BrowseResponse>("home")
            val sectionListRenderer = response.contents?.singleColumnBrowseResultsRenderer?.tabs?.firstOrNull()?.tabRenderer?.content?.sectionListRenderer
            val chips = sectionListRenderer?.header?.chipCloudRenderer?.chips?.mapNotNull {
                HomePage.Chip.fromChipCloudChipRenderer(it)
            }
            val sections = sectionListRenderer?.contents?.mapNotNull { content ->
                content.musicCarouselShelfRenderer?.let {
                    HomePage.Section.fromMusicCarouselShelfRenderer(it)
                }
            } ?: emptyList()
            HomePage(
                chips = chips,
                sections = sections,
                continuation = sectionListRenderer?.continuations?.getContinuation()
            )
        }

    suspend fun newReleaseAlbums(): Result<List<AlbumItem>> =
        runCatching {
            val response = innerTube.browse(WEB_REMIX, "FEmusic_new_releases_albums").decodeBody<BrowseResponse>("newReleaseAlbums")
            val contents = response.contents?.singleColumnBrowseResultsRenderer?.tabs?.firstOrNull()?.tabRenderer?.content?.sectionListRenderer?.contents.orEmpty()
            contents.flatMap { content ->
                content.gridRenderer?.items?.mapNotNull {
                    it.musicTwoRowItemRenderer?.let { r -> NewReleaseAlbumPage.fromMusicTwoRowItemRenderer(r) }
                } ?: content.musicCarouselShelfRenderer?.contents?.mapNotNull {
                    it.musicTwoRowItemRenderer?.let { r -> NewReleaseAlbumPage.fromMusicTwoRowItemRenderer(r) }
                }.orEmpty()
            }
        }

    suspend fun musicHistory(): Result<HistoryPage> =
        runCatching {
            val response = innerTube.browse(WEB_REMIX, "FEmusic_history", setLogin = true).decodeBody<BrowseResponse>("musicHistory")
            val sectionList = response.contents?.singleColumnBrowseResultsRenderer?.tabs?.firstOrNull()?.tabRenderer?.content?.sectionListRenderer?.contents.orEmpty()
            val sections = sectionList.mapNotNull { it.musicShelfRenderer }.map { HistoryPage.fromMusicShelfRenderer(it) }
            HistoryPage(sections = sections)
        }

    suspend fun accountInfo(): Result<AccountInfo> =
        runCatching {
            val response = innerTube.accountMenu(WEB_REMIX).decodeBody<AccountMenuResponse>("accountInfo")
            val header = response.actions.firstOrNull()?.openPopupAction?.popup?.multiPageMenuRenderer?.header?.activeAccountHeaderRenderer
                ?: error("Missing activeAccountHeaderRenderer")
            header.toAccountInfo()
        }

    suspend fun moodAndGenres(): Result<List<MoodAndGenres>> =
        runCatching {
            val response = innerTube.browse(WEB_REMIX, "FEmusic_moods_and_genres").decodeBody<BrowseResponse>("moodAndGenres")
            val contents = response.contents?.singleColumnBrowseResultsRenderer?.tabs?.firstOrNull()?.tabRenderer?.content?.sectionListRenderer?.contents.orEmpty()
            contents.mapNotNull { MoodAndGenres.fromSectionListRendererContent(it) }
        }

    suspend fun browse(browseId: String, params: String? = null): Result<BrowseResult> =
        runCatching {
            val response = innerTube.browse(WEB_REMIX, browseId, params).decodeBody<BrowseResponse>("browse")
            val title = response.header?.musicHeaderRenderer?.title?.runs?.firstOrNull()?.text
                ?: response.header?.musicDetailHeaderRenderer?.title?.runs?.firstOrNull()?.text
            val sectionList = response.contents?.singleColumnBrowseResultsRenderer?.tabs?.firstOrNull()?.tabRenderer?.content?.sectionListRenderer?.contents
                ?: response.contents?.twoColumnBrowseResultsRenderer?.tabs?.firstOrNull()?.tabRenderer?.content?.sectionListRenderer?.contents
                ?: emptyList()
            val items = sectionList.mapNotNull { content ->
                val sectionTitle = content.musicShelfRenderer?.title?.runs?.firstOrNull()?.text
                    ?: content.musicCarouselShelfRenderer?.header?.musicCarouselShelfBasicHeaderRenderer?.title?.runs?.firstOrNull()?.text
                    ?: content.gridRenderer?.header?.gridHeaderRenderer?.title?.runs?.firstOrNull()?.text
                val sectionItems = when {
                    content.musicShelfRenderer != null -> content.musicShelfRenderer.contents?.getItems()?.mapNotNull { SearchPage.toYTItem(it) }.orEmpty()
                    content.musicCarouselShelfRenderer != null -> content.musicCarouselShelfRenderer.contents.mapNotNull {
                        it.musicTwoRowItemRenderer?.let { r -> RelatedPage.fromMusicTwoRowItemRenderer(r) }
                            ?: it.musicResponsiveListItemRenderer?.let { r -> SearchPage.toYTItem(r) }
                    }
                    content.gridRenderer != null -> content.gridRenderer.items.mapNotNull {
                        it.musicTwoRowItemRenderer?.let { r -> RelatedPage.fromMusicTwoRowItemRenderer(r) }
                    }
                    else -> emptyList()
                }
                if (sectionItems.isNotEmpty()) BrowseResult.Item(sectionTitle, sectionItems) else null
            }
            BrowseResult(title = title, items = items)
        }

    suspend fun queue(videoIds: List<String>? = null, playlistId: String? = null): Result<List<SongItem>> =
        runCatching {
            val response = innerTube.getQueue(WEB_REMIX, videoIds, playlistId).decodeBody<GetQueueResponse>("queue")
            response.queueDatas
                .mapNotNull { it.content.videoRenderer }
                .mapNotNull(NextPage::fromPlaylistPanelVideoRenderer)
        }

    suspend fun versionCounterpart(
        videoId: String,
        wantAudio: Boolean,
    ): Result<VersionCounterpartResult?> =
        runCatching {
            val response = innerTube.next(
                client = WEB_REMIX,
                videoId = videoId,
                playlistId = "RDAMVM$videoId",
                playlistSetVideoId = null,
                index = null,
                params = null,
                continuation = null,
            ).decodeBody<NextResponse>("versionCounterpart")
            NextPage.parseVersionCounterpart(response, videoId, wantAudio)
        }

    suspend fun next(
        endpoint: WatchEndpoint,
        continuation: String? = null,
    ): Result<NextResult> =
        runCatching {
            val effectivePlaylistId = endpoint.playlistId
                ?: endpoint.videoId?.let { "RDAMVM$it" }

            val response = innerTube.next(
                client = WEB_REMIX,
                videoId = endpoint.videoId,
                playlistId = effectivePlaylistId,
                playlistSetVideoId = endpoint.playlistSetVideoId,
                index = endpoint.index,
                params = endpoint.params,
                continuation = continuation
            ).decodeBody<NextResponse>("next")

            val tabs = response.contents?.singleColumnMusicWatchNextResultsRenderer
                ?.tabbedRenderer?.watchNextTabbedResultsRenderer?.tabs.orEmpty()

            val queueTab = tabs.firstNotNullOfOrNull { it.tabRenderer?.content?.musicQueueRenderer }

            val playlistPanel = response.continuationContents?.playlistPanelContinuation
                ?: response.contents?.singleColumnMusicWatchNextResultsRenderer?.playlist?.playlistPanelRenderer
                ?: queueTab?.content?.playlistPanelRenderer

            val items = playlistPanel?.contents
                ?.mapNotNull { it.videoRenderer }
                ?.mapNotNull(NextPage::fromPlaylistPanelVideoRenderer)
                .orEmpty()

            val lyricsEndpoint = tabs.getOrNull(1)?.tabRenderer?.endpoint?.browseEndpoint
            val relatedEndpoint = tabs.getOrNull(2)?.tabRenderer?.endpoint?.browseEndpoint

            val rawTitle = playlistPanel?.title
                ?: playlistPanel?.titleText?.runs?.firstOrNull()?.text
                ?: playlistPanel?.shortBylineText?.runs?.firstOrNull()?.text
                ?: (if (endpoint.playlistId == null) "Radio" else null)

            NextResult(
                title = rawTitle,
                items = items,
                currentIndex = playlistPanel?.contents?.indexOfFirst { it.videoRenderer?.selected == true }?.takeIf { it != -1 },
                lyricsEndpoint = lyricsEndpoint,
                relatedEndpoint = relatedEndpoint,
                continuation = playlistPanel?.continuations?.getContinuation(),
                endpoint = endpoint
            )
        }

    suspend fun related(endpoint: BrowseEndpoint): Result<RelatedPage> =
        runCatching {
            val response = innerTube.browse(WEB_REMIX, endpoint.browseId, endpoint.params).decodeBody<BrowseResponse>("related")
            val sections = response.contents?.singleColumnBrowseResultsRenderer?.tabs?.firstOrNull()?.tabRenderer?.content?.sectionListRenderer?.contents.orEmpty()
            val songs = mutableListOf<SongItem>()
            val albums = mutableListOf<AlbumItem>()
            val artists = mutableListOf<ArtistItem>()
            val playlists = mutableListOf<PlaylistItem>()

            sections.forEach { section ->
                section.musicShelfRenderer?.contents?.getItems()?.mapNotNull { RelatedPage.fromMusicResponsiveListItemRenderer(it) }?.let { songs.addAll(it) }
                section.musicCarouselShelfRenderer?.contents?.forEach { item ->
                    item.musicResponsiveListItemRenderer?.let { RelatedPage.fromMusicResponsiveListItemRenderer(it)?.let { song -> songs.add(song) } }
                    item.musicTwoRowItemRenderer?.let {
                        when (val ytItem = RelatedPage.fromMusicTwoRowItemRenderer(it)) {
                            is AlbumItem -> albums.add(ytItem)
                            is ArtistItem -> artists.add(ytItem)
                            is PlaylistItem -> playlists.add(ytItem)
                            is SongItem -> songs.add(ytItem)
                            else -> {}
                        }
                    }
                }
            }

            RelatedPage(
                songs = songs,
                albums = albums,
                artists = artists,
                playlists = playlists
            )
        }

    suspend fun lyrics(endpoint: BrowseEndpoint): Result<String?> = runCatching {
        val response = innerTube.browse(WEB_REMIX, endpoint.browseId, endpoint.params).decodeBody<BrowseResponse>("lyrics")
        response.contents?.sectionListRenderer?.contents?.firstOrNull()?.musicDescriptionShelfRenderer?.description?.runs?.joinToString(separator = "") { it.text }
    }

    suspend fun transcript(videoId: String): Result<String> = runCatching {
        val response = innerTube.getTranscript(WEB_REMIX, videoId).decodeBody<GetTranscriptResponse>("transcript")
        response.actions?.firstOrNull()?.updateEngagementPanelAction?.content?.transcriptRenderer?.body?.transcriptBodyRenderer?.cueGroups?.flatMap { it.transcriptCueGroupRenderer.cues }?.joinToString(separator = "\n") { cue ->
            val startMs = cue.transcriptCueRenderer.startOffsetMs
            val min = startMs / 60000
            val sec = (startMs % 60000) / 1000
            val ms = (startMs % 1000) / 10
            String.format(java.util.Locale.US, "[%02d:%02d.%02d]%s", min, sec, ms, cue.transcriptCueRenderer.cue.simpleText)
        } ?: throw IllegalStateException("No transcript found")
    }

    suspend fun player(
        videoId: String,
        playlistId: String? = null,
        client: YouTubeClient = WEB_REMIX,
        signatureTimestamp: Int? = null,
        poToken: String? = null,
    ): Result<PlayerResponse> = runCatching {
        val response = innerTube.player(client, videoId, playlistId, signatureTimestamp, poToken)
        if (!response.status.isSuccess()) {
            throw IllegalStateException(
                "HTTP ${response.status.value} ${response.status.description} from ${client.friendlyName ?: client.clientName}"
            )
        }
        response.decodeBody<PlayerResponse>("player")
    }

    suspend fun registerPlayback(
        videoId: String,
        clientPlaybackNonce: String,
        isHistoryEnabled: () -> Boolean = { true }
    ): Result<Boolean> = runCatching {
        innerTube.registerPlayback(videoId, clientPlaybackNonce, isHistoryEnabled)
    }

    suspend fun likeVideo(videoId: String, like: Boolean) = runCatching {
        if (like) innerTube.likeVideo(WEB_REMIX, videoId) else innerTube.unlikeVideo(WEB_REMIX, videoId)
    }

    suspend fun likePlaylist(playlistId: String, like: Boolean) = runCatching {
        if (like) innerTube.likePlaylist(WEB_REMIX, playlistId) else innerTube.unlikePlaylist(WEB_REMIX, playlistId)
    }

    suspend fun subscribeChannel(channelId: String, subscribe: Boolean) = runCatching {
        if (subscribe) innerTube.subscribeChannel(WEB_REMIX, channelId) else innerTube.unsubscribeChannel(WEB_REMIX, channelId)
    }

    suspend fun getChannelId(artistId: String): String = runCatching {
        artist(artistId).getOrThrow().artist.channelId ?: artistId
    }.getOrDefault(artistId)

    suspend fun addToPlaylist(playlistId: String, videoId: String) = runCatching {
        innerTube.addToPlaylist(WEB_REMIX, playlistId, videoId)
    }

    suspend fun addPlaylistToPlaylist(playlistId: String, addedPlaylistId: String) = runCatching {
        innerTube.addPlaylistToPlaylist(WEB_REMIX, playlistId, addedPlaylistId)
    }

    suspend fun createPlaylist(title: String): Result<String> = runCatching {
        innerTube.createPlaylist(WEB_REMIX, title).decodeBody<CreatePlaylistResponse>("createPlaylist").playlistId
    }

    suspend fun renamePlaylist(playlistId: String, name: String) = runCatching {
        innerTube.renamePlaylist(WEB_REMIX, playlistId, name)
    }

    suspend fun deletePlaylist(playlistId: String) = runCatching {
        innerTube.deletePlaylist(WEB_REMIX, playlistId)
    }

    suspend fun removeFromPlaylist(playlistId: String, videoId: String, setVideoId: String) = runCatching {
        innerTube.removeFromPlaylist(WEB_REMIX, playlistId, videoId, setVideoId)
    }

    suspend fun moveSongPlaylist(playlistId: String, setVideoId: String, successorSetVideoId: String?) = runCatching {
        innerTube.moveSongPlaylist(WEB_REMIX, playlistId, setVideoId, successorSetVideoId)
    }

    suspend fun newEpisodes(): Result<List<EpisodeItem>> =
        runCatching {
            val response = innerTube.browse(WEB_REMIX, "FEmusic_new_episodes").decodeBody<BrowseResponse>("newEpisodes")
            val contents = response.contents?.twoColumnBrowseResultsRenderer?.secondaryContents?.sectionListRenderer?.contents?.firstOrNull()?.musicShelfRenderer?.contents.orEmpty()
            val episodes = contents.mapNotNull { it.musicMultiRowListItemRenderer }.mapNotNull { renderer ->
                val ep = PodcastPage.fromMusicMultiRowListItemRenderer(renderer) ?: return@mapNotNull null
                val artists = PodcastPage.extractPodcastArtists(renderer)
                ep.copy(author = artists.firstOrNull())
            }

            episodes.map { episode ->
                if (episode.author == null) {
                    val mediaInfo = runCatching { innerTube.getMediaInfo(episode.id).getOrNull() }.getOrNull()
                    if (mediaInfo?.author != null && mediaInfo.authorId != null) {
                        episode.copy(author = Artist(mediaInfo.author, mediaInfo.authorId))
                    } else {
                        episode
                    }
                } else {
                    episode
                }
            }
        }

    suspend fun getMediaInfo(videoId: String): Result<MediaInfo> = innerTube.getMediaInfo(videoId)

    suspend fun resolveArtistIds(items: List<YTItem>): List<YTItem> {
        fun cleanArtistList(artists: List<Artist>): List<Artist> =
            artists.flatMap { artist ->
                when {
                    artist.id != null && !PageHelper.isInvalidArtistToken(artist.name) -> listOf(artist)
                    artist.id == null -> PageHelper.splitArtistNames(artist.name).map { Artist(it, null) }
                    else -> emptyList()
                }
            }

        val normalizedItems = items.map { item ->
            when (item) {
                is SongItem -> {
                    val expanded = cleanArtistList(item.artists)
                    if (expanded != item.artists) item.copy(artists = expanded) else item
                }
                is AlbumItem -> {
                    val expanded = item.artists?.let(::cleanArtistList)
                    if (expanded != item.artists) item.copy(artists = expanded) else item
                }
                else -> item
            }
        }

        val missingNames = normalizedItems.filter { (it is SongItem && it.artists.any { a -> a.id == null }) || (it is AlbumItem && it.artists?.any { a -> a.id == null } == true) || (it is PlaylistItem && it.author?.id == null) || (it is EpisodeItem && it.author?.id == null) || (it is PodcastItem && it.author?.id == null) }.flatMap {
            when(it) {
                is SongItem -> it.artists.filter { a -> a.id == null }.map { a -> a.name }
                is AlbumItem -> it.artists?.filter { a -> a.id == null }?.map { a -> a.name } ?: emptyList()
                is PlaylistItem -> listOfNotNull(it.author?.name)
                is EpisodeItem -> listOfNotNull(it.author?.name)
                is PodcastItem -> listOfNotNull(it.author?.name)
                else -> emptyList()
            }
        }.filter { !PageHelper.isInvalidArtistToken(it) }.toSet()
        if (missingNames.isEmpty()) return normalizedItems
        val resolved = coroutineScope {
            missingNames.map { name -> async { val res = search(name, SearchFilter.FILTER_ARTIST).getOrNull(); name to (res?.items?.filterIsInstance<ArtistItem>()?.firstOrNull { it.title.trim().equals(name.trim(), ignoreCase = true) }?.id) } }.awaitAll().mapNotNull { (name, id) -> id?.let { name to it } }.toMap()
        }
        fun Artist.resolve() = if (id == null) resolved[name]?.let { copy(id = it) } ?: this else this
        return normalizedItems.map { item ->
            when (item) {
                is SongItem -> item.copy(artists = item.artists.map { it.resolve() })
                is AlbumItem -> item.copy(artists = item.artists?.map { it.resolve() })
                is PlaylistItem -> item.copy(author = item.author?.resolve())
                is EpisodeItem -> item.copy(author = item.author?.resolve())
                is PodcastItem -> item.copy(author = item.author?.resolve())
                else -> item
            }
        }
    }

    suspend fun resolveArtistIdMap(items: List<YTItem>): Map<String, String> {
        val missingNames = items.filter { (it is SongItem && it.artists.any { a -> a.id == null }) || (it is AlbumItem && it.artists?.any { a -> a.id == null } == true) || (it is PlaylistItem && it.author?.id == null) || (it is EpisodeItem && it.author?.id == null) || (it is PodcastItem && it.author?.id == null) }.flatMap {
            when(it) {
                is SongItem -> it.artists.flatMap { a -> if (a.id == null) PageHelper.splitArtistNames(a.name) else emptyList() }
                is AlbumItem -> it.artists.orEmpty().flatMap { a -> if (a.id == null) PageHelper.splitArtistNames(a.name) else emptyList() }
                is PlaylistItem -> listOfNotNull(it.author?.name?.let { n -> if (it.author.id == null) n else null })
                is EpisodeItem -> listOfNotNull(it.author?.name?.let { n -> if (it.author.id == null) n else null })
                is PodcastItem -> listOfNotNull(it.author?.name?.let { n -> if (it.author.id == null) n else null })
                else -> emptyList()
            }
        }.toSet()
        if (missingNames.isEmpty()) return emptyMap()
        return coroutineScope {
            missingNames.map { name -> async { val res = search(name, SearchFilter.FILTER_ARTIST).getOrNull(); name to (res?.items?.filterIsInstance<ArtistItem>()?.firstOrNull { it.title.trim().equals(name.trim(), ignoreCase = true) }?.id) } }.awaitAll().mapNotNull { (name, id) -> id?.let { name to it } }.toMap()
        }
    }

    data class CommentsResult(
        val comments: List<CommentThreadRenderer>,
        val nextToken: String?,
        val totalComments: String? = null,
        val topToken: String? = null,
        val newestToken: String? = null,
    )

    fun createCommentsContinuationToken(videoId: String, sortBy: Int = 0): String {
        val vidBytes = videoId.toByteArray(Charsets.UTF_8)
        val vidLen = vidBytes.size.toByte()

        val part1 = byteArrayOf(0x12, (2 + vidBytes.size).toByte(), 0x12, vidLen) +
            vidBytes +
            byteArrayOf(0x18, 0x06)

        val secBytes = "comments-section".toByteArray(Charsets.UTF_8)
        val f4 = byteArrayOf(0x22, (2 + vidBytes.size + 4).toByte(), 0x22, vidLen) +
            vidBytes +
            byteArrayOf(0x30, sortBy.toByte(), 0x78, 0x02)
        val f8 = byteArrayOf(0x42, secBytes.size.toByte()) + secBytes
        val f6Content = f4 + f8
        val part2 = byteArrayOf(0x32, f6Content.size.toByte()) + f6Content

        val proto = part1 + part2
        return Base64.getEncoder().encodeToString(proto)
    }

    suspend fun comments(videoId: String): Result<CommentsResult> = runCatching {
        try {
            val directToken = createCommentsContinuationToken(videoId)
            val directResult = commentContinuation(directToken).getOrNull()
            if (directResult != null && (directResult.comments.isNotEmpty() || directResult.totalComments != null)) {
                return@runCatching directResult
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Timber.w(e, "Direct comment continuation failed for $videoId, falling back to watch-next lookup")
        }

        val response = innerTube.next(WEB, videoId, null, null, null, null, null).decodeBody<NextResponse>("comments")

        val commentsPanel = response.engagementPanels?.firstOrNull {
            it.engagementPanelSectionListRenderer?.panelIdentifier == "engagement-panel-comments-section"
        }
        val tokenFromEngagementPanels = commentsPanel?.engagementPanelSectionListRenderer?.content?.sectionListRenderer?.contents
            ?.mapNotNull { it.itemSectionRenderer }
            ?.flatMap { it.contents.orEmpty() }
            ?.mapNotNull { it?.continuationItemRenderer }
            ?.firstOrNull()?.continuationEndpoint?.continuationCommand?.token

        val contentList = response.contents?.twoColumnWatchNextResults?.results?.results?.content

        val token =
            contentList?.mapNotNull { it?.continuationItemRenderer }
                ?.firstOrNull()
                ?.continuationEndpoint?.continuationCommand?.token
                ?: contentList?.mapNotNull { it?.itemSectionRenderer }
                    ?.flatMap { it.contents.orEmpty() }
                    ?.mapNotNull { it?.continuationItemRenderer }
                    ?.firstOrNull()
                    ?.continuationEndpoint?.continuationCommand?.token
                ?: tokenFromEngagementPanels
                ?: throw Exception("No comment continuation token found for videoId=$videoId")

        commentContinuation(token).getOrThrow()
    }

    @OptIn(ExperimentalSerializationApi::class)
    private val commentJson = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = true
        isLenient = true
        coerceInputValues = true
    }

    private fun extractActionTokensByCommentId(rawText: String): Map<String, String> {
        val actionRegex = Regex(""""performCommentActionEndpoint"\s*:\s*\{\s*"action"\s*:\s*"([^"]+)"""")
        val tokensByCommentId = mutableMapOf<String, String>()

        actionRegex.findAll(rawText).forEach { matchResult ->
            val token = matchResult.groupValues[1]
            try {
                val urlDecoded = URLDecoder.decode(token, "UTF-8")
                val decodedBytes = Base64.getMimeDecoder().decode(urlDecoded)
                val decodedString = String(decodedBytes, StandardCharsets.ISO_8859_1)

                val idMatch = Regex("""(Ug[a-zA-Z0-9_-]{24,})""").find(decodedString)
                if (idMatch != null) {
                    val foundId = idMatch.groupValues[1]
                    tokensByCommentId[foundId] = token
                }
            } catch (_: Exception) {
            }
        }

        if (tokensByCommentId.isEmpty()) {
            actionRegex.findAll(rawText).forEach { matchResult ->
                val token = matchResult.groupValues[1]
                val start = maxOf(0, matchResult.range.first - 1000)
                val end = minOf(rawText.length, matchResult.range.last + 1000)
                val window = rawText.substring(start, end)
                val idMatch = Regex("""(Ug[a-zA-Z0-9_-]{24,})""").find(window)
                if (idMatch != null) {
                    val foundId = idMatch.groupValues[1]
                    tokensByCommentId[foundId] = token
                }
            }
        }
        return tokensByCommentId
    }

    private fun extractGifUrlsByCommentId(rawText: String): Map<String, String> {
        val root = runCatching { commentJson.parseToJsonElement(rawText) }.getOrNull() ?: return emptyMap()
        val result = mutableMapOf<String, String>()
        val mutationByKey = mutableMapOf<String, JsonObject>()

        fun collectMutations(element: JsonElement) {
            when (element) {
                is JsonObject -> {
                    val entityKey = (element["entityKey"] as? JsonPrimitive)?.contentOrNull
                    val payload = element["payload"] as? JsonObject
                    if (entityKey != null && payload != null) {
                        mutationByKey[entityKey] = payload
                    }
                    element["key"]?.let { k ->
                        val keyStr = (k as? JsonPrimitive)?.contentOrNull
                        if (!keyStr.isNullOrBlank()) {
                            mutationByKey[keyStr] = element
                        }
                    }
                    element.values.forEach { collectMutations(it) }
                }
                is JsonArray -> element.forEach { collectMutations(it) }
                else -> Unit
            }
        }
        collectMutations(root)

        fun normalizeUrl(raw: String?): String? {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return null
            val normalized = if (trimmed.startsWith("//")) "https:$trimmed" else trimmed
            return if (normalized.startsWith("http://") || normalized.startsWith("https://")) normalized else null
        }

        fun scoreCandidate(url: String, width: Int?, height: Int?, inAttachment: Boolean): Int? {
            val lower = url.lowercase()
            val isTenor = lower.contains("tenor.com") || lower.contains("tenor.googleapis.com")
            val isGif = lower.contains(".gif") || lower.contains("/gif") || lower.contains("mime=image/gif")
            if (!isTenor && !isGif) {
                if (
                    lower.contains("yt3.ggpht.com/ytc/") ||
                    lower.contains("/emojis/") ||
                    lower.contains("badge") ||
                    (lower.contains("yt3.ggpht.com") && (
                        lower.contains("-c-k-") ||
                            lower.contains("-no-rj") ||
                            lower.contains("=w24-") ||
                            lower.contains("=w48-") ||
                            lower.contains("=s24") ||
                            lower.contains("=s32") ||
                            lower.contains("=s48") ||
                            lower.contains("=s64") ||
                            lower.contains("=s88") ||
                            lower.contains("=s176")
                        ))
                ) {
                    return null
                }
            }
            val isTinyIcon = (width != null && width in 1..64) && (height == null || height in 1..64) && !isTenor && !isGif
            if (isTinyIcon) return null
            if (!isTenor && !isGif && !(inAttachment && (width == null || width > 64))) {
                return null
            }
            val priority = when {
                isTenor && isGif -> 4_000_000
                isTenor -> 3_000_000
                isGif -> 2_000_000
                inAttachment -> 1_000_000
                else -> 0
            }
            return priority + (width ?: 0)
        }

        val skippedKeys = setOf(
            "author", "authorThumbnail", "authorEndpoint", "authorBadge", "memberBadge",
            "sponsorBadge", "creatorHeart", "avatar", "avatarViewModel", "avatarImage",
            "channelAvatar", "avatarThumbnailUrl", "channelThumbnail", "toolbar", "emoji",
            "customEmojis", "replies", "actionMenu", "actionButtons", "replyButton",
            "loggingDirectives", "trackingParams", "toolbarStateKey", "toolbarSurfaceKey",
            "engagementToolbarStateEntityPayload", "engagementToolbarSurfaceEntityPayload"
        )

        fun shouldSkipKey(key: String): Boolean {
            if (key in skippedKeys) return true
            val lower = key.lowercase()
            return lower.contains("avatar") || lower.contains("emoji") || lower.contains("badge")
        }

        fun isAttachmentKey(key: String?): Boolean {
            if (key.isNullOrBlank()) return false
            val lower = key.lowercase()
            return lower.contains("attachment") || lower.contains("gif") || lower.contains("tenor")
        }

        fun pickBestGifUrl(element: JsonElement, inAttachment: Boolean = false): String? {
            var bestUrl: String? = null
            var bestScore = Int.MIN_VALUE

            fun consider(url: String?, width: Int?, height: Int?, attachmentCtx: Boolean) {
                val clean = normalizeUrl(url) ?: return
                val score = scoreCandidate(clean, width, height, attachmentCtx) ?: return
                if (score > bestScore) {
                    bestScore = score
                    bestUrl = clean
                }
            }

            fun visit(node: JsonElement, attachmentCtx: Boolean, keyName: String? = null) {
                when (node) {
                    is JsonObject -> {
                        val nextAttachmentCtx = attachmentCtx || isAttachmentKey(keyName)

                        val directUrl = (node["url"] as? JsonPrimitive)?.contentOrNull
                            ?: (node["gifUrl"] as? JsonPrimitive)?.contentOrNull
                            ?: (node["imageUrl"] as? JsonPrimitive)?.contentOrNull
                            ?: (node["src"] as? JsonPrimitive)?.contentOrNull
                            ?: (node["uri"] as? JsonPrimitive)?.contentOrNull
                        if (directUrl != null) {
                            val w = (node["width"] as? JsonPrimitive)?.intOrNull
                            val h = (node["height"] as? JsonPrimitive)?.intOrNull
                            consider(directUrl, w, h, nextAttachmentCtx)
                        }

                        for (arrayKey in listOf("sources", "thumbnails")) {
                            val arr = node[arrayKey] as? JsonArray ?: continue
                            for (entry in arr) {
                                val entryObj = entry as? JsonObject ?: continue
                                val entryUrl = (entryObj["url"] as? JsonPrimitive)?.contentOrNull
                                    ?: (entryObj["uri"] as? JsonPrimitive)?.contentOrNull
                                val w = (entryObj["width"] as? JsonPrimitive)?.intOrNull
                                val h = (entryObj["height"] as? JsonPrimitive)?.intOrNull
                                consider(entryUrl, w, h, nextAttachmentCtx)
                            }
                        }

                        for ((k, v) in node) {
                            if (shouldSkipKey(k)) continue
                            if (k.endsWith("Key") && v is JsonPrimitive) {
                                val ref = v.contentOrNull
                                if (!ref.isNullOrBlank()) {
                                    mutationByKey[ref]?.let { targetMutation ->
                                        visit(targetMutation, nextAttachmentCtx || isAttachmentKey(k), k)
                                    }
                                }
                            }
                            visit(v, nextAttachmentCtx, k)
                        }
                    }
                    is JsonArray -> {
                        node.forEach { visit(it, attachmentCtx, keyName) }
                    }
                    is JsonPrimitive -> {
                        val text = node.contentOrNull
                        if (text != null && (text.contains("tenor.com", ignoreCase = true) || text.contains(".gif", ignoreCase = true))) {
                            consider(text, null, null, attachmentCtx)
                        }
                    }
                }
            }

            visit(element, inAttachment)
            return bestUrl
        }

        fun walkComments(node: JsonElement) {
            when (node) {
                is JsonObject -> {
                    (node["commentEntityPayload"] as? JsonObject)?.let { payload ->
                        val cid = ((payload["properties"] as? JsonObject)?.get("commentId") as? JsonPrimitive)?.contentOrNull
                        if (!cid.isNullOrBlank() && cid !in result) {
                            pickBestGifUrl(payload)?.let { result[cid] = it }
                        }
                    }
                    (node["commentRenderer"] as? JsonObject)?.let { cr ->
                        val cid = (cr["commentId"] as? JsonPrimitive)?.contentOrNull
                        if (!cid.isNullOrBlank() && cid !in result) {
                            pickBestGifUrl(cr)?.let { result[cid] = it }
                        }
                    }
                    (node["commentViewModel"] as? JsonObject)?.let { vm ->
                        val cid = (vm["commentId"] as? JsonPrimitive)?.contentOrNull
                        if (!cid.isNullOrBlank() && cid !in result) {
                            pickBestGifUrl(vm)?.let { result[cid] = it }
                        }
                    }
                    for ((k, v) in node) {
                        if (k != "replies") {
                            walkComments(v)
                        }
                    }
                }
                is JsonArray -> node.forEach { walkComments(it) }
                else -> Unit
            }
        }
        walkComments(root)
        return result
    }

    private data class CommentBadgeInfo(
        val isPinned: Boolean = false,
        val pinnedText: String? = null,
        val isCreatorHearted: Boolean = false,
        val creatorHeartAvatarUrl: String? = null,
        val creatorHeartTooltip: String? = null,
    ) {
        fun merge(other: CommentBadgeInfo): CommentBadgeInfo = CommentBadgeInfo(
            isPinned = isPinned || other.isPinned || !pinnedText.isNullOrBlank() || !other.pinnedText.isNullOrBlank(),
            pinnedText = pinnedText?.takeIf { it.isNotBlank() } ?: other.pinnedText?.takeIf { it.isNotBlank() },
            isCreatorHearted = isCreatorHearted || other.isCreatorHearted,
            creatorHeartAvatarUrl = creatorHeartAvatarUrl?.takeIf { it.isNotBlank() }
                ?: other.creatorHeartAvatarUrl?.takeIf { it.isNotBlank() },
            creatorHeartTooltip = creatorHeartTooltip?.takeIf { it.isNotBlank() }
                ?: other.creatorHeartTooltip?.takeIf { it.isNotBlank() },
        )
    }

    private fun extractCommentBadgesByCommentId(rawText: String): Map<String, CommentBadgeInfo> {
        val root = runCatching { commentJson.parseToJsonElement(rawText) }.getOrNull() ?: return emptyMap()
        val result = mutableMapOf<String, CommentBadgeInfo>()
        val mutationByKey = mutableMapOf<String, JsonObject>()

        fun normalizeUrl(raw: String?): String? {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return null
            val normalized = if (trimmed.startsWith("//")) "https:$trimmed" else trimmed
            return if (normalized.startsWith("http://") || normalized.startsWith("https://")) normalized else null
        }

        fun extractRunsOrSimpleText(element: JsonElement?): String? {
            val obj = element as? JsonObject ?: return (element as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
            (obj["simpleText"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }?.let { return it }
            val runs = obj["runs"] as? JsonArray ?: return null
            return runs.mapNotNull { run ->
                ((run as? JsonObject)?.get("text") as? JsonPrimitive)?.contentOrNull
            }.joinToString("").takeIf { it.isNotBlank() }
        }

        fun extractLastThumbnailUrl(element: JsonElement?): String? {
            val obj = element as? JsonObject ?: return normalizeUrl((element as? JsonPrimitive)?.contentOrNull)
            val arr = (obj["thumbnails"] as? JsonArray) ?: (obj["sources"] as? JsonArray)
            if (arr != null) {
                for (i in arr.size - 1 downTo 0) {
                    val entryObj = arr[i] as? JsonObject ?: continue
                    normalizeUrl((entryObj["url"] as? JsonPrimitive)?.contentOrNull)?.let { return it }
                }
            }
            return normalizeUrl((obj["url"] as? JsonPrimitive)?.contentOrNull)
        }

        fun record(commentId: String?, info: CommentBadgeInfo) {
            if (commentId.isNullOrBlank()) return
            if (!info.isPinned && info.pinnedText.isNullOrBlank() && !info.isCreatorHearted) return
            val existing = result[commentId]
            result[commentId] = if (existing != null) existing.merge(info) else info
        }

        fun collectMutations(element: JsonElement) {
            when (element) {
                is JsonObject -> {
                    val entityKey = (element["entityKey"] as? JsonPrimitive)?.contentOrNull
                    val payload = element["payload"] as? JsonObject
                    if (entityKey != null && payload != null) {
                        mutationByKey[entityKey] = payload
                    }
                    val keyStr = (element["key"] as? JsonPrimitive)?.contentOrNull
                    if (!keyStr.isNullOrBlank()) {
                        mutationByKey[keyStr] = element
                    }
                    element.values.forEach { collectMutations(it) }
                }
                is JsonArray -> element.forEach { collectMutations(it) }
                else -> Unit
            }
        }
        collectMutations(root)

        fun inspectToolbarStateAndSurface(toolbarStateKey: String?, toolbarSurfaceKey: String?): CommentBadgeInfo {
            var hearted = false
            var tooltip: String? = null
            var avatarUrl: String? = null

            if (!toolbarStateKey.isNullOrBlank()) {
                val statePayload = mutationByKey[toolbarStateKey]
                val stateObj = (statePayload?.get("engagementToolbarStateEntityPayload") as? JsonObject) ?: statePayload
                val heartState = (stateObj?.get("heartState") as? JsonPrimitive)?.contentOrNull
                if (heartState != null &&
                    heartState.contains("HEARTED", ignoreCase = true) &&
                    !heartState.contains("UNHEARTED", ignoreCase = true)
                ) {
                    hearted = true
                }
            }

            if (!toolbarSurfaceKey.isNullOrBlank()) {
                val surfacePayload = mutationByKey[toolbarSurfaceKey]
                val surfaceObj = (surfacePayload?.get("engagementToolbarSurfaceEntityPayload") as? JsonObject) ?: surfacePayload
                val toolbarObj = (surfaceObj?.get("toolbar") as? JsonObject) ?: surfaceObj
                if (toolbarObj != null) {
                    tooltip = (toolbarObj["heartActiveTooltip"] as? JsonPrimitive)?.contentOrNull
                        ?: (toolbarObj["heartedTooltip"] as? JsonPrimitive)?.contentOrNull
                    avatarUrl = normalizeUrl((toolbarObj["creatorThumbnailUrl"] as? JsonPrimitive)?.contentOrNull)
                        ?: extractLastThumbnailUrl(toolbarObj["creatorThumbnail"])
                        ?: extractLastThumbnailUrl(toolbarObj["heartCreatorThumbnail"])
                        ?: extractLastThumbnailUrl(toolbarObj["creatorAvatarThumbnail"])
                }
            }

            return CommentBadgeInfo(
                isCreatorHearted = hearted,
                creatorHeartAvatarUrl = avatarUrl,
                creatorHeartTooltip = tooltip,
            )
        }

        fun extractCreatorHeartFromRenderer(creatorHeartObj: JsonObject?): CommentBadgeInfo {
            val chr = (creatorHeartObj?.get("creatorHeartRenderer") as? JsonObject) ?: return CommentBadgeInfo()
            val isHearted = (chr["isHearted"] as? JsonPrimitive)?.contentOrNull?.toBooleanStrictOrNull() == true
            val tooltip = (chr["heartedTooltip"] as? JsonPrimitive)?.contentOrNull
                ?: extractRunsOrSimpleText(chr["heartedAccessibility"])
            val avatarUrl = extractLastThumbnailUrl(chr["creatorThumbnail"])
            return CommentBadgeInfo(
                isCreatorHearted = isHearted,
                creatorHeartAvatarUrl = avatarUrl,
                creatorHeartTooltip = tooltip,
            )
        }

        fun walk(node: JsonElement) {
            when (node) {
                is JsonObject -> {
                    (node["commentRenderer"] as? JsonObject)?.let { cr ->
                        val cid = (cr["commentId"] as? JsonPrimitive)?.contentOrNull
                        val pinnedLabel = ((cr["pinnedCommentBadge"] as? JsonObject)
                            ?.get("pinnedCommentBadgeRenderer") as? JsonObject)
                            ?.get("label")
                            ?.let { extractRunsOrSimpleText(it) }
                        val creatorHeartObj = ((cr["actionButtons"] as? JsonObject)
                            ?.get("commentActionButtonsRenderer") as? JsonObject)
                            ?.get("creatorHeart") as? JsonObject
                        val heartInfo = extractCreatorHeartFromRenderer(creatorHeartObj)
                        record(
                            cid,
                            heartInfo.copy(
                                isPinned = pinnedLabel != null || cr.containsKey("pinnedCommentBadge"),
                                pinnedText = pinnedLabel,
                            )
                        )
                    }

                    (node["commentViewModel"] as? JsonObject)?.let { vm ->
                        val cid = (vm["commentId"] as? JsonPrimitive)?.contentOrNull
                        val pinnedText = (vm["pinnedText"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
                        val stateKey = (vm["toolbarStateKey"] as? JsonPrimitive)?.contentOrNull
                        val surfaceKey = (vm["toolbarSurfaceKey"] as? JsonPrimitive)?.contentOrNull
                        val toolbarInfo = inspectToolbarStateAndSurface(stateKey, surfaceKey)
                        val creatorHeartObj = ((vm["actionButtons"] as? JsonObject)
                            ?.get("commentActionButtonsRenderer") as? JsonObject)
                            ?.get("creatorHeart") as? JsonObject
                        val heartInfo = toolbarInfo.merge(extractCreatorHeartFromRenderer(creatorHeartObj))
                        record(
                            cid,
                            heartInfo.copy(
                                isPinned = pinnedText != null,
                                pinnedText = pinnedText,
                            )
                        )
                    }

                    (node["commentEntityPayload"] as? JsonObject)?.let { payload ->
                        val props = payload["properties"] as? JsonObject
                        val cid = (props?.get("commentId") as? JsonPrimitive)?.contentOrNull
                        val pinnedText = (props?.get("pinnedText") as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
                            ?: (payload["pinnedText"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
                        val stateKey = (props?.get("toolbarStateKey") as? JsonPrimitive)?.contentOrNull
                        val surfaceKey = (props?.get("toolbarSurfaceKey") as? JsonPrimitive)?.contentOrNull
                        val toolbarInfo = inspectToolbarStateAndSurface(stateKey, surfaceKey)
                        val inlineToolbar = payload["toolbar"] as? JsonObject
                        val inlineHeartState = (inlineToolbar?.get("heartState") as? JsonPrimitive)?.contentOrNull
                        val inlineHearted = inlineHeartState != null &&
                            inlineHeartState.contains("HEARTED", ignoreCase = true) &&
                            !inlineHeartState.contains("UNHEARTED", ignoreCase = true)
                        val inlineTooltip = (inlineToolbar?.get("heartActiveTooltip") as? JsonPrimitive)?.contentOrNull
                        val inlineAvatar = normalizeUrl((inlineToolbar?.get("creatorThumbnailUrl") as? JsonPrimitive)?.contentOrNull)
                            ?: extractLastThumbnailUrl(inlineToolbar?.get("creatorThumbnail"))
                            ?: extractLastThumbnailUrl(inlineToolbar?.get("heartCreatorThumbnail"))
                        val mergedHeart = toolbarInfo.merge(
                            CommentBadgeInfo(
                                isCreatorHearted = inlineHearted,
                                creatorHeartAvatarUrl = inlineAvatar,
                                creatorHeartTooltip = inlineTooltip,
                            )
                        )
                        record(
                            cid,
                            mergedHeart.copy(
                                isPinned = pinnedText != null,
                                pinnedText = pinnedText,
                            )
                        )
                    }

                    // Also extract any creator heart avatar living under avatar/heartBadge siblings of a commentThreadRenderer.
                    for ((k, v) in node) {
                        if (k != "replies") {
                            walk(v)
                        }
                    }
                }
                is JsonArray -> node.forEach { walk(it) }
                else -> Unit
            }
        }
        walk(root)
        return result
    }

    private fun applyBadgeInfo(renderer: CommentRenderer, info: CommentBadgeInfo?): CommentRenderer {
        val legacyPinnedLabel = renderer.pinnedCommentBadge?.pinnedCommentBadgeRenderer?.label
            ?.runs?.joinToString("") { it.text }?.takeIf { it.isNotBlank() }
        val legacyHeart = renderer.actionButtons?.commentActionButtonsRenderer?.creatorHeart?.creatorHeartRenderer
        val isPinned = renderer.isPinned ||
            !renderer.pinnedText.isNullOrBlank() ||
            legacyPinnedLabel != null ||
            renderer.pinnedCommentBadge != null ||
            info?.isPinned == true ||
            !info?.pinnedText.isNullOrBlank()
        val pinnedText = info?.pinnedText?.takeIf { it.isNotBlank() }
            ?: renderer.pinnedText?.takeIf { it.isNotBlank() }
            ?: legacyPinnedLabel
        val isCreatorHearted = renderer.isCreatorHearted ||
            legacyHeart?.isHearted == true ||
            info?.isCreatorHearted == true
        val creatorHeartAvatarUrl = info?.creatorHeartAvatarUrl?.takeIf { it.isNotBlank() }
            ?: renderer.creatorHeartAvatarUrl?.takeIf { it.isNotBlank() }
            ?: legacyHeart?.creatorThumbnail?.thumbnails?.lastOrNull()?.url?.takeIf { it.isNotBlank() }
        val creatorHeartTooltip = info?.creatorHeartTooltip?.takeIf { it.isNotBlank() }
            ?: renderer.creatorHeartTooltip?.takeIf { it.isNotBlank() }
            ?: legacyHeart?.heartedTooltip?.takeIf { it.isNotBlank() }

        return renderer.copy(
            isPinned = isPinned,
            pinnedText = pinnedText,
            isCreatorHearted = isCreatorHearted,
            creatorHeartAvatarUrl = creatorHeartAvatarUrl,
            creatorHeartTooltip = creatorHeartTooltip,
        )
    }

    private fun createSyntheticActionMenu(actionToken: String): CommentRenderer.ActionMenu {
        return CommentRenderer.ActionMenu(
            menuRenderer = CommentRenderer.ActionMenu.MenuRenderer(
                items = listOf(
                    CommentRenderer.ActionMenu.MenuRenderer.Item(
                        menuServiceItemRenderer = CommentRenderer.ActionMenu.MenuRenderer.Item.MenuServiceItemRenderer(
                            text = Runs(runs = listOf(Run(text = "Delete", navigationEndpoint = null))),
                            serviceEndpoint = CommentRenderer.ActionMenu.MenuRenderer.Item.MenuServiceItemRenderer.ServiceEndpoint(
                                performCommentActionEndpoint = CommentRenderer.ActionMenu.MenuRenderer.Item.MenuServiceItemRenderer.ServiceEndpoint.PerformCommentActionEndpoint(
                                    action = actionToken
                                )
                            )
                        )
                    )
                )
            )
        )
    }

    fun buildDeleteActionToken(commentId: String, videoId: String = ""): String {
        val baos = ByteArrayOutputStream()
        baos.write(0x08); baos.write(0x05)
        baos.write(0x10); baos.write(0x01)
        baos.write(0x1a)
        val cidBytes = commentId.toByteArray(Charsets.UTF_8)
        baos.write(cidBytes.size)
        baos.write(cidBytes)
        if (videoId.isNotBlank()) {
            baos.write(0x2a)
            val vidBytes = videoId.toByteArray(Charsets.UTF_8)
            baos.write(vidBytes.size)
            baos.write(vidBytes)
        }
        baos.write(
            byteArrayOf(
                0x30, 0x00, 0x38, 0x00, 0xf0.toByte(), 0x01, 0x00, 0xf8.toByte(), 0x02, 0x01,
                0xb0.toByte(), 0x03, 0x00, 0xc0.toByte(), 0x03, 0x02, 0xc8.toByte(), 0x03, 0x00
            )
        )
        val b64 = Base64.getEncoder().encodeToString(baos.toByteArray())
        return URLEncoder.encode(b64, "UTF-8")
    }

    fun buildReplyParams(videoId: String, commentId: String): String {
        val vidBytes = videoId.toByteArray(Charsets.UTF_8)
        val cidBytes = commentId.toByteArray(Charsets.UTF_8)
        val buffer = ByteArrayOutputStream()
        buffer.write(0x12)
        buffer.write(vidBytes.size)
        buffer.write(vidBytes)
        buffer.write(0x22)
        buffer.write(cidBytes.size)
        buffer.write(cidBytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(buffer.toByteArray())
    }

    suspend fun commentContinuation(continuationToken: String): Result<CommentsResult> = runCatching {
        val httpResponse = innerTube.next(WEB, null, null, null, null, null, continuationToken)
        val rawText = httpResponse.bodyAsText()
        val response = commentJson.decodeFromString<CommentResponse>(rawText)
        val tokensByCommentId = extractActionTokensByCommentId(rawText)
        val gifUrlsByCommentId = extractGifUrlsByCommentId(rawText)
        val badgesByCommentId = extractCommentBadgesByCommentId(rawText)

        val endpoints = response.onResponseReceivedEndpoints.orEmpty()
        val continuationItems = endpoints.flatMap { endpoint ->
            endpoint.reloadContinuationItemsCommand?.continuationItems.orEmpty() +
                endpoint.appendContinuationItemsAction?.continuationItems.orEmpty()
        }

        val header = continuationItems.mapNotNull { it.commentsHeaderRenderer }.firstOrNull()
        val totalComments = header?.countText?.runs?.joinToString("") { it.text }?.takeIf { it.isNotBlank() }
        val subMenuItems = header?.sortMenu?.sortFilterSubMenuRenderer?.subMenuItems.orEmpty()
        val topToken = subMenuItems.firstOrNull { it.title?.contains("Top", ignoreCase = true) == true }?.let {
            it.continuation?.reloadContinuationItemsCommand?.token ?: it.serviceEndpoint?.continuationCommand?.token
        }
        val newestToken = subMenuItems.firstOrNull { it.title?.contains("New", ignoreCase = true) == true }?.let {
            it.continuation?.reloadContinuationItemsCommand?.token ?: it.serviceEndpoint?.continuationCommand?.token
        }

        val legacyThreads = continuationItems.mapNotNull { it.commentThreadRenderer }
        val legacyCommentsMap = legacyThreads.associateBy { thread ->
            thread.comment?.commentRenderer?.commentId
                ?: thread.commentViewModel?.commentViewModel?.commentId
                ?: "legacy-${thread.hashCode()}"
        }

        val menusByCommentId = mutableMapOf<String, CommentRenderer.ActionMenu>()
        val actionButtonsByCommentId = mutableMapOf<String, CommentRenderer.ActionButtons>()

        continuationItems.forEach { item ->
            item.commentThreadRenderer?.let { thread ->
                val id = thread.comment?.commentRenderer?.commentId
                    ?: thread.commentViewModel?.commentViewModel?.commentId
                val menu = thread.comment?.commentRenderer?.actionMenu
                    ?: thread.commentViewModel?.commentViewModel?.actionMenu
                    ?: thread.commentViewModel?.commentViewModel?.menu
                    ?: thread.menu
                    ?: thread.actionMenu
                val buttons = thread.comment?.commentRenderer?.actionButtons
                    ?: thread.commentViewModel?.commentViewModel?.actionButtons
                    ?: thread.actionButtons
                if (id != null) {
                    if (menu != null) menusByCommentId[id] = menu
                    if (buttons != null) actionButtonsByCommentId[id] = buttons
                }
            }
            item.commentViewModel?.let { vm ->
                val id = vm.commentId
                val menu = vm.actionMenu ?: vm.menu
                val buttons = vm.actionButtons
                if (id != null) {
                    if (menu != null) menusByCommentId[id] = menu
                    if (buttons != null) actionButtonsByCommentId[id] = buttons
                }
            }
            item.commentRenderer?.let { cr ->
                val id = cr.commentId
                val menu = cr.actionMenu
                val buttons = cr.actionButtons
                if (id != null) {
                    if (menu != null) menusByCommentId[id] = menu
                    if (buttons != null) actionButtonsByCommentId[id] = buttons
                }
            }
        }

        val mutations = response.frameworkUpdates?.entityBatchUpdate?.mutations.orEmpty()
        val toolbarMap = mutations.mapNotNull { it.payload?.engagementToolbarStateEntityPayload }.associateBy { it.key }
        val surfaceMap = mutations.mapNotNull { it.payload?.engagementToolbarSurfaceEntityPayload }.associateBy { it.key }

        val commentsFromFramework = mutations.mapNotNull { mutation ->
            mutation.payload?.commentEntityPayload?.let { payload ->
                val toolbarKey = payload.properties?.toolbarStateKey
                val surfaceKey = payload.properties?.toolbarSurfaceKey
                val toolbarState = toolbarMap[toolbarKey]
                val surface = surfaceMap[surfaceKey]
                val likeCount = payload.toolbar?.likeCountNotliked
                    ?: surface?.toolbar?.likeCountNotliked
                    ?: "0"
                val replyCount = payload.toolbar?.replyCount
                    ?: surface?.toolbar?.replyCount
                    ?: "0"

                val commentId = payload.properties?.commentId ?: "framework-${mutation.hashCode()}"
                val legacyMatch = legacyCommentsMap[commentId]
                val resolvedMenu = menusByCommentId[commentId]
                    ?: legacyMatch?.comment?.commentRenderer?.actionMenu
                    ?: legacyMatch?.commentViewModel?.commentViewModel?.actionMenu
                    ?: legacyMatch?.commentViewModel?.commentViewModel?.menu
                    ?: legacyMatch?.menu
                    ?: legacyMatch?.actionMenu
                val resolvedButtons = actionButtonsByCommentId[commentId]
                    ?: legacyMatch?.comment?.commentRenderer?.actionButtons
                    ?: legacyMatch?.commentViewModel?.commentViewModel?.actionButtons
                    ?: legacyMatch?.actionButtons

                val hasDeleteAction = resolvedMenu?.getDeleteActionToken() != null ||
                    resolvedButtons?.commentActionButtonsRenderer?.deleteButton != null
                val isAuthor = legacyMatch?.comment?.commentRenderer?.isAuthor == true ||
                    payload.author?.isCurrentUser == true ||
                    hasDeleteAction

                val finalMenu = resolvedMenu ?: if (isAuthor) {
                    val rawActionToken = tokensByCommentId[commentId] ?: buildDeleteActionToken(commentId)
                    createSyntheticActionMenu(rawActionToken)
                } else null

                CommentThreadRenderer(
                    comment = CommentThreadRenderer.Comment(
                        commentRenderer = CommentRenderer(
                            authorText = Runs(
                                runs = listOf(Run(text = payload.author?.displayName ?: "Unknown", navigationEndpoint = null))
                            ),
                            authorThumbnail = Thumbnails(
                                thumbnails = listOf(Thumbnail(url = payload.author?.avatarThumbnailUrl ?: "", width = 0, height = 0))
                            ),
                            contentText = Runs(
                                runs = listOf(Run(text = payload.properties?.content?.content ?: "", navigationEndpoint = null))
                            ),
                            publishedTimeText = Runs(
                                runs = listOf(Run(text = payload.properties?.publishedTime ?: "", navigationEndpoint = null))
                            ),
                            commentId = commentId,
                            voteCount = Runs(
                                runs = listOf(Run(text = likeCount, navigationEndpoint = null))
                            ),
                            voteStatus = when (toolbarState?.likeState) {
                                "TOOLBAR_LIKE_STATE_LIKE" -> "UPVOTE"
                                "TOOLBAR_LIKE_STATE_INDIFFERENT" -> "INDIFFERENT"
                                else -> "INDIFFERENT"
                            },
                            replyCount = replyCount.toIntOrNull() ?: 0,
                            actionButtons = resolvedButtons,
                            actionMenu = finalMenu,
                            isAuthor = isAuthor,
                            gifUrl = gifUrlsByCommentId[commentId]
                        )
                    ),
                    replies = legacyMatch?.replies
                )
            }
        }

        val nextToken = continuationItems.mapNotNull { item ->
            item.continuationItemRenderer?.let { renderer ->
                renderer.continuationEndpoint?.continuationCommand?.token
                    ?: renderer.button?.buttonRenderer?.command?.continuationCommand?.token
                    ?: renderer.button?.buttonRenderer?.navigationEndpoint?.continuationCommand?.token
            }
        }.firstOrNull()
            ?: endpoints.mapNotNull { endpoint ->
                endpoint.appendContinuationItemsAction?.continuationItems?.mapNotNull {
                    it.continuationItemRenderer?.continuationEndpoint?.continuationCommand?.token
                }
            }.flatten().firstOrNull()

        val frameworkCommentsMap = commentsFromFramework.associateBy { it.comment?.commentRenderer?.commentId }
        val allIds = (legacyCommentsMap.keys + frameworkCommentsMap.keys).distinct()

        val comments = allIds.mapNotNull { id ->
            val legacy = legacyCommentsMap[id]
            val modern = frameworkCommentsMap[id]
            val chosen = modern ?: legacy ?: return@mapNotNull null
            val existingRenderer = chosen.comment?.commentRenderer ?: return@mapNotNull chosen
            val gifUrl = gifUrlsByCommentId[id]
            val withGif = if (gifUrl != null && existingRenderer.gifUrl.isNullOrBlank()) {
                existingRenderer.copy(gifUrl = gifUrl)
            } else {
                existingRenderer
            }
            val mergedRenderer = applyBadgeInfo(withGif, badgesByCommentId[id])
            chosen.copy(
                comment = chosen.comment.copy(commentRenderer = mergedRenderer)
            )
        }.distinctBy { it.comment?.commentRenderer?.commentId ?: it.hashCode() }

        CommentsResult(
            comments = comments,
            nextToken = nextToken,
            totalComments = totalComments,
            topToken = topToken,
            newestToken = newestToken
        )
    }

    suspend fun commentReplies(replyToken: String): Result<Pair<List<CommentRenderer>, String?>> = runCatching {
        val httpResponse = innerTube.next(WEB, null, null, null, null, null, replyToken)
        val rawText = httpResponse.bodyAsText()
        val response = commentJson.decodeFromString<CommentResponse>(rawText)
        val replyTokensByCommentId = extractActionTokensByCommentId(rawText)
        val replyGifUrlsByCommentId = extractGifUrlsByCommentId(rawText)
        val replyBadgesByCommentId = extractCommentBadgesByCommentId(rawText)

        val endpoints = response.onResponseReceivedEndpoints.orEmpty()
        val continuationItems = endpoints.flatMap { endpoint ->
            endpoint.reloadContinuationItemsCommand?.continuationItems.orEmpty() +
                endpoint.appendContinuationItemsAction?.continuationItems.orEmpty()
        }

        val legacyReplies = continuationItems.mapNotNull { it.commentRenderer ?: it.commentThreadRenderer?.comment?.commentRenderer }
        val replyMenusByCommentId = mutableMapOf<String, CommentRenderer.ActionMenu>()
        val replyActionButtonsByCommentId = mutableMapOf<String, CommentRenderer.ActionButtons>()

        continuationItems.forEach { item ->
            item.commentThreadRenderer?.let { thread ->
                val id = thread.comment?.commentRenderer?.commentId
                    ?: thread.commentViewModel?.commentViewModel?.commentId
                val menu = thread.comment?.commentRenderer?.actionMenu
                    ?: thread.commentViewModel?.commentViewModel?.actionMenu
                    ?: thread.commentViewModel?.commentViewModel?.menu
                    ?: thread.menu
                    ?: thread.actionMenu
                val buttons = thread.comment?.commentRenderer?.actionButtons
                    ?: thread.commentViewModel?.commentViewModel?.actionButtons
                    ?: thread.actionButtons
                if (id != null) {
                    if (menu != null) replyMenusByCommentId[id] = menu
                    if (buttons != null) replyActionButtonsByCommentId[id] = buttons
                }
            }
            item.commentViewModel?.let { vm ->
                val id = vm.commentId
                val menu = vm.actionMenu ?: vm.menu
                val buttons = vm.actionButtons
                if (id != null) {
                    if (menu != null) replyMenusByCommentId[id] = menu
                    if (buttons != null) replyActionButtonsByCommentId[id] = buttons
                }
            }
            item.commentRenderer?.let { cr ->
                val id = cr.commentId
                val menu = cr.actionMenu
                val buttons = cr.actionButtons
                if (id != null) {
                    if (menu != null) replyMenusByCommentId[id] = menu
                    if (buttons != null) replyActionButtonsByCommentId[id] = buttons
                }
            }
        }

        val mutations = response.frameworkUpdates?.entityBatchUpdate?.mutations.orEmpty()
        val toolbarMap = mutations.mapNotNull { it.payload?.engagementToolbarStateEntityPayload }.associateBy { it.key }
        val surfaceMap = mutations.mapNotNull { it.payload?.engagementToolbarSurfaceEntityPayload }.associateBy { it.key }

        val frameworkReplies = mutations.mapNotNull { mutation ->
            mutation.payload?.commentEntityPayload?.let { payload ->
                val toolbarKey = payload.properties?.toolbarStateKey
                val surfaceKey = payload.properties?.toolbarSurfaceKey
                val toolbarState = toolbarMap[toolbarKey]
                val surface = surfaceMap[surfaceKey]
                val likeCount = payload.toolbar?.likeCountNotliked
                    ?: surface?.toolbar?.likeCountNotliked
                    ?: "0"

                val replyId = payload.properties?.commentId ?: "reply-${mutation.hashCode()}"
                val resolvedMenu = replyMenusByCommentId[replyId]
                val resolvedButtons = replyActionButtonsByCommentId[replyId]
                val hasDeleteAction = resolvedMenu?.getDeleteActionToken() != null ||
                    resolvedButtons?.commentActionButtonsRenderer?.deleteButton != null
                val isAuthor = payload.author?.isCurrentUser == true ||
                    legacyReplies.find { it.commentId == replyId }?.isAuthor == true ||
                    hasDeleteAction

                val finalMenu = resolvedMenu ?: if (isAuthor) {
                    val rawActionToken = replyTokensByCommentId[replyId] ?: buildDeleteActionToken(replyId)
                    createSyntheticActionMenu(rawActionToken)
                } else null

                CommentRenderer(
                    authorText = Runs(
                        runs = listOf(Run(text = payload.author?.displayName ?: "Unknown", navigationEndpoint = null))
                    ),
                    authorThumbnail = Thumbnails(
                        thumbnails = listOf(Thumbnail(url = payload.author?.avatarThumbnailUrl ?: "", width = 0, height = 0))
                    ),
                    contentText = Runs(
                        runs = listOf(Run(text = payload.properties?.content?.content ?: "", navigationEndpoint = null))
                    ),
                    publishedTimeText = Runs(
                        runs = listOf(Run(text = payload.properties?.publishedTime ?: "", navigationEndpoint = null))
                    ),
                    commentId = replyId,
                    voteCount = Runs(
                        runs = listOf(Run(text = likeCount, navigationEndpoint = null))
                    ),
                    voteStatus = when (toolbarState?.likeState) {
                        "TOOLBAR_LIKE_STATE_LIKE" -> "UPVOTE"
                        "TOOLBAR_LIKE_STATE_INDIFFERENT" -> "INDIFFERENT"
                        else -> "INDIFFERENT"
                    },
                    actionMenu = finalMenu,
                    actionButtons = resolvedButtons,
                    isAuthor = isAuthor,
                    gifUrl = replyGifUrlsByCommentId[replyId]
                )
            }
        }

        val allRepliesMap = legacyReplies.associateBy { it.commentId }
        val allFrameworkRepliesMap = frameworkReplies.associateBy { it.commentId }
        val allIds = (allRepliesMap.keys + allFrameworkRepliesMap.keys).filterNotNull().distinct()

        val mergedReplies = allIds.mapNotNull { id ->
            val legacy = allRepliesMap[id]
            val modern = allFrameworkRepliesMap[id]
            val resolvedGifUrl = modern?.gifUrl ?: legacy?.gifUrl ?: replyGifUrlsByCommentId[id]

            val merged = if (legacy != null && modern != null) {
                legacy.copy(
                    voteCount = modern.voteCount ?: legacy.voteCount,
                    voteStatus = modern.voteStatus ?: legacy.voteStatus,
                    replyCount = modern.replyCount ?: legacy.replyCount,
                    actionMenu = modern.actionMenu ?: legacy.actionMenu ?: replyMenusByCommentId[id],
                    actionButtons = modern.actionButtons ?: legacy.actionButtons ?: replyActionButtonsByCommentId[id],
                    isAuthor = modern.isAuthor || legacy.isAuthor,
                    gifUrl = resolvedGifUrl
                )
            } else {
                val single = modern ?: legacy
                val menu = replyMenusByCommentId[id] ?: single?.actionMenu
                val buttons = replyActionButtonsByCommentId[id] ?: single?.actionButtons
                val hasDelete = menu?.getDeleteActionToken() != null || buttons?.commentActionButtonsRenderer?.deleteButton != null
                single?.copy(
                    actionMenu = menu,
                    actionButtons = buttons,
                    isAuthor = single.isAuthor || hasDelete,
                    gifUrl = resolvedGifUrl
                )
            }
            merged?.let { applyBadgeInfo(it, replyBadgesByCommentId[id]) }
        }.distinctBy { it.commentId ?: it.hashCode() }

        val nextToken = continuationItems.mapNotNull { item ->
            item.continuationItemRenderer?.let { renderer ->
                renderer.continuationEndpoint?.continuationCommand?.token
                    ?: renderer.button?.buttonRenderer?.command?.continuationCommand?.token
                    ?: renderer.button?.buttonRenderer?.navigationEndpoint?.continuationCommand?.token
            }
        }.firstOrNull()
            ?: endpoints.mapNotNull { endpoint ->
                endpoint.appendContinuationItemsAction?.continuationItems?.mapNotNull {
                    it.continuationItemRenderer?.continuationEndpoint?.continuationCommand?.token
                }
            }.flatten().firstOrNull()

        Pair(mergedReplies, nextToken)
    }

    suspend fun createComment(
        videoId: String,
        commentText: String,
        createCommentParams: String? = null,
    ): Result<Boolean> = runCatching {
        val params = createCommentParams ?: run {
            val videoBytes = videoId.toByteArray(Charsets.UTF_8)
            val buffer = ByteArrayOutputStream()
            buffer.write(0x12)
            buffer.write(videoBytes.size)
            buffer.write(videoBytes)
            Base64.getUrlEncoder().withoutPadding().encodeToString(buffer.toByteArray())
        }
        val response = innerTube.createComment(
            client = WEB_REMIX,
            commentText = commentText,
            createCommentParams = params
        )
        response.bodyAsText()
        response.status.value in 200..299
    }

    suspend fun createCommentReply(
        commentText: String,
        createReplyParams: String? = null,
        videoId: String? = null,
        commentId: String? = null,
    ): Result<Boolean> = runCatching {
        val params = createReplyParams ?: run {
            require(!videoId.isNullOrBlank() && !commentId.isNullOrBlank()) {
                "Either createReplyParams or both videoId and commentId must be provided"
            }
            buildReplyParams(videoId, commentId)
        }
        val response = innerTube.createCommentReply(
            client = WEB_REMIX,
            commentText = commentText,
            createReplyParams = params
        )
        response.bodyAsText()
        response.status.value in 200..299
    }

    suspend fun deleteComment(
        actionToken: String,
    ): Result<Boolean> = runCatching {
        val response = innerTube.performCommentAction(
            client = WEB,
            action = actionToken
        )
        response.bodyAsText()
        response.status.value in 200..299
    }

    private fun extractPlaylistCountText(runs: List<Run>?): String? {
        val candidates = runs
            ?.map { it.text.trim() }
            ?.filter { text ->
                text.any { it.isDigit() } &&
                    !DURATION_RUN_REGEX.containsMatchIn(text) &&
                    !VIEW_RUN_REGEX.containsMatchIn(text)
            }
            .orEmpty()
        return candidates.firstOrNull { TRACK_COUNT_HINT_REGEX.containsMatchIn(it) }
            ?: candidates.firstOrNull()
    }

    private val DURATION_RUN_REGEX = Regex(
        """(\d+\s*(hours?|hrs?|hr|minutes?|mins?|min|seconds?|secs?|sec|小时|小時|分钟|分鐘|秒|時間|分)|\d+:\d{2}|\b\d+[hms]\b)""",
        RegexOption.IGNORE_CASE
    )
    private val VIEW_RUN_REGEX = Regex(
        """(views?|plays?|次播放|次观看|次觀看|回視聴|회)""",
        RegexOption.IGNORE_CASE
    )
    private val TRACK_COUNT_HINT_REGEX = Regex(
        """(songs?|tracks?|episodes?|首|曲|集|곡)""",
        RegexOption.IGNORE_CASE
    )

    suspend fun probeLiveChatSession(videoId: String): Result<LiveChatSessionInfo?> = runCatching {
        val nextResponse = innerTube.next(WEB, videoId, null, null, null, null, null)
        val rawText = nextResponse.bodyAsText()
        val root = commentJson.parseToJsonElement(rawText) as? JsonObject
            ?: return@runCatching null

        val liveChatRenderer = root["contents"]
            ?.let { it as? JsonObject }?.get("twoColumnWatchNextResults")
            ?.let { it as? JsonObject }?.get("conversationBar")
            ?.let { it as? JsonObject }?.get("liveChatRenderer")
            ?.let { it as? JsonObject }

        liveChatRenderer?.let { extractInitialLiveChatSession(it) }
            ?: findLiveChatSessionRecursive(root)
    }

    suspend fun liveChat(
        videoId: String,
        cachedSession: LiveChatSessionInfo? = null,
    ): Result<LiveChatResult> = runCatching {
        val session = cachedSession
            ?: probeLiveChatSession(videoId).getOrThrow()
            ?: throw Exception("No live chat continuation token found for videoId=$videoId")

        liveChatContinuation(
            continuationToken = session.continuationToken,
            isReplay = session.isReplay,
            playerOffsetMs = if (session.isReplay) 0L else null,
        ).getOrThrow()
    }

    suspend fun liveChatContinuation(
        continuationToken: String,
        isReplay: Boolean = false,
        playerOffsetMs: Long? = null,
    ): Result<LiveChatResult> = runCatching {
        suspend fun fetch(replayMode: Boolean): JsonObject? {
            val httpResponse = innerTube.getLiveChat(
                continuation = continuationToken,
                isReplay = replayMode,
                playerOffsetMs = if (replayMode) playerOffsetMs else null,
            )
            if (!httpResponse.status.isSuccess()) {
                throw Exception("Live chat request failed (${httpResponse.status.value})")
            }
            val rawText = httpResponse.bodyAsText()
            return commentJson.parseToJsonElement(rawText) as? JsonObject
        }

        var effectiveReplay = isReplay
        var root = fetch(effectiveReplay) ?: return@runCatching LiveChatResult(isReplay = effectiveReplay)
        var liveChatCont = root["continuationContents"]
            ?.let { it as? JsonObject }?.get("liveChatContinuation")
            ?.let { it as? JsonObject }

        // Handle premieres that just finished and transitioned from live chat to replay.
        if (liveChatCont == null && !effectiveReplay) {
            val replayRoot = runCatching { fetch(true) }.getOrNull()
            val replayCont = replayRoot?.get("continuationContents")
                ?.let { it as? JsonObject }?.get("liveChatContinuation")
                ?.let { it as? JsonObject }
            if (replayCont != null) {
                effectiveReplay = true
                root = replayRoot
                liveChatCont = replayCont
            }
        }

        val activeCont = liveChatCont ?: return@runCatching LiveChatResult(
            isChatEnded = true,
            isReplay = effectiveReplay,
        )

        val messages = (activeCont["actions"] as? JsonArray)
            .orEmpty()
            .flatMap { action -> parseLiveChatActions(action as? JsonObject) }

        val contData = extractNextLiveChatContinuation(activeCont["continuations"] as? JsonArray)
        val nextReplay = effectiveReplay || contData.third
        val sendParams = if (nextReplay) {
            null
        } else {
            extractLiveChatSendParams(activeCont["actionPanel"] as? JsonObject)
        }

        LiveChatResult(
            messages = messages,
            continuationToken = contData.first,
            pollTimeoutMs = contData.second,
            sendMessageParams = sendParams,
            isChatEnded = contData.first.isNullOrBlank(),
            isReplay = nextReplay,
        )
    }

    suspend fun sendLiveChatMessage(
        params: String,
        message: String,
    ): Result<LiveChatMessage?> = runCatching {
        val clientMessageId = "lc_${System.currentTimeMillis()}_${(1000..9999).random()}"
        val httpResponse = innerTube.sendLiveChatMessage(
            params = params,
            message = message,
            clientMessageId = clientMessageId,
        )
        if (!httpResponse.status.isSuccess()) {
            throw Exception("Failed to send live chat message (${httpResponse.status.value})")
        }
        val rawText = httpResponse.bodyAsText()
        val root = commentJson.parseToJsonElement(rawText) as? JsonObject ?: return@runCatching null
        (root["actions"] as? JsonArray)
            .orEmpty()
            .flatMap { action -> parseLiveChatActions(action as? JsonObject) }
            .firstOrNull()
    }

    private fun extractInitialLiveChatSession(renderer: JsonObject): LiveChatSessionInfo? {
        val rendererIsReplay = renderer["isReplay"]?.jsonPrimitive?.contentOrNull?.equals("true", ignoreCase = true) == true
        var foundReplayMarker = rendererIsReplay

        val directToken = (renderer["continuations"] as? JsonArray)
            ?.firstNotNullOfOrNull { item ->
                val obj = item as? JsonObject ?: return@firstNotNullOfOrNull null
                val replayData = obj["liveChatReplayContinuationData"] as? JsonObject
                if (replayData != null) {
                    foundReplayMarker = true
                    replayData["continuation"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                } else {
                    (obj["reloadContinuationData"] as? JsonObject)?.get("continuation")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                        ?: (obj["invalidationContinuationData"] as? JsonObject)?.get("continuation")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                        ?: (obj["timedContinuationData"] as? JsonObject)?.get("continuation")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                }
            }
        if (!directToken.isNullOrBlank()) {
            return LiveChatSessionInfo(
                continuationToken = directToken,
                isReplay = foundReplayMarker,
            )
        }

        val subMenuItems = (((renderer["header"] as? JsonObject)
            ?.get("liveChatHeaderRenderer") as? JsonObject)
            ?.get("viewSelector") as? JsonObject)
            ?.get("sortFilterSubMenuRenderer")?.let { it as? JsonObject }
            ?.get("subMenuItems") as? JsonArray

        val subMenuSession = subMenuItems
            .orEmpty()
            .mapNotNull { item ->
                val obj = item as? JsonObject ?: return@mapNotNull null
                val title = obj["title"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val isSelected = obj["selected"]?.jsonPrimitive?.contentOrNull?.equals("true", ignoreCase = true) == true
                val contObj = obj["continuation"] as? JsonObject ?: return@mapNotNull null
                val replayData = contObj["liveChatReplayContinuationData"] as? JsonObject
                val token = replayData?.get("continuation")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    ?: (contObj["reloadContinuationData"] as? JsonObject)?.get("continuation")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    ?: (contObj["invalidationContinuationData"] as? JsonObject)?.get("continuation")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    ?: (contObj["timedContinuationData"] as? JsonObject)?.get("continuation")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    ?: return@mapNotNull null
                val itemIsReplay = rendererIsReplay ||
                    replayData != null ||
                    title.contains("replay", ignoreCase = true)
                Triple(isSelected, title, LiveChatSessionInfo(token, itemIsReplay))
            }
            .sortedByDescending { (selected, _, _) -> if (selected) 1 else 0 }
            .firstOrNull()
            ?.third

        return subMenuSession
    }

    private fun findLiveChatSessionRecursive(element: JsonElement?): LiveChatSessionInfo? {
        when (element) {
            is JsonObject -> {
                (element["liveChatRenderer"] as? JsonObject)?.let { renderer ->
                    extractInitialLiveChatSession(renderer)?.let { return it }
                }
                for ((_, value) in element) {
                    val found = findLiveChatSessionRecursive(value)
                    if (found != null) return found
                }
            }
            is JsonArray -> {
                for (item in element) {
                    val found = findLiveChatSessionRecursive(item)
                    if (found != null) return found
                }
            }
            else -> Unit
        }
        return null
    }

    private fun extractNextLiveChatContinuation(continuations: JsonArray?): Triple<String?, Long, Boolean> {
        val entries = continuations.orEmpty()
        for (entry in entries) {
            val obj = entry as? JsonObject ?: continue
            val replayObj = obj["liveChatReplayContinuationData"] as? JsonObject
            val data = (obj["invalidationContinuationData"] as? JsonObject)
                ?: (obj["timedContinuationData"] as? JsonObject)
                ?: (obj["reloadContinuationData"] as? JsonObject)
                ?: replayObj
                ?: continue
            val token = data["continuation"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            val timeoutMs = data["timeoutMs"]?.jsonPrimitive?.intOrNull?.toLong() ?: 3_000L
            if (token != null) {
                return Triple(token, timeoutMs.coerceIn(1_500L, 15_000L), replayObj != null)
            }
        }
        return Triple(null, 3_000L, false)
    }

    private fun extractLiveChatSendParams(actionPanel: JsonObject?): String? {
        val sendButton = (actionPanel?.get("liveChatMessageInputRenderer") as? JsonObject)
            ?.get("sendButton") as? JsonObject
        val serviceEndpoint = (sendButton?.get("buttonRenderer") as? JsonObject)
            ?.get("serviceEndpoint") as? JsonObject
        return (serviceEndpoint?.get("sendLiveChatMessageEndpoint") as? JsonObject)
            ?.get("params")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
    }

    private fun parseLiveChatActions(
        action: JsonObject?,
        videoOffsetTimeMs: Long? = null,
    ): List<LiveChatMessage> {
        if (action == null) return emptyList()

        // Premieres and archived live chats wrap messages inside replayChatItemAction.
        val replayAction = action["replayChatItemAction"] as? JsonObject
        if (replayAction != null) {
            val offsetMs = replayAction["videoOffsetTimeMsec"]?.jsonPrimitive?.contentOrNull?.toLongOrNull()
                ?: videoOffsetTimeMs
            return (replayAction["actions"] as? JsonArray)
                .orEmpty()
                .flatMap { nested -> parseLiveChatActions(nested as? JsonObject, offsetMs) }
        }

        val item = ((action["addChatItemAction"] as? JsonObject)?.get("item") as? JsonObject)
            ?: return emptyList()

        return listOfNotNull(parseLiveChatItem(item, videoOffsetTimeMs))
    }

    private fun parseLiveChatItem(
        item: JsonObject,
        videoOffsetTimeMs: Long? = null,
    ): LiveChatMessage? {
        val textRenderer = item["liveChatTextMessageRenderer"] as? JsonObject
        val paidRenderer = item["liveChatPaidMessageRenderer"] as? JsonObject
        val memberRenderer = item["liveChatMembershipItemRenderer"] as? JsonObject
        val renderer = textRenderer ?: paidRenderer ?: memberRenderer ?: return null

        val id = renderer["id"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return null
        val authorName = extractLiveChatText(renderer["authorName"]).ifBlank { "User" }
        val rawAvatarUrl = ((renderer["authorPhoto"] as? JsonObject)?.get("thumbnails") as? JsonArray)
            ?.lastOrNull()
            ?.let { it as? JsonObject }
            ?.get("url")?.jsonPrimitive?.contentOrNull
        val authorAvatarUrl = normalizeYouTubeAssetUrl(rawAvatarUrl)

        val (messageText, messageParts) = when {
            paidRenderer != null -> parseLiveChatMessageParts(paidRenderer["message"])
            memberRenderer != null -> {
                val (subText, subParts) = parseLiveChatMessageParts(memberRenderer["headerSubtext"])
                val (bodyText, bodyParts) = parseLiveChatMessageParts(memberRenderer["message"])
                val combinedText = listOf(subText, bodyText).filter { it.isNotBlank() }.joinToString(" · ")
                val combinedParts = buildList {
                    if (subParts.isNotEmpty()) addAll(subParts)
                    if (subParts.isNotEmpty() && bodyParts.isNotEmpty()) add(LiveChatPart.Text(" · "))
                    if (bodyParts.isNotEmpty()) addAll(bodyParts)
                }
                combinedText to combinedParts
            }
            else -> parseLiveChatMessageParts(renderer["message"])
        }
        val superChatAmount = paidRenderer?.get("purchaseAmountText")
            ?.let { extractLiveChatText(it) }
            ?.takeIf { it.isNotBlank() }

        if (messageText.isBlank() && messageParts.isEmpty() && superChatAmount.isNullOrBlank()) return null

        val timestampText = extractLiveChatText(renderer["timestampText"]).takeIf { it.isNotBlank() }

        var isAuthor = false
        var isModerator = false
        var isMember = false
        (renderer["authorBadges"] as? JsonArray).orEmpty().forEach { badge ->
            val badgeRenderer = (badge as? JsonObject)?.get("liveChatAuthorBadgeRenderer") as? JsonObject
            val iconType = (badgeRenderer?.get("icon") as? JsonObject)?.get("iconType")?.jsonPrimitive?.contentOrNull
            val tooltip = badgeRenderer?.get("tooltip")?.jsonPrimitive?.contentOrNull.orEmpty()
            when {
                iconType == "OWNER" || tooltip.contains("owner", ignoreCase = true) -> isAuthor = true
                iconType == "MODERATOR" || tooltip.contains("moderator", ignoreCase = true) -> isModerator = true
                badgeRenderer?.containsKey("customThumbnail") == true || tooltip.contains("member", ignoreCase = true) -> isMember = true
            }
        }

        val resolvedOffsetMs = videoOffsetTimeMs?.takeIf { it >= 0L }
        return LiveChatMessage(
            id = id,
            authorName = authorName,
            authorAvatarUrl = authorAvatarUrl,
            messageText = messageText,
            messageParts = messageParts,
            timestampText = timestampText,
            videoOffsetTimeMs = resolvedOffsetMs,
            isAuthor = isAuthor,
            isModerator = isModerator,
            isMember = isMember,
            isSuperChat = paidRenderer != null,
            superChatAmount = superChatAmount,
        )
    }

    private fun normalizeYouTubeAssetUrl(raw: String?): String? {
        val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return if (trimmed.startsWith("//")) "https:$trimmed" else trimmed
    }

    private val ASCII_EMOJI_ID_REGEX = Regex("""^[A-Za-z0-9_:\-/]+$""")

    private fun parseLiveChatMessageParts(element: JsonElement?): Pair<String, List<LiveChatPart>> {
        val obj = element as? JsonObject ?: return "" to emptyList()
        obj["simpleText"]?.jsonPrimitive?.contentOrNull?.let { simple ->
            return simple to if (simple.isNotEmpty()) listOf(LiveChatPart.Text(simple)) else emptyList()
        }
        val runs = obj["runs"] as? JsonArray ?: return "" to emptyList()
        val parts = mutableListOf<LiveChatPart>()
        val textBuilder = StringBuilder()
        val pendingText = StringBuilder()

        fun flushText() {
            if (pendingText.isNotEmpty()) {
                parts.add(LiveChatPart.Text(pendingText.toString()))
                pendingText.clear()
            }
        }

        for (runEl in runs) {
            val runObj = runEl as? JsonObject ?: continue
            val text = runObj["text"]?.jsonPrimitive?.contentOrNull
            if (!text.isNullOrEmpty()) {
                pendingText.append(text)
                textBuilder.append(text)
            } else {
                val emojiObj = runObj["emoji"] as? JsonObject ?: continue
                val isCustom = emojiObj["isCustomEmoji"]?.jsonPrimitive?.contentOrNull == "true"
                val emojiId = emojiObj["emojiId"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val shortcut = (emojiObj["shortcuts"] as? JsonArray)
                    ?.firstOrNull()?.jsonPrimitive?.contentOrNull
                    .orEmpty()
                val imageUrl = normalizeYouTubeAssetUrl(
                    ((emojiObj["image"] as? JsonObject)?.get("thumbnails") as? JsonArray)
                        ?.lastOrNull()
                        ?.let { it as? JsonObject }
                        ?.get("url")?.jsonPrimitive?.contentOrNull
                )

                val isUnicodeEmoji = !isCustom && emojiId.isNotBlank() && !ASCII_EMOJI_ID_REGEX.matches(emojiId)
                when {
                    isUnicodeEmoji -> {
                        pendingText.append(emojiId)
                        textBuilder.append(emojiId)
                    }
                    imageUrl != null -> {
                        flushText()
                        parts.add(LiveChatPart.Emoji(imageUrl = imageUrl, fallback = shortcut.ifBlank { emojiId }))
                        if (shortcut.isNotBlank()) {
                            textBuilder.append(shortcut)
                        }
                    }
                    shortcut.isNotBlank() -> {
                        pendingText.append(shortcut)
                        textBuilder.append(shortcut)
                    }
                }
            }
        }
        flushText()
        return textBuilder.toString().trim() to parts
    }

    private fun extractLiveChatText(element: JsonElement?): String {
        return parseLiveChatMessageParts(element).first
    }
}

internal class UploadProgressInputStream(
    input: InputStream,
    private val contentLength: Long,
    private val onProgress: (Float) -> Unit,
) : FilterInputStream(input) {
    private var bytesRead = 0L

    override fun read(): Int =
        super.read().also { value -> if (value >= 0) reportBytesRead(1) }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
        super.read(buffer, offset, length).also { count -> if (count > 0) reportBytesRead(count) }

    private fun reportBytesRead(count: Int) {
        bytesRead += count
        onProgress((bytesRead.toFloat() / contentLength).coerceAtMost(1f))
    }
}