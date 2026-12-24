package com.cgens67.avidtune.db.entities

import androidx.compose.runtime.Immutable
import androidx.room.Embedded

@Immutable
data class Artist(
    @Embedded
    val artist: ArtistEntity,
    val timeListened: Int? = 0,
) : LocalItem() {
    override val id: String
        get() = artist.id
    override val title: String
        get() = artist.name
    override val thumbnailUrl: String?
        get() = artist.thumbnailUrl

    val songCount: Int
        get() = artist.songCount
}

fun List<Artist>.deduplicateByName(): List<Artist> {
    if (size <= 1) return this

    val grouped = LinkedHashMap<String, MutableList<Artist>>()
    for (item in this) {
        val normalizedName = item.artist.name.trim().lowercase()
        val key = if (normalizedName.isNotEmpty()) {
            "name:$normalizedName"
        } else {
            "id:${item.id}"
        }
        grouped.getOrPut(key) { mutableListOf() }.add(item)
    }

    return grouped.values.map { candidates ->
        if (candidates.size == 1) return@map candidates.first()
        val best = candidates.maxWith(
            compareBy<Artist>(
                { it.artist.bookmarkedAt != null },
                { !it.artist.isPrivatelyOwnedArtist },
                { it.songCount },
                { it.timeListened ?: 0 },
                { !it.artist.thumbnailUrl.isNullOrBlank() },
            )
        )
        val fallbackThumbnail = best.artist.thumbnailUrl?.takeIf { it.isNotBlank() }
            ?: candidates.firstNotNullOfOrNull { candidate ->
                candidate.artist.thumbnailUrl?.takeIf { it.isNotBlank() }
            }
        if (fallbackThumbnail != best.artist.thumbnailUrl) {
            best.copy(artist = best.artist.copy(thumbnailUrl = fallbackThumbnail))
        } else {
            best
        }
    }
}
