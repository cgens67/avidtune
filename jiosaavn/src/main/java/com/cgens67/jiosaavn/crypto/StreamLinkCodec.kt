package com.cgens67.jiosaavn.crypto

import com.cgens67.jiosaavn.model.SaavnStreamTier
import java.nio.charset.StandardCharsets
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

object StreamLinkCodec {
    private const val DES_KEY = "38346591"
    private const val CIPHER_SPEC = "DES/ECB/PKCS5Padding"
    private val BITRATE_SUFFIX_REGEX = Regex("_(48|64|96|128|160|320)(?:\\.(mp4|m4a))?$", RegexOption.IGNORE_CASE)

    fun decryptBaseUrl(encryptedPayload: String): String? =
        decryptBaseUrlResult(encryptedPayload).getOrNull()

    fun decryptBaseUrlResult(encryptedPayload: String): Result<String> {
        val trimmed = encryptedPayload.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("Encrypted media URL is blank"))
        }

        return runCatching {
            val normalized = trimmed.replace("\\/", "/")
            val rawBytes = try {
                Base64.getMimeDecoder().decode(normalized)
            } catch (_: IllegalArgumentException) {
                Base64.getUrlDecoder().decode(normalized)
            }
            val keySpec = SecretKeySpec(DES_KEY.toByteArray(StandardCharsets.US_ASCII), "DES")
            val cipher = Cipher.getInstance(CIPHER_SPEC)
            cipher.init(Cipher.DECRYPT_MODE, keySpec)
            val decryptedBytes = cipher.doFinal(rawBytes)
            val decoded = String(decryptedBytes, StandardCharsets.UTF_8)
                .trim { it <= ' ' || it == '\u0000' }

            if (decoded.isBlank()) {
                throw IllegalStateException("Decrypted stream URL is empty")
            }
            if (decoded.startsWith("http://", ignoreCase = true)) {
                "https://${decoded.substring(7)}"
            } else {
                decoded
            }
        }
    }

    fun buildCandidateRenditionUrls(
        decryptedUrl: String,
        targetTier: SaavnStreamTier,
        supports320: Boolean,
    ): List<Pair<SaavnStreamTier, String>> {
        val cleanUrl = decryptedUrl.trim()
        if (cleanUrl.isEmpty()) return emptyList()

        // Non-mp4/m4a streams (e.g. HLS .m3u8) cannot be rewritten by suffix
        if (!cleanUrl.contains(".mp4", ignoreCase = true) && !cleanUrl.contains(".m4a", ignoreCase = true)) {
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

        val rewrittenCandidates = preferredOrder.map { tier ->
            val match = BITRATE_SUFFIX_REGEX.find(basePath)
            val rewrittenPath = if (match != null) {
                val ext = match.groupValues.getOrNull(2)?.takeIf { it.isNotBlank() } ?: "mp4"
                BITRATE_SUFFIX_REGEX.replace(basePath, "_${tier.bitrateKbps}.$ext")
            } else {
                basePath
            }
            val finalUrl = if (queryPart.isNotEmpty()) "$rewrittenPath?$queryPart" else rewrittenPath
            tier to finalUrl
        }

        // Always keep original decrypted URL as fallback if suffix rewrite wasn't identical
        val originalFallbackTier = when {
            basePath.contains("_320", ignoreCase = true) -> SaavnStreamTier.HIGH_320
            basePath.contains("_160", ignoreCase = true) -> SaavnStreamTier.MEDIUM_160
            else -> SaavnStreamTier.LOW_96
        }

        return (rewrittenCandidates + (originalFallbackTier to cleanUrl)).distinctBy { it.second }
    }
}
