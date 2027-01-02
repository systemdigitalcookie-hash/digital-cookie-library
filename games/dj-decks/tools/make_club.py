"""Draws the people of the night club: small round dancers with mitten hands. Every pose comes with the frame halfway into it,
so that going from one to the next reads as a movement. All original."""
from pathlib import Path
import math
import numpy as np
from PIL import Image, ImageDraw

OUT = Path(__file__).parent.parent / "app/src/main/assets"
W, H, SS = 96, 156, 4
GROUND = 148
INK = "#2a1b5e"


def rgb(c):
    return tuple(int(c[i:i + 2], 16) for i in (1, 3, 5))


def rgba(c):
    return rgb(c) + (255,)


def mix(c, d, k):
    return "#%02x%02x%02x" % tuple(round(a * (1 - k) + b * k) for a, b in zip(rgb(c), rgb(d)))


def dark(c, k=.3):
    """Into violet rather than grey, the way anime shadows fall."""
    return mix(c, "#4a2f9a", k)


def light(c, k=.45):
    return mix(c, "#ffffff", k)


def moved(m, dx, dy):
    big = np.pad(m, 12)
    return np.roll(big, (dy, dx), (0, 1))[12:-12, 12:-12]


class Figure:
    def __init__(self, w=W, h=H):
        self.w, self.h = w, h
        self.px = np.zeros((h, w, 4), "u1")

    def mask(self, draw):
        im = Image.new("L", (self.w * SS, self.h * SS)); draw(ImageDraw.Draw(im))
        return np.array(im.resize((self.w, self.h), Image.BOX)) > 127

    def add(self, draw, colour, ink=True, soft=True, cast=0):
        """A shape with an ink line, a shaded side away from the light and a lit edge towards it. [cast] throws a shadow on what is under it."""
        m = self.mask(draw)
        if cast:
            under = moved(m, 1, cast) & ~m & (self.px[..., 3] > 0) & (self.px[..., :3] != rgb(INK)).any(-1)
            self.px[under, :3] = (self.px[under, :3] * .68 + np.array(rgb("#4a2f9a")) * .32).astype("u1")
        if ink:
            edge = np.zeros_like(m)
            for dy, dx in ((0, 1), (0, -1), (1, 0), (-1, 0)): edge |= moved(m, dx, dy)
            self.px[edge & ~m] = rgba(INK)
        self.px[m] = rgba(colour)
        if soft:
            deep = m & ~moved(m, -3, -2)
            self.px[deep] = rgba(dark(colour, .24))
            self.px[m & ~moved(m, -1, -1)] = rgba(dark(colour, .42))
            lit = m & ~moved(m, 1, 1) & ~deep
            self.px[lit] = rgba(light(colour, .38))
        return m

    def dots(self, points, colour):
        for x, y in points:
            x, y = int(x), int(y)
            if 0 <= x < self.w and 0 <= y < self.h: self.px[y, x] = rgba(colour)

    def art(self, rows, x, y, colours, flip=False):
        for j, row in enumerate(rows):
            for i, ch in enumerate(row[::-1] if flip else row):
                if ch in colours: self.dots([(x + i, y + j)], colours[ch])

    def stroke(self, points, colour, over=None):
        """A thin line, only on the shape [over]."""
        m = self.mask(limb(points, 1.5))
        if over is not None: m &= over
        self.px[m] = rgba(colour)


def s(*v):
    return [x * SS for x in v]


def ell(cx, cy, rx, ry):
    return lambda d: d.ellipse(s(cx - rx, cy - ry, cx + rx, cy + ry), 255)


def poly(pts):
    return lambda d: d.polygon([(a * SS, b * SS) for a, b in pts], 255)


def curve(pts, closed=True, n=8):
    """A smooth line through the points."""
    out = []
    k = len(pts)
    for i in range(k if closed else k - 1):
        p0, p1, p2, p3 = (pts[(i + j) % k] if closed else pts[min(max(i + j, 0), k - 1)] for j in (-1, 0, 1, 2))
        for t in range(n):
            t /= n
            out.append(tuple(.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - e) * t * t + (3 * b - a - 3 * c + e) * t ** 3) for a, b, c, e in zip(p0, p1, p2, p3)))
    return out + ([] if closed else [pts[-1]])


def blob(pts):
    return poly(curve(pts))


def limb(points, width, end=None):
    """A bent sausage, narrowing to [end]."""
    end = end or width
    line = curve(points, False) if len(points) > 2 else points
    def draw(d):
        n = len(line)
        for i, ((x0, y0), (x1, y1)) in enumerate(zip(line, line[1:])):
            for t in range(5):
                k = (i + t / 5) / (n - 1)
                r = (width + (end - width) * k) / 2
                x, y = x0 + (x1 - x0) * t / 5, y0 + (y1 - y0) * t / 5
                d.ellipse(s(x - r, y - r, x + r, y + r), 255)
        r = end / 2; x, y = line[-1]
        d.ellipse(s(x - r, y - r, x + r, y + r), 255)
    return draw


def rounded(x0, y0, x1, y1, r):
    return lambda d: d.rounded_rectangle(s(x0, y0, x1, y1), r * SS, 255)


# lean, drop, hip, head (x, y), hands left and right of the neck, elbows, feet from the middle of the floor, knees from the hip, face
POSES = [
    (0, 0, 0, (0, 0), ((-21, 24), (21, 24)), ((-20, 12), (20, 12)), ((-10, 0), (10, 0)), ((-9, 17), (9, 17)), "smile"),
    (0, 6, 0, (0, 1), ((-28, 6), (28, 6)), ((-23, 14), (23, 14)), ((-11, 0), (11, 0)), ((-14, 14), (14, 14)), "joy"),
    (-5, 1, 4, (-3, 0), ((-28, -8), (20, 18)), ((-23, 6), (24, 8)), ((-11, 0), (11, 0)), ((-6, 17), (12, 16)), "smile"),
    (5, 1, -4, (3, 0), ((-20, 18), (28, -8)), ((-24, 8), (23, 6)), ((-11, 0), (11, 0)), ((-12, 16), (6, 17)), "smile"),
    (0, -1, 0, (0, -1), ((-27, -37), (27, -37)), ((-25, -12), (25, -12)), ((-11, 0), (11, 0)), ((-9, 17), (9, 17)), "shout"),
    (0, -7, 0, (0, -2), ((-31, -30), (31, -30)), ((-25, -6), (25, -6)), ((-13, -12), (13, -17)), ((-15, 13), (15, 11)), "joy"),
    (-4, 0, 6, (-2, 0), ((-17, 21), (32, -37)), ((-29, 10), (23, -14)), ((-12, 0), (13, 0)), ((-7, 17), (12, 16)), "wink"),
    (5, 0, 3, (2, 0), ((-29, 3), (28, -3)), ((-22, 10), (23, 9)), ((-28, -19), (8, 0)), ((-15, 11), (6, 17)), "joy"),
    (0, 2, 0, (0, 1), ((-4, 5), (4, 5)), ((-22, 14), (22, 14)), ((-11, 0), (11, 0)), ((-11, 16), (11, 16)), "smile"),
    (-3, 0, 2, (-2, 0), ((-37, -7), (37, -3)), ((-23, -2), (24, 3)), ((-3, -18), (7, 0)), ((-18, 11), (5, 17)), "joy"),
    (0, 5, 0, (2, 7), ((-18, 2), (18, 2)), ((-26, 13), (26, 13)), ((-13, 0), (13, 0)), ((-14, 14), (14, 14)), "squeeze"),
    (-3, 1, 4, (0, 0), ((-25, 5), (25, 1)), ((-24, 14), (25, 12)), ((-11, 0), (11, 0)), ((-7, 17), (12, 16)), "behind"),
    (4, 0, -7, (3, 0), ((-14, 22), (14, 22)), ((-29, 9), (29, 9)), ((-12, 0), (10, 0)), ((-13, 16), (5, 17)), "smirk"),
    (0, 0, 0, (0, 1), ((-5, -58), (5, -58)), ((-29, -28), (29, -28)), ((-10, 0), (10, 0)), ((-9, 17), (9, 17)), "love"),
    (0, -6, 0, (0, -2), ((-36, -20), (36, -20)), ((-23, -6), (23, -6)), ((-26, -8), (26, -8)), ((-15, 11), (15, 11)), "wow"),
    (2, 3, 0, (2, 0), ((-13, -5), (25, 17)), ((-27, 8), (27, 3)), ((-15, 0), (9, -23)), ((-12, 15), (17, 8)), "joy"),
    (-6, 2, 6, (-4, -1), ((-6, 17), (26, -4)), ((-23, 14), (23, 11)), ((-13, 0), (14, 0)), ((-8, 16), (14, 14)), "squeeze"),
]


