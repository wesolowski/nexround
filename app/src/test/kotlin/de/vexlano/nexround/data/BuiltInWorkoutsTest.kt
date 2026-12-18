package de.vexlano.nexround.data

import de.vexlano.nexround.domain.PhaseType
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BuiltInWorkoutsTest {

    @Test
    fun `boxing preset has round and rest and is endless`() {
        val boxing = BuiltInWorkouts.boxing

        assertEquals("Boxen", boxing.name)
        assertEquals(null, boxing.rounds)
        assertTrue(boxing.isBuiltIn)
        assertEquals(
            listOf(180_000L to PhaseType.WORK, 60_000L to PhaseType.REST),
            boxing.phases.map { it.durationMs to it.type },
        )
    }

    @Test
    fun `hiit preset has four phases in order and is endless`() {
        val hiit = BuiltInWorkouts.hiit

        assertEquals("HIIT", hiit.name)
        assertEquals(null, hiit.rounds)
        assertTrue(hiit.isBuiltIn)
        assertEquals(
            listOf(
                30_000L to PhaseType.WORK,
                30_000L to PhaseType.REST,
                60_000L to PhaseType.WORK,
                30_000L to PhaseType.REST,
            ),
            hiit.phases.map { it.durationMs to it.type },
        )
    }

    @Test
    fun `presets have stable ids`() {
        assertEquals(listOf("preset-boxing", "preset-hiit"), BuiltInWorkouts.all.map { it.id })
        assertEquals(BuiltInWorkouts.all, listOf(BuiltInWorkouts.boxing, BuiltInWorkouts.hiit))
    }

    @Test
    fun `preset phases are unnamed so no phase text is shown`() {
        assertTrue(BuiltInWorkouts.all.flatMap { it.phases }.all { it.name.isEmpty() })
    }

    @Test
    fun `phase colors follow phase type`() {
        BuiltInWorkouts.all.flatMap { it.phases }.forEach {
            assertEquals(BuiltInWorkouts.colorFor(it.type), it.colorHex)
        }
    }
}
