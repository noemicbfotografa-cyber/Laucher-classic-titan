# Titan Launcher

Titan Launcher is a square-screen Android home screen for BlackBerry Classic, styled with the supplied Titan 2 Elite wallpaper and Android 17 icons. It shows only the installed Phone, Messages, Camera, and Chrome apps, with search and touch navigation. It matches the supplied working APKs with minimum API 17, target API 27, DEX 035, and legacy v1-only signing for BlackBerry's Android Runtime.

## Build

Open the project in Android Studio, or build it with Gradle after installing Android SDK platform 35:

```sh
gradle assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. GitHub Actions also builds the APK on pushes to `main` and uploads it as a workflow artifact.

## Use

On an Android phone, install the APK and choose **Titan Launcher** when asked which home app to use. On a BlackBerry Classic, sideload the APK through a BlackBerry 10-compatible Android app installer. BlackBerry 10 may show it as an app rather than replacing the system home screen.
