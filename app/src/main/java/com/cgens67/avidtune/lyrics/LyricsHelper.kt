package com.cgens67.avidtune.lyrics

import android.content.Context
import android.util.LruCache
import com.cgens67.avidtune.constants.LyricsProviderOrderKey
import com.cgens67.avidtune.db.entities.LyricsEntity.Companion.LYRICS_NOT_FOUND
import com.cgens67.avidtune.local.LocalAudioTagReader
import com.cgens67.avidtune.local.isLocalMediaId
import com.cgens67.avidtune.local.unwrapLocalMediaUri
import com.cgens67.avidtune.models.MediaMetadata
import com.cgens67.avidtune.utils.dataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import timber.log.Timber
import java.util.Collections
import javax.inject.Inject

class LyricsHelper
@Inject
constructor(
    @ApplicationContext private val context: Context,
) {
    private val allProviders = listOf(
        AvidLyricsProvider, // 1
        LyricsPlusProvider, // 2
        PaxsenixLyricsProvider, // 3
        BiniLyricsProvider, // 4
        LrcRedLyricsProvider, // 5
        BetterLyricsProvider, // 6
        SimpMusicLyricsProvider, // 7
        MusixmatchLyricsProvider, // 8
        LrcLibLyricsProvider, // 9
        KuGouLyricsProvider, // 10
        NetEaseLyricsProvider, // 11
        UnisonLyricsProvider, // 12
        GeniusLyricsProvider, // 13
        YouTubeSubtitleLyricsProvider, // 14
        YouTubeLyricsProvider // 15
    )

    private suspend fun getOrderedProviders(): List<LyricsProvider> {
        val orderStr = context.dataStore.data.first()[LyricsProviderOrderKey]
        return if (orderStr == null) {
            allProviders
        } else {
            val orderNames = orderStr.split(",")
            val ordered = orderNames.mapNotNull { name -> allProviders.find { it.name == name } }
            val missing = allProviders.filter { it !in ordered }
            ordered + missing
        }
    }

    private val cache = LruCache<String, List<LyricsResult>>(MAX_CACHE_SIZE)

    suspend fun getLyrics(mediaMetadata: MediaMetadata): LyricsResult {
        val cached = cache.get(mediaMetadata.id)?.firstOrNull()
        if (cached != null) {
            return cached
        }

        unwrapLocalMediaUri(mediaMetadata.id)?.let { localUri ->
            val embedded = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                com.cgens67.avidtune.local.LocalAudioTagReader.extractEmbeddedLyrics(context, localUri)
            }
            if (!embedded.isNullOrBlank()) {
                val result = LyricsResult("Embedded", embedded)
                cache.put(mediaMetadata.id, listOf(result))
                return result
            }
        }
        
        val lyricsProviders = getOrderedProviders()
        
        lyricsProviders.forEach { provider ->
            if (provider.isEnabled(context)) {
                try {
                    val result = withTimeoutOrNull(PROVIDER_TIMEOUT_MS) {
                        provider.getLyrics(
                            mediaMetadata.id,
                            mediaMetadata.title,
                            mediaMetadata.artists.joinToString { it.name },
                            mediaMetadata.duration,
                        )
                    }

                    if (result == null) {
                        Timber.w("Lyrics provider ${provider.name} timed out after ${PROVIDER_TIMEOUT_MS}ms")
                    } else {
                        result.onSuccess { lyrics ->
                            if (lyrics.isNotBlank() && lyrics != LYRICS_NOT_FOUND) {
                                val lyricsResult = LyricsResult(provider.name, lyrics)
                                cache.put(mediaMetadata.id, listOf(lyricsResult))
                                return lyricsResult
                            }
                        }.onFailure {
                            // Suppress failure and continue to the next provider
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    Timber.e(e, "Error fetching lyrics from ${provider.name}")
                }
            }
        }
        return LyricsResult("Unknown", LYRICS_NOT_FOUND)
    }

    suspend fun getAllLyrics(
        mediaId: String,
        songTitle: String,
        songArtists: String,
        duration: Int,
        callback: (LyricsResult) -> Unit,
    ) {
        val cacheKey = if (com.cgens67.avidtune.local.isLocalMediaId(mediaId)) {
            mediaId
        } else {
            "$songArtists-$songTitle".replace(" ", "")
        }
        cache.get(cacheKey)?.let { results ->
            results.forEach {
                callback(it)
            }
            return
        }

        val allResult = Collections.synchronizedList(mutableListOf<LyricsResult>())

        unwrapLocalMediaUri(mediaId)?.let { localUri ->
            val embedded = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                com.cgens67.avidtune.local.LocalAudioTagReader.extractEmbeddedLyrics(context, localUri)
            }
            if (!embedded.isNullOrBlank()) {
                val result = LyricsResult("Embedded", embedded)
                allResult += result
                callback(result)
            }
        }

        val lyricsProviders = getOrderedProviders()
        
        lyricsProviders.forEach { provider ->
            if (provider.isEnabled(context)) {
                try {
                    withTimeoutOrNull(PROVIDER_TIMEOUT_MS) {
                        provider.getAllLyrics(mediaId, songTitle, songArtists, duration) { lyrics ->
                            if (lyrics.isNotBlank() && lyrics != LYRICS_NOT_FOUND) {
                                val result = LyricsResult(provider.name, lyrics)
                                allResult += result
                                callback(result)
                            }
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    Timber.e(e, "Error fetching all lyrics from ${provider.name}")
                }
            }
        }
        cache.put(cacheKey, synchronized(allResult) { allResult.toList() })
    }

    companion object {
        private const val MAX_CACHE_SIZE = 3
        private const val PROVIDER_TIMEOUT_MS = 12000L
    }
}

data class LyricsResult(
    val providerName: String,
    val lyrics: String,
)