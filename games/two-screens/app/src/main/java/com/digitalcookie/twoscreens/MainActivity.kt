package com.digitalcookie.twoscreens

import android.app.Activity
import android.app.Presentation
import android.content.Context
import android.graphics.Color
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.view.View
import android.view.WindowInsets
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.window.WindowSdkExtensions
import androidx.window.area.WindowAreaCapability.Operation.Companion.OPERATION_PRESENT_ON_AREA
import androidx.window.area.WindowAreaCapability.Status
import androidx.window.area.WindowAreaController
import androidx.window.area.WindowAreaInfo
import androidx.window.area.WindowAreaPresentationSessionCallback
import androidx.window.area.WindowAreaSessionPresenter
import androidx.window.core.ExperimentalWindowApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * One game, two screens. The inside screen holds this player's cards and a plain report of what
 * works; the outside screen gets the other player's cards, as a window area or, where the phone
 * doesn't offer one, as a second display. If the phone refuses both, the other player gets the
 * top half of the inside screen, turned to face them.
 */
@OptIn(ExperimentalWindowApi::class, FlowPreview::class)
class MainActivity : Activity(), WindowAreaPresentationSessionCallback {
    private val scope = MainScope()
    private val areas = WindowAreaController.getOrCreate()

    private var game = Game.deal()
    private lateinit var inside: TableView
    private lateinit var topHalf: TableView
    private lateinit var report: TextView
    private lateinit var switch: Button

    private var area: WindowAreaInfo? = null
    private var checked = false
    private var triedByItself = false
    private var starting = false
    private var closeOutside: (() -> Unit)? = null
    private var outside: TableView? = null
    private var outsideVisible = false
    private var outsideTaps = 0
    private val lastMs = mutableMapOf<Side, Long>()
    private var ended: String? = null

    private val status get() = area?.getCapability(OPERATION_PRESENT_ON_AREA)?.status
    private val offered get() = status == Status.WINDOW_AREA_STATUS_AVAILABLE || status == Status.WINDOW_AREA_STATUS_ACTIVE
    private val refused get() = status == null || status == Status.WINDOW_AREA_STATUS_UNSUPPORTED

