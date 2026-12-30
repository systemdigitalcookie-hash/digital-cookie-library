package com.digitalcookie.pixelcats

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.Size
import android.opengl.GLSurfaceView
import android.os.Bundle
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import com.google.ar.core.ArCoreApk
import com.google.ar.core.CameraConfigFilter
import com.google.ar.core.Config
import com.google.ar.core.Session

class MainActivity : Activity() {
    private lateinit var glView: GLSurfaceView
    private lateinit var renderer: CatRenderer
    private lateinit var status: TextView
    private lateinit var aimFrame: View
    private lateinit var movement: ProgressBar
    private var stage = Stage.SEARCHING
    private lateinit var markers: Markers
    private lateinit var markerButton: Button
    private lateinit var captureBar: LinearLayout
    private lateinit var wallet: TextView
    private lateinit var actionButton: Button
    private lateinit var finger: FingerView
    private val choices = mutableListOf<View>()
    private var session: Session? = null
    private var installRequested = false
    private var permissionRequested = false

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        markers = Markers(this)
        renderer = CatRenderer(
            this, CatStore(this), markers,
            onGuide = { guide -> runOnUiThread { showGuide(guide) } },
            onWallet = { coins, skipped -> runOnUiThread { wallet.text = "Coins: $coins    Day +$skipped" } },
            onFinger = { tip, progress -> runOnUiThread { finger.show(tip, progress) } },
        )
        glView = GLSurfaceView(this).apply {
            preserveEGLContextOnPause = true
            setEGLContextClientVersion(2)
            setEGLConfigChooser(8, 8, 8, 8, 16, 0)
            setRenderer(renderer)
            setOnTouchListener { _, event ->
                if (event.action == MotionEvent.ACTION_UP) renderer.taps.add(event.x to event.y)
                true
            }
        }

