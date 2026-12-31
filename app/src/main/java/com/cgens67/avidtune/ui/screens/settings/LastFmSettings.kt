@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.cgens67.avidtune.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton as MaterialIconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.cgens67.avidtune.LocalPlayerAwareWindowInsets
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.EnableLastFMScrobblingKey
import com.cgens67.avidtune.constants.LastFMUseNowPlaying
import com.cgens67.avidtune.constants.LastFMUseSendLikes
import com.cgens67.avidtune.constants.LastFmApiKeyKey
import com.cgens67.avidtune.constants.LastFmAvatarUrlKey
import com.cgens67.avidtune.constants.LastFmEndpointKey
import com.cgens67.avidtune.constants.LastFmScrobbleCountKey
import com.cgens67.avidtune.constants.LastFmSecretKey
import com.cgens67.avidtune.constants.LastFmSessionKey
import com.cgens67.avidtune.constants.LastFmUsernameKey
import com.cgens67.avidtune.constants.ScrobbleDelayPercentKey
import com.cgens67.avidtune.constants.ScrobbleDelaySecondsKey
import com.cgens67.avidtune.constants.ScrobbleMinSongDurationKey
import com.cgens67.avidtune.lastfm.LastFM
import com.cgens67.avidtune.rememberAppSystemBarsInsets
import com.cgens67.avidtune.ui.component.IconButton as AppIconButton
import com.cgens67.avidtune.ui.utils.backToMain
import com.cgens67.avidtune.utils.makeTimeString
import com.cgens67.avidtune.utils.rememberPreference
import com.cgens67.avidtune.utils.reportException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

private fun formatScrobbleCount(count: String): String {
    val number = count.toLongOrNull() ?: return count
    return NumberFormat.getNumberInstance(Locale.getDefault()).format(number)
}

