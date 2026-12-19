package de.vexlano.nexround.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.vexlano.nexround.data.SettingsRepository
import de.vexlano.nexround.data.TimerTextSize
import de.vexlano.nexround.data.appDataStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The open settings screen with the stored countdown, the round counter and phase countdown switches, the timer text size and the selectable values. */
data class SettingsUiState(
    val countdownSeconds: Int,
    val showRounds: Boolean = SettingsRepository.DEFAULT_SHOW_ROUNDS,
    val countdownBeforeEachPhase: Boolean = SettingsRepository.DEFAULT_COUNTDOWN_BEFORE_EACH_PHASE,
    val timerTextSize: TimerTextSize = SettingsRepository.DEFAULT_TIMER_TEXT_SIZE,
) {

    companion object {
        private const val COUNTDOWN_STEP = 5

        /** "Off" followed by the valid countdown values in steps of five seconds. */
        val COUNTDOWN_OPTIONS: List<Int> = listOf(SettingsRepository.COUNTDOWN_OFF) + SettingsRepository.COUNTDOWN_RANGE.step(COUNTDOWN_STEP)
    }
}

/** Settings screen state; [state] is `null` while the screen is closed. */
class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository(application.appDataStore)
    private val open = MutableStateFlow(false)

    val state: StateFlow<SettingsUiState?> = combine(
        open,
        settingsRepository.countdownSeconds,
        settingsRepository.showRounds,
        settingsRepository.countdownBeforeEachPhase,
        settingsRepository.timerTextSize,
    ) { isOpen, seconds, showRounds, countdownBeforeEachPhase, timerTextSize ->
        if (isOpen) SettingsUiState(seconds, showRounds, countdownBeforeEachPhase, timerTextSize) else null
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    fun open() {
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

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
