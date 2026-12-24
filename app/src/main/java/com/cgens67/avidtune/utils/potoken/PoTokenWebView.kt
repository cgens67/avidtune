package com.cgens67.avidtune.utils.potoken

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.annotation.MainThread
import androidx.collection.ArrayMap
import com.cgens67.avidtune.BuildConfig
import com.cgens67.innertube.YouTube
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.Headers.Companion.toHeaders
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import timber.log.Timber
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Collections
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.Continuation
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class PoTokenWebView private constructor(
    context: Context,
    // to be used exactly once only during initialization!
    private val continuation: Continuation<PoTokenWebView>,
) {
    private val webView = WebView(context)
    private val scope = MainScope()

    // Guards the single-shot init continuation: initialization errors can arrive from several
    // paths (JS console "Uncaught", botguard request failure, renderer-gone) and a second resume
    // on a plain Continuation throws IllegalStateException.
    private val initResumed = AtomicBoolean(false)

    @Volatile
    private var closed = false

    /**
     * Set when the renderer died or a generate timed out. The render-gone callback isn't
     * delivered reliably enough on its own; callers check this to recreate immediately.
     */
    @Volatile
    var isDead: Boolean = false
        private set
    private val poTokenContinuations =
        Collections.synchronizedMap(ArrayMap<String, Continuation<String>>())
    // Makes each generatePoToken call's continuation key unique (see generatePoToken).
    private val requestCounter = java.util.concurrent.atomic.AtomicLong()
    private val exceptionHandler = CoroutineExceptionHandler { _, t ->
        onInitializationErrorCloseAndCancel(t)
    }
    private lateinit var expirationInstant: Instant

    //region Initialization
    init {
        val webViewSettings = webView.settings
        //noinspection SetJavaScriptEnabled we want to use JavaScript!
        webViewSettings.javaScriptEnabled = true
        webViewSettings.userAgentString = USER_AGENT
        webViewSettings.blockNetworkLoads = true // the WebView does not need internet access

        // so that we can run async functions and get back the result
        webView.addJavascriptInterface(this, JS_INTERFACE)

        webView.webChromeClient = object : WebChromeClient() {
            override fun onConsoleMessage(m: ConsoleMessage): Boolean {
                val msg = m.message()
                // Log all console messages for debugging
                when (m.messageLevel()) {
                    ConsoleMessage.MessageLevel.ERROR -> Timber.tag(TAG).e("JS: $msg")
                    ConsoleMessage.MessageLevel.WARNING -> Timber.tag(TAG).w("JS: $msg")
                    else -> Timber.tag(TAG).d("JS: $msg")
                }

                if (msg.contains("Uncaught")) {
                    val fmt = "\"$msg\", source: ${m.sourceId()} (${m.lineNumber()})"
                    if (initResumed.get()) {
                        // Post-init: our static HTML already executed fine, so an uncaught error
                        // here comes from Google's remotely-served botguard/minter JS — transient,
                        // NOT a BadWebViewException, which would permanently disable poTokens for
                        // the session in PoTokenGenerator (same rationale as onRenderProcessGone).
                        Timber.tag(TAG).e("Uncaught JS error after init (treating as transient): $fmt")
                        isDead = true
                        val exception = PoTokenException(fmt)
                        close()
                        popAllPoTokenContinuations().forEach { (_, cont) ->
                            runCatching { cont.resumeWithException(exception) }
                        }
                    } else {
                        val exception = BadWebViewException(fmt)
                        Timber.tag(TAG).e("This WebView implementation is broken: $fmt")

                        onInitializationErrorCloseAndCancel(exception)
                        popAllPoTokenContinuations().forEach { (_, cont) ->
                            runCatching { cont.resumeWithException(exception) }
                        }
                    }
                }
                return super.onConsoleMessage(m)
            }
        }

        webView.webViewClient = object : WebViewClient() {
            // API 26+ callback; on providers that don't deliver it the withTimeout nets in
            // getNewPoTokenGenerator()/generatePoToken() carry the recovery.
            @androidx.annotation.RequiresApi(android.os.Build.VERSION_CODES.O)
            override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                val didCrash = runCatching { detail.didCrash() }.getOrNull()
                Timber.tag(TAG).e("PoToken WebView render process gone (didCrash=$didCrash)")
                isDead = true
                // Transient (OOM kill under memory pressure), NOT a BadWebViewException — that
                // would permanently disable poTokens for the session in PoTokenGenerator.
                val exception = PoTokenException("WebView render process gone (didCrash=$didCrash)")
                onInitializationErrorCloseAndCancel(exception)
                popAllPoTokenContinuations().forEach { (_, cont) ->
                    runCatching { cont.resumeWithException(exception) }
                }
                // Consume the event so the framework doesn't kill the app process.
                return true
            }
        }
    }

    /**
     * Must be called right after instantiating [PoTokenWebView] to perform the actual
     * initialization. This will asynchronously go through all the steps needed to load BotGuard,
     * run it, and obtain an `integrityToken`.
     */
    private fun loadHtmlAndObtainBotguard() {
        Timber.tag(TAG).d("loadHtmlAndObtainBotguard() called")

        scope.launch(exceptionHandler) {
            val html = withContext(Dispatchers.IO) {
                runCatching {
                    webView.context.assets.open("po_token.html").bufferedReader().use { it.readText() }
                }.getOrElse {
                    PO_TOKEN_HTML_TEMPLATE
                }
            }

            // calls downloadAndRunBotguard() when the page has finished loading
            val data = html.replaceFirst("</script>", "\n$JS_INTERFACE.downloadAndRunBotguard()</script>")
            webView.loadDataWithBaseURL("https://www.youtube.com", data, "text/html", "utf-8", null)
        }
    }

    /**
     * Called during initialization by the JavaScript snippet appended to the HTML page content in
     * [loadHtmlAndObtainBotguard] after the WebView content has been loaded.
     */
    @JavascriptInterface
    fun downloadAndRunBotguard() {
        Timber.tag(TAG).d("downloadAndRunBotguard() called")

        makeBotguardServiceRequest(
            "https://www.youtube.com/api/jnn/v1/Create",
            "[ \"$REQUEST_KEY\" ]",
        ) { responseBody ->
            val parsedChallengeData = parseChallengeData(responseBody)
            webView.evaluateJavascript(
                """try {
                    data = $parsedChallengeData
                    runBotGuard(data).then(function (result) {
                        this.webPoSignalOutput = result.webPoSignalOutput
                        $JS_INTERFACE.onRunBotguardResult(result.botguardResponse)
                    }, function (error) {
                        $JS_INTERFACE.onJsInitializationError(error + "\n" + error.stack)
                    })
                } catch (error) {
                    $JS_INTERFACE.onJsInitializationError(error + "\n" + error.stack)
                }""",
                null
            )
        }
    }

    /**
     * Called during initialization by the JavaScript snippets from either
     * [downloadAndRunBotguard] or [onRunBotguardResult].
     */
    @JavascriptInterface
    fun onJsInitializationError(error: String) {
        if (BuildConfig.DEBUG) {
            Timber.tag(TAG).e("Initialization error from JavaScript: $error")
        }
        onInitializationErrorCloseAndCancel(buildExceptionForJsError(error))
    }

    /**
     * Called during initialization by the JavaScript snippet from [downloadAndRunBotguard] after
     * obtaining the BotGuard execution output [botguardResponse].
     */
    @JavascriptInterface
    fun onRunBotguardResult(botguardResponse: String) {
        Timber.tag(TAG).d("botguardResponse: $botguardResponse")
        makeBotguardServiceRequest(
            "https://www.youtube.com/api/jnn/v1/GenerateIT",
            "[ \"$REQUEST_KEY\", \"$botguardResponse\" ]",
        ) { responseBody ->
            Timber.tag(TAG).d("GenerateIT response: $responseBody")
            try {
                val (integrityToken, expirationTimeInSeconds) = parseIntegrityTokenData(responseBody)
                Timber.tag(TAG).d("Parsed integrityToken (${integrityToken.take(50)}...), expires in $expirationTimeInSeconds sec")

                // leave 10 minutes of margin just to be sure
                expirationInstant = Instant.now().plusSeconds(expirationTimeInSeconds).minus(10, ChronoUnit.MINUTES)

                // Store integrityToken and create the minter callback ONCE
                // NOTE: createPoTokenMinter is now async, so we use .then()
                Timber.tag(TAG).d("Evaluating createPoTokenMinter JavaScript...")
                webView.evaluateJavascript(
                    """try {
                        console.log('[JS] Setting integrityToken and calling createPoTokenMinter...');
                        this.integrityToken = $integrityToken
                        console.log('[JS] integrityToken set, now calling createPoTokenMinter...');
                        createPoTokenMinter(webPoSignalOutput, integrityToken).then(function() {
                            console.log('[JS] createPoTokenMinter .then() resolved!');
                            $JS_INTERFACE.onMinterCreated()
                        }).catch(function(error) {
                            console.log('[JS] createPoTokenMinter .catch() error: ' + error);
                            $JS_INTERFACE.onJsInitializationError(error + "\n" + (error.stack || ''))
                        })
                    } catch (error) {
                        console.log('[JS] createPoTokenMinter SYNC error: ' + error);
                        $JS_INTERFACE.onJsInitializationError(error + "\n" + error.stack)
                    }""",
                    null
                )
            } catch (e: Exception) {
                Timber.tag(TAG).e(e, "Failed to parse integrity token data: ${e.message}")
                onInitializationErrorCloseAndCancel(PoTokenException("parseIntegrityTokenData failed: ${e.message}"))
            }
        }
    }

    /**
     * Called during initialization after the poToken minter has been created successfully.
     */
    @JavascriptInterface
    fun onMinterCreated() {
        Timber.tag(TAG).d("poToken minter created successfully, initialization complete")
        if (initResumed.compareAndSet(false, true)) {
            continuation.resume(this)
        }
    }
    //endregion

    //region Obtaining poTokens
    suspend fun generatePoToken(identifier: String): String {
        if (isDead || closed) {
            // Fail fast (no fixed timeout wait): PoTokenGenerator's retry path recreates the
            // WebView from scratch.
            throw PoTokenException("PoToken WebView is dead/closed — instance must be recreated")
        }
        // Continuations are keyed by a per-call unique key, not the raw identifier: concurrent
        // calls for the same videoId (player + prefetch/download) would otherwise silently
        // overwrite each other's continuation and orphan one caller into the timeout.
        val requestKey = "$identifier#${requestCounter.incrementAndGet()}"
        return try {
            withTimeout(GENERATE_TIMEOUT_MS) {
                generatePoTokenInternal(identifier, requestKey)
            }
        } catch (e: TimeoutCancellationException) {
            // A renderer that never answers is wedged/dead (safety net for providers where
            // onRenderProcessGone doesn't fire) — drop the pending continuation and fail fast;
            // PoTokenGenerator's retry recreates the WebView from scratch.
            isDead = true
            popPoTokenContinuation(requestKey)
            Timber.tag(TAG).e("generatePoToken($identifier) timed out after ${GENERATE_TIMEOUT_MS}ms")
            throw PoTokenException("poToken generation timed out after ${GENERATE_TIMEOUT_MS}ms")
        }
    }

    private suspend fun generatePoTokenInternal(identifier: String, requestKey: String): String {
        return withContext(Dispatchers.Main) {
            suspendCancellableCoroutine { cont ->
                Timber.tag(TAG).d("generatePoToken() called with identifier $identifier")
                addPoTokenEmitter(requestKey, cont)
                // The IIFE keeps requestKey/u8Identifier lexically captured per call: bare globals
                // here would let a concurrent call reassign them before this call's promise
                // resolves, delivering this token to the other call's continuation.
                webView.evaluateJavascript(
                    """(function() {
                        var requestKey = "$requestKey"
                        try {
                            var u8Identifier = ${stringToU8(identifier)}
                            obtainPoToken(u8Identifier).then(function(poTokenU8) {
                                $JS_INTERFACE.onObtainPoTokenResult(requestKey, poTokenU8.join(","))
                            }).catch(function(error) {
                                $JS_INTERFACE.onObtainPoTokenError(requestKey, error + "\n" + (error.stack || ''))
                            })
                        } catch (error) {
                            $JS_INTERFACE.onObtainPoTokenError(requestKey, error + "\n" + error.stack)
                        }
                    })()""",
                    null
                )
            }
        }
    }

    /**
     * Called by the JavaScript snippet from [generatePoToken] when an error occurs in calling the
     * JavaScript `obtainPoToken()` function.
     */
    @JavascriptInterface
    fun onObtainPoTokenError(requestKey: String, error: String) {
        if (BuildConfig.DEBUG) {
            Timber.tag(TAG).e("obtainPoToken error from JavaScript: $error")
        }
        // Always transient here: the minter was already created successfully, so even a
        // "SyntaxError" comes from Google's challenge/program data, not a broken WebView engine —
        // buildExceptionForJsError's BadWebViewException mapping would permanently disable
        // poTokens for the session in PoTokenGenerator.
        popPoTokenContinuation(requestKey)?.resumeWithException(PoTokenException(error))
    }

    /**
     * Called by the JavaScript snippet from [generatePoToken] with the per-call request key and the
     * result of the JavaScript `obtainPoToken()` function.
     */
    @JavascriptInterface
    fun onObtainPoTokenResult(requestKey: String, poTokenU8: String) {
        Timber.tag(TAG).d("Generated poToken (before decoding): requestKey=$requestKey poTokenU8=$poTokenU8")
        val poToken = try {
            u8ToBase64(poTokenU8)
        } catch (t: Throwable) {
            popPoTokenContinuation(requestKey)?.resumeWithException(t)
            return
        }

        Timber.tag(TAG).d("Generated poToken: requestKey=$requestKey poToken=$poToken")
        popPoTokenContinuation(requestKey)?.resume(poToken)
    }

    val isExpired: Boolean
        get() = Instant.now().isAfter(expirationInstant)
    //endregion

    //region Handling multiple emitters
    private fun addPoTokenEmitter(identifier: String, continuation: Continuation<String>) {
        poTokenContinuations[identifier] = continuation
    }

    private fun popPoTokenContinuation(identifier: String): Continuation<String>? {
        return poTokenContinuations.remove(identifier)
    }

    private fun popAllPoTokenContinuations(): Map<String, Continuation<String>> {
        val result = poTokenContinuations.toMap()
        poTokenContinuations.clear()
        return result
    }
    //endregion

    //region Utils
    private fun makeBotguardServiceRequest(
        url: String,
        data: String,
        handleResponseBody: (String) -> Unit,
    ) {
        scope.launch(exceptionHandler) {
            val requestBuilder = okhttp3.Request.Builder()
                .post(data.toRequestBody())
                .headers(mapOf(
                    "User-Agent" to USER_AGENT,
                    "Accept" to "application/json",
                    "Content-Type" to "application/json+protobuf",
                    "x-goog-api-key" to GOOGLE_API_KEY,
                    "x-user-agent" to "grpc-web-javascript/0.1",
                ).toHeaders())
                .url(url)
            // .use{} so the response is closed on the non-200 path too (an unread body would
            // otherwise strand its connection).
            val (httpCode, body) = withContext(Dispatchers.IO) {
                httpClient.newCall(requestBuilder.build()).execute().use { response ->
                    response.code to if (response.code == 200) response.body?.string() else null
                }
            }
            // Treat an empty 200 body as a failure too: handleResponseBody would otherwise pass
            // "" to parseChallengeData/parseIntegrityTokenData and fail later with a murkier error.
            if (body.isNullOrEmpty()) {
                onInitializationErrorCloseAndCancel(PoTokenException("Invalid botguard response (code=$httpCode, empty body)"))
            } else {
                handleResponseBody(body)
            }
        }
    }

    private fun onInitializationErrorCloseAndCancel(error: Throwable) {
        close()
        if (initResumed.compareAndSet(false, true)) {
            // The continuation may have been cancelled by the init timeout.
            runCatching { continuation.resumeWithException(error) }
        }
    }

    fun close() {
        if (closed) return
        closed = true

        scope.cancel()

        // WebView methods must run on the thread that created the WebView (main), but some
        // callers arrive on the JavaBridge thread (onJsInitializationError) — post the teardown
        // there instead of letting it throw and leak the instance.
        if (Looper.myLooper() == Looper.getMainLooper()) {
            destroyWebView()
        } else {
            Handler(Looper.getMainLooper()).post { destroyWebView() }
        }
    }

    @MainThread
    private fun destroyWebView() {
        // After a render-process crash some WebView methods can throw — never let teardown crash.
        runCatching {
            webView.clearHistory()
            webView.clearCache(true)

            webView.loadUrl("about:blank")

            webView.onPause()
            webView.removeAllViews()
            webView.destroy()
        }.onFailure { Timber.tag(TAG).w("PoToken WebView teardown threw: $it") }
    }
    //endregion

    companion object {
        private const val TAG = "PoTokenWebView"
        private const val GOOGLE_API_KEY = "AIzaSyDyT5W0Jh49F30Pqqtyfdf7pDLFKLJoAnw"
        private const val REQUEST_KEY = "O43z0dpjhgX20SCx4KAo"
        private const val USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) " +
                "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.3"
        private const val JS_INTERFACE = "PoTokenWebView"

        // Init does network round-trips (botguard Create/GenerateIT) + JS execution; a WebView
        // that hasn't finished after this long has a dead/wedged renderer or dead network.
        private const val INIT_TIMEOUT_MS = 45_000L

        // A live renderer mints a poToken in well under a second.
        private const val GENERATE_TIMEOUT_MS = 15_000L

        private val httpClient = OkHttpClient.Builder()
            .proxy(YouTube.proxy)
            .build()

        private val PO_TOKEN_HTML_TEMPLATE = """
            <!DOCTYPE html>
            <html lang="en"><head><title></title><script>
                /**
                 * BotGuard client for generating poTokens.
                 * Updated to fix JavaScript 'this' binding issues and match BgUtils v3.2.0 patterns.
                 */

                // Global state for BotGuard
                var bgVmFunctions = null;
                var bgVm = null;
                var bgProgram = null;
                var poTokenMinter = null;  // Minter callback - created ONCE during init, reused for all tokens

                function loadBotGuard(challengeData) {
                  bgVm = window[challengeData.globalName];
                  bgProgram = challengeData.program;
                  bgVmFunctions = null;

                  if (!bgVm)
                    throw new Error('[BotGuardClient]: VM not found in the global object');

                  if (!bgVm.a)
                    throw new Error('[BotGuardClient]: Could not load program');

                  // Use explicit variable capture instead of 'this' to avoid binding issues
                  var vmFunctionsCallback = function (
                    asyncSnapshotFunction,
                    shutdownFunction,
                    passEventFunction,
                    checkCameraFunction
                  ) {
                    bgVmFunctions = {
                      asyncSnapshotFunction: asyncSnapshotFunction,
                      shutdownFunction: shutdownFunction,
                      passEventFunction: passEventFunction,
                      checkCameraFunction: checkCameraFunction
                    };
                  };

                  // Execute the BotGuard program
                  try {
                    bgVm.a(bgProgram, vmFunctionsCallback, true, undefined, function () {/** no-op */ }, [ [], [] ]);
                  } catch (e) {
                    throw new Error('[BotGuardClient]: Failed to execute program: ' + e.message);
                  }

                  // Wait for vmFunctions to be populated (async callback)
                  return new Promise(function (resolve, reject) {
                    var attempts = 0;
                    var maxAttempts = 10000; // 10 seconds at 1ms intervals
                    var checkInterval = setInterval(function () {
                      if (bgVmFunctions && bgVmFunctions.asyncSnapshotFunction) {
                        clearInterval(checkInterval);
                        resolve({
                          vmFunctions: bgVmFunctions,
                          vm: bgVm,
                          program: bgProgram
                        });
                      } else if (attempts >= maxAttempts) {
                        clearInterval(checkInterval);
                        reject(new Error('[BotGuardClient]: Timeout waiting for asyncSnapshotFunction'));
                      }
                      attempts++;
                    }, 1);
                  });
                }

                /**
                 * Takes a snapshot asynchronously using the loaded BotGuard.
                 */
                function snapshot(botguard, args) {
                  return new Promise(function (resolve, reject) {
                    if (!botguard.vmFunctions || !botguard.vmFunctions.asyncSnapshotFunction) {
                      return reject(new Error('[BotGuardClient]: Async snapshot function not found'));
                    }

                    try {
                      botguard.vmFunctions.asyncSnapshotFunction(
                        function (response) { resolve(response); },
                        [
                          args.contentBinding,
                          args.signedTimestamp,
                          args.webPoSignalOutput,
                          args.skipPrivacyBuffer
                        ]
                      );
                    } catch (e) {
                      reject(new Error('[BotGuardClient]: Snapshot failed: ' + e.message));
                    }
                  });
                }

                function runBotGuard(challengeData) {
                  var interpreterJavascript = challengeData.interpreterJavascript.privateDoNotAccessOrElseSafeScriptWrappedValue;

                  if (interpreterJavascript) {
                    new Function(interpreterJavascript)();
                  } else {
                    throw new Error('[BotGuardClient]: Could not load VM - no interpreter JavaScript');
                  }

                  var webPoSignalOutput = [];

                  return loadBotGuard({
                    globalName: challengeData.globalName,
                    program: challengeData.program
                  }).then(function (botguard) {
                    return snapshot(botguard, { webPoSignalOutput: webPoSignalOutput });
                  }).then(function (botguardResponse) {
                    return { webPoSignalOutput: webPoSignalOutput, botguardResponse: botguardResponse };
                  });
                }

                /**
                 * Creates the poToken minter callback. MUST be called exactly ONCE during initialization,
                 * right after runBotGuard completes. The minter is stored globally and reused for all tokens.
                 * NOTE: getMinter() may return a Promise, so this function is async.
                 * @param webPoSignalOutput - Array from BotGuard containing the minter factory function
                 * @param integrityToken - The integrity token (as bytes/Uint8Array)
                 * @returns Promise that resolves when minter is ready
                 */
                async function createPoTokenMinter(webPoSignalOutput, integrityToken) {
                  console.log('[createPoTokenMinter] ENTER - webPoSignalOutput type: ' + typeof webPoSignalOutput + ', length: ' + (webPoSignalOutput ? webPoSignalOutput.length : 'null'));
                  console.log('[createPoTokenMinter] integrityToken type: ' + typeof integrityToken + ', is array: ' + Array.isArray(integrityToken));

                  // Get the minter factory function from webPoSignalOutput
                  var getMinter = webPoSignalOutput[0];
                  console.log('[createPoTokenMinter] getMinter type: ' + typeof getMinter);

                  if (!getMinter) {
                    throw new Error('PMD:Undefined - webPoSignalOutput[0] is not defined');
                  }

                  if (typeof getMinter !== 'function') {
                    throw new Error('PMD:NotFunction - webPoSignalOutput[0] is not a function, got: ' + typeof getMinter);
                  }

                  // Create the mint callback by passing the integrity token - THIS MUST ONLY HAPPEN ONCE!
                  // NOTE: getMinter() may return a Promise, so we await it
                  console.log('[createPoTokenMinter] Calling getMinter(integrityToken)...');
                  var mintCallback;
                  try {
                    var minterResult = getMinter(integrityToken);
                    console.log('[createPoTokenMinter] getMinter returned type: ' + typeof minterResult + ', isPromise: ' + (minterResult && typeof minterResult.then === 'function'));
                    // Handle both sync and async getMinter
                    if (minterResult && typeof minterResult.then === 'function') {
                      console.log('[createPoTokenMinter] getMinter returned a Promise, awaiting...');
                      mintCallback = await minterResult;
                      console.log('[createPoTokenMinter] Promise resolved, mintCallback type: ' + typeof mintCallback);
                    } else {
                      mintCallback = minterResult;
                    }
                  } catch (e) {
                    console.log('[createPoTokenMinter] getMinter EXCEPTION: ' + e.message);
                    throw new Error('GMC:Failed - getMinter() threw: ' + e.message);
                  }

                  if (!mintCallback) {
                    throw new Error('APF:Undefined - mintCallback is undefined');
                  }

                  if (typeof mintCallback !== 'function') {
                    throw new Error('APF:NotFunction - mintCallback is not a function, got: ' + typeof mintCallback);
                  }

                  // Store the minter globally for reuse
                  poTokenMinter = mintCallback;
                  console.log('[createPoTokenMinter] SUCCESS - Minter created and stored globally (type: ' + typeof mintCallback + ')');
                }

                /**
                 * Mints a poToken using the pre-created minter callback.
                 * The minter MUST have been created during initialization via createPoTokenMinter().
                 * NOTE: mintCallback() may return a Promise, so this function is async.
                 * @param identifier - The identifier to bind the token to (as Uint8Array)
                 * @returns Promise<Uint8Array> containing the poToken
                 */
                async function obtainPoToken(identifier) {
                  if (!poTokenMinter) {
                    throw new Error('MNT:NotInit - poTokenMinter was not initialized. Call createPoTokenMinter first.');
                  }

                  // Mint the token with the identifier
                  // NOTE: mintCallback() may return a Promise, so we await it
                  var result;
                  try {
                    var mintResult = poTokenMinter(identifier);
                    // Handle both sync and async mintCallback
                    if (mintResult && typeof mintResult.then === 'function') {
                      console.log('[obtainPoToken] mintCallback returned a Promise, awaiting...');
                      result = await mintResult;
                    } else {
                      result = mintResult;
                    }
                  } catch (e) {
                    throw new Error('MNT:Failed - mintCallback() threw: ' + e.message);
                  }

                  if (!result) {
                    throw new Error('YNJ:Undefined - mint result is undefined');
                  }

                  if (!(result instanceof Uint8Array)) {
                    throw new Error('ODM:Invalid - result is not Uint8Array, got: ' + Object.prototype.toString.call(result));
                  }

                  // Validate token size (modern BotGuard PoTokens can exceed 256 bytes, commonly ~64-1024+ bytes)
                  if (result.length < 64 || result.length > 2048) {
                    console.warn('[obtainPoToken] Token size ' + result.length + ' bytes is outside expected range (64-2048)');
                  }

                  return result;
                }
            </script></head><body></body></html>
        """.trimIndent()

        suspend fun getNewPoTokenGenerator(context: Context): PoTokenWebView {
            var created: PoTokenWebView? = null
            try {
                return withTimeout(INIT_TIMEOUT_MS) {
                    withContext(Dispatchers.Main) {
                        suspendCancellableCoroutine { cont ->
                            val potWv = PoTokenWebView(context, cont)
                            created = potWv
                            potWv.loadHtmlAndObtainBotguard()
                        }
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Timber.tag(TAG).e("PoTokenWebView init timed out after ${INIT_TIMEOUT_MS}ms")
                closeQuietly(created)
                throw PoTokenException("PoTokenWebView init timed out after ${INIT_TIMEOUT_MS}ms")
            } catch (e: CancellationException) {
                // Caller cancelled — don't leak the half-initialized WebView.
                closeQuietly(created)
                throw e
            }
        }

        private suspend fun closeQuietly(potWv: PoTokenWebView?) {
            if (potWv == null) return
            withContext(NonCancellable + Dispatchers.Main) {
                // Mark init resumed so a late JS/network callback can't resume a cancelled
                // continuation.
                potWv.initResumed.set(true)
                potWv.close()
            }
        }
    }
}
