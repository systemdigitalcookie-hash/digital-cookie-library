package com.digitalcookie.djdecks.android

import android.content.Context
import com.digitalcookie.djdecks.Clip
import java.io.File
import java.nio.ByteBuffer

/** Keeps the clips between visits, in the app's own folder on the phone. */
class ClipStore(context: Context) {
    private val folder = File(context.filesDir, "clips").apply { mkdirs() }
    private fun file(i: Int) = File(folder, "$i.pcm")

    fun save(i: Int, clip: Clip) {
        val b = ByteBuffer.allocate(4 + clip.sound.size * 2).putInt(clip.rate)
        for (x in clip.sound) b.putShort((x.coerceIn(-1f, 1f) * 32767).toInt().toShort())
        file(i).writeBytes(b.array())
    }

    fun load(i: Int): Clip? = runCatching {
        val b = ByteBuffer.wrap(file(i).takeIf { it.exists() }?.readBytes() ?: return null)
        val rate = b.getInt()
        Clip(FloatArray(b.remaining() / 4 * 2) { b.getShort() / 32767f }, rate)
    }.getOrNull()

    fun clear(i: Int) { file(i).delete() }
}
