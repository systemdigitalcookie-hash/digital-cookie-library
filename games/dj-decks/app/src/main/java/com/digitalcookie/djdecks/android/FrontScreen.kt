package com.digitalcookie.djdecks.android

import android.app.Activity
import android.app.Presentation
import android.content.Context
import android.hardware.display.DisplayManager
import android.util.Log
import android.view.View
import androidx.window.area.WindowAreaCapability.Operation.Companion.OPERATION_PRESENT_ON_AREA
import androidx.window.area.WindowAreaCapability.Status
import androidx.window.area.WindowAreaController
import androidx.window.area.WindowAreaInfo
import androidx.window.area.WindowAreaPresentationSessionCallback
import androidx.window.area.WindowAreaSessionPresenter
import androidx.window.core.ExperimentalWindowApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * The screen on the outside of a folding phone, while the inside one is in use. It is only open while
 * [wanted]; if the phone refuses or shuts it, nothing else in the app changes.
 */
@OptIn(ExperimentalWindowApi::class, FlowPreview::class)
class FrontScreen(private val activity: Activity, scope: CoroutineScope, private val say: (String) -> Unit, private val fill: (Context) -> View) : WindowAreaPresentationSessionCallback {
    var wanted = false
        private set

    private val areas = WindowAreaController.getOrCreate()
    private var area: WindowAreaInfo? = null
    private var starting = false
    /** Closed by us, and the phone hasn't said yet that it is done. */
    private var ending = false
    private var close: (() -> Unit)? = null
    private val status get() = area?.getCapability(OPERATION_PRESENT_ON_AREA)?.status
    private val free get() = status == Status.WINDOW_AREA_STATUS_AVAILABLE

    init {
        // Phones report wrong states for a moment while they fold, so wait until one holds.
        scope.launch {
            areas.windowAreaInfos.map { all -> all.firstOrNull { it.type == WindowAreaInfo.Type.TYPE_REAR_FACING } }.debounce(400).collect {
                val was = free
                area = it
                // unfolded again: the club comes back by itself
                if (free && !was) { ending = false; if (wanted) open(quiet = true) }
            }
        }
    }

    fun toggle() {
        wanted = !wanted
        if (wanted) open(quiet = false) else shut()
    }

    /** Call when the app goes out of sight and comes back. */
    fun pause() = shut()
    fun resume() { if (wanted) open(quiet = true) }

    private fun open(quiet: Boolean) {
        if (close != null || starting || ending) return
        val display = if (status == null || status == Status.WINDOW_AREA_STATUS_UNSUPPORTED)
            activity.getSystemService(DisplayManager::class.java).getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION).firstOrNull() else null
        runCatching {
            if (display != null) {
                val window = Presentation(activity, display)
                window.setContentView(fill(window.context))
                window.setOnDismissListener { close = null }
                window.show()
                close = window::dismiss
            } else if (free) {
                starting = true
                areas.presentContentOnWindowArea(area!!.token, activity, activity.mainExecutor, this)
            } else if (!quiet) {
                wanted = false
                say(if (status == null || status == Status.WINDOW_AREA_STATUS_UNSUPPORTED) "This phone doesn't let apps use its front screen" else "Open the phone flat, then tap CLUB again")
            }
        }.onFailure { failed(it) }
    }

    private fun shut() {
        val shutting = close
        close = null
        runCatching { shutting?.invoke() }
    }

    private fun failed(why: Throwable?) {
        Log.w("DjDecks", "front screen", why)
        starting = false
        close = null
        if (!wanted) return
        wanted = false
        say("The front screen didn't open. Tap CLUB to try again.")
    }

    override fun onSessionStarted(session: WindowAreaSessionPresenter) {
        starting = false
        close = { ending = true; session.close() }
        if (!wanted || activity.isDestroyed) return shut() // switched off while it was opening
        runCatching { session.setContentView(fill(session.context)) }.onFailure { shut(); failed(it) }
    }

    override fun onContainerVisibilityChanged(isVisible: Boolean) {}

    override fun onSessionEnded(t: Throwable?) {
        val ours = ending
        ending = false
        if (ours) { if (wanted) open(quiet = true) } // switched on again in the meantime
        else if (t != null || starting) failed(t)
        else close = null // folded: it opens again when the phone does
    }
}
