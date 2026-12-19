package de.vexlano.nexround.ui.editor

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.vexlano.nexround.R
import de.vexlano.nexround.data.SettingsRepository
import de.vexlano.nexround.data.WorkoutRepository
import de.vexlano.nexround.data.appDataStore
import de.vexlano.nexround.domain.Workout
import de.vexlano.nexround.ui.BuiltInNames
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn

/** Hosts the [WorkoutEditor]; saved workouts go to the [WorkoutRepository], the default countdown comes from the [SettingsRepository]. */
class EditorViewModel(application: Application) : AndroidViewModel(application) {

    private val workoutRepository = WorkoutRepository(application.appDataStore)
    private val defaultCountdownSeconds = SettingsRepository(application.appDataStore).countdownSeconds
        .stateIn(viewModelScope, SharingStarted.Eagerly, SettingsRepository.DEFAULT_COUNTDOWN_SECONDS)

    private val builtInName = BuiltInNames.resolver(application)

    val editor = WorkoutEditor(viewModelScope, defaultCountdownSeconds::value, { it.labelWith(builtInName).orEmpty() }, workoutRepository::save)

    /** Opens a copy of [workout] named like "Boxen (Kopie)"; the copy of an unnamed workout stays unnamed. */
    fun copy(workout: Workout) {
        editor.copy(workout, workout.labelWith(builtInName)?.let { getApplication<Application>().getString(R.string.editor_copy_name, it) }.orEmpty())
    }
}