def between(a, b, k):
    if isinstance(a, tuple): return tuple(between(x, y, k) for x, y in zip(a, b))
    return b if isinstance(a, str) else a * (1 - k) + b * k


EYE = (".KKKK.", "KKKKKK", "KWWDDK", "KWWDDK", "KDDDDK", "KIIIIK", "KIILLK", ".KKKK.")
HAPPY = ("..KKKK..", ".KKKKKK.", "KK....KK", "K......K")
TIGHT = ("KK....", ".KKK..", "...KKK", ".KKK..", "KK....")
HEART = (".RR.RR.", "RPRRRRR", "RRRRRRR", ".RRRRR.", "..RRR..", "...R...")
MOUTHS = {
    "smile": ("K....K", ".KKKK."),
    "smirk": ("....KK", "KKKK.."),
    "joy": ("KKKKKKKK", "KRRRRRRK", ".KRPPRK.", "..KKKK.."),
    "shout": ("KKKKKKKKK", "KWWWWWWWK", "KRRRRRRRK", "KRRPPPRRK", ".KRPPPRK.", "..KKKKK.."),
    "wow": (".KKKK.", "KRRRRK", "KRRRRK", "KRPPRK", ".KKKK."),
}


class Look:
    def __init__(self, skin, hair, top, legs, style, outfit, extra="", tall=0, wide=0, eyes="#7a4be0", logo="heart"):
        self.__dict__.update(locals())


def dancer(k, pose, part=1.0, blink=False):
    lean, drop, hipx, head, hands, elbows, feet, knees, face = between(POSES[0], POSES[pose], part) if part < 1 else POSES[pose]
    f = Figure()
    suit = k.outfit == "suit"
    behind = face == "behind" and part == 1
    wide, tall = k.wide, k.tall
    legs = (("#35307a" if k.style in ("panda", "penguin") else k.top) if suit else k.legs)
    cx, hx = 48 + round(lean), 48 + hipx
    sh = 88 + round(drop) - tall
    hip = sh + 27
    shoulder = 11 + wide
    bare = k.outfit in ("dress", "skirt", "shorts")
    sleeve = k.skin if k.outfit in ("dress", "vest") else "#ffffff" if k.outfit == "overalls" else legs if suit else k.top
    hc = sh - 29 + round(head[1])     # the middle of the head
    fx = cx + round(head[0])

    back_hair(f, k, fx, hc, suit, pose, behind)
    if k.extra == "tail": f.add(limb([(hx + 9, hip), (hx + 22, hip + 4), (hx + 29, hip - 9)], 8, 4), k.top)

    # legs and shoes
    for n, side in enumerate((-1, 1)):
        foot = (48 + feet[n][0] + side * wide * .8, GROUND - 4 + feet[n][1])
        knee = (hx + knees[n][0] + side * wide * .7, hip + knees[n][1] + tall * .4)
        top = (hx + side * (5.5 + wide * .6), hip + 1)
        colour = legs if legs and not bare else k.legs or k.skin
        m = f.add(limb([top, knee, (foot[0], foot[1] - 2)], 11.5 + wide * .5, 8.5), colour)
        if not bare and not suit:       # a seam, and the turned-up hem
            f.stroke([(top[0] + side * 3, top[1] + 5), (knee[0] + side * 2, knee[1]), (foot[0] + side * 2, foot[1] - 6)], dark(colour, .45), m)
        if bare and not k.legs: f.add(limb([((knee[0] + foot[0] * 2) / 3, (knee[1] + foot[1] * 2) / 3 - 1), (foot[0], foot[1] - 2)], 8.5), "#ffffff" if k.extra != "boots" else "#ff5fb4")
        shoe = "#ff5fb4" if k.extra == "boots" else light(legs, .2) if suit else "#ffffff" if k.top != "#ffffff" else "#ff7cc6"
        x, y = foot[0] + side * 2, foot[1]
        f.add(blob([(x - 7, y + 3), (x - 6.5, y - 3), (x - 1, y - 5), (x + 5.5, y - 3), (x + 7.5, y + 1), (x + 7, y + 4), (x, y + 4.6)]), shoe)
        if not suit:
            f.dots([(x - 6 + i, y + 3) for i in range(13)], "#35c9f5" if k.extra != "boots" else "#ffb0dc")
            f.dots([(x - 2, y - 2), (x + 1, y - 2), (x - 1, y - 3), (x + 2, y - 3)], dark(shoe, .5))

    def arm(n):
        side = -1 if n == 0 else 1
        hand = (cx + hands[n][0] + side * wide * .5, sh + hands[n][1]); elbow = (cx + elbows[n][0] + side * wide, sh + elbows[n][1])
        at = (cx + side * shoulder, sh + 2)
        if k.extra == "sticks":
            up = -1 if hands[n][1] < 8 else 1
            tip = (hand[0] + side * 7, hand[1] + 17 * up)
            f.add(limb([hand, tip], 3.4), "#8dff9a" if n else "#ff8fe0", soft=False); f.stroke([hand, tip], "#ffffff")
        m = f.add(limb([at, elbow, hand], 9.5 + wide * .4, 7), sleeve, cast=2)
        if k.outfit in ("tee", "heart", "stripe", "overalls", "shorts", "skirt", "jersey"):   # short sleeves end above the elbow
            mid = (at[0] * .35 + elbow[0] * .65, at[1] * .35 + elbow[1] * .65)
            f.add(limb([mid, elbow, hand], 7.6, 6.4), k.skin)
            m = f.add(limb([at, mid], 10.5 + wide * .4, 10), sleeve)
            if k.outfit == "stripe": f.stroke([(mid[0] - 5, mid[1] + 1), (mid[0] + 5, mid[1] - 1)], "#ffffff", m)
        elif sleeve != k.skin:          # a fold at the elbow and a cuff at the wrist
            f.stroke([(elbow[0] - 3, elbow[1] - 1), (elbow[0] + 2, elbow[1] + 2)], dark(sleeve, .5), m)
            f.add(ell(hand[0] * .86 + elbow[0] * .14, hand[1] * .86 + elbow[1] * .14, 4.4, 4.4), dark(sleeve, .25) if not suit else sleeve)
        f.add(ell(hand[0], hand[1], 5.2, 5.2), legs if suit else k.skin)
        inner = (hand[0] - side * 4, hand[1] - 2.5)   # the thumb of the mitten
        f.add(ell(*inner, 2.1, 2.3), legs if suit else k.skin, ink=False, soft=False)
        if k.extra == "bangle" or k.outfit == "vest": f.stroke([(hand[0] * .78 + elbow[0] * .22 - 4, hand[1] * .78 + elbow[1] * .22), (hand[0] * .78 + elbow[0] * .22 + 4, hand[1] * .78 + elbow[1] * .22)], "#ffe36e")

    front = pose in (8, 10, 12, 15, 16)
    over = pose in (13,)
    if not front and not over: arm(0); arm(1)
    body(f, k, cx, hx, sh, hip, legs, behind, suit)
    if front and not pose == 8: arm(0); arm(1)
    f.add(limb([(cx, sh - 4), (cx, sh + 1)], 9), k.skin if not suit else k.top, cast=2) if not suit else None
    if k.outfit == "hoodie": f.add(blob([(cx - 14, sh - 2), (cx, sh - 5), (cx + 14, sh - 2), (cx + 9, sh + 6), (cx, sh + 8), (cx - 9, sh + 6)]), dark(k.top, .18)); f.stroke([(cx - 4, sh + 7), (cx - 4, sh + 14)], "#ffffff"); f.stroke([(cx + 4, sh + 7), (cx + 4, sh + 13)], "#ffffff")
    if k.extra == "scarf": f.add(limb([(cx - 11, sh - 1), (cx, sh + 2), (cx + 11, sh - 1)], 8), "#ffe36e"); f.add(limb([(cx + 7, sh + 2), (cx + 9, sh + 15)], 6), "#ffe36e"); f.stroke([(cx + 6, sh + 11), (cx + 12, sh + 11)], "#ff7cc6")
    if k.extra == "bow": f.add(poly([(cx, sh + 2), (cx - 7, sh - 2), (cx - 7, sh + 6)]), "#ff4f8f"); f.add(poly([(cx, sh + 2), (cx + 7, sh - 2), (cx + 7, sh + 6)]), "#ff4f8f")
    if over: arm(0); arm(1)
    headed(f, k, fx, hc, face, behind, suit, pose, blink)
    if pose == 8: arm(0); arm(1)
    if pose == 13 and part == 1: f.art(HEART, cx - 3, sh - 76 + (6 if tall > 3 else 0), {"R": "#ff4f8f", "P": "#ffffff"})
    rim(f)
    return Image.fromarray(f.px)


