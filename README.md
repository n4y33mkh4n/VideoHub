# VideoHub

A Kotlin + Jetpack Compose Android app that stores bookmarks, recent links, and a configurable homepage locally with Preferences DataStore. Links are launched in Brave using Android Custom Tabs when a Brave package is installed; otherwise the app opens Brave's Play Store listing.

## Build

Requirements: JDK 17, Android SDK Platform 34, Android Build Tools compatible with AGP 8.5.2, and Gradle 8.7.

```bash
./gradlew assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## Wrapper binary note

The Gradle wrapper scripts and `gradle/wrapper/gradle-wrapper.properties` are included. The official binary `gradle/wrapper/gradle-wrapper.jar` is not included. On a machine with Gradle installed, run `gradle wrapper --gradle-version 8.7` from the project root to generate it, then run `./gradlew assembleDebug`.

## Scope and limitations

- Brave's internal settings, shields, search engine, and tab management remain controlled inside Brave.
- Hidden-tab behavior is not implemented.
- No WebView, accessibility service, overlay, or background service is included.
- URLs open through Custom Tabs; VideoHub does not control Brave's active tabs after launch.
