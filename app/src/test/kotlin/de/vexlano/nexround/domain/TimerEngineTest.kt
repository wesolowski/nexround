package de.vexlano.nexround.domain

import de.vexlano.nexround.domain.TimerEvent.Pause
import de.vexlano.nexround.domain.TimerEvent.Reset
import de.vexlano.nexround.domain.TimerEvent.Resume
import de.vexlano.nexround.domain.TimerEvent.Start
import de.vexlano.nexround.domain.TimerEvent.Tick
import de.vexlano.nexround.domain.TimerState.Countdown
import de.vexlano.nexround.domain.TimerState.Idle
import de.vexlano.nexround.domain.TimerState.Paused
import de.vexlano.nexround.domain.TimerState.Running
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class TimerEngineTest {

    private val engine = TimerEngine()

    private fun phase(name: String, durationMs: Long, type: PhaseType = PhaseType.WORK) = Phase(name = name, durationMs = durationMs, type = type)

    private val tabataExtreme = Workout(
        name = "Tabata extreme",
        phases = listOf(
            phase("Work", 5_000, PhaseType.WORK),
            phase("Rest", 5_000, PhaseType.REST),
        ),
    )

    private val rafalsWorkout = Workout(
        name = "Rafals Workout",
        phases = listOf(
            phase("Fitness", 180_000, PhaseType.WORK),
            phase("Schattenboxen", 120_000, PhaseType.WORK),
            phase("Hampelmaenner", 60_000, PhaseType.WORK),
            phase("Pause", 30_000, PhaseType.REST),
        ),
    )

    @Test
    fun `Idle plus Start equals Running first phase first round`() {
        val state = engine.reduce(Idle, Start(tabataExtreme))
        assertTrue(state is Running)
        assertEquals(1, state.currentRound)
        assertEquals(0, state.currentPhaseIndex)
        assertEquals(5_000L, state.remainingMs)
    }

    @Test
    fun `Tick within phase reduces remainingMs`() {
        val initial = engine.reduce(Idle, Start(tabataExtreme)) as Running
        val ticked = engine.reduce(initial, Tick(2_000)) as Running
        assertEquals(3_000L, ticked.remainingMs)
        assertEquals(0, ticked.currentPhaseIndex)
    }

    @Test
    fun `Tick consuming full phase advances to next phase`() {
        val initial = engine.reduce(Idle, Start(tabataExtreme)) as Running
        val ticked = engine.reduce(initial, Tick(5_000)) as Running
        assertEquals(1, ticked.currentPhaseIndex)
        assertEquals(5_000L, ticked.remainingMs)
    }

    @Test
    fun `Tick with overflow distributes across phases`() {
        val initial = engine.reduce(Idle, Start(tabataExtreme)) as Running
        val ticked = engine.reduce(initial, Tick(7_500)) as Running
        assertEquals(1, ticked.currentPhaseIndex)
        assertEquals(2_500L, ticked.remainingMs)
    }

    @Test
    fun `Round transition advances to round 2 phase 0`() {
        var state: TimerState = engine.reduce(Idle, Start(tabataExtreme))
        state = engine.reduce(state, Tick(10_000))
        val running = state as Running
        assertEquals(2, running.currentRound)
        assertEquals(0, running.currentPhaseIndex)
        assertEquals(5_000L, running.remainingMs)
    }

    @Test
    fun `Last phase consumed starts the next round instead of finishing`() {
        var state: TimerState = engine.reduce(Idle, Start(tabataExtreme))
        state = engine.reduce(state, Tick(3 * tabataExtreme.roundDurationMs))
        val running = state as Running
        assertEquals(4, running.currentRound)
        assertEquals(0, running.currentPhaseIndex)
        assertEquals(5_000L, running.remainingMs)
    }

    @Test
    fun `Tabata extreme runs full cycle via 100ms ticks without drift`() {
        var state: TimerState = engine.reduce(Idle, Start(tabataExtreme))
        val tickCount = (3 * tabataExtreme.roundDurationMs / 100).toInt()
        repeat(tickCount) {
            state = engine.reduce(state, Tick(100))
        }
        assertEquals(Running(tabataExtreme, currentRound = 4, currentPhaseIndex = 0, remainingMs = 5_000), state)
    }

    @Test
    fun `Pause and Resume preserve remainingMs exactly`() {
        val initial = engine.reduce(Idle, Start(tabataExtreme)) as Running
        val ticked = engine.reduce(initial, Tick(2_300)) as Running
        val paused = engine.reduce(ticked, Pause) as Paused
        val resumed = engine.reduce(paused, Resume) as Running
        assertEquals(2_700L, resumed.remainingMs)
        assertEquals(0, resumed.currentPhaseIndex)
    }

    @Test
    fun `Pause then Tick is ignored`() {
        val initial = engine.reduce(Idle, Start(tabataExtreme)) as Running
        val paused = engine.reduce(initial, Pause)
        val tickedWhilePaused = engine.reduce(paused, Tick(10_000))
        assertEquals(paused, tickedWhilePaused)
    }

    @Test
    fun `Reset from Running returns Idle`() {
        val state = engine.reduce(Idle, Start(tabataExtreme))
        assertEquals(Idle, engine.reduce(state, Reset))
    }

    @Test
    fun `Reset from Paused returns Idle`() {
        val running = engine.reduce(Idle, Start(tabataExtreme))
        val paused = engine.reduce(running, Pause)
        assertEquals(Idle, engine.reduce(paused, Reset))
    }

    @Test
    fun `Start after Reset mid-workout begins at first phase of round 1`() {
        var state: TimerState = engine.reduce(Idle, Start(tabataExtreme))
        state = engine.reduce(state, Tick(12_000))
        state = engine.reduce(state, Pause)
        state = engine.reduce(state, Reset)
        val restarted = engine.reduce(state, Start(tabataExtreme))
        assertTrue(restarted is Running)
        assertEquals(1, restarted.currentRound)
        assertEquals(0, restarted.currentPhaseIndex)
        assertEquals(5_000L, restarted.remainingMs)
    }

    @Test
    fun `Rafals Workout round duration equals expected`() {
        val expectedMs = 180_000L + 120_000 + 60_000 + 30_000
        assertEquals(expectedMs, rafalsWorkout.roundDurationMs)
    }

    @Test
    fun `Rafals Workout keeps running after five rounds`() {
        var state: TimerState = engine.reduce(Idle, Start(rafalsWorkout))
        state = engine.reduce(state, Tick(5 * rafalsWorkout.roundDurationMs))
        assertEquals(Running(rafalsWorkout, currentRound = 6, currentPhaseIndex = 0, remainingMs = 180_000), state)
    }

    @Test
    fun `Multiple rapid Pause Resume preserves time`() {
        var state: TimerState = engine.reduce(Idle, Start(tabataExtreme))
        repeat(10) {
            state = engine.reduce(state, Tick(100))
            state = engine.reduce(state, Pause)
            state = engine.reduce(state, Resume)
        }
        val running = state as Running
        assertEquals(4_000L, running.remainingMs)
    }

    @Test
    fun `Phase with duration less than 1s throws`() {
        assertFailsWith<IllegalArgumentException> {
            Phase(name = "Too short", durationMs = 500, type = PhaseType.WORK)
        }
    }

    @Test
    fun `Workout with empty phases throws`() {
        assertFailsWith<IllegalArgumentException> {
            Workout(name = "Bad", phases = emptyList())
        }
    }

    @Test
    fun `Tick with zero deltaMs is identity`() {
        val initial = engine.reduce(Idle, Start(tabataExtreme)) as Running
        val ticked = engine.reduce(initial, Tick(0))
        assertEquals(initial, ticked)
    }

    @Test
    fun `Negative Tick deltaMs throws`() {
        assertFailsWith<IllegalArgumentException> {
            Tick(-100)
        }
    }

    @Test
    fun `Running nextPhase wraps to first phase of next round`() {
        var state: TimerState = engine.reduce(Idle, Start(tabataExtreme))
        state = engine.reduce(state, Tick(10_000))
        val running = state as Running
        assertEquals(2, running.currentRound)
        assertEquals("Work", running.currentPhase.name)
        assertEquals("Rest", running.workout.phases[1].name)
    }

    private val endless = Workout(
        name = "Endless",
        phases = listOf(
            phase("Work", 5_000, PhaseType.WORK),
            phase("Rest", 5_000, PhaseType.REST),
        ),
    )

    @Test
    fun `Endless workout never finishes on huge Tick`() {
        var state: TimerState = engine.reduce(Idle, Start(endless))
        state = engine.reduce(state, Tick(1_000_000))
        assertTrue(state is Running)
        assertTrue(state.currentRound > 1)
        assertEquals(101, state.currentRound)
        assertEquals(0, state.currentPhaseIndex)
        assertEquals(5_000L, state.remainingMs)
    }

    @Test
    fun `Endless workout nextPhase wraps in last phase`() {
        var state: TimerState = engine.reduce(Idle, Start(endless))
        state = engine.reduce(state, Tick(6_000))
        val running = state as Running
        assertEquals(1, running.currentPhaseIndex)
        assertEquals("Work", running.nextPhase.name)
    }

    @Test
    fun `Start with leadIn enters Countdown`() {
        val state = engine.reduce(Idle, Start(tabataExtreme, leadInMs = 5_000))
        assertEquals(Countdown(tabataExtreme, 5_000), state)
    }

    @Test
    fun `Start without leadIn enters Running directly`() {
        val state = engine.reduce(Idle, Start(tabataExtreme, leadInMs = 0))
        assertTrue(state is Running)
        assertEquals(1, state.currentRound)
        assertEquals(0, state.currentPhaseIndex)
        assertEquals(5_000L, state.remainingMs)
    }

    @Test
    fun `Countdown Tick counts down`() {
        val countdown = engine.reduce(Idle, Start(tabataExtreme, leadInMs = 5_000))
        assertEquals(Countdown(tabataExtreme, 3_000), engine.reduce(countdown, Tick(2_000)))
    }

    @Test
    fun `Countdown Tick reaching zero enters Running with overflow`() {
        val countdown = engine.reduce(Idle, Start(tabataExtreme, leadInMs = 5_000))
        val state = engine.reduce(countdown, Tick(6_000))
        assertTrue(state is Running)
        assertEquals(1, state.currentRound)
        assertEquals(0, state.currentPhaseIndex)
        assertEquals(4_000L, state.remainingMs)
    }

    @Test
    fun `Countdown Tick exactly zero enters Running at full phase`() {
        val countdown = engine.reduce(Idle, Start(tabataExtreme, leadInMs = 5_000))
        val state = engine.reduce(countdown, Tick(5_000)) as Running
        assertEquals(0, state.currentPhaseIndex)
        assertEquals(5_000L, state.remainingMs)
    }

    @Test
    fun `Countdown overflow crosses phase boundaries`() {
        val countdown = engine.reduce(Idle, Start(tabataExtreme, leadInMs = 5_000))
        val state = engine.reduce(countdown, Tick(12_500)) as Running
        assertEquals(1, state.currentPhaseIndex)
        assertEquals(2_500L, state.remainingMs)
    }

    @Test
    fun `Countdown overflow into endless workout keeps running`() {
        val countdown = engine.reduce(Idle, Start(endless, leadInMs = 5_000))
        val state = engine.reduce(countdown, Tick(5_000 + 22_500)) as Running
        assertEquals(3, state.currentRound)
        assertEquals(0, state.currentPhaseIndex)
        assertEquals(2_500L, state.remainingMs)
    }

    @Test
    fun `Countdown Reset returns Idle`() {
        val countdown = engine.reduce(Idle, Start(tabataExtreme, leadInMs = 5_000))
        assertEquals(Idle, engine.reduce(countdown, Reset))
    }

    @Test
    fun `Countdown ignores Pause Resume and Start`() {
        val countdown = engine.reduce(Idle, Start(tabataExtreme, leadInMs = 5_000))
        assertEquals(countdown, engine.reduce(countdown, Pause))
        assertEquals(countdown, engine.reduce(countdown, Resume))
        assertEquals(countdown, engine.reduce(countdown, Start(rafalsWorkout, leadInMs = 3_000)))
    }

    @Test
    fun `Negative leadIn throws`() {
        assertFailsWith<IllegalArgumentException> {
            Start(tabataExtreme, leadInMs = -1)
        }
    }
}
