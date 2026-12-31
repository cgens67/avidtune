@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.cgens67.avidtune.ui.screens.settings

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
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.cgens67.avidtune.LocalPlayerAwareWindowInsets
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.EnableListenBrainzScrobblingKey
import com.cgens67.avidtune.constants.ListenBrainzApiUrlKey
import com.cgens67.avidtune.constants.ListenBrainzTokenKey
import com.cgens67.avidtune.constants.ListenBrainzUseNowPlayingKey
import com.cgens67.avidtune.constants.ListenBrainzUseSendLikesKey
import com.cgens67.avidtune.constants.ListenBrainzUsernameKey
import com.cgens67.avidtune.constants.ScrobbleDelayPercentKey
import com.cgens67.avidtune.constants.ScrobbleDelaySecondsKey
import com.cgens67.avidtune.constants.ScrobbleMinSongDurationKey
import com.cgens67.avidtune.lastfm.LastFM
import com.cgens67.avidtune.listenbrainz.ListenBrainz
import com.cgens67.avidtune.rememberAppSystemBarsInsets
import com.cgens67.avidtune.ui.component.IconButton as AppIconButton
import com.cgens67.avidtune.ui.utils.backToMain
import com.cgens67.avidtune.utils.makeTimeString
import com.cgens67.avidtune.utils.rememberPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
fun ListenBrainzSettings(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    @Suppress("UNUSED_PARAMETER") highlightKey: String? = null,
) {
    val coroutineScope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current

    var listenBrainzUsername by rememberPreference(ListenBrainzUsernameKey, "")
    var listenBrainzToken by rememberPreference(ListenBrainzTokenKey, "")
    var listenBrainzApiUrl by rememberPreference(ListenBrainzApiUrlKey, "")

    val isLoggedIn = remember(listenBrainzToken) { listenBrainzToken.isNotEmpty() }

    val (scrobblingEnabled, onScrobblingEnabledChange) = rememberPreference(
        key = EnableListenBrainzScrobblingKey,
        defaultValue = false,
    )
    val (useNowPlaying, onUseNowPlayingChange) = rememberPreference(
        key = ListenBrainzUseNowPlayingKey,
        defaultValue = false,
    )
    val (useSendLikes, onUseSendLikesChange) = rememberPreference(
        key = ListenBrainzUseSendLikesKey,
        defaultValue = false,
    )
    val (scrobbleDelayPercent, onScrobbleDelayPercentChange) = rememberPreference(
        ScrobbleDelayPercentKey,
        defaultValue = LastFM.DEFAULT_SCROBBLE_DELAY_PERCENT,
    )
    val (minTrackDuration, onMinTrackDurationChange) = rememberPreference(
        ScrobbleMinSongDurationKey,
        defaultValue = LastFM.DEFAULT_SCROBBLE_MIN_SONG_DURATION,
    )
    val (scrobbleDelaySeconds, onScrobbleDelaySecondsChange) = rememberPreference(
        ScrobbleDelaySecondsKey,
        defaultValue = LastFM.DEFAULT_SCROBBLE_DELAY_SECONDS,
    )

    var showLoginSheet by rememberSaveable { mutableStateOf(false) }
    var isLoggingIn by rememberSaveable { mutableStateOf(false) }
    var loginError by rememberSaveable { mutableStateOf<String?>(null) }

    val invalidServerUrlMsg = stringResource(R.string.listenbrainz_invalid_server_url)
    val connectFailedMsg = stringResource(R.string.listenbrainz_connect_failed)
    val appSystemBars = rememberAppSystemBarsInsets()

    val cardColor = if (isSystemInDarkTheme()) {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    }

    if (showLoginSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var tokenInput by rememberSaveable { mutableStateOf("") }
        var serverUrlInput by rememberSaveable { mutableStateOf(listenBrainzApiUrl) }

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
                    value = tokenInput,
                    onValueChange = {
                        tokenInput = it
                        loginError = null
                    },
                    label = { Text(stringResource(R.string.listenbrainz_user_token)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    enabled = !isLoggingIn,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = serverUrlInput,
                    onValueChange = {
                        serverUrlInput = it
                        loginError = null
                    },
                    label = { Text(stringResource(R.string.listenbrainz_server_url)) },
                    placeholder = { Text(ListenBrainz.DEFAULT_API_ROOT) },
                    supportingText = { Text(stringResource(R.string.listenbrainz_server_url_desc)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    enabled = !isLoggingIn,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = { runCatching { uriHandler.openUri("https://listenbrainz.org/settings/") } },
                        enabled = !isLoggingIn,
                    ) {
                        Text(stringResource(R.string.listenbrainz_get_token))
                    }
                    TextButton(
                        onClick = {
                            runCatching {
                                uriHandler.openUri("https://listenbrainz.org/login/musicbrainz/?login_hint=register")
                            }
                        },
                        enabled = !isLoggingIn,
                    ) {
                        Text(stringResource(R.string.listenbrainz_create_account))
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
                            text = stringResource(R.string.listenbrainz_login_info),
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
                            val trimmedToken = tokenInput.trim()
                            if (trimmedToken.isEmpty()) {
                                loginError = connectFailedMsg
                                return@Surface
                            }
                            val apiRoot = ListenBrainz.normalizeApiRoot(serverUrlInput)
                            if (apiRoot == null) {
                                loginError = invalidServerUrlMsg
                                return@Surface
                            }

                            isLoggingIn = true
                            loginError = null
                            coroutineScope.launch {
                                val result = withContext(Dispatchers.IO) {
                                    ListenBrainz.validateToken(trimmedToken, apiRoot)
                                }
                                result.onSuccess { user ->
                                    val customApiUrl = apiRoot.takeUnless { it == ListenBrainz.DEFAULT_API_ROOT }.orEmpty()
                                    listenBrainzUsername = user.username
                                    listenBrainzToken = trimmedToken
                                    listenBrainzApiUrl = customApiUrl
                                    ListenBrainz.token = trimmedToken
                                    ListenBrainz.apiUrl = customApiUrl
                                    onScrobblingEnabledChange(true)
                                    isLoggingIn = false
                                    showLoginSheet = false
                                }.onFailure {
                                    isLoggingIn = false
                                    loginError = connectFailedMsg
                                }
                            }
                        },
                        enabled = !isLoggingIn && tokenInput.isNotBlank(),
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
                            text = stringResource(R.string.listenbrainz_integration),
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
                        modifier = Modifier.testTag("listenbrainz_back_button"),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.arrow_back),
                            contentDescription = stringResource(R.string.back),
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
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isLoggedIn) {
                                Text(
                                    text = listenBrainzUsername.firstOrNull()?.uppercase() ?: "L",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                            } else {
                                Icon(
                                    painter = painterResource(R.drawable.ic_listenbrainz),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isLoggedIn) listenBrainzUsername else stringResource(R.string.lastfm_not_signed_in),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (isLoggedIn && listenBrainzApiUrl.isNotEmpty()) {
                                Text(
                                    text = listenBrainzApiUrl,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            } else if (!isLoggedIn) {
                                Text(
                                    text = stringResource(R.string.listenbrainz_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                Surface(
                    onClick = {
                        if (isLoggedIn && listenBrainzUsername.isNotEmpty()) {
                            runCatching { uriHandler.openUri("https://listenbrainz.org/user/$listenBrainzUsername/") }
                        }
                    },
                    enabled = isLoggedIn && listenBrainzApiUrl.isEmpty(),
                    color = cardColor,
                    shape = RoundedCornerShape(5.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (isLoggedIn && listenBrainzApiUrl.isEmpty()) 1f else 0.4f),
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
                            listenBrainzToken = ""
                            listenBrainzUsername = ""
                            ListenBrainz.token = null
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
                        .testTag("listenbrainz_auth_button"),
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
                    description = stringResource(R.string.listenbrainz_enable_scrobbling_desc),
                    checked = scrobblingEnabled,
                    enabled = isLoggedIn,
                    cardColor = cardColor,
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomEnd = 5.dp, bottomStart = 5.dp),
                    onCheckedChange = onScrobblingEnabledChange,
                )
                ToggleOptionCard(
                    iconRes = R.drawable.play,
                    title = stringResource(R.string.lastfm_now_playing),
                    description = stringResource(R.string.listenbrainz_now_playing_desc),
                    checked = useNowPlaying,
                    enabled = isLoggedIn && scrobblingEnabled,
                    cardColor = cardColor,
                    shape = RoundedCornerShape(5.dp),
                    onCheckedChange = onUseNowPlayingChange,
                )
                ToggleOptionCard(
                    iconRes = R.drawable.thumb_up,
                    title = stringResource(R.string.last_fm_send_likes),
                    description = stringResource(R.string.listenbrainz_send_likes_desc),
                    checked = useSendLikes,
                    enabled = isLoggedIn,
                    cardColor = cardColor,
                    shape = RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp, bottomEnd = 20.dp, bottomStart = 20.dp),
                    onCheckedChange = onUseSendLikesChange,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = stringResource(R.string.scrobbling_configuration),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 6.dp, top = 6.dp, bottom = 6.dp),
            )

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                SliderConfigCard(
                    title = stringResource(R.string.scrobble_min_track_duration),
                    description = stringResource(R.string.lastfm_min_duration_desc),
                    valueText = makeTimeString((minTrackDuration * 1000).toLong()),
                    value = minTrackDuration.toFloat(),
                    valueRange = 0f..60f,
                    canReset = minTrackDuration != LastFM.DEFAULT_SCROBBLE_MIN_SONG_DURATION,
                    cardColor = cardColor,
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomEnd = 5.dp, bottomStart = 5.dp),
                    onValueChange = { onMinTrackDurationChange(it.roundToInt()) },
                    onReset = { onMinTrackDurationChange(LastFM.DEFAULT_SCROBBLE_MIN_SONG_DURATION) },
                )
                SliderConfigCard(
                    title = stringResource(R.string.scrobble_delay_percent),
                    description = stringResource(R.string.lastfm_delay_percent_desc),
                    valueText = "${(scrobbleDelayPercent * 100).roundToInt()}%",
                    value = scrobbleDelayPercent,
                    valueRange = 0f..0.95f,
                    canReset = scrobbleDelayPercent != LastFM.DEFAULT_SCROBBLE_DELAY_PERCENT,
                    cardColor = cardColor,
                    shape = RoundedCornerShape(5.dp),
                    onValueChange = { onScrobbleDelayPercentChange((it * 20f).roundToInt() / 20f) },
                    onReset = { onScrobbleDelayPercentChange(LastFM.DEFAULT_SCROBBLE_DELAY_PERCENT) },
                )
                SliderConfigCard(
                    title = stringResource(R.string.scrobble_delay_minutes),
                    description = stringResource(R.string.lastfm_delay_time_desc),
                    valueText = makeTimeString((scrobbleDelaySeconds * 1000).toLong()),
                    value = scrobbleDelaySeconds.toFloat(),
                    valueRange = 0f..360f,
                    canReset = scrobbleDelaySeconds != LastFM.DEFAULT_SCROBBLE_DELAY_SECONDS,
                    cardColor = cardColor,
                    shape = RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp, bottomEnd = 20.dp, bottomStart = 20.dp),
                    onValueChange = { onScrobbleDelaySecondsChange((it / 10f).roundToInt() * 10) },
                    onReset = { onScrobbleDelaySecondsChange(LastFM.DEFAULT_SCROBBLE_DELAY_SECONDS) },
                )
            }

            Spacer(modifier = Modifier.height(48.dp))
        }
    }
}

@Composable
private fun SliderConfigCard(
    title: String,
    description: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    canReset: Boolean,
    cardColor: Color,
    shape: RoundedCornerShape,
    onValueChange: (Float) -> Unit,
    onReset: () -> Unit,
) {
    Surface(
        color = cardColor,
        shape = shape,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )
                AppIconButton(
                    onClick = onReset,
                    onLongClick = {},
                    enabled = canReset,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.replay),
                        contentDescription = stringResource(R.string.reset),
                        modifier = Modifier.alpha(if (canReset) 1f else 0.4f),
                    )
                }
            }
            val valueColor = MaterialTheme.colorScheme.primary
            Text(
                text = buildAnnotatedString {
                    append("$description ")
                    withStyle(SpanStyle(color = valueColor, fontWeight = FontWeight.SemiBold)) {
                        append(valueText)
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Slider(
                value = value,
                onValueChange = onValueChange,
                valueRange = valueRange,
            )
        }
    }
}
