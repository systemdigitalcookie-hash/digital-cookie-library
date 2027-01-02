"""Draws the people of the night club: small round dancers with mitten hands, each in twelve poses. All original."""
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw

OUT = Path(__file__).parent.parent / "app/src/main/assets"
W, H, SS = 64, 104, 4
INK = "#2a1b5e"


def rgba(c):
    return tuple(int(c[i:i + 2], 16) for i in (1, 3, 5)) + (255,)


def shade(c, by):
    r, g, b, _ = rgba(c)
    t = rgba("#3b2a8c" if by > 0 else "#ffffff")
    k = abs(by)
    return "#%02x%02x%02x" % tuple(int(a * (1 - k) + t[i] * k) for i, a in enumerate((r, g, b)))


class Figure:
    def __init__(self):
        self.px = np.zeros((H, W, 4), "u1")

    def add(self, draw, colour, light=True):
        """A flat shape with an ink line round it and a soft shaded side."""
        im = Image.new("L", (W * SS, H * SS)); draw(ImageDraw.Draw(im))
        m = np.array(im.resize((W, H), Image.BOX)) > 127
        big = np.pad(m, 1); edge = np.zeros_like(m)
        for dy, dx in ((0, 1), (0, -1), (1, 0), (-1, 0)):
            edge |= np.roll(big, (dy, dx), (0, 1))[1:-1, 1:-1]
        self.px[edge & ~m] = rgba(INK)
        self.px[m] = rgba(colour)
        if light:
            far = np.roll(np.pad(m, 3), (-1, -2), (0, 1))[3:-3, 3:-3]
            self.px[m & ~far] = rgba(shade(colour, .28))
        return m

    def dots(self, points, colour):
        for x, y in points:
            self.px[int(y), int(x)] = rgba(colour)


def s(*v):
    return [x * SS for x in v]


def limb(points, width):
    def draw(d):
        p = [(x * SS, y * SS) for x, y in points]
        d.line(p, 255, int(width * SS), joint="curve")
        r = width * SS / 2
        for x, y in p:
            d.ellipse((x - r, y - r, x + r, y + r), 255)
    return draw


POSES = 12


