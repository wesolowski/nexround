package de.vexlano.nexround.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import de.vexlano.nexround.domain.QuickStartSettings
import de.vexlano.nexround.domain.Workout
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
    fun `timer text size is normal by default`() = runBlocking {
        assertEquals(TimerTextSize.NORMAL, repository.timerTextSize.first())
    }

    @Test
    fun `every timer text size is stored and survives a new repository instance`() = runBlocking {
        TimerTextSize.entries.forEach {
            repository.setTimerTextSize(it)

            assertEquals(it, SettingsRepository(dataStore).timerTextSize.first())
        }
    }

    @Test
    fun `unknown stored timer text size falls back to normal`() = runBlocking {
        dataStore.edit { it[stringPreferencesKey("timer_text_size")] = "HUGE" }

        assertEquals(TimerTextSize.NORMAL, repository.timerTextSize.first())
    }

    @Test
    fun `countdown cue volume is fifty percent by default`() = runBlocking {
        assertEquals(50, repository.countdownCueVolumePercent.first())
    }

    @Test
    fun `countdown cue volume boundaries are stored and survive a new repository instance`() = runBlocking {
        listOf(0, 30, 100).forEach {
            repository.setCountdownCueVolumePercent(it)

            assertEquals(it, SettingsRepository(dataStore).countdownCueVolumePercent.first())
        }
    }

    @Test
    fun `countdown cue volume outside zero to hundred percent is rejected`() = runBlocking {
        listOf(-1, 101).forEach {
            assertFailsWith<IllegalArgumentException> { repository.setCountdownCueVolumePercent(it) }
        }
        assertEquals(50, repository.countdownCueVolumePercent.first())
    }

    @Test
    fun `invalid stored countdown cue volume falls back to fifty percent`() = runBlocking {
        dataStore.edit { it[intPreferencesKey("countdown_cue_volume_percent")] = 250 }

        assertEquals(50, repository.countdownCueVolumePercent.first())
    }

    @Test
    fun `quick start defaults to phases of three minutes and one minute and the default countdown`() = runBlocking {
        assertEquals(QuickStartSettings(phaseSeconds = listOf(180, 60), countdownSeconds = 5), repository.quickStart.first())
    }

    @Test
    fun `quick start countdown follows the default until it is picked`() = runBlocking {
        repository.setCountdownSeconds(20)
        repository.updateQuickStart { it.stepPhase(0, 1) }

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
        repository.updateQuickStart { it.stepPhase(0, -31).stepPhase(1, -7).addPhase().addPhase().stepPhase(3, 2) }

        val stored = SettingsRepository(dataStore).quickStart.first()

        assertEquals(listOf(25, 25, 30, 40), stored.phaseSeconds)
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

    @Test
    fun `stored work and rest from before the phase list become the first two phases`() = runBlocking {
        dataStore.edit {
            it[intPreferencesKey("quick_start_work_seconds")] = 120
            it[intPreferencesKey("quick_start_rest_seconds")] = 0
        }

        assertEquals(listOf(120, 0), repository.quickStart.first().phaseSeconds)

        repository.updateQuickStart { it.addPhase() }

        assertEquals(listOf(120, 0, 30), SettingsRepository(dataStore).quickStart.first().phaseSeconds)
    }

    @Test
    fun `invalid stored phase list falls back to the stored work and rest`() = runBlocking {
        dataStore.edit {
            it[intPreferencesKey("quick_start_work_seconds")] = 90
            it[intPreferencesKey("quick_start_rest_seconds")] = 30
        }

        for (stored in listOf("", "30,x", "-15", "3615", List(11) { "30" }.joinToString(","))) {
            dataStore.edit { it[stringPreferencesKey("quick_start_phase_seconds")] = stored }

            assertEquals(listOf(90, 30), repository.quickStart.first().phaseSeconds, "stored: '$stored'")
        }
    }

    @Test
    fun `an unreadable store yields the default settings`() = runBlocking {
        val unreadable = SettingsRepository(UnreadableDataStore())

        assertEquals(Workout.DEFAULT_COUNTDOWN_SECONDS, unreadable.countdownSeconds.first())
        assertEquals(SettingsRepository.DEFAULT_SHOW_ROUNDS, unreadable.showRounds.first())
        assertEquals(SettingsRepository.DEFAULT_COUNTDOWN_BEFORE_EACH_PHASE, unreadable.countdownBeforeEachPhase.first())
        assertEquals(SettingsRepository.DEFAULT_TIMER_TEXT_SIZE, unreadable.timerTextSize.first())
        assertEquals(SettingsRepository.DEFAULT_COUNTDOWN_CUE_VOLUME_PERCENT, unreadable.countdownCueVolumePercent.first())
        assertEquals(QuickStartSettings(), unreadable.quickStart.first())
    }
}
