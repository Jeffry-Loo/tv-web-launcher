package com.local.tvweblauncher

import android.content.Context

class BrowserPreferences(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    var performanceMode: Boolean
        get() = preferences.getBoolean(PERFORMANCE_MODE_KEY, true)
        set(value) {
            preferences.edit().putBoolean(PERFORMANCE_MODE_KEY, value).apply()
        }

    var adProtection: Boolean
        get() = preferences.getBoolean(AD_PROTECTION_KEY, true)
        set(value) {
            preferences.edit().putBoolean(AD_PROTECTION_KEY, value).apply()
        }

    private companion object {
        const val PREFERENCES_NAME = "browser_preferences"
        const val PERFORMANCE_MODE_KEY = "performance_mode"
        const val AD_PROTECTION_KEY = "ad_protection"
    }
}
