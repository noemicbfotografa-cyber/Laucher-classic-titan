# Titan Launcher

Titan Launcher is a square-screen Android home screen for BlackBerry Classic, styled with the supplied Titan 2 Elite wallpaper and Android 17 icons. It shows only the installed Phone, Messages, Camera, and Chrome apps, with search and touch navigation. Its Android API settings follow the supplied working Google Translate APK: minimum API 17 (Android 4.2), target API 27, and compile API 28.

## Build

Open the project in Android Studio, or build it with Gradle after installing Android SDK platform 35:

```sh
gradle assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. GitHub Actions also builds the APK on pushes to `main` and uploads it as a workflow artifact.

## Use

On an Android phone, install the APK and choose **Titan Launcher** when asked which home app to use. On a BlackBerry Classic, sideload the APK through a BlackBerry 10-compatible Android app installer. BlackBerry 10 may show it as an app rather than replacing the system home screen.
