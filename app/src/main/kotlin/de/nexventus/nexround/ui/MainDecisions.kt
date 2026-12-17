package de.nexventus.nexround.ui

import de.nexventus.nexround.domain.TimerState
import de.nexventus.nexround.ui.timer.TimerDisplay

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
}
