package com.digitalcookie.djdecks.android

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTimestamp
import android.media.AudioTrack
import android.os.Process
import com.digitalcookie.djdecks.Mixer
import kotlin.concurrent.thread

/** Plays the mixer on the phone's fast path, with as little waiting sound as the phone can keep up with. */
class Speaker(context: Context, private val mixer: Mixer, private val recorder: Recorder) {
    val burst = context.getSystemService(AudioManager::class.java)
        .getProperty(AudioManager.PROPERTY_OUTPUT_FRAMES_PER_BUFFER)?.toIntOrNull()?.coerceIn(48, 1024) ?: 192
    val rate = AudioTrack.getNativeOutputSampleRate(AudioManager.STREAM_MUSIC)
    @Volatile private var on = false
    private var worker: Thread? = null
    @Volatile private var playing: AudioTrack? = null

    fun start() {
        if (on) return
        on = true
        worker = thread(name = "speaker") { play() }
    }

    fun stop() {
        on = false
        worker?.join(500)
        worker = null
    }

    /** When frame number [frame] comes, or came, out of the phone, or null while the phone can't tell yet. */
    fun timeOf(frame: Long): Long? {
        val t = AudioTimestamp()
        if (runCatching { playing?.getTimestamp(t) }.getOrNull() != true) return null
        return t.nanoTime + (frame - t.framePosition) * 1_000_000_000 / rate
    }

    private fun play() {
        Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
        val smallest = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_FLOAT)
        val out = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setAudioFormat(AudioFormat.Builder().setSampleRate(rate).setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).setEncoding(AudioFormat.ENCODING_PCM_FLOAT).build())
            .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
            .setBufferSizeInBytes(maxOf(smallest, burst * 8 * 8))
            .build()
        try {
            val block = FloatArray(burst * 2)
            var waiting = out.setBufferSizeInFrames(burst * 2)
            var gaps = 0
            out.play()
            playing = out
            var played = 0L
            while (on) {
                mixer.render(block, burst, rate)
                recorder.hear(block, played)
                played += burst
                if (out.write(block, 0, block.size, AudioTrack.WRITE_BLOCKING) < 0) break
                // Each gap in the sound means the phone needs a little more in hand.
                if (out.underrunCount > gaps) {
                    gaps = out.underrunCount
                    if (waiting < burst * 8) waiting = out.setBufferSizeInFrames(waiting + burst)
                }
            }
        } finally {
            playing = null
            out.release()
        }
    }
}
