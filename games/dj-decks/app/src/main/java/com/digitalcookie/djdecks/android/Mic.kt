package com.digitalcookie.djdecks.android

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Process
import android.util.Log
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.abs

/** The person's voice, for a clip. Open only as long as the button is held, with the music paused. Keeps the last few seconds. */
@SuppressLint("MissingPermission") // MainActivity asks before it makes one
class Mic(private val rate: Int) {
    private val kept = FloatArray(rate * 7)
    /** How many samples have come in so far. */
    @Volatile var heard = 0L
        private set
    /** Loudness just now, for the light on the button. */
    @Volatile var level = 0f
        private set
    @Volatile private var on = true
    private val record: AudioRecord?

    init {
        record = open(MediaRecorder.AudioSource.MIC) ?: open(MediaRecorder.AudioSource.VOICE_RECOGNITION)
        record?.let { r ->
            r.startRecording()
            thread(name = "mic") { listen(r) }
        }
    }

    val works get() = record != null

    private fun open(source: Int): AudioRecord? = runCatching {
        val format = AudioFormat.Builder().setSampleRate(rate).setChannelMask(AudioFormat.CHANNEL_IN_MONO).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build()
        val smallest = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        AudioRecord.Builder().setAudioSource(source).setAudioFormat(format).setBufferSizeInBytes(maxOf(smallest * 2, rate / 5 * 2)).build()
            .also { if (it.state != AudioRecord.STATE_INITIALIZED) { it.release(); error("mic $source did not open") } }
    }.onFailure { Log.w("DjDecks", "mic", it) }.getOrNull()

    private fun listen(r: AudioRecord) {
        Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
        val block = ShortArray(rate / 100)
        // a gentle low cut takes out thumps from touching the phone
        val k = (2 * PI * 90 / rate).toFloat()
        var low = 0f
        while (on) {
            val n = r.read(block, 0, block.size)
            if (n < 0) break
            var loudest = 0f
            for (i in 0 until n) {
                val x = block[i] / 32768f
                low += k * (x - low)
                val y = x - low
                kept[((heard + i) % kept.size).toInt()] = y
                if (abs(y) > loudest) loudest = abs(y)
            }
            level = maxOf(loudest, level * .9f)
            heard += n
        }
        r.stop()
        r.release()
    }

    fun close() { on = false }

    /** A sample by its number: silence if it is from before the mic was on or is already gone. */
    fun sample(i: Long) = if (i < 0 || i >= heard || i < heard - kept.size + rate) 0f else kept[(i % kept.size).toInt()]
}
