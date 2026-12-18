# VideoHub

VideoHub is a minimal Android launcher for the official YouTube mobile website. Tapping VideoHub opens `https://m.youtube.com/` in Brave using AndroidX Custom Tabs; VideoHub itself has no dashboard, WebView, URL input, bookmarks, or browser controls.

## Launch flow

`VideoHub → Custom Tab → Brave → m.youtube.com`

Brave renders YouTube and remains responsible for Shields, cookies, login, browser controls, and media playback.

## One-time Brave setup

- After installing, open Brave → Settings → Media → Background play (enable once).
- After installing, verify Brave Shields are on (Brave → Settings → Shields).

## Known limitations

- Brave's URL bar / toolbar cannot be fully removed. Custom Tabs requests minimal chrome: the title is hidden and the URL bar can hide on scroll; close/menu controls remain visible.
- Brave's internal settings cannot be controlled by this app.
- Brave's history / bookmarks cannot be read.
- No hidden tabs are created; Android blocks launching hidden browser tabs.
- A specific existing Brave tab cannot be guaranteed to be reused; Brave controls its own tab behavior.
- WebView was deliberately not used, because it would lose Brave's ad blocking and background play.
- minSdk 24 (Android 7.0+).
- Debug APK only (personal use); release signing is not included.

## Build

Requirements: JDK 17, Android SDK Platform 34, Android Build Tools 34.0.0, and Gradle 8.7.

```bash
gradle wrapper --gradle-version 8.7
./gradlew assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.
