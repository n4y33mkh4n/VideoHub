# VideoHub

VideoHub is a minimal Android wrapper for the official YouTube mobile website.

## App behavior

- Opens `https://m.youtube.com/` directly on launch.
- Uses one in-app Android WebView; no extra tabs, bookmarks dashboard, or recent-links screen.
- Keeps normal YouTube web navigation in the same WebView.
- Supports JavaScript, DOM storage, cookies, and YouTube video fullscreen.
- Android Back navigates through the current WebView history.
- Does not embed, download, or reimplement YouTube video streams.

## Background playback

The app does not bypass YouTube's account or subscription restrictions. YouTube may pause playback when the app is backgrounded or the screen is locked; background playback is not guaranteed and may require YouTube Premium. The WebView media setting only permits media playback without an additional app-level gesture; it does not unlock YouTube Premium functionality.

## Build

Requirements: JDK 17, Android SDK Platform 34, Android Build Tools 34.0.0, and Gradle 8.7.

```bash
gradle wrapper --gradle-version 8.7
./gradlew assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

A GitHub Actions workflow builds the debug APK and uploads it as an artifact on pushes and pull requests.
