package com.digitalcookie.dreamrv

import android.opengl.GLES30.*
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** One thing to draw: a model, where it sits in the RV's own space, a tint (red, green, blue, strength), and what a tap on it means. */
class Draw(val mesh: Mesh, val local: FloatArray, val tint: FloatArray = NO_TINT, val tag: Tag? = null) {
    companion object {
        val NO_TINT = floatArrayOf(0f, 0f, 0f, 0f)
        val PICKED = floatArrayOf(1f, 0.75f, 0.15f, 0.35f)
        val BLOCKED = floatArrayOf(1f, 0.15f, 0.15f, 0.6f)
    }
}

/** Where the eye is and what it looks through. [scene] places the RV's space in the world. */
class View3(val view: FloatArray, val projection: FloatArray, val scene: FloatArray, val width: Int, val height: Int) {
    /** What the point (x, y) on the screen looks at, in the RV's own space. */
    fun ray(x: Float, y: Float): Ray {
        val right = 2 * x / width - 1; val up = 1 - 2 * y / height
        val dir = V3((right + projection[8]) / projection[0], (up + projection[9]) / projection[5], -1f)
        val back = Mat.mul(Mat.inverse(scene), Mat.inverse(view))
        return Ray(Mat.point(back, V3(0f, 0f, 0f)), Mat.dir(back, dir).unit())
    }
}

/**
 * Anime look: flat colours in two tones with a hard edge, hard shadows, and ink lines.
 * An ink line is the model drawn again, slightly swollen and inside out, in a darker colour.
 */
class Toon {
    private class Buffers(val array: Int, val count: Int)

    private val fill = program(VERTEX, FILL)
    private val ink = program(VERTEX, INK)
    private val ground = program(GROUND_VERTEX, GROUND)
    private val uploaded = HashMap<Mesh, Buffers>()
    private val shadowTexture = IntArray(1)
    private val shadowTarget = IntArray(1)
    private val noArray = IntArray(1)

