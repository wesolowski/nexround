package de.vexlano.nexround.domain

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PhaseTest {

    private fun phase(name: String) = Phase(name = name, durationMs = 1_000, type = PhaseType.WORK, colorHex = "#FF0000")

    @Test
    fun `label is the name for a named phase`() {
        assertEquals("Jab", phase("Jab").label)
    }

    @Test
    fun `label trims surrounding whitespace`() {
        assertEquals("Jab Cross", phase("  Jab Cross \t").label)
    }

    @Test
    fun `label is null for an empty name`() {
        assertNull(phase("").label)
    }

    @Test
    fun `label is null for a whitespace-only name`() {
        assertNull(phase("   ").label)
    }
}
