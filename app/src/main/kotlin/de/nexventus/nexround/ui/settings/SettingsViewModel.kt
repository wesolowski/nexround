package de.nexventus.nexround.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.nexventus.nexround.data.SettingsRepository
import de.nexventus.nexround.data.appDataStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The open settings screen with the stored countdown and the selectable values. */
data class SettingsUiState(val countdownSeconds: Int) {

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

    val state: StateFlow<SettingsUiState?> = combine(open, settingsRepository.countdownSeconds) { isOpen, seconds ->
        if (isOpen) SettingsUiState(seconds) else null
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

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
