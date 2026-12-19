package de.vexlano.nexround.service

import de.vexlano.nexround.domain.TimerEngine
import de.vexlano.nexround.domain.TimerEvent.Pause
import de.vexlano.nexround.domain.TimerEvent.Reset
import de.vexlano.nexround.domain.TimerEvent.Resume
import de.vexlano.nexround.domain.TimerEvent.Start
import de.vexlano.nexround.domain.TimerEvent.Tick
import de.vexlano.nexround.domain.TimerState
import de.vexlano.nexround.domain.Workout
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Drives a [TimerEngine] from real elapsed time and exposes the current
 * [TimerState] as a [StateFlow]. Pure Kotlin, no Android dependencies, so the
 * timing behaviour is unit-testable via an injected [TimeSource].
 *
 * Each [tick] feeds the *actually* elapsed delta into the engine, so a long gap
 * between ticks (e.g. Doze) is recovered correctly across phase boundaries.
 */
class TimerController(
    private val timeSource: TimeSource,
    private val engine: TimerEngine = TimerEngine(),
) {
    private val _state = MutableStateFlow<TimerState>(TimerState.Idle)
    val state: StateFlow<TimerState> = _state.asStateFlow()

    private var lastTickMs: Long = 0L

    /** Time-source reading the current [state] refers to; persisted together with it. */
    val anchorMs: Long get() = lastTickMs

    /**
     * Time-source reading of the last start, pause or resume; persisted together with [state].
     * A counting timer pauses on its own at [AutoPausePolicy.deadlineMs] of this reading.
     */
    var lastInteractionMs: Long = 0L
        private set

    /**
     * Rebuilds an active timer from [saved], the state at time-source reading [savedAnchorMs].
     * A counting-down or running timer is advanced by the time elapsed since then; a paused
     * timer stays paused. [savedLastInteractionMs] keeps the auto-pause window: a timer whose
     * window ended while the process was dead is paused at the state it had at the deadline.
     * Only applies while idle; returns `true` when the state was restored.
     */
    fun restore(saved: TimerState, savedAnchorMs: Long, savedLastInteractionMs: Long = savedAnchorMs): Boolean {
        if (_state.value !is TimerState.Idle) return false
        if (!saved.isActive) return false
        val now = timeSource.nowMs()
        lastInteractionMs = savedLastInteractionMs.coerceAtMost(now)
        lastTickMs = now
        _state.value = if (saved.isCounting) advance(saved, savedAnchorMs.coerceAtMost(now), now) else saved
        return true
    }

    /**
     * Starts [workout] when idle and returns `true`. While a workout is
     * counting down, running or paused the state is left unchanged and `false` is returned.
     */
    fun start(workout: Workout, leadInMs: Long = 0): Boolean {
        val current = _state.value
        if (current.isActive) return false
        lastTickMs = timeSource.nowMs()
        lastInteractionMs = lastTickMs
        _state.value = engine.reduce(TimerState.Idle, Start(workout, leadInMs))
        return true
    }

    /**
     * Advances a counting timer by the time elapsed since the last tick. When the auto-pause
     * deadline (see [AutoPausePolicy]) lies within that time, the timer is advanced up to the
     * deadline and paused there.
     */
    fun tick() {
        val current = _state.value
        if (!current.isCounting) return
        val now = timeSource.nowMs()
        val from = lastTickMs
        lastTickMs = now
        if (now <= from) return
        _state.value = advance(current, from, now)
    }

    /** Pauses a running timer; counts as an interaction and restarts the auto-pause window. */
    fun pause() {
        lastInteractionMs = timeSource.nowMs()
        _state.value = engine.reduce(_state.value, Pause)
    }

    /** Resumes a paused timer; counts as an interaction and restarts the auto-pause window. */
    fun resume() {
        val now = timeSource.nowMs()
        lastInteractionMs = now
        if (_state.value is TimerState.Paused) lastTickMs = now
        _state.value = engine.reduce(_state.value, Resume)
    }

    private fun advance(state: TimerState, from: Long, now: Long): TimerState {
        val deadline = AutoPausePolicy.deadlineMs(lastInteractionMs)
        if (now < deadline) return engine.reduce(state, Tick(now - from))
        val atDeadline = engine.reduce(state, Tick((deadline - from).coerceAtLeast(0)))
        val paused = engine.reduce(atDeadline, Pause)
        if (paused is TimerState.Paused) return paused
        return engine.reduce(atDeadline, Tick(now - maxOf(from, deadline)))
    }

    fun reset() {
        _state.value = engine.reduce(_state.value, Reset)
    }
}
