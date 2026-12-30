package com.digitalcookie.pixelcats

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View

/** A dot on the fingertip, with a circle that fills while it is held on a plant. */
class FingerView(context: Context) : View(context) {
    private var tip: FloatArray? = null
    private var progress = 0f
    private val density = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    fun show(tip: FloatArray?, progress: Float) {
        this.tip = tip
        this.progress = progress
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val (x, y) = tip ?: return
        paint.style = Paint.Style.FILL
        paint.color = Color.WHITE
        canvas.drawCircle(x, y, 8 * density, paint)
        if (progress <= 0f) return
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 6 * density
        paint.color = Color.rgb(70, 170, 255)
        val r = 28 * density
        canvas.drawArc(x - r, y - r, x + r, y + r, -90f, 360 * progress, false, paint)
    }
}
