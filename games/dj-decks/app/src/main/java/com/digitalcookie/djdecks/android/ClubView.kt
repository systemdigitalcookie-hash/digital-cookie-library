package com.digitalcookie.djdecks.android

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Rect
import android.os.Process
import android.os.SystemClock
import android.util.Log
import android.view.Display
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import com.digitalcookie.djdecks.Club
import com.digitalcookie.djdecks.Pixels
import kotlin.math.hypot

/** Draws the club on a thread of its own, half as often as the decks, so that it never holds them up.
 * It is always wide: on an upright screen it lies on its side, the right way up for whoever sits opposite. Holding two fingers still turns it over. */
@SuppressLint("ViewConstructor", "ClickableViewAccessibility")
class ClubView(context: Context, private val club: Club, private val deckScreen: Display, @Volatile private var over: Boolean, private val turned: (Boolean) -> Unit) : SurfaceView(context), SurfaceHolder.Callback {
    private var painter: Painter? = null
    /** How the picture lies just now, in quarter turns, and how big its pixels are. */
    @Volatile private var turnNow = 0
    @Volatile private var size = 1
    private var startX = 0f
    private var startY = 0f
    private val turnOver = Runnable { over = !over; turned(over); performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) }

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
        val i = e.actionIndex
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> { startX = e.x; startY = e.y; poke(Club.Poke.DOWN, e, i) }
            MotionEvent.ACTION_POINTER_DOWN -> {
                poke(Club.Poke.DOWN, e, i)
                startX = e.x; startY = e.y
                removeCallbacks(turnOver)
                if (e.pointerCount == 2) postDelayed(turnOver, HOLD)
            }
            MotionEvent.ACTION_MOVE -> {
                if (hypot(e.x - startX, e.y - startY) > 24 * resources.displayMetrics.density) removeCallbacks(turnOver)
                for (p in 0 until e.pointerCount) poke(Club.Poke.MOVE, e, p)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> { removeCallbacks(turnOver); poke(Club.Poke.UP, e, i) }
            MotionEvent.ACTION_CANCEL -> { removeCallbacks(turnOver); poke(Club.Poke.CANCEL, e, i) }
        }
        return true
    }

    /** From the screen to the picture, which may lie on its side or upside down. */
    private fun poke(what: Club.Poke, e: MotionEvent, i: Int) {
        val x = e.getX(i) - width / 2f
        val y = e.getY(i) - height / 2f
        val (u, v) = when (turnNow) { 0 -> x to y; 1 -> y to -x; 2 -> -x to -y; else -> -y to x }
        val side = turnNow % 2 == 1
        club.poke(what, e.getPointerId(i), (u + (if (side) height else width) / 2f) / size, (v + (if (side) width else height) / 2f) / size, e.eventTime)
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
                    val side = w < h
                    // The front screen looks the other way, so what leans left there leans right here.
                    val turn = (if (!side) 0 else if (deckScreen.rotation == Surface.ROTATION_270) 1 else 3) + if (over) 2 else 0
                    turnNow = turn
                    val across = if (side) h else w
                    val down = if (side) w else h
                    size = (minOf(w, h) / 430).coerceAtLeast(1)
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

    private companion object { const val HOLD = 800L }
}
