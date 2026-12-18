# NexRound

[English](README.md) · **Deutsch**

Boxing- und Intervall-Timer für Android. Ohne Werbung, ohne Tracking, ohne Konto.

## Funktionen

- **Vorlagen**: „Boxen“ (3:00 Runde / 1:00 Pause) und „HIIT“ (0:30 / 0:30 / 1:00 / 0:30), beide endlos, bis du stoppst.
- **Eigene Workouts**: beliebig viele Phasen mit Name, Dauer und Typ (Arbeit, Pause, Vorbereitung – farblich unterschieden), in beliebiger Reihenfolge. Workouts laufen endlos, bis du stoppst. Vorlagen lassen sich als Kopie bearbeiten.
- **Start-Countdown**: Vorlauf zum Handschuhe-Anziehen, 5–30 Sekunden oder aus. Piepton in den letzten drei Sekunden.
- **Gong bei jedem Phasenwechsel**, auch bei ausgeschaltetem Bildschirm. Läuft parallel Musik, wird sie kurz leiser statt gestoppt.
- **Läuft im Hintergrund weiter**: Timer mit Benachrichtigung; der Bildschirm bleibt während des Trainings an.
- Pause, Weiter und Stopp, große gut lesbare Anzeige, dunkles Design.

## Voraussetzungen

- Android 8.0 (API 26) oder neuer
- Zum Bauen: JDK 17–21 und das Android SDK (Platform 36, Build-Tools 36.1.0)

## Bauen und installieren

`local.properties` im Projektverzeichnis anlegen und den SDK-Pfad eintragen:

```properties
sdk.dir=/pfad/zum/android/sdk
```

Dann:

```bash
./gradlew assembleDebug    # APK unter app/build/outputs/apk/debug/
./gradlew installDebug     # direkt auf ein angeschlossenes Gerät
```

## Entwicklung

```bash
./gradlew test     # Unit-Tests
./gradlew check    # Lint und alle Tests
ktlint -F <datei>  # Code-Style
```

## Aufbau

| Paket      | Inhalt                                                                 |
|------------|------------------------------------------------------------------------|
| `domain/`  | Reines Kotlin: Workout, Phasen und die deterministische Timer-Engine    |
| `service/` | Foreground Service, der die Engine im Hintergrund antreibt             |
| `audio/`   | Wiedergabe von Gong und Countdown-Piepton                              |
| `data/`    | Speicherung von Workouts und Einstellungen (DataStore)                 |
| `ui/`      | Jetpack Compose: Liste, Timer, Editor, Einstellungen                   |

Die Engine berechnet jeden neuen Zustand rein aus altem Zustand und Ereignis. Töne und Benachrichtigung leitet der Service aus dem Vergleich von altem und neuem Zustand ab.

## Datenschutz

Die App benötigt keinen Internetzugriff und speichert alles nur lokal auf dem Gerät. Es gibt keine Analyse-, Werbe- oder Tracking-Bibliotheken.
