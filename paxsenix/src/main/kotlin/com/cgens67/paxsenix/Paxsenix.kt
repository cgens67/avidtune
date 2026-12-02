package com.cgens67.paxsenix

import android.content.Context
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.ServerResponseException
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.headers
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.decodeFromJsonElement
import org.w3c.dom.Element
import org.w3c.dom.Node
import timber.log.Timber
import java.io.StringReader
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.abs

object Paxsenix {
    private const val TAG = "Paxsenix"
    private const val BASE_URL = "https://lyrics.paxsenix.org"
    private const val APPLE_MUSIC_BASE = "https://beta.music.apple.com"
    private const val APPLE_MUSIC_API = "https://amp-api.music.apple.com/v1/catalog/us/search"

    @Volatile
    private var appVersion: String = "Unknown"

    private var cachedToken: String? = null
    private val tokenMutex = Mutex()

    private class PaxsenixServiceBusyException(message: String) : Exception(message)

    private val json = Json {
        isLenient = true
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    private val client by lazy {
        HttpClient(OkHttp) {
            install(HttpTimeout) {
                requestTimeoutMillis = 8000
                connectTimeoutMillis = 5000
                socketTimeoutMillis = 8000
            }
            install(ContentNegotiation) {
                json(json)
            }
            defaultRequest {
                url(BASE_URL)
                header("User-Agent", "AvidTune/$appVersion")
            }
            expectSuccess = true
        }
    }

    fun init(context: Context) {
        if (appVersion != "Unknown") return
        appVersion = try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "Unknown"
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Failed to get app version")
            "Unknown"
        }
    }

