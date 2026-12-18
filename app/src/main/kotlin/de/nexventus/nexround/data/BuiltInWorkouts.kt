package de.nexventus.nexround.data

import de.nexventus.nexround.domain.Phase
import de.nexventus.nexround.domain.PhaseType
import de.nexventus.nexround.domain.Workout

/** Endless presets shipped with the app. They are defined in code and never persisted. */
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
            phase("preset-boxing-round", "Runde", 180_000, PhaseType.WORK),
            phase("preset-boxing-rest", "Pause", 60_000, PhaseType.REST),
        ),
        rounds = null,
        isBuiltIn = true,
    )

    val hiit = Workout(
        id = "preset-hiit",
        name = "HIIT",
        phases = listOf(
            phase("preset-hiit-work-1", "Belastung", 30_000, PhaseType.WORK),
            phase("preset-hiit-rest-1", "Pause", 30_000, PhaseType.REST),
            phase("preset-hiit-work-2", "Belastung", 60_000, PhaseType.WORK),
            phase("preset-hiit-rest-2", "Pause", 30_000, PhaseType.REST),
        ),
        rounds = null,
        isBuiltIn = true,
    )

    val all: List<Workout> = listOf(boxing, hiit)

    private fun phase(id: String, name: String, durationMs: Long, type: PhaseType) = Phase(id = id, name = name, durationMs = durationMs, type = type, colorHex = colorFor(type))
}
