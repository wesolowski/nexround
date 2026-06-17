package de.nexventus.nexround.domain

object PhaseRules {

    const val WARN_THRESHOLD_MIN_DURATION_MS = 30_000L
    const val WARN_DURATION_MS = 10_000L
    const val TTS_MIN_DURATION_MS = 15_000L
    const val PRE_PHASE_COUNTDOWN_MIN_DURATION_MS = 30_000L

    fun warnThresholdMs(phaseDurationMs: Long): Long? =
        if (phaseDurationMs >= WARN_THRESHOLD_MIN_DURATION_MS) WARN_DURATION_MS else null

    fun shouldAnnounceTts(phaseDurationMs: Long): Boolean =
        phaseDurationMs >= TTS_MIN_DURATION_MS

    fun shouldShowPrePhaseCountdown(phaseDurationMs: Long): Boolean =
        phaseDurationMs >= PRE_PHASE_COUNTDOWN_MIN_DURATION_MS

    fun isInWarnZone(phaseDurationMs: Long, remainingMs: Long): Boolean {
        val threshold = warnThresholdMs(phaseDurationMs) ?: return false
        return remainingMs in 0..threshold
    }
}
