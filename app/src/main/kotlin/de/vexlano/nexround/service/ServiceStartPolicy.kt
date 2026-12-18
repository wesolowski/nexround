package de.vexlano.nexround.service

import de.vexlano.nexround.domain.TimerState

/** What the timer service does once a restore has completed. */
enum class RestoreAction {
    /** Enter the foreground and drive the tick loop. */
    PROMOTE_AND_RUN,

    /** Enter the foreground without a tick loop. */
    PROMOTE,

    /** Clear the persisted timer and stop the service. */
    FINISH,

    /** Stop the service. */
    STOP,

    /** Leave the service as it is. */
    NONE,
}

/** Decides how the timer service reacts to a start command and to the end of a restore. */
object ServiceStartPolicy {

    /**
     * `true` when a start command must stop the service instead of entering the foreground:
     * the restore has completed and no timer is active, also when it finished during the restore.
     */
    fun stopsOnStartCommand(restoreCompleted: Boolean, state: TimerState): Boolean = restoreCompleted && (state is TimerState.Idle || state is TimerState.Finished)

    /** Action once the restore has completed with [state]; [isStarted] tells whether a start command arrived. */
    fun afterRestore(state: TimerState, isStarted: Boolean): RestoreAction = when (state) {
        is TimerState.Running, is TimerState.Countdown -> RestoreAction.PROMOTE_AND_RUN
        is TimerState.Paused -> RestoreAction.PROMOTE
        TimerState.Finished -> RestoreAction.FINISH
        TimerState.Idle -> if (isStarted) RestoreAction.STOP else RestoreAction.NONE
    }
}
