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
            RemotePointerInput.actionFor(
                KeyEvent.KEYCODE_DPAD_LEFT,
                isPointerActive = true,
                repeatCount = 0,
            ),
        )
        assertEquals(
            RemotePointerInput.Action.Move(0, 1),
            RemotePointerInput.actionFor(
                KeyEvent.KEYCODE_DPAD_DOWN,
                isPointerActive = true,
                repeatCount = 3,
            ),
        )
    }

    @Test
    fun activePointerMapsConfirmAndBackToPointerActions() {
        assertEquals(
            RemotePointerInput.Action.Tap,
            RemotePointerInput.actionFor(
                KeyEvent.KEYCODE_DPAD_CENTER,
                isPointerActive = true,
                repeatCount = 0,
            ),
        )
        assertEquals(
            RemotePointerInput.Action.Hide,
            RemotePointerInput.actionFor(
                KeyEvent.KEYCODE_BACK,
                isPointerActive = true,
                repeatCount = 0,
            ),
        )
    }

    @Test
    fun repeatedConfirmAndBackDoNotTriggerPointerActions() {
        assertNull(
            RemotePointerInput.actionFor(
                KeyEvent.KEYCODE_DPAD_CENTER,
                isPointerActive = true,
                repeatCount = 1,
            ),
        )
        assertNull(
            RemotePointerInput.actionFor(
                KeyEvent.KEYCODE_BACK,
                isPointerActive = true,
                repeatCount = 2,
            ),
        )
    }

    @Test
    fun inactivePointerDoesNotConsumeNormalWebKeys() {
        assertNull(
            RemotePointerInput.actionFor(
                KeyEvent.KEYCODE_DPAD_RIGHT,
                isPointerActive = false,
                repeatCount = 0,
            ),
        )
        assertNull(
            RemotePointerInput.actionFor(
                KeyEvent.KEYCODE_BACK,
                isPointerActive = false,
                repeatCount = 0,
            ),
        )
    }
}
