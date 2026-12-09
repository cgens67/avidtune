package com.cgens67.jiosaavn.matching

import com.cgens67.jiosaavn.model.SaavnTrackMatch
import java.text.Normalizer
import java.util.Locale
import kotlin.math.abs

data class MatchQuery(
    val title: String,
    val artists: List<String> = emptyList(),
    val album: String? = null,
    val durationSeconds: Int? = null,
    val isExplicit: Boolean? = null,
    val isVideo: Boolean = false,
    val artistsAreLikelyUploader: Boolean = false,
)

data class MatchSelectionReport(
    val match: SaavnTrackMatch?,
    val candidateSummaries: List<String> = emptyList(),
)

/**
 * High-accuracy song matcher and title normalizer for JioSaavn.
 * Separates track identity from packaging (film labels, official video tags, noise words)
 * and accurately scores candidates to prevent wrong song matching while unlocking high quality audio.
 */
object TrackMatchEngine {

    // ── Weights and Scoring Constants ───────────────────────────────────────
    private const val BASE_SCORE = 100
    private const val ARTIST_EXACT = 25
    private const val ARTIST_SHARED = 10
    private const val CREDITS_DISAGREE = -30
    private const val CREDIT_OVERRIDE_SEC = 2
    private const val DURATION_TIGHT_BONUS = 40
    private const val DURATION_LOOSE_BONUS = 15
    private const val ALBUM_EXACT_BONUS = 35
    private const val EXPLICIT_MATCH_BONUS = 20
    private const val CONTEXT_SHARED_BONUS = 20
    private const val PRO_ONLY_PENALTY = -25

    private const val DURATION_TIGHT_SEC = 3
    const val DURATION_LIMIT_SEC = 16
    private const val VIDEO_DURATION_LIMIT_SEC = 90

    private const val BRACKET_PASSES = 3
    private const val DASH_PASSES = 3

    // ── Regular Expressions ─────────────────────────────────────────────────
    private val BRACKETED = Regex("""[(\[]([^()\[\]]*)[)\]]""")
    private val DASH = Regex("""\s+[-–—|]+\s+""")
    private val FEATURING = Regex("""\b(?:feat\.?|ft\.?|featuring|with)\b.*""", RegexOption.IGNORE_CASE)
    private val PT_BR_FEATURING = Regex(
        """\bpart\.\s+(?!(?:\d|[ivx]+\b))[^)\]]*[)\]]?|\bpart\s+(?:esp\.?|especial)\b[^)\]]*[)\]]?""",
        RegexOption.IGNORE_CASE,
    )
    private val WORD_SPLIT = Regex("""[\s.·~〜]+""")
    private val NON_ALNUM = Regex("""[^\p{L}\p{N}]""")

    private val ARTIST_SEPARATORS =
        Regex("""\s*(?:[,&/;·|、，×]|\band\b|\bx\b|\bvs\.?\b|\bfeat\.?\b|\bft\.?\b|\bfeaturing\b|\bwith\b)\s*""", RegexOption.IGNORE_CASE)

    private val VERSION_WORDS = setOf(
        "remix", "remixes", "rmx", "refix", "flip", "bootleg", "mashup", "medley",
        "live", "concert", "unplugged", "acoustic", "instrumental", "karaoke",
        "vocals", "vocal", "acapella", "acappella", "backing", "stems", "stem",
        "cover", "demo", "reprise", "remake", "rework", "extended", "edit",
        "version", "mix", "dub", "vip", "session", "sessions",
        "sped", "slowed", "reverb", "nightcore", "lofi", "orchestral", "symphonic",
        "part", "pt", "chapter"
    )

    private val TRAILING_TAKES = setOf(
        "instrumental", "karaoke", "acapella", "acappella", "remix", "rmx", "nightcore",
    )

    private val NOVOCAL_TAKES = setOf(
        "instrumental", "karaoke", "acapella", "acappella", "backing", "stems", "stem",
    )

    private val NEUTRAL_SEGMENTS = setOf(
        "albumversion", "originalversion", "originalmix", "singleversion",
        "radioversion", "radioedit", "stereoversion", "monoversion",
        "studioversion", "fullversion", "standardversion", "explicitversion",
        "deluxeversion", "originaltrack",
    )

    private val YOUTUBE_TYPE_LABELS = setOf(
        "música", "musica", "vídeo", "video", "song", "album", "álbum", "artista", "artist",
    )

