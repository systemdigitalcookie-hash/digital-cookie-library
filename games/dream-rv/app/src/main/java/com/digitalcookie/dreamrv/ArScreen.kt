package com.digitalcookie.dreamrv

import android.graphics.Bitmap
import android.opengl.GLES11Ext
import android.opengl.GLES30.*
import android.opengl.GLSurfaceView
import com.google.ar.core.Anchor
import com.google.ar.core.Config
import com.google.ar.core.Coordinates2d
import com.google.ar.core.Frame
import com.google.ar.core.Plane
import com.google.ar.core.Point
import com.google.ar.core.Pose
import com.google.ar.core.Session
import com.google.ar.core.Trackable
import com.google.ar.core.TrackingFailureReason
import com.google.ar.core.TrackingState
import java.util.concurrent.ConcurrentLinkedQueue
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/** What the screen shows around the RV. */
data class Scene(val stage: Stage, val message: String?, val status: Status?, val holding: Boolean)

enum class Stage { LOADING, SEARCHING, READY_TO_PARK, PLAYING }

/**
 * Draws the camera picture with the RV in it, once per screen refresh, and runs the game on the same thread.
 * With no [session] it shows the RV on a plain backdrop instead, so the game also works without the camera.
 */
class ArScreen(
    private val store: Store,
    private val audio: ArAudio,
    private val dp: Float,
    private val onScene: (Scene) -> Unit,
    private val onPictures: (Map<String, Bitmap>) -> Unit,
) : GLSurfaceView.Renderer {
    @Volatile var session: Session? = null
    /** The screen's turn, as Android counts it. */
    @Volatile var rotation = 0

    /** Work for the drawing thread. Touches wait here too, so they always meet a finished frame. */
    private val jobs = ConcurrentLinkedQueue<(Game, Hands) -> Unit>()
    fun run(job: (Game, Hands) -> Unit) { jobs.add(job) }

    private var game: Game? = null
    private lateinit var hands: Hands
    private lateinit var toon: Toon
    private lateinit var backdrop: Backdrop
    private var width = 1
    private var height = 1
    private var resized = true
    private var lastDraw = 0L
    private var shown: Scene? = null
    private var message: String? = null
    private var messageUntil = 0L

    private var anchor: Anchor? = null
    private var surface: Plane? = null
    private val steady = Steady()
    private var spot: Spot? = null
    private var pictureTime = 0L
    private var lastView: View3? = null
    private var lostSince = 0L
    private var candidate: Pair<Trackable, V3>? = null
    private var ghost: V3? = null
    private var facing = 0f
    private var bright = 1f
    private var tilt = 32f
    private var lastScale = 0f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        toon = Toon()
        backdrop = Backdrop()
        if (game == null) {
            val g = Game(store.loadRv(), Stand(scale = store.loadScale()))
            hands = Hands(g, dp).also { it.onTilt = { moved -> tilt = (tilt + moved * 90).coerceIn(6f, 75f) } }
            g.play = audio::play
            game = g
        }
        val pictures = HashMap<String, Bitmap>()
        Pictures.take(toon, Items.all) { item, pixels ->
            val full = Bitmap.createBitmap(Pictures.SIZE, Pictures.SIZE, Bitmap.Config.ARGB_8888)
            full.copyPixelsFromBuffer(pixels)
            val upright = android.graphics.Matrix().apply { postScale(0.5f, -0.5f) }
            pictures[item.id] = Bitmap.createBitmap(full, 0, 0, Pictures.SIZE, Pictures.SIZE, upright, true)
        }
        onPictures(pictures)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        this.width = width
        this.height = height
        resized = true
    }

    /** Forgets where the RV is parked, but not what is in it. */
    fun parkAgain() = run { game, hands ->
        hands.cancel()
        unpark()
        game.stand = game.stand.copy(x = 0f, z = 0f)
    }

    /** Leaves the RV where the middle of the screen points. */
    fun park() = run { game, _ ->
        val (trackable, at) = candidate ?: return@run
        // Anchored to the room and not to the surface: a surface's anchor moves each time ARCore redraws that surface,
        // which it does all the time while the phone moves. That made the RV shake.
        anchor = session?.createAnchor(Pose.makeTranslation(at.x, at.y, at.z)) ?: return@run
        surface = trackable as? Plane
        steady.reset()
        spot = null
        pictureTime = 0L
        facing = game.stand.turn
        audio.play(Sound.PARK, 1f)
        say("Tap the roof, doors, trunk or awning to open them")
    }

    /** Call when the session stops: its anchors can't be trusted afterwards. */
    fun unpark() {
        anchor?.detach()
        anchor = null
        surface = null
        lastView = null
        candidate = null
        ghost = null
    }

    private fun say(text: String) {
        message = text
        messageUntil = System.nanoTime() + 4_000_000_000
    }

    override fun onDrawFrame(gl: GL10?) {
        val game = game ?: return
        val now = System.nanoTime()
        val seconds = if (lastDraw == 0L) 0f else ((now - lastDraw) / 1e9f).coerceAtMost(0.1f)
        lastDraw = now

        glViewport(0, 0, width, height)
        glClearColor(0f, 0f, 0f, 1f)
        glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT)

        while (true) (jobs.poll() ?: break)(game, hands)
        game.step(seconds)

        val session = session
        val stage = if (session == null) drawOnBackdrop(game) else drawInRoom(game, session, seconds)

        game.hint?.let(::say)
        game.hint = null
        if (now > messageUntil) message = null
        val text = when (stage) {
            Stage.SEARCHING -> trouble
            Stage.READY_TO_PARK -> null
            else -> message ?: START.takeIf { game.status.empty && !game.holding }
        }
        val scene = Scene(stage, text, game.status, game.holding)
        if (scene != shown) { shown = scene; onScene(scene) }
        // The size is saved once it has stopped changing.
        if (!game.holding && game.stand.scale == lastScale) store.save(game.rv, game.stand.scale)
        lastScale = game.stand.scale
    }

    private fun drawOnBackdrop(game: Game): Stage {
        backdrop.drawPlain()
        // Any bigger and the RV would swallow the eye, which can't step back here.
        if (game.stand.scale > Stand.ROOM) game.stand = game.stand.copy(scale = Stand.ROOM)
        // Far enough back that the open RV fits, whichever way the screen is the smaller.
        val aspect = width / height.toFloat()
        val far = maxOf(0.30f / aspect, 0.42f) / 0.364f
        val middle = V3(0f, 0.08f, 0f)
        val eye = middle + V3(0f, sin(rad(tilt)), cos(rad(tilt))) * far
        val view = View3(Mat.lookAt(eye, middle), Mat.perspective(40f, aspect, 0.02f, 60f), game.stand.matrix(), width, height)
        facing = -28f
        bright = 1f
        play(game, view)
        return Stage.PLAYING
    }

    private var trouble: String? = null

    private fun drawInRoom(game: Game, session: Session, seconds: Float): Stage {
        if (resized) {
            session.setDisplayGeometry(rotation, width, height)
            resized = false
        }
        session.setCameraTextureName(backdrop.cameraTexture)
        val frame = session.update()
        backdrop.drawCamera(frame)

        val camera = frame.camera
        if (camera.trackingState != TrackingState.TRACKING) {
            hands.eye = null
            candidate = null
            // A short loss, as when the phone moves fast, is bridged with the last view, so the RV doesn't blink.
            val now = System.nanoTime()
            if (lostSince == 0L) lostSince = now
            val last = lastView
            if (last != null && now - lostSince < 600_000_000) { draw(game, last); return Stage.PLAYING }
            trouble = when (camera.trackingFailureReason) {
                TrackingFailureReason.INSUFFICIENT_LIGHT -> "It's too dark to see the room. Turn on a light"
                TrackingFailureReason.EXCESSIVE_MOTION -> "Move the phone more slowly"
                TrackingFailureReason.INSUFFICIENT_FEATURES -> "Point at something with more detail than a plain wall"
                else -> "Move the phone slowly from side to side"
            }
            return Stage.SEARCHING
        }
        lostSince = 0L
        val light = frame.lightEstimate
        if (light.state == com.google.ar.core.LightEstimate.State.VALID)
            bright += ((light.pixelIntensity / 0.45f).pow(0.35f).coerceIn(0.72f, 1.04f) - bright) * minOf(1f, seconds * 2)

        val view = FloatArray(16).also { camera.getViewMatrix(it, 0) }
        val projection = FloatArray(16).also { camera.getProjectionMatrix(it, 0, 0.03f, 60f) }
        val parked = anchor
        if (parked != null) {
            if (parked.trackingState == TrackingState.STOPPED) { unpark(); trouble = "I lost the spot. Let's park again"; return Stage.SEARCHING }
            if (frame.timestamp != pictureTime || spot == null) {
                val passed = if (pictureTime == 0L) 0f else ((frame.timestamp - pictureTime) / 1e9f).coerceIn(0f, 0.2f)
                pictureTime = frame.timestamp
                spot = steady.follow(parked.pose.run { Spot(V3(tx(), ty(), tz()), turnOf(zAxis)) }, height(), view, passed)
            }
            val eye = View3(view, projection, Mat.mul(spot!!.matrix(), game.stand.matrix()), width, height)
            lastView = eye
            play(game, eye)
            return Stage.PLAYING
        }

        // Not parked yet: the RV follows the spot in the middle of the screen.
        hands.eye = null
        candidate = surfaceAt(frame)
        val goal = candidate?.second
        if (goal == null) {
            ghost = null
            trouble = "Point at a table or the floor, and move slowly"
            return Stage.SEARCHING
        }
        val before = ghost ?: goal
        val at = before + (goal - before) * minOf(1f, seconds * 10)
        ghost = at
        val eye = camera.pose
        val towards = Math.toDegrees(atan2(eye.tx() - at.x, eye.tz() - at.z).toDouble()).toFloat()
        game.stand = game.stand.copy(turn = towards - 28f, x = 0f, z = 0f)
        facing = game.stand.turn
        draw(game, View3(view, projection, Mat.mul(Mat.move(at.x, at.y, at.z), game.stand.matrix()), width, height))
        return Stage.READY_TO_PARK
    }

    /** How high the surface under the RV is now, following ARCore when it joins two surfaces into one. */
    private fun height(): Float? {
        while (true) surface = surface?.subsumedBy ?: break
        return surface?.takeIf { it.trackingState == TrackingState.TRACKING }?.centerPose?.ty()
    }

    private fun turnOf(z: FloatArray) = Math.toDegrees(atan2(z[0], z[2]).toDouble()).toFloat()

    private fun play(game: Game, view: View3) {
        hands.eye = view
        hands.follow()
        draw(game, view)
    }

    private fun draw(game: Game, view: View3) {
        // The sun stays put in the room while the RV turns.
        val sun = Mat.dir(Mat.rotY(facing - game.stand.turn), V3(0.38f, 1f, 0.55f))
        toon.draw(game.draws(), view, sun, game.rv.paint.toIntArray(), bright)
    }

    /** The table or floor in the middle of the screen: a mapped surface if there is one, else a point that looks flat. */
    private fun surfaceAt(frame: Frame): Pair<Trackable, V3>? {
        val hits = frame.hitTest(width / 2f, height * 0.5f)
        val hit = hits.firstOrNull { (it.trackable as? Plane)?.run { type == Plane.Type.HORIZONTAL_UPWARD_FACING && isPoseInPolygon(it.hitPose) } == true }
            ?: hits.firstOrNull { (it.trackable as? Plane)?.run { type == Plane.Type.HORIZONTAL_UPWARD_FACING && isPoseInExtents(it.hitPose) } == true }
            ?: hits.firstOrNull { (it.trackable as? Point)?.orientationMode == Point.OrientationMode.ESTIMATED_SURFACE_NORMAL && it.hitPose.yAxis[1] > 0.9f }
            ?: return null
        return hit.trackable to hit.hitPose.run { V3(tx(), ty(), tz()) }
    }

    companion object {
        private const val START = "Drag things from below into your RV"

        fun configure(session: Session) = session.configure(
            Config(session).apply {
                planeFindingMode = Config.PlaneFindingMode.HORIZONTAL
                lightEstimationMode = Config.LightEstimationMode.AMBIENT_INTENSITY
                focusMode = Config.FocusMode.AUTO
                updateMode = Config.UpdateMode.LATEST_CAMERA_IMAGE
            },
        )
    }
}

