package de.vexlano.nexround.service

import android.app.ApplicationExitInfo

/** How the process that wrote a persisted timer ended, as far as the platform reports it. */
enum class PreviousExit {
    /** The user ended the app deliberately, e.g. with a force stop in the app settings. */
    USER_REQUESTED,

    /** The process ended for any other reason, e.g. the system reclaimed its memory. */
    OTHER,

    /** No exit reason is available: below API 30, no record, or the snapshot stems from this process. */
    UNKNOWN,
    ;

    companion object {
        /** Maps an [ApplicationExitInfo] reason, or `null` without a record, to a [PreviousExit]. */
        fun of(reason: Int?): PreviousExit = when (reason) {
            null -> UNKNOWN
            ApplicationExitInfo.REASON_USER_REQUESTED -> USER_REQUESTED
            else -> OTHER
        }
    }
}

/**
 * Decides whether a persisted timer is continued or discarded based on how the previous
 * process ended. A deliberate end by the user means "start over", like the stop button.
 */
object RestorePolicy {

    /** `true` when the persisted timer is continued, `false` when it is discarded. */
    fun shouldRestore(previousExit: PreviousExit): Boolean = when (previousExit) {
        PreviousExit.USER_REQUESTED -> false
        PreviousExit.OTHER, PreviousExit.UNKNOWN -> true
    }
}