    suspend fun getLyrics(
        title: String,
        artist: String,
        duration: Int,
        album: String? = null,
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val cleanedTitle = cleanTitle(title)
            val cleanedArtist = cleanArtist(artist)
            val cleanedAlbum = album?.let { cleanTitle(it) }

            val searchResults = trySearch(cleanedTitle, cleanedArtist)
            if (searchResults.isEmpty()) {
                throw IllegalStateException("No search results found on Paxsenix")
            }

            val scoredResults = scoreAndFilterResults(
                results = searchResults,
                targetTitle = cleanedTitle,
                targetArtist = cleanedArtist,
                targetAlbum = cleanedAlbum,
                duration = duration,
                originalTitle = title,
            )

            if (scoredResults.isEmpty()) {
                throw IllegalStateException("No suitable match found after scoring")
            }

            var bestLyrics: String? = null
            var bestQuality = 0
            var serviceBusyError: PaxsenixServiceBusyException? = null

            for (result in scoredResults.take(5)) {
                val lyrics = try {
                    fetchLyrics(result.id)
                } catch (busy: PaxsenixServiceBusyException) {
                    serviceBusyError = busy
                    Timber.tag(TAG).w("Aborting remaining Paxsenix candidates: ${busy.message}")
                    break
                }
                if (lyrics != null && lyrics.isNotBlank()) {
                    val quality = getQuality(lyrics)
                    if (quality > bestQuality) {
                        bestQuality = quality
                        bestLyrics = lyrics
                    }
                    if (quality == 3) {
                        break
                    }
                }
            }

            if (bestLyrics != null && bestLyrics.isNotBlank()) {
                Result.success(bestLyrics)
            } else if (serviceBusyError != null) {
                Result.failure(serviceBusyError)
            } else {
                Result.failure(IllegalStateException("Lyrics unavailable from Paxsenix"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    suspend fun getAllLyrics(
        title: String,
        artist: String,
        duration: Int,
        album: String? = null,
        callback: (String) -> Unit,
    ) = withContext(Dispatchers.IO) {
        try {
            val cleanedTitle = cleanTitle(title)
            val cleanedArtist = cleanArtist(artist)
            val cleanedAlbum = album?.let { cleanTitle(it) }

            val searchResults = trySearch(cleanedTitle, cleanedArtist)
            if (searchResults.isEmpty()) return@withContext

            val scoredResults = scoreAndFilterResults(
                results = searchResults,
                targetTitle = cleanedTitle,
                targetArtist = cleanedArtist,
                targetAlbum = cleanedAlbum,
                duration = duration,
                originalTitle = title,
            )

            val allLyricsWithQuality = mutableListOf<Pair<String, Int>>()

            for (result in scoredResults.take(5)) {
                val lyrics = try {
                    fetchLyrics(result.id)
                } catch (busy: PaxsenixServiceBusyException) {
                    Timber.tag(TAG).w("Stopping getAllLyrics candidates: ${busy.message}")
                    break
                }
                if (lyrics != null && lyrics.isNotBlank()) {
                    val quality = getQuality(lyrics)
                    allLyricsWithQuality.add(lyrics to quality)
                }
            }

            allLyricsWithQuality.sortedByDescending { it.second }.forEach { (lyrics, _) ->
                callback(lyrics)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error in getAllLyrics")
        }
    }

    private suspend fun getToken(): String {
        return tokenMutex.withLock {
            cachedToken?.let { return it }

            val html = client.get(APPLE_MUSIC_BASE).bodyAsText()
            val indexJsRegex = Regex("""/assets/index~[^/]+\.js""")
            val indexJsPath = indexJsRegex.find(html)?.value
                ?: throw IllegalStateException("index.js not found on Apple Music")

            val jsContent = client.get("$APPLE_MUSIC_BASE$indexJsPath").bodyAsText()
            val tokenRegex = Regex("""eyJ[a-zA-Z0-9._-]+""")
            val token = tokenRegex.find(jsContent)?.value
                ?: throw IllegalStateException("Token not found in Apple Music index.js")

            cachedToken = token
            token
        }
    }

    private fun clearToken() {
        cachedToken = null
    }

    private suspend fun searchAppleMusic(query: String): List<PaxsenixSearchResult> {
        var token = getToken()

        val response: PaxsenixAppleMusicSearchResponse = try {
            client.get(APPLE_MUSIC_API) {
                parameter("term", query)
                parameter("types", "songs")
                parameter("limit", 25)
                parameter("l", "en-US")
                parameter("platform", "web")
                parameter("format[resources]", "map")
                parameter("include[songs]", "artists")
                parameter("extend", "artistUrl")
                headers {
                    header("Authorization", "Bearer $token")
                    header("x-apple-renewal", "true")
                    header("Origin", "https://music.apple.com")
                    header("Referer", "https://music.apple.com/")
                    header(
                        "User-Agent",
                        "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:95.0) Gecko/20100101 Firefox/95.0",
                    )
                }
            }.body()
        } catch (e: ClientRequestException) {
            if (e.response.status == HttpStatusCode.Unauthorized) {
                clearToken()
                token = getToken()
                client.get(APPLE_MUSIC_API) {
                    parameter("term", query)
                    parameter("types", "songs")
                    parameter("limit", 25)
                    parameter("l", "en-US")
                    parameter("platform", "web")
                    parameter("format[resources]", "map")
                    parameter("include[songs]", "artists")
                    parameter("extend", "artistUrl")
                    headers {
                        header("Authorization", "Bearer $token")
                        header("x-apple-renewal", "true")
                        header("Origin", "https://music.apple.com")
                        header("Referer", "https://music.apple.com/")
                        header(
                            "User-Agent",
                            "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:95.0) Gecko/20100101 Firefox/95.0",
                        )
                    }
                }.body()
            } else {
                throw e
            }
        }

        val songDetailsMap = response.resources?.songs ?: emptyMap()
        val songsData = response.results.songs?.data ?: emptyList()

        return songsData.mapNotNull { data ->
            val detail = songDetailsMap[data.id] ?: return@mapNotNull null
            val attr = detail.attributes
            PaxsenixSearchResult(
                id = data.id,
                songName = attr.name,
                trackName = attr.name,
                artistName = attr.artistName,
                albumName = attr.albumName,
                duration = attr.durationInMillis?.div(1000)?.toInt(),
                artwork = attr.artwork?.url,
            )
        }
    }

    private suspend fun trySearch(
        cleanedTitle: String,
        cleanedArtist: String,
    ): List<PaxsenixSearchResult> {
        val queries = mutableListOf<String>()

        if (cleanedTitle.isNotBlank() && cleanedArtist.isNotBlank()) {
            queries.add("$cleanedTitle $cleanedArtist")
        }

        val noParenTitle = cleanedTitle.replace(Regex("""\s*\(.*?\)"""), "").trim()
        if (noParenTitle.isNotBlank() && noParenTitle != cleanedTitle && cleanedArtist.isNotBlank()) {
            queries.add("$noParenTitle $cleanedArtist")
        }

        val firstArtist = cleanedArtist.split(",", "&", "feat.", "ft.", "and", ignoreCase = true)
            .firstOrNull()?.trim() ?: cleanedArtist
        if (firstArtist.isNotBlank() && firstArtist != cleanedArtist && cleanedTitle.isNotBlank()) {
            queries.add("$cleanedTitle $firstArtist")
        }

        val simplifiedTitle = cleanTitle(noParenTitle, aggressive = true)
        if (simplifiedTitle.isNotBlank() && simplifiedTitle != cleanedTitle && firstArtist.isNotBlank()) {
            queries.add("$simplifiedTitle $firstArtist")
        }

        if (cleanedTitle.isNotBlank()) {
            queries.add(cleanedTitle)
        }

        if (cleanedTitle.contains(":") || cleanedTitle.contains("-")) {
            val mainPart = cleanedTitle.split(":", "-").firstOrNull()?.trim()
            if (!mainPart.isNullOrBlank() && mainPart.length > 2) {
                queries.add(if (firstArtist.isNotBlank()) "$mainPart $firstArtist" else mainPart)
            }
        }

        for (query in queries.distinct()) {
            val results = searchSongs(query)
            if (results.isNotEmpty()) {
                return results
            }
        }

        return emptyList()
    }

    private suspend fun searchSongs(query: String): List<PaxsenixSearchResult> {
        return try {
            searchAppleMusic(query)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.tag(TAG).w(e, "Apple Music search failed for query '$query'")
            emptyList()
        }
    }

    private fun scoreAndFilterResults(
        results: List<PaxsenixSearchResult>,
        targetTitle: String,
        targetArtist: String,
        targetAlbum: String?,
        duration: Int,
        originalTitle: String,
    ): List<PaxsenixSearchResult> {
        val durationMs = duration * 1000L
        val targetLower = targetTitle.lowercase().trim()
        val artistLower = targetArtist.lowercase().trim()
        val albumLower = targetAlbum?.lowercase()?.trim()

        val wantRemix = listOf("remix", "mix", "edit", "vip", "rework").any {
            originalTitle.contains(it, ignoreCase = true)
        }
        val wantLive = listOf("live", "concert", "session", "unplugged", "acoustic").any {
            originalTitle.contains(it, ignoreCase = true)
        }
        val wantInstrumental = listOf("instrumental", "karaoke", "backing track", "minus one").any {
            originalTitle.contains(it, ignoreCase = true)
        }

        return results.map { result ->
            var score = 0
            val rTitle = result.displayName.lowercase().trim()
            val rArtist = result.displayArtist.lowercase().trim()
            val rAlbum = result.albumName?.lowercase()?.trim() ?: ""

            val cleanRTitle = cleanTitle(result.displayName).lowercase().trim()

            when {
                cleanRTitle == targetLower -> score += 100
                rTitle == targetLower -> score += 95
                cleanRTitle.contains(targetLower) || targetLower.contains(cleanRTitle) -> score += 60
                else -> {
                    val words1 = targetLower.split(Regex("\\s+")).filter { it.length > 2 }.toSet()
                    val words2 = cleanRTitle.split(Regex("\\s+")).filter { it.length > 2 }.toSet()
                    if (words1.isNotEmpty() && words2.isNotEmpty()) {
                        val overlap = words1.intersect(words2).size.toDouble() / maxOf(words1.size, words2.size)
                        score += (overlap * 50).toInt()
                    }
                }
            }

            if (rArtist.isNotEmpty() && artistLower.isNotEmpty()) {
                when {
                    rArtist == artistLower -> score += 80
                    rArtist.contains(artistLower) || artistLower.contains(rArtist) -> score += 60
                    else -> {
                        val artistWords1 = artistLower.split(Regex("[,&\\s]+")).filter { it.length > 1 }.toSet()
                        val artistWords2 = rArtist.split(Regex("[,&\\s]+")).filter { it.length > 1 }.toSet()
                        val overlap = artistWords1.intersect(artistWords2).size
                        if (overlap > 0) score += overlap * 25
                    }
                }
            }

            if (!wantRemix && listOf("remix", "mix", "edit", "vip", "rework").any { rTitle.contains(it) }) {
                score -= 100
            }
            if (!wantLive && listOf("live", "concert", "session", "unplugged", "acoustic").any { rTitle.contains(it) }) {
                score -= 80
            }
            if (!wantInstrumental && listOf("instrumental", "karaoke", "backing track", "minus one").any { rTitle.contains(it) }) {
                score -= 120
            }

            if (duration > 0 && result.duration != null && result.duration > 0) {
                val resultDurationMs = result.duration.toLong() * 1000L
                val diff = abs(resultDurationMs - durationMs)
                when {
                    diff < 2000L -> score += 100
                    diff < 5000L -> score += 50
                    diff < 15000L -> score += 10
                    else -> score -= 50
                }
            }

            if (!albumLower.isNullOrBlank() && rAlbum.isNotEmpty()) {
                if (rAlbum == albumLower || rAlbum.contains(albumLower) || albumLower.contains(rAlbum)) {
                    score += 40
                }
            }

            result to score
        }.filter { it.second > 0 }
            .sortedByDescending { it.second }
            .map { it.first }
    }

    private suspend fun fetchLyricsResponse(trackId: String): PaxsenixLyricsResponse {
        var attempt = 0
        while (true) {
            try {
                return client.get("$BASE_URL/apple-music/lyrics") {
                    parameter("id", trackId)
                    parameter("ttml", "true")
                }.body()
            } catch (e: CancellationException) {
                throw e
            } catch (e: ServerResponseException) {
                val status = e.response.status
                if (status == HttpStatusCode.ServiceUnavailable && attempt == 0) {
                    attempt++
                    delay(350L)
                    continue
                }
                if (status == HttpStatusCode.ServiceUnavailable) {
                    throw PaxsenixServiceBusyException("HTTP 503 Service Unavailable for trackId=$trackId")
                }
                throw e
            } catch (e: ClientRequestException) {
                val status = e.response.status
                if (status == HttpStatusCode.TooManyRequests && attempt == 0) {
                    attempt++
                    delay(350L)
                    continue
                }
                if (status == HttpStatusCode.TooManyRequests) {
                    throw PaxsenixServiceBusyException("HTTP 429 Too Many Requests for trackId=$trackId")
                }
                throw e
            }
        }
    }

    private suspend fun fetchLyrics(trackId: String): String? {
        return try {
            val response = fetchLyricsResponse(trackId)

            if (!response.ttmlContent.isNullOrBlank()) {
                val converted = convertTTMLToAppFormat(response.ttmlContent)
                if (converted.isNotBlank()) return converted
            }

            when (val contentElement = response.content) {
                is JsonPrimitive -> {
                    if (contentElement.isString) {
                        val contentStr = contentElement.content.trim()
                        if (contentStr.isNotBlank()) {
                            if (contentStr.startsWith("<tt", ignoreCase = true) || contentStr.contains("</tt>", ignoreCase = true)) {
                                val converted = convertTTMLToAppFormat(contentStr)
                                if (converted.isNotBlank()) return converted
                            } else {
                                return contentStr
                            }
                        }
                    }
                }
                is JsonArray -> {
                    val items = runCatching {
                        json.decodeFromJsonElement<List<PaxsenixLyricsContent>>(contentElement)
                    }.getOrElse { decodeErr ->
                        Timber.tag(TAG).w(decodeErr, "Failed to decode Paxsenix content array for trackId=$trackId")
                        emptyList()
                    }
                    if (items.isNotEmpty()) {
                        val converted = convertContentToAppFormat(response.type, items)
                        if (converted.isNotBlank()) return converted
                    }
                }
                else -> Unit
            }

            if (!response.elrcMultiPerson.isNullOrBlank()) return response.elrcMultiPerson
            if (!response.elrc.isNullOrBlank()) return response.elrc
            if (!response.plain.isNullOrBlank()) return response.plain

            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: PaxsenixServiceBusyException) {
            throw e
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Failed to fetch lyrics for trackId=$trackId")
            null
        }
    }

    private fun getQuality(lrc: String): Int {
        if (lrc.isBlank()) return 0
        if (lrc.contains("<") && lrc.contains(">") && lrc.contains("|")) return 3
        if (lrc.contains(Regex("""\[\d\d:\d\d\.\d{2,3}]"""))) return 2
        return 1
    }

    private fun convertTTMLToAppFormat(ttml: String): String {
        return try {
            PaxsenixTTMLParser.parse(ttml)
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "TTML conversion failed: ${e.message}")
            ""
        }
    }

    private fun convertContentToAppFormat(
        type: String?,
        content: List<PaxsenixLyricsContent>,
    ): String {
        val isSyllable = type == "Syllable"
        val sb = StringBuilder()

        content.forEach { line ->
            val words = line.text
            if (words.isEmpty()) return@forEach

            val timeMs = line.timestamp
            val minutes = timeMs / 1000 / 60
            val seconds = (timeMs / 1000) % 60
            val centiseconds = (timeMs % 1000) / 10

            val lineText = buildString {
                words.forEachIndexed { index, word ->
                    append(word.text)
                    if (!word.part && index < words.size - 1) append(" ")
                }
            }.trim()

            if (lineText.isBlank()) return@forEach

            val agentTag = when {
                line.background -> "{bg}"
                line.oppositeTurn -> "{agent:v2}"
                else -> "{agent:v1}"
            }

            sb.appendLine(String.format(Locale.US, "[%02d:%02d.%02d]%s%s", minutes, seconds, centiseconds, agentTag, lineText))

            if (isSyllable) {
                val wordsData = words.joinToString("|") { word ->
                    val startSec = word.timestamp / 1000.0
                    val endMs = if (word.endtime > word.timestamp) word.endtime else word.timestamp + 1000
                    val endSec = endMs / 1000.0
                    "${word.text.replace("|", "")}:$startSec:$endSec"
                }
                if (wordsData.isNotBlank()) {
                    sb.appendLine("<$wordsData>")
                }
            }
        }

        return sb.toString().trim()
    }

    private fun cleanTitle(title: String, aggressive: Boolean = false): String {
        var cleaned = title.trim()

        val patterns = listOf(
            Regex("""\s*\(.*?(official|video|audio|lyrics|lyric|visualizer|hd|hq|4k|remaster|remix|live|acoustic|version|edit|extended|radio|clean|explicit).*?\)""", RegexOption.IGNORE_CASE),
            Regex("""\s*\[.*?(official|video|audio|lyrics|lyric|visualizer|hd|hq|4k|remaster|remix|live|acoustic|version|edit|extended|radio|clean|explicit).*?]""", RegexOption.IGNORE_CASE),
            Regex("""\s*【.*?】"""),
            Regex("""\s*\|.*$"""),
            Regex("""\s*-\s*(official|video|audio|lyrics|lyric|visualizer).*$""", RegexOption.IGNORE_CASE),
            Regex("""\s*\(feat\..*?\)""", RegexOption.IGNORE_CASE),
            Regex("""\s*\(ft\..*?\)""", RegexOption.IGNORE_CASE),
            Regex("""\s*\(with\s+.*?\)""", RegexOption.IGNORE_CASE),
            Regex("""\s*\[feat\..*?]""", RegexOption.IGNORE_CASE),
            Regex("""\s*\[ft\..*?]""", RegexOption.IGNORE_CASE),
            Regex("""\s*feat\..*$""", RegexOption.IGNORE_CASE),
            Regex("""\s*ft\..*$""", RegexOption.IGNORE_CASE),
            Regex("""\s*\([^)]*\d{4}[^)]*\)""", RegexOption.IGNORE_CASE),
        )

        patterns.forEach { cleaned = cleaned.replace(it, "") }

        if (aggressive) {
            cleaned = cleaned.replace(Regex("""\s*\(.*?\)"""), "")
            cleaned = cleaned.replace(Regex("""\s*\[.*?]"""), "")
        }

        return cleaned.trim()
    }

    private fun cleanArtist(artist: String): String {
        var cleaned = artist.trim()
        val separators = listOf(" & ", " and ", ", ", " x ", " X ", " feat. ", " feat ", " ft. ", " ft ", " featuring ", " with ")
        for (sep in separators) {
            if (cleaned.contains(sep, ignoreCase = true)) {
                cleaned = cleaned.split(sep, ignoreCase = true, limit = 2)[0]
                break
            }
        }
        return cleaned.trim()
    }

    @Serializable
    private data class PaxsenixAppleMusicSearchResponse(
        val results: PaxsenixAppleMusicResults,
        val resources: PaxsenixAppleMusicResources? = null,
    )

    @Serializable
    private data class PaxsenixAppleMusicResults(
        val songs: PaxsenixAppleMusicSongsResult? = null,
    )

    @Serializable
    private data class PaxsenixAppleMusicSongsResult(
        val data: List<PaxsenixAppleMusicSongData> = emptyList(),
    )

    @Serializable
    private data class PaxsenixAppleMusicSongData(
        val id: String,
        val type: String,
    )

    @Serializable
    private data class PaxsenixAppleMusicResources(
        val songs: Map<String, PaxsenixAppleMusicSongDetail>? = null,
    )

    @Serializable
    private data class PaxsenixAppleMusicSongDetail(
        val attributes: PaxsenixAppleMusicSongAttributes,
    )

    @Serializable
    private data class PaxsenixAppleMusicSongAttributes(
        val name: String,
        val artistName: String,
        val albumName: String? = null,
        val artwork: PaxsenixAppleMusicArtwork? = null,
        val url: String? = null,
        val durationInMillis: Long? = null,
    )

    @Serializable
    private data class PaxsenixAppleMusicArtwork(
        val url: String,
    )

    @Serializable
    private data class PaxsenixSearchResult(
        val id: String,
        val songName: String? = null,
        val trackName: String? = null,
        val artistName: String? = null,
        val albumName: String? = null,
        val duration: Int? = null,
        val artwork: String? = null,
    ) {
        val displayName: String get() = trackName ?: songName ?: ""
        val displayArtist: String get() = artistName ?: ""
    }

    @Serializable
    private data class PaxsenixLyricsResponse(
        val type: String? = null,
        val metadata: PaxsenixLyricsMetadata? = null,
        val content: JsonElement? = null,
        val elrc: String? = null,
        val elrcMultiPerson: String? = null,
        val ttmlContent: String? = null,
        val plain: String? = null,
    )

    @Serializable
    private data class PaxsenixLyricsMetadata(
        val songwriters: List<String> = emptyList(),
    )

    @Serializable
    private data class PaxsenixLyricsContent(
        val timestamp: Long = 0L,
        val endtime: Long = 0L,
        val duration: Long = 0L,
        val structure: String? = null,
        val text: List<PaxsenixLyricText> = emptyList(),
        val background: Boolean = false,
        val backgroundText: List<PaxsenixLyricText> = emptyList(),
        val oppositeTurn: Boolean = false,
    )

    @Serializable
    private data class PaxsenixLyricText(
        val text: String = "",
        val timestamp: Long = 0L,
        val endtime: Long = 0L,
        val duration: Long = 0L,
        val part: Boolean = false,
    )

    private object PaxsenixTTMLParser {
        private data class WordData(
            val text: String,
            val startTimeSec: Double,
            val endTimeSec: Double,
        )

        fun parse(ttml: String): String {
            val factory = DocumentBuilderFactory.newInstance()
            factory.isNamespaceAware = true
            try { factory.setFeature("http://xml.org/sax/features/external-general-entities", false) } catch (_: Exception) {}
            try { factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false) } catch (_: Exception) {}
            try { factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false) } catch (_: Exception) {}
            try { factory.isExpandEntityReferences = false } catch (_: Exception) {}
            val builder = factory.newDocumentBuilder()
            val doc = builder.parse(org.xml.sax.InputSource(StringReader(ttml)))
            val root = doc.documentElement

            val sb = StringBuilder()
            val bodyElements = root.getElementsByTagName("body")
            if (bodyElements.length == 0) return ""
            val body = bodyElements.item(0) as Element

            val pElements = body.getElementsByTagName("p")
            for (i in 0 until pElements.length) {
                val p = pElements.item(i) as Element
                val beginAttr = p.getAttribute("begin")
                if (beginAttr.isBlank()) continue

                val startTimeSec = parseTimestampToSec(beginAttr)
                val formattedLineTime = formatTimestamp(startTimeSec)

                val agentAttr = p.getAttributeNS("http://www.w3.org/ns/ttml#metadata", "agent")
                    .ifBlank { p.getAttribute("ttm:agent") }
                val roleAttr = p.getAttributeNS("http://www.w3.org/ns/ttml#metadata", "role")
                    .ifBlank { p.getAttribute("ttm:role") }

                val isBackgroundP = roleAttr == "x-bg"

                val mainWords = mutableListOf<WordData>()
                val bgWords = mutableListOf<WordData>()
                val mainTextSb = StringBuilder()
                val bgTextSb = StringBuilder()

                val childNodes = p.childNodes
                for (j in 0 until childNodes.length) {
                    val node = childNodes.item(j)
                    if (node.nodeType == Node.ELEMENT_NODE && node.nodeName == "span") {
                        val span = node as Element
                        val spanRole = span.getAttributeNS("http://www.w3.org/ns/ttml#metadata", "role")
                            .ifBlank { span.getAttribute("ttm:role") }

                        if (spanRole == "x-bg") {
                            processSpan(span, bgWords, bgTextSb)
                        } else {
                            processSpan(span, mainWords, mainTextSb)
                        }
                    } else if (node.nodeType == Node.TEXT_NODE) {
                        val text = node.textContent
                        if (!text.isNullOrBlank()) {
                            if (mainTextSb.isNotEmpty() && !mainTextSb.endsWith(" ")) mainTextSb.append(" ")
                            mainTextSb.append(text.trim())
                        }
                    }
                }

                val finalMainText = mainTextSb.toString().trim()
                if (finalMainText.isNotEmpty()) {
                    val tag = when {
                        isBackgroundP -> "{bg}"
                        agentAttr.isNotBlank() -> "{agent:$agentAttr}"
                        else -> "{agent:v1}"
                    }
                    sb.appendLine("$formattedLineTime$tag$finalMainText")
                    if (mainWords.isNotEmpty()) {
                        val wordsLine = mainWords.joinToString("|") {
                            "${it.text.replace("|", "")}:${it.startTimeSec}:${it.endTimeSec}"
                        }
                        sb.appendLine("<$wordsLine>")
                    }
                }

                val finalBgText = bgTextSb.toString().trim()
                if (finalBgText.isNotEmpty()) {
                    val bgStartSec = bgWords.firstOrNull()?.startTimeSec ?: startTimeSec
                    val bgTime = formatTimestamp(bgStartSec)
                    sb.appendLine("$bgTime{bg}$finalBgText")
                    if (bgWords.isNotEmpty()) {
                        val wordsLine = bgWords.joinToString("|") {
                            "${it.text.replace("|", "")}:${it.startTimeSec}:${it.endTimeSec}"
                        }
                        sb.appendLine("<$wordsLine>")
                    }
                }
            }
            return sb.toString().trim()
        }

        private fun processSpan(span: Element, wordList: MutableList<WordData>, textSb: StringBuilder) {
            val childSpans = span.getElementsByTagName("span")
            if (childSpans.length > 0) {
                for (k in 0 until childSpans.length) {
                    val child = childSpans.item(k) as Element
                    extractWord(child, wordList, textSb)
                }
            } else {
                extractWord(span, wordList, textSb)
            }
        }

        private fun extractWord(span: Element, wordList: MutableList<WordData>, textSb: StringBuilder) {
            val text = span.textContent?.trim() ?: return
            if (text.isEmpty()) return

            val beginAttr = span.getAttribute("begin")
            val endAttr = span.getAttribute("end")

            if (textSb.isNotEmpty() && !textSb.endsWith(" ")) {
                textSb.append(" ")
            }
            textSb.append(text)

            if (beginAttr.isNotBlank() && endAttr.isNotBlank()) {
                val startSec = parseTimestampToSec(beginAttr)
                val endSec = parseTimestampToSec(endAttr)
                wordList.add(WordData(text, startSec, endSec))
            }
        }

        private fun parseTimestampToSec(timestamp: String): Double {
            val clean = timestamp.trim().replace("s", "")
            val parts = clean.split(":")
            return try {
                when (parts.size) {
                    3 -> {
                        val h = parts[0].toDouble()
                        val m = parts[1].toDouble()
                        val s = parts[2].toDouble()
                        h * 3600.0 + m * 60.0 + s
                    }
                    2 -> {
                        val m = parts[0].toDouble()
                        val s = parts[1].toDouble()
                        m * 60.0 + s
                    }
                    1 -> parts[0].toDouble()
                    else -> 0.0
                }
            } catch (_: Exception) {
                0.0
            }
        }

        private fun formatTimestamp(seconds: Double): String {
            val totalMs = (seconds * 1000).toLong()
            val m = totalMs / 1000 / 60
            val s = (totalMs / 1000) % 60
            val cs = (totalMs % 1000) / 10
            return String.format(Locale.US, "[%02d:%02d.%02d]", m, s, cs)
        }
    }
}