    /** The other way in: some phones may list the outside screen as a second display. */
    private fun secondDisplay() =
        if (refused) getSystemService(DisplayManager::class.java).getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION).firstOrNull()
        else null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        inside = TableView(this, Side.INSIDE, ::tapped)
        topHalf = TableView(this, Side.OUTSIDE, ::tapped).apply { rotation = 180f }
        val dp = resources.displayMetrics.density
        report = TextView(this).apply { textSize = 15f; setTextColor(Color.WHITE); setLineSpacing(0f, 1.15f) }
        switch = Button(this).apply { isAllCaps = false; setOnClickListener { closeOutside?.invoke() ?: start() } }
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#16201D"))
            val pad = (12 * dp).toInt()
            setPadding(pad * 2, pad, pad * 2, pad)
            addView(report)
            addView(switch, LinearLayout.LayoutParams(-2, -2))
        }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#16201D"))
            addView(topHalf, LinearLayout.LayoutParams(-1, 0, 1f))
            addView(panel, LinearLayout.LayoutParams(-1, -2))
            addView(inside, LinearLayout.LayoutParams(-1, 0, 1f))
            setOnApplyWindowInsetsListener { view, insets ->
                val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
                WindowInsets.CONSUMED
            }
        })
        show()

        // Phones report wrong states for a moment while they start or fold, so wait until one holds.
        scope.launch {
            areas.windowAreaInfos
                .map { list -> list.firstOrNull { it.type == WindowAreaInfo.Type.TYPE_REAR_FACING } }
                .debounce(400)
                .collect {
                    area = it
                    checked = true
                    Log.i(TAG, "outside screen: $status")
                    if (!triedByItself && (offered || secondDisplay() != null)) {
                        triedByItself = true
                        start()
                    }
                    show()
                }
        }
    }

    override fun onDestroy() {
        closeOutside?.invoke()
        scope.cancel()
        super.onDestroy()
    }

    private fun start() {
        ended = null
        val display = secondDisplay()
        if (display != null) {
            val window = Presentation(this, display)
            opened(window.context, window::setContentView, window::dismiss)
            window.setOnDismissListener { onSessionEnded(null) }
            window.show()
            onContainerVisibilityChanged(true)
        } else {
            starting = true
            areas.presentContentOnWindowArea(area?.token ?: return, this, mainExecutor, this)
            show()
        }
    }

    override fun onSessionStarted(session: WindowAreaSessionPresenter) =
        opened(session.context, session::setContentView, session::close)

    private fun opened(context: Context, setView: (View) -> Unit, close: () -> Unit) {
        Log.i(TAG, "outside opened")
        starting = false
        closeOutside = close
        outside = TableView(context, Side.OUTSIDE, ::tapped).also(setView)
        show()
    }

    override fun onContainerVisibilityChanged(isVisible: Boolean) {
        Log.i(TAG, "outside visible: $isVisible")
        outsideVisible = isVisible
        show()
    }

    override fun onSessionEnded(t: Throwable?) {
        Log.i(TAG, "outside ended", t)
        starting = false
        closeOutside = null
        outside = null
        outsideVisible = false
        ended = t?.let { "${it.javaClass.simpleName}: ${it.message}" } ?: "closed, no error given"
        show()
    }

    private fun tapped(side: Side, card: Card?, tappedAt: Long) {
        if (side == Side.OUTSIDE && outside != null) outsideTaps++
        val next = if (game.over) Game.deal() else card?.let { game.play(side, it) } ?: game
        if (next !== game) {
            game = next
            timeTo(side, tappedAt)
        }
        show()
    }

    /** From the finger landing on one screen to the changed table being drawn on the other. */
    private fun timeTo(tapped: Side, tappedAt: Long) {
        val outside = outside ?: return
        val other = if (tapped == Side.INSIDE) outside else inside
        other.viewTreeObserver.registerFrameCommitCallback {
            val ms = SystemClock.uptimeMillis() - tappedAt
            Log.i(TAG, "tap on $tapped drawn on ${tapped.other} after $ms ms")
            runOnUiThread { lastMs[tapped] = ms; show() }
        }
    }

    private fun show() {
        inside.game = game
        topHalf.game = game
        outside?.game = game
        topHalf.visibility = if (checked && !starting && outside == null) View.VISIBLE else View.GONE
        report.text = reportText()
        switch.visibility = if (offered || secondDisplay() != null || outside != null) View.VISIBLE else View.GONE
        switch.text = if (outside != null) "Turn outside screen off" else "Turn outside screen on"
    }

    private fun reportText() = buildString {
        appendLine("1. Outside screen: " + when {
            !checked -> "checking…"
            secondDisplay() != null -> "available as a second display (window area: ${status ?: "none"})"
            status == null -> "REFUSED. This phone lists no outside screen for apps (no rear window area)"
            status == Status.WINDOW_AREA_STATUS_UNSUPPORTED -> "REFUSED. This phone's software doesn't offer it ($status)"
            status == Status.WINDOW_AREA_STATUS_UNAVAILABLE -> "not available right now. Open the phone flat ($status)"
            else -> "available ($status)"
        })
        appendLine("2. Turned on: " + when {
            outside != null && outsideVisible -> "YES, the other player's cards are on it"
            outside != null -> "opened, but the phone says it isn't showing"
            starting -> "starting…"
            else -> "no. Two halves of this screen instead" + (ended?.let { " ($it)" } ?: "")
        })
        appendLine("3. Touch on it: " + if (outsideTaps > 0) "YES, $outsideTaps taps" else "none yet")
        appendLine("4. Tap to other screen: outside to inside ${ms(Side.OUTSIDE)}, inside to outside ${ms(Side.INSIDE)}")
        append("${Build.MODEL}, Android ${Build.VERSION.RELEASE}, window extensions ${WindowSdkExtensions.getInstance().extensionVersion}")
    }

    private fun ms(tapped: Side) = lastMs[tapped]?.let { "$it ms" } ?: "not measured"

    private companion object { const val TAG = "TwoScreens" }
}
