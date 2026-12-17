package de.nexventus.nexround.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import de.nexventus.nexround.domain.Workout
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.JsonArray

/**
 * Built-in presets followed by the user's saved workouts. Stored elements that cannot
 * be read are kept untouched; unreadable stored data is copied to a backup key once.
 */
class WorkoutRepository(private val dataStore: DataStore<Preferences>) {

    val workouts: Flow<List<Workout>> = dataStore.data.map { prefs ->
        BuiltInWorkouts.all + WorkoutJson.decode(prefs[KEY]).filterNot { it.isBuiltIn || isPreset(it.id) }
    }

    /** Adds [workout] or replaces the saved workout with the same id. Presets cannot be overwritten. */
    suspend fun save(workout: Workout) {
        require(!workout.isBuiltIn && !isPreset(workout.id)) { "Built-in workouts cannot be saved" }
        update { WorkoutJson.upsert(it, workout) }
    }

    /** Removes the saved workout with [id]. Presets cannot be deleted. */
    suspend fun delete(id: String) {
        require(!isPreset(id)) { "Built-in workouts cannot be deleted" }
        update { WorkoutJson.remove(it, id) }
    }

    private suspend fun update(transform: (JsonArray) -> JsonArray) {
        dataStore.edit { prefs ->
            val raw = prefs[KEY]
            val stored = WorkoutJson.parseArray(raw) ?: JsonArray(emptyList()).also {
                if (prefs[BACKUP_KEY] == null) prefs[BACKUP_KEY] = raw.orEmpty()
            }
            prefs[KEY] = transform(stored).toString()
        }
    }

    private fun isPreset(id: String): Boolean = BuiltInWorkouts.all.any { it.id == id }

    private companion object {
        val KEY = stringPreferencesKey("workouts")
        val BACKUP_KEY = stringPreferencesKey("workouts_corrupt_backup")
    }
}