def body(f, k, cx, hx, sh, hip, legs, behind, suit):
    wide = k.wide
    w0, w1 = 13 + wide, 11 + wide * 1.25
    if k.outfit == "dress":
        m = f.add(blob([(cx - 9, sh - 3), (cx + 9, sh - 3), (cx + 11 + wide, sh + 9), (hx + 13 + wide, hip), (hx + 22 + wide, hip + 15), (hx + 8, hip + 18), (hx - 8, hip + 18), (hx - 22 - wide, hip + 15), (hx - 13 - wide, hip), (cx - 11 - wide, sh + 9)]), k.top)
        for i in (-2, -1, 1, 2): f.stroke([(hx + i * 4, hip - 2), (hx + i * 8, hip + 17)], dark(k.top, .38), m)
        f.stroke([(cx - 12 - wide, sh + 20), (hx, hip - 3), (cx + 12 + wide, sh + 20)], "#ffffff", m)
        f.stroke([(hx - 24, hip + 13), (hx, hip + 16), (hx + 24, hip + 13)], light(k.top, .6), m)
    else:
        m = f.add(blob([(cx - w0 + 3, sh - 3), (cx, sh - 4), (cx + w0 - 3, sh - 3), (cx + w0, sh + 3), (cx + w0 - 1, sh + 14), (hx + w1 + 1, hip), (hx + w1, hip + 5), (hx, hip + 6), (hx - w1, hip + 5), (hx - w1 - 1, hip), (cx - w0 + 1, sh + 14), (cx - w0, sh + 3)]), k.top)
        ys, xs = np.nonzero(m)
        mid = cx + (hx - cx) * np.clip((ys - sh) / (hip - sh), 0, 1)
        u = (xs - mid) / w0
        bow = ys - sh - 2.5 * u * u
        tone = f.px[ys, xs, :3].astype(int).sum(-1)
        plain = sum(rgb(k.top))
        def paint(where, colour):
            """Keeps the light and shade that is there."""
            for lo, hi, c in ((-999, -60, dark(colour, .42)), (-60, -4, dark(colour, .24)), (-4, 999, colour)):
                part = where & (tone - plain >= lo) & (tone - plain < hi)
                f.px[ys[part], xs[part]] = rgba(c)
        if k.outfit == "stripe": paint(np.floor(bow) % 9 < 4, "#ffffff")
        if k.outfit == "knit": paint((np.floor(bow) % 10 < 2) | ((np.floor(bow) % 10 == 5) & (xs % 3 == 0)), light(k.top, .55))
        if not suit and k.outfit not in ("overalls",):        # soft folds
            for a, b in (((cx - w0 + 3, sh + 17), (cx - 4, sh + 22)), ((cx + w0 - 3, sh + 13), (cx + 5, sh + 19)), ((hx - 3, hip - 2), (hx + 5, hip + 2))): f.stroke([a, b], dark(k.top, .34), m)
        if not behind:
            if k.outfit in ("jacket", "suitcoat"):
                inner = "#ffffff" if k.top != "#ffffff" else "#ff7cc6"
                paint(abs(xs - mid) < 5.5 - (ys - sh) * (.12 if k.outfit == "suitcoat" else 0), inner)
                for side in (-1, 1): f.stroke([(cx + side * 6, sh - 3), (cx + side * 6 - (side * 3 if k.outfit == "suitcoat" else 0), sh + 14), (hx + side * 6, hip + 5)], INK, m); f.stroke([(cx + side * 8, sh), (cx + side * 8, sh + 9)], light(k.top, .5), m)
                f.dots([(hx - 11 + i, hip - 4) for i in range(4)] + [(hx + 8 + i, hip - 4) for i in range(4)], dark(k.top, .55))
            if k.outfit == "overalls":
                paint(ys < sh + 6, "#ffffff"); paint((abs(abs(xs - cx) - 9) < 2.2) & (ys < sh + 9), k.top)
                f.dots([(cx + a + i, sh + 7 + j) for a in (-10, 8) for i in (0, 1) for j in (0, 1)], "#ffe36e")
                f.add(rounded(cx - 5, sh + 11, cx + 5, sh + 18, 1), light(k.top, .2))
            if k.outfit in ("heart", "tee", "shorts") and k.logo:
                art = {"heart": HEART, "star": ("...R...", "...R...", "RRRRRRR", ".RRRRR.", ".RR.RR.", "RR...RR"), "bolt": ("...RRR", "..RRR.", ".RRRRR", "..RRR.", ".RRR..", ".R...."), "smile": (".RRRRR.", "RRRRRRR", "RKRRRKR", "RRRRRRR", "RKRRRKR", "RRKKKRR", ".RRRRR."), "note": ("..RRRRR", "..R...R", "..R...R", "..R...R", "RRR.RRR", "RRR.RRR")}[k.logo]
                c = "#ffffff" if k.top != "#ffffff" else "#ff5fb4"
                if k.logo == "smile": c = "#ffe36e"
                f.art(art, cx - 3, sh + 8, {"R": c, "P": c, "K": INK})
            if k.outfit == "vest": f.stroke([(cx - 7, sh - 3), (cx, sh + 6), (cx + 7, sh - 3)], dark(k.skin, .2), m); f.stroke([(hx - w1, hip + 3), (hx, hip + 5), (hx + w1, hip + 3)], "#ffe36e", m)
            if k.outfit == "jersey":
                f.art(("RR.RRR", ".R...R", ".R..RR", ".R...R", "RRRRRR"), cx - 3, sh + 8, {"R": "#ffffff"})
                for side in (-1, 1): f.stroke([(cx + side * (w0 - 3), sh - 1), (hx + side * (w1 - 2), hip + 4)], "#ffffff", m)
            if k.outfit == "cardigan":
                f.stroke([(cx, sh - 3), (hx, hip + 5)], INK, m); f.dots([(cx - 2, sh + 6 + i * 6) for i in range(4)], "#ffe36e")
            if suit:
                belly = k.hair if k.style not in ("panda",) else "#ffffff"
                inside = ((xs - mid) / 10) ** 2 + ((ys - sh - 15) / 12.5) ** 2 < 1
                if k.style != "panda": paint(inside, belly)
                f.stroke([(cx, sh - 2), (hx, hip + 4)], dark(k.top if k.style == "panda" else belly, .4), m)
                f.dots([(cx, sh + 3), (cx, sh + 4)], "#ffe36e")
    if k.outfit == "skirt":
        c = "#3d3bb5" if k.top not in ("#35339f", "#4f86f0") else "#ff7cc6"
        m = f.add(blob([(hx - w1, hip - 2), (hx + w1, hip - 2), (hx + 20 + wide, hip + 14), (hx + 7, hip + 17), (hx - 7, hip + 17), (hx - 20 - wide, hip + 14)]), c, cast=2)
        for i in range(-3, 4): f.stroke([(hx + i * 3.4, hip), (hx + i * 6.4, hip + 16)], dark(c, .4), m)
        f.stroke([(hx - 22, hip + 11), (hx, hip + 14), (hx + 22, hip + 11)], "#ff9fd6", m)
    if k.outfit == "shorts":
        for side in (-1, 1): m = f.add(limb([(hx + side * 6, hip + 3), (hx + side * 9, hip + 13)], 13.5), "#3d3bb5"); f.stroke([(hx + side * 2, hip + 16), (hx + side * 16, hip + 16)], "#8f86ff", m)
        f.add(rounded(hx - w1, hip, hx + w1, hip + 4, 1), "#ffe36e", soft=False)
    if not behind and k.outfit not in ("dress", "skirt", "shorts", "overalls", "vest") and not suit and legs:     # a belt
        pass


