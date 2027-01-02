# DJ Decks

Two record decks for a foldable Android phone, in pixel art. Spin and scratch the records, mix with the
crossfader, a volume fader and a bass knob for each side, and bring in your own sound files with SONGS, IMPORT SONGS.
Loops, a remembered cue spot, AUTO BPM for both decks, and two VOICE buttons: hold one and talk, with the music paused meanwhile, then press it to hear that over the songs. A song plays as soon as it is picked; + in the list lines songs up, and the next one waits on the free deck until the music runs out. CLUB puts a night club on the front screen: hold to gather the crowd, draw a circle for a dance circle, flick somebody into the air, swipe a wave, spin the ball. Two fingers held still turn it over. LEARN teaches mixing in five short lessons on the real decks, with the app's own songs, and puts everything back afterwards. Files are copied into the app and stay in its list. Nothing leaves the phone: the app has no internet permission.

Opened flat, the decks sit under the waves. Half folded like a laptop, the waves stand on the top half and
everything you press lies on the bottom one.

- `Mixer.kt` is the sound: a deck is a motor, a hand and a needle. SYNC makes one deck follow the other.
- `Effects.kt` is the square pad: echo, mini loop and filter. Sideways picks the length, up makes it stronger.
- `Dj.kt` decides how the DJ feels about what the decks are doing.
- `Board.kt` is what fingers do, `Layout.kt` where things are, `Scene.kt` how it looks.
- `android/` is everything that needs a phone.
- `tools/make_music.py` and `tools/make_art.py` (with `make_dj.py`) make the four tracks and all the pictures. They are original
  and made by these scripts alone (they need numpy, Pillow and ffmpeg).

Build: `gradle assembleDebug`. `app/debug.keystore` is a throwaway test key, kept here so that a new build
installs over the old one.
