# TV Performance and Ad Protection Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Deliver a responsive Android TV WebView launcher with user-controlled performance and generic ad/popup protection, clearer remote focus, adaptive pointer movement, emulator evidence, and a private GitHub repository.

**Architecture:** Persist two browser settings in SharedPreferences. Keep request filtering in pure host/policy classes called from `shouldInterceptRequest`, keep popup and lifecycle behavior in `MainActivity`, and keep pointer sizing/movement in testable helpers. Use a compact domain-suffix set rather than a large EasyList engine to protect low-memory TVs.

**Tech Stack:** Kotlin, Android WebView APIs, JUnit 4, Robolectric, Gradle 8.10.2, Android SDK 35, Android TV API 34 x86 emulator, ADB, Git, GitHub CLI.

---

## File Structure

- Create `app/src/main/java/com/local/tvweblauncher/BrowserPreferences.kt`: persisted performance/ad-protection switches.
- Create `app/src/main/java/com/local/tvweblauncher/HostBlocker.kt`: exact and dot-boundary domain matching.
- Create `app/src/main/java/com/local/tvweblauncher/WebRequestPolicy.kt`: main-frame-safe request decision.
- Create `app/src/main/java/com/local/tvweblauncher/PointerMovement.kt`: viewport-relative pointer movement.
- Modify `app/src/main/java/com/local/tvweblauncher/MainActivity.kt`: switches, WebView settings, request interception, popup rejection, pause/resume, hardware layer, repeat-key handling.
- Modify `app/src/main/java/com/local/tvweblauncher/RemotePointerInput.kt`: repeat-aware movement actions.
- Modify `app/src/main/java/com/local/tvweblauncher/RemotePointerOverlay.kt`: high-contrast 56dp target.
- Modify `app/src/main/AndroidManifest.xml`: explicit hardware acceleration.
- Modify `app/build.gradle.kts`: version `0.4.0` / code `4`.
- Create matching unit tests under `app/src/test/java/com/local/tvweblauncher/`.
- Modify `README.md`: controls, protection scope, limitations, and attribution.

### Task 0: Baseline and Private Repository

**Files:**
- Verify `.gitignore`
- Preserve `outputs/tv-web-launcher-android-tv-webview-landscape-debug.apk`

- [ ] **Step 1: Preserve the old APK for comparison**

```powershell
New-Item -ItemType Directory -Force work\test-artifacts | Out-Null
Copy-Item outputs\tv-web-launcher-android-tv-webview-landscape-debug.apk work\test-artifacts\tv-web-launcher-0.3.0.apk
```

Expected: the old APK remains available after the output file is replaced.

- [ ] **Step 2: Verify ignored local/build files**

`.gitignore` must contain:

```gitignore
.gradle/
.kotlin/
local.properties
app/build/
*.iml
```

- [ ] **Step 3: Initialize local history and push the baseline privately**

```powershell
git init -b main
git add .
git commit -m "chore: import TV web launcher"
gh repo create Jeffry-Loo/tv-web-launcher --private --source . --remote origin --push
git switch -c agent/tv-performance-ad-protection
```

Expected: `origin` is `https://github.com/Jeffry-Loo/tv-web-launcher.git`, the remote is private, and work continues on `agent/tv-performance-ad-protection`.

### Task 1: Persisted Browser Preferences

**Files:**
- Create `app/src/test/java/com/local/tvweblauncher/BrowserPreferencesTest.kt`
- Create `app/src/main/java/com/local/tvweblauncher/BrowserPreferences.kt`
- Modify `app/src/main/java/com/local/tvweblauncher/MainActivity.kt`

- [ ] **Step 1: Write failing preference tests**

```kotlin
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BrowserPreferencesTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Before fun clear() {
        context.getSharedPreferences("browser_preferences", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test fun defaultsBothProtectionsOn() {
        val preferences = BrowserPreferences(context)
        assertTrue(preferences.performanceMode)
        assertTrue(preferences.adProtection)
    }

    @Test fun persistsChangedValues() {
        val preferences = BrowserPreferences(context)
        preferences.performanceMode = false
        preferences.adProtection = false
        val reloaded = BrowserPreferences(context)
        assertFalse(reloaded.performanceMode)
        assertFalse(reloaded.adProtection)
    }
}
```

