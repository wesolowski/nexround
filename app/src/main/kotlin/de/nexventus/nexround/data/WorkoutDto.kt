package de.nexventus.nexround.data

import de.nexventus.nexround.domain.Phase
import de.nexventus.nexround.domain.PhaseType
import de.nexventus.nexround.domain.Workout
import kotlinx.serialization.Serializable

/** Persisted form of a [Workout]. */
@Serializable
data class WorkoutDto(
    val id: String,
    val name: String,
    val phases: List<PhaseDto>,
    val rounds: Int? = null,
    val isBuiltIn: Boolean = false,
)

/** Persisted form of a [Phase]; [type] holds the [PhaseType] name. */
@Serializable
data class PhaseDto(
    val id: String,
    val name: String,
    val durationMs: Long,
    val type: String,
    val colorHex: String,
)

fun Workout.toDto(): WorkoutDto = WorkoutDto(
    id = id,
    name = name,
    phases = phases.map { it.toDto() },
    rounds = rounds,
    isBuiltIn = isBuiltIn,
)

fun Phase.toDto(): PhaseDto = PhaseDto(
    id = id,
    name = name,
    durationMs = durationMs,
    type = type.name,
    colorHex = colorHex,
)

/** Converts back to the domain model; throws [IllegalArgumentException] on invalid data. */
fun WorkoutDto.toDomain(): Workout = Workout(
    id = id,
    name = name,
    phases = phases.map { it.toDomain() },
    rounds = rounds,
    isBuiltIn = isBuiltIn,
)

/** Converts back to the domain model; throws [IllegalArgumentException] on invalid data. */
fun PhaseDto.toDomain(): Phase = Phase(
    id = id,
    name = name,
    durationMs = durationMs,
    type = PhaseType.valueOf(type),
    colorHex = colorHex,
)
