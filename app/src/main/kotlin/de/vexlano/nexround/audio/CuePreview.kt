package de.vexlano.nexround.audio

import android.content.Context
import de.vexlano.nexround.domain.SoundCue

/** Plays the countdown cue once so a volume can be heard before it is used. */
interface CuePreview {

    /** Plays the countdown cue at [percent] of its volume. */
    fun play(percent: Int)

    /** Frees the player; a later [play] creates a new one. */
    fun release()
}

/** Previews through a [CuePlayer] that is created on the first [play]. */
class PlayerCuePreview(private val context: Context) : CuePreview {

    private var player: CuePlayer? = null

    override fun play(percent: Int) {
        val current = player ?: CuePlayer(context).also { player = it }
        current.countdownVolumePercent = percent
        current.play(SoundCue.StartCountdown)
    }

    override fun release() {
        player?.release()
        player = null
    }
}
