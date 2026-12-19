package de.vexlano.nexround.ui.settings

/** Titled groups of the settings screen; the declaration order is the order on screen. */
enum class SettingsSection {
    /** Timer text size and round counter. */
    DISPLAY,

    /** Countdown cue before each phase and its volume. */
    SOUNDS,

    /** App language: system language, English or German. */
    LANGUAGE,

    /** Default start countdown for new workouts and the quick start. */
    NEW_WORKOUTS,
}
