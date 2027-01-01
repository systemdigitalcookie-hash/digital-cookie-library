package com.digitalcookie.djdecks.android

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.util.Log
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.widget.Toast
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import com.digitalcookie.djdecks.Art
import com.digitalcookie.djdecks.Beats
import com.digitalcookie.djdecks.Board
import com.digitalcookie.djdecks.Mixer
import com.digitalcookie.djdecks.Pixels
import com.digitalcookie.djdecks.Scene
import com.digitalcookie.djdecks.Track
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.concurrent.Executors

class MainActivity : Activity(), Board.Songs {
    private class BuiltIn(val name: String, val file: String, val bpm: Double)
    private val builtIn = listOf(
        BuiltIn("NEON KOI", "neon-koi.ogg", 120.0),
        BuiltIn("ROOFTOP SODA", "rooftop-soda.ogg", 114.0),
        BuiltIn("MOON ARCADE", "moon-arcade.ogg", 126.0),
        BuiltIn("RAINY TAPE", "rainy-tape.ogg", 108.0),
    )
    override val names = builtIn.map { it.name }

    private val scope = MainScope()
    private val mixer = Mixer()
    private val board = Board(mixer, this)
    private val reader = Executors.newFixedThreadPool(2)
    private val ready = arrayOfNulls<Track>(builtIn.size)
    /** Counts the songs asked for per deck, so that a slow one can't replace a later pick. */
    private val asked = IntArray(2)
    private lateinit var speaker: Speaker
    /** While a file is being chosen, the other deck plays on. */
    private var picking = false
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
        .setOnAudioFocusChangeListener { if (it < 0 && it != AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK) stopDecks() }
        .build()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.attributes = window.attributes.apply {
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        }
        window.setDecorFitsSystemWindows(false)
        speaker = Speaker(this, mixer)
        val scene = Scene(board, Art(picture("sky"), picture("dj"), picture("dj-blink"), picture("labels")), ::write)
        val view = DecksView(this, board, scene)
        setContentView(view)
        scope.launch {
            WindowInfoTracker.getOrCreate(this@MainActivity).windowLayoutInfo(this@MainActivity).collect { info ->
                view.crease = info.displayFeatures.filterIsInstance<FoldingFeature>()
                    .firstOrNull { it.state == FoldingFeature.State.HALF_OPENED && it.orientation == FoldingFeature.Orientation.HORIZONTAL }?.bounds
            }
        }
        load(0, 0)
        load(1, 1)
    }

    override fun onStart() {
        super.onStart()
        picking = false
        getSystemService(AudioManager::class.java).requestAudioFocus(focus)
        speaker.start()
    }

    override fun onStop() {
        if (!picking) {
            stopDecks()
            speaker.stop()
            getSystemService(AudioManager::class.java).abandonAudioFocusRequest(focus)
        }
        super.onStop()
    }

    override fun onDestroy() {
        speaker.stop()
        scope.cancel()
        reader.shutdownNow()
        super.onDestroy()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) window.insetsController?.run {
            systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsets.Type.systemBars())
        }
    }

    private fun stopDecks() = mixer.decks.forEach { it.playing = false }

    override fun load(deck: Int, song: Int) = put(deck) { progress ->
        ready[song] ?: builtIn[song].let {
            val sound = AudioFile.readAsset(this, it.file, progress)
            Track(it.name, sound.pcm, sound.rate, it.bpm, 0.0, 16, true, song)
        }.also { ready[song] = it }
    }

    override fun pickOwn(deck: Int) {
        val pick = Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("audio/*")
        picking = true
        runCatching { startActivityForResult(pick, deck) }.onFailure { picking = false; say("This phone has no file picker") }
    }

    @Deprecated("The plain Activity way, enough for one picker")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        val uri = data?.data
        if (resultCode != RESULT_OK || uri == null || requestCode !in 0..1) return
        val title = titleOf(uri)
        put(requestCode) { progress ->
            val sound = AudioFile.readUri(this, uri, progress)
            if (sound.cut) runOnUiThread { say("Long file: only the first 12 minutes are loaded") }
            val (bpm, first) = Beats.find(sound.pcm, sound.rate)
            Track(title, sound.pcm, sound.rate, bpm, first, 1, false, OWN_LABEL)
        }
    }

    /** Reads a song away from the screen and puts it on a deck. */
    private fun put(deck: Int, read: (progress: (Int) -> Unit) -> Track) {
        val ask = ++asked[deck]
        board.busy[deck] = "LOADING"
        reader.execute {
            val result = runCatching { read { if (asked[deck] == ask) board.busy[deck] = "LOADING $it%" } }
            runOnUiThread {
                if (asked[deck] != ask) return@runOnUiThread
                board.busy[deck] = null
                result.onSuccess(mixer.decks[deck]::load).onFailure {
                    Log.w("DjDecks", "could not read the song", it)
                    say(if (it is OutOfMemoryError) "That file is too big" else "Could not open that file")
                }
            }
        }
    }

    private fun titleOf(uri: Uri): String {
        val name = runCatching {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }
        }.getOrNull()
        return name?.substringBeforeLast('.') ?: "MY SONG"
    }

    private fun say(text: String) = Toast.makeText(this, text, Toast.LENGTH_LONG).show()

    private fun picture(name: String): Pixels {
        val b = assets.open("$name.png").use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inScaled = false })!! }
        return pixels(b)
    }

    private fun pixels(b: Bitmap) = Pixels(b.width, b.height).also { b.getPixels(it.px, 0, b.width, 0, 0, b.width, b.height) }

    /** Titles in our own letters where they can be, in the phone's own for everything else. */
    private fun write(s: String): Pixels {
        if (s.all { it.uppercaseChar() in ' '..'Z' }) return Pixels(s.length * 6 + 1, 7).also { it.text(s, 0, 0, Color.WHITE) }
        val paint = Paint().apply { textSize = 11f; color = Color.WHITE; isAntiAlias = false }
        val b = Bitmap.createBitmap(paint.measureText(s).toInt().coerceIn(1, 400) + 1, 14, Bitmap.Config.ARGB_8888)
        Canvas(b).drawText(s, 0f, 8f, paint)
        return pixels(b)
    }

    private companion object { const val OWN_LABEL = 4 }
}
