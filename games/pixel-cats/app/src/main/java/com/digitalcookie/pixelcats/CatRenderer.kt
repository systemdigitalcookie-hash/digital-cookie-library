package com.digitalcookie.pixelcats

import android.content.Context
import android.graphics.BitmapFactory
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.opengl.Matrix
import android.os.SystemClock
import com.google.ar.core.Anchor
import com.google.ar.core.AugmentedImage
import com.google.ar.core.Coordinates2d
import com.google.ar.core.Frame
import com.google.ar.core.Plane
import com.google.ar.core.Pose
import com.google.ar.core.Session
import com.google.ar.core.TrackingFailureReason
import com.google.ar.core.TrackingState
import java.util.concurrent.ConcurrentLinkedQueue
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.hypot

val CAT_KINDS = listOf("mochi", "mikan", "yoru", "sakura")

private const val CAT_SIZE = 0.2f // metres
private const val FRAMES = 3
private const val ENOUGH_MOVEMENT = 0.3f // metres
private const val SLOW_SEARCH_MS = 15_000L
private const val STUCK_MS = 10_000L

/** Draws the camera and the cats. Everything here runs on the GL thread. */
class CatRenderer(
    private val context: Context,
    private val store: CatStore,
    private val onGuide: (Guide) -> Unit,
) : GLSurfaceView.Renderer {
    @Volatile var session: Session? = null
    @Volatile var selectedKind = CAT_KINDS.first()
    val taps = ConcurrentLinkedQueue<Pair<Float, Float>>()

    private val cats = store.load()
    private var marker: Anchor? = null
    private var markerName = ""
    private var markerImage = "" // which reference picture placed the anchor
    private var width = 0
    private var height = 0
    private var geometryDirty = true
    private var lastGuide: Guide? = null
    private var searchStart = 0L
    private var seenSince = 0L
    private var startPose: Pose? = null
    private var moved = 0
    private var missedTapUntil = 0L

    private var cameraTexture = 0
    private var cameraProgram = 0
    private var spriteProgram = 0
    private val textures = HashMap<String, Int>()

    private val screen = floatBuffer(8).apply {
        put(floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)).position(0)
    }
    private val cameraUv = floatBuffer(8)
    private val quad = floatBuffer(12)
    private val quadUv = floatBuffer(8)

    fun undo() {
        val last = cats.indexOfLast { it.marker == markerName }
        if (last >= 0) cats.removeAt(last)
        store.save(cats)
    }

    fun clear() {
        cats.clear()
        store.save(cats)
    }

    /** Call after the session is paused: its anchors are not reliable afterwards. */
    fun forgetMarker() {
        marker?.detach()
        marker = null
        geometryDirty = true
        searchStart = 0L
        seenSince = 0L
        startPose = null
        moved = 0
        taps.clear()
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        cameraTexture = ids[0]
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, cameraTexture)
        val oes = GLES11Ext.GL_TEXTURE_EXTERNAL_OES
        GLES20.glTexParameteri(oes, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(oes, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(oes, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(oes, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)

        cameraProgram = program(
            "attribute vec4 p; attribute vec2 t; varying vec2 v; void main(){ gl_Position = p; v = t; }",
            "#extension GL_OES_EGL_image_external : require\n" +
                "precision mediump float; uniform samplerExternalOES s; varying vec2 v;" +
                "void main(){ gl_FragColor = texture2D(s, v); }",
        )
        spriteProgram = program(
            "uniform mat4 m; attribute vec3 p; attribute vec2 t; varying vec2 v;" +
                "void main(){ gl_Position = m * vec4(p, 1.0); v = t; }",
            "precision mediump float; uniform sampler2D s; varying vec2 v;" +
                "void main(){ vec4 c = texture2D(s, v); if (c.a < 0.5) discard; gl_FragColor = c; }",
        )
        for (kind in CAT_KINDS) textures[kind] = loadTexture("$kind.png")
    }

    private fun loadTexture(asset: String): Int {
        val options = BitmapFactory.Options().apply { inScaled = false }
        val bitmap = context.assets.open(asset).use { BitmapFactory.decodeStream(it, null, options)!! }
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, ids[0])
        // Nearest filtering keeps the pixel art sharp.
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_NEAREST)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_NEAREST)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
        bitmap.recycle()
        return ids[0]
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        this.width = width
        this.height = height
        geometryDirty = true
        GLES20.glViewport(0, 0, width, height)
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        val session = session ?: return
        try {
            if (geometryDirty) {
                session.setDisplayGeometry(0, width, height) // portrait only
                geometryDirty = false
            }
            session.setCameraTextureName(cameraTexture)
            val frame = session.update()
            drawCamera(frame)

            val camera = frame.camera
            if (camera.trackingState != TrackingState.TRACKING) {
                taps.clear()
                val problem = when (camera.trackingFailureReason) {
                    TrackingFailureReason.INSUFFICIENT_LIGHT -> "Too dark. Turn on a light"
                    TrackingFailureReason.EXCESSIVE_MOTION -> "Too fast. Move more slowly"
                    TrackingFailureReason.INSUFFICIENT_FEATURES ->
                        "I can't see enough detail. Don't point at a plain wall"
                    else -> "Starting up. Move your phone slowly"
                }
                show(problem, Stage.SEARCHING)
                return
            }
            updateMarker(session, frame)
            handleTaps(frame)

            val origin = marker
            if (origin == null) {
                search(session, camera.displayOrientedPose)
                return
            }
            if (origin.trackingState != TrackingState.TRACKING) {
                show("Lost my place. Look at the marker again", Stage.SEARCHING)
                return
            }
            val message = if (SystemClock.uptimeMillis() < missedTapUntil) {
                "No surface found there. Point at the floor, move around, then tap"
            } else {
                "Found it! Tap the floor or a table (${cats.count { it.marker == markerName }} placed)"
            }
            show(message, Stage.FOUND)

            val view = FloatArray(16)
            val projection = FloatArray(16)
            val viewProjection = FloatArray(16)
            camera.getViewMatrix(view, 0)
            camera.getProjectionMatrix(projection, 0, 0.05f, 50f)
            Matrix.multiplyMM(viewProjection, 0, projection, 0, view, 0)
            drawCats(origin.pose, camera.displayOrientedPose, viewProjection)
        } catch (e: Exception) {
            android.util.Log.e("PixelCats", "Frame failed", e)
        }
    }

    private fun updateMarker(session: Session, frame: Frame) {
        for (image in frame.getUpdatedTrackables(AugmentedImage::class.java)) {
            if (image.trackingState != TrackingState.TRACKING) continue
            // A first rough position is enough to start. Later corrections need a clear view.
            val clear = image.trackingMethod == AugmentedImage.TrackingMethod.FULL_TRACKING
            if (!clear && marker != null) continue
            // With both markers in view, stay with the one already in use.
            if (image.name != markerImage && marker != null && isFullyTracked(session, markerImage)) continue
            // "wreath" and "wreath_dim" are two photos of one marker, centred on the same spot.
            val name = image.name.substringBefore('_')
            val current = if (name == markerName) marker?.pose else null
            markerName = name
            markerImage = image.name
            // Re-anchor only when the estimate has moved, so the cats do not jitter.
            if (current == null || differs(current, image.centerPose)) {
                marker?.detach()
                marker = session.createAnchor(image.centerPose)
            }
        }
    }

    private fun isFullyTracked(session: Session, name: String) =
        session.getAllTrackables(AugmentedImage::class.java).any {
            it.name == name && it.trackingState == TrackingState.TRACKING &&
                it.trackingMethod == AugmentedImage.TrackingMethod.FULL_TRACKING
        }

    private fun differs(a: Pose, b: Pose): Boolean {
        val distance = hypot(hypot(a.tx() - b.tx(), a.ty() - b.ty()), a.tz() - b.tz())
        val dot = abs(a.qx() * b.qx() + a.qy() * b.qy() + a.qz() * b.qz() + a.qw() * b.qw())
        return distance > 0.01f || dot < 0.9996f // about 1 cm or 3 degrees
    }

    private fun handleTaps(frame: Frame) {
        while (true) {
            val (x, y) = taps.poll() ?: return
            val origin = marker ?: continue
            if (origin.trackingState != TrackingState.TRACKING) continue
            val hit = frame.hitTest(x, y).firstOrNull {
                val plane = it.trackable as? Plane
                plane != null && plane.isPoseInPolygon(it.hitPose)
            }
            if (hit == null) {
                missedTapUntil = SystemClock.uptimeMillis() + 2500
                continue
            }
            val local = origin.pose.inverse().compose(hit.hitPose)
            cats.add(Cat(markerName, selectedKind, local.tx(), local.ty(), local.tz()))
            store.save(cats)
        }
    }

    private fun drawCamera(frame: Frame) {
        screen.position(0)
        cameraUv.position(0)
        frame.transformCoordinates2d(
            Coordinates2d.OPENGL_NORMALIZED_DEVICE_COORDINATES, screen,
            Coordinates2d.TEXTURE_NORMALIZED, cameraUv,
        )
        if (frame.timestamp == 0L) return
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glUseProgram(cameraProgram)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, cameraTexture)
        val p = GLES20.glGetAttribLocation(cameraProgram, "p")
        val t = GLES20.glGetAttribLocation(cameraProgram, "t")
        screen.position(0)
        cameraUv.position(0)
        GLES20.glVertexAttribPointer(p, 2, GLES20.GL_FLOAT, false, 0, screen)
        GLES20.glVertexAttribPointer(t, 2, GLES20.GL_FLOAT, false, 0, cameraUv)
        GLES20.glEnableVertexAttribArray(p)
        GLES20.glEnableVertexAttribArray(t)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
    }

    private fun drawCats(origin: Pose, camera: Pose, viewProjection: FloatArray) {
        // Cats stand upright and turn to face the phone.
        val axis = camera.xAxis
        val length = hypot(axis[0], axis[2])
        if (length < 0.001f) return
        val rx = axis[0] / length * CAT_SIZE / 2
        val rz = axis[2] / length * CAT_SIZE / 2

        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glUseProgram(spriteProgram)
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(spriteProgram, "m"), 1, false, viewProjection, 0)
        val p = GLES20.glGetAttribLocation(spriteProgram, "p")
        val t = GLES20.glGetAttribLocation(spriteProgram, "t")
        GLES20.glEnableVertexAttribArray(p)
        GLES20.glEnableVertexAttribArray(t)

        val now = SystemClock.uptimeMillis()
        cats.forEachIndexed { index, cat ->
            if (cat.marker != markerName) return@forEachIndexed
            val texture = textures[cat.kind] ?: return@forEachIndexed
            val (x, y, z) = origin.transformPoint(floatArrayOf(cat.x, cat.y, cat.z))
            // Offset each cat's timing so they do not move in step.
            val time = now + index * 730L
            val sprite = when {
                time % 3300 < 160 -> 2 // blink
                time / 600 % 2 == 0L -> 0
                else -> 1
            }
            val left = sprite / FRAMES.toFloat()
            val right = (sprite + 1) / FRAMES.toFloat()
            quad.position(0)
            quad.put(
                floatArrayOf(
                    x - rx, y, z - rz, x + rx, y, z + rz,
                    x - rx, y + CAT_SIZE, z - rz, x + rx, y + CAT_SIZE, z + rz,
                ),
            ).position(0)
            quadUv.position(0)
            quadUv.put(floatArrayOf(left, 1f, right, 1f, left, 0f, right, 0f)).position(0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texture)
            GLES20.glVertexAttribPointer(p, 3, GLES20.GL_FLOAT, false, 0, quad)
            GLES20.glVertexAttribPointer(t, 2, GLES20.GL_FLOAT, false, 0, quadUv)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        }
    }

    private fun search(session: Session, camera: Pose) {
        val now = SystemClock.uptimeMillis()
        if (searchStart == 0L) searchStart = now
        val start = startPose ?: camera.also { startPose = it }
        // Sideways distance from where the search began, measured along the phone's x axis.
        val local = start.inverse().compose(camera)
        val percent = (abs(local.tx()) / ENOUGH_MOVEMENT * 100).toInt().coerceAtMost(100)
        moved = maxOf(moved, percent / 5 * 5)

        // PAUSED means ARCore has recognised the picture but not yet worked out where it is.
        val seen = session.getAllTrackables(AugmentedImage::class.java)
            .any { it.trackingState != TrackingState.STOPPED }
        if (seen && seenSince == 0L) seenSince = now
        when {
            seen && now - seenSince > STUCK_MS -> show(
                "I see it but can't place it. Step back, face it straight on, or use the printed marker",
                Stage.SEEN, moved,
            )
            seen -> show("I can see a marker! Keep moving slowly", Stage.SEEN, moved)
            now - searchStart > SLOW_SEARCH_MS -> show(
                "Still looking. Face it from the front, fill the frame and add light",
                Stage.SEARCHING, moved,
            )
            moved < 100 -> show(
                "Put the wreath or printed marker in the frame, then move left and right",
                Stage.SEARCHING, moved,
            )
            else -> show("Good movement. Now hold the marker in the frame", Stage.SEARCHING, moved)
        }
    }

    private fun show(text: String, stage: Stage, moved: Int = 0) {
        val guide = Guide(text, stage, moved)
        if (guide != lastGuide) {
            lastGuide = guide
            onGuide(guide)
        }
    }
}
