package de.vexlano.nexround.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import de.vexlano.nexround.domain.Phase
import de.vexlano.nexround.domain.PhaseType
import de.vexlano.nexround.domain.TimerState
import de.vexlano.nexround.domain.Workout
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TimerSnapshotRepositoryTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val dataStore by lazy {
        PreferenceDataStoreFactory.create { folder.newFile("test.preferences_pb").also { it.delete() } }
    }

    private val repository by lazy { TimerSnapshotRepository(dataStore) }

    private val workout = Workout(
        name = "Boxen",
        phases = listOf(Phase(name = "Runde", durationMs = 180_000, type = PhaseType.WORK)),
        rounds = null,
    )

    private val snapshot = TimerSnapshot(
        TimerState.Paused(TimerState.Running(workout, currentRound = 2, currentPhaseIndex = 0, remainingMs = 90_000)),
        anchorMs = 42,
        bootCount = 3,
    )

    @Test
    fun `nothing is stored initially`() = runBlocking {
        assertNull(repository.load())
    }

    @Test
    fun `saved snapshot is loaded back`() = runBlocking {
        repository.save(snapshot)

        assertEquals(snapshot, repository.load())
    }

    @Test
    fun `clear removes the stored snapshot`() = runBlocking {
        repository.save(snapshot)

        repository.clear()

        assertNull(repository.load())
    }

    @Test
    fun `corrupt stored data loads as no snapshot`() = runBlocking {
        dataStore.edit { it[stringPreferencesKey("active_timer")] = "{broken" }

        assertNull(repository.load())
    }

    @Test
    fun `an unreadable store loads as no snapshot`() = runBlocking {
        assertNull(TimerSnapshotRepository(UnreadableDataStore()).load())
    }

    @Test
    fun `a failing save or clear is dropped without an error`() = runBlocking {
        val unreadable = TimerSnapshotRepository(UnreadableDataStore())

        unreadable.save(snapshot)
        unreadable.clear()
    }
}
