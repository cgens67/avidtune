package com.cgens67.innertube.models.response

import com.cgens67.innertube.utils.YouTubeUrlParser
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerResponseLiveTest {

    private val json = Json {
        ignoreUnknownKeys = true
    }

    @Test
    fun `deserializes active livestream response with hlsManifestUrl and omitted adaptiveFormats`() {
        val raw = """
            {
              "responseContext": {
                "visitorData": "Cgtabcdef"
              },
              "playabilityStatus": {
                "status": "OK"
              },
              "streamingData": {
                "expiresInSeconds": 21600,
                "hlsManifestUrl": "https://manifest.googlevideo.com/api/manifest/hls_variant/example.m3u8"
              },
              "videoDetails": {
                "videoId": "jfKfPfyJRdk",
                "title": "Michael Jackson: The Station",
                "author": "Michael Jackson",
                "channelId": "UC5OrDvL9DscpcAstz7JnQGA",
                "lengthSeconds": "0",
                "isLive": true,
                "isLiveContent": true,
                "isLiveDvrEnabled": true
              }
            }
        """.trimIndent()

        val parsed = json.decodeFromString<PlayerResponse>(raw)
        assertEquals("https://manifest.googlevideo.com/api/manifest/hls_variant/example.m3u8", parsed.streamingData?.hlsManifestUrl)
        assertTrue(parsed.streamingData?.adaptiveFormats.isNullOrEmpty())
        assertTrue(parsed.isLiveMetadata)
        assertTrue(parsed.isActiveLiveStream)
        assertEquals(true, parsed.videoDetails?.isLiveDvrEnabled)
    }

    @Test
    fun `distinguishes ended livestream VOD archive from active livestream`() {
        val rawVod = """
            {
              "responseContext": {
                "visitorData": "Cgtabcdef"
              },
              "playabilityStatus": {
                "status": "OK"
              },
              "streamingData": {
                "expiresInSeconds": 21600,
                "adaptiveFormats": [
                  {
                    "itag": 251,
                    "url": "https://rr1---sn.googlevideo.com/videoplayback?itag=251",
                    "mimeType": "audio/webm; codecs=\"opus\"",
                    "bitrate": 140000,
                    "quality": "tiny"
                  }
                ]
              },
              "videoDetails": {
                "videoId": "vod12345678",
                "title": "Archived Live Performance",
                "author": "Artist",
                "channelId": "UC123",
                "lengthSeconds": "3620",
                "isLive": false,
                "isLiveContent": true
              }
            }
        """.trimIndent()

        val parsed = json.decodeFromString<PlayerResponse>(rawVod)
        assertFalse(parsed.isLiveMetadata)
        assertFalse(parsed.isActiveLiveStream)
        assertEquals(1, parsed.streamingData?.adaptiveFormats?.size)
    }

    @Test
    fun `YouTubeUrlParser extracts video id from live URLs`() {
        assertEquals(
            "jfKfPfyJRdk",
            YouTubeUrlParser.extractVideoId("https://www.youtube.com/live/jfKfPfyJRdk?si=abc123")
        )
        assertEquals(
            "jfKfPfyJRdk",
            YouTubeUrlParser.extractVideoId("https://youtube.com/live/jfKfPfyJRdk")
        )
        assertEquals(
            "jfKfPfyJRdk",
            YouTubeUrlParser.extractVideoId("https://music.youtube.com/live/jfKfPfyJRdk")
        )
        assertNotNull(YouTubeUrlParser.createWatchEndpoint("https://www.youtube.com/live/jfKfPfyJRdk"))
    }
}
