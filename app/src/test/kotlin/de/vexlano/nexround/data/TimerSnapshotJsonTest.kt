package de.vexlano.nexround.data

import de.vexlano.nexround.domain.Phase
import de.vexlano.nexround.domain.PhaseType
import de.vexlano.nexround.domain.TimerState
import de.vexlano.nexround.domain.Workout
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TimerSnapshotJsonTest {

    private val workout = Workout(
        name = "Boxen",
        phases = listOf(
            Phase(name = "Runde", durationMs = 180_000, type = PhaseType.WORK),
            Phase(name = "Pause", durationMs = 60_000, type = PhaseType.REST),
        ),
    )

    private val running = TimerState.Running(workout, currentRound = 4, currentPhaseIndex = 1, remainingMs = 12_345)

    @Test
    fun `running snapshot round-trips`() {
        val snapshot = TimerSnapshot(running, anchorMs = 987_654, bootCount = 7)

        assertEquals(snapshot, TimerSnapshotJson.decode(TimerSnapshotJson.encode(snapshot)))
    }

    @Test
    fun `paused snapshot round-trips and stays paused`() {
        val snapshot = TimerSnapshot(TimerState.Paused(running), anchorMs = 1, bootCount = 2)

        assertEquals(snapshot, TimerSnapshotJson.decode(TimerSnapshotJson.encode(snapshot)))
    }

    @Test
    fun `countdown snapshot round-trips`() {
        val snapshot = TimerSnapshot(TimerState.Countdown(workout, remainingMs = 4_000), anchorMs = 5, bootCount = 3)

        assertEquals(snapshot, TimerSnapshotJson.decode(TimerSnapshotJson.encode(snapshot)))
    }

    @Test
    fun `snapshot of a delivered template stored with the old built in flag still restores`() {
        val snapshot = TimerSnapshot(TimerState.Running(BuiltInWorkouts.boxing.copy(nameKey = null), 1, 0, 1_000), anchorMs = 3, bootCount = 1)
        val stored = TimerSnapshotJson.encode(snapshot).replace("\"phases\"", "\"isBuiltIn\":true,\"phases\"")

        assertTrue(stored.contains("isBuiltIn"))
        assertEquals(snapshot, TimerSnapshotJson.decode(stored))
    }

    @Test
    fun `snapshot of a seeded template keeps its name key`() {
        val snapshot = TimerSnapshot(TimerState.Running(BuiltInWorkouts.hiit, 1, 0, 1_000), anchorMs = 3, bootCount = 1)

        assertEquals(snapshot, TimerSnapshotJson.decode(TimerSnapshotJson.encode(snapshot)))
    }

    @Test
    fun `snapshot stored with phase colours still restores`() {
        val snapshot = TimerSnapshot(running, anchorMs = 987_654, bootCount = 7)
        val stored = TimerSnapshotJson.encode(snapshot)
            .replace("\"type\":\"WORK\"", "\"type\":\"WORK\",\"colorHex\":\"#E53935\"")
            .replace("\"type\":\"REST\"", "\"type\":\"REST\",\"colorHex\":\"#43A047\"")

        assertTrue(stored.contains("colorHex"))
        assertEquals(snapshot, TimerSnapshotJson.decode(stored))
    }

    @Test
    fun `snapshot of a workout stored with a number of rounds restores as endless`() {
        val snapshot = TimerSnapshot(running, anchorMs = 987_654, bootCount = 7)
        val stored = TimerSnapshotJson.encode(snapshot).replace("\"phases\"", "\"rounds\":3,\"phases\"")

        assertTrue(stored.contains("\"rounds\":3"))
        assertEquals(snapshot, TimerSnapshotJson.decode(stored))
    }

    @Test
    fun `snapshot stored with a PREP phase restores it as a work phase`() {
        val snapshot = TimerSnapshot(running, anchorMs = 987_654, bootCount = 7)
        val stored = TimerSnapshotJson.encode(snapshot).replace("\"type\":\"WORK\"", "\"type\":\"PREP\"")

        assertTrue(stored.contains("PREP"))
        assertEquals(snapshot, TimerSnapshotJson.decode(stored))
    }

    @Test
    fun `missing data decodes to null`() {
        assertNull(TimerSnapshotJson.decode(null))
        assertNull(TimerSnapshotJson.decode(""))
    }

    @Test
    fun `malformed or invalid data decodes to null`() {
        val valid = TimerSnapshotJson.encode(TimerSnapshot(running, anchorMs = 1, bootCount = 1))

        assertNull(TimerSnapshotJson.decode("not json"))
        assertNull(TimerSnapshotJson.decode(valid.replace("\"running\"", "\"unknown\"")))
        assertNull(TimerSnapshotJson.decode(valid.replace("\"currentPhaseIndex\":1", "\"currentPhaseIndex\":9")))
    }

    @Test
    fun `the time of the last interaction round-trips`() {
        val snapshot = TimerSnapshot(running, anchorMs = 9_000, bootCount = 2, lastInteractionMs = 4_000)

        assertEquals(snapshot, TimerSnapshotJson.decode(TimerSnapshotJson.encode(snapshot)))
    }

    @Test
    fun `a snapshot stored without the time of the last interaction uses its anchor`() {
        val stored = TimerSnapshotJson.encode(TimerSnapshot(running, anchorMs = 9_000, bootCount = 2, lastInteractionMs = 4_000))
            .replace(",\"lastInteractionMs\":4000", "")

        assertFalse(stored.contains("lastInteractionMs"))
        assertEquals(TimerSnapshot(running, anchorMs = 9_000, bootCount = 2, lastInteractionMs = 9_000), TimerSnapshotJson.decode(stored))
    }
}
