package de.vexlano.nexround.service

import de.vexlano.nexround.domain.Phase
import de.vexlano.nexround.domain.PhaseType
import de.vexlano.nexround.domain.SoundCue
import de.vexlano.nexround.domain.SoundCueDetector
import de.vexlano.nexround.domain.TimerState
import de.vexlano.nexround.domain.Workout
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SnapshotPersistPolicyTest {

    private val workout = Workout(
        name = "Boxen",
        phases = listOf(
            Phase(name = "Runde", durationMs = 180_000, type = PhaseType.WORK),
            Phase(name = "Pause", durationMs = 60_000, type = PhaseType.REST),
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

    @Test
    fun `persists when a phase passes the countdown mark`() {
        assertTrue(SnapshotPersistPolicy.shouldPersist(running(1, 0, 3_100), running(1, 0, 2_900)))
        assertTrue(SnapshotPersistPolicy.shouldPersist(running(1, 0, 4_100), running(1, 0, 900)))
        assertFalse(SnapshotPersistPolicy.shouldPersist(running(1, 0, 2_900), running(1, 0, 2_800)))
    }

    @Test
    fun `persists when the lead-in passes the countdown mark`() {
        assertTrue(SnapshotPersistPolicy.shouldPersist(TimerState.Countdown(workout, 3_100), TimerState.Countdown(workout, 2_900)))
        assertFalse(SnapshotPersistPolicy.shouldPersist(TimerState.Countdown(workout, 2_900), TimerState.Countdown(workout, 2_800)))
    }

    @Test
    fun `restore in the last three seconds of a phase does not replay a countdown cue already played`() {
        val beforeDeath = listOf(
            TimerState.Countdown(workout, 100),
            running(1, 0, 180_000),
            running(1, 0, 3_100),
            running(1, 0, 2_900),
            running(1, 0, 2_500),
        )

        assertEquals(emptyList(), SoundCueDetector.detect(lastPersisted(beforeDeath), running(1, 0, 1_000), countdownBeforeEachPhase = true))
    }

    @Test
    fun `restore in the last three seconds of the lead-in does not replay a countdown cue already played`() {
        val beforeDeath = listOf<TimerState>(
            TimerState.Idle,
            TimerState.Countdown(workout, 10_000),
            TimerState.Countdown(workout, 3_100),
            TimerState.Countdown(workout, 2_900),
        )
        val persisted = lastPersisted(beforeDeath, startedWith = TimerState.Countdown(workout, 10_000))

        assertEquals(emptyList(), SoundCueDetector.detect(persisted, TimerState.Countdown(workout, 1_000)))
    }

    @Test
    fun `restore in the last three seconds still plays a countdown cue missed before the process ended`() {
        val beforeDeath = listOf(TimerState.Countdown(workout, 100), running(1, 0, 180_000), running(1, 0, 5_000))

        assertEquals(listOf(SoundCue.StartCountdown), SoundCueDetector.detect(lastPersisted(beforeDeath), running(1, 0, 2_000), countdownBeforeEachPhase = true))
    }

    @Test
    fun `restore into a phase entered while the process was gone still plays the gong`() {
        val beforeDeath = listOf(TimerState.Countdown(workout, 100), running(1, 0, 180_000), running(1, 0, 3_100), running(1, 0, 2_900))

        assertEquals(listOf(SoundCue.PhaseChange), SoundCueDetector.detect(lastPersisted(beforeDeath), running(1, 1, 59_000), countdownBeforeEachPhase = true))
    }

    private fun lastPersisted(states: List<TimerState>, startedWith: TimerState = states.first()): TimerState = states.zipWithNext()
        .lastOrNull { (previous, current) -> SnapshotPersistPolicy.shouldPersist(previous, current) }
        ?.second
        ?: startedWith
}
