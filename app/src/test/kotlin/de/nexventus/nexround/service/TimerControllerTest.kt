package de.nexventus.nexround.service

import de.nexventus.nexround.domain.Phase
import de.nexventus.nexround.domain.PhaseType
import de.nexventus.nexround.domain.TimerState
import de.nexventus.nexround.domain.TimerState.Running
import de.nexventus.nexround.domain.Workout
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TimerControllerTest {

    private class FakeTimeSource(var now: Long = 0L) : TimeSource {
        override fun nowMs(): Long = now
    }

    private val tabata = Workout(
        name = "Tabata",
        phases = listOf(
            Phase(name = "Work", durationMs = 5_000, type = PhaseType.WORK, colorHex = "#FF0000"),
            Phase(name = "Rest", durationMs = 5_000, type = PhaseType.REST, colorHex = "#00FF00"),
        ),
        rounds = 3,
    )

    @Test
    fun `start puts controller into Running on the first phase`() {
        val time = FakeTimeSource(1_000)
        val controller = TimerController(time)

        controller.start(tabata)

        val state = controller.state.value
        assertTrue(state is Running)
        assertEquals(1, state.currentRound)
        assertEquals(0, state.currentPhaseIndex)
        assertEquals(5_000L, state.remainingMs)
    }

    @Test
    fun `tick applies the real elapsed delta`() {
        val time = FakeTimeSource(1_000)
        val controller = TimerController(time)
        controller.start(tabata)

        time.now = 3_000
        controller.tick()

        val state = controller.state.value as Running
        assertEquals(3_000L, state.remainingMs)
    }

    @Test
    fun `a large gap between ticks is recovered across phase boundaries`() {
        val time = FakeTimeSource(0)
        val controller = TimerController(time)
        controller.start(tabata)

        time.now = 7_500
        controller.tick()

        val state = controller.state.value as Running
        assertEquals(1, state.currentPhaseIndex)
        assertEquals(2_500L, state.remainingMs)
    }

    @Test
    fun `reset returns to Idle`() {
        val time = FakeTimeSource(0)
        val controller = TimerController(time)
        controller.start(tabata)

        controller.reset()

        assertEquals(TimerState.Idle, controller.state.value)
    }

    @Test
    fun `tick while paused does not advance`() {
        val time = FakeTimeSource(0)
        val controller = TimerController(time)
        controller.start(tabata)
        controller.pause()

        time.now = 10_000
        controller.tick()

        assertTrue(controller.state.value is de.nexventus.nexround.domain.TimerState.Paused)
    }

    @Test
    fun `resume does not count time spent paused`() {
        val time = FakeTimeSource(0)
        val controller = TimerController(time)
        controller.start(tabata)

        time.now = 2_000
        controller.tick()
        controller.pause()
        time.now = 9_000
        controller.resume()
        time.now = 9_500
        controller.tick()

        val state = controller.state.value as Running
        assertEquals(2_500L, state.remainingMs)
    }

    @Test
    fun `consuming the full duration reaches Finished`() {
        val time = FakeTimeSource(0)
        val controller = TimerController(time)
        controller.start(tabata)

        time.now = tabata.totalDurationMs!!
        controller.tick()

        assertEquals(TimerState.Finished, controller.state.value)
    }

    @Test
    fun `start with leadIn ticks through Countdown into Running`() {
        val time = FakeTimeSource(0)
        val controller = TimerController(time)
        controller.start(tabata, leadInMs = 5_000)

        assertEquals(TimerState.Countdown(tabata, 5_000), controller.state.value)

        time.now = 2_000
        controller.tick()
        assertEquals(TimerState.Countdown(tabata, 3_000), controller.state.value)

        time.now = 6_000
        controller.tick()
        val state = controller.state.value as Running
        assertEquals(0, state.currentPhaseIndex)
        assertEquals(4_000L, state.remainingMs)
    }

    @Test
    fun `pause during Countdown is ignored and the next tick uses the real delta`() {
        val time = FakeTimeSource(0)
        val controller = TimerController(time)
        controller.start(tabata, leadInMs = 5_000)

        time.now = 1_000
        controller.pause()
        assertEquals(TimerState.Countdown(tabata, 5_000), controller.state.value)

        time.now = 2_000
        controller.tick()
        assertEquals(TimerState.Countdown(tabata, 3_000), controller.state.value)
    }

    @Test
    fun `resume during Countdown does not drop elapsed time`() {
        val time = FakeTimeSource(0)
        val controller = TimerController(time)
        controller.start(tabata, leadInMs = 5_000)

        time.now = 1_500
        controller.resume()
        time.now = 2_000
        controller.tick()

        assertEquals(TimerState.Countdown(tabata, 3_000), controller.state.value)
    }

    @Test
    fun `resume while Running does not drop elapsed time`() {
        val time = FakeTimeSource(0)
        val controller = TimerController(time)
        controller.start(tabata)

        time.now = 1_000
        controller.tick()
        time.now = 1_500
        controller.resume()
        time.now = 2_000
        controller.tick()

        val state = controller.state.value as Running
        assertEquals(3_000L, state.remainingMs)
    }

    @Test
    fun `reset during Countdown returns to Idle`() {
        val time = FakeTimeSource(0)
        val controller = TimerController(time)
        controller.start(tabata, leadInMs = 5_000)

        controller.reset()

        assertEquals(TimerState.Idle, controller.state.value)
    }

    @Test
    fun `start during the countdown keeps the countdown`() {
        val time = FakeTimeSource(0)
        val controller = TimerController(time)
        controller.start(tabata, leadInMs = 5_000)
        time.now = 2_000
        controller.tick()
        val before = controller.state.value

        val started = controller.start(tabata, leadInMs = 5_000)

        assertFalse(started)
        assertEquals(before, controller.state.value)
    }

    @Test
    fun `start while running does not restart the workout`() {
        val time = FakeTimeSource(0)
        val controller = TimerController(time)
        controller.start(tabata)
        time.now = 7_000
        controller.tick()
        val before = controller.state.value

        val started = controller.start(tabata)

        assertFalse(started)
        assertEquals(before, controller.state.value)
    }

    @Test
    fun `start while paused keeps the paused workout`() {
        val time = FakeTimeSource(0)
        val controller = TimerController(time)
        controller.start(tabata)
        time.now = 2_000
        controller.tick()
        controller.pause()
        val before = controller.state.value

        val started = controller.start(tabata)

        assertFalse(started)
        assertEquals(before, controller.state.value)
    }

    @Test
    fun `start after finishing begins a new run`() {
        val time = FakeTimeSource(0)
        val controller = TimerController(time)
        controller.start(tabata)
        time.now = 30_000
        controller.tick()
        assertEquals(TimerState.Finished, controller.state.value)

        val started = controller.start(tabata)

        assertTrue(started)
        val state = controller.state.value as Running
        assertEquals(1, state.currentRound)
        assertEquals(5_000L, state.remainingMs)
    }
}