- [ ] **Step 2: Run focused tests and verify RED**

```powershell
$env:JAVA_HOME='C:\Program Files\Android\Android Studio\jbr'
& '..\tools\gradle-8.10.2\bin\gradle.bat' --no-daemon --max-workers=1 --console=plain testDebugUnitTest --tests com.local.tvweblauncher.BrowserPreferencesTest
```

Expected: compile failure because `BrowserPreferences` does not exist.

- [ ] **Step 3: Implement preferences**

```kotlin
class BrowserPreferences(context: Context) {
    private val values = context.getSharedPreferences("browser_preferences", Context.MODE_PRIVATE)

    var performanceMode: Boolean
        get() = values.getBoolean("performance_mode", true)
        set(value) { values.edit().putBoolean("performance_mode", value).apply() }

    var adProtection: Boolean
        get() = values.getBoolean("ad_protection", true)
        set(value) { values.edit().putBoolean("ad_protection", value).apply() }
}
```

- [ ] **Step 4: Add two D-pad-focusable switches to `showHome`**

Use `Switch` controls, save immediately from `setOnCheckedChangeListener`, and apply the same focus background as launcher buttons. Labels are `性能模式` and `广告与弹窗保护`.

- [ ] **Step 5: Run focused tests and commit**

```powershell
& '..\tools\gradle-8.10.2\bin\gradle.bat' --no-daemon --max-workers=1 --console=plain testDebugUnitTest --tests com.local.tvweblauncher.BrowserPreferencesTest
git add app/src/main/java/com/local/tvweblauncher/BrowserPreferences.kt app/src/main/java/com/local/tvweblauncher/MainActivity.kt app/src/test/java/com/local/tvweblauncher/BrowserPreferencesTest.kt
git commit -m "feat: add TV browser protection settings"
```

Expected: tests pass and the commit contains only preference/UI work.

### Task 2: Generic Host and Request Blocking

**Files:**
- Create `app/src/test/java/com/local/tvweblauncher/HostBlockerTest.kt`
- Create `app/src/test/java/com/local/tvweblauncher/WebRequestPolicyTest.kt`
- Create `app/src/main/java/com/local/tvweblauncher/HostBlocker.kt`
- Create `app/src/main/java/com/local/tvweblauncher/WebRequestPolicy.kt`

- [ ] **Step 1: Write failing host tests**

```kotlin
class HostBlockerTest {
    private val blocker = HostBlocker(setOf("doubleclick.net", "cpro.baidu.com"))

    @Test fun blocksExactAndSubdomainHosts() {
        assertTrue(blocker.blocks("doubleclick.net"))
        assertTrue(blocker.blocks("pagead.doubleclick.net"))
    }

    @Test fun doesNotBlockSuffixWithoutDotBoundary() {
        assertFalse(blocker.blocks("notdoubleclick.net"))
        assertFalse(blocker.blocks("example.com"))
    }
}
```

- [ ] **Step 2: Write failing request-policy tests**

```kotlin
class WebRequestPolicyTest {
    private val policy = WebRequestPolicy(HostBlocker(setOf("doubleclick.net")))

    @Test fun neverBlocksMainFrame() {
        assertFalse(policy.shouldBlock("https://doubleclick.net/page", true, true))
    }

    @Test fun blocksOnlyEnabledHttpSubresources() {
        assertTrue(policy.shouldBlock("https://ads.doubleclick.net/file.js", false, true))
        assertFalse(policy.shouldBlock("https://ads.doubleclick.net/file.js", false, false))
        assertFalse(policy.shouldBlock("data:text/plain,test", false, true))
    }
}
```

- [ ] **Step 3: Run tests and verify RED**

Run both test classes. Expected: compile failure for the two missing production classes.

- [ ] **Step 4: Implement exact dot-boundary matching**

