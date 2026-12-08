package com.cgens67.jiosaavn

import com.cgens67.jiosaavn.crypto.StreamLinkCodec
import com.cgens67.jiosaavn.matching.MatchQuery
import com.cgens67.jiosaavn.matching.TrackMatchEngine
import com.cgens67.jiosaavn.model.SaavnResolutionResult
import com.cgens67.jiosaavn.model.SaavnStreamTier
import com.cgens67.jiosaavn.model.SaavnTrackMatch
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.StandardCharsets
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

class SaavnModuleTest {
    private fun encryptTestUrl(url: String): String {
        val cipher = Cipher.getInstance("DES/ECB/PKCS5Padding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec("38346591".toByteArray(StandardCharsets.US_ASCII), "DES"))
        return Base64.getEncoder().encodeToString(cipher.doFinal(url.toByteArray(StandardCharsets.UTF_8)))
    }

    @Test
    fun streamLinkCodec_decryptsAndRewritesBitrates() {
        val encrypted = encryptTestUrl("http://aac.saavncdn.com/123/abcd_96.mp4")
        val decrypted = StreamLinkCodec.decryptBaseUrlResult(encrypted).getOrNull()
        assertEquals("https://aac.saavncdn.com/123/abcd_96.mp4", decrypted)

        val candidates = StreamLinkCodec.buildCandidateRenditionUrls(
            decryptedUrl = decrypted!!,
            targetTier = SaavnStreamTier.HIGH_320,
            supports320 = true,
        )
        assertEquals("https://aac.saavncdn.com/123/abcd_320.mp4", candidates[0].second)
        assertEquals("https://aac.saavncdn.com/123/abcd_160.mp4", candidates[1].second)
        assertEquals("https://aac.saavncdn.com/123/abcd_96.mp4", candidates[2].second)
    }

    @Test
    fun streamLinkCodec_reportsErrorOnInvalidPayload() {
        val res = StreamLinkCodec.decryptBaseUrlResult("   ")
        assertTrue(res.isFailure)
    }

    @Test
    fun trackMatchEngine_doesNotFalseRejectWordsContainingModifierSubstrings() {
        val query = MatchQuery(
            title = "Stay Alive",
            artists = listOf("Jung Kook"),
            durationSeconds = 210,
        )
        val candidates = listOf(
            SaavnTrackMatch(
                id = "1",
                title = "Stay Alive",
                subtitle = "Jung Kook",
                artists = listOf("Jung Kook"),
                album = null,
                durationSeconds = 211,
                encryptedUrl = "abc",
                has320Kbps = true,
            ),
            SaavnTrackMatch(
                id = "2",
                title = "Stay Alive (Live)",
                subtitle = "Jung Kook",
                artists = listOf("Jung Kook"),
                album = null,
                durationSeconds = 211,
                encryptedUrl = "def",
                has320Kbps = true,
            ),
        )
        val matched = TrackMatchEngine.selectBestMatch(query, candidates)
        assertNotNull(matched)
        assertEquals("1", matched!!.id)
    }

    @Test
    fun trackMatchEngine_matchesWhenYouTubeMetadataUsesUploaderChannel() {
        val query = MatchQuery(
            title = "Kesariya (Official Video) | Brahmāstra",
            artists = listOf("SonyMusicIndiaVEVO"),
            durationSeconds = 268,
            artistsAreLikelyUploader = true,
        )
        val candidates = listOf(
            SaavnTrackMatch(
                id = "saavn_1",
                title = "Kesariya",
                subtitle = "Pritam, Arijit Singh",
                artists = listOf("Pritam", "Arijit Singh"),
                album = "Brahmastra",
                durationSeconds = 268,
                encryptedUrl = "enc",
                has320Kbps = true,
            ),
        )
        val matched = TrackMatchEngine.selectBestMatch(query, candidates)
        assertNotNull(matched)
        assertEquals("saavn_1", matched!!.id)
    }

    @Test
    fun parseTrackObject_fallsBackFromEmptyMoreInfoToRootFields() {
        val json = JSONObject(
            """
            {
              "id": "track_99",
              "title": "Test Song &amp; Co",
              "subtitle": "Artist A - Album X",
              "encrypted_media_url": "ROOT_ENC",
              "album": "Root Album",
              "language": "hindi",
              "duration": "205",
              "320kbps": "true",
              "more_info": {
                "duration": "205"
              }
            }
            """.trimIndent(),
        )
        val parsed = SaavnRepository.parseTrackObject(json)
        assertNotNull(parsed)
        assertEquals("ROOT_ENC", parsed!!.encryptedUrl)
        assertEquals("Root Album", parsed.album)
        assertEquals("hindi", parsed.primaryLanguage)
        assertEquals("Test Song & Co", parsed.title)
        assertTrue(parsed.has320Kbps)
    }

    @Test
    fun parseJsonSafely_stripsLeadingAndTrailingNoise() {
        val parsed = SaavnRepository.parseJsonSafely("<html><!--noise-->{\"results\":[1,2]}trailing")
        assertNotNull(parsed)
        assertEquals(2, parsed!!.getJSONArray("results").length())
        assertNull(SaavnRepository.parseJsonSafely("<html>403 Forbidden</html>"))
    }

    @Test
    fun resolvePlaybackStreamDetailed_failsCleanlyOnBlankTitle() {
        val result = SaavnRepository.resolvePlaybackStreamDetailed(
            videoId = "vid1",
            query = MatchQuery(title = "   "),
            tier = SaavnStreamTier.HIGH_320,
        )
        assertTrue(result is SaavnResolutionResult.Failure)
        assertEquals("METADATA", (result as SaavnResolutionResult.Failure).stage)
    }
}
