package com.cgens67.innertube.pages

import com.cgens67.innertube.models.Artist
import com.cgens67.innertube.models.BrowseEndpoint
import com.cgens67.innertube.models.BrowseEndpoint.BrowseEndpointContextSupportedConfigs
import com.cgens67.innertube.models.BrowseEndpoint.BrowseEndpointContextSupportedConfigs.BrowseEndpointContextMusicConfig
import com.cgens67.innertube.models.BrowseEndpoint.BrowseEndpointContextSupportedConfigs.BrowseEndpointContextMusicConfig.Companion.MUSIC_PAGE_TYPE_PODCAST_SHOW_DETAIL_PAGE
import com.cgens67.innertube.models.Icon
import com.cgens67.innertube.models.Menu
import com.cgens67.innertube.models.MusicMultiRowListItemRenderer
import com.cgens67.innertube.models.NavigationEndpoint
import com.cgens67.innertube.models.Run
import com.cgens67.innertube.models.Runs
import org.junit.Assert.assertEquals
import org.junit.Test

class PodcastPageTest {
    @Test
    fun `episode credits require a trusted artist or podcast link`() {
        val podcast =
            Run(
                "Known Show",
                NavigationEndpoint(
                    browseEndpoint =
                        BrowseEndpoint(
                            browseId = "MPSPshow",
                            browseEndpointContextSupportedConfigs =
                                BrowseEndpointContextSupportedConfigs(
                                    BrowseEndpointContextMusicConfig(MUSIC_PAGE_TYPE_PODCAST_SHOW_DETAIL_PAGE),
                                ),
                        ),
                ),
            )
        val ambiguous = listOf(Run("canción", null), Run(" • ", null), Run("14 m reproducciones", null))
        val episode =
            MusicMultiRowListItemRenderer(
                title = Runs(listOf(Run("Episode", null))),
                subtitle = null,
                secondSubtitle = Runs(ambiguous),
                secondarySubtitle = null,
                thumbnail = null,
                onTap = null,
                playbackProgress = null,
                displayStyle = null,
                menu = null,
            )

        assertEquals(emptyList<Artist>(), PodcastPage.extractPodcastArtists(episode))
        assertEquals(emptyList<Artist>(), PodcastPage.extractPodcastArtists(episode, listOf(Run("New episodes", null))))
        assertEquals(listOf(Artist("Known Show", null)), PodcastPage.extractPodcastArtists(episode, listOf(podcast)))
        assertEquals(
            listOf(Artist("Known Show", null)),
            PodcastPage.extractPodcastArtists(episode.copy(secondarySubtitle = Runs(listOf(podcast)))),
        )
        val linkedArtist = Run("Song & Dance", NavigationEndpoint(browseEndpoint = BrowseEndpoint("UCartist")))
        assertEquals(
            listOf(Artist("Song & Dance", "UCartist")),
            PodcastPage.extractPodcastArtists(episode.copy(secondSubtitle = Runs(listOf(linkedArtist)))),
        )
    }

    @Test
    fun `saved episodes retain the channel byline without assigning podcast or album ids to artists`() {
        val channel = Run("Known Show & Friends", null)
        val podcast =
            Run(
                "Known Show",
                NavigationEndpoint(
                    browseEndpoint =
                        BrowseEndpoint(
                            browseId = "MPSPshow",
                            browseEndpointContextSupportedConfigs =
                                BrowseEndpointContextSupportedConfigs(
                                    BrowseEndpointContextMusicConfig(MUSIC_PAGE_TYPE_PODCAST_SHOW_DETAIL_PAGE),
                                ),
                        ),
                ),
            )
        val album = Run("Album", NavigationEndpoint(browseEndpoint = BrowseEndpoint("MPREb_album")))
        val metadata = listOf(Run(" • ", null), Run("3,3 M reproducciones", null))

        assertEquals(listOf(Artist(channel.text, null)), PodcastPage.extractPodcastByline(listOf(channel) + metadata))
        assertEquals(listOf(Artist(podcast.text, null)), PodcastPage.extractPodcastByline(listOf(podcast) + metadata))
        assertEquals(listOf(Artist(channel.text, null)), PodcastPage.extractPodcastByline(listOf(channel, Run(" • ", null), album)))
        assertEquals(emptyList<Artist>(), PodcastPage.extractPodcastByline(listOf(album)))
        val linked = Run("21 Savage and Song", NavigationEndpoint(browseEndpoint = BrowseEndpoint("UCartist")))
        assertEquals(
            listOf(Artist(linked.text, "UCartist")),
            PodcastPage.extractPodcastByline(listOf(channel, Run(" • ", null), linked)),
        )
        assertEquals(emptyList<Artist>(), PodcastPage.extractPodcastByline(null))
    }

