package de.nexventus.nexround.domain

sealed interface TimerState {

    data object Idle : TimerState

    /** Lead-in before the first phase of [workout]; turns into [Running] when [remainingMs] reaches zero. */
    data class Countdown(
        val workout: Workout,
        val remainingMs: Long,
    ) : TimerState {

        init {
            require(remainingMs > 0) { "Countdown remainingMs must be positive (got $remainingMs)" }
        }

        /** Remaining lead-in rounded up to whole seconds, as shown to the user. */
        val remainingSeconds: Long get() = (remainingMs + 999) / 1000
    }

    data class Running(
        val workout: Workout,
        val currentRound: Int,
        val currentPhaseIndex: Int,
        val remainingMs: Long,
    ) : TimerState {

        init {
            require(currentRound in 1..(workout.rounds ?: Int.MAX_VALUE)) {
                "currentRound out of bounds: $currentRound (rounds=${workout.rounds})"
            }
            require(currentPhaseIndex in workout.phases.indices) {
                "currentPhaseIndex out of bounds: $currentPhaseIndex"
            }
            require(remainingMs in 0..workout.phases[currentPhaseIndex].durationMs) {
                "remainingMs out of bounds: $remainingMs"
            }
        }

        val currentPhase: Phase get() = workout.phases[currentPhaseIndex]

        val nextPhase: Phase?
            get() {
                val nextIndex = currentPhaseIndex + 1
                if (nextIndex < workout.phases.size) return workout.phases[nextIndex]
                val rounds = workout.rounds
                if (rounds == null || currentRound < rounds) return workout.phases[0]
                return null
            }

        val totalElapsedMs: Long
            get() {
                val pastRounds = (currentRound - 1).toLong() * workout.singleRoundDurationMs
                val pastPhasesInRound = workout.phases.take(currentPhaseIndex).sumOf { it.durationMs }
                val currentPhaseElapsed = currentPhase.durationMs - remainingMs
                return pastRounds + pastPhasesInRound + currentPhaseElapsed
            }

        /** Remaining time of the whole workout, or `null` for an endless workout. */
        val totalRemainingMs: Long?
            get() = workout.totalDurationMs?.let { it - totalElapsedMs }
    }

    data class Paused(val snapshot: Running) : TimerState

    data object Finished : TimerState
}
