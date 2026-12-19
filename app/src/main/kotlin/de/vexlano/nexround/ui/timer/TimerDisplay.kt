package de.vexlano.nexround.ui.timer

import de.vexlano.nexround.domain.TimerState
import de.vexlano.nexround.domain.Workout

enum class TimerStatus { IDLE, COUNTDOWN, RUNNING, PAUSED, FINISHED }

/**
 * Everything the timer screen renders, derived from a [TimerState] by [of].
 * [phaseName] and [nextPhaseName] are only set for phases the user named; [round] is `null` when hidden.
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
) {
    val canStart: Boolean get() = status == TimerStatus.IDLE || status == TimerStatus.FINISHED
    val canPause: Boolean get() = status == TimerStatus.RUNNING
    val canResume: Boolean get() = status == TimerStatus.PAUSED
    val canStop: Boolean get() = isActive

    /** `true` while a workout is in progress; the screen stays on and navigating away is blocked. */
    val isActive: Boolean get() = status == TimerStatus.COUNTDOWN || status == TimerStatus.RUNNING || status == TimerStatus.PAUSED

    /** `true` when back leaves the timer, so the back arrow is shown; hidden while a workout is in progress. */
    val canGoBack: Boolean get() = !isActive

    companion object {

        /**
         * Maps [state] to a display model. [selected] is shown while idle or finished;
         * an active [state] always shows its own workout. The round counter is hidden unless [showRounds].
         * An unrenamed delivered template is named with what [builtInName] finds for its key.
         */
        fun of(selected: Workout, state: TimerState, showRounds: Boolean = true, builtInName: (String) -> String? = { null }): TimerDisplay = when (state) {
            TimerState.Idle -> TimerDisplay(
                workoutName = nameOf(selected, builtInName),
                status = TimerStatus.IDLE,
                phaseName = selected.phases[0].label,
                timeText = formatTime(selected.phases[0].durationMs),
                round = null,
                totalRounds = selected.rounds,
                nextPhaseName = null,
                countdownSeconds = null,
            )

            is TimerState.Countdown -> TimerDisplay(
                workoutName = nameOf(state.workout, builtInName),
                status = TimerStatus.COUNTDOWN,
                phaseName = null,
                timeText = formatTime(state.workout.phases[0].durationMs),
                round = null,
                totalRounds = state.workout.rounds,
                nextPhaseName = state.workout.phases[0].label,
                countdownSeconds = state.remainingSeconds.toInt(),
            )

            is TimerState.Running -> running(state, TimerStatus.RUNNING, showRounds, builtInName)

            is TimerState.Paused -> running(state.snapshot, TimerStatus.PAUSED, showRounds, builtInName)

            TimerState.Finished -> TimerDisplay(
                workoutName = nameOf(selected, builtInName),
                status = TimerStatus.FINISHED,
                phaseName = null,
                timeText = formatTime(0),
                round = null,
                totalRounds = selected.rounds,
                nextPhaseName = null,
                countdownSeconds = null,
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

        private fun nameOf(workout: Workout, builtInName: (String) -> String?): String = workout.nameKey?.let(builtInName) ?: workout.name

        private fun running(state: TimerState.Running, status: TimerStatus, showRounds: Boolean, builtInName: (String) -> String?) = TimerDisplay(
            workoutName = nameOf(state.workout, builtInName),
            status = status,
            phaseName = state.currentPhase.label,
            timeText = formatTime(state.remainingMs),
            round = state.currentRound.takeIf { showRounds },
            totalRounds = state.workout.rounds,
            nextPhaseName = state.nextPhase?.label,
            countdownSeconds = null,
        )
    }
}