def shine(f, m, cx, hc, colour, rx=23):
    """The ring of light round an anime head of hair, in little teeth."""
    for x in range(int(cx - rx * .72), int(cx + rx * .62)):
        u = (x - cx) / rx
        y = hc - 2 - 19 * math.sqrt(max(0, 1 - u * u)) * .66
        teeth = (x * 7) % 5
        if (x - int(cx)) % 11 == 4: continue
        for j in range(-1, 2 + (teeth > 2)):
            yy = int(y + j)
            if 0 <= x < W and 0 <= yy < H and m[yy, x] and tuple(f.px[yy, x, :3]) != rgb(INK): f.px[yy, x] = rgba(light(colour, .62 if j < 1 else .4))


def back_hair(f, k, x, hc, suit, pose, behind):
    """What hangs behind the shoulders."""
    if suit: return
    deep = dark(k.hair, .34)
    swing = {2: 4, 3: -4, 7: -4, 5: 0, 9: 4, 15: -3, 16: 5}.get(pose, 0)
    lift = 8 if pose in (5, 14) else 0
    if k.style == "long":
        m = f.add(blob([(x - 22, hc - 6), (x + 22, hc - 6), (x + 25 + lift, hc + 20), (x + 23 + swing + lift, hc + 46 - lift), (x + 15 + swing, hc + 51 - lift), (x + swing, hc + 47 - lift), (x - 15 + swing, hc + 51 - lift), (x - 23 + swing - lift, hc + 46 - lift), (x - 25 - lift, hc + 20)]), deep)
        for i in range(-2, 3): f.stroke([(x + i * 8, hc + 10), (x + i * 9 + swing, hc + 48)], dark(deep, .3), m)
    if k.style == "bob": f.add(blob([(x - 22, hc - 8), (x + 22, hc - 8), (x + 27, hc + 12), (x + 24, hc + 24), (x, hc + 22), (x - 24, hc + 24), (x - 27, hc + 12)]), deep)
    if k.style == "wavy":
        m = f.add(blob([(x - 23, hc - 8), (x + 23, hc - 8), (x + 30, hc + 8), (x + 26, hc + 18), (x + 31, hc + 28), (x + 22 + swing, hc + 38), (x, hc + 30), (x - 22 + swing, hc + 38), (x - 31, hc + 28), (x - 26, hc + 18), (x - 30, hc + 8)]), deep)
    if k.style == "tail":
        m = f.add(limb([(x + 12, hc - 15), (x + 30, hc - 12), (x + 31 - swing, hc + 8), (x + 26 - swing * 1.5, hc + 29 - lift)], 13, 4), k.hair)
        f.stroke([(x + 24, hc - 12), (x + 29 - swing, hc + 6), (x + 26 - swing * 1.5, hc + 24 - lift)], dark(k.hair, .4), m)
    if k.style == "pigtails":
        for side in (-1, 1):
            m = f.add(limb([(x + side * 19, hc - 7), (x + side * 33, hc - 2), (x + side * 32 + swing, hc + 15 - lift), (x + side * 27 + swing, hc + 29 - lift * 1.5)], 13, 4), k.hair)
            f.stroke([(x + side * 27, hc - 3), (x + side * 31 + swing, hc + 12 - lift), (x + side * 27 + swing, hc + 25 - lift * 1.5)], dark(k.hair, .4), m)
            f.add(ell(x + side * 21, hc - 7, 3.4, 4.4), "#ffe36e")
    if k.style == "afro":
        pts = []
        for i in range(18):
            a = i * 2 * math.pi / 18
            r = 1 + (.045 if i % 2 else -.02)
            pts.append((x + 31 * r * math.cos(a), hc - 6 + 27 * r * math.sin(a)))
        m = f.add(blob(pts), k.hair)
        for i in range(60):
            a = i * 2.4; r = 4 + i * .38
            px, py = int(x + r * math.cos(a) * 1.2), int(hc - 6 + r * math.sin(a))
            if 0 <= px < W - 1 and m[py, px] and m[py, px + 1]: f.dots([(px, py), (px + 1, py)], light(k.hair, .22)); f.dots([(px + 1, py + 1)], dark(k.hair, .5))
    if k.style == "buns":
        for side in (-1, 1):
            m = f.add(ell(x + side * 19, hc - 17, 9.5, 9.5), k.hair); f.stroke([(x + side * 19 - 5, hc - 15), (x + side * 19, hc - 20), (x + side * 19 + 5, hc - 14)], light(k.hair, .4), m)
            f.add(ell(x + side * 14, hc - 12, 3, 3), "#ff7cc6")
    if k.style in ("knot", "granny"):
        m = f.add(ell(x, hc - 26, 10, 9), k.hair); f.stroke([(x - 6, hc - 26), (x, hc - 31), (x + 6, hc - 25)], light(k.hair, .45), m); f.stroke([(x - 5, hc - 22), (x + 6, hc - 23)], dark(k.hair, .4), m)


