package de.nexventus.nexround.service

import de.nexventus.nexround.domain.TimerEngine
import de.nexventus.nexround.domain.TimerEvent.Pause
import de.nexventus.nexround.domain.TimerEvent.Reset
import de.nexventus.nexround.domain.TimerEvent.Resume
import de.nexventus.nexround.domain.TimerEvent.Start
import de.nexventus.nexround.domain.TimerEvent.Tick
import de.nexventus.nexround.domain.TimerState
import de.nexventus.nexround.domain.TimerState.Countdown
import de.nexventus.nexround.domain.TimerState.Running
import de.nexventus.nexround.domain.Workout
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

    /**
     * Starts [workout] when idle or finished and returns `true`. While a workout is
     * counting down, running or paused the state is left unchanged and `false` is returned.
     */
    fun start(workout: Workout, leadInMs: Long = 0): Boolean {
        val current = _state.value
        if (current !is TimerState.Idle && current !is TimerState.Finished) return false
        lastTickMs = timeSource.nowMs()
        _state.value = engine.reduce(TimerState.Idle, Start(workout, leadInMs))
        return true
    }

    fun tick() {
        val current = _state.value
        if (current !is Running && current !is Countdown) return
        val now = timeSource.nowMs()
        val delta = now - lastTickMs
        lastTickMs = now
        if (delta <= 0) return
        _state.value = engine.reduce(current, Tick(delta))
    }

    fun pause() {
        _state.value = engine.reduce(_state.value, Pause)
    }

    fun resume() {
        if (_state.value is TimerState.Paused) lastTickMs = timeSource.nowMs()
        _state.value = engine.reduce(_state.value, Resume)
    }

    fun reset() {
        _state.value = engine.reduce(_state.value, Reset)
    }
}
