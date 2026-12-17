package de.nexventus.nexround.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import de.nexventus.nexround.domain.Workout
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Built-in presets followed by the user's saved workouts. */
class WorkoutRepository(private val dataStore: DataStore<Preferences>) {

    val workouts: Flow<List<Workout>> = dataStore.data.map { BuiltInWorkouts.all + WorkoutJson.decode(it[KEY]) }

    /** Adds [workout] or replaces the saved workout with the same id. Presets cannot be overwritten. */
    suspend fun save(workout: Workout) {
        require(!workout.isBuiltIn && !isPreset(workout.id)) { "Built-in workouts cannot be saved" }
        dataStore.edit { prefs ->
            val stored = WorkoutJson.decode(prefs[KEY])
            val updated = if (stored.any { it.id == workout.id }) {
                stored.map { if (it.id == workout.id) workout else it }
            } else {
                stored + workout
            }
            prefs[KEY] = WorkoutJson.encode(updated)
        }
    }

    /** Removes the saved workout with [id]. Presets cannot be deleted. */
    suspend fun delete(id: String) {
        require(!isPreset(id)) { "Built-in workouts cannot be deleted" }
        dataStore.edit { prefs ->
            prefs[KEY] = WorkoutJson.encode(WorkoutJson.decode(prefs[KEY]).filterNot { it.id == id })
        }
    }

    private fun isPreset(id: String): Boolean = BuiltInWorkouts.all.any { it.id == id }

    private companion object {
        val KEY = stringPreferencesKey("workouts")
    }
}
