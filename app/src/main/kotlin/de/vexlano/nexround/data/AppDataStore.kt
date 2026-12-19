package de.vexlano.nexround.data

import android.content.Context
import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore

/** File name of the store holding the active timer; excluded from backup in `res/xml`. */
const val TIMER_SNAPSHOT_STORE_NAME = "nexround_active_timer"

/**
 * Single app-wide preferences store for workouts and settings, included in backups.
 * A corrupt store file is deliberately replaced with empty preferences: the app stays
 * usable at the cost of losing saved workouts and settings.
 */
val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "nexround",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
    produceMigrations = { listOf(LegacyTimerSnapshotCleanup) },
)

/**
 * Store holding only the active timer. It is device-bound and excluded from backup and
 * device transfer, so a restored device never resumes a stale timer.
 */
val Context.timerSnapshotDataStore: DataStore<Preferences> by preferencesDataStore(
    name = TIMER_SNAPSHOT_STORE_NAME,
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

/**
 * Removes the timer snapshot that earlier versions kept in [appDataStore]. It is dropped, not
 * moved, because it may come from a restored backup of another device.
 */
object LegacyTimerSnapshotCleanup : DataMigration<Preferences> {

    private val LEGACY_KEY = stringPreferencesKey("active_timer")

    override suspend fun shouldMigrate(currentData: Preferences): Boolean = LEGACY_KEY in currentData

    override suspend fun migrate(currentData: Preferences): Preferences = currentData.toMutablePreferences().apply { remove(LEGACY_KEY) }.toPreferences()

    override suspend fun cleanUp() = Unit
}
