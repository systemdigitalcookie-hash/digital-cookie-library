package com.digitalcookie.djdecks.android

import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.util.Log
import java.io.File
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import kotlin.math.abs
import kotlin.math.exp

/**
 * Writes what the speaker plays to an .m4a file. The sound thread only hands over blocks; a thread of
 * its own squeezes and saves them, so recording can't make the music stutter.
 */
class Recorder(private val timeOf: (frame: Long) -> Long?, private val done: (File?) -> Unit) {
    private class Block(frames: Int) {
        val sound = FloatArray(frames * 2)
        /** Number of its first frame since the speaker started. */
        var first = 0L
        /** How much the mic had heard when this was played. */
        var micHeard = 0L
    }
    private var empty = ArrayBlockingQueue<Block>(1)
    private var full = ArrayBlockingQueue<Block>(1)
    /** The voice to mix in, or null for the music alone. May change while recording. */
    @Volatile var mic: Mic? = null
    @Volatile private var on = false
    @Volatile private var frames = 0L
    @Volatile private var rate = 48000
    private var writer: Thread? = null

    /** Whole seconds so far, or -1 when not recording. */
    val seconds get() = if (on) (frames / rate).toInt() else -1

    fun start(target: File, outRate: Int, blockFrames: Int) {
        if (on || writer?.isAlive == true) return
        val blocks = outRate * SECONDS_IN_HAND / blockFrames
        empty = ArrayBlockingQueue<Block>(blocks).apply { repeat(blocks) { add(Block(blockFrames)) } }
        full = ArrayBlockingQueue(blocks)
        rate = outRate
        frames = 0
        on = true
        writer = thread(name = "recorder") {
            val kept = runCatching { write(target) }.onFailure { Log.w("DjDecks", "recording failed", it) }.isSuccess
            on = false
            done(target.takeIf { kept && frames > rate / 2 })
        }
    }

    fun stop() { on = false }

    /** For when the app goes away: lets the file be finished first. */
    fun stopAndWait() { on = false; writer?.join(2000) }

    /** Called by the sound thread for every block it plays. */
    fun hear(block: FloatArray, first: Long) {
        if (!on) return
        val b = empty.poll() ?: return
        block.copyInto(b.sound)
        b.first = first
        b.micHeard = mic?.heard ?: 0
        full.offer(b)
    }

    private var aligned: Mic? = null
    private var offset = 0L

    /**
     * Adds the voice to a block of music. What was sung over this music reached the mic a little after
     * the music was made, once it had come out of the phone; the two clocks say how much later.
     */
    private fun addVoice(b: Block) {
        val m = mic ?: return
        val n = b.sound.size / 2
        if (m !== aligned) {
            var waited = 0
            var at: Long? = null
            while (at == null && waited < 400 && m.works) {
                at = timeOf(b.first)?.let(m::sampleAt)
                if (at == null) { Thread.sleep(20); waited += 20 }
            }
            offset = (at ?: b.micHeard) - b.first
            // a clock that is seconds out is no clock
            if (abs(offset + b.first - b.micHeard) > rate) offset = b.micHeard - b.first
            aligned = m
        }
        val from = b.first + offset
        var waited = 0
        while (m.heard < from + n && waited < 600 && m.works) { Thread.sleep(5); waited += 5 }
        if (waited >= 600) { // the mic has gone quiet for good: finish with the music alone
            mic = null
            return
        }
        for (i in 0 until n) {
            val voice = m.sample(from + i) * VOICE
            for (side in 0..1) b.sound[2 * i + side] = soft(b.sound[2 * i + side] * UNDER_VOICE + voice)
        }
    }

    private fun soft(x: Float): Float {
        val a = abs(x)
        return if (a <= .75f) x else Math.copySign(.75f + .24f * (1 - exp(-(a - .75f) / .24f)), x)
    }

    private fun write(target: File) {
        val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, rate, 2).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, 192_000)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 64 * 1024)
        }
        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        val file = MediaMuxer(target.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var track = -1
        val info = MediaCodec.BufferInfo()
        fun save(wait: Long): Boolean {
            while (true) {
                val o = codec.dequeueOutputBuffer(info, wait)
                if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    track = file.addTrack(codec.outputFormat)
                    file.start()
                } else if (o >= 0) {
                    if (info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) file.writeSampleData(track, codec.getOutputBuffer(o)!!, info)
                    codec.releaseOutputBuffer(o, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return true
                } else return false
            }
        }
        try {
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()
            aligned = null
            // The encoder likes its sound in fair-sized helpings; feeding it every tiny block could make it fall behind.
            val helping = ShortArray(HELPING * 2)
            var filled = 0
            fun feed() {
                var i: Int
                do { i = codec.dequeueInputBuffer(10_000); save(0) } while (i < 0)
                codec.getInputBuffer(i)!!.order(java.nio.ByteOrder.nativeOrder()).asShortBuffer().put(helping, 0, filled)
                codec.queueInputBuffer(i, 0, filled * 2, frames * 1_000_000 / rate, 0)
                frames += filled / 2
                filled = 0
            }
            while (on || full.isNotEmpty()) {
                val b = full.poll(20, TimeUnit.MILLISECONDS) ?: continue
                addVoice(b)
                for (x in b.sound) {
                    helping[filled++] = (x * 32767).toInt().toShort()
                    if (filled == helping.size) feed()
                }
                empty.offer(b)
                if (frames > MAX_MINUTES * 60L * rate) on = false
            }
            if (filled > 0) feed()
            var i: Int
            do { i = codec.dequeueInputBuffer(10_000); save(0) } while (i < 0)
            codec.queueInputBuffer(i, 0, 0, frames * 1_000_000 / rate, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
            while (!save(10_000)) { /* the last of it is still on its way */ }
            if (track >= 0) file.stop()
        } finally {
            codec.release()
            file.release()
        }
    }

    private companion object {
        /** Sound that may wait for the encoder or the mic. */
        const val SECONDS_IN_HAND = 3
        const val HELPING = 1024
        const val VOICE = 1.9f
        /** The music steps back a little under a voice. */
        const val UNDER_VOICE = .72f
        /** As long as a song on a deck may be. */
        const val MAX_MINUTES = 12
    }
}
