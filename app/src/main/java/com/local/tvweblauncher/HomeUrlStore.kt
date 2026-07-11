package com.local.tvweblauncher

import android.content.Context

class HomeUrlStore(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun load(): String? {
        return preferences.getString(KEY_HOME_URL, null)?.takeIf { it.isNotBlank() }
    }

    fun save(url: String) {
        val normalized = UrlTools.normalize(url)
        if (normalized.isBlank()) {
            clear()
            return
        }
        preferences.edit().putString(KEY_HOME_URL, normalized).apply()
    }

    fun clear() {
        preferences.edit().remove(KEY_HOME_URL).apply()
    }

    companion object {
        private const val PREFERENCES_NAME = "home_url"
        private const val KEY_HOME_URL = "home_url"
    }
}
