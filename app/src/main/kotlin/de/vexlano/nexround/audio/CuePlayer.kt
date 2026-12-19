package de.vexlano.nexround.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import de.vexlano.nexround.R
import de.vexlano.nexround.data.SettingsRepository
import de.vexlano.nexround.domain.SoundCue

/**
 * Plays [SoundCue]s through a preloaded [SoundPool] on the media stream, so cues
 * follow the media volume just like music does.
 *
 * No audio focus is requested: music playing in other apps keeps its volume and
 * keeps playing, and the cue is mixed on top of it. A cue requested before its
 * sample has finished loading is played as soon as loading completes.
 *
 * The countdown cue plays at [countdownVolumePercent] of the full volume, read when the
 * cue actually plays; the gong always plays at full volume (see [CueVolume]).
 */
class CuePlayer(context: Context) {

    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    private val loadedSampleIds = mutableSetOf<Int>()
    private val pendingCues = mutableSetOf<SoundCue>()

    private val soundPool = SoundPool.Builder()
        .setMaxStreams(2)
        .setAudioAttributes(attributes)
        .build()
        .apply { setOnLoadCompleteListener { _, sampleId, status -> onLoadComplete(sampleId, status) } }

    /** Volume of the countdown cue in percent of the full volume; applies to every cue played from now on. */
    var countdownVolumePercent: Int = SettingsRepository.DEFAULT_COUNTDOWN_CUE_VOLUME_PERCENT

    private val phaseChangeSampleId = soundPool.load(context, R.raw.box_gong, 1)
    private val startCountdownSampleId = soundPool.load(context, R.raw.start_countdown, 1)

    /** Plays [cue] now, or as soon as its sample has loaded if it is still loading. */
    fun play(cue: SoundCue) {
        val sampleId = sampleId(cue)
        if (sampleId in loadedSampleIds) playLoaded(cue) else pendingCues += cue
    }

    /** Drops pending cues and frees the [SoundPool]. */
    fun release() {
        pendingCues.clear()
        soundPool.release()
    }

    private fun onLoadComplete(sampleId: Int, status: Int) {
        if (status != 0) return
        loadedSampleIds += sampleId
        SoundCue.entries
            .filter { sampleId(it) == sampleId && pendingCues.remove(it) }
            .forEach { playLoaded(it) }
    }

    private fun playLoaded(cue: SoundCue) {
        val volume = CueVolume.of(cue, countdownVolumePercent)
        soundPool.play(sampleId(cue), volume, volume, 1, 0, 1f)
    }

    private fun sampleId(cue: SoundCue): Int = when (cue) {
        SoundCue.PhaseChange -> phaseChangeSampleId
        SoundCue.StartCountdown -> startCountdownSampleId
    }
}
