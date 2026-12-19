package de.vexlano.nexround.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import java.io.IOException

/**
 * Stores the active timer so it can be rebuilt after the app process has ended. A store that
 * cannot be read holds no snapshot, and a write that fails is dropped, so a storage error
 * never stops a running timer.
 */
class TimerSnapshotRepository(private val dataStore: DataStore<Preferences>) {

    /** Returns the stored snapshot, or `null` when none is stored, the stored data is invalid or the store cannot be read. */
    suspend fun load(): TimerSnapshot? {
        val raw = try {
            dataStore.data.first()[SNAPSHOT_KEY]
        } catch (_: IOException) {
            return null
        }
        return TimerSnapshotJson.decode(raw)
    }

    suspend fun save(snapshot: TimerSnapshot) {
        tryEdit { it[SNAPSHOT_KEY] = TimerSnapshotJson.encode(snapshot) }
    }

    suspend fun clear() {
        tryEdit { it.remove(SNAPSHOT_KEY) }
    }

    private suspend fun tryEdit(transform: (MutablePreferences) -> Unit) {
        try {
            dataStore.edit(transform)
        } catch (_: IOException) {
            return
        }
    }

    private companion object {
        val SNAPSHOT_KEY = stringPreferencesKey("active_timer")
    }
}
