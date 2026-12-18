package de.vexlano.nexround.ui

import de.vexlano.nexround.domain.Phase
import de.vexlano.nexround.domain.PhaseType
import de.vexlano.nexround.domain.TimerState
import de.vexlano.nexround.domain.Workout
import de.vexlano.nexround.ui.timer.TimerDisplay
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

    @Test
    fun `lead in uses the countdown of the workout`() {
        assertEquals(10_000L, MainDecisions.leadInMs(workout.copy(countdownSeconds = 10), defaultSeconds = 5))
        assertEquals(0L, MainDecisions.leadInMs(workout.copy(countdownSeconds = 0), defaultSeconds = 5))
    }

    @Test
    fun `lead in of a workout without its own countdown uses the default`() {
        assertEquals(20_000L, MainDecisions.leadInMs(workout, defaultSeconds = 20))
        assertEquals(0L, MainDecisions.leadInMs(workout, defaultSeconds = 0))
    }

    @Test
    fun `timer back arrow is shown exactly when the back gesture leaves the timer`() {
        val states = listOf(
            TimerState.Idle,
            TimerState.Countdown(workout, 3_000),
            running,
            TimerState.Paused(running),
            TimerState.Finished,
        )

        states.forEach { state ->
            val leaves = MainDecisions.back(state) != BackAction.IGNORE
            assertEquals(leaves, TimerDisplay.of(workout, state).canGoBack, "state $state")
        }
    }
}
