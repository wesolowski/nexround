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
        dataStore.edit { it[stringPreferencesKey("workouts")] = "{broken" }

        assertEquals(BuiltInWorkouts.all, repository.workouts.first())
    }
}
