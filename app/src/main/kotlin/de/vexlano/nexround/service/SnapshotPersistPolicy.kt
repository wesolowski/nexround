package de.vexlano.nexround.service

import de.vexlano.nexround.domain.TimerState

/**
 * Decides when an observed state change must be persisted in addition to start, pause and
 * resume, so a restored timer compares its sound cues against the phase last entered.
 */
object SnapshotPersistPolicy {

    /** `true` when [current] enters a new phase: after the lead-in or on a round or phase change. */
    fun shouldPersist(previous: TimerState, current: TimerState): Boolean {
        if (current !is TimerState.Running) return false
        return when (previous) {
            is TimerState.Countdown -> true

            is TimerState.Running ->
                previous.currentRound != current.currentRound || previous.currentPhaseIndex != current.currentPhaseIndex

            is TimerState.Paused, TimerState.Idle, TimerState.Finished -> false
        }
    }
}