    init {
        glGenVertexArrays(1, noArray, 0)
        glGenTextures(1, shadowTexture, 0)
        glBindTexture(GL_TEXTURE_2D, shadowTexture[0])
        glTexImage2D(GL_TEXTURE_2D, 0, GL_DEPTH_COMPONENT24, SHADOW, SHADOW, 0, GL_DEPTH_COMPONENT, GL_UNSIGNED_INT, null)
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR)
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR)
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE)
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE)
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_COMPARE_MODE, GL_COMPARE_REF_TO_TEXTURE)
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_COMPARE_FUNC, GL_LEQUAL)
        glGenFramebuffers(1, shadowTarget, 0)
        glBindFramebuffer(GL_FRAMEBUFFER, shadowTarget[0])
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_TEXTURE_2D, shadowTexture[0], 0)
        glDrawBuffers(1, intArrayOf(GL_NONE), 0)
        check(glCheckFramebufferStatus(GL_FRAMEBUFFER) == GL_FRAMEBUFFER_COMPLETE) { "No shadow buffer" }
        glBindFramebuffer(GL_FRAMEBUFFER, 0)
    }

    /**
     * Draws the RV's world on top of what is already on screen.
     * [sun] points to the light in the RV's space, [paint] holds one colour per [Slot], [bright] follows the room,
     * [lines] makes the ink thicker than normal.
     */
    fun draw(things: List<Draw>, eye: View3, sun: V3, paint: IntArray, bright: Float = 1f, shadows: Boolean = true, lines: Float = 1f) {
        val colours = FloatArray(Slot.entries.size * 3) { i ->
            val c = if (i < 3) 0xffffff else paint[i / 3 - 1]
            (c shr (16 - 8 * (i % 3)) and 255) / 255f
        }
        val light = Mat.mul(Mat.ortho(REACH, 0.1f, 4 * REACH), Mat.lookAt(sun.unit() * (2 * REACH) + V3(0f, 0.8f, 0f), V3(0f, 0.8f, 0f)))
        val target = IntArray(1)
        glGetIntegerv(GL_FRAMEBUFFER_BINDING, target, 0)
        glEnable(GL_DEPTH_TEST)
        glDepthMask(true)
        glDisable(GL_BLEND)
        glEnable(GL_CULL_FACE)

        if (shadows) {
            glBindFramebuffer(GL_FRAMEBUFFER, shadowTarget[0])
            glViewport(0, 0, SHADOW, SHADOW)
            glClear(GL_DEPTH_BUFFER_BIT)
            glCullFace(GL_BACK)
            glEnable(GL_POLYGON_OFFSET_FILL)
            glPolygonOffset(2f, 4f)
            glUseProgram(ink)
            glUniformMatrix4fv(at(ink, "uViewProjection"), 1, false, light, 0)
            glUniform1f(at(ink, "uLine"), 0f)
            things.forEach { draw(ink, it) }
            glDisable(GL_POLYGON_OFFSET_FILL)
            glBindFramebuffer(GL_FRAMEBUFFER, target[0])
        }

        glViewport(0, 0, eye.width, eye.height)
        val viewProjection = Mat.mul(eye.projection, eye.view, eye.scene)
        glActiveTexture(GL_TEXTURE0)
        glBindTexture(GL_TEXTURE_2D, shadowTexture[0])

        if (shadows) {
            glUseProgram(ground)
            glUniformMatrix4fv(at(ground, "uViewProjection"), 1, false, viewProjection, 0)
            glUniformMatrix4fv(at(ground, "uLight"), 1, false, light, 0)
            glUniform1i(at(ground, "uShadow"), 0)
            glUniform1f(at(ground, "uSize"), REACH)
            glBindVertexArray(noArray[0])
            glEnable(GL_BLEND)
            glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA)
            glDepthMask(false)
            glDisable(GL_CULL_FACE)
            glDrawArrays(GL_TRIANGLE_STRIP, 0, 4)
            glEnable(GL_CULL_FACE)
            glDepthMask(true)
            glDisable(GL_BLEND)
        }

        // One pixel at distance 1, in the RV's metres, so lines keep the same width on screen at any size.
        val scale = V3(eye.scene[0], eye.scene[1], eye.scene[2]).length()
        val pixel = 2f / (eye.height * eye.projection[5]) / scale
        for ((program, side) in listOf(fill to GL_BACK, ink to GL_FRONT)) {
            glUseProgram(program)
            glCullFace(side)
            glUniformMatrix4fv(at(program, "uViewProjection"), 1, false, viewProjection, 0)
            glUniform1f(at(program, "uLine"), if (program == ink) pixel * LINE * lines * minOf(eye.width, eye.height) else 0f)
            glUniform1f(at(program, "uThickest"), 0.035f * lines)
            glUniform3fv(at(program, "uPaint"), Slot.entries.size, colours, 0)
            glUniform1f(at(program, "uBright"), bright)
            if (program == fill) {
                glUniformMatrix4fv(at(fill, "uLight"), 1, false, light, 0)
                glUniform3f(at(fill, "uSun"), sun.unit().x, sun.unit().y, sun.unit().z)
                glUniform1i(at(fill, "uShadow"), 0)
                glUniform1f(at(fill, "uShadowed"), if (shadows) 1f else 0f)
            }
            if (program == ink) { glEnable(GL_POLYGON_OFFSET_FILL); glPolygonOffset(0.4f, 2f) }
            things.forEach { draw(program, it) }
        }
        glDisable(GL_POLYGON_OFFSET_FILL)
        glCullFace(GL_BACK)
        glDisable(GL_CULL_FACE)
        glBindVertexArray(0)
    }

    private fun draw(program: Int, thing: Draw) {
        val buffers = uploaded.getOrPut(thing.mesh) { upload(thing.mesh) }
        glUniformMatrix4fv(at(program, "uLocal"), 1, false, thing.local, 0)
        glUniform4f(at(program, "uTint"), thing.tint[0], thing.tint[1], thing.tint[2], thing.tint[3])
        glBindVertexArray(buffers.array)
        glDrawElements(GL_TRIANGLES, buffers.count, GL_UNSIGNED_INT, 0)
    }

    private fun upload(mesh: Mesh): Buffers {
        val array = IntArray(1); val buffers = IntArray(2)
        glGenVertexArrays(1, array, 0); glGenBuffers(2, buffers, 0)
        glBindVertexArray(array[0])
        val vertices = direct(mesh.vertices.size * 4).asFloatBuffer().put(mesh.vertices).also { it.position(0) }
        glBindBuffer(GL_ARRAY_BUFFER, buffers[0])
        glBufferData(GL_ARRAY_BUFFER, mesh.vertices.size * 4, vertices, GL_STATIC_DRAW)
        val indices = direct(mesh.indices.size * 4).asIntBuffer().put(mesh.indices).also { it.position(0) }
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, buffers[1])
        glBufferData(GL_ELEMENT_ARRAY_BUFFER, mesh.indices.size * 4, indices, GL_STATIC_DRAW)
        var offset = 0
        for ((slot, size) in intArrayOf(3, 3, 3, 4).withIndex()) {
            glEnableVertexAttribArray(slot)
            glVertexAttribPointer(slot, size, GL_FLOAT, false, Mesh.FLOATS * 4, offset * 4)
            offset += size
        }
        return Buffers(array[0], mesh.indices.size)
    }

    private val uniforms = HashMap<Pair<Int, String>, Int>()
    private fun at(program: Int, name: String) = uniforms.getOrPut(program to name) { glGetUniformLocation(program, name) }

    companion object {
        /** How far shadows reach from the middle of the RV, in its own metres. */
        const val REACH = 5.6f
        private const val SHADOW = 1536
        /** Ink width as a share of the screen's short side. */
        private const val LINE = 0.0029f

        fun direct(bytes: Int): ByteBuffer = ByteBuffer.allocateDirect(bytes).order(ByteOrder.nativeOrder())

        fun program(vertex: String, fragment: String): Int {
            val program = glCreateProgram()
            for ((type, source) in listOf(GL_VERTEX_SHADER to vertex, GL_FRAGMENT_SHADER to fragment)) {
                val shader = glCreateShader(type)
                glShaderSource(shader, source)
                glCompileShader(shader)
                val ok = IntArray(1)
                glGetShaderiv(shader, GL_COMPILE_STATUS, ok, 0)
                check(ok[0] != 0) { glGetShaderInfoLog(shader) }
                glAttachShader(program, shader)
            }
            glLinkProgram(program)
            val ok = IntArray(1)
            glGetProgramiv(program, GL_LINK_STATUS, ok, 0)
            check(ok[0] != 0) { glGetProgramInfoLog(program) }
            return program
        }

        private const val VERTEX = """#version 300 es
            layout(location = 0) in vec3 aPosition;
            layout(location = 1) in vec3 aNormal;
            layout(location = 2) in vec3 aOutline;
            layout(location = 3) in vec4 aColour;
            uniform mat4 uViewProjection, uLocal;
            uniform float uLine, uThickest;
            uniform vec3 uPaint[6];
            out vec3 vPosition, vNormal, vColour;
            void main() {
                vec4 p = uLocal * vec4(aPosition, 1.0);
                if (uLine > 0.0) {
                    float away = (uViewProjection * p).w;
                    vec3 out3 = mat3(uLocal) * aOutline;
                    float len = length(out3);
                    if (len > 0.0) p.xyz += out3 / len * length(aOutline) * min(uLine * away, uThickest);
                }
                vPosition = p.xyz;
                vNormal = mat3(uLocal) * aNormal;
                vColour = aColour.rgb * uPaint[int(aColour.a + 0.5)];
                gl_Position = uViewProjection * p;
            }"""

        private const val FILL = """#version 300 es
            precision highp float;
            precision highp sampler2DShadow;
            in vec3 vPosition, vNormal, vColour;
            uniform mat4 uLight;
            uniform vec3 uSun;
            uniform vec4 uTint;
            uniform float uBright, uShadowed;
            uniform sampler2DShadow uShadow;
            out vec4 oColour;
            void main() {
                vec3 n = normalize(vNormal);
                float facing = dot(n, uSun);
                vec3 s = (uLight * vec4(vPosition + n * 0.012, 1.0)).xyz * 0.5 + 0.5;
                float open = uShadowed > 0.5 ? texture(uShadow, s) : 1.0;
                float lit = smoothstep(0.10, 0.14, facing) * smoothstep(0.35, 0.65, open);
                float full = smoothstep(0.52, 0.56, facing) * lit;
                vec3 shade = vColour * mix(vec3(0.62, 0.60, 0.80), vec3(0.74, 0.70, 0.86), step(0.5, n.y));
                vec3 c = mix(shade, vColour * vec3(0.95, 0.94, 0.97), lit);
                c = mix(c, min(vColour * 1.03, 1.0), full);
                c = mix(c, uTint.rgb, uTint.a);
                oColour = vec4(c * uBright, 1.0);
            }"""

        private const val INK = """#version 300 es
            precision mediump float;
            in vec3 vPosition, vNormal, vColour;
            uniform vec4 uTint;
            uniform float uBright;
            out vec4 oColour;
            void main() {
                vec3 line = vColour * vColour * 0.30 + vec3(0.07, 0.05, 0.12);
                oColour = vec4(mix(line, uTint.rgb, step(0.01, uTint.a)) * uBright, 1.0);
            }"""

        private const val GROUND_VERTEX = """#version 300 es
            uniform mat4 uViewProjection;
            uniform float uSize;
            out vec3 vPosition;
            void main() {
                vec2 corner = vec2(float(gl_VertexID & 1), float(gl_VertexID >> 1)) * 2.0 - 1.0;
                vPosition = vec3(corner.x * uSize, 0.0, corner.y * uSize);
                gl_Position = uViewProjection * vec4(vPosition, 1.0);
            }"""

        private const val GROUND = """#version 300 es
            precision highp float;
            precision highp sampler2DShadow;
            in vec3 vPosition;
            uniform mat4 uLight;
            uniform float uSize;
            uniform sampler2DShadow uShadow;
            out vec4 oColour;
            void main() {
                vec3 s = (uLight * vec4(vPosition, 1.0)).xyz * 0.5 + 0.5;
                float dark = 1.0 - smoothstep(0.35, 0.65, texture(uShadow, s));
                float edge = 1.0 - smoothstep(0.8, 1.0, length(vPosition.xz) / uSize);
                oColour = vec4(0.10, 0.08, 0.22, 0.38 * dark * edge);
            }"""
    }
}
