# TV Web Launcher

Android TV / Google TV neutral web launcher.

This app is intentionally small:

- Enter a URL and open it in an in-app full-screen WebView.
- Save local bookmarks on the device.
- Reopen the saved home URL directly on next launch.
- Use a forced landscape layout for TV-style screens.
- Show a readable error page when the main page fails to load.

It does not include any built-in media, manga, novel, or video source. It does not scrape pages, parse streams, block ads, bypass memberships, export cookies, or bypass website protection.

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

## TV Remote Pointer

For webpages whose buttons cannot receive D-pad focus:

- Hold Confirm/OK for about one second to show the pointer.
- Use the D-pad to move the pointer.
- Press Confirm/OK to tap at the pointer position.
- Press Back once to hide the pointer and return to normal webpage navigation.

## Boundary

This is a neutral browser/bookmark launcher. The user controls what URLs they enter. The app does not contain source-specific logic, ad-skipping logic, decryption logic, or scraping logic.
