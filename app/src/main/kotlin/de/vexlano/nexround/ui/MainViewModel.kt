package de.vexlano.nexround.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.vexlano.nexround.appContainer
import de.vexlano.nexround.data.SettingsRepository
import de.vexlano.nexround.data.WorkoutRepository
import de.vexlano.nexround.domain.TimerState
import de.vexlano.nexround.domain.Workout
import de.vexlano.nexround.service.BoundTimerConnection
import de.vexlano.nexround.service.TimerConnection
import de.vexlano.nexround.service.TimerService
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Holds the [connection] to [TimerService] for its whole lifetime and exposes the screen state,
 * including the [Navigation] that decides which screen is shown.
 * The service is started as a foreground service when a workout starts, so a
 * running workout outlives this binding. Template names are looked up through
 * the resolver [builtInNames] creates for the current app language.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val workoutRepository: WorkoutRepository,
    private val settingsRepository: SettingsRepository,
    private val connection: TimerConnection,
    builtInNames: () -> (String) -> String?,
) : ViewModel() {

    private val service = connection.controls
    private val selected = MutableStateFlow<Workout?>(null)
    private val navigation = MutableStateFlow(Navigation())
    private val language = MutableStateFlow("")
    private val builtInName = BuiltInNames.perLanguage(language, builtInNames)

    private val timerState = service
        .flatMapLatest { it?.state ?: flowOf(TimerState.Idle) }
        .onEach { state -> state.activeWorkout?.let(::showTimer) }

    private val timerOptions = combine(settingsRepository.showRounds, settingsRepository.timerTextSize, ::Pair)

    private val navigationInLanguage = combine(navigation, builtInName, ::Pair)

    val uiState: StateFlow<MainUiState> = combine(workoutRepository.workouts, selected, timerState, timerOptions, navigationInLanguage) { workouts, chosen, state, (showRounds, textSize), (screens, nameOf) ->
        MainUiState.resolve(workouts, chosen, state, showRounds, screens, textSize, nameOf)
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), MainUiState(emptyList(), null))

    /** The screen that is shown, also while [uiState] is not collected. */
    val screen: Screen get() = navigation.value.current

    /** Reports the app language [tags] of the current screen; a change resolves the template names again, since this view model outlives the screen. */
    fun setLanguage(tags: String) {
        language.value = tags
    }

    /** Shows the timer for [workout]. */
    fun select(workout: Workout) {
        showTimer(workout)
    }

    /** Shows [screen] on top of the current one; the timer is shown by [select] instead, since it needs a workout. */
    fun open(screen: Screen) {
        require(screen != Screen.Timer) { "The timer is shown by selecting a workout" }
        navigation.update { it.open(screen) }
    }

    /**
     * Returns to the previous screen. The timer is left for the screen it was opened from, but
     * back is swallowed there while a workout is in progress so it cannot be left by accident.
     */
    fun back() {
        if (navigation.value.current == Screen.Timer) {
            when (MainDecisions.back(service.value?.state?.value ?: TimerState.Idle)) {
                BackAction.IGNORE -> return
                BackAction.TO_LIST -> Unit
            }
            selected.value = null
        }
        navigation.update { it.back() }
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

    private fun showTimer(workout: Workout) {
        selected.value = workout
        navigation.update { it.open(Screen.Timer) }
    }

    override fun onCleared() {
        connection.close()
    }

    companion object {
        private const val STOP_TIMEOUT_MS = 5_000L

        /** Creates the view model with the app's repositories and a new binding to [TimerService]. */
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = checkNotNull(this[APPLICATION_KEY])
                MainViewModel(
                    workoutRepository = application.appContainer.workoutRepository,
                    settingsRepository = application.appContainer.settingsRepository,
                    connection = BoundTimerConnection(application),
                    builtInNames = { BuiltInNames.resolver(application) },
                )
            }
        }
    }
}
