package de.vexlano.nexround.audio

import de.vexlano.nexround.domain.SoundCue

/** Relative play volume of each [SoundCue], independent of Android so the rules are unit-testable. */
object CueVolume {

    /** Full volume, as mastered in the sound file. */
    const val FULL = 1f

    private const val PERCENT = 100f

    /**
     * Returns the play volume in `0..1` for [cue]: the [SoundCue.PhaseChange] gong always plays at [FULL],
     * the [SoundCue.StartCountdown] cue at [countdownPercent] of it, clamped to `0..100`.
     */
    fun of(cue: SoundCue, countdownPercent: Int): Float = when (cue) {
        SoundCue.PhaseChange -> FULL
        SoundCue.StartCountdown -> countdownPercent.coerceIn(0, PERCENT.toInt()) / PERCENT
    }
}
