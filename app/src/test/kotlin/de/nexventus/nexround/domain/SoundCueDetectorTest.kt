package de.nexventus.nexround.domain

import de.nexventus.nexround.domain.SoundCue.CountdownBeep
import de.nexventus.nexround.domain.SoundCue.PhaseChange
import de.nexventus.nexround.domain.TimerState.Countdown
import de.nexventus.nexround.domain.TimerState.Paused
import de.nexventus.nexround.domain.TimerState.Running
import org.junit.Test
import kotlin.test.assertEquals

class SoundCueDetectorTest {

    private val workout = Workout(
        name = "Boxen",
        phases = listOf(
            Phase(name = "Runde", durationMs = 180_000, type = PhaseType.WORK, colorHex = "#FF0000"),
            Phase(name = "Pause", durationMs = 60_000, type = PhaseType.REST, colorHex = "#00FF00"),
        ),
        rounds = null,
    )

    private fun running(round: Int = 1, phase: Int = 0, remainingMs: Long = 10_000) = Running(workout, round, phase, remainingMs)

    private fun countdown(remainingMs: Long) = Countdown(workout, remainingMs)

    @Test
    fun `phase change within a round`() {
        assertEquals(listOf(PhaseChange), SoundCueDetector.detect(running(phase = 0), running(phase = 1)))
    }

    @Test
    fun `round change from last phase to first phase`() {
        assertEquals(
            listOf(PhaseChange),
            SoundCueDetector.detect(running(round = 1, phase = 1), running(round = 2, phase = 0)),
        )
    }

    @Test
    fun `tick within the same phase plays nothing`() {
        assertEquals(
            emptyList(),
            SoundCueDetector.detect(running(remainingMs = 10_000), running(remainingMs = 9_900)),
        )
    }

    @Test
    fun `large tick skipping several phases plays exactly one phase change`() {
        assertEquals(
            listOf(PhaseChange),
            SoundCueDetector.detect(running(round = 1, phase = 0), running(round = 3, phase = 1)),
        )
    }

    @Test
    fun `countdown beeps when entering the last three seconds`() {
        assertEquals(listOf(CountdownBeep), SoundCueDetector.detect(countdown(3_100), countdown(2_900)))
        assertEquals(listOf(CountdownBeep), SoundCueDetector.detect(countdown(2_100), countdown(1_900)))
        assertEquals(listOf(CountdownBeep), SoundCueDetector.detect(countdown(1_100), countdown(900)))
    }

    @Test
    fun `countdown beeps exactly on a second boundary`() {
        assertEquals(listOf(CountdownBeep), SoundCueDetector.detect(countdown(3_100), countdown(3_000)))
    }

    @Test
    fun `countdown above three seconds stays silent`() {
        assertEquals(emptyList(), SoundCueDetector.detect(countdown(5_000), countdown(4_000)))
        assertEquals(emptyList(), SoundCueDetector.detect(countdown(4_100), countdown(3_900)))
    }

    @Test
    fun `countdown within the same second stays silent`() {
        assertEquals(emptyList(), SoundCueDetector.detect(countdown(2_900), countdown(2_800)))
    }

    @Test
    fun `large countdown tick beeps only once`() {
        assertEquals(listOf(CountdownBeep), SoundCueDetector.detect(countdown(3_100), countdown(900)))
    }

    @Test
    fun `countdown to running plays phase change`() {
        assertEquals(listOf(PhaseChange), SoundCueDetector.detect(countdown(100), running()))
    }

    @Test
    fun `idle to running plays phase change`() {
        assertEquals(listOf(PhaseChange), SoundCueDetector.detect(TimerState.Idle, running()))
    }

    @Test
    fun `idle to countdown stays silent`() {
        assertEquals(emptyList(), SoundCueDetector.detect(TimerState.Idle, countdown(5_000)))
    }

    @Test
    fun `pause and resume stay silent`() {
        val state = running()
        assertEquals(emptyList(), SoundCueDetector.detect(state, Paused(state)))
        assertEquals(emptyList(), SoundCueDetector.detect(Paused(state), state))
    }

    @Test
    fun `any transition to idle stays silent`() {
        assertEquals(emptyList(), SoundCueDetector.detect(running(), TimerState.Idle))
        assertEquals(emptyList(), SoundCueDetector.detect(Paused(running()), TimerState.Idle))
        assertEquals(emptyList(), SoundCueDetector.detect(countdown(2_000), TimerState.Idle))
    }

    @Test
    fun `finishing stays silent`() {
        assertEquals(emptyList(), SoundCueDetector.detect(running(), TimerState.Finished))
        assertEquals(emptyList(), SoundCueDetector.detect(Paused(running()), TimerState.Finished))
    }

    @Test
    fun `unchanged state stays silent`() {
        val state = running()
        assertEquals(emptyList(), SoundCueDetector.detect(state, state))
    }
}
