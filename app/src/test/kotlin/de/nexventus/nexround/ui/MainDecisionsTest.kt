package de.nexventus.nexround.ui

import de.nexventus.nexround.domain.Phase
import de.nexventus.nexround.domain.PhaseType
import de.nexventus.nexround.domain.TimerState
import de.nexventus.nexround.domain.Workout
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MainDecisionsTest {

    private val workout = Workout(
        name = "Boxen",
        phases = listOf(Phase(name = "Runde", durationMs = 180_000, type = PhaseType.WORK, colorHex = "#E53935")),
        rounds = null,
    )
    private val running = TimerState.Running(workout, 1, 0, 10_000)

    @Test
    fun `start is allowed only when idle or finished`() {
        assertTrue(MainDecisions.canStart(TimerState.Idle))
        assertTrue(MainDecisions.canStart(TimerState.Finished))
        assertFalse(MainDecisions.canStart(TimerState.Countdown(workout, 3_000)))
        assertFalse(MainDecisions.canStart(running))
        assertFalse(MainDecisions.canStart(TimerState.Paused(running)))
    }

    @Test
    fun `back is ignored while a workout is in progress`() {
        assertEquals(BackAction.IGNORE, MainDecisions.back(TimerState.Countdown(workout, 3_000)))
        assertEquals(BackAction.IGNORE, MainDecisions.back(running))
        assertEquals(BackAction.IGNORE, MainDecisions.back(TimerState.Paused(running)))
    }

    @Test
    fun `back from idle returns to the list`() {
        assertEquals(BackAction.TO_LIST, MainDecisions.back(TimerState.Idle))
    }

    @Test
    fun `back from finished resets the timer and returns to the list`() {
        assertEquals(BackAction.RESET_AND_TO_LIST, MainDecisions.back(TimerState.Finished))
    }
}
