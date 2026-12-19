package de.vexlano.nexround.data

import de.vexlano.nexround.domain.TimerState
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** JSON encoding of a [TimerSnapshot]. */
object TimerSnapshotJson {

    private val json = Json { ignoreUnknownKeys = true }

    fun encode(snapshot: TimerSnapshot): String = json.encodeToString(TimerSnapshotDto.serializer(), snapshot.toDto())

    /** Decodes [text]; missing, malformed or invalid data yields `null`. */
    fun decode(text: String?): TimerSnapshot? {
        if (text.isNullOrBlank()) return null
        return runCatching { json.decodeFromString(TimerSnapshotDto.serializer(), text).toDomain() }.getOrNull()
    }

    private const val KIND_COUNTDOWN = "countdown"
    private const val KIND_RUNNING = "running"
    private const val KIND_PAUSED = "paused"

    private fun TimerSnapshot.toDto(): TimerSnapshotDto = when (val state = state) {
        is TimerState.Countdown -> TimerSnapshotDto(KIND_COUNTDOWN, state.workout.toDto(), remainingMs = state.remainingMs, anchorMs = anchorMs, bootCount = bootCount, lastInteractionMs = lastInteractionMs)
        is TimerState.Running -> state.toDto(KIND_RUNNING, anchorMs, bootCount, lastInteractionMs)
        is TimerState.Paused -> state.snapshot.toDto(KIND_PAUSED, anchorMs, bootCount, lastInteractionMs)
        TimerState.Idle -> error("Inactive state cannot be persisted: $state")
    }

    private fun TimerState.Running.toDto(kind: String, anchorMs: Long, bootCount: Int, lastInteractionMs: Long) = TimerSnapshotDto(
        kind = kind,
        workout = workout.toDto(),
        currentRound = currentRound,
        currentPhaseIndex = currentPhaseIndex,
        remainingMs = remainingMs,
        anchorMs = anchorMs,
        bootCount = bootCount,
        lastInteractionMs = lastInteractionMs,
    )

    private fun TimerSnapshotDto.toDomain(): TimerSnapshot {
        val workout = workout.toDomain()
        val state = when (kind) {
            KIND_COUNTDOWN -> TimerState.Countdown(workout, remainingMs)
            KIND_RUNNING -> TimerState.Running(workout, currentRound, currentPhaseIndex, remainingMs)
            KIND_PAUSED -> TimerState.Paused(TimerState.Running(workout, currentRound, currentPhaseIndex, remainingMs))
            else -> throw IllegalArgumentException("Unknown timer kind: $kind")
        }
        return TimerSnapshot(state, anchorMs, bootCount, lastInteractionMs ?: anchorMs)
    }
}

/**
 * Persisted form of a [TimerSnapshot]; [kind] distinguishes countdown, running and paused.
 * [lastInteractionMs] is `null` in snapshots written before the auto-pause existed.
 */
@Serializable
data class TimerSnapshotDto(
    val kind: String,
    val workout: WorkoutDto,
    val currentRound: Int = 1,
    val currentPhaseIndex: Int = 0,
    val remainingMs: Long,
    val anchorMs: Long,
    val bootCount: Int,
    val lastInteractionMs: Long? = null,
)
