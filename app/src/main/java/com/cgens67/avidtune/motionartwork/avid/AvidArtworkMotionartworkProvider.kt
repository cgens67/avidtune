package com.cgens67.avidtune.motionartwork.avid

import com.cgens67.avidtune.motionartwork.Motionartwork
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.head
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.coroutineContext

/**
 * Resolves community-driven looping animated album artworks (.m3u8 and .mp4) from:
 * https://github.com/cgens67/avidtune-artworks
 *
 * Hierarchy (checks .m3u8 first, then .mp4 for each candidate):
 * 1. albums/artists/{artist_slug}/{playlistId}  (OLAK5uy_... only, case-sensitive)
 * 2. albums/artists/{artist_slug}/{album_title_slug}
 * 3. albums/artists/{artist_slug}/{albumId}     (case-sensitive)
 * 4. albums/artists/{artist_slug}/{track_title_slug} (for singles/EPs)
 * 5. albums/{playlistId}
 * 6. albums/{album_title_slug}
 * 7. albums/{albumId}
 * 8. albums/{track_title_slug}
 */
object AvidArtworkMotionartworkProvider {
    private const val RAW_BASE_URL =
        "https://raw.githubusercontent.com/cgens67/avidtune-artworks/main/"
    private const val MISS_SENTINEL = ""

    private val cache = ConcurrentHashMap<String, String>()

    private val client by lazy {
        HttpClient(OkHttp) {
            install(HttpTimeout) {
                requestTimeoutMillis = 4000
                connectTimeoutMillis = 3000
            }
            expectSuccess = false
        }
    }

    fun clearCache() {
        cache.clear()
    }

    fun toSlug(raw: String): String {
        val normalized = Normalizer.normalize(raw, Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        return normalized.lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
    }

    fun titleSlugCandidates(rawTitle: String?): List<String> {
        if (rawTitle.isNullOrBlank()) return emptyList()
        val trimmed = rawTitle.trim()
        val withoutSuffix = trimmed
            .replace(Regex("\\s*-\\s*(Single|EP)$", RegexOption.IGNORE_CASE), "")
            .trim()
        val withoutParens = withoutSuffix
            .substringBefore("(")
            .substringBefore("[")
            .trim()

        return buildList {
            toSlug(withoutParens).takeIf { it.isNotBlank() }?.let(::add)
            toSlug(withoutSuffix).takeIf { it.isNotBlank() }?.let(::add)
            toSlug(trimmed).takeIf { it.isNotBlank() }?.let(::add)
        }.distinct()
    }

    fun validAlbumPlaylistId(playlistId: String?): String? {
        val trimmed = playlistId?.trim().orEmpty()
        return trimmed.takeIf { it.startsWith("OLAK5uy_") }
    }

    private suspend fun urlExists(url: String): Boolean {
        return try {
            val response = client.head(url)
            response.status == HttpStatusCode.OK
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    suspend fun getMotionArtwork(
        artistName: String?,
        albumId: String?,
        playlistId: String?,
        albumTitle: String?,
        trackTitle: String?,
    ): Motionartwork? {
        val artistSlug = artistName?.trim()?.takeIf { it.isNotBlank() }?.let(::toSlug)?.takeIf { it.isNotBlank() }
        val validPlaylistId = validAlbumPlaylistId(playlistId)
        val cleanAlbumId = albumId?.trim()?.takeIf { it.isNotBlank() }
        val albumSlugs = titleSlugCandidates(albumTitle)
        val trackSlugs = titleSlugCandidates(trackTitle)

        if (validPlaylistId == null && cleanAlbumId == null && albumSlugs.isEmpty() && trackSlugs.isEmpty()) {
            return null
        }

        val cacheKey = buildString {
            append(artistSlug.orEmpty())
            append('|')
            append(validPlaylistId.orEmpty())
            append('|')
            append(cleanAlbumId.orEmpty())
            append('|')
            append(albumSlugs.joinToString(","))
            append('|')
            append(trackSlugs.joinToString(","))
        }

        cache[cacheKey]?.let { cached ->
            if (cached == MISS_SENTINEL) return null
            return Motionartwork(
                name = albumTitle ?: trackTitle,
                artist = artistName,
                albumId = cleanAlbumId,
                albumName = albumTitle,
                animated = cached,
            )
        }

        val candidateBases = buildList {
            if (artistSlug != null) {
                validPlaylistId?.let { add("albums/artists/$artistSlug/$it") }
                albumSlugs.forEach { add("albums/artists/$artistSlug/$it") }
                cleanAlbumId?.let { add("albums/artists/$artistSlug/$it") }
                trackSlugs.forEach { add("albums/artists/$artistSlug/$it") }
            }
            validPlaylistId?.let { add("albums/$it") }
            albumSlugs.forEach { add("albums/$it") }
            cleanAlbumId?.let { add("albums/$it") }
            trackSlugs.forEach { add("albums/$it") }
        }.distinct()

        for (base in candidateBases) {
            coroutineContext.ensureActive()
            val m3u8Url = "$RAW_BASE_URL$base.m3u8"
            val mp4Url = "$RAW_BASE_URL$base.mp4"

            val foundUrl = coroutineScope {
                val m3u8Deferred = async { urlExists(m3u8Url) }
                val mp4Deferred = async { urlExists(mp4Url) }
                when {
                    m3u8Deferred.await() -> {
                        mp4Deferred.cancel()
                        m3u8Url
                    }
                    mp4Deferred.await() -> mp4Url
                    else -> null
                }
            }

            if (foundUrl != null) {
                cache[cacheKey] = foundUrl
                return Motionartwork(
                    name = albumTitle ?: trackTitle,
                    artist = artistName,
                    albumId = cleanAlbumId,
                    albumName = albumTitle,
                    animated = foundUrl,
                )
            }
        }

        cache[cacheKey] = MISS_SENTINEL
        return null
    }
}
