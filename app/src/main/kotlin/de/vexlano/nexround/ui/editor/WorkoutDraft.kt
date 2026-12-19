package de.vexlano.nexround.ui.editor

import de.vexlano.nexround.data.SettingsRepository
import de.vexlano.nexround.domain.Phase
import de.vexlano.nexround.domain.PhaseType
import de.vexlano.nexround.domain.Workout
import java.util.UUID

/** A phase as typed into the editor; [name] is optional, [minutes] and [seconds] hold the raw digit input. */
data class PhaseDraft(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val minutes: String,
    val seconds: String,
    val type: PhaseType,
)

/**
 * A workout as typed into the editor; becomes a [Workout] via [WorkoutDraft.toWorkout] once valid.
 * [name] is optional; [countdownSeconds] is the start countdown of the workout.
 * The [Workout.nameKey] of an edited template is kept while [name] still equals [shownName],
 * the name shown when the editor opened, so an unrenamed template stays translatable.
 */
data class WorkoutDraft(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val phases: List<PhaseDraft>,
    val countdownSeconds: Int = SettingsRepository.DEFAULT_COUNTDOWN_SECONDS,
    val nameKey: String? = null,
    val shownName: String = name,
) {
    /** The first problem preventing a save, or `null` when the draft is valid. */
    fun validate(): EditorError? = when {
        phases.isEmpty() -> EditorError.NO_PHASES
        phases.any { durationMsOf(it) == null } -> EditorError.DURATION_INVALID
        phases.sumOf { durationMsOf(it) ?: 0L } > Workout.MAX_TOTAL_DURATION_MS -> EditorError.TOO_LONG
        else -> null
    }

    /** An endless workout built from the draft. Requires a valid draft. */
    fun toWorkout(): Workout {
        val error = validate()
        require(error == null) { "Draft is invalid: $error" }
        return Workout(
            id = id,
            name = name.trim(),
            phases = phases.map {
                Phase(
                    id = it.id,
                    name = it.name.trim(),
                    durationMs = requireNotNull(durationMsOf(it)),
                    type = it.type,
                )
            },
            rounds = null,
            nameKey = nameKey?.takeIf { name.trim() == shownName.trim() },
            countdownSeconds = countdownSeconds,
        )
    }

    fun addPhase(): WorkoutDraft = copy(phases = phases + defaultPhase(if (phases.lastOrNull()?.type == PhaseType.WORK) PhaseType.REST else PhaseType.WORK))

    fun removePhase(index: Int): WorkoutDraft = copy(phases = phases.filterIndexed { i, _ -> i != index })

    /** Swaps the phase at [index] with its neighbour [offset] steps away; out-of-range moves are ignored. */
    fun movePhase(index: Int, offset: Int): WorkoutDraft {
        val target = index + offset
        if (index !in phases.indices || target !in phases.indices) return this
        val reordered = phases.toMutableList()
        reordered[index] = phases[target]
        reordered[target] = phases[index]
        return copy(phases = reordered)
    }

    fun updatePhase(index: Int, transform: (PhaseDraft) -> PhaseDraft): WorkoutDraft = copy(phases = phases.mapIndexed { i, phase -> if (i == index) transform(phase) else phase })

    companion object {
        const val MAX_MINUTES_DIGITS = 3
        const val MAX_SECONDS_DIGITS = 2
        private const val MAX_SECONDS = 59

        /** A new workout with a single work phase and the countdown [defaultCountdownSeconds]. */
        fun empty(defaultCountdownSeconds: Int = SettingsRepository.DEFAULT_COUNTDOWN_SECONDS): WorkoutDraft = WorkoutDraft(
            name = "",
            phases = listOf(defaultPhase(PhaseType.WORK)),
            countdownSeconds = defaultCountdownSeconds,
        )

        /**
         * Draft for editing [workout] in place; ids are kept so saving replaces it.
         * A workout without its own countdown starts with [defaultCountdownSeconds].
         * The name field starts with [shownName], the name the workout is shown with.
         */
        fun of(
            workout: Workout,
            defaultCountdownSeconds: Int = SettingsRepository.DEFAULT_COUNTDOWN_SECONDS,
            shownName: String = workout.name,
        ): WorkoutDraft = WorkoutDraft(
            id = workout.id,
            name = shownName,
            phases = workout.phases.map { phaseOf(it, it.id) },
            countdownSeconds = workout.countdownSeconds ?: defaultCountdownSeconds,
            nameKey = workout.nameKey,
            shownName = shownName,
        )

        /**
         * Draft for a new workout named [name] with the phases and countdown of [workout] under new ids.
         * A workout without its own countdown gives [defaultCountdownSeconds].
         */
        fun copyOf(workout: Workout, name: String, defaultCountdownSeconds: Int = SettingsRepository.DEFAULT_COUNTDOWN_SECONDS): WorkoutDraft = WorkoutDraft(
            name = name,
            phases = workout.phases.map { phaseOf(it, UUID.randomUUID().toString()) },
            countdownSeconds = workout.countdownSeconds ?: defaultCountdownSeconds,
        )

        /** Keeps only digits of [text], cut to [maxLength]. */
        fun digits(text: String, maxLength: Int): String = text.filter { it in '0'..'9' }.take(maxLength)

        /** Duration of [phase] in ms, or `null` when the input is not a duration of at least one second. */
        fun durationMsOf(phase: PhaseDraft): Long? {
            val minutes = phase.minutes.ifEmpty { "0" }.toLongOrNull() ?: return null
            val seconds = phase.seconds.ifEmpty { "0" }.toLongOrNull() ?: return null
            if (seconds > MAX_SECONDS) return null
            val durationMs = (minutes * 60 + seconds) * 1000
            return durationMs.takeIf { it >= Phase.MIN_DURATION_MS }
        }

        private fun phaseOf(phase: Phase, id: String) = PhaseDraft(
            id = id,
            name = phase.name,
            minutes = (phase.durationSeconds / 60).toString(),
            seconds = (phase.durationSeconds % 60).toString().padStart(2, '0'),
            type = phase.type,
        )

        private fun defaultPhase(type: PhaseType) = when (type) {
            PhaseType.REST -> PhaseDraft(name = "", minutes = "1", seconds = "00", type = type)
            PhaseType.WORK, PhaseType.PREP -> PhaseDraft(name = "", minutes = "3", seconds = "00", type = type)
        }
    }
}

/** Reasons a draft cannot be saved; shown as a message instead of failing. */
enum class EditorError { NO_PHASES, DURATION_INVALID, TOO_LONG }
