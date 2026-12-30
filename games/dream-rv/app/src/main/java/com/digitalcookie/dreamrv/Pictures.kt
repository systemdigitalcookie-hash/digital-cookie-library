package com.digitalcookie.dreamrv

import android.opengl.GLES30.*
import java.nio.ByteBuffer

/** Takes the tray's little pictures from the models themselves, so they always match. */
object Pictures {
    const val SIZE = 384

    /** Each item's picture as SIZE x SIZE pixels, bottom row first, see-through where there is nothing. */
    fun take(toon: Toon, items: List<Item>, use: (Item, ByteBuffer) -> Unit) {
        val before = IntArray(1); glGetIntegerv(GL_FRAMEBUFFER_BINDING, before, 0)
        val target = IntArray(1); val buffers = IntArray(2)
        glGenFramebuffers(1, target, 0); glGenRenderbuffers(2, buffers, 0)
        glBindFramebuffer(GL_FRAMEBUFFER, target[0])
        for ((i, format) in intArrayOf(GL_RGBA8, GL_DEPTH_COMPONENT24).withIndex()) {
            glBindRenderbuffer(GL_RENDERBUFFER, buffers[i])
            glRenderbufferStorage(GL_RENDERBUFFER, format, SIZE, SIZE)
            glFramebufferRenderbuffer(GL_FRAMEBUFFER, if (i == 0) GL_COLOR_ATTACHMENT0 else GL_DEPTH_ATTACHMENT, GL_RENDERBUFFER, buffers[i])
        }
        for (item in items) {
            glClearColor(0f, 0f, 0f, 0f)
            glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT)
            val mid = (item.mesh.low + item.mesh.high) * 0.5f
            val far = (item.mesh.high - item.mesh.low).length() / 2 / 0.245f
            val eye = mid + V3(-0.42f, 0.50f, 0.76f).unit() * far
            val view = View3(Mat.lookAt(eye, mid), Mat.perspective(27f, 1f, far / 4, far * 3), Mat.identity(), SIZE, SIZE)
            toon.draw(listOf(Draw(item.mesh, Mat.identity())), view, V3(0.2f, 1f, 0.8f), Paints.START.toIntArray(), shadows = false, lines = 4f)
            val pixels = Toon.direct(SIZE * SIZE * 4)
            glReadPixels(0, 0, SIZE, SIZE, GL_RGBA, GL_UNSIGNED_BYTE, pixels)
            use(item, pixels)
        }
        glBindFramebuffer(GL_FRAMEBUFFER, before[0])
        glDeleteFramebuffers(1, target, 0); glDeleteRenderbuffers(2, buffers, 0)
    }
}
