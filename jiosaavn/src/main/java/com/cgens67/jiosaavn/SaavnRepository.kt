package com.cgens67.jiosaavn

import com.cgens67.jiosaavn.cache.SaavnTrackCache
import com.cgens67.jiosaavn.crypto.StreamLinkCodec
import com.cgens67.jiosaavn.matching.MatchQuery
import com.cgens67.jiosaavn.matching.TrackMatchEngine
import com.cgens67.jiosaavn.model.SaavnResolutionResult
import com.cgens67.jiosaavn.model.SaavnStreamResult
import com.cgens67.jiosaavn.model.SaavnStreamTier
import com.cgens67.jiosaavn.model.SaavnTrackMatch
import com.cgens67.jiosaavn.model.unescapeHtmlEntities
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.Proxy
import java.util.concurrent.TimeUnit

object SaavnRepository {
    private const val API_ENDPOINT = "https://www.jiosaavn.com/api.php"
    private const val BROWSER_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private val cache = SaavnTrackCache()

    @Volatile
    private var configuredProxy: Proxy? = null

    @Volatile
    private var configuredProxyAuth: String? = null

    @Volatile
    private var clientInstance: OkHttpClient = buildClient(null, null)

    private fun buildClient(proxy: Proxy?, proxyAuth: String?): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
        if (proxy != null) {
            builder.proxy(proxy)
            if (!proxyAuth.isNullOrBlank()) {
                builder.proxyAuthenticator { _, response ->
                    response.request.newBuilder()
                        .header("Proxy-Authorization", proxyAuth)
                        .build()
                }
            }
        }
        return builder.build()
    }

    @Synchronized
    fun configureProxy(proxy: Proxy?, proxyAuth: String?) {
        if (proxy != configuredProxy || proxyAuth != configuredProxyAuth) {
            configuredProxy = proxy
            configuredProxyAuth = proxyAuth
            clientInstance = buildClient(proxy, proxyAuth)
        }
    }

    private fun httpClient(): OkHttpClient = clientInstance

    fun clearCache() {
        cache.clear()
    }

    fun resolvePlaybackStream(
        videoId: String?,
        query: MatchQuery,
        tier: SaavnStreamTier = SaavnStreamTier.HIGH_320,
    ): SaavnStreamResult? {
        return when (val res = resolvePlaybackStreamDetailed(videoId, query, tier)) {
            is SaavnResolutionResult.Success -> res.stream
            is SaavnResolutionResult.Failure -> null
        }
    }

    fun resolvePlaybackStreamDetailed(
        videoId: String?,
        query: MatchQuery,
        tier: SaavnStreamTier = SaavnStreamTier.HIGH_320,
    ): SaavnResolutionResult {
        if (query.title.isBlank()) {
            return SaavnResolutionResult.Failure(
                stage = "METADATA",
                summary = "Missing track title",
                details = "Cannot query JioSaavn without a non-blank track title (videoId=$videoId).",
            )
        }

        val primaryArtist = query.artists.firstOrNull { it.isNotBlank() }
        cache.get(videoId, query.title, primaryArtist, tier)?.let {
            return SaavnResolutionResult.Success(it)
        }

        val trace = mutableListOf<String>()
        val searchQueries = TrackMatchEngine.generateSearchQueries(query)
        trace.add("Query: title='${query.title}', artists=${query.artists}, album=${query.album}, duration=${query.durationSeconds}s, tier=${tier.name}")
        trace.add("Search queries: $searchQueries")

        var bestMatch: SaavnTrackMatch? = null
        var lastErrorCause: Throwable? = null
        var anySearchAttemptSucceeded = false
        var totalCandidatesSeen = 0

        for (q in searchQueries) {
            val searchOutcome = searchTracksDetailed(q)
            if (searchOutcome.cause != null) {
                lastErrorCause = searchOutcome.cause
            }
            trace.add("search.getResults('$q') -> ${searchOutcome.statusSummary}")
            if (searchOutcome.succeeded) {
                anySearchAttemptSucceeded = true
            }

            var candidates = searchOutcome.tracks
            if (candidates.isEmpty()) {
                val autoOutcome = searchAutocompleteDetailed(q)
                if (autoOutcome.cause != null) {
                    lastErrorCause = autoOutcome.cause
                }
                trace.add("autocomplete.get('$q') -> ${autoOutcome.statusSummary}")
                if (autoOutcome.succeeded) {
                    anySearchAttemptSucceeded = true
                }
                candidates = autoOutcome.tracks
            }

            totalCandidatesSeen += candidates.size
            if (candidates.isNotEmpty()) {
                val report = TrackMatchEngine.selectBestMatchWithDiagnostics(query, candidates)
                if (report.candidateSummaries.isNotEmpty()) {
                    trace.add("Match eval for '$q': ${report.candidateSummaries.joinToString("; ")}")
                }
                if (report.match != null) {
                    bestMatch = report.match
                    break
                }
            }
        }

        if (bestMatch == null) {
            val (stage, summary) = when {
                !anySearchAttemptSucceeded -> "SEARCH_NETWORK" to "JioSaavn search request failed"
                totalCandidatesSeen == 0 -> "SEARCH_EMPTY" to "No songs returned by JioSaavn for '${query.title}'"
                else -> "MATCH_REJECTED" to "JioSaavn returned $totalCandidatesSeen track(s) but none matched '${query.title}'"
            }
            return SaavnResolutionResult.Failure(
                stage = stage,
                summary = summary,
                details = trace.joinToString("\n"),
                cause = lastErrorCause,
            )
        }

        val detailedMatch = if (bestMatch.encryptedUrl.isBlank() && bestMatch.id.isNotBlank()) {
            val detailsOutcome = fetchTrackDetailsDetailed(bestMatch.id)
            trace.add("song.getDetails('${bestMatch.id}') -> ${detailsOutcome.statusSummary}")
            if (detailsOutcome.cause != null && lastErrorCause == null) {
                lastErrorCause = detailsOutcome.cause
            }
            detailsOutcome.tracks.firstOrNull() ?: bestMatch
        } else {
            bestMatch
        }

        if (detailedMatch.encryptedUrl.isBlank()) {
            trace.add("Selected track '${detailedMatch.title}' (id=${detailedMatch.id}) has blank encrypted_media_url")
            return SaavnResolutionResult.Failure(
                stage = "MISSING_ENCRYPTED_URL",
                summary = "Matched track '${detailedMatch.title}' has no stream URL payload",
                details = trace.joinToString("\n"),
                cause = lastErrorCause,
            )
        }

        val decryptResult = StreamLinkCodec.decryptBaseUrlResult(detailedMatch.encryptedUrl)
        val decryptedUrl = decryptResult.getOrElse { err ->
            trace.add("DES decryption failed: ${err.javaClass.simpleName}: ${err.message}")
            return SaavnResolutionResult.Failure(
                stage = "DECRYPT",
                summary = "Failed to decrypt JioSaavn stream link: ${err.message ?: err.javaClass.simpleName}",
                details = trace.joinToString("\n"),
                cause = err,
            )
        }

        val renditionCandidates = StreamLinkCodec.buildCandidateRenditionUrls(
            decryptedUrl = decryptedUrl,
            targetTier = tier,
            supports320 = detailedMatch.has320Kbps,
        )
        if (renditionCandidates.isEmpty()) {
            trace.add("No candidate rendition URLs generated from decryptedUrl='$decryptedUrl'")
            return SaavnResolutionResult.Failure(
                stage = "RENDITION",
                summary = "No playable audio renditions available for '${detailedMatch.title}'",
                details = trace.joinToString("\n"),
            )
        }

        val probeOutcome = selectReachableRendition(renditionCandidates, decryptedUrl)
        trace.add("CDN probes: ${probeOutcome.probeLogs.joinToString("; ")}")
        val chosenRendition = probeOutcome.chosen
        if (chosenRendition == null) {
            return SaavnResolutionResult.Failure(
                stage = "CDN_UNREACHABLE",
                summary = "JioSaavn CDN rejected or failed all audio renditions (${probeOutcome.summaryReason})",
                details = trace.joinToString("\n"),
                cause = probeOutcome.lastCause,
            )
        }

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
        return SaavnResolutionResult.Success(result)
    }

    private data class SearchOutcome(
        val succeeded: Boolean,
        val tracks: List<SaavnTrackMatch>,
        val statusSummary: String,
        val cause: Throwable? = null,
    )

    private fun searchTracksDetailed(queryText: String): SearchOutcome {
        return try {
            val url = API_ENDPOINT.toHttpUrl().newBuilder()
                .addQueryParameter("__call", "search.getResults")
                .addQueryParameter("_format", "json")
                .addQueryParameter("_marker", "0")
                .addQueryParameter("api_version", "4")
                .addQueryParameter("ctx", "web6dot0")
                .addQueryParameter("cc", "in")
                .addQueryParameter("n", "15")
                .addQueryParameter("p", "1")
                .addQueryParameter("q", queryText)
                .build()

            val httpRes = executeJsonGet(url.toString())
            if (httpRes.body == null) {
                return SearchOutcome(false, emptyList(), httpRes.summary, httpRes.cause)
            }
            val root = parseJsonSafely(httpRes.body)
            if (root == null) {
                val snippet = httpRes.body.take(180).replace("\n", " ")
                return SearchOutcome(false, emptyList(), "Non-JSON response (HTTP ${httpRes.code}): $snippet")
            }
            val results = root.optJSONArray("results")
                ?: return SearchOutcome(true, emptyList(), "HTTP ${httpRes.code}: 0 results (no 'results' array)")
            val tracks = parseTrackArray(results)
            SearchOutcome(true, tracks, "HTTP ${httpRes.code}: ${tracks.size} track(s)")
        } catch (t: Throwable) {
            SearchOutcome(false, emptyList(), "${t.javaClass.simpleName}: ${t.message}", t)
        }
    }

    private fun searchAutocompleteDetailed(queryText: String): SearchOutcome {
        return try {
            val url = API_ENDPOINT.toHttpUrl().newBuilder()
                .addQueryParameter("__call", "autocomplete.get")
                .addQueryParameter("_format", "json")
                .addQueryParameter("_marker", "0")
                .addQueryParameter("cc", "in")
                .addQueryParameter("includeMetaTags", "1")
                .addQueryParameter("query", queryText)
                .build()

            val httpRes = executeJsonGet(url.toString())
            if (httpRes.body == null) {
                return SearchOutcome(false, emptyList(), httpRes.summary, httpRes.cause)
            }
            val root = parseJsonSafely(httpRes.body)
            if (root == null) {
                val snippet = httpRes.body.take(180).replace("\n", " ")
                return SearchOutcome(false, emptyList(), "Non-JSON autocomplete (HTTP ${httpRes.code}): $snippet")
            }

            val songIds = mutableListOf<String>()
            val songsData = root.optJSONObject("songs")?.optJSONArray("data")
            if (songsData != null) {
                for (i in 0 until songsData.length()) {
                    val item = songsData.optJSONObject(i) ?: continue
                    val id = item.optString("id").trim()
                    if (id.isNotBlank()) songIds.add(id)
                }
            }
            if (songIds.isEmpty()) {
                return SearchOutcome(true, emptyList(), "HTTP ${httpRes.code}: 0 autocomplete IDs")
            }
            val detailsOutcome = fetchTrackDetailsDetailed(songIds.take(8).joinToString(","))
            SearchOutcome(
                succeeded = detailsOutcome.succeeded,
                tracks = detailsOutcome.tracks,
                statusSummary = "autocomplete(${songIds.size} IDs) -> ${detailsOutcome.statusSummary}",
                cause = detailsOutcome.cause,
            )
        } catch (t: Throwable) {
            SearchOutcome(false, emptyList(), "${t.javaClass.simpleName}: ${t.message}", t)
        }
    }

    private fun fetchTrackDetailsDetailed(pidsCsv: String): SearchOutcome {
        return try {
            val url = API_ENDPOINT.toHttpUrl().newBuilder()
                .addQueryParameter("__call", "song.getDetails")
                .addQueryParameter("_format", "json")
                .addQueryParameter("_marker", "0")
                .addQueryParameter("api_version", "4")
                .addQueryParameter("ctx", "web6dot0")
                .addQueryParameter("cc", "in")
                .addQueryParameter("pids", pidsCsv)
                .build()

            val httpRes = executeJsonGet(url.toString())
            if (httpRes.body == null) {
                return SearchOutcome(false, emptyList(), httpRes.summary, httpRes.cause)
            }
            val root = parseJsonSafely(httpRes.body)
            if (root == null) {
                val snippet = httpRes.body.take(180).replace("\n", " ")
                return SearchOutcome(false, emptyList(), "Non-JSON details (HTTP ${httpRes.code}): $snippet")
            }

            val parsed = mutableListOf<SaavnTrackMatch>()
            val songsArray = root.optJSONArray("songs")
            if (songsArray != null && songsArray.length() > 0) {
                parsed.addAll(parseTrackArray(songsArray))
            } else {
                pidsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }.forEach { id ->
                    root.optJSONObject(id)?.let { obj ->
                        parseTrackObject(obj)?.let { parsed.add(it) }
                    }
                }
            }
            SearchOutcome(true, parsed, "HTTP ${httpRes.code}: ${parsed.size} detail(s)")
        } catch (t: Throwable) {
            SearchOutcome(false, emptyList(), "${t.javaClass.simpleName}: ${t.message}", t)
        }
    }

    private data class ProbeOutcome(
        val chosen: Pair<SaavnStreamTier, String>?,
        val probeLogs: List<String>,
        val summaryReason: String,
        val lastCause: Throwable? = null,
    )

    private fun selectReachableRendition(
        candidates: List<Pair<SaavnStreamTier, String>>,
        decryptedUrl: String,
    ): ProbeOutcome {
        val logs = mutableListOf<String>()
        var lastCause: Throwable? = null
        var sawHttpForbiddenOrNotFound = false
        var sawOnlyTransientOrMethodRejection = true

        for (candidate in candidates) {
            val probe = probeUrlAccessibility(candidate.second)
            logs.add("${candidate.first.bitrateKbps}kbps=${probe.summary}")
            if (probe.cause != null) lastCause = probe.cause
            if (probe.accessible) {
                return ProbeOutcome(candidate, logs, "OK", lastCause)
            }
            if (probe.httpCode in setOf(403, 404, 410, 451)) {
                sawHttpForbiddenOrNotFound = true
            }
            if (probe.httpCode != null && probe.httpCode != 405 && probe.httpCode != 400) {
                sawOnlyTransientOrMethodRejection = false
            }
        }

        // If probe only rejected HEAD/Range method (405/400) rather than hard 403/404 geo/missing block,
        // still allow ExoPlayer to attempt the original decrypted URL directly.
        if (sawOnlyTransientOrMethodRejection && !sawHttpForbiddenOrNotFound) {
            val fallback = candidates.firstOrNull { it.second == decryptedUrl } ?: candidates.firstOrNull()
            if (fallback != null) {
                logs.add("fallback=${fallback.first.bitrateKbps}kbps(probe-inconclusive)")
                return ProbeOutcome(fallback, logs, "probe inconclusive", lastCause)
            }
        }

        val summaryReason = logs.firstOrNull() ?: "unreachable"
        return ProbeOutcome(null, logs, summaryReason, lastCause)
    }

    private data class UrlProbeResult(
        val accessible: Boolean,
        val httpCode: Int? = null,
        val summary: String,
        val cause: Throwable? = null,
    )

    private fun probeUrlAccessibility(url: String): UrlProbeResult {
        return try {
            val headReq = Request.Builder()
                .url(url)
                .head()
                .header("User-Agent", BROWSER_USER_AGENT)
                .header("Referer", "https://www.jiosaavn.com/")
                .header("Origin", "https://www.jiosaavn.com")
                .build()

            httpClient().newCall(headReq).execute().use { response ->
                if (response.isSuccessful) {
                    return UrlProbeResult(true, response.code, "HEAD ${response.code}")
                }
                if (response.code == 405 || response.code == 403 || response.code == 400) {
                    val rangeReq = Request.Builder()
                        .url(url)
                        .get()
                        .header("Range", "bytes=0-1023")
                        .header("User-Agent", BROWSER_USER_AGENT)
                        .header("Referer", "https://www.jiosaavn.com/")
                        .header("Origin", "https://www.jiosaavn.com")
                        .build()
                    return httpClient().newCall(rangeReq).execute().use { rangeRes ->
                        val ok = rangeRes.isSuccessful || rangeRes.code == 206
                        UrlProbeResult(
                            accessible = ok,
                            httpCode = rangeRes.code,
                            summary = "HEAD ${response.code}->Range ${rangeRes.code}",
                        )
                    }
                }
                UrlProbeResult(false, response.code, "HEAD ${response.code}")
            }
        } catch (t: Throwable) {
            UrlProbeResult(false, null, "${t.javaClass.simpleName}:${t.message}", t)
        }
    }

    private data class HttpJsonResult(
        val code: Int,
        val body: String?,
        val summary: String,
        val cause: Throwable? = null,
    )

    private fun executeJsonGet(url: String): HttpJsonResult {
        return try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", BROWSER_USER_AGENT)
                .header("Accept", "application/json, text/plain, */*")
                .header("Accept-Language", "en-US,en;q=0.9")
                .header("Origin", "https://www.jiosaavn.com")
                .header("Referer", "https://www.jiosaavn.com/")
                .build()

            httpClient().newCall(request).execute().use { response ->
                val rawBody = response.body?.string()
                if (!response.isSuccessful) {
                    val snippet = rawBody.orEmpty().take(160).replace("\n", " ")
                    HttpJsonResult(
                        code = response.code,
                        body = null,
                        summary = "HTTP ${response.code} ${response.message}${if (snippet.isNotBlank()) " ($snippet)" else ""}",
                    )
                } else {
                    HttpJsonResult(response.code, rawBody, "HTTP ${response.code}")
                }
            }
        } catch (t: Throwable) {
            HttpJsonResult(0, null, "${t.javaClass.simpleName}: ${t.message}", t)
        }
    }

    internal fun parseJsonSafely(rawBody: String): JSONObject? {
        val startIdx = rawBody.indexOf('{')
        val endIdx = rawBody.lastIndexOf('}')
        if (startIdx < 0 || endIdx <= startIdx) return null
        val cleaned = rawBody.substring(startIdx, endIdx + 1)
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

    internal fun parseTrackObject(obj: JSONObject): SaavnTrackMatch? {
        val id = obj.optString("id").trim()
        val rawTitle = obj.optString("title").takeIf { it.isNotBlank() }
            ?: obj.optString("song")
        val title = rawTitle.unescapeHtmlEntities().trim()
        if (id.isBlank() || title.isBlank()) return null

        val subtitle = obj.optString("subtitle").unescapeHtmlEntities().trim()
        val moreInfo = obj.optJSONObject("more_info")

        val encryptedUrl = (
            moreInfo?.optString("encrypted_media_url")?.takeIf { it.isNotBlank() }
                ?: obj.optString("encrypted_media_url").takeIf { it.isNotBlank() }
                ?: ""
            ).trim()

        val has320 = moreInfo?.optString("320kbps")?.equals("true", ignoreCase = true) == true ||
            moreInfo?.optBoolean("320kbps", false) == true ||
            obj.optString("320kbps").equals("true", ignoreCase = true) ||
            obj.optBoolean("320kbps", false)

        val durationSec = moreInfo?.optString("duration")?.toIntOrNull()?.takeIf { it > 0 }
            ?: moreInfo?.optInt("duration", 0)?.takeIf { it > 0 }
            ?: obj.optString("duration").toIntOrNull()?.takeIf { it > 0 }
            ?: obj.optInt("duration", 0).takeIf { it > 0 }
            ?: 0

        val album = (
            moreInfo?.optString("album")?.takeIf { it.isNotBlank() }
                ?: obj.optString("album").takeIf { it.isNotBlank() }
                ?: ""
            )
            .unescapeHtmlEntities()
            .trim()
            .takeIf { it.isNotBlank() }

        val language = (
            moreInfo?.optString("language")?.takeIf { it.isNotBlank() }
                ?: obj.optString("language").takeIf { it.isNotBlank() }
                ?: ""
            ).trim()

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
            val singersArr = artistMap?.optJSONArray("singers")
            if (singersArr != null) {
                for (i in 0 until singersArr.length()) {
                    val name = singersArr.optJSONObject(i)?.optString("name")?.unescapeHtmlEntities()?.trim()
                    if (!name.isNullOrBlank()) collected.add(name)
                }
            }
        }

        if (collected.isEmpty()) {
            val primaryText = (
                moreInfo?.optString("primary_artists")?.takeIf { it.isNotBlank() }
                    ?: root.optString("primary_artists").takeIf { it.isNotBlank() }
                    ?: moreInfo?.optString("singers")?.takeIf { it.isNotBlank() }
                    ?: root.optString("singers").takeIf { it.isNotBlank() }
                    ?: ""
                ).unescapeHtmlEntities()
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
