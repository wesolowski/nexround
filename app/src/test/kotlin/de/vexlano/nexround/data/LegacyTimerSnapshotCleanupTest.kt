package de.vexlano.nexround.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LegacyTimerSnapshotCleanupTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val legacyKey = stringPreferencesKey("active_timer")
    private val workoutsKey = stringPreferencesKey("workouts")
    private val seededKey = booleanPreferencesKey("builtins_seeded")

    @Test
    fun `drops the timer snapshot of earlier versions`() = runBlocking {
        val migrated = LegacyTimerSnapshotCleanup.migrate(preferencesOf(legacyKey to "{\"kind\":\"running\"}"))

        assertFalse(legacyKey in migrated)
    }

    @Test
    fun `keeps workouts and settings`() = runBlocking {
        val stored = preferencesOf(legacyKey to "{\"kind\":\"running\"}", workoutsKey to "[]", seededKey to true)

        val migrated = LegacyTimerSnapshotCleanup.migrate(stored)

        assertEquals(preferencesOf(workoutsKey to "[]", seededKey to true), migrated)
    }

    @Test
    fun `runs only when the snapshot is present`() = runBlocking {
        assertTrue(LegacyTimerSnapshotCleanup.shouldMigrate(preferencesOf(legacyKey to "x")))
        assertFalse(LegacyTimerSnapshotCleanup.shouldMigrate(preferencesOf(workoutsKey to "[]")))
        assertFalse(LegacyTimerSnapshotCleanup.shouldMigrate(emptyPreferences()))
    }

    @Test
    fun `datastore applies the cleanup when opening a stored file`() = runBlocking {
        val file = folder.newFile("app.preferences_pb")
        val seedScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val seed = PreferenceDataStoreFactory.create(scope = seedScope) { file }
        seed.updateData { preferencesOf(legacyKey to "{\"kind\":\"running\"}", workoutsKey to "[]", seededKey to true) }
        seedScope.coroutineContext.job.cancelAndJoin()

        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val store = PreferenceDataStoreFactory.create(migrations = listOf(LegacyTimerSnapshotCleanup), scope = scope) { file }

            val stored = store.data.first()

            assertFalse(legacyKey in stored)
            assertEquals(preferencesOf(workoutsKey to "[]", seededKey to true), stored)
        } finally {
            scope.cancel()
        }
    }
}
