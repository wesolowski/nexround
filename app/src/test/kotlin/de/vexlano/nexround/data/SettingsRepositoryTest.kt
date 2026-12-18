package de.vexlano.nexround.data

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
import kotlin.test.assertFalse
import kotlin.test.assertTrue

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

    @Test
    fun `round counter is shown by default`() = runBlocking {
        assertTrue(repository.showRounds.first())
    }

    @Test
    fun `round counter switch is stored and survives a new repository instance`() = runBlocking {
        repository.setShowRounds(false)

        assertFalse(SettingsRepository(dataStore).showRounds.first())

        repository.setShowRounds(true)

        assertTrue(repository.showRounds.first())
    }

    @Test
    fun `countdown before each phase is off by default`() = runBlocking {
        assertFalse(repository.countdownBeforeEachPhase.first())
    }

    @Test
    fun `countdown before each phase switch is stored and survives a new repository instance`() = runBlocking {
        repository.setCountdownBeforeEachPhase(true)

        assertTrue(SettingsRepository(dataStore).countdownBeforeEachPhase.first())

        repository.setCountdownBeforeEachPhase(false)

        assertFalse(repository.countdownBeforeEachPhase.first())
    }

    @Test
    fun `quick start defaults to three minutes work, one minute rest and the default countdown`() = runBlocking {
        assertEquals(QuickStartSettings(workSeconds = 180, restSeconds = 60, countdownSeconds = 5), repository.quickStart.first())
    }

    @Test
    fun `quick start countdown follows the default until it is picked`() = runBlocking {
        repository.setCountdownSeconds(20)
        repository.updateQuickStart { it.stepWork(1) }

        assertEquals(20, repository.quickStart.first().countdownSeconds)

        repository.updateQuickStart { it.copy(countdownSeconds = 0) }
        repository.setCountdownSeconds(10)

        assertEquals(0, repository.quickStart.first().countdownSeconds)
    }

    @Test
    fun `quick start countdown picked equal to the default stays when the default changes`() = runBlocking {
        repository.setQuickStartCountdown(5)
        repository.setCountdownSeconds(10)

        assertEquals(5, repository.quickStart.first().countdownSeconds)
    }

    @Test
    fun `invalid quick start countdown is rejected`() = runBlocking {
        assertFailsWith<IllegalArgumentException> { repository.setQuickStartCountdown(3) }
        Unit
    }

    @Test
    fun `quick start values are remembered by a new repository instance`() = runBlocking {
        repository.updateQuickStart { it.stepWork(-4).stepRest(2) }

        val stored = SettingsRepository(dataStore).quickStart.first()

        assertEquals(120, stored.workSeconds)
        assertEquals(90, stored.restSeconds)
    }

    @Test
    fun `invalid stored quick start values fall back to defaults`() = runBlocking {
        dataStore.edit {
            it[intPreferencesKey("quick_start_work_seconds")] = 0
            it[intPreferencesKey("quick_start_rest_seconds")] = -15
            it[intPreferencesKey("quick_start_countdown_seconds")] = 3
        }

        assertEquals(QuickStartSettings(), repository.quickStart.first())
    }
}