    private val NOISE_WORDS = setOf(
        "official", "video", "audio", "lyrics", "lyric", "lyrical", "visualizer",
        "song", "songs", "full", "music", "the", "and", "from", "feat", "ft",
        "featuring", "with", "new", "latest", "free", "download", "remaster",
        "remastered", "explicit", "clean", "bonus", "track", "deluxe", "original",
        "album", "single", "hd", "hq", "4k", "mp3", "clip", "teaser", "promo",
    )

    private val ALBUM_NOISE_WORDS = setOf(
        "album", "deluxe", "edition", "expanded", "remaster", "remastered",
        "version", "explicit", "clean", "bonus", "anniversary",
    )

    private val TRAILING_NOISE = setOf(
        "song", "songs", "video", "audio", "lyrics", "lyric", "lyrical",
        "official", "full", "hd", "hq", "4k", "mp3", "ost", "soundtrack",
    )

    private val JOINING_WORDS = setOf("and", "the", "a", "an")

    // ── Title Parsing ───────────────────────────────────────────────────────

    internal data class TitleParts(
        val words: List<String>,
        val core: String,
        val versions: Set<String>,
        val context: Set<String>,
    )

    internal fun parseTitle(raw: String, artist: String = ""): TitleParts {
        val versions = sortedSetOf<String>()
        val context = mutableSetOf<String>()
        var text = normalize(raw)

        text = text.replace(PT_BR_FEATURING, " ")

        // Multi-pass bracket extraction
        repeat(BRACKET_PASSES) {
            if (!BRACKETED.containsMatchIn(text)) return@repeat
            text = BRACKETED.replace(text) { match ->
                classifySegment(match.groupValues[1], versions, context)
                " "
            }
        }
        text.indexOfFirst { it == '(' || it == '[' }.takeIf { it >= 0 }?.let { open ->
            classifySegment(text.substring(open), versions, context)
            text = text.substring(0, open)
        }

        // Multi-pass dash & pipe extraction
        repeat(DASH_PASSES) {
            val dash = DASH.find(text) ?: return@repeat
            val head = text.substring(0, dash.range.first).trim()
            val tail = text.substring(dash.range.last + 1).trim()
            text = if (isArtistName(head, artist)) {
                classifySegment(head, versions, context)
                tail
            } else {
                classifySegment(tail, versions, context)
                head
            }
        }

        text = text.replace(FEATURING, " ")

        var words = text.split(WORD_SPLIT)
            .map { it.replace(NON_ALNUM, "") }
            .filter { it.isNotEmpty() && it !in JOINING_WORDS }

        while (words.size > 1) {
            val last = words.last()
            if (last in TRAILING_NOISE) {
                words = words.dropLast(1)
            } else if (last in TRAILING_TAKES) {
                versions += last
                words = words.dropLast(1)
            } else {
                break
            }
        }

        return TitleParts(
            words = words,
            core = words.joinToString(""),
            versions = versions,
            context = context,
        )
    }

    private fun classifySegment(
        segment: String,
        versions: MutableSet<String>,
        context: MutableSet<String>,
    ) {
        val words = segment.split(WORD_SPLIT)
            .map { it.replace(NON_ALNUM, "") }
            .filter { it.isNotEmpty() }
        if (words.isEmpty()) return
        if (words.joinToString("") in NEUTRAL_SEGMENTS) return
        val marks = words.filter { it in VERSION_WORDS }
        if (marks.isNotEmpty()) {
            versions += marks
            return
        }
        context += words.filter { it.length > 2 && it !in NOISE_WORDS }
    }

    private fun isArtistName(text: String, artist: String): Boolean {
        if (artist.isBlank() || text.isBlank()) return false
        val words = text.split(WORD_SPLIT).map { it.replace(NON_ALNUM, "") }.filter { it.isNotEmpty() }
        if (words.isEmpty()) return false
        val credited = normalize(artist).split(WORD_SPLIT)
            .map { it.replace(NON_ALNUM, "") }
            .filter { it.isNotEmpty() }
            .toSet()
        return words.all { it in credited }
    }

    private fun normalize(text: String): String =
        Normalizer.normalize(text, Normalizer.Form.NFKC)
            .lowercase(Locale.ROOT)
            .replace("&", " and ")

    // ── Search Query Generation ─────────────────────────────────────────────

    fun cleanTrackTitle(rawTitle: String): String =
        searchableTitle(rawTitle, "")

    fun cleanArtistName(rawArtist: String): String =
        primaryArtist(rawArtist)

    fun searchableTitle(title: String, artist: String = ""): String =
        parseTitle(title, artist).let { (it.words + it.versions).joinToString(" ") }

