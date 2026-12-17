package de.nexventus.nexround.ui

import de.nexventus.nexround.domain.Phase
import de.nexventus.nexround.domain.PhaseType
import de.nexventus.nexround.domain.TimerState
import de.nexventus.nexround.domain.Workout
import de.nexventus.nexround.ui.timer.TimerStatus
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MainUiStateTest {

    private val boxing = Workout(
        name = "Boxen",
        phases = listOf(
            Phase(name = "Runde", durationMs = 180_000, type = PhaseType.WORK, colorHex = "#E53935"),
            Phase(name = "Pause", durationMs = 60_000, type = PhaseType.REST, colorHex = "#43A047"),
        ),
        rounds = null,
    )
    private val hiit = Workout(
        name = "HIIT",
        phases = listOf(Phase(name = "Belastung", durationMs = 30_000, type = PhaseType.WORK, colorHex = "#E53935")),
        rounds = 8,
    )
    private val workouts = listOf(boxing, hiit)

    @Test
    fun `shows the workout list when nothing is selected and the timer is idle`() {
        val state = MainUiState.resolve(workouts, selected = null, timerState = TimerState.Idle)

        assertNull(state.timer)
        assertEquals(listOf("Boxen", "HIIT"), state.workouts.map { it.workout.name })
        assertFalse(state.canNavigateBack)
    }

    @Test
    fun `summarises each workout by its phases`() {
        val state = MainUiState.resolve(workouts, selected = null, timerState = TimerState.Idle)

        assertEquals("Runde 3:00 · Pause 1:00", state.workouts[0].summary)
        assertEquals("Belastung 0:30", state.workouts[1].summary)
    }

    @Test
    fun `shows the timer of the selected workout`() {
        val state = MainUiState.resolve(workouts, selected = hiit, timerState = TimerState.Idle)

        assertEquals("HIIT", state.timer?.workoutName)
        assertEquals(TimerStatus.IDLE, state.timer?.status)
        assertTrue(state.canNavigateBack)
    }

    @Test
    fun `an active timer wins over the selection and blocks navigating back`() {
        val running = TimerState.Running(boxing, 1, 0, 100_000)

        val state = MainUiState.resolve(workouts, selected = null, timerState = running)

        assertEquals("Boxen", state.timer?.workoutName)
        assertEquals(TimerStatus.RUNNING, state.timer?.status)
        assertFalse(state.canNavigateBack)
    }

    @Test
    fun `finished timer of the selected workout allows navigating back`() {
        val state = MainUiState.resolve(workouts, selected = boxing, timerState = TimerState.Finished)

        assertEquals(TimerStatus.FINISHED, state.timer?.status)
        assertTrue(state.canNavigateBack)
    }
}
