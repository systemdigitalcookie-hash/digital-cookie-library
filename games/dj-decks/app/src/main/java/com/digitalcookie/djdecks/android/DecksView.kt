package com.digitalcookie.djdecks.android

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import com.digitalcookie.djdecks.Board
import com.digitalcookie.djdecks.Layout
import com.digitalcookie.djdecks.Pixels
import com.digitalcookie.djdecks.Scene
import kotlin.math.ceil

/** Shows the scene as big square pixels, and hands every finger to the board. */
@SuppressLint("ViewConstructor", "ClickableViewAccessibility")
class DecksView(context: Context, private val board: Board, private val scene: Scene) : View(context) {
    /** The crease when the phone stands half folded, in screen pixels, or null. */
    var crease: Rect? = null
        set(value) { if (field != value) { field = value; arrange() } }

    private var size = 1
    private var picture = Pixels(1, 1)
    private var bitmap = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
    private var stage = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
    private val target = Rect()
    private val stageTarget = Rect()
    private val plain = Paint().apply { isFilterBitmap = false }

    private var felt = 0L

    init {
        board.feel = { touch ->
            val now = SystemClock.uptimeMillis()
            // no buzzing while the mic records, as it would be heard
            val heard = board.songs.recorded >= 0 && board.songs.micOn
            if (!heard && (touch != Board.Touch.TICK || now - felt > 28)) {
                felt = now
                performHapticFeedback(when (touch) {
                    Board.Touch.TICK -> HapticFeedbackConstants.CLOCK_TICK
                    Board.Touch.CLICK -> HapticFeedbackConstants.VIRTUAL_KEY
                    Board.Touch.THUD -> HapticFeedbackConstants.CONFIRM
                })
            }
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        arrange()
        // A finger on a record near the edge is not a swipe back.
        systemGestureExclusionRects = listOf(Rect(0, 0, w, h))
    }

    private fun arrange() {
        if (width == 0 || height == 0) return
        board.upAll()
        size = ceil(width / 450f).toInt().coerceAtLeast(1)
        val w = width / size
        val h = height / size
        val fold = crease
        board.layout = if (fold != null) Layout(w, h, fold.top / size, ceil(fold.bottom / size.toFloat()).toInt()) else Layout(w, h)
        picture = Pixels(w, h)
        bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        target.set(0, 0, width, height)
    }

    override fun onDraw(canvas: Canvas) {
        scene.draw(picture, SystemClock.uptimeMillis())
        val s = scene.stage
        if (stage.width != s.w || stage.height != s.h) stage = Bitmap.createBitmap(s.w, s.h, Bitmap.Config.ARGB_8888)
        stage.setPixels(s.px, 0, s.w, 0, 0, s.w, s.h)
        stageTarget.set(0, 0, width, board.layout.show.h * height / picture.h)
        canvas.drawBitmap(stage, null, stageTarget, plain)
        bitmap.setPixels(picture.px, 0, picture.w, 0, 0, picture.w, picture.h)
        canvas.drawBitmap(bitmap, null, target, plain)
        postInvalidateOnAnimation()
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val i = e.actionIndex
        val fx = picture.w.toFloat() / width
        val fy = picture.h.toFloat() / height
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                requestUnbufferedDispatch(e) // finger moves arrive at once instead of once a frame
                board.down(e.getPointerId(i), e.getX(i) * fx, e.getY(i) * fy, e.eventTime)
            }
            MotionEvent.ACTION_MOVE -> for (p in 0 until e.pointerCount) board.move(e.getPointerId(p), e.getX(p) * fx, e.getY(p) * fy)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> board.up(e.getPointerId(i), e.eventTime)
            MotionEvent.ACTION_CANCEL -> board.upAll()
        }
        return true
    }
}