    fun primaryArtist(artist: String): String {
        val raw = normalize(artist).split(ARTIST_SEPARATORS).firstOrNull()?.trim().orEmpty()
        val cleaned = raw.replace(Regex("""\s*(?:-\s*topic|vevo|official(?:\s+channel)?)$""", RegexOption.IGNORE_CASE), "").trim()
        return cleaned.takeUnless { it in YOUTUBE_TYPE_LABELS }.orEmpty()
    }

    fun generateSearchQueries(query: MatchQuery): List<String> {
        val artistStr = query.artists.joinToString(", ")
        val title = searchableTitle(query.title, artistStr)
        if (title.isBlank()) return emptyList()

        val artist = primaryArtist(artistStr)
        val queries = mutableListOf<String>()
        if (artist.isNotBlank()) {
            queries.add("$title $artist")
        }
        queries.add(title)
        return queries.distinct()
    }

    // ── Candidate Scoring & Selection ───────────────────────────────────────

    fun selectBestMatch(
        query: MatchQuery,
        candidates: List<SaavnTrackMatch>,
        minAcceptanceScore: Double = 0.50,
    ): SaavnTrackMatch? =
        selectBestMatchWithDiagnostics(query, candidates, minAcceptanceScore).match

    fun selectBestMatchWithDiagnostics(
        query: MatchQuery,
        candidates: List<SaavnTrackMatch>,
        minAcceptanceScore: Double = 0.50,
    ): MatchSelectionReport {
        if (candidates.isEmpty()) return MatchSelectionReport(match = null)

        val summaries = ArrayList<String>(minOf(candidates.size, 5))
        var bestCandidate: SaavnTrackMatch? = null
        var bestScore = Int.MIN_VALUE

        for (candidate in candidates) {
            val scoreResult = scoreCandidate(candidate, query)
            if (scoreResult.score == null) {
                if (summaries.size < 5) {
                    summaries.add("'${candidate.title}' rejected: ${scoreResult.rejectReason}")
                }
                continue
            }

            val score = scoreResult.score
            if (summaries.size < 5) {
                summaries.add("'${candidate.title}' (${candidate.artists.joinToString()}) score=$score")
            }

            if (score > bestScore) {
                bestScore = score
                bestCandidate = candidate
            }
        }

        return MatchSelectionReport(match = bestCandidate, candidateSummaries = summaries)
    }

    private data class CandidateScoreResult(
        val score: Int?,
        val rejectReason: String = "",
    )

    private fun scoreCandidate(candidate: SaavnTrackMatch, query: MatchQuery): CandidateScoreResult {
        val targetArtist = query.artists.joinToString(", ")
        val candidateArtist = candidate.artists.joinToString(", ").ifBlank { candidate.subtitle }

        val wanted = parseTitle(query.title, targetArtist)
        val got = parseTitle(candidate.title, candidateArtist)

        if (wanted.core.isBlank() || got.core.isBlank()) {
            return CandidateScoreResult(null, "blank title core")
        }

        // Title core check
        val isTitleMatch = when {
            wanted.core == got.core -> true
            wanted.core.length <= 3 || got.core.length <= 3 -> false
            else -> wanted.core.contains(got.core) || got.core.contains(wanted.core)
        }
        if (!isTitleMatch) {
            return CandidateScoreResult(null, "title core mismatch ('${wanted.core}' vs '${got.core}')")
        }

        // Strict version check: Remix, Live, Acoustic, Instrumental must match in both directions
        val albumMarks = albumVersionMarkers(candidate.album)
        val effectiveVersions = got.versions + (albumMarks intersect NOVOCAL_TAKES) +
                (albumMarks intersect wanted.versions)
        if (wanted.versions != effectiveVersions) {
            return CandidateScoreResult(null, "version mismatch: wanted=${wanted.versions}, got=$effectiveVersions")
        }

        // Artist check
        val creditedArtist = artistScore(targetArtist, candidateArtist)
        val expectedDur = query.durationSeconds
        val candDur = candidate.durationSeconds.takeIf { it > 0 }

        // Duration guard
        val durScore = durationScore(
            expectedDur,
            candDur,
            allowVideoDrift = query.isVideo && creditedArtist != null,
        )
        if (durScore == null) {
            val delta = if (expectedDur != null && candDur != null) abs(expectedDur - candDur) else -1
            return CandidateScoreResult(null, "duration drift ${delta}s exceeds limit (${candDur}s vs ${expectedDur}s)")
        }

        val overrideLimit = if (query.artistsAreLikelyUploader) 3 else CREDIT_OVERRIDE_SEC
        val artist = creditedArtist
            ?: CREDITS_DISAGREE.takeIf {
                !query.isVideo && withinSeconds(candDur, expectedDur, overrideLimit)
            }
        if (artist == null) {
            return CandidateScoreResult(null, "artist mismatch ('$targetArtist' vs '$candidateArtist') with duration drift")
        }

        // Explicit check
        val explicit = explicitScore(query.isExplicit, candidate.isExplicit)
        if (explicit == null) {
            return CandidateScoreResult(null, "explicit content mismatch")
        }

        val album = albumScore(query.album, candidate.album)
        val context = contextScore(wanted, got)
        val proPenalty = if (candidate.isProOnly) PRO_ONLY_PENALTY else 0

        val total = BASE_SCORE + artist + durScore + album + explicit + context + proPenalty
        return CandidateScoreResult(total)
    }

