package de.vexlano.nexround.service

/**
 * Pauses a forgotten workout: once [AFTER_MS] have passed since the last start, pause or
 * resume, the timer pauses on its own, so the CPU is no longer kept awake indefinitely.
 */
object AutoPausePolicy {

    /** Time without any start, pause or resume after which the timer pauses: two hours. */
    const val AFTER_MS: Long = 2 * 60 * 60 * 1000L

    /** Time-source reading at which a timer last operated at [lastInteractionMs] pauses. */
    fun deadlineMs(lastInteractionMs: Long): Long = lastInteractionMs + AFTER_MS
}
