package de.nexventus.nexround.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Binder
import android.os.IBinder
import androidx.core.app.NotificationCompat
import de.nexventus.nexround.R
import de.nexventus.nexround.domain.TimerState
import de.nexventus.nexround.domain.Workout
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Foreground service that hosts a [TimerController] and drives it once per
 * [TICK_INTERVAL_MS]. It exposes the live [TimerState] to bound clients and
 * mirrors it into an ongoing notification.
 *
 * All controller access is confined to the main thread ([Dispatchers.Main]),
 * so the tick loop and bound control calls never touch the controller
 * concurrently.
 */
class TimerService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val controller = TimerController(TimeSource { System.currentTimeMillis() })
    private var tickJob: Job? = null

    val state: StateFlow<TimerState> get() = controller.state

    inner class LocalBinder : Binder() {
        val service: TimerService get() = this@TimerService
    }

    private val binder = LocalBinder()

    override fun onCreate() {
        super.onCreate()
        createChannel()
        scope.launch {
            var previous: TimerState = TimerState.Idle
            controller.state.collect { current ->
                onStateTransition(previous, current)
                updateNotification(current)
                previous = current
            }
        }
    }

    /**
     * Detection point for state-driven side effects (bell, vibration, spoken
     * countdown). Side effects are derived by comparing the previous and current
     * state, never emitted by the engine. Concrete effects arrive in a later ticket.
     */
    private fun onStateTransition(previous: TimerState, current: TimerState) {
    }

    override fun onBind(intent: Intent?): IBinder = binder

    fun start(workout: Workout) {
        controller.start(workout)
        startForeground(NOTIFICATION_ID, buildNotification(controller.state.value))
        startLoop()
    }

    fun pause() {
        controller.pause()
    }

    fun resume() {
        controller.resume()
        startLoop()
    }

    fun reset() {
        controller.reset()
        finishAndStop()
    }

    private fun startLoop() {
        if (tickJob?.isActive == true) return
        tickJob = scope.launch {
            while (isActive) {
                delay(TICK_INTERVAL_MS)
                controller.tick()
                if (controller.state.value is TimerState.Finished) {
                    finishAndStop()
                    break
                }
            }
        }
    }

    private fun finishAndStop() {
        tickJob?.cancel()
        tickJob = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun updateNotification(state: TimerState) {
        if (state is TimerState.Idle) return
        notificationManager().notify(NOTIFICATION_ID, buildNotification(state))
    }

    private fun buildNotification(state: TimerState): Notification {
        val text = when (state) {
            is TimerState.Running -> "${state.currentPhase.name} · ${state.remainingMs / 1000}s"
            is TimerState.Paused -> getString(R.string.timer_paused)
            TimerState.Finished -> getString(R.string.timer_finished)
            TimerState.Idle -> ""
        }
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_launcher)
            .setOngoing(state is TimerState.Running)
            .setOnlyAlertOnce(true)
            .build()
    }

    private fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.timer_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        )
        notificationManager().createNotificationChannel(channel)
    }

    private fun notificationManager(): NotificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    companion object {
        private const val CHANNEL_ID = "timer"
        private const val NOTIFICATION_ID = 1
        private const val TICK_INTERVAL_MS = 100L
    }
}
