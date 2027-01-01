"""Draws the people of the night club: small round dancers with mitten hands, each in six poses. All original."""
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw

OUT = Path(__file__).parent.parent / "app/src/main/assets"
W, H, SS = 56, 94, 4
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


def dancer(look, pose):
    """pose: 0 stand, 1 dip, 2 sway left, 3 sway right, 4 arms up, 5 jump."""
    f = Figure()
    skin, hair, top, legs, style, extra = look
    cx = 28 + {2: -3, 3: 3}.get(pose, 0)
    y = {1: 4, 5: -5}.get(pose, 0) + 14
    hip = (28 + {2: 2, 3: -2}.get(pose, 0), y + 50)
    # legs and shoes
    for side in (-1, 1):
        foot = (28 + side * (7 if pose != 5 else 9), 86 if pose != 5 else 79 - (side > 0) * 3)
        knee = (hip[0] + side * (7 if pose in (1, 5) else 5), (hip[1] + foot[1]) / 2)
        f.add(limb([(hip[0] + side * 4, hip[1]), knee, foot], 7), legs)
        f.add(lambda d: d.rounded_rectangle(s(foot[0] - 5 + side, foot[1] - 1, foot[0] + 5 + side, foot[1] + 4), 2 * SS, 255), "#ffffff" if extra != "boots" else "#ff5fb4")
    # the arm behind
    shoulder = y + 35
    arms = {0: ((-13, 14), (13, 14)), 1: ((-14, 8), (14, 8)), 2: ((-15, -4), (12, 12)), 3: ((-12, 12), (15, -4)), 4: ((-20, -24), (20, -24)), 5: ((-21, -21), (21, -21))}[pose]
    def arm(i):
        side = -1 if i == 0 else 1
        hx, hy = cx + arms[i][0], shoulder + arms[i][1]
        elbow = (cx + side * 13, shoulder + (arms[i][1]) * .45 + 1)
        f.add(limb([(cx + side * 8, shoulder), elbow, (hx, hy)], 5.4), top if style != "dress" else skin)
        f.add(lambda d: d.ellipse(s(hx - 3.6, hy - 3.6, hx + 3.6, hy + 3.6), 255), skin)
    if style == "long":    # hair down the back
        f.add(lambda d: d.rounded_rectangle(s(cx - 15, y + 8, cx + 15, y + 44), 9 * SS, 255), shade(hair, .25))
    arm(0); arm(1)
    # body
    if style == "dress":
        f.add(lambda d: d.polygon([(a * SS, b * SS) for a, b in ((cx - 8, y + 31), (cx + 8, y + 31), (hip[0] + 15, hip[1] + 9), (hip[0] - 15, hip[1] + 9))], 255), top)
    else:
        f.add(lambda d: d.polygon([(a * SS, b * SS) for a, b in ((cx - 10, y + 32), (cx - 6, y + 30), (cx + 6, y + 30), (cx + 10, y + 32), (hip[0] + 8, hip[1] + 3), (hip[0] - 8, hip[1] + 3))], 255), top)
        if extra == "stripe":
            f.px[int(y + 40):int(y + 43)][np.all(f.px[int(y + 40):int(y + 43)] == rgba(top), axis=-1)] = rgba("#ffffff")
    # head
    f.add(lambda d: d.ellipse(s(cx - 14, y + 4, cx + 14, y + 31), 255), skin)
    hy = y + 4
    def cap_of_hair(d):
        d.pieslice(s(cx - 15.5, hy - 3, cx + 15.5, hy + 27), 180, 360, 255)
        for i, drop in enumerate((8, 4, 6, 3, 7)):
            x0 = cx - 15 + i * 6
            d.polygon([(a * SS, b * SS) for a, b in ((x0, hy + 11), (x0 + 6.3, hy + 11), (x0 + 3, hy + 11 + drop))], 255)
    if style == "buns":
        for side in (-1, 1):
            f.add(lambda d: d.ellipse(s(cx + side * 12 - 6, hy - 6, cx + side * 12 + 6, hy + 6), 255), hair)
    if style == "tail":
        f.add(limb([(cx + 11, hy + 4), (cx + 19, hy + 10), (cx + 18 + {2: 3, 3: -2, 5: 3}.get(pose, 0), hy + 24)], 7), hair)
    if style == "spiky":
        f.add(lambda d: d.polygon([(a * SS, b * SS) for a, b in ((cx - 15, hy + 10), (cx - 18, hy - 2), (cx - 9, hy), (cx - 7, hy - 9), (cx, hy - 2), (cx + 6, hy - 9), (cx + 9, hy), (cx + 18, hy - 3), (cx + 15, hy + 10))], 255), hair)
    f.add(cap_of_hair, hair)
    f.dots([(cx - 9 + i, hy + 3 - (i > 2)) for i in range(6)], shade(hair, -.55)); f.dots([(cx - 10 + i, hy + 4) for i in range(4)], shade(hair, -.55))
    # face
    joy = pose in (4, 5, 1)
    ey = int(hy + 17)
    for ex in (cx - 7, cx + 6):
        if joy:
            f.dots([(ex - 1, ey + 1), (ex, ey), (ex + 1, ey), (ex + 2, ey + 1)], INK)
        else:
            f.dots([(ex + a, ey + b) for a in (0, 1) for b in (-1, 0, 1, 2)], INK); f.dots([(ex, ey - 1)], "#ffffff")
    f.dots([(cx - 10, ey + 4), (cx - 9, ey + 4), (cx + 8, ey + 4), (cx + 9, ey + 4)], "#ff8fb4")
    if joy:
        f.dots([(cx - 2 + i, ey + 5) for i in range(5)] + [(cx - 1 + i, ey + 6) for i in range(3)], "#c9265f")
    else:
        f.dots([(cx - 2, ey + 5), (cx - 1, ey + 6), (cx, ey + 6), (cx + 1, ey + 5)], INK)
    if extra == "shades":
        f.dots([(cx - 10 + i, ey + j) for i in range(20) for j in range(-1, 3) if not (8 < i < 12 and j > 0)], INK); f.dots([(cx - 8, ey), (cx - 7, ey), (cx + 4, ey), (cx + 5, ey)], "#8fe6ff")
    if extra == "ears":
        for side in (-1, 1):
            f.add(lambda d: d.polygon([(a * SS, b * SS) for a, b in ((cx + side * 4, hy - 2), (cx + side * 13, hy - 10), (cx + side * 14, hy + 3))], 255), "#ff5fb4")
    if extra == "cap":
        f.add(lambda d: d.pieslice(s(cx - 16, hy - 5, cx + 16, hy + 19), 180, 360, 255), "#35c9f5"); f.add(lambda d: d.rounded_rectangle(s(cx - 20, hy + 5, cx + 4, hy + 9), 2 * SS, 255), "#2fa4f5")
    return Image.fromarray(f.px)


