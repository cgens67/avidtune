package com.cgens67.jiosaavn

import com.cgens67.jiosaavn.cache.SaavnTrackCache
import com.cgens67.jiosaavn.crypto.StreamLinkCodec
import com.cgens67.jiosaavn.matching.MatchQuery
import com.cgens67.jiosaavn.matching.TrackMatchEngine
import com.cgens67.jiosaavn.model.SaavnStreamResult
import com.cgens67.jiosaavn.model.SaavnStreamTier
import com.cgens67.jiosaavn.model.SaavnTrackMatch
import com.cgens67.jiosaavn.model.unescapeHtmlEntities
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object SaavnRepository {
    private const val API_ENDPOINT = "https://www.jiosaavn.com/api.php"
    private const val BROWSER_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private val cache = SaavnTrackCache()

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    fun clearCache() {
        cache.clear()
    }

    fun resolvePlaybackStream(
        videoId: String?,
        query: MatchQuery,
        tier: SaavnStreamTier = SaavnStreamTier.HIGH_320,
    ): SaavnStreamResult? {
        if (query.title.isBlank()) return null

        val primaryArtist = query.artists.firstOrNull { it.isNotBlank() }
        cache.get(videoId, query.title, primaryArtist, tier)?.let { return it }

        val searchQueries = TrackMatchEngine.generateSearchQueries(query)
        var bestMatch: SaavnTrackMatch? = null

        for (q in searchQueries) {
            val candidates = searchTracks(q)
            bestMatch = TrackMatchEngine.selectBestMatch(query, candidates)
            if (bestMatch != null) break
        }

        if (bestMatch == null) return null

        val detailedMatch = if (bestMatch.encryptedUrl.isBlank() && bestMatch.id.isNotBlank()) {
            fetchTrackDetails(bestMatch.id) ?: bestMatch
        } else {
            bestMatch
        }

        val decryptedUrl = StreamLinkCodec.decryptBaseUrl(detailedMatch.encryptedUrl) ?: return null
        val renditionCandidates = StreamLinkCodec.buildCandidateRenditionUrls(
            decryptedUrl = decryptedUrl,
            targetTier = tier,
            supports320 = detailedMatch.has320Kbps,
        )
        if (renditionCandidates.isEmpty()) return null

        val chosenRendition = selectReachableRendition(renditionCandidates) ?: return null
        val result = SaavnStreamResult(
            trackId = detailedMatch.id,
            title = detailedMatch.title,
            artists = detailedMatch.artists,
            album = detailedMatch.album,
            durationSeconds = detailedMatch.durationSeconds,
            streamUrl = chosenRendition.second,
            bitrateBps = chosenRendition.first.bitrateBps,
            sampleRate = 44_100,
            tier = chosenRendition.first,
        )

        cache.put(videoId, query.title, primaryArtist, tier, result)
        return result
    }

    private fun searchTracks(queryText: String): List<SaavnTrackMatch> {
        return runCatching {
            val url = API_ENDPOINT.toHttpUrl().newBuilder()
                .addQueryParameter("__call", "search.getResults")
                .addQueryParameter("_format", "json")
                .addQueryParameter("_marker", "0")
                .addQueryParameter("api_version", "4")
                .addQueryParameter("ctx", "web6dot0")
                .addQueryParameter("n", "10")
                .addQueryParameter("p", "1")
                .addQueryParameter("q", queryText)
                .build()

            val body = executeJsonGet(url.toString()) ?: return emptyList()
            val root = parseJsonSafely(body) ?: return emptyList()
            val results = root.optJSONArray("results") ?: return emptyList()
            parseTrackArray(results)
        }.getOrDefault(emptyList())
    }

    private fun fetchTrackDetails(trackId: String): SaavnTrackMatch? {
        return runCatching {
            val url = API_ENDPOINT.toHttpUrl().newBuilder()
                .addQueryParameter("__call", "song.getDetails")
                .addQueryParameter("_format", "json")
                .addQueryParameter("_marker", "0")
                .addQueryParameter("api_version", "4")
                .addQueryParameter("ctx", "web6dot0")
                .addQueryParameter("pids", trackId)
                .build()

            val body = executeJsonGet(url.toString()) ?: return null
            val root = parseJsonSafely(body) ?: return null
            val songsArray = root.optJSONArray("songs")
            if (songsArray != null && songsArray.length() > 0) {
                return parseTrackObject(songsArray.optJSONObject(0) ?: return null)
            }
            val directObj = root.optJSONObject(trackId)
            if (directObj != null) {
                return parseTrackObject(directObj)
            }
            null
        }.getOrNull()
    }

    private fun selectReachableRendition(
        candidates: List<Pair<SaavnStreamTier, String>>,
    ): Pair<SaavnStreamTier, String>? {
        for (candidate in candidates) {
            if (isUrlAccessible(candidate.second)) {
                return candidate
            }
        }
        return candidates.firstOrNull()
    }

    private fun isUrlAccessible(url: String): Boolean {
        return runCatching {
            val headReq = Request.Builder()
                .url(url)
                .head()
                .header("User-Agent", BROWSER_USER_AGENT)
                .header("Referer", "https://www.jiosaavn.com/")
                .build()

            client.newCall(headReq).execute().use { response ->
                if (response.isSuccessful) return@runCatching true
                if (response.code == 405 || response.code == 403) {
                    val rangeReq = Request.Builder()
                        .url(url)
                        .get()
                        .header("Range", "bytes=0-1")
                        .header("User-Agent", BROWSER_USER_AGENT)
                        .header("Referer", "https://www.jiosaavn.com/")
                        .build()
                    return@runCatching client.newCall(rangeReq).execute().use { rangeRes ->
                        rangeRes.isSuccessful || rangeRes.code == 206
                    }
                }
                false
            }
        }.getOrDefault(false)
    }

    private fun executeJsonGet(url: String): String? {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", BROWSER_USER_AGENT)
            .header("Accept", "application/json, text/plain, */*")
            .header("Referer", "https://www.jiosaavn.com/")
            .build()

        return client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) null else response.body?.string()
        }
    }

    private fun parseJsonSafely(rawBody: String): JSONObject? {
        val startIdx = rawBody.indexOf('{')
        if (startIdx < 0) return null
        val cleaned = rawBody.substring(startIdx)
        return runCatching { JSONObject(cleaned) }.getOrNull()
    }

    private fun parseTrackArray(array: JSONArray): List<SaavnTrackMatch> {
        val tracks = ArrayList<SaavnTrackMatch>(array.length())
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            parseTrackObject(item)?.let { tracks.add(it) }
        }
        return tracks
    }

    private fun parseTrackObject(obj: JSONObject): SaavnTrackMatch? {
        val id = obj.optString("id").trim()
        val rawTitle = obj.optString("title").ifBlank { obj.optString("song") }
        val title = rawTitle.unescapeHtmlEntities().trim()
        if (id.isBlank() || title.isBlank()) return null

        val subtitle = obj.optString("subtitle").unescapeHtmlEntities().trim()
        val moreInfo = obj.optJSONObject("more_info")

        val encryptedUrl = (moreInfo?.optString("encrypted_media_url")
            ?: obj.optString("encrypted_media_url")).trim()

        val has320 = moreInfo?.optString("320kbps")?.equals("true", ignoreCase = true) == true ||
            moreInfo?.optBoolean("320kbps", false) == true ||
            obj.optString("320kbps").equals("true", ignoreCase = true)

        val durationSec = moreInfo?.optString("duration")?.toIntOrNull()
            ?: moreInfo?.optInt("duration", 0)?.takeIf { it > 0 }
            ?: obj.optString("duration").toIntOrNull()
            ?: 0

        val album = (moreInfo?.optString("album") ?: obj.optString("album"))
            .unescapeHtmlEntities()
            .trim()
            .takeIf { it.isNotBlank() }

        val language = (moreInfo?.optString("language") ?: obj.optString("language")).trim()
        val artists = extractArtists(obj, moreInfo, subtitle)

        return SaavnTrackMatch(
            id = id,
            title = title,
            subtitle = subtitle,
            artists = artists,
            album = album,
            durationSeconds = durationSec,
            encryptedUrl = encryptedUrl,
            has320Kbps = has320,
            primaryLanguage = language,
        )
    }

    private fun extractArtists(
        root: JSONObject,
        moreInfo: JSONObject?,
        subtitle: String,
    ): List<String> {
        val collected = linkedSetOf<String>()

        val artistMap = moreInfo?.optJSONObject("artistMap") ?: root.optJSONObject("artistMap")
        val primaryArtistsArr = artistMap?.optJSONArray("primary_artists")
        if (primaryArtistsArr != null) {
            for (i in 0 until primaryArtistsArr.length()) {
                val name = primaryArtistsArr.optJSONObject(i)?.optString("name")?.unescapeHtmlEntities()?.trim()
                if (!name.isNullOrBlank()) collected.add(name)
            }
        }

        if (collected.isEmpty()) {
            val allArtistsArr = artistMap?.optJSONArray("artists")
            if (allArtistsArr != null) {
                for (i in 0 until allArtistsArr.length()) {
                    val name = allArtistsArr.optJSONObject(i)?.optString("name")?.unescapeHtmlEntities()?.trim()
                    if (!name.isNullOrBlank()) collected.add(name)
                }
            }
        }

        if (collected.isEmpty()) {
            val primaryText = (moreInfo?.optString("primary_artists") ?: root.optString("primary_artists"))
                .unescapeHtmlEntities()
            primaryText.split(",", "&").forEach { part ->
                val trimmed = part.trim()
                if (trimmed.isNotBlank()) collected.add(trimmed)
            }
        }

        if (collected.isEmpty() && subtitle.isNotBlank()) {
            val artistPart = subtitle.substringBefore(" - ").trim()
            artistPart.split(",", "&").forEach { part ->
                val trimmed = part.trim()
                if (trimmed.isNotBlank()) collected.add(trimmed)
            }
        }

        return collected.toList()
    }
}
