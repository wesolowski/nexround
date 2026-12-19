package de.vexlano.nexround.service

import de.vexlano.nexround.domain.TimerState

/**
 * Decides when the service rebuilds the context it reads notification texts from, so a
 * language switch reaches the notification at the next timer state change without a
 * locale lookup on every tick.
 */
object LocaleRefreshPolicy {

    /**
     * `true` when [current] is a different kind of state than [previous] or a running timer entered another phase.
     * Unlike the sound cues, a pause, a resume or the end of the timer also refreshes, because each changes the notification text.
     */
    fun shouldRefresh(previous: TimerState, current: TimerState): Boolean {
        if (previous::class != current::class) return true
        if (previous is TimerState.Running && current is TimerState.Running) {
            return !previous.isSamePhaseAs(current)
        }
        return false
    }
}
