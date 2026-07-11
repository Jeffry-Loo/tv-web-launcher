# TV Performance and Ad Protection Design

## Goal

Keep the Android TV launcher responsive on resource-heavy webpages, reduce intrusive third-party ads and popups, and make remote-control focus and pointer states visible from normal TV viewing distance.

## Confirmed Problem

- The whole TV becomes slow only while the webpage is running and recovers immediately after the launcher closes.
- The current WebView explicitly allows media to autoplay without a user gesture.
- The current pointer uses a fixed 48-pixel movement step and a thin 32dp cursor, which do not scale well across 720p, 1080p, and 4K displays.
- The current project has no Android emulator or TV system image installed, so the previous APK was not simulation-tested.

## Product Behavior

The home screen adds two persisted, D-pad-focusable switches that default to enabled:

1. **Performance mode**: media requires a user action before playback; WebView work pauses while the Activity is in the background and resumes on return.
2. **Ad and popup protection**: blocks known third-party ad/tracker subresources and rejects requests to create additional WebView windows.

Turning protection off never changes the saved home URL or bookmarks. A user can return to the home screen, change either switch, and reopen the page.

The blocker does not alter main-frame navigation, inject JavaScript, inspect page elements, simulate completed ads, or bypass memberships/content access.

## Architecture

### BrowserPreferences

`BrowserPreferences` stores `performance_mode` and `ad_protection` in SharedPreferences. Both values default to `true`.

### HostBlocker

`HostBlocker` owns a small, reviewed set of common advertising and tracking domain suffixes. It accepts only parsed HTTP(S) hosts, performs exact or dot-boundary suffix matching, and never blocks the main-frame request.

The list stays intentionally compact to avoid loading a large EasyList/hosts database into a low-memory TV. This first version prioritizes common ad networks and popup infrastructure; it will not claim complete ad coverage.

### WebRequestPolicy

`WebRequestPolicy` receives the request URL, `isForMainFrame`, and the saved protection setting. A blocked subresource receives an empty HTTP 204 `WebResourceResponse`; all other requests return `null` and load normally.

`shouldInterceptRequest` does no UI work, matching Android's requirement that the callback may run off the UI thread.

### Popup Policy

The WebView explicitly disables automatic JavaScript windows, enables multiple-window callbacks, and rejects `WebChromeClient.onCreateWindow`. This prevents `window.open()` and `target=_blank` popups from replacing or covering the current TV page.

### Performance Lifecycle

- `mediaPlaybackRequiresUserGesture` follows the performance-mode setting.
- Hardware acceleration is explicitly enabled in the application manifest and on the WebView layer.
- `onPause` calls `WebView.onPause()` and `pauseTimers()`.
- `onResume` calls `resumeTimers()` and `WebView.onResume()`.
- Destroying the browser continues to stop loading and destroy the WebView.

### TV Focus and Pointer

- Launcher buttons and switches use a dark fill, 4dp yellow outline, and white text when focused.
- The pointer becomes a 56dp double-ring target: black outer stroke, yellow inner stroke, and white center dot.
- Movement step is calculated from the visible WebView dimensions with a 56dp minimum, rather than a fixed pixel count.
- D-pad repeat events continue moving the pointer while a direction key is held.
- No continuous animation is used, avoiding extra GPU load.

## Error Handling

- Main-page requests are never blocked by the ad filter.
- Invalid or hostless URLs are never blocked.
- Protection can be disabled from the home screen if a site breaks.
- The blocked-resource response contains no executable content.
- Renderer crashes continue to be treated as page failures; the Activity must not reuse a dead WebView.

## Verification

### Automated Tests

- Host matching: exact host, subdomain, dot-boundary false positives, malformed URL, and disabled protection.
- Request policy: main-frame requests always pass; blocked subresources return an empty response.
- Preferences: defaults enabled and persisted changes.
- Pointer movement: 720p, 1080p, and 4K step sizes and viewport bounds.
- Existing bookmark, home URL, error page, overlay, and input tests remain green.

### Android TV Simulation

Install Android Emulator plus an Android TV x86_64 API 34 system image. Create a 2-core, 1536MB TV AVD and run both 1280x720 and 1920x1080 landscape profiles.

For the old and new APKs, record:

- Application PSS from `dumpsys meminfo` after page load.
- Process CPU snapshot from `top`.
- Frame timing from `dumpsys gfxinfo`.
- Screenshots of launcher focus, pointer visibility, and webpage layout.
- ADB D-pad tests for hold-to-move, click, Back, and popup rejection.

The new build is accepted only if it builds and signs successfully, the automated tests pass, focus/pointer remain visible at both resolutions, no popup window is created, and the new build does not regress memory/CPU against the old build in the same AVD scenario.

## Out of Scope

- Website-specific filters or selectors.
- EasyList cosmetic filtering and removal of empty ad placeholders.
- Rewarded-ad completion spoofing, membership bypass, content unlock bypass, decryption, scraping, or source extraction.
- Guaranteeing that every advertisement from every site is blocked.

## References

- Android `WebSettings`: https://developer.android.com/reference/android/webkit/WebSettings
- Android `WebView`: https://developer.android.com/reference/android/webkit/WebView
- Android `WebViewClient`: https://developer.android.com/reference/android/webkit/WebViewClient
