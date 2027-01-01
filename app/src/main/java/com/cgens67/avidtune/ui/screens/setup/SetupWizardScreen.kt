@file:OptIn(
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalMaterial3Api::class,
)

package com.cgens67.avidtune.ui.screens.setup

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.cgens67.avidtune.BuildConfig
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.EnableUpdateBottomSheetKey
import com.cgens67.avidtune.constants.LanguageCodeToName
import com.cgens67.avidtune.ui.component.LocaleManager
import com.cgens67.avidtune.ui.theme.googleSansFontFamily
import com.cgens67.avidtune.utils.rememberPreference
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

private const val SETUP_SYSTEM_DEFAULT = "system_default"
private const val AVIDTUNE_GITHUB_URL = "https://github.com/cgens67/AvidTune"
private const val AVIDTUNE_TELEGRAM_URL = "https://t.me/avidtuneupdates"
private const val AVIDTUNE_WEBSITE_URL = "https://avidtune.vercel.app/"

private val AVIDTUNE_PRIVACY_MARKDOWN = """
## Data stored on your device
AvidTune stores your library, playlists, listening history, lyrics edits, preferences, and offline downloads locally on your device. You can back up or clear this data at any time from Settings.

## Network requests and third-party services
To stream audio, load artwork, fetch lyrics, check for updates, or connect optional integrations, AvidTune connects directly to the services you use:
- YouTube Music and optional audio providers when browsing and streaming
- GitHub releases to check for app updates and display changelogs
- Optional integrations you explicitly enable, such as Discord, Last.fm, or ListenBrainz

## Permissions
- **Notifications**: Used for playback controls, download status, and optional release alerts
- **Install unknown apps**: Requested only if you choose to install app updates directly from AvidTune

## Open source and license
AvidTune is open-source software licensed under GPL-3.0. Source code and license terms are available at [github.com/cgens67/AvidTune](https://github.com/cgens67/AvidTune) and [LICENSE](https://github.com/cgens67/AvidTune/blob/master/LICENSE).

## Your choices
You can revoke permissions, disconnect integrations, or turn off update checks at any time in Settings or Android system settings.

*AvidTune does not sell your personal data or display ads.*
""".trimIndent()

private fun buildWavyRingPath(
    cx: Float,
    cy: Float,
    radius: Float,
    amplitude: Float,
    ripples: Int,
    startAngleDeg: Float = 0f,
    sweepAngleDeg: Float = 360f,
    isClosed: Boolean = true,
): Path {
    val path = Path()
    val steps = (sweepAngleDeg * 1.5f).toInt().coerceAtLeast(30)
    val degToRad = (Math.PI / 180.0).toFloat()
    val startRad = startAngleDeg * degToRad
    val sweepRad = sweepAngleDeg * degToRad
    for (i in 0..steps) {
        val fraction = i.toFloat() / steps.toFloat()
        val theta = startRad + fraction * sweepRad
        val r = radius + amplitude * sin(ripples * theta)
        val x = cx + r * cos(theta)
        val y = cy + r * sin(theta)
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    if (isClosed) path.close()
    return path
}

private data class SetupCardItem(
    val iconRes: Int,
    val title: String,
    val description: String,
    val accentColor: Color? = null,
    val isExternalLink: Boolean = false,
    val trailingContent: (@Composable () -> Unit)? = null,
    val onClick: (() -> Unit)? = null,
    val testTag: String? = null,
)

@Composable
private fun SetupGroupedCard(
    items: List<SetupCardItem>,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        items.forEachIndexed { index, item ->
            val shape = when {
                items.size == 1 -> RoundedCornerShape(24.dp)
                index == 0 -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
                index == items.lastIndex -> RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
                else -> RoundedCornerShape(6.dp)
            }
            val rowModifier = if (item.testTag != null) {
                Modifier
                    .fillMaxWidth()
                    .testTag(item.testTag)
            } else {
                Modifier.fillMaxWidth()
            }
            val content: @Composable () -> Unit = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    val badgeTint = item.accentColor ?: MaterialTheme.colorScheme.primary
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(MaterialShapes.Cookie12Sided.toShape())
                            .background(badgeTint.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(item.iconRes),
                            contentDescription = null,
                            tint = badgeTint,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = googleSansFontFamily,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = item.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 18.sp,
                        )
                    }
                    when {
                        item.trailingContent != null -> item.trailingContent.invoke()
                        item.isExternalLink -> Icon(
                            painter = painterResource(R.drawable.open_in_new),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            if (item.onClick != null) {
                Surface(
                    onClick = item.onClick,
                    shape = shape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = rowModifier,
                    content = content,
                )
            } else {
                Surface(
                    shape = shape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = rowModifier,
                    content = content,
                )
            }
        }
    }
}

@Composable
private fun SetupSplitActionRow(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    arrowRotation: Float = 0f,
    testTag: String,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilledTonalButton(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier
                .weight(1f)
                .height(56.dp)
                .testTag(testTag),
            shapes = ButtonDefaults.shapes(
                shape = RoundedCornerShape(28.dp),
                pressedShape = RoundedCornerShape(16.dp),
            ),
            contentPadding = PaddingValues(horizontal = 24.dp),
        ) {
            Text(
                text = label,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = googleSansFontFamily,
                maxLines = 1,
            )
        }
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier
                .size(56.dp)
                .testTag("${testTag}_arrow"),
            shapes = ButtonDefaults.shapes(
                shape = RoundedCornerShape(20.dp),
                pressedShape = RoundedCornerShape(14.dp),
            ),
            contentPadding = PaddingValues(0.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.arrow_forward),
                contentDescription = label,
                modifier = Modifier
                    .size(24.dp)
                    .rotate(arrowRotation),
            )
        }
    }
}