```kotlin
class HostBlocker(private val blockedDomains: Set<String> = DEFAULT_BLOCKED_DOMAINS) {
    fun blocks(rawHost: String?): Boolean {
        var host = rawHost?.trim()?.trimEnd('.')?.lowercase().orEmpty()
        while (host.isNotEmpty()) {
            if (host in blockedDomains) return true
            val dot = host.indexOf('.')
            if (dot < 0) return false
            host = host.substring(dot + 1)
        }
        return false
    }
}
```

The default set contains common global and Chinese ad/tracker networks, including DoubleClick, Google Syndication/Ad Services, AppNexus, Criteo, Taboola, Outbrain, Rubicon, PubMatic, OpenX, Moat, Quantcast, Amazon Ads, Baidu CPro/Pos, Tanx, GDT, Youdao Union, CNZZ, and Umeng. Do not include any content-site domain.

- [ ] **Step 5: Implement pure request policy**

```kotlin
class WebRequestPolicy(private val blocker: HostBlocker = HostBlocker()) {
    fun shouldBlock(url: String, isForMainFrame: Boolean, enabled: Boolean): Boolean {
        if (!enabled || isForMainFrame) return false
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false
        if (uri.scheme != "http" && uri.scheme != "https") return false
        return blocker.blocks(uri.host)
    }
}
```

- [ ] **Step 6: Run tests and commit**

Expected: both focused test classes pass.

```powershell
git add app/src/main/java/com/local/tvweblauncher/HostBlocker.kt app/src/main/java/com/local/tvweblauncher/WebRequestPolicy.kt app/src/test/java/com/local/tvweblauncher/HostBlockerTest.kt app/src/test/java/com/local/tvweblauncher/WebRequestPolicyTest.kt
git commit -m "feat: block common ad and tracker subresources"
```

### Task 3: WebView Performance, Popup, and Lifecycle Integration

**Files:**
- Modify `app/src/main/java/com/local/tvweblauncher/MainActivity.kt`
- Modify `app/src/main/AndroidManifest.xml`

- [ ] **Step 1: Add an empty blocked response and interception**

```kotlin
override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
    return if (requestPolicy.shouldBlock(
            url = request.url.toString(),
            isForMainFrame = request.isForMainFrame,
            enabled = browserPreferences.adProtection,
        )) {
        WebResourceResponse("text/plain", "UTF-8", 204, "No Content", emptyMap(), ByteArrayInputStream(ByteArray(0)))
    } else {
        null
    }
}
```

- [ ] **Step 2: Apply performance and popup settings**

```kotlin
mediaPlaybackRequiresUserGesture = browserPreferences.performanceMode
javaScriptCanOpenWindowsAutomatically = false
setSupportMultipleWindows(browserPreferences.adProtection)
```

Set `createdWebView.setLayerType(View.LAYER_TYPE_HARDWARE, null)`. Use a `WebChromeClient` whose `onCreateWindow` returns `false` while protection is enabled.

- [ ] **Step 3: Pause and resume background WebView work**

```kotlin
override fun onPause() {
    if (browserPreferences.performanceMode) {
        webView?.onPause()
        webView?.pauseTimers()
    }
    super.onPause()
}

override fun onResume() {
    super.onResume()
    if (browserPreferences.performanceMode) {
        webView?.resumeTimers()
        webView?.onResume()
    }
}
```

- [ ] **Step 4: Explicitly enable hardware acceleration**

Add `android:hardwareAccelerated="true"` to `<application>`.

- [ ] **Step 5: Run all unit tests and commit**

```powershell
& '..\tools\gradle-8.10.2\bin\gradle.bat' --no-daemon --max-workers=1 --console=plain testDebugUnitTest
git add app/src/main/java/com/local/tvweblauncher/MainActivity.kt app/src/main/AndroidManifest.xml
git commit -m "fix: reduce WebView load on Android TV"
```

Expected: all tests pass and Kotlin compilation succeeds.

### Task 4: High-Contrast Focus and Adaptive Pointer

