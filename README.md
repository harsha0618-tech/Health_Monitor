# ForgeFit

ForgeFit is a personal Android fitness tracker for workout sessions, daily activity, and body measurements. Data is stored locally on the device with Room and SQLite. The app does not require an account or a network connection for its features.

## Features

- Home dashboard with today's workout focus and quick steps, water, and sleep check-ins
- Weekly workout split with per-exercise set, weight, rep, effort, and reps-in-reserve logging
- Workout progression hints based on logged reps and the exercise rep range
- Progress check-ins for weight, waist, biceps, and notes, with measurement history
- Editable profile details and steps, water, and sleep targets
- Room database migration that preserves existing profile and activity data when the former Diet section is removed

## Requirements

- Android Studio
- JDK 17 for Gradle
- Android SDK Platform 35
- An Android device or emulator running Android 8.0 (API 26) or newer

The Gradle wrapper uses Gradle 9.7.1. The first sync and build need access to the Google Maven and Maven Central repositories to download dependencies.

## Open and run

1. Open this folder in Android Studio.
2. Select JDK 17 under **Settings → Build, Execution, Deployment → Build Tools → Gradle → Gradle JDK**.
3. Let Gradle sync finish.
4. Select the `app` run configuration and an Android device or emulator, then click **Run**.

To build a debug APK from a terminal, run:

```powershell
.\gradlew.bat :app:assembleDebug
```

On macOS or Linux, run:

```sh
./gradlew :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Project layout

- `app/src/main/java/com/harshaforge/forgefit/MainActivity.kt` contains the Compose screens and navigation.
- `app/src/main/java/com/harshaforge/forgefit/ui/ForgeViewModel.kt` contains app state and workout actions.
- `app/src/main/java/com/harshaforge/forgefit/data/Models.kt` contains Room entities, database access, migration, and starter exercises.
- `app/src/main/AndroidManifest.xml` contains the Android application and launcher activity configuration.

## Data and privacy

App data is kept in the app's private on-device database. Android backup is disabled in the manifest. The app currently has no cloud sync or export feature.

## License

No license has been selected yet. All rights are reserved unless a license is added to this repository.
