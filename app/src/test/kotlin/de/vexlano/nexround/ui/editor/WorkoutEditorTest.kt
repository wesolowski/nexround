package de.vexlano.nexround.ui.editor

import de.vexlano.nexround.data.BuiltInWorkouts
import de.vexlano.nexround.domain.PhaseType
import de.vexlano.nexround.domain.Workout
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WorkoutEditorTest {

    private val saved = mutableListOf<Workout>()
    private var defaultCountdown = 5
    private val editor = WorkoutEditor(CoroutineScope(Dispatchers.Unconfined), { defaultCountdown }) { saved += it }

    private fun enterSandsack() {
        editor.newWorkout()
        editor.setName("Sandsack")
        editor.setPhaseName(0, "Arbeit")
        editor.setPhaseMinutes(0, "2")
        editor.setPhaseSeconds(0, "00")
        editor.addPhase()
        editor.setPhaseMinutes(1, "0")
        editor.setPhaseSeconds(1, "30")
    }

    @Test
    fun `editor is closed initially`() {
        assertNull(editor.state.value)
    }

    @Test
    fun `valid new workout is saved and closes the editor`() {
        enterSandsack()

        editor.save()

        assertNull(editor.state.value)
        val workout = saved.single()
        assertEquals("Sandsack", workout.name)
        assertEquals(listOf("Arbeit" to 120_000L, "" to 30_000L), workout.phases.map { it.name to it.durationMs })
        assertEquals(listOf(PhaseType.WORK, PhaseType.REST), workout.phases.map { it.type })
        assertNull(workout.rounds)
    }

    @Test
    fun `workout without a name is saved unnamed`() {
        enterSandsack()
        editor.setName(" ")

        editor.save()

        assertNull(editor.state.value)
        assertEquals("", saved.single().name)
        assertNull(saved.single().label)
    }

    @Test
    fun `new workout starts with the default countdown`() {
        defaultCountdown = 10

        enterSandsack()
        editor.save()

        assertEquals(10, saved.single().countdownSeconds)
    }

    @Test
    fun `countdown can be set per workout`() {
        enterSandsack()
        editor.setCountdown(0)
        editor.save()

        assertEquals(0, saved.single().countdownSeconds)
    }

    @Test
    fun `invalid countdown is ignored`() {
        enterSandsack()
        editor.setCountdown(3)

        assertEquals(5, editor.state.value?.draft?.countdownSeconds)
    }

    @Test
    fun `editing a workout without its own countdown starts with the default`() {
        defaultCountdown = 20

        editor.edit(BuiltInWorkouts.boxing)

        assertEquals(20, editor.state.value?.draft?.countdownSeconds)
    }

    @Test
    fun `no phases shows an error and saves nothing`() {
        enterSandsack()
        editor.removePhase(1)
        editor.removePhase(0)

        editor.save()

        assertEquals(EditorError.NO_PHASES, editor.state.value?.error)
        assertTrue(saved.isEmpty())
    }

    @Test
    fun `zero duration shows an error and saves nothing`() {
        enterSandsack()
        editor.setPhaseMinutes(0, "0")
        editor.setPhaseSeconds(0, "0")

        editor.save()

        assertEquals(EditorError.DURATION_INVALID, editor.state.value?.error)
        assertTrue(saved.isEmpty())
    }

    @Test
    fun `editing after an error clears it`() {
        editor.newWorkout()
        editor.removePhase(0)
        editor.save()
        assertNotNull(editor.state.value?.error)

        editor.setName("Sandsack")

        assertNull(editor.state.value?.error)
    }

    @Test
    fun `duration input drops non digits`() {
        editor.newWorkout()

        editor.setPhaseMinutes(0, "1:2x34")
        editor.setPhaseSeconds(0, "4.56")

        val phase = editor.state.value?.draft?.phases?.single()
        assertEquals("123", phase?.minutes)
        assertEquals("45", phase?.seconds)
    }

    @Test
    fun `editing a saved workout keeps its id`() {
        enterSandsack()
        editor.save()
        val original = saved.single()

        editor.edit(original)
        editor.setName("Sandsack schwer")
        editor.save()

        assertEquals(original.id, saved.last().id)
        assertEquals("Sandsack schwer", saved.last().name)
    }

    @Test
    fun `editing a delivered template saves it in place with its name key`() {
        val editor = WorkoutEditor(CoroutineScope(Dispatchers.Unconfined), shownNameOf = { "Boxing" }) { saved += it }

        editor.edit(BuiltInWorkouts.boxing)
        assertEquals("Boxing", editor.state.value?.draft?.name)
        editor.setPhaseMinutes(0, "2")
        editor.save()

        val edited = saved.single()
        assertEquals(BuiltInWorkouts.boxing.id, edited.id)
        assertEquals(BuiltInWorkouts.BOXING_KEY, edited.nameKey)
        assertEquals(120_000L, edited.phases[0].durationMs)
    }

    @Test
    fun `renaming a delivered template drops its name key`() {
        editor.edit(BuiltInWorkouts.hiit)
        editor.setName("Mein HIIT")
        editor.save()

        val renamed = saved.single()
        assertEquals(BuiltInWorkouts.hiit.id, renamed.id)
        assertEquals("Mein HIIT", renamed.name)
        assertNull(renamed.nameKey)
    }

    @Test
    fun `copy of a preset is saved as a new user workout`() {
        editor.copy(BuiltInWorkouts.boxing, "Boxen (Kopie)")
        editor.setPhaseType(1, PhaseType.WORK)

        editor.save()

        val copy = saved.single()
        assertNotEquals(BuiltInWorkouts.boxing.id, copy.id)
        assertEquals("Boxen (Kopie)", copy.name)
        assertNull(copy.nameKey)
        assertEquals(PhaseType.WORK, copy.phases[1].type)
    }

    @Test
    fun `close discards the draft`() {
        enterSandsack()

        editor.close()
        editor.save()

        assertNull(editor.state.value)
        assertTrue(saved.isEmpty())
    }
}
