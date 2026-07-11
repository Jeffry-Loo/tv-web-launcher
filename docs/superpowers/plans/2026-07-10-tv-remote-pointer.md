# TV Remote Pointer Mode Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Give the Android TV WebView launcher a remote-controlled pointer that can tap ordinary webpage controls without website-specific code.

**Architecture:** A small pure Kotlin state object owns pointer visibility and clamped coordinates. A view overlay renders the cursor above the existing WebView. `MainActivity` uses a long Confirm/OK press to enter pointer mode, sends D-pad movement to that state, and dispatches one Android touch down/up pair to the WebView when the user presses Confirm/OK in pointer mode.

**Tech Stack:** Kotlin, Android SDK `View`/`FrameLayout`/`MotionEvent`, JUnit 4, Robolectric, Gradle.

---

## File Structure

- Create: `app/src/main/java/com/local/tvweblauncher/RemotePointerState.kt` — immutable pointer visibility, centering, movement, and bounds logic with no Android view dependencies.
- Create: `app/src/main/java/com/local/tvweblauncher/RemotePointerOverlay.kt` — transparent view overlay that renders and positions the visible cursor and its brief hint.
- Create: `app/src/test/java/com/local/tvweblauncher/RemotePointerStateTest.kt` — unit tests for the pure pointer state transitions.
- Modify: `app/src/main/java/com/local/tvweblauncher/MainActivity.kt` — hold detection, D-pad routing, WebView touch dispatch, Back behavior, and overlay lifecycle.
- Modify: `README.md` — concise remote-control instructions.

### Task 1: Pointer State

**Files:**
- Create: `app/src/test/java/com/local/tvweblauncher/RemotePointerStateTest.kt`
- Create: `app/src/main/java/com/local/tvweblauncher/RemotePointerState.kt`

- [ ] **Step 1: Write the failing tests**

```kotlin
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
```

- [ ] **Step 2: Run the test to verify it fails**

Run:

```powershell
$env:JAVA_HOME='C:\Program Files\Android\Android Studio\jbr'
& 'C:\Users\User\Documents\Codex\2026-07-09\ban\work\tools\gradle-8.10.2\bin\gradle.bat' --no-daemon --max-workers=1 --console=plain testDebugUnitTest --tests com.local.tvweblauncher.RemotePointerStateTest
```

Expected: compilation fails because `RemotePointerState` does not exist.

- [ ] **Step 3: Implement the minimal immutable state object**

```kotlin
package com.local.tvweblauncher

data class RemotePointerState(
    val isActive: Boolean,
    val x: Float,
    val y: Float,
) {
    fun activate(width: Int, height: Int): RemotePointerState =
        copy(isActive = true, x = width / 2f, y = height / 2f)

    fun moveBy(deltaX: Float, deltaY: Float, width: Int, height: Int): RemotePointerState =
        if (!isActive) this else copy(
            x = (x + deltaX).coerceIn(0f, width.toFloat()),
            y = (y + deltaY).coerceIn(0f, height.toFloat()),
        )

    fun deactivate(): RemotePointerState = copy(isActive = false)

    companion object {
        fun inactive(): RemotePointerState = RemotePointerState(false, 0f, 0f)
        fun activeAt(x: Float, y: Float): RemotePointerState = RemotePointerState(true, x, y)
    }
}
```

- [ ] **Step 4: Run the focused test to verify it passes**

Run the command from Step 2. Expected: all three tests pass.

### Task 2: Cursor Overlay

**Files:**
- Create: `app/src/main/java/com/local/tvweblauncher/RemotePointerOverlay.kt`

- [ ] **Step 1: Implement a transparent, non-focusable overlay**

```kotlin
package com.local.tvweblauncher

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView

class RemotePointerOverlay(context: Context) : FrameLayout(context) {
    private val size = 32.dp()
    private val cursor = CursorView(context)
    private val hint = TextView(context).apply {
        text = "长按确认开启光标；方向键移动；确认点击；返回关闭"
        setTextColor(Color.WHITE)
        setBackgroundColor(Color.argb(210, 0, 0, 0))
        setPadding(16.dp(), 10.dp(), 16.dp(), 10.dp())
    }

    init {
        isFocusable = false
        isClickable = false
        visibility = View.GONE
        addView(cursor, LayoutParams(size, size))
        addView(hint, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply {
            bottomMargin = 32.dp()
        })
    }

    fun showPointer(x: Float, y: Float) {
        visibility = View.VISIBLE
        movePointer(x, y)
        hint.visibility = View.VISIBLE
        hint.removeCallbacks(hideHint)
        hint.postDelayed(hideHint, 2400L)
    }

    fun movePointer(x: Float, y: Float) {
        cursor.translationX = x - size / 2f
        cursor.translationY = y - size / 2f
    }

    fun hidePointer() {
        hint.removeCallbacks(hideHint)
        visibility = View.GONE
    }

    private val hideHint = Runnable { hint.visibility = View.GONE }

    private fun Int.dp(): Int = (this * resources.displayMetrics.density).toInt()

    private class CursorView(context: Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(250, 204, 21)
            strokeWidth = 3f * resources.displayMetrics.density
            style = Paint.Style.STROKE
        }

        override fun onDraw(canvas: Canvas) {
            val centerX = width / 2f
            val centerY = height / 2f
            canvas.drawCircle(centerX, centerY, width.coerceAtMost(height) / 2f - paint.strokeWidth, paint)
            canvas.drawLine(0f, centerY, width.toFloat(), centerY, paint)
            canvas.drawLine(centerX, 0f, centerX, height.toFloat(), paint)
        }
    }
}
```

