package de.nexventus.nexround.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.SoundPool
import android.os.Handler
import android.os.Looper
import de.nexventus.nexround.R
import de.nexventus.nexround.domain.SoundCue

/**
 * Plays [SoundCue]s through a preloaded [SoundPool] on the alarm stream.
 *
 * Each cue briefly requests transient, duckable audio focus so other audio
 * (e.g. music) is lowered rather than stopped, and abandons it once the cue
 * has finished. The cue is played even when focus is denied.
 */
class CuePlayer(context: Context) {

    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        .setAudioAttributes(attributes)
        .build()

    private val soundPool = SoundPool.Builder()
        .setMaxStreams(2)
        .setAudioAttributes(attributes)
        .build()

    private val soundIds = mapOf(
        SoundCue.PhaseChange to soundPool.load(context, R.raw.phase_change, 1),
        SoundCue.CountdownBeep to soundPool.load(context, R.raw.countdown_beep, 1),
    )

    private val handler = Handler(Looper.getMainLooper())
    private val abandonFocus = Runnable { audioManager.abandonAudioFocusRequest(focusRequest) }

    fun play(cue: SoundCue) {
        handler.removeCallbacks(abandonFocus)
        audioManager.requestAudioFocus(focusRequest)
        soundIds[cue]?.let { soundPool.play(it, 1f, 1f, 1, 0, 1f) }
        handler.postDelayed(abandonFocus, focusHoldMs(cue))
    }

    fun release() {
        handler.removeCallbacks(abandonFocus)
        audioManager.abandonAudioFocusRequest(focusRequest)
        soundPool.release()
    }

    private fun focusHoldMs(cue: SoundCue): Long = when (cue) {
        SoundCue.PhaseChange -> PHASE_CHANGE_HOLD_MS
        SoundCue.CountdownBeep -> COUNTDOWN_BEEP_HOLD_MS
    }

    companion object {
        private const val PHASE_CHANGE_HOLD_MS = 1_500L
        private const val COUNTDOWN_BEEP_HOLD_MS = 400L
    }
}
