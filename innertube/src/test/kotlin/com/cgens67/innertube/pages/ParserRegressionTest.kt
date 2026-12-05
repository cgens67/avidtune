package com.cgens67.innertube.pages

import com.cgens67.innertube.models.AlbumItem
import com.cgens67.innertube.models.Artist
import com.cgens67.innertube.models.EpisodeItem
import com.cgens67.innertube.models.MusicCardShelfRenderer
import com.cgens67.innertube.models.MusicCarouselShelfRenderer
import com.cgens67.innertube.models.MusicResponsiveListItemRenderer
import com.cgens67.innertube.models.MusicTwoRowItemRenderer
import com.cgens67.innertube.models.PlaylistItem
import com.cgens67.innertube.models.PodcastItem
import com.cgens67.innertube.models.SectionListRenderer
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class ParserRegressionTest {
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
    private val cover = """{"musicThumbnailRenderer":{"thumbnail":{"thumbnails":[{"url":"cover","width":100,"height":100}]}}}"""
    private val play = """{"watchPlaylistEndpoint":{"playlistId":"playlist"}}"""
    private val overlay = """{"musicItemThumbnailOverlayRenderer":{"content":{"musicPlayButtonRenderer":{"playNavigationEndpoint":$play}}}}"""
    private val buttons = """[
        {"buttonRenderer":{"text":{"runs":[]},"icon":{"iconType":"PLAY_ARROW"},"command":$play}},
        {"buttonRenderer":{"text":{"runs":[]},"icon":{"iconType":"MUSIC_SHUFFLE"},"command":$play}}
    ]"""
    private val menu = """{"menuRenderer":{"items":[
        {"menuNavigationItemRenderer":{"text":{"runs":[{"text":"Go to artist"}]},"icon":{"iconType":"ARTIST"},"navigationEndpoint":{"browseEndpoint":{"browseId":"UCartist"}}}},
        {"menuNavigationItemRenderer":{"text":{"runs":[]},"icon":{"iconType":"MUSIC_SHUFFLE"},"navigationEndpoint":$play}},
        {"menuNavigationItemRenderer":{"text":{"runs":[]},"icon":{"iconType":"MIX"},"navigationEndpoint":$play}}
    ]}}"""

    private fun endpoint(type: String) = """{"browseEndpoint":{"browseId":"VLitem","browseEndpointContextSupportedConfigs":{"browseEndpointContextMusicConfig":{"pageType":"MUSIC_PAGE_TYPE_$type"}}}}"""

    private fun tile(type: String, subtitle: String) = """{
        "title":{"runs":[{"text":"Title"}]}, "subtitle":{"runs":$subtitle},
        "navigationEndpoint":${endpoint(type)}, "thumbnailRenderer":$cover,
        "thumbnailOverlay":$overlay, "menu":$menu
    }"""

    @Test
    fun `related album retains menu-only artist id and other metadata`() {
        val renderer = json.decodeFromString<MusicTwoRowItemRenderer>(tile("ALBUM", """[{"text":"Album"},{"text":" • "},{"text":"2024"}]"""))
        val album = RelatedPage.fromMusicTwoRowItemRenderer(renderer) as AlbumItem
        assertEquals(listOf(Artist("", "UCartist")), album.artists)
        assertEquals(2024, album.year)
        assertEquals("cover", album.thumbnail)
        assertEquals("playlist", album.playlistId)
    }

    @Test
    fun `related playlist retains unlinked owner in last subtitle section`() {
        val renderer = json.decodeFromString<MusicTwoRowItemRenderer>(tile("PLAYLIST", """[{"text":"12 songs"},{"text":" • "},{"text":"Owner & Friends"}]"""))
        val playlist = RelatedPage.fromMusicTwoRowItemRenderer(renderer) as PlaylistItem
        assertEquals(Artist("Owner & Friends", null), playlist.author)
        assertEquals("12 songs", playlist.songCountText)
    }

    @Test
    fun `summary playlist retains unlinked owner`() {
        val item = SearchSummaryPage.fromMusicCardShelfRenderer(card("PLAYLIST")) as PlaylistItem
        assertEquals(Artist("Owner & Friends", null), item.author)
    }

    @Test
    fun `summary podcast retains unlinked host`() {
        val item = SearchSummaryPage.fromMusicCardShelfRenderer(card("PODCAST_SHOW_DETAIL_PAGE")) as PodcastItem
        assertEquals(Artist("Owner & Friends", null), item.author)
    }

    private fun card(type: String) = json.decodeFromString<MusicCardShelfRenderer>("""{
        "title":{"runs":[{"text":"Title"}]}, "subtitle":{"runs":[{"text":"Owner & Friends"}]},
        "header":{"musicCardShelfHeaderBasicRenderer":{"title":{"runs":[{"text":"Title"}]}}},
        "onTap":${endpoint(type)}, "thumbnail":$cover, "buttons":$buttons
    }""")

    @Test
    fun `search playlist retains unlinked owner with or without type label`() {
        for (typeLabel in listOf("""{"text":"Playlist"},{"text":" • "},""", "")) {
            val renderer = json.decodeFromString<MusicResponsiveListItemRenderer>("""{
            "flexColumns":[
                {"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"Title"}]}}},
                {"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[$typeLabel{"text":"Owner & Friends"},{"text":" • "},{"text":"12 songs"}]}}}
            ], "navigationEndpoint":${endpoint("PLAYLIST")}, "thumbnail":$cover,
            "overlay":$overlay, "menu":$menu
        }""")
            assertEquals(Artist("Owner & Friends", null), (SearchPage.toYTItem(renderer) as PlaylistItem).author)
        }
    }

    @Test
    fun `podcast episode row retains unlinked channel byline`() {
        val renderer = json.decodeFromString<MusicResponsiveListItemRenderer>("""{
            "flexColumns":[
                {"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"Title"}]}}},
                {"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"Owner & Friends"},{"text":" • "},{"text":"Yesterday"},{"text":" • "},{"text":"3:12"}]}}}
            ], "playlistItemData":{"videoId":"episode"}, "thumbnail":$cover
        }""")
        val episode = PodcastPage.fromMusicResponsiveListItemRenderer(renderer)!!
        assertEquals(Artist("Owner & Friends", null), episode.author)
        assertEquals(192, episode.duration)
        assertEquals("Yesterday", episode.publishDateText)
    }

    @Test
    fun `home and artist episode tiles retain plain and podcast-linked bylines`() {
        for (byline in listOf(
            """{"text":"Owner & Friends"}""",
            """{"text":"Owner & Friends","navigationEndpoint":${endpoint("PODCAST_SHOW_DETAIL_PAGE")}}""",
        )) {
            val episodeTile = tile("NON_MUSIC_AUDIO_TRACK_PAGE", """[$byline,{"text":" • "},{"text":"Yesterday"}]""")
                .replace("\"playNavigationEndpoint\":$play", "\"playNavigationEndpoint\":{\"watchEndpoint\":{\"videoId\":\"episode\"}}")
            val carouselJson = """{
                "itemSize":"MUSIC_CAROUSEL_SHELF_ITEM_SIZE_LARGE",
                "header":{"musicCarouselShelfBasicHeaderRenderer":{"title":{"runs":[{"text":"Episodes"}]}}},
                "contents":[{"musicTwoRowItemRenderer":$episodeTile}]
            }"""
            val home = HomePage.Section.fromMusicCarouselShelfRenderer(json.decodeFromString<MusicCarouselShelfRenderer>(carouselJson))!!
            val artist = ArtistPage.fromSectionListRendererContent(json.decodeFromString<SectionListRenderer.Content>("""{"musicCarouselShelfRenderer":$carouselJson}"""))!!
            assertEquals(Artist("Owner & Friends", null), (home.items.single() as EpisodeItem).author)
            assertEquals(Artist("Owner & Friends", null), (artist.items.single() as EpisodeItem).author)
        }
    }

    @Test
    fun `episode rows and tiles do not treat dates like Jun 17 or 16h ago as authors`() {
        for ((dateText, durText, expectedSec) in listOf(
            Triple("Jun 17", "25 min", 1500),
            Triple("16h ago", "42:10", 2530),
        )) {
            val playlistEpisodeRenderer = json.decodeFromString<MusicResponsiveListItemRenderer>("""{
                "flexColumns":[
                    {"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"Episode Title"}]}}},
                    {"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"$dateText"},{"text":" • "},{"text":"$durText"}]}}}
                ],
                "badges":[{"musicInlineBadgeRenderer":{"icon":{"iconType":"PODCAST"}}}],
                "playlistItemData":{"videoId":"ep1"},
                "navigationEndpoint":{"watchEndpoint":{"videoId":"ep1","watchEndpointMusicSupportedConfigs":{"watchEndpointMusicConfig":{"musicVideoType":"MUSIC_VIDEO_TYPE_PODCAST_EPISODE"}}}},
                "thumbnail":$cover
            }""")
            val parsedPlaylistEpisode = PlaylistPage.fromMusicResponsiveListItemRenderer(playlistEpisodeRenderer)!!
            assertEquals(emptyList<Artist>(), parsedPlaylistEpisode.artists)
            assertEquals(expectedSec, parsedPlaylistEpisode.duration)

            val episodeTile = tile("NON_MUSIC_AUDIO_TRACK_PAGE", """[{"text":"$dateText"},{"text":" • "},{"text":"$durText"}]""")
                .replace("\"playNavigationEndpoint\":$play", "\"playNavigationEndpoint\":{\"watchEndpoint\":{\"videoId\":\"episode\"}}")
            val carouselJson = """{
                "itemSize":"MUSIC_CAROUSEL_SHELF_ITEM_SIZE_LARGE",
                "header":{"musicCarouselShelfBasicHeaderRenderer":{"title":{"runs":[{"text":"Episodes"}]}}},
                "contents":[{"musicTwoRowItemRenderer":$episodeTile}]
            }"""
            val homeEpisode = HomePage.Section.fromMusicCarouselShelfRenderer(json.decodeFromString<MusicCarouselShelfRenderer>(carouselJson))!!.items.single() as EpisodeItem
            val artistEpisode = ArtistPage.fromSectionListRendererContent(json.decodeFromString<SectionListRenderer.Content>("""{"musicCarouselShelfRenderer":$carouselJson}"""))!!.items.single() as EpisodeItem
            assertEquals(null, homeEpisode.author)
            assertEquals(dateText, homeEpisode.publishDateText)
            assertEquals(expectedSec, homeEpisode.duration)
            assertEquals(null, artistEpisode.author)
            assertEquals(dateText, artistEpisode.publishDateText)
            assertEquals(expectedSec, artistEpisode.duration)
        }
    }

    @Test
    fun `search podcast item does not duplicate author into episodeCountText`() {
        val renderer = json.decodeFromString<MusicResponsiveListItemRenderer>("""{
            "flexColumns":[
                {"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"Road To Doomsday | New Rockstars"}]}}},
                {"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"Podcast"},{"text":" • "},{"text":"New Rockstars"}]}}}
            ],
            "navigationEndpoint":{"browseEndpoint":{"browseId":"MPSPshow","browseEndpointContextSupportedConfigs":{"browseEndpointContextMusicConfig":{"pageType":"MUSIC_PAGE_TYPE_PODCAST_SHOW_DETAIL_PAGE"}}}},
            "thumbnail":$cover
        }""")
        val podcast = SearchPage.toYTItem(renderer) as PodcastItem
        assertEquals("New Rockstars", podcast.author?.name)
        assertEquals(null, podcast.episodeCountText)
    }

    @Test
    fun `search episode item extracts author and publishDateText accurately`() {
        val renderer = json.decodeFromString<MusicResponsiveListItemRenderer>("""{
            "flexColumns":[
                {"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"BLADE TRILOGY REVISITED"}]}}},
                {"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"Episode"},{"text":" • "},{"text":"New Rockstars"},{"text":" • "},{"text":"Jan 10"}]}}}
            ],
            "badges":[{"musicInlineBadgeRenderer":{"icon":{"iconType":"PODCAST"}}}],
            "playlistItemData":{"videoId":"ep1"},
            "thumbnail":$cover
        }""")
        val episode = SearchPage.toYTItem(renderer) as EpisodeItem
        assertEquals("New Rockstars", episode.author?.name)
        assertEquals("Jan 10", episode.publishDateText)
    }

    @Test
    fun `search and suggestion episodes do not copy podcast show into author`() {
        val renderer = json.decodeFromString<MusicResponsiveListItemRenderer>("""{
            "flexColumns":[
                {"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"Ep Title"}]}}},
                {"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[
                    {"text":"Jun 17"},
                    {"text":" • "},
                    {"text":"Known Show","navigationEndpoint":{"browseEndpoint":{"browseId":"MPSPshow","browseEndpointContextSupportedConfigs":{"browseEndpointContextMusicConfig":{"pageType":"MUSIC_PAGE_TYPE_PODCAST_SHOW_DETAIL_PAGE"}}}}}
                ]}}}
            ],
            "badges":[{"musicInlineBadgeRenderer":{"icon":{"iconType":"PODCAST"}}}],
            "playlistItemData":{"videoId":"ep1"},
            "thumbnail":$cover
        }""")
        val searchEpisode = SearchPage.toYTItem(renderer) as EpisodeItem
        assertEquals("MPSPshow", searchEpisode.podcast?.id)
        assertEquals("Known Show", searchEpisode.podcast?.name)
        assertEquals(null, searchEpisode.author)
        assertEquals(emptyList<Artist>(), searchEpisode.asSongItem().artists)

        val suggestionEpisode = SearchSuggestionPage.fromMusicResponsiveListItemRenderer(renderer) as EpisodeItem
        assertEquals("MPSPshow", suggestionEpisode.podcast?.id)
        assertEquals(null, suggestionEpisode.author)
        assertEquals(emptyList<Artist>(), suggestionEpisode.asSongItem().artists)
    }
}