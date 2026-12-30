package com.digitalcookie.pixelcats

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.media.Image
import android.os.SystemClock
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import java.util.concurrent.Executors

private const val INDEX_TIP = 8
private const val INTERVAL_MS = 80L
private const val STALE_MS = 400L

/**
 * Finds the index fingertip in the camera image, on its own thread. Everything stays on the phone.
 * Positions are fractions (0 to 1) of the camera image, which lies sideways in portrait.
 */
class HandTracker(private val context: Context) {
    private val thread = Executors.newSingleThreadExecutor()
    private var landmarker: HandLandmarker? = null // only used on [thread]
    @Volatile private var busy = false
    @Volatile private var tip: FloatArray? = null
    @Volatile private var tipTime = 0L
    private var lastSent = 0L

    /** The latest fingertip, or null if no hand has been seen just now. */
    fun fingertip(): FloatArray? = tip?.takeIf { SystemClock.uptimeMillis() - tipTime < STALE_MS }

    fun wantsImage() = !busy && SystemClock.uptimeMillis() - lastSent >= INTERVAL_MS

    /** Copies what it needs from [image] before returning. */
    fun look(image: Image) {
        busy = true
        lastSent = SystemClock.uptimeMillis()
        val upright = toUprightBitmap(image)
        thread.execute {
            try {
                val tracker = landmarker ?: create().also { landmarker = it }
                val result = tracker.detectForVideo(BitmapImageBuilder(upright).build(), SystemClock.uptimeMillis())
                val point = result.landmarks().firstOrNull()?.get(INDEX_TIP)
                // Undo the quarter turn, back to the sideways camera image.
                tip = point?.let { floatArrayOf(it.y(), 1 - it.x()) }
                tipTime = SystemClock.uptimeMillis()
            } catch (e: Exception) {
                android.util.Log.e("PixelCats", "Hand tracking failed", e)
            } finally {
                busy = false
            }
        }
    }

    fun close() {
        thread.execute { landmarker?.close() }
        thread.shutdown()
    }

    private fun create(): HandLandmarker {
        val options = HandLandmarker.HandLandmarkerOptions.builder()
            .setBaseOptions(BaseOptions.builder().setModelAssetPath("hand_landmarker.task").build())
            .setRunningMode(RunningMode.VIDEO)
            .setNumHands(1)
            .build()
        return HandLandmarker.createFromOptions(context, options)
    }

    /** Shrinks the YUV camera image to a small colour picture, turned the right way up. */
    private fun toUprightBitmap(image: Image): Bitmap {
        val step = maxOf(1, image.width / 640)
        val width = image.width / step
        val height = image.height / step
        val (lumaPlane, uPlane, vPlane) = image.planes
        val luma = lumaPlane.buffer
        val u = uPlane.buffer
        val v = vPlane.buffer
        val colours = IntArray(width * height)
        for (row in 0 until height) {
            val y = row * step
            for (column in 0 until width) {
                val x = column * step
                val l = luma.get(y * lumaPlane.rowStride + x * lumaPlane.pixelStride).toInt() and 0xFF
                val chroma = y / 2 * uPlane.rowStride + x / 2 * uPlane.pixelStride
                val cb = (u.get(chroma).toInt() and 0xFF) - 128
                val cr = (v.get(y / 2 * vPlane.rowStride + x / 2 * vPlane.pixelStride).toInt() and 0xFF) - 128
                val r = (l + 1.402f * cr).toInt().coerceIn(0, 255)
                val g = (l - 0.344f * cb - 0.714f * cr).toInt().coerceIn(0, 255)
                val b = (l + 1.772f * cb).toInt().coerceIn(0, 255)
                colours[row * width + column] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        val sideways = Bitmap.createBitmap(colours, width, height, Bitmap.Config.ARGB_8888)
        val turn = Matrix().apply { postRotate(90f) }
        return Bitmap.createBitmap(sideways, 0, 0, width, height, turn, false)
    }
}
