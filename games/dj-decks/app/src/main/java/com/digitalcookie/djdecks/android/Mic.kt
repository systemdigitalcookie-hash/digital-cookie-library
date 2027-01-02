package com.digitalcookie.djdecks.android

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTimestamp
import android.media.MediaRecorder
import android.os.Process
import android.util.Log
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.abs

/**
 * The person's voice while a mix is recorded. Open only as long as a recording needs it. Keeps the last
 * few seconds, so that the recorder can take exactly the bit that was sung over a bit of the music.
 */
@SuppressLint("MissingPermission") // MainActivity asks before it makes one
class Mic(context: Context, private val rate: Int) {
    private val kept = FloatArray(rate * 6)
    /** How many samples have come in so far. */
    @Volatile var heard = 0L
        private set
    /** Loudness just now, for the light on the button. */
    @Volatile var level = 0f
        private set
    @Volatile private var on = true
    private val record: AudioRecord?
    /** Whether the phone's own speaker can be heard in it. */
    val hearsSpeaker: Boolean

    init {
        val headphones = context.getSystemService(AudioManager::class.java).getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { it.type in HEADPHONES }
        hearsSpeaker = !headphones
        // Without headphones the music comes back in through the mic, so use the input that takes out the phone's own sound.
        val source = if (headphones) MediaRecorder.AudioSource.MIC else MediaRecorder.AudioSource.VOICE_COMMUNICATION
        record = open(source) ?: open(MediaRecorder.AudioSource.MIC)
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

    /** Which sample was coming in at [nanos], or null while the phone can't tell yet. */
    fun sampleAt(nanos: Long): Long? {
        val t = AudioTimestamp()
        val r = record ?: return null
        if (!on || runCatching { r.getTimestamp(t, AudioTimestamp.TIMEBASE_MONOTONIC) }.getOrNull() != AudioRecord.SUCCESS) return null
        return t.framePosition + (nanos - t.nanoTime) * rate / 1_000_000_000
    }

    /** A sample by its number: silence if it is from before the mic was on or is already gone. */
    fun sample(i: Long) = if (i < 0 || i >= heard || i < heard - kept.size + rate) 0f else kept[(i % kept.size).toInt()]

    private companion object {
        val HEADPHONES = setOf(AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_USB_HEADSET,
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLE_HEADSET)
    }
}
