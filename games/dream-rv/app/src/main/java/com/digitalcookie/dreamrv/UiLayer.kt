package com.digitalcookie.dreamrv

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.graphics.Bitmap
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowInsets
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.TextView
import kotlin.math.abs
import kotlin.math.roundToInt

/** Everything on top of the picture: the hint, the buttons and the tray. */
class UiLayer(private val activity: Activity, private val screen: ArScreen, private val audio: ArAudio, private val picture: View, private val camera: CameraSwitch) {
    interface CameraSwitch {
        val withCamera: Boolean
        fun switchCamera()
    }

    private val density = activity.resources.displayMetrics.density
    private fun dp(n: Number) = (n.toFloat() * density).roundToInt()

    private var pictures: Map<String, Bitmap> = emptyMap()
    private var scene = Scene(Stage.LOADING, null, null, false)
    private var tab: String? = Shelf.LIVING.label

    private val hint = text(16f).apply { background = pill(PAPER); setPadding(dp(18), dp(10), dp(18), dp(10)); gravity = Gravity.CENTER }
    private val size = button("") { screen.run { game, _ -> game.nextSize() } }
    private val undo = button("Undo") { screen.run { game, _ -> game.undo() } }
    private val more = button("Menu") { openMenu(it) }
    private val park = button("Park it here") { screen.park() }.apply { textSize = 20f; background = pill(ACCENT); setPadding(dp(30), dp(16), dp(30), dp(16)) }
    private val pickedName = text(16f).apply { setPadding(dp(16), 0, dp(6), 0) }
    private val pickedBar = LinearLayout(activity).apply {
        gravity = Gravity.CENTER_VERTICAL
        background = pill(PAPER)
        setPadding(dp(4), dp(4), dp(4), dp(4))
        addView(pickedName)
        addView(button("Turn") { screen.run { game, _ -> game.turnPicked() } }.apply { background = pill(ACCENT) })
        addView(button("Remove") { screen.run { game, _ -> game.removePicked() } }.apply { background = pill(0xFFFFB3AA.toInt()) }, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { marginStart = dp(6) })
    }
    private val tabs = LinearLayout(activity).apply { gravity = Gravity.CENTER }
    private val cards = LinearLayout(activity).apply { setPadding(dp(8), dp(4), dp(8), dp(8)) }
    private val cardScroll = HorizontalScrollView(activity).apply { isHorizontalScrollBarEnabled = false; isFillViewport = true; addView(cards) }
    private val putBack = text(17f).apply { gravity = Gravity.CENTER; text = "Drop here to put it away"; background = sheet(0xFFFFD9D2.toInt()) }
    private val tray = FrameLayout(activity).apply {
        background = sheet(PAPER)
        isClickable = true
        addView(LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            addView(HorizontalScrollView(activity).apply { isHorizontalScrollBarEnabled = false; isFillViewport = true; addView(tabs) }, LinearLayout.LayoutParams(MATCH_PARENT, dp(48)))
            addView(cardScroll, LinearLayout.LayoutParams(MATCH_PARENT, dp(112)))
        })
        addView(putBack, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
    }

    private val below = LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        clipChildren = false
        addView(pickedBar, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { bottomMargin = dp(12) })
        addView(park, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { bottomMargin = dp(28) })
        addView(tray, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
    }

    private val above = LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        addView(LinearLayout(activity).apply {
            addView(size)
            addView(View(activity), LinearLayout.LayoutParams(0, 1, 1f))
            addView(undo)
            addView(more, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { marginStart = dp(8) })
        }, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        addView(hint, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { topMargin = dp(12) })
    }

