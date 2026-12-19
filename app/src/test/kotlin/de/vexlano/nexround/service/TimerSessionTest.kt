package de.vexlano.nexround.service

import de.vexlano.nexround.data.TimerSnapshot
import de.vexlano.nexround.domain.Phase
import de.vexlano.nexround.domain.PhaseType
import de.vexlano.nexround.domain.TimerState
import de.vexlano.nexround.domain.Workout
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.runBlocking
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TimerSessionTest {

    private class FakeTimeSource(var now: Long) : TimeSource {
        override fun nowMs(): Long = now
    }

    private class FakeSnapshotStore(var stored: TimerSnapshot? = null) : SnapshotStore {
        var loadGate: CompletableDeferred<Unit>? = null
        var discards = 0
        val persisted = mutableListOf<TimerSnapshot?>()

        override suspend fun load(): TimerSnapshot? {
            loadGate?.await()
            return stored
        }

        override suspend fun discard() {
            discards++
            stored = null
        }

        override fun persist(snapshot: TimerSnapshot?) {
            persisted += snapshot
            stored = snapshot
        }
    }

    private class FakeForegroundGate : ForegroundGate {
        var allowStart = true
        var allowPromote = true
        val calls = mutableListOf<String>()

        override fun startService(): Boolean {
            calls += "startService"
            return allowStart
        }

        override fun promote(state: TimerState): Boolean {
            calls += "promote"
            return allowPromote
        }

        override fun leave() {
            calls += "leave"
        }

        override fun releaseResources() {
            calls += "release"
        }

        override fun stop() {
            calls += "stop"
        }
    }

    private class FakeTickLoop : TickLoop {
        var onTick: (() -> Unit)? = null
        val isRunning: Boolean get() = onTick != null

        override fun start(onTick: () -> Unit) {
            if (this.onTick == null) this.onTick = onTick
        }

        override fun stop() {
            onTick = null
        }

        fun tick() = onTick?.invoke()
    }

    private val workout = Workout(
        name = "Tabata",
        phases = listOf(
            Phase(name = "Work", durationMs = 5_000, type = PhaseType.WORK),
            Phase(name = "Rest", durationMs = 5_000, type = PhaseType.REST),
        ),
    )

    private val clock = FakeTimeSource(10_000)
    private val controller = TimerController(clock)
    private val store = FakeSnapshotStore()
    private val gate = FakeForegroundGate()
    private val loop = FakeTickLoop()
    private var previousExit = PreviousExit.OTHER

    private fun session(scope: CoroutineScope) = TimerSession(
        controller = controller,
        clock = clock,
        snapshots = store,
        foregroundGate = gate,
        tickLoop = loop,
        bootCount = { BOOT },
        previousExit = { previousExit },
        scope = scope,
    )

    private fun running(remainingMs: Long = 3_000): TimerState.Running = TimerState.Running(
        workout = workout,
        currentRound = 1,
        currentPhaseIndex = 0,
        remainingMs = remainingMs,
    )

    @Test
    fun `fresh start enters the foreground, persists the timer and runs the loop`() = runBlocking<Unit> {
        val session = session(this)

        session.start(workout)

        assertEquals(listOf("startService", "promote"), gate.calls)
        assertIs<TimerState.Running>(controller.state.value)
        assertNotNull(store.persisted.single())
        assertTrue(loop.isRunning)
    }

    @Test
    fun `start refused by the system leaves the timer idle and abandons the start`() = runBlocking<Unit> {
        val session = session(this)
        gate.allowStart = false

        session.start(workout)

        assertEquals(TimerState.Idle, controller.state.value)
        assertEquals(listOf("startService", "leave", "release", "stop"), gate.calls)
        assertTrue(store.persisted.isEmpty())
        assertFalse(loop.isRunning)

        gate.allowStart = true
        gate.calls.clear()
        session.start(workout)

        assertEquals(listOf("startService", "promote"), gate.calls)
        assertIs<TimerState.Running>(controller.state.value)
    }

    @Test
    fun `refused foreground promotion leaves the timer idle and abandons the start`() = runBlocking<Unit> {
        val session = session(this)
        gate.allowPromote = false

        session.start(workout)

        assertEquals(TimerState.Idle, controller.state.value)
        assertEquals(listOf("startService", "promote", "leave", "release", "stop"), gate.calls)
        assertTrue(store.persisted.isEmpty())
        assertFalse(loop.isRunning)
    }

    @Test
    fun `restore continues a running timer from this boot in the foreground`() = runBlocking<Unit> {
        store.stored = TimerSnapshot(running(), anchorMs = 9_000, bootCount = BOOT)
        val session = session(this)

        session.beginRestore().join()

        val state = controller.state.value
        assertIs<TimerState.Running>(state)
        assertEquals(2_000L, state.remainingMs)
        assertEquals(running(), session.previousState)
        assertEquals(listOf("startService", "promote"), gate.calls)
        assertTrue(loop.isRunning)
        assertEquals(0, store.discards)
    }

    @Test
    fun `restore keeps a paused timer paused in the foreground without a loop`() = runBlocking<Unit> {
        val paused = TimerState.Paused(running())
        store.stored = TimerSnapshot(paused, anchorMs = 9_000, bootCount = BOOT)
        val session = session(this)

        session.beginRestore().join()

        assertEquals(paused, controller.state.value)
        assertEquals(listOf("startService", "promote"), gate.calls)
        assertFalse(loop.isRunning)
    }

    @Test
    fun `restore refused by the system keeps the snapshot and leaves the timer idle`() = runBlocking<Unit> {
        val snapshot = TimerSnapshot(running(), anchorMs = 9_000, bootCount = BOOT)
        store.stored = snapshot
        gate.allowPromote = false
        val session = session(this)

        session.beginRestore().join()

        assertEquals(TimerState.Idle, controller.state.value)
        assertEquals(listOf("startService", "promote", "leave", "release", "stop"), gate.calls)
        assertEquals(snapshot, store.stored)
        assertEquals(0, store.discards)
        assertFalse(loop.isRunning)
        assertEquals(TimerState.Idle, session.previousState)
    }

    @Test
    fun `restore discards a snapshot from an earlier boot and leaves an unstarted service alone`() = runBlocking<Unit> {
        store.stored = TimerSnapshot(running(), anchorMs = 9_000, bootCount = BOOT - 1)
        val session = session(this)

        session.beginRestore().join()

        assertEquals(TimerState.Idle, controller.state.value)
        assertEquals(1, store.discards)
        assertTrue(gate.calls.isEmpty())
    }

    @Test
    fun `restore discards a snapshot left behind by a force stop of the user`() = runBlocking<Unit> {
        store.stored = TimerSnapshot(running(), anchorMs = 9_000, bootCount = BOOT)
        previousExit = PreviousExit.USER_REQUESTED
        val session = session(this)

        session.beginRestore().join()

        assertEquals(TimerState.Idle, controller.state.value)
        assertEquals(1, store.discards)
        assertNull(store.stored)
    }

    @Test
    fun `service started by the system without a timer stops itself once the restore found nothing`() = runBlocking<Unit> {
        store.loadGate = CompletableDeferred()
        val session = session(this)
        val restore = session.beginRestore()

        assertTrue(session.onStartCommand())
        assertEquals(listOf("promote"), gate.calls)

        store.loadGate?.complete(Unit)
        restore.join()

        assertEquals(listOf("promote", "leave", "stop"), gate.calls)
        assertEquals(TimerState.Idle, controller.state.value)
    }

    @Test
    fun `sticky restart restores the persisted timer`() = runBlocking<Unit> {
        store.stored = TimerSnapshot(running(), anchorMs = 9_000, bootCount = BOOT)
        store.loadGate = CompletableDeferred()
        val session = session(this)
        val restore = session.beginRestore()

        assertTrue(session.onStartCommand())
        store.loadGate?.complete(Unit)
        restore.join()

        assertEquals(listOf("promote"), gate.calls)
        assertIs<TimerState.Running>(controller.state.value)
        assertTrue(loop.isRunning)
        assertEquals(0, store.discards)
    }

    @Test
    fun `start command after a finished restore without a timer stops the service`() = runBlocking<Unit> {
        val session = session(this)
        session.beginRestore().join()

        assertTrue(session.onStartCommand())

        assertEquals(listOf("leave", "stop"), gate.calls)
    }

    @Test
    fun `start command refused by the system abandons the start and is not sticky`() = runBlocking<Unit> {
        store.loadGate = CompletableDeferred()
        gate.allowPromote = false
        val session = session(this)
        val restore = session.beginRestore()

        assertFalse(session.onStartCommand())

        assertTrue(restore.isCancelled)
        assertEquals(listOf("promote", "leave", "release", "stop"), gate.calls)
    }

    @Test
    fun `abandoned start cancels a pending restore`() = runBlocking<Unit> {
        store.stored = TimerSnapshot(running(), anchorMs = 9_000, bootCount = BOOT)
        store.loadGate = CompletableDeferred()
        gate.allowStart = false
        val session = session(this)
        val restore = session.beginRestore()

        session.start(workout)
        store.loadGate?.complete(Unit)
        restore.join()

        assertTrue(restore.isCancelled)
        assertEquals(TimerState.Idle, controller.state.value)
        assertEquals(listOf("startService", "leave", "release", "stop"), gate.calls)
    }

    @Test
    fun `tick reaching the auto-pause persists the pause and ends the loop`() = runBlocking<Unit> {
        val session = session(this)
        session.start(workout)

        clock.now += AutoPausePolicy.AFTER_MS + 1
        loop.tick()

        assertIs<TimerState.Paused>(controller.state.value)
        assertIs<TimerState.Paused>(store.persisted.last()?.state)
        assertFalse(loop.isRunning)
    }

    @Test
    fun `reset clears the snapshot and stops the service`() = runBlocking<Unit> {
        val session = session(this)
        session.start(workout)
        gate.calls.clear()

        session.reset()

        assertEquals(TimerState.Idle, controller.state.value)
        assertNull(store.persisted.last())
        assertEquals(listOf("leave", "stop"), gate.calls)
        assertFalse(loop.isRunning)
    }

    @Test
    fun `pause stops the loop and persists, resume restarts both`() = runBlocking<Unit> {
        val session = session(this)
        session.start(workout)

        session.pause()
        assertFalse(loop.isRunning)
        assertIs<TimerState.Paused>(store.persisted.last()?.state)

        session.resume()
        assertTrue(loop.isRunning)
        assertIs<TimerState.Running>(store.persisted.last()?.state)
    }

    @Test
    fun `observed phase entry is persisted and becomes the previous state`() = runBlocking<Unit> {
        val session = session(this)
        val work = running(remainingMs = 100)
        val rest = TimerState.Running(workout = workout, currentRound = 1, currentPhaseIndex = 1, remainingMs = 5_000)
        session.onStateObserved(work)
        store.persisted.clear()

        session.onStateObserved(rest)

        assertEquals(1, store.persisted.size)
        assertEquals(rest, session.previousState)
    }

    private companion object {
        const val BOOT = 7
    }
}
