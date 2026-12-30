import com.digitalcookie.dreamrv.*
import java.io.File
import kotlin.math.cos
import kotlin.math.sin

/** Pictures of the RV made with the app's own rules and renderer: build/shots. */
private const val SHOTS = "build/shots"

fun shot(toon: Toon, game: Game, name: String, turn: Float, pitch: Float, far: Float, look: V3 = V3(0f, 1.2f, 0f), w: Int = 1100, h: Int = 850) {
    Screen.begin(w, h, 0xe7ddd0, 0xc7a27c)
    val eye = V3(far * cos(rad(pitch)) * sin(rad(turn)), far * sin(rad(pitch)), far * cos(rad(pitch)) * cos(rad(turn))) + look
    val view = View3(Mat.lookAt(eye, look), Mat.perspective(38f, w / h.toFloat(), 0.1f, 100f), Mat.identity(), w, h)
    val draws = game.draws()
    toon.draw(draws, view, V3(0.38f, 1f, 0.55f), game.rv.paint.toIntArray())
    Screen.save(File("$SHOTS/$name.png"))
    println("  ${draws.size} models, ${draws.sumOf { it.mesh.indices.size } / 3} triangles")
}

/** The tray's pictures on one sheet. */
fun tray(toon: Toon) {
    val cell = 150; val across = 10
    val sheet = java.awt.image.BufferedImage(cell * across, cell * ((Items.all.size + across - 1) / across), java.awt.image.BufferedImage.TYPE_INT_RGB)
    val g = sheet.createGraphics()
    g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BICUBIC)
    g.color = java.awt.Color(0xfff8ec); g.fillRect(0, 0, sheet.width, sheet.height)
    var i = 0
    Pictures.take(toon, Items.all) { _, pixels ->
        val n = Pictures.SIZE
        val one = java.awt.image.BufferedImage(n, n, java.awt.image.BufferedImage.TYPE_INT_ARGB)
        for (y in 0 until n) for (x in 0 until n) {
            val c = pixels.getInt(((n - 1 - y) * n + x) * 4)  // little-endian: ABGR
            one.setRGB(x, y, (c and 0xff00ff00.toInt()) or (c shr 16 and 255) or (c and 255 shl 16))
        }
        g.drawImage(one, i % across * cell, i / across * cell, cell, cell, null)
        i++
    }
    javax.imageio.ImageIO.write(sheet, "png", File("$SHOTS/tray.png"))
}

/** An RV furnished the way a player would: by pointing at places. */
fun furnished() = Game().apply {
    fun put(id: String, x: Float, y: Float, z: Float, turns: Int = 0, eye: V3 = V3(-0.5f, 7f, 7f)) {
        take(Items.find(id)!!)
        drag(Ray(eye, (V3(x, y, z) - eye).unit()))
        drop(false)
        hint?.let { println("  $id: $it"); hint = null; return }
        if (turns > 0) { tap(rv.things.last().let { listOf(Ray(eye, (Mat.point(rv.pose(it), V3(0f, it.item.high * 0.4f, 0f)) - eye).unit())) }); repeat(turns) { turnPicked() }; tap(listOf(Ray(eye, V3(0f, 1f, 0f)))) }
    }
    put("bed", -2.1f, 1.42f, 0f)
    put("sink", -1f, 0.8f, -1f); put("stove", -0.2f, 0.8f, -1f); put("fridge", 0.45f, 0.8f, -1f)
    put("kettle", -1.2f, 1.6f, -0.8f)
    put("rug", -0.4f, 0.8f, 0.1f)
    put("sofa", 0.8f, 0.8f, 0.3f, turns = 6)
    put("table", -0.2f, 0.8f, 0.35f)
    put("fruit", -0.2f, 1.42f, 0.35f)
    put("bear", 1.7f, 2.08f, 0.2f); put("books", 1.6f, 2.08f, -0.5f)
    put("campchair", -1f, 0.82f, 2.3f); put("camptable", -0.3f, 0.82f, 2.5f); put("lantern", -0.3f, 1.36f, 2.5f)
    put("campfire", 1.6f, 0f, 3.0f); put("tree", 3.6f, 0f, -1.4f); put("bike", 2.6f, 0f, 2.0f)
    toggle(Part.TRUNK)
    val behind = V3(-9f, 3f, 1f)
    put("crate", -2.2f, 0.56f, 0.4f, eye = behind); put("cooler", -2.2f, 0.56f, -0.3f, eye = behind)
    step(1f)
}

fun main(args: Array<String>) {
    Screen
    val toon = Toon()
    if ("icon" in args) return icons(toon)
    val new = Game()
    shot(toon, new, "closed", 35f, 18f, 11f)
    shot(toon, new, "face", 78f, 12f, 9f)
    val home = furnished()
    shot(toon, home, "home", 12f, 40f, 12f)
    shot(toon, home, "inside", 5f, 52f, 6.5f, V3(-0.4f, 1.1f, 0f))
    shot(toon, home, "trunk", -72f, 9f, 9f)
    home.toggle(Part.AWNING); home.toggle(Part.DOOR); home.toggle(Part.CAB_NEAR); home.toggle(Part.ROOF); home.step(1f)
    shot(toon, home, "patio", 30f, 20f, 12f)
    val open = Game().apply { toggle(Part.ROOF); toggle(Part.SIDE); step(1f) }
    shot(toon, open, "lines", 25f, 32f, 9f, w = 1812, h = 1400)
    tray(toon)
}
