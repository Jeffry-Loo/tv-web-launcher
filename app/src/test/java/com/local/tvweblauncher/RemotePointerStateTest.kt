package com.local.tvweblauncher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RemotePointerStateTest {
    @Test
    fun activateCentersCursorInsideViewport() {
        val state = RemotePointerState.inactive().activate(width = 1920, height = 1080)

        assertTrue(state.isActive)
        assertEquals(960f, state.x)
        assertEquals(540f, state.y)
    }

    @Test
    fun moveClampsCursorToViewportBounds() {
        val state = RemotePointerState.activeAt(x = 10f, y = 10f)
            .moveBy(deltaX = -50f, deltaY = 5000f, width = 1920, height = 1080)

        assertEquals(0f, state.x)
        assertEquals(1080f, state.y)
    }

    @Test
    fun deactivateHidesPointerWithoutChangingItsLastPosition() {
        val state = RemotePointerState.activeAt(x = 400f, y = 300f).deactivate()

        assertFalse(state.isActive)
        assertEquals(400f, state.x)
        assertEquals(300f, state.y)
    }
}
