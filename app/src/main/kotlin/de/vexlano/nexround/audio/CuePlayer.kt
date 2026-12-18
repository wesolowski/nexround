package de.vexlano.nexround.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaMetadataRetriever
import android.media.SoundPool
import android.os.Handler
import android.os.Looper
import androidx.annotation.RawRes
import de.vexlano.nexround.R
import de.vexlano.nexround.domain.SoundCue

/**
 * Plays [SoundCue]s through a preloaded [SoundPool] on the alarm stream.
 *
 * Each cue briefly requests transient, duckable audio focus so other audio
 * (e.g. music) is lowered rather than stopped, and abandons it once the cue
 * has finished. The cue is played even when focus is denied. A cue requested
 * before its sample has finished loading is played as soon as loading completes.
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

    private val loadedSampleIds = mutableSetOf<Int>()
    private val pendingCues = mutableSetOf<SoundCue>()

    private val soundPool = SoundPool.Builder()
        .setMaxStreams(2)
        .setAudioAttributes(attributes)
        .build()
        .apply { setOnLoadCompleteListener { _, sampleId, status -> onLoadComplete(sampleId, status) } }

    private val phaseChangeSampleId = soundPool.load(context, R.raw.box_gong, 1)
    private val startCountdownSampleId = soundPool.load(context, R.raw.start_countdown, 1)

    private val phaseChangeHoldMs = focusHoldMs(context, R.raw.box_gong, PHASE_CHANGE_FALLBACK_HOLD_MS)
    private val startCountdownHoldMs = focusHoldMs(context, R.raw.start_countdown, START_COUNTDOWN_FALLBACK_HOLD_MS)

    private val handler = Handler(Looper.getMainLooper())
    private val abandonFocus = Runnable { audioManager.abandonAudioFocusRequest(focusRequest) }

    /** Plays [cue] now, or as soon as its sample has loaded if it is still loading. */
    fun play(cue: SoundCue) {
        val sampleId = sampleId(cue)
        if (sampleId in loadedSampleIds) playLoaded(cue, sampleId) else pendingCues += cue
    }

    /** Stops pending work, gives up audio focus and frees the [SoundPool]. */
    fun release() {
        pendingCues.clear()
        handler.removeCallbacks(abandonFocus)
        audioManager.abandonAudioFocusRequest(focusRequest)
        soundPool.release()
    }

    private fun onLoadComplete(sampleId: Int, status: Int) {
        if (status != 0) return
        loadedSampleIds += sampleId
        SoundCue.entries
            .filter { sampleId(it) == sampleId && pendingCues.remove(it) }
            .forEach { playLoaded(it, sampleId) }
    }

    private fun playLoaded(cue: SoundCue, sampleId: Int) {
        handler.removeCallbacks(abandonFocus)
        audioManager.requestAudioFocus(focusRequest)
        soundPool.play(sampleId, 1f, 1f, 1, 0, 1f)
        handler.postDelayed(abandonFocus, holdMs(cue))
    }

    private fun sampleId(cue: SoundCue): Int = when (cue) {
        SoundCue.PhaseChange -> phaseChangeSampleId
        SoundCue.StartCountdown -> startCountdownSampleId
    }

    private fun holdMs(cue: SoundCue): Long = when (cue) {
        SoundCue.PhaseChange -> phaseChangeHoldMs
        SoundCue.StartCountdown -> startCountdownHoldMs
    }

    private fun focusHoldMs(context: Context, @RawRes resId: Int, fallbackMs: Long): Long = runCatching {
        context.resources.openRawResourceFd(resId).use { fd ->
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
            } finally {
                retriever.release()
            }
        }
    }.getOrNull()?.plus(FOCUS_MARGIN_MS) ?: fallbackMs

    companion object {
        private const val FOCUS_MARGIN_MS = 300L
        private const val PHASE_CHANGE_FALLBACK_HOLD_MS = 1_300L
        private const val START_COUNTDOWN_FALLBACK_HOLD_MS = 3_300L
    }
}
