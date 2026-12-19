package de.vexlano.nexround.service

import de.vexlano.nexround.data.TimerSnapshot
import de.vexlano.nexround.domain.TimerState
import de.vexlano.nexround.domain.Workout
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Sequences the lifecycle of the active timer: start, restore after the end of the process,
 * a start command of the system and the abandoned start when the system refuses the
 * foreground. Plain Kotlin; the platform is reached through the ports [SnapshotStore],
 * [ForegroundGate], [TickLoop], [BootCount] and [PreviousExitSource].
 *
 * The active timer is persisted on every start, pause, resume, auto-pause while ticking, phase entry and 3-s
 * countdown mark and cleared when it ends. An auto-pause reached during restore is not persisted, since the next
 * restore arrives at the same paused state.
 *
 * Must be used from a single thread; [scope] runs the restore on that thread.
 */
class TimerSession(
    private val controller: TimerController,
    private val clock: TimeSource,
    private val snapshots: SnapshotStore,
    private val foregroundGate: ForegroundGate,
    private val tickLoop: TickLoop,
    private val bootCount: BootCount,
    private val previousExit: PreviousExitSource,
    private val scope: CoroutineScope,
) {
    private val foreground = ForegroundTracker()
    private var isStarted = false
    private var restoreJob: Job? = null

    /** The state the side effects were last derived from; restore sets it to the persisted state. */
    var previousState: TimerState = TimerState.Idle
        private set

    /** Launches the restore of a timer persisted before the previous process ended. */
    fun beginRestore(): Job = scope.launch { restore() }.also { restoreJob = it }

    /**
     * Handles a start command of the system. Returns `false` when the system refused the
     * foreground and the start was abandoned; the service must then not be restarted.
     */
    fun onStartCommand(): Boolean {
        isStarted = true
        if (ServiceStartPolicy.stopsOnStartCommand(restoreJob?.isCompleted == true, controller.state.value)) {
            finishAndStop()
        } else if (!tryStartForeground()) {
            return false
        }
        return true
    }

    /** Records [current] as the observed state and persists it when it passed a cue point. */
    fun onStateObserved(current: TimerState) {
        if (SnapshotPersistPolicy.shouldPersist(previousState, current)) persist()
        previousState = current
    }

    /** Starts [workout] when idle; an abandoned start leaves the timer idle. */
    fun start(workout: Workout, leadInMs: Long = 0) {
        if (!controller.start(workout, leadInMs)) return
        if (!enterForeground()) {
            controller.reset()
            return
        }
        persist()
        startLoop()
    }

    fun pause() {
        controller.pause()
        if (controller.state.value is TimerState.Paused) tickLoop.stop()
        persist()
    }

    fun resume() {
        controller.resume()
        persist()
        startLoop()
    }

    fun reset() {
        controller.reset()
        snapshots.persist(null)
        finishAndStop()
    }

    /**
     * Rebuilds a timer persisted before the previous process ended. A snapshot from an
     * earlier boot, or one left behind by a force stop of the user, is discarded. Sound cues
     * compare against the persisted state, which is written on every phase entry and at every
     * 3-s countdown mark, so a restore replays no cue that already played before the process ended.
     * The service enters the foreground before the timer is rebuilt, so a refused promotion
     * leaves no sound, wake lock or notification behind. Without anything to continue, a
     * service restarted by the system stops itself again.
     */
    private suspend fun restore() {
        val snapshot = snapshots.load()
        val exit = previousExit.read()
        val restorable = snapshot != null &&
            snapshot.isRestorable(bootCount.current(), clock.nowMs()) &&
            RestorePolicy.shouldRestore(exit)
        if (snapshot != null && restorable && controller.state.value is TimerState.Idle) {
            if (!enterForeground(snapshot.state)) return
            previousState = snapshot.state
            controller.restore(snapshot.state, snapshot.anchorMs, snapshot.lastInteractionMs)
        } else if (snapshot != null && !restorable && controller.state.value is TimerState.Idle) {
            snapshots.discard()
        }
        when (ServiceStartPolicy.afterRestore(controller.state.value, isStarted)) {
            RestoreAction.PROMOTE_AND_RUN -> if (enterForeground()) startLoop()
            RestoreAction.PROMOTE -> enterForeground()
            RestoreAction.STOP -> finishAndStop()
            RestoreAction.NONE -> Unit
        }
    }

    /**
     * Starts the service, unless it is already started, and promotes it to the foreground.
     * Returns `false` when the system refused either step; the start is then abandoned.
     */
    private fun enterForeground(state: TimerState = controller.state.value): Boolean {
        if (!isStarted) {
            if (!foregroundGate.startService()) {
                abandonStart()
                return false
            }
            isStarted = true
        }
        return tryStartForeground(state)
    }

    /**
     * Promotes the service to the foreground, at most once until it leaves the foreground again.
     * When the system refuses a start from the background, the service stops itself and keeps
     * the persisted timer, so the next app start restores it instead of the system restarting
     * the service over and over.
     */
    private fun tryStartForeground(state: TimerState = controller.state.value): Boolean = foreground.promoteOnce {
        if (foregroundGate.promote(state)) {
            true
        } else {
            abandonStart()
            false
        }
    }

    /** Gives up a refused start: no tick loop, notification or wake lock stays behind, even while the UI is bound. */
    private fun abandonStart() {
        isStarted = false
        restoreJob?.cancel()
        tickLoop.stop()
        foregroundGate.leave()
        foreground.left()
        foregroundGate.releaseResources()
        foregroundGate.stop()
    }

    /**
     * Ticks the controller until it stops counting on its own (auto-pause, see [AutoPausePolicy]);
     * that pause is persisted and ends the loop.
     */
    private fun startLoop() {
        tickLoop.start {
            controller.tick()
            if (!controller.state.value.isCounting) {
                persist()
                tickLoop.stop()
            }
        }
    }

    private fun finishAndStop() {
        tickLoop.stop()
        foregroundGate.leave()
        foreground.left()
        isStarted = false
        foregroundGate.stop()
    }

    private fun persist() {
        snapshots.persist(TimerSnapshot.of(controller.state.value, controller.anchorMs, bootCount.current(), controller.lastInteractionMs))
    }
}
