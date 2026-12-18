# Titan Launcher

Titan Launcher is a square-screen Android home screen for BlackBerry Classic, styled with the supplied Titan 2 Elite wallpaper. It prioritizes Phone, Messages, Camera, and Chrome when available, then shows every installed launchable app in pages. Search filters the full app list. Icons come from the installed apps instead of low-resolution mockup crops. It targets minimum API 17 and DEX 035, and signs with the legacy v1 scheme for BlackBerry's Android Runtime. Version 1.4 installs alongside the earlier debug-signed package so it does not conflict with its changing debug certificate.

## Build

Open the project in Android Studio, or build it with Gradle after installing Android SDK platform 35:

```sh
gradle assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. GitHub Actions also builds the APK on pushes to `main` and uploads it as a workflow artifact.

## Use

On an Android phone, install the APK and choose **Titan Launcher** when asked which home app to use. On a BlackBerry Classic, sideload the APK through a BlackBerry 10-compatible Android app installer. BlackBerry 10 may show it as an app rather than replacing the system home screen.
