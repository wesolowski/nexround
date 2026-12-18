package de.nexventus.nexround.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SettingsRepositoryTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val dataStore by lazy {
        PreferenceDataStoreFactory.create { folder.newFile("test.preferences_pb").also { it.delete() } }
    }

    private val repository by lazy { SettingsRepository(dataStore) }

    @Test
    fun `countdown defaults to five seconds`() = runBlocking {
        assertEquals(5, repository.countdownSeconds.first())
    }

    @Test
    fun `off and boundary values are stored`() = runBlocking {
        listOf(0, 5, 30).forEach {
            repository.setCountdownSeconds(it)
            assertEquals(it, repository.countdownSeconds.first())
        }
    }

    @Test
    fun `values outside the allowed range are rejected`() = runBlocking {
        listOf(-1, 1, 4, 31).forEach {
            assertFailsWith<IllegalArgumentException> { repository.setCountdownSeconds(it) }
        }
        assertEquals(5, repository.countdownSeconds.first())
    }

    @Test
    fun `invalid stored value falls back to default`() = runBlocking {
        dataStore.edit { it[intPreferencesKey("countdown_seconds")] = 99 }

        assertEquals(5, repository.countdownSeconds.first())
    }
}
