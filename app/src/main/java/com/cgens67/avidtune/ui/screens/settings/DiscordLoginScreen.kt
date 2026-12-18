package com.cgens67.avidtune.ui.screens.settings

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.JsResult
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.navigation.NavController
import com.cgens67.avidtune.LocalPlayerAwareWindowInsets
import com.cgens67.avidtune.R
import com.cgens67.avidtune.constants.DiscordNameKey
import com.cgens67.avidtune.constants.DiscordTokenKey
import com.cgens67.avidtune.constants.DiscordUsernameKey
import com.cgens67.avidtune.ui.component.IconButton
import com.cgens67.avidtune.ui.utils.backToMain
import com.cgens67.avidtune.utils.rememberPreference
import com.my.kizzy.rpc.KizzyRPC
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

private const val TOKEN_EXTRACTOR_JS = """
(function() {
    try {
        if (!window.__avidTokenHooked) {
            window.__avidTokenHooked = true;
            var origSetHeader = XMLHttpRequest.prototype.setRequestHeader;
            XMLHttpRequest.prototype.setRequestHeader = function(name, value) {
                if (name && name.toLowerCase() === 'authorization' && value && value.length > 20 && !value.startsWith('Bearer ')) {
                    if (window.Android && Android.onRetrieveToken) {
                        Android.onRetrieveToken(value);
                    }
                }
                return origSetHeader.apply(this, arguments);
            };
            if (window.fetch) {
                var origFetch = window.fetch;
                window.fetch = function(input, init) {
                    try {
                        var headers = (init && init.headers) || (input && input.headers);
                        var auth = null;
                        if (headers) {
                            if (typeof headers.get === 'function') {
                                auth = headers.get('Authorization') || headers.get('authorization');
                            } else {
                                auth = headers.Authorization || headers.authorization;
                            }
                        }
                        if (auth && typeof auth === 'string' && auth.length > 20 && !auth.startsWith('Bearer ')) {
                            if (window.Android && Android.onRetrieveToken) {
                                Android.onRetrieveToken(auth);
                            }
                        }
                    } catch (_) {}
                    return origFetch.apply(this, arguments);
                };
            }
        }

        function emit(raw) {
            if (!raw || typeof raw !== 'string') return false;
            var clean = raw.replace(/^"+|"+$/g, '').trim();
            if (!clean || clean === 'null' || clean === 'undefined' || clean === 'error' || clean.length < 20) return false;
            if (window.Android && Android.onRetrieveToken) {
                Android.onRetrieveToken(clean);
            }
            return true;
        }

        try {
            if (window.localStorage && emit(window.localStorage.getItem('token'))) return;
        } catch (_) {}

        try {
            if (window.webpackChunkdiscord_app) {
                var token = null;
                window.webpackChunkdiscord_app.push([[Math.random()], {}, function(req) {
                    if (!req || !req.c) return;
                    for (var k in req.c) {
                        var m = req.c[k];
                        var exp = m && m.exports;
                        if (!exp) continue;
                        if (exp.default && typeof exp.default.getToken === 'function') {
                            token = exp.default.getToken();
                            if (token) break;
                        }
                        if (exp.getToken && typeof exp.getToken === 'function') {
                            token = exp.getToken();
                            if (token) break;
                        }
                    }
                }]);
                if (emit(token)) return;
            }
        } catch (_) {}

        try {
            if (document.body) {
                var iframe = document.createElement('iframe');
                iframe.style.display = 'none';
                document.body.appendChild(iframe);
                var alt = iframe.contentWindow && iframe.contentWindow.localStorage && iframe.contentWindow.localStorage.getItem('token');
                iframe.remove();
                if (emit(alt)) return;
            }
        } catch (_) {}
    } catch (_) {}
})();
"""

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscordLoginScreen(navController: NavController) {
    val scope = rememberCoroutineScope()
    var discordToken by rememberPreference(DiscordTokenKey, "")
    var discordUsername by rememberPreference(DiscordUsernameKey, "")
    var discordName by rememberPreference(DiscordNameKey, "")

    var webView by remember { mutableStateOf<WebView?>(null) }
    var isVerifying by remember { mutableStateOf(false) }
    val tokenHandlingLock = remember { AtomicBoolean(false) }

    fun handleCapturedToken(rawToken: String) {
        val cleanToken = rawToken.trim().removeSurrounding("\"")
        if (cleanToken.isBlank() || cleanToken == "null" || cleanToken == "error") return
        if (!tokenHandlingLock.compareAndSet(false, true)) return

        scope.launch {
            isVerifying = true
            val result = withContext(Dispatchers.IO) {
                KizzyRPC.getUserInfo(cleanToken)
            }
            result.onSuccess { userInfo ->
                discordToken = cleanToken
                discordUsername = userInfo.username
                discordName = userInfo.name
                webView?.loadUrl("about:blank")
                navController.navigateUp()
            }.onFailure {
                isVerifying = false
                tokenHandlingLock.set(false)
            }
        }
    }

    LaunchedEffect(webView) {
        val view = webView ?: return@LaunchedEffect
        while (isActive) {
            delay(800L)
            if (!tokenHandlingLock.get()) {
                val url = view.url.orEmpty()
                if (url.contains("discord.com") && !url.contains("about:blank")) {
                    view.evaluateJavascript(TOKEN_EXTRACTOR_JS, null)
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webView?.apply {
                stopLoading()
                removeJavascriptInterface("Android")
                destroy()
            }
        }
    }

    val appSystemBars = com.cgens67.avidtune.rememberAppSystemBarsInsets()
    Scaffold(
        contentWindowInsets = appSystemBars,
        topBar = {
            TopAppBar(
                windowInsets = appSystemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                title = { Text(stringResource(R.string.action_login)) },
                navigationIcon = {
                    IconButton(
                        onClick = navController::navigateUp,
                        onLongClick = navController::backToMain
                    ) {
                        Icon(
                            painterResource(R.drawable.arrow_back),
                            contentDescription = null
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(LocalPlayerAwareWindowInsets.current)
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    WebView(context).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )

                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.setSupportZoom(true)
                        settings.builtInZoomControls = true

                        CookieManager.getInstance().apply {
                            removeAllCookies(null)
                            flush()
                        }
                        WebStorage.getInstance().deleteAllData()

                        addJavascriptInterface(object {
                            @JavascriptInterface
                            fun onRetrieveToken(token: String) {
                                scope.launch(Dispatchers.Main) {
                                    handleCapturedToken(token)
                                }
                            }
                        }, "Android")

                        webViewClient = object : WebViewClient() {
                            override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                                super.onPageStarted(view, url, favicon)
                                if (url != null && url.contains("discord.com")) {
                                    view.evaluateJavascript(TOKEN_EXTRACTOR_JS, null)
                                }
                            }

                            override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
                                super.doUpdateVisitedHistory(view, url, isReload)
                                if (url != null && (url.contains("/channels") || url.contains("/app") || url.contains("/oauth2"))) {
                                    view.evaluateJavascript(TOKEN_EXTRACTOR_JS, null)
                                }
                            }

                            override fun onPageFinished(view: WebView, url: String?) {
                                super.onPageFinished(view, url)
                                if (url != null && url.contains("discord.com")) {
                                    view.evaluateJavascript(TOKEN_EXTRACTOR_JS, null)
                                }
                            }

                            override fun shouldOverrideUrlLoading(
                                view: WebView,
                                request: WebResourceRequest
                            ): Boolean = false
                        }

                        webChromeClient = object : WebChromeClient() {
                            override fun onJsAlert(
                                view: WebView,
                                url: String,
                                message: String,
                                result: JsResult
                            ): Boolean {
                                handleCapturedToken(message)
                                result.confirm()
                                return true
                            }
                        }

                        webView = this
                        loadUrl("https://discord.com/login")
                    }
                }
            )

            if (isVerifying) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }
    }

    BackHandler(enabled = webView?.canGoBack() == true) {
        webView?.goBack()
    }
}