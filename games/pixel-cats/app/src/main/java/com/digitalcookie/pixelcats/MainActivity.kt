package com.digitalcookie.pixelcats

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.opengl.GLSurfaceView
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import com.google.ar.core.ArCoreApk
import com.google.ar.core.AugmentedImageDatabase
import com.google.ar.core.Config
import com.google.ar.core.Session

private const val MARKER_WIDTH = 0.15f // metres, as printed

class MainActivity : Activity() {
    private lateinit var glView: GLSurfaceView
    private lateinit var renderer: CatRenderer
    private lateinit var status: TextView
    private var session: Session? = null
    private var installRequested = false
    private var permissionRequested = false

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        renderer = CatRenderer(this, CatStore(this)) { text -> runOnUiThread { status.text = text } }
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
        buildToolbar(toolbar)

        val overlay = FrameLayout(this).apply {
            fitsSystemWindows = true
            addView(status, FrameLayout.LayoutParams(-1, -2, Gravity.TOP))
            addView(toolbar, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM))
        }
        setContentView(
            FrameLayout(this).apply {
                addView(glView)
                addView(overlay)
            },
        )
    }

    private fun buildToolbar(toolbar: LinearLayout) {
        val size = (44 * resources.displayMetrics.density).toInt()
        val buttons = mutableListOf<ImageButton>()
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
            button.setOnClickListener {
                renderer.selectedKind = kind
                buttons.forEach { it.setBackgroundColor(if (it === button) 0x88FFFFFF.toInt() else 0) }
            }
            buttons.add(button)
            toolbar.addView(button)
        }
        buttons.first().performClick()

        toolbar.addView(textButton("Undo") { glView.queueEvent { renderer.undo() } })
        toolbar.addView(
            textButton("Clear") {
                AlertDialog.Builder(this)
                    .setMessage("Remove all cats?")
                    .setPositiveButton("Remove") { _, _ -> glView.queueEvent { renderer.clear() } }
                    .setNegativeButton("Keep", null)
                    .show()
            },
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
        val database = AugmentedImageDatabase(created)
        val marker = assets.open("marker.png").use { BitmapFactory.decodeStream(it) }
        database.addImage("garden", marker, MARKER_WIDTH)
        created.configure(
            Config(created).apply {
                augmentedImageDatabase = database
                planeFindingMode = Config.PlaneFindingMode.HORIZONTAL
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
        session?.close()
        session = null
        super.onDestroy()
    }
}
