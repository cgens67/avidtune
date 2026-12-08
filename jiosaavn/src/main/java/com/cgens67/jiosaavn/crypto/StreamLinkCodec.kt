package com.cgens67.jiosaavn.crypto

import com.cgens67.jiosaavn.model.SaavnStreamTier
import java.nio.charset.StandardCharsets
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

object StreamLinkCodec {
    private const val DES_KEY = "38346591"
    private const val CIPHER_SPEC = "DES/ECB/PKCS5Padding"
    private val BITRATE_SUFFIX_REGEX = Regex("_(96|160|320)(?:\\.mp4)?$", RegexOption.IGNORE_CASE)

    fun decryptBaseUrl(encryptedPayload: String): String? {
        val trimmed = encryptedPayload.trim()
        if (trimmed.isEmpty()) return null

        return runCatching {
            val rawBytes = Base64.getDecoder().decode(trimmed)
            val keySpec = SecretKeySpec(DES_KEY.toByteArray(StandardCharsets.US_ASCII), "DES")
            val cipher = Cipher.getInstance(CIPHER_SPEC)
            cipher.init(Cipher.DECRYPT_MODE, keySpec)
            val decryptedBytes = cipher.doFinal(rawBytes)
            val decoded = String(decryptedBytes, StandardCharsets.UTF_8)
                .trim { it <= ' ' || it == '\u0000' }

            if (decoded.isBlank()) return null
            if (decoded.startsWith("http://", ignoreCase = true)) {
                "https://${decoded.substring(7)}"
            } else {
                decoded
            }
        }.getOrNull()
    }

    fun buildCandidateRenditionUrls(
        decryptedUrl: String,
        targetTier: SaavnStreamTier,
        supports320: Boolean,
    ): List<Pair<SaavnStreamTier, String>> {
        val cleanUrl = decryptedUrl.trim()
        if (cleanUrl.isEmpty()) return emptyList()

        // Non-mp4 streams (e.g. HLS .m3u8) cannot be rewritten by suffix
        if (!cleanUrl.contains(".mp4", ignoreCase = true)) {
            return listOf(targetTier to cleanUrl)
        }

        val preferredOrder = when (targetTier) {
            SaavnStreamTier.HIGH_320 -> if (supports320) {
                listOf(SaavnStreamTier.HIGH_320, SaavnStreamTier.MEDIUM_160, SaavnStreamTier.LOW_96)
            } else {
                listOf(SaavnStreamTier.MEDIUM_160, SaavnStreamTier.HIGH_320, SaavnStreamTier.LOW_96)
            }
            SaavnStreamTier.MEDIUM_160 -> listOf(
                SaavnStreamTier.MEDIUM_160,
                SaavnStreamTier.LOW_96,
                SaavnStreamTier.HIGH_320,
            )
            SaavnStreamTier.LOW_96 -> listOf(
                SaavnStreamTier.LOW_96,
                SaavnStreamTier.MEDIUM_160,
            )
        }

        val queryPart = cleanUrl.substringAfter('?', "")
        val basePath = cleanUrl.substringBefore('?')

        return preferredOrder.mapNotNull { tier ->
            val rewrittenPath = if (BITRATE_SUFFIX_REGEX.containsMatchIn(basePath)) {
                BITRATE_SUFFIX_REGEX.replace(basePath, tier.suffixTag)
            } else {
                basePath
            }
            val finalUrl = if (queryPart.isNotEmpty()) "$rewrittenPath?$queryPart" else rewrittenPath
            tier to finalUrl
        }.distinctBy { it.second }
    }
}