PEOPLE = [
    ("#ffd9c7", "#ff5fb4", "#35c9f5", "#35339f", "long", ""),
    ("#c98a62", "#35339f", "#ffe36e", "#5a2ec8", "spiky", "shades"),
    ("#ffe3d4", "#8f6bff", "#ff7cc6", "#ffffff", "dress", "boots"),
    ("#a86a48", "#24172f", "#8fe6ff", "#ff5fb4", "buns", "stripe"),
    ("#ffd9c7", "#35c9f5", "#ffffff", "#4f86f0", "tail", "ears"),
    ("#e8b08a", "#5a2ec8", "#ff5fb4", "#35339f", "short", "cap"),
    ("#8a5238", "#ffb0dc", "#6a4df0", "#35c9f5", "buns", ""),
    ("#ffe3d4", "#2a57b5", "#ff9fd6", "#5a2ec8", "spiky", "stripe"),
]

if __name__ == "__main__":
    sheet = Image.new("RGBA", (W * 6, H * len(PEOPLE)))
    for row, look in enumerate(PEOPLE):
        for pose in range(6):
            sheet.paste(dancer(look, pose), (pose * W, row * H))
    sheet.save(OUT / "dancers.png", optimize=True)
    show = Image.new("RGBA", sheet.size, "#4a3fc4"); show.alpha_composite(sheet)
    show.crop((0, 0, W * 6, H * 4)).resize((W * 18, H * 12), Image.NEAREST).save("/tmp/club-a.png")
    show.crop((0, H * 4, W * 6, H * 8)).resize((W * 18, H * 12), Image.NEAREST).save("/tmp/club-b.png")
