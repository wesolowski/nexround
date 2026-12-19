package de.vexlano.nexround.ui

import de.vexlano.nexround.domain.Workout
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CountdownOptionsTest {

    @Test
    fun `countdown options are off and five to thirty seconds in steps of five`() {
        assertEquals(listOf(0, 5, 10, 15, 20, 25, 30), COUNTDOWN_OPTIONS)
    }

    @Test
    fun `every countdown option is a valid countdown`() {
        assertTrue(COUNTDOWN_OPTIONS.all(Workout::isValidCountdown))
    }
}
