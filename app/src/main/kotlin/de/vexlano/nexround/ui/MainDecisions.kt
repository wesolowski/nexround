package de.vexlano.nexround.ui

import de.vexlano.nexround.domain.TimerState
import de.vexlano.nexround.domain.Workout
import de.vexlano.nexround.ui.timer.TimerDisplay

/** Result of a back press on the timer screen. */
enum class BackAction { IGNORE, TO_LIST, RESET_AND_TO_LIST }

/** Decisions behind the user actions of [MainViewModel], derived from the current [TimerState]. */
object MainDecisions {

    /** A new start is only allowed when no workout is in progress. */
    fun canStart(state: TimerState): Boolean = state is TimerState.Idle || state is TimerState.Finished

    /** Back is ignored while a workout is in progress; a finished timer is reset before leaving. */
    fun back(state: TimerState): BackAction = when {
        TimerDisplay.activeWorkout(state) != null -> BackAction.IGNORE
        state is TimerState.Finished -> BackAction.RESET_AND_TO_LIST
        else -> BackAction.TO_LIST
    }

    /** Start countdown of [workout] in ms; a workout without its own countdown uses [defaultSeconds]. */
    fun leadInMs(workout: Workout, defaultSeconds: Int): Long = (workout.countdownSeconds ?: defaultSeconds) * 1000L
}
