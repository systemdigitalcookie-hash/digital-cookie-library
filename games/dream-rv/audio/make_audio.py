"""Makes every sound and the music from scratch: python3 audio/make_audio.py (needs numpy and soundfile).

Nothing here is sampled or copied, so there is no licence to keep track of.
"""
import pathlib
import numpy as np
import soundfile

RATE = 44100
OUT = pathlib.Path(__file__).parent.parent / "app/src/main/assets/sound"
rng = np.random.default_rng(3)


def seconds(n):
    return np.arange(int(n * RATE)) / RATE


def mix(*parts):
    """Adds (start time, sound) pairs together."""
    out = np.zeros(max(int(at * RATE) + len(s) for at, s in parts))
    for at, s in parts:
        i = int(at * RATE)
        out[i:i + len(s)] += s
    return out


def band(x, low, high):
    """Keeps the part of a sound between two pitches, with soft edges."""
    f = np.fft.rfftfreq(len(x), 1 / RATE)
    keep = 1 / (1 + (low / np.maximum(f, 1)) ** 4) / (1 + (f / high) ** 4)
    return np.fft.irfft(np.fft.rfft(x) * keep, len(x))


def noise(length, low, high):
    x = band(rng.standard_normal(int(length * RATE)), low, high)
    return x / np.abs(x).max()


def fall(length, speed):
    return np.exp(-seconds(length) * speed)


def ring(modes, length, attack=0.0015):
    """Something struck: each mode is (pitch, loudness, how fast it dies away)."""
    t = seconds(length)
    x = sum(a * np.sin(2 * np.pi * f * t) * np.exp(-d * t) for f, a, d in modes)
    return x * np.minimum(1, t / attack)


def click(pitch=2600, loud=0.5):
    return loud * mix((0, noise(0.012, pitch * 0.5, pitch * 2) * fall(0.012, 420)), (0, ring([(pitch, 0.5, 260)], 0.02, 0.0004)))


def thock(pitch, loud=1.0, soft=1.0):
    """The deep, round knock that makes a good keyboard satisfying."""
    body = ring([(pitch, 1, 26 * soft), (pitch * 2.32, 0.35, 48 * soft), (pitch * 4.1, 0.16, 90)], 0.28)
    return loud * mix((0, body), (0, noise(0.02, 700, 4200) * fall(0.02, 260) * 0.28))


def sweep(length, start, end, loud=0.4, width=1.6):
    """Air moving: noise whose pitch slides."""
    out = np.zeros(int(length * RATE)); size = 2048; t = 0
    window = np.hanning(size)
    while t + size < len(out):
        middle = start * (end / start) ** (t / len(out))
        out[t:t + size] += noise(size / RATE, middle / width, middle * width)[:size] * window
        t += size // 2
    shape = np.sin(np.pi * np.minimum(1, np.arange(len(out)) / len(out))) ** 0.8
    return out / np.abs(out).max() * shape * loud


def slide(length, start, end, speed, curve=1.0):
    """A tone whose pitch slides."""
    t = seconds(length)
    f = start + (end - start) * (t / length) ** curve
    return np.sin(2 * np.pi * np.cumsum(f) / RATE) * np.exp(-speed * t) * np.minimum(1, t / 0.004)


def bells(pitches, length=1.1, gap=0.0):
    return mix(*[(i * gap, ring([(p, 0.7, 5), (p * 2.76, 0.28, 11), (p * 5.4, 0.1, 22)], length)) for i, p in enumerate(pitches)])


def pluck(pitch, length=1.4):
    """A plucked string (Karplus and Strong's method)."""
    n = int(RATE / pitch); line = band(rng.standard_normal(n), 60, 3500); out = np.empty(int(length * RATE))
    for i in range(len(out)):
        out[i] = line[i % n]
        line[i % n] = 0.4982 * (line[i % n] + line[(i + 1) % n])
    return out / np.abs(out).max()


# Opening takes 0.7 s on the screen, so the last knock lands there.
END = 0.62


def ratchet(times, low, high):
    return [(t, click(low + (high - low) * i / len(times), 0.30)) for i, t in enumerate(times)]


