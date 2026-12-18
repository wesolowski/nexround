package de.nexventus.nexround.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import de.nexventus.nexround.domain.Phase
import de.nexventus.nexround.domain.PhaseType
import de.nexventus.nexround.domain.Workout
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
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
        phases = listOf(Phase(id = "$id-round", name = "Runde", durationMs = 5_000, type = PhaseType.WORK, colorHex = "#E53935")),
        rounds = null,
    )

    @Test
    fun `empty store yields only presets`() = runBlocking {
        assertEquals(BuiltInWorkouts.all, repository.workouts.first())
    }

    @Test
    fun `saved workouts follow presets`() = runBlocking {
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
    fun `deleting a preset is refused`() = runBlocking {
        assertFailsWith<IllegalArgumentException> { repository.delete(BuiltInWorkouts.boxing.id) }
        assertEquals(BuiltInWorkouts.all, repository.workouts.first())
    }

    @Test
    fun `saving over a preset id is refused`() = runBlocking {
        assertFailsWith<IllegalArgumentException> { repository.save(workout(BuiltInWorkouts.hiit.id)) }
        assertFailsWith<IllegalArgumentException> { repository.save(workout("x").copy(isBuiltIn = true)) }
        assertEquals(BuiltInWorkouts.all, repository.workouts.first())
    }

    @Test
    fun `corrupt stored data yields only presets`() = runBlocking {
        dataStore.edit { it[workoutsKey] = "{broken" }

        assertEquals(BuiltInWorkouts.all, repository.workouts.first())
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
    fun `stored presets or built in workouts are not shown`() = runBlocking {
        val fakePreset = workout(BuiltInWorkouts.boxing.id)
        val builtIn = workout("x").copy(isBuiltIn = true)
        dataStore.edit { it[workoutsKey] = WorkoutJson.encode(listOf(fakePreset, builtIn, workout("a"))) }

        assertEquals(BuiltInWorkouts.all + workout("a"), repository.workouts.first())
    }
}
