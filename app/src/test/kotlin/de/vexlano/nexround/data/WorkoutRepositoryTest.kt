package de.vexlano.nexround.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import de.vexlano.nexround.domain.Phase
import de.vexlano.nexround.domain.PhaseType
import de.vexlano.nexround.domain.Workout
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class WorkoutRepositoryTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val dataStore by lazy {
        PreferenceDataStoreFactory.create { folder.newFile("test.preferences_pb").also { it.delete() } }
    }

    private val repository by lazy { WorkoutRepository(dataStore) }

    private fun workout(id: String, name: String = "Eigenes") = Workout(
        id = id,
        name = name,
        phases = listOf(Phase(id = "$id-round", name = "Runde", durationMs = 5_000, type = PhaseType.WORK)),
        rounds = null,
    )

    @Test
    fun `empty store is seeded with the delivered templates`() = runBlocking {
        assertEquals(BuiltInWorkouts.all, repository.workouts.first())
        assertEquals(listOf("preset-boxing", "preset-hiit"), storedIds())
    }

    @Test
    fun `saved workouts follow the templates`() = runBlocking {
        val a = workout("a")
        val b = workout("b")

        repository.save(a)
        repository.save(b)

        assertEquals(BuiltInWorkouts.all + listOf(a, b), repository.workouts.first())
    }

    @Test
    fun `saving existing id replaces it in place`() = runBlocking {
        repository.save(workout("a"))
        repository.save(workout("b"))
        val renamed = workout("a", name = "Umbenannt")

        repository.save(renamed)

        assertEquals(BuiltInWorkouts.all + listOf(renamed, workout("b")), repository.workouts.first())
    }

    @Test
    fun `delete removes saved workout`() = runBlocking {
        repository.save(workout("a"))
        repository.save(workout("b"))

        repository.delete("a")

        assertEquals(BuiltInWorkouts.all + workout("b"), repository.workouts.first())
    }

    @Test
    fun `a delivered template is edited in place`() = runBlocking {
        repository.workouts.first()
        val edited = BuiltInWorkouts.boxing.copy(phases = workout("x").phases)

        repository.save(edited)

        assertEquals(listOf(edited, BuiltInWorkouts.hiit), repository.workouts.first())
    }

    @Test
    fun `a deleted delivered template stays gone after a restart`() = runBlocking {
        repository.workouts.first()

        repository.delete(BuiltInWorkouts.hiit.id)

        assertEquals(listOf(BuiltInWorkouts.boxing), WorkoutRepository(dataStore).workouts.first())
    }

    @Test
    fun `deleting every template leaves an empty list after a restart`() = runBlocking {
        repository.workouts.first()

        BuiltInWorkouts.all.forEach { repository.delete(it.id) }

        assertEquals(emptyList(), WorkoutRepository(dataStore).workouts.first())
    }

    @Test
    fun `existing saved workouts are kept behind the seeded templates`() = runBlocking {
        dataStore.edit { it[workoutsKey] = WorkoutJson.encode(listOf(workout("a"), workout("b"))) }

        assertEquals(BuiltInWorkouts.all + listOf(workout("a"), workout("b")), repository.workouts.first())
    }

    @Test
    fun `a template already in the store is not seeded twice`() = runBlocking {
        val stored = BuiltInWorkouts.boxing.copy(name = "Mein Boxen", nameKey = null)
        dataStore.edit { it[workoutsKey] = WorkoutJson.encode(listOf(stored)) }

        assertEquals(listOf(BuiltInWorkouts.hiit, stored), repository.workouts.first())
    }

    @Test
    fun `a save before the first read is kept when the templates are seeded`() = runBlocking {
        repository.save(workout("a"))

        assertEquals(BuiltInWorkouts.all + workout("a"), repository.workouts.first())
    }

    @Test
    fun `corrupt stored data is backed up and left unchanged by seeding`() = runBlocking {
        dataStore.edit { it[workoutsKey] = "{broken" }

        assertEquals(emptyList(), repository.workouts.first())
        assertEquals("{broken", dataStore.data.first()[backupKey])
        assertEquals("{broken", dataStore.data.first()[workoutsKey])
    }

    @Test
    fun `corrupt stored data with an existing backup is left unchanged by seeding`() = runBlocking {
        dataStore.edit {
            it[backupKey] = "first"
            it[workoutsKey] = "{second"
        }

        repository.workouts.first()

        assertEquals("{second", dataStore.data.first()[workoutsKey])
        assertEquals("first", dataStore.data.first()[backupKey])
    }

    @Test
    fun `a failing seed still shows the stored workouts and is retried on the next read`() = runBlocking {
        dataStore.edit { it[workoutsKey] = WorkoutJson.encode(listOf(workout("a"))) }
        val store = FailingWritesDataStore(dataStore)
        val failing = WorkoutRepository(store)

        assertEquals(listOf(workout("a")), failing.workouts.first())

        store.failWrites = false

        assertEquals(BuiltInWorkouts.all + workout("a"), failing.workouts.first())
    }

    @Test
    fun `an unreadable store shows an empty list`() = runBlocking {
        assertEquals(emptyList(), WorkoutRepository(UnreadableDataStore()).workouts.first())
    }

    @Test
    fun `a read error other than an IOException is not hidden`() {
        assertFailsWith<IllegalStateException> {
            runBlocking { WorkoutRepository(UnreadableDataStore(IllegalStateException("bug"))).workouts.first() }
        }
    }

    private class FailingWritesDataStore(private val delegate: DataStore<Preferences>) : DataStore<Preferences> {
        var failWrites = true

        override val data = delegate.data

        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
            if (failWrites) throw IOException("disk full")
            return delegate.updateData(transform)
        }
    }

    private val workoutsKey = stringPreferencesKey("workouts")
    private val backupKey = stringPreferencesKey("workouts_corrupt_backup")
    private val invalidElement = """{"id":"bad","name":"x","phases":[],"rounds":1}"""

    private suspend fun storeValidAndInvalid() {
        val valid = WorkoutJson.encode(listOf(workout("a"))).removeSurrounding("[", "]")
        dataStore.edit { it[workoutsKey] = "[$valid,$invalidElement]" }
    }

    private suspend fun storedIds(): List<String?> {
        val raw = dataStore.data.first()[workoutsKey]
        return requireNotNull(WorkoutJson.parseArray(raw)).map { WorkoutJson.idOf(it) }
    }

    @Test
    fun `invalid stored workout does not hide valid ones`() = runBlocking {
        storeValidAndInvalid()

        assertEquals(BuiltInWorkouts.all + workout("a"), repository.workouts.first())
    }

    @Test
    fun `save keeps invalid stored element unchanged`() = runBlocking {
        storeValidAndInvalid()

        repository.save(workout("b"))

        assertEquals(listOf("a", "bad", "b"), storedIds())
        assertEquals(true, dataStore.data.first()[workoutsKey]?.contains(invalidElement))
        assertEquals(BuiltInWorkouts.all + listOf(workout("a"), workout("b")), repository.workouts.first())
    }

    @Test
    fun `delete keeps invalid stored element unchanged`() = runBlocking {
        storeValidAndInvalid()

        repository.delete("a")

        assertEquals(listOf("bad"), storedIds())
        assertEquals(true, dataStore.data.first()[workoutsKey]?.contains(invalidElement))
    }

    @Test
    fun `save on corrupt data backs up the original and stores the workout`() = runBlocking {
        dataStore.edit { it[workoutsKey] = "{broken" }

        repository.save(workout("a"))

        assertEquals("{broken", dataStore.data.first()[backupKey])
        assertEquals(BuiltInWorkouts.all + workout("a"), repository.workouts.first())
    }

    @Test
    fun `existing backup is not overwritten`() = runBlocking {
        dataStore.edit {
            it[backupKey] = "first"
            it[workoutsKey] = "{second"
        }

        repository.save(workout("a"))

        assertEquals("first", dataStore.data.first()[backupKey])
    }

    @Test
    fun `stored workouts with the old built in flag still load`() = runBlocking {
        val element = WorkoutJson.encode(listOf(workout("a"))).removeSurrounding("[", "]").replace("\"phases\"", "\"isBuiltIn\":true,\"phases\"")
        assertEquals(true, element.contains("isBuiltIn"))
        dataStore.edit { it[workoutsKey] = "[$element]" }

        assertEquals(BuiltInWorkouts.all + workout("a"), repository.workouts.first())
    }
}
