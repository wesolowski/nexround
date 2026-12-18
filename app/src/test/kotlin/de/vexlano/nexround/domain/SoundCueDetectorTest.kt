package de.vexlano.nexround.domain

import de.vexlano.nexround.domain.SoundCue.PhaseChange
import de.vexlano.nexround.domain.SoundCue.StartCountdown
import de.vexlano.nexround.domain.TimerState.Countdown
import de.vexlano.nexround.domain.TimerState.Paused
import de.vexlano.nexround.domain.TimerState.Running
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

    private fun countdownCues(fromMs: Long, stepMs: Long = 100): Map<Long, List<SoundCue>> = (fromMs downTo 2 * stepMs step stepMs)
        .associate { remainingMs ->
            val next = remainingMs - stepMs
            next to SoundCueDetector.detect(countdown(remainingMs), countdown(next))
        }
        .filterValues { it.isNotEmpty() }

    @Test
    fun `five second countdown plays the countdown sound once when reaching three seconds`() {
        assertEquals(mapOf(3_000L to listOf(StartCountdown)), countdownCues(fromMs = 5_000))
    }

    @Test
    fun `ten second countdown stays silent until three seconds and then plays once`() {
        assertEquals(mapOf(3_000L to listOf(StartCountdown)), countdownCues(fromMs = 10_000))
    }

    @Test
    fun `countdown sound starts when crossing into the third second`() {
        assertEquals(listOf(StartCountdown), SoundCueDetector.detect(countdown(3_100), countdown(2_900)))
    }

    @Test
    fun `countdown at two and one seconds stays silent`() {
        assertEquals(emptyList(), SoundCueDetector.detect(countdown(2_100), countdown(1_900)))
        assertEquals(emptyList(), SoundCueDetector.detect(countdown(1_100), countdown(900)))
    }

    @Test
    fun `countdown above three seconds stays silent`() {
        assertEquals(emptyList(), SoundCueDetector.detect(countdown(5_000), countdown(4_000)))
        assertEquals(emptyList(), SoundCueDetector.detect(countdown(4_100), countdown(3_100)))
    }

    @Test
    fun `large countdown tick across three seconds plays the countdown sound once`() {
        assertEquals(listOf(StartCountdown), SoundCueDetector.detect(countdown(4_100), countdown(900)))
    }

    @Test
    fun `restored countdown below three seconds stays silent`() {
        assertEquals(emptyList(), SoundCueDetector.detect(TimerState.Idle, countdown(2_500)))
    }

    @Test
    fun `countdown to running plays phase change`() {
        assertEquals(listOf(PhaseChange), SoundCueDetector.detect(countdown(100), running()))
    }

    @Test
    fun `idle to running without countdown plays only phase change`() {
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

    private fun phaseCues(phase: Int, fromMs: Long, stepMs: Long = 100, enabled: Boolean = true): Map<Long, List<SoundCue>> = (fromMs downTo stepMs step stepMs)
        .associate { remainingMs ->
            val next = remainingMs - stepMs
            next to SoundCueDetector.detect(running(phase = phase, remainingMs = remainingMs), running(phase = phase, remainingMs = next), enabled)
        }
        .filterValues { it.isNotEmpty() }

    @Test
    fun `phase countdown off keeps the last seconds of a phase silent`() {
        assertEquals(emptyMap(), phaseCues(phase = 0, fromMs = 10_000, enabled = false))
        assertEquals(emptyList(), SoundCueDetector.detect(running(remainingMs = 3_100), running(remainingMs = 2_900)))
    }

    @Test
    fun `phase countdown on plays exactly one countdown cue at three seconds left in a round`() {
        assertEquals(mapOf(3_000L to listOf(StartCountdown)), phaseCues(phase = 0, fromMs = 10_000))
    }

    @Test
    fun `phase countdown on plays exactly one countdown cue at three seconds left in a rest`() {
        assertEquals(mapOf(3_000L to listOf(StartCountdown)), phaseCues(phase = 1, fromMs = 10_000))
    }

    @Test
    fun `phase countdown is followed by the gong at the phase change`() {
        assertEquals(listOf(PhaseChange), SoundCueDetector.detect(running(phase = 0, remainingMs = 100), running(phase = 1, remainingMs = 60_000), true))
    }

    @Test
    fun `phase countdown fires once when a coarse tick jumps across three seconds`() {
        assertEquals(listOf(StartCountdown), SoundCueDetector.detect(running(remainingMs = 4_100), running(remainingMs = 900), true))
    }

    @Test
    fun `phase countdown stays silent in phases shorter than three seconds`() {
        val short = Workout(
            name = "Kurz",
            phases = listOf(
                Phase(name = "Runde", durationMs = 2_000, type = PhaseType.WORK, colorHex = "#FF0000"),
                Phase(name = "Pause", durationMs = 2_000, type = PhaseType.REST, colorHex = "#00FF00"),
            ),
            rounds = null,
        )
        val cues = (2_000L downTo 100L step 100L).flatMap { remainingMs ->
            SoundCueDetector.detect(Running(short, 1, 0, remainingMs), Running(short, 1, 0, remainingMs - 100), true)
        }
        assertEquals(emptyList(), cues)
    }

    @Test
    fun `phase countdown stays silent when a phase starts with three seconds or less`() {
        val exact = Workout(
            name = "Genau",
            phases = listOf(
                Phase(name = "Runde", durationMs = 3_000, type = PhaseType.WORK, colorHex = "#FF0000"),
                Phase(name = "Pause", durationMs = 3_000, type = PhaseType.REST, colorHex = "#00FF00"),
            ),
            rounds = null,
        )
        assertEquals(listOf(PhaseChange), SoundCueDetector.detect(Running(exact, 1, 0, 100), Running(exact, 1, 1, 3_000), true))
        assertEquals(emptyList(), SoundCueDetector.detect(Running(exact, 1, 1, 3_000), Running(exact, 1, 1, 2_900), true))
    }

    @Test
    fun `pause and resume inside the last three seconds add no countdown cue`() {
        val beforeCue = running(remainingMs = 3_100)
        val afterCue = running(remainingMs = 2_900)
        assertEquals(listOf(StartCountdown), SoundCueDetector.detect(beforeCue, afterCue, true))
        assertEquals(emptyList(), SoundCueDetector.detect(afterCue, Paused(afterCue), true))
        assertEquals(emptyList(), SoundCueDetector.detect(Paused(afterCue), afterCue, true))
        assertEquals(emptyList(), SoundCueDetector.detect(afterCue, running(remainingMs = 2_800), true))
    }

    @Test
    fun `pause before three seconds still plays one countdown cue after resume`() {
        val beforeCue = running(remainingMs = 3_100)
        assertEquals(emptyList(), SoundCueDetector.detect(beforeCue, Paused(beforeCue), true))
        assertEquals(emptyList(), SoundCueDetector.detect(Paused(beforeCue), beforeCue, true))
        assertEquals(listOf(StartCountdown), SoundCueDetector.detect(beforeCue, running(remainingMs = 2_900), true))
    }

    @Test
    fun `start lead-in cue is unchanged with the phase countdown on`() {
        assertEquals(listOf(StartCountdown), SoundCueDetector.detect(countdown(3_100), countdown(2_900), true))
        assertEquals(listOf(PhaseChange), SoundCueDetector.detect(countdown(100), running(), true))
    }
}
