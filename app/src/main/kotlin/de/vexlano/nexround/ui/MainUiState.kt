package de.vexlano.nexround.ui

import de.vexlano.nexround.data.TimerTextSize
import de.vexlano.nexround.domain.TimerState
import de.vexlano.nexround.domain.Workout
import de.vexlano.nexround.ui.timer.TimerDisplay

/** A workout in the list with its [title] (its name, or its phase times when unnamed) and a one-line summary of its phases. */
data class WorkoutListItem(val workout: Workout, val title: String, val summary: String)

/**
 * App screen state: the workout list, plus the timer screen when [timer] is not `null`.
 * The template list is shown instead of the quick start when [showTemplates] is set.
 * The remaining time on the timer screen is drawn in [timerTextSize].
 */
data class MainUiState(
    val workouts: List<WorkoutListItem>,
    val timer: TimerDisplay?,
    val showTemplates: Boolean = false,
    val timerTextSize: TimerTextSize = TimerTextSize.NORMAL,
) {
    /**
     * Back is handled by the app whenever the timer is shown: it returns to the list
     * when idle or finished and is swallowed while a workout is in progress.
     */
    val handlesBack: Boolean get() = timer != null

    companion object {

        /**
         * Shows the timer of the active workout, else of [selected], else the template list
         * when [showTemplates], else the quick start. The round counter is hidden unless [showRounds].
         * Unrenamed delivered templates are titled with the name [builtInName] finds for their key, in the list and on the timer.
         */
        fun resolve(
            workouts: List<Workout>,
            selected: Workout?,
            timerState: TimerState,
            showRounds: Boolean = true,
            showTemplates: Boolean = false,
            timerTextSize: TimerTextSize = TimerTextSize.NORMAL,
            builtInName: (String) -> String? = { null },
        ): MainUiState {
            val shown = TimerDisplay.activeWorkout(timerState) ?: selected
            return MainUiState(
                workouts = workouts.map { WorkoutListItem(it, titleOf(it, builtInName), summaryOf(it)) },
                timer = shown?.let { TimerDisplay.of(it, timerState, showRounds, builtInName) },
                showTemplates = showTemplates,
                timerTextSize = timerTextSize,
            )
        }

        /** The name of [workout] (see [Workout.labelWith]), or its phase times like "3:00 / 1:00" when it is unnamed. */
        fun titleOf(workout: Workout, builtInName: (String) -> String? = { null }): String = workout.labelWith(builtInName) ?: workout.phases.joinToString(" / ") { TimerDisplay.formatTime(it.durationMs) }

        private fun summaryOf(workout: Workout): String = workout.phases.joinToString(" · ") { phase ->
            listOfNotNull(phase.label, TimerDisplay.formatTime(phase.durationMs)).joinToString(" ")
        }
    }
}
