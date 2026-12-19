package de.vexlano.nexround.service

import de.vexlano.nexround.domain.SoundCue
import de.vexlano.nexround.domain.SoundCueDetector
import de.vexlano.nexround.domain.TimerState

/**
 * Decides when an observed state change must be persisted in addition to start, pause and
 * resume, so a restored timer compares its sound cues against the last cue point passed:
 * the phase last entered, or the 3-s countdown mark of the lead-in or the current phase.
 */
object SnapshotPersistPolicy {

    /**
     * `true` when [current] enters a new phase (after the lead-in or on a round or phase change),
     * or when it passes the point at which a countdown cue is due. The countdown mark counts
     * whether or not the countdown before each phase is switched on. Unlike the phase-change cue,
     * the first phase after an idle timer does not count: the start itself is persisted already.
     */
    fun shouldPersist(previous: TimerState, current: TimerState): Boolean = entersNewPhase(previous, current) ||
        SoundCue.StartCountdown in SoundCueDetector.detect(previous, current, countdownBeforeEachPhase = true)

    private fun entersNewPhase(previous: TimerState, current: TimerState): Boolean {
        if (current !is TimerState.Running) return false
        return when (previous) {
            is TimerState.Countdown -> true
            is TimerState.Running -> !previous.isSamePhaseAs(current)
            is TimerState.Paused, TimerState.Idle, TimerState.Finished -> false
        }
    }
}