def dancer(look, pose):
    """pose: 0 stand, 1 dip, 2 sway left, 3 sway right, 4 arms up, 5 jump, 6 disco point, 7 kick, 8 clap, 9 arms out on one leg, 10 headbang, 11 from behind."""
    f = Figure()
    skin, hair, top, legs, style, outfit, extra = look[:7]
    tall, wide = look[7:] if len(look) > 7 else (0, 0)
    suit = outfit == "suit"
    if suit:
        legs = "#3a2a6e" if style == "panda" else top
    cx = 32 + {2: -3, 3: 3, 6: -2, 7: 3, 9: -2}.get(pose, 0)
    y = {1: 4, 5: -5, 8: 1, 10: 3}.get(pose, 0) + 24 - tall
    hip = (32 + {2: 2, 3: -2, 6: 3, 7: 2, 9: 1}.get(pose, 0), y + 50)
    lift = {5: (7, 10), 7: (16, 0), 9: (12, 0)}.get(pose, (0, 0))
    for n, side in enumerate((-1, 1)):
        foot = [32 + side * (7 + wide * .6 + (2 if pose == 5 else 0)), 96 - lift[n]]
        bend = 7 if pose in (1, 5, 10) else 5
        knee = (hip[0] + side * (bend + wide * .6), (hip[1] + foot[1]) / 2)
        if pose == 7 and n == 0: foot[0] -= 10; knee = (hip[0] - 9, hip[1] + 9)
        if pose == 9 and n == 0: foot[0] += 3; knee = (hip[0] - 12, hip[1] + 10)
        bare = outfit in ("dress", "skirt", "shorts")
        f.add(limb([(hip[0] + side * (4 + wide * .5), hip[1]), knee, foot], 7 + wide * .3), skin if bare and legs == "" else legs or skin)
        shoe = "#ff5fb4" if extra == "boots" else legs if suit else "#ffffff"
        f.add(lambda d: d.rounded_rectangle(s(foot[0] - 5 + side, foot[1] - 1, foot[0] + 5 + side, foot[1] + 4), 2 * SS, 255), shoe)
    shoulder = y + 35
    o = 13 + wide
    arms = {0: ((-o, 14), (o, 14)), 1: ((-o - 1, 8), (o + 1, 8)), 2: ((-o - 2, -4), (o - 1, 12)), 3: ((1 - o, 12), (o + 2, -4)), 4: ((-20, -24), (20, -24)), 5: ((-21, -21), (21, -21)),
            6: ((-o - 1, 12), (22, -25)), 7: ((-o - 4, 1), (o + 4, 1)), 8: ((-3, 5), (3, 5)), 9: ((-24, -3), (24, -3)), 10: ((-o + 1, 2), (o - 1, 2)), 11: ((-o - 2, 2), (o + 2, 2))}[pose]
    sleeve = skin if outfit in ("dress", "vest") else "#ffffff" if outfit == "overalls" else legs if suit else top
    if style == "scarf": sleeve = top
    def arm(i, front=False):
        side = -1 if i == 0 else 1
        hx, hy = cx + arms[i][0], shoulder + arms[i][1]
        elbow = (cx + side * (o + (4 if pose in (8, 10) else 0)), shoulder + (8 if pose in (8, 10) else arms[i][1] * .45 + 1))
        if pose == 6 and i == 0: elbow = (cx - o - 6, shoulder + 7)
        f.add(limb([(cx + side * (8 + wide), shoulder), elbow, (hx, hy)], 5.4), sleeve)
        if extra == "sticks":
            up = -1 if arms[i][1] < 4 else 1
            f.add(limb([(hx, hy), (hx + side * 4, hy + 11 * up)], 2.2), "#a8ff8a" if i else "#ff8fe0", False)
        f.add(lambda d: d.ellipse(s(hx - 3.6, hy - 3.6, hx + 3.6, hy + 3.6), 255), legs if suit else skin)
    if style == "long" and not suit:
        f.add(lambda d: d.rounded_rectangle(s(cx - 15, y + 8, cx + 15, y + 44), 9 * SS, 255), shade(hair, .25))
    if extra == "tail":    # an animal's tail
        f.add(limb([(hip[0] + 7, hip[1]), (hip[0] + 15, hip[1] + 2), (hip[0] + 19, hip[1] - 6)], 5), top)
    if pose != 8: arm(0); arm(1)
    def poly(pts, colour, light=True):
        return f.add(lambda d: d.polygon([(a * SS, b * SS) for a, b in pts], 255), colour, light)
    w0, w1 = 10 + wide, 8 + wide * 1.3
    if outfit == "dress":
        poly(((cx - 8, y + 31), (cx + 8, y + 31), (hip[0] + 15 + wide, hip[1] + 9), (hip[0] - 15 - wide, hip[1] + 9)), top)
    else:
        m = poly(((cx - w0, y + 32), (cx - 6, y + 30), (cx + 6, y + 30), (cx + w0, y + 32), (hip[0] + w1, hip[1] + 3), (hip[0] - w1, hip[1] + 3)), top)
        ys, xs = np.nonzero(m)
        def paint(where, colour):
            f.px[ys[where], xs[where]] = rgba(colour)
        if outfit == "stripe": paint((ys - int(y)) % 7 < 3, "#ffffff")
        if pose != 11:
            if outfit == "jacket": paint(abs(xs - cx) < 4, "#ffffff"); paint(abs(abs(xs - cx) - 4.5) < .6, INK)
            if outfit == "overalls": paint(ys < y + 37, "#ffffff"); paint((abs(abs(xs - cx) - 6) < 1.6) & (ys < y + 38), top)
            if outfit == "heart":
                for dy, row in enumerate(("0110110", "1111111", "1111111", "0111110", "0011100", "0001000")):
                    for dx, v in enumerate(row):
                        if v == "1": f.dots([(cx - 3 + dx, y + 38 + dy)], "#ffffff")
            if suit and style != "panda": paint(((xs - cx) / 7.5) ** 2 + ((ys - y - 44) / 8.5) ** 2 < 1, hair)
        if outfit == "hoodie": poly(((cx - 9, y + 29), (cx + 9, y + 29), (cx + 6, y + 35), (cx - 6, y + 35)), shade(top, .25))
        if outfit == "skirt": poly(((hip[0] - w1, hip[1] - 2), (hip[0] + w1, hip[1] - 2), (hip[0] + 14 + wide, hip[1] + 10), (hip[0] - 14 - wide, hip[1] + 10)), "#35339f" if top != "#35339f" else "#ff7cc6")
        if outfit == "shorts":
            for side in (-1, 1): f.add(limb([(hip[0] + side * 4, hip[1] + 2), (hip[0] + side * 6, hip[1] + 9)], 9), "#35339f")
    if extra == "scarf": f.add(limb([(cx - 8, y + 32), (cx + 8, y + 32)], 5), "#ffe36e")
    # the head
    hy = y + 4 + (5 if pose == 10 else 0)
    behind = pose == 11
    def round_at(x0, y0, rx, ry, colour):
        return f.add(lambda d: d.ellipse(s(x0 - rx, y0 - ry, x0 + rx, y0 + ry), 255), colour)
    if suit:    # an animal suit with a hood
        kind = style
        ear = {"bear": hair, "panda": "#2a1b5e", "frog": top, "bunny": top, "shark": top}[kind]
        if kind in ("bear", "panda"):
            for side in (-1, 1): round_at(cx + side * 12, hy + 1, 5.5, 5.5, ear)
        if kind == "bunny":
            for side in (-1, 1):
                f.add(limb([(cx + side * 7, hy + 2), (cx + side * 8 + (2 if pose in (2, 7) else 0), hy - 13)], 6.5), top)
                f.add(limb([(cx + side * 7, hy), (cx + side * 8 + (2 if pose in (2, 7) else 0), hy - 11)], 2), "#ffb0dc", False)
        if kind == "shark": poly(((cx - 6, hy + 2), (cx + 2, hy - 13), (cx + 8, hy + 2)), top)
        round_at(cx, hy + 13, 16, 15, top)
        if kind == "frog":
            for side in (-1, 1): round_at(cx + side * 9, hy - 1, 5.5, 5.5, top); round_at(cx + side * 9, hy - 1, 2.5, 2.8, "#ffffff"); f.dots([(cx + side * 9, hy - 1), (cx + side * 9, hy)], INK)
        if not behind:
            round_at(cx, hy + 16, 11.5, 10.5, skin)
            if kind == "shark":
                for i in range(6): f.dots([(cx - 9 + i * 3.4, hy + 7), (cx - 8 + i * 3.4, hy + 7), (cx - 9 + i * 3.4, hy + 8)], "#ffffff")
    else:
        if style == "afro": round_at(cx, hy + 7, 21, 18, hair)
        if style == "bob": f.add(lambda d: d.rounded_rectangle(s(cx - 17, hy + 2, cx + 17, hy + 27), 8 * SS, 255), shade(hair, .25))
        if style == "scarf": f.add(lambda d: d.rounded_rectangle(s(cx - 16, hy - 3, cx + 16, hy + 33), 13 * SS, 255), hair)
        else: f.add(lambda d: d.ellipse(s(cx - 14, hy, cx + 14, hy + 27), 255), skin)
        if style == "scarf" and not behind:
            round_at(cx, hy + 15, 11.5, 11.5, skin)
        def cap_of_hair(d):
            d.pieslice(s(cx - 15.5, hy - 3, cx + 15.5, hy + 27), 180, 360, 255)
            for i, drop in enumerate((8, 4, 6, 3, 7)):
                x0 = cx - 15 + i * 6
                d.polygon([(a * SS, b * SS) for a, b in ((x0, hy + 11), (x0 + 6.3, hy + 11), (x0 + 3, hy + 11 + drop))], 255)
        if style == "buns":
            for side in (-1, 1): round_at(cx + side * 12, hy, 6, 6, hair)
        if style == "knot": round_at(cx, hy - 5, 6.5, 6, hair)
        if style == "tail":
            f.add(limb([(cx + 11, hy + 4), (cx + 19, hy + 10), (cx + 18 + {2: 3, 3: -2, 5: 3, 7: 3}.get(pose, 0), hy + 24)], 7), hair)
        if style == "pigtails":
            for side in (-1, 1): f.add(limb([(cx + side * 13, hy + 8), (cx + side * 19, hy + 13), (cx + side * 18, hy + 27 - (6 if pose == 5 else 0))], 7), hair)
        if style == "spiky":
            poly(((cx - 15, hy + 10), (cx - 18, hy - 2), (cx - 9, hy), (cx - 7, hy - 9), (cx, hy - 2), (cx + 6, hy - 9), (cx + 9, hy), (cx + 18, hy - 3), (cx + 15, hy + 10)), hair)
        if style == "mohawk":
            poly(((cx - 5, hy + 6), (cx - 8, hy - 8), (cx - 3, hy - 5), (cx, hy - 14), (cx + 3, hy - 5), (cx + 8, hy - 8), (cx + 5, hy + 6)), hair)
        if style not in ("scarf", "mohawk", "bald"):
            if behind: f.add(lambda d: d.pieslice(s(cx - 15.5, hy - 3, cx + 15.5, hy + 31), 0, 360, 255), hair)
            elif style == "side": f.add(lambda d: (d.pieslice(s(cx - 15.5, hy - 3, cx + 15.5, hy + 27), 180, 360, 255), d.polygon([(a * SS, b * SS) for a, b in ((cx - 15, hy + 11), (cx + 15, hy + 11), (cx + 14, hy + 15), (cx + 4, hy + 11), (cx - 15, hy + 20))], 255)), hair)
            else: f.add(cap_of_hair, hair)
            f.dots([(cx - 9 + i, hy + 3 - (i > 2)) for i in range(6)], shade(hair, -.55)); f.dots([(cx - 10 + i, hy + 4) for i in range(4)], shade(hair, -.55))
    if not behind:
        joy = pose in (1, 4, 5, 7, 9, 10)
        ey = int(hy + 17)
        gap = 5 if suit else 6
        for ex in (cx - gap - 1, cx + gap):
            if joy: f.dots([(ex - 1, ey + 1), (ex, ey), (ex + 1, ey), (ex + 2, ey + 1)], INK)
            else: f.dots([(ex + a, ey + b) for a in (0, 1) for b in (-1, 0, 1, 2)], INK); f.dots([(ex, ey - 1)], "#ffffff")
        f.dots([(cx - gap - 4, ey + 4), (cx - gap - 3, ey + 4), (cx + gap + 2, ey + 4), (cx + gap + 3, ey + 4)], "#ff8fb4")
        if extra == "beard": f.add(lambda d: d.chord(s(cx - 12, hy + 8, cx + 12, hy + 30), 20, 160, 255), hair)
        if joy: f.dots([(cx - 2 + i, ey + 5) for i in range(5)] + [(cx - 1 + i, ey + 6) for i in range(3)], "#c9265f")
        else: f.dots([(cx - 2, ey + 5), (cx - 1, ey + 6), (cx, ey + 6), (cx + 1, ey + 5)], INK if extra != "beard" else "#ffffff")
        if extra == "shades":
            f.dots([(cx - 10 + i, ey + j) for i in range(20) for j in range(-1, 3) if not (8 < i < 12 and j > 0)], INK); f.dots([(cx - 8, ey), (cx - 7, ey), (cx + 4, ey), (cx + 5, ey)], "#8fe6ff")
        if extra == "glasses":
            for side in (-1, 1): f.dots([(cx + side * 6 + a, ey + b) for a in range(-4, 5) for b in (-3, 4) if abs(a) < 4] + [(cx + side * 6 + a, ey + b) for a in (-4, 4) for b in range(-2, 4)], "#ff4fa8")
    if extra == "ears":
        for side in (-1, 1): poly(((cx + side * 4, hy - 2), (cx + side * 13, hy - 10), (cx + side * 14, hy + 3)), "#ff5fb4")
    if extra == "cap":
        f.add(lambda d: d.pieslice(s(cx - 16, hy - 5, cx + 16, hy + 19), 180, 360, 255), "#35c9f5")
        if not behind: f.add(lambda d: d.rounded_rectangle(s(cx - 20, hy + 5, cx + 4, hy + 9), 2 * SS, 255), "#2fa4f5")
    if extra == "beanie":
        f.add(lambda d: d.pieslice(s(cx - 16, hy - 7, cx + 16, hy + 21), 180, 360, 255), "#ffb04a"); f.add(lambda d: d.rounded_rectangle(s(cx - 17, hy + 4, cx + 17, hy + 10), 2 * SS, 255), "#ff7a5c"); round_at(cx, hy - 8, 4, 4, "#ffffff")
    if extra == "flowers":
        for i in range(5): round_at(cx - 12 + i * 6, hy + 3 - (2 - abs(i - 2)) * 2, 3, 3, ("#ff7cc6", "#ffe36e", "#ffffff")[i % 3])
    if extra == "phones":
        f.add(lambda d: d.arc(s(cx - 17, hy - 5, cx + 17, hy + 29), 180, 360, 255, 3 * SS), "#ffffff")
        for side in (-1, 1): f.add(lambda d: d.rounded_rectangle(s(cx + side * 16 - 3.5, hy + 9, cx + side * 16 + 3.5, hy + 20), 3 * SS, 255), "#ff4fa8")
    if extra == "party": poly(((cx - 7, hy + 1), (cx + 2, hy - 15), (cx + 8, hy + 1)), "#ff7cc6"); round_at(cx + 2, hy - 15, 2.5, 2.5, "#ffe36e")
    if pose == 8: arm(0); arm(1)
    return Image.fromarray(f.px)


