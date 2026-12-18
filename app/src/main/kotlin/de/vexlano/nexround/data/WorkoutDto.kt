package de.vexlano.nexround.data

import de.vexlano.nexround.domain.Phase
import de.vexlano.nexround.domain.PhaseType
import de.vexlano.nexround.domain.Workout
import kotlinx.serialization.Serializable

/** Persisted form of a [Workout]. */
@Serializable
data class WorkoutDto(
    val id: String,
    val name: String,
    val phases: List<PhaseDto>,
    val rounds: Int? = null,
    val isBuiltIn: Boolean = false,
    val countdownSeconds: Int? = null,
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
    countdownSeconds = countdownSeconds,
)

fun Phase.toDto(): PhaseDto = PhaseDto(
    id = id,
    name = name,
    durationMs = durationMs,
    type = type.name,
    colorHex = colorHex,
)

/**
 * Converts back to the domain model; throws [IllegalArgumentException] on invalid data.
 * An invalid stored countdown loads as `null`, so the workout follows the default countdown.
 */
fun WorkoutDto.toDomain(): Workout = Workout(
    id = id,
    name = name,
    phases = phases.map { it.toDomain() },
    rounds = rounds,
    isBuiltIn = isBuiltIn,
    countdownSeconds = countdownSeconds?.takeIf(Workout::isValidCountdown),
)

/** Converts back to the domain model; throws [IllegalArgumentException] on invalid data. */
fun PhaseDto.toDomain(): Phase = Phase(
    id = id,
    name = name,
    durationMs = durationMs,
    type = PhaseType.valueOf(type),
    colorHex = colorHex,
)
