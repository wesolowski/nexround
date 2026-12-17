package de.nexventus.nexround.ui

import de.nexventus.nexround.domain.TimerState
import de.nexventus.nexround.domain.Workout
import de.nexventus.nexround.ui.timer.TimerDisplay

/** A workout in the list with a one-line summary of its phases. */
data class WorkoutListItem(val workout: Workout, val summary: String)

/**
 * App screen state: the workout list, plus the timer screen when [timer] is not `null`.
 */
data class MainUiState(
    val workouts: List<WorkoutListItem>,
    val timer: TimerDisplay?,
) {
    /** Back returns from the timer to the list only while no workout is in progress. */
    val canNavigateBack: Boolean get() = timer != null && !timer.isActive

    companion object {

        /** Shows the timer of the active workout, else of [selected], else the list. */
        fun resolve(workouts: List<Workout>, selected: Workout?, timerState: TimerState): MainUiState {
            val shown = TimerDisplay.activeWorkout(timerState) ?: selected
            return MainUiState(
                workouts = workouts.map { WorkoutListItem(it, summaryOf(it)) },
                timer = shown?.let { TimerDisplay.of(it, timerState) },
            )
        }

        private fun summaryOf(workout: Workout): String = workout.phases.joinToString(" · ") { "${it.name} ${TimerDisplay.formatTime(it.durationMs)}" }
    }
}
