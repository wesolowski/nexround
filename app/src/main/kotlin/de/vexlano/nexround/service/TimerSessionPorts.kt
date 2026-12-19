package de.vexlano.nexround.service

import de.vexlano.nexround.data.TimerSnapshot
import de.vexlano.nexround.domain.TimerState

/** Where a [TimerSession] keeps the active timer across the end of the app process. */
interface SnapshotStore {

    /** Reads the persisted timer, or `null` when none is stored. */
    suspend fun load(): TimerSnapshot?

    /** Removes the persisted timer and returns once it is gone. */
    suspend fun discard()

    /**
     * Queues a write of [snapshot], or a removal when it is `null`. Writes run in call order
     * and are not cancelled when the service is destroyed, so a final removal is not lost.
     */
    fun persist(snapshot: TimerSnapshot?)
}

/** The platform side of keeping the timer service started and in the foreground. */
interface ForegroundGate {

    /** Starts the service as a foreground service; `false` when the system refused the start. */
    fun startService(): Boolean

    /** Promotes the started service to the foreground for [state]; `false` when the system refused it. */
    fun promote(state: TimerState): Boolean

    /** Takes the service out of the foreground and removes its notification. */
    fun leave()

    /** Removes the timer notification and releases the wake lock. */
    fun releaseResources()

    /** Stops the service. */
    fun stop()
}

/** Drives the tick loop of a [TimerSession] while a timer counts. */
interface TickLoop {

    /** Calls [onTick] at a fixed interval until [stop]; does nothing while the loop already runs. */
    fun start(onTick: () -> Unit)

    /** Ends the loop; does nothing while it does not run. */
    fun stop()
}

/** Identifies the current boot, since the monotonic clock restarts with every boot. */
fun interface BootCount {
    fun current(): Int
}

/** Tells how the process that may have written the persisted timer ended. */
fun interface PreviousExitSource {
    fun read(): PreviousExit
}
