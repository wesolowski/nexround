package de.vexlano.nexround.data

import de.vexlano.nexround.domain.Phase
import de.vexlano.nexround.domain.PhaseType
import de.vexlano.nexround.domain.Workout

/**
 * Values of the quick start: an endless, unnamed workout that runs the phases of
 * [phaseSeconds] in order, with a start countdown of [countdownSeconds]. A phase of zero
 * seconds is left out; the workout can only start while at least one phase is longer than zero.
 */
data class QuickStartSettings(
    val phaseSeconds: List<Int> = DEFAULT_PHASE_SECONDS,
    val countdownSeconds: Int = SettingsRepository.DEFAULT_COUNTDOWN_SECONDS,
) {
    init {
        require(phaseSeconds.size in 1..MAX_PHASES) { "Phase count must be within 1..$MAX_PHASES (got ${phaseSeconds.size})" }
        require(phaseSeconds.all { it in PHASE_RANGE }) { "Phases must be within $PHASE_RANGE seconds (got $phaseSeconds)" }
        require(phaseSeconds.sum() <= MAX_TOTAL_SECONDS) { "Phases must not exceed $MAX_TOTAL_SECONDS seconds in total" }
        require(Workout.isValidCountdown(countdownSeconds)) { "Invalid countdown (got $countdownSeconds)" }
    }

    /** Whether at least one phase is longer than zero, so there is something to run. */
    val canStart: Boolean get() = phaseSeconds.any { it > 0 }

    /** Whether another phase may be added. */
    val canAddPhase: Boolean get() = phaseSeconds.size < MAX_PHASES && phaseSeconds.sum() + NEW_PHASE_SECONDS <= MAX_TOTAL_SECONDS

    /** Whether a phase may be removed; at least one phase always stays. */
    val canRemovePhase: Boolean get() = phaseSeconds.size > 1

    /**
     * The phase at [index] changed by [steps] times [STEP_SECONDS], kept within [PHASE_RANGE].
     * A step that would exceed the total limit or an unknown [index] leaves the values unchanged.
     */
    fun stepPhase(index: Int, steps: Int): QuickStartSettings {
        if (index !in phaseSeconds.indices) return this
        val next = (phaseSeconds[index] + steps * STEP_SECONDS).coerceIn(PHASE_RANGE)
        val updated = phaseSeconds.toMutableList().apply { set(index, next) }
        return if (updated.sum() <= MAX_TOTAL_SECONDS) copy(phaseSeconds = updated) else this
    }

    /** A new phase of [NEW_PHASE_SECONDS] appended at the end, if [canAddPhase]. */
    fun addPhase(): QuickStartSettings = if (canAddPhase) copy(phaseSeconds = phaseSeconds + NEW_PHASE_SECONDS) else this

    /** The phase at [index] removed, if [canRemovePhase] and the index exists. */
    fun removePhase(index: Int): QuickStartSettings = if (canRemovePhase && index in phaseSeconds.indices) {
        copy(phaseSeconds = phaseSeconds.filterIndexed { i, _ -> i != index })
    } else {
        this
    }

    /**
     * The endless workout to run for these values, or `null` when no phase is longer than zero.
     * Phases alternate between work and rest by their position, starting with work.
     */
    fun toWorkout(): Workout? {
        if (!canStart) return null
        return Workout(
            id = WORKOUT_ID,
            name = "",
            phases = phaseSeconds.mapIndexedNotNull { index, seconds ->
                seconds.takeIf { it > 0 }?.let { phase(index, it) }
            },
            rounds = null,
            countdownSeconds = countdownSeconds,
        )
    }

    companion object {
        const val WORKOUT_ID = "quick-start"
        const val STEP_SECONDS = 15
        const val NEW_PHASE_SECONDS = 30
        const val MAX_PHASES = 10
        const val DEFAULT_WORK_SECONDS = 180
        const val DEFAULT_REST_SECONDS = 60
        val DEFAULT_PHASE_SECONDS = listOf(DEFAULT_WORK_SECONDS, DEFAULT_REST_SECONDS)
        val PHASE_RANGE = 0..3_600
        val MAX_TOTAL_SECONDS = (Workout.MAX_TOTAL_DURATION_MS / 1000).toInt()

        private fun phase(index: Int, seconds: Int): Phase {
            val type = if (index % 2 == 0) PhaseType.WORK else PhaseType.REST
            return Phase(id = "$WORKOUT_ID-$index", name = "", durationMs = seconds * 1000L, type = type, colorHex = BuiltInWorkouts.colorFor(type))
        }
    }
}
