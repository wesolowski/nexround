package de.nexventus.nexround.service

/**
 * Abstraction over the system time so the timer's tick logic can be driven
 * deterministically in tests. Production uses wall-clock milliseconds.
 */
fun interface TimeSource {
    fun nowMs(): Long
}
