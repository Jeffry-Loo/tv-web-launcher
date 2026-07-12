# TV Web Launcher

Android TV / Google TV neutral web launcher.

This app is intentionally small:

- Enter a URL and open it in an in-app full-screen WebView.
- Save local bookmarks on the device.
- Reopen the saved home URL directly on next launch.
- Use a forced landscape layout for TV-style screens.
- Show a readable error page when the main page fails to load.
- Reduce background WebView work with an optional performance mode.
- Block common ad/tracker subresources and prevent separate popup windows.

It does not include any built-in media, manga, novel, or video source. It does not scrape pages, parse streams, bypass memberships or rewarded access, export cookies, or bypass website protection.

## Build

The project is a regular Android Gradle project. On this machine the local SDK is configured in `local.properties`.

```powershell
gradle --no-daemon --max-workers=1 --console=plain testDebugUnitTest assembleDebug
```

The debug APK is generated at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Install

With USB or network debugging enabled:

```powershell
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Launch activity:

```text
com.local.tvweblauncher/.MainActivity
```

## Behavior

- If no home URL is saved, the app opens the URL input screen.
- Pressing Open saves that URL as the home URL and opens it.
- A saved home URL opens automatically next time.
- Pressing Back inside a page goes back in WebView history when possible.
- Pressing Back with no WebView history returns to the input screen.
- Long-pressing a bookmark deletes it.
- Performance mode is enabled by default. It requires a user gesture for media playback and pauses WebView work while the app is in the background.
- Ad and tracker protection is enabled by default and can be changed from the home screen. Separate popup windows remain disabled for TV compatibility.

## TV Remote Pointer

For webpages whose buttons cannot receive D-pad focus:

- Hold Confirm/OK for about one second to show the pointer.
- Use the D-pad to move the pointer.
- Press Confirm/OK to tap at the pointer position.
- Press Back once to hide the pointer and return to normal webpage navigation.
- Hold a direction key to move continuously. Pointer movement scales for 720p, 1080p, and 4K screens.

## Protection Scope

- The compact built-in filter covers common ad and tracking domains. It is intentionally small for low-memory TV devices and is not a complete ad blocker.
- Only matching HTTP/HTTPS subresources are filtered. Main-page navigation is never blocked by the filter.
- The WebView never creates a separate popup window. User-triggered new-window links may open in the current page and remain reachable with the Back button.
- There is no rewarded-ad completion spoofing, membership bypass, content unlocking, site-specific script, decryption, or source extraction.

## Boundary

This is a neutral browser/bookmark launcher. The user controls what URLs they enter. The app does not contain source-specific logic, access-control bypasses, decryption logic, or scraping logic.
