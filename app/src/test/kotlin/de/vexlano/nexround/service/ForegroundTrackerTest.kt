package de.vexlano.nexround.service

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ForegroundTrackerTest {

    private val tracker = ForegroundTracker()
    private var promotions = 0

    private fun promote(allowed: Boolean = true): Boolean = tracker.promoteOnce {
        promotions++
        allowed
    }

    @Test
    fun `promotes only once while in the foreground`() {
        assertTrue(promote())
        assertTrue(promote())
        assertTrue(promote())

        assertEquals(1, promotions)
        assertTrue(tracker.isForeground)
    }

    @Test
    fun `promotes again after leaving the foreground`() {
        promote()
        tracker.left()

        assertFalse(tracker.isForeground)
        assertTrue(promote())
        assertEquals(2, promotions)
    }

    @Test
    fun `a refused promotion leaves the service in the background`() {
        assertFalse(promote(allowed = false))

        assertFalse(tracker.isForeground)
        assertTrue(promote())
        assertEquals(2, promotions)
    }
}
