package com.cgens67.avidtune.utils

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import org.jsoup.parser.Parser
import java.net.URLDecoder
import java.util.concurrent.TimeUnit

object Updater {
    private val client = HttpClient()
    private val okHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private const val REPO_OWNER = "cgens67"
    private const val REPO_NAME = "AvidTune"
    private const val WEB_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    var lastCheckTime = -1L
        private set

    suspend fun getLatestVersionName(): Result<String> =
        runCatching {
            val tag = fetchLatestReleaseTag(includePrerelease = false)
                ?: throw IllegalStateException("Unable to resolve latest release")
            lastCheckTime = System.currentTimeMillis()
            tag
        }

    suspend fun fetchLatestReleaseTag(includePrerelease: Boolean = false): String? = withContext(Dispatchers.IO) {
        if (!includePrerelease) {
            // Following github.com/.../releases/latest redirect avoids api.github.com 60 req/hr 403 limits
            runCatching {
                val request = Request.Builder()
                    .url("https://github.com/$REPO_OWNER/$REPO_NAME/releases/latest")
                    .header("User-Agent", WEB_USER_AGENT)
                    .build()
                okHttpClient.newCall(request).execute().use { response ->
                    val finalUrl = response.request.url.toString()
                    if (finalUrl.contains("/releases/tag/")) {
                        val rawTag = finalUrl.substringAfter("/releases/tag/").substringBefore("?").substringBefore("#")
                        val decoded = URLDecoder.decode(rawTag, "UTF-8").trim()
                        if (decoded.isNotBlank() && !decoded.removePrefix("v").contains("-")) {
                            return@withContext decoded
                        }
                    }
                }
            }
        }

        val releases = fetchReleasesJsonArray(okHttpClient).getOrNull()
        if (releases != null) {
            for (i in 0 until releases.length()) {
                val obj = releases.optJSONObject(i) ?: continue
                val isPre = obj.optBoolean("prerelease", false)
                if (includePrerelease == isPre) {
                    val tag = obj.optString("tag_name", "").trim()
                    if (tag.isNotBlank()) return@withContext tag
                }
            }
        }

        runCatching {
            val apiUrl = if (includePrerelease) {
                "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases?per_page=10"
            } else {
                "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"
            }
            val body = client.get(apiUrl).bodyAsText()
            if (includePrerelease) {
                val arr = JSONArray(body)
                for (i in 0 until arr.length()) {
                    val rel = arr.getJSONObject(i)
                    if (rel.optBoolean("prerelease", false)) {
                        return@runCatching rel.getString("tag_name")
                    }
                }
                null
            } else {
                JSONObject(body).optString("tag_name").takeIf { it.isNotBlank() }
                    ?: JSONObject(body).optString("name").takeIf { it.isNotBlank() }
            }
        }.getOrNull()
    }

