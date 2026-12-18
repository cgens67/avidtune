package com.cgens67.avidtune

import android.app.Application
import android.content.Context
import android.os.Build
import android.widget.Toast
import android.widget.Toast.LENGTH_SHORT
import androidx.datastore.preferences.core.edit
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.request.CachePolicy
import com.cgens67.innertube.YouTube
import com.cgens67.innertube.models.YouTubeLocale
import com.cgens67.kugou.KuGou
import com.cgens67.avidtune.constants.AccountChannelHandleKey
import com.cgens67.avidtune.constants.AccountEmailKey
import com.cgens67.avidtune.constants.AccountNameKey
import com.cgens67.avidtune.constants.ContentCountryKey
import com.cgens67.avidtune.constants.ContentLanguageKey
import com.cgens67.avidtune.constants.CountryCodeToName
import com.cgens67.avidtune.constants.DataSyncIdKey
import com.cgens67.avidtune.constants.InnerTubeCookieKey
import com.cgens67.avidtune.constants.LanguageCodeToName
import com.cgens67.avidtune.constants.MaxImageCacheSizeKey
import com.cgens67.avidtune.constants.PlayerTextAlignmentKey
import com.cgens67.avidtune.constants.PlayerTextAlignmentResetDoneKey
import com.cgens67.avidtune.constants.ProxyEnabledKey
import com.cgens67.avidtune.constants.ProxyTypeKey
import com.cgens67.avidtune.constants.ProxyUrlKey
import com.cgens67.avidtune.constants.SYSTEM_DEFAULT
import com.cgens67.avidtune.constants.ShowMusicVideosKey
import com.cgens67.avidtune.constants.UseLoginForBrowse
import com.cgens67.avidtune.constants.VisitorDataKey
import com.cgens67.avidtune.extensions.toEnum
import com.cgens67.avidtune.extensions.toInetSocketAddress
import com.cgens67.avidtune.ui.player.MusicVideoEngine
import com.cgens67.avidtune.utils.dataStore
import com.cgens67.avidtune.utils.get
import com.cgens67.avidtune.utils.reportException
import com.cgens67.paxsenix.Paxsenix
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import timber.log.Timber
import java.net.Proxy
import java.util.Locale
import java.util.concurrent.TimeUnit

@HiltAndroidApp
class App : Application(), ImageLoaderFactory {
    @javax.inject.Inject
    lateinit var database: com.cgens67.avidtune.db.MusicDatabase

    @OptIn(DelicateCoroutinesApi::class)
    override fun onCreate() {
        super.onCreate()
        instance = this
        if (dataStore[PlayerTextAlignmentResetDoneKey] != true) {
            runBlocking(Dispatchers.IO) {
                dataStore.edit { settings ->
                    settings.remove(PlayerTextAlignmentKey)
                    settings[PlayerTextAlignmentResetDoneKey] = true
                }
            }
        }
        GlobalScope.launch(Dispatchers.IO) {
            runCatching { database.cleanupInvalidArtists() }
                .onFailure { Timber.w(it, "Failed to cleanup invalid artists") }
        }
        Timber.plant(com.cgens67.avidtune.utils.MemoryLogTree()); com.cgens67.avidtune.utils.CrashHandler.install(this)
        MusicVideoEngine.init(this)

        Paxsenix.init(this)

        val locale = Locale.getDefault()
        val languageTag = locale.toLanguageTag().replace("-Hant", "") // replace zh-Hant-* to zh-*
        YouTube.locale = YouTubeLocale(
            gl = dataStore[ContentCountryKey]?.takeIf { it != SYSTEM_DEFAULT }
                ?: locale.country.takeIf { it in CountryCodeToName }
                ?: "US",
            hl = dataStore[ContentLanguageKey]?.takeIf { it != SYSTEM_DEFAULT }
                ?: locale.language.takeIf { it in LanguageCodeToName }
                ?: languageTag.takeIf { it in LanguageCodeToName }
                ?: "en"
        )
        if (languageTag == "zh-TW") {
            KuGou.useTraditionalChinese = true
        }

        if (dataStore[ProxyEnabledKey] == true) {
            try {
                YouTube.proxy = Proxy(
                    dataStore[ProxyTypeKey].toEnum(defaultValue = Proxy.Type.HTTP),
                    dataStore[ProxyUrlKey]!!.toInetSocketAddress()
                )
            } catch (e: Exception) {
                Toast.makeText(this, getString(R.string.error_parse_proxy_url), LENGTH_SHORT).show()
                reportException(e)
            }
        }

        if (dataStore[UseLoginForBrowse] != false) {
            YouTube.useLoginForBrowse = true
        }

        // Seed YouTube session state synchronously before any screen/ViewModel launches network requests
        YouTube.visitorData = dataStore[VisitorDataKey]?.takeIf { it != "null" }
        YouTube.dataSyncId = dataStore[DataSyncIdKey]?.let {
            it.takeIf { !it.contains("||") }
                ?: it.takeIf { it.endsWith("||") }?.substringBefore("||")
                ?: it.substringAfter("||")
        }
        try {
            YouTube.cookie = dataStore[InnerTubeCookieKey]
        } catch (e: Exception) {
            Timber.e("Could not parse initial cookie: %s", e.message)
        }

        GlobalScope.launch {
            dataStore.data
                .map { it[ShowMusicVideosKey] ?: true }
                .distinctUntilChanged()
                .collect { enabled ->
                    withContext(Dispatchers.Main) {
                        MusicVideoEngine.setEnabled(enabled)
                    }
                }
        }

        GlobalScope.launch {
            dataStore.data
                .map { it[VisitorDataKey] }
                .distinctUntilChanged()
                .collect { visitorData ->
                    YouTube.visitorData = visitorData
                        ?.takeIf { it != "null" }
                        ?: YouTube.visitorData().onFailure {
                            withContext(Dispatchers.Main) {
                                Toast.makeText(this@App, getString(R.string.error_get_visitor_data), LENGTH_SHORT)
                                    .show()
                            }
                            reportException(it)
                        }.getOrNull()?.also { newVisitorData ->
                            dataStore.edit { settings ->
                                settings[VisitorDataKey] = newVisitorData
                            }
                        }
                }
        }
        GlobalScope.launch {
            dataStore.data
                .map { it[DataSyncIdKey] }
                .distinctUntilChanged()
                .collect { dataSyncId ->
                    YouTube.dataSyncId = dataSyncId?.let {
                        it.takeIf { !it.contains("||") }
                            ?: it.takeIf { it.endsWith("||") }?.substringBefore("||")
                            ?: it.substringAfter("||")
                    }
                }
        }
        GlobalScope.launch {
            dataStore.data
                .map { it[InnerTubeCookieKey] }
                .distinctUntilChanged()
                .collect { cookie ->
                    try {
                        val changed = YouTube.cookie != cookie
                        YouTube.cookie = cookie
                        if (changed) {
                            withContext(Dispatchers.Main) {
                                MusicVideoEngine.onSessionChanged()
                            }
                        }
                    } catch (e: Exception) {
                        Timber.e("Could not parse cookie. Clearing existing cookie. %s", e.message)
                        forgetAccount(this@App)
                    }
                }
        }
    }

