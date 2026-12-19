package de.vexlano.nexround.data

import de.vexlano.nexround.domain.TimerState

/**
 * An active timer as persisted to survive the end of the app process.
 *
 * [state] is the timer state at [anchorMs], a reading of the monotonic clock that
 * keeps counting while the process is dead. [bootCount] identifies the boot the
 * anchor belongs to, because the monotonic clock restarts with every boot.
 * [lastInteractionMs] is the reading of the last start, pause or resume on the same
 * clock; it keeps the auto-pause window across a restore.
 */
data class TimerSnapshot(
    val state: TimerState,
    val anchorMs: Long,
    val bootCount: Int,
    val lastInteractionMs: Long = anchorMs,
) {
    init {
        require(state.isActive) { "Only an active timer can be persisted (got $state)" }
    }

    /** `true` when the snapshot was taken in the current boot and the clock has not gone backwards since. */
    fun isRestorable(currentBootCount: Int, nowMs: Long): Boolean = bootCount == currentBootCount && nowMs >= anchorMs

    companion object {
        /** Returns a snapshot for an active [state], or `null` when there is nothing to persist. */
        fun of(state: TimerState, anchorMs: Long, bootCount: Int, lastInteractionMs: Long = anchorMs): TimerSnapshot? = if (state.isActive) TimerSnapshot(state, anchorMs, bootCount, lastInteractionMs) else null
    }
}
