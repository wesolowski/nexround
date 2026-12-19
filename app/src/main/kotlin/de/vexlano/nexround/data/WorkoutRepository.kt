package de.vexlano.nexround.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import de.vexlano.nexround.domain.Workout
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.serialization.json.JsonArray
import java.io.IOException

/**
 * The user's saved workouts. The [BuiltInWorkouts] are written into the store once, on the
 * first read, and are ordinary saved workouts from then on: they can be edited and deleted,
 * and a deleted one does not come back. Stored elements that cannot be read are kept
 * untouched; unreadable stored data is copied to a backup key once and is never replaced by
 * seeding. A failed seed is retried on the next read. A store that cannot be read shows an
 * empty list.
 */
class WorkoutRepository(private val dataStore: DataStore<Preferences>) {

    val workouts: Flow<List<Workout>> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .onStart { trySeedBuiltIns() }
        .map { prefs -> WorkoutJson.decode(prefs[KEY]) }

    /** Adds [workout] or replaces the saved workout with the same id. */
    suspend fun save(workout: Workout) {
        update { WorkoutJson.upsert(it, workout) }
    }

    /** Removes the saved workout with [id]. */
    suspend fun delete(id: String) {
        update { WorkoutJson.remove(it, id) }
    }

    private suspend fun trySeedBuiltIns() {
        try {
            seedBuiltIns()
        } catch (_: IOException) {
            return
        }
    }

    private suspend fun seedBuiltIns() {
        if (dataStore.data.first()[SEEDED_KEY] == true) return
        dataStore.edit { prefs ->
            if (prefs[SEEDED_KEY] == true) return@edit
            val stored = stored(prefs) ?: return@edit
            prefs[KEY] = seeded(stored).toString()
            prefs[SEEDED_KEY] = true
        }
    }

    private fun seeded(stored: JsonArray): JsonArray {
        val storedIds = stored.map(WorkoutJson::idOf).toSet()
        val missing = BuiltInWorkouts.all.filterNot { it.id in storedIds }
        return WorkoutJson.prepend(stored, missing)
    }

    private suspend fun update(transform: (JsonArray) -> JsonArray) {
        dataStore.edit { prefs -> prefs[KEY] = transform(stored(prefs) ?: JsonArray(emptyList())).toString() }
    }

    private fun stored(prefs: MutablePreferences): JsonArray? {
        val raw = prefs[KEY]
        return WorkoutJson.parseArray(raw).also {
            if (it == null && prefs[BACKUP_KEY] == null) prefs[BACKUP_KEY] = raw.orEmpty()
        }
    }

    private companion object {
        val KEY = stringPreferencesKey("workouts")
        val BACKUP_KEY = stringPreferencesKey("workouts_corrupt_backup")
        val SEEDED_KEY = booleanPreferencesKey("builtins_seeded")
    }
}
