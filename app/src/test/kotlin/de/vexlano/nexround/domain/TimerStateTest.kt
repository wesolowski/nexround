package de.vexlano.nexround.domain

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TimerStateTest {

    private val round = Phase(name = "Runde", durationMs = 180_000, type = PhaseType.WORK)
    private val rest = Phase(name = "Pause", durationMs = 60_000, type = PhaseType.REST)
    private val boxing = Workout(name = "Boxen", phases = listOf(round, rest), rounds = null)
    private val running = TimerState.Running(boxing, 1, 0, 10_000)

    @Test
    fun `active workout is only known while counting down, running or paused`() {
        assertEquals(boxing, TimerState.Countdown(boxing, 1_000).activeWorkout)
        assertEquals(boxing, running.activeWorkout)
        assertEquals(boxing, TimerState.Paused(running).activeWorkout)
        assertNull(TimerState.Idle.activeWorkout)
        assertNull(TimerState.Finished.activeWorkout)
    }

    @Test
    fun `a workout is active while counting down, running or paused`() {
        assertTrue(TimerState.Countdown(boxing, 1_000).isActive)
        assertTrue(running.isActive)
        assertTrue(TimerState.Paused(running).isActive)
        assertFalse(TimerState.Idle.isActive)
        assertFalse(TimerState.Finished.isActive)
    }

    @Test
    fun `only the lead-in and a running timer count on their own`() {
        assertTrue(TimerState.Countdown(boxing, 1_000).isCounting)
        assertTrue(running.isCounting)
        assertFalse(TimerState.Paused(running).isCounting)
        assertFalse(TimerState.Idle.isCounting)
        assertFalse(TimerState.Finished.isCounting)
    }

    @Test
    fun `same phase means same round and same phase index, whatever the remaining time`() {
        assertTrue(running.isSamePhaseAs(running.copy(remainingMs = 1_000)))
        assertFalse(running.isSamePhaseAs(TimerState.Running(boxing, 1, 1, 10_000)))
        assertFalse(running.isSamePhaseAs(TimerState.Running(boxing, 2, 0, 10_000)))
    }
}
