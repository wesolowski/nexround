package de.vexlano.nexround.service

import de.vexlano.nexround.domain.Phase
import de.vexlano.nexround.domain.PhaseType
import de.vexlano.nexround.domain.TimerState
import de.vexlano.nexround.domain.Workout
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ServiceStartPolicyTest {

    private val workout = Workout(
        name = "Boxen",
        phases = listOf(Phase(name = "Runde", durationMs = 180_000, type = PhaseType.WORK)),
        rounds = null,
    )

    private val running = TimerState.Running(workout, currentRound = 1, currentPhaseIndex = 0, remainingMs = 10_000)

    @Test
    fun `start command after a restore without an active timer stops the service`() {
        assertTrue(ServiceStartPolicy.stopsOnStartCommand(restoreCompleted = true, state = TimerState.Idle))
    }

    @Test
    fun `start command after a restore that finished the workout stops the service`() {
        assertTrue(ServiceStartPolicy.stopsOnStartCommand(restoreCompleted = true, state = TimerState.Finished))
    }

    @Test
    fun `start command with an active timer keeps the service`() {
        listOf(running, TimerState.Paused(running), TimerState.Countdown(workout, 5_000)).forEach {
            assertFalse(ServiceStartPolicy.stopsOnStartCommand(restoreCompleted = true, state = it))
        }
    }

    @Test
    fun `start command before the restore has completed keeps the service`() {
        assertFalse(ServiceStartPolicy.stopsOnStartCommand(restoreCompleted = false, state = TimerState.Idle))
    }

    @Test
    fun `restored running timer or lead-in enters the foreground and runs`() {
        assertEquals(RestoreAction.PROMOTE_AND_RUN, ServiceStartPolicy.afterRestore(running, isStarted = false))
        assertEquals(RestoreAction.PROMOTE_AND_RUN, ServiceStartPolicy.afterRestore(TimerState.Countdown(workout, 5_000), isStarted = true))
    }

    @Test
    fun `restored paused timer enters the foreground without running`() {
        assertEquals(RestoreAction.PROMOTE, ServiceStartPolicy.afterRestore(TimerState.Paused(running), isStarted = false))
    }

    @Test
    fun `workout finished during the restore is cleared and the service stops`() {
        assertEquals(RestoreAction.FINISH, ServiceStartPolicy.afterRestore(TimerState.Finished, isStarted = false))
        assertEquals(RestoreAction.FINISH, ServiceStartPolicy.afterRestore(TimerState.Finished, isStarted = true))
    }

    @Test
    fun `nothing to restore stops a started service and leaves a bound one alone`() {
        assertEquals(RestoreAction.STOP, ServiceStartPolicy.afterRestore(TimerState.Idle, isStarted = true))
        assertEquals(RestoreAction.NONE, ServiceStartPolicy.afterRestore(TimerState.Idle, isStarted = false))
    }
}
