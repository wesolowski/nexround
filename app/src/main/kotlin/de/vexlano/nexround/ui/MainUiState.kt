package de.vexlano.nexround.ui

import de.vexlano.nexround.domain.TimerState
import de.vexlano.nexround.domain.Workout
import de.vexlano.nexround.ui.timer.TimerDisplay

/** A workout in the list with a one-line summary of its phases. */
data class WorkoutListItem(val workout: Workout, val summary: String)

/**
 * App screen state: the workout list, plus the timer screen when [timer] is not `null`.
 */
data class MainUiState(
    val workouts: List<WorkoutListItem>,
    val timer: TimerDisplay?,
) {
    /**
     * Back is handled by the app whenever the timer is shown: it returns to the list
     * when idle or finished and is swallowed while a workout is in progress.
     */
    val handlesBack: Boolean get() = timer != null

    companion object {

        /**
         * Shows the timer of the active workout, else of [selected], else the list.
         * The round counter is hidden unless [showRounds].
         */
        fun resolve(workouts: List<Workout>, selected: Workout?, timerState: TimerState, showRounds: Boolean = true): MainUiState {
            val shown = TimerDisplay.activeWorkout(timerState) ?: selected
            return MainUiState(
                workouts = workouts.map { WorkoutListItem(it, summaryOf(it)) },
                timer = shown?.let { TimerDisplay.of(it, timerState, showRounds) },
            )
        }

        private fun summaryOf(workout: Workout): String = workout.phases.joinToString(" · ") { phase ->
            listOfNotNull(phase.label, TimerDisplay.formatTime(phase.durationMs)).joinToString(" ")
        }
    }
}
