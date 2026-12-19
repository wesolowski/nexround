package de.vexlano.nexround.service

/**
 * Abstraction over a monotonic clock so the timer's tick logic can be driven
 * deterministically in tests. Production reads milliseconds since boot, which keep
 * counting in deep sleep and do not jump when the user changes the wall-clock time.
 */
fun interface TimeSource {
    fun nowMs(): Long
}