    @Test
    fun `menu podcast link validates a plain show byline without using menu label as artist`() {
        val podcastMenu =
            Menu(
                Menu.MenuRenderer(
                    items =
                        listOf(
                            Menu.MenuRenderer.Item(
                                menuNavigationItemRenderer =
                                    Menu.MenuRenderer.Item.MenuNavigationItemRenderer(
                                        text = Runs(listOf(Run("Go to podcast", null))),
                                        icon = Icon("PODCAST"),
                                        navigationEndpoint =
                                            NavigationEndpoint(
                                                browseEndpoint =
                                                    BrowseEndpoint(
                                                        browseId = "MPSPshow",
                                                        browseEndpointContextSupportedConfigs =
                                                            BrowseEndpointContextSupportedConfigs(
                                                                BrowseEndpointContextMusicConfig(MUSIC_PAGE_TYPE_PODCAST_SHOW_DETAIL_PAGE),
                                                            ),
                                                    ),
                                            ),
                                    ),
                                menuServiceItemRenderer = null,
                                toggleMenuServiceItemRenderer = null,
                            ),
                        ),
                    topLevelButtons = null,
                ),
            )
        val episode =
            MusicMultiRowListItemRenderer(
                title = Runs(listOf(Run("Episode", null))),
                subtitle = null,
                secondSubtitle = Runs(listOf(Run("Known Show", null))),
                secondarySubtitle = null,
                thumbnail = null,
                onTap = null,
                playbackProgress = null,
                displayStyle = null,
                menu = podcastMenu,
            )

        assertEquals(listOf(Artist("Known Show", null)), PodcastPage.extractPodcastArtists(episode))
        assertEquals(emptyList<Artist>(), PodcastPage.extractPodcastArtists(episode.copy(menu = null)))
        assertEquals(
            emptyList<Artist>(),
            PodcastPage.extractPodcastArtists(
                episode.copy(secondSubtitle = Runs(listOf(Run("canción", null), Run("14 m reproducciones", null)))),
            ),
        )
        assertEquals(
            emptyList<Artist>(),
            PodcastPage.extractPodcastArtists(
                episode.copy(secondSubtitle = Runs(listOf(Run("Jun 17", null)))),
            ),
        )
        assertEquals(
            emptyList<Artist>(),
            PodcastPage.extractPodcastArtists(
                episode.copy(secondSubtitle = Runs(listOf(Run("16h ago", null)))),
            ),
        )
    }

    @Test
    fun `episode dates and relative timestamps are not parsed as podcast authors`() {
        val dateSamples = listOf("Jun 17", "June 17", "17 Jun", "May 3, 2025", "16h ago", "2 days ago", "Yesterday", "25 min", "1 hr 5 min", "42:10", "Episode")
        for (sample in dateSamples) {
            assertEquals(
                "Expected empty artists for '$sample'",
                emptyList<Artist>(),
                PodcastPage.extractPodcastByline(listOf(Run(sample, null))),
            )
        }

        assertEquals(
            emptyList<Artist>(),
            PodcastPage.extractPodcastByline(listOf(Run("Jun 17", null), Run(" • ", null), Run("25 min", null))),
        )
        assertEquals(
            emptyList<Artist>(),
            PodcastPage.extractPodcastByline(listOf(Run("16h ago", null), Run(" • ", null), Run("42:10", null))),
        )
        assertEquals(
            listOf(Artist("Known Show", null)),
            PodcastPage.extractPodcastByline(listOf(Run("Episode", null), Run(" • ", null), Run("Known Show", null), Run(" • ", null), Run("Jun 17", null))),
        )
    }

    @Test
    fun `episode metadata extracts publishDateText and human duration cleanly`() {
        val junMetadata = PodcastPage.extractEpisodeSubtitleMetadata(
            listOf(Run("Jun 17", null), Run(" • ", null), Run("25 min", null))
        )
        assertEquals("Jun 17", junMetadata.publishDateText)
        assertEquals(1500, junMetadata.duration)

        val agoMetadata = PodcastPage.extractEpisodeSubtitleMetadata(
            listOf(Run("16h ago", null), Run(" • ", null), Run("1 hr 5 min", null))
        )
        assertEquals("16h ago", agoMetadata.publishDateText)
        assertEquals(3900, agoMetadata.duration)

        val prefixedMetadata = PodcastPage.extractEpisodeSubtitleMetadata(
            listOf(Run("Episode", null), Run(" • ", null), Run("2 days ago", null), Run(" • ", null), Run("42:10", null))
        )
        assertEquals("2 days ago", prefixedMetadata.publishDateText)
        assertEquals(2530, prefixedMetadata.duration)
    }

