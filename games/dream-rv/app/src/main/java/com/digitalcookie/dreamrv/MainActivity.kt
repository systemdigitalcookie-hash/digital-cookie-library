package com.digitalcookie.dreamrv

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.opengl.GLSurfaceView
import android.os.Bundle
import android.util.Log
import android.view.WindowManager
import android.widget.Toast
import com.google.ar.core.ArCoreApk
import com.google.ar.core.Session
import com.google.ar.core.exceptions.UnavailableUserDeclinedInstallationException

class MainActivity : Activity(), UiLayer.CameraSwitch {
    private lateinit var glView: GLSurfaceView
    private lateinit var screen: ArScreen
    private lateinit var ui: UiLayer
    private var session: Session? = null
    private var installRequested = false
    private var permissionRequested = false
    override var withCamera = true
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        // The picture runs under the system bars. Android 15 does this by itself and calls these three outdated.
        @Suppress("DEPRECATION")
        window.apply { setDecorFitsSystemWindows(false); statusBarColor = Color.TRANSPARENT; navigationBarColor = Color.TRANSPARENT }
        // The camera gives 30 pictures a second, so more than 60 frames would only heat the phone.
        window.attributes = window.attributes.apply { preferredRefreshRate = 60f }
        withCamera = !intent.getBooleanExtra("no_camera", false)

        screen = ArScreen(
            Store(this), resources.displayMetrics.density,
            onScene = { runOnUiThread { ui.show(it) } },
            onPictures = { runOnUiThread { ui.showPictures(it) } },
        )
        glView = GLSurfaceView(this).apply {
            preserveEGLContextOnPause = true
            setEGLContextClientVersion(3)
            setEGLConfigChooser(SmoothEdges)
            setRenderer(screen)
        }
        ui = UiLayer(this, screen, glView, this)
        setContentView(ui.root)
    }

    override fun onResume() {
        super.onResume()
        start()
    }

    private fun start() {
        @Suppress("DEPRECATION") // The replacement needs a context that is tied to a display, which an activity is.
        screen.rotation = windowManager.defaultDisplay.rotation
        if (withCamera && !startCamera()) return
        glView.onResume()
    }

    /** False while Android is asking the player something; onResume then comes again. */
    private fun startCamera(): Boolean {
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            if (permissionRequested) return carryOnWithout("Allow the camera in Settings to park the RV in your room")
            permissionRequested = true
            requestPermissions(arrayOf(Manifest.permission.CAMERA), 0)
            return false
        }
        return try {
            val current = session ?: newSession() ?: return false
            current.resume()
            screen.session = current
            true
        } catch (e: UnavailableUserDeclinedInstallationException) {
            carryOnWithout("Parking in your room needs Google Play Services for AR")
        } catch (e: Exception) {
            Log.e("DreamRV", "Could not start AR", e)
            carryOnWithout("The camera view didn't start (${e.javaClass.simpleName})")
        }
    }

    private fun carryOnWithout(why: String): Boolean {
        Toast.makeText(this, why, Toast.LENGTH_LONG).show()
        withCamera = false
        return true
    }

    private fun newSession(): Session? {
        val install = ArCoreApk.getInstance().requestInstall(this, !installRequested)
        if (install == ArCoreApk.InstallStatus.INSTALL_REQUESTED) {
            installRequested = true
            return null
        }
        return Session(this).also { ArScreen.configure(it); session = it }
    }

    override fun switchCamera() {
        stop()
        withCamera = !withCamera
        permissionRequested = false
        installRequested = false
        start()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        @Suppress("DEPRECATION")
        screen.rotation = windowManager.defaultDisplay.rotation
    }

    override fun onPause() {
        super.onPause()
        stop()
    }

    private fun stop() {
        glView.onPause() // stop drawing before the session pauses
        screen.unpark()
        if (screen.session != null) session?.pause()
        screen.session = null
    }

    override fun onDestroy() {
        session?.close()
        session = null
        super.onDestroy()
    }

    /** Asks for four samples per pixel, and settles for one where a phone doesn't have that. */
    private object SmoothEdges : GLSurfaceView.EGLConfigChooser {
        override fun chooseConfig(egl: javax.microedition.khronos.egl.EGL10, display: javax.microedition.khronos.egl.EGLDisplay): javax.microedition.khronos.egl.EGLConfig {
            for (samples in listOf(4, 0)) {
                val wanted = intArrayOf(0x3024, 8, 0x3023, 8, 0x3022, 8, 0x3025, 24, 0x3040, 0x40, 0x3031, samples, 0x3038) // red, green, blue, depth, OpenGL ES 3, samples
                val found = arrayOfNulls<javax.microedition.khronos.egl.EGLConfig>(1)
                val count = IntArray(1)
                if (egl.eglChooseConfig(display, wanted, found, 1, count) && count[0] > 0) return found[0]!!
            }
            error("This phone has no OpenGL ES 3")
        }
    }
}
