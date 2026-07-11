package com.local.tvweblauncher

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BrowserPreferencesTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("browser_preferences", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun defaultsBothSettingsToTrue() {
        val preferences = BrowserPreferences(context)

        assertTrue(preferences.performanceMode)
        assertTrue(preferences.adProtection)
    }

    @Test
    fun persistsChangedValuesAfterReinstantiation() {
        BrowserPreferences(context).apply {
            performanceMode = false
            adProtection = false
        }

        val reloaded = BrowserPreferences(context)

        assertFalse(reloaded.performanceMode)
        assertFalse(reloaded.adProtection)
    }
}