    /**
     * Fetches GitHub releases reliably. Tries api.github.com first, and on HTTP 403 rate limits
     * or other API errors transparently falls back to GitHub web releases HTML and Atom feeds.
     */
    fun fetchReleasesJsonArray(
        httpClient: OkHttpClient = okHttpClient,
        forceNetwork: Boolean = false,
    ): Result<JSONArray> = runCatching {
        val apiResult = runCatching {
            val reqBuilder = Request.Builder()
                .url("https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases?per_page=100")
                .header("User-Agent", WEB_USER_AGENT)
                .header("Accept", "application/vnd.github+json")
            if (forceNetwork) reqBuilder.cacheControl(CacheControl.FORCE_NETWORK)
            httpClient.newCall(reqBuilder.build()).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string().orEmpty()
                    val array = JSONArray(body)
                    if (array.length() > 0) return@runCatching array
                }
                null
            }
        }.getOrNull()

        if (apiResult != null) return@runCatching apiResult

        // Fallback 1: Multi-page direct HTML scraping of github.com/.../releases (fetches all pages/releases)
        val htmlArray = fetchReleasesFromHtmlOnly(httpClient, forceNetwork)
        if (htmlArray != null && htmlArray.length() > 0) {
            return@runCatching htmlArray
        }

        // Fallback 2: GitHub Releases Atom feed + Releases HTML page for pre-release flags
        val htmlPrereleaseMap = fetchPrereleaseFlagsFromHtml(httpClient, forceNetwork)
        val atomArray = fetchReleasesFromAtom(httpClient, htmlPrereleaseMap, forceNetwork)
        if (atomArray != null && atomArray.length() > 0) {
            return@runCatching atomArray
        }

        throw IllegalStateException("GitHub releases temporarily unavailable")
    }

    /**
     * Fetches GitHub commits reliably. Tries api.github.com first, and on HTTP 403 rate limits
     * or other API errors transparently falls back to commits.atom / commits/main.atom.
     */
    fun fetchCommitsJsonArray(
        httpClient: OkHttpClient = okHttpClient,
        forceNetwork: Boolean = false,
    ): Result<JSONArray> = runCatching {
        val apiResult = runCatching {
            val reqBuilder = Request.Builder()
                .url("https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/commits?per_page=50")
                .header("User-Agent", WEB_USER_AGENT)
                .header("Accept", "application/vnd.github+json")
            if (forceNetwork) reqBuilder.cacheControl(CacheControl.FORCE_NETWORK)
            httpClient.newCall(reqBuilder.build()).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string().orEmpty()
                    val array = JSONArray(body)
                    if (array.length() > 0) return@runCatching array
                }
                null
            }
        }.getOrNull()

        if (apiResult != null) return@runCatching apiResult

        val atomUrls = listOf(
            "https://github.com/$REPO_OWNER/$REPO_NAME/commits.atom",
            "https://github.com/$REPO_OWNER/$REPO_NAME/commits/main.atom",
        )
        var lastError: Exception? = null
        for (atomUrl in atomUrls) {
            val parsed = runCatching {
                val reqBuilder = Request.Builder()
                    .url(atomUrl)
                    .header("User-Agent", WEB_USER_AGENT)
                    .header("Accept", "application/atom+xml, application/xml, text/xml")
                if (forceNetwork) reqBuilder.cacheControl(CacheControl.FORCE_NETWORK)
                httpClient.newCall(reqBuilder.build()).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("HTTP ${response.code}: ${response.message}")
                    }
                    val xml = response.body?.string().orEmpty()
                    val doc = Jsoup.parse(xml, "", Parser.xmlParser())
                    val entries = doc.select("entry")
                    val out = JSONArray()
                    for (entry in entries) {
                        val idText = entry.selectFirst("id")?.text()?.trim().orEmpty()
                        val htmlUrl = entry.selectFirst("link[href]")?.attr("href")?.trim().orEmpty()
                        val sha = htmlUrl.substringAfterLast("/commit/", "")
                            .ifBlank { idText.substringAfterLast("/") }
                            .ifBlank { continue }

                        val message = entry.selectFirst("title")?.text()?.trim().orEmpty()
                        val updated = entry.selectFirst("updated")?.text()?.trim().orEmpty()
                        val authorName = entry.selectFirst("author > name")?.text()?.trim().orEmpty()
                        val authorUri = entry.selectFirst("author > uri")?.text()?.trim().orEmpty()
                        val authorLogin = authorUri.substringAfterLast("/").takeIf { it.isNotBlank() }
                        val avatarUrl = entry.selectFirst("media|thumbnail, thumbnail")?.attr("url")?.trim()
                            ?.takeIf { it.isNotBlank() }

                        val commitObj = JSONObject().apply {
                            put("message", message)
                            put("author", JSONObject().apply {
                                put("name", authorName)
                                put("date", updated)
                            })
                        }
                        val itemObj = JSONObject().apply {
                            put("sha", sha)
                            put("html_url", htmlUrl.ifBlank { "https://github.com/$REPO_OWNER/$REPO_NAME/commit/$sha" })
                            put("commit", commitObj)
                            if (authorLogin != null || avatarUrl != null) {
                                put("author", JSONObject().apply {
                                    if (authorLogin != null) put("login", authorLogin)
                                    if (avatarUrl != null) put("avatar_url", avatarUrl)
                                })
                            }
                        }
                        out.put(itemObj)
                    }
                    if (out.length() == 0) {
                        throw IllegalStateException("Empty commits Atom feed")
                    }
                    out
                }
            }
            parsed.getOrNull()?.let { return@runCatching it }
            lastError = parsed.exceptionOrNull() as? Exception
        }

        throw (lastError ?: IllegalStateException("GitHub commits temporarily unavailable"))
    }

    private fun extractSingleReleaseTag(element: org.jsoup.nodes.Element): String? {
        val uniqueTags = element.select("a[href*=/releases/tag/]")
            .mapNotNull { link ->
                val raw = link.attr("href").substringAfter("/releases/tag/", "").substringBefore("?").substringBefore("#")
                runCatching { URLDecoder.decode(raw, "UTF-8") }.getOrNull()?.trim()?.takeIf { it.isNotBlank() }
            }
            .distinct()
        return if (uniqueTags.size == 1) uniqueTags.first() else null
    }

    private fun isPreReleaseCard(section: org.jsoup.nodes.Element, tagName: String): Boolean {
        val headerClone = section.clone()
        headerClone.select("div.markdown-body").remove()
        val labelText = headerClone.select("span.Label, span[title*=Pre-release], span[title*=Prerelease], [data-test-selector='prerelease-badge']").text()
        if (labelText.contains("Pre-release", ignoreCase = true) ||
            labelText.contains("Prerelease", ignoreCase = true)
        ) {
            return true
        }
        return tagName.removePrefix("v").contains("-")
    }

    private fun fetchPrereleaseFlagsFromHtml(
        httpClient: OkHttpClient,
        forceNetwork: Boolean = false,
    ): Map<String, Boolean> {
        return runCatching {
            val reqBuilder = Request.Builder()
                .url("https://github.com/$REPO_OWNER/$REPO_NAME/releases")
                .header("User-Agent", WEB_USER_AGENT)
            if (forceNetwork) reqBuilder.cacheControl(CacheControl.FORCE_NETWORK)
            httpClient.newCall(reqBuilder.build()).execute().use { response ->
                if (!response.isSuccessful) return@runCatching emptyMap()
                val html = response.body?.string().orEmpty()
                val doc = Jsoup.parse(html)
                val map = mutableMapOf<String, Boolean>()
                for (section in doc.select("section")) {
                    val tag = extractSingleReleaseTag(section) ?: continue
                    map[tag] = isPreReleaseCard(section, tag)
                }
                map
            }
        }.getOrDefault(emptyMap())
    }

    private fun fetchReleasesFromAtom(
        httpClient: OkHttpClient,
        htmlPrereleaseMap: Map<String, Boolean>,
        forceNetwork: Boolean = false,
    ): JSONArray? {
        return runCatching {
            val reqBuilder = Request.Builder()
                .url("https://github.com/$REPO_OWNER/$REPO_NAME/releases.atom")
                .header("User-Agent", WEB_USER_AGENT)
                .header("Accept", "application/atom+xml, application/xml, text/xml")
            if (forceNetwork) reqBuilder.cacheControl(CacheControl.FORCE_NETWORK)
            httpClient.newCall(reqBuilder.build()).execute().use { response ->
                if (!response.isSuccessful) return@runCatching null
                val xml = response.body?.string().orEmpty()
                val doc = Jsoup.parse(xml, "", Parser.xmlParser())
                val entries = doc.select("entry")
                val out = JSONArray()
                for (entry in entries) {
                    val href = entry.selectFirst("link[href]")?.attr("href")?.trim().orEmpty()
                    val rawTag = href.substringAfter("/releases/tag/", "")
                        .substringBefore("?")
                        .ifBlank { entry.selectFirst("id")?.text()?.substringAfterLast("/") ?: "" }
                    val tagName = runCatching { URLDecoder.decode(rawTag, "UTF-8") }.getOrDefault(rawTag).trim()
                    if (tagName.isBlank()) continue

                    val name = entry.selectFirst("title")?.text()?.trim()?.ifBlank { tagName } ?: tagName
                    val updated = entry.selectFirst("updated")?.text()?.trim().orEmpty()
                    val contentHtml = entry.selectFirst("content")?.text().orEmpty()
                    val bodyText = if (contentHtml.isNotBlank()) {
                        Jsoup.parse(contentHtml).wholeText().trim()
                    } else ""

                    val isPre = htmlPrereleaseMap[tagName]
                        ?: tagName.removePrefix("v").contains("-")

                    val assets = JSONArray().apply {
                        put(JSONObject().apply {
                            put("name", "changelog.json")
                            put(
                                "browser_download_url",
                                "https://github.com/$REPO_OWNER/$REPO_NAME/releases/download/$tagName/changelog.json"
                            )
                        })
                    }

                    out.put(JSONObject().apply {
                        put("tag_name", tagName)
                        put("name", name)
                        put("published_at", updated)
                        put("prerelease", isPre)
                        put("body", bodyText)
                        put("assets", assets)
                    })
                }
                out
            }
        }.getOrNull()
    }

    private fun fetchReleasesFromHtmlOnly(
        httpClient: OkHttpClient,
        forceNetwork: Boolean = false,
    ): JSONArray? {
        return runCatching {
            val out = JSONArray()
            val seen = mutableSetOf<String>()
            var page = 1
            val maxPages = 10

            while (page <= maxPages) {
                val url = if (page == 1) {
                    "https://github.com/$REPO_OWNER/$REPO_NAME/releases"
                } else {
                    "https://github.com/$REPO_OWNER/$REPO_NAME/releases?page=$page"
                }
                val reqBuilder = Request.Builder()
                    .url(url)
                    .header("User-Agent", WEB_USER_AGENT)
                if (forceNetwork) reqBuilder.cacheControl(CacheControl.FORCE_NETWORK)
                val html = httpClient.newCall(reqBuilder.build()).execute().use { response ->
                    if (!response.isSuccessful) null else response.body?.string()
                } ?: break

                val doc = Jsoup.parse(html)
                val sections = doc.select("section")
                var addedOnThisPage = 0

                for (section in sections) {
                    val tagName = extractSingleReleaseTag(section) ?: continue
                    if (!seen.add(tagName)) continue

                    val title = section.selectFirst("h1, h2, a.Link--primary")?.text()?.trim()?.ifBlank { tagName } ?: tagName
                    val dateTime = section.selectFirst("relative-time[datetime]")?.attr("datetime")?.trim().orEmpty()
                    val isPre = isPreReleaseCard(section, tagName)
                    val bodyText = section.selectFirst("div.markdown-body")?.wholeText()?.trim().orEmpty()

                    val assets = JSONArray().apply {
                        put(JSONObject().apply {
                            put("name", "changelog.json")
                            put(
                                "browser_download_url",
                                "https://github.com/$REPO_OWNER/$REPO_NAME/releases/download/$tagName/changelog.json"
                            )
                        })
                    }

                    out.put(JSONObject().apply {
                        put("tag_name", tagName)
                        put("name", title)
                        put("published_at", dateTime)
                        put("prerelease", isPre)
                        put("body", bodyText)
                        put("assets", assets)
                    })
                    addedOnThisPage++
                }

                val hasNext = doc.selectFirst("a.next_page[href], a[rel=next]") != null
                if (!hasNext || addedOnThisPage == 0) {
                    break
                }
                page++
            }
            if (out.length() > 0) out else null
        }.getOrNull()
    }
}
