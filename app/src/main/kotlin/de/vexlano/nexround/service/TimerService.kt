package de.vexlano.nexround.service

import android.app.ActivityManager
import android.app.ForegroundServiceStartNotAllowedException
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import androidx.annotation.MainThread
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import de.vexlano.nexround.MainActivity
import de.vexlano.nexround.R
import de.vexlano.nexround.audio.CuePlayer
import de.vexlano.nexround.data.SettingsRepository
import de.vexlano.nexround.data.TimerSnapshot
import de.vexlano.nexround.data.TimerSnapshotRepository
import de.vexlano.nexround.data.appDataStore
import de.vexlano.nexround.data.timerSnapshotDataStore
import de.vexlano.nexround.domain.SoundCueDetector
import de.vexlano.nexround.domain.TimerState
import de.vexlano.nexround.domain.Workout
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
 *
 * The active timer is persisted on every start, pause, resume, phase entry and 3-s countdown
 * mark and cleared when it ends. The service is sticky: after the system ends the process, the restarted
 * service rebuilds the timer from the persisted state and the time elapsed since.
 */
class TimerService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val controller = TimerController(TimeSource { SystemClock.elapsedRealtime() })
    private var tickJob: Job? = null
    private var lastShownText: String? = null
    private lateinit var localizedContext: Context
    private var previousState: TimerState = TimerState.Idle
    private var isStarted = false
    private val foreground = ForegroundTracker()
    private var restoreJob: Job? = null
    private val persistScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val snapshotRepository by lazy { TimerSnapshotRepository(timerSnapshotDataStore) }
    private val settingsRepository by lazy { SettingsRepository(appDataStore) }
    private var countdownBeforeEachPhase = SettingsRepository.DEFAULT_COUNTDOWN_BEFORE_EACH_PHASE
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
        refreshLocalizedContext()
        createChannel()
        cuePlayer = CuePlayer(this).apply { countdownVolumePercent = SettingsRepository.DEFAULT_COUNTDOWN_CUE_VOLUME_PERCENT }
        wakeLock = (getSystemService(Context.POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG)
            .apply { setReferenceCounted(false) }
        scope.launch {
            settingsRepository.countdownBeforeEachPhase.collect { countdownBeforeEachPhase = it }
        }
        scope.launch {
            settingsRepository.countdownCueVolumePercent.collect { cuePlayer.countdownVolumePercent = it }
        }
        scope.launch {
            controller.state.collect { current ->
                if (LocaleRefreshPolicy.shouldRefresh(previousState, current)) refreshLocalizedContext()
                onStateTransition(previousState, current)
                updateWakeLock(current)
                updateNotification(current)
                if (SnapshotPersistPolicy.shouldPersist(previousState, current)) saveSnapshot()
                previousState = current
            }
        }
        restoreJob = scope.launch { restore() }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        isStarted = true
        refreshLocalizedContext()
        if (ServiceStartPolicy.stopsOnStartCommand(restoreJob?.isCompleted == true, controller.state.value)) {
            finishAndStop()
        } else if (!tryStartForeground()) {
            return START_NOT_STICKY
        }
        return START_STICKY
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
        val snapshot = snapshotRepository.load()
        val previousExit = previousExit()
        val restorable = snapshot != null &&
            snapshot.isRestorable(bootCount(), SystemClock.elapsedRealtime()) &&
            RestorePolicy.shouldRestore(previousExit)
        if (snapshot != null && restorable && controller.state.value is TimerState.Idle) {
            if (!enterForeground(snapshot.state)) return
            previousState = snapshot.state
            controller.restore(snapshot.state, snapshot.anchorMs)
        } else if (snapshot != null && !restorable && controller.state.value is TimerState.Idle) {
            snapshotRepository.clear()
        }
        when (ServiceStartPolicy.afterRestore(controller.state.value, isStarted)) {
            RestoreAction.PROMOTE_AND_RUN -> if (enterForeground()) startLoop()

            RestoreAction.PROMOTE -> enterForeground()

            RestoreAction.FINISH -> {
                clearSnapshot()
                finishAndStop()
            }

            RestoreAction.STOP -> finishAndStop()

            RestoreAction.NONE -> Unit
        }
    }

    /**
     * How the previous process ended. Only the first restore in a process can face a snapshot
     * written by the previous one, so later restores in the same process report
     * [PreviousExit.UNKNOWN]. Exit reasons are available from API 30.
     */
    private fun previousExit(): PreviousExit {
        if (previousExitConsumed) return PreviousExit.UNKNOWN
        previousExitConsumed = true
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return PreviousExit.UNKNOWN
        val reason = getSystemService(ActivityManager::class.java)
            .getHistoricalProcessExitReasons(packageName, 0, 1)
            .firstOrNull()
            ?.reason
        return PreviousExit.of(reason)
    }

    /**
     * Starts the service, unless it is already started, and promotes it to the foreground.
     * Returns `false` when the system refused either step; the start is then abandoned.
     */
    private fun enterForeground(state: TimerState = controller.state.value): Boolean {
        if (!isStarted) {
            try {
                ContextCompat.startForegroundService(this, Intent(this, TimerService::class.java))
                isStarted = true
            } catch (e: IllegalStateException) {
                if (!isStartNotAllowed(e)) throw e
                abandonStart()
                return false
            }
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
        try {
            startForeground(NOTIFICATION_ID, buildNotification(state))
            true
        } catch (e: IllegalStateException) {
            if (!isStartNotAllowed(e)) throw e
            abandonStart()
            false
        }
    }

    /** Gives up a refused start: no tick loop, notification or wake lock stays behind, even while the UI is bound. */
    private fun abandonStart() {
        isStarted = false
        restoreJob?.cancel()
        stopLoop()
        stopForeground(STOP_FOREGROUND_REMOVE)
        foreground.left()
        notificationManager().cancel(NOTIFICATION_ID)
        if (wakeLock.isHeld) wakeLock.release()
        stopSelf()
    }

    private fun isStartNotAllowed(e: IllegalStateException): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && e is ForegroundServiceStartNotAllowedException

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
        SoundCueDetector.detect(previous, current, countdownBeforeEachPhase).forEach(cuePlayer::play)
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
        if (!enterForeground()) {
            controller.reset()
            return
        }
        saveSnapshot()
        startLoop()
    }

    @MainThread
    fun pause() {
        controller.pause()
        if (controller.state.value is TimerState.Paused) stopLoop()
        saveSnapshot()
    }

    @MainThread
    fun resume() {
        controller.resume()
        saveSnapshot()
        startLoop()
    }

    @MainThread
    fun reset() {
        controller.reset()
        clearSnapshot()
        finishAndStop()
    }

    /**
     * Persists the active timer, or clears the stored one when none is active. Writes run
     * in call order on a scope that outlives [onDestroy], so a final clear is not lost.
     */
    private fun saveSnapshot() {
        val snapshot = TimerSnapshot.of(controller.state.value, controller.anchorMs, bootCount())
        persistScope.launch { if (snapshot != null) snapshotRepository.save(snapshot) else snapshotRepository.clear() }
    }

    private fun clearSnapshot() {
        persistScope.launch { snapshotRepository.clear() }
    }

    private fun bootCount(): Int = Settings.Global.getInt(contentResolver, Settings.Global.BOOT_COUNT, UNKNOWN_BOOT_COUNT)

    private fun startLoop() {
        if (tickJob?.isActive == true) return
        tickJob = scope.launch {
            while (isActive) {
                delay(TICK_INTERVAL_MS)
                controller.tick()
                if (controller.state.value is TimerState.Finished) {
                    clearSnapshot()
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
        foreground.left()
        isStarted = false
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        notificationManager().cancel(NOTIFICATION_ID)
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
        is TimerState.Countdown -> localizedString(R.string.timer_countdown, state.remainingSeconds)
        is TimerState.Running -> listOfNotNull(state.currentPhase.label, "${state.remainingMs / 1000}s").joinToString(" · ")
        is TimerState.Paused -> localizedString(R.string.timer_paused)
        TimerState.Finished -> localizedString(R.string.timer_finished)
        TimerState.Idle -> localizedString(R.string.timer_preparing)
    }

    /** Reads [id] in the app language chosen in the settings, which a service context does not carry below API 33. */
    private fun localizedString(id: Int, vararg args: Any): String = localizedContext.getString(id, *args)

    private fun refreshLocalizedContext() {
        localizedContext = ContextCompat.getContextForLanguage(this)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        refreshLocalizedContext()
        createChannel()
        lastShownText = null
        updateNotification(controller.state.value)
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
            localizedString(R.string.timer_channel_name),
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
        private const val UNKNOWN_BOOT_COUNT = -1
        private var previousExitConsumed = false
    }
}
