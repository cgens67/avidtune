package com.cgens67.jiosaavn.model

enum class SaavnStreamTier(val bitrateKbps: Int, val bitrateBps: Int, val suffixTag: String) {
    HIGH_320(bitrateKbps = 320, bitrateBps = 320_000, suffixTag = "_320.mp4"),
    MEDIUM_160(bitrateKbps = 160, bitrateBps = 160_000, suffixTag = "_160.mp4"),
    LOW_96(bitrateKbps = 96, bitrateBps = 96_000, suffixTag = "_96.mp4"),
}

data class SaavnTrackMatch(
    val id: String,
    val title: String,
    val subtitle: String,
    val artists: List<String>,
    val album: String?,
    val durationSeconds: Int,
    val encryptedUrl: String,
    val has320Kbps: Boolean,
    val primaryLanguage: String = "",
    val isExplicit: Boolean = false,
    val isProOnly: Boolean = false,
)

data class SaavnStreamResult(
    val trackId: String,
    val title: String,
    val artists: List<String>,
    val album: String?,
    val durationSeconds: Int,
    val streamUrl: String,
    val bitrateBps: Int,
    val sampleRate: Int = 44_100,
    val tier: SaavnStreamTier,
)

sealed class SaavnResolutionResult {
    data class Success(val stream: SaavnStreamResult) : SaavnResolutionResult()

    data class Failure(
        val stage: String,
        val summary: String,
        val details: String,
        val cause: Throwable? = null,
    ) : SaavnResolutionResult()
}

internal fun String.unescapeHtmlEntities(): String {
    if (isEmpty() || !contains('&')) return this
    return this
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#039;", "'")
        .replace("&apos;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&nbsp;", " ")
        .replace("&#39;", "'")
}
