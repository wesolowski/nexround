package de.nexventus.nexround.domain

/** Audible signal derived from a state transition. */
enum class SoundCue { PhaseChange, CountdownBeep }

/**
 * Derives [SoundCue]s by comparing the previous and the current [TimerState].
 * Pure Kotlin so the rules are unit-testable without Android.
 */
object SoundCueDetector {

    /** Number of final lead-in seconds that each produce a [SoundCue.CountdownBeep]. */
    const val BEEP_SECONDS = 3L

    /** Returns the cues to play for the transition from [previous] to [current]; empty if none. */
    fun detect(previous: TimerState, current: TimerState): List<SoundCue> = when (current) {
        is TimerState.Running -> if (entersNewPhase(previous, current)) listOf(SoundCue.PhaseChange) else emptyList()
        is TimerState.Countdown -> if (entersBeepSecond(previous, current)) listOf(SoundCue.CountdownBeep) else emptyList()
        is TimerState.Paused, TimerState.Idle, TimerState.Finished -> emptyList()
    }

    private fun entersNewPhase(previous: TimerState, current: TimerState.Running): Boolean = when (previous) {
        TimerState.Idle, is TimerState.Countdown -> true

        is TimerState.Running ->
            previous.currentRound != current.currentRound || previous.currentPhaseIndex != current.currentPhaseIndex

        is TimerState.Paused, TimerState.Finished -> false
    }

    private fun entersBeepSecond(previous: TimerState, current: TimerState.Countdown): Boolean {
        if (previous !is TimerState.Countdown) return false
        val currentSecond = current.remainingSeconds
        return currentSecond < previous.remainingSeconds && currentSecond <= BEEP_SECONDS
    }
}
