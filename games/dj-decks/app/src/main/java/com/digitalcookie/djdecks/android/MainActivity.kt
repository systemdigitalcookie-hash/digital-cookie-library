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
import com.digitalcookie.djdecks.Scene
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
    private lateinit var speaker: Speaker
    private lateinit var front: FrontScreen
    private lateinit var clipStore: ClipStore
    private val recorder = Recorder({ speaker.timeOf(it) }) { file -> runOnUiThread { recorded(file) } }
    private val settings by lazy { getSharedPreferences("settings", MODE_PRIVATE) }
    /** Whether the person wants their voice in the recording; it also takes the phone's permission. */
    private var wantsMic = true
    private var recordAfterAsking = false
    private var lastMix: Song? = null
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
        speaker = Speaker(this, mixer, recorder)
        library = Library(this)
        clipStore = ClipStore(this)
        reader.execute { for (i in 0 until Clips.COUNT) clipStore.load(i)?.let { mixer.clips[i] = it } }
        wantsMic = settings.getBoolean("mic", true)
        refresh()
        val scene = Scene(board, Art(::picture), ::write)
        val view = DecksView(this, board, scene)
        setContentView(view)
        front = FrontScreen(this, scope, ::say) { screen ->
            ClubView(screen, Club(board, scene.party, picture("dancers"), ::write), display!!, settings.getBoolean("clubOver", false)) { settings.edit().putBoolean("clubOver", it).apply() }
        }
        scope.launch {
            WindowInfoTracker.getOrCreate(this@MainActivity).windowLayoutInfo(this@MainActivity).collect { info ->
                view.crease = info.displayFeatures.filterIsInstance<FoldingFeature>()
                    .firstOrNull { it.state == FoldingFeature.State.HALF_OPENED && it.orientation == FoldingFeature.Orientation.HORIZONTAL }?.bounds
            }
        }
        load(0, builtIn[0])
        load(1, builtIn[1])
    }

    override fun onStart() {
        super.onStart()
        picking = false
        getSystemService(AudioManager::class.java).requestAudioFocus(focus)
        speaker.start()
        front.resume()
    }

    override fun onStop() {
        front.pause()
        if (clip >= 0) { clipJob?.cancel(); endClip() }
        if (!picking) {
            stopDecks()
            mixer.replay.playing = false
            recorder.stopAndWait()
            speaker.stop()
            getSystemService(AudioManager::class.java).abandonAudioFocusRequest(focus)
        }
        super.onStop()
    }

    override fun onDestroy() {
        speaker.stop()
        closeMic()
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

    private fun stopDecks() = mixer.decks.forEach { it.playing = false }

    private fun refresh() {
        all = library.songs() + builtIn
        lastMix = library.lastRecording()
    }

    override val recorded get() = recorder.seconds
    override val hasRecording get() = lastMix != null

    private val micAllowed get() = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    override val micOn get() = wantsMic
    override val voice get() = (clipMic ?: recorder.mic)?.level ?: 0f

    override val club get() = front.wanted
    override fun toggleClub() {
        front.toggle()
        if (front.wanted && !settings.getBoolean("clubTip", false)) {
            settings.edit().putBoolean("clubTip", true).apply()
            say("Is the club upside down? Tap the front screen to turn it over")
        }
    }

    override var lights = false
        private set
    /** The frame of light only lights a room on a bright screen. */
    override fun toggleLights() {
        lights = !lights
        window.attributes = window.attributes.apply { screenBrightness = if (lights) 1f else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE }
    }

    override var clip = -1
        private set
    private var clipMic: Mic? = null
    private var clipFrom = 0L
    private var clipJob: Job? = null
    override val listening get() = clip >= 0 && (clipMic?.let { it.heard > clipFrom } ?: true)

    override fun startClip(i: Int) {
        if (wantsMic && !micAllowed) { requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), ASK_MIC_CLIP); return }
        if (clipJob?.isActive == true) return // still putting the last one away
        if (wantsMic) {
            val mic = recorder.mic ?: Mic(this, speaker.rate)
            if (!mic.works) { say("The mic didn't open. Turn MIC off to record a bit of the song instead."); return }
            clipMic = mic
            clipFrom = mic.heard
            mixer.clips.hushMusic = mic.hearsSpeaker
        } else mixer.clips.startTape(speaker.rate)
        clip = i
        clipJob = scope.launch { delay(Clip.LONGEST * 1000L - 300); endClip() }
    }

    override fun stopClip() {
        if (clip < 0) return
        clipJob?.cancel()
        // the last word is still on its way from the mic
        clipJob = scope.launch { if (clipMic != null) delay(160); endClip() }
    }

    private fun endClip() {
        val i = clip
        val mic = clipMic
        clip = -1
        clipMic = null
        mixer.clips.hushMusic = false
        val made = if (mic == null) mixer.clips.stopTape(speaker.rate) else {
            val from = maxOf(clipFrom, mic.heard - Clip.LONGEST * speaker.rate + speaker.rate / 10)
            val voice = FloatArray((mic.heard - from).toInt().coerceAtLeast(0)) { mic.sample(from + it) }
            if (mic !== recorder.mic) mic.close()
            Clip.ofVoice(voice, speaker.rate)
        }
        if (made == null) { say(if (mic == null) "Hold it a little longer" else "I didn't hear anything. Hold it while you talk."); return }
        mixer.clips[i] = made
        reader.execute { runCatching { clipStore.save(i, made) } }
    }

    override fun clearClip(i: Int) { mixer.clips[i] = null; clipStore.clear(i) }

    override fun record() {
        if (recorder.seconds >= 0) recorder.stop()
        else if (wantsMic && !micAllowed) { recordAfterAsking = true; requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), ASK_MIC) }
        else startRecording()
    }

    private fun startRecording() {
        if (wantsMic) openMic()
        recorder.start(library.newRecording(), speaker.rate, speaker.burst)
    }

    override fun toggleMic() {
        setMic(!wantsMic)
        if (wantsMic && !micAllowed) requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), ASK_MIC)
        else if (recorder.seconds >= 0) { if (wantsMic) openMic() else closeMic() }
    }

    private fun setMic(on: Boolean) { wantsMic = on; settings.edit().putBoolean("mic", on).apply() }

    private fun openMic() {
        val mic = Mic(this, speaker.rate)
        if (mic.works) recorder.mic = mic else say("The mic didn't open, so this records the music only")
    }

    private fun closeMic() { recorder.mic?.close(); recorder.mic = null }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        if (requestCode == ASK_MIC_CLIP) { say(if (micAllowed) "Now hold it and talk" else "To use your voice, allow the mic for DJ Decks in the phone's settings"); return }
        if (requestCode != ASK_MIC) return
        val go = recordAfterAsking
        recordAfterAsking = false
        if (!micAllowed) {
            setMic(false)
            say(if (go) "Recording the music only" else "To use the mic, allow it for DJ Decks in the phone's settings")
        } else if (recorder.seconds >= 0) openMic()
        if (go) startRecording()
    }

    private fun recorded(file: File?) {
        closeMic()
        val mix = file?.let(library::keep)
        refresh()
        say(if (mix != null) "Saved as ${mix.title}. Tap MIX to hear it, or find it in SONGS." else "That recording didn't work")
    }

    override fun replay() {
        val player = mixer.replay
        if (player.playing) { player.playing = false; return }
        val file = lastMix?.file ?: return
        say("Opening ${lastMix?.title}…")
        reader.execute {
            val track = runCatching { AudioFile.readFile(file) {}.let { Track(file.nameWithoutExtension, it.pcm, it.rate, 120.0, 0.0, 1, false, 0) } }
            runOnUiThread {
                track.onSuccess { stopDecks(); player.load(it); player.play() }.onFailure { Log.w("DjDecks", "could not replay", it); say("Could not open that recording") }
            }
        }
    }

    override fun load(deck: Int, song: Song) = put(deck) { progress ->
        val file = song.file
        if (file == null) ready.getOrPut(song) {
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
    private fun put(deck: Int, read: (progress: (Int) -> Unit) -> Track) {
        val ask = ++asked[deck]
        board.busy[deck] = "LOADING"
        reader.execute {
            val result = runCatching { read { if (asked[deck] == ask) board.busy[deck] = "LOADING $it%" } }
            runOnUiThread {
                if (asked[deck] != ask) return@runOnUiThread
                board.busy[deck] = null
                result.onSuccess { mixer.decks[deck].load(it); board.happened(Board.Moment.LOAD, SystemClock.uptimeMillis()) }.onFailure {
                    Log.w("DjDecks", "could not read the song", it)
                    say(if (it is OutOfMemoryError) "That file is too big" else "Could not open that file")
                }
            }
        }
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

    private companion object { const val ASK_MIC = 7; const val ASK_MIC_CLIP = 8 }
}
