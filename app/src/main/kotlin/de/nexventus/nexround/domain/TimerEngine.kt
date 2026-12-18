package de.nexventus.nexround.domain

import de.nexventus.nexround.domain.TimerEvent.Pause
import de.nexventus.nexround.domain.TimerEvent.Reset
import de.nexventus.nexround.domain.TimerEvent.Resume
import de.nexventus.nexround.domain.TimerEvent.Start
import de.nexventus.nexround.domain.TimerEvent.Tick
import de.nexventus.nexround.domain.TimerState.Countdown
import de.nexventus.nexround.domain.TimerState.Finished
import de.nexventus.nexround.domain.TimerState.Idle
import de.nexventus.nexround.domain.TimerState.Paused
import de.nexventus.nexround.domain.TimerState.Running

class TimerEngine {

    fun reduce(state: TimerState, event: TimerEvent): TimerState = when (state) {
        is Idle -> reduceIdle(event)
        is Countdown -> reduceCountdown(state, event)
        is Running -> reduceRunning(state, event)
        is Paused -> reducePaused(state, event)
        is Finished -> reduceFinished(event)
    }

    private fun reduceIdle(event: TimerEvent): TimerState = when (event) {
        is Start -> if (event.leadInMs > 0) {
            Countdown(event.workout, event.leadInMs)
        } else {
            firstPhase(event.workout)
        }

        else -> Idle
    }

    private fun reduceCountdown(state: Countdown, event: TimerEvent): TimerState = when (event) {
        is Tick -> applyCountdownTick(state, event.deltaMs)
        is Reset -> Idle
        is Start, is Pause, is Resume -> state
    }

    private fun applyCountdownTick(state: Countdown, deltaMs: Long): TimerState {
        val newRemaining = state.remainingMs - deltaMs
        if (newRemaining > 0) {
            return state.copy(remainingMs = newRemaining)
        }
        return applyTick(firstPhase(state.workout), -newRemaining)
    }

    private fun firstPhase(workout: Workout): Running = Running(
        workout = workout,
        currentRound = 1,
        currentPhaseIndex = 0,
        remainingMs = workout.phases[0].durationMs,
    )

    private fun reduceRunning(state: Running, event: TimerEvent): TimerState = when (event) {
        is Tick -> applyTick(state, event.deltaMs)
        is Pause -> Paused(state)
        is Reset -> Idle
        is Start, is Resume -> state
    }

    private fun reducePaused(state: Paused, event: TimerEvent): TimerState = when (event) {
        is Resume -> state.snapshot
        is Reset -> Idle
        else -> state
    }

    private fun reduceFinished(event: TimerEvent): TimerState = when (event) {
        is Reset -> Idle
        else -> Finished
    }

    private tailrec fun applyTick(state: Running, deltaMs: Long): TimerState {
        if (deltaMs <= 0) return state
        val newRemaining = state.remainingMs - deltaMs
        if (newRemaining > 0) {
            return state.copy(remainingMs = newRemaining)
        }
        val overflow = -newRemaining
        val advanced = advanceToNextPhase(state) ?: return Finished
        return applyTick(advanced, overflow)
    }

    private fun advanceToNextPhase(state: Running): Running? {
        val nextPhaseIndex = state.currentPhaseIndex + 1
        if (nextPhaseIndex < state.workout.phases.size) {
            return state.copy(
                currentPhaseIndex = nextPhaseIndex,
                remainingMs = state.workout.phases[nextPhaseIndex].durationMs,
            )
        }
        val nextRound = state.currentRound + 1
        val rounds = state.workout.rounds
        if (rounds == null || nextRound <= rounds) {
            return state.copy(
                currentRound = nextRound,
                currentPhaseIndex = 0,
                remainingMs = state.workout.phases[0].durationMs,
            )
        }
        return null
    }
}
