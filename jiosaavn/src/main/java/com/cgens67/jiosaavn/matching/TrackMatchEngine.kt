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
    val artistsAreLikelyUploader: Boolean = false,
)

data class MatchSelectionReport(
    val match: SaavnTrackMatch?,
    val candidateSummaries: List<String> = emptyList(),
)

object TrackMatchEngine {
    private val PAREN_NOISE = Regex(
        """\((?:official\s*(?:music\s*)?video|official\s*audio|lyric\s*video|lyrics?|audio|visualizer|hd|4k|hq|explicit|clean|remaster(?:ed)?(?:\s*\d{4})?|from\s*[^)]+|feat\.?[^)]*|ft\.?[^)]*)\)""",
        RegexOption.IGNORE_CASE,
    )
    private val BRACKET_NOISE = Regex("""\[[^\]]*]""")
    private val FEAT_SUFFIX = Regex("""\s+(?:feat\.?|ft\.?|featuring)\s+.*$""", RegexOption.IGNORE_CASE)
    private val FROM_SUFFIX = Regex("""\s*\(\s*from\s+"?[^)"]+"?\s*\)\s*""", RegexOption.IGNORE_CASE)
    private val UPLOADER_NOISE = Regex("""\s*(?:-\s*topic|vevo|official(?:\s+channel)?)$""", RegexOption.IGNORE_CASE)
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

    private val VERSION_MODIFIER_REGEXES = VERSION_MODIFIERS.map { mod ->
        mod to Regex("""(?<!\p{L})${Regex.escape(mod)}(?!\p{L})""", RegexOption.IGNORE_CASE)
    }

    fun cleanTrackTitle(rawTitle: String): String {
        var text = rawTitle.trim()
        text = BRACKET_NOISE.replace(text, " ")
        text = PAREN_NOISE.replace(text, " ")
        text = FROM_SUFFIX.replace(text, " ")
        text = FEAT_SUFFIX.replace(text, "")
        return MULTI_SPACE.replace(text, " ").trim(' ', '-', '|', '•')
    }

    fun cleanArtistName(rawArtist: String): String {
        val trimmed = UPLOADER_NOISE.replace(rawArtist.trim(), "")
        return MULTI_SPACE.replace(trimmed, " ").trim(' ', '-', '|', '•')
    }

    fun generateSearchQueries(query: MatchQuery): List<String> {
        val cleanedTitle = cleanTrackTitle(query.title).ifBlank { query.title.trim() }
        val pipeTrimmedTitle = cleanedTitle.substringBefore(" | ").trim()
        val primaryArtist = query.artists
            .map { cleanArtistName(it) }
            .firstOrNull { it.isNotBlank() && !it.equals("Various Artists", ignoreCase = true) }

        val candidates = linkedSetOf<String>()
        if (!primaryArtist.isNullOrBlank()) {
            candidates.add("$pipeTrimmedTitle $primaryArtist")
            if (cleanedTitle != pipeTrimmedTitle) {
                candidates.add("$cleanedTitle $primaryArtist")
            }
        }
        candidates.add(pipeTrimmedTitle)
        if (cleanedTitle != pipeTrimmedTitle) {
            candidates.add(cleanedTitle)
        }
        val dashPrefix = pipeTrimmedTitle.substringBefore(" - ").trim()
        if (dashPrefix.isNotBlank() && dashPrefix != pipeTrimmedTitle && dashPrefix.length >= 3) {
            if (!primaryArtist.isNullOrBlank()) {
                candidates.add("$dashPrefix $primaryArtist")
            }
            candidates.add(dashPrefix)
        }
        return candidates.filter { it.isNotBlank() }.take(4)
    }

    fun selectBestMatch(
        query: MatchQuery,
        candidates: List<SaavnTrackMatch>,
        minAcceptanceScore: Double = 0.50,
    ): SaavnTrackMatch? = selectBestMatchWithDiagnostics(query, candidates, minAcceptanceScore).match

