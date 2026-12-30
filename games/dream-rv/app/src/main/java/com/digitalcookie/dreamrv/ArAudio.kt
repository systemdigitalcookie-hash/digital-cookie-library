package com.digitalcookie.dreamrv

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.SoundPool
import kotlin.random.Random

/** The music, and the sounds of touching things. Each can be turned off, and the choice is kept. */
class ArAudio(private val context: Context, private val store: Store) {
    private val manager = context.getSystemService(AudioManager::class.java)
    private val kind = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
    private val pool = SoundPool.Builder().setMaxStreams(8).setAudioAttributes(kind).build()
    private val loaded = Sound.entries.associateWith { sound -> context.assets.openFd(sound.file).use { pool.load(it, 1) } }
    private var player: MediaPlayer? = null
    private var visible = false

    /** Asked for so that music pauses for a call and comes back after it. */
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).setAudioAttributes(kind)
        .setOnAudioFocusChangeListener { change ->
            when (change) {
                AudioManager.AUDIOFOCUS_GAIN -> if (visible && music) player?.start()
                AudioManager.AUDIOFOCUS_LOSS, AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> player?.pause()
            }
        }.build()

    @Volatile var sounds = store.loadSwitch("sounds")
        set(on) { field = on; store.saveSwitch("sounds", on) }

    var music = store.loadSwitch("music")
        set(on) { field = on; store.saveSwitch("music", on); if (on) startMusic() else stopMusic() }

    /** Can be called from any thread. Each touch sounds a little different, as real things do. */
    fun play(sound: Sound, pitch: Float) {
        if (sounds) pool.play(loaded.getValue(sound), 1f, 1f, 1, 0, pitch * (0.96f + 0.08f * Random.nextFloat()))
    }

    fun show() { visible = true; if (music) startMusic() }
    fun hide() { visible = false; stopMusic() }
    fun close() { hide(); player?.release(); player = null; pool.release() }

    private fun startMusic() {
        // Whatever the player is already listening to keeps playing.
        if (player?.isPlaying == true || manager.isMusicActive) return
        if (manager.requestAudioFocus(focus) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return
        val ready = player ?: MediaPlayer().apply {
            setAudioAttributes(kind)
            context.assets.openFd("sound/music.ogg").use { setDataSource(it) }
            isLooping = true
            setVolume(0.55f, 0.55f)
            prepare()
        }.also { player = it }
        ready.start()
    }

    private fun stopMusic() {
        if (player?.isPlaying == true) player?.pause()
        manager.abandonAudioFocusRequest(focus)
    }
}