def headed(f, k, x, hc, face, behind, suit, pose, blink):
    lift = pose in (5, 14)
    def skull(rx=21, ry=20):
        pts = []
        for i in range(24):
            a = i * 2 * math.pi / 24
            dy = math.sin(a)
            pts.append((x + rx * math.cos(a) * (1 - .1 * max(0, dy) ** 2), hc + ry * dy + (1.2 if dy > .9 else 0)))
        return blob(pts)
    hair_dark = dark(k.hair, .42)
    if suit:
        hood = k.top
        ear = {"bear": k.hair, "panda": "#35307a", "frog": k.top, "bunny": k.top, "shark": k.top, "penguin": k.top, "cat": k.top}[k.style]
        if k.style in ("bear", "panda"):
            for side in (-1, 1): f.add(ell(x + side * 18, hc - 17, 8, 8), ear); f.add(ell(x + side * 18, hc - 16, 4, 4), light(ear, .3), ink=False, soft=False)
        if k.style == "bunny":
            tilt = {2: 4, 3: -3, 7: -4, 9: 4, 15: 3}.get(pose, 0)
            for side in (-1, 1):
                tip = (x + side * 12 + tilt + (3 if side > 0 else 0), hc - 46 + (5 if lift else 0))
                f.add(limb([(x + side * 9, hc - 14), (x + side * 10, hc - 30), tip], 11, 7), k.top); f.add(limb([(x + side * 9.5, hc - 20), tip], 4.5, 3), "#ffb0dc", ink=False, soft=False)
        if k.style == "cat":
            for side in (-1, 1): f.add(poly([(x + side * 5, hc - 19), (x + side * 19, hc - 32), (x + side * 23, hc - 10)]), k.top); f.add(poly([(x + side * 11, hc - 19), (x + side * 18, hc - 27), (x + side * 20, hc - 13)]), "#ffb0dc", ink=False, soft=False)
        if k.style == "shark": f.add(blob([(x - 8, hc - 18), (x - 2, hc - 34), (x + 6, hc - 40), (x + 7, hc - 28), (x + 13, hc - 17)]), k.top)
        m = f.add(ell(x, hc - 1, 25, 23.5), hood, cast=3)
        f.stroke([(x - 2, hc - 24), (x, hc - 17), (x, hc - 12)], dark(hood, .35), m)
        if k.style == "frog":
            for side in (-1, 1): f.add(ell(x + side * 14, hc - 21, 8.5, 8.5), k.top); f.add(ell(x + side * 14, hc - 21, 5, 5.3), "#ffffff", soft=False); f.add(ell(x + side * 13, hc - 20, 2.4, 3), INK, ink=False, soft=False); f.dots([(x + side * 13 - 1, hc - 22)], "#ffffff")
        if behind: return
        m = f.add(ell(x, hc + 3, 18.5, 16.5), k.skin)
        if k.style == "penguin": f.add(poly([(x - 6, hc - 14), (x + 6, hc - 14), (x, hc - 7)]), "#ffb04a")
        if k.style == "shark":
            for i in range(-3, 4): f.add(poly([(x + i * 5 - 2.6, hc - 13 + abs(i) * 1.6), (x + i * 5 + 2.6, hc - 13 + abs(i) * 1.6), (x + i * 5, hc - 7 + abs(i) * 1.6)]), "#ffffff", soft=False)
        m2 = f.mask(ell(x, hc + 3, 18.5, 16.5))
        top = m2 & ~moved(m2, 0, 3) & (f.px[..., :3] == rgb(k.skin)).all(-1)   # the shadow of the hood
        f.px[top] = rgba(dark(k.skin, .2))
        fringe = f.mask(blob([(x - 13, hc - 10), (x, hc - 13), (x + 13, hc - 10), (x + 8, hc - 6), (x + 3, hc - 10), (x - 2, hc - 4), (x - 7, hc - 9)]))
        if k.style in ("bear", "cat", "bunny"): f.px[fringe & m2] = rgba("#8a5238" if k.style == "bear" else "#5a4be0")
    else:
        for side in (-1, 1):
            if k.style not in ("scarf", "afro", "bob", "long", "wavy"): f.add(ell(x + side * 21, hc + 4, 3.8, 5), k.skin); f.dots([(x + side * 21, hc + 4), (x + side * 21, hc + 5)], dark(k.skin, .45))
        if k.style == "scarf":
            m = f.add(blob([(x - 18, hc - 18), (x, hc - 25), (x + 18, hc - 18), (x + 25, hc + 2), (x + 21, hc + 22), (x + 15, hc + 33), (x, hc + 36), (x - 15, hc + 33), (x - 21, hc + 22), (x - 25, hc + 2)]), k.hair, cast=3)
            f.stroke([(x - 17, hc + 22), (x - 2, hc + 28), (x + 17, hc + 20)], dark(k.hair, .36), m); f.stroke([(x - 12, hc + 29), (x + 3, hc + 32), (x + 14, hc + 28)], dark(k.hair, .3), m); f.stroke([(x - 14, hc - 17), (x, hc - 21), (x + 10, hc - 19)], light(k.hair, .6), m)
            if behind: return
            f.add(ell(x, hc + 2, 18, 18), k.skin)
            f.stroke([(x - 14, hc - 12), (x, hc - 17), (x + 14, hc - 12)], light(k.hair, .5))
        elif not behind or k.style in ("bald", "mohawk"):
            f.add(skull(), k.skin, cast=3)
    sm = f.mask(skull()) if not suit and k.style != "scarf" else f.mask(ell(x, hc + 3, 18, 16))
    if not behind: features(f, k, x, hc, face, suit, blink)
    if not suit and k.style not in ("scarf", "bald"): hair(f, k, x, hc, behind, sm, pose)
    if not behind and not suit and k.style != "scarf" and face not in ("squeeze",):    # brows show through the fringe
        up = {"wow": 3, "shout": 1, "joy": 1, "love": 2}.get(face, 0)
        for side in (-1, 1): f.dots([(x + side * 9 - 3 + i, hc - 4 - up + (1 if (i in (0, 5)) else 0)) for i in range(6)], dark(k.hair, .62) if k.hair not in ("#ffffff",) else "#8f86c8")
    extras(f, k, x, hc, behind, suit)