**Files:**
- Create `app/src/test/java/com/local/tvweblauncher/PointerMovementTest.kt`
- Create `app/src/main/java/com/local/tvweblauncher/PointerMovement.kt`
- Modify `app/src/test/java/com/local/tvweblauncher/RemotePointerInputTest.kt`
- Modify `app/src/main/java/com/local/tvweblauncher/RemotePointerInput.kt`
- Modify `app/src/main/java/com/local/tvweblauncher/RemotePointerOverlay.kt`
- Modify `app/src/main/java/com/local/tvweblauncher/MainActivity.kt`

- [ ] **Step 1: Write failing movement tests**

```kotlin
class PointerMovementTest {
    @Test fun scalesAcrossTvViewports() {
        assertEquals(56f, PointerMovement.horizontalStep(1280, 56f))
        assertEquals(76.8f, PointerMovement.horizontalStep(1920, 56f), 0.01f)
        assertEquals(153.6f, PointerMovement.horizontalStep(3840, 56f), 0.01f)
    }

    @Test fun verticalStepUsesViewportHeight() {
        assertEquals(75.6f, PointerMovement.verticalStep(1080, 56f), 0.01f)
    }
}
```

- [ ] **Step 2: Add repeat-key tests**

`RemotePointerInput.actionFor` gains `repeatCount`. Direction keys return `Move` for repeats; Confirm and Back return actions only when `repeatCount == 0`.

- [ ] **Step 3: Run focused tests and verify RED**

Expected: missing `PointerMovement` and incompatible `actionFor` signature.

- [ ] **Step 4: Implement adaptive steps and repeat handling**

```kotlin
object PointerMovement {
    fun horizontalStep(width: Int, minimum: Float): Float = maxOf(minimum, width * 0.04f)
    fun verticalStep(height: Int, minimum: Float): Float = maxOf(minimum, height * 0.07f)
}
```

Use these values in `MainActivity.movePointer` and pass `event.repeatCount` to `RemotePointerInput.actionFor`.

- [ ] **Step 5: Redraw pointer and launcher focus**

Increase cursor to 56dp. Draw a 7dp black outer ring, 3dp yellow inner ring, and 4dp white center dot. Focused launcher controls use a dark fill and 4dp yellow stroke; pressed controls use the same outline with a lighter fill. Do not animate.

- [ ] **Step 6: Run all tests and commit**

```powershell
& '..\tools\gradle-8.10.2\bin\gradle.bat' --no-daemon --max-workers=1 --console=plain testDebugUnitTest
git add app/src/main/java/com/local/tvweblauncher/PointerMovement.kt app/src/main/java/com/local/tvweblauncher/RemotePointerInput.kt app/src/main/java/com/local/tvweblauncher/RemotePointerOverlay.kt app/src/main/java/com/local/tvweblauncher/MainActivity.kt app/src/test/java/com/local/tvweblauncher/PointerMovementTest.kt app/src/test/java/com/local/tvweblauncher/RemotePointerInputTest.kt
git commit -m "fix: improve TV focus and pointer scaling"
```

### Task 5: Version, Documentation, and APK

**Files:**
- Modify `app/build.gradle.kts`
- Modify `README.md`
- Output `outputs/tv-web-launcher-android-tv-webview-landscape-debug.apk`

- [ ] **Step 1: Set version `0.4.0` / code `4` and document controls**

README must state the two switches default on, the compact filter is not complete, main pages are never blocked, and no reward/member bypass exists.

- [ ] **Step 2: Build and copy APK**

```powershell
$env:JAVA_HOME='C:\Program Files\Android\Android Studio\jbr'
& '..\tools\gradle-8.10.2\bin\gradle.bat' --no-daemon --max-workers=1 --console=plain testDebugUnitTest assembleDebug
Copy-Item app\build\outputs\apk\debug\app-debug.apk ..\..\outputs\tv-web-launcher-android-tv-webview-landscape-debug.apk -Force
```

- [ ] **Step 3: Verify package**

