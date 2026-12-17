package de.nexventus.nexround.ui.timer

import de.nexventus.nexround.domain.Phase
import de.nexventus.nexround.domain.PhaseType
import de.nexventus.nexround.domain.TimerState
import de.nexventus.nexround.domain.Workout
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TimerDisplayTest {

    private val round = Phase(name = "Runde", durationMs = 180_000, type = PhaseType.WORK, colorHex = "#E53935")
    private val rest = Phase(name = "Pause", durationMs = 60_000, type = PhaseType.REST, colorHex = "#43A047")
    private val boxing = Workout(name = "Boxen", phases = listOf(round, rest), rounds = null)
    private val finite = Workout(name = "Sparring", phases = listOf(round, rest), rounds = 3)

    @Test
    fun `formats remaining time as minutes and zero padded seconds`() {
        assertEquals("3:00", TimerDisplay.formatTime(180_000))
        assertEquals("0:05", TimerDisplay.formatTime(5_000))
        assertEquals("0:00", TimerDisplay.formatTime(0))
        assertEquals("12:34", TimerDisplay.formatTime(754_000))
        assertEquals("240:00", TimerDisplay.formatTime(4 * 60 * 60 * 1_000L))
    }

    @Test
    fun `rounds partial seconds up so zero only shows at the very end`() {
        assertEquals("3:00", TimerDisplay.formatTime(179_001))
        assertEquals("2:59", TimerDisplay.formatTime(179_000))
        assertEquals("0:01", TimerDisplay.formatTime(1))
    }

    @Test
    fun `converts phase hex color to opaque argb`() {
        assertEquals(0xFFE53935, TimerDisplay.argbOf("#E53935"))
        assertEquals(0xFF43A047, TimerDisplay.argbOf("#43a047"))
    }

    @Test
    fun `idle shows the selected workout ready to start with its first phase`() {
        val display = TimerDisplay.of(boxing, TimerState.Idle)

        assertEquals("Boxen", display.workoutName)
        assertEquals(TimerStatus.IDLE, display.status)
        assertEquals("Runde", display.phaseName)
        assertEquals("3:00", display.timeText)
        assertNull(display.round)
        assertNull(display.nextPhaseName)
        assertNull(display.countdownSeconds)
        assertNull(display.backgroundArgb)
        assertTrue(display.canStart)
        assertFalse(display.canPause)
        assertFalse(display.canResume)
        assertFalse(display.canStop)
        assertFalse(display.isActive)
    }

    @Test
    fun `countdown shows the whole seconds left and the first phase as next`() {
        val display = TimerDisplay.of(boxing, TimerState.Countdown(boxing, 4_200))

        assertEquals(TimerStatus.COUNTDOWN, display.status)
        assertEquals(5, display.countdownSeconds)
        assertEquals("Runde", display.nextPhaseName)
        assertNull(display.round)
        assertEquals(0xFFE53935, display.backgroundArgb)
        assertFalse(display.canStart)
        assertFalse(display.canPause)
        assertTrue(display.canStop)
        assertTrue(display.isActive)
    }

    @Test
    fun `running shows phase, remaining time, round and next phase`() {
        val display = TimerDisplay.of(boxing, TimerState.Running(boxing, 2, 0, 125_400))

        assertEquals(TimerStatus.RUNNING, display.status)
        assertEquals("Runde", display.phaseName)
        assertEquals("2:06", display.timeText)
        assertEquals(2, display.round)
        assertNull(display.totalRounds)
        assertEquals("Pause", display.nextPhaseName)
        assertNull(display.countdownSeconds)
        assertEquals(0xFFE53935, display.backgroundArgb)
        assertTrue(display.canPause)
        assertFalse(display.canResume)
        assertTrue(display.canStop)
        assertTrue(display.isActive)
    }

    @Test
    fun `endless workout wraps the next phase back to the first`() {
        val display = TimerDisplay.of(boxing, TimerState.Running(boxing, 7, 1, 30_000))

        assertEquals("Pause", display.phaseName)
        assertEquals("Runde", display.nextPhaseName)
        assertEquals(0xFF43A047, display.backgroundArgb)
    }

    @Test
    fun `last phase of a finite workout has no next phase and shows total rounds`() {
        val display = TimerDisplay.of(finite, TimerState.Running(finite, 3, 1, 10_000))

        assertEquals(3, display.round)
        assertEquals(3, display.totalRounds)
        assertNull(display.nextPhaseName)
    }

    @Test
    fun `paused keeps the frozen snapshot and offers resume`() {
        val display = TimerDisplay.of(boxing, TimerState.Paused(TimerState.Running(boxing, 1, 0, 90_000)))

        assertEquals(TimerStatus.PAUSED, display.status)
        assertEquals("Runde", display.phaseName)
        assertEquals("1:30", display.timeText)
        assertEquals(1, display.round)
        assertNull(display.backgroundArgb)
        assertFalse(display.canPause)
        assertTrue(display.canResume)
        assertTrue(display.canStop)
        assertTrue(display.isActive)
    }

    @Test
    fun `active state shows the workout from the timer, not the selected one`() {
        val display = TimerDisplay.of(boxing, TimerState.Running(finite, 1, 0, 10_000))

        assertEquals("Sparring", display.workoutName)
    }

    @Test
    fun `finished allows a new start`() {
        val display = TimerDisplay.of(finite, TimerState.Finished)

        assertEquals(TimerStatus.FINISHED, display.status)
        assertEquals("Sparring", display.workoutName)
        assertEquals("0:00", display.timeText)
        assertNull(display.phaseName)
        assertNull(display.nextPhaseName)
        assertTrue(display.canStart)
        assertFalse(display.canStop)
        assertFalse(display.isActive)
    }

    @Test
    fun `active workout is only known while counting down, running or paused`() {
        val running = TimerState.Running(boxing, 1, 0, 10_000)

        assertEquals(boxing, TimerDisplay.activeWorkout(TimerState.Countdown(boxing, 1_000)))
        assertEquals(boxing, TimerDisplay.activeWorkout(running))
        assertEquals(boxing, TimerDisplay.activeWorkout(TimerState.Paused(running)))
        assertNull(TimerDisplay.activeWorkout(TimerState.Idle))
        assertNull(TimerDisplay.activeWorkout(TimerState.Finished))
    }
}
