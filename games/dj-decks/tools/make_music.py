"""Writes the four built-in tracks. Everything is synthesised here: no samples, no one else's music.

All share one key and one chord loop, and each is tuned in proportion to its tempo, so any two
are in tune with each other once SYNC has matched their speed.
"""
import subprocess, sys
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path
import numpy as np

SR = 48000
OUT = Path(__file__).parent.parent / "app/src/main/assets"
rng = np.random.default_rng(7)
CHORDS = [[57, 60, 64, 67], [53, 57, 60, 64], [48, 55, 59, 64], [55, 59, 62, 65]]  # Am7 Fmaj7 Cmaj7 G
ROOTS = [33, 29, 36, 31]
PENTA = [69, 72, 74, 76, 79, 81]


class Song:
    def __init__(self, bpm, bars):
        self.bpm, self.bars = bpm, bars
        self.beat = 60 / bpm
        self.n = round(bars * 4 * self.beat * SR)
        self.bus = {k: np.zeros((self.n, 2)) for k in ("drums", "music")}
        self.kicks = []

    def hz(self, note):
        return 440 * 2 ** ((note - 69) / 12) * self.bpm / 120

    def put(self, bus, beat, sound, gain=1.0, pan=0.0):
        start = round(beat * self.beat * SR) % self.n
        index = (start + np.arange(len(sound))) % self.n  # tails wrap round, so the loop is seamless
        self.bus[bus][index, 0] += sound * gain * np.cos((pan + 1) * np.pi / 4)
        self.bus[bus][index, 1] += sound * gain * np.sin((pan + 1) * np.pi / 4)

    def t(self, beats):
        return np.arange(int(beats * self.beat * SR)) / SR


def env(t, attack, decay, length=None, release=0.03):
    e = np.minimum(t / attack, 1) * np.exp(-t / decay)
    end = t[-1] if length is None else length
    return e * np.clip((end - t) / release, 0, 1)


def saw(f, t, partials=12, bright=1.0):
    top = min(partials, int(16000 / f))
    return sum(np.sin(2 * np.pi * f * k * t + k) / k ** (1 + 0.6 * (1 - bright)) for k in range(1, top + 1)) * 0.6


def square(f, t, partials=9):
    return sum(np.sin(2 * np.pi * f * k * t) / k for k in range(1, partials + 1, 2) if f * k < 16000)


def kick(s, punch=1.0):
    t = np.arange(int(.32 * SR)) / SR
    phase = 2 * np.pi * (48 * t + 120 * .035 * (1 - np.exp(-t / .035)))
    return np.sin(phase) * env(t, .001, .13) * 1.1 + rng.normal(size=len(t)) * np.exp(-t / .003) * .15 * punch


def noise(length, decay, low):
    t = np.arange(int(length * SR)) / SR
    x = np.fft.rfft(rng.normal(size=len(t)))
    f = np.fft.rfftfreq(len(t), 1 / SR)
    x *= 1 / (1 + (low / np.maximum(f, 1)) ** 4)
    y = np.fft.irfft(x, len(t))
    return y / np.abs(y).max() * env(t, .001, decay)


def clap(s):
    y = noise(.3, .07, 1100)
    for delay in (.011, .022):
        d = int(delay * SR)
        y[d:] += .6 * noise(.3, .05, 1100)[:len(y) - d]
    return y * .5


def snare(s):
    t = np.arange(int(.25 * SR)) / SR
    return noise(.25, .07, 1800)[:len(t)] * .5 + np.sin(2 * np.pi * 185 * t) * np.exp(-t / .05) * .5


def epiano(s, note, beats, soft=1.0):
    t = s.t(beats)
    f = s.hz(note)
    return np.sin(2 * np.pi * f * t + 1.2 * soft * np.exp(-t / .25) * np.sin(2 * np.pi * f * 2 * t)) * env(t, .004, .9)


def pad(s, note, beats):
    t = s.t(beats)
    f = s.hz(note)
    return (saw(f * .997, t, 8, .2) + saw(f * 1.003, t, 8, .2)) * .5 * np.minimum(t / .15, 1) * np.clip((t[-1] - t) / .2, 0, 1)


def bass(s, note, beats, kind):
    t = s.t(beats)
    f = s.hz(note)
    body = {"round": np.sin(2 * np.pi * f * t) + .25 * np.sin(4 * np.pi * f * t),
            "funk": saw(f, t, 7, .5), "chip": square(f, t, 9) * .6}[kind]
    return body * env(t, .004, .5)


def lead(s, note, beats, kind):
    t = s.t(beats)
    f = s.hz(note) * (1 + .004 * np.sin(2 * np.pi * 5.5 * t) * np.minimum(t / .25, 1))
    phase = 2 * np.pi * np.cumsum(f) / SR if np.ndim(f) else 2 * np.pi * f * t
    if kind == "chip":
        y = sum(np.sin(phase * k) / k for k in (1, 3, 5, 7))
    elif kind == "bell":
        y = np.sin(phase + 1.5 * np.exp(-t / .3) * np.sin(phase * 3.5))
    else:
        y = sum(np.sin(phase * k) / k ** 1.5 for k in range(1, 8))
    return y * env(t, .006, .45)


def melody(seed, density):
    """A two-bar phrase on a 16-step grid that answers itself: (step, note, length in steps)."""
    r = np.random.default_rng(seed)
    notes, i = [], 2
    for step in range(32):
        if r.random() < (density if step % 2 == 0 else density * .35):
            i = int(np.clip(i + r.integers(-2, 3), 0, len(PENTA) - 1))
            notes.append((step, PENTA[i], int(r.choice([1, 2, 2, 3]))))
    return notes