        status = TextView(this).apply {
            setTextColor(Color.WHITE)
            setBackgroundColor(0xAA000000.toInt())
            gravity = Gravity.CENTER
            textSize = 16f
            setPadding(24, 24, 24, 24)
        }
        val toolbar = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            setBackgroundColor(0xAA000000.toInt())
        }
        actionButton = Button(this).apply {
            text = "Use ring"
            textSize = 18f
            setOnClickListener { renderer.useRing = true }
        }
        val seeds = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            setBackgroundColor(0xAA000000.toInt())
        }
        for (crop in Crop.values()) {
            val price = if (crop.cost == 0) "free" else "${crop.cost}"
            val button = textButton("${crop.label} $price") {}
            button.setOnClickListener { select(button, crop, renderer.selectedKind) }
            choices.add(button)
            seeds.addView(button)
        }
        buildToolbar(toolbar)
        choices.first().performClick()

        aimFrame = View(this)
        movement = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply { max = 100 }
        val density = resources.displayMetrics.density
        val frameSize = (260 * density).toInt()

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(status, LinearLayout.LayoutParams(-1, -2))
            addView(movement, LinearLayout.LayoutParams(-1, -2))
        }
        markerButton = textButton("Marker") { chooseMarker() }.apply { setBackgroundColor(0xAA000000.toInt()) }
        captureBar = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            setBackgroundColor(0xAA000000.toInt())
            visibility = View.GONE
            addView(textButton("Cancel") { setCapturing(false) })
            addView(textButton("Capture") { captureNow() })
        }
        wallet = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 16f
            setPadding(24, 0, 24, 0)
        }
        val walletBar = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(0xAA000000.toInt())
            addView(wallet, LinearLayout.LayoutParams(0, -2, 1f))
            addView(textButton("Skip a day") { glView.queueEvent { renderer.skipDay() } })
        }
        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.END
            val height = (64 * resources.displayMetrics.density).toInt()
            addView(markerButton, LinearLayout.LayoutParams(-2, -2))
            addView(actionButton, LinearLayout.LayoutParams(-1, height))
            addView(captureBar, LinearLayout.LayoutParams(-1, -2))
            addView(walletBar, LinearLayout.LayoutParams(-1, -2))
            addView(seeds, LinearLayout.LayoutParams(-1, -2))
            addView(toolbar, LinearLayout.LayoutParams(-1, -2))
        }
        finger = FingerView(this)
        val overlay = FrameLayout(this).apply {
            fitsSystemWindows = true
            addView(aimFrame, FrameLayout.LayoutParams(frameSize, frameSize, Gravity.CENTER))
            addView(top, FrameLayout.LayoutParams(-1, -2, Gravity.TOP))
            addView(bottom, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM))
        }
        setContentView(
            FrameLayout(this).apply {
                addView(glView)
                addView(finger)
                addView(overlay)
            },
        )
        showGuide(Guide("Starting up", Stage.SEARCHING))
    }

    /** White frame: searching. Yellow: recognised. Green flash and a buzz: found. */
    private fun showGuide(guide: Guide) {
        status.text = guide.text
        movement.progress = guide.moved
        actionButton.visibility = if (guide.stage == Stage.FOUND) View.VISIBLE else View.GONE
        // The renderer leaves capture mode by itself once a photo is saved.
        if (guide.stage != Stage.CAPTURE && !renderer.capturing) showCaptureControls(false)
        val found = guide.stage == Stage.FOUND
        movement.visibility = if (found || guide.stage == Stage.CAPTURE) View.GONE else View.VISIBLE
        if (found && stage == Stage.FOUND) return

        val color = when (guide.stage) {
            Stage.SEARCHING -> Color.WHITE
            Stage.SEEN -> Color.YELLOW
            Stage.FOUND -> Color.GREEN
            Stage.CAPTURE -> Color.CYAN
        }
        aimFrame.background = GradientDrawable().apply {
            setStroke((4 * resources.displayMetrics.density).toInt(), color)
            cornerRadius = 24f
        }
        aimFrame.animate().cancel()
        aimFrame.alpha = 1f
        if (found) {
            aimFrame.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            aimFrame.animate().alpha(0f).setStartDelay(800).setDuration(500).start()
        } else {
            aimFrame.animate().setStartDelay(0)
        }
        stage = guide.stage
    }

    private fun buildToolbar(toolbar: LinearLayout) {
        val size = (44 * resources.displayMetrics.density).toInt()
        for (kind in CAT_KINDS) {
            val sheet = assets.open("$kind.png").use { BitmapFactory.decodeStream(it) }
            val icon = Bitmap.createScaledBitmap(
                Bitmap.createBitmap(sheet, 0, 0, sheet.width / 3, sheet.height), size, size, false,
            )
            val button = ImageButton(this).apply {
                setImageBitmap(icon)
                contentDescription = kind
                setPadding(8, 8, 8, 8)
            }
            button.setOnClickListener { select(button, null, kind) }
            choices.add(button)
            toolbar.addView(button)
        }

        toolbar.addView(textButton("Undo") { glView.queueEvent { renderer.undo() } })
        toolbar.addView(
            textButton("Clear") {
                AlertDialog.Builder(this)
                    .setTitle("Remove what?")
                    .setItems(arrayOf("All cats", "All plants")) { _, choice ->
                        glView.queueEvent { if (choice == 0) renderer.clear() else renderer.clearGarden() }
                    }
                    .setNegativeButton("Keep everything", null)
                    .show()
            },
        )
    }

    private fun select(button: View, crop: Crop?, kind: String) {
        actionButton.text = if (crop != null) "Plant / water / harvest" else "Place cat"
        renderer.selectedCrop = crop
        renderer.selectedKind = kind
        choices.forEach { it.setBackgroundColor(if (it === button) 0x88FFFFFF.toInt() else 0) }
    }

    private fun chooseMarker() {
        val options = mutableListOf("Take a photo of a new marker")
        if (markers.isCustom) options.add("Go back to the wreath and printed marker")
        AlertDialog.Builder(this)
            .setTitle(
                (if (markers.isCustom) "Marker: your photo" else "Marker: wreath or printed") +
                    "\nDepth sensing: " + depthSupport(),
            )
            .setItems(options.toTypedArray()) { _, choice ->
                if (choice == 0) setCapturing(true) else glView.queueEvent { renderer.resetMarker() }
            }
            .show()
    }

    private fun depthSupport() = when (session?.isDepthModeSupported(Config.DepthMode.AUTOMATIC)) {
        true -> "supported"
        false -> "not supported"
        null -> "unknown"
    }

    private fun setCapturing(on: Boolean) {
        renderer.captureAim = null
        renderer.capturing = on
        showCaptureControls(on)
    }

    private fun showCaptureControls(on: Boolean) {
        captureBar.visibility = if (on) View.VISIBLE else View.GONE
        markerButton.visibility = if (on) View.GONE else View.VISIBLE
    }

    private fun captureNow() {
        // Where the frame sits on the camera view.
        val frame = IntArray(2).also { aimFrame.getLocationInWindow(it) }
        val view = IntArray(2).also { glView.getLocationInWindow(it) }
        renderer.captureAim = floatArrayOf(
            (frame[0] - view[0]).toFloat(), (frame[1] - view[1]).toFloat(), aimFrame.width.toFloat(),
        )
    }

    private fun textButton(label: String, action: () -> Unit) =
        Button(this, null, android.R.attr.borderlessButtonStyle).apply {
            text = label
            setTextColor(Color.WHITE)
            minWidth = 0
            minimumWidth = 0
            setOnClickListener { action() }
        }

    override fun onResume() {
        super.onResume()
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            if (!permissionRequested) {
                permissionRequested = true
                requestPermissions(arrayOf(Manifest.permission.CAMERA), 0)
            } else {
                status.text = "Allow camera access in Settings, then reopen the app"
            }
            return
        }
        try {
            val current = session ?: createSession() ?: return
            current.resume()
            renderer.session = current
            glView.onResume()
        } catch (e: Exception) {
            android.util.Log.e("PixelCats", "Could not start AR", e)
            status.text = "Could not start AR: ${e.javaClass.simpleName}"
        }
    }

    private fun createSession(): Session? {
        if (ArCoreApk.getInstance().requestInstall(this, !installRequested) ==
            ArCoreApk.InstallStatus.INSTALL_REQUESTED
        ) {
            installRequested = true
            return null
        }
        val created = Session(this)
        // A sharper camera image gives a better marker photo.
        created.getSupportedCameraConfigs(CameraConfigFilter(created))
            .filter { it.imageSize.width <= 1920 }
            .maxByOrNull { Size(it.imageSize.width, it.imageSize.height).run { width * height } }
            ?.let { created.cameraConfig = it }
        created.configure(
            Config(created).apply {
                augmentedImageDatabase = markers.database(created)
                planeFindingMode = Config.PlaneFindingMode.HORIZONTAL_AND_VERTICAL // walls help measure a marker
                focusMode = Config.FocusMode.AUTO
                updateMode = Config.UpdateMode.LATEST_CAMERA_IMAGE
            },
        )
        session = created
        return created
    }

    override fun onPause() {
        super.onPause()
        val current = session ?: return
        if (renderer.session == null) return
        glView.onPause() // stop drawing before the session pauses
        renderer.session = null
        renderer.forgetMarker()
        current.pause()
    }

    override fun onDestroy() {
        renderer.close()
        session?.close()
        session = null
        super.onDestroy()
    }
}
