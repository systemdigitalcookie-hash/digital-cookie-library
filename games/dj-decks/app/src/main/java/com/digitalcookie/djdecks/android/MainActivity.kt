package com.digitalcookie.djdecks.android

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Bundle
import android.os.SystemClock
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
import com.digitalcookie.djdecks.Clip
import com.digitalcookie.djdecks.Clips
import com.digitalcookie.djdecks.Club
import com.digitalcookie.djdecks.Mixer
import com.digitalcookie.djdecks.Pixels
import com.digitalcookie.djdecks.Queue
import com.digitalcookie.djdecks.Scene
import com.digitalcookie.djdecks.School
import com.digitalcookie.djdecks.Song
import com.digitalcookie.djdecks.Track
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

class MainActivity : Activity(), Board.Songs {
    private val builtIn = listOf(
        Song("NEON KOI", 0, "neon-koi.ogg", 120.0),
        Song("ROOFTOP SODA", 1, "rooftop-soda.ogg", 114.0),
        Song("MOON ARCADE", 2, "moon-arcade.ogg", 126.0),
        Song("RAINY TAPE", 3, "rainy-tape.ogg", 108.0),
    )
    private lateinit var library: Library
    override var all = builtIn
        private set

    private val scope = MainScope()
    private val mixer = Mixer()
    private val board = Board(mixer, this)
    private val reader = Executors.newFixedThreadPool(2)
    private val ready = ConcurrentHashMap<Song, Track>()
    /** Counts the songs asked for per deck, so that a slow one can't replace a later pick. */
    private val asked = IntArray(2)
    override val queue = Queue(mixer, ::readAhead) { board.happened(Board.Moment.PLAY, SystemClock.uptimeMillis(), it) }
    /** Whether the app is in front, or only behind its own file picker. */
    private var open = false
    private lateinit var speaker: Speaker
    private lateinit var front: FrontScreen
    private lateinit var clipStore: ClipStore
    private val settings by lazy { getSharedPreferences("settings", MODE_PRIVATE) }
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
        turnToFit()
        speaker = Speaker(this, mixer)
        library = Library(this)
        clipStore = ClipStore(this)
        reader.execute { for (i in 0 until Clips.COUNT) clipStore.load(i)?.let { mixer.clips[i] = it } }
        refresh()
        lateinit var scene: Scene
        board.school = School(board, { scene.party }, Lessons())
        scene = Scene(board, Art(::picture), ::write, ::picture)
        val view = DecksView(this, board, scene)
        setContentView(view)
        front = FrontScreen(this, scope, ::say) { screen ->
            ClubView(screen, Club(board, scene.party, ::picture, ::write), display!!, settings.getBoolean("clubOver", false)) { settings.edit().putBoolean("clubOver", it).apply() }
        }
        scope.launch {
            WindowInfoTracker.getOrCreate(this@MainActivity).windowLayoutInfo(this@MainActivity).collect { info ->
                view.crease = info.displayFeatures.filterIsInstance<FoldingFeature>()
                    .firstOrNull { it.state == FoldingFeature.State.HALF_OPENED && it.orientation == FoldingFeature.Orientation.HORIZONTAL }?.bounds
            }
        }
        put(0, builtIn[0], play = false)
        put(1, builtIn[1], play = false)
        board.school?.offer()
        scope.launch { while (true) { queue.tick(SystemClock.uptimeMillis()); delay(50) } }
    }

    override fun onStart() {
        super.onStart()
        picking = false
        open = true
        getSystemService(AudioManager::class.java).requestAudioFocus(focus)
        speaker.start()
        front.resume()
        board.school?.again(SystemClock.uptimeMillis())
    }

    override fun onStop() {
        front.pause()
        clipJob?.cancel()
        endClip(keep = false)
        if (!picking) {
            open = false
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

    override fun onConfigurationChanged(config: Configuration) {
        super.onConfigurationChanged(config)
        turnToFit()
    }

    /** Always sideways, except on a long narrow screen, such as a closed phone's, where two decks only fit upright. */
    private fun turnToFit() {
        val screen = windowManager.maximumWindowMetrics.bounds
        val narrow = maxOf(screen.width(), screen.height()) > minOf(screen.width(), screen.height()) * 1.6
        val way = if (narrow) ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT else ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        if (requestedOrientation != way) requestedOrientation = way
    }

    /** What the lessons need from the phone. */
    private inner class Lessons : School.Host {
        override fun ours(song: Int, done: (Track?) -> Unit) = readAhead(builtIn[song], {}, done)
        override fun hold(on: Boolean) {
            queue.paused = on
            for (d in 0..1) if (on) { asked[d]++; board.busy[d] = null; queue.taken[d] = false } else if (mixer.decks[d].wanted == null) put(d, builtIn[d], play = false)
        }
        override var learned
            get() = settings.getInt("learned", 0)
            set(value) = settings.edit().putInt("learned", value).apply()
        override var offered
            get() = settings.getBoolean("lessonsOffered", false)
            set(value) = settings.edit().putBoolean("lessonsOffered", value).apply()
    }

    private fun stopDecks() { mixer.decks.forEach { it.playing = false }; mixer.ranOut = false }

    private fun refresh() {
        all = library.songs() + builtIn
    }

    override val club get() = front.wanted
    override fun toggleClub() {
        front.toggle()
        if (front.wanted && !settings.getBoolean("clubTip3", false)) {
            settings.edit().putBoolean("clubTip3", true).apply()
            say("Play with the crowd. Hold two fingers on it to turn it over.")
        }
    }

    override var clip = -1
        private set
    private var clipJob: Job? = null
    private var mic: Mic? = null
    /** The first sample that counts: the last of the music has to die away first. */
    private var clipFrom = 0L
    override val clipPart get() = mic?.let { (it.heard - clipFrom) / (Clip.LONGEST * speaker.rate).toFloat() } ?: -1f
    override val voice get() = mic?.level ?: 0f

    override fun startClip(i: Int) {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED)
            return requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), ASK_MIC)
        if (clipJob?.isActive == true) return // the last one is still being finished
        mixer.frozen = true
        clip = i
        clipJob = scope.launch {
            delay(60) // the sound already on its way to the speaker
            val m = Mic(speaker.rate)
            if (!m.works) { say("The mic didn't open. Is another app using it?"); return@launch endClip(keep = false) }
            clipFrom = m.heard + speaker.rate / 12
            mic = m
            delay(Clip.LONGEST * 1000L + 90)
            endClip(keep = true)
        }
    }

    override fun stopClip() {
        if (clip < 0) return
        clipJob?.cancel()
        // the last word is still on its way in
        clipJob = scope.launch { delay(120); endClip(keep = true) }
    }

    private fun endClip(keep: Boolean) {
        val i = clip
        val m = mic
        clip = -1
        mic = null
        m?.close()
        mixer.frozen = false
        if (i < 0 || !keep) return
        val sound = if (m == null) FloatArray(0) else FloatArray((m.heard - clipFrom).toInt().coerceAtLeast(0)) { m.sample(clipFrom + it) }
        val made = Clip.ofVoice(sound, speaker.rate) ?: return say("I didn't hear anything. Hold it while you talk.")
        mixer.clips[i] = made
        reader.execute { runCatching { clipStore.save(i, made) } }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        if (requestCode != ASK_MIC || grantResults.isEmpty()) return
        say(if (grantResults[0] == PackageManager.PERMISSION_GRANTED) "Now hold it and talk. The music waits for you." else "To record your voice, allow the microphone for DJ Decks in the phone's settings")
    }

    override fun clearClip(i: Int) { mixer.clips[i] = null; clipStore.clear(i) }

    override fun load(deck: Int, song: Song) = put(deck, song, play = true)

    private fun read(song: Song, progress: (Int) -> Unit): Track {
        val file = song.file
        return if (file == null) ready.getOrPut(song) {
            val sound = AudioFile.readAsset(this, song.asset!!, progress)
            Track(song.title, sound.pcm, sound.rate, song.bpm, 0.0, 16, true, song.label)
        } else {
            val sound = AudioFile.readFile(file, progress)
            if (sound.cut) runOnUiThread { say("Long song: only the first 12 minutes are loaded") }
            val (bpm, first) = Beats.find(sound.pcm, sound.rate)
            Track(song.title, sound.pcm, sound.rate, bpm, first, 1, false, song.label)
        }
    }

    override fun remove(song: Song) {
        queue.remove(song, SystemClock.uptimeMillis())
        song.file?.delete()
        refresh()
    }

    override fun import(deck: Int) {
        // Some phones file music under odd names, so ask for those too.
        val pick = Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
            .putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("audio/*", "application/ogg", "application/x-ogg", "application/x-flac"))
            .putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        picking = true
        runCatching { startActivityForResult(pick, deck) }.onFailure { picking = false; say("This phone has no file picker") }
    }

    @Deprecated("The plain Activity way, enough for one picker")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (resultCode != RESULT_OK || data == null || requestCode !in 0..1) return
        val picked = data.clipData?.let { clip -> List(clip.itemCount) { clip.getItemAt(it).uri } } ?: listOfNotNull(data.data)
        val deck = requestCode
        say(if (picked.size == 1) "Importing…" else "Importing ${picked.size} songs…")
        reader.execute {
            val added = mutableListOf<Song>()
            val failed = mutableListOf<String>()
            // last one first, so that the list, newest on top, keeps the order they were picked in
            for (uri in picked.asReversed()) runCatching { library.add(uri) }.onSuccess(added::add).onFailure {
                Log.w("DjDecks", "could not import", it)
                failed += library.nameOf(uri)
            }
            runOnUiThread {
                refresh()
                if (failed.isNotEmpty()) say("Couldn't import: ${failed.joinToString()}. The app can't read ${if (failed.size == 1) "this file" else "these files"}.")
                else if (added.size > 1) say("${added.size} songs imported")
                if (added.size == 1 && picked.size == 1) load(deck, added[0]) else if (added.isNotEmpty()) board.openList(deck)
            }
        }
    }

    /** Reads a song away from the screen and puts it on a deck. */
    private fun put(deck: Int, song: Song, play: Boolean) {
        val ask = ++asked[deck]
        queue.taken[deck] = true
        board.busy[deck] = "LOADING"
        reader.execute {
            val result = runCatching { read(song) { if (asked[deck] == ask) board.busy[deck] = "LOADING $it%" } }
            runOnUiThread {
                if (asked[deck] != ask) return@runOnUiThread
                board.busy[deck] = null
                queue.taken[deck] = false
                result.onSuccess {
                    if (play && open) mixer.loadAndPlay(mixer.decks[deck], it) else mixer.decks[deck].load(it)
                    board.happened(Board.Moment.LOAD, SystemClock.uptimeMillis())
                }.onFailure { failed(song, it) }
            }
        }
    }

    /** Reads the next song of the queue while another one plays. */
    private fun readAhead(song: Song, progress: (Int) -> Unit, done: (Track?) -> Unit) {
        reader.execute {
            val result = runCatching { read(song, progress) }
            runOnUiThread { result.onFailure { failed(song, it) }; done(result.getOrNull()) }
        }
    }

    private fun failed(song: Song, e: Throwable) {
        Log.w("DjDecks", "could not read the song", e)
        say(if (e is OutOfMemoryError) "${song.title} is too big to open" else "Could not open ${song.title}")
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

    private companion object { const val ASK_MIC = 7 }
}
