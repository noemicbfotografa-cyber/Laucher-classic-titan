# Titan Launcher

Titan Launcher is a square-screen Android home screen for BlackBerry Classic, styled with the supplied Titan 2 Elite wallpaper. The activity is locked to portrait and rotates its content when the Android Runtime still reports landscape, keeping the dock horizontal at the bottom. A fixed dock contains only Phone, Messages, Camera, and Chrome, with crisp custom icons. The **Apps** button opens a paged app drawer, so browsing the rest of the installed apps does not require the keyboard. Tapping the search field requests the keyboard; search filters launcher activities and installed packages, normalizes accents, and displays results separately from the dock. App shortcuts launch their package's launcher intent first, then its explicit activity; dock shortcuts also fall back to Android's dial, messaging, camera, or browser actions. It targets minimum API 17 and DEX 035, and signs with the legacy v1 scheme for BlackBerry's Android Runtime. Version 1.9 installs alongside earlier debug-signed packages so it does not conflict with their changing debug certificates.

## Build

Open the project in Android Studio, or build it with Gradle after installing Android SDK platform 35:

```sh
gradle assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. GitHub Actions also builds the APK on pushes to `main` and uploads it as a workflow artifact.

## Use

On an Android phone, install the APK and choose **Titan Launcher** when asked which home app to use. On a BlackBerry Classic, sideload the APK through a BlackBerry 10-compatible Android app installer. BlackBerry 10 may show it as an app rather than replacing the system home screen.