@Composable
fun LastFmSettings(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    @Suppress("UNUSED_PARAMETER") highlightKey: String? = null,
) {
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current

    var lastfmApiKey by rememberPreference(LastFmApiKeyKey, "")
    var lastfmSecret by rememberPreference(LastFmSecretKey, "")
    var lastfmEndpoint by rememberPreference(LastFmEndpointKey, LastFM.DEFAULT_API_ENDPOINT)
    var lastfmUsername by rememberPreference(LastFmUsernameKey, "")
    var lastfmSession by rememberPreference(LastFmSessionKey, "")
    var lastfmAvatarUrl by rememberPreference(LastFmAvatarUrlKey, "")
    var lastfmScrobbleCount by rememberPreference(LastFmScrobbleCountKey, "")

    val isLoggedIn = remember(lastfmSession) { lastfmSession.isNotEmpty() }

    LaunchedEffect(lastfmEndpoint, lastfmApiKey, lastfmSecret, lastfmSession) {
        LastFM.configure(
            endpoint = lastfmEndpoint.ifBlank { LastFM.DEFAULT_API_ENDPOINT },
            apiKey = lastfmApiKey,
            secret = lastfmSecret,
            sessionKey = lastfmSession.takeIf { it.isNotBlank() },
        )
    }

    LaunchedEffect(isLoggedIn, lastfmUsername, lastfmApiKey) {
        if (!isLoggedIn || lastfmUsername.isEmpty() || lastfmApiKey.isBlank()) return@LaunchedEffect
        while (true) {
            withContext(Dispatchers.IO) {
                LastFM.getUserInfo(lastfmUsername).onSuccess { info ->
                    val url = info.user.image.find { it.size == "extralarge" }?.url
                        ?: info.user.image.lastOrNull()?.url
                        ?: lastfmAvatarUrl
                    lastfmAvatarUrl = url
                    lastfmScrobbleCount = info.user.playcount
                }
            }
            delay(30_000L)
        }
    }

    val (lastfmScrobbling, onLastfmScrobblingChange) = rememberPreference(
        key = EnableLastFMScrobblingKey,
        defaultValue = false,
    )
    val (useNowPlaying, onUseNowPlayingChange) = rememberPreference(
        key = LastFMUseNowPlaying,
        defaultValue = false,
    )
    val (useSendLikes, onUseSendLikesChange) = rememberPreference(
        key = LastFMUseSendLikes,
        defaultValue = false,
    )
    val (minTrackDuration, onMinTrackDurationChange) = rememberPreference(
        key = ScrobbleMinSongDurationKey,
        defaultValue = LastFM.DEFAULT_SCROBBLE_MIN_SONG_DURATION,
    )
    val (scrobbleDelayPercent, onScrobbleDelayPercentChange) = rememberPreference(
        key = ScrobbleDelayPercentKey,
        defaultValue = LastFM.DEFAULT_SCROBBLE_DELAY_PERCENT,
    )
    val (scrobbleDelaySeconds, onScrobbleDelaySecondsChange) = rememberPreference(
        key = ScrobbleDelaySecondsKey,
        defaultValue = LastFM.DEFAULT_SCROBBLE_DELAY_SECONDS,
    )

    var showLoginSheet by rememberSaveable { mutableStateOf(false) }
    var showInfoSheet by rememberSaveable { mutableStateOf(false) }
    var isLoggingIn by rememberSaveable { mutableStateOf(false) }
    var loginError by rememberSaveable { mutableStateOf<String?>(null) }

    val cardColor = if (isSystemInDarkTheme()) {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    }
    val appSystemBars = rememberAppSystemBarsInsets()

    if (showLoginSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var username by rememberSaveable { mutableStateOf("") }
        var password by rememberSaveable { mutableStateOf("") }
        var showApiFields by rememberSaveable { mutableStateOf(lastfmApiKey.isBlank() || lastfmSecret.isBlank()) }
        var draftApiKey by rememberSaveable { mutableStateOf(lastfmApiKey) }
        var draftSecret by rememberSaveable { mutableStateOf(lastfmSecret) }
        var draftEndpoint by rememberSaveable { mutableStateOf(lastfmEndpoint) }

        ModalBottomSheet(
            onDismissRequest = {
                if (!isLoggingIn) {
                    showLoginSheet = false
                    loginError = null
                }
            },
            sheetState = sheetState,
            dragHandle = { BottomSheetDefaults.DragHandle() },
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
                    .windowInsetsPadding(appSystemBars.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.login),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = {
                        username = it
                        loginError = null
                    },
                    label = { Text(stringResource(R.string.lastfm_username)) },
                    singleLine = true,
                    enabled = !isLoggingIn,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        loginError = null
                    },
                    label = { Text(stringResource(R.string.lastfm_password)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    enabled = !isLoggingIn,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                TextButton(
                    onClick = { showApiFields = !showApiFields },
                    enabled = !isLoggingIn,
                ) {
                    Text(stringResource(if (showApiFields) R.string.hide_api_settings else R.string.lastfm_api_section))
                }

                AnimatedVisibility(visible = showApiFields) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = draftApiKey,
                            onValueChange = {
                                draftApiKey = it
                                loginError = null
                            },
                            label = { Text(stringResource(R.string.lastfm_api_key_label)) },
                            singleLine = true,
                            enabled = !isLoggingIn,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = draftSecret,
                            onValueChange = {
                                draftSecret = it
                                loginError = null
                            },
                            label = { Text(stringResource(R.string.lastfm_api_secret_label)) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            enabled = !isLoggingIn,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = draftEndpoint,
                            onValueChange = {
                                draftEndpoint = it
                                loginError = null
                            },
                            label = { Text(stringResource(R.string.lastfm_endpoint_label)) },
                            placeholder = { Text(LastFM.DEFAULT_API_ENDPOINT) },
                            singleLine = true,
                            enabled = !isLoggingIn,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(
                                onClick = { runCatching { uriHandler.openUri("https://www.last.fm/api/account/create") } },
                                enabled = !isLoggingIn,
                            ) {
                                Text(stringResource(R.string.lastfm_get_api_key))
                            }
                            TextButton(
                                onClick = { draftEndpoint = LastFM.LIBREFM_API_ENDPOINT },
                                enabled = !isLoggingIn,
                            ) {
                                Text(stringResource(R.string.lastfm_service_librefm))
                            }
                        }
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.info),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.lastfm_login_info),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                loginError?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (isLoggingIn) {
                    Text(
                        text = stringResource(R.string.logging_in),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Surface(
                        onClick = {
                            if (!isLoggingIn) {
                                showLoginSheet = false
                                loginError = null
                            }
                        },
                        enabled = !isLoggingIn,
                        shape = RoundedCornerShape(
                            topStart = 22.dp, bottomStart = 22.dp,
                            topEnd = 5.dp, bottomEnd = 5.dp,
                        ),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = stringResource(android.R.string.cancel),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            if (username.isBlank() || password.isBlank()) {
                                loginError = context.getString(R.string.lastfm_enter_credentials_error)
                                return@Surface
                            }
                            val resolvedKey = draftApiKey.trim()
                            val resolvedSecret = draftSecret.trim()
                            if (resolvedKey.isEmpty() || resolvedSecret.isEmpty()) {
                                showApiFields = true
                                loginError = context.getString(R.string.lastfm_missing_credentials)
                                return@Surface
                            }
                            val normalizedEndpoint = runCatching {
                                LastFM.normalizeEndpoint(draftEndpoint.ifBlank { LastFM.DEFAULT_API_ENDPOINT })
                            }.getOrNull()
                            if (normalizedEndpoint == null) {
                                showApiFields = true
                                loginError = context.getString(R.string.lastfm_invalid_endpoint)
                                return@Surface
                            }

                            lastfmApiKey = resolvedKey
                            lastfmSecret = resolvedSecret
                            lastfmEndpoint = normalizedEndpoint
                            LastFM.configure(
                                endpoint = normalizedEndpoint,
                                apiKey = resolvedKey,
                                secret = resolvedSecret,
                                sessionKey = null,
                            )

                            isLoggingIn = true
                            loginError = null
                            coroutineScope.launch {
                                val result = withContext(Dispatchers.IO) {
                                    LastFM.getMobileSession(username.trim(), password)
                                }
                                result.onSuccess { auth ->
                                    lastfmUsername = auth.session.name
                                    lastfmSession = auth.session.key
                                    LastFM.sessionKey = auth.session.key
                                    onLastfmScrobblingChange(true)

                                    withContext(Dispatchers.IO) {
                                        LastFM.getUserInfo(auth.session.name).onSuccess { info ->
                                            lastfmAvatarUrl = info.user.image.find { it.size == "extralarge" }?.url
                                                ?: info.user.image.lastOrNull()?.url ?: ""
                                            lastfmScrobbleCount = info.user.playcount
                                        }
                                    }
                                    isLoggingIn = false
                                    showLoginSheet = false
                                    loginError = null
                                }.onFailure { exception ->
                                    isLoggingIn = false
                                    loginError = when (exception) {
                                        is LastFM.LastFmException -> when (exception.code) {
                                            4 -> context.getString(R.string.lastfm_error_invalid_login)
                                            10 -> context.getString(R.string.lastfm_error_invalid_key)
                                            13 -> context.getString(R.string.lastfm_error_invalid_sig)
                                            else -> exception.message
                                        }
                                        else -> context.getString(R.string.lastfm_network_error)
                                    }
                                    reportException(exception)
                                }
                            }
                        },
                        enabled = !isLoggingIn,
                        shape = RoundedCornerShape(
                            topStart = 5.dp, bottomStart = 5.dp,
                            topEnd = 22.dp, bottomEnd = 22.dp,
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = stringResource(R.string.login),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showInfoSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showInfoSheet = false },
            sheetState = sheetState,
            dragHandle = { BottomSheetDefaults.DragHandle() },
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
                    .windowInsetsPadding(appSystemBars.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(MaterialShapes.Cookie12Sided.toShape())
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_lastfm),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.lastfm_about_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = stringResource(R.string.lastfm_about_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.info),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.lastfm_about_tip),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    InfoRowCard(
                        title = stringResource(R.string.lastfm_about_history_title),
                        description = stringResource(R.string.lastfm_about_history_desc),
                        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomEnd = 5.dp, bottomStart = 5.dp),
                    )
                    InfoRowCard(
                        title = stringResource(R.string.lastfm_about_scrobbling_title),
                        description = stringResource(R.string.lastfm_about_scrobbling_desc),
                        shape = RoundedCornerShape(5.dp),
                    )
                    InfoRowCard(
                        title = stringResource(R.string.lastfm_about_now_playing_title),
                        description = stringResource(R.string.lastfm_about_now_playing_desc),
                        shape = RoundedCornerShape(5.dp),
                    )
                    InfoRowCard(
                        title = stringResource(R.string.lastfm_about_likes_title),
                        description = stringResource(R.string.lastfm_about_likes_desc),
                        shape = RoundedCornerShape(5.dp),
                    )
                    Surface(
                        onClick = {
                            coroutineScope.launch { sheetState.hide() }.invokeOnCompletion { showInfoSheet = false }
                        },
                        shape = RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp, bottomEnd = 22.dp, bottomStart = 22.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = stringResource(R.string.got_it),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = appSystemBars,
        topBar = {
            CenterAlignedTopAppBar(
                windowInsets = appSystemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                title = {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Text(
                            text = stringResource(R.string.lastfm_integration),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        )
                    }
                },
                navigationIcon = {
                    AppIconButton(
                        onClick = navController::navigateUp,
                        onLongClick = navController::backToMain,
                        modifier = Modifier.testTag("lastfm_back_button"),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.arrow_back),
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
                actions = {
                    MaterialIconButton(
                        onClick = { showInfoSheet = true },
                        modifier = Modifier.testTag("lastfm_info_button"),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.info),
                            contentDescription = stringResource(R.string.information),
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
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

            // Account section
            Text(
                text = stringResource(R.string.account),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 6.dp, top = 6.dp, bottom = 6.dp),
            )

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Surface(
                    color = cardColor,
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomEnd = 5.dp, bottomStart = 5.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(MaterialShapes.Cookie12Sided.toShape())
                                .background(
                                    if (isLoggedIn) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            when {
                                isLoggedIn && lastfmAvatarUrl.isNotEmpty() -> AsyncImage(
                                    model = lastfmAvatarUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                isLoggedIn -> Text(
                                    text = lastfmUsername.firstOrNull()?.uppercase() ?: "L",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                                else -> Icon(
                                    painter = painterResource(R.drawable.ic_lastfm),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isLoggedIn) lastfmUsername else stringResource(R.string.lastfm_not_signed_in),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (isLoggedIn && lastfmScrobbleCount.isNotEmpty()) {
                                Text(
                                    text = stringResource(R.string.lastfm_scrobbles_count, formatScrobbleCount(lastfmScrobbleCount)),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else if (!isLoggedIn) {
                                Text(
                                    text = stringResource(R.string.lastfm_about_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                Surface(
                    onClick = {
                        if (isLoggedIn && lastfmUsername.isNotEmpty()) {
                            val profileUrl = if (lastfmEndpoint == LastFM.LIBREFM_API_ENDPOINT) {
                                "https://libre.fm/user/$lastfmUsername"
                            } else {
                                "https://www.last.fm/user/$lastfmUsername"
                            }
                            runCatching { uriHandler.openUri(profileUrl) }
                        }
                    },
                    enabled = isLoggedIn,
                    color = cardColor,
                    shape = RoundedCornerShape(5.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (isLoggedIn) 1f else 0.4f),
                ) {
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .height(32.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.view_listening_history),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            painter = painterResource(R.drawable.open_in_new),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Surface(
                    onClick = if (isLoggedIn) {
                        {
                            lastfmSession = ""
                            lastfmUsername = ""
                            lastfmAvatarUrl = ""
                            lastfmScrobbleCount = ""
                            LastFM.sessionKey = null
                        }
                    } else {
                        { showLoginSheet = true }
                    },
                    shape = RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp, bottomEnd = 28.dp, bottomStart = 28.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("lastfm_auth_button"),
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(if (isLoggedIn) R.string.logout else R.string.login),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Options section
            Text(
                text = stringResource(R.string.options),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 6.dp, top = 6.dp, bottom = 6.dp),
            )

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                ToggleOptionCard(
                    iconRes = R.drawable.check,
                    title = stringResource(R.string.lastfm_enable_scrobbling),
                    description = stringResource(R.string.lastfm_enable_scrobbling_desc),
                    checked = lastfmScrobbling,
                    enabled = isLoggedIn,
                    cardColor = cardColor,
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomEnd = 5.dp, bottomStart = 5.dp),
                    onCheckedChange = onLastfmScrobblingChange,
                )
                ToggleOptionCard(
                    iconRes = R.drawable.play,
                    title = stringResource(R.string.lastfm_now_playing),
                    description = stringResource(R.string.lastfm_now_playing_desc),
                    checked = useNowPlaying,
                    enabled = isLoggedIn && lastfmScrobbling,
                    cardColor = cardColor,
                    shape = RoundedCornerShape(5.dp),
                    onCheckedChange = onUseNowPlayingChange,
                )
                ToggleOptionCard(
                    iconRes = R.drawable.thumb_up,
                    title = stringResource(R.string.last_fm_send_likes),
                    description = stringResource(R.string.last_fm_send_likes_description),
                    checked = useSendLikes,
                    enabled = isLoggedIn,
                    cardColor = cardColor,
                    shape = RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp, bottomEnd = 20.dp, bottomStart = 20.dp),
                    onCheckedChange = onUseSendLikesChange,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Scrobbling configuration (connected steppers)
            Text(
                text = stringResource(R.string.scrobbling_configuration),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 6.dp, top = 6.dp, bottom = 6.dp),
            )

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                StepperConfigCard(
                    title = stringResource(R.string.scrobble_min_track_duration),
                    description = stringResource(R.string.lastfm_min_duration_desc),
                    valueText = makeTimeString((minTrackDuration * 1000).toLong()),
                    canDecrement = minTrackDuration > 10,
                    canIncrement = minTrackDuration < 60,
                    canReset = minTrackDuration != LastFM.DEFAULT_SCROBBLE_MIN_SONG_DURATION,
                    cardColor = cardColor,
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomEnd = 5.dp, bottomStart = 5.dp),
                    onDecrement = { onMinTrackDurationChange((minTrackDuration - 1).coerceAtLeast(10)) },
                    onIncrement = { onMinTrackDurationChange((minTrackDuration + 1).coerceAtMost(60)) },
                    onReset = { onMinTrackDurationChange(LastFM.DEFAULT_SCROBBLE_MIN_SONG_DURATION) },
                )

                StepperConfigCard(
                    title = stringResource(R.string.scrobble_delay_percent),
                    description = stringResource(R.string.lastfm_delay_percent_desc),
                    valueText = "${(scrobbleDelayPercent * 100).roundToInt()}%",
                    canDecrement = scrobbleDelayPercent > 0.301f,
                    canIncrement = scrobbleDelayPercent < 0.949f,
                    canReset = scrobbleDelayPercent != LastFM.DEFAULT_SCROBBLE_DELAY_PERCENT,
                    cardColor = cardColor,
                    shape = RoundedCornerShape(5.dp),
                    onDecrement = {
                        onScrobbleDelayPercentChange((((scrobbleDelayPercent * 100f).roundToInt() - 5) / 100f).coerceIn(0.3f, 0.95f))
                    },
                    onIncrement = {
                        onScrobbleDelayPercentChange((((scrobbleDelayPercent * 100f).roundToInt() + 5) / 100f).coerceIn(0.3f, 0.95f))
                    },
                    onReset = { onScrobbleDelayPercentChange(LastFM.DEFAULT_SCROBBLE_DELAY_PERCENT) },
                )

                StepperConfigCard(
                    title = stringResource(R.string.scrobble_delay_minutes),
                    description = stringResource(R.string.lastfm_delay_time_desc),
                    valueText = makeTimeString((scrobbleDelaySeconds * 1000).toLong()),
                    canDecrement = scrobbleDelaySeconds > 30,
                    canIncrement = scrobbleDelaySeconds < 360,
                    canReset = scrobbleDelaySeconds != LastFM.DEFAULT_SCROBBLE_DELAY_SECONDS,
                    cardColor = cardColor,
                    shape = RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp, bottomEnd = 20.dp, bottomStart = 20.dp),
                    onDecrement = { onScrobbleDelaySecondsChange((scrobbleDelaySeconds - 10).coerceAtLeast(30)) },
                    onIncrement = { onScrobbleDelaySecondsChange((scrobbleDelaySeconds + 10).coerceAtMost(360)) },
                    onReset = { onScrobbleDelaySecondsChange(LastFM.DEFAULT_SCROBBLE_DELAY_SECONDS) },
                )
            }

            Spacer(modifier = Modifier.height(48.dp))
        }
    }
}

@Composable
internal fun ToggleOptionCard(
    iconRes: Int,
    title: String,
    description: String,
    checked: Boolean,
    enabled: Boolean,
    cardColor: Color,
    shape: RoundedCornerShape,
    onCheckedChange: (Boolean) -> Unit,
) {
    Surface(
        onClick = { if (enabled) onCheckedChange(!checked) },
        enabled = enabled,
        color = cardColor,
        shape = shape,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
                thumbContent = {
                    Icon(
                        painter = painterResource(if (checked) R.drawable.check else R.drawable.close),
                        contentDescription = null,
                        modifier = Modifier.size(SwitchDefaults.IconSize),
                    )
                },
            )
        }
    }
}

@Composable
private fun StepperConfigCard(
    title: String,
    description: String,
    valueText: String,
    canDecrement: Boolean,
    canIncrement: Boolean,
    canReset: Boolean,
    cardColor: Color,
    shape: RoundedCornerShape,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onReset: () -> Unit,
) {
    Surface(
        color = cardColor,
        shape = shape,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                MaterialIconButton(
                    onClick = onReset,
                    enabled = canReset,
                    modifier = Modifier.alpha(if (canReset) 1f else 0.4f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.replay),
                            contentDescription = stringResource(R.string.reset),
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Surface(
                    onClick = onDecrement,
                    enabled = canDecrement,
                    shape = RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp, topEnd = 5.dp, bottomEnd = 5.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier
                        .width(64.dp)
                        .height(52.dp)
                        .alpha(if (canDecrement) 1f else 0.4f),
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(R.drawable.remove),
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = valueText,
                        style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                    )
                }
                Surface(
                    onClick = onIncrement,
                    enabled = canIncrement,
                    shape = RoundedCornerShape(topStart = 5.dp, bottomStart = 5.dp, topEnd = 22.dp, bottomEnd = 22.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier
                        .width(64.dp)
                        .height(52.dp)
                        .alpha(if (canIncrement) 1f else 0.4f),
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(R.drawable.add),
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoRowCard(
    title: String,
    description: String,
    shape: RoundedCornerShape,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = shape,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
