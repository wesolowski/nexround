package de.nexventus.nexround.service

import de.nexventus.nexround.domain.TimerState

/** Decides whether the CPU must stay awake so ticks and cues keep running with the screen off. */
object WakeLockPolicy {

    /** `true` while the timer advances on its own, i.e. during the lead-in and while running. */
    fun shouldHold(state: TimerState): Boolean = when (state) {
        is TimerState.Countdown, is TimerState.Running -> true
        is TimerState.Paused, TimerState.Idle, TimerState.Finished -> false
    }
}
