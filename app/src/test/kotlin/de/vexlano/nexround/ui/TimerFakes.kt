package de.vexlano.nexround.ui

import de.vexlano.nexround.domain.TimerState
import de.vexlano.nexround.domain.Workout
import de.vexlano.nexround.service.TimerConnection
import de.vexlano.nexround.service.TimerControls
import kotlinx.coroutines.flow.MutableStateFlow

/** A binding whose [controls] the test sets; records whether it was closed. */
class FakeConnection : TimerConnection {
    override val controls = MutableStateFlow<TimerControls?>(null)
    var closed = false

    override fun close() {
        closed = true
    }
}

/** Bound timer controls that record every call. */
class FakeTimer : TimerControls {
    override val state = MutableStateFlow<TimerState>(TimerState.Idle)
    val starts = mutableListOf<Pair<Workout, Long>>()
    val calls = mutableListOf<String>()

    override fun start(workout: Workout, leadInMs: Long) {
        starts += workout to leadInMs
    }

    override fun pause() {
        calls += "pause"
    }

    override fun resume() {
        calls += "resume"
    }

    override fun reset() {
        calls += "reset"
    }
}
