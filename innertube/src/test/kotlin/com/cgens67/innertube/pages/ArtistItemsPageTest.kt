package com.cgens67.innertube.pages

import com.cgens67.innertube.models.BrowseEndpoint
import com.cgens67.innertube.models.BrowseEndpoint.BrowseEndpointContextSupportedConfigs
import com.cgens67.innertube.models.BrowseEndpoint.BrowseEndpointContextSupportedConfigs.BrowseEndpointContextMusicConfig
import com.cgens67.innertube.models.BrowseEndpoint.BrowseEndpointContextSupportedConfigs.BrowseEndpointContextMusicConfig.Companion.MUSIC_PAGE_TYPE_PODCAST_SHOW_DETAIL_PAGE
import com.cgens67.innertube.models.GridRenderer
import com.cgens67.innertube.models.MusicResponsiveListItemRenderer
import com.cgens67.innertube.models.MusicShelfRenderer
import com.cgens67.innertube.models.MusicTwoRowItemRenderer
import com.cgens67.innertube.models.NavigationEndpoint
import com.cgens67.innertube.models.PodcastItem
import com.cgens67.innertube.models.ResponseContext
import com.cgens67.innertube.models.Run
import com.cgens67.innertube.models.Runs
import com.cgens67.innertube.models.SectionListRenderer
import com.cgens67.innertube.models.Tabs
import com.cgens67.innertube.models.Thumbnail
import com.cgens67.innertube.models.ThumbnailRenderer
import com.cgens67.innertube.models.Thumbnails
import com.cgens67.innertube.models.response.BrowseResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtistItemsPageTest {
    private val sampleThumb = ThumbnailRenderer(
        musicThumbnailRenderer = ThumbnailRenderer.MusicThumbnailRenderer(
            thumbnail = Thumbnails(listOf(Thumbnail("https://example.com/thumb.jpg", 400, 400))),
            thumbnailCrop = null,
            thumbnailScale = null,
        ),
        musicAnimatedThumbnailRenderer = null,
        croppedSquareThumbnailRenderer = null,
    )

    private fun podcastNavigationEndpoint(id: String) = NavigationEndpoint(
        browseEndpoint = BrowseEndpoint(
            browseId = id,
            browseEndpointContextSupportedConfigs = BrowseEndpointContextSupportedConfigs(
                BrowseEndpointContextMusicConfig(MUSIC_PAGE_TYPE_PODCAST_SHOW_DETAIL_PAGE)
            ),
        ),
    )

    @Test
    fun `two-row podcast item parses into PodcastItem`() {
        val renderer = MusicTwoRowItemRenderer(
            title = Runs(listOf(Run("Road To Doomsday | New Rockstars", null))),
            subtitle = Runs(
                listOf(
                    Run("New Rockstars", NavigationEndpoint(browseEndpoint = BrowseEndpoint("UCauthor"))),
                    Run(" • ", null),
                    Run("70 episodes", null),
                )
            ),
            subtitleBadges = null,
            menu = null,
            thumbnailRenderer = sampleThumb,
            navigationEndpoint = podcastNavigationEndpoint("MPSPPL123"),
            thumbnailOverlay = null,
        )

        val item = ArtistItemsPage.fromMusicTwoRowItemRenderer(renderer)
        assertTrue(item is PodcastItem)
        val podcast = item as PodcastItem
        assertEquals("MPSPPL123", podcast.id)
        assertEquals("Road To Doomsday | New Rockstars", podcast.title)
        assertEquals("New Rockstars", podcast.author?.name)
        assertEquals("UCauthor", podcast.author?.id)
        assertEquals("70 episodes", podcast.episodeCountText)
    }

    @Test
    fun `responsive list podcast item parses into PodcastItem`() {
        val renderer = MusicResponsiveListItemRenderer(
            badges = null,
            fixedColumns = null,
            flexColumns = listOf(
                MusicResponsiveListItemRenderer.FlexColumn(
                    MusicResponsiveListItemRenderer.FlexColumn.MusicResponsiveListItemFlexColumnRenderer(
                        Runs(listOf(Run("Sample Show", null)))
                    )
                ),
                MusicResponsiveListItemRenderer.FlexColumn(
                    MusicResponsiveListItemRenderer.FlexColumn.MusicResponsiveListItemFlexColumnRenderer(
                        Runs(
                            listOf(
                                Run("Podcast", null),
                                Run(" • ", null),
                                Run("Host Name", NavigationEndpoint(browseEndpoint = BrowseEndpoint("UC123"))),
                            )
                        )
                    )
                ),
            ),
            thumbnail = sampleThumb,
            menu = null,
            playlistItemData = null,
            overlay = null,
            navigationEndpoint = podcastNavigationEndpoint("MPSPshow1"),
        )

        val item = ArtistItemsPage.fromMusicResponsiveListItemRenderer(renderer)
        assertTrue(item is PodcastItem)
        val podcast = item as PodcastItem
        assertEquals("MPSPshow1", podcast.id)
        assertEquals("Sample Show", podcast.title)
        assertEquals("Host Name", podcast.author?.name)
    }

    @Test
    fun `fromBrowseResponse extracts twoColumn grid podcasts even after leading non-grid section`() {
        val podcastTile = MusicTwoRowItemRenderer(
            title = Runs(listOf(Run("Show One", null))),
            subtitle = null,
            subtitleBadges = null,
            menu = null,
            thumbnailRenderer = sampleThumb,
            navigationEndpoint = podcastNavigationEndpoint("MPSP1"),
            thumbnailOverlay = null,
        )

        val emptyHeaderSection = SectionListRenderer.Content(
            musicCarouselShelfRenderer = null,
            musicShelfRenderer = null,
            musicCardShelfRenderer = null,
            musicPlaylistShelfRenderer = null,
            musicDescriptionShelfRenderer = null,
            musicResponsiveHeaderRenderer = null,
            musicEditablePlaylistDetailHeaderRenderer = null,
            gridRenderer = null,
            itemSectionRenderer = null,
        )

        val gridSection = SectionListRenderer.Content(
            musicCarouselShelfRenderer = null,
            musicShelfRenderer = null,
            musicCardShelfRenderer = null,
            musicPlaylistShelfRenderer = null,
            musicDescriptionShelfRenderer = null,
            musicResponsiveHeaderRenderer = null,
            musicEditablePlaylistDetailHeaderRenderer = null,
            gridRenderer = GridRenderer(
                header = GridRenderer.Header(GridRenderer.Header.GridHeaderRenderer(Runs(listOf(Run("Podcasts", null))))),
                items = listOf(GridRenderer.Item(musicNavigationButtonRenderer = null, musicTwoRowItemRenderer = podcastTile)),
                continuations = null,
            ),
            itemSectionRenderer = null,
        )

        val response = BrowseResponse(
            contents = BrowseResponse.Contents(
                singleColumnBrowseResultsRenderer = null,
                sectionListRenderer = null,
                twoColumnBrowseResultsRenderer = BrowseResponse.TwoColumnBrowseResultsRenderer(
                    tabs = listOf(
                        Tabs.Tab(
                            tabRenderer = Tabs.Tab.TabRenderer(
                                title = null,
                                content = Tabs.Tab.TabRenderer.Content(
                                    sectionListRenderer = SectionListRenderer(
                                        header = null,
                                        contents = listOf(emptyHeaderSection, gridSection),
                                        continuations = null,
                                    ),
                                    musicQueueRenderer = null,
                                ),
                                endpoint = null,
                            )
                        )
                    ),
                    secondaryContents = null,
                ),
            ),
            continuationContents = null,
            onResponseReceivedActions = null,
            header = null,
            microformat = null,
            responseContext = ResponseContext(visitorData = null, serviceTrackingParams = null),
            background = null,
        )

        val page = ArtistItemsPage.fromBrowseResponse(response)
        assertEquals("Podcasts", page.title)
        assertEquals(1, page.items.size)
        assertTrue(page.items.first() is PodcastItem)
        assertEquals("MPSP1", page.items.first().id)
    }

    @Test
    fun `fromContinuationResponse extracts musicShelfContinuation podcasts`() {
        val shelfItem = MusicResponsiveListItemRenderer(
            badges = null,
            fixedColumns = null,
            flexColumns = listOf(
                MusicResponsiveListItemRenderer.FlexColumn(
                    MusicResponsiveListItemRenderer.FlexColumn.MusicResponsiveListItemFlexColumnRenderer(
                        Runs(listOf(Run("Continued Show", null)))
                    )
                )
            ),
            thumbnail = sampleThumb,
            menu = null,
            playlistItemData = null,
            overlay = null,
            navigationEndpoint = podcastNavigationEndpoint("MPSPcont"),
        )

        val response = BrowseResponse(
            contents = null,
            continuationContents = BrowseResponse.ContinuationContents(
                sectionListContinuation = null,
                musicPlaylistShelfContinuation = null,
                gridContinuation = null,
                musicShelfContinuation = MusicShelfRenderer(
                    title = null,
                    contents = listOf(
                        MusicShelfRenderer.Content(
                            musicResponsiveListItemRenderer = shelfItem,
                            musicMultiRowListItemRenderer = null,
                            continuationItemRenderer = null,
                        )
                    ),
                    continuations = null,
                    bottomEndpoint = null,
                    moreContentButton = null,
                ),
            ),
            onResponseReceivedActions = null,
            header = null,
            microformat = null,
            responseContext = ResponseContext(visitorData = null, serviceTrackingParams = null),
            background = null,
        )

        val cont = ArtistItemsPage.fromContinuationResponse(response)
        assertEquals(1, cont.items.size)
        assertTrue(cont.items.first() is PodcastItem)
        assertEquals("MPSPcont", cont.items.first().id)
    }
}
