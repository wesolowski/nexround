package de.nexventus.nexround.domain

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PhaseRulesTest {

    @Test
    fun `warnThresholdMs returns null for phases under 30s`() {
        assertNull(PhaseRules.warnThresholdMs(5_000))
        assertNull(PhaseRules.warnThresholdMs(15_000))
        assertNull(PhaseRules.warnThresholdMs(29_999))
    }

    @Test
    fun `warnThresholdMs returns 10s for phases at or above 30s`() {
        assertEquals(10_000L, PhaseRules.warnThresholdMs(30_000))
        assertEquals(10_000L, PhaseRules.warnThresholdMs(120_000))
        assertEquals(10_000L, PhaseRules.warnThresholdMs(180_000))
    }

    @Test
    fun `shouldAnnounceTts requires at least 15s phase`() {
        assertFalse(PhaseRules.shouldAnnounceTts(5_000))
        assertFalse(PhaseRules.shouldAnnounceTts(14_999))
        assertTrue(PhaseRules.shouldAnnounceTts(15_000))
        assertTrue(PhaseRules.shouldAnnounceTts(180_000))
    }

    @Test
    fun `shouldShowPrePhaseCountdown requires at least 30s phase`() {
        assertFalse(PhaseRules.shouldShowPrePhaseCountdown(5_000))
        assertFalse(PhaseRules.shouldShowPrePhaseCountdown(29_999))
        assertTrue(PhaseRules.shouldShowPrePhaseCountdown(30_000))
        assertTrue(PhaseRules.shouldShowPrePhaseCountdown(180_000))
    }

    @Test
    fun `isInWarnZone returns false for short phases`() {
        assertFalse(PhaseRules.isInWarnZone(phaseDurationMs = 5_000, remainingMs = 1_000))
        assertFalse(PhaseRules.isInWarnZone(phaseDurationMs = 15_000, remainingMs = 5_000))
    }

    @Test
    fun `isInWarnZone returns true within last 10s of long phase`() {
        assertTrue(PhaseRules.isInWarnZone(phaseDurationMs = 180_000, remainingMs = 10_000))
        assertTrue(PhaseRules.isInWarnZone(phaseDurationMs = 180_000, remainingMs = 1_000))
        assertTrue(PhaseRules.isInWarnZone(phaseDurationMs = 180_000, remainingMs = 0))
    }

    @Test
    fun `isInWarnZone returns false outside warn zone`() {
        assertFalse(PhaseRules.isInWarnZone(phaseDurationMs = 180_000, remainingMs = 10_001))
        assertFalse(PhaseRules.isInWarnZone(phaseDurationMs = 180_000, remainingMs = 100_000))
    }
}
