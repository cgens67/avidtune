package com.cgens67.innertube

import com.cgens67.innertube.models.SongItem
import com.cgens67.innertube.models.response.GetSearchSuggestionsResponse
import com.cgens67.innertube.models.response.SearchResponse
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchSerializationTest {
    @Test
    fun `search and suggestions responses decode with explicitNulls enabled when optional fields are omitted`() {
        val strictJson = Json { ignoreUnknownKeys = true }

        val decodedSummary = strictJson.decodeFromString<SearchResponse>(searchSummaryPayload)
        val firstSection = decodedSummary.contents?.tabbedSearchResultsRenderer?.tabs?.firstOrNull()
            ?.tabRenderer?.content?.sectionListRenderer?.contents?.firstOrNull()
        assertEquals(
            "https://lh3.googleusercontent.com/test=w120-h120-l90-rj",
            firstSection?.musicShelfRenderer?.contents?.firstOrNull()
                ?.musicResponsiveListItemRenderer?.thumbnail?.getThumbnailUrl(),
        )

        val decodedSuggestions = strictJson.decodeFromString<GetSearchSuggestionsResponse>(suggestionsPayload)
        assertEquals(
            "daft punk",
            decodedSuggestions.contents?.firstOrNull()?.searchSuggestionsSectionRenderer
                ?.contents?.firstOrNull()?.searchSuggestionRenderer?.suggestion?.runs?.firstOrNull()?.text,
        )
    }

    @Test
    fun `YouTube searchSuggestions searchSummary search and searchContinuation parse mock responses`() = runBlocking {
        val engine = MockEngine { request ->
            val payload = when {
                request.url.encodedPath.endsWith("/get_search_suggestions") -> suggestionsPayload
                request.url.encodedPath.endsWith("/search") -> {
                    val bodyText = (request.body as io.ktor.http.content.TextContent).text
                    when {
                        request.url.parameters["continuation"] != null || bodyText.contains("continuation") -> searchContinuationPayload
                        bodyText.contains("params") -> searchFilteredPayload
                        else -> searchSummaryPayload
                    }
                }
                else -> error("Unexpected request: ${request.url.encodedPath}")
            }
            respond(payload, headers = headersOf(HttpHeaders.ContentType, "application/json"))
        }

        HttpClient(engine) {
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }.use { client ->
            val field = YouTube::class.java.getDeclaredField("innerTube").apply { isAccessible = true }
            val innerTube = field.get(YouTube) as InnerTube
            val clientField = InnerTube::class.java.getDeclaredField("httpClient").apply { isAccessible = true }
            val transportField = InnerTube::class.java.getDeclaredField("innerTubeX").apply { isAccessible = true }
            val originalClient = clientField.get(innerTube)
            val originalTransport = transportField.get(innerTube)
            try {
                clientField.set(innerTube, client)
                transportField.set(innerTube, transportField.get(InnerTube(client)))

                val suggestions = YouTube.searchSuggestions("daft").getOrThrow()
                assertEquals(listOf("daft punk"), suggestions.queries)
                assertEquals(1, suggestions.recommendedItems.size)

                val summary = YouTube.searchSummary("daft").getOrThrow()
                assertTrue(summary.summaries.isNotEmpty())
                val song = summary.summaries.flatMap { it.items }.filterIsInstance<SongItem>().first()
                assertEquals("vid1", song.id)

                val filtered = YouTube.search("daft", YouTube.SearchFilter.FILTER_SONG).getOrThrow()
                assertEquals(listOf("vid1"), filtered.items.map { it.id })
                assertEquals("cont_token_1", filtered.continuation)

                val cont = YouTube.searchContinuation("cont_token_1").getOrThrow()
                assertEquals(listOf("vid2"), cont.items.map { it.id })
            } finally {
                clientField.set(innerTube, originalClient)
                transportField.set(innerTube, originalTransport)
            }
        }
    }

    private val suggestionsPayload = """{
        "contents": [
            {
                "searchSuggestionsSectionRenderer": {
                    "contents": [
                        {
                            "searchSuggestionRenderer": {
                                "suggestion": {"runs": [{"text": "daft punk"}]},
                                "navigationEndpoint": {"searchEndpoint": {"query": "daft punk"}}
                            }
                        }
                    ]
                }
            },
            {
                "searchSuggestionsSectionRenderer": {
                    "contents": [
                        {
                            "musicResponsiveListItemRenderer": {
                                "flexColumns": [
                                    {"musicResponsiveListItemFlexColumnRenderer": {"text": {"runs": [{"text": "Get Lucky"}]}}},
                                    {"musicResponsiveListItemFlexColumnRenderer": {"text": {"runs": [{"text": "Song"}, {"text": " • "}, {"text": "Daft Punk"}]}}}
                                ],
                                "playlistItemData": {"videoId": "vid1"},
                                "thumbnail": {
                                    "musicThumbnailRenderer": {
                                        "thumbnail": {"thumbnails": [{"url": "https://lh3.googleusercontent.com/test=w120-h120-l90-rj"}]}
                                    }
                                }
                            }
                        }
                    ]
                }
            }
        ]
    }"""

    private val searchSummaryPayload = """{
        "contents": {
            "tabbedSearchResultsRenderer": {
                "tabs": [
                    {
                        "tabRenderer": {
                            "content": {
                                "sectionListRenderer": {
                                    "contents": [
                                        {
                                            "musicShelfRenderer": {
                                                "title": {"runs": [{"text": "Songs"}]},
                                                "contents": [
                                                    {
                                                        "musicResponsiveListItemRenderer": {
                                                            "flexColumns": [
                                                                {"musicResponsiveListItemFlexColumnRenderer": {"text": {"runs": [{"text": "One More Time"}]}}},
                                                                {"musicResponsiveListItemFlexColumnRenderer": {"text": {"runs": [{"text": "Daft Punk"}, {"text": " • "}, {"text": "3:20"}]}}}
                                                            ],
                                                            "playlistItemData": {"videoId": "vid1"},
                                                            "thumbnail": {
                                                                "musicThumbnailRenderer": {
                                                                    "thumbnail": {"thumbnails": [{"url": "https://lh3.googleusercontent.com/test=w120-h120-l90-rj"}]}
                                                                }
                                                            }
                                                        }
                                                    }
                                                ]
                                            }
                                        }
                                    ]
                                }
                            }
                        }
                    }
                ]
            }
        }
    }"""

    private val searchFilteredPayload = """{
        "contents": {
            "tabbedSearchResultsRenderer": {
                "tabs": [
                    {
                        "tabRenderer": {
                            "content": {
                                "sectionListRenderer": {
                                    "contents": [
                                        {
                                            "musicShelfRenderer": {
                                                "contents": [
                                                    {
                                                        "musicResponsiveListItemRenderer": {
                                                            "flexColumns": [
                                                                {"musicResponsiveListItemFlexColumnRenderer": {"text": {"runs": [{"text": "One More Time"}]}}},
                                                                {"musicResponsiveListItemFlexColumnRenderer": {"text": {"runs": [{"text": "Daft Punk"}, {"text": " • "}, {"text": "3:20"}]}}}
                                                            ],
                                                            "playlistItemData": {"videoId": "vid1"},
                                                            "thumbnail": {
                                                                "musicThumbnailRenderer": {
                                                                    "thumbnail": {"thumbnails": [{"url": "https://lh3.googleusercontent.com/test=w120-h120-l90-rj"}]}
                                                                }
                                                            }
                                                        }
                                                    }
                                                ],
                                                "continuations": [
                                                    {"nextContinuationData": {"continuation": "cont_token_1"}}
                                                ]
                                            }
                                        }
                                    ]
                                }
                            }
                        }
                    }
                ]
            }
        }
    }"""

    private val searchContinuationPayload = """{
        "continuationContents": {
            "musicShelfContinuation": {
                "contents": [
                    {
                        "musicResponsiveListItemRenderer": {
                            "flexColumns": [
                                {"musicResponsiveListItemFlexColumnRenderer": {"text": {"runs": [{"text": "Harder Better Faster Stronger"}]}}},
                                {"musicResponsiveListItemFlexColumnRenderer": {"text": {"runs": [{"text": "Daft Punk"}, {"text": " • "}, {"text": "3:44"}]}}}
                            ],
                            "playlistItemData": {"videoId": "vid2"},
                            "thumbnail": {
                                "musicThumbnailRenderer": {
                                    "thumbnail": {"thumbnails": [{"url": "https://lh3.googleusercontent.com/test2=w120-h120-l90-rj"}]}
                                }
                            }
                        }
                    }
                ]
            }
        }
    }"""
}