The overlay is added after the WebView in the existing `FrameLayout`, so it draws above the page but never receives focus or click events. Its coordinates are therefore identical to the WebView coordinates used for touch dispatch.

- [ ] **Step 2: Verify Android compilation**

Run:

```powershell
$env:JAVA_HOME='C:\Program Files\Android\Android Studio\jbr'
& 'C:\Users\User\Documents\Codex\2026-07-09\ban\work\tools\gradle-8.10.2\bin\gradle.bat' --no-daemon --max-workers=1 --console=plain compileDebugKotlin
```

Expected: `BUILD SUCCESSFUL`.

### Task 3: MainActivity Remote Routing

**Files:**
- Modify: `app/src/main/java/com/local/tvweblauncher/MainActivity.kt`

- [ ] **Step 1: Add pointer lifecycle fields**

Add a `RemotePointerState`, a nullable `RemotePointerOverlay`, a fixed movement step, a delayed long-press runnable, and an `okHoldActivated` flag. Clear all of these when `destroyBrowser()` runs.

- [ ] **Step 2: Add generic input behavior**

Implement these exact rules:

```kotlin
// Inactive pointer: first Confirm/OK key down starts a 700 ms timer and lets normal WebView key handling continue.
// Timer fired: activate pointer centered in the visible WebView and consume the matching key up event.
// Active pointer + D-pad: move cursor by one fixed step and consume the event.
// Active pointer + Confirm/OK: dispatch exactly one ACTION_DOWN and one ACTION_UP to the WebView at pointer coordinates.
// Active pointer + Back: hide pointer and consume Back.
// Inactive pointer + Back: preserve existing browser history/home behavior.
```

Create the tap with `MotionEvent.obtain`, call `webView.dispatchTouchEvent` for down and up, and always recycle both events. Do not inject JavaScript or inspect page elements.

- [ ] **Step 3: Run all unit tests**

Run:

```powershell
$env:JAVA_HOME='C:\Program Files\Android\Android Studio\jbr'
& 'C:\Users\User\Documents\Codex\2026-07-09\ban\work\tools\gradle-8.10.2\bin\gradle.bat' --no-daemon --max-workers=1 --console=plain testDebugUnitTest
```

Expected: all existing tests and `RemotePointerStateTest` pass.

### Task 4: Documentation and Delivery Verification

**Files:**
- Modify: `README.md`
- Output: `C:\Users\User\Documents\Codex\2026-07-09\ban\outputs\tv-web-launcher-android-tv-webview-landscape-debug.apk`

- [ ] **Step 1: Document the four remote actions**

Add a brief Chinese section with: long Confirm/OK to show the pointer, directional movement, short Confirm/OK to tap, and Back to close it.

- [ ] **Step 2: Build the debug APK**

Run:

```powershell
$env:JAVA_HOME='C:\Program Files\Android\Android Studio\jbr'
& 'C:\Users\User\Documents\Codex\2026-07-09\ban\work\tools\gradle-8.10.2\bin\gradle.bat' --no-daemon --max-workers=1 --console=plain testDebugUnitTest assembleDebug
```

Copy the resulting APK to the output path above.

- [ ] **Step 3: Verify the APK package**

Run:

```powershell
& 'C:\Users\User\Documents\Codex\2026-07-09\ban\work\tools\android-sdk\build-tools\35.0.0\apksigner.bat' verify --verbose 'C:\Users\User\Documents\Codex\2026-07-09\ban\outputs\tv-web-launcher-android-tv-webview-landscape-debug.apk'
& 'C:\Users\User\Documents\Codex\2026-07-09\ban\work\tools\android-sdk\build-tools\35.0.0\zipalign.exe' -c -p 4 'C:\Users\User\Documents\Codex\2026-07-09\ban\outputs\tv-web-launcher-android-tv-webview-landscape-debug.apk'
```

Expected: both commands exit with code 0.

- [ ] **Step 4: Device verification when ADB is connected**

Install the produced debug APK with `adb install -r`, open the launcher, long-press Confirm/OK to show the cursor, move it onto a visible webpage button, and press Confirm/OK once. Verify the overlay closes with Back before testing the normal browser Back flow.

## Self-Review

- Spec coverage: Tasks 1-3 cover activation, movement, tapping, Back behavior, bounds, overlay visibility, and preservation of ordinary navigation. Task 4 covers instructions, build, signing, alignment, and device verification.
- Placeholder scan: no `TODO`, `TBD`, or unspecified helper names remain.
- Type consistency: `RemotePointerState`, `RemotePointerOverlay`, and their method names are used consistently across all tasks.

## Repository Note

This project directory has no Git repository, so there is no safe commit step. The implementation will remain in the shared project folder and the deliverable will be the verified APK in `outputs`.
