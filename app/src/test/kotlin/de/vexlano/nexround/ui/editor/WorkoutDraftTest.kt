package de.vexlano.nexround.ui.editor

import de.vexlano.nexround.data.BuiltInWorkouts
import de.vexlano.nexround.domain.PhaseType
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WorkoutDraftTest {

    private fun phase(name: String = "Runde", minutes: String = "2", seconds: String = "00", type: PhaseType = PhaseType.WORK) = PhaseDraft(id = name, name = name, minutes = minutes, seconds = seconds, type = type)

    private val valid = WorkoutDraft(
        id = "sandsack",
        name = "Sandsack",
        phases = listOf(phase("Arbeit", "2", "00"), phase("Pause", "0", "30", PhaseType.REST)),
    )

    @Test
    fun `valid draft has no error`() {
        assertNull(valid.validate())
    }

    @Test
    fun `blank name is rejected`() {
        assertEquals(EditorError.NAME_EMPTY, valid.copy(name = "  ").validate())
    }

    @Test
    fun `draft without phases is rejected`() {
        assertEquals(EditorError.NO_PHASES, valid.copy(phases = emptyList()).validate())
    }

    @Test
    fun `phase name is optional and saved blank`() {
        val draft = valid.copy(phases = listOf(phase(name = " ")))

        assertNull(draft.validate())
        assertEquals("", draft.toWorkout().phases.single().name)
    }

    @Test
    fun `zero duration is rejected`() {
        assertEquals(EditorError.DURATION_INVALID, valid.copy(phases = listOf(phase(minutes = "0", seconds = "00"))).validate())
        assertEquals(EditorError.DURATION_INVALID, valid.copy(phases = listOf(phase(minutes = "", seconds = ""))).validate())
    }

    @Test
    fun `seconds above 59 are rejected`() {
        assertEquals(EditorError.DURATION_INVALID, valid.copy(phases = listOf(phase(minutes = "1", seconds = "60"))).validate())
    }

    @Test
    fun `round longer than four hours is rejected`() {
        val tooLong = valid.copy(phases = listOf(phase(minutes = "240", seconds = "00"), phase(minutes = "0", seconds = "01")))

        assertEquals(EditorError.TOO_LONG, tooLong.validate())
    }

    @Test
    fun `empty minutes or seconds count as zero`() {
        assertEquals(5_000L, WorkoutDraft.durationMsOf(phase(minutes = "", seconds = "5")))
        assertEquals(120_000L, WorkoutDraft.durationMsOf(phase(minutes = "2", seconds = "")))
    }

    @Test
    fun `valid draft becomes an endless user workout with colors from the phase type`() {
        val workout = valid.copy(name = " Sandsack ").toWorkout()

        assertEquals("sandsack", workout.id)
        assertEquals("Sandsack", workout.name)
        assertNull(workout.rounds)
        assertEquals(false, workout.isBuiltIn)
        assertEquals(listOf(120_000L, 30_000L), workout.phases.map { it.durationMs })
        assertEquals(listOf(PhaseType.WORK, PhaseType.REST), workout.phases.map { it.type })
        assertEquals(listOf(BuiltInWorkouts.colorFor(PhaseType.WORK), BuiltInWorkouts.colorFor(PhaseType.REST)), workout.phases.map { it.colorHex })
    }

    @Test
    fun `invalid draft cannot become a workout`() {
        assertFailsWith<IllegalArgumentException> { valid.copy(name = "").toWorkout() }
    }

    @Test
    fun `editing keeps the ids and durations of the workout`() {
        val workout = valid.toWorkout()

        val draft = WorkoutDraft.of(workout)

        assertEquals(valid, draft)
        assertEquals(workout, draft.toWorkout())
    }

    @Test
    fun `copy of a preset gets the new name and new ids`() {
        val preset = BuiltInWorkouts.boxing

        val copy = WorkoutDraft.copyOf(preset, "Boxen (Kopie)").toWorkout()

        assertEquals("Boxen (Kopie)", copy.name)
        assertNotEquals(preset.id, copy.id)
        assertTrue(copy.phases.none { phase -> preset.phases.any { it.id == phase.id } })
        assertEquals(preset.phases.map { it.durationMs }, copy.phases.map { it.durationMs })
        assertEquals(false, copy.isBuiltIn)
    }

    @Test
    fun `durations are shown as minutes and padded seconds`() {
        val draft = WorkoutDraft.of(BuiltInWorkouts.hiit)

        assertEquals(listOf("0" to "30", "0" to "30", "1" to "00", "0" to "30"), draft.phases.map { it.minutes to it.seconds })
    }

    @Test
    fun `new draft has an empty name and one work phase`() {
        val draft = WorkoutDraft.empty()

        assertEquals("", draft.name)
        assertEquals(listOf(PhaseType.WORK), draft.phases.map { it.type })
    }

    @Test
    fun `added phase alternates between work and rest`() {
        val draft = WorkoutDraft.empty().addPhase().addPhase()

        assertEquals(listOf(PhaseType.WORK, PhaseType.REST, PhaseType.WORK), draft.phases.map { it.type })
        assertTrue(draft.phases.all { it.name.isEmpty() })
    }

    @Test
    fun `phases can be removed and moved`() {
        val three = valid.copy(phases = valid.phases + phase("Sprint"))

        assertEquals(listOf("Arbeit", "Sprint"), three.removePhase(1).phases.map { it.name })
        assertEquals(listOf("Pause", "Arbeit", "Sprint"), three.movePhase(1, -1).phases.map { it.name })
        assertEquals(listOf("Arbeit", "Sprint", "Pause"), three.movePhase(1, 1).phases.map { it.name })
        assertEquals(three, three.movePhase(0, -1))
        assertEquals(three, three.movePhase(2, 1))
    }

    @Test
    fun `digit input keeps only digits up to the max length`() {
        assertEquals("12", WorkoutDraft.digits("1a2", 3))
        assertEquals("12", WorkoutDraft.digits("123", 2))
        assertEquals("", WorkoutDraft.digits("-,.", 2))
    }
}
