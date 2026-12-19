package de.vexlano.nexround.data

import de.vexlano.nexround.domain.Phase
import de.vexlano.nexround.domain.PhaseType
import de.vexlano.nexround.domain.Workout
import kotlinx.serialization.Serializable

/** Persisted form of a [Workout]. A `rounds` value stored by older versions is ignored when decoding: every workout is endless. */
@Serializable
data class WorkoutDto(
    val id: String,
    val name: String,
    val phases: List<PhaseDto>,
    val nameKey: String? = null,
    val countdownSeconds: Int? = null,
)

/** Persisted form of a [Phase]; [type] holds the [PhaseType] name, or `PREP` as stored by older versions. */
@Serializable
data class PhaseDto(
    val id: String,
    val name: String,
    val durationMs: Long,
    val type: String,
)

fun Workout.toDto(): WorkoutDto = WorkoutDto(
    id = id,
    name = name,
    phases = phases.map { it.toDto() },
    nameKey = nameKey,
    countdownSeconds = countdownSeconds,
)

fun Phase.toDto(): PhaseDto = PhaseDto(
    id = id,
    name = name,
    durationMs = durationMs,
    type = type.name,
)

/**
 * Converts back to the domain model; throws [IllegalArgumentException] on invalid data.
 * An invalid stored countdown loads as `null`, so the workout follows the default countdown.
 */
fun WorkoutDto.toDomain(): Workout = Workout(
    id = id,
    name = name,
    phases = phases.map { it.toDomain() },
    nameKey = nameKey,
    countdownSeconds = countdownSeconds?.takeIf(Workout::isValidCountdown),
)

/** Converts back to the domain model; throws [IllegalArgumentException] on invalid data. A stored `PREP` phase loads as [PhaseType.WORK]. */
fun PhaseDto.toDomain(): Phase = Phase(
    id = id,
    name = name,
    durationMs = durationMs,
    type = if (type == LEGACY_PREP_TYPE) PhaseType.WORK else PhaseType.valueOf(type),
)

private const val LEGACY_PREP_TYPE = "PREP"
