import org.lwjgl.egl.EGL
import org.lwjgl.egl.EGL14.*
import org.lwjgl.egl.EGL15
import org.lwjgl.opengles.GLES
import org.lwjgl.opengles.GLES30.*
import org.lwjgl.system.MemoryStack
import org.lwjgl.system.MemoryUtil.NULL
import java.awt.image.BufferedImage
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.imageio.ImageIO

/** An off-screen OpenGL ES 3 picture, smoothed the way the phone does it. */
object Screen {
    private var size = 0 to 0
    private val smooth = IntArray(1)
    private val plain = IntArray(1)

    init {
        MemoryStack.stackPush().use { stack ->
            val display = eglGetDisplay(EGL_DEFAULT_DISPLAY)
            val a = stack.mallocInt(1); val b = stack.mallocInt(1)
            check(eglInitialize(display, a, b))
            EGL.createDisplayCapabilities(display, a[0], b[0])
            eglBindAPI(EGL_OPENGL_ES_API)
            val configs = stack.mallocPointer(1)
            check(eglChooseConfig(display, stack.ints(EGL_SURFACE_TYPE, 0, EGL_RENDERABLE_TYPE, EGL15.EGL_OPENGL_ES3_BIT, EGL_NONE), configs, a))
            val context = eglCreateContext(display, configs[0], NULL, stack.ints(EGL_CONTEXT_CLIENT_VERSION, 3, EGL_NONE))
            check(eglMakeCurrent(display, NULL, NULL, context)) { "No context" }
            GLES.createCapabilities()
        }
    }

    fun begin(width: Int, height: Int, top: Int, bottom: Int) {
        if (size != width to height) {
            for ((target, samples) in listOf(smooth to 4, plain to 0)) {
                glGenFramebuffers(target)
                glBindFramebuffer(GL_FRAMEBUFFER, target[0])
                for ((attachment, format) in listOf(GL_COLOR_ATTACHMENT0 to GL_RGBA8, GL_DEPTH_ATTACHMENT to GL_DEPTH_COMPONENT24)) {
                    val buffer = glGenRenderbuffers()
                    glBindRenderbuffer(GL_RENDERBUFFER, buffer)
                    glRenderbufferStorageMultisample(GL_RENDERBUFFER, samples, format, width, height)
                    glFramebufferRenderbuffer(GL_FRAMEBUFFER, attachment, GL_RENDERBUFFER, buffer)
                }
            }
            size = width to height
        }
        glBindFramebuffer(GL_FRAMEBUFFER, smooth[0])
        glViewport(0, 0, width, height)
        // A plain two-colour room: wall above, table below
        glEnable(GL_SCISSOR_TEST)
        for ((y, h, c) in listOf(Triple(0, height * 6 / 10, bottom), Triple(height * 6 / 10, height, top))) {
            glScissor(0, y, width, h)
            glClearColor((c shr 16 and 255) / 255f, (c shr 8 and 255) / 255f, (c and 255) / 255f, 1f)
            glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT)
        }
        glDisable(GL_SCISSOR_TEST)
    }

    fun save(file: File) {
        val (w, h) = size
        glBindFramebuffer(GL_READ_FRAMEBUFFER, smooth[0])
        glBindFramebuffer(GL_DRAW_FRAMEBUFFER, plain[0])
        glBlitFramebuffer(0, 0, w, h, 0, 0, w, h, GL_COLOR_BUFFER_BIT, GL_NEAREST)
        glBindFramebuffer(GL_FRAMEBUFFER, plain[0])
        val pixels = ByteBuffer.allocateDirect(w * h * 4).order(ByteOrder.nativeOrder())
        glReadPixels(0, 0, w, h, GL_RGBA, GL_UNSIGNED_BYTE, pixels)
        check(glGetError() == 0) { "OpenGL reported an error" }
        val image = BufferedImage(w, h, BufferedImage.TYPE_INT_RGB)
        for (y in 0 until h) for (x in 0 until w) {
            val i = ((h - 1 - y) * w + x) * 4
            image.setRGB(x, y, (pixels[i].toInt() and 255 shl 16) or (pixels[i + 1].toInt() and 255 shl 8) or (pixels[i + 2].toInt() and 255))
        }
        file.parentFile?.mkdirs()
        ImageIO.write(image, "png", file)
        println("${file.path} ${w}x$h")
    }
}
