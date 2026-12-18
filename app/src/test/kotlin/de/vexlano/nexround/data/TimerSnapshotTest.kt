package de.vexlano.nexround.data

import de.vexlano.nexround.domain.Phase
import de.vexlano.nexround.domain.PhaseType
import de.vexlano.nexround.domain.TimerState
import de.vexlano.nexround.domain.Workout
import org.junit.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TimerSnapshotTest {

    private val workout = Workout(
        name = "Tabata",
        phases = listOf(Phase(name = "Work", durationMs = 20_000, type = PhaseType.WORK, colorHex = "#FF0000")),
        rounds = 8,
    )

    private val running = TimerState.Running(workout, currentRound = 1, currentPhaseIndex = 0, remainingMs = 10_000)

    @Test
    fun `only active states produce a snapshot`() {
        assertNotNull(TimerSnapshot.of(running, 0, 1))
        assertNotNull(TimerSnapshot.of(TimerState.Paused(running), 0, 1))
        assertNotNull(TimerSnapshot.of(TimerState.Countdown(workout, 3_000), 0, 1))
        assertNull(TimerSnapshot.of(TimerState.Idle, 0, 1))
        assertNull(TimerSnapshot.of(TimerState.Finished, 0, 1))
    }

    @Test
    fun `inactive states are rejected`() {
        assertFailsWith<IllegalArgumentException> { TimerSnapshot(TimerState.Idle, 0, 1) }
    }

    @Test
    fun `snapshot of the current boot is restorable`() {
        val snapshot = TimerSnapshot(running, anchorMs = 1_000, bootCount = 5)

        assertTrue(snapshot.isRestorable(currentBootCount = 5, nowMs = 1_000))
        assertTrue(snapshot.isRestorable(currentBootCount = 5, nowMs = 90_000))
    }

    @Test
    fun `snapshot of an earlier boot is not restorable`() {
        val snapshot = TimerSnapshot(running, anchorMs = 1_000, bootCount = 5)

        assertFalse(snapshot.isRestorable(currentBootCount = 6, nowMs = 90_000))
    }

    @Test
    fun `snapshot is not restorable when the clock is behind its anchor`() {
        val snapshot = TimerSnapshot(running, anchorMs = 1_000, bootCount = 5)

        assertFalse(snapshot.isRestorable(currentBootCount = 5, nowMs = 999))
    }
}
