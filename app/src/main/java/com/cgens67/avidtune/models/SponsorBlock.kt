package com.cgens67.avidtune.models

import androidx.annotation.StringRes
import com.cgens67.avidtune.R
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import timber.log.Timber

enum class SponsorBlockCategory(
    val apiKey: String,
    @StringRes val labelRes: Int,
    @StringRes val descRes: Int,
    val defaultEnabled: Boolean = true,
) {
    SPONSOR("sponsor", R.string.sb_cat_sponsor, R.string.sb_cat_sponsor_desc),
    MUSIC_OFFTOPIC("music_offtopic", R.string.sb_cat_music_offtopic, R.string.sb_cat_music_offtopic_desc),
    SELFPROMO("selfpromo", R.string.sb_cat_selfpromo, R.string.sb_cat_selfpromo_desc),
    INTRO("intro", R.string.sb_cat_intro, R.string.sb_cat_intro_desc),
    OUTRO("outro", R.string.sb_cat_outro, R.string.sb_cat_outro_desc),
    INTERACTION("interaction", R.string.sb_cat_interaction, R.string.sb_cat_interaction_desc),
    ;

    companion object {
        fun fromApiKey(key: String): SponsorBlockCategory? =
            entries.firstOrNull { it.apiKey == key }
    }
}

@Serializable
data class SponsorSegment(
    val segment: List<Float>,
    val category: String,
    val actionType: String = "skip"
)

object SponsorBlock {
    val ALL_CATEGORY_KEYS: Set<String> =
        SponsorBlockCategory.entries.mapTo(linkedSetOf()) { it.apiKey }

    val DEFAULT_ENABLED_CATEGORIES: Set<String> =
        SponsorBlockCategory.entries
            .filter { it.defaultEnabled }
            .mapTo(linkedSetOf()) { it.apiKey }

    fun parseEnabledCategories(raw: String?): Set<String> {
        if (raw == null) return DEFAULT_ENABLED_CATEGORIES
        if (raw.isBlank()) return emptySet()
        return raw.split(',')
            .map { it.trim() }
            .filter { it in ALL_CATEGORY_KEYS }
            .toCollection(linkedSetOf())
    }

    fun serializeEnabledCategories(categories: Set<String>): String =
        SponsorBlockCategory.entries
            .map { it.apiKey }
            .filter { it in categories }
            .joinToString(",")

    private val client = HttpClient(CIO) {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                coerceInputValues = true
            })
        }
        install(HttpTimeout) {
            connectTimeoutMillis = 5_000
            requestTimeoutMillis = 8_000
            socketTimeoutMillis = 8_000
        }
        expectSuccess = false
    }

    suspend fun getSkipSegments(
        videoId: String,
        categories: Set<String> = DEFAULT_ENABLED_CATEGORIES,
    ): List<SponsorSegment>? {
        val validCategories = categories.filter { it in ALL_CATEGORY_KEYS }
        if (validCategories.isEmpty()) return emptyList()
        val categoriesJson = validCategories.joinToString(
            prefix = "[",
            postfix = "]",
            separator = ",",
        ) { "\"$it\"" }
        return try {
            val response = client.get("https://sponsor.ajay.app/api/skipSegments") {
                parameter("videoID", videoId)
                parameter("categories", categoriesJson)
                parameter("actionTypes", """["skip","mute"]""")
                header("User-Agent", "AvidTune/1.0")
            }
            when {
                response.status.value in 200..299 -> response.body()
                response.status.value == 404 -> emptyList()
                else -> null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Failed to fetch SponsorBlock segments for $videoId")
            null
        }
    }
}
