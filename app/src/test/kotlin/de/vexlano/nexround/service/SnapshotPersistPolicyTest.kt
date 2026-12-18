package de.vexlano.nexround.service

import de.vexlano.nexround.domain.Phase
import de.vexlano.nexround.domain.PhaseType
import de.vexlano.nexround.domain.TimerState
import de.vexlano.nexround.domain.Workout
import org.junit.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SnapshotPersistPolicyTest {

    private val workout = Workout(
        name = "Boxen",
        phases = listOf(
            Phase(name = "Runde", durationMs = 180_000, type = PhaseType.WORK, colorHex = "#FF0000"),
            Phase(name = "Pause", durationMs = 60_000, type = PhaseType.REST, colorHex = "#00FF00"),
        ),
        rounds = null,
    )

    private fun running(round: Int, phase: Int, remainingMs: Long) = TimerState.Running(workout, round, phase, remainingMs)

    @Test
    fun `persists when the lead-in ends and the first phase starts`() {
        assertTrue(SnapshotPersistPolicy.shouldPersist(TimerState.Countdown(workout, 100), running(1, 0, 180_000)))
    }

    @Test
    fun `persists when the phase changes within a round`() {
        assertTrue(SnapshotPersistPolicy.shouldPersist(running(1, 0, 50), running(1, 1, 60_000)))
    }

    @Test
    fun `persists when a new round starts`() {
        assertTrue(SnapshotPersistPolicy.shouldPersist(running(1, 1, 50), running(2, 0, 180_000)))
    }

    @Test
    fun `does not persist on a tick within the same phase`() {
        assertFalse(SnapshotPersistPolicy.shouldPersist(running(1, 0, 10_000), running(1, 0, 9_900)))
    }

    @Test
    fun `does not persist on a countdown tick`() {
        assertFalse(SnapshotPersistPolicy.shouldPersist(TimerState.Countdown(workout, 5_000), TimerState.Countdown(workout, 4_900)))
    }

    @Test
    fun `does not persist transitions already persisted by start, pause, resume or reset`() {
        val active = running(1, 0, 10_000)
        assertFalse(SnapshotPersistPolicy.shouldPersist(TimerState.Idle, active))
        assertFalse(SnapshotPersistPolicy.shouldPersist(TimerState.Paused(active), active))
        assertFalse(SnapshotPersistPolicy.shouldPersist(active, TimerState.Paused(active)))
        assertFalse(SnapshotPersistPolicy.shouldPersist(active, TimerState.Finished))
        assertFalse(SnapshotPersistPolicy.shouldPersist(active, TimerState.Idle))
    }
}
