package de.nexventus.nexround.domain

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class WorkoutTest {

    private fun phase(name: String, durationMs: Long) = Phase(name = name, durationMs = durationMs, type = PhaseType.WORK, colorHex = "#FF0000")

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
    fun `Workout with blank name throws`() {
        assertFailsWith<IllegalArgumentException> {
            Workout(name = "  ", phases = listOf(phase("X", 5_000)), rounds = 1)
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
