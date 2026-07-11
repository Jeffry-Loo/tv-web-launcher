package com.local.tvweblauncher

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RemotePointerInputTest {
    @Test
    fun activePointerMapsDirectionKeysToMovement() {
        assertEquals(
            RemotePointerInput.Action.Move(-1, 0),
            RemotePointerInput.actionFor(KeyEvent.KEYCODE_DPAD_LEFT, isPointerActive = true),
        )
        assertEquals(
            RemotePointerInput.Action.Move(0, 1),
            RemotePointerInput.actionFor(KeyEvent.KEYCODE_DPAD_DOWN, isPointerActive = true),
        )
    }

    @Test
    fun activePointerMapsConfirmAndBackToPointerActions() {
        assertEquals(
            RemotePointerInput.Action.Tap,
            RemotePointerInput.actionFor(KeyEvent.KEYCODE_DPAD_CENTER, isPointerActive = true),
        )
        assertEquals(
            RemotePointerInput.Action.Hide,
            RemotePointerInput.actionFor(KeyEvent.KEYCODE_BACK, isPointerActive = true),
        )
    }

    @Test
    fun inactivePointerDoesNotConsumeNormalWebKeys() {
        assertNull(RemotePointerInput.actionFor(KeyEvent.KEYCODE_DPAD_RIGHT, isPointerActive = false))
        assertNull(RemotePointerInput.actionFor(KeyEvent.KEYCODE_BACK, isPointerActive = false))
    }
}
