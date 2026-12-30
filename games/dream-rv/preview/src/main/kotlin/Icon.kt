import com.digitalcookie.dreamrv.*
import org.lwjgl.opengles.GLES30.*
import java.awt.Color
import java.awt.RenderingHints
import java.awt.geom.AffineTransform
import java.awt.geom.Path2D
import java.awt.image.BufferedImage
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.imageio.ImageIO
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** The app icon's RV: the real model, a little shorter so it reads well small, on nothing. */
object Icon {
    private const val DRAWN = 1728 // four times the finished size, for smooth edges
    const val SIZE = 432
    /** Radius of the RV's circle, in the icon's 108 units. Launchers always show 33 and cut at 36. */
    private const val FILL = 33.6
    private const val BOLD = 9.0

    fun draw(toon: Toon, turn: Float, pitch: Float, far: Float, lines: Float, short: Float, look: V3 = V3(0f, 1.45f, 0f), paint: IntArray = Paints.START.toIntArray(), bold: Boolean = true): BufferedImage {
        val target = glGenFramebuffers(); val colour = glGenRenderbuffers(); val depth = glGenRenderbuffers()
        glBindFramebuffer(GL_FRAMEBUFFER, target)
        for ((buffer, format, at) in listOf(Triple(colour, GL_RGBA8, GL_COLOR_ATTACHMENT0), Triple(depth, GL_DEPTH_COMPONENT24, GL_DEPTH_ATTACHMENT))) {
            glBindRenderbuffer(GL_RENDERBUFFER, buffer)
            glRenderbufferStorage(GL_RENDERBUFFER, format, DRAWN, DRAWN)
            glFramebufferRenderbuffer(GL_FRAMEBUFFER, at, GL_RENDERBUFFER, buffer)
        }
        glClearColor(0f, 0f, 0f, 0f)
        glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT)
        val game = Game()
        val eye = V3(far * cos(rad(pitch)) * sin(rad(turn)), far * sin(rad(pitch)), far * cos(rad(pitch)) * cos(rad(turn))) + look
        val view = View3(Mat.lookAt(eye, look), Mat.perspective(38f, 1f, 0.1f, 100f), Mat.identity(), DRAWN, DRAWN)
        val squeeze = Mat.scale(short, 1f, 1f)
        toon.draw(game.draws().map { Draw(it.mesh, Mat.mul(squeeze, it.local)) }, view, V3(0.55f, 1f, 0.75f), paint, shadows = false, lines = lines)
        val pixels = ByteBuffer.allocateDirect(DRAWN * DRAWN * 4).order(ByteOrder.nativeOrder())
        glReadPixels(0, 0, DRAWN, DRAWN, GL_RGBA, GL_UNSIGNED_BYTE, pixels)
        glDeleteFramebuffers(target); glDeleteRenderbuffers(colour); glDeleteRenderbuffers(depth)
        val large = BufferedImage(DRAWN, DRAWN, BufferedImage.TYPE_INT_ARGB_PRE)
        for (y in 0 until DRAWN) for (x in 0 until DRAWN) {
            val c = pixels.getInt(((DRAWN - 1 - y) * DRAWN + x) * 4)
            if (c ushr 24 > 0) large.setRGB(x, y, (0xff shl 24) or (c and 0xff00) or (c shr 16 and 255) or (c and 255 shl 16))
        }
        val corners = listOf(-1 to -1, 1 to -1, 1 to 1, -1 to 1).map { (x, z) -> onScreen(view, V3(2.55f * short * x, 0f, 1.2f * z)) }
        return fitted(large, corners, bold)
    }

    private fun onScreen(view: View3, p: V3): Pair<Double, Double> {
        val m = Mat.mul(view.projection, view.view); val w = m[3] * p.x + m[7] * p.y + m[11] * p.z + m[15]
        return Mat.point(m, p).let { (it.x / w + 1) / 2.0 * DRAWN to (1 - it.y / w) / 2.0 * DRAWN }
    }

    /** Moves and sizes the RV to fill the circle that every launcher shape leaves visible, and lays its shadow on the ground. */
    private fun fitted(rv: BufferedImage, ground: List<Pair<Double, Double>>, bold: Boolean): BufferedImage {
        val edge = ArrayList<Pair<Int, Int>>()
        for (y in 0 until DRAWN step 4) {
            val row = (0 until DRAWN step 2).filter { rv.getRGB(it, y) ushr 24 > 0 }
            if (row.isNotEmpty()) { edge += row.first() to y; edge += row.last() to y }
        }
        var cx = DRAWN / 2.0; var cy = DRAWN / 2.0; var step = 0.1
        repeat(4000) { val (x, y) = edge.maxBy { (x, y) -> (x - cx) * (x - cx) + (y - cy) * (y - cy) }; cx += (x - cx) * step; cy += (y - cy) * step; step *= 0.997 }
        val radius = edge.maxOf { (x, y) -> Math.hypot(x - cx, y - cy) }
        val scale = DRAWN * (FILL / 108) / radius
        return BufferedImage(DRAWN, DRAWN, BufferedImage.TYPE_INT_ARGB_PRE).also { out ->
            val g = out.createGraphics()
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
            g.translate(DRAWN / 2.0, DRAWN / 2.0); g.scale(scale, scale); g.translate(-cx, -cy)
            if (bold) {
                g.color = Color(30, 60, 60, 95)
                g.fill(Path2D.Double().apply { ground.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x, y) else lineTo(x, y) }; closePath() })
                // One bold line round the whole RV, which holds the shape together at 40 pixels.
                val shape = BufferedImage(DRAWN, DRAWN, BufferedImage.TYPE_INT_ARGB_PRE)
                for (y in 0 until DRAWN) for (x in 0 until DRAWN) if (rv.getRGB(x, y) ushr 24 > 0) shape.setRGB(x, y, 0xff2f2a44.toInt())
                for (i in 0 until 40) rad(i * 9f).let { g.drawImage(shape, AffineTransform.getTranslateInstance(cos(it) * BOLD / scale, sin(it) * BOLD / scale), null) }
            }
            g.drawImage(rv, 0, 0, null)
        }
    }

    fun shrink(from: BufferedImage, to: Int): BufferedImage {
        var now = from
        while (now.width > to) {
            val half = BufferedImage(now.width / 2, now.width / 2, BufferedImage.TYPE_INT_ARGB_PRE)
            half.createGraphics().apply { setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR); drawImage(now, 0, 0, half.width, half.height, null) }
            now = half
        }
        return now
    }
}