/** What is behind the RV: the camera picture, or a plain sky and floor. */
private class Backdrop {
    val cameraTexture = IntArray(1).also { glGenTextures(1, it, 0) }[0]
    private val camera = Toon.program(
        """#version 300 es
        layout(location = 0) in vec2 p; layout(location = 1) in vec2 t; out vec2 v;
        void main() { gl_Position = vec4(p, 0.0, 1.0); v = t; }""",
        """#version 300 es
        #extension GL_OES_EGL_image_external_essl3 : require
        precision mediump float; uniform samplerExternalOES s; in vec2 v; out vec4 c;
        void main() { c = vec4(texture(s, v).rgb, 1.0); }""",
    )
    private val plain = Toon.program(
        """#version 300 es
        layout(location = 0) in vec2 p; out float v;
        void main() { gl_Position = vec4(p, 0.0, 1.0); v = p.y; }""",
        """#version 300 es
        precision mediump float; in float v; out vec4 c;
        void main() {
            vec3 sky = mix(vec3(1.0, 0.93, 0.82), vec3(0.62, 0.85, 0.95), smoothstep(0.35, 1.0, v));
            vec3 ground = mix(vec3(0.62, 0.79, 0.55), vec3(0.74, 0.87, 0.62), smoothstep(-1.0, 0.35, v));
            c = vec4(mix(ground, sky, step(0.35, v)), 1.0);
        }""",
    )
    private val corners = Toon.direct(32).asFloatBuffer().apply { put(floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)).position(0) }
    private val uv = Toon.direct(32).asFloatBuffer()

    init {
        val oes = GLES11Ext.GL_TEXTURE_EXTERNAL_OES
        glBindTexture(oes, cameraTexture)
        glTexParameteri(oes, GL_TEXTURE_MIN_FILTER, GL_LINEAR)
        glTexParameteri(oes, GL_TEXTURE_MAG_FILTER, GL_LINEAR)
        glTexParameteri(oes, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE)
        glTexParameteri(oes, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE)
    }

    fun drawCamera(frame: Frame) {
        if (frame.timestamp == 0L) return
        corners.position(0); uv.position(0)
        frame.transformCoordinates2d(Coordinates2d.OPENGL_NORMALIZED_DEVICE_COORDINATES, corners, Coordinates2d.TEXTURE_NORMALIZED, uv)
        glUseProgram(camera)
        glActiveTexture(GL_TEXTURE0)
        glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, cameraTexture)
        cover()
    }

    fun drawPlain() { glUseProgram(plain); cover() }

    private fun cover() {
        glDisable(GL_DEPTH_TEST)
        glDisable(GL_CULL_FACE)
        glBindVertexArray(0)
        glBindBuffer(GL_ARRAY_BUFFER, 0)
        corners.position(0); uv.position(0)
        glEnableVertexAttribArray(0); glEnableVertexAttribArray(1)
        glVertexAttribPointer(0, 2, GL_FLOAT, false, 0, corners)
        glVertexAttribPointer(1, 2, GL_FLOAT, false, 0, uv)
        glDrawArrays(GL_TRIANGLE_STRIP, 0, 4)
        glDisableVertexAttribArray(0); glDisableVertexAttribArray(1)
    }
}