    val root = FrameLayout(activity).apply {
        addView(picture)
        addView(above, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, Gravity.TOP))
        addView(below, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, Gravity.BOTTOM))
        setOnApplyWindowInsetsListener { _, insets ->
            val safe = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            above.setPadding(dp(12) + safe.left, dp(10) + safe.top, dp(12) + safe.right, 0)
            tray.setPadding(safe.left, 0, safe.right, safe.bottom)
            insets
        }
    }

    init {
        tray.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            val top = (tray.top + below.top).toFloat()
            screen.run { _, hands -> hands.trayTop = top }
        }
        touches()
        fillTabs()
        show(scene)
    }

    fun showPictures(all: Map<String, Bitmap>) { pictures = all; fillCards() }

    fun show(next: Scene) {
        if (scene.holding && !next.holding) root.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
        val repaint = tab == PAINT && next.status?.paint != scene.status?.paint
        scene = next
        val playing = next.stage == Stage.PLAYING
        fun View.shown(yes: Boolean) { visibility = if (yes) View.VISIBLE else View.GONE }
        hint.text = next.message ?: if (next.stage == Stage.LOADING) "Building your RV" else ""
        hint.shown(hint.text.isNotEmpty())
        park.shown(next.stage == Stage.READY_TO_PARK)
        tray.shown(playing)
        putBack.shown(next.holding)
        undo.shown(playing && next.status?.canUndo == true && !next.holding)
        size.shown(playing && camera.withCamera || next.stage == Stage.READY_TO_PARK)
        size.text = next.status?.let { sizeText(it.scale) } ?: ""
        pickedBar.shown(playing && next.status?.picked != null)
        pickedName.text = next.status?.picked ?: ""
        if (repaint) fillCards()
    }

    private fun sizeText(scale: Float): String {
        val metres = Stand.LENGTH * scale
        return if (scale > 0.99f) "Real size" else if (metres < 1) "${(metres * 100).roundToInt()} cm long" else "%.1f m long".format(metres)
    }

    // ---- Fingers on the picture

    @SuppressLint("ClickableViewAccessibility")
    private fun touches() = picture.setOnTouchListener { view, e ->
        val fingers = (0 until minOf(e.pointerCount, 2)).map { Hands.Finger(e.getX(it), e.getY(it)) }
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> screen.run { _, hands -> hands.down(fingers[0]) }
            MotionEvent.ACTION_POINTER_DOWN -> if (e.pointerCount == 2) screen.run { _, hands -> hands.secondFinger(fingers[0], fingers[1]) }
            MotionEvent.ACTION_MOVE -> screen.run { _, hands -> hands.move(fingers) }
            MotionEvent.ACTION_POINTER_UP -> screen.run { _, hands -> hands.oneLess() }
            MotionEvent.ACTION_UP -> {
                if (scene.stage == Stage.READY_TO_PARK) screen.park() else screen.run { _, hands -> hands.up() }
                if (e.eventTime - e.downTime < 250) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            }
            MotionEvent.ACTION_CANCEL -> screen.run { _, hands -> hands.cancel() }
        }
        true
    }

    // ---- Tray

    private fun fillTabs() {
        tabs.removeAllViews()
        for (name in Shelf.entries.map { it.label } + PAINT) tabs.addView(text(15f).apply {
            text = name
            gravity = Gravity.CENTER
            setPadding(dp(14), 0, dp(14), 0)
            if (name == tab) { setTypeface(typeface, Typeface.BOLD); setTextColor(ACCENT_DARK) }
            // Tapping the open tab folds the tray away, for a clear view.
            setOnClickListener { audio.play(Sound.TICK, 1f); tab = name.takeIf { it != tab }; fillTabs(); fillCards(); cardScroll.scrollTo(0, 0) }
        }, LinearLayout.LayoutParams(WRAP_CONTENT, MATCH_PARENT))
    }

    private fun fillCards() {
        cards.removeAllViews()
        cardScroll.visibility = if (tab == null) View.GONE else View.VISIBLE
        if (tab == PAINT) return fillPaints()
        for (item in Items.all.filter { it.shelf.label == tab }) cards.addView(card(item), LinearLayout.LayoutParams(dp(86), MATCH_PARENT).apply { marginEnd = dp(6) })
    }

    private fun card(item: Item) = LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        background = pill(0xFFFFEFD6.toInt(), 14)
        contentDescription = "Add ${item.name}"
        addView(ImageView(activity).apply { setImageBitmap(pictures[item.id]) }, LinearLayout.LayoutParams(dp(68), dp(68)))
        addView(text(12f).apply { text = item.name; maxLines = 1; gravity = Gravity.CENTER })
        setOnClickListener { screen.run { game, _ -> game.add(item) } }
        dragOut(this, item)
    }

    /** Pulling a card up, or holding it a moment first, drags its item out. A sideways swipe still scrolls the tray. */
    @SuppressLint("ClickableViewAccessibility")
    private fun dragOut(card: View, item: Item) {
        val slop = ViewConfiguration.get(activity).scaledTouchSlop
        var startX = 0f; var startY = 0f; var dragging = false; var lifted = false
        val lift = Runnable {
            lifted = true
            card.parent.requestDisallowInterceptTouchEvent(true)
            card.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            card.scaleX = 1.08f; card.scaleY = 1.08f
        }
        card.setOnTouchListener { _, e ->
            val origin = IntArray(2).also(picture::getLocationOnScreen)
            val finger = Hands.Finger(e.rawX - origin[0], e.rawY - origin[1])
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> { startX = e.rawX; startY = e.rawY; dragging = false; lifted = false; card.postDelayed(lift, 220) }
                MotionEvent.ACTION_MOVE -> {
                    val dx = abs(e.rawX - startX); val up = startY - e.rawY
                    if (!dragging && (up > slop && up > dx || lifted && maxOf(dx, abs(up)) > slop)) {
                        dragging = true
                        card.parent.requestDisallowInterceptTouchEvent(true)
                        screen.run { _, hands -> hands.take(item, finger) }
                    } else if (dragging) screen.run { _, hands -> hands.move(listOf(finger)) }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    card.removeCallbacks(lift)
                    card.scaleX = 1f; card.scaleY = 1f
                    val dropped = e.actionMasked == MotionEvent.ACTION_UP
                    if (dragging) screen.run { _, hands -> if (dropped) hands.up() else hands.cancel() } else if (dropped) card.performClick()
                }
            }
            true
        }
    }

    private fun fillPaints() {
        val paint = scene.status?.paint ?: return
        for (row in Paints.rows) {
            val dots = LinearLayout(activity)
            for (colour in row.colours) dots.addView(View(activity).apply {
                val chosen = paint[row.slot.ordinal - 1] == colour
                background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(colour or 0xFF000000.toInt()); setStroke(dp(if (chosen) 4 else 1.5f), if (chosen) ACCENT_DARK else INK) }
                contentDescription = "${row.name} colour"
                setOnClickListener { screen.run { game, _ -> game.paint(row.slot, colour) } }
            }, LinearLayout.LayoutParams(dp(46), dp(46)).apply { marginEnd = dp(8) })
            cards.addView(LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_VERTICAL
                addView(text(13f).apply { text = row.name; setPadding(dp(4), 0, 0, dp(6)) })
                addView(dots)
            }, LinearLayout.LayoutParams(WRAP_CONTENT, MATCH_PARENT).apply { marginEnd = dp(18); marginStart = dp(4) })
        }
    }

    // ---- Menu

    private fun openMenu(at: View) {
        PopupMenu(activity, at).apply {
            fun item(label: String, action: () -> Unit) = menu.add(label).setOnMenuItemClickListener { action(); true }
            if (camera.withCamera && scene.stage == Stage.PLAYING) item("Park somewhere else") { screen.parkAgain() }
            item(if (camera.withCamera) "Play without the camera" else "Park it in my room") { camera.switchCamera() }
            item(if (audio.music) "Turn music off" else "Turn music on") { audio.music = !audio.music }
            item(if (audio.sounds) "Turn sounds off" else "Turn sounds on") { audio.sounds = !audio.sounds }
            item("How to play", ::help)
            item("Start over") {
                AlertDialog.Builder(activity).setMessage("Take everything out of the RV? Undo brings it back.")
                    .setPositiveButton("Empty it") { _, _ -> screen.run { game, _ -> game.startOver() } }
                    .setNegativeButton("Keep it", null).show()
            }
            show()
        }
    }

    private fun help() {
        AlertDialog.Builder(activity).setTitle("How to play").setMessage(
            """
            Tap the roof, the side wall, a door, the trunk or the awning to open or close it. Tap anything else to hear it.

            Drag things up from the tray. Small things can stand on tables and counters. Tap a card to add it without dragging.

            Drag a thing to move it. Tap it to turn or remove it, or drop it on the tray.

            Drag anywhere else to spin the RV. With two fingers, pinch to resize it, twist to turn it and slide to move it.

            The button at the top left switches between table, room and real size. Music and sounds can be turned off in the menu.
            """.trimIndent(),
        ).setPositiveButton("OK", null).show()
    }

    // ---- Looks

    private fun text(size: Float) = TextView(activity).apply { textSize = size; setTextColor(INK); typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL) }

    private fun button(label: String, action: (View) -> Unit) = text(15f).apply {
        text = label
        gravity = Gravity.CENTER
        minHeight = dp(44)
        minWidth = dp(44)
        setPadding(dp(16), dp(8), dp(16), dp(8))
        background = pill(PAPER)
        setOnClickListener { it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); audio.play(Sound.TICK, 1f); action(it) }
    }

    private fun pill(colour: Int, radius: Int = 24) = GradientDrawable().apply { setColor(colour); cornerRadius = dp(radius).toFloat(); setStroke(dp(2), INK) }

    private fun sheet(colour: Int) = GradientDrawable().apply {
        val r = dp(22).toFloat()
        setColor(colour); cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f); setStroke(dp(2), INK)
    }

    private companion object {
        const val PAINT = "Paint"
        const val PAPER = 0xFFFFF8EC.toInt()
        const val INK = 0xFF2F2A44.toInt()
        const val ACCENT = 0xFFFFCF4D.toInt()
        const val ACCENT_DARK = 0xFFD0561D.toInt()
    }
}