def finish(s, name, duck, drive=1.1, lofi=False):
    """Duck the music under the kick, add a short echo, and set the level."""
    gain = np.ones(s.n)
    hold = int(s.beat * SR * .9)
    shape = 1 - duck * np.exp(-np.arange(hold) / SR / .11)
    for beat in s.kicks:
        start = round(beat * s.beat * SR)
        end = min(start + hold, s.n)
        gain[start:end] = np.minimum(gain[start:end], shape[:end - start])
    music = s.bus["music"] * gain[:, None]
    step = round(s.beat * .75 * SR)
    wet = music.copy()
    for k, g in ((1, .28), (2, .13)):
        wet += np.roll(music[:, ::-1] if k % 2 else music, step * k, axis=0) * g
    mix = s.bus["drums"] + wet
    if lofi:
        spectrum = np.fft.rfft(mix, axis=0)
        f = np.fft.rfftfreq(s.n, 1 / SR)
        mix = np.fft.irfft(spectrum / (1 + (f[:, None] / 5200) ** 4), s.n, axis=0)
        mix += rng.normal(size=mix.shape) * .0035
    mix = np.tanh(mix / np.percentile(np.abs(mix), 99.5) * drive * .8)
    mix *= .89 / np.abs(mix).max()
    OUT.mkdir(parents=True, exist_ok=True)
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-f", "f32le", "-ar", str(SR), "-ac", "2", "-i", "-",
                    "-c:a", "libvorbis", "-q:a", "4", str(OUT / f"{name}.ogg")],
                   input=mix.astype("<f4").tobytes(), check=True)
    return f"{name}: {s.n / SR:.1f} s, rms {np.sqrt((mix ** 2).mean()):.3f}"


BARS = 40
# which parts play, per 4-bar block: d drums, h hats, b bass, c chords, l lead
PLAN = ["dh", "dhb", "dhbc", "dhbcl", "dhbcl", "cl", "hbc", "dhbcl", "dhbcl", "dhb"]


def build(name, bpm, style):
    s = Song(bpm, BARS)
    tune = melody(style["seed"], style["density"])
    K, C, S = kick(s), clap(s), snare(s)
    for bar in range(BARS):
        parts, b0, chord, root = PLAN[bar // 4], bar * 4, CHORDS[bar % 4], ROOTS[bar % 4]
        if "d" in parts:
            for b in style["kick"]:
                s.put("drums", b0 + b, K, .95)
                s.kicks.append(b0 + b)
            for b in (1, 3):
                s.put("drums", b0 + b, C if style["clap"] else S, .55)
            if bar % 4 == 3:
                for b in (3.5, 3.75):
                    s.put("drums", b0 + b, S, .35)
        if "h" in parts:
            for i in range(16 if style["hats"] == 16 else 8):
                beat = i * (4 / style["hats"])
                late = style["swing"] if i % 2 else 0
                openhat = style["clap"] and beat % 1 == .5
                s.put("drums", b0 + beat + late, noise(.2, .07 if openhat else .018, 7000), .2 if openhat else .13, .25)
        if "b" in parts:
            for beat, up, length in style["bass"]:
                s.put("music", b0 + beat, bass(s, root + up, length, style["basskind"]), .5)
        if "c" in parts:
            for beat, length in style["stabs"]:
                for j, note in enumerate(chord):
                    sound = pad(s, note, length) if style["pad"] else epiano(s, note, length)
                    s.put("music", b0 + beat, sound, .15, (j - 1.5) * .35)
        if "a" in style and "c" in parts:
            for i in range(16):
                s.put("music", b0 + i / 4, lead(s, chord[i % 4] + 12 * (1 + (i // 4) % 2), .25, "chip"), .07, .5 if i % 2 else -.5)
        if "l" in parts and bar % 2 == 0:
            for step, note, length in tune:
                if (bar // 2) % 2 and step >= 24:
                    note = PENTA[1]
                s.put("music", b0 + step / 4, lead(s, note, length / 4 + .25, style["lead"]), .2, .1)
    return finish(s, name, style["duck"], lofi=style.get("lofi", False))


STYLES = {
    "neon-koi": (120, dict(seed=11, density=.5, kick=[0, 1, 2, 3], clap=True, hats=8, swing=0, pad=True,
                 bass=[(.5, 0, .4), (1.5, 0, .4), (2.5, 12, .4), (3.5, 7, .4)], basskind="funk",
                 stabs=[(0, 4)], lead="saw", duck=.75)),
    "rooftop-soda": (114, dict(seed=5, density=.55, kick=[0, 1, 2, 3], clap=True, hats=16, swing=.03, pad=False,
                     bass=[(0, 0, .6), (.75, 12, .2), (1.5, 0, .4), (2, 0, .5), (2.75, 7, .2), (3.25, 10, .2), (3.5, 12, .4)],
                     basskind="funk", stabs=[(.5, .5), (1.75, .5), (2.5, 1.2)], lead="bell", duck=.4)),
    "moon-arcade": (126, dict(seed=23, density=.6, kick=[0, 1, 2, 3], clap=False, hats=8, swing=0, pad=True, a=True,
                    bass=[(i / 2, 12 * (i % 2), .4) for i in range(8)], basskind="chip",
                    stabs=[(0, 4)], lead="chip", duck=.55)),
    "rainy-tape": (108, dict(seed=31, density=.4, kick=[0, 1.75, 2.5], clap=False, hats=8, swing=.08, pad=False,
                   bass=[(0, 0, 1.4), (1.75, 0, .6), (2.5, 7, 1)], basskind="round",
                   stabs=[(0, 2), (2.5, 1.5)], lead="bell", duck=.3, lofi=True)),
}

if __name__ == "__main__":
    with ProcessPoolExecutor(4) as pool:
        for line in pool.map(build, STYLES, *zip(*STYLES.values())):
            print(line)
