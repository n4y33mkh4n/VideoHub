# VideoHub

VideoHub is a tiny Android launcher that opens the official YouTube mobile website directly in the installed Brave Browser.

## Runtime behavior

- Launch VideoHub and it opens `https://m.youtube.com/` in Brave.
- No in-app dashboard, WebView, bookmarks, history, player, or extra browser UI is included.
- Brave owns the YouTube tab, sign-in cookies, browser controls, media session, and background playback.
- Stable, Beta, and Nightly Brave package IDs are detected.
- If Brave is not installed, VideoHub opens its Play Store listing.

## Enable Brave background playback

In Brave for Android:

1. Open the Brave menu (⋮).
2. Open **Settings → Media**.
3. Turn on **Background play**.
4. Play a YouTube video, then switch apps or lock the screen to test.

The exact settings grouping can vary by Brave version. VideoHub cannot silently change another app's private settings.

Brave's official release notes describe improved YouTube picture-in-picture and background play in Brave Android 1.87 and later: https://brave.com/whats-new/android-youtube-improvements/

## Tab and toolbar behavior

VideoHub hands the YouTube URL to Brave using Android's external URL intent. Brave controls its own toolbar and tab behavior. Android does not expose a supported API for VideoHub to hide Brave's address bar, change Brave's private background-play setting, or guarantee reuse of a particular existing Brave tab.

## Build

Requirements: JDK 17, Android SDK Platform 34, and Gradle 8.7.

```bash
gradle wrapper --gradle-version 8.7
./gradlew assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.
