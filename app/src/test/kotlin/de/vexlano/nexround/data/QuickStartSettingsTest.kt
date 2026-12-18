package de.vexlano.nexround.data

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class QuickStartSettingsTest {

    @Test
    fun `quick start becomes an endless unnamed workout of all phases in order`() {
        val workout = QuickStartSettings(phaseSeconds = listOf(30, 30, 60, 30), countdownSeconds = 10).toWorkout()

        assertNotNull(workout)
        assertNull(workout.rounds)
        assertNull(workout.label)
        assertEquals(listOf(30_000L, 30_000L, 60_000L, 30_000L), workout.phases.map { it.durationMs })
        assertEquals(10, workout.countdownSeconds)
        assertEquals(false, workout.isBuiltIn)
    }

    @Test
    fun `quick start phases carry no name for the timer to show`() {
        val workout = QuickStartSettings(phaseSeconds = listOf(30, 30, 60)).toWorkout()!!

        assertTrue(workout.phases.all { it.label == null })
        assertEquals(3, workout.phases.map { it.id }.distinct().size)
    }

    @Test
    fun `zero phases are left out`() {
        val workout = QuickStartSettings(phaseSeconds = listOf(0, 60, 0, 45), countdownSeconds = 0).toWorkout()!!

        assertEquals(listOf(60_000L, 45_000L), workout.phases.map { it.durationMs })
        assertEquals(0, workout.countdownSeconds)
    }

    @Test
    fun `all phases zero cannot start and give no workout`() {
        val settings = QuickStartSettings(phaseSeconds = listOf(0, 0))

        assertFalse(settings.canStart)
        assertNull(settings.toWorkout())
    }

    @Test
    fun `one phase above zero is enough to start`() {
        assertTrue(QuickStartSettings(phaseSeconds = listOf(0, 15, 0)).canStart)
    }

    @Test
    fun `defaults are three minutes and one minute`() {
        assertEquals(listOf(180, 60), QuickStartSettings().phaseSeconds)
    }

    @Test
    fun `phases change in steps of five seconds`() {
        val settings = QuickStartSettings(phaseSeconds = listOf(30, 60))

        assertEquals(listOf(35, 60), settings.stepPhase(0, 1).phaseSeconds)
        assertEquals(listOf(25, 60), settings.stepPhase(0, -1).phaseSeconds)
        assertEquals(listOf(20, 60), settings.stepPhase(0, -2).phaseSeconds)
        assertEquals(listOf(30, 65), settings.stepPhase(1, 1).phaseSeconds)
    }

    @Test
    fun `steps stay within the allowed range`() {
        assertEquals(listOf(0), QuickStartSettings(phaseSeconds = listOf(0)).stepPhase(0, -1).phaseSeconds)
        assertEquals(listOf(3_600), QuickStartSettings(phaseSeconds = listOf(3_600)).stepPhase(0, 1).phaseSeconds)
    }

    @Test
    fun `step beyond the total limit or of an unknown phase changes nothing`() {
        val full = QuickStartSettings(phaseSeconds = listOf(3_600, 3_600, 3_600, 3_600, 0))

        assertEquals(full, full.stepPhase(4, 1))
        assertEquals(full, full.stepPhase(5, -1))
        assertEquals(full, full.stepPhase(-1, -1))
    }

    @Test
    fun `plus appends a thirty second phase at the end`() {
        val settings = QuickStartSettings(phaseSeconds = listOf(180, 60)).addPhase()

        assertEquals(listOf(180, 60, 30), settings.phaseSeconds)
    }

    @Test
    fun `no more than ten phases`() {
        val full = QuickStartSettings(phaseSeconds = List(QuickStartSettings.MAX_PHASES) { 30 })

        assertFalse(full.canAddPhase)
        assertEquals(full, full.addPhase())
    }

    @Test
    fun `no phase is added beyond the total limit`() {
        val full = QuickStartSettings(phaseSeconds = listOf(3_600, 3_600, 3_600, 3_600))

        assertFalse(full.canAddPhase)
        assertEquals(full, full.addPhase())
    }

    @Test
    fun `remove takes out the phase at the index and keeps the order`() {
        val settings = QuickStartSettings(phaseSeconds = listOf(30, 45, 60)).removePhase(1)

        assertEquals(listOf(30, 60), settings.phaseSeconds)
    }

    @Test
    fun `the last phase cannot be removed`() {
        val single = QuickStartSettings(phaseSeconds = listOf(60))

        assertFalse(single.canRemovePhase)
        assertEquals(single, single.removePhase(0))
    }

    @Test
    fun `removing an unknown phase changes nothing`() {
        val settings = QuickStartSettings(phaseSeconds = listOf(30, 60))

        assertEquals(settings, settings.removePhase(2))
    }

    @Test
    fun `invalid values are rejected`() {
        assertFailsWith<IllegalArgumentException> { QuickStartSettings(phaseSeconds = emptyList()) }
        assertFailsWith<IllegalArgumentException> { QuickStartSettings(phaseSeconds = listOf(-1)) }
        assertFailsWith<IllegalArgumentException> { QuickStartSettings(phaseSeconds = listOf(3_615)) }
        assertFailsWith<IllegalArgumentException> { QuickStartSettings(phaseSeconds = List(QuickStartSettings.MAX_PHASES + 1) { 30 }) }
        assertFailsWith<IllegalArgumentException> { QuickStartSettings(phaseSeconds = List(5) { 3_600 }) }
        assertFailsWith<IllegalArgumentException> { QuickStartSettings(countdownSeconds = 3) }
    }
}
