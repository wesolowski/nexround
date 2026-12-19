package de.vexlano.nexround.ui.quickstart

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.vexlano.nexround.appContainer
import de.vexlano.nexround.data.SettingsRepository
import de.vexlano.nexround.domain.QuickStartSettings
import de.vexlano.nexround.domain.Workout
import kotlinx.coroutines.flow.StateFlow

/** Quick start values; [state] is `null` until they are loaded. Every change applies at once and is stored right away. */
class QuickStartViewModel(settingsRepository: SettingsRepository) : ViewModel() {

    private val holder = QuickStartStateHolder(settingsRepository, viewModelScope)

    val state: StateFlow<QuickStartSettings?> = holder.state

    /** Changes the phase at [index] by [steps] steps; a phase of zero is left out when the workout runs. */
    fun stepPhase(index: Int, steps: Int) = holder.stepPhase(index, steps)

    /** Appends a phase, unless the maximum is reached. */
    fun addPhase() = holder.addPhase()

    /** Removes the phase at [index], unless it is the only one. */
    fun removePhase(index: Int) = holder.removePhase(index)

    /** Sets the quick start countdown; values that are not a valid countdown are ignored. */
    fun setCountdown(seconds: Int) = holder.setCountdown(seconds)

    /** The workout for the current values, or `null` while they are not loaded or no phase is longer than zero. */
    fun workout(): Workout? = holder.workout()

    companion object {
        /** Creates the view model with the app's settings. */
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { QuickStartViewModel(checkNotNull(this[APPLICATION_KEY]).appContainer.settingsRepository) }
        }
    }
}
