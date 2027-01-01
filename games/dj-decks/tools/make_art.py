"""Draws the pixel art: the sky, the DJ, the record labels and the app icon. All original, all from shapes here."""
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw

ROOT = Path(__file__).parent.parent / "app/src/main"
OUT = ROOT / "assets"
INK = "#2a1b5e"
rng = np.random.default_rng(3)


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))


def sky(w=460, h=260):
    bands = ["#3b5bdb", "#4f86f0", "#63b6f7", "#86dcf8", "#b9c6fb", "#e3b3f7", "#ff9fd6", "#ff86c0"]
    bayer = np.array([[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]) / 16
    y = np.arange(h)[:, None] / h * (len(bands) - 1)
    frac = (y - np.floor(y) - .35) / .3
    index = np.floor(y).astype(int) + (frac > np.tile(bayer, (h // 4 + 1, w // 4 + 1))[:h, :w])
    im = Image.fromarray(np.array([rgb(b) for b in bands], "u1")[index.clip(0, len(bands) - 1)])
    d = ImageDraw.Draw(im)
    for _ in range(46):
        x, yy = rng.integers(0, w), rng.integers(0, 110)
        d.point((x, yy), "#ffffff")
        if rng.random() < .25:
            d.line((x - 1, yy, x + 1, yy), "#ffffff"); d.line((x, yy - 1, x, yy + 1), "#ffffff")
    # a big candy sun with a glossy edge
    cx, cy, r = w // 2, 150, 84
    d.ellipse((cx - r - 3, cy - r - 3, cx + r + 3, cy + r + 3), "#ffd0ec")
    d.ellipse((cx - r, cy - r, cx + r, cy + r), "#ff5fb4")
    d.pieslice((cx - r, cy - r, cx + r, cy + r), 180, 300, "#ff7cc6")
    for i, yy in enumerate(range(cy + 4, cy + r, 11)):
        d.rectangle((cx - r, yy, cx + r, yy + 1 + i // 2), "#ffb4de")
    # clouds: puffs with a flat shaded belly
    for x, yy, s in [(40, 70, 1.1), (385, 52, 1.2), (110, 128, .8), (330, 120, .9), (440, 140, 1), (6, 150, 1)]:
        puffs = [(-26, 2, 12), (-12, -6, 15), (6, -10, 18), (24, -1, 13), (38, 4, 8)]
        layer = Image.new("RGBA", im.size); c = ImageDraw.Draw(layer)
        for colour, dy, grow in (("#a9b6ff", 0, 0), ("#ffffff", -4, -2)):
            for px, py, pr in puffs:
                q = pr * s + grow
                c.ellipse((x + px * s - q, yy + py * s - q + dy, x + px * s + q, yy + py * s + q + dy), colour)
        c.rectangle((0, yy + 9 * s, w, h), (0, 0, 0, 0))
        layer = outlined(layer)
        im.paste(layer, (0, 0), layer)
    # two rows of buildings
    for base, body, lit, dark in ((196, "#7f6be8", "#ffd0ec", "#6a55d6"), (222, "#3f3bb5", "#63e6ff", "#332f9c")):
        x = -4
        while x < w:
            bw, top = int(rng.integers(18, 40)), base - int(rng.integers(0, 42))
            d.rectangle((x, top, x + bw, h), body, INK)
            d.rectangle((x + bw - 4, top + 1, x + bw - 1, h), dark)
            if rng.random() < .5:
                d.line((x + bw // 2, top - 9, x + bw // 2, top), INK)
                d.point((x + bw // 2, top - 10), "#ff5fb4")
            for wy in range(top + 5, h, 7):
                for wx in range(x + 4, x + bw - 7, 6):
                    if rng.random() < .45:
                        d.rectangle((wx, wy, wx + 2, wy + 2), lit if rng.random() < .8 else "#ffffff")
            x += bw + int(rng.integers(-2, 4))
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


def dj(eyes_open):
    """An original DJ: short swept blue hair, pink headphones, a white and navy track jacket, one hand on an ear cup."""
    s = Sheet(128, 132)
    H, HL, HD = "#3f7df2", "#7fd0ff", "#2c4fc4"   # hair
    SK, SD = "#ffe3dc", "#ffb3c2"                 # skin
    P, PL, PD = "#ff4fa8", "#ffb0dc", "#c92f8f"   # headphones
    J, JS, N = "#fbf7ff", "#c9c4fa", "#35339f"    # jacket

    def back_hair(d):
        d.ellipse((30, 12, 98, 80), HD)
        d.polygon([(32, 50), (26, 84), (38, 78), (44, 88), (54, 74), (78, 74), (86, 88), (91, 78), (103, 82), (96, 48)], HD)
    s.part(back_hair)
    s.part(lambda d: (d.rectangle((57, 76, 71, 96), SK), d.polygon([(57, 82), (71, 82), (71, 86), (60, 90), (57, 90)], SD)))

    def jacket(d):
        d.polygon([(54, 92), (74, 92), (100, 100), (110, 114), (114, 132), (14, 132), (18, 114), (28, 100)], J)
        d.polygon([(28, 101), (18, 114), (14, 132), (28, 132), (33, 112)], N)
        d.polygon([(100, 101), (110, 114), (114, 132), (100, 132), (95, 112)], N)
        d.polygon([(40, 132), (44, 116), (50, 132)], JS)
        d.polygon([(78, 132), (84, 114), (90, 132)], JS)
        d.rectangle((22, 119, 30, 121), P); d.rectangle((99, 119, 109, 121), P)
    s.part(jacket)
    s.part(lambda d: d.polygon([(53, 88), (64, 100), (75, 88), (82, 96), (66, 112), (62, 112), (46, 96)], N))
    s.part(lambda d: (d.line((64, 110, 64, 132), P, 2)), None)

    def face(d):
        d.polygon([(40, 42), (88, 42), (89, 62), (84, 74), (72, 84), (64, 87), (56, 84), (44, 74), (39, 62)], SK)
        d.polygon([(40, 40), (88, 40), (88, 50), (76, 46), (64, 52), (52, 46), (40, 50)], SD)
    s.part(face)

    def features(d):
        for cx, flip in ((52, 1), (76, -1)):
            if eyes_open:
                d.ellipse((cx - 6, 54, cx + 6, 70), "#ffffff")
                d.ellipse((cx - 5, 55, cx + 5, 71), "#5a2ec8")
                d.ellipse((cx - 4, 61, cx + 4, 71), "#ff6fc0")
                d.ellipse((cx - 2, 59, cx + 2, 66), INK)
                d.rectangle((cx - 4, 57, cx - 1, 60), "#ffffff")
                d.rectangle((cx + 2, 66, cx + 3, 67), "#ffffff")
                d.line((cx - 6, 55, cx - 3, 53), INK, 2); d.line((cx - 3, 53, cx + 4, 53), INK, 2)
                d.line((cx + 4, 53, cx + 7, 56), INK, 2)
                d.line((cx - 7 * flip, 55, cx - 9 * flip, 53), INK)
            else:
                d.arc((cx - 7, 59, cx + 7, 71), 190, 350, INK, 2)
            d.line((cx - 5, 47 + (flip < 0), cx + 4, 47 + (flip > 0)), HD)
            d.rectangle((cx - 6 * flip - 2, 73, cx - 6 * flip + 2, 74), "#ff8fb4")
        d.point((64, 72), "#e07a98")
        d.polygon([(60, 77), (69, 77), (67, 81), (63, 81)], "#d8376f"); d.line((60, 76, 69, 76), INK)
        d.line((63, 80, 66, 80), "#ff9ab8")
    s.part(features, None)

    def fringe(d):
        d.pieslice((32, 12, 96, 76), 180, 360, H)
        d.polygon([(32, 42), (34, 66), (40, 58), (43, 46), (50, 55), (54, 44), (70, 58), (68, 44), (80, 56), (82, 45), (88, 62), (95, 66), (96, 42)], H)
        d.polygon([(58, 14), (72, 4), (70, 14), (84, 8), (78, 18)], H)
    s.part(fringe)

    def shine(d):
        d.polygon([(40, 30), (48, 23), (60, 21), (58, 25), (50, 27), (44, 35)], HL)
        d.polygon([(66, 21), (80, 25), (87, 34), (82, 31), (75, 27), (66, 25)], HL)
        d.line((43, 46, 46, 36), HD); d.line((54, 44, 56, 34), HD); d.line((68, 44, 66, 32), HD); d.line((82, 45, 79, 35), HD)
    s.part(shine, None)
    s.part(lambda d: d.arc((29, 7, 99, 77), 196, 344, P, 5))
    s.part(lambda d: d.arc((31, 9, 97, 75), 215, 300, PL, 1), None)
    for x in (22, 92):
        s.part(lambda d: d.rounded_rectangle((x, 42, x + 14, 70), 5, P))
        s.part(lambda d: (d.rectangle((x + 3, 46, x + 4, 62), PL), d.rectangle((x + 9, 50, x + 11, 66), PD)), None)

    def arm(d):
        d.polygon([(100, 104), (118, 112), (124, 92), (117, 74), (106, 76), (108, 92)], J)
        d.polygon([(118, 111), (124, 92), (117, 76), (115, 92)], JS)
    s.part(arm)
    s.part(lambda d: d.polygon([(104, 77), (119, 74), (118, 69), (104, 71)], N))

    def hand(d):
        d.polygon([(104, 71), (117, 69), (115, 56), (109, 50), (100, 50), (99, 60)], SK)
    s.part(hand)
    s.part(lambda d: (d.line((101, 54, 108, 54), SD), d.line((101, 58, 109, 58), SD), d.line((102, 62, 109, 62), SD)), None)
    return s.im


def label(kind):
    """A 44-pixel record label."""
    s = Sheet(46, 46)
    base, light, art = [("#ff4fa8", "#ffb0dc", "#ffffff"), ("#35c9f5", "#b8f3ff", "#ff4fa8"),
                        ("#6a4df0", "#b6a2ff", "#ffe36e"), ("#5b8dff", "#c5dcff", "#ffffff"), ("#ff86c0", "#fff0fa", "#5a2ec8")][kind]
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
        else:              # heart
            d.ellipse((15, 6, 23, 14), art); d.ellipse((22, 6, 30, 14), art); d.polygon([(15, 11), (30, 11), (22, 19)], art)
    s.part(sign)
    s.part(lambda d: (d.rectangle((11, 31, 34, 32), light), d.rectangle((15, 35, 30, 36), light)), None)
    s.part(lambda d: d.ellipse((20, 20, 25, 25), "#e9ecff"))
    return s.im


def icon():
    """Adaptive icon layers, 108 pixels drawn big."""
    bg = sky().crop((176, 96, 284, 204))
    fg = Image.new("RGBA", (108, 108))
    layer = Image.new("RGBA", fg.size); d = ImageDraw.Draw(layer)
    d.ellipse((24, 70, 84, 130), "#241a4d"); d.ellipse((30, 76, 78, 124), None, "#473a86"); d.ellipse((36, 82, 72, 118), None, "#473a86")
    d.polygon([(54, 100), (30, 84), (39, 75)], "#6f63c4"); d.ellipse((43, 89, 65, 111), "#ff4fa8"); d.ellipse((52, 98, 56, 102), "#ffffff")
    fg.alpha_composite(dj(True).crop((11, 2, 117, 94)), (1, 5))
    fg.alpha_composite(outlined(layer).crop((0, 0, 108, 108)))
    for name, im in (("icon_back", bg), ("icon_front", fg)):
        folder = ROOT / "res/drawable-nodpi"; folder.mkdir(parents=True, exist_ok=True)
        im.resize((432, 432), Image.NEAREST).save(folder / f"{name}.png", optimize=True)
    both = bg.convert("RGBA"); both.alpha_composite(fg)
    return both


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    sky().save(OUT / "sky.png", optimize=True)
    dj(True).save(OUT / "dj.png", optimize=True)
    dj(False).save(OUT / "dj-blink.png", optimize=True)
    strip = Image.new("RGBA", (46 * 5, 46))
    for k in range(5):
        strip.paste(label(k), (46 * k, 0))
    strip.save(OUT / "labels.png", optimize=True)
    look = Image.new("RGBA", (460, 440), "#888")
    look.paste(sky(), (0, 0)); look.alpha_composite(dj(True), (166, 128)); look.alpha_composite(dj(False), (20, 128))
    look.alpha_composite(strip, (0, 270)); look.paste(icon(), (330, 290))
    look.resize((1380, 1320), Image.NEAREST).save("/tmp/look.png")
