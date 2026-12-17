package de.nexventus.nexround.domain

sealed interface TimerEvent {

    /**
     * Starts [workout]. A positive [leadInMs] runs a countdown of that length
     * before the first phase begins.
     */
    data class Start(val workout: Workout, val leadInMs: Long = 0) : TimerEvent {
        init {
            require(leadInMs >= 0) { "Start leadInMs must be non-negative (got $leadInMs)" }
        }
    }

    data object Pause : TimerEvent

    data object Resume : TimerEvent

    data object Reset : TimerEvent

    data class Tick(val deltaMs: Long) : TimerEvent {
        init {
            require(deltaMs >= 0) { "Tick deltaMs must be non-negative (got $deltaMs)" }
        }
    }
}
