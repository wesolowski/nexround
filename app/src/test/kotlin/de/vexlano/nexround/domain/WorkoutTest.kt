package de.vexlano.nexround.domain

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WorkoutTest {

    private fun phase(name: String, durationMs: Long) = Phase(name = name, durationMs = durationMs, type = PhaseType.WORK)

    @Test
    fun `totalDurationMs sums all phases multiplied by rounds`() {
        val workout = Workout(
            name = "Test",
            phases = listOf(phase("A", 1_000), phase("B", 2_000)),
            rounds = 3,
        )
        assertEquals(3_000L, workout.singleRoundDurationMs)
        assertEquals(9_000L, workout.totalDurationMs)
    }

    @Test
    fun `Workout exceeding 4 hours throws`() {
        assertFailsWith<IllegalArgumentException> {
            Workout(
                name = "Way too long",
                phases = listOf(phase("X", 60 * 60 * 1_000L)),
                rounds = 5,
            )
        }
    }

    @Test
    fun `Workout with blank name is unnamed`() {
        val workout = Workout(name = "  ", phases = listOf(phase("X", 5_000)), rounds = 1)

        assertNull(workout.label)
    }

    @Test
    fun `label is the trimmed name`() {
        assertEquals("Boxen", Workout(name = " Boxen ", phases = listOf(phase("X", 5_000)), rounds = 1).label)
    }

    @Test
    fun `an unrenamed template is labelled by its name key`() {
        val template = Workout(name = "Boxen", phases = listOf(phase("X", 5_000)), rounds = null, nameKey = "boxing")

        assertEquals("Boxing", template.labelWith { if (it == "boxing") "Boxing" else null })
    }

    @Test
    fun `an unknown name key falls back to the stored name`() {
        val template = Workout(name = " Boxen ", phases = listOf(phase("X", 5_000)), rounds = null, nameKey = "gone")

        assertEquals("Boxen", template.labelWith { null })
    }

    @Test
    fun `a workout without name key keeps its own name`() {
        val own = Workout(name = "Sandsack", phases = listOf(phase("X", 5_000)), rounds = null)

        assertEquals("Sandsack", own.labelWith { "Boxing" })
    }

    @Test
    fun `title is the label when the workout is named`() {
        val template = Workout(name = "Boxen", phases = listOf(phase("X", 5_000)), rounds = null, nameKey = "boxing")

        assertEquals("Boxing", template.titleWith { "Boxing" })
        assertEquals("Boxen", template.titleWith { null })
    }

    @Test
    fun `unnamed workout is titled by its phase times`() {
        val unnamed = Workout(name = " ", phases = listOf(phase("Runde", 180_000), phase("", 60_000)), rounds = null)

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
        assertNull(Workout(name = "", phases = listOf(phase("X", 5_000)), rounds = null).countdownSeconds)
    }

    @Test
    fun `countdown accepts off and five to thirty seconds`() {
        listOf(0, 5, 17, 30).forEach {
            assertEquals(it, Workout(name = "", phases = listOf(phase("X", 5_000)), rounds = null, countdownSeconds = it).countdownSeconds)
        }
    }

    @Test
    fun `countdown outside the allowed values throws`() {
        listOf(-1, 1, 4, 31).forEach {
            assertFailsWith<IllegalArgumentException> {
                Workout(name = "", phases = listOf(phase("X", 5_000)), rounds = null, countdownSeconds = it)
            }
        }
    }

    @Test
    fun `Workout at boundary of 4 hours is valid`() {
        val fourHoursMs = 4 * 60 * 60 * 1_000L
        val workout = Workout(
            name = "Boundary",
            phases = listOf(phase("X", fourHoursMs)),
            rounds = 1,
        )
        assertEquals(fourHoursMs, workout.totalDurationMs)
    }

    @Test
    fun `Workout with null rounds is endless and valid`() {
        val workout = Workout(name = "Endless", phases = listOf(phase("X", 5_000)), rounds = null)
        assertEquals(null, workout.rounds)
        assertEquals(null, workout.totalDurationMs)
    }

    @Test
    fun `Workout with zero rounds throws`() {
        assertFailsWith<IllegalArgumentException> {
            Workout(name = "Bad", phases = listOf(phase("X", 5_000)), rounds = 0)
        }
    }

    @Test
    fun `Endless workout with single round at 4 hours is valid`() {
        val fourHoursMs = 4 * 60 * 60 * 1_000L
        val workout = Workout(
            name = "Long endless",
            phases = listOf(phase("X", fourHoursMs)),
            rounds = null,
        )
        assertEquals(fourHoursMs, workout.singleRoundDurationMs)
        assertEquals(null, workout.totalDurationMs)
    }

    @Test
    fun `Endless workout with single round exceeding 4 hours throws`() {
        assertFailsWith<IllegalArgumentException> {
            Workout(
                name = "Too long endless",
                phases = listOf(phase("X", 4 * 60 * 60 * 1_000L), phase("Y", 1_000)),
                rounds = null,
            )
        }
    }
}
