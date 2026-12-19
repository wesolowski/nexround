package de.vexlano.nexround.service

import de.vexlano.nexround.domain.Phase
import de.vexlano.nexround.domain.PhaseType
import de.vexlano.nexround.domain.TimerState
import de.vexlano.nexround.domain.Workout
import org.junit.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LocaleRefreshPolicyTest {

    private val workout = Workout(
        name = "Boxen",
        phases = listOf(
            Phase(name = "Runde", durationMs = 180_000, type = PhaseType.WORK),
            Phase(name = "Pause", durationMs = 60_000, type = PhaseType.REST),
        ),
        rounds = null,
    )

    private val running = TimerState.Running(workout, 1, 0, 10_000)

    @Test
    fun `does not refresh on a tick within the same phase`() {
        assertFalse(LocaleRefreshPolicy.shouldRefresh(running, running.copy(remainingMs = 9_900)))
    }

    @Test
    fun `does not refresh on a countdown tick`() {
        assertFalse(LocaleRefreshPolicy.shouldRefresh(TimerState.Countdown(workout, 3_000), TimerState.Countdown(workout, 2_900)))
    }

    @Test
    fun `does not refresh while the state stays the same`() {
        assertFalse(LocaleRefreshPolicy.shouldRefresh(TimerState.Idle, TimerState.Idle))
        assertFalse(LocaleRefreshPolicy.shouldRefresh(TimerState.Paused(running), TimerState.Paused(running)))
    }

    @Test
    fun `refreshes when the timer is paused or resumed`() {
        assertTrue(LocaleRefreshPolicy.shouldRefresh(running, TimerState.Paused(running)))
        assertTrue(LocaleRefreshPolicy.shouldRefresh(TimerState.Paused(running), running))
    }

    @Test
    fun `refreshes when the timer starts, leaves the lead-in or finishes`() {
        assertTrue(LocaleRefreshPolicy.shouldRefresh(TimerState.Idle, TimerState.Countdown(workout, 3_000)))
        assertTrue(LocaleRefreshPolicy.shouldRefresh(TimerState.Countdown(workout, 100), running))
        assertTrue(LocaleRefreshPolicy.shouldRefresh(running, TimerState.Finished))
    }

    @Test
    fun `refreshes when a running timer enters another phase or round`() {
        assertTrue(LocaleRefreshPolicy.shouldRefresh(running, TimerState.Running(workout, 1, 1, 60_000)))
        assertTrue(LocaleRefreshPolicy.shouldRefresh(TimerState.Running(workout, 1, 1, 0), TimerState.Running(workout, 2, 0, 180_000)))
    }
}
