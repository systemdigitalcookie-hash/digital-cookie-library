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

/**
 * Writes what the speaker plays to an .m4a file. The sound thread only hands over blocks; a thread of
 * its own squeezes and saves them, so recording can't make the music stutter.
 */
class Recorder(private val done: (File?) -> Unit) {
    private class Block(frames: Int) { val pcm = ShortArray(frames * 2) }
    private val empty = ArrayBlockingQueue<Block>(BLOCKS)
    private val full = ArrayBlockingQueue<Block>(BLOCKS)
    @Volatile private var on = false
    @Volatile private var frames = 0L
    @Volatile private var rate = 48000
    private var writer: Thread? = null

    /** Whole seconds so far, or -1 when not recording. */
    val seconds get() = if (on) (frames / rate).toInt() else -1

    fun start(target: File, outRate: Int, blockFrames: Int) {
        if (on || writer?.isAlive == true) return
        empty.clear()
        full.clear()
        repeat(BLOCKS) { empty.add(Block(blockFrames)) }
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
    fun hear(block: FloatArray) {
        if (!on) return
        val b = empty.poll() ?: return
        for (i in b.pcm.indices) b.pcm[i] = (block[i] * 32767).toInt().toShort()
        full.offer(b)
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
            while (on || full.isNotEmpty()) {
                val b = full.poll(20, TimeUnit.MILLISECONDS) ?: continue
                var i: Int
                do { i = codec.dequeueInputBuffer(10_000); save(0) } while (i < 0)
                codec.getInputBuffer(i)!!.order(java.nio.ByteOrder.nativeOrder()).asShortBuffer().put(b.pcm)
                codec.queueInputBuffer(i, 0, b.pcm.size * 2, frames * 1_000_000 / rate, 0)
                frames += b.pcm.size / 2
                empty.offer(b)
                if (frames > MAX_MINUTES * 60L * rate) on = false
            }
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
        const val BLOCKS = 256
        /** As long as a song on a deck may be. */
        const val MAX_MINUTES = 12
    }
}
