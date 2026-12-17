package com.cgens67.innertube.models

import kotlinx.serialization.Serializable

@Serializable
data class Runs(
    val runs: List<Run>? = null,
)

@Serializable
data class Run(
    val text: String = "",
    val navigationEndpoint: NavigationEndpoint? = null,
)

fun List<Run>.splitBySeparator(): List<List<Run>> {
    val res = mutableListOf<List<Run>>()
    var tmp = mutableListOf<Run>()
    forEach { run ->
        if (run.text.trim() == "•") {
            res.add(tmp)
            tmp = mutableListOf()
        } else {
            tmp.add(run)
        }
    }
    res.add(tmp)
    return res
}

fun List<Run>.splitArtistsByConjunction(): List<Run> {
    val result = mutableListOf<Run>()
    val words = (ArtistConjunctions.conjunctions + listOf("and", "和", "与", "與", "及", "以及")).distinct()
    val wordAlt = words.joinToString("|") { Regex.escape(it) }
    val conjunctionPattern = Regex(
        """(?:\s+(?:$wordAlt)\s+|[,，、]\s*(?:$wordAlt)\s+|[,，、]\s+|\s*&\s*)""",
        RegexOption.IGNORE_CASE
    )
    forEach { run ->
        val text = run.text.replace('\u00a0', ' ')
        val trimmed = text.trim()
        if (com.cgens67.innertube.pages.PageHelper.isInvalidArtistToken(trimmed)) {
            return@forEach
        }
        if (text.contains(conjunctionPattern)) {
            val parts = text.split(conjunctionPattern)
            parts.forEachIndexed { index, part ->
                val cleanPart = part.trim()
                if (!com.cgens67.innertube.pages.PageHelper.isInvalidArtistToken(cleanPart)) {
                    result.add(Run(cleanPart, if (index == 0) run.navigationEndpoint else null))
                }
            }
        } else {
            result.add(run)
        }
    }
    return result
}

object ArtistConjunctions {
    var conjunctions: List<String> = listOf("and", "和", "与", "與", "及")
}

fun List<List<Run>>.clean(): List<List<Run>> {
    val firstGroup = getOrNull(0) ?: return this
    val firstText = firstGroup.joinToString("") { it.text }.trim()
    if (com.cgens67.innertube.pages.PageHelper.isViewsOrPlaysText(firstText)) {
        return drop(1)
    }
    val hasArtistSignals = firstGroup.any { it.navigationEndpoint != null } ||
        firstGroup.any { it.text.contains(" & ") } ||
        ArtistConjunctions.conjunctions.any { conj ->
            firstGroup.any { it.text.trim().equals(conj, ignoreCase = true) }
        }
    return if (hasArtistSignals) this else drop(1)
}

fun List<Run>.oddElements() =
    filterIndexed { index, _ ->
        index % 2 == 0
    }