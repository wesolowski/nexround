package de.nexventus.nexround.service

import de.nexventus.nexround.domain.Phase
import de.nexventus.nexround.domain.PhaseType
import de.nexventus.nexround.domain.TimerState
import de.nexventus.nexround.domain.Workout
import org.junit.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WakeLockPolicyTest {

    private val workout = Workout(
        name = "Boxen",
        phases = listOf(Phase(name = "Runde", durationMs = 180_000, type = PhaseType.WORK, colorHex = "#FF0000")),
        rounds = null,
    )

    private val running = TimerState.Running(workout, 1, 0, 10_000)

    @Test
    fun `holds the wake lock while counting down or running`() {
        assertTrue(WakeLockPolicy.shouldHold(TimerState.Countdown(workout, 5_000)))
        assertTrue(WakeLockPolicy.shouldHold(running))
    }

    @Test
    fun `releases the wake lock when paused, finished or idle`() {
        assertFalse(WakeLockPolicy.shouldHold(TimerState.Paused(running)))
        assertFalse(WakeLockPolicy.shouldHold(TimerState.Finished))
        assertFalse(WakeLockPolicy.shouldHold(TimerState.Idle))
    }
}
