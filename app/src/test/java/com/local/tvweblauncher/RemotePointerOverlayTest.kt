package com.local.tvweblauncher

import android.content.Context
import android.view.View
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RemotePointerOverlayTest {
    @Test
    fun showAndHideChangesOverlayVisibility() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val overlay = RemotePointerOverlay(context)

        overlay.showPointer(100f, 200f)
        assertEquals(View.VISIBLE, overlay.visibility)

        overlay.hidePointer()
        assertEquals(View.GONE, overlay.visibility)
    }
}
