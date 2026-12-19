package de.vexlano.nexround.domain

sealed interface TimerState {

    /** The workout in progress, i.e. counting down, running or paused; `null` when idle or finished. */
    val activeWorkout: Workout?
        get() = when (this) {
            is Countdown -> workout
            is Running -> workout
            is Paused -> snapshot.workout
            Idle, Finished -> null
        }

    /** `true` while a workout is in progress (see [activeWorkout]); a new start is only allowed when `false`. */
    val isActive: Boolean get() = activeWorkout != null

    /** `true` while the state advances with elapsed time on its own: during the lead-in and while running, not while paused. */
    val isCounting: Boolean
        get() = when (this) {
            is Countdown, is Running -> true
            Idle, is Paused, Finished -> false
        }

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
        val remainingSeconds: Long get() = TimeFormat.secondsRoundedUp(remainingMs)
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

        /** `true` when [other] is in the same round and the same phase of that round as this state. */
        fun isSamePhaseAs(other: Running): Boolean = currentRound == other.currentRound && currentPhaseIndex == other.currentPhaseIndex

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
