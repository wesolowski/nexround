package de.vexlano.nexround.service

import android.app.ApplicationExitInfo
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RestorePolicyTest {

    @Test
    fun `discards the timer after the user ended the app deliberately`() {
        assertFalse(RestorePolicy.shouldRestore(PreviousExit.USER_REQUESTED))
    }

    @Test
    fun `restores the timer after the system ended the app`() {
        assertTrue(RestorePolicy.shouldRestore(PreviousExit.OTHER))
    }

    @Test
    fun `restores the timer when no exit reason is available`() {
        assertTrue(RestorePolicy.shouldRestore(PreviousExit.UNKNOWN))
    }

    @Test
    fun `maps a missing exit record to unknown`() {
        assertEquals(PreviousExit.UNKNOWN, PreviousExit.of(null))
    }

    @Test
    fun `maps a user requested exit to user requested`() {
        assertEquals(PreviousExit.USER_REQUESTED, PreviousExit.of(ApplicationExitInfo.REASON_USER_REQUESTED))
    }

    @Test
    fun `maps a low memory exit to other`() {
        assertEquals(PreviousExit.OTHER, PreviousExit.of(ApplicationExitInfo.REASON_LOW_MEMORY))
    }
}
