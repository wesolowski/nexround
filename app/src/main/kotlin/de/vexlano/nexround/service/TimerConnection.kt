package de.vexlano.nexround.service

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import de.vexlano.nexround.domain.TimerState
import de.vexlano.nexround.domain.Workout
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** What the screen may do with the timer hosted by [TimerService]. All calls must come from the main thread. */
interface TimerControls {

    /** The current timer state. */
    val state: StateFlow<TimerState>

    /** Starts [workout] after a start countdown of [leadInMs]. */
    fun start(workout: Workout, leadInMs: Long = 0)

    fun pause()

    fun resume()

    /** Stops the workout and returns to idle. */
    fun reset()
}

/** A binding to the timer; [controls] is `null` while it is not connected. */
interface TimerConnection {

    val controls: StateFlow<TimerControls?>

    /** Ends the binding; the timer keeps running when it was started. */
    fun close()
}

/** Binds to [TimerService] from creation until [close]. */
class BoundTimerConnection(private val context: Context) : TimerConnection {

    private val connected = MutableStateFlow<TimerControls?>(null)

    override val controls: StateFlow<TimerControls?> = connected.asStateFlow()

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            connected.value = (binder as TimerService.LocalBinder).service
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            connected.value = null
        }
    }

    init {
        context.bindService(Intent(context, TimerService::class.java), connection, Context.BIND_AUTO_CREATE)
    }

    override fun close() {
        context.unbindService(connection)
    }
}