def duck():
    """A giant blow-up duck for the crowd to carry."""
    w, h = 110, 88
    global W, H
    old = W, H
    W, H = w, h
    try:
        px = Figure()
        px.add(lambda d: d.ellipse(s(8, 36, 94, 84), 255), "#ffd84a")
        px.add(lambda d: d.polygon([(a * SS, b * SS) for a, b in ((6, 40), (2, 28), (24, 42))], 255), "#ffd84a")
        px.add(lambda d: d.ellipse(s(54, 6, 96, 48), 255), "#ffd84a")
        px.add(lambda d: d.ellipse(s(20, 46, 60, 72), 255), "#ffb93a")
        px.add(lambda d: d.polygon([(a * SS, b * SS) for a, b in ((90, 24), (107, 28), (104, 35), (88, 36))], 255), "#ff7a3c")
        px.add(lambda d: d.ellipse(s(76, 17, 85, 28), 255), INK, False)
        px.dots([(79, 19), (80, 19), (79, 20), (80, 20), (81, 20)], "#ffffff")
        px.dots([(84 + i, 34) for i in range(5)], "#ff8fb4")
        px.dots([(62 + i, 12 - i // 2) for i in range(7)] + [(61 + i, 13 - i // 2) for i in range(5)], "#fff6c8")
        px.dots([(18 + i, 50 - i // 3) for i in range(12)], "#fff6c8")
    finally:
        W, H = old
    return Image.fromarray(px.px)


# skin, hair, top, legs, hair style, outfit, extra, taller by, wider by
PEOPLE = [
    ("#ffd9c7", "#ff5fb4", "#35c9f5", "#35339f", "long", "heart", "", -3, 0),
    ("#c98a62", "#35339f", "#ffe36e", "#5a2ec8", "spiky", "tee", "shades", 5, 1),
    ("#ffe3d4", "#8f6bff", "#ff7cc6", "", "short", "dress", "boots", 0, 0),
    ("#a86a48", "#24172f", "#8fe6ff", "#ff5fb4", "buns", "stripe", "", -4, 1),
    ("#ffd9c7", "#35c9f5", "#ffffff", "#4f86f0", "tail", "tee", "ears", 1, 0),
    ("#e8b08a", "#5a2ec8", "#ff5fb4", "#35339f", "short", "hoodie", "cap", -6, 3),
    ("#8a5238", "#2a1b3a", "#ffb04a", "#5a2ec8", "afro", "vest", "glasses", 4, 0),
    ("#ffe3d4", "#2a57b5", "#ff9fd6", "#5a2ec8", "side", "jacket", "phones", 6, 0),
    ("#ffe3d4", "#ffffff", "#5fd89a", "", "frog", "suit", "", -5, 3),
    ("#e8b08a", "#8a4a2a", "#4f86f0", "#35339f", "bald", "overalls", "beard", 2, 5),
    ("#c98a62", "#ff7cc6", "#7a4be0", "#35339f", "scarf", "dress", "", -1, 1),
    ("#ffd9c7", "#a8ff8a", "#35339f", "#2a1b5e", "mohawk", "vest", "sticks", 6, 0),
    ("#8a5238", "#ffb0dc", "#6a4df0", "", "pigtails", "skirt", "flowers", -3, 0),
    ("#ffe3d4", "#ffe3f2", "#ffb0dc", "", "bunny", "suit", "", -2, 2),
    ("#a86a48", "#35c9f5", "#ff5f8f", "#ffffff", "knot", "tee", "sticks", 3, 0),
    ("#ffd9c7", "#ff9a4a", "#8f6bff", "", "bob", "shorts", "scarf", 0, 2),
    ("#ffe3d4", "#dff4ff", "#4f86f0", "", "shark", "suit", "tail", 3, 3),
    ("#c98a62", "#2a1b5e", "#5fd8ff", "#7a4be0", "short", "hoodie", "beanie", 1, 1),
    ("#ffe3d4", "#ffe36e", "#ff7cc6", "#35339f", "long", "jacket", "party", 4, 0),
    ("#ffd9c7", "#2a1b5e", "#ffffff", "", "panda", "suit", "", -4, 4),
]

if __name__ == "__main__":
    sheet = Image.new("RGBA", (W * POSES, H * len(PEOPLE)))
    for row, look in enumerate(PEOPLE):
        for pose in range(POSES):
            sheet.paste(dancer(look, pose), (pose * W, row * H))
    sheet.save(OUT / "dancers.png", optimize=True)
    duck().save(OUT / "duck.png", optimize=True)
    show = Image.new("RGBA", sheet.size, "#4a3fc4"); show.alpha_composite(sheet)
    half = len(PEOPLE) // 2
    for n in (0, 1):
        show.crop((0, H * half * n, W * POSES, H * half * (n + 1))).resize((W * POSES * 2, H * half * 2), 0).save(f"/tmp/club-{'ab'[n]}.png")
