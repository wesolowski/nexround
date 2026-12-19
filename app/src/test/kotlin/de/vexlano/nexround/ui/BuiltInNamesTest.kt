package de.vexlano.nexround.ui

import de.vexlano.nexround.R
import de.vexlano.nexround.data.BuiltInWorkouts
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BuiltInNamesTest {

    private val strings = mapOf(R.string.workout_name_boxing to "Boxing", R.string.workout_name_hiit to "HIIT")

    @Test
    fun `known keys resolve to their string resource`() {
        val nameOf = BuiltInNames.from { strings.getValue(it) }

        assertEquals("Boxing", nameOf(BuiltInWorkouts.BOXING_KEY))
        assertEquals("HIIT", nameOf(BuiltInWorkouts.HIIT_KEY))
    }

    @Test
    fun `an unknown key resolves to null`() {
        assertNull(BuiltInNames.from { strings.getValue(it) }("custom"))
    }

    @Test
    fun `one resolver is created per language and reused for every lookup`() = runBlocking {
        var created = 0
        val resolvers = BuiltInNames.perLanguage(flowOf("en", "de")) {
            created++
            BuiltInNames.from { strings.getValue(it) }
        }.toList()

        repeat(100) { resolvers.forEach { it(BuiltInWorkouts.BOXING_KEY) } }

        assertEquals(2, resolvers.size)
        assertEquals(2, created)
    }
}
