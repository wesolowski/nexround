package de.vexlano.nexround.ui.editor

import android.app.Application
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.vexlano.nexround.R
import de.vexlano.nexround.appContainer
import de.vexlano.nexround.data.SettingsRepository
import de.vexlano.nexround.data.WorkoutRepository
import de.vexlano.nexround.domain.Workout
import de.vexlano.nexround.ui.BuiltInNames
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn

/** Hosts the [WorkoutEditor]; saved workouts go to the [WorkoutRepository], the default countdown comes from the [SettingsRepository]. */
class EditorViewModel(
    application: Application,
    workoutRepository: WorkoutRepository,
    settingsRepository: SettingsRepository,
) : AndroidViewModel(application) {

    private val defaultCountdownSeconds = settingsRepository.countdownSeconds
        .stateIn(viewModelScope, SharingStarted.Eagerly, Workout.DEFAULT_COUNTDOWN_SECONDS)

    val editor = WorkoutEditor(viewModelScope, defaultCountdownSeconds::value, { it.labelWith(BuiltInNames.resolver(application)).orEmpty() }, workoutRepository::save)

    /** Opens a copy of [workout] named like "Boxing (copy)" in the app language; the copy of an unnamed workout stays unnamed. */
    fun copy(workout: Workout) {
        val context = ContextCompat.getContextForLanguage(getApplication())
        editor.copy(workout, workout.labelWith(BuiltInNames.from(context::getString))?.let { context.getString(R.string.editor_copy_name, it) }.orEmpty())
    }

    companion object {
        /** Creates the view model with the app's repositories. */
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = checkNotNull(this[APPLICATION_KEY])
                EditorViewModel(application, application.appContainer.workoutRepository, application.appContainer.settingsRepository)
            }
        }
    }
}
