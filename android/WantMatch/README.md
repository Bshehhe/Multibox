# WantMatch (Android)

WantMatch helps compare purchase options using product tournaments.

## Features

- Local product list with add, edit, and delete.
- Classic single-elimination tournament.
- Quick tournament with one round.
- Custom tournament with a chosen number of rounds.
- Randomized pairings in quick and custom modes.
- Automatic byes for odd participant counts.
- Saved tournament progress and decisions.
- Undo the most recent tournament choice.
- Results with a champion or multiple finalists.
- Match history and win/loss statistics.
- Import products from a JSON file.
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
