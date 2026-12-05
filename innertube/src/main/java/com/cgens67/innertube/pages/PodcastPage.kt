package com.cgens67.innertube.pages

import com.cgens67.innertube.models.Album
import com.cgens67.innertube.models.Artist
import com.cgens67.innertube.models.EpisodeItem
import com.cgens67.innertube.models.MusicMultiRowListItemRenderer
import com.cgens67.innertube.models.MusicResponsiveListItemRenderer
import com.cgens67.innertube.models.PodcastItem
import com.cgens67.innertube.models.Run
import com.cgens67.innertube.models.splitBySeparator
import com.cgens67.innertube.utils.parseTime

data class PodcastPage(
    val podcast: PodcastItem,
    val episodes: List<EpisodeItem>,
    val continuation: String?,
    val isChannelSubscribed: Boolean = false,
) {
    companion object {
        private val TYPE_BADGE_LABELS = setOf(
            "episode", "episodes", "podcast", "podcasts", "video", "videos",
            "song", "songs", "album", "playlist", "single", "ep", "live",
            "upcoming", "premiere", "canción", "cancion", "episodio", "episodios", "folgen",
        )

        private val MONTH_PATTERN =
            """(?:jan(?:uary|v\.?|uar|uari)?|feb(?:ruary|r\.?|rero|ruar|uari)?|févr\.?|mar(?:ch|zo|et|s)?|märz|apr(?:il)?|avr\.?|abr(?:il)?|may(?:o)?|mai|mei|jun(?:e|i|io)?|juin|jul(?:y|i|io)?|juil\.?|aug(?:ust|usto)?|ago(?:sto)?|agu(?:stus)?|ags|août|sep(?:t(?:ember|embre|iembre)?)?|oct(?:ober|ubre|obre)?|okt(?:ober)?|nov(?:ember|iembre|embre)?|nop(?:ember)?|dec(?:ember)?|dic(?:iembre)?|des(?:ember)?|dez(?:ember)?|déc\.?|ene(?:ro)?|mac)"""

        private val RELATIVE_TIME_REGEX = Regex(
            """(?i)^(?:today|yesterday|just\s+now|a\s+moment\s+ago|ayer|hoy|hier|aujourd['’]hui|gestern|heute|kemarin|hari\s+ini|semalam|ontem|hoje|ieri|oggi|今日|昨日|きょう|きのう|今天|昨天|오늘|어제|(?:an?|\d+)\s*(?:seconds?|secs?|s|minutes?|mins?|m|hours?|hrs?|h|days?|d|weeks?|wks?|w|months?|mos?|years?|yrs?|y)\s+ago|\d+\s*[hdw]|hace\s+\d+\s*(?:seg(?:undos?)?|min(?:utos?)?|h(?:oras?)?|d(?:[ií]as?)?|sem(?:anas?)?|mes(?:es)?|a[nñ]os?)|il\s+y\s+a\s+\d+\s*(?:s(?:ec(?:ondes?)?)?|min(?:utes?)?|h(?:eures?)?|j(?:ours?)?|semaines?|mois|ans?)|vor\s+\d+\s*(?:sek(?:unden?)?|min(?:uten?)?|std\.?|stunden?|tag(?:en?)?|wochen?|monat(?:en?)?|jahr(?:en?)?)|\d+\s*(?:detik|menit|jam|hari|minggu|bulan|tahun)(?:\s+yang)?\s+lalu|\d+\s*(?:saat|minit|jam|hari|minggu|bulan|tahun)\s+(?:yang\s+)?lepas|\d+\s*(?:秒|分|分間|時間|日|週間|か月|ヶ月|年|分钟|分鐘|小时|小時|天|周|週|个月|個月)\s*前|\d+\s*(?:초|분|시간|일|주|개월|달|년)\s*전)$"""
        )

        private val CALENDAR_DATE_REGEX = Regex(
            """(?i)^(?:$MONTH_PATTERN\.?\s+\d{1,2}(?:st|nd|rd|th)?(?:\s*,?\s*\d{2,4})?|\d{1,2}(?:st|nd|rd|th)?\.?\s+(?:(?:de|of)\s+)?$MONTH_PATTERN\.?(?:\s*,?\s*(?:de\s+)?\d{2,4})?|\d{4}[-/.]\d{1,2}[-/.]\d{1,2}|\d{1,2}[-/.]\d{1,2}[-/.]\d{2,4}|(?:\d{4}\s*年\s*)?\d{1,2}\s*月\s*\d{1,2}\s*日|(?:\d{4}\s*년\s*)?\d{1,2}\s*월\s*\d{1,2}\s*일|(?:19|20)\d{2})$"""
        )

        private val HUMAN_DURATION_TOKEN_REGEX = Regex(
            """(?i)(\d+)\s*(hours?|hrs?|hr|h|jam|std\.?|시간|時間|小时|小時|minutes?|mins?|min|m|menit|minit|분|分|分钟|分鐘|seconds?|secs?|sec|s|detik|초|秒)"""
        )

        private val HUMAN_DURATION_FULL_REGEX = Regex(
            """(?i)^(?:\d+\s*(?:hours?|hrs?|hr|h|jam|std\.?|시간|時間|小时|小時|minutes?|mins?|min|m|menit|minit|분|分|分钟|分鐘|seconds?|secs?|sec|s|detik|초|秒)\s*)+$"""
        )

        private val COMPACT_RELATIVE_ONLY_REGEX = Regex("""(?i)^\d+\s*[hdw]$""")

        private val COUNT_METADATA_REGEX = Regex(
            """(?i)^\d[\d.,\s]*[kmb万億]?\s*(?:episodes?|eps?|songs?|tracks?|videos?|episodios?|épisodes?|folgen|episod|lagu|video|集|話|화|개)$"""
        )

        data class EpisodeSubtitleMetadata(
            val duration: Int?,
            val publishDateText: String?,
        )

        private fun String.normalizeMetadata(): String = replace('\u00a0', ' ').trim()

        fun isPublishDateText(text: String): Boolean {
            val normalized = text.normalizeMetadata()
            if (normalized.isEmpty()) return false
            return RELATIVE_TIME_REGEX.matches(normalized) || CALENDAR_DATE_REGEX.matches(normalized)
        }

        fun parseEpisodeDuration(text: String): Int? {
            val normalized = text.normalizeMetadata()
            if (normalized.isEmpty()) return null
            normalized.parseTime()?.let { return it }
            if (COMPACT_RELATIVE_ONLY_REGEX.matches(normalized)) return null
            if (!HUMAN_DURATION_FULL_REGEX.matches(normalized)) return null

            var totalSeconds = 0
            for (match in HUMAN_DURATION_TOKEN_REGEX.findAll(normalized)) {
                val value = match.groupValues[1].toIntOrNull() ?: return null
                val unit = match.groupValues[2].lowercase()
                totalSeconds += when {
                    unit.startsWith("h") || unit == "jam" || unit.startsWith("std") ||
                        unit == "시간" || unit == "時間" || unit == "小时" || unit == "小時" -> value * 3600
                    unit.startsWith("m") || unit == "분" || unit == "分" || unit == "分钟" || unit == "分鐘" -> value * 60
                    else -> value
                }
            }
            return totalSeconds.takeIf { it > 0 }
        }

        fun isNonAuthorMetadata(text: String): Boolean {
            val normalized = text.normalizeMetadata()
            if (normalized.isEmpty()) return true
            if (normalized.lowercase() in TYPE_BADGE_LABELS) return true
            if (isPublishDateText(normalized)) return true
            if (parseEpisodeDuration(normalized) != null) return true
            if (PageHelper.extractViews(listOf(Run(normalized, null))) != null) return true
            if (COUNT_METADATA_REGEX.matches(normalized)) return true
            return false
        }

        fun extractEpisodeSubtitleMetadata(runs: List<Run>?): EpisodeSubtitleMetadata {
            val segments = runs?.splitBySeparator().orEmpty()
            var duration: Int? = null
            var publishDateText: String? = null

            for (segment in segments) {
                if (segment.any { it.navigationEndpoint != null }) continue
                val text = segment.joinToString("") { it.text }.normalizeMetadata()
                if (text.isEmpty()) continue

                val parsedDuration = parseEpisodeDuration(text)
                if (parsedDuration != null) {
                    if (duration == null) duration = parsedDuration
                    continue
                }

                if (publishDateText == null && isPublishDateText(text)) {
                    publishDateText = text
                }
            }

            if (duration == null) {
                duration = PageHelper.extractDuration(runs)
            }

            return EpisodeSubtitleMetadata(
                duration = duration,
                publishDateText = publishDateText,
            )
        }

        fun extractPodcastByline(runs: List<Run>?): List<Artist> {
            val linked = PageHelper.extractArtists(runs)
            if (linked.isNotEmpty()) return linked

            val channel =
                runs
                    ?.splitBySeparator()
                    ?.firstNotNullOfOrNull { segment ->
                        segment
                            .takeIf { runsInSegment -> runsInSegment.all { it.navigationEndpoint == null } }
                            ?.joinToString("") { it.text }
                            ?.normalizeMetadata()
                            ?.takeIf { it.isNotEmpty() && !isNonAuthorMetadata(it) }
                    }
            if (channel != null) return listOf(Artist(channel, null))

            val podcast =
                runs?.firstOrNull {
                    it.text.isNotBlank() && it.navigationEndpoint?.browseEndpoint?.isPodcastEndpoint == true
                }
            return podcast
                ?.let { listOf(Artist(it.text.trim(), null)) }
                .orEmpty()
        }

        fun extractPodcastArtists(
            renderer: MusicMultiRowListItemRenderer,
            sectionTitle: List<Run>? = null,
        ): List<Artist> {
            val runs = renderer.secondSubtitle?.runs.orEmpty() + renderer.secondarySubtitle?.runs.orEmpty() + sectionTitle.orEmpty()
            return PageHelper
                .extractArtists(runs)
                .ifEmpty {
                    runs.mapNotNull { run ->
                        run
                            .takeIf { it.text.isNotBlank() && it.navigationEndpoint?.browseEndpoint?.isPodcastEndpoint == true }
                            ?.let { Artist(it.text.trim(), null) }
                    }
                }.ifEmpty {
                    val hasPodcastMenu =
                        renderer.menu?.menuRenderer?.items?.any {
                            it.menuNavigationItemRenderer
                                ?.navigationEndpoint
                                ?.browseEndpoint
                                ?.isPodcastEndpoint == true
                        } == true
                    if (!hasPodcastMenu) return@ifEmpty emptyList()
                    listOf(renderer.secondSubtitle, renderer.secondarySubtitle)
                        .firstNotNullOfOrNull { subtitle ->
                            subtitle
                                ?.runs
                                ?.singleOrNull()
                                ?.takeIf {
                                    it.navigationEndpoint == null &&
                                        it.text.isNotBlank() &&
                                        !isNonAuthorMetadata(it.text)
                                }
                                ?.let { Artist(it.text.trim(), null) }
                        }?.let(::listOf)
                        .orEmpty()
                }
        }

        fun fromMusicMultiRowListItemRenderer(
            renderer: MusicMultiRowListItemRenderer,
            podcast: PodcastItem? = null,
        ): EpisodeItem? {
            val subtitleMetadata = extractEpisodeSubtitleMetadata(renderer.subtitle?.runs)
            val libraryTokens = PageHelper.extractLibraryTokensFromMenuItems(renderer.menu?.menuRenderer?.items)
            val watchEndpoint = renderer.onTap?.anyWatchEndpoint ?: return null
            val episodeId = watchEndpoint.videoId ?: return null

            val resolvedAuthor = podcast?.author ?: extractPodcastArtists(renderer).firstOrNull()?.takeUnless {
                it.id == null && podcast != null && it.name.trim().equals(podcast.title.trim(), ignoreCase = true)
            }

            return EpisodeItem(
                id = episodeId,
                title = renderer.title?.runs?.firstOrNull()?.text ?: return null,
                author = resolvedAuthor,
                podcast = podcast?.let { Album(name = it.title, id = it.id) },
                duration = subtitleMetadata.duration,
                publishDateText = subtitleMetadata.publishDateText,
                thumbnail = renderer.thumbnail?.getThumbnailUrl()
                    ?: podcast?.thumbnail
                    ?: "https://i.ytimg.com/vi/$episodeId/hqdefault.jpg",
                explicit = false,
                endpoint = watchEndpoint,
                libraryAddToken = libraryTokens.addToken,
                libraryRemoveToken = libraryTokens.removeToken,
            )
        }

        fun fromMusicResponsiveListItemRenderer(
            renderer: MusicResponsiveListItemRenderer,
            podcast: PodcastItem? = null,
        ): EpisodeItem? {
            val secondaryRuns =
                renderer.flexColumns
                    .getOrNull(1)
                    ?.musicResponsiveListItemFlexColumnRenderer
                    ?.text
                    ?.runs
            val subtitleMetadata = extractEpisodeSubtitleMetadata(secondaryRuns)
            val libraryTokens = PageHelper.extractLibraryTokensFromMenuItems(renderer.menu?.menuRenderer?.items)
            val resolvedAuthor = podcast?.author ?: extractPodcastByline(secondaryRuns).firstOrNull()?.takeUnless {
                it.id == null && podcast != null && it.name.trim().equals(podcast.title.trim(), ignoreCase = true)
            }

            return EpisodeItem(
                id = renderer.videoId ?: return null,
                title = renderer.flexColumns.firstOrNull()?.musicResponsiveListItemFlexColumnRenderer?.text?.runs?.firstOrNull()?.text ?: return null,
                author = resolvedAuthor,
                podcast = podcast?.let { Album(name = it.title, id = it.id) },
                duration = subtitleMetadata.duration,
                publishDateText = subtitleMetadata.publishDateText,
                thumbnail = renderer.thumbnail?.getThumbnailUrl() ?: return null,
                explicit = renderer.badges?.find { it.musicInlineBadgeRenderer?.icon?.iconType == "MUSIC_EXPLICIT_BADGE" } != null,
                endpoint = renderer.overlay?.musicItemThumbnailOverlayRenderer?.content?.musicPlayButtonRenderer?.playNavigationEndpoint?.watchEndpoint,
                libraryAddToken = libraryTokens.addToken,
                libraryRemoveToken = libraryTokens.removeToken,
            )
        }
    }
}