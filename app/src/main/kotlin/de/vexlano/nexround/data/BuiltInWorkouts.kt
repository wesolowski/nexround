package de.vexlano.nexround.data

import de.vexlano.nexround.domain.Phase
import de.vexlano.nexround.domain.PhaseType
import de.vexlano.nexround.domain.Workout

/** Endless presets shipped with the app. They are defined in code, never persisted, and their phases are unnamed. */
object BuiltInWorkouts {

    /** Display color for phases of [type]; used for presets and for phases created by the user. */
    fun colorFor(type: PhaseType): String = when (type) {
        PhaseType.WORK -> "#E53935"
        PhaseType.REST -> "#43A047"
        PhaseType.PREP -> "#FB8C00"
    }

    val boxing = Workout(
        id = "preset-boxing",
        name = "Boxen",
        phases = listOf(
            phase("preset-boxing-round", 180_000, PhaseType.WORK),
            phase("preset-boxing-rest", 60_000, PhaseType.REST),
        ),
        rounds = null,
        isBuiltIn = true,
    )

    val hiit = Workout(
        id = "preset-hiit",
        name = "HIIT",
        phases = listOf(
            phase("preset-hiit-work-1", 30_000, PhaseType.WORK),
            phase("preset-hiit-rest-1", 30_000, PhaseType.REST),
            phase("preset-hiit-work-2", 60_000, PhaseType.WORK),
            phase("preset-hiit-rest-2", 30_000, PhaseType.REST),
        ),
        rounds = null,
        isBuiltIn = true,
    )

    val all: List<Workout> = listOf(boxing, hiit)

    private fun phase(id: String, durationMs: Long, type: PhaseType) = Phase(id = id, name = "", durationMs = durationMs, type = type, colorHex = colorFor(type))
}
