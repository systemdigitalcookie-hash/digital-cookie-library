package com.digitalcookie.djdecks.android

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Rect
import android.os.Process
import android.os.SystemClock
import android.util.Log
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import com.digitalcookie.djdecks.Club
import com.digitalcookie.djdecks.Pixels

/** Draws the club on a thread of its own, half as often as the decks, so that it never holds them up. A tap turns the picture. */
@SuppressLint("ViewConstructor", "ClickableViewAccessibility")
class ClubView(context: Context, private val club: Club, @Volatile private var turn: Int, private val turned: (Int) -> Unit) : SurfaceView(context), SurfaceHolder.Callback {
    private var painter: Painter? = null

    init {
        holder.addCallback(this)
        keepScreenOn = true
    }

    override fun surfaceCreated(holder: SurfaceHolder) {}
    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        painter?.finish()
        painter = Painter(holder, width, height).also { it.start() }
    }
    override fun surfaceDestroyed(holder: SurfaceHolder) { painter?.finish(); painter = null }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked == MotionEvent.ACTION_DOWN) { turn = (turn + 1) % 4; turned(turn) }
        return true
    }

    private inner class Painter(private val holder: SurfaceHolder, private val w: Int, private val h: Int) : Thread("club") {
        @Volatile private var on = true
        fun finish() { on = false; join() }

        override fun run() {
            Process.setThreadPriority(Process.THREAD_PRIORITY_DEFAULT + 4)
            val plain = Paint().apply { isFilterBitmap = false }
            var picture = Pixels(0, 0)
            // two, as the phone may still be showing one while the next is drawn
            var sheets = emptyList<Bitmap>()
            var n = 0
            while (on) {
                val began = SystemClock.uptimeMillis()
                // A slip here must never stop the music, so a picture that fails is left out.
                runCatching {
                    val side = turn % 2 == 1
                    val across = if (side) h else w
                    val down = if (side) w else h
                    val size = (minOf(w, h) / 300).coerceAtLeast(1)
                    if (picture.w != across / size || picture.h != down / size) {
                        picture = Pixels(across / size, down / size)
                        sheets = List(2) { Bitmap.createBitmap(picture.w, picture.h, Bitmap.Config.ARGB_8888) }
                    }
                    club.draw(picture, began)
                    val sheet = sheets[n++ % 2]
                    sheet.setPixels(picture.px, 0, picture.w, 0, 0, picture.w, picture.h)
                    val canvas = holder.lockHardwareCanvas() ?: return@runCatching
                    try {
                        canvas.translate(w / 2f, h / 2f)
                        canvas.rotate(90f * turn)
                        canvas.drawBitmap(sheet, null, Rect(-across / 2, -down / 2, across - across / 2, down - down / 2), plain)
                    } finally { holder.unlockCanvasAndPost(canvas) }
                }.onFailure { Log.w("DjDecks", "club picture", it) }
                sleep((33 - (SystemClock.uptimeMillis() - began)).coerceAtLeast(4))
            }
        }
    }
}
