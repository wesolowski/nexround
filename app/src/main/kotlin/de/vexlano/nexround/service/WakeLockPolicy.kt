package de.vexlano.nexround.service

import de.vexlano.nexround.domain.TimerState

/** Decides whether the CPU must stay awake so ticks and cues keep running with the screen off. */
object WakeLockPolicy {

    /** `true` while the timer advances on its own, i.e. during the lead-in and while running. */
    fun shouldHold(state: TimerState): Boolean = state.isCounting
}
