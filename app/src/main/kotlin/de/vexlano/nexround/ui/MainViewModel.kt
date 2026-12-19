package de.vexlano.nexround.ui

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.vexlano.nexround.data.SettingsRepository
import de.vexlano.nexround.data.WorkoutRepository
import de.vexlano.nexround.data.appDataStore
import de.vexlano.nexround.domain.TimerState
import de.vexlano.nexround.domain.Workout
import de.vexlano.nexround.service.TimerService
import de.vexlano.nexround.ui.timer.TimerDisplay
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Binds to [TimerService] for its whole lifetime and exposes the screen state.
 * The service is started as a foreground service by [TimerService.start], so a
 * running workout outlives this binding.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val workoutRepository = WorkoutRepository(application.appDataStore)
    private val settingsRepository = SettingsRepository(application.appDataStore)
    private val service = MutableStateFlow<TimerService?>(null)
    private val selected = MutableStateFlow<Workout?>(null)
    private val templates = MutableStateFlow(false)
    private val language = MutableStateFlow("")
    private val builtInName = BuiltInNames.perLanguage(language) { BuiltInNames.resolver(application) }

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            service.value = (binder as TimerService.LocalBinder).service
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            service.value = null
        }
    }

    private val timerState = service
        .flatMapLatest { it?.state ?: flowOf(TimerState.Idle) }
        .onEach { state -> TimerDisplay.activeWorkout(state)?.let { selected.value = it } }

    private val timerOptions = combine(settingsRepository.showRounds, settingsRepository.timerTextSize, ::Pair)

    private val templatesInLanguage = combine(templates, builtInName, ::Pair)

    val uiState: StateFlow<MainUiState> = combine(workoutRepository.workouts, selected, timerState, timerOptions, templatesInLanguage) { workouts, chosen, state, (showRounds, textSize), (showTemplates, nameOf) ->
        MainUiState.resolve(workouts, chosen, state, showRounds, showTemplates, textSize, nameOf)
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), MainUiState(emptyList(), null))

    init {
        application.bindService(Intent(application, TimerService::class.java), connection, Context.BIND_AUTO_CREATE)
    }

    /** Reports the app language [tags] of the current screen; a change resolves the template names again, since this view model outlives the screen. */
    fun setLanguage(tags: String) {
        language.value = tags
    }

    fun select(workout: Workout) {
        selected.value = workout
    }

    /** Shows the template list instead of the quick start. */
    fun openTemplates() {
        templates.value = true
    }

    /** Returns from the template list to the quick start. */
    fun closeTemplates() {
        templates.value = false
    }

    /** Leaves the timer for the template list or the quick start; swallowed while a workout is in progress so it cannot be left by accident. */
    fun back() {
        when (MainDecisions.back(service.value?.state?.value ?: TimerState.Idle)) {
            BackAction.IGNORE -> return
            BackAction.RESET_AND_TO_LIST -> service.value?.reset()
            BackAction.TO_LIST -> Unit
        }
        selected.value = null
    }

    /**
     * Starts the selected workout after its own countdown, or the default countdown when it has none. A tap before the
     * service is bound is queued until the binding arrives; a tap while a workout is
     * in progress is ignored.
     */
    fun start() {
        val workout = selected.value ?: return
        viewModelScope.launch {
            val leadInMs = MainDecisions.leadInMs(workout, settingsRepository.countdownSeconds.first())
            val timer = service.filterNotNull().first()
            if (MainDecisions.canStart(timer.state.value)) timer.start(workout, leadInMs)
        }
    }

    /** Deletes a saved workout, delivered templates included. */
    fun delete(workout: Workout) {
        viewModelScope.launch { workoutRepository.delete(workout.id) }
    }

    fun pause() {
        service.value?.pause()
    }

    fun resume() {
        service.value?.resume()
    }

    fun stop() {
        service.value?.reset()
    }

    override fun onCleared() {
        getApplication<Application>().unbindService(connection)
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
