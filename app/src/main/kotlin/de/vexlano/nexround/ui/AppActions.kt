package de.vexlano.nexround.ui

import de.vexlano.nexround.domain.Workout
import de.vexlano.nexround.ui.editor.WorkoutEditor
import de.vexlano.nexround.ui.quickstart.QuickStartViewModel
import de.vexlano.nexround.ui.settings.SettingsViewModel

/**
 * Everything the screens can do. Changes within one screen go straight to its state holder —
 * [main], [editor], [settings] and [quickStart]; the methods here move between screens and carry
 * the flows that span several holders. [copyWorkout] opens a named copy in the [editor];
 * [startTimer] starts the selected workout once the platform allows it, e.g. after asking for the
 * notification permission.
 */
class AppActions(
    val main: MainViewModel,
    val editor: WorkoutEditor,
    val settings: SettingsViewModel,
    val quickStart: QuickStartViewModel,
    private val copyWorkout: (Workout) -> Unit,
    private val startTimer: () -> Unit,
) {

    /** Returns to the previous screen; leaving the editor drops its draft. */
    fun back() {
        if (main.screen == Screen.Editor) editor.close()
        main.back()
    }

    fun openTemplates() = main.open(Screen.Templates)

    fun openSettings() {
        settings.open()
        main.open(Screen.Settings)
    }

    /** Shows the timer for [workout] without starting it. */
    fun select(workout: Workout) = main.select(workout)

    /** Starts the workout shown on the timer. */
    fun start() = startTimer()

    fun newWorkout() = openEditor { editor.newWorkout() }

    fun edit(workout: Workout) = openEditor { editor.edit(workout) }

    fun copy(workout: Workout) = openEditor { copyWorkout(workout) }

    /** Saves the draft and returns to the previous screen; an invalid draft keeps the editor open with its error. */
    fun saveWorkout() {
        editor.save()
        if (editor.state.value == null) main.back()
    }

    /** Shows the timer for the quick start workout and starts it right away; nothing happens while no phase is longer than zero. */
    fun startQuickStart() {
        val workout = quickStart.workout() ?: return
        main.select(workout)
        startTimer()
    }

    /** Opens the editor with an unnamed copy of the quick start workout. */
    fun saveQuickStartAsTemplate() {
        val workout = quickStart.workout() ?: return
        openEditor { editor.copy(workout, "") }
    }

    private fun openEditor(fill: () -> Unit) {
        fill()
        main.open(Screen.Editor)
    }
}
