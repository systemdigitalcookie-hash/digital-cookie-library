"""Draws the pixel art: the scene, the DJ (see make_dj.py), the record labels and the app icon. All original, all from shapes here."""
from pathlib import Path
import numpy as np
import make_dj
from PIL import Image, ImageDraw

ROOT = Path(__file__).parent.parent / "app/src/main"
OUT = ROOT / "assets"
INK = "#2a1b5e"
rng = np.random.default_rng(3)


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))


def sky(w=920, h=520):
    """The scene behind the DJ is drawn twice as fine as the decks: sky and sun, clouds, city, as three layers."""
    bands = ["#3b5bdb", "#4f86f0", "#63b6f7", "#86dcf8", "#b9c6fb", "#e3b3f7", "#ff9fd6", "#ff86c0"]
    bayer = np.array([[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]) / 16
    y = np.arange(h)[:, None] / h * (len(bands) - 1)
    frac = (y - np.floor(y) - .3) / .4
    index = np.floor(y).astype(int) + (frac > np.tile(bayer, (h // 4 + 1, w // 4 + 1))[:h, :w])
    im = Image.fromarray(np.array([rgb(b) for b in bands], "u1")[index.clip(0, len(bands) - 1)])
    d = ImageDraw.Draw(im)
    for _ in range(90):
        x, yy, r = int(rng.integers(0, w)), int(rng.integers(0, 230)), int(rng.choice([0, 0, 0, 1, 2, 3]))
        d.line((x - r, yy, x + r, yy), "#ffffff"); d.line((x, yy - r, x, yy + r), "#ffffff")
    cx, cy, r = w // 2, 300, 168
    d.ellipse((cx - r - 7, cy - r - 7, cx + r + 7, cy + r + 7), "#ffd0ec")
    d.ellipse((cx - r - 2, cy - r - 2, cx + r + 2, cy + r + 2), "#ffffff")
    d.ellipse((cx - r, cy - r, cx + r, cy + r), "#ff5fb4")
    d.pieslice((cx - r, cy - r, cx + r, cy + r), 180, 300, "#ff7cc6")
    d.arc((cx - r + 8, cy - r + 8, cx + r - 8, cy + r - 8), 200, 262, "#ffc9e9", 4)
    for i, yy in enumerate(range(cy + 6, cy + r, 19)):
        d.rectangle((cx - r, yy, cx + r, yy + 2 + i), "#ffb4de")
    return im


def clouds(w=920, h=340):
    """Drifts sideways for ever, so the right edge runs on into the left."""
    im = Image.new("RGBA", (w, h))
    for x, yy, s in [(90, 150, 2.2), (760, 110, 2.5), (250, 262, 1.5), (640, 250, 1.8), (455, 90, 1.3), (880, 290, 1.9)]:
        puffs = [(-34, 5, 8), (-24, 0, 12), (-10, -8, 15), (7, -12, 18), (24, -4, 14), (38, 3, 9), (47, 6, 5)]
        for wrap in (-w, 0, w):
            layer = Image.new("RGBA", im.size); c = ImageDraw.Draw(layer)
            for colour, dx, dy, grow in (("#8f9bf5", 0, 0, 0), ("#b9c6ff", -1, -3, -1), ("#ffffff", -2, -8, -3), ("#ffe3f4", 0, 0, None)):
                for px, py, pr in puffs:
                    if grow is None:   # a pink glint of sun on top of the bigger puffs
                        if pr > 13:
                            q = (pr - 4) * s
                            c.arc((wrap + x + px * s - q, yy + py * s - q - 8, wrap + x + px * s + q, yy + py * s + q - 8), 290, 350, "#ffc4e6", 2)
                        continue
                    q = pr * s + grow * s / 2
                    c.ellipse((wrap + x + (px + dx) * s - q, yy + py * s - q + dy, wrap + x + (px + dx) * s + q, yy + py * s + q + dy), colour)
            c.rectangle((0, yy + 9 * s, w, h), (0, 0, 0, 0))
            im.alpha_composite(outlined(layer))
    return im


def city(w=920, h=190):
    im = Image.new("RGBA", (w, h)); d = ImageDraw.Draw(im)
    for base, body, edge, lit, dark, line in ((66, "#a58cf5", "#c3b0ff", "#ffe3f4", "#8f76e6", "#6a4fc8"), (100, "#7362e2", "#9587f7", "#ffd0ec", "#5f4fce", INK),
                                              (136, "#3f3bb5", "#5b58da", "#8ff0ff", "#332f9c", INK)):
        x = -8
        while x < w:
            bw, top = int(rng.integers(34, 78)), base - int(rng.integers(0, 62))
            d.rectangle((x, top, x + bw, h), body, line)
            d.line((x + 1, top + 1, x + bw - 1, top + 1), edge); d.line((x + 1, top + 1, x + 1, h), edge)
            d.rectangle((x + bw - 8, top + 1, x + bw - 1, h), dark)
            roof = rng.random()
            if roof < .3:
                m = x + bw // 2
                d.line((m, top - 18, m, top), line); d.line((m - 4, top - 10, m + 4, top - 10), line)
                d.rectangle((m - 1, top - 20, m + 1, top - 18), "#ff5fb4")
            elif roof < .55:
                d.rectangle((x + 8, top - 8, x + 24, top), dark, line)
            elif roof < .68 and bw > 50:   # a heart-pink sign
                d.rectangle((x + 10, top - 14, x + bw - 16, top - 3), "#ff5fb4", line)
                d.line((x + 14, top - 9, x + bw - 20, top - 9), "#ffd0ec", 2)
            for wy in range(top + 8, h, 11):
                for wx in range(x + 7, x + bw - 14, 9):
                    if rng.random() < .5:
                        d.rectangle((wx, wy, wx + 4, wy + 5), lit if rng.random() < .8 else "#ffffff")
                        d.line((wx, wy + 5, wx + 4, wy + 5), edge)
                    elif rng.random() < .5:
                        d.rectangle((wx, wy, wx + 4, wy + 5), dark)
            x += bw + int(rng.integers(-4, 6))
    return im


def outlined(layer, colour=INK):
    """Adds a one-pixel ink line round everything drawn on a transparent layer."""
    a = np.array(layer)
    solid = a[..., 3] > 0
    edge = np.zeros_like(solid)
    for dy, dx in ((0, 1), (0, -1), (1, 0), (-1, 0)):
        edge |= np.roll(np.pad(solid, 1), (dy, dx), (0, 1))[1:-1, 1:-1]
    a[edge & ~solid] = (*rgb(colour), 255)
    return Image.fromarray(a)


class Sheet:
    def __init__(self, w, h):
        self.im = Image.new("RGBA", (w, h))

    def part(self, draw, line=INK):
        layer = Image.new("RGBA", self.im.size)
        draw(ImageDraw.Draw(layer))
        self.im.alpha_composite(outlined(layer, line) if line else layer)


def label(kind):
    """A 44-pixel record label."""
    s = Sheet(46, 46)
    base, light, art = [("#ff4fa8", "#ffb0dc", "#ffffff"), ("#35c9f5", "#b8f3ff", "#ff4fa8"),
                        ("#6a4df0", "#b6a2ff", "#ffe36e"), ("#5b8dff", "#c5dcff", "#ffffff"), ("#ff86c0", "#fff0fa", "#5a2ec8"),
                        ("#35339f", "#8eb8ff", "#ffe36e"), ("#b9a2ff", "#f0e8ff", "#ff4fa8")][kind]
    s.part(lambda d: d.ellipse((1, 1, 44, 44), base))

    def motif(d):
        d.pieslice((1, 1, 44, 44), 150, 240, light)
        d.arc((4, 4, 41, 41), 0, 360, light)
    s.part(motif, None)

    def sign(d):
        if kind == 0:      # fish
            d.ellipse((12, 7, 28, 16), art); d.polygon([(27, 11), (34, 7), (34, 16)], art); d.point((16, 10), INK)
        elif kind == 1:    # soda can
            d.rectangle((18, 6, 27, 17), art); d.rectangle((18, 10, 27, 12), "#ffffff")
        elif kind == 2:    # moon
            d.ellipse((16, 5, 29, 18), art); d.ellipse((20, 3, 32, 15), (0, 0, 0, 0))
        elif kind == 3:    # raindrop
            d.polygon([(22, 4), (27, 12), (17, 12)], art); d.ellipse((17, 9, 27, 18), art)
        elif kind == 5:    # star
            d.polygon([(22, 3), (25, 9), (31, 9), (26, 13), (28, 19), (22, 15), (16, 19), (18, 13), (13, 9), (19, 9)], art)
        elif kind == 6:    # cat
            d.ellipse((14, 7, 30, 19), art); d.polygon([(14, 13), (14, 4), (21, 8)], art); d.polygon([(30, 13), (30, 4), (23, 8)], art)
            d.line((18, 11, 18, 13), INK); d.line((26, 11, 26, 13), INK)
        else:              # heart
            d.ellipse((15, 6, 23, 14), art); d.ellipse((22, 6, 30, 14), art); d.polygon([(15, 11), (30, 11), (22, 19)], art)
    s.part(sign)
    s.part(lambda d: (d.rectangle((11, 31, 34, 32), light), d.rectangle((15, 35, 30, 36), light)), None)
    s.part(lambda d: d.ellipse((20, 20, 25, 25), "#e9ecff"))
    return s.im


def icon(parts):
    """Adaptive icon layers."""
    bg = sky().crop((300, 110, 620, 430))
    fg = Image.new("RGBA", (320, 320))
    for name in ("dj-back", "dj-body", "dj-open"):
        fg.alpha_composite(parts[name], (32, 52))
    for name, im in (("icon_back", bg), ("icon_front", fg)):
        folder = ROOT / "res/drawable-nodpi"; folder.mkdir(parents=True, exist_ok=True)
        im.resize((640, 640), Image.NEAREST).save(folder / f"{name}.png", optimize=True)


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    parts = make_dj.parts()
    icon(parts)
    labels = Image.new("RGBA", (46 * 7, 46))
    for k in range(7):
        labels.paste(label(k), (46 * k, 0))
    for name, im in {"sky": sky(), "clouds": clouds(), "city": city(), "labels": labels, **parts}.items():
        im.save(OUT / f"{name}.png", optimize=True)
