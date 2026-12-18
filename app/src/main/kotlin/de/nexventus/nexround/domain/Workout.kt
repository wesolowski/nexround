package de.nexventus.nexround.domain

import java.util.UUID

/**
 * A sequence of [phases] repeated [rounds] times. A `null` [rounds] value
 * means the workout is endless and only stops when the user resets it.
 */
data class Workout(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val phases: List<Phase>,
    val rounds: Int?,
    val isBuiltIn: Boolean = false,
) {
    init {
        require(name.isNotBlank()) { "Workout name must not be blank" }
        require(phases.isNotEmpty()) { "Workout must have at least one phase" }
        require(rounds == null || rounds in 1..MAX_ROUNDS) {
            "Rounds must be between 1 and $MAX_ROUNDS (got $rounds)"
        }
        require((totalDurationMs ?: singleRoundDurationMs) <= MAX_TOTAL_DURATION_MS) {
            "Total duration must not exceed ${MAX_TOTAL_DURATION_MS / 1000 / 60} minutes"
        }
    }

    val singleRoundDurationMs: Long get() = phases.sumOf { it.durationMs }

    /** Total duration of all rounds, or `null` for an endless workout. */
    val totalDurationMs: Long? get() = rounds?.let { singleRoundDurationMs * it }

    companion object {
        const val MAX_ROUNDS = 999
        const val MAX_TOTAL_DURATION_MS = 4 * 60 * 60 * 1_000L
    }
}
