package com.digitalcookie.djdecks.android

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import java.nio.ByteBuffer

/** Interleaved stereo read from a sound file. */
class Sound(val pcm: ShortArray, val rate: Int, val cut: Boolean)

/** Turns any sound file the phone can play into samples in memory. */
object AudioFile {
    /** Two whole decks have to fit in memory, so very long files stop here. */
    private const val MAX_MINUTES = 12

    fun readAsset(context: Context, name: String, progress: (Int) -> Unit) =
        context.assets.openFd(name).use { read(progress) { e -> e.setDataSource(it.fileDescriptor, it.startOffset, it.length) } }

    fun readUri(context: Context, uri: Uri, progress: (Int) -> Unit) =
        read(progress) { it.setDataSource(context, uri, null) }

    private fun read(progress: (Int) -> Unit, open: (MediaExtractor) -> Unit): Sound {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            open(extractor)
            val index = (0 until extractor.trackCount).first { extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)!!.startsWith("audio/") }
            extractor.selectTrack(index)
            val format = extractor.getTrackFormat(index)
            val length = if (format.containsKey(MediaFormat.KEY_DURATION)) format.getLong(MediaFormat.KEY_DURATION) else 0L
            var rate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            var float = false
            val decoder = MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME)!!).also { codec = it }
            decoder.configure(format, null, null, 0)
            decoder.start()

            var pcm = ShortArray(((length / 1e6 + 2).coerceAtMost(MAX_MINUTES * 60.0) * rate * 2).toInt())
            var size = 0
            val info = MediaCodec.BufferInfo()
            var fed = false
            var cut = false
            while (true) {
                if (!fed) {
                    val i = decoder.dequeueInputBuffer(5000)
                    if (i >= 0) {
                        val n = extractor.readSampleData(decoder.getInputBuffer(i)!!, 0)
                        if (n < 0) {
                            decoder.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            fed = true
                        } else {
                            decoder.queueInputBuffer(i, 0, n, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }
                val o = decoder.dequeueOutputBuffer(info, 5000)
                if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    val now = decoder.outputFormat
                    rate = now.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    channels = now.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                    float = now.containsKey(MediaFormat.KEY_PCM_ENCODING) &&
                        now.getInteger(MediaFormat.KEY_PCM_ENCODING) == AudioFormat.ENCODING_PCM_FLOAT
                } else if (o >= 0) {
                    val buffer = decoder.getOutputBuffer(o)!!
                    buffer.position(info.offset).limit(info.offset + info.size)
                    val frames = info.size / (channels * if (float) 4 else 2)
                    val limit = MAX_MINUTES * 60 * rate * 2
                    if (size + frames * 2 > pcm.size) pcm = pcm.copyOf((maxOf(pcm.size * 3L / 2, size + frames * 2L)).coerceAtMost(limit + frames * 2L).toInt())
                    size = copy(buffer, frames, channels, float, pcm, size)
                    decoder.releaseOutputBuffer(o, false)
                    if (length > 0) progress((info.presentationTimeUs * 100 / length).toInt().coerceIn(0, 99))
                    cut = size >= limit
                    if (cut || info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
                }
            }
            check(size > rate) { "no sound in the file" }
            return Sound(pcm.copyOf(size), rate, cut)
        } finally {
            codec?.release()
            extractor.release()
        }
    }

    private fun copy(from: ByteBuffer, frames: Int, channels: Int, float: Boolean, to: ShortArray, start: Int): Int {
        var at = start
        val right = if (channels > 1) 1 else 0
        if (float) {
            val x = from.order(java.nio.ByteOrder.nativeOrder()).asFloatBuffer()
            fun s(i: Int) = (x[i].coerceIn(-1f, 1f) * 32767).toInt().toShort()
            for (i in 0 until frames) { to[at++] = s(i * channels); to[at++] = s(i * channels + right) }
        } else {
            val x = from.order(java.nio.ByteOrder.nativeOrder()).asShortBuffer()
            for (i in 0 until frames) { to[at++] = x[i * channels]; to[at++] = x[i * channels + right] }
        }
        return at
    }
}
