package de.vexlano.nexround.ui.timer

import de.vexlano.nexround.domain.TimeFormat
import de.vexlano.nexround.domain.TimerState
import de.vexlano.nexround.domain.Workout

enum class TimerStatus { IDLE, COUNTDOWN, RUNNING, PAUSED }

/**
 * Everything the timer screen renders, derived from a [TimerState] by [of].
 * [phaseName] and [nextPhaseName] are only set for phases the user named; [round] is `null` when hidden.
 * [isActive] is `true` while a workout is in progress (see [TimerState.isActive]); the screen stays on
 * and navigating away is blocked.
 */
data class TimerDisplay(
    val workoutName: String,
    val status: TimerStatus,
    val phaseName: String?,
    val timeText: String,
    val round: Int?,
    val nextPhaseName: String?,
    val countdownSeconds: Int?,
    val isActive: Boolean,
) {
    val canStart: Boolean get() = !isActive
    val canPause: Boolean get() = status == TimerStatus.RUNNING
    val canResume: Boolean get() = status == TimerStatus.PAUSED
    val canStop: Boolean get() = isActive

    /** `true` when back leaves the timer, so the back arrow is shown; hidden while a workout is in progress. */
    val canGoBack: Boolean get() = !isActive

    companion object {

        /**
         * Maps [state] to a display model. [selected] is shown while idle;
         * an active [state] always shows its own workout. The round counter is hidden unless [showRounds].
         * The workout is titled like in the list (see [Workout.titleWith]).
         */
        fun of(selected: Workout, state: TimerState, showRounds: Boolean = true, builtInName: (String) -> String? = { null }): TimerDisplay = when (state) {
            TimerState.Idle -> TimerDisplay(
                workoutName = selected.titleWith(builtInName),
                status = TimerStatus.IDLE,
                phaseName = selected.phases[0].label,
                timeText = TimeFormat.clock(selected.phases[0].durationMs),
                round = null,
                nextPhaseName = null,
                countdownSeconds = null,
                isActive = state.isActive,
            )

            is TimerState.Countdown -> TimerDisplay(
                workoutName = state.workout.titleWith(builtInName),
                status = TimerStatus.COUNTDOWN,
                phaseName = null,
                timeText = TimeFormat.clock(state.workout.phases[0].durationMs),
                round = null,
                nextPhaseName = state.workout.phases[0].label,
                countdownSeconds = state.remainingSeconds.toInt(),
                isActive = state.isActive,
            )

            is TimerState.Running -> running(state, TimerStatus.RUNNING, showRounds, builtInName)

            is TimerState.Paused -> running(state.snapshot, TimerStatus.PAUSED, showRounds, builtInName)
        }

        private fun running(state: TimerState.Running, status: TimerStatus, showRounds: Boolean, builtInName: (String) -> String?) = TimerDisplay(
            workoutName = state.workout.titleWith(builtInName),
            status = status,
            phaseName = state.currentPhase.label,
            timeText = TimeFormat.clock(state.remainingMs),
            round = state.currentRound.takeIf { showRounds },
            nextPhaseName = state.nextPhase.label,
            countdownSeconds = null,
            isActive = state.isActive,
        )
    }
}
