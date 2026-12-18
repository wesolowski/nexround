package de.nexventus.nexround.ui.timer

import de.nexventus.nexround.domain.TimerState
import de.nexventus.nexround.domain.Workout

enum class TimerStatus { IDLE, COUNTDOWN, RUNNING, PAUSED, FINISHED }

/**
 * Everything the timer screen renders, derived from a [TimerState] by [of].
 * Colors are opaque ARGB values; [backgroundArgb] is `null` when the theme background applies.
 */
data class TimerDisplay(
    val workoutName: String,
    val status: TimerStatus,
    val phaseName: String?,
    val timeText: String,
    val round: Int?,
    val totalRounds: Int?,
    val nextPhaseName: String?,
    val countdownSeconds: Int?,
    val backgroundArgb: Long?,
) {
    val canStart: Boolean get() = status == TimerStatus.IDLE || status == TimerStatus.FINISHED
    val canPause: Boolean get() = status == TimerStatus.RUNNING
    val canResume: Boolean get() = status == TimerStatus.PAUSED
    val canStop: Boolean get() = isActive

    /** `true` while a workout is in progress; the screen stays on and navigating away is blocked. */
    val isActive: Boolean get() = status == TimerStatus.COUNTDOWN || status == TimerStatus.RUNNING || status == TimerStatus.PAUSED

    companion object {

        /**
         * Maps [state] to a display model. [selected] is shown while idle or finished;
         * an active [state] always shows its own workout.
         */
        fun of(selected: Workout, state: TimerState): TimerDisplay = when (state) {
            TimerState.Idle -> TimerDisplay(
                workoutName = selected.name,
                status = TimerStatus.IDLE,
                phaseName = selected.phases[0].name,
                timeText = formatTime(selected.phases[0].durationMs),
                round = null,
                totalRounds = selected.rounds,
                nextPhaseName = null,
                countdownSeconds = null,
                backgroundArgb = null,
            )

            is TimerState.Countdown -> TimerDisplay(
                workoutName = state.workout.name,
                status = TimerStatus.COUNTDOWN,
                phaseName = null,
                timeText = formatTime(state.workout.phases[0].durationMs),
                round = null,
                totalRounds = state.workout.rounds,
                nextPhaseName = state.workout.phases[0].name,
                countdownSeconds = state.remainingSeconds.toInt(),
                backgroundArgb = argbOf(state.workout.phases[0].colorHex),
            )

            is TimerState.Running -> running(state, TimerStatus.RUNNING, argbOf(state.currentPhase.colorHex))

            is TimerState.Paused -> running(state.snapshot, TimerStatus.PAUSED, null)

            TimerState.Finished -> TimerDisplay(
                workoutName = selected.name,
                status = TimerStatus.FINISHED,
                phaseName = null,
                timeText = formatTime(0),
                round = null,
                totalRounds = selected.rounds,
                nextPhaseName = null,
                countdownSeconds = null,
                backgroundArgb = null,
            )
        }

        /** The workout in progress, or `null` when idle or finished. */
        fun activeWorkout(state: TimerState): Workout? = when (state) {
            is TimerState.Countdown -> state.workout
            is TimerState.Running -> state.workout
            is TimerState.Paused -> state.snapshot.workout
            TimerState.Idle, TimerState.Finished -> null
        }

        /** Formats [ms] as `m:ss`, rounding partial seconds up. */
        fun formatTime(ms: Long): String {
            val totalSeconds = (ms + 999) / 1000
            return "${totalSeconds / 60}:${(totalSeconds % 60).toString().padStart(2, '0')}"
        }

        /** Converts a `#RRGGBB` color to an opaque ARGB value. */
        fun argbOf(colorHex: String): Long = 0xFF000000 or colorHex.substring(1).toLong(16)

        private fun running(state: TimerState.Running, status: TimerStatus, backgroundArgb: Long?) = TimerDisplay(
            workoutName = state.workout.name,
            status = status,
            phaseName = state.currentPhase.name,
            timeText = formatTime(state.remainingMs),
            round = state.currentRound,
            totalRounds = state.workout.rounds,
            nextPhaseName = state.nextPhase?.name,
            countdownSeconds = null,
            backgroundArgb = backgroundArgb,
        )
    }
}
