package de.nexventus.nexround.ui.editor

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.nexventus.nexround.R
import de.nexventus.nexround.data.WorkoutRepository
import de.nexventus.nexround.data.appDataStore
import de.nexventus.nexround.domain.Workout

/** Hosts the [WorkoutEditor]; saved workouts go to the [WorkoutRepository]. */
class EditorViewModel(application: Application) : AndroidViewModel(application) {

    private val workoutRepository = WorkoutRepository(application.appDataStore)

    val editor = WorkoutEditor(viewModelScope, workoutRepository::save)

    /** Opens a copy of [workout] named like "Boxen (Kopie)". */
    fun copy(workout: Workout) {
        editor.copy(workout, getApplication<Application>().getString(R.string.editor_copy_name, workout.name))
    }
}
