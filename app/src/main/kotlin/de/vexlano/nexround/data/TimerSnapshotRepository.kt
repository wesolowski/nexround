package de.vexlano.nexround.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first

/** Stores the active timer so it can be rebuilt after the app process has ended. */
class TimerSnapshotRepository(private val dataStore: DataStore<Preferences>) {

    /** Returns the stored snapshot, or `null` when none is stored or the stored data is invalid. */
    suspend fun load(): TimerSnapshot? = TimerSnapshotJson.decode(dataStore.data.first()[SNAPSHOT_KEY])

    suspend fun save(snapshot: TimerSnapshot) {
        dataStore.edit { it[SNAPSHOT_KEY] = TimerSnapshotJson.encode(snapshot) }
    }

    suspend fun clear() {
        dataStore.edit { it.remove(SNAPSHOT_KEY) }
    }

    private companion object {
        val SNAPSHOT_KEY = stringPreferencesKey("active_timer")
    }
}
