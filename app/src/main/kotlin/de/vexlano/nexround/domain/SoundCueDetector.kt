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

    /** Remaining milliseconds of a phase at which the single phase-end [SoundCue.StartCountdown] plays. */
    const val PHASE_COUNTDOWN_CUE_MS = COUNTDOWN_CUE_SECONDS * 1000

    /**
     * Returns the cues to play for the transition from [previous] to [current]; empty if none.
     * With [countdownBeforeEachPhase] the [SoundCue.StartCountdown] also plays once when a running
     * phase reaches [PHASE_COUNTDOWN_CUE_MS] remaining; phases shorter than that never reach it.
     */
    fun detect(previous: TimerState, current: TimerState, countdownBeforeEachPhase: Boolean = false): List<SoundCue> = when (current) {
        is TimerState.Running -> when {
            entersNewPhase(previous, current) -> listOf(SoundCue.PhaseChange)
            countdownBeforeEachPhase && reachesPhaseCountdownCue(previous, current) -> listOf(SoundCue.StartCountdown)
            else -> emptyList()
        }

        is TimerState.Countdown -> if (reachesCountdownCue(previous, current)) listOf(SoundCue.StartCountdown) else emptyList()

        is TimerState.Paused, TimerState.Idle, TimerState.Finished -> emptyList()
    }

    private fun entersNewPhase(previous: TimerState, current: TimerState.Running): Boolean = when (previous) {
        TimerState.Idle, is TimerState.Countdown -> true

        is TimerState.Running ->
            previous.currentRound != current.currentRound || previous.currentPhaseIndex != current.currentPhaseIndex

        is TimerState.Paused, TimerState.Finished -> false
    }

    private fun reachesPhaseCountdownCue(previous: TimerState, current: TimerState.Running): Boolean = previous is TimerState.Running &&
        previous.currentRound == current.currentRound &&
        previous.currentPhaseIndex == current.currentPhaseIndex &&
        previous.remainingMs > PHASE_COUNTDOWN_CUE_MS &&
        current.remainingMs <= PHASE_COUNTDOWN_CUE_MS

    private fun reachesCountdownCue(previous: TimerState, current: TimerState.Countdown): Boolean = previous is TimerState.Countdown &&
        previous.remainingSeconds > COUNTDOWN_CUE_SECONDS &&
        current.remainingSeconds <= COUNTDOWN_CUE_SECONDS
}
