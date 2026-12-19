package de.vexlano.nexround.ui

import de.vexlano.nexround.data.TimerTextSize
import de.vexlano.nexround.domain.TimeFormat
import de.vexlano.nexround.domain.TimerState
import de.vexlano.nexround.domain.Workout
import de.vexlano.nexround.ui.timer.TimerDisplay

/** A workout in the list with its [title] (its name, or its phase times when unnamed) and a one-line summary of its phases. */
data class WorkoutListItem(val workout: Workout, val title: String, val summary: String)

/**
 * App screen state: the shown [screen], the workout list and the content of the timer screen
 * when [timer] is not `null`. The remaining time on the timer screen is drawn in [timerTextSize].
 * Back is handled by the app when [handlesBack] is set, on every screen above the quick start: it
 * returns to the previous screen and is swallowed on the timer while a workout is in progress. On
 * the quick start the system handles it.
 */
data class MainUiState(
    val workouts: List<WorkoutListItem>,
    val timer: TimerDisplay?,
    val screen: Screen = Screen.QuickStart,
    val timerTextSize: TimerTextSize = TimerTextSize.NORMAL,
    val handlesBack: Boolean = false,
) {

    companion object {

        /**
         * Shows the [navigation]'s current screen; the timer shows the active workout, else [selected].
         * The round counter is hidden unless [showRounds].
         * Workouts are titled the same in the list and on the timer, by [Workout.titleWith] with [builtInName].
         */
        fun resolve(
            workouts: List<Workout>,
            selected: Workout?,
            timerState: TimerState,
            showRounds: Boolean = true,
            navigation: Navigation = Navigation(),
            timerTextSize: TimerTextSize = TimerTextSize.NORMAL,
            builtInName: (String) -> String? = { null },
        ): MainUiState {
            val shown = timerState.activeWorkout ?: selected
            return MainUiState(
                workouts = workouts.map { WorkoutListItem(it, it.titleWith(builtInName), summaryOf(it)) },
                timer = shown?.let { TimerDisplay.of(it, timerState, showRounds, builtInName) },
                screen = navigation.current,
                timerTextSize = timerTextSize,
                handlesBack = navigation.canGoBack,
            )
        }

        private fun summaryOf(workout: Workout): String = workout.phases.joinToString(" · ") { phase ->
            listOfNotNull(phase.label, TimeFormat.clock(phase.durationMs)).joinToString(" ")
        }
    }
}
