package com.cgens67.avidtune.motionartwork.apple

import android.util.Base64
import com.cgens67.avidtune.motionartwork.Motionartwork
import com.cgens67.avidtune.motionartwork.normalizeForComparison
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.KotlinxSerializationConverter
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import timber.log.Timber
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

private object AppleMotionartworkLogger {
    private const val TAG = "AppleMusicMotionartwork"
    fun d(msg: String) = Timber.tag(TAG).d(msg)
    fun w(msg: String) = Timber.tag(TAG).w(msg)
    fun e(t: Throwable, msg: String) = Timber.tag(TAG).e(t, msg)
}

/**
 * Fetches Apple Music album motion artwork (HLS canvas) using strictly the
 * `motionSquareVideo1x1` variant from `editorialVideo`.
 *
 * Results are cached for 24 hours.
 */
object AppleMusicMotionartworkProvider {

    // Public read-only JWT used by the Apple Music web player for unauthenticated catalog reads.
    private const val APPLE_MUSIC_TOKEN =
        "eyJ0eXAiOiJKV1QiLCJhbGciOiJFUzI1NiIsImtpZCI6IldlYlBsYXlLaWQifQ" +
            ".eyJpc3MiOiJBTVBXZWJQbGF5IiwiaWF0IjoxNzgxMDMyODU1LCJleHAiOjE3ODQw" +
            "NTY4NTUsInJvb3RfaHR0cHNfb3JpZ2luIjpbImFwcGxlLmNvbSJdfQ" +
            ".fiMFcJWkfSlxKP9NVA0UW9CbItD1Rge0SISuepz203XcpU762OqdCpU9M-YkmtKkjRmaIWtjsfGgqZPrlMonpA"

    private const val AMP_BASE_URL = "https://amp-api.music.apple.com"
    private const val MOTION_VARIANT_KEY = "motionSquareVideo1x1"

    private var cachedToken: String? = null
    private var tokenExpiryMs: Long = 0L

