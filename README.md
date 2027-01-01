# Task Manager +

An Android task manager built with Kotlin and Jetpack Compose. It shows a live system dashboard, lists recently used apps, and helps you force stop the ones you select.

## Features

- **System dashboard:** CPU, GPU, RAM and network graphs that refresh every 3 seconds, plus device and battery details
- **App list:** apps used recently, with their name, package name and a load bar
- **App details:** tap an app to see more about it and force stop it
- **Multi-select:** tick several apps and force stop them together
- **Optional automation:** an accessibility service that presses the "Force stop" and "OK" buttons for you
- **Dark interface:** glass-style cards and animated progress bars

## Real and simulated data

Android restricts access to many system statistics, so some values in this version are placeholders.

| Real | Simulated or fixed |
| --- | --- |
| RAM total, free and used | Overall CPU and per-core usage |
| Battery health | Per-app CPU percentage and priority |
| Chip model and number of cores | GPU name and usage |
| Recently used apps | Network speed |
| | Battery capacity (fixed at 4500 mAh) |

## Requirements

- Android 11 (API 30) or later
- A recent version of Android Studio that supports Android Gradle Plugin 9.4.1
- Android SDK 36

## Getting started

1. Clone the repository:

   ```bash
   git clone https://github.com/sathwikasurati/TaskManager.git
   ```

2. Open the `TaskManager` folder in Android Studio and let Gradle sync.
3. Connect a device or start an emulator, then press **Run**.

To build a debug APK from the command line, run `./gradlew assembleDebug` (`gradlew.bat assembleDebug` on Windows).

## Permissions

| Permission | Why it is used |
| --- | --- |
| Usage access | Needed to list recently used apps. The app asks for it on first launch. If the permission screen is still showing after you grant it, close and reopen the app. |
| Accessibility service (optional) | Presses the force stop buttons automatically. Without it, the app opens each app's settings page and you press **Force stop** yourself. |
| Kill background processes | Declared in the manifest, but not used by the current code. |

> **Warning:** While the accessibility service is on, it can press "Force stop" and "OK" buttons in any app, not only on the force stop screen. Turn it on only when you need it, and turn it off afterwards. It looks for English button labels.

## Project structure

Source files are in `app/src/main/java/com/example/taskmanager/`.

| File | Purpose |
| --- | --- |
| `MainActivity.kt` | Starts the app |
| `TaskManagerScreen.kt` | Compose screens, cards and graphs |
| `TaskManagerViewModel.kt` | App state, refresh loop and permission check |
| `SystemRepository.kt` | Collects system and app data |
| `AutoKillService.kt` | Accessibility service for force stopping |
| `SystemMetrics.kt`, `ProcessMetric.kt` | Data models |
| `ui/theme/` | Colors, typography and theme |

## Built with

Kotlin, Jetpack Compose, Material 3, Coroutines and StateFlow

## Author

Bhava Sathwika ([@sathwikasurati](https://github.com/sathwikasurati))
