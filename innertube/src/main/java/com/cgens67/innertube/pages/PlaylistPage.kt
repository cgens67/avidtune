package com.cgens67.innertube.pages

import com.cgens67.innertube.models.Album
import com.cgens67.innertube.models.Artist
import com.cgens67.innertube.models.MusicResponsiveListItemRenderer
import com.cgens67.innertube.models.PlaylistItem
import com.cgens67.innertube.models.Run
import com.cgens67.innertube.models.SongItem
import com.cgens67.innertube.models.splitBySeparator
import com.cgens67.innertube.utils.parseTime
import timber.log.Timber

data class PlaylistPage(
    val playlist: PlaylistItem,
    val songs: List<SongItem>,
    val songsContinuation: String?,
    val continuation: String?,
) {
    companion object {
        fun ownerFromDetailSubtitle(runs: List<Run>?): Artist? = ownerFromByline(runs?.splitBySeparator()?.getOrNull(1))

        fun ownerFromByline(runs: List<Run>?): Artist? =
            PageHelper.extractArtists(runs).firstOrNull()
                ?: runs
                    ?.splitBySeparator()
                    ?.firstNotNullOfOrNull { segment ->
                        val firstRun = segment.firstOrNull() ?: return@firstNotNullOfOrNull null
                        if (firstRun.navigationEndpoint == null &&
                            !PageHelper.isInvalidArtistToken(firstRun.text) &&
                            !PodcastPage.isNonAuthorMetadata(firstRun.text)
                        ) {
                            Artist(firstRun.text.trim(), null)
                        } else null
                    }

        fun fromMusicResponsiveListItemRenderer(renderer: MusicResponsiveListItemRenderer): SongItem? {
            val libraryTokens = PageHelper.extractLibraryTokensFromMenuItems(renderer.menu?.menuRenderer?.items)

            val secondaryLineRuns =
                renderer.flexColumns
                    .getOrNull(1)
                    ?.musicResponsiveListItemFlexColumnRenderer
                    ?.text
                    ?.runs

            val title =
                renderer.flexColumns
                    .firstOrNull()
                    ?.musicResponsiveListItemFlexColumnRenderer
                    ?.text
                    ?.runs
                    ?.firstOrNull()
                    ?.text ?: return null

            if (secondaryLineRuns == null) {
                Timber.w("PlaylistPage.fromMusicResponsiveListItemRenderer: Song '$title' - NO SECONDARY LINE (flexColumns[1] is null)")
            }

            val artists = PageHelper.extractArtistsFromSegments(secondaryLineRuns).ifEmpty {
                if (renderer.isEpisode) {
                    PodcastPage.extractPodcastByline(secondaryLineRuns)
                } else {
                    emptyList()
                }
            }.ifEmpty {
                if (renderer.isEpisode) {
                    emptyList()
                } else {
                    val candidateSegments = secondaryLineRuns?.splitBySeparator().orEmpty()
                    val fallbackText = candidateSegments.firstNotNullOfOrNull { segment ->
                        val hasNonArtistEndpoint = segment.any { run ->
                            val ep = run.navigationEndpoint?.browseEndpoint
                            val browseId = ep?.browseId
                            ep?.isAlbumEndpoint == true ||
                                ep?.isPodcastEndpoint == true ||
                                browseId?.startsWith("MPSP") == true ||
                                browseId?.startsWith("MPREb_") == true
                        }
                        if (hasNonArtistEndpoint) return@firstNotNullOfOrNull null
                        val joined = segment.joinToString("") { it.text }.trim()
                        joined.takeIf {
                            it.isNotBlank() &&
                                !PageHelper.isInvalidArtistToken(it) &&
                                !PodcastPage.isNonAuthorMetadata(it)
                        }
                    }
                    if (!fallbackText.isNullOrBlank()) {
                        PageHelper.splitArtistNames(fallbackText).map { Artist(it, null) }
                    } else emptyList()
                }
            }

            return SongItem(
                id = renderer.videoId ?: return null,
                title = title,
                artists = artists,
                album =
                    renderer.flexColumns.getOrNull(2)?.musicResponsiveListItemFlexColumnRenderer?.text?.runs?.firstOrNull()?.let {
                        Album(
                            name = it.text,
                            id = it.navigationEndpoint?.browseEndpoint?.browseId ?: return@let null,
                        )
                    },
                duration =
                    renderer.fixedColumns
                        ?.firstOrNull()
                        ?.musicResponsiveListItemFlexColumnRenderer
                        ?.text
                        ?.runs
                        ?.firstOrNull()
                        ?.text
                        ?.parseTime()
                        ?: PageHelper.extractDuration(secondaryLineRuns)
                        ?: if (renderer.isEpisode) PodcastPage.extractEpisodeSubtitleMetadata(secondaryLineRuns).duration else null,
                musicVideoType = renderer.musicVideoType,
                thumbnail = renderer.thumbnail?.getThumbnailUrl() ?: return null,
                explicit =
                    renderer.badges?.find {
                        it.musicInlineBadgeRenderer?.icon?.iconType == "MUSIC_EXPLICIT_BADGE"
                    } != null,
                endpoint =
                    renderer.overlay
                        ?.musicItemThumbnailOverlayRenderer
                        ?.content
                        ?.musicPlayButtonRenderer
                        ?.playNavigationEndpoint
                        ?.watchEndpoint
                        ?: renderer.navigationEndpoint?.watchEndpoint,
                setVideoId = renderer.playlistSetVideoId,
                libraryAddToken = libraryTokens.addToken,
                libraryRemoveToken = libraryTokens.removeToken,
                isEpisode = renderer.isEpisode,
            )
        }
    }
}