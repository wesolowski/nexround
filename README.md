# NexRound

Boxing and interval timer for Android. No ads, no tracking, no account.

## Features

- **Quick start**: the start screen holds up to 10 numbered steps, adjusted in 5-second steps. Steps at 0:00 are skipped, the sequence repeats until you stop. The setup can be saved as a template.
- **Templates**: "Boxing" (3:00 round / 1:00 rest) and "HIIT" (0:30 / 0:30 / 1:00 / 0:30) are included. Every template, included or your own, can be copied, edited and deleted.
- **Custom workouts**: any number of phases with duration and type (work, rest, preparation), in any order. Phase names are optional and only shown when set. Workouts run endlessly until you stop.
- **Start countdown**: lead-in time to put your gloves on, 5–30 seconds or off, set per workout. A countdown sound runs through the last three seconds, optionally also before every phase change, with its own volume.
- **Gong on every phase change**, even with the screen off. Sounds play at media volume next to your music, which is neither stopped nor lowered.
- **Keeps running in the background**: timer with notification; the screen stays on during a workout.
- Pause/resume and stop, a calm grey display in three text sizes, optional round counter, dark theme.
- **Languages**: English and German. The app follows the phone language and can be switched in the settings.

## Requirements

- Android 8.0 (API 26) or newer
- To build: JDK 17–21 and the Android SDK (Platform 37.2, Build-Tools 37.0.0)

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
| `audio/`   | Playback of gong and countdown sound                              |
| `data/`    | Storage of workouts and settings (DataStore)                      |
| `ui/`      | Jetpack Compose: quick start, templates, timer, editor, settings  |

The engine computes every new state purely from the previous state and an event. The service derives sounds and the notification by comparing the old and new state.

## Privacy

The app needs no internet access and stores everything locally on the device. There are no analytics, advertising or tracking libraries.
