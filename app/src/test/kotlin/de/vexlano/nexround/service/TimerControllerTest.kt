package de.vexlano.nexround.service

import de.vexlano.nexround.domain.Phase
import de.vexlano.nexround.domain.PhaseType
import de.vexlano.nexround.domain.TimerState
import de.vexlano.nexround.domain.TimerState.Running
import de.vexlano.nexround.domain.Workout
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
            Phase(name = "Work", durationMs = 5_000, type = PhaseType.WORK),
            Phase(name = "Rest", durationMs = 5_000, type = PhaseType.REST),
        ),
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

        assertTrue(controller.state.value is de.vexlano.nexround.domain.TimerState.Paused)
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
    fun `the timer never finishes on its own and keeps counting rounds`() {
        val time = FakeTimeSource(0)
        val controller = TimerController(time)
        controller.start(tabata)

        time.now = 31_000
        controller.tick()

        val state = controller.state.value as Running
        assertEquals(4, state.currentRound)
        assertEquals(0, state.currentPhaseIndex)
        assertEquals(4_000L, state.remainingMs)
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
    fun `start after a reset begins a new run`() {
        val time = FakeTimeSource(0)
        val controller = TimerController(time)
        controller.start(tabata)
        time.now = 30_000
        controller.tick()
        controller.reset()
        assertEquals(TimerState.Idle, controller.state.value)

        val started = controller.start(tabata)

        assertTrue(started)
        val state = controller.state.value as Running
        assertEquals(1, state.currentRound)
        assertEquals(5_000L, state.remainingMs)
    }

    @Test
    fun `restore advances a running timer by the time elapsed since its anchor`() {
        val before = TimerController(FakeTimeSource(1_000))
        before.start(tabata)
        val saved = before.state.value
        val anchor = before.anchorMs

        val after = TimerController(FakeTimeSource(anchor + 7_000))
        assertTrue(after.restore(saved, anchor))

        val state = after.state.value as Running
        assertEquals(1, state.currentRound)
        assertEquals(1, state.currentPhaseIndex)
        assertEquals(3_000L, state.remainingMs)
    }

    @Test
    fun `restore crosses rounds when the gap spans several phases`() {
        val saved = Running(tabata, currentRound = 1, currentPhaseIndex = 0, remainingMs = 2_000)
        val controller = TimerController(FakeTimeSource(10_000 + 2_000 + 5_000 + 1_500))

        controller.restore(saved, 10_000)

        val state = controller.state.value as Running
        assertEquals(2, state.currentRound)
        assertEquals(0, state.currentPhaseIndex)
        assertEquals(3_500L, state.remainingMs)
    }

    @Test
    fun `restore of a countdown carries the elapsed time into the first phase`() {
        val saved = TimerState.Countdown(tabata, remainingMs = 3_000)
        val controller = TimerController(FakeTimeSource(5_000))

        controller.restore(saved, 1_000)

        val state = controller.state.value as Running
        assertEquals(0, state.currentPhaseIndex)
        assertEquals(4_000L, state.remainingMs)
    }

    @Test
    fun `restore keeps the workout running however long the process was dead`() {
        val saved = Running(tabata, currentRound = 3, currentPhaseIndex = 1, remainingMs = 1_000)
        val controller = TimerController(FakeTimeSource(10_000))

        controller.restore(saved, 0)

        val state = controller.state.value as Running
        assertEquals(4, state.currentRound)
        assertEquals(1, state.currentPhaseIndex)
        assertEquals(1_000L, state.remainingMs)
    }

    @Test
    fun `restore keeps a paused timer paused regardless of elapsed time`() {
        val paused = TimerState.Paused(Running(tabata, currentRound = 2, currentPhaseIndex = 0, remainingMs = 4_200))
        val controller = TimerController(FakeTimeSource(1_000_000))

        assertTrue(controller.restore(paused, 0))

        assertEquals(paused, controller.state.value)
    }

    @Test
    fun `resume after a paused restore continues from the paused remaining time`() {
        val paused = TimerState.Paused(Running(tabata, currentRound = 2, currentPhaseIndex = 0, remainingMs = 4_200))
        val time = FakeTimeSource(1_000_000)
        val controller = TimerController(time)
        controller.restore(paused, 0)

        controller.resume()
        time.now += 200
        controller.tick()

        assertEquals(4_000L, (controller.state.value as Running).remainingMs)
    }

    @Test
    fun `ticks after a restore count from the restore time`() {
        val saved = Running(tabata, currentRound = 1, currentPhaseIndex = 0, remainingMs = 5_000)
        val time = FakeTimeSource(2_000)
        val controller = TimerController(time)
        controller.restore(saved, 0)

        time.now += 500
        controller.tick()

        assertEquals(2_500L, (controller.state.value as Running).remainingMs)
    }

    @Test
    fun `restore is ignored while a timer is already active`() {
        val time = FakeTimeSource(0)
        val controller = TimerController(time)
        controller.start(tabata)
        val saved = Running(tabata, currentRound = 3, currentPhaseIndex = 1, remainingMs = 1_000)

        assertFalse(controller.restore(saved, 0))

        assertEquals(1, (controller.state.value as Running).currentRound)
    }

    @Test
    fun `restore rejects inactive states`() {
        val controller = TimerController(FakeTimeSource(0))

        assertFalse(controller.restore(TimerState.Idle, 0))
        assertEquals(TimerState.Idle, controller.state.value)
    }

    @Test
    fun `anchor follows the last tick`() {
        val time = FakeTimeSource(1_000)
        val controller = TimerController(time)
        controller.start(tabata)
        time.now = 1_800
        controller.tick()

        assertEquals(1_800L, controller.anchorMs)
    }

    private val window = AutoPausePolicy.AFTER_MS

    @Test
    fun `a timer keeps running until just before two hours without interaction`() {
        val time = FakeTimeSource(1_000)
        val controller = TimerController(time)
        controller.start(tabata)

        time.now = 1_000 + window - 1
        controller.tick()

        assertTrue(controller.state.value is Running)
    }

    @Test
    fun `a timer pauses itself two hours after the start`() {
        val time = FakeTimeSource(1_000)
        val controller = TimerController(time)
        controller.start(tabata)

        time.now = 1_000 + window
        controller.tick()

        assertEquals(TimerState.Paused(Running(tabata, currentRound = 721, currentPhaseIndex = 0, remainingMs = 5_000)), controller.state.value)
    }

    @Test
    fun `a tick far past the deadline pauses at the state of the deadline`() {
        val time = FakeTimeSource(1_000)
        val controller = TimerController(time)
        controller.start(tabata)
        time.now = 1_000 + window - 2_000
        controller.tick()

        time.now = 1_000 + window + 3_000
        controller.tick()

        assertEquals(TimerState.Paused(Running(tabata, currentRound = 721, currentPhaseIndex = 0, remainingMs = 5_000)), controller.state.value)
    }

    @Test
    fun `pause and resume restart the two hour window`() {
        val time = FakeTimeSource(0)
        val controller = TimerController(time)
        controller.start(tabata)
        time.now = window - 10_000
        controller.tick()
        controller.pause()
        time.now = window - 5_000
        controller.resume()

        time.now = window + 60_000
        controller.tick()
        assertTrue(controller.state.value is Running)

        time.now = window - 5_000 + window
        controller.tick()
        assertTrue(controller.state.value is TimerState.Paused)
    }

    @Test
    fun `start, pause and resume record the time of the interaction`() {
        val time = FakeTimeSource(1_000)
        val controller = TimerController(time)

        controller.start(tabata)
        assertEquals(1_000L, controller.lastInteractionMs)

        time.now = 4_000
        controller.tick()
        assertEquals(1_000L, controller.lastInteractionMs)

        controller.pause()
        assertEquals(4_000L, controller.lastInteractionMs)

        time.now = 9_000
        controller.resume()
        assertEquals(9_000L, controller.lastInteractionMs)
    }

    @Test
    fun `a timer resumed after the auto-pause runs another two hours`() {
        val time = FakeTimeSource(0)
        val controller = TimerController(time)
        controller.start(tabata)
        time.now = window
        controller.tick()
        val paused = controller.state.value as TimerState.Paused

        time.now = window + 60_000
        controller.resume()
        time.now = window + 60_000 + 3_000
        controller.tick()

        assertEquals(paused.snapshot.copy(remainingMs = 2_000), controller.state.value)
    }

    @Test
    fun `restore keeps the window of the last interaction`() {
        val saved = Running(tabata, currentRound = 1, currentPhaseIndex = 0, remainingMs = 4_000)
        val anchor = window - 500
        val controller = TimerController(FakeTimeSource(anchor + 60_000))

        assertTrue(controller.restore(saved, savedAnchorMs = anchor, savedLastInteractionMs = 0))

        assertEquals(TimerState.Paused(saved.copy(remainingMs = 3_500)), controller.state.value)
        assertEquals(0L, controller.lastInteractionMs)
    }

    @Test
    fun `restore caps a last interaction later than now`() {
        val saved = Running(tabata, currentRound = 1, currentPhaseIndex = 0, remainingMs = 4_000)
        val controller = TimerController(FakeTimeSource(5_000))

        controller.restore(saved, savedAnchorMs = 4_000, savedLastInteractionMs = 10 * window)

        assertEquals(5_000L, controller.lastInteractionMs)
    }

    @Test
    fun `restore within the window keeps the timer running`() {
        val saved = Running(tabata, currentRound = 1, currentPhaseIndex = 0, remainingMs = 4_000)
        val controller = TimerController(FakeTimeSource(window - 1))

        controller.restore(saved, savedAnchorMs = window - 1_001, savedLastInteractionMs = 0)

        assertEquals(saved.copy(remainingMs = 3_000), controller.state.value)
    }

    @Test
    fun `restore without a recorded interaction starts the window at the anchor`() {
        val saved = Running(tabata, currentRound = 1, currentPhaseIndex = 0, remainingMs = 4_000)
        val controller = TimerController(FakeTimeSource(10_000 + window))

        controller.restore(saved, 10_000)

        assertEquals(TimerState.Paused(saved.copy(currentRound = 721)), controller.state.value)
        assertEquals(10_000L, controller.lastInteractionMs)
    }

    @Test
    fun `a lead-in that outlasts the window is not stuck and pauses once running`() {
        val time = FakeTimeSource(0)
        val controller = TimerController(time)
        controller.start(tabata, leadInMs = window + 1_000)

        time.now = window + 500
        controller.tick()
        assertEquals(TimerState.Countdown(tabata, remainingMs = 500), controller.state.value)

        time.now = window + 2_000
        controller.tick()
        assertTrue(controller.state.value is Running)

        time.now = window + 2_100
        controller.tick()
        assertTrue(controller.state.value is TimerState.Paused)
    }
}
