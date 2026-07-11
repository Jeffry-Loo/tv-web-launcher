package com.local.tvweblauncher

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HomeUrlStoreTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("home_url", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun returnsNullWhenNoHomeUrlIsSaved() {
        val store = HomeUrlStore(context)

        assertNull(store.load())
    }

    @Test
    fun savesAndLoadsNormalizedHomeUrl() {
        val store = HomeUrlStore(context)

        store.save("example.com")

        assertEquals("https://example.com", store.load())
    }

    @Test
    fun clearRemovesSavedHomeUrl() {
        val store = HomeUrlStore(context)
        store.save("https://example.com")

        store.clear()

        assertNull(store.load())
    }
}
