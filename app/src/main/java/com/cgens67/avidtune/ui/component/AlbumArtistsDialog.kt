package com.cgens67.avidtune.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.cgens67.avidtune.R
import com.cgens67.avidtune.db.entities.ArtistEntity
import com.cgens67.avidtune.db.entities.Song
import com.cgens67.innertube.pages.PageHelper

@Immutable
data class AlbumTrackArtistEntry(
    val id: String,
    val name: String,
    val thumbnailUrl: String? = null,
    val trackCount: Int = 0,
    val artistEntity: ArtistEntity? = null,
)

private data class MutableAlbumArtistAccumulator(
    val nameKey: String,
    var artist: ArtistEntity,
    var trackCount: Int = 0,
)

fun isVariousArtistsName(
    name: String?,
    localizedVariousLabel: String? = null,
): Boolean {
    val trimmed = name?.trim().orEmpty()
    if (trimmed.isEmpty()) return false
    if (trimmed.equals("Various Artists", ignoreCase = true)) return true
    if (!localizedVariousLabel.isNullOrBlank() &&
        trimmed.equals(localizedVariousLabel.trim(), ignoreCase = true)
    ) {
        return true
    }
    return false
}

fun extractAlbumTrackArtists(
    songs: List<Song>,
    albumTitle: String? = null,
    localizedVariousLabel: String? = null,
): List<AlbumTrackArtistEntry> {
    if (songs.isEmpty()) return emptyList()
    val cleanAlbumTitle = albumTitle?.trim()
    val entriesByKey = LinkedHashMap<String, MutableAlbumArtistAccumulator>()

    for (song in songs) {
        val seenKeysInSong = HashSet<String>()
        for (artist in song.artists) {
            val cleanName = artist.name.trim()
            if (cleanName.isBlank()) continue
            if (isVariousArtistsName(cleanName, localizedVariousLabel)) continue
            if (PageHelper.isInvalidArtistToken(cleanName)) continue
            if (cleanAlbumTitle != null &&
                cleanName.equals(cleanAlbumTitle, ignoreCase = true) &&
                !artist.isYouTubeArtist
            ) {
                continue
            }

            val nameKey = cleanName.lowercase()
            val hasDifferentYouTubeIdForSameName = entriesByKey.values.any { acc ->
                acc.nameKey == nameKey &&
                    acc.artist.isYouTubeArtist &&
                    artist.isYouTubeArtist &&
                    acc.artist.id != artist.id
            }
            val bucketKey = if (hasDifferentYouTubeIdForSameName) {
                "yt:${artist.id}"
            } else {
                "name:$nameKey"
            }

            val acc = entriesByKey.getOrPut(bucketKey) {
                MutableAlbumArtistAccumulator(
                    nameKey = nameKey,
                    artist = artist.copy(name = cleanName),
                )
            }

            val currentIsYt = acc.artist.isYouTubeArtist
            val incomingIsYt = artist.isYouTubeArtist
            val currentThumb = acc.artist.thumbnailUrl?.takeIf { it.isNotBlank() }
            val incomingThumb = artist.thumbnailUrl?.takeIf { it.isNotBlank() }
            if ((!currentIsYt && incomingIsYt) || (currentThumb == null && incomingThumb != null)) {
                val mergedThumb = incomingThumb ?: currentThumb
                acc.artist = if (!currentIsYt && incomingIsYt) {
                    artist.copy(name = cleanName, thumbnailUrl = mergedThumb)
                } else {
                    acc.artist.copy(thumbnailUrl = mergedThumb)
                }
            }

            if (seenKeysInSong.add(bucketKey)) {
                acc.trackCount += 1
            }
        }
    }

    return entriesByKey.values.map { acc ->
        AlbumTrackArtistEntry(
            id = acc.artist.id,
            name = acc.artist.name,
            thumbnailUrl = acc.artist.thumbnailUrl,
            trackCount = acc.trackCount,
            artistEntity = acc.artist,
        )
    }
}

/**
 * Resolves the primary album artist from track-level credits when album-level
 * artist metadata is missing or marked as "Various Artists".
 *
 * Ensures albums where a single artist performs the majority of tracks (e.g.
 * a solo album with one featured artist track) resolve to that artist instead
 * of being mislabeled as "Various Artists".
 */
fun resolveDominantAlbumTrackArtist(
    trackArtists: List<AlbumTrackArtistEntry>,
    totalSongCount: Int,
): AlbumTrackArtistEntry? {
    if (trackArtists.isEmpty()) return null
    if (trackArtists.size == 1) return trackArtists.first()
    val sorted = trackArtists.sortedByDescending { it.trackCount }
    val top = sorted[0]
    val runnerUp = sorted[1]
    val effectiveTotal = totalSongCount.coerceAtLeast(top.trackCount)
    val share = top.trackCount.toFloat() / effectiveTotal.toFloat()
    return if (top.trackCount >= 2 && top.trackCount > runnerUp.trackCount && share >= 0.6f) {
        top
    } else {
        null
    }
}

@Composable
fun AlbumArtistsDialog(
    artists: List<AlbumTrackArtistEntry>,
    albumTitle: String? = null,
    isLoading: Boolean = false,
    onArtistClick: (AlbumTrackArtistEntry) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp)
                .widthIn(max = 460.dp)
                .heightIn(max = 560.dp)
                .testTag("album_artists_dialog"),
            shape = AlertDialogDefaults.shape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(R.drawable.artist),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.album_artists_dialog_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val subtitle = when {
                            artists.isNotEmpty() -> {
                                val countLabel = pluralStringResource(R.plurals.n_artist, artists.size, artists.size)
                                if (!albumTitle.isNullOrBlank()) "$countLabel • $albumTitle" else countLabel
                            }
                            !albumTitle.isNullOrBlank() -> albumTitle
                            else -> null
                        }
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                )

                when {
                    isLoading && artists.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 36.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp))
                        }
                    }

                    artists.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 28.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.album_artists_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false),
                            contentPadding = PaddingValues(vertical = 6.dp),
                        ) {
                            items(
                                items = artists,
                                key = { "${it.id}:${it.name}" },
                            ) { entry ->
                                AlbumArtistPickerRow(
                                    entry = entry,
                                    onClick = { onArtistClick(entry) },
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("album_artists_dialog_close"),
                    ) {
                        Text(text = stringResource(R.string.close))
                    }
                }
            }
        }
    }
}

@Composable
private fun AlbumArtistPickerRow(
    entry: AlbumTrackArtistEntry,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .testTag("album_artist_picker_row_${entry.id}"),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondaryContainer),
        ) {
            val initial = entry.name.trim().firstOrNull()?.uppercaseChar()?.toString()
            if (!initial.isNullOrBlank()) {
                Text(
                    text = initial,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            } else {
                Icon(
                    painter = painterResource(R.drawable.artist),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp),
                )
            }

            if (!entry.thumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model = entry.thumbnailUrl,
                    contentDescription = entry.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = entry.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (entry.trackCount > 0) {
                Text(
                    text = pluralStringResource(R.plurals.n_song, entry.trackCount, entry.trackCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Icon(
            painter = painterResource(R.drawable.chevron_right),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}