SOUNDS = {
    "roof_open": mix((0, click(1900, 0.7)), (0.03, thock(230, 0.6)), (0.06, sweep(0.6, 350, 1300, 0.30)), (END, thock(170, 0.9))),
    "roof_close": mix((0, click(2300, 0.35)), (0, sweep(0.6, 1300, 320, 0.30)), (END, thock(125, 1.2)), (END + 0.07, click(1700, 0.6))),
    "deck_down": mix((0, click(1700, 0.7)), (0.05, sweep(0.55, 900, 260, 0.22)), (END - 0.03, thock(140, 1.1)), (END + 0.09, thock(165, 0.45)), (END + 0.15, thock(178, 0.2))),
    "deck_up": mix((0, thock(190, 0.45)), (0.05, sweep(0.55, 260, 900, 0.22)), (END, thock(155, 0.9)), (END + 0.06, click(2100, 0.8))),
    "door_open": mix((0, click(2400, 0.8)), (0.05, thock(260, 0.75)), (0.09, sweep(0.35, 500, 1100, 0.14))),
    "door_close": mix((0, sweep(0.5, 1100, 420, 0.14)), (END - 0.05, thock(120, 1.2)), (END + 0.01, click(1500, 0.7)), (END + 0.05, thock(210, 0.35))),
    "trunk_open": mix((0, click(1500, 0.9)), (0.02, thock(150, 0.8)), (0.08, sweep(0.6, 2600, 5200, 0.16)), (END + 0.05, thock(240, 0.35))),
    "trunk_close": mix((0, sweep(0.55, 4200, 1700, 0.13)), (END - 0.02, thock(98, 1.35)), (END + 0.05, click(1300, 0.8))),
    "awning_out": mix(*ratchet(0.62 * (np.linspace(0, 1, 17) ** 0.75), 1500, 2900), (0, sweep(0.65, 900, 2200, 0.16)), (END + 0.04, thock(260, 0.6))),
    "awning_in": mix(*ratchet(0.62 * (np.linspace(0, 1, 17) ** 1.3), 2900, 1500), (0, sweep(0.65, 2200, 900, 0.16)), (END + 0.04, thock(200, 0.7))),

    "wood": mix((0, thock(320, 1.0, 1.2)), (0, ring([(860, 0.3, 60)], 0.12))),
    "soft": mix((0, thock(105, 0.8, 1.6)), (0, noise(0.16, 200, 1500) * fall(0.16, 32) * 0.4)),
    "metal": ring([(640, 0.6, 14), (1490, 0.45, 18), (2710, 0.3, 24), (4300, 0.16, 38)], 0.5),
    "glass": ring([(1720, 0.7, 20), (3900, 0.35, 30), (6400, 0.15, 48)], 0.35),
    "panel": mix((0, thock(205, 1.0)), (0, ring([(520, 0.25, 36), (1130, 0.12, 60)], 0.2))),
    "rubber": mix((0, slide(0.24, 210, 95, 13, 0.6)), (0.0, noise(0.03, 200, 1200) * fall(0.03, 120) * 0.3)),
    "leaf": mix(*[(i * 0.028, noise(0.05, 2400 + 500 * (i % 3), 8500) * fall(0.05, 70) * (0.5 - 0.05 * i)) for i in range(7)]),
    "paper": mix((0, sweep(0.14, 2400, 5200, 0.6)), (0.12, noise(0.05, 900, 5000) * fall(0.05, 80) * 0.6), (0.13, thock(260, 0.35, 1.5))),
    "pot": ring([(980, 0.7, 24), (2230, 0.35, 34), (3610, 0.14, 50)], 0.32),
    "switch": mix((0, click(2900, 0.9)), (0.055, click(2100, 0.7)), (0.055, thock(420, 0.3, 1.8))),
    "chime": bells([1318.5, 1760.0], 0.9, 0.07),

    "horn": sum(np.tanh(2.2 * np.sin(2 * np.pi * p * seconds(0.42))) for p in (392.0, 493.9)) * np.concatenate([np.full(int(0.13 * RATE), 1.0), np.zeros(int(0.07 * RATE)), np.full(int(0.42 * RATE) - int(0.13 * RATE) - int(0.07 * RATE), 1.0)]),
    "guitar": mix(*[(i * 0.035, pluck(p) * 0.6) for i, p in enumerate((130.8, 164.8, 196.0, 261.6, 329.6, 392.0))]),
    "bell": mix((0, bells([2093.0], 0.8)), (0.11, bells([2093.0], 1.0) * 0.8)),
    "squeak": mix((0, slide(0.10, 900, 1500, 4)), (0.12, slide(0.13, 1450, 850, 9))),
    "fire": mix((0, noise(0.8, 150, 900) * np.hanning(int(0.8 * RATE)) * 0.35), *[(t, click(p, 0.6)) for t, p in zip(np.sort(rng.uniform(0.05, 0.7, 11)), rng.uniform(1100, 3200, 11))]),
    "water": mix(*[(t, slide(0.07, p, p * 1.9, 26, 1.4) * 0.8) for t, p in ((0, 520), (0.09, 760), (0.16, 610), (0.27, 900))]),
    "tv": mix((0, click(1900, 0.6)), (0.04, noise(0.22, 900, 7000) * fall(0.22, 11) * 0.35), (0.04, slide(0.2, 500, 1250, 8) * 0.3)),

    "lift": slide(0.11, 340, 760, 20, 0.7),
    "land": thock(150, 1.0, 1.3),
    "no": mix((0, slide(0.12, 240, 190, 16)), (0.12, slide(0.16, 190, 150, 15))),
    "turn": mix((0, click(2200, 0.6)), (0.045, click(2500, 0.6)), (0.09, thock(300, 0.5, 1.5))),
    "away": mix((0, slide(0.15, 720, 260, 15, 0.7)), (0.02, sweep(0.18, 2600, 700, 0.28))),
    "paint": mix((0, slide(0.13, 260, 620, 14, 1.6)), (0.0, noise(0.09, 400, 2600) * fall(0.09, 45) * 0.4), (0.10, slide(0.09, 620, 880, 26) * 0.6)),
    "tick": mix((0, click(3000, 0.55)), (0, thock(620, 0.22, 2.2))),
    "park": mix((0, sweep(0.28, 1500, 420, 0.22)), (0.22, thock(92, 1.3)), (0.36, thock(118, 0.45)), (0.50, bells([783.99, 1046.5], 0.9, 0.09) * 0.35)),
}