    private fun withinSeconds(gotSec: Int?, wantedSec: Int?, seconds: Int): Boolean {
        if (gotSec == null || wantedSec == null) return false
        return abs(wantedSec - gotSec) <= seconds
    }

    // ── Artist Scoring ──────────────────────────────────────────────────────

    private fun artistScore(wanted: String, got: String): Int? {
        val want = artistNames(wanted)
        val have = artistNames(got)
        if (want.isEmpty() || have.isEmpty()) return 0
        val shared = sharesArtist(wanted, got)
        if (!shared) return null
        return if (want == have) ARTIST_EXACT else ARTIST_SHARED
    }

    fun sharesArtist(wanted: String, got: String): Boolean {
        val want = artistNames(wanted)
        val have = artistNames(got)
        return want.isNotEmpty() && have.isNotEmpty() &&
                want.any { w -> have.any { h -> sameArtist(w, h) } }
    }

    private fun artistNames(value: String): Set<List<String>> = normalize(value)
        .split(ARTIST_SEPARATORS)
        .map { name ->
            name.split(WORD_SPLIT)
                .map { it.replace(NON_ALNUM, "") }
                .filter { it.length > 1 }
        }
        .filter { it.isNotEmpty() }
        .toSet()

    private fun sameArtist(a: List<String>, b: List<String>): Boolean = runOf(a, b) || runOf(b, a)

    private fun runOf(outer: List<String>, inner: List<String>): Boolean {
        if (inner.isEmpty() || inner.size > outer.size) return false
        return (0..outer.size - inner.size).any { at ->
            outer.subList(at, at + inner.size) == inner
        }
    }

    // ── Duration Scoring ────────────────────────────────────────────────────

    private fun durationScore(wanted: Int?, got: Int?, allowVideoDrift: Boolean = false): Int? {
        if (wanted == null || got == null) return 0
        val drift = abs(wanted - got)
        return when {
            drift > DURATION_LIMIT_SEC && allowVideoDrift && drift <= VIDEO_DURATION_LIMIT_SEC -> 0
            drift > DURATION_LIMIT_SEC -> null
            drift <= DURATION_TIGHT_SEC -> DURATION_TIGHT_BONUS
            else -> DURATION_LOOSE_BONUS
        }
    }

    // ── Album & Explicit Scoring ────────────────────────────────────────────

    private fun albumScore(wanted: String?, got: String?): Int {
        val want = albumKey(wanted) ?: return 0
        val have = albumKey(got) ?: return 0
        return if (want == have) ALBUM_EXACT_BONUS else 0
    }

    private fun explicitScore(wanted: Boolean?, got: Boolean?): Int? = when {
        wanted == null || got == null -> 0
        wanted != got -> null
        else -> EXPLICIT_MATCH_BONUS
    }

    private fun albumVersionMarkers(album: String?): Set<String> =
        if (album.isNullOrBlank()) emptySet() else parseTitle(album).versions

    private fun albumKey(value: String?): String? {
        var text = normalize(value.orEmpty()).trim()
        if (text.isEmpty()) return null
        repeat(BRACKET_PASSES) { text = BRACKETED.replace(text, " ") }
        val words = text.split(WORD_SPLIT)
            .map { it.replace(NON_ALNUM, "") }
            .filter { it.isNotEmpty() && it !in ALBUM_NOISE_WORDS }
        return words.joinToString("").takeIf { it.isNotEmpty() }
    }

    private fun contextScore(wanted: TitleParts, got: TitleParts): Int =
        if (wanted.context.any { it in got.context }) CONTEXT_SHARED_BONUS else 0
}
