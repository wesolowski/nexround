package de.vexlano.nexround.audio

import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sqrt
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CueSoundFilesTest {

    private class Pcm(val sampleRate: Int, val channels: Int, val bitsPerSample: Int, val samples: ShortArray)

    private fun readWav(name: String): Pcm {
        val buffer = ByteBuffer.wrap(File(RAW_DIR, name).readBytes()).order(ByteOrder.LITTLE_ENDIAN)
        buffer.position(12)
        var sampleRate = 0
        var channels = 0
        var bits = 0
        var samples = ShortArray(0)
        while (buffer.remaining() >= 8) {
            val id = String(ByteArray(4).also { buffer.get(it) }, Charsets.US_ASCII)
            val size = buffer.int
            val start = buffer.position()
            when (id) {
                "fmt " -> {
                    buffer.short
                    channels = buffer.short.toInt()
                    sampleRate = buffer.int
                    buffer.position(start + 14)
                    bits = buffer.short.toInt()
                }

                "data" -> samples = ShortArray(size / 2) { buffer.short }
            }
            buffer.position(start + size + (size and 1))
        }
        return Pcm(sampleRate, channels, bits, samples)
    }

    private fun dbfs(linear: Double) = 20 * log10(linear)

    private fun peakDbfs(pcm: Pcm) = dbfs(pcm.samples.maxOf { abs(it.toInt()) } / FULL_SCALE)

    private fun rmsDbfs(pcm: Pcm) = dbfs(sqrt(pcm.samples.sumOf { it.toDouble() * it } / pcm.samples.size) / FULL_SCALE)

    @Test
    fun `cue files are 48 kHz mono 16 bit`() {
        listOf(GONG, COUNTDOWN).map(::readWav).forEach {
            assertEquals(48_000, it.sampleRate)
            assertEquals(1, it.channels)
            assertEquals(16, it.bitsPerSample)
            assertTrue(it.samples.isNotEmpty())
        }
    }

    @Test
    fun `cue files are normalized close to full scale without clipping`() {
        listOf(GONG, COUNTDOWN).forEach { name ->
            val peak = peakDbfs(readWav(name))
            assertTrue(peak <= MAX_PEAK_DBFS, "$name peak $peak dBFS exceeds $MAX_PEAK_DBFS dBFS")
            assertTrue(peak >= MIN_PEAK_DBFS, "$name peak $peak dBFS is below $MIN_PEAK_DBFS dBFS")
        }
    }

    @Test
    fun `gong is about as loud as music`() {
        val rms = rmsDbfs(readWav(GONG))
        assertTrue(rms >= MIN_GONG_RMS_DBFS, "gong RMS $rms dBFS is below $MIN_GONG_RMS_DBFS dBFS")
    }

    private companion object {
        val RAW_DIR = File("src/main/res/raw")
        const val GONG = "box_gong.wav"
        const val COUNTDOWN = "start_countdown.wav"
        const val FULL_SCALE = 32_768.0
        const val MAX_PEAK_DBFS = -0.3
        const val MIN_PEAK_DBFS = -1.0
        const val MIN_GONG_RMS_DBFS = -13.0
    }
}
