package de.vexlano.nexround.ui

import de.vexlano.nexround.data.TimerTextSize
import de.vexlano.nexround.domain.Phase
import de.vexlano.nexround.domain.PhaseType
import de.vexlano.nexround.domain.TimerState
import de.vexlano.nexround.domain.Workout
import de.vexlano.nexround.ui.timer.TimerStatus
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MainUiStateTest {

    private val boxing = Workout(
        name = "Boxen",
        phases = listOf(
            Phase(name = "Runde", durationMs = 180_000, type = PhaseType.WORK),
            Phase(name = "Pause", durationMs = 60_000, type = PhaseType.REST),
        ),
        rounds = null,
    )
    private val hiit = Workout(
        name = "HIIT",
        phases = listOf(Phase(name = "Belastung", durationMs = 30_000, type = PhaseType.WORK)),
        rounds = 8,
    )
    private val workouts = listOf(boxing, hiit)

    @Test
    fun `shows the workout list when nothing is selected and the timer is idle`() {
        val state = MainUiState.resolve(workouts, selected = null, timerState = TimerState.Idle)

        assertNull(state.timer)
        assertEquals(listOf("Boxen", "HIIT"), state.workouts.map { it.workout.name })
        assertFalse(state.handlesBack)
    }

    @Test
    fun `summarises each workout by its phases`() {
        val state = MainUiState.resolve(workouts, selected = null, timerState = TimerState.Idle)

        assertEquals("Runde 3:00 · Pause 1:00", state.workouts[0].summary)
        assertEquals("Belastung 0:30", state.workouts[1].summary)
    }

    @Test
    fun `unrenamed delivered templates are titled by their name key`() {
        val template = boxing.copy(nameKey = "boxing")

        val state = MainUiState.resolve(listOf(template, hiit), selected = null, timerState = TimerState.Idle, builtInName = { "Boxing" })

        assertEquals(listOf("Boxing", "HIIT"), state.workouts.map { it.title })
    }

    @Test
    fun `timer header of an unrenamed delivered template shows the translated name`() {
        val template = boxing.copy(nameKey = "boxing")
        val builtInName: (String) -> String? = { if (it == "boxing") "Boxing" else null }

        val idle = MainUiState.resolve(listOf(template), selected = template, timerState = TimerState.Idle, builtInName = builtInName)
        val running = MainUiState.resolve(listOf(template), selected = null, timerState = TimerState.Running(template, 1, 0, 100_000), builtInName = builtInName)

        assertEquals("Boxing", idle.timer?.workoutName)
        assertEquals("Boxing", running.timer?.workoutName)
    }

    @Test
    fun `summary of unnamed phases shows only their durations`() {
        val unnamed = boxing.copy(phases = boxing.phases.map { it.copy(name = "") })

        val state = MainUiState.resolve(listOf(unnamed), selected = null, timerState = TimerState.Idle)

        assertEquals("3:00 · 1:00", state.workouts[0].summary)
    }

    @Test
    fun `round counter setting reaches the timer display`() {
        val running = TimerState.Running(boxing, 2, 0, 100_000)

        assertNull(MainUiState.resolve(workouts, selected = null, timerState = running, showRounds = false).timer?.round)
        assertEquals(2, MainUiState.resolve(workouts, selected = null, timerState = running, showRounds = true).timer?.round)
    }

    @Test
    fun `timer text size is normal unless chosen and reaches the screen state`() {
        val running = TimerState.Running(boxing, 1, 0, 100_000)

        assertEquals(TimerTextSize.NORMAL, MainUiState.resolve(workouts, selected = null, timerState = running).timerTextSize)
        assertEquals(
            TimerTextSize.EXTRA_LARGE,
            MainUiState.resolve(workouts, selected = null, timerState = running, timerTextSize = TimerTextSize.EXTRA_LARGE).timerTextSize,
        )
    }

    @Test
    fun `shows the timer of the selected workout`() {
        val state = MainUiState.resolve(workouts, selected = hiit, timerState = TimerState.Idle)

        assertEquals("HIIT", state.timer?.workoutName)
        assertEquals(TimerStatus.IDLE, state.timer?.status)
        assertTrue(state.handlesBack)
    }

    @Test
    fun `an active timer wins over the selection and keeps back inside the app`() {
        val running = TimerState.Running(boxing, 1, 0, 100_000)

        val state = MainUiState.resolve(workouts, selected = null, timerState = running)

        assertEquals("Boxen", state.timer?.workoutName)
        assertEquals(TimerStatus.RUNNING, state.timer?.status)
        assertTrue(state.handlesBack)
    }

    @Test
    fun `finished timer of the selected workout handles back`() {
        val state = MainUiState.resolve(workouts, selected = boxing, timerState = TimerState.Finished)

        assertEquals(TimerStatus.FINISHED, state.timer?.status)
        assertTrue(state.handlesBack)
    }

    @Test
    fun `list title is the workout name`() {
        val state = MainUiState.resolve(workouts, selected = null, timerState = TimerState.Idle)

        assertEquals(listOf("Boxen", "HIIT"), state.workouts.map { it.title })
    }

    @Test
    fun `unnamed workout is titled by its phase times`() {
        val unnamed = boxing.copy(name = " ")

        val state = MainUiState.resolve(listOf(unnamed), selected = null, timerState = TimerState.Idle)

        assertEquals("3:00 / 1:00", state.workouts.single().title)
    }

    @Test
    fun `template list is shown only on request`() {
        assertFalse(MainUiState.resolve(workouts, selected = null, timerState = TimerState.Idle).showTemplates)
        assertTrue(MainUiState.resolve(workouts, selected = null, timerState = TimerState.Idle, showTemplates = true).showTemplates)
    }
}