    fun selectBestMatchWithDiagnostics(
        query: MatchQuery,
        candidates: List<SaavnTrackMatch>,
        minAcceptanceScore: Double = 0.50,
    ): MatchSelectionReport {
        if (candidates.isEmpty()) return MatchSelectionReport(match = null)

        val cleanedQueryTitle = cleanTrackTitle(query.title)
        val pipeTrimmedQueryTitle = cleanedQueryTitle.substringBefore(" | ").trim()
        val targetTitleNorm = normalizeComparable(pipeTrimmedQueryTitle.ifBlank { cleanedQueryTitle })
        val fullTitleNorm = normalizeComparable(cleanedQueryTitle)

        val targetArtistsNorm = query.artists
            .flatMap { it.split(",", "&", "/", "feat.", "ft.") }
            .map { normalizeComparable(cleanArtistName(it)) }
            .filter { it.isNotBlank() && it != "various artists" }
            .distinct()

        val targetAlbumNorm = query.album?.let { normalizeComparable(it) }?.takeIf { it.isNotBlank() }
        val rawTitleLower = query.title.lowercase(Locale.ROOT)

        var bestCandidate: SaavnTrackMatch? = null
        var bestScore = Double.NEGATIVE_INFINITY
        val summaries = ArrayList<String>(min(candidates.size, 5))

        for (candidate in candidates) {
            if (candidate.title.isBlank()) continue

            val candTitleNorm = normalizeComparable(cleanTrackTitle(candidate.title))
            if (candTitleNorm.isBlank()) continue

            val titleScore = max(
                computeTextSimilarity(targetTitleNorm, candTitleNorm),
                computeTextSimilarity(fullTitleNorm, candTitleNorm),
            )
            if (titleScore < 0.35) {
                if (summaries.size < 5) {
                    summaries.add("'${candidate.title}' rejected: low title similarity (${formatScore(titleScore)})")
                }
                continue
            }

            // Reject mismatched alternate versions (e.g. Lofi/Remix/Instrumental) using word boundaries
            val candTitleLower = candidate.title.lowercase(Locale.ROOT)
            val mismatchedModifier = VERSION_MODIFIER_REGEXES.firstOrNull { (_, regex) ->
                regex.containsMatchIn(candTitleLower) && !regex.containsMatchIn(rawTitleLower)
            }?.first
            if (mismatchedModifier != null) {
                if (summaries.size < 5) {
                    summaries.add("'${candidate.title}' rejected: modifier '$mismatchedModifier'")
                }
                continue
            }

            // Duration guard when expected duration is known (> 0s)
            var durationBonus = 0.0
            val expectedDuration = query.durationSeconds ?: -1
            if (expectedDuration > 0 && candidate.durationSeconds > 0) {
                val delta = abs(expectedDuration - candidate.durationSeconds)
                if (delta > 45) {
                    if (summaries.size < 5) {
                        summaries.add("'${candidate.title}' rejected: duration delta ${delta}s (${candidate.durationSeconds}s vs ${expectedDuration}s)")
                    }
                    continue
                }
                durationBonus = when {
                    delta <= 3 -> 0.22
                    delta <= 8 -> 0.14
                    delta <= 15 -> 0.05
                    delta <= 25 -> -0.08
                    delta <= 35 -> -0.18
                    else -> -0.26
                }
            }

            // Artist matching
            val candArtistPool = (candidate.artists + candidate.subtitle.split(",", "&"))
                .map { normalizeComparable(cleanArtistName(it)) }
                .filter { it.isNotBlank() }
                .distinct()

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

            // Guard against obvious false-positive covers/different songs when artist metadata is reliable
            val artistMismatchCutoff = if (query.artistsAreLikelyUploader) 0.72 else 0.82
            if (targetArtistsNorm.isNotEmpty() && candArtistPool.isNotEmpty() && artistScore < 0.25 && titleScore < artistMismatchCutoff) {
                if (summaries.size < 5) {
                    summaries.add("'${candidate.title}' rejected: artist mismatch (${formatScore(artistScore)}), title (${formatScore(titleScore)})")
                }
                continue
            }

            val albumBonus = if (targetAlbumNorm != null && !candidate.album.isNullOrBlank()) {
                val candAlbumNorm = normalizeComparable(candidate.album)
                if (computeTextSimilarity(targetAlbumNorm, candAlbumNorm) > 0.7) 0.08 else 0.0
            } else {
                0.0
            }

            val weightedScore = if (targetArtistsNorm.isNotEmpty()) {
                val base = (titleScore * 0.56) + (artistScore * 0.34) + durationBonus + albumBonus
                if (query.artistsAreLikelyUploader && artistScore < 0.25) {
                    max(base, (titleScore * 0.74) + durationBonus + albumBonus)
                } else {
                    base
                }
            } else {
                (titleScore * 0.80) + durationBonus + albumBonus
            }

            if (summaries.size < 5) {
                summaries.add("'${candidate.title}' (${candidate.artists.joinToString()}) score=${formatScore(weightedScore)} [t=${formatScore(titleScore)}, a=${formatScore(artistScore)}]")
            }

            if (weightedScore > bestScore) {
                bestScore = weightedScore
                bestCandidate = candidate
            }
        }

        val accepted = if (bestScore >= minAcceptanceScore) bestCandidate else null
        return MatchSelectionReport(match = accepted, candidateSummaries = summaries)
    }

    private fun formatScore(score: Double): String = String.format(Locale.US, "%.2f", score)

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
        var curr = IntArray(rhs.length + 1) { 0 }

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
