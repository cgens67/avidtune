@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.cgens67.avidtune.ui.screens.settings

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.edit
import com.cgens67.avidtune.BuildConfig
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.DismissedUpdateVersionKey
import com.cgens67.avidtune.constants.EnableUpdateBottomSheetKey
import com.cgens67.avidtune.constants.EnableUpdateNotificationsKey
import com.cgens67.avidtune.constants.UpdateChannel
import com.cgens67.avidtune.constants.UpdateChannelKey
import com.cgens67.avidtune.rememberAppSystemBarsInsets
import com.cgens67.avidtune.utils.AvailableUpdate
import com.cgens67.avidtune.utils.UpdateNotificationManager
import com.cgens67.avidtune.utils.dataStore
import com.cgens67.avidtune.utils.rememberEnumPreference
import com.cgens67.avidtune.utils.rememberPreference
import kotlinx.coroutines.launch

@Composable
fun UpdatePreferencesBottomSheet(
    onDismiss: () -> Unit,
    onUpdateFound: (AvailableUpdate) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val (enableBottomSheet, setEnableBottomSheet) = rememberPreference(
        EnableUpdateBottomSheetKey,
        defaultValue = true,
    )
    val (enableNotifications, setEnableNotifications) = rememberPreference(
        EnableUpdateNotificationsKey,
        defaultValue = false,
    )
    val (updateChannel, setUpdateChannel) = rememberEnumPreference(
        UpdateChannelKey,
        defaultValue = UpdateChannel.STABLE,
    )
    var isChecking by remember { mutableStateOf(false) }

    val permissionDeniedMsg = stringResource(R.string.update_notification_permission_denied)
    val upToDateMsg = stringResource(R.string.update_up_to_date)

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            setEnableNotifications(true)
            UpdateNotificationManager.syncBackgroundWorker(context, true)
            UpdateNotificationManager.triggerImmediateCheck(context)
        } else {
            setEnableNotifications(false)
            UpdateNotificationManager.syncBackgroundWorker(context, false)
            Toast.makeText(context, permissionDeniedMsg, Toast.LENGTH_SHORT).show()
        }
    }

    val toggleNotifications: (Boolean) -> Unit = { enabled ->
        if (enabled) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !UpdateNotificationManager.hasNotificationPermission(context)
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                setEnableNotifications(true)
                UpdateNotificationManager.syncBackgroundWorker(context, true)
                UpdateNotificationManager.triggerImmediateCheck(context)
            }
        } else {
            setEnableNotifications(false)
            UpdateNotificationManager.syncBackgroundWorker(context, false)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { BottomSheetDefaults.DragHandle() },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp)
                .windowInsetsPadding(
                    rememberAppSystemBarsInsets().only(
                        WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal
                    )
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.update),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_updates),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.version_name, BuildConfig.VERSION_NAME),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Bottom sheet on app open toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .clickable {
                                val next = !enableBottomSheet
                                setEnableBottomSheet(next)
                                if (next) {
                                    scope.launch {
                                        context.dataStore.edit { it.remove(DismissedUpdateVersionKey) }
                                    }
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("update_bottom_sheet_toggle"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.update_bottom_sheet_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.update_bottom_sheet_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = enableBottomSheet,
                            onCheckedChange = { next ->
                                setEnableBottomSheet(next)
                                if (next) {
                                    scope.launch {
                                        context.dataStore.edit { it.remove(DismissedUpdateVersionKey) }
                                    }
                                }
                            },
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    )

                    // Notifications toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .clickable { toggleNotifications(!enableNotifications) }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("update_notifications_toggle"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.update_notifications_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.update_notifications_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = enableNotifications,
                            onCheckedChange = toggleNotifications,
                        )
                    }
                }
            }

            // Update channel selector
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.update_channel_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                ) {
                    val channels = UpdateChannel.entries
                    channels.forEachIndexed { index, channel ->
                        val selected = updateChannel == channel
                        val labelRes = when (channel) {
                            UpdateChannel.STABLE -> R.string.update_channel_stable
                            UpdateChannel.BETA -> R.string.update_channel_beta
                            UpdateChannel.BOTH -> R.string.update_channel_both
                        }
                        val connectedShapes = when (index) {
                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            channels.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        }
                        ToggleButton(
                            checked = selected,
                            onCheckedChange = { checked ->
                                if (checked) {
                                    setUpdateChannel(channel)
                                    if (enableNotifications) {
                                        UpdateNotificationManager.syncBackgroundWorker(context, true)
                                        UpdateNotificationManager.triggerImmediateCheck(context)
                                    }
                                }
                            },
                            shapes = connectedShapes,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .semantics { role = Role.RadioButton }
                                .testTag("update_channel_${channel.name.lowercase()}"),
                        ) {
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            val sheetButtonShapes = ButtonDefaults.shapes(
                shape = CircleShape,
                pressedShape = RoundedCornerShape(14.dp),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp),
                    shapes = sheetButtonShapes,
                ) {
                    Text(stringResource(R.string.close))
                }
                Button(
                    onClick = {
                        if (isChecking) return@Button
                        isChecking = true
                        scope.launch {
                            val found = UpdateNotificationManager.checkForAvailableUpdate(
                                channel = updateChannel,
                                currentVersion = BuildConfig.VERSION_NAME,
                            )
                            isChecking = false
                            if (found != null) {
                                sheetState.hide()
                                onDismiss()
                                onUpdateFound(found)
                            } else {
                                Toast.makeText(context, upToDateMsg, Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    enabled = !isChecking,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .testTag("update_check_now_button"),
                    shapes = sheetButtonShapes,
                ) {
                    if (isChecking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.update_checking))
                    } else {
                        Text(stringResource(R.string.update_check_now))
                    }
                }
            }
        }
    }
}