Run `apksigner verify --verbose`, `zipalign -c -p 4`, and `aapt dump badging`. Expected: v1/v2 signatures true, alignment exit 0, package `com.local.tvweblauncher`, version `0.4.0`, and leanback activity present.

- [ ] **Step 4: Commit**

```powershell
git add app/build.gradle.kts README.md
git commit -m "docs: prepare TV launcher 0.4.0"
```

### Task 6: Android TV Emulator Verification

**Files:**
- Create local AVD outside the repository
- Save screenshots and measurements under `work/test-artifacts/`

- [ ] **Step 1: Install emulator and API 34 Android TV x86 image**

```powershell
$env:JAVA_HOME='C:\Program Files\Android\Android Studio\jbr'
& '..\tools\android-sdk\cmdline-tools\latest\bin\sdkmanager.bat' 'emulator' 'system-images;android-34;android-tv;x86'
```

- [ ] **Step 2: Create low-resource TV AVD**

Use `avdmanager create avd --name Codex_TV_API34 --package "system-images;android-34;android-tv;x86" --device "tv_1080p"`, then set `hw.cpu.ncore=2` and `hw.ramSize=1536` in its config.

- [ ] **Step 3: Boot and install old build**

Start the emulator hidden with `-no-snapshot -no-boot-anim -gpu auto`. Wait for `sys.boot_completed=1`, install `work/test-artifacts/tv-web-launcher-0.3.0.apk`, load the same user-entered test URL, and record `dumpsys meminfo`, `top`, and `dumpsys gfxinfo`.

- [ ] **Step 4: Install and verify new build at 720p and 1080p**

Use `adb shell wm size 1280x720`, then `1920x1080`. For each size: launch, screenshot, send D-pad key events, long-press Confirm, hold a direction key, click, press Back, and verify the app remains foreground without crashes.

- [ ] **Step 5: Verify popup protection and resource filtering**

Use a local neutral test page with one `window.open`, one `target=_blank` link, one request to a domain present in the compact blocklist, and one allowed same-page resource. Confirm no second WebView/window appears, the blocked request has no response body, and the allowed resource loads.

- [ ] **Step 6: Compare evidence**

Record old/new PSS, CPU snapshot, frame stats, and screenshots in `work/test-artifacts/tv-verification-summary.md`. The new build must not regress memory/CPU in the same AVD scenario and must visibly improve focus/pointer contrast.

### Task 7: Publish to Private GitHub Repository

**Files:**
- Push source branch and upload release APK

- [ ] **Step 1: Run final verification and inspect scope**

```powershell
git status -sb
git diff main...HEAD --stat
```

Confirm no SDK, AVD, `local.properties`, build directory, downloaded page, or user URL is tracked.

- [ ] **Step 2: Push branch and create draft PR**

```powershell
git push -u origin agent/tv-performance-ad-protection
gh pr create --draft --base main --head agent/tv-performance-ad-protection --title "Improve Android TV performance and ad protection" --body-file .github-pr-body.md
```

The PR body includes root cause, implementation, user impact, automated tests, emulator evidence, and known filter limitations.

- [ ] **Step 3: Attach APK to a private GitHub prerelease**

```powershell
gh release create v0.4.0-tv-preview ..\..\outputs\tv-web-launcher-android-tv-webview-landscape-debug.apk --prerelease --title "TV Web Launcher 0.4.0 preview" --notes "Private Android TV preview with performance mode, popup protection, compact ad-domain filtering, and improved remote focus."
```

Expected: private repository, draft PR, and downloadable APK release owned by `Jeffry-Loo`.

## Self-Review

- Spec coverage: Tasks 1-4 cover settings, filtering, popups, lifecycle, hardware acceleration, focus, adaptive pointer, and key repeats. Tasks 5-7 cover APK, simulation evidence, and private GitHub delivery.
- Placeholder scan: the plan contains no deferred implementation markers.
- Type consistency: `BrowserPreferences`, `HostBlocker`, `WebRequestPolicy`, and `PointerMovement` names and signatures are consistent across tests and integration steps.
- Scope: main-frame navigation and access-control behavior remain untouched; only generic subresource and popup protection is added.
