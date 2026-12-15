package com.cgens67.avidtune.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.PlayerBackgroundStyle
import com.cgens67.avidtune.local.isLocalMediaId
import com.cgens67.avidtune.local.localAlbumRoute
import com.cgens67.avidtune.models.MediaMetadata
import com.cgens67.avidtune.ui.component.BottomSheetState

@Composable
internal fun PlayingFromOriginCaption(
    originLabel: String,
    playerBackground: PlayerBackgroundStyle,
    isDarkTheme: Boolean,
    textAlign: TextAlign,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
) {
    val lightInk = playerBackground != PlayerBackgroundStyle.DEFAULT || isDarkTheme
    val textColor = if (lightInk) {
        Color.White.copy(alpha = 0.85f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val textShadow = if (lightInk) {
        Shadow(
            color = Color.Black.copy(alpha = 0.45f),
            offset = Offset(0f, 1f),
            blurRadius = 4f
        )
    } else {
        Shadow.None
    }

    Text(
        text = "${stringResource(R.string.playing_from).trimEnd()} $originLabel",
        style = MaterialTheme.typography.labelSmall.copy(shadow = textShadow),
        fontWeight = FontWeight.Medium,
        color = textColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = textAlign,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(contentPadding)
    )
}

internal fun navigateFromOriginCaption(
    metadata: MediaMetadata?,
    state: BottomSheetState,
    navController: NavController,
    onOpenQueue: () -> Unit,
) {
    if (isLocalMediaId(metadata?.id)) {
        val localAlbumTitle = metadata?.album?.title?.takeIf { it.isNotBlank() }
        if (localAlbumTitle != null) {
            state.collapseSoft()
            navController.navigate(localAlbumRoute(localAlbumTitle))
            return
        }
    } else {
        val albumId = metadata?.album?.id?.takeIf { it.isNotBlank() }
        if (albumId != null) {
            state.collapseSoft()
            val dest = if (albumId.startsWith("MPSP")) {
                "online_playlist/$albumId"
            } else {
                "album/$albumId"
            }
            navController.navigate(dest)
            return
        }
    }
    onOpenQueue()
}
