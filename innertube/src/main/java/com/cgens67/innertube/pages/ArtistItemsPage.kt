package com.cgens67.innertube.pages

import com.cgens67.innertube.models.Album
import com.cgens67.innertube.models.AlbumItem
import com.cgens67.innertube.models.ArtistItem
import com.cgens67.innertube.models.EpisodeItem
import com.cgens67.innertube.models.MusicResponsiveListItemRenderer
import com.cgens67.innertube.models.MusicShelfRenderer
import com.cgens67.innertube.models.MusicTwoRowItemRenderer
import com.cgens67.innertube.models.PlaylistItem
import com.cgens67.innertube.models.PodcastItem
import com.cgens67.innertube.models.SectionListRenderer
import com.cgens67.innertube.models.SongItem
import com.cgens67.innertube.models.YTItem
import com.cgens67.innertube.models.getContinuation
import com.cgens67.innertube.models.response.BrowseResponse
import com.cgens67.innertube.utils.parseTime

data class ArtistItemsPage(
    val title: String,
    val items: List<YTItem>,
    val continuation: String?,
) {
    companion object {
        private fun parseShelfItems(contents: List<MusicShelfRenderer.Content>?): List<YTItem> =
            contents.orEmpty().mapNotNull { content ->
                content.musicResponsiveListItemRenderer?.let(::fromMusicResponsiveListItemRenderer)
                    ?: content.musicMultiRowListItemRenderer?.let { PodcastPage.fromMusicMultiRowListItemRenderer(it) }
            }

        private fun parsePodcastCountText(
            runs: List<com.cgens67.innertube.models.Run>?,
            authorName: String?,
        ): String? {
            val rawCount = runs?.lastOrNull()?.text?.trim() ?: return null
            return rawCount.takeIf { text ->
                text.any { it.isDigit() } &&
                    !text.equals(authorName, ignoreCase = true) &&
                    !text.contains("view", ignoreCase = true) &&
                    !text.contains("play", ignoreCase = true) &&
                    !PodcastPage.isPublishDateText(text)
            }
        }

        fun fromBrowseResponse(response: BrowseResponse): ArtistItemsPage {
            val headerTitle = response.header?.musicHeaderRenderer?.title?.runs?.firstOrNull()?.text.orEmpty()
            val tabContent = response.contents?.singleColumnBrowseResultsRenderer?.tabs?.firstOrNull()?.tabRenderer?.content
                ?: response.contents?.twoColumnBrowseResultsRenderer?.tabs?.firstOrNull()?.tabRenderer?.content
            val rawSections = tabContent?.sectionListRenderer?.contents
                ?: response.contents?.sectionListRenderer?.contents
                ?: response.contents?.twoColumnBrowseResultsRenderer?.secondaryContents?.sectionListRenderer?.contents

            val candidateSections = rawSections.orEmpty().flatMap { section ->
                val nested = section.itemSectionRenderer?.contents.orEmpty().map { inner ->
                    SectionListRenderer.Content(
                        musicCarouselShelfRenderer = null,
                        musicShelfRenderer = inner.musicShelfRenderer,
                        musicCardShelfRenderer = null,
                        musicPlaylistShelfRenderer = inner.musicPlaylistShelfRenderer,
                        musicDescriptionShelfRenderer = null,
                        musicResponsiveHeaderRenderer = null,
                        musicEditablePlaylistDetailHeaderRenderer = null,
                        gridRenderer = inner.gridRenderer,
                        itemSectionRenderer = null,
                    )
                }
                listOf(section) + nested
            }

            val parsedPages = candidateSections.mapNotNull { sectionContent ->
                when {
                    sectionContent.gridRenderer != null -> ArtistItemsPage(
                        title = sectionContent.gridRenderer.header?.gridHeaderRenderer?.title?.runs?.firstOrNull()?.text ?: headerTitle,
                        items = sectionContent.gridRenderer.items.mapNotNull {
                            it.musicTwoRowItemRenderer?.let(::fromMusicTwoRowItemRenderer)
                        },
                        continuation = sectionContent.gridRenderer.continuations?.getContinuation(),
                    )
                    sectionContent.musicCarouselShelfRenderer != null -> ArtistItemsPage(
                        title = sectionContent.musicCarouselShelfRenderer.header?.musicCarouselShelfBasicHeaderRenderer?.title?.runs?.firstOrNull()?.text ?: headerTitle,
                        items = sectionContent.musicCarouselShelfRenderer.contents.mapNotNull {
                            it.musicTwoRowItemRenderer?.let(::fromMusicTwoRowItemRenderer)
                                ?: it.musicResponsiveListItemRenderer?.let(::fromMusicResponsiveListItemRenderer)
                                ?: it.musicMultiRowListItemRenderer?.let { multi -> PodcastPage.fromMusicMultiRowListItemRenderer(multi) }
                        },
                        continuation = null,
                    )
                    sectionContent.musicShelfRenderer != null -> ArtistItemsPage(
                        title = sectionContent.musicShelfRenderer.title?.runs?.firstOrNull()?.text ?: headerTitle,
                        items = parseShelfItems(sectionContent.musicShelfRenderer.contents),
                        continuation = sectionContent.musicShelfRenderer.continuations?.getContinuation()
                            ?: sectionContent.musicShelfRenderer.contents?.getContinuation(),
                    )
                    sectionContent.musicPlaylistShelfRenderer != null -> ArtistItemsPage(
                        title = headerTitle,
                        items = parseShelfItems(sectionContent.musicPlaylistShelfRenderer.contents),
                        continuation = sectionContent.musicPlaylistShelfRenderer.contents.getContinuation(),
                    )
                    else -> null
                }
            }

            return parsedPages.firstOrNull { it.items.isNotEmpty() }
                ?: parsedPages.firstOrNull()
                ?: ArtistItemsPage(title = headerTitle, items = emptyList(), continuation = null)
        }

        fun fromContinuationResponse(response: BrowseResponse): ArtistItemsContinuationPage {
            return when {
                response.continuationContents?.gridContinuation != null -> {
                    val cont = response.continuationContents.gridContinuation
                    val items = cont.items.mapNotNull {
                        it.musicTwoRowItemRenderer?.let(::fromMusicTwoRowItemRenderer)
                    }
                    ArtistItemsContinuationPage(
                        items = items,
                        continuation = if (items.isEmpty()) null else cont.continuations?.getContinuation(),
                    )
                }
                response.continuationContents?.musicPlaylistShelfContinuation != null -> {
                    val cont = response.continuationContents.musicPlaylistShelfContinuation
                    val items = parseShelfItems(cont.contents)
                    ArtistItemsContinuationPage(
                        items = items,
                        continuation = if (items.isEmpty()) null else cont.continuations?.getContinuation() ?: cont.contents.getContinuation(),
                    )
                }
                response.continuationContents?.musicShelfContinuation != null -> {
                    val cont = response.continuationContents.musicShelfContinuation
                    val items = parseShelfItems(cont.contents)
                    ArtistItemsContinuationPage(
                        items = items,
                        continuation = if (items.isEmpty()) null else cont.continuations?.getContinuation() ?: cont.contents?.getContinuation(),
                    )
                }
                else -> {
                    val cont = response.onResponseReceivedActions?.firstOrNull()?.appendContinuationItemsAction?.continuationItems
                    val items = parseShelfItems(cont)
                    ArtistItemsContinuationPage(
                        items = items,
                        continuation = if (items.isEmpty()) null else cont?.getContinuation(),
                    )
                }
            }
        }

        fun fromMusicResponsiveListItemRenderer(renderer: MusicResponsiveListItemRenderer): YTItem? {
            val browseId = renderer.navigationEndpoint?.browseEndpoint?.browseId
            return when {
                renderer.isPodcast || browseId?.startsWith("MPSP") == true -> {
                    val id = browseId ?: return null
                    val title = renderer.flexColumns.firstOrNull()
                        ?.musicResponsiveListItemFlexColumnRenderer?.text?.runs?.firstOrNull()?.text ?: return null
                    val subtitleRuns = renderer.flexColumns.getOrNull(1)
                        ?.musicResponsiveListItemFlexColumnRenderer?.text?.runs
                    val author = PodcastPage.extractPodcastByline(subtitleRuns).firstOrNull()
                    val libraryTokens = PageHelper.extractLibraryTokensFromMenuItems(renderer.menu?.menuRenderer?.items)
                    PodcastItem(
                        id = id,
                        title = title,
                        author = author,
                        episodeCountText = parsePodcastCountText(subtitleRuns, author?.name),
                        thumbnail = renderer.thumbnail?.getThumbnailUrl(),
                        playEndpoint = renderer.overlay?.musicItemThumbnailOverlayRenderer?.content
                            ?.musicPlayButtonRenderer?.playNavigationEndpoint?.watchPlaylistEndpoint,
                        shuffleEndpoint = renderer.menu?.menuRenderer?.items?.find {
                            it.menuNavigationItemRenderer?.icon?.iconType == "MUSIC_SHUFFLE"
                        }?.menuNavigationItemRenderer?.navigationEndpoint?.watchPlaylistEndpoint,
                        libraryAddToken = libraryTokens.addToken,
                        libraryRemoveToken = libraryTokens.removeToken,
                    )
                }
                renderer.isEpisode -> PodcastPage.fromMusicResponsiveListItemRenderer(renderer)
                renderer.isAlbum -> {
                    val id = browseId ?: return null
                    val title = renderer.flexColumns.firstOrNull()
                        ?.musicResponsiveListItemFlexColumnRenderer?.text?.runs?.firstOrNull()?.text ?: return null
                    val artists = PageHelper.extractArtists(
                        renderer.flexColumns.getOrNull(1)?.musicResponsiveListItemFlexColumnRenderer?.text?.runs
                    )
                    AlbumItem(
                        browseId = id,
                        playlistId = renderer.overlay?.musicItemThumbnailOverlayRenderer?.content
                            ?.musicPlayButtonRenderer?.playNavigationEndpoint?.watchPlaylistEndpoint?.playlistId ?: id,
                        title = title,
                        artists = artists,
                        year = renderer.flexColumns.getOrNull(1)
                            ?.musicResponsiveListItemFlexColumnRenderer?.text?.runs?.lastOrNull()?.text?.toIntOrNull(),
                        thumbnail = renderer.thumbnail?.getThumbnailUrl() ?: return null,
                        explicit = renderer.badges?.any {
                            it.musicInlineBadgeRenderer?.icon?.iconType == "MUSIC_EXPLICIT_BADGE"
                        } == true,
                    )
                }
                renderer.isPlaylist -> {
                    val id = browseId?.removePrefix("VL") ?: return null
                    val title = renderer.flexColumns.firstOrNull()
                        ?.musicResponsiveListItemFlexColumnRenderer?.text?.runs?.firstOrNull()?.text ?: return null
                    val subtitleRuns = renderer.flexColumns.getOrNull(1)
                        ?.musicResponsiveListItemFlexColumnRenderer?.text?.runs
                    PlaylistItem(
                        id = id,
                        title = title,
                        author = PlaylistPage.ownerFromByline(subtitleRuns),
                        songCountText = subtitleRuns?.lastOrNull()?.text,
                        thumbnail = renderer.thumbnail?.getThumbnailUrl(),
                        playEndpoint = renderer.overlay?.musicItemThumbnailOverlayRenderer?.content
                            ?.musicPlayButtonRenderer?.playNavigationEndpoint?.watchPlaylistEndpoint,
                        shuffleEndpoint = renderer.menu?.menuRenderer?.items?.find {
                            it.menuNavigationItemRenderer?.icon?.iconType == "MUSIC_SHUFFLE"
                        }?.menuNavigationItemRenderer?.navigationEndpoint?.watchPlaylistEndpoint,
                        radioEndpoint = renderer.menu?.menuRenderer?.items?.find {
                            it.menuNavigationItemRenderer?.icon?.iconType == "MIX"
                        }?.menuNavigationItemRenderer?.navigationEndpoint?.watchPlaylistEndpoint,
                    )
                }
                renderer.isArtist -> {
                    val id = browseId ?: return null
                    val title = renderer.flexColumns.firstOrNull()
                        ?.musicResponsiveListItemFlexColumnRenderer?.text?.runs?.firstOrNull()?.text ?: return null
                    ArtistItem(
                        id = id,
                        title = title,
                        thumbnail = renderer.thumbnail?.getThumbnailUrl(),
                        shuffleEndpoint = renderer.menu?.menuRenderer?.items?.find {
                            it.menuNavigationItemRenderer?.icon?.iconType == "MUSIC_SHUFFLE"
                        }?.menuNavigationItemRenderer?.navigationEndpoint?.watchPlaylistEndpoint,
                        radioEndpoint = renderer.menu?.menuRenderer?.items?.find {
                            it.menuNavigationItemRenderer?.icon?.iconType == "MIX"
                        }?.menuNavigationItemRenderer?.navigationEndpoint?.watchPlaylistEndpoint,
                    )
                }
                else -> {
                    val artists =
                        PageHelper.extractArtists(
                            renderer.flexColumns
                                .getOrNull(1)
                                ?.musicResponsiveListItemFlexColumnRenderer
                                ?.text
                                ?.runs,
                        )

                    val album = renderer.flexColumns.lastOrNull()
                        ?.musicResponsiveListItemFlexColumnRenderer?.text?.runs
                        ?.firstOrNull()?.let {
                            if (it.navigationEndpoint?.browseEndpoint?.browseId != null) {
                                Album(
                                    name = it.text,
                                    id = it.navigationEndpoint.browseEndpoint.browseId
                                )
                            } else null
                        }

                    val libraryTokens = PageHelper.extractLibraryTokensFromMenuItems(renderer.menu?.menuRenderer?.items)

                    SongItem(
                        id = renderer.playlistItemData?.videoId
                            ?: renderer.navigationEndpoint?.watchEndpoint?.videoId
                            ?: renderer.overlay?.musicItemThumbnailOverlayRenderer
                                ?.content?.musicPlayButtonRenderer
                                ?.playNavigationEndpoint?.watchEndpoint?.videoId
                            ?: renderer.flexColumns.firstOrNull()
                                ?.musicResponsiveListItemFlexColumnRenderer
                                ?.text?.runs?.firstOrNull()
                                ?.navigationEndpoint?.watchEndpoint?.videoId
                            ?: return null,
                        title = renderer.flexColumns.firstOrNull()
                            ?.musicResponsiveListItemFlexColumnRenderer?.text
                            ?.runs?.firstOrNull()?.text ?: return null,
                        artists = artists,
                        album = album,
                        duration =
                            renderer.fixedColumns
                                ?.firstOrNull()
                                ?.musicResponsiveListItemFlexColumnRenderer
                                ?.text
                                ?.runs
                                ?.firstOrNull()
                                ?.text
                                ?.parseTime(),
                        musicVideoType = renderer.musicVideoType,
                        thumbnail = renderer.thumbnail?.getThumbnailUrl() ?: return null,
                        explicit = renderer.badges?.find {
                            it.musicInlineBadgeRenderer?.icon?.iconType == "MUSIC_EXPLICIT_BADGE"
                        } != null,
                        endpoint = renderer.overlay?.musicItemThumbnailOverlayRenderer?.content?.musicPlayButtonRenderer?.playNavigationEndpoint?.watchEndpoint,
                        libraryAddToken = libraryTokens.addToken,
                        libraryRemoveToken = libraryTokens.removeToken,
                        isEpisode = renderer.isEpisode
                    )
                }
            }
        }

        fun fromMusicTwoRowItemRenderer(renderer: MusicTwoRowItemRenderer): YTItem? {
            val browseId = renderer.navigationEndpoint.browseEndpoint?.browseId
            return when {
                renderer.isAlbum -> AlbumItem(
                    browseId = browseId ?: return null,
                    playlistId = renderer.thumbnailOverlay?.musicItemThumbnailOverlayRenderer
                        ?.content?.musicPlayButtonRenderer?.playNavigationEndpoint
                        ?.anyWatchEndpoint?.playlistId ?: return null,
                    title = renderer.title.runs?.firstOrNull()?.text ?: return null,
                    artists = null,
                    year = renderer.subtitle?.runs?.lastOrNull()?.text?.toIntOrNull(),
                    thumbnail = renderer.thumbnailRenderer.getThumbnailUrl() ?: return null,
                    explicit = renderer.subtitleBadges?.find {
                        it.musicInlineBadgeRenderer?.icon?.iconType == "MUSIC_EXPLICIT_BADGE"
                    } != null
                )
                renderer.isSong -> {
                    val title = renderer.title.runs?.firstOrNull()?.text ?: return null
                    val videoId = renderer.navigationEndpoint.watchEndpoint?.videoId ?: return null
                    val artists = PageHelper.extractArtists(renderer.subtitle?.runs)

                    SongItem(
                        id = videoId,
                        title = title,
                        artists = artists,
                        album = null,
                        duration = null,
                        musicVideoType = renderer.musicVideoType,
                        thumbnail = renderer.thumbnailRenderer.getThumbnailUrl() ?: return null,
                        endpoint = renderer.navigationEndpoint.watchEndpoint
                    )
                }
                renderer.isPodcast || browseId?.startsWith("MPSP") == true -> {
                    val id = browseId ?: return null
                    val title = renderer.title.runs?.firstOrNull()?.text ?: return null
                    val author = PodcastPage.extractPodcastByline(renderer.subtitle?.runs).firstOrNull()
                    val libraryTokens = PageHelper.extractLibraryTokensFromMenuItems(renderer.menu?.menuRenderer?.items)
                    PodcastItem(
                        id = id,
                        title = title,
                        author = author,
                        episodeCountText = parsePodcastCountText(renderer.subtitle?.runs, author?.name),
                        thumbnail = renderer.thumbnailRenderer.getThumbnailUrl(),
                        playEndpoint = renderer.thumbnailOverlay
                            ?.musicItemThumbnailOverlayRenderer?.content
                            ?.musicPlayButtonRenderer?.playNavigationEndpoint
                            ?.watchPlaylistEndpoint,
                        shuffleEndpoint = renderer.menu?.menuRenderer?.items?.find {
                            it.menuNavigationItemRenderer?.icon?.iconType == "MUSIC_SHUFFLE"
                        }?.menuNavigationItemRenderer?.navigationEndpoint?.watchPlaylistEndpoint,
                        libraryAddToken = libraryTokens.addToken,
                        libraryRemoveToken = libraryTokens.removeToken,
                    )
                }
                renderer.isEpisode -> {
                    val videoId = renderer.thumbnailOverlay
                        ?.musicItemThumbnailOverlayRenderer?.content
                        ?.musicPlayButtonRenderer?.playNavigationEndpoint
                        ?.watchEndpoint?.videoId
                        ?: renderer.navigationEndpoint.watchEndpoint?.videoId
                        ?: return null
                    val subtitleMetadata = PodcastPage.extractEpisodeSubtitleMetadata(renderer.subtitle?.runs)
                    EpisodeItem(
                        id = videoId,
                        title = renderer.title.runs?.firstOrNull()?.text ?: return null,
                        author = PodcastPage.extractPodcastByline(renderer.subtitle?.runs).firstOrNull(),
                        duration = subtitleMetadata.duration,
                        thumbnail = renderer.thumbnailRenderer.getThumbnailUrl() ?: return null,
                        endpoint = com.cgens67.innertube.models.WatchEndpoint(videoId = videoId),
                        publishDateText = subtitleMetadata.publishDateText,
                        views = PageHelper.extractViews(renderer.subtitle?.runs),
                    )
                }
                renderer.isArtist -> ArtistItem(
                    id = browseId ?: return null,
                    title = renderer.title.runs?.lastOrNull()?.text ?: return null,
                    thumbnail = renderer.thumbnailRenderer.getThumbnailUrl(),
                    channelId = renderer.menu?.menuRenderer?.items?.find {
                        it.toggleMenuServiceItemRenderer?.defaultIcon?.iconType == "SUBSCRIBE"
                    }?.toggleMenuServiceItemRenderer?.defaultServiceEndpoint?.subscribeEndpoint?.channelIds?.firstOrNull(),
                    shuffleEndpoint = renderer.menu?.menuRenderer?.items?.find {
                        it.menuNavigationItemRenderer?.icon?.iconType == "MUSIC_SHUFFLE"
                    }?.menuNavigationItemRenderer?.navigationEndpoint?.watchPlaylistEndpoint,
                    radioEndpoint = renderer.menu?.menuRenderer?.items?.find {
                        it.menuNavigationItemRenderer?.icon?.iconType == "MIX"
                    }?.menuNavigationItemRenderer?.navigationEndpoint?.watchPlaylistEndpoint,
                )
                renderer.isPlaylist -> PlaylistItem(
                    id = browseId?.removePrefix("VL") ?: return null,
                    title = renderer.title.runs?.firstOrNull()?.text ?: return null,
                    author = PlaylistPage.ownerFromByline(renderer.subtitle?.runs),
                    songCountText = renderer.subtitle?.runs?.getOrNull(4)?.text,
                    thumbnail = renderer.thumbnailRenderer.getThumbnailUrl(),
                    playEndpoint = renderer.thumbnailOverlay
                        ?.musicItemThumbnailOverlayRenderer?.content
                        ?.musicPlayButtonRenderer?.playNavigationEndpoint
                        ?.watchPlaylistEndpoint,
                    shuffleEndpoint = renderer.menu?.menuRenderer?.items?.find {
                        it.menuNavigationItemRenderer?.icon?.iconType == "MUSIC_SHUFFLE"
                    }?.menuNavigationItemRenderer?.navigationEndpoint?.watchPlaylistEndpoint,
                    radioEndpoint = renderer.menu?.menuRenderer?.items?.find {
                        it.menuNavigationItemRenderer?.icon?.iconType == "MIX"
                    }?.menuNavigationItemRenderer?.navigationEndpoint?.watchPlaylistEndpoint,
                )
                else -> null
            }
        }
    }
}