package de.vexlano.nexround.domain

sealed interface TimerState {

    /** The workout in progress, i.e. counting down, running or paused; `null` when idle. */
    val activeWorkout: Workout?
        get() = when (this) {
            is Countdown -> workout
            is Running -> workout
            is Paused -> snapshot.workout
            Idle -> null
        }

    /** `true` while a workout is in progress (see [activeWorkout]); a new start is only allowed when `false`. */
    val isActive: Boolean get() = activeWorkout != null

    /** `true` while the state advances with elapsed time on its own: during the lead-in and while running, not while paused. */
    val isCounting: Boolean
        get() = when (this) {
            is Countdown, is Running -> true
            Idle, is Paused -> false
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
            require(currentRound >= 1) { "currentRound out of bounds: $currentRound" }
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

        /** The phase after the current one; after the last phase the next round starts with the first. */
        val nextPhase: Phase get() = workout.phases[(currentPhaseIndex + 1) % workout.phases.size]
    }

    data class Paused(val snapshot: Running) : TimerState
}
