package com.cgens67.avidtune.motionartwork.tidal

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
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import timber.log.Timber
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Fetches Tidal video covers directly from api.tidal.com using the public embed player token.
 */
object TidalMotionartworkProvider {
    private const val TAG = "TidalMotionartwork"
    private const val BASE_URL = "https://api.tidal.com/v1/"
    private const val TIDAL_TOKEN = "vNVdglQOjFJJGG2U"

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
    }

    private val client by lazy {
        HttpClient(OkHttp) {
            install(ContentNegotiation) { json(json) }
            install(HttpTimeout) {
                connectTimeoutMillis = 15_000
                requestTimeoutMillis = 30_000
                socketTimeoutMillis = 30_000
            }
            expectSuccess = false
        }
    }

    private val cache = ConcurrentHashMap<String, CacheEntry>()

    private data class CacheEntry(
        val value: Motionartwork?,
        val expiresAtMs: Long,
    )

    private const val CACHE_TTL_MS = 1000L * 60 * 60 * 24 // 24 hours

    private val countryCode by lazy {
        val country = Locale.getDefault().country
        if (country.length == 2) country.uppercase(Locale.ROOT) else "US"
    }

    fun clearCache() {
        cache.clear()
    }

    suspend fun getBySongArtist(
        song: String,
        artist: String,
        album: String? = null,
    ): Motionartwork? {
        Timber.tag(TAG).d("getBySongArtist called - song='$song', artist='$artist', album='$album'")
        val key = cacheKey("search_song", song, artist, album ?: "")
        cache[key]?.takeIf { it.expiresAtMs > System.currentTimeMillis() }?.let {
            Timber.tag(TAG).d("getBySongArtist returning cached result")
            return it.value
        }

        val query = if (!album.isNullOrBlank()) "$album $artist $song" else "$artist $song"

        val result = searchOnTidal(
            query = query,
            types = "TRACKS",
            songValidation = song,
            artistValidation = artist,
        )
        cache[key] = CacheEntry(result, System.currentTimeMillis() + CACHE_TTL_MS)
        return result
    }

    suspend fun getByAlbumArtist(
        album: String,
        artist: String,
    ): Motionartwork? {
        Timber.tag(TAG).d("getByAlbumArtist called - album='$album', artist='$artist'")
        val key = cacheKey("search_album", album, artist)
        cache[key]?.takeIf { it.expiresAtMs > System.currentTimeMillis() }?.let {
            Timber.tag(TAG).d("getByAlbumArtist returning cached result")
            return it.value
        }

        val result = searchOnTidal(
            query = "$album $artist",
            types = "ALBUMS",
            songValidation = null,
            artistValidation = artist,
            albumValidation = album,
        )
        cache[key] = CacheEntry(result, System.currentTimeMillis() + CACHE_TTL_MS)
        return result
    }

    private suspend fun searchOnTidal(
        query: String,
        types: String,
        songValidation: String? = null,
        artistValidation: String? = null,
        albumValidation: String? = null,
    ): Motionartwork? {
        try {
            Timber.tag(TAG).d(
                "searching query='$query', types=$types, songValidation='$songValidation', artistValidation='$artistValidation', albumValidation='$albumValidation', countryCode=$countryCode"
            )
            val response = client.get("${BASE_URL}search") {
                header("X-Tidal-Token", TIDAL_TOKEN)
                parameter("query", query)
                parameter("limit", "10")
                parameter("types", types)
                parameter("countryCode", countryCode)
            }
            if (response.status != HttpStatusCode.OK) {
                Timber.tag(TAG).w("API returned status ${response.status}")
                return null
            }

            val root = response.body<JsonObject>()
            val key = types.lowercase(Locale.ROOT)
            val section = findSearchSection(root, key) ?: run {
                Timber.tag(TAG).d("No '$key' section found in response")
                return null
            }
            val items = section.jsonObject["items"]?.jsonArray ?: run {
                Timber.tag(TAG).d("No 'items' array found in section")
                return null
            }
            Timber.tag(TAG).d("Found ${items.size} results")

            for ((index, item) in items.withIndex()) {
                val obj = item.jsonObject
                val resultTitle = obj["title"]?.jsonPrimitive?.contentOrNull

                val artistsArray = obj["artists"]?.jsonArray
                val allArtistNames = artistsArray?.mapNotNull {
                    it.jsonObject["name"]?.jsonPrimitive?.contentOrNull
                } ?: emptyList()
                val combinedArtistStr = if (allArtistNames.isNotEmpty()) {
                    allArtistNames.joinToString(", ")
                } else {
                    obj["artist"]?.jsonObject?.get("name")?.jsonPrimitive?.contentOrNull ?: ""
                }

                Timber.tag(TAG).d("[$index] title='$resultTitle', artists='$combinedArtistStr'")

                if (songValidation != null && resultTitle != null) {
                    if (resultTitle.normalizeForComparison() != songValidation.normalizeForComparison()) {
                        Timber.tag(TAG).d("[$index] SKIP - song title mismatch: '$resultTitle' != '$songValidation'")
                        continue
                    }
                }

                if (albumValidation != null && resultTitle != null) {
                    if (resultTitle.normalizeForComparison() != albumValidation.normalizeForComparison()) {
                        Timber.tag(TAG).d("[$index] SKIP - album title mismatch: '$resultTitle' != '$albumValidation'")
                        continue
                    }
                }

                if (artistValidation != null && combinedArtistStr.isNotBlank()) {
                    val splitDelimiters = Regex("(?:\\s*,\\s*|\\s*&\\s*|\\s+×\\s+|\\s+x\\s+|\\bfeat\\.?\\b|\\bft\\.?\\b|\\bfeaturing\\b|\\bwith\\b)", RegexOption.IGNORE_CASE)
                    val requestedList = artistValidation.split(splitDelimiters)
                        .map { it.normalizeForComparison() }
                        .filter { it.isNotBlank() }
                    val returnedList = allArtistNames.map { it.normalizeForComparison() }
                    val artistMatches = requestedList.isNotEmpty() && returnedList.isNotEmpty() &&
                        requestedList.all { req -> returnedList.any { res -> res == req } }
                    if (!artistMatches) {
                        Timber.tag(TAG).d("[$index] SKIP - artist mismatch")
                        continue
                    }
                }

                val albumObj = if (types == "TRACKS") obj["album"]?.jsonObject else obj
                val videoCover = albumObj?.get("videoCover")?.jsonPrimitive?.contentOrNull
                val albumTitle = if (types == "TRACKS") albumObj?.get("title")?.jsonPrimitive?.contentOrNull else resultTitle

                if (!videoCover.isNullOrBlank()) {
                    val videoUrl = formatVideoUrl(videoCover)
                    if (videoUrl != null) {
                        Timber.tag(TAG).d("[$index] SUCCESS - returning videoUrl='$videoUrl'")
                        return Motionartwork(
                            name = resultTitle ?: songValidation ?: albumValidation ?: "",
                            artist = combinedArtistStr.ifBlank { artistValidation ?: "" },
                            videoUrl = videoUrl,
                            albumName = albumTitle,
                        )
                    }
                }
            }
            Timber.tag(TAG).d("No matching result with videoCover found")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Exception during search")
        }
        return null
    }

    private fun findSearchSection(source: JsonElement, key: String): JsonElement? {
        if (source is JsonObject) {
            if (source.containsKey("items") && source["items"] is JsonArray) return source
            if (source.containsKey(key)) {
                val found = findSearchSection(source[key]!!, key)
                if (found != null) return found
            }
            for (value in source.values) {
                val found = findSearchSection(value, key)
                if (found != null) return found
            }
        } else if (source is JsonArray) {
            for (element in source) {
                val found = findSearchSection(element, key)
                if (found != null) return found
            }
        }
        return null
    }

    internal fun formatVideoUrl(id: String): String? {
        val parts = id.split("-")
        if (parts.size != 5) return null
        return "https://resources.tidal.com/videos/${parts[0]}/${parts[1]}/${parts[2]}/${parts[3]}/${parts[4]}/1280x1280.mp4"
    }

    private fun cacheKey(prefix: String, vararg parts: String): String {
        return "$prefix|" + parts.joinToString("|") { it.trim().lowercase(Locale.ROOT) }
    }
}
