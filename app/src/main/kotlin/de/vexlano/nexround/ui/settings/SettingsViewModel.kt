package de.vexlano.nexround.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.vexlano.nexround.appContainer
import de.vexlano.nexround.audio.CuePreview
import de.vexlano.nexround.audio.PlayerCuePreview
import de.vexlano.nexround.data.SettingsRepository
import de.vexlano.nexround.data.TimerTextSize
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The open settings screen with the stored countdown, the round counter and phase countdown switches, the timer text size, the countdown cue volume, the app language and the selectable values. */
data class SettingsUiState(
    val countdownSeconds: Int,
    val showRounds: Boolean = SettingsRepository.DEFAULT_SHOW_ROUNDS,
    val countdownBeforeEachPhase: Boolean = SettingsRepository.DEFAULT_COUNTDOWN_BEFORE_EACH_PHASE,
    val timerTextSize: TimerTextSize = SettingsRepository.DEFAULT_TIMER_TEXT_SIZE,
    val countdownCueVolumePercent: Int = SettingsRepository.DEFAULT_COUNTDOWN_CUE_VOLUME_PERCENT,
    val language: AppLanguage = AppLanguage.SYSTEM,
) {

    companion object {
        /** Step of the countdown cue volume slider in percent. */
        const val CUE_VOLUME_STEP = 10

        /** Number of positions between both ends of the countdown cue volume slider. */
        val CUE_VOLUME_SLIDER_STEPS: Int =
            (SettingsRepository.CUE_VOLUME_RANGE.last - SettingsRepository.CUE_VOLUME_RANGE.first) / CUE_VOLUME_STEP - 1
    }
}

/** Settings screen state; [state] is `null` while the screen is closed. The app language is kept by [languages], the volume preview plays through [cuePreview]. */
class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val languages: LanguageSetting,
    private val cuePreview: CuePreview,
) : ViewModel() {

    private val open = MutableStateFlow(false)
    private val language = MutableStateFlow(languages.current())

    val state: StateFlow<SettingsUiState?> = combine(
        open,
        settingsRepository.countdownSeconds,
        settingsRepository.showRounds,
        settingsRepository.countdownBeforeEachPhase,
        combine(settingsRepository.timerTextSize, settingsRepository.countdownCueVolumePercent, language, ::Triple),
    ) { isOpen, seconds, showRounds, countdownBeforeEachPhase, (timerTextSize, cueVolume, appLanguage) ->
        if (isOpen) SettingsUiState(seconds, showRounds, countdownBeforeEachPhase, timerTextSize, cueVolume, appLanguage) else null
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    /** Opens the screen with the language the system currently holds, which may have changed in the phone's per-app settings meanwhile. */
    fun open() {
        language.value = languages.current()
        open.value = true
    }

    fun close() {
        open.value = false
    }

    /** Stores [seconds]; the next start uses it. */
    fun setCountdownSeconds(seconds: Int) {
        viewModelScope.launch { settingsRepository.setCountdownSeconds(seconds) }
    }

    /** Stores whether the timer screen shows the round counter. */
    fun setShowRounds(show: Boolean) {
        viewModelScope.launch { settingsRepository.setShowRounds(show) }
    }

    /** Stores whether the countdown cue also plays before every phase change. */
    fun setCountdownBeforeEachPhase(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setCountdownBeforeEachPhase(enabled) }
    }

    /** Stores the size of the remaining time on the timer screen. */
    fun setTimerTextSize(size: TimerTextSize) {
        viewModelScope.launch { settingsRepository.setTimerTextSize(size) }
    }

    /** Stores the countdown cue volume in percent and plays the countdown cue once at that volume as a preview. */
    fun setCountdownCueVolumePercent(percent: Int) {
        viewModelScope.launch { settingsRepository.setCountdownCueVolumePercent(percent) }
        cuePreview.play(percent)
    }

    /** Switches the app to [choice] at once; the system keeps it across restarts, [AppLanguage.SYSTEM] follows the phone again. */
    fun setLanguage(choice: AppLanguage) {
        language.value = choice
        languages.apply(choice)
    }

    override fun onCleared() {
        cuePreview.release()
    }

    companion object {
        private const val STOP_TIMEOUT_MS = 5_000L

        /** Creates the view model with the app's settings, the system app language and a cue player for the preview. */
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = checkNotNull(this[APPLICATION_KEY])
                SettingsViewModel(application.appContainer.settingsRepository, AppCompatLanguageSetting, PlayerCuePreview(application))
            }
        }
    }
}
