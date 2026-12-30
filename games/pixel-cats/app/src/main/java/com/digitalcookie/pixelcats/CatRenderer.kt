package com.digitalcookie.pixelcats

import android.content.Context
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.os.SystemClock
import com.google.ar.core.Anchor
import com.google.ar.core.AugmentedImage
import com.google.ar.core.Coordinates2d
import com.google.ar.core.Frame
import com.google.ar.core.Plane
import com.google.ar.core.Point
import com.google.ar.core.Pose
import com.google.ar.core.Session
import com.google.ar.core.TrackingFailureReason
import com.google.ar.core.TrackingState
import com.google.ar.core.exceptions.ImageInsufficientQualityException
import com.google.ar.core.exceptions.NotYetAvailableException
import java.time.LocalDate
import java.util.IdentityHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

val CAT_KINDS = listOf("mochi", "mikan", "yoru", "sakura")

private const val ENOUGH_MOVEMENT = 0.3f // metres
private const val PICK_UP_RANGE = 0.45f // how close the phone must come to a plant, in metres
private const val LET_GO_RANGE = 0.75f // further than this and it is no longer the target
private const val SLOW_SEARCH_MS = 15_000L
private const val STUCK_MS = 10_000L

/** Draws the camera and the cats. Everything here runs on the GL thread. */
class CatRenderer(
    private val context: Context,
    private val store: CatStore,
    private val markers: Markers,
    private val onGuide: (Guide) -> Unit,
    private val onWallet: (coins: Int, skippedDays: Int) -> Unit,
) : GLSurfaceView.Renderer {
    @Volatile var session: Session? = null
    @Volatile var selectedKind = CAT_KINDS.first()
    @Volatile var selectedCrop: Crop? = Crop.RADISH // null while placing cats
    private val gardenStore = GardenStore(context)
    private val can = WateringCan()
    private var held: Plant? = null // the plant the phone is close to
    private val garden = gardenStore.load()
    private lateinit var plantModels: PlantModels
    val taps = ConcurrentLinkedQueue<Pair<Float, Float>>()
    @Volatile var useRing = false // the button: act on whatever the ring is over
    @Volatile var capturing = false // the player is lining up a new marker
    @Volatile var captureAim: FloatArray? = null // set when they press Capture
    private var notice = ""
    private var noticeUntil = 0L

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
    private lateinit var voxels: VoxelCats
    private val wanders = IdentityHashMap<Cat, Wander>()
    private var lastDraw = 0L

    private val screen = floatBuffer(8).apply {
        put(floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)).position(0)
    }
    private val cameraUv = floatBuffer(8)

    fun skipDay() {
        garden.skippedDays++
        saveGarden()
        tell("A new day. Watered plants have grown")
    }

    fun clearGarden() {
        garden.plants.clear()
        saveGarden()
    }

    private fun today() = garden.today(LocalDate.now().toEpochDay())

    private fun saveGarden() {
        gardenStore.save(garden)
        onWallet(garden.coins, garden.skippedDays)
    }

    fun undo() {
        val last = cats.indexOfLast { it.marker == markerName }
        if (last >= 0) cats.removeAt(last)
        store.save(cats)
    }

    fun clear() {
        cats.clear()
        store.save(cats)
    }

    /** Goes back to the built-in wreath and printed marker. */
    fun resetMarker() {
        markers.reset()
        useNewMarkers()
    }

    private fun useNewMarkers() {
        val session = session ?: return
        val config = session.config
        config.augmentedImageDatabase = markers.database(session)
        session.configure(config)
        forgetMarker()
        markerName = ""
        markerImage = ""
    }

    private fun takeMarker(session: Session, frame: Frame, aim: FloatArray) {
        try {
            val captured = capture(frame, aim)
            when {
                captured == null -> tell("I can't tell how far it is yet. Move side to side, then Capture again")
                captured.width !in 0.05f..2f -> tell("Stand between 20 cm and 1 m away, then Capture again")
                else -> {
                    markers.saveCustom(session, captured.picture, captured.width)
                    cats.removeAll { it.marker == "custom" } // they belonged to the old photo
                    store.save(cats)
                    garden.plants.removeAll { it.marker == "custom" }
                    saveGarden()
                    capturing = false
                    useNewMarkers()
                    tell("New marker saved, about ${(captured.width * 100).toInt()} cm wide")
                }
            }
        } catch (e: NotYetAvailableException) {
            captureAim = aim // try the next frame
            return
        } catch (e: ImageInsufficientQualityException) {
            tell("Too plain to recognise. Pick something with more detail")
        }
        captureAim = null
    }

    private fun tell(text: String) {
        notice = text
        noticeUntil = SystemClock.uptimeMillis() + 4000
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
        voxels = VoxelCats(context)
        plantModels = PlantModels(context)
        onWallet(garden.coins, garden.skippedDays)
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
            if (capturing) {
                taps.clear()
                // Take the request first, so a press is handled only once.
                captureAim?.let { captureAim = null; takeMarker(session, frame, it) }
                if (capturing) {
                    val help = "Fill the frame with your new marker, then press Capture"
                    show(if (SystemClock.uptimeMillis() < noticeUntil) notice else help, Stage.CAPTURE)
                }
                // Skip the rest: this frame may still report the old marker.
                return
            }
            updateMarker(session, frame)

            val origin = marker
            if (origin == null) {
                ignoreTaps()
                search(session, camera.displayOrientedPose)
                return
            }
            if (origin.trackingState != TrackingState.TRACKING) {
                ignoreTaps()
                show("Lost my place. Look at the marker again", Stage.SEARCHING)
                return
            }
            val view = FloatArray(16)
            val projection = FloatArray(16)
            val viewProjection = FloatArray(16)
            camera.getViewMatrix(view, 0)
            camera.getProjectionMatrix(projection, 0, 0.05f, 50f)
            Matrix.multiplyMM(viewProjection, 0, projection, 0, view, 0)
            if (useRing) {
                useRing = false
                taps.add(width / 2f to height / 2f)
            }
            handleTaps(frame, viewProjection)
            useCan(camera.displayOrientedPose, origin.pose, viewProjection)
            val target = surfaceAt(frame, width / 2f, height / 2f)

            val thirsty = garden.plants.count { it.marker == markerName && it.needsWater(today()) }
            val near = held
            val message = when {
                near != null && near.isRipe(today()) -> "Ripe! Lift your phone to harvest"
                near != null && can.poured > 0 -> "Pouring..."
                near != null && near.needsWater(today()) -> "Tilt your phone sideways to pour"
                SystemClock.uptimeMillis() < missedTapUntil || target == null ->
                    "Looking for the floor. Point down and move the phone around slowly"
                thirsty > 0 -> "$thirsty plant(s) need water. Tap one"
                selectedCrop != null -> "Aim the ring, then press the button to plant"
                else -> "Aim the ring, then press the button to place a cat"
            }
            show(message, Stage.FOUND, (can.poured * 20).toInt() * 5)
            drawGarden(origin.pose, viewProjection)
            drawCats(origin.pose, viewProjection)
            if (can.poured > 0) drawWater(origin.pose, viewProjection)
            if (target != null) drawRing(target.first, viewProjection)
        } catch (e: Exception) {
            android.util.Log.e("PixelCats", "Frame failed", e)
        }
    }

    private fun ignoreTaps() {
        held = null
        if (taps.isNotEmpty() || useRing) tell("Find the marker first, then tap")
        taps.clear()
        useRing = false
    }

    private fun updateMarker(session: Session, frame: Frame) {
        for (image in frame.getUpdatedTrackables(AugmentedImage::class.java)) {
            if (image.trackingState != TrackingState.TRACKING) continue
            if ((image.name == "custom") != markers.isCustom) continue // left over from before a switch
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

    private fun handleTaps(frame: Frame, viewProjection: FloatArray) {
        while (true) {
            val (x, y) = taps.poll() ?: return
            val origin = marker ?: continue
            // Tapping a plant tends it, whatever is selected.
            val plant = plantAt(x, y, origin.pose, viewProjection)
            if (plant >= 0) {
                tell(garden.tend(plant, today()))
                saveGarden()
                continue
            }
            val surface = surfaceAt(frame, x, y)
            if (surface == null) {
                missedTapUntil = SystemClock.uptimeMillis() + 2500
                continue
            }
            val (place, plane) = surface
            val local = origin.pose.inverse().compose(place)
            val crop = selectedCrop
            if (crop != null) {
                tell(garden.plant(markerName, crop, local.tx(), local.ty(), local.tz()))
                saveGarden()
                continue
            }
            val radius = if (plane == null) 0.06f else roamRadius(plane, place)
            cats.add(Cat(markerName, selectedKind, local.tx(), local.ty(), local.tz(), radius))
            store.save(cats)
        }
    }

    /** The index of the plant drawn closest to the tap, or -1 if none is near enough. */
    private fun plantAt(
        x: Float,
        y: Float,
        origin: Pose,
        viewProjection: FloatArray,
        reach: Float = 64 * context.resources.displayMetrics.density,
    ): Int {
        var best = -1
        var bestDistance = reach
        val clip = FloatArray(4)
        garden.plants.forEachIndexed { index, plant ->
            if (plant.marker != markerName) return@forEachIndexed
            val p = origin.transformPoint(floatArrayOf(plant.x, plant.y, plant.z))
            Matrix.multiplyMV(clip, 0, viewProjection, 0, floatArrayOf(p[0], p[1] + 0.05f, p[2], 1f), 0)
            if (clip[3] <= 0) return@forEachIndexed // behind the camera
            val distance = hypot((clip[0] / clip[3] + 1) / 2 * width - x, (1 - clip[1] / clip[3]) / 2 * height - y)
            if (distance < bestDistance) {
                best = index
                bestDistance = distance
            }
        }
        return best
    }

    private fun drawGarden(origin: Pose, viewProjection: FloatArray) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        val day = today()
        val bob = sin(SystemClock.uptimeMillis() / 250f)
        for (plant in garden.plants) {
            if (plant.marker != markerName) continue
            val position = origin.transformPoint(floatArrayOf(plant.x, plant.y, plant.z))
            var blocks = plantModels.boxes(plant.crop, plant.stage(day))
            // Watered soil looks darker.
            if (plant.wateredDay == day) {
                blocks = blocks.map { if (it.colour == "soil") Block(it.x, it.y, it.z, it.w, it.h, it.d, "wet") else it }
            }
            voxels.draw(blocks, position, viewProjection)
            // A bobbing marker: blue means thirsty, yellow means ready to harvest.
            val colour = if (plant.isRipe(day)) "yellow" else if (plant.needsWater(day)) "water" else continue
            val top = blocks.maxOf { it.y + it.h } + 4 + bob
            voxels.draw(
                listOf(Block(-1.2f, top, -1.2f, 2.4f, 2.4f, 2.4f, colour), Block(-0.5f, top + 2.4f, -0.5f, 1f, 1.2f, 1f, colour)),
                position, viewProjection,
            )
        }
    }

    /** The floor or table under a screen point, and its plane if one has been mapped there. */
    private fun surfaceAt(frame: Frame, x: Float, y: Float): Pair<Pose, Plane?>? {
        val hits = frame.hitTest(x, y)
        fun upward(plane: Plane) = plane.type == Plane.Type.HORIZONTAL_UPWARD_FACING
        // Best: inside a mapped surface. Next: just past its edge. Last: a point that looks flat.
        for (hit in hits) {
            val plane = hit.trackable as? Plane ?: continue
            if (upward(plane) && plane.isPoseInPolygon(hit.hitPose)) return hit.hitPose to plane
        }
        for (hit in hits) {
            val plane = hit.trackable as? Plane ?: continue
            if (upward(plane) && plane.isPoseInExtents(hit.hitPose)) return hit.hitPose to null
        }
        for (hit in hits) {
            val point = hit.trackable as? Point ?: continue
            if (point.orientationMode == Point.OrientationMode.ESTIMATED_SURFACE_NORMAL &&
                hit.hitPose.yAxis[1] > 0.85f // facing up
            ) {
                return hit.hitPose to null
            }
        }
        return null
    }

    /** Picks the plant the phone is close to and looking at, then pours or harvests. */
    private fun useCan(phone: Pose, origin: Pose, viewProjection: FloatArray) {
        fun positionOf(plant: Plant) = origin.transformPoint(floatArrayOf(plant.x, plant.y, plant.z))
        fun distanceTo(plant: Plant): Float {
            val p = positionOf(plant)
            return hypot(hypot(p[0] - phone.tx(), p[1] - phone.ty()), p[2] - phone.tz())
        }
        // Keep hold of the same plant while the phone tilts or lifts.
        var target = held?.takeIf { it in garden.plants && it.marker == markerName && distanceTo(it) < LET_GO_RANGE }
        if (target == null) {
            val index = plantAt(width / 2f, height / 2f, origin, viewProjection, width / 2f)
            target = garden.plants.getOrNull(index)?.takeIf { distanceTo(it) < PICK_UP_RANGE }
        }
        held = target

        val day = today()
        val tilt = Math.toDegrees(asin(phone.xAxis[1].coerceIn(-1f, 1f).toDouble())).toFloat()
        val above = if (target == null) 0f else phone.ty() - positionOf(target)[1]
        val action = can.update(
            target, target?.isRipe(day) == true, target?.needsWater(day) == true,
            tilt, above, SystemClock.uptimeMillis(),
        )
        if (action != null && target != null) {
            tell(garden.tend(garden.plants.indexOf(target), day))
            saveGarden()
            held = null // tending changes the plant
        }
    }

    /** Drops falling onto the plant while pouring. */
    private fun drawWater(origin: Pose, viewProjection: FloatArray) {
        val plant = held ?: return
        val now = SystemClock.uptimeMillis()
        val drops = List(6) {
            val fall = (now + it * 90) % 540 / 540f
            Block((it % 3 - 1) * 1.8f - 0.4f, 20 - 18 * fall, (it / 3) * 2f - 1.4f, 0.8f, 1.6f, 0.8f, "water")
        }
        voxels.draw(drops, origin.transformPoint(floatArrayOf(plant.x, plant.y, plant.z)), viewProjection)
    }

    private fun drawRing(at: Pose, viewProjection: FloatArray) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        val blocks = List(12) {
            val angle = it * Math.PI.toFloat() / 6
            Block(cos(angle) * 5 - 0.7f, 0.2f, sin(angle) * 5 - 0.7f, 1.4f, 0.3f, 1.4f, "white")
        }
        voxels.draw(blocks, at.translation, viewProjection)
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

    /** The widest circle around [home] that stays on the surface, so cats do not walk off a table. */
    private fun roamRadius(plane: Plane, home: Pose): Float =
        floatArrayOf(0.4f, 0.3f, 0.2f, 0.12f, 0.06f).firstOrNull { radius ->
            (0 until 8).all {
                val angle = it * Math.PI.toFloat() / 4
                val x = home.tx() + cos(angle) * radius
                val z = home.tz() + sin(angle) * radius
                plane.isPoseInPolygon(Pose.makeTranslation(x, home.ty(), z))
            }
        } ?: 0f

    private fun drawCats(origin: Pose, viewProjection: FloatArray) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        val now = SystemClock.uptimeMillis()
        val seconds = ((now - lastDraw) / 1000f).coerceIn(0f, 0.1f)
        lastDraw = now
        cats.forEachIndexed { index, cat ->
            if (cat.marker != markerName) return@forEachIndexed
            val wander = wanders.getOrPut(cat) { Wander() }
            wander.update(seconds, cat.radius)
            val position = origin.transformPoint(floatArrayOf(cat.x, cat.y, cat.z))
            position[0] += wander.x
            position[2] += wander.z
            // Offset each cat's timing so they do not move in step.
            voxels.draw(cat.kind, position, wander, now + index * 730L, viewProjection)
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
                "Put your marker in the frame, then move left and right",
                Stage.SEARCHING, moved,
            )
            else -> show("Good movement. Now hold the marker in the frame", Stage.SEARCHING, moved)
        }
    }

    private fun show(text: String, stage: Stage, moved: Int = 0) {
        val saved = stage != Stage.CAPTURE && SystemClock.uptimeMillis() < noticeUntil
        val guide = Guide(if (saved) notice else text, stage, moved)
        if (guide != lastGuide) {
            lastGuide = guide
            onGuide(guide)
        }
    }
}
