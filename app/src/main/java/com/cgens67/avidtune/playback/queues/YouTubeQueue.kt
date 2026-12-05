package com.cgens67.avidtune.playback.queues

import androidx.media3.common.MediaItem
import com.cgens67.innertube.YouTube
import com.cgens67.innertube.models.WatchEndpoint
import com.cgens67.avidtune.extensions.toMediaItem
import com.cgens67.avidtune.models.MediaMetadata
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.withContext

class YouTubeQueue(
    private var endpoint: WatchEndpoint,
    override val preloadItem: MediaMetadata? = null,
    private val startPosition: Long = 0L,
    val isRadio: Boolean = false,
    val fallbackTitle: String? = null,
) : Queue {
    private var continuation: String? = null

    val isSongRadioQueue: Boolean
        get() = endpoint.playlistId == null || endpoint.playlistId?.startsWith("RDAMVM") == true

    override suspend fun getInitialStatus(): Queue.Status {
        val nextResult =
            withContext(IO) {
                YouTube.next(endpoint, continuation).getOrThrow()
            }
        endpoint = nextResult.endpoint
        continuation = nextResult.continuation

        val songTitle = preloadItem?.title
            ?: nextResult.items.getOrNull(nextResult.currentIndex ?: 0)?.title
            ?: nextResult.items.firstOrNull()?.title

        val resolvedTitle = when {
            isRadio -> nextResult.title?.takeIf { it.isNotBlank() } ?: fallbackTitle?.takeIf { it.isNotBlank() } ?: "Radio"
            nextResult.title.equals("Radio", ignoreCase = true) || isSongRadioQueue -> {
                if (!songTitle.isNullOrBlank()) "$songTitle Mix" else nextResult.title?.takeIf { it.isNotBlank() } ?: fallbackTitle
            }
            else -> nextResult.title?.takeIf { it.isNotBlank() }
                ?: fallbackTitle?.takeIf { it.isNotBlank() }
                ?: songTitle?.takeIf { it.isNotBlank() }?.let { "$it Mix" }
        }

        val preloadAlbum = preloadItem?.album?.let {
            com.cgens67.innertube.models.Album(name = it.title, id = it.id)
        }
        val preloadArtists = preloadItem?.artists?.mapNotNull { artist ->
            val artistId = artist.id?.takeIf { it.isNotBlank() }
            val isBadId = artistId != null && (
                artistId.startsWith("MPSP") ||
                    artistId.startsWith("MPREb_") ||
                    artistId == preloadAlbum?.id
                )
            val isUnlinkedAlbumMatch = artistId == null &&
                preloadAlbum != null &&
                artist.name.trim().equals(preloadAlbum.name.trim(), ignoreCase = true)
            if (isBadId || isUnlinkedAlbumMatch) null
            else com.cgens67.innertube.models.Artist(name = artist.name, id = artist.id)
        }.orEmpty()

        val enrichedItems = nextResult.items.map { item ->
            val isPreloaded = preloadItem != null && item.id == preloadItem.id
            val resolvedAlbum = item.album ?: if (isPreloaded) preloadAlbum else null
            val cleanedArtists = item.artists.filter { artist ->
                val artistId = artist.id?.takeIf { it.isNotBlank() }
                val isBadId = artistId != null && (
                    artistId.startsWith("MPSP") ||
                        artistId.startsWith("MPREb_") ||
                        artistId == resolvedAlbum?.id
                    )
                val isUnlinkedAlbumMatch = artistId == null &&
                    resolvedAlbum != null &&
                    artist.name.trim().equals(resolvedAlbum.name.trim(), ignoreCase = true)
                !isBadId && !isUnlinkedAlbumMatch
            }
            val resolvedArtists = if (cleanedArtists.isEmpty() && isPreloaded && preloadArtists.isNotEmpty()) {
                preloadArtists
            } else {
                cleanedArtists
            }
            if (resolvedAlbum != item.album || resolvedArtists != item.artists) {
                item.copy(album = resolvedAlbum, artists = resolvedArtists)
            } else {
                item
            }
        }

        return Queue.Status(
            title = resolvedTitle,
            items = enrichedItems.map { it.toMediaItem() },
            mediaItemIndex = nextResult.currentIndex ?: 0,
            position = startPosition,
        )
    }

    override fun hasNextPage(): Boolean = continuation != null

    override suspend fun nextPage(): List<MediaItem> {
        val nextResult =
            withContext(IO) {
                YouTube.next(endpoint, continuation).getOrThrow()
            }
        endpoint = nextResult.endpoint
        continuation = nextResult.continuation
        return nextResult.items.map { it.toMediaItem() }
    }

    companion object {
        fun radio(song: MediaMetadata, isRadio: Boolean = false) = YouTubeQueue(
            WatchEndpoint(
                videoId = song.id,
                playlistId = "RDAMVM${song.id}"
            ),
            song,
            isRadio = isRadio,
        )
    }
}