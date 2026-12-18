package de.vexlano.nexround.data

import de.vexlano.nexround.domain.Phase
import de.vexlano.nexround.domain.PhaseType
import de.vexlano.nexround.domain.Workout

/**
 * Values of the quick start: an endless, unnamed workout of [workSeconds] work and
 * [restSeconds] rest with a start countdown of [countdownSeconds]. A rest of zero
 * seconds leaves out the rest phase.
 */
data class QuickStartSettings(
    val workSeconds: Int = DEFAULT_WORK_SECONDS,
    val restSeconds: Int = DEFAULT_REST_SECONDS,
    val countdownSeconds: Int = SettingsRepository.DEFAULT_COUNTDOWN_SECONDS,
) {
    init {
        require(workSeconds in WORK_RANGE) { "Work must be within $WORK_RANGE seconds (got $workSeconds)" }
        require(restSeconds in REST_RANGE) { "Rest must be within $REST_RANGE seconds (got $restSeconds)" }
        require(Workout.isValidCountdown(countdownSeconds)) { "Invalid countdown (got $countdownSeconds)" }
    }

    /** Work changed by [steps] times [STEP_SECONDS], kept within [WORK_RANGE]. */
    fun stepWork(steps: Int): QuickStartSettings = copy(workSeconds = (workSeconds + steps * STEP_SECONDS).coerceIn(WORK_RANGE))

    /** Rest changed by [steps] times [STEP_SECONDS], kept within [REST_RANGE]. */
    fun stepRest(steps: Int): QuickStartSettings = copy(restSeconds = (restSeconds + steps * STEP_SECONDS).coerceIn(REST_RANGE))

    /** The endless workout to run for these values. */
    fun toWorkout(): Workout = Workout(
        id = WORKOUT_ID,
        name = "",
        phases = listOfNotNull(
            phase("$WORKOUT_ID-work", workSeconds, PhaseType.WORK),
            restSeconds.takeIf { it > 0 }?.let { phase("$WORKOUT_ID-rest", it, PhaseType.REST) },
        ),
        rounds = null,
        countdownSeconds = countdownSeconds,
    )

    companion object {
        const val WORKOUT_ID = "quick-start"
        const val STEP_SECONDS = 15
        const val DEFAULT_WORK_SECONDS = 180
        const val DEFAULT_REST_SECONDS = 60
        val WORK_RANGE = 15..3_600
        val REST_RANGE = 0..3_600

        private fun phase(id: String, seconds: Int, type: PhaseType) = Phase(id = id, name = "", durationMs = seconds * 1000L, type = type, colorHex = BuiltInWorkouts.colorFor(type))
    }
}
