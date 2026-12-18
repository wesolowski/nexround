package de.vexlano.nexround.domain

/** Audible signal derived from a state transition. */
enum class SoundCue { PhaseChange, StartCountdown }

/**
 * Derives [SoundCue]s by comparing the previous and the current [TimerState].
 * Pure Kotlin so the rules are unit-testable without Android.
 */
object SoundCueDetector {

    /** Remaining lead-in seconds at which the single [SoundCue.StartCountdown] starts. */
    const val COUNTDOWN_CUE_SECONDS = 3L

    /** Returns the cues to play for the transition from [previous] to [current]; empty if none. */
    fun detect(previous: TimerState, current: TimerState): List<SoundCue> = when (current) {
        is TimerState.Running -> if (entersNewPhase(previous, current)) listOf(SoundCue.PhaseChange) else emptyList()
        is TimerState.Countdown -> if (reachesCountdownCue(previous, current)) listOf(SoundCue.StartCountdown) else emptyList()
        is TimerState.Paused, TimerState.Idle, TimerState.Finished -> emptyList()
    }

    private fun entersNewPhase(previous: TimerState, current: TimerState.Running): Boolean = when (previous) {
        TimerState.Idle, is TimerState.Countdown -> true

        is TimerState.Running ->
            previous.currentRound != current.currentRound || previous.currentPhaseIndex != current.currentPhaseIndex

        is TimerState.Paused, TimerState.Finished -> false
    }

    private fun reachesCountdownCue(previous: TimerState, current: TimerState.Countdown): Boolean = previous is TimerState.Countdown &&
        previous.remainingSeconds > COUNTDOWN_CUE_SECONDS &&
        current.remainingSeconds <= COUNTDOWN_CUE_SECONDS
}
