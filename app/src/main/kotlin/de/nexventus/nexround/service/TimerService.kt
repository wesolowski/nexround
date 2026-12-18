package de.nexventus.nexround.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Binder
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import androidx.annotation.MainThread
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import de.nexventus.nexround.MainActivity
import de.nexventus.nexround.R
import de.nexventus.nexround.audio.CuePlayer
import de.nexventus.nexround.domain.SoundCueDetector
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
 * Started + bound foreground service that hosts a [TimerController] and drives
 * it once per [TICK_INTERVAL_MS]. Being *started* (not merely bound) keeps it
 * alive after the last client unbinds — e.g. when the screen locks — so the
 * workout keeps running in the background until it finishes or is reset.
 *
 * Elapsed time comes from the monotonic [SystemClock.elapsedRealtime], which
 * counts through deep sleep, so a Doze gap is recovered as a single large delta.
 *
 * All controller access is confined to the main thread: the tick loop runs on
 * [Dispatchers.Main] and the bound control methods are annotated [MainThread],
 * so the loop and control calls never touch the controller concurrently.
 */
class TimerService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val controller = TimerController(TimeSource { SystemClock.elapsedRealtime() })
    private var tickJob: Job? = null
    private var lastShownText: String? = null
    private lateinit var cuePlayer: CuePlayer
    private lateinit var wakeLock: PowerManager.WakeLock
    private val openAppIntent: PendingIntent by lazy {
        val intent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)
    }

    val state: StateFlow<TimerState> get() = controller.state

    inner class LocalBinder : Binder() {
        val service: TimerService get() = this@TimerService
    }

    private val binder = LocalBinder()

    override fun onCreate() {
        super.onCreate()
        createChannel()
        cuePlayer = CuePlayer(this)
        wakeLock = (getSystemService(Context.POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG)
            .apply { setReferenceCounted(false) }
        scope.launch {
            var previous: TimerState = TimerState.Idle
            controller.state.collect { current ->
                onStateTransition(previous, current)
                updateWakeLock(current)
                updateNotification(current)
                previous = current
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIFICATION_ID, buildNotification(controller.state.value))
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder = binder

    /**
     * Detection point for state-driven side effects. Side effects are derived by
     * comparing the previous and current state, never emitted by the engine.
     *
     * States are observed through a [StateFlow], which conflates values emitted
     * back-to-back without suspending in between, so intermediate states may be
     * skipped; detection therefore compares only the observed pair.
     */
    private fun onStateTransition(previous: TimerState, current: TimerState) {
        SoundCueDetector.detect(previous, current).forEach(cuePlayer::play)
    }

    /**
     * Keeps the CPU awake while the timer advances so ticks and cues continue
     * with the screen off. The timeout is a safety net against a leaked lock;
     * the lock is re-acquired on the next state change after it expires.
     */
    private fun updateWakeLock(state: TimerState) {
        if (WakeLockPolicy.shouldHold(state)) {
            if (!wakeLock.isHeld) wakeLock.acquire(WAKE_LOCK_TIMEOUT_MS)
        } else if (wakeLock.isHeld) {
            wakeLock.release()
        }
    }

    @MainThread
    fun start(workout: Workout, leadInMs: Long = 0) {
        if (!controller.start(workout, leadInMs)) return
        ContextCompat.startForegroundService(this, Intent(this, TimerService::class.java))
        startForeground(NOTIFICATION_ID, buildNotification(controller.state.value))
        startLoop()
    }

    @MainThread
    fun pause() {
        controller.pause()
        if (controller.state.value is TimerState.Paused) stopLoop()
    }

    @MainThread
    fun resume() {
        controller.resume()
        startLoop()
    }

    @MainThread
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

    private fun stopLoop() {
        tickJob?.cancel()
        tickJob = null
    }

    private fun finishAndStop() {
        stopLoop()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        if (wakeLock.isHeld) wakeLock.release()
        cuePlayer.release()
        super.onDestroy()
    }

    private fun updateNotification(state: TimerState) {
        if (state !is TimerState.Running && state !is TimerState.Paused && state !is TimerState.Countdown) return
        val text = notificationText(state)
        if (text == lastShownText) return
        lastShownText = text
        notificationManager().notify(NOTIFICATION_ID, buildNotification(state))
    }

    private fun notificationText(state: TimerState): String = when (state) {
        is TimerState.Countdown -> getString(R.string.timer_countdown, state.remainingSeconds)
        is TimerState.Running -> "${state.currentPhase.name} · ${state.remainingMs / 1000}s"
        is TimerState.Paused -> getString(R.string.timer_paused)
        TimerState.Finished -> getString(R.string.timer_finished)
        TimerState.Idle -> ""
    }

    private fun buildNotification(state: TimerState): Notification = NotificationCompat.Builder(this, CHANNEL_ID)
        .setContentTitle(getString(R.string.app_name))
        .setContentText(notificationText(state))
        .setSmallIcon(R.drawable.ic_launcher)
        .setOngoing(state is TimerState.Running || state is TimerState.Countdown)
        .setOnlyAlertOnce(true)
        .setContentIntent(openAppIntent)
        .build()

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
        private const val WAKE_LOCK_TAG = "NexRound:timer"
        private const val WAKE_LOCK_TIMEOUT_MS = 4 * 60 * 60 * 1000L
    }
}