# Loudness each one is evened out to; the ones heard most often are quiet.
QUIET = {"tick": 0.16, "lift": 0.35, "chime": 0.4, "bell": 0.4, "horn": 0.4, "no": 0.4, "fire": 0.45, "leaf": 0.4, "squeak": 0.35, "glass": 0.45, "metal": 0.45}


# ---- Music: a slow, warm loop in C with electric piano, bass, kalimba and brushes

BEAT = 60 / 74


def hertz(note):
    return 440 * 2 ** ((note - 69) / 12)


def piano(note, length, loud):
    t = seconds(length + 1.2); f = hertz(note)
    bite = 1.5 * loud * np.exp(-3.5 * t) + 0.25
    x = np.sin(2 * np.pi * f * t + bite * np.sin(2 * np.pi * f * t)) + 0.10 * np.sin(2 * np.pi * f * 7 * t) * np.exp(-14 * t)
    release = np.where(t < length, 1, np.exp(-(t - length) * 4))
    return loud * x * np.exp(-0.9 * t) * release * np.minimum(1, t / 0.006)


def pad(note, length, loud):
    """A soft held note, two voices slightly apart, that swells and fades under everything else."""
    t = seconds(length + 1.5); f = hertz(note)
    x = sum(np.sin(2 * np.pi * f * d * t) + 0.18 * np.sin(4 * np.pi * f * d * t) for d in (0.9975, 1.0025))
    return loud * x * np.minimum(1, t / 0.9) * np.where(t < length, 1, np.exp(-(t - length) * 2.6))


def kalimba(note, loud):
    f = hertz(note)
    return loud * mix((0, ring([(f, 1, 4.2), (f * 2.01, 0.18, 8), (f * 5.9, 0.10, 32)], 1.7, 0.002)), (0, thock(f / 2, 0.08, 2)))


def bass(note, length, loud):
    t = seconds(length + 0.12); f = hertz(note)
    x = np.tanh(1.4 * (np.sin(2 * np.pi * f * t) + 0.25 * np.sin(4 * np.pi * f * t)))
    return loud * x * np.minimum(1, t / 0.012) * np.where(t < length, 1, np.exp(-(t - length) * 40)) * np.exp(-0.5 * t)


# Chord name: bass note, then the notes of the right hand
CHORDS = {
    "F": (41, (57, 60, 64, 67)), "Em": (40, (55, 59, 62, 67)), "Dm": (38, (53, 57, 60, 64)), "G": (43, (53, 57, 59, 64)),
    "C": (36, (55, 59, 62, 64)), "Am": (45, (55, 60, 64, 71)), "Gs": (43, (53, 57, 60, 62)), "Fm": (41, (56, 60, 63, 67)),
}
VERSE = ["F", "Em", "Dm", "C", "F", "Em", "Dm", "G"]
CHORUS = ["Am", "F", "C", "G", "F", "Em", "Dm", "Gs"]
# Tunes as (beat in the phrase, note); eight bars are 32 beats
TUNE = [(0, 76), (1.5, 79), (2, 76), (3.5, 74), (4, 71), (6, 74), (8, 72), (9.5, 74), (10, 77), (11.5, 76), (12, 72), (14.5, 67),
        (16, 69), (17.5, 72), (18, 76), (19.5, 74), (20, 79), (22, 76), (24, 74), (25.5, 72), (26, 69), (28, 71), (29.5, 74), (30.5, 67)]
LIFT = [(0, 84), (1, 83), (2, 79), (4, 81), (5.5, 79), (6, 76), (8, 79), (9.5, 76), (10, 74), (11.5, 76), (12, 74), (14, 71),
        (16, 72), (17.5, 76), (18, 81), (20, 79), (21.5, 78 - 2), (22, 74), (24, 77), (25.5, 76), (26, 74), (28, 72), (30, 74)]


