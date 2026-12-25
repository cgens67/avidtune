@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)

package com.cgens67.avidtune.ui.screens.settings

import android.Manifest
import android.content.pm.ApplicationInfo
import android.os.Build
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.edit
import androidx.navigation.NavController
import com.cgens67.avidtune.BuildConfig
import com.cgens67.avidtune.LocalPlayerAwareWindowInsets
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.DismissedUpdateVersionKey
import com.cgens67.avidtune.constants.LastNotifiedUpdateVersionKey
import com.cgens67.avidtune.playback.LiveWaveformState
import com.cgens67.avidtune.ui.component.IconButton
import com.cgens67.avidtune.ui.utils.backToMain
import com.cgens67.avidtune.utils.AvailableUpdate
import com.cgens67.avidtune.utils.LogManager
import com.cgens67.avidtune.utils.UpdateNotificationManager
import com.cgens67.avidtune.utils.dataStore
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Developer testing screen kept in `main` with no links from `main` or `release`.
 * Exposed exclusively through `app/src/debug/.../DevSettingsEntry.kt`.
 */
@Composable
fun DeveloperSettingsScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(),
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var mockVersion by remember { mutableStateOf("v9.9.9") }
    var activeSheetUpdate by remember { mutableStateOf<AvailableUpdate?>(null) }
    var pendingNotification by remember { mutableStateOf<AvailableUpdate?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val pending = pendingNotification
        pendingNotification = null
        if (granted && pending != null) {
            val sent = UpdateNotificationManager.showUpdateNotification(context, pending)
            if (sent) {
                Toast.makeText(context, context.getString(R.string.dev_notification_sent), Toast.LENGTH_SHORT).show()
            }
        } else if (!granted) {
            Toast.makeText(
                context,
                context.getString(R.string.update_notification_permission_denied),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    fun sendTestNotification(isBeta: Boolean) {
        val rawVersion = mockVersion.trim().ifBlank { if (isBeta) "v9.9.9-beta.1" else "v9.9.9" }
        val finalVersion = if (isBeta && !rawVersion.contains("-")) "$rawVersion-beta.1" else rawVersion
        val update = AvailableUpdate(version = finalVersion, isBeta = isBeta)
        if (UpdateNotificationManager.hasNotificationPermission(context)) {
            val sent = UpdateNotificationManager.showUpdateNotification(context, update)
            Toast.makeText(
                context,
                context.getString(if (sent) R.string.dev_notification_sent else R.string.update_notification_permission_denied),
                Toast.LENGTH_SHORT,
            ).show()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pendingNotification = update
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            Toast.makeText(
                context,
                context.getString(R.string.update_notification_permission_denied),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    val isDebuggable = remember(context) {
        (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    }

    Scaffold(
        topBar = {
            LargeTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.developer_settings),
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = { navController.navigateUp() },
                        onLongClick = { navController.backToMain() },
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.arrow_back),
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
    ) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = innerPadding.calculateTopPadding() + 8.dp,
                    bottom = 32.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Bottom)),
            ) {
                item(key = "updates") {
                    DevSectionCard(title = stringResource(R.string.dev_section_updates)) {
                        OutlinedTextField(
                            value = mockVersion,
                            onValueChange = { mockVersion = it },
                            label = { Text(stringResource(R.string.dev_test_version_label)) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                .testTag("dev_mock_version_input"),
                        )
                        DevActionRow(
                            iconRes = R.drawable.update,
                            title = stringResource(R.string.dev_test_stable_sheet),
                            onClick = {
                                val v = mockVersion.trim().ifBlank { "v9.9.9" }
                                activeSheetUpdate = AvailableUpdate(version = v, isBeta = false)
                            },
                            testTag = "dev_stable_sheet_button",
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        DevActionRow(
                            iconRes = R.drawable.update,
                            title = stringResource(R.string.dev_test_beta_sheet),
                            onClick = {
                                val raw = mockVersion.trim().ifBlank { "v9.9.9-beta.1" }
                                val v = if (!raw.contains("-")) "$raw-beta.1" else raw
                                activeSheetUpdate = AvailableUpdate(version = v, isBeta = true)
                            },
                            testTag = "dev_beta_sheet_button",
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        DevActionRow(
                            iconRes = R.drawable.notification_on,
                            title = stringResource(R.string.dev_test_stable_notification),
                            onClick = { sendTestNotification(isBeta = false) },
                            testTag = "dev_stable_notif_button",
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        DevActionRow(
                            iconRes = R.drawable.notification_on,
                            title = stringResource(R.string.dev_test_beta_notification),
                            onClick = { sendTestNotification(isBeta = true) },
                            testTag = "dev_beta_notif_button",
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        DevActionRow(
                            iconRes = R.drawable.sync,
                            title = stringResource(R.string.dev_reset_update_state),
                            onClick = {
                                coroutineScope.launch {
                                    context.dataStore.edit { prefs ->
                                        prefs.remove(LastNotifiedUpdateVersionKey)
                                        prefs.remove(DismissedUpdateVersionKey)
                                    }
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.dev_update_state_reset),
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            },
                            testTag = "dev_reset_update_state_button",
                        )
                    }
                }

                item(key = "waveform") {
                    DevSectionCard(title = stringResource(R.string.dev_section_waveform)) {
                        DevLiveWaveformMonitor()
                    }
                }

                item(key = "diagnostics") {
                    DevSectionCard(title = stringResource(R.string.dev_section_diagnostics)) {
                        DevActionRow(
                            iconRes = R.drawable.info,
                            title = stringResource(R.string.dev_inject_info_log),
                            onClick = {
                                LogManager.log(
                                    Log.INFO,
                                    "DeveloperSettings",
                                    "Test info log triggered at ${System.currentTimeMillis()}",
                                )
                                Toast.makeText(context, context.getString(R.string.dev_log_added), Toast.LENGTH_SHORT).show()
                            },
                            testTag = "dev_inject_info_log_button",
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        DevActionRow(
                            iconRes = R.drawable.error,
                            title = stringResource(R.string.dev_inject_error_log),
                            onClick = {
                                LogManager.log(
                                    Log.ERROR,
                                    "DeveloperSettings",
                                    "Test error log triggered from Developer Settings",
                                    IllegalStateException("Sample exception for log viewer verification"),
                                )
                                Toast.makeText(context, context.getString(R.string.dev_log_added), Toast.LENGTH_SHORT).show()
                            },
                            testTag = "dev_inject_error_log_button",
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        DevActionRow(
                            iconRes = R.drawable.bug_report,
                            title = stringResource(R.string.debug_and_error_logs),
                            onClick = { navController.navigate("settings/logs") },
                            testTag = "dev_open_logs_button",
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        DevActionRow(
                            iconRes = R.drawable.sync,
                            title = stringResource(R.string.repair_mode),
                            onClick = { navController.navigate("repair_mode") },
                            testTag = "dev_open_repair_button",
                        )
                    }
                }

                item(key = "build") {
                    DevSectionCard(title = stringResource(R.string.dev_section_build)) {
                        DevInfoRow(stringResource(R.string.dev_build_package), context.packageName)
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        DevInfoRow(
                            stringResource(R.string.dev_build_version),
                            "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        DevInfoRow(stringResource(R.string.dev_build_debuggable), isDebuggable.toString())
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        DevInfoRow(stringResource(R.string.dev_build_sdk), "API ${Build.VERSION.SDK_INT}")
                    }
                }
            }
        }
    }

    val sheetUpdate = activeSheetUpdate
    if (sheetUpdate != null) {
        UpdateDownloadDialog(
            latestVersion = sheetUpdate.version,
            isBeta = sheetUpdate.isBeta,
            onSkipVersion = {
                coroutineScope.launch {
                    context.dataStore.edit { prefs ->
                        prefs[DismissedUpdateVersionKey] = sheetUpdate.version
                    }
                }
            },
            onDismiss = { activeSheetUpdate = null },
        )
    }
}

@Composable
private fun DevLiveWaveformMonitor() {
    var rms by remember { mutableFloatStateOf(0f) }
    var peak by remember { mutableFloatStateOf(0f) }
    var zcr by remember { mutableFloatStateOf(0f) }
    var tick by remember { mutableIntStateOf(0) }
    val trace = remember { FloatArray(LiveWaveformState.LIVE_WAVE_SAMPLES) }
    val wavePath = remember { Path() }

    LaunchedEffect(Unit) {
        while (isActive) {
            withFrameNanos { _ ->
                rms = LiveWaveformState.currentAmplitude
                peak = LiveWaveformState.peakAmplitude
                zcr = LiveWaveformState.zeroCrossingRate
                LiveWaveformState.copyLiveWaveTrace(trace)
                tick = (tick + 1) and 0x7FFF
            }
        }
    }

    val lineColor = MaterialTheme.colorScheme.primary
    val midColor = MaterialTheme.colorScheme.outlineVariant

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(76.dp),
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp)) {
                val unused = tick
                @Suppress("UNUSED_EXPRESSION")
                unused

                val cy = size.height / 2f
                drawLine(
                    color = midColor,
                    start = Offset(0f, cy),
                    end = Offset(size.width, cy),
                    strokeWidth = 1.dp.toPx(),
                )
                wavePath.reset()
                val n = trace.size
                if (n > 1) {
                    for (i in 0 until n) {
                        val x = size.width * (i.toFloat() / (n - 1))
                        val y = cy + trace[i] * (size.height * 0.45f)
                        if (i == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
                    }
                    drawPath(
                        path = wavePath,
                        color = lineColor,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            DevMetricChip(stringResource(R.string.dev_waveform_rms), String.format(Locale.US, "%.2f", rms))
            DevMetricChip(stringResource(R.string.dev_waveform_peak), String.format(Locale.US, "%.2f", peak))
            DevMetricChip(stringResource(R.string.dev_waveform_zcr), String.format(Locale.US, "%.2f", zcr))
            DevMetricChip(
                stringResource(R.string.dev_waveform_buckets),
                "${LiveWaveformState.TRACK_BUCKETS}",
            )
        }
    }
}

@Composable
private fun DevMetricChip(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DevSectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(content = content)
        }
    }
}

@Composable
private fun DevActionRow(
    iconRes: Int,
    title: String,
    onClick: () -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Icon(
            painter = painterResource(R.drawable.navigate_next),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun DevInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
