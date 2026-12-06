package com.cgens67.innertube.pages

import com.cgens67.innertube.models.Artist
import com.cgens67.innertube.models.BrowseEndpoint
import com.cgens67.innertube.models.BrowseEndpoint.BrowseEndpointContextSupportedConfigs
import com.cgens67.innertube.models.BrowseEndpoint.BrowseEndpointContextSupportedConfigs.BrowseEndpointContextMusicConfig
import com.cgens67.innertube.models.BrowseEndpoint.BrowseEndpointContextSupportedConfigs.BrowseEndpointContextMusicConfig.Companion.MUSIC_PAGE_TYPE_ALBUM
import com.cgens67.innertube.models.BrowseEndpoint.BrowseEndpointContextSupportedConfigs.BrowseEndpointContextMusicConfig.Companion.MUSIC_PAGE_TYPE_ARTIST
import com.cgens67.innertube.models.MusicResponsiveListItemRenderer
import com.cgens67.innertube.models.NavigationEndpoint
import com.cgens67.innertube.models.Run
import com.cgens67.innertube.models.Thumbnail
import com.cgens67.innertube.models.ThumbnailRenderer
import com.cgens67.innertube.models.Thumbnails
import com.cgens67.innertube.models.splitArtistsByConjunction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChineseArtistParsingTest {

    private fun artistRun(name: String, id: String) = Run(
        text = name,
        navigationEndpoint = NavigationEndpoint(
            browseEndpoint = BrowseEndpoint(
                browseId = id,
                browseEndpointContextSupportedConfigs = BrowseEndpointContextSupportedConfigs(
                    browseEndpointContextMusicConfig = BrowseEndpointContextMusicConfig(
                        pageType = MUSIC_PAGE_TYPE_ARTIST
                    )
                )
            )
        )
    )

    private fun albumRun(name: String, id: String) = Run(
        text = name,
        navigationEndpoint = NavigationEndpoint(
            browseEndpoint = BrowseEndpoint(
                browseId = id,
                browseEndpointContextSupportedConfigs = BrowseEndpointContextSupportedConfigs(
                    browseEndpointContextMusicConfig = BrowseEndpointContextMusicConfig(
                        pageType = MUSIC_PAGE_TYPE_ALBUM
                    )
                )
            )
        )
    )

    @Test
    fun `detects Chinese play counts and conjunctions as invalid artist tokens`() {
        assertTrue(PageHelper.isViewsOrPlaysText("播放次数: 8.2亿"))
        assertTrue(PageHelper.isViewsOrPlaysText("播放次数：7.1亿"))
        assertTrue(PageHelper.isViewsOrPlaysText("8.2亿次播放"))
        assertTrue(PageHelper.isViewsOrPlaysText("1.4万次观看"))
        assertTrue(PageHelper.isViewsOrPlaysText("420M plays"))

        assertTrue(PageHelper.isInvalidArtistToken("播放次数: 8.2亿"))
        assertTrue(PageHelper.isInvalidArtistToken("和"))
        assertTrue(PageHelper.isInvalidArtistToken("与"))
        assertTrue(PageHelper.isInvalidArtistToken("與"))
        assertTrue(PageHelper.isInvalidArtistToken("、"))

        assertFalse(PageHelper.isInvalidArtistToken("Idina Menzel"))
        assertFalse(PageHelper.isInvalidArtistToken("Ariana Grande"))
        assertFalse(PageHelper.isInvalidArtistToken("和楽器バンド"))
        assertFalse(PageHelper.isInvalidArtistToken("周杰倫"))
    }

    @Test
    fun `splitArtistNames strips view counts and Chinese conjunctions without breaking CJK band names`() {
        assertEquals(emptyList<String>(), PageHelper.splitArtistNames("播放次数: 8.2亿"))
        assertEquals(emptyList<String>(), PageHelper.splitArtistNames("和"))
        assertEquals(
            listOf("Idina Menzel", "Kristen Bell"),
            PageHelper.splitArtistNames("播放次数: 8.2亿, 和, Idina Menzel, Kristen Bell")
        )
        assertEquals(
            listOf("Ariana Grande", "The Weeknd"),
            PageHelper.splitArtistNames("Ariana Grande 和 The Weeknd")
        )
        assertEquals(
            listOf("A", "B", "C"),
            PageHelper.splitArtistNames("A、B 和 C")
        )
        assertEquals(
            listOf("和楽器バンド"),
            PageHelper.splitArtistNames("和楽器バンド")
        )
    }

    @Test
    fun `extractArtistsFromSegments skips leading Chinese play count segment`() {
        val runs = listOf(
            Run("播放次数: 8.2亿"),
            Run(" • "),
            artistRun("Idina Menzel", "UC111"),
            Run("、"),
            Run("和"),
            artistRun("AURORA", "UC222"),
            Run(" • "),
            albumRun("Frozen 2", "MPREb_123"),
        )

        val artists = PageHelper.extractArtistsFromSegments(runs)
        assertEquals(
            listOf(Artist("Idina Menzel", "UC111"), Artist("AURORA", "UC222")),
            artists
        )
    }

    @Test
    fun `splitArtistsByConjunction strips Chinese conjunctions and play counts from runs`() {
        val runs = listOf(
            Run("播放次数: 7.1亿"),
            Run(", "),
            Run("和"),
            Run(" "),
            artistRun("Ariana Grande", "UC999")
        )
        val cleaned = runs.splitArtistsByConjunction()
        assertEquals(listOf(artistRun("Ariana Grande", "UC999")), cleaned)
    }

    @Test
    fun `PlaylistPage skips leading Chinese play count segment in fallback unlinked artists`() {
        val renderer = MusicResponsiveListItemRenderer(
            badges = null,
            fixedColumns = null,
            flexColumns = listOf(
                MusicResponsiveListItemRenderer.FlexColumn(
                    MusicResponsiveListItemRenderer.FlexColumn.MusicResponsiveListItemFlexColumnRenderer(
                        text = com.cgens67.innertube.models.Runs(listOf(Run("Into the Unknown")))
                    )
                ),
                MusicResponsiveListItemRenderer.FlexColumn(
                    MusicResponsiveListItemRenderer.FlexColumn.MusicResponsiveListItemFlexColumnRenderer(
                        text = com.cgens67.innertube.models.Runs(
                            listOf(
                                Run("播放次数: 8.2亿"),
                                Run(" • "),
                                Run("Idina Menzel、和 AURORA")
                            )
                        )
                    )
                )
            ),
            thumbnail = ThumbnailRenderer(
                musicThumbnailRenderer = ThumbnailRenderer.MusicThumbnailRenderer(
                    thumbnail = Thumbnails(listOf(Thumbnail("https://example.com/thumb.jpg", 200, 200))),
                    thumbnailCrop = null,
                    thumbnailScale = null
                ),
                musicAnimatedThumbnailRenderer = null,
                croppedSquareThumbnailRenderer = null
            ),
            menu = null,
            playlistItemData = MusicResponsiveListItemRenderer.PlaylistItemData(
                playlistSetVideoId = null,
                videoId = "vid123"
            ),
            overlay = null,
            navigationEndpoint = null
        )

        val parsed = PlaylistPage.fromMusicResponsiveListItemRenderer(renderer)
        assertEquals(listOf("Idina Menzel", "AURORA"), parsed?.artists?.map { it.name })
    }
}
