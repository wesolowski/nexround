package de.vexlano.nexround.data

import de.vexlano.nexround.domain.Phase
import de.vexlano.nexround.domain.PhaseType
import de.vexlano.nexround.domain.Workout

/**
 * Endless templates shipped with the app, with unnamed phases. [WorkoutRepository] writes them
 * into the workout store once; from then on they are ordinary saved workouts. Their names are
 * looked up by [Workout.nameKey] until the user renames them; [Workout.name] is the fallback.
 */
object BuiltInWorkouts {

    const val BOXING_KEY = "boxing"
    const val HIIT_KEY = "hiit"

    val boxing = Workout(
        id = "preset-boxing",
        name = "Boxing",
        phases = listOf(
            phase("preset-boxing-round", 180_000, PhaseType.WORK),
            phase("preset-boxing-rest", 60_000, PhaseType.REST),
        ),
        rounds = null,
        nameKey = BOXING_KEY,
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
        nameKey = HIIT_KEY,
    )

    val all: List<Workout> = listOf(boxing, hiit)

    private fun phase(id: String, durationMs: Long, type: PhaseType) = Phase(id = id, name = "", durationMs = durationMs, type = type)
}