    @Test
    fun `extractPodcastByline prefers unlinked creator over podcast show link`() {
        val podcast =
            Run(
                "Known Show",
                NavigationEndpoint(
                    browseEndpoint =
                        BrowseEndpoint(
                            browseId = "MPSPshow",
                            browseEndpointContextSupportedConfigs =
                                BrowseEndpointContextSupportedConfigs(
                                    BrowseEndpointContextMusicConfig(MUSIC_PAGE_TYPE_PODCAST_SHOW_DETAIL_PAGE),
                                ),
                        ),
                ),
            )
        val creator = Run("Host Studio", null)
        assertEquals(
            listOf(Artist("Host Studio", null)),
            PodcastPage.extractPodcastByline(listOf(podcast, Run(" • ", null), creator)),
        )
    }

    @Test
    fun `episode asSongItem does not copy podcast show into artists`() {
        val showAlbum = com.cgens67.innertube.models.Album("Known Show", "MPSPshow")
        val noAuthorEpisode =
            com.cgens67.innertube.models.EpisodeItem(
                id = "ep1",
                title = "Ep 1",
                author = null,
                podcast = showAlbum,
                duration = 120,
                thumbnail = "thumb",
            )
        assertEquals(emptyList<Artist>(), noAuthorEpisode.artists)
        assertEquals(emptyList<Artist>(), noAuthorEpisode.asSongItem().artists)
        assertEquals(showAlbum, noAuthorEpisode.asSongItem().album)

        val duplicateShowAuthorEpisode =
            noAuthorEpisode.copy(author = Artist("Known Show", null))
        assertEquals(emptyList<Artist>(), duplicateShowAuthorEpisode.artists)
        assertEquals(emptyList<Artist>(), duplicateShowAuthorEpisode.asSongItem().artists)

        val creatorEpisode =
            noAuthorEpisode.copy(author = Artist("Creator Channel", "UCcreator"))
        assertEquals(listOf(Artist("Creator Channel", "UCcreator")), creatorEpisode.artists)
        assertEquals(listOf(Artist("Creator Channel", "UCcreator")), creatorEpisode.asSongItem().artists)
    }

    @Test
    fun `NextPage separates podcast album from creator artist and skips dates`() {
        val showRun =
            Run(
                "Known Show",
                NavigationEndpoint(
                    browseEndpoint =
                        BrowseEndpoint(
                            browseId = "MPSPshow",
                            browseEndpointContextSupportedConfigs =
                                BrowseEndpointContextSupportedConfigs(
                                    BrowseEndpointContextMusicConfig(MUSIC_PAGE_TYPE_PODCAST_SHOW_DETAIL_PAGE),
                                ),
                        ),
                ),
            )
        val rendererOnlyShowAndDate =
            com.cgens67.innertube.models.PlaylistPanelVideoRenderer(
                videoId = "ep1",
                title = Runs(listOf(Run("Ep 1", null))),
                longBylineText = Runs(listOf(showRun, Run(" • ", null), Run("Jun 17", null))),
                lengthText = Runs(listOf(Run("12:34", null))),
            )
        val songWithoutCreator = NextPage.fromPlaylistPanelVideoRenderer(rendererOnlyShowAndDate)!!
        assertEquals(com.cgens67.innertube.models.Album("Known Show", "MPSPshow"), songWithoutCreator.album)
        assertEquals(emptyList<Artist>(), songWithoutCreator.artists)
        assertEquals(true, songWithoutCreator.isEpisode)

        val linkedCreator =
            Run(
                "Creator Studio",
                NavigationEndpoint(browseEndpoint = BrowseEndpoint("UCcreator")),
            )
        val rendererWithCreator =
            rendererOnlyShowAndDate.copy(
                longBylineText = Runs(listOf(linkedCreator, Run(" • ", null), showRun, Run(" • ", null), Run("16h ago", null))),
            )
        val songWithCreator = NextPage.fromPlaylistPanelVideoRenderer(rendererWithCreator)!!
        assertEquals(com.cgens67.innertube.models.Album("Known Show", "MPSPshow"), songWithCreator.album)
        assertEquals(listOf(Artist("Creator Studio", "UCcreator")), songWithCreator.artists)
        assertEquals(true, songWithCreator.isEpisode)
    }
}