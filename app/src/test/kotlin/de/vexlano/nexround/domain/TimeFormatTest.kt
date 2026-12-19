package de.vexlano.nexround.domain

import org.junit.Test
import kotlin.test.assertEquals

class TimeFormatTest {

    @Test
    fun `formats time as minutes and zero padded seconds`() {
        assertEquals("3:00", TimeFormat.clock(180_000))
        assertEquals("0:05", TimeFormat.clock(5_000))
        assertEquals("0:00", TimeFormat.clock(0))
        assertEquals("12:34", TimeFormat.clock(754_000))
        assertEquals("240:00", TimeFormat.clock(4 * 60 * 60 * 1_000L))
    }

    @Test
    fun `rounds partial seconds up so zero only shows at the very end`() {
        assertEquals("3:00", TimeFormat.clock(179_001))
        assertEquals("2:59", TimeFormat.clock(179_000))
        assertEquals("0:01", TimeFormat.clock(1))
    }

    @Test
    fun `whole seconds round a partial second up`() {
        assertEquals(0, TimeFormat.secondsRoundedUp(0))
        assertEquals(1, TimeFormat.secondsRoundedUp(1))
        assertEquals(1, TimeFormat.secondsRoundedUp(1_000))
        assertEquals(2, TimeFormat.secondsRoundedUp(1_001))
    }
}
