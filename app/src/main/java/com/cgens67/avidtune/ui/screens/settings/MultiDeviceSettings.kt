@file:OptIn(ExperimentalMaterial3Api::class, androidx.media3.common.util.UnstableApi::class)

package com.cgens67.avidtune.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.CastConnected
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.SpeakerGroup
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.cgens67.avidtune.LocalPlayerConnection
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.AutoResumeOnCarConnectKey
import com.cgens67.avidtune.constants.EnableCastSupportKey
import com.cgens67.avidtune.constants.ShowWatchQuickActionsKey
import com.cgens67.avidtune.playback.EcosystemStatusUi
import com.cgens67.avidtune.ui.component.DeviceOutputBottomSheet
import com.cgens67.avidtune.ui.component.PreferenceEntry
import com.cgens67.avidtune.ui.component.SettingsGeneralCategory
import com.cgens67.avidtune.ui.component.SettingsPage
import com.cgens67.avidtune.ui.component.SwitchPreference
import com.cgens67.avidtune.ui.component.highlightSetting
import com.cgens67.avidtune.utils.rememberPreference

@Composable
fun MultiDeviceSettings(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    highlightKey: String? = null,
) {
    val playerConnection = LocalPlayerConnection.current
    val ecosystemStatus by playerConnection?.service?.multiDeviceController?.ecosystemStatus
        ?.collectAsState()
        ?: androidx.compose.runtime.remember { mutableStateOf(EcosystemStatusUi()) }

    val (enableCast, onEnableCastChange) = rememberPreference(
        key = EnableCastSupportKey,
        defaultValue = true,
    )
    val (autoResumeCar, onAutoResumeCarChange) = rememberPreference(
        key = AutoResumeOnCarConnectKey,
        defaultValue = true,
    )
    val (showWatchActions, onShowWatchActionsChange) = rememberPreference(
        key = ShowWatchQuickActionsKey,
        defaultValue = true,
    )

    var showOutputSheet by rememberSaveable { mutableStateOf(false) }

    if (showOutputSheet) {
        DeviceOutputBottomSheet(
            onDismiss = { showOutputSheet = false },
            onOpenSettings = null,
        )
    }

    SettingsPage(
        title = stringResource(R.string.connected_devices),
        navController = navController,
        scrollBehavior = scrollBehavior,
        highlightKey = highlightKey,
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Devices,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.connected_devices),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (ecosystemStatus.isCasting && !ecosystemStatus.activeCastDeviceName.isNullOrBlank()) {
                                stringResource(
                                    R.string.playback_destination_casting,
                                    ecosystemStatus.activeCastDeviceName!!
                                )
                            } else {
                                ecosystemStatus.activeOutputName
                                    ?: stringResource(R.string.playback_destination_local)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.connected_devices_hero_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatusPill(
                        icon = if (ecosystemStatus.isCasting) Icons.Rounded.CastConnected else Icons.Rounded.Cast,
                        label = stringResource(
                            if (ecosystemStatus.isCasting) R.string.cast_status_connected
                            else R.string.google_cast_short
                        ),
                        highlighted = ecosystemStatus.isCasting || ecosystemStatus.castRoutesCount > 0,
                        modifier = Modifier.weight(1f),
                    )
                    StatusPill(
                        icon = Icons.Rounded.DirectionsCar,
                        label = stringResource(R.string.android_auto),
                        highlighted = ecosystemStatus.androidAutoConnected,
                        modifier = Modifier.weight(1f),
                    )
                    StatusPill(
                        icon = Icons.Rounded.Watch,
                        label = stringResource(R.string.wear_os_short),
                        highlighted = ecosystemStatus.wearConnected,
                        modifier = Modifier.weight(1f),
                    )
                }

                FilledTonalButton(
                    onClick = { showOutputSheet = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_output_switcher_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SpeakerGroup,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(stringResource(R.string.output_switcher_action))
                }
            }
        }

        SettingsGeneralCategory(
            title = stringResource(R.string.google_cast_section),
            items = listOf(
                {
                    SwitchPreference(
                        modifier = Modifier.highlightSetting("enable_cast"),
                        title = { Text(stringResource(R.string.enable_cast_support)) },
                        description = stringResource(R.string.enable_cast_support_desc),
                        icon = { Icon(Icons.Rounded.Cast, null) },
                        checked = enableCast,
                        onCheckedChange = onEnableCastChange,
                    )
                },
                {
                    PreferenceEntry(
                        title = { Text(stringResource(R.string.output_devices)) },
                        description = if (ecosystemStatus.isCasting && !ecosystemStatus.activeCastDeviceName.isNullOrBlank()) {
                            stringResource(
                                R.string.playback_destination_casting,
                                ecosystemStatus.activeCastDeviceName!!
                            )
                        } else {
                            stringResource(R.string.cast_routes_discovered, ecosystemStatus.castRoutesCount)
                        },
                        icon = { Icon(Icons.Rounded.SpeakerGroup, null) },
                        onClick = { showOutputSheet = true },
                    )
                },
            ),
        )

        SettingsGeneralCategory(
            title = stringResource(R.string.car_and_auto_section),
            items = listOf(
                {
                    SwitchPreference(
                        modifier = Modifier.highlightSetting("auto_resume_car"),
                        title = { Text(stringResource(R.string.auto_resume_car_connect)) },
                        description = stringResource(R.string.auto_resume_car_connect_desc),
                        icon = { Icon(Icons.Rounded.DirectionsCar, null) },
                        checked = autoResumeCar,
                        onCheckedChange = onAutoResumeCarChange,
                    )
                },
                {
                    PreferenceEntry(
                        title = { Text(stringResource(R.string.android_auto)) },
                        description = stringResource(R.string.auto_browse_features_desc),
                        icon = { Icon(Icons.Rounded.DirectionsCar, null) },
                        onClick = {},
                    )
                },
            ),
        )

        SettingsGeneralCategory(
            title = stringResource(R.string.wear_os_section),
            items = listOf(
                {
                    SwitchPreference(
                        modifier = Modifier.highlightSetting("show_watch_actions"),
                        title = { Text(stringResource(R.string.show_watch_quick_actions)) },
                        description = stringResource(R.string.show_watch_quick_actions_desc),
                        icon = { Icon(Icons.Rounded.Watch, null) },
                        checked = showWatchActions,
                        onCheckedChange = onShowWatchActionsChange,
                    )
                },
            ),
        )
    }
}

@Composable
private fun StatusPill(
    icon: ImageVector,
    label: String,
    highlighted: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (highlighted) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
        },
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(20.dp),
                tint = if (highlighted) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
