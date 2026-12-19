package de.vexlano.nexround.service

import org.junit.Test
import kotlin.test.assertEquals

class AutoPausePolicyTest {

    @Test
    fun `the window is two hours`() {
        assertEquals(7_200_000L, AutoPausePolicy.AFTER_MS)
    }

    @Test
    fun `the deadline lies two hours after the last interaction`() {
        assertEquals(7_201_000L, AutoPausePolicy.deadlineMs(1_000))
    }
}
