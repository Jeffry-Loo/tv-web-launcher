package com.local.tvweblauncher

import android.view.KeyEvent

object RemotePointerInput {
    sealed interface Action {
        data class Move(val horizontal: Int, val vertical: Int) : Action

        data object Tap : Action

        data object Hide : Action
    }

    fun actionFor(keyCode: Int, isPointerActive: Boolean, repeatCount: Int): Action? {
        if (!isPointerActive) {
            return null
        }

        return when (keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT -> Action.Move(-1, 0)
            KeyEvent.KEYCODE_DPAD_RIGHT -> Action.Move(1, 0)
            KeyEvent.KEYCODE_DPAD_UP -> Action.Move(0, -1)
            KeyEvent.KEYCODE_DPAD_DOWN -> Action.Move(0, 1)
            KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_ENTER,
            -> Action.Tap.takeIf { repeatCount == 0 }
            KeyEvent.KEYCODE_BACK -> Action.Hide.takeIf { repeatCount == 0 }
            else -> null
        }
    }
}