@Composable
fun SetupWizardScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val localeManager = remember(context) { LocaleManager.getInstance(context) }

    var currentStep by rememberSaveable { mutableIntStateOf(0) }
    var showLanguage by rememberSaveable { mutableStateOf(false) }
    val currentLanguageCode by localeManager.currentLanguage.collectAsState()
    var selectedLanguage by rememberSaveable { mutableStateOf(currentLanguageCode) }
    val systemDefaultLabel = stringResource(R.string.setup_system_default)
    val currentLanguageName = remember(currentLanguageCode, systemDefaultLabel) {
        if (currentLanguageCode == SETUP_SYSTEM_DEFAULT) systemDefaultLabel
        else LanguageCodeToName[currentLanguageCode] ?: currentLanguageCode
    }

    val editionLabel = "AvidTune v${BuildConfig.VERSION_NAME}"

    var notificationsOn by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        )
    }
    var installAllowed by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
                runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
        )
    }
    val (enableUpdateSheet, setEnableUpdateSheet) = rememberPreference(
        EnableUpdateBottomSheetKey,
        defaultValue = true,
    )

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationsOn = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                installAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
                    runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        notificationsOn = granted
    }

    val installLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        installAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
    }

    BackHandler(enabled = currentStep > 0) {
        currentStep--
    }

    val openUriSafely: (String) -> Unit = { url ->
        runCatching { uriHandler.openUri(url) }
    }

    val bounceAnim = remember { Animatable(0f) }
    val primaryColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding(),
    ) {
        AnimatedVisibility(
            visible = currentStep == 0,
            enter = fadeIn(tween(250)),
            exit = fadeOut(tween(250)),
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures {
                            scope.launch {
                                bounceAnim.animateTo(
                                    targetValue = 1f,
                                    animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
                                )
                                bounceAnim.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessLow,
                                    ),
                                )
                            }
                        }
                    },
            ) {
                val baseWidth = 390f
                val scale = if (size.width > size.height) {
                    size.height / baseWidth
                } else {
                    size.width / baseWidth
                }
                val bounceOffset = 45f * scale * bounceAnim.value

                val topRing = buildWavyRingPath(
                    cx = size.width - (65f * scale),
                    cy = (106f * scale) - bounceOffset,
                    radius = 160f * scale,
                    amplitude = (8f + 3f * bounceAnim.value) * scale,
                    ripples = 12,
                )
                val bottomRing = buildWavyRingPath(
                    cx = 139f * scale,
                    cy = size.height - (215f * scale) + bounceOffset,
                    radius = 276f * scale,
                    amplitude = (12f + 4f * bounceAnim.value) * scale,
                    ripples = 14,
                    startAngleDeg = 180f,
                    sweepAngleDeg = 180f,
                    isClosed = false,
                )
                val stroke = Stroke(
                    width = 1.5.dp.toPx(),
                    join = StrokeJoin.Round,
                    cap = StrokeCap.Round,
                )
                val ringColor = primaryColor.copy(alpha = 0.45f)
                drawPath(path = topRing, color = ringColor, style = stroke)
                drawPath(path = bottomRing, color = ringColor, style = stroke)
            }
        }

        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (currentStep > 0) currentStep-- else onFinished()
                        },
                        modifier = Modifier.testTag("setup_back_button"),
                    ) {
                        Icon(
                            painter = painterResource(if (currentStep > 0) R.drawable.arrow_back else R.drawable.close),
                            contentDescription = stringResource(if (currentStep > 0) R.string.back else R.string.close),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )

            val targetProgress = when (currentStep) {
                1 -> 0.25f
                2 -> 0.50f
                3 -> 0.75f
                4 -> 1.0f
                else -> 0f
            }
            val animatedProgress by animateFloatAsState(
                targetValue = targetProgress,
                animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
                label = "SetupWizardProgress",
            )
            val progressAlpha by animateFloatAsState(
                targetValue = if (currentStep > 0) 1f else 0f,
                animationSpec = tween(durationMillis = 300),
                label = "SetupWizardProgressAlpha",
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 24.dp)
                    .alpha(progressAlpha),
            ) {
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                )
            }

            AnimatedContent(
                targetState = currentStep,
                transitionSpec = {
                    if (targetState > initialState) {
                        (slideInHorizontally { it } + fadeIn(tween(250))) togetherWith
                            (slideOutHorizontally { -it } + fadeOut(tween(200)))
                    } else {
                        (slideInHorizontally { -it } + fadeIn(tween(250))) togetherWith
                            (slideOutHorizontally { it } + fadeOut(tween(200)))
                    }.using(null)
                },
                label = "SetupWizardStepTransition",
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .weight(1f)
                    .clipToBounds(),
            ) { step ->
                when (step) {
                    0 -> WelcomeStep(
                        currentLanguageName = currentLanguageName,
                        editionLabel = editionLabel,
                        onOpenLanguageSheet = {
                            selectedLanguage = currentLanguageCode
                            showLanguage = true
                        },
                        onGetStarted = { currentStep = 1 },
                    )

                    1 -> PermissionsStep(
                        notificationsOn = notificationsOn,
                        installAllowed = installAllowed,
                        autoUpdateSheetEnabled = enableUpdateSheet,
                        onToggleNotifications = {
                            if (notificationsOn) {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                    )
                                }
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        onRequestInstall = {
                            if (!installAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                runCatching {
                                    installLauncher.launch(
                                        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                                            data = Uri.parse("package:${context.packageName}")
                                        }
                                    )
                                }
                            }
                        },
                        onToggleAutoUpdateSheet = { enabled ->
                            setEnableUpdateSheet(enabled)
                        },
                        onContinue = { currentStep = 2 },
                    )

                    2 -> PrivacyStep(
                        onOpenUri = openUriSafely,
                        onContinue = { currentStep = 3 },
                    )

                    3 -> CommunityStep(
                        onOpenUri = openUriSafely,
                        onContinue = { currentStep = 4 },
                    )

                    4 -> AllSetStep(onStartListening = onFinished)
                }
            }
        }
    }

    if (showLanguage) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val options: List<Pair<String, String>> = remember(systemDefaultLabel) {
            listOf(SETUP_SYSTEM_DEFAULT to systemDefaultLabel) +
                LanguageCodeToName.map { (tag, name) -> tag to name }
        }

        ModalBottomSheet(
            onDismissRequest = { showLanguage = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 32.dp),
            ) {
                Text(
                    text = stringResource(R.string.setup_choose_language),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = googleSansFontFamily,
                )
                Text(
                    text = stringResource(R.string.setup_choose_language_desc),
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    options.forEach { (tag, name) ->
                        val isSelected = tag == selectedLanguage
                        val cornerRadius by animateDpAsState(
                            targetValue = if (isSelected) 28.dp else 12.dp,
                            label = "languageCornerRadius",
                        )
                        Surface(
                            onClick = { selectedLanguage = tag },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            shape = RoundedCornerShape(cornerRadius),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = name,
                                    fontSize = 16.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                                if (isSelected) {
                                    Icon(
                                        painter = painterResource(R.drawable.check),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                Button(
                    onClick = {
                        val changed = selectedLanguage != currentLanguageCode
                        scope.launch {
                            if (changed) {
                                val updated = localeManager.updateLanguage(selectedLanguage)
                                sheetState.hide()
                                showLanguage = false
                                if (updated) {
                                    localeManager.restartApp(context)
                                }
                            } else {
                                sheetState.hide()
                                showLanguage = false
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("setup_language_apply_button"),
                    shapes = ButtonDefaults.shapes(
                        shape = RoundedCornerShape(28.dp),
                        pressedShape = RoundedCornerShape(18.dp),
                    ),
                ) {
                    Text(
                        text = stringResource(R.string.setup_btn_apply),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = googleSansFontFamily,
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeStep(
    currentLanguageName: String,
    editionLabel: String,
    onOpenLanguageSheet: () -> Unit,
    onGetStarted: () -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val screenHeight = maxHeight
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = screenHeight),
                verticalArrangement = Arrangement.Bottom,
            ) {
                Spacer(Modifier.height(24.dp))

                Text(
                    text = stringResource(R.string.setup_welcome_hi_there),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = googleSansFontFamily,
                    color = MaterialTheme.colorScheme.primary,
                )

                Spacer(Modifier.height(6.dp))

                Text(
                    text = buildAnnotatedString {
                        append(stringResource(R.string.setup_welcome_title))
                        append("\n")
                        withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary)) {
                            append(stringResource(R.string.setup_welcome_app_name))
                        }
                    },
                    fontSize = 44.sp,
                    lineHeight = 50.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = googleSansFontFamily,
                    color = MaterialTheme.colorScheme.onBackground,
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = stringResource(R.string.setup_welcome_tagline),
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(Modifier.height(24.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilledTonalButton(
                        onClick = onOpenLanguageSheet,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.primary,
                        ),
                        shapes = ButtonDefaults.shapes(
                            shape = RoundedCornerShape(
                                topStart = 20.dp,
                                bottomStart = 20.dp,
                                topEnd = 4.dp,
                                bottomEnd = 4.dp,
                            ),
                            pressedShape = RoundedCornerShape(
                                topStart = 12.dp,
                                bottomStart = 12.dp,
                                topEnd = 4.dp,
                                bottomEnd = 4.dp,
                            ),
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("setup_language_icon_button"),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.language),
                            contentDescription = stringResource(R.string.setup_choose_language),
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    FilledTonalButton(
                        onClick = onOpenLanguageSheet,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                        shapes = ButtonDefaults.shapes(
                            shape = RoundedCornerShape(
                                topStart = 4.dp,
                                bottomStart = 4.dp,
                                topEnd = 20.dp,
                                bottomEnd = 20.dp,
                            ),
                            pressedShape = RoundedCornerShape(
                                topStart = 4.dp,
                                bottomStart = 4.dp,
                                topEnd = 12.dp,
                                bottomEnd = 12.dp,
                            ),
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("setup_language_button"),
                        contentPadding = PaddingValues(horizontal = 18.dp),
                    ) {
                        Text(
                            text = currentLanguageName,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = googleSansFontFamily,
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = 20.dp,
                            bottomStart = 20.dp,
                            topEnd = 4.dp,
                            bottomEnd = 4.dp,
                        ),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Text(
                            text = editionLabel,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = googleSansFontFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = 4.dp,
                            bottomStart = 4.dp,
                            topEnd = 20.dp,
                            bottomEnd = 20.dp,
                        ),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = stringResource(R.string.setup_author_badge),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = googleSansFontFamily,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))

                SetupSplitActionRow(
                    label = stringResource(R.string.setup_btn_get_started),
                    onClick = onGetStarted,
                    testTag = "setup_get_started_button",
                )

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun PermissionsStep(
    notificationsOn: Boolean,
    installAllowed: Boolean,
    autoUpdateSheetEnabled: Boolean,
    onToggleNotifications: () -> Unit,
    onRequestInstall: () -> Unit,
    onToggleAutoUpdateSheet: (Boolean) -> Unit,
    onContinue: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            Spacer(Modifier.height(24.dp))

            Text(
                text = stringResource(R.string.setup_permissions_title),
                fontSize = 32.sp,
                fontWeight = FontWeight.Light,
                lineHeight = 36.sp,
                fontFamily = googleSansFontFamily,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = stringResource(R.string.setup_permissions_highlight),
                fontSize = 44.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 46.sp,
                fontFamily = googleSansFontFamily,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.setup_permissions_desc),
                fontSize = 15.sp,
                lineHeight = 22.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(24.dp))

            SetupGroupedCard(
                items = listOf(
                    SetupCardItem(
                        iconRes = R.drawable.notification_on,
                        title = stringResource(R.string.setup_permission_notifications_title),
                        description = stringResource(R.string.setup_permission_notifications_desc),
                        onClick = onToggleNotifications,
                        testTag = "setup_permission_notifications",
                        trailingContent = {
                            Switch(
                                checked = notificationsOn,
                                onCheckedChange = { onToggleNotifications() },
                                thumbContent = {
                                    Icon(
                                        painter = painterResource(
                                            if (notificationsOn) R.drawable.check else R.drawable.close
                                        ),
                                        contentDescription = null,
                                        modifier = Modifier.size(SwitchDefaults.IconSize),
                                    )
                                },
                            )
                        },
                    ),
                    SetupCardItem(
                        iconRes = R.drawable.deployed_code_update,
                        title = stringResource(R.string.setup_permission_install_title),
                        description = stringResource(R.string.setup_permission_install_desc),
                        onClick = onRequestInstall,
                        testTag = "setup_permission_install",
                        trailingContent = {
                            Switch(
                                checked = installAllowed,
                                onCheckedChange = { onRequestInstall() },
                                thumbContent = {
                                    Icon(
                                        painter = painterResource(
                                            if (installAllowed) R.drawable.check else R.drawable.close
                                        ),
                                        contentDescription = null,
                                        modifier = Modifier.size(SwitchDefaults.IconSize),
                                    )
                                },
                            )
                        },
                    ),
                    SetupCardItem(
                        iconRes = R.drawable.update,
                        title = stringResource(R.string.setup_auto_update_title),
                        description = stringResource(R.string.setup_auto_update_desc),
                        onClick = { onToggleAutoUpdateSheet(!autoUpdateSheetEnabled) },
                        testTag = "setup_permission_auto_update",
                        trailingContent = {
                            Switch(
                                checked = autoUpdateSheetEnabled,
                                onCheckedChange = onToggleAutoUpdateSheet,
                                thumbContent = {
                                    Icon(
                                        painter = painterResource(
                                            if (autoUpdateSheetEnabled) R.drawable.check else R.drawable.close
                                        ),
                                        contentDescription = null,
                                        modifier = Modifier.size(SwitchDefaults.IconSize),
                                    )
                                },
                            )
                        },
                    ),
                ),
            )

            Spacer(Modifier.height(24.dp))
        }

        SetupSplitActionRow(
            label = stringResource(R.string.setup_continue),
            onClick = onContinue,
            testTag = "setup_permissions_continue",
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun PrivacyStep(
    onOpenUri: (String) -> Unit,
    onContinue: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val privacyScrollState = rememberScrollState()
    var hasScrolledToBottom by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(privacyScrollState.value, privacyScrollState.maxValue) {
        if (privacyScrollState.maxValue == 0 ||
            !privacyScrollState.canScrollForward ||
            privacyScrollState.value >= (privacyScrollState.maxValue - 40)
        ) {
            hasScrolledToBottom = true
        }
    }

    val lines = remember { AVIDTUNE_PRIVACY_MARKDOWN.lines() }
    val boldColor = MaterialTheme.colorScheme.onBackground
    val linkColor = MaterialTheme.colorScheme.primary
    val linkStyles = remember(linkColor) {
        TextLinkStyles(
            style = SpanStyle(
                color = linkColor,
                fontWeight = FontWeight.SemiBold,
                textDecoration = TextDecoration.Underline,
            )
        )
    }

    val parseMarkdownSpans: (String) -> AnnotatedString = remember(boldColor, linkStyles, onOpenUri) {
        { content ->
            buildAnnotatedString {
                var cursor = 0
                val pattern = Regex("""(\[([^\]]+)]\((https?://[^\s)]+)\))|(\*\*(.*?)\*\*)|(https?://[^\s)]+)""")
                for (match in pattern.findAll(content)) {
                    if (match.range.first > cursor) {
                        append(content.substring(cursor, match.range.first))
                    }
                    when {
                        match.groups[1] != null -> {
                            val label = match.groupValues[2].replace("**", "")
                            val url = match.groupValues[3]
                            val link = LinkAnnotation.Url(
                                url = url,
                                styles = linkStyles,
                                linkInteractionListener = { onOpenUri(url) },
                            )
                            withLink(link) { append(label) }
                        }
                        match.groups[4] != null -> {
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = boldColor)) {
                                append(match.groupValues[5])
                            }
                        }
                        match.groups[6] != null -> {
                            val url = match.groupValues[6]
                            val link = LinkAnnotation.Url(
                                url = url,
                                styles = linkStyles,
                                linkInteractionListener = { onOpenUri(url) },
                            )
                            withLink(link) { append(url) }
                        }
                    }
                    cursor = match.range.last + 1
                }
                if (cursor < content.length) {
                    append(content.substring(cursor))
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(privacyScrollState),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Spacer(Modifier.height(24.dp))

            Text(
                text = stringResource(R.string.setup_privacy_title),
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = googleSansFontFamily,
                color = MaterialTheme.colorScheme.onBackground,
            )

            Spacer(Modifier.height(12.dp))

            lines.forEach { rawLine ->
                val line = rawLine.trim()
                when {
                    line.isEmpty() -> Spacer(Modifier.height(4.dp))
                    line.startsWith("## ") -> Text(
                        text = line.removePrefix("## ").trim(),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = googleSansFontFamily,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                    line.startsWith("- ") -> {
                        val annotated = remember(line, parseMarkdownSpans) {
                            parseMarkdownSpans(line.removePrefix("- ").trim())
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 4.dp, top = 2.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 8.dp, end = 10.dp)
                                    .size(5.dp)
                                    .clip(RoundedCornerShape(2.5.dp))
                                    .background(MaterialTheme.colorScheme.primary),
                            )
                            Text(
                                text = annotated,
                                fontSize = 14.sp,
                                lineHeight = 21.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    line.startsWith("*") && line.endsWith("*") && !line.startsWith("**") -> Text(
                        text = line.removeSurrounding("*").trim(),
                        fontSize = 13.sp,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    line == "---" -> HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                    else -> {
                        val annotated = remember(line, parseMarkdownSpans) { parseMarkdownSpans(line) }
                        Text(
                            text = annotated,
                            fontSize = 14.sp,
                            lineHeight = 21.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }

        val arrowRotation by animateFloatAsState(
            targetValue = if (hasScrolledToBottom) 0f else 90f,
            label = "PrivacyArrowRotation",
        )
        SetupSplitActionRow(
            label = stringResource(
                if (hasScrolledToBottom) R.string.setup_btn_agree_continue else R.string.setup_btn_scroll_to_bottom
            ),
            onClick = {
                if (hasScrolledToBottom) {
                    onContinue()
                } else {
                    scope.launch {
                        privacyScrollState.animateScrollTo(privacyScrollState.maxValue)
                    }
                }
            },
            arrowRotation = arrowRotation,
            testTag = "setup_privacy_action_button",
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun CommunityStep(
    onOpenUri: (String) -> Unit,
    onContinue: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Spacer(Modifier.height(24.dp))

            Text(
                text = stringResource(R.string.setup_community_title),
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = googleSansFontFamily,
                color = MaterialTheme.colorScheme.onBackground,
            )

            Text(
                text = stringResource(R.string.setup_community_desc),
                fontSize = 15.sp,
                lineHeight = 22.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(8.dp))

            SetupGroupedCard(
                items = listOf(
                    SetupCardItem(
                        iconRes = R.drawable.github,
                        title = stringResource(R.string.setup_github_repository),
                        description = stringResource(R.string.setup_view_source_code),
                        accentColor = MaterialTheme.colorScheme.onSurface,
                        isExternalLink = true,
                        onClick = { onOpenUri(AVIDTUNE_GITHUB_URL) },
                        testTag = "setup_community_github",
                    ),
                    SetupCardItem(
                        iconRes = R.drawable.telegram,
                        title = stringResource(R.string.setup_telegram_channel),
                        description = stringResource(R.string.setup_community_telegram_desc),
                        accentColor = Color(0xFF2AABEE),
                        isExternalLink = true,
                        onClick = { onOpenUri(AVIDTUNE_TELEGRAM_URL) },
                        testTag = "setup_community_telegram",
                    ),
                    SetupCardItem(
                        iconRes = R.drawable.resource_public,
                        title = stringResource(R.string.setup_website),
                        description = stringResource(R.string.setup_community_website_desc),
                        accentColor = MaterialTheme.colorScheme.primary,
                        isExternalLink = true,
                        onClick = { onOpenUri(AVIDTUNE_WEBSITE_URL) },
                        testTag = "setup_community_website",
                    ),
                ),
            )

            Spacer(Modifier.height(24.dp))
        }

        SetupSplitActionRow(
            label = stringResource(R.string.setup_continue),
            onClick = onContinue,
            testTag = "setup_community_continue",
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun AllSetStep(
    onStartListening: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Spacer(Modifier.height(24.dp))

            Text(
                text = stringResource(R.string.setup_all_set_title),
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = googleSansFontFamily,
                color = MaterialTheme.colorScheme.onBackground,
            )

            Text(
                text = stringResource(R.string.setup_all_set_desc),
                fontSize = 15.sp,
                lineHeight = 22.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(8.dp))

            SetupGroupedCard(
                items = listOf(
                    SetupCardItem(
                        iconRes = R.drawable.play,
                        title = stringResource(R.string.setup_feature_seamless_title),
                        description = stringResource(R.string.setup_feature_seamless_desc),
                        accentColor = MaterialTheme.colorScheme.primary,
                    ),
                    SetupCardItem(
                        iconRes = R.drawable.block,
                        title = stringResource(R.string.setup_feature_adfree_title),
                        description = stringResource(R.string.setup_feature_adfree_desc),
                        accentColor = MaterialTheme.colorScheme.secondary,
                    ),
                    SetupCardItem(
                        iconRes = R.drawable.download,
                        title = stringResource(R.string.setup_feature_offline_title),
                        description = stringResource(R.string.setup_feature_offline_desc),
                        accentColor = MaterialTheme.colorScheme.tertiary,
                    ),
                ),
            )

            Spacer(Modifier.height(24.dp))
        }

        SetupSplitActionRow(
            label = stringResource(R.string.setup_btn_start_listening),
            onClick = onStartListening,
            testTag = "setup_finish_button",
        )
        Spacer(Modifier.height(24.dp))
    }
}
