package de.vexlano.nexround.ui.settings

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.vexlano.nexround.audio.CuePreview
import de.vexlano.nexround.data.SettingsRepository
import de.vexlano.nexround.data.TimerTextSize
import de.vexlano.nexround.ui.MainDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SettingsViewModelTest {

    @get:Rule
    val folder = TemporaryFolder()

    @get:Rule
    val main = MainDispatcherRule()

    private val repository by lazy {
        SettingsRepository(PreferenceDataStoreFactory.create(scope = main.dataStoreScope) { folder.newFile("test.preferences_pb").also { it.delete() } })
    }

    private val languages = FakeLanguageSetting()
    private val preview = FakeCuePreview()

    private fun TestScope.observed(): SettingsViewModel = SettingsViewModel(repository, languages, preview).also { vm -> backgroundScope.launch { vm.state.collect {} } }

    @Test
    fun `the closed screen has no state`() = runTest(main.dispatcher) {
        val viewModel = observed()
        advanceUntilIdle()

        assertNull(viewModel.state.value)
    }

    @Test
    fun `opening shows the stored values`() = runTest(main.dispatcher) {
        repository.setCountdownSeconds(10)
        repository.setShowRounds(false)
        val viewModel = observed()

        viewModel.open()
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(10, state?.countdownSeconds)
        assertEquals(false, state?.showRounds)
    }

    @Test
    fun `closing hides the screen`() = runTest(main.dispatcher) {
        val viewModel = observed()
        viewModel.open()
        advanceUntilIdle()

        viewModel.close()
        advanceUntilIdle()

        assertNull(viewModel.state.value)
    }

    @Test
    fun `opening reads the language the system holds at that moment`() = runTest(main.dispatcher) {
        val viewModel = observed()
        languages.held = AppLanguage.GERMAN

        viewModel.open()
        advanceUntilIdle()

        assertEquals(AppLanguage.GERMAN, viewModel.state.value?.language)
    }

    @Test
    fun `changes are stored and shown`() = runTest(main.dispatcher) {
        val viewModel = observed()
        viewModel.open()

        viewModel.setCountdownSeconds(0)
        viewModel.setShowRounds(false)
        viewModel.setCountdownBeforeEachPhase(true)
        viewModel.setTimerTextSize(TimerTextSize.LARGE)
        advanceUntilIdle()

        assertEquals(0, repository.countdownSeconds.first())
        assertFalse(repository.showRounds.first())
        assertTrue(repository.countdownBeforeEachPhase.first())
        assertEquals(TimerTextSize.LARGE, repository.timerTextSize.first())
        assertEquals(SettingsUiState(0, false, true, TimerTextSize.LARGE), viewModel.state.value)
    }

    @Test
    fun `a cue volume change is stored and previewed at that volume`() = runTest(main.dispatcher) {
        val viewModel = observed()

        viewModel.setCountdownCueVolumePercent(40)
        advanceUntilIdle()

        assertEquals(40, repository.countdownCueVolumePercent.first())
        assertEquals(listOf(40), preview.played)
    }

    @Test
    fun `a language choice is applied at once and shown`() = runTest(main.dispatcher) {
        val viewModel = observed()
        viewModel.open()

        viewModel.setLanguage(AppLanguage.ENGLISH)
        advanceUntilIdle()

        assertEquals(listOf(AppLanguage.ENGLISH), languages.applied)
        assertEquals(AppLanguage.ENGLISH, viewModel.state.value?.language)
    }

    @Test
    fun `clearing the view model releases the preview player`() = runTest(main.dispatcher) {
        val store = ViewModelStore()
        ViewModelProvider.create(store, viewModelFactory { initializer { SettingsViewModel(repository, languages, preview) } })[SettingsViewModel::class]

        store.clear()

        assertTrue(preview.released)
    }

    private class FakeLanguageSetting : LanguageSetting {
        var held = AppLanguage.SYSTEM
        val applied = mutableListOf<AppLanguage>()

        override fun current(): AppLanguage = held

        override fun apply(choice: AppLanguage) {
            applied += choice
        }
    }

    private class FakeCuePreview : CuePreview {
        val played = mutableListOf<Int>()
        var released = false

        override fun play(percent: Int) {
            played += percent
        }

        override fun release() {
            released = true
        }
    }
}
