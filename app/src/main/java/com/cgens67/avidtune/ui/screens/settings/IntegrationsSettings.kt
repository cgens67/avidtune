@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.cgens67.avidtune.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.cgens67.avidtune.LocalPlayerAwareWindowInsets
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.DiscordTokenKey
import com.cgens67.avidtune.constants.LastFmSessionKey
import com.cgens67.avidtune.constants.LastFmUsernameKey
import com.cgens67.avidtune.constants.ListenBrainzTokenKey
import com.cgens67.avidtune.constants.ListenBrainzUsernameKey
import com.cgens67.avidtune.rememberAppSystemBarsInsets
import com.cgens67.avidtune.ui.component.IconButton as AppIconButton
import com.cgens67.avidtune.ui.component.highlightSetting
import com.cgens67.avidtune.ui.utils.backToMain
import com.cgens67.avidtune.utils.rememberPreference

@Composable
fun IntegrationsSettings(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    highlightKey: String? = null,
) {
    val discordToken by rememberPreference(DiscordTokenKey, "")
    val lastfmSession by rememberPreference(LastFmSessionKey, "")
    val lastfmUsername by rememberPreference(LastFmUsernameKey, "")
    val listenBrainzToken by rememberPreference(ListenBrainzTokenKey, "")
    val listenBrainzUsername by rememberPreference(ListenBrainzUsernameKey, "")

    val isDark = isSystemInDarkTheme()
    val cardColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    }
    val appSystemBars = rememberAppSystemBarsInsets()

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = appSystemBars,
        topBar = {
            TopAppBar(
                windowInsets = appSystemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                title = {
                    Text(
                        text = stringResource(R.string.integrations),
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                navigationIcon = {
                    AppIconButton(
                        onClick = navController::navigateUp,
                        onLongClick = navController::backToMain,
                        modifier = Modifier.testTag("integrations_back_button"),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.arrow_back),
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f),
                ),
            )
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(
                    LocalPlayerAwareWindowInsets.current.only(
                        WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                    )
                )
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(paddingValues.calculateTopPadding() + 4.dp))

            Text(
                text = stringResource(R.string.integrations),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 6.dp, top = 6.dp, bottom = 8.dp),
            )

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                IntegrationEntryCard(
                    iconRes = R.drawable.discord,
                    accentColor = Color(0xFF5865F2),
                    title = stringResource(R.string.discord_integration),
                    subtitle = if (discordToken.isNotBlank()) {
                        stringResource(R.string.integration_connected)
                    } else {
                        stringResource(R.string.discord_integration_subtitle)
                    },
                    isConnected = discordToken.isNotBlank(),
                    cardColor = cardColor,
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 5.dp, bottomEnd = 5.dp),
                    onClick = { navController.navigate("settings/discord") },
                    modifier = Modifier
                        .highlightSetting("discord_integration")
                        .testTag("integration_discord_card"),
                )

                IntegrationEntryCard(
                    iconRes = R.drawable.ic_lastfm,
                    accentColor = Color(0xFFD51007),
                    title = stringResource(R.string.lastfm_integration),
                    subtitle = if (lastfmSession.isNotBlank() && lastfmUsername.isNotBlank()) {
                        stringResource(R.string.lastfm_signed_in_as, lastfmUsername)
                    } else {
                        stringResource(R.string.lastfm_about_subtitle)
                    },
                    isConnected = lastfmSession.isNotBlank(),
                    cardColor = cardColor,
                    shape = RoundedCornerShape(5.dp),
                    onClick = { navController.navigate("settings/lastfm") },
                    modifier = Modifier
                        .highlightSetting("lastfm_integration")
                        .testTag("integration_lastfm_card"),
                )

                IntegrationEntryCard(
                    iconRes = R.drawable.ic_listenbrainz,
                    accentColor = Color(0xFFEB743B),
                    title = stringResource(R.string.listenbrainz_integration),
                    subtitle = if (listenBrainzToken.isNotBlank() && listenBrainzUsername.isNotBlank()) {
                        stringResource(R.string.lastfm_signed_in_as, listenBrainzUsername)
                    } else {
                        stringResource(R.string.listenbrainz_subtitle)
                    },
                    isConnected = listenBrainzToken.isNotBlank(),
                    cardColor = cardColor,
                    shape = RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp, bottomStart = 24.dp, bottomEnd = 24.dp),
                    onClick = { navController.navigate("settings/listenbrainz") },
                    modifier = Modifier
                        .highlightSetting("listenbrainz_integration")
                        .testTag("integration_listenbrainz_card"),
                )
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun IntegrationEntryCard(
    iconRes: Int,
    accentColor: Color,
    title: String,
    subtitle: String,
    isConnected: Boolean,
    cardColor: Color,
    shape: RoundedCornerShape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        color = cardColor,
        shape = shape,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(MaterialShapes.Cookie12Sided.toShape())
                    .background(accentColor.copy(alpha = if (isConnected) 0.22f else 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp),
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Icon(
                painter = painterResource(R.drawable.navigate_next),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
