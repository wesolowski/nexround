package de.vexlano.nexround.domain

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WorkoutTest {

    private fun phase(name: String, durationMs: Long) = Phase(name = name, durationMs = durationMs, type = PhaseType.WORK)

    @Test
    fun `round duration sums all phases`() {
        val workout = Workout(
            name = "Test",
            phases = listOf(phase("A", 1_000), phase("B", 2_000)),
        )
        assertEquals(3_000L, workout.roundDurationMs)
    }

    @Test
    fun `Workout with blank name is unnamed`() {
        val workout = Workout(name = "  ", phases = listOf(phase("X", 5_000)))

        assertNull(workout.label)
    }

    @Test
    fun `label is the trimmed name`() {
        assertEquals("Boxen", Workout(name = " Boxen ", phases = listOf(phase("X", 5_000))).label)
    }

    @Test
    fun `an unrenamed template is labelled by its name key`() {
        val template = Workout(name = "Boxen", phases = listOf(phase("X", 5_000)), nameKey = "boxing")

        assertEquals("Boxing", template.labelWith { if (it == "boxing") "Boxing" else null })
    }

    @Test
    fun `an unknown name key falls back to the stored name`() {
        val template = Workout(name = " Boxen ", phases = listOf(phase("X", 5_000)), nameKey = "gone")

        assertEquals("Boxen", template.labelWith { null })
    }

    @Test
    fun `a workout without name key keeps its own name`() {
        val own = Workout(name = "Sandsack", phases = listOf(phase("X", 5_000)))

        assertEquals("Sandsack", own.labelWith { "Boxing" })
    }

    @Test
    fun `title is the label when the workout is named`() {
        val template = Workout(name = "Boxen", phases = listOf(phase("X", 5_000)), nameKey = "boxing")

        assertEquals("Boxing", template.titleWith { "Boxing" })
        assertEquals("Boxen", template.titleWith { null })
    }

    @Test
    fun `unnamed workout is titled by its phase times`() {
        val unnamed = Workout(name = " ", phases = listOf(phase("Runde", 180_000), phase("", 60_000)))

        assertEquals("3:00 / 1:00", unnamed.titleWith { null })
    }

    @Test
    fun `default countdown is a valid countdown`() {
        assertTrue(Workout.isValidCountdown(Workout.DEFAULT_COUNTDOWN_SECONDS))
    }

    @Test
    fun `requireValidCountdown accepts valid values and rejects the rest`() {
        listOf(0, 5, 30).forEach { Workout.requireValidCountdown(it) }
        listOf(-1, 4, 31).forEach { assertFailsWith<IllegalArgumentException> { Workout.requireValidCountdown(it) } }
    }

    @Test
    fun `countdown is optional and defaults to none`() {
        assertNull(Workout(name = "", phases = listOf(phase("X", 5_000))).countdownSeconds)
    }

    @Test
    fun `countdown accepts off and five to thirty seconds`() {
        listOf(0, 5, 17, 30).forEach {
            assertEquals(it, Workout(name = "", phases = listOf(phase("X", 5_000)), countdownSeconds = it).countdownSeconds)
        }
    }

    @Test
    fun `countdown outside the allowed values throws`() {
        listOf(-1, 1, 4, 31).forEach {
            assertFailsWith<IllegalArgumentException> {
                Workout(name = "", phases = listOf(phase("X", 5_000)), countdownSeconds = it)
            }
        }
    }

    @Test
    fun `Endless workout with single round at 4 hours is valid`() {
        val fourHoursMs = 4 * 60 * 60 * 1_000L
        val workout = Workout(
            name = "Long endless",
            phases = listOf(phase("X", fourHoursMs)),
        )
        assertEquals(fourHoursMs, workout.roundDurationMs)
    }

    @Test
    fun `Endless workout with single round exceeding 4 hours throws`() {
        assertFailsWith<IllegalArgumentException> {
            Workout(
                name = "Too long endless",
                phases = listOf(phase("X", 4 * 60 * 60 * 1_000L), phase("Y", 1_000)),
            )
        }
    }
}
