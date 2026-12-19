package de.vexlano.nexround.domain

import java.util.UUID

/**
 * A sequence of [phases] repeated [rounds] times. A `null` [rounds] value
 * means the workout is endless and only stops when the user resets it.
 * A blank [name] means the workout is unnamed. [countdownSeconds] is the start
 * countdown of this workout; `null` means it follows the global default.
 * [nameKey] marks a delivered template the user has not renamed: its shown name is
 * looked up by this key, and [name] is only the fallback for an unknown key.
 */
data class Workout(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val phases: List<Phase>,
    val rounds: Int?,
    val nameKey: String? = null,
    val countdownSeconds: Int? = null,
) {
    init {
        require(phases.isNotEmpty()) { "Workout must have at least one phase" }
        require(rounds == null || rounds in 1..MAX_ROUNDS) {
            "Rounds must be between 1 and $MAX_ROUNDS (got $rounds)"
        }
        require((totalDurationMs ?: singleRoundDurationMs) <= MAX_TOTAL_DURATION_MS) {
            "Total duration must not exceed ${MAX_TOTAL_DURATION_MS / 1000 / 60} minutes"
        }
        if (countdownSeconds != null) requireValidCountdown(countdownSeconds)
    }

    /** Trimmed [name] to show to the user, or `null` when the workout is unnamed. */
    val label: String? get() = name.trim().takeIf { it.isNotEmpty() }

    /** [label], or the name [builtInName] finds for the [nameKey] of an unrenamed delivered template. */
    fun labelWith(builtInName: (String) -> String?): String? = nameKey?.let(builtInName) ?: label

    /** The title shown in the list and on the timer: [labelWith], or the phase times like "3:00 / 1:00" when the workout is unnamed. */
    fun titleWith(builtInName: (String) -> String?): String = labelWith(builtInName) ?: phases.joinToString(" / ") { TimeFormat.clock(it.durationMs) }

    val singleRoundDurationMs: Long get() = phases.sumOf { it.durationMs }

    /** Total duration of all rounds, or `null` for an endless workout. */
    val totalDurationMs: Long? get() = rounds?.let { singleRoundDurationMs * it }

    companion object {
        const val MAX_ROUNDS = 999
        const val MAX_TOTAL_DURATION_MS = 4 * 60 * 60 * 1_000L
        const val COUNTDOWN_OFF = 0
        val COUNTDOWN_RANGE = 5..30

        /** Start countdown in seconds for new workouts and the quick start until the user picks another one. */
        const val DEFAULT_COUNTDOWN_SECONDS = 5

        /** A start countdown is either [COUNTDOWN_OFF] or a number of seconds in [COUNTDOWN_RANGE]. */
        fun isValidCountdown(seconds: Int): Boolean = seconds == COUNTDOWN_OFF || seconds in COUNTDOWN_RANGE

        /** Fails with [IllegalArgumentException] unless [seconds] is a valid start countdown (see [isValidCountdown]). */
        fun requireValidCountdown(seconds: Int) {
            require(isValidCountdown(seconds)) { "Countdown must be $COUNTDOWN_OFF or within $COUNTDOWN_RANGE (got $seconds)" }
        }
    }
}
