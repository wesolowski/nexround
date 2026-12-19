package de.vexlano.nexround.audio

import de.vexlano.nexround.domain.SoundCue
import org.junit.Test
import kotlin.test.assertEquals

class CueVolumeTest {

    @Test
    fun `countdown cue plays at the chosen share of the full volume`() {
        assertEquals(0.3f, CueVolume.of(SoundCue.StartCountdown, 30))
        assertEquals(0.5f, CueVolume.of(SoundCue.StartCountdown, 50))
        assertEquals(1f, CueVolume.of(SoundCue.StartCountdown, 100))
    }

    @Test
    fun `countdown cue at zero percent is silent`() {
        assertEquals(0f, CueVolume.of(SoundCue.StartCountdown, 0))
    }

    @Test
    fun `gong keeps full volume whatever the countdown volume`() {
        listOf(0, 30, 100).forEach {
            assertEquals(CueVolume.FULL, CueVolume.of(SoundCue.PhaseChange, it))
        }
    }

    @Test
    fun `countdown volume outside zero to hundred percent is clamped`() {
        assertEquals(0f, CueVolume.of(SoundCue.StartCountdown, -10))
        assertEquals(1f, CueVolume.of(SoundCue.StartCountdown, 150))
    }
}
