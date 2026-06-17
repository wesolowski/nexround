package de.nexventus.nexround.domain

sealed interface TimerState {

    data object Idle : TimerState

    data class Running(
        val workout: Workout,
        val currentRound: Int,
        val currentPhaseIndex: Int,
        val remainingMs: Long,
    ) : TimerState {

        init {
            require(currentRound in 1..workout.rounds) {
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
                if (currentRound < workout.rounds) return workout.phases[0]
                return null
            }

        val totalElapsedMs: Long
            get() {
                val pastRounds = (currentRound - 1).toLong() * workout.singleRoundDurationMs
                val pastPhasesInRound = workout.phases.take(currentPhaseIndex).sumOf { it.durationMs }
                val currentPhaseElapsed = currentPhase.durationMs - remainingMs
                return pastRounds + pastPhasesInRound + currentPhaseElapsed
            }

        val totalRemainingMs: Long
            get() = workout.totalDurationMs - totalElapsedMs
    }

    data class Paused(val snapshot: Running) : TimerState

    data object Finished : TimerState
}
