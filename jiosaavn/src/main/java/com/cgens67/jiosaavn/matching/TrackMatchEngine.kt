package com.cgens67.jiosaavn.matching

import com.cgens67.jiosaavn.model.SaavnTrackMatch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class MatchQuery(
    val title: String,
    val artists: List<String> = emptyList(),
    val album: String? = null,
    val durationSeconds: Int? = null,
)

object TrackMatchEngine {
    private val PAREN_NOISE = Regex(
        """\((?:official\s*(?:music\s*)?video|official\s*audio|lyric\s*video|lyrics?|audio|visualizer|hd|4k|hq|explicit|clean|remaster(?:ed)?(?:\s*\d{4})?|feat\.?[^)]*|ft\.?[^)]*)\)""",
        RegexOption.IGNORE_CASE,
    )
    private val BRACKET_NOISE = Regex("""\[[^\]]*]""")
    private val FEAT_SUFFIX = Regex("""\s+(?:feat\.?|ft\.?|featuring)\s+.*$""", RegexOption.IGNORE_CASE)
    private val NON_ALNUM = Regex("""[^\p{L}\p{N}\s]""")
    private val MULTI_SPACE = Regex("""\s+""")

    private val VERSION_MODIFIERS = listOf(
        "remix",
        "lofi",
        "lo-fi",
        "slowed",
        "reverb",
        "sped up",
        "nightcore",
        "instrumental",
        "karaoke",
        "8d",
        "ringtone",
        "cover",
        "mashup",
        "unplugged",
        "acoustic",
        "live",
    )

    fun cleanTrackTitle(rawTitle: String): String {
        var text = rawTitle.trim()
        // If "Artist - Title" format is detected and clean stripped portion is meaningful
        text = BRACKET_NOISE.replace(text, " ")
        text = PAREN_NOISE.replace(text, " ")
        text = FEAT_SUFFIX.replace(text, "")
        return MULTI_SPACE.replace(text, " ").trim(' ', '-', '|', '•')
    }

    fun generateSearchQueries(query: MatchQuery): List<String> {
        val cleanedTitle = cleanTrackTitle(query.title).ifBlank { query.title.trim() }
        val primaryArtist = query.artists.firstOrNull { it.isNotBlank() }?.trim()

        val candidates = linkedSetOf<String>()
        if (!primaryArtist.isNullOrBlank()) {
            candidates.add("$cleanedTitle $primaryArtist")
        }
        candidates.add(cleanedTitle)
        if (!primaryArtist.isNullOrBlank() && cleanedTitle != query.title.trim()) {
            candidates.add("${query.title.trim()} $primaryArtist")
        }
        return candidates.filter { it.isNotBlank() }.take(3)
    }

