package com.example.data.repository

import android.content.Context
import org.json.JSONObject

class MarketplaceLocalPrefsStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadReadConversationTimestamps(userId: String): Map<String, Long> {
        val raw = prefs.getString(readConvKey(userId), null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val ts = obj.optLong(key, 0L)
                    if (key.isNotBlank() && ts > 0L) put(key, ts)
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun saveReadConversationTimestamps(userId: String, map: Map<String, Long>) {
        val obj = JSONObject().apply {
            map.forEach { (convId, ts) ->
                if (convId.isNotBlank() && ts > 0L) put(convId, ts)
            }
        }
        prefs.edit().putString(readConvKey(userId), obj.toString()).apply()
    }

    fun loadSavedBaselinePrices(userId: String): Map<String, Long> {
        val raw = prefs.getString(baselinePriceKey(userId), null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val price = obj.optLong(key, -1L)
                    if (key.isNotBlank() && price >= 0L) put(key, price)
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun saveSavedBaselinePrices(userId: String, map: Map<String, Long>) {
        val obj = JSONObject().apply {
            map.forEach { (listingId, price) ->
                if (listingId.isNotBlank() && price >= 0L) put(listingId, price)
            }
        }
        prefs.edit().putString(baselinePriceKey(userId), obj.toString()).apply()
    }

    fun loadReportedListings(userId: String): Map<String, String> {
        val raw = prefs.getString(reportedListingsKey(userId), null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val reason = obj.optString(key, "").trim()
                    if (key.isNotBlank() && reason.isNotBlank()) put(key, reason)
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun saveReportedListings(userId: String, map: Map<String, String>) {
        val obj = JSONObject().apply {
            map.forEach { (listingId, reason) ->
                if (listingId.isNotBlank() && reason.isNotBlank()) put(listingId, reason)
            }
        }
        prefs.edit().putString(reportedListingsKey(userId), obj.toString()).apply()
    }

    private fun readConvKey(userId: String): String =
        "conv_read_${userId.ifBlank { "default" }}"

    private fun baselinePriceKey(userId: String): String =
        "fav_baseline_prices_${userId.ifBlank { "default" }}"

    private fun reportedListingsKey(userId: String): String =
        "reported_listings_${userId.ifBlank { "default" }}"

    companion object {
        private const val PREFS_NAME = "marketplace_local_prefs"
    }
}
