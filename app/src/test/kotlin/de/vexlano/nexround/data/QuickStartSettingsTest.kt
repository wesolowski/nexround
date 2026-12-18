package de.vexlano.nexround.data

import de.vexlano.nexround.domain.PhaseType
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class QuickStartSettingsTest {

    @Test
    fun `quick start becomes an endless unnamed workout of work and rest`() {
        val workout = QuickStartSettings(workSeconds = 180, restSeconds = 60, countdownSeconds = 10).toWorkout()

        assertNull(workout.rounds)
        assertNull(workout.label)
        assertEquals(listOf(PhaseType.WORK to 180_000L, PhaseType.REST to 60_000L), workout.phases.map { it.type to it.durationMs })
        assertEquals(10, workout.countdownSeconds)
        assertEquals(false, workout.isBuiltIn)
    }

    @Test
    fun `zero rest leaves out the rest phase`() {
        val workout = QuickStartSettings(workSeconds = 60, restSeconds = 0, countdownSeconds = 0).toWorkout()

        assertEquals(listOf(PhaseType.WORK), workout.phases.map { it.type })
        assertEquals(0, workout.countdownSeconds)
    }

    @Test
    fun `work and rest change in steps of fifteen seconds`() {
        val settings = QuickStartSettings(workSeconds = 180, restSeconds = 60)

        assertEquals(195, settings.stepWork(1).workSeconds)
        assertEquals(150, settings.stepWork(-2).workSeconds)
        assertEquals(75, settings.stepRest(1).restSeconds)
        assertEquals(45, settings.stepRest(-1).restSeconds)
    }

    @Test
    fun `steps stay within the allowed ranges`() {
        assertEquals(15, QuickStartSettings(workSeconds = 15).stepWork(-1).workSeconds)
        assertEquals(3_600, QuickStartSettings(workSeconds = 3_600).stepWork(1).workSeconds)
        assertEquals(0, QuickStartSettings(restSeconds = 0).stepRest(-1).restSeconds)
        assertEquals(3_600, QuickStartSettings(restSeconds = 3_600).stepRest(1).restSeconds)
    }

    @Test
    fun `invalid values are rejected`() {
        assertFailsWith<IllegalArgumentException> { QuickStartSettings(workSeconds = 0) }
        assertFailsWith<IllegalArgumentException> { QuickStartSettings(restSeconds = -1) }
        assertFailsWith<IllegalArgumentException> { QuickStartSettings(countdownSeconds = 3) }
    }
}
