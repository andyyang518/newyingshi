package com.andyyang.newyingshi.data

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/** Persists config URL, selected site and local play history. No cloud, no telemetry. */
class ConfigStore(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("newyingshi_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    var configUrl: String
        get() = prefs.getString(KEY_CONFIG_URL, "") ?: ""
        set(value) = prefs.edit().putString(KEY_CONFIG_URL, value).apply()

    var selectedSiteKey: String
        get() = prefs.getString(KEY_SITE_KEY, "") ?: ""
        set(value) = prefs.edit().putString(KEY_SITE_KEY, value).apply()

    var playerKernel: String
        get() = prefs.getString(KEY_PLAYER_KERNEL, KERNEL_FSPLAYER) ?: KERNEL_FSPLAYER
        set(value) = prefs.edit().putString(KEY_PLAYER_KERNEL, value).apply()

    fun getHistory(): List<HistoryItem> {
        val json = prefs.getString(KEY_HISTORY, "[]") ?: "[]"
        return runCatching {
            gson.fromJson<List<HistoryItem>>(json, object : TypeToken<List<HistoryItem>>() {}.type)
        }.getOrDefault(emptyList())
    }

    fun addHistory(item: HistoryItem) {
        val current = getHistory().filterNot { it.vodId == item.vodId && it.siteKey == item.siteKey }
        val updated = listOf(item) + current
        prefs.edit().putString(KEY_HISTORY, gson.toJson(updated.take(MAX_HISTORY))).apply()
    }

    fun clearHistory() = prefs.edit().remove(KEY_HISTORY).apply()

    companion object {
        const val KERNEL_FSPLAYER = "fsplayer"
        const val KERNEL_MEDIA3 = "media3"
        private const val KEY_CONFIG_URL = "config_url"
        private const val KEY_SITE_KEY = "site_key"
        private const val KEY_PLAYER_KERNEL = "player_kernel"
        private const val KEY_HISTORY = "history"
        private const val MAX_HISTORY = 200
    }
}
