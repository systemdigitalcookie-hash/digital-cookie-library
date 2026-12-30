package com.digitalcookie.pixelcats

import android.content.Context
import android.opengl.GLES20
import android.opengl.Matrix
import org.json.JSONArray
import kotlin.math.sin

private const val UNIT = 0.01f // one cat pixel is 1 cm

private class Box(val from: FloatArray, val size: FloatArray, val colour: String, val part: String)

private fun rgb(r: Int, g: Int, b: Int) = floatArrayOf(r / 255f, g / 255f, b / 255f, 1f)

// Must match the colours in art/make_art.py.
private val SHARED = mapOf(
    "ink" to rgb(58, 36, 58), "white" to rgb(255, 255, 255), "pink" to rgb(255, 143, 171),
    "soil" to rgb(160, 115, 78), "wet" to rgb(92, 62, 48), "seed" to rgb(105, 70, 45),
    "stem" to rgb(80, 150, 70), "leaf" to rgb(100, 190, 90), "red" to rgb(232, 76, 100),
    "orange" to rgb(255, 145, 55), "yellow" to rgb(255, 208, 60), "water" to rgb(70, 170, 255),
)
private val COATS = mapOf(
    "mochi" to mapOf("fur" to rgb(255, 250, 240), "patch" to rgb(255, 214, 170), "iris" to rgb(86, 160, 255)),
    "mikan" to mapOf("fur" to rgb(255, 172, 82), "patch" to rgb(226, 122, 48), "iris" to rgb(70, 190, 120)),
    "yoru" to mapOf("fur" to rgb(88, 80, 122), "patch" to rgb(120, 110, 165), "iris" to rgb(255, 205, 60)),
    "sakura" to mapOf("fur" to rgb(255, 188, 208), "patch" to rgb(255, 150, 186), "iris" to rgb(150, 100, 230)),
)

/** Draws the 3D cats from the boxes in cat.json. Create and use on the GL thread. */
class VoxelCats(context: Context) {
    private val boxes: List<Box>
    private val program = program(
        "uniform mat4 m; attribute vec3 p; attribute float s; varying float v;" +
            "void main(){ gl_Position = m * vec4(p, 1.0); v = s; }",
        "precision mediump float; uniform vec4 c; varying float v;" +
            "void main(){ gl_FragColor = vec4(c.rgb * v, c.a); }",
    )
    private val cube = floatBuffer(36 * 4) // x, y, z, shade
    private val model = FloatArray(16)
    private val mvp = FloatArray(16)

    init {
        val json = JSONArray(context.assets.open("cat.json").bufferedReader().use { it.readText() })
        boxes = List(json.length()) {
            val b = json.getJSONArray(it)
            val from = FloatArray(3) { i -> b.getDouble(i).toFloat() }
            val size = FloatArray(3) { i -> b.getDouble(i + 3).toFloat() - from[i] }
            Box(from, size, b.getString(6), b.getString(7))
        }
        // Each face of a unit cube, with its own brightness so the shape reads in 3D.
        fun face(shade: Float, vararg corners: Int) {
            for (i in intArrayOf(0, 1, 2, 0, 2, 3)) {
                val c = corners[i]
                cube.put((c shr 2 and 1).toFloat()).put((c shr 1 and 1).toFloat()).put((c and 1).toFloat())
                cube.put(shade)
            }
        }
        // Corner numbers are bits: x, y, z.
        face(0.78f, 0, 1, 3, 2)
        face(0.86f, 4, 6, 7, 5)
        face(0.6f, 0, 4, 5, 1)
        face(1f, 2, 3, 7, 6)
        face(0.7f, 0, 2, 6, 4)
        face(0.94f, 1, 5, 7, 3)
    }

