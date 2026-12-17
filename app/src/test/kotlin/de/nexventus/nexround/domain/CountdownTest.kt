package de.nexventus.nexround.domain

import org.junit.Test
import kotlin.test.assertEquals

class CountdownTest {

    private val workout = Workout(
        name = "Boxen",
        phases = listOf(Phase(name = "Runde", durationMs = 180_000, type = PhaseType.WORK, colorHex = "#FF0000")),
        rounds = null,
    )

    private fun secondsFor(remainingMs: Long) = TimerState.Countdown(workout, remainingMs).remainingSeconds

    @Test
    fun `remaining seconds round up to the displayed second`() {
        assertEquals(5L, secondsFor(5_000))
        assertEquals(5L, secondsFor(4_001))
        assertEquals(4L, secondsFor(4_000))
        assertEquals(3L, secondsFor(2_900))
        assertEquals(1L, secondsFor(1))
    }
}
