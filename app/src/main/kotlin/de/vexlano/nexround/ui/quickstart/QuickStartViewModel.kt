package de.vexlano.nexround.ui.quickstart

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.vexlano.nexround.data.QuickStartSettings
import de.vexlano.nexround.data.SettingsRepository
import de.vexlano.nexround.data.appDataStore
import de.vexlano.nexround.domain.Workout
import kotlinx.coroutines.flow.StateFlow

/** Quick start values; [state] is `null` until they are loaded. Every change applies at once and is stored right away. */
class QuickStartViewModel(application: Application) : AndroidViewModel(application) {

    private val holder = QuickStartStateHolder(SettingsRepository(application.appDataStore), viewModelScope)

    val state: StateFlow<QuickStartSettings?> = holder.state

    /** Changes the work time by [steps] steps. */
    fun stepWork(steps: Int) = holder.stepWork(steps)

    /** Changes the rest time by [steps] steps; zero rest leaves out the rest phase. */
    fun stepRest(steps: Int) = holder.stepRest(steps)

    /** Sets the quick start countdown; values that are not a valid countdown are ignored. */
    fun setCountdown(seconds: Int) = holder.setCountdown(seconds)

    /** The workout for the current values, or `null` while they are not loaded. */
    fun workout(): Workout? = holder.workout()
}
