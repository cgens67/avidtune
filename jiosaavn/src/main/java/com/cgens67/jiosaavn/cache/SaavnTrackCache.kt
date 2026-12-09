package com.cgens67.jiosaavn.cache

import com.cgens67.jiosaavn.model.SaavnStreamResult
import com.cgens67.jiosaavn.model.SaavnStreamTier
import java.util.Locale

class SaavnTrackCache(
    private val maxEntries: Int = 160,
    private val ttlMillis: Long = 20L * 60L * 1000L,
) {
    private data class CachedEntry(
        val value: SaavnStreamResult,
        val expiresAtMillis: Long,
    )

    private val entries = object : LinkedHashMap<String, CachedEntry>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CachedEntry>?): Boolean {
            return size > maxEntries
        }
    }

    @Synchronized
    fun get(videoId: String?, title: String, primaryArtist: String?, tier: SaavnStreamTier): SaavnStreamResult? {
        val key = buildKey(videoId, title, primaryArtist, tier)
        val cached = entries[key] ?: return null
        if (cached.expiresAtMillis <= System.currentTimeMillis()) {
            entries.remove(key)
            return null
        }
        return cached.value
    }

    @Synchronized
    fun put(videoId: String?, title: String, primaryArtist: String?, tier: SaavnStreamTier, result: SaavnStreamResult) {
        val key = buildKey(videoId, title, primaryArtist, tier)
        entries[key] = CachedEntry(
            value = result,
            expiresAtMillis = System.currentTimeMillis() + ttlMillis,
        )
    }

    @Synchronized
    fun evict(videoId: String) {
        val vid = videoId.trim()
        if (vid.isEmpty()) return
        val prefix = "$vid|"
        entries.keys.filter { it.startsWith(prefix) }.forEach { entries.remove(it) }
    }

    @Synchronized
    fun clear() {
        entries.clear()
    }

    private fun buildKey(
        videoId: String?,
        title: String,
        primaryArtist: String?,
        tier: SaavnStreamTier,
    ): String {
        val vid = videoId?.trim().orEmpty()
        val normTitle = title.lowercase(Locale.ROOT).trim()
        val normArtist = primaryArtist.orEmpty().lowercase(Locale.ROOT).trim()
        return "$vid|${tier.name}|$normTitle|$normArtist"
    }
}
