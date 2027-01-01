package com.digitalcookie.twoscreens

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.View
import android.view.WindowInsets
import kotlin.math.min

/** The table as one side sees it: their own cards face up, the other side's never. */
@SuppressLint("ViewConstructor")
class TableView(
    context: Context,
    private val side: Side,
    private val onTap: (Side, Card?, tappedAt: Long) -> Unit,
) : View(context) {
    var game: Game? = null
        set(value) { field = value; invalidate() }

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private val hand = mutableListOf<Pair<RectF, Card>>()

    init { keepScreenOn = true }

    override fun onApplyWindowInsets(insets: WindowInsets): WindowInsets {
        val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
        setPadding(bars.left, bars.top, bars.right, bars.bottom)
        invalidate()
        return insets
    }

    /** Plays when the finger lands, so the time shown is the screens' own and not how long a press lasts. */
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            onTap(side, hand.firstOrNull { it.first.contains(event.x, event.y) }?.second, event.eventTime)
        }
        return true
    }

    override fun onDraw(canvas: Canvas) {
        val game = game ?: return
        canvas.drawColor(FELT)
        val left = paddingLeft.toFloat()
        val top = paddingTop.toFloat()
        val w = width - left - paddingRight
        val h = height - top - paddingBottom
        val cx = left + w / 2
        val line = min(h * 0.055f, w * 0.06f)

        val theirs = game.hands.getValue(side.other).size
        label(canvas, "You ${game.score[side]}   Them ${game.score[side.other]}", cx, top + line * 1.5f, line * 1.1f, Color.WHITE)
        label(canvas, "They hold $theirs", cx, top + line * 2.9f, line * 0.75f, SOFT)

        val cardH = min(h * 0.28f, w / 5.5f / CARD_SHAPE * 1.5f)
        val middle = top + h * 0.43f
        slot(canvas, game.table[side], true, cx - cardH * 0.5f, middle, cardH, "You")
        slot(canvas, game.table[side.other], game.turnedOver, cx + cardH * 0.5f, middle, cardH, "Them")
        label(canvas, message(game), cx, top + h * 0.69f, line, GOLD)

        hand.clear()
        val step = min(w / 5.3f, h * 0.24f * CARD_SHAPE * 1.1f)
        val cards = game.hands.getValue(side)
        cards.forEachIndexed { i, card ->
            val x = cx + (i - (cards.size - 1) / 2f) * step
            val box = cardBox(x, top + h * 0.86f, step * 0.92f / CARD_SHAPE)
            face(canvas, box, card)
            hand += box to card
        }
    }

    private fun message(game: Game) = when {
        game.over -> {
            val diff = game.score.getValue(side) - game.score.getValue(side.other)
            (if (diff > 0) "You win!" else if (diff < 0) "They win!" else "A draw!") + " Tap for a new game"
        }
        game.turnedOver -> when (game.roundWinner) {
            side -> "Yours is higher. Play the next card"
            null -> "A tie. Play the next card"
            else -> "Theirs is higher. Play the next card"
        }
        side in game.table -> "Waiting for their card"
        side.other in game.table -> "Their card is down. Play yours"
        else -> "Tap a card to play it"
    }

    private fun slot(canvas: Canvas, card: Card?, faceUp: Boolean, x: Float, y: Float, cardH: Float, name: String) {
        val box = cardBox(x, y, cardH)
        if (card == null) {
            fill.color = SLOT
            canvas.drawRoundRect(box, cardH * 0.07f, cardH * 0.07f, fill)
        } else if (faceUp) {
            face(canvas, box, card)
        } else {
            back(canvas, box)
        }
        label(canvas, name, x, box.top - cardH * 0.06f, cardH * 0.12f, SOFT)
    }

    private fun cardBox(x: Float, y: Float, h: Float) =
        RectF(x - h * CARD_SHAPE / 2, y - h / 2, x + h * CARD_SHAPE / 2, y + h / 2)

    private fun face(canvas: Canvas, box: RectF, card: Card) {
        val r = box.height() * 0.07f
        fill.color = PAPER
        canvas.drawRoundRect(box, r, r, fill)
        val ink = if (card.red) RED else INK
        label(canvas, card.label, box.centerX(), box.top + box.height() * 0.45f, box.height() * 0.38f, ink)
        label(canvas, "${card.suit}\uFE0E", box.centerX(), box.top + box.height() * 0.82f, box.height() * 0.32f, ink)
    }

    private fun back(canvas: Canvas, box: RectF) {
        val r = box.height() * 0.07f
        fill.color = PAPER
        canvas.drawRoundRect(box, r, r, fill)
        fill.color = GOLD
        val edge = box.height() * 0.05f
        canvas.drawRoundRect(RectF(box).apply { inset(edge, edge) }, r, r, fill)
    }

    private fun label(canvas: Canvas, words: String, x: Float, y: Float, size: Float, color: Int) {
        text.textSize = size
        text.color = color
        canvas.drawText(words, x, y, text)
    }

    private companion object {
        const val CARD_SHAPE = 0.7f
        val FELT = Color.parseColor("#1F5C4A")
        val SLOT = Color.parseColor("#184A3B")
        val SOFT = Color.parseColor("#B9D6CB")
        val GOLD = Color.parseColor("#E8B04A")
        val PAPER = Color.parseColor("#FFFDF6")
        val INK = Color.parseColor("#1E2422")
        val RED = Color.parseColor("#C8382E")
    }
}