    /** Draws still blocks, such as plants. */
    fun draw(blocks: List<Block>, position: FloatArray, viewProjection: FloatArray) {
        GLES20.glUseProgram(program)
        val p = GLES20.glGetAttribLocation(program, "p")
        val s = GLES20.glGetAttribLocation(program, "s")
        val m = GLES20.glGetUniformLocation(program, "m")
        val c = GLES20.glGetUniformLocation(program, "c")
        cube.position(0)
        GLES20.glVertexAttribPointer(p, 3, GLES20.GL_FLOAT, false, 16, cube)
        cube.position(3)
        GLES20.glVertexAttribPointer(s, 1, GLES20.GL_FLOAT, false, 16, cube)
        GLES20.glEnableVertexAttribArray(p)
        GLES20.glEnableVertexAttribArray(s)
        for (block in blocks) {
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(model, 0, position[0], position[1], position[2])
            Matrix.scaleM(model, 0, UNIT, UNIT, UNIT)
            Matrix.translateM(model, 0, block.x, block.y, block.z)
            Matrix.scaleM(model, 0, block.w, block.h, block.d)
            Matrix.multiplyMM(mvp, 0, viewProjection, 0, model, 0)
            GLES20.glUniformMatrix4fv(m, 1, false, mvp, 0)
            GLES20.glUniform4fv(c, 1, SHARED.getValue(block.colour), 0)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 36)
        }
        GLES20.glDisableVertexAttribArray(s)
    }

    fun draw(kind: String, position: FloatArray, wander: Wander, time: Long, viewProjection: FloatArray) {
        val coat = COATS[kind] ?: return
        GLES20.glUseProgram(program)
        val p = GLES20.glGetAttribLocation(program, "p")
        val s = GLES20.glGetAttribLocation(program, "s")
        val m = GLES20.glGetUniformLocation(program, "m")
        val c = GLES20.glGetUniformLocation(program, "c")
        cube.position(0)
        GLES20.glVertexAttribPointer(p, 3, GLES20.GL_FLOAT, false, 16, cube)
        cube.position(3)
        GLES20.glVertexAttribPointer(s, 1, GLES20.GL_FLOAT, false, 16, cube)
        GLES20.glEnableVertexAttribArray(p)
        GLES20.glEnableVertexAttribArray(s)

        fun emit(colour: FloatArray) {
            Matrix.multiplyMM(mvp, 0, viewProjection, 0, model, 0)
            GLES20.glUniformMatrix4fv(m, 1, false, mvp, 0)
            GLES20.glUniform4fv(c, 1, colour, 0)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 36)
        }

        fun place() {
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(model, 0, position[0], position[1], position[2])
            Matrix.rotateM(model, 0, Math.toDegrees(wander.heading.toDouble()).toFloat(), 0f, 1f, 0f)
            Matrix.scaleM(model, 0, UNIT, UNIT, UNIT)
        }

        // A soft shadow keeps the cat from looking like it floats.
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        place()
        Matrix.translateM(model, 0, -6f, 0f, -8f)
        Matrix.scaleM(model, 0, 12f, 0.1f, 16f)
        emit(floatArrayOf(0f, 0f, 0f, 0.25f))
        GLES20.glDisable(GLES20.GL_BLEND)

        val blinking = time % 3300 < 160
        val swing = if (wander.walking) sin(time / 1000f * 11f) * 28f else 0f
        val sway = sin(time / 1000f * 2.5f) * 14f
        for (box in boxes) {
            if (box.part == "lids" && !blinking || box.part == "eyes" && blinking) continue
            place()
            when (box.part) {
                // Legs swing from the hip, diagonal pairs together.
                "leg_a", "leg_b" -> {
                    val hip = box.from[2] + box.size[2] / 2
                    Matrix.translateM(model, 0, 0f, 4f, hip)
                    Matrix.rotateM(model, 0, if (box.part == "leg_a") swing else -swing, 1f, 0f, 0f)
                    Matrix.translateM(model, 0, 0f, -4f, -hip)
                }
                "tail" -> {
                    Matrix.translateM(model, 0, 0f, 0f, -7f)
                    Matrix.rotateM(model, 0, sway, 0f, 1f, 0f)
                    Matrix.translateM(model, 0, 0f, 0f, 7f)
                }
            }
            Matrix.translateM(model, 0, box.from[0], box.from[1], box.from[2])
            Matrix.scaleM(model, 0, box.size[0], box.size[1], box.size[2])
            emit(coat[box.colour] ?: SHARED.getValue(box.colour))
        }
        GLES20.glDisableVertexAttribArray(s)
    }
}
