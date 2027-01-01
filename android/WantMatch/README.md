# WantMatch (Android)

WantMatch helps compare purchase options using single-elimination tournaments.

## Features

- Local product list with add, edit, and delete.
- Single-elimination tournament using every product in the list.
- Automatic byes when the number of products is not a power of two.
- Saved active tournament, bracket, decisions, and champion.
- Undo the most recent tournament choice.
- Match history and win/loss statistics.
- Light, dark, and system themes.
- Local persistence through SharedPreferences.
- No account or server required.

## Build

Requirements:
- JDK 21
- Android SDK
- Android SDK Platform 35

Build a debug APK:

    ./gradlew assembleDebug

Output:

    app/build/outputs/apk/debug/app-debug.apk

The Android SDK path belongs in local.properties, which is intentionally not tracked by Git.