    override fun newImageLoader(): ImageLoader {
        val cacheSize = dataStore[MaxImageCacheSizeKey]
        val imageDispatcher = Dispatcher().apply {
            maxRequests = 64
            maxRequestsPerHost = 24
        }
        val ytimgFallbackOrder = listOf("maxresdefault.jpg", "sddefault.jpg", "hqdefault.jpg", "mqdefault.jpg")
        val ytimgRegex = Regex(
            """^(https?://i\d*\.ytimg\.com/vi/)([^/]+)/(maxresdefault\.jpg|sddefault\.jpg|hqdefault\.jpg|mqdefault\.jpg)(\?.*)?$""",
            RegexOption.IGNORE_CASE,
        )
        val imageHttpClient = OkHttpClient.Builder()
            .dispatcher(imageDispatcher)
            .connectionPool(ConnectionPool(16, 5, TimeUnit.MINUTES))
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .proxy(YouTube.proxy)
            .apply {
                YouTube.proxyAuth?.let { auth ->
                    proxyAuthenticator { _, response ->
                        response.request.newBuilder()
                            .header("Proxy-Authorization", auth)
                            .build()
                    }
                }
            }
            .addInterceptor { chain ->
                val request = chain.request()
                val response = chain.proceed(request)
                if (response.isSuccessful) return@addInterceptor response

                val match = ytimgRegex.find(request.url.toString())
                if (match == null || (response.code != 404 && response.code != 410)) {
                    return@addInterceptor response
                }

                val prefix = match.groupValues[1]
                val videoId = match.groupValues[2]
                val startIdx = ytimgFallbackOrder.indexOf(match.groupValues[3].lowercase())
                if (startIdx == -1 || startIdx >= ytimgFallbackOrder.lastIndex) {
                    return@addInterceptor response
                }

                response.close()
                var lastFailure: okhttp3.Response? = null
                for (idx in (startIdx + 1) until ytimgFallbackOrder.size) {
                    lastFailure?.close()
                    val candidateUrl = "$prefix$videoId/${ytimgFallbackOrder[idx]}"
                    val candidateResponse = chain.proceed(request.newBuilder().url(candidateUrl).build())
                    if (candidateResponse.isSuccessful) return@addInterceptor candidateResponse
                    lastFailure = candidateResponse
                }
                lastFailure ?: chain.proceed(request)
            }
            .build()

        val builder = ImageLoader.Builder(this)
            .okHttpClient(imageHttpClient)
            .crossfade(120)
            .respectCacheHeaders(false)
            .allowHardware(Build.VERSION.SDK_INT >= Build.VERSION_CODES.P)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .components {
                add(com.cgens67.avidtune.local.LocalMediaArtworkFetcher.Factory(this@App))
                if (Build.VERSION.SDK_INT >= 28) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }

        if (cacheSize == 0) {
            return builder
                .diskCachePolicy(CachePolicy.DISABLED)
                .build()
        }

        return builder
            .diskCache(
                DiskCache.Builder()
                    .directory(cacheDir.resolve("coil"))
                    .maxSizeBytes(
                        when {
                            cacheSize == null -> 512L * 1024L * 1024L
                            cacheSize < 0 -> 2048L * 1024L * 1024L
                            else -> cacheSize.toLong() * 1024L * 1024L
                        }
                    )
                    .build()
            )
            .build()
    }

    companion object {
        lateinit var instance: App
            private set

        fun forgetAccount(context: Context) {
            runBlocking {
                context.dataStore.edit { settings ->
                    settings.remove(InnerTubeCookieKey)
                    settings.remove(VisitorDataKey)
                    settings.remove(DataSyncIdKey)
                    settings.remove(AccountNameKey)
                    settings.remove(AccountEmailKey)
                    settings.remove(AccountChannelHandleKey)
                }
            }
        }
    }
}