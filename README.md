# NexRound

**English** · [Deutsch](README.de.md)

Boxing and interval timer for Android. No ads, no tracking, no account.

## Features

- **Presets**: "Boxen" (3:00 round / 1:00 rest) and "HIIT" (0:30 / 0:30 / 1:00 / 0:30), both run endlessly until you stop.
- **Custom workouts**: any number of phases with name, duration and type (work, rest, preparation – colour-coded), in any order. Workouts run endlessly until you stop. Presets can be edited as a copy.
- **Start countdown**: lead-in time to put your gloves on, 5–30 seconds or off. Beeps during the last three seconds.
- **Bell on every phase change**, even with the screen off. Music playing in parallel is briefly lowered instead of stopped.
- **Keeps running in the background**: timer with notification; the screen stays on during a workout.
- Pause, resume and stop, large easy-to-read display, dark theme.

## Requirements

- Android 8.0 (API 26) or newer
- To build: JDK 17–21 and the Android SDK (Platform 36, Build-Tools 36.1.0)

## Build and install

Create `local.properties` in the project directory and set the SDK path:

```properties
sdk.dir=/path/to/android/sdk
```

Then:

```bash
./gradlew assembleDebug    # APK in app/build/outputs/apk/debug/
./gradlew installDebug     # install on a connected device
```

## Development

```bash
./gradlew test     # unit tests
./gradlew check    # lint and all tests
ktlint -F <file>   # code style
```

## Structure

| Package    | Contents                                                          |
|------------|-------------------------------------------------------------------|
| `domain/`  | Pure Kotlin: workout, phases and the deterministic timer engine   |
| `service/` | Foreground service that drives the engine in the background       |
| `audio/`   | Playback of bell and countdown beep                               |
| `data/`    | Storage of workouts and settings (DataStore)                      |
| `ui/`      | Jetpack Compose: list, timer, editor, settings                    |

The engine computes every new state purely from the previous state and an event. The service derives sounds and the notification by comparing the old and new state.

## Privacy

The app needs no internet access and stores everything locally on the device. There are no analytics, advertising or tracking libraries.