    private suspend fun getOrFetchToken(): String {
        val now = System.currentTimeMillis()
        if (cachedToken != null && now < tokenExpiryMs - 60_000) {
            return cachedToken!!
        }

        AppleMotionartworkLogger.d("Fetching fresh developer token dynamically...")
        return try {
            val html = client.get("https://music.apple.com/us/browse") {
                header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
            }.bodyAsText()

            val scriptRegex = Regex("""/assets/index(?:-legacy)?[~-][a-zA-Z0-9_-]+\.js""")
            val scripts = scriptRegex.findAll(html).map { it.value }.distinct().toList()
            AppleMotionartworkLogger.d("Found script candidates in HTML: $scripts")

            var fetchedToken: String? = null
            for (scriptPath in scripts) {
                val scriptUrl = "https://music.apple.com$scriptPath"
                AppleMotionartworkLogger.d("Fetching script: $scriptUrl")
                val scriptText = client.get(scriptUrl) {
                    header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                }.bodyAsText()

                val tokenRegex = Regex("""ey[a-zA-Z0-9_-]+\.ey[a-zA-Z0-9_-]+\.[a-zA-Z0-9_-]+""")
                val tokens = tokenRegex.findAll(scriptText).map { it.value }
                for (token in tokens) {
                    try {
                        val body = token.split(".")[1]
                        val decodedBytes = Base64.decode(body, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
                        val decoded = String(decodedBytes, Charsets.UTF_8)
                        if (decoded.contains("iss") && decoded.contains("exp")) {
                            val expIndex = decoded.indexOf("\"exp\":")
                            if (expIndex != -1) {
                                val expValStr = decoded.substring(expIndex + 6).takeWhile { it.isDigit() }
                                val expSeconds = expValStr.toLongOrNull() ?: 0L
                                if (expSeconds * 1000 > now) {
                                    fetchedToken = token
                                    tokenExpiryMs = expSeconds * 1000
                                    AppleMotionartworkLogger.d("Successfully decoded and verified new token. Expires at: ${Date(tokenExpiryMs)}")
                                    break
                                }
                            }
                        }
                    } catch (_: Exception) {
                        // ignore decoding issues
                    }
                }
                if (fetchedToken != null) break
            }

            if (fetchedToken != null) {
                cachedToken = fetchedToken
                fetchedToken
            } else {
                AppleMotionartworkLogger.w("Could not locate any valid fresh token in script files. Using fallback token.")
                APPLE_MUSIC_TOKEN
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppleMotionartworkLogger.e(e, "Error occurred during dynamic token fetch. Using fallback token.")
            APPLE_MUSIC_TOKEN
        }
    }

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
    }

    private val client by lazy {
        HttpClient(OkHttp) {
            install(ContentNegotiation) {
                json(json)
                register(ContentType.Text.JavaScript, KotlinxSerializationConverter(json))
            }
            install(HttpTimeout) {
                connectTimeoutMillis = 15_000
                requestTimeoutMillis = 25_000
                socketTimeoutMillis = 25_000
            }
            expectSuccess = false
        }
    }

    private data class CacheEntry(
        val value: Motionartwork?,
        val expiresAtMs: Long,
    )

    private val cache = ConcurrentHashMap<String, CacheEntry>()
    private const val CACHE_TTL_MS = 1000L * 60 * 60 * 24 // 24 hours

    fun clearCache() {
        cache.clear()
    }

    suspend fun getByAlbumArtist(
        album: String,
        artist: String,
        storefront: String = "us",
    ): Motionartwork? {
        AppleMotionartworkLogger.d("getByAlbumArtist: album='$album', artist='$artist'")
        val key = cacheKey("sa", album, artist, storefront)
        cache[key]?.takeIf { it.expiresAtMs > System.currentTimeMillis() }?.let { return it.value }

        val result = searchAndFetchMotion(album, artist, album, storefront, "albums")
        cache[key] = CacheEntry(result, System.currentTimeMillis() + CACHE_TTL_MS)
        return result
    }

    suspend fun getBySongArtist(
        song: String,
        artist: String,
        album: String? = null,
        storefront: String = "us",
    ): Motionartwork? {
        val key = cacheKey("song", song, artist, album ?: "", storefront)
        cache[key]?.takeIf { it.expiresAtMs > System.currentTimeMillis() }?.let { return it.value }

        val result = searchAndFetchMotion(song, artist, album, storefront, "songs")
        cache[key] = CacheEntry(result, System.currentTimeMillis() + CACHE_TTL_MS)
        return result
    }

    suspend fun getByAlbumId(
        albumId: String,
        storefront: String = "us",
    ): Motionartwork? {
        val key = cacheKey("id", albumId, storefront)
        cache[key]?.takeIf { it.expiresAtMs > System.currentTimeMillis() }?.let { return it.value }

        val result = fetchMotionArtwork(albumId, storefront, null)
        cache[key] = CacheEntry(result, System.currentTimeMillis() + CACHE_TTL_MS)
        return result
    }

    private suspend fun searchAndFetchMotion(
        term: String,
        artist: String,
        album: String?,
        storefront: String,
        type: String, // "albums" or "songs"
    ): Motionartwork? {
        return runCatching {
            AppleMotionartworkLogger.d("searching for $type: $term (album: $album) in $storefront")
            var query = if (term.contains(artist, ignoreCase = true)) term else "$artist $term"
            if (!album.isNullOrBlank() && !query.contains(album, ignoreCase = true)) {
                query = "$query $album"
            }
            val url = "$AMP_BASE_URL/v1/catalog/$storefront/search"
            val response = client.get(url) {
                header("Authorization", "Bearer ${getOrFetchToken()}")
                header("Origin", "https://music.apple.com")
                header("Referer", "https://music.apple.com/")
                header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                parameter("term", query)
                parameter("types", type)
                parameter("limit", "10")
                parameter("extend", "editorialVideo")
                parameter("include", "albums")
            }
            if (response.status != HttpStatusCode.OK) {
                AppleMotionartworkLogger.w("search failed with status ${response.status}")
                return@runCatching null
            }

            val root = response.body<JsonObject>()
            val results = root["results"]?.jsonObject?.get(type)?.jsonObject?.get("data")?.jsonArray ?: return@runCatching null

            val scoredResults = results.mapNotNull { item ->
                val obj = item.jsonObject
                val attributes = obj["attributes"]?.jsonObject ?: return@mapNotNull null
                val resultArtistName = attributes["artistName"]?.jsonPrimitive?.contentOrNull ?: ""
                val resultName = attributes["name"]?.jsonPrimitive?.contentOrNull ?: ""
                val resultCollectionName = attributes["albumName"]?.jsonPrimitive?.contentOrNull
                    ?: attributes["collectionName"]?.jsonPrimitive?.contentOrNull
                    ?: ""

                // Never use playlist / set list animations as album canvas.
                val nameLower = resultName.lowercase(Locale.ROOT)
                val collectionLower = resultCollectionName.lowercase(Locale.ROOT)
                val isBlacklisted = nameLower.contains("playlist") || nameLower.contains("set list") ||
                    collectionLower.contains("playlist") || collectionLower.contains("set list") ||
                    nameLower.contains("essentials") || collectionLower.contains("essentials") ||
                    collectionLower.contains("dj mix") || collectionLower.contains("mixed") ||
                    collectionLower.contains("apple music") || collectionLower.contains("today's hits") ||
                    nameLower.contains("session") || collectionLower.contains("session")

                if (isBlacklisted) {
                    AppleMotionartworkLogger.d("  - Skipping blacklisted result: '$resultName' (Album: '$resultCollectionName')")
                    return@mapNotNull null
                }

                if (!artistMatches(artist, resultArtistName)) return@mapNotNull null

                var score = 10

                val normTerm = term.normalizeForComparison()
                val normResultName = resultName.normalizeForComparison()
                val nameMatch = normResultName == normTerm
                val nameFuzzy = normResultName.contains(normTerm) || normTerm.contains(normResultName)

                score += when {
                    nameMatch -> 15
                    nameFuzzy -> 7
                    else -> -10
                }

                val editionWords = listOf("deluxe", "expanded", "remastered", "remix", "version", "edit", "mix", "bonus")
                for (word in editionWords) {
                    val inTerm = term.contains(word, ignoreCase = true)
                    val inResult = resultName.contains(word, ignoreCase = true)
                    if (inTerm && inResult) score += 5
                    else if (inTerm != inResult && inResult) score -= 3
                }

                if (!album.isNullOrBlank()) {
                    if (resultCollectionName.isBlank()) {
                        return@mapNotNull null
                    }
                    val cleanRequestedAlbum = album
                        .replace(Regex("\\s*-\\s*(Single|EP)$", RegexOption.IGNORE_CASE), "")
                        .substringBefore("(")
                        .substringBefore("[")
                        .trim()
                    val normAlbum = cleanRequestedAlbum.normalizeForComparison()
                    val normFullAlbum = album.normalizeForComparison()
                    val normCollection = resultCollectionName.normalizeForComparison()
                    val cleanCollection = resultCollectionName
                        .replace(Regex("\\s*-\\s*(Single|EP)$", RegexOption.IGNORE_CASE), "")
                        .substringBefore("(")
                        .substringBefore("[")
                        .trim()
                        .normalizeForComparison()

                    val albumMatch = normCollection == normFullAlbum ||
                        normCollection == normAlbum ||
                        cleanCollection == normAlbum
                    val albumFuzzy = (normAlbum.isNotBlank() && (cleanCollection.contains(normAlbum) || normAlbum.contains(cleanCollection)))

                    if (albumMatch) {
                        score += 20
                    } else if (albumFuzzy) {
                        score += 10
                    } else if (type == "songs") {
                        AppleMotionartworkLogger.d(
                            "  - Skipping album mismatch for '$resultName': got '$resultCollectionName', expected '$album'"
                        )
                        return@mapNotNull null
                    }
                }

                AppleMotionartworkLogger.d("  - Result: '$resultName' by '$resultArtistName' (Album: '$resultCollectionName', ID: ${obj["id"]}) -> Score: $score")
                score to item
            }.sortedByDescending { it.first }

            AppleMotionartworkLogger.d("Found ${scoredResults.size} scored results for term '$term'")

            for ((score, item) in scoredResults) {
                if (score < 12) {
                    AppleMotionartworkLogger.d("skipping result with low score: $score")
                    continue
                }
                val obj = item.jsonObject
                val attributes = obj["attributes"]?.jsonObject ?: continue
                val resultName = attributes["name"]?.jsonPrimitive?.contentOrNull ?: ""
                val resultArtistName = attributes["artistName"]?.jsonPrimitive?.contentOrNull ?: ""

                var targetAlbumId: String? = null
                val itemType = obj["type"]?.jsonPrimitive?.contentOrNull
                if (itemType == "songs") {
                    val relationships = obj["relationships"]?.jsonObject
                    targetAlbumId = relationships?.get("albums")?.jsonObject?.get("data")?.jsonArray?.firstOrNull()
                        ?.jsonObject?.get("id")?.jsonPrimitive?.contentOrNull
                        ?: attributes["collectionId"]?.jsonPrimitive?.contentOrNull

                    if (targetAlbumId == null) {
                        val urlAttr = attributes["url"]?.jsonPrimitive?.contentOrNull
                        if (urlAttr != null) {
                            val albumPart = urlAttr.substringAfter("/album/", "").substringBefore("?")
                            val id = albumPart.substringAfterLast("/", "")
                            if (id.isNotBlank() && id.all { it.isDigit() }) {
                                targetAlbumId = id
                            }
                        }
                    }

                    if (targetAlbumId == null) {
                        AppleMotionartworkLogger.d("relationships keys for $resultName: ${relationships?.keys}")
                    }
                } else if (itemType == "albums") {
                    targetAlbumId = obj["id"]?.jsonPrimitive?.contentOrNull
                }

                if (targetAlbumId == null || targetAlbumId.startsWith("pl.")) {
                    AppleMotionartworkLogger.d("skipping null or playlist albumId ($targetAlbumId) for $resultName ($resultArtistName)")
                    continue
                }

                AppleMotionartworkLogger.d("trying resolve for $targetAlbumId (from $itemType)")

                // Check for immediate motionSquareVideo1x1 in search result
                val ev = attributes["editorialVideo"]?.jsonObject
                if (ev != null) {
                    val hlsUrl = extractSquareVideoUrl(ev)
                    if (!hlsUrl.isNullOrBlank()) {
                        val name = attributes["name"]?.jsonPrimitive?.contentOrNull
                        val collName = attributes["collectionName"]?.jsonPrimitive?.contentOrNull
                        val resolvedAlbumName = if (itemType == "songs") collName else name
                        AppleMotionartworkLogger.d("Found direct $MOTION_VARIANT_KEY for $name (ID: $targetAlbumId)")
                        return@runCatching Motionartwork(
                            name = name,
                            artist = resultArtistName,
                            albumId = targetAlbumId,
                            albumName = resolvedAlbumName,
                            animated = hlsUrl,
                            animatedTall = null,
                        )
                    }
                }

                // Full album lookup with metadata preservation
                val fetched = fetchMotionArtwork(
                    albumId = targetAlbumId,
                    storefront = storefront,
                    fallbackArtist = resultArtistName,
                    titleOverride = if (itemType == "songs") attributes["name"]?.jsonPrimitive?.contentOrNull else null,
                    artistOverride = if (itemType == "songs") resultArtistName else null,
                )
                if (fetched != null) return@runCatching fetched
            }
            AppleMotionartworkLogger.d("no $MOTION_VARIANT_KEY found in resolution/lookup for $term after ${scoredResults.size} results")
            null
        }.onFailure {
            if (it is CancellationException) throw it
            AppleMotionartworkLogger.e(it, "error in searchAndFetchMotion for $term")
        }.getOrNull()
    }

    private suspend fun fetchMotionArtwork(
        albumId: String,
        storefront: String,
        fallbackArtist: String?,
        titleOverride: String? = null,
        artistOverride: String? = null,
    ): Motionartwork? {
        if (albumId.startsWith("pl.")) {
            AppleMotionartworkLogger.d("fetchMotionArtwork: ignoring playlist id $albumId")
            return null
        }
        return runCatching {
            AppleMotionartworkLogger.d("fetching album $albumId")
            val url = "$AMP_BASE_URL/v1/catalog/$storefront/albums/$albumId"
            val response = client.get(url) {
                header("Authorization", "Bearer ${getOrFetchToken()}")
                header("Origin", "https://music.apple.com")
                header("Referer", "https://music.apple.com/")
                header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                parameter("extend", "editorialVideo")
                parameter("include", "tracks")
            }
            if (response.status != HttpStatusCode.OK) {
                AppleMotionartworkLogger.w("album fetch failed for $albumId: ${response.status}")
                return@runCatching null
            }

            val root = response.body<JsonObject>()
            val data = root["data"]?.jsonArray
            if (data.isNullOrEmpty()) return@runCatching null

            val albumObj = data.firstOrNull()?.jsonObject ?: return@runCatching null
            val attributes = albumObj["attributes"]?.jsonObject
            val albumName = attributes?.get("name")?.jsonPrimitive?.contentOrNull ?: ""
            val artistName = attributes?.get("artistName")?.jsonPrimitive?.contentOrNull ?: fallbackArtist

            val nameLower = albumName.lowercase(Locale.ROOT)
            val isBlacklisted = nameLower.contains("playlist") || nameLower.contains("set list") ||
                nameLower.contains("essentials") || nameLower.contains("dj mix") ||
                nameLower.contains("mixed") || nameLower.contains("apple music") ||
                nameLower.contains("today's hits") || nameLower.contains("session")

            if (isBlacklisted) {
                AppleMotionartworkLogger.d("fetchMotionArtwork: ignoring blacklisted album '$albumName' ($albumId)")
                return@runCatching null
            }

            val finalTitle = titleOverride ?: albumName
            val finalArtist = artistOverride ?: artistName

            val ev = attributes?.get("editorialVideo")?.jsonObject
            if (ev != null) {
                val squareUrl = extractSquareVideoUrl(ev)
                if (!squareUrl.isNullOrBlank()) {
                    AppleMotionartworkLogger.d("found $MOTION_VARIANT_KEY for $finalTitle (album: $albumName, id: $albumId)")
                    return@runCatching Motionartwork(
                        name = finalTitle,
                        artist = finalArtist,
                        albumId = albumId,
                        albumName = albumName,
                        animated = squareUrl,
                        animatedTall = null,
                    )
                }
            }

            AppleMotionartworkLogger.d("no $MOTION_VARIANT_KEY for $albumId (available keys: ${attributes?.keys})")
            null
        }.onFailure {
            if (it is CancellationException) throw it
            AppleMotionartworkLogger.e(it, "error in fetchMotionArtwork for $albumId")
        }.getOrNull()
    }

    /**
     * Strictly extracts only the `motionSquareVideo1x1` variant from `editorialVideo`.
     */
    private fun extractSquareVideoUrl(ev: JsonObject): String? {
        val asset = ev[MOTION_VARIANT_KEY]?.jsonObject ?: run {
            AppleMotionartworkLogger.d("editorialVideo found but missing $MOTION_VARIANT_KEY (keys: ${ev.keys})")
            return null
        }

        val video = asset["video"]?.jsonPrimitive?.contentOrNull
            ?: asset["videoUrl"]?.jsonPrimitive?.contentOrNull
            ?: asset["hlsUrl"]?.jsonPrimitive?.contentOrNull
            ?: asset["url"]?.jsonPrimitive?.contentOrNull

        if (video.isNullOrBlank()) {
            AppleMotionartworkLogger.d("$MOTION_VARIANT_KEY present but has no video URL (keys: ${asset.keys})")
            return null
        }

        return video
    }

    private fun cacheKey(prefix: String, vararg parts: String): String {
        return "$prefix|" + parts.joinToString("|") { it.trim().lowercase(Locale.ROOT) }
    }

    private fun artistMatches(requested: String, returned: String): Boolean {
        val delimiters = Regex("(?:\\s*,\\s*|\\s*&\\s*|\\s+×\\s+|\\s+x\\s+|\\bfeat\\.?\\b|\\bft\\.?\\b|\\bfeaturing\\b|\\bwith\\b)", RegexOption.IGNORE_CASE)
        val requestedList = requested.split(delimiters).map { it.normalizeForComparison() }.filter { it.isNotBlank() }
        val returnedList = returned.split(delimiters).map { it.normalizeForComparison() }.filter { it.isNotBlank() }
        if (requestedList.isEmpty() || returnedList.isEmpty()) return false
        return requestedList.all { req -> returnedList.any { res -> res == req } }
    }
}
