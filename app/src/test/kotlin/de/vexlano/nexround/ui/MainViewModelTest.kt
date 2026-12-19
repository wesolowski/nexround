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
import de.vexlano.nexround.service.TimerConnection
import de.vexlano.nexround.service.TimerControls
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import kotlin.test.assertEquals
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

    private class FakeConnection : TimerConnection {
        override val controls = MutableStateFlow<TimerControls?>(null)
        var closed = false

        override fun close() {
            closed = true
        }
    }

    private class FakeTimer : TimerControls {
        override val state = MutableStateFlow<TimerState>(TimerState.Idle)
        val starts = mutableListOf<Pair<Workout, Long>>()
        val calls = mutableListOf<String>()

        override fun start(workout: Workout, leadInMs: Long) {
            starts += workout to leadInMs
        }

        override fun pause() {
            calls += "pause"
        }

        override fun resume() {
            calls += "resume"
        }

        override fun reset() {
            calls += "reset"
        }
    }
}