def features(f, k, x, hc, face, suit, blink):
    ey = hc + 2
    gap = 8 if suit or k.style == "scarf" else 9
    kit = {"K": INK, "W": "#ffffff", "D": dark(k.eyes, .55), "I": k.eyes, "L": light(k.eyes, .5), "R": "#d8326f", "P": "#ff8fb4"}
    def eye(side, kind):
        mid = x + side * gap
        if kind == "open":
            f.art(EYE, mid - 3, ey, kit)
            out = mid - 4 if side < 0 else mid + 3
            f.dots([(out, ey + 2), (out + side, ey + 1)], INK)
        if kind == "happy": f.art(HAPPY, mid - 4, ey + 2, kit)
        if kind == "tight": f.art(TIGHT, mid - 3, ey + 1, kit, side > 0)
        if kind == "shut": f.art(("K......K", "KK....KK", ".KKKKKK."), mid - 4, ey + 3, kit)
        if kind == "half": f.dots([(mid - 4 + i, ey + 2) for i in range(8)] + [(mid - 3 + i, ey + 3) for i in range(6)], INK); f.art(EYE[3:], mid - 3, ey + 4 - 1, kit)
        if kind == "heart": f.art(HEART, mid - 3, ey + 1, kit)
    kinds = {"joy": ("happy",) * 2, "shout": ("happy",) * 2, "squeeze": ("tight",) * 2, "wink": ("open", "happy"), "smirk": ("half",) * 2, "love": ("heart",) * 2}.get(face, ("open",) * 2)
    if blink: kinds = ("shut",) * 2
    for side, kind in zip((-1, 1), kinds): eye(side, kind)
    for side in (-1, 1):
        a = x + side * (gap + 5)
        f.dots([(a - 2 + i, ey + 9) for i in range(5)] + [(a - 1 + i, ey + 10) for i in range(3)], mix(k.skin, "#ff5f8f", .5)); f.dots([(a - 1, ey + 9), (a + 1, ey + 9)], mix(k.skin, "#ff5f8f", .75))
    f.dots([(x, ey + 7), (x + 1, ey + 8)], dark(k.skin, .4))
    if k.extra == "beard":
        m = f.add(blob([(x - 20, hc + 5), (x - 13, hc + 10), (x, hc + 9), (x + 13, hc + 10), (x + 20, hc + 5), (x + 17, hc + 18), (x + 8, hc + 26), (x, hc + 28), (x - 8, hc + 26), (x - 17, hc + 18)]), k.hair)
        for i in range(-2, 3): f.stroke([(x + i * 6, hc + 15), (x + i * 4, hc + 24)], dark(k.hair, .4), m)
    if k.extra == "freckles": f.dots([(x + a, ey + b) for a, b in ((-6, 7), (-4, 8), (-8, 8), (5, 7), (7, 8), (3, 8))], dark(k.skin, .42))
    mouth = MOUTHS.get({"wink": "joy", "squeeze": "shout", "love": "joy"}.get(face, face), MOUTHS["smile"])
    f.art(mouth, x - len(mouth[0]) // 2 + (k.extra == "never"), hc + 11 - (1 if len(mouth) > 4 else 0) + (1 if k.extra == "beard" else 0), dict(kit, K=INK if k.extra != "beard" or len(mouth) > 2 else "#ffffff"))


def hair(f, k, x, hc, behind, skull, pose):
    c = k.hair
    down = dark(c, .4)
    if k.style == "mohawk":
        m = f.add(blob([(x - 7, hc - 14), (x - 13, hc - 27), (x - 6, hc - 26), (x - 5, hc - 39), (x + 1, hc - 31), (x + 7, hc - 40), (x + 8, hc - 27), (x + 14, hc - 27), (x + 7, hc - 14), (x, hc - 11)]), c)
        for i in (-1, 0, 1): f.stroke([(x + i * 3, hc - 15), (x + i * 5, hc - 31)], down, m)
        side_hair = f.mask(ell(x, hc - 1, 21, 20)) & (np.indices(skull.shape)[0] < hc - 5) & ~m & (f.px[..., :3] != rgb(INK)).any(-1)
        f.px[side_hair & ((np.indices(skull.shape).sum(0)) % 2 == 0)] = rgba(dark(k.skin, .25))
        return
    if behind:
        m = f.add(blob([(x - 23, hc), (x - 20, hc - 16), (x, hc - 25), (x + 20, hc - 16), (x + 23, hc), (x + 20, hc + 15), (x + 8, hc + 21), (x - 8, hc + 21), (x - 20, hc + 15)]), c, cast=3)
        for i in range(-3, 4): f.stroke([(x + i * 2, hc - 20), (x + i * 6, hc - 2), (x + i * 5.5, hc + 20)], down, m)
        shine(f, m, x, hc, c)
        return
    # the fringe: from the left ear round the crown to the right ear, then back along its tips
    dome = [(x - 23.5, hc + 4), (x - 23, hc - 8), (x - 17, hc - 19), (x - 6, hc - 25), (x + 6, hc - 25), (x + 17, hc - 19), (x + 23, hc - 8), (x + 23.5, hc + 4)]
    fringe = {
        "bob": [(19, 2), (18, -4), (12, -2), (6, -3), (0, -2), (-6, -3), (-12, -2), (-18, -4), (-19, 2)],
        "side": [(20, 9), (17, -5), (11, -9), (4, -10), (-2, -6), (-7, -1), (-11, -5), (-15, 3), (-18, 2), (-20, 10)],
        "tail": [(21, 11), (17, -3), (13, -8), (8, 0), (3, -7), (-2, 1), (-7, -6), (-12, 1), (-16, -5), (-21, 10)],
        "long": [(21, 14), (17, -3), (12, -7), (8, -1), (1, -12), (-6, -1), (-11, -7), (-16, -2), (-21, 14)],
        "wavy": [(22, 10), (18, -2), (13, -9), (5, -13), (-3, -8), (-10, -3), (-16, -3), (-22, 10)],
        "spiky": [(20, 4), (17, -6), (12, 0), (9, -8), (3, -1), (0, -8), (-5, 0), (-9, -7), (-14, 1), (-17, -5), (-20, 4)],
        "granny": [(20, 2), (16, -8), (8, -13), (0, -15), (-8, -13), (-16, -8), (-20, 2)],
        "knot": [(20, 2), (15, -9), (7, -14), (0, -9), (-7, -14), (-15, -9), (-20, 2)],
        "afro": [(19, -2), (13, -11), (5, -12), (0, -10), (-6, -12), (-13, -11), (-19, -2)],
        "buns": [(20, 8), (17, -4), (10, -3), (3, -5), (0, -12), (-3, -5), (-10, -3), (-17, -4), (-20, 8)],
        "pigtails": [(20, 6), (16, -4), (11, -1), (6, -5), (1, -1), (-5, -5), (-10, -1), (-16, -4), (-20, 6)],
    }.get(k.style, [(20, 6), (17, -5), (12, -1), (7, -7), (1, 0), (-5, -7), (-10, 0), (-16, -5), (-20, 6)])
    pts = curve(dome, False) + [(x + a, hc + b) for a, b in fringe]
    if k.style == "spiky":
        pts = [(x - 23, hc + 5), (x - 30, hc - 7), (x - 23, hc - 10), (x - 28, hc - 23), (x - 16, hc - 21), (x - 14, hc - 35), (x - 4, hc - 26), (x + 4, hc - 37), (x + 9, hc - 25), (x + 21, hc - 31), (x + 20, hc - 17), (x + 31, hc - 15), (x + 24, hc - 6), (x + 28, hc + 2), (x + 22, hc + 5)] + [(x + a, hc + b) for a, b in fringe]
    if k.style == "short": pts = curve(dome[:3], False) + [(x - 12, hc - 27), (x - 2, hc - 24), (x + 6, hc - 30), (x + 8, hc - 24)] + curve(dome[5:], False) + [(x + a, hc + b) for a, b in fringe]
    m = f.mask(poly(pts))
    shadow = moved(m, 0, 2) & ~m & skull & (f.px[..., :3] != rgb(INK)).any(-1)
    eyes = np.zeros_like(shadow); eyes[hc + 1:hc + 10] = True
    f.px[shadow & ~eyes] = rgba(dark(k.skin, .28))
    m = f.add(poly(pts), c)
    for a, b in fringe[1:-1]:
        if b > -6 or k.style in ("knot", "granny", "afro"): f.stroke([(x + a * .25, hc - 21), (x + a * .8, hc - 13), (x + a, hc + b - 1)], dark(c, .26), m)
    shine(f, m, x, hc, c)
    if k.style in ("long", "side", "wavy", "bob"):        # locks that frame the face
        for side in (-1, 1):
            tip = {"long": 24, "side": 15, "wavy": 20, "bob": 17}[k.style]
            f.add(blob([(x + side * 24, hc - 6), (x + side * 18, hc - 5), (x + side * 18.5, hc + tip * .5), (x + side * 21, hc + tip), (x + side * 25, hc + tip * .5)]), c)


def extras(f, k, x, hc, behind, suit):
    e = k.extra
    if not behind:
        if e == "shades":
            for side in (-1, 1): f.add(blob([(x + side * 2, hc + 1), (x + side * 16, hc), (x + side * 15, hc + 8), (x + side * 8, hc + 10), (x + side * 3, hc + 7)]), "#2a1b5e", soft=False); f.stroke([(x + side * 9 - 4, hc + 7), (x + side * 9 + 1, hc + 2)], "#8fe6ff"); f.stroke([(x + side * 9 - 1, hc + 8), (x + side * 9 + 4, hc + 3)], "#ff8fe0")
            f.dots([(x + i, hc + 2) for i in range(-3, 4)], INK)
        if e in ("glasses", "granny"):
            c = "#ff4fa8" if e == "glasses" else "#ffe36e"
            for side in (-1, 1):
                ring = f.mask(ell(x + side * 9 + .5, hc + 5.5, 8, 7.5)) & ~f.mask(ell(x + side * 9 + .5, hc + 5.5, 6.6, 6.1)); f.px[ring] = rgba(c)
            f.dots([(x + i, hc + 4) for i in range(-1, 3)], c)
    if e == "ears":
        for side in (-1, 1): f.add(poly([(x + side * 5, hc - 21), (x + side * 17, hc - 35), (x + side * 21, hc - 14)]), "#ff5fb4"); f.add(poly([(x + side * 10, hc - 21), (x + side * 16, hc - 29), (x + side * 18, hc - 17)]), "#ffd0e8", ink=False, soft=False)
        m = f.add(lambda d: d.arc(s(x - 24, hc - 27, x + 24, hc + 15), 200, 340, 255, 3 * SS), "#ff5fb4")
    if e == "cap":
        m = f.add(lambda d: d.chord(s(x - 24, hc - 28, x + 24, hc + 10), 180, 360, 255), "#35c9f5"); f.stroke([(x, hc - 27), (x - 1, hc - 10)], dark("#35c9f5", .4), m); f.stroke([(x - 14, hc - 22), (x - 11, hc - 10)], dark("#35c9f5", .3), m); f.add(ell(x, hc - 28, 2.4, 1.8), "#ffe36e")
        if not behind: f.add(blob([(x - 31, hc - 7), (x - 20, hc - 12), (x + 4, hc - 12), (x + 8, hc - 8), (x - 8, hc - 6), (x - 24, hc - 3)]), "#2f86f0", cast=2); f.art(HEART, x + 6, hc - 20, {"R": "#ffffff", "P": "#ffffff"})
    if e == "beanie":
        m = f.add(lambda d: d.chord(s(x - 24, hc - 31, x + 24, hc + 9), 180, 360, 255), "#ffb04a")
        for i in range(-3, 4): f.stroke([(x + i * 3, hc - 30), (x + i * 7, hc - 12)], dark("#ffb04a", .3), m)
        m = f.add(rounded(x - 25, hc - 14, x + 25, hc - 6, 3), "#ff7a5c", cast=2)
        for i in range(-5, 6): f.stroke([(x + i * 4.4, hc - 13), (x + i * 4.4, hc - 7)], dark("#ff7a5c", .35), m)
        m = f.add(ell(x, hc - 33, 6.5, 6), "#ffffff")
    if e == "flowers":
        for i in range(5):
            a, b = x - 18 + i * 9, hc - 15 - (2 - abs(i - 2)) * 4
            c = ("#ff7cc6", "#ffe36e", "#ffffff", "#8fe6ff", "#ff7cc6")[i]
            f.add(lambda d: [d.ellipse(s(a + 3 * math.cos(t * 1.2566) - 2.6, b + 3 * math.sin(t * 1.2566) - 2.6, a + 3 * math.cos(t * 1.2566) + 2.6, b + 3 * math.sin(t * 1.2566) + 2.6), 255) for t in range(5)], c); f.dots([(a, b), (a - 1, b), (a, b - 1), (a - 1, b - 1)], "#ffb04a" if i != 1 else "#ff7cc6")
    if e == "phones":
        f.add(lambda d: d.arc(s(x - 26, hc - 30, x + 26, hc + 24), 190, 350, 255, int(4.5 * SS)), "#ffffff")
        for side in (-1, 1): f.add(rounded(x + side * 24 - 5, hc - 5, x + side * 24 + 5, hc + 12, 4), "#ff4fa8"); f.add(rounded(x + side * 26 - 2, hc - 1, x + side * 26 + 2, hc + 8, 2), "#8fe6ff", ink=False, soft=False)
    if e == "party":
        m = f.add(poly([(x - 10, hc - 20), (x + 4, hc - 46), (x + 13, hc - 19)]), "#ff7cc6"); 
        for i in range(3): f.stroke([(x - 9 + i * 4, hc - 24 - i * 7), (x + 13 - i * 2, hc - 23 - i * 7)], "#ffffff", m)
        f.add(ell(x + 4, hc - 47, 4, 4), "#ffe36e")
    if e == "tophat":
        m = f.add(rounded(x - 14, hc - 46, x + 14, hc - 20, 2), "#4a3fb8"); f.add(rounded(x - 14, hc - 27, x + 14, hc - 22, 0), "#ff5fb4", ink=False); f.add(rounded(x - 24, hc - 22, x + 24, hc - 17, 2), "#4a3fb8", cast=2)
    if e == "bandana" and not behind:
        m = f.add(blob([(x - 23, hc - 12), (x, hc - 17), (x + 23, hc - 12), (x + 23, hc - 6), (x, hc - 11), (x - 23, hc - 6)]), "#ff5f5f"); f.dots([(x - 15 + i * 6, hc - 11 - (i in (2, 3))) for i in range(6)], "#ffffff")


def rim(f):
    """Marks the edge that the screen behind them lights: these pixels are a shade less than solid, and the club tints them to the beat."""
    solid = f.px[..., 3] > 0
    inside = solid & moved(solid, 0, 2) & moved(solid, 2, 0) & moved(solid, -2, 0) & moved(solid, 1, 1) & moved(solid, -1, 1)
    edge = solid & ~(solid & moved(solid, 0, 3) & moved(solid, 3, 0) & moved(solid, -3, 0)) & inside
    f.px[edge, 3] = 250


def duck():
    """A giant blow-up duck for the crowd to carry."""
    f = Figure(166, 134)
    c = "#ffd84a"
    f.add(blob([(8, 62), (3, 40), (14, 44), (38, 62)]), c)
    m = f.add(blob([(10, 80), (22, 58), (58, 54), (100, 54), (134, 62), (142, 88), (124, 116), (76, 127), (30, 116)]), c)
    f.stroke([(20, 108), (70, 120), (128, 104)], dark(c, .3), m)
    f.stroke([(34, 64), (60, 60), (84, 60)], "#fff6c8", m); f.stroke([(36, 66), (58, 62)], "#ffffff", m)
    m = f.add(blob([(34, 78), (56, 68), (84, 74), (92, 90), (76, 104), (50, 104), (30, 96), (22, 84)]), "#ffbe3f", cast=3)
    for i in range(3): f.stroke([(38 + i * 12, 88 + i * 2), (48 + i * 12, 98), (58 + i * 12, 92)], dark("#ffbe3f", .35), m)
    m = f.add(ell(113, 41, 32, 32), c, cast=3)
    f.stroke([(92, 26), (101, 16), (113, 13)], "#ffffff", m); f.stroke([(91, 30), (99, 20)], "#fff6c8", m)
    f.add(blob([(104, 11), (108, -2 + 4), (114, 8), (122, 3), (120, 13)]), c)
    f.add(blob([(134, 38), (150, 37), (163, 44), (154, 50), (134, 50)]), "#ff7a3c"); f.stroke([(136, 45), (150, 45), (160, 44)], dark("#ff7a3c", .5))
    f.add(ell(121, 34, 6.5, 8.5), INK, ink=False, soft=False); f.add(ell(119, 30, 2.6, 3), "#ffffff", ink=False, soft=False); f.dots([(123, 38), (124, 38), (123, 39)], "#8f86ff")
    f.add(ell(122, 52, 5, 2.6), "#ff9f8a", ink=False, soft=False)
    return Image.fromarray(f.px)


P = Look
PEOPLE = [
    P("#ffd9c7", "#ff5fb4", "#35c9f5", "#4a3fc0", "long", "heart", "", -4, 0, "#2f9fe8"),
    P("#c98a62", "#4a46c8", "#ffe36e", "#5a2ec8", "spiky", "tee", "shades", 6, 1, logo="bolt"),
    P("#ffe3d4", "#9a78ff", "#ff7cc6", "", "short", "dress", "boots", 0, 0, "#c02a9a"),
    P("#a86a48", "#3a2456", "#8fe6ff", "#ff5fb4", "buns", "stripe", "bangle", -5, 1, "#8a4a2a"),
    P("#ffd9c7", "#35c9f5", "#ffffff", "#4f86f0", "tail", "tee", "ears", 2, 0, "#ff4fa8", "star"),
    P("#e8b08a", "#5a2ec8", "#ff5fb4", "#4a46c8", "short", "hoodie", "cap", -8, 3),
    P("#8a5238", "#3c2450", "#ffb04a", "#5a2ec8", "afro", "vest", "glasses", 5, 0, "#b0622a"),
    P("#ffe3d4", "#3a6fd8", "#ff9fd6", "#5a2ec8", "side", "jacket", "phones", 8, 0, "#2f6fe0"),
    P("#ffe3d4", "#e9ffe0", "#5fd89a", "", "frog", "suit", "", -7, 3, "#2f9f6a"),
    P("#e8b08a", "#8a4a2a", "#4f86f0", "#4f86f0", "bald", "overalls", "beard", 2, 5, "#5a3a2a"),
    P("#c98a62", "#ff7cc6", "#7a5bf0", "#4a46c8", "scarf", "knit", "", -2, 1, "#8a4a2a"),
    P("#ffd9c7", "#a8ff8a", "#4a46c8", "#3a2a7e", "mohawk", "vest", "sticks", 8, 0, "#2f9f6a"),
    P("#8a5238", "#ffb0dc", "#6a4df0", "", "pigtails", "skirt", "flowers", -4, 0, "#c02a9a", ""),
    P("#ffe3d4", "#fff0f8", "#ffb0dc", "", "bunny", "suit", "", -3, 2, "#d8326f"),
    P("#a86a48", "#35c9f5", "#ff5f8f", "#ffffff", "knot", "tee", "sticks", 4, 0, "#2f6fe0", "note"),
    P("#ffd9c7", "#ff9a4a", "#9a78ff", "", "bob", "shorts", "scarf", 0, 2, "#3aa86a", "smile"),
    P("#ffe3d4", "#dff4ff", "#4f86f0", "", "shark", "suit", "tail", 4, 3, "#2f4fb0"),
    P("#c98a62", "#4a3a8e", "#5fd8ff", "#7a4be0", "short", "hoodie", "beanie", 1, 1, "#8a4a2a"),
    P("#ffe3d4", "#ffe36e", "#ff7cc6", "#4a46c8", "long", "jacket", "party", 5, 0, "#2f9fe8"),
    P("#ffd9c7", "#ffffff", "#ffffff", "", "panda", "suit", "", -5, 4, "#5a4be0"),
    P("#ffe3d4", "#ff6a4a", "#5fd89a", "", "wavy", "skirt", "freckles", 3, 0, "#3aa86a", ""),
    P("#e8b08a", "#e6defa", "#b06af0", "#4a46c8", "granny", "cardigan", "granny", -10, 3, "#5a4be0"),
    P("#8a5238", "#4a2f6e", "#4a3fb8", "#4a3fb8", "short", "suitcoat", "tophat", 6, 1, "#b0622a"),
    P("#ffe3d4", "#ffffff", "#4a46a8", "", "penguin", "suit", "", -9, 4, "#2f6fe0"),
]

if __name__ == "__main__":
    import sys
    (OUT / "dancers").mkdir(exist_ok=True)
    for n, look in enumerate(PEOPLE):
        sheet = Image.new("RGBA", (W * 2 * len(POSES), H))
        for pose in range(len(POSES)):
            sheet.paste(dancer(look, pose, .5) if pose else dancer(look, 0, blink=True), (pose * 2 * W, 0))
            sheet.paste(dancer(look, pose), ((pose * 2 + 1) * W, 0))
        sheet.save(OUT / f"dancers/{n}.png", optimize=True)
    duck().save(OUT / "duck.png", optimize=True)