/** Writes the app's icon: the RV in colour, and as a one-colour shape for Android's themed icons. */
fun icons(toon: Toon) {
    fun rv(paint: IntArray, bold: Boolean) = Icon.draw(toon, 58f, 12f, 10f, 2.4f, 0.75f, paint = paint, bold = bold)
    fun save(image: BufferedImage, name: String) {
        val file = File("../app/src/main/res/drawable-xxxhdpi/$name.png").also { it.parentFile.mkdirs() }
        // Plain ARGB, since Android wants colours that aren't already multiplied by their see-through part.
        val out = BufferedImage(Icon.SIZE, Icon.SIZE, BufferedImage.TYPE_INT_ARGB)
        out.createGraphics().drawImage(Icon.shrink(image, Icon.SIZE), 0, 0, null)
        ImageIO.write(out, "png", file)
        println(file)
    }
    save(rv(Paints.START.toIntArray(), true), "icon_rv")

    // Painted in signal colours, so every pixel tells what it is: walls and wheels stay, glass, lamps, stripe and ink are cut out.
    val signal = IntArray(Paints.START.size) { 0xff00ff }.also { it[Slot.STRIPE.ordinal - 1] = 0x00ff00 }
    val shape = rv(signal, false)
    for (y in 0 until shape.height) for (x in 0 until shape.width) {
        val c = shape.getRGB(x, y); val r = c shr 16 and 255; val g = c shr 8 and 255; val b = c and 255
        val wall = r > 140 && g < 70 && b > 140
        val solid = abs(r - g) < 22 && r in 32..225 && b - r < 60
        shape.setRGB(x, y, if (c ushr 24 > 128 && (wall || solid)) 0xffffffff.toInt() else 0)
    }
    save(shape, "icon_rv_one_colour")
}
