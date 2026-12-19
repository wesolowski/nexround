package de.vexlano.nexround.service

import android.app.ActivityManager
import android.app.ForegroundServiceStartNotAllowedException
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
import androidx.core.content.ContextCompat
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
 * workout keeps running in the background until it is reset.
 *
 * Elapsed time comes from the monotonic [SystemClock.elapsedRealtime], which
 * counts through deep sleep, so a Doze gap is recovered as a single large delta.
 *
 * All controller access is confined to the main thread: the tick loop runs on
 * [Dispatchers.Main] and the bound control methods are annotated [MainThread],
 * so the loop and control calls never touch the controller concurrently.
 *
 * The service only wires the Android lifecycle: start, restore and abandon are sequenced by
 * [TimerSession], the notification is kept by [TimerNotifications]. The service is sticky:
 * after the system ends the process, the restarted service rebuilds the timer from the
 * persisted state and the time elapsed since.
 */
class TimerService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val clock = TimeSource { SystemClock.elapsedRealtime() }
    private val controller = TimerController(clock)
    private var tickJob: Job? = null
    private val persistScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val snapshotRepository by lazy { TimerSnapshotRepository(timerSnapshotDataStore) }
    private val settingsRepository by lazy { SettingsRepository(appDataStore) }
    private var countdownBeforeEachPhase = SettingsRepository.DEFAULT_COUNTDOWN_BEFORE_EACH_PHASE
    private lateinit var notifications: TimerNotifications
    private lateinit var session: TimerSession
    private lateinit var cuePlayer: CuePlayer
    private lateinit var wakeLock: PowerManager.WakeLock

    val state: StateFlow<TimerState> get() = controller.state

    inner class LocalBinder : Binder() {
        val service: TimerService get() = this@TimerService
    }

    private val binder = LocalBinder()

    override fun onCreate() {
        super.onCreate()
        notifications = TimerNotifications(this)
        notifications.createChannel()
        cuePlayer = CuePlayer(this)
        wakeLock = (getSystemService(Context.POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG)
            .apply { setReferenceCounted(false) }
        session = TimerSession(
            controller = controller,
            clock = clock,
            snapshots = ServiceSnapshotStore(),
            foregroundGate = ServiceForegroundGate(),
            tickLoop = ServiceTickLoop(),
            bootCount = { bootCount() },
            previousExit = { previousExit() },
            scope = scope,
        )
        scope.launch {
            settingsRepository.countdownBeforeEachPhase.collect { countdownBeforeEachPhase = it }
        }
        scope.launch {
            settingsRepository.countdownCueVolumePercent.collect { cuePlayer.countdownVolumePercent = it }
        }
        scope.launch {
            controller.state.collect { current ->
                val previous = session.previousState
                if (LocaleRefreshPolicy.shouldRefresh(previous, current)) notifications.refreshLocale()
                onStateTransition(previous, current)
                updateWakeLock(current)
                notifications.update(current)
                session.onStateObserved(current)
            }
        }
        session.beginRestore()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        notifications.refreshLocale()
        return if (session.onStartCommand()) START_STICKY else START_NOT_STICKY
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

    private fun isStartNotAllowed(e: IllegalStateException): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && e is ForegroundServiceStartNotAllowedException

    /** Runs [request]; `false` when the system refused a foreground start from the background. */
    private inline fun refusable(request: () -> Unit): Boolean = try {
        request()
        true
    } catch (e: IllegalStateException) {
        if (!isStartNotAllowed(e)) throw e
        false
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
    fun start(workout: Workout, leadInMs: Long = 0) = session.start(workout, leadInMs)

    @MainThread
    fun pause() = session.pause()

    @MainThread
    fun resume() = session.resume()

    @MainThread
    fun reset() = session.reset()

    private fun bootCount(): Int = Settings.Global.getInt(contentResolver, Settings.Global.BOOT_COUNT, UNKNOWN_BOOT_COUNT)

    override fun onDestroy() {
        scope.cancel()
        notifications.cancel()
        if (wakeLock.isHeld) wakeLock.release()
        cuePlayer.release()
        super.onDestroy()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        notifications.onConfigurationChanged(controller.state.value)
    }

    /** Persists through [TimerSnapshotRepository]; queued writes run on a scope that outlives [onDestroy]. */
    private inner class ServiceSnapshotStore : SnapshotStore {
        override suspend fun load(): TimerSnapshot? = snapshotRepository.load()

        override suspend fun discard() = snapshotRepository.clear()

        override fun persist(snapshot: TimerSnapshot?) {
            persistScope.launch { if (snapshot != null) snapshotRepository.save(snapshot) else snapshotRepository.clear() }
        }
    }

    private inner class ServiceForegroundGate : ForegroundGate {
        override fun startService(): Boolean = refusable {
            ContextCompat.startForegroundService(this@TimerService, Intent(this@TimerService, TimerService::class.java))
        }

        override fun promote(state: TimerState): Boolean = refusable {
            startForeground(TimerNotifications.NOTIFICATION_ID, notifications.build(state))
        }

        override fun leave() = stopForeground(STOP_FOREGROUND_REMOVE)

        override fun releaseResources() {
            notifications.cancel()
            if (wakeLock.isHeld) wakeLock.release()
        }

        override fun stop() = stopSelf()
    }

    private inner class ServiceTickLoop : TickLoop {
        override fun start(onTick: () -> Unit) {
            if (tickJob?.isActive == true) return
            tickJob = scope.launch {
                while (isActive) {
                    delay(TICK_INTERVAL_MS)
                    onTick()
                }
            }
        }

        override fun stop() {
            tickJob?.cancel()
            tickJob = null
        }
    }

    companion object {
        private const val TICK_INTERVAL_MS = 100L
        private const val WAKE_LOCK_TAG = "NexRound:timer"
        private const val WAKE_LOCK_TIMEOUT_MS = 4 * 60 * 60 * 1000L
        private const val UNKNOWN_BOOT_COUNT = -1
        private var previousExitConsumed = false
    }
}
