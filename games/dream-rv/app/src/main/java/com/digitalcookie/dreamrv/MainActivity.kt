package com.digitalcookie.dreamrv

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.media.AudioManager
import android.opengl.EGL14
import android.opengl.EGLExt
import android.opengl.GLSurfaceView
import android.os.Bundle
import android.util.Log
import android.view.WindowManager
import android.widget.Toast
import com.google.ar.core.ArCoreApk
import com.google.ar.core.Session
import com.google.ar.core.exceptions.UnavailableUserDeclinedInstallationException
import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.egl.EGLDisplay

class MainActivity : Activity(), UiLayer.CameraSwitch {
    private lateinit var glView: GLSurfaceView
    private lateinit var screen: ArScreen
    private lateinit var ui: UiLayer
    private lateinit var audio: ArAudio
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

        volumeControlStream = AudioManager.STREAM_MUSIC
        val store = Store(this)
        audio = ArAudio(this, store)
        screen = ArScreen(
            store, audio, resources.displayMetrics.density,
            onScene = { runOnUiThread { ui.show(it) } },
            onPictures = { runOnUiThread { ui.showPictures(it) } },
        )
        glView = GLSurfaceView(this).apply {
            preserveEGLContextOnPause = true
            setEGLContextClientVersion(3)
            setEGLConfigChooser(SmoothEdges)
            setRenderer(screen)
        }
        ui = UiLayer(this, screen, audio, glView, this)
        setContentView(ui.root)
    }

    override fun onResume() {
        super.onResume()
        audio.show()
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
        audio.hide()
        stop()
    }

    private fun stop() {
        glView.onPause() // stop drawing before the session pauses
        screen.unpark()
        if (screen.session != null) session?.pause()
        screen.session = null
    }

    override fun onDestroy() {
        audio.close()
        session?.close()
        session = null
        super.onDestroy()
    }

    /** Asks for four samples per pixel, and settles for one where a phone doesn't have that. */
    private object SmoothEdges : GLSurfaceView.EGLConfigChooser {
        override fun chooseConfig(egl: EGL10, display: EGLDisplay): EGLConfig {
            for (samples in listOf(4, 0)) {
                val wanted = intArrayOf(
                    EGL10.EGL_RED_SIZE, 8, EGL10.EGL_GREEN_SIZE, 8, EGL10.EGL_BLUE_SIZE, 8, EGL10.EGL_DEPTH_SIZE, 24,
                    EGL14.EGL_RENDERABLE_TYPE, EGLExt.EGL_OPENGL_ES3_BIT_KHR, EGL10.EGL_SAMPLES, samples, EGL10.EGL_NONE,
                )
                val found = arrayOfNulls<EGLConfig>(64)
                val count = IntArray(1)
                egl.eglChooseConfig(display, wanted, found, found.size, count)
                // Phones list their high-colour formats first; this app draws ordinary 8-bit colour.
                found.take(count[0]).firstOrNull { config ->
                    val red = IntArray(1)
                    egl.eglGetConfigAttrib(display, config, EGL10.EGL_RED_SIZE, red) && red[0] == 8
                }?.let { return it }
            }
            error("This phone has no OpenGL ES 3")
        }
    }
}
