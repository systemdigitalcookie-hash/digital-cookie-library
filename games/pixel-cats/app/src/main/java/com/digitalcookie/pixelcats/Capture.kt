package com.digitalcookie.pixelcats

import android.graphics.Bitmap
import android.graphics.Color
import com.google.ar.core.Coordinates2d
import com.google.ar.core.Frame
import kotlin.math.hypot

/** A marker photo and the real width of what it shows, in metres. */
class Captured(val picture: Bitmap, val width: Float)

/**
 * Cuts the square [aim] (left, top, side, in screen pixels) out of the camera image.
 * Returns null if the distance to it cannot be measured yet.
 */
fun capture(frame: Frame, aim: FloatArray): Captured? {
    val (left, top, side) = aim
    val hit = frame.hitTest(left + side / 2, top + side / 2).firstOrNull() ?: return null

    // Three corners of the square, found in the (sideways) camera image.
    val screen = floatArrayOf(left, top, left + side, top, left, top + side)
    val p = FloatArray(6)
    frame.transformCoordinates2d(Coordinates2d.VIEW, screen, Coordinates2d.IMAGE_PIXELS, p)
    val pixels = hypot(p[2] - p[0], p[3] - p[1])
    val width = pixels * hit.distance / frame.camera.imageIntrinsics.focalLength[0]
    val size = pixels.toInt().coerceAtMost(1024)

    frame.acquireCameraImage().use { image ->
        // The first plane is brightness only, which is all marker recognition uses.
        val plane = image.planes[0]
        val data = plane.buffer
        val colours = IntArray(size * size)
        for (v in 0 until size) {
            for (u in 0 until size) {
                val a = u / size.toFloat()
                val b = v / size.toFloat()
                val x = (p[0] + (p[2] - p[0]) * a + (p[4] - p[0]) * b).toInt().coerceIn(0, image.width - 1)
                val y = (p[1] + (p[3] - p[1]) * a + (p[5] - p[1]) * b).toInt().coerceIn(0, image.height - 1)
                val grey = data.get(y * plane.rowStride + x * plane.pixelStride).toInt() and 0xFF
                colours[v * size + u] = Color.rgb(grey, grey, grey)
            }
        }
        return Captured(Bitmap.createBitmap(colours, size, size, Bitmap.Config.ARGB_8888), width)
    }
}
