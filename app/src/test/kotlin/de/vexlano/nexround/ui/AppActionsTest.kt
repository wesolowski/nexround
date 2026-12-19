package de.vexlano.nexround.ui

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import de.vexlano.nexround.audio.CuePreview
import de.vexlano.nexround.data.SettingsRepository
import de.vexlano.nexround.data.WorkoutRepository
import de.vexlano.nexround.domain.Phase
import de.vexlano.nexround.domain.PhaseType
import de.vexlano.nexround.domain.Workout
import de.vexlano.nexround.ui.editor.WorkoutEditor
import de.vexlano.nexround.ui.quickstart.QuickStartViewModel
import de.vexlano.nexround.ui.settings.AppLanguage
import de.vexlano.nexround.ui.settings.LanguageSetting
import de.vexlano.nexround.ui.settings.SettingsViewModel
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
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class AppActionsTest {

    @get:Rule
    val folder = TemporaryFolder()

    @get:Rule
    val main = MainDispatcherRule()

    private val dataStore by lazy {
        PreferenceDataStoreFactory.create(scope = main.dataStoreScope) { folder.newFile("test.preferences_pb").also { it.delete() } }
    }

    private val settingsRepository by lazy { SettingsRepository(dataStore) }
    private val workoutRepository by lazy { WorkoutRepository(dataStore) }
    private val languages = FakeLanguageSetting()
    private val copies = mutableListOf<Workout>()
    private var timerStarts = 0

    private val workout = Workout(name = "Boxing", phases = listOf(Phase(name = "Work", durationMs = 180_000, type = PhaseType.WORK)))

    private lateinit var mainViewModel: MainViewModel
    private lateinit var settings: SettingsViewModel
    private lateinit var editor: WorkoutEditor

    private fun TestScope.actions(): AppActions {
        mainViewModel = MainViewModel(workoutRepository, settingsRepository, FakeConnection()) { { null } }
        settings = SettingsViewModel(settingsRepository, languages, NoCuePreview)
        editor = WorkoutEditor(backgroundScope, saveWorkout = workoutRepository::save)
        val quickStart = QuickStartViewModel(settingsRepository)
        backgroundScope.launch { mainViewModel.uiState.collect {} }
        return AppActions(mainViewModel, editor, settings, quickStart, copyWorkout = { copies += it }, startTimer = { timerStarts++ })
    }

    private val screen: Screen get() = mainViewModel.uiState.value.screen

    @Test
    fun `the quick start start shows its workout on the timer and starts it`() = runTest(main.dispatcher) {
        val actions = actions()
        advanceUntilIdle()

        actions.startQuickStart()
        advanceUntilIdle()

        assertEquals(Screen.Timer, screen)
        assertNotNull(mainViewModel.uiState.value.timer)
        assertEquals(1, timerStarts)

        actions.back()
        advanceUntilIdle()
        assertEquals(Screen.QuickStart, screen)
    }

    @Test
    fun `the quick start does nothing before its values are loaded`() = runTest(main.dispatcher) {
        val actions = actions()

        actions.startQuickStart()
        actions.saveQuickStartAsTemplate()
        advanceUntilIdle()

        assertEquals(Screen.QuickStart, screen)
        assertEquals(0, timerStarts)
        assertNull(editor.state.value)
    }

    @Test
    fun `saving the quick start as a template opens an unnamed copy and saving returns to the quick start`() = runTest(main.dispatcher) {
        val actions = actions()
        advanceUntilIdle()

        val saved = workoutRepository.workouts.first().size
        actions.saveQuickStartAsTemplate()
        advanceUntilIdle()
        assertEquals(Screen.Editor, screen)
        assertEquals("", editor.state.value?.draft?.name)

        actions.saveWorkout()
        advanceUntilIdle()

        assertEquals(Screen.QuickStart, screen)
        assertNull(editor.state.value)
        assertEquals(saved + 1, workoutRepository.workouts.first().size)
    }

    @Test
    fun `an invalid draft keeps the editor open`() = runTest(main.dispatcher) {
        val actions = actions()
        actions.openTemplates()
        actions.newWorkout()
        editor.setPhaseMinutes(0, "0")
        editor.setPhaseSeconds(0, "0")

        actions.saveWorkout()
        advanceUntilIdle()

        assertEquals(Screen.Editor, screen)
        assertNotNull(editor.state.value?.error)
    }

    @Test
    fun `the editor opened from the template list returns to it on back and drops its draft`() = runTest(main.dispatcher) {
        val actions = actions()
        actions.openTemplates()

        actions.edit(workout)
        advanceUntilIdle()
        assertEquals(Screen.Editor, screen)

        actions.back()
        advanceUntilIdle()

        assertEquals(Screen.Templates, screen)
        assertNull(editor.state.value)
    }

    @Test
    fun `copying a template opens the editor with the copy`() = runTest(main.dispatcher) {
        val actions = actions()
        actions.openTemplates()

        actions.copy(workout)
        advanceUntilIdle()

        assertEquals(Screen.Editor, screen)
        assertEquals(listOf(workout), copies)
    }

    @Test
    fun `a template picked from the list shows its timer without starting it and back returns to the list`() = runTest(main.dispatcher) {
        val actions = actions()
        actions.openTemplates()

        actions.select(workout)
        advanceUntilIdle()
        assertEquals(Screen.Timer, screen)
        assertEquals(0, timerStarts)

        actions.start()
        actions.back()
        advanceUntilIdle()

        assertEquals(1, timerStarts)
        assertEquals(Screen.Templates, screen)
    }

    @Test
    fun `settings open with the language the system holds and return to the screen they were opened from`() = runTest(main.dispatcher) {
        val actions = actions()
        backgroundScope.launch { settings.state.collect {} }
        actions.openTemplates()
        languages.held = AppLanguage.GERMAN

        actions.openSettings()
        advanceUntilIdle()
        assertEquals(Screen.Settings, screen)
        assertEquals(AppLanguage.GERMAN, settings.state.value?.language)

        actions.back()
        actions.back()
        advanceUntilIdle()

        assertEquals(Screen.QuickStart, screen)
        assertFalse(mainViewModel.uiState.value.handlesBack)
    }

    private class FakeLanguageSetting : LanguageSetting {
        var held = AppLanguage.SYSTEM

        override fun current(): AppLanguage = held

        override fun apply(choice: AppLanguage) {
            held = choice
        }
    }

    private object NoCuePreview : CuePreview {
        override fun play(percent: Int) = Unit

        override fun release() = Unit
    }
}