    fun selectBestMatch(
        query: MatchQuery,
        candidates: List<SaavnTrackMatch>,
        minAcceptanceScore: Double = 0.52,
    ): SaavnTrackMatch? {
        if (candidates.isEmpty()) return null

        val targetTitleNorm = normalizeComparable(cleanTrackTitle(query.title))
        val targetArtistsNorm = query.artists
            .flatMap { it.split(",", "&", "/", "feat.", "ft.") }
            .map { normalizeComparable(it) }
            .filter { it.isNotBlank() }
        val targetAlbumNorm = query.album?.let { normalizeComparable(it) }?.takeIf { it.isNotBlank() }
        val rawTitleLower = query.title.lowercase(Locale.ROOT)

        var bestCandidate: SaavnTrackMatch? = null
        var bestScore = Double.NEGATIVE_INFINITY

        for (candidate in candidates) {
            if (candidate.title.isBlank()) continue

            val candTitleNorm = normalizeComparable(cleanTrackTitle(candidate.title))
            if (candTitleNorm.isBlank()) continue

            val titleScore = computeTextSimilarity(targetTitleNorm, candTitleNorm)
            if (titleScore < 0.35) continue

            // Reject mismatched alternate versions (e.g. Lofi/Remix/Instrumental when user wanted original)
            val candTitleLower = candidate.title.lowercase(Locale.ROOT)
            val modifierMismatch = VERSION_MODIFIERS.any { mod ->
                candTitleLower.contains(mod) && !rawTitleLower.contains(mod)
            }
            if (modifierMismatch) continue

            // Duration guard when expected duration is known (> 0s)
            var durationBonus = 0.0
            val expectedDuration = query.durationSeconds ?: -1
            if (expectedDuration > 0 && candidate.durationSeconds > 0) {
                val delta = abs(expectedDuration - candidate.durationSeconds)
                if (delta > 35) continue
                durationBonus = when {
                    delta <= 3 -> 0.22
                    delta <= 8 -> 0.14
                    delta <= 15 -> 0.05
                    delta <= 25 -> -0.10
                    else -> -0.25
                }
            }

            // Artist matching
            val candArtistPool = (candidate.artists + candidate.subtitle.split(",", "&"))
                .map { normalizeComparable(it) }
                .filter { it.isNotBlank() }

            val artistScore = if (targetArtistsNorm.isEmpty() || candArtistPool.isEmpty()) {
                0.0
            } else {
                var maxArtistSim = 0.0
                for (expectedArtist in targetArtistsNorm) {
                    for (candArtist in candArtistPool) {
                        val sim = computeTextSimilarity(expectedArtist, candArtist)
                        if (sim > maxArtistSim) maxArtistSim = sim
                    }
                }
                maxArtistSim
            }

            // Reject when artists were provided on both sides but have near-zero overlap and title isn't exact
            if (targetArtistsNorm.isNotEmpty() && candArtistPool.isNotEmpty() && artistScore < 0.25 && titleScore < 0.90) {
                continue
            }

            val albumBonus = if (targetAlbumNorm != null && !candidate.album.isNullOrBlank()) {
                val candAlbumNorm = normalizeComparable(candidate.album)
                if (computeTextSimilarity(targetAlbumNorm, candAlbumNorm) > 0.7) 0.08 else 0.0
            } else {
                0.0
            }

            val weightedScore = if (targetArtistsNorm.isNotEmpty()) {
                (titleScore * 0.56) + (artistScore * 0.34) + durationBonus + albumBonus
            } else {
                (titleScore * 0.80) + durationBonus + albumBonus
            }

            if (weightedScore > bestScore) {
                bestScore = weightedScore
                bestCandidate = candidate
            }
        }

        return if (bestScore >= minAcceptanceScore) bestCandidate else null
    }

    private fun normalizeComparable(input: String): String {
        val stripped = NON_ALNUM.replace(input.lowercase(Locale.ROOT), " ")
        return MULTI_SPACE.replace(stripped, " ").trim()
    }

    private fun computeTextSimilarity(a: String, b: String): Double {
        if (a == b) return 1.0
        if (a.isEmpty() || b.isEmpty()) return 0.0

        val aTokens = a.split(' ').filter { it.isNotEmpty() }.toSet()
        val bTokens = b.split(' ').filter { it.isNotEmpty() }.toSet()
        val tokenDice = if (aTokens.isNotEmpty() && bTokens.isNotEmpty()) {
            val intersection = aTokens.intersect(bTokens).size
            (2.0 * intersection) / (aTokens.size + bTokens.size)
        } else {
            0.0
        }

        val maxLen = max(a.length, b.length)
        val editSimilarity = if (maxLen > 0) {
            1.0 - (levenshteinDistance(a, b).toDouble() / maxLen.toDouble())
        } else {
            0.0
        }

        val containmentBonus = if (a.length >= 4 && b.length >= 4 && (a.contains(b) || b.contains(a))) {
            0.85
        } else {
            0.0
        }

        return max(max(tokenDice, editSimilarity), containmentBonus)
    }

    private fun levenshteinDistance(lhs: String, rhs: String): Int {
        if (lhs == rhs) return 0
        if (lhs.isEmpty()) return rhs.length
        if (rhs.isEmpty()) return lhs.length

        var prev = IntArray(rhs.length + 1) { it }
        var curr = IntArray(rhs.length + 1)

        for (i in lhs.indices) {
            curr[0] = i + 1
            for (j in rhs.indices) {
                val cost = if (lhs[i] == rhs[j]) 0 else 1
                curr[j + 1] = min(min(curr[j] + 1, prev[j + 1] + 1), prev[j] + cost)
            }
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[rhs.length]
    }
}
