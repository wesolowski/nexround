package de.vexlano.nexround.ui

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.vexlano.nexround.data.SettingsRepository
import de.vexlano.nexround.data.WorkoutRepository
import de.vexlano.nexround.domain.Phase
import de.vexlano.nexround.domain.PhaseType
import de.vexlano.nexround.domain.TimerState
import de.vexlano.nexround.domain.Workout
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MainViewModelTest {

    @get:Rule
    val folder = TemporaryFolder()

    @get:Rule
    val main = MainDispatcherRule()

    private val dataStore by lazy {
        PreferenceDataStoreFactory.create(scope = main.dataStoreScope) { folder.newFile("test.preferences_pb").also { it.delete() } }
    }

    private val settings by lazy { SettingsRepository(dataStore) }
    private val connection = FakeConnection()
    private val timer = FakeTimer()

    private val workout = Workout(name = "Boxing", phases = listOf(Phase(name = "Work", durationMs = 180_000, type = PhaseType.WORK)))

    private fun viewModel() = MainViewModel(WorkoutRepository(dataStore), settings, connection) { { null } }

    private fun TestScope.observed(viewModel: MainViewModel): MainViewModel = viewModel.also { vm -> backgroundScope.launch { vm.uiState.collect {} } }

    @Test
    fun `a start before the service is bound is queued until the binding arrives`() = runTest(main.dispatcher) {
        val viewModel = viewModel()
        viewModel.select(workout)

        viewModel.start()
        advanceUntilIdle()
        connection.controls.value = timer
        advanceUntilIdle()

        assertEquals(listOf(workout to 5_000L), timer.starts)
    }

    @Test
    fun `a workout without its own countdown starts after the default countdown`() = runTest(main.dispatcher) {
        settings.setCountdownSeconds(10)
        connection.controls.value = timer
        val viewModel = viewModel()
        viewModel.select(workout)

        viewModel.start()
        advanceUntilIdle()

        assertEquals(listOf(workout to 10_000L), timer.starts)
    }

    @Test
    fun `a workout with its own countdown starts after that countdown`() = runTest(main.dispatcher) {
        connection.controls.value = timer
        val viewModel = viewModel()
        val ownCountdown = workout.copy(countdownSeconds = 0)
        viewModel.select(ownCountdown)

        viewModel.start()
        advanceUntilIdle()

        assertEquals(listOf(ownCountdown to 0L), timer.starts)
    }

    @Test
    fun `start without a selected workout does nothing`() = runTest(main.dispatcher) {
        connection.controls.value = timer

        viewModel().start()
        advanceUntilIdle()

        assertTrue(timer.starts.isEmpty())
    }

    @Test
    fun `start is ignored while a workout is in progress`() = runTest(main.dispatcher) {
        timer.state.value = TimerState.Countdown(workout, 3_000)
        connection.controls.value = timer
        val viewModel = viewModel()
        viewModel.select(workout)

        viewModel.start()
        advanceUntilIdle()

        assertTrue(timer.starts.isEmpty())
    }

    @Test
    fun `back from an idle timer returns to the list`() = runTest(main.dispatcher) {
        connection.controls.value = timer
        val viewModel = observed(viewModel())
        viewModel.select(workout)
        advanceUntilIdle()
        assertEquals("Boxing", viewModel.uiState.value.timer?.workoutName)

        viewModel.back()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.timer)
    }

    @Test
    fun `back is swallowed while a workout is in progress`() = runTest(main.dispatcher) {
        timer.state.value = TimerState.Countdown(workout, 3_000)
        connection.controls.value = timer
        val viewModel = observed(viewModel())
        advanceUntilIdle()

        viewModel.back()
        timer.state.value = TimerState.Idle
        advanceUntilIdle()

        assertEquals("Boxing", viewModel.uiState.value.timer?.workoutName)
    }

    @Test
    fun `back without a bound service returns to the list`() = runTest(main.dispatcher) {
        val viewModel = observed(viewModel())
        viewModel.select(workout)
        advanceUntilIdle()

        viewModel.back()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.timer)
    }

    @Test
    fun `back from an idle timer returns to the screen it was opened from`() = runTest(main.dispatcher) {
        connection.controls.value = timer
        val viewModel = observed(viewModel())
        viewModel.open(Screen.Templates)
        viewModel.select(workout)
        advanceUntilIdle()
        assertEquals(Screen.Timer, viewModel.uiState.value.screen)

        viewModel.back()
        advanceUntilIdle()

        assertEquals(Screen.Templates, viewModel.uiState.value.screen)
        assertNull(viewModel.uiState.value.timer)
    }

    @Test
    fun `a workout in progress keeps the timer shown after back`() = runTest(main.dispatcher) {
        timer.state.value = TimerState.Running(workout, 1, 0, 100_000)
        connection.controls.value = timer
        val viewModel = observed(viewModel())
        advanceUntilIdle()

        viewModel.back()
        advanceUntilIdle()

        assertEquals(Screen.Timer, viewModel.screen)
        assertTrue(viewModel.uiState.value.handlesBack)
    }

    @Test
    fun `a workout already in progress opens the timer on top of the shown screen`() = runTest(main.dispatcher) {
        val viewModel = observed(viewModel())
        viewModel.open(Screen.Templates)
        advanceUntilIdle()

        timer.state.value = TimerState.Paused(TimerState.Running(workout, 1, 0, 100_000))
        connection.controls.value = timer
        advanceUntilIdle()
        assertEquals(Screen.Timer, viewModel.screen)

        timer.state.value = TimerState.Idle
        viewModel.back()
        advanceUntilIdle()

        assertEquals(Screen.Templates, viewModel.screen)
    }

    @Test
    fun `back from other screens returns to the previous one and stops at the quick start`() = runTest(main.dispatcher) {
        val viewModel = observed(viewModel())
        viewModel.open(Screen.Templates)
        viewModel.open(Screen.Settings)

        viewModel.back()
        assertEquals(Screen.Templates, viewModel.screen)
        viewModel.back()
        viewModel.back()
        advanceUntilIdle()

        assertEquals(Screen.QuickStart, viewModel.screen)
        assertFalse(viewModel.uiState.value.handlesBack)
    }

    @Test
    fun `the timer cannot be opened without a workout`() = runTest(main.dispatcher) {
        assertFailsWith<IllegalArgumentException> { viewModel().open(Screen.Timer) }
    }

    @Test
    fun `pause, resume and stop reach the bound timer`() = runTest(main.dispatcher) {
        connection.controls.value = timer
        val viewModel = viewModel()

        viewModel.pause()
        viewModel.resume()
        viewModel.stop()

        assertEquals(listOf("pause", "resume", "reset"), timer.calls)
    }

    @Test
    fun `clearing the view model ends the binding`() = runTest(main.dispatcher) {
        val store = ViewModelStore()
        ViewModelProvider.create(store, viewModelFactory { initializer { viewModel() } })[MainViewModel::class]

        store.clear()

        assertTrue(connection.closed)
    }
}
