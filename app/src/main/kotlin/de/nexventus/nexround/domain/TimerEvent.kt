package de.nexventus.nexround.domain

sealed interface TimerEvent {

    data class Start(val workout: Workout) : TimerEvent

    data object Pause : TimerEvent

    data object Resume : TimerEvent

    data object Reset : TimerEvent

    data class Tick(val deltaMs: Long) : TimerEvent {
        init {
            require(deltaMs >= 0) { "Tick deltaMs must be non-negative (got $deltaMs)" }
        }
    }
}