def music():
    left, right = [], []

    def put(beat, sound, side=0.0):
        """side: -1 left to 1 right. Off beats lean late, for a lazy swing."""
        swing = 0.09 if abs(beat % 1 - 0.5) < 0.01 else 0
        at = 0.05 + (beat + swing) * BEAT + rng.uniform(0, 0.008)
        left.append((at, sound * (1 - max(0, side)))); right.append((at, sound * (1 + min(0, side))))

    def chords(start, names, loud):
        for bar, name in enumerate(names):
            low, notes = CHORDS[name]; b = start + bar * 4
            for i, n in enumerate(notes):
                put(b + 0.02 * i, piano(n, 2.4 * BEAT, 0.105 * loud), -0.35 + 0.23 * i)
                put(b + 2.5 + 0.02 * i, piano(n, 1.5 * BEAT, 0.075 * loud), -0.35 + 0.23 * i)
            for i, n in enumerate(notes[:3]): put(b, pad(n, 3.7 * BEAT, 0.022 * loud), -0.5 + 0.5 * i)
            put(b, bass(low, 1.7 * BEAT, 0.19 * loud)); put(b + 2.5, bass(low + (7 if bar % 2 else 0), 1.2 * BEAT, 0.17 * loud))

    def drums(start, bars):
        kick = slide(0.22, 105, 44, 15, 0.4) * 0.34
        brush = noise(0.20, 900, 5200) * fall(0.20, 24) * 0.075
        shake = noise(0.06, 5200, 11000) * np.hanning(int(0.06 * RATE)) * 0.030
        for bar in range(bars):
            b = start + bar * 4
            for beat in (0, 2.5): put(b + beat, kick)
            for beat in (1, 3): put(b + beat, brush, 0.15)
            for half in range(8): put(b + half / 2, shake * (1 if half % 2 else 0.55), -0.4)

    def tune(start, notes, loud=0.19):
        for beat, n in notes: put(start + beat, kalimba(n, loud * rng.uniform(0.85, 1.05)), 0.3)

    chords(0, ["C", "Gs"], 0.8)
    chords(8, VERSE, 0.95); drums(8, 8)
    chords(40, VERSE, 1); drums(40, 8); tune(40, TUNE)
    chords(72, CHORUS, 1); drums(72, 8); tune(72, LIFT, 0.17)
    chords(104, VERSE, 0.95); drums(104, 7); tune(104, TUNE[:12], 0.16)
    chords(136, ["F", "Fm"], 0.8); tune(136, [(0, 81), (1, 79), (2, 76), (4, 80), (5, 79), (6, 75)], 0.10)
    put(144, sum(piano(n, 3.5 * BEAT, 0.09) for n in (36, 55, 59, 62, 64))); tune(144, [(0.5, 76), (1, 79), (1.5, 84)], 0.09)

    length = max(int(at * RATE) + len(s) for at, s in left + right) + RATE
    sides = np.zeros((2, length))
    for side, notes in enumerate((left, right)):
        for at, s in notes: sides[side, int(at * RATE):int(at * RATE) + len(s)] += s

    # A small wooden room, and the faint crackle of a record
    t = seconds(1.5)
    for side in range(2):
        room = band(rng.standard_normal(len(t)), 250, 3800) * np.exp(-4.6 * t); room /= np.sqrt((room ** 2).sum())
        size = length + len(t)
        wet = np.fft.irfft(np.fft.rfft(sides[side], size) * np.fft.rfft(room, size), size)[:length]
        sides[side] = band(sides[side] + 0.22 * wet, 30, 7500)
    dust = np.zeros(length)
    for at in rng.integers(0, length - 400, int(length / RATE * 5)): dust[at:at + 60] += rng.uniform(0.002, 0.008) * noise(60.5 / RATE, 1500, 8000)
    sides += dust
    fade = int(1.5 * RATE); sides[:, -fade:] *= np.linspace(1, 0, fade)
    return sides.T


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for name, x in SOUNDS.items():
        x = x / np.abs(x).max() * QUIET.get(name, 0.6)
        tail = min(len(x), int(0.01 * RATE)); x[-tail:] *= np.linspace(1, 0, tail)
        soundfile.write(OUT / f"{name}.ogg", x, RATE, format="OGG", subtype="VORBIS")
    song = music()
    song *= 0.5 / np.abs(song).max()
    with soundfile.SoundFile(OUT / "music.ogg", "w", RATE, 2, format="OGG", subtype="VORBIS", compression_level=0.75) as f:
        for i in range(0, len(song), RATE): f.write(song[i:i + RATE])
    print(f"{len(SOUNDS)} sounds, {len(song) / RATE:.0f} s of music")
