package com.cgens67.avidtune.ui.screens.settings

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.media3.common.Player.STATE_READY
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.cgens67.avidtune.LocalPlayerAwareWindowInsets
import com.cgens67.avidtune.LocalPlayerConnection
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.DiscordInfoDismissedKey
import com.cgens67.avidtune.constants.DiscordNameKey
import com.cgens67.avidtune.constants.DiscordTokenKey
import com.cgens67.avidtune.constants.DiscordUseDetailsKey
import com.cgens67.avidtune.constants.DiscordUsernameKey
import com.cgens67.avidtune.constants.EnableDiscordRPCKey
import com.cgens67.avidtune.constants.SliderStyle
import com.cgens67.avidtune.constants.SliderStyleKey
import com.cgens67.avidtune.db.entities.Song
import com.cgens67.avidtune.ui.component.IconButton
import com.cgens67.avidtune.ui.component.InfoLabel
import com.cgens67.avidtune.ui.component.PreferenceEntry
import com.cgens67.avidtune.ui.component.PreferenceGroupTitle
import com.cgens67.avidtune.ui.component.SettingsGeneralCategory
import com.cgens67.avidtune.ui.component.SettingsPage
import com.cgens67.avidtune.ui.component.SlimPlayerSlider
import com.cgens67.avidtune.ui.component.SwitchPreference
import com.cgens67.avidtune.ui.component.TextFieldDialog
import com.cgens67.avidtune.ui.component.WavyPlayerSlider
import com.cgens67.avidtune.ui.component.highlightSetting
import com.cgens67.avidtune.ui.utils.backToMain
import com.cgens67.avidtune.utils.makeTimeString
import com.cgens67.avidtune.utils.rememberEnumPreference
import com.cgens67.avidtune.utils.rememberPreference
import com.my.kizzy.rpc.KizzyRPC
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscordSettings(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    highlightKey: String? = null,
) {
    val playerConnection = LocalPlayerConnection.current
    val song by (playerConnection?.currentSong ?: flowOf(null)).collectAsState(null)
    val isPlaying by (playerConnection?.isPlaying ?: flowOf(false)).collectAsState(false)

    val playbackState by (playerConnection?.playbackState ?: flowOf(0)).collectAsState(0)
    var position by rememberSaveable(playbackState) {
        mutableLongStateOf(playerConnection?.player?.currentPosition ?: 0L)
    }
    var duration by rememberSaveable(playbackState) {
        mutableLongStateOf(playerConnection?.player?.duration ?: 0L)
    }

    var discordToken by rememberPreference(DiscordTokenKey, "")
    var discordUsername by rememberPreference(DiscordUsernameKey, "")
    var discordName by rememberPreference(DiscordNameKey, "")
    var infoDismissed by rememberPreference(DiscordInfoDismissedKey, false)

    val sliderStyle by rememberEnumPreference(SliderStyleKey, SliderStyle.DEFAULT)

    LaunchedEffect(discordToken) {
        val token = discordToken.trim().removeSurrounding("\"")
        if (token.isEmpty()) return@LaunchedEffect
        val result = withContext(Dispatchers.IO) {
            KizzyRPC.getUserInfo(token)
        }
        result.onSuccess {
            discordUsername = it.username
            discordName = it.name
        }
    }

    LaunchedEffect(playbackState, playerConnection) {
        val connection = playerConnection ?: return@LaunchedEffect
        if (playbackState == STATE_READY) {
            while (isActive) {
                delay(100)
                position = connection.player.currentPosition
                duration = connection.player.duration
            }
        }
    }

    val (discordRPC, onDiscordRPCChange) = rememberPreference(
        key = EnableDiscordRPCKey,
        defaultValue = true
    )

    val (useDetails, onUseDetailsChange) = rememberPreference(
        key = DiscordUseDetailsKey,
        defaultValue = false
    )

    val isLoggedIn = remember(discordToken) { discordToken.isNotBlank() }
    var showTokenDialog by rememberSaveable { mutableStateOf(false) }

    if (showTokenDialog) {
        TextFieldDialog(
            onDismiss = { showTokenDialog = false },
            icon = { Icon(painterResource(R.drawable.token), null) },
            onDone = {
                discordToken = it
                showTokenDialog = false
            },
            singleLine = true,
            isInputValid = { it.isNotEmpty() },
            extraContent = {
                InfoLabel(text = stringResource(R.string.token_adv_login_description))
            }
        )
    }

    SettingsPage(
        title = stringResource(R.string.discord_integration),
        navController = navController,
        scrollBehavior = scrollBehavior,
        highlightKey = highlightKey
    ) {
        AnimatedVisibility(
            visible = !infoDismissed,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        painter = painterResource(R.drawable.info),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(end = 16.dp)
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.discord_integration),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.discord_information),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                TextButton(
                    onClick = { infoDismissed = true },
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(stringResource(R.string.dismiss))
                }
            }
        }

        SettingsGeneralCategory(
            title = stringResource(R.string.account),
            items = buildList {
                add {
                    PreferenceEntry(
                        title = {
                            val displayName = discordName.ifBlank {
                                discordUsername.ifBlank { stringResource(R.string.discord) }
                            }
                            Text(if (isLoggedIn) displayName else stringResource(R.string.not_logged_in))
                        },
                        description = if (isLoggedIn && discordUsername.isNotEmpty()) "@$discordUsername" else null,
                        icon = { Icon(painterResource(R.drawable.discord), null) },
                        trailingContent = {
                            if (isLoggedIn) {
                                OutlinedButton(
                                    onClick = {
                                        discordName = ""
                                        discordToken = ""
                                        discordUsername = ""
                                    }
                                ) {
                                    Text(stringResource(R.string.logout))
                                }
                            } else {
                                FilledTonalButton(
                                    onClick = { navController.navigate("settings/discord/login") }
                                ) {
                                    Text(stringResource(R.string.action_login))
                                }
                            }
                        },
                        onClick = {
                            if (!isLoggedIn) navController.navigate("settings/discord/login")
                        }
                    )
                }

                if (!isLoggedIn) {
                    add {
                        PreferenceEntry(
                            title = { Text(stringResource(R.string.advanced_login)) },
                            icon = { Icon(painterResource(R.drawable.token), null) },
                            onClick = { showTokenDialog = true }
                        )
                    }
                }
            }
        )

        SettingsGeneralCategory(
            title = stringResource(R.string.options),
            items = buildList {
                add {
                    SwitchPreference(
                        modifier = Modifier.highlightSetting("discord_rpc"),
                        title = { Text(stringResource(R.string.enable_discord_rpc)) },
                        icon = { Icon(painterResource(R.drawable.discord), null) },
                        checked = discordRPC,
                        onCheckedChange = onDiscordRPCChange,
                        isEnabled = isLoggedIn,
                    )
                }
                add {
                    SwitchPreference(
                        modifier = Modifier.highlightSetting("discord_details"),
                        title = { Text(stringResource(R.string.discord_use_details)) },
                        description = stringResource(R.string.discord_use_details_description),
                        icon = { Icon(painterResource(R.drawable.info), null) },
                        checked = useDetails,
                        onCheckedChange = onUseDetailsChange,
                        isEnabled = isLoggedIn && discordRPC,
                    )
                }
            }
        )

        PreferenceGroupTitle(title = stringResource(R.string.preview))

        EnhancedRichPresence(
            song = song,
            position = position,
            duration = duration,
            isPlaying = isPlaying,
            sliderStyle = sliderStyle
        )

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun EnhancedRichPresence(
    song: Song?,
    position: Long,
    duration: Long,
    isPlaying: Boolean,
    sliderStyle: SliderStyle
) {
    val context = LocalContext.current

    val gradientAlpha by animateFloatAsState(
        targetValue = if (song != null) 0.15f else 0f,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "gradientAlpha"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Box {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = gradientAlpha),
                                MaterialTheme.colorScheme.surface
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .shadow(4.dp, CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.primary,
                                            MaterialTheme.colorScheme.primaryContainer
                                        )
                                    ),
                                    CircleShape
                                )
                                .border(
                                    2.dp,
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.discord),
                                contentDescription = stringResource(R.string.discord),
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Spacer(Modifier.width(12.dp))

                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.discord_listening),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (song != null && isPlaying) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                            ),
                            shadowElevation = 2.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.play),
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.live_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))

                Row(
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(120.dp)
                            .shadow(8.dp, RoundedCornerShape(16.dp))
                    ) {
                        Card(
                            modifier = Modifier.fillMaxSize(),
                            shape = RoundedCornerShape(16.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                        ) {
                            Box(Modifier.fillMaxSize()) {
                                AsyncImage(
                                    model = song?.song?.thumbnailUrl,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .run {
                                            if (song == null) {
                                                background(MaterialTheme.colorScheme.surfaceVariant)
                                            } else this
                                        },
                                    contentScale = ContentScale.Crop
                                )

                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    Color.Transparent,
                                                    Color.Black.copy(alpha = 0.1f)
                                                )
                                            )
                                        )
                                )

                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(8.dp)
                                ) {
                                    val artistAvatar = song?.artists?.firstOrNull()?.thumbnailUrl

                                    Card(
                                        modifier = Modifier.size(36.dp),
                                        shape = CircleShape,
                                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.surface
                                        )
                                    ) {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (artistAvatar != null) {
                                                AsyncImage(
                                                    model = artistAvatar,
                                                    contentDescription = stringResource(R.string.sort_by_artist),
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentScale = ContentScale.Crop
                                                )
                                            } else {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .background(
                                                            Brush.linearGradient(
                                                                colors = listOf(
                                                                    MaterialTheme.colorScheme.primary,
                                                                    MaterialTheme.colorScheme.secondary
                                                                )
                                                            )
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Image(
                                                        painter = painterResource(R.drawable.avidtune),
                                                        contentDescription = stringResource(R.string.app_name),
                                                        modifier = Modifier
                                                            .size(20.dp)
                                                            .alpha(0.9f),
                                                        colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onPrimary)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.width(16.dp))

                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = song?.song?.title ?: stringResource(R.string.no_track_playing),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(Modifier.height(6.dp))

                        Text(
                            text = song?.artists?.joinToString { it.name } ?: stringResource(R.string.unknown_artist),
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        song?.album?.title?.let { albumTitle ->
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = albumTitle,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                    }
                }

                if (song != null) {
                    Spacer(Modifier.height(20.dp))

                    EnhancedProgressBar(
                        position = position,
                        duration = duration,
                        isPlaying = isPlaying,
                        sliderStyle = sliderStyle
                    )
                }

                Spacer(Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FilledTonalButton(
                        enabled = song != null,
                        onClick = {
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                "https://music.youtube.com/watch?v=${song?.id}".toUri()
                            )
                            context.startActivity(intent)
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.play),
                            contentDescription = stringResource(R.string.provider_youtube_music),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.provider_youtube_music), maxLines = 1, fontWeight = FontWeight.Medium)
                    }

                    OutlinedButton(
                        onClick = {
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                "https://github.com/cgens67/AvidTune".toUri()
                            )
                            context.startActivity(intent)
                        },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                        )
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.primary,
                                            MaterialTheme.colorScheme.secondary
                                        )
                                    ),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(R.drawable.avidtune),
                                contentDescription = stringResource(R.string.app_name),
                                modifier = Modifier.size(12.dp),
                                colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onPrimary)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.app_name), maxLines = 1, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EnhancedProgressBar(
    position: Long,
    duration: Long,
    isPlaying: Boolean,
    sliderStyle: SliderStyle
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        when (sliderStyle) {
            SliderStyle.DEFAULT -> {
                Slider(
                    value = position.toFloat(),
                    valueRange = 0f..duration.toFloat().coerceAtLeast(1f),
                    onValueChange = {},
                    enabled = false,
                    colors = SliderDefaults.colors(
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                        disabledActiveTrackColor = MaterialTheme.colorScheme.primary,
                        disabledInactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                        disabledThumbColor = MaterialTheme.colorScheme.primary
                    )
                )
            }

            SliderStyle.SQUIGGLY -> {
                WavyPlayerSlider(
                    value = position.toFloat(),
                    valueRange = 0f..duration.toFloat().coerceAtLeast(1f),
                    onValueChange = {},
                    enabled = false,
                    isPlaying = isPlaying,
                    colors = SliderDefaults.colors(
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                        disabledActiveTrackColor = MaterialTheme.colorScheme.primary,
                        disabledInactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                        disabledThumbColor = MaterialTheme.colorScheme.primary
                    ),
                    trackThickness = 5.dp,
                    amplitude = 2.5.dp,
                    wavelength = 30.dp,
                    thumbHeight = 18.dp,
                )
            }

            SliderStyle.SLIM -> {
                SlimPlayerSlider(
                    value = position.toFloat(),
                    valueRange = 0f..duration.toFloat().coerceAtLeast(1f),
                    onValueChange = {},
                    enabled = false,
                    colors = SliderDefaults.colors(
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                        disabledActiveTrackColor = MaterialTheme.colorScheme.primary,
                        disabledInactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                        disabledThumbColor = MaterialTheme.colorScheme.primary
                    )
                )
            }

            SliderStyle.EXPANDING -> {
                LinearProgressIndicator(
                    progress = { (position.toFloat() / duration.toFloat().coerceAtLeast(1f)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = makeTimeString(position),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = makeTimeString(duration),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
