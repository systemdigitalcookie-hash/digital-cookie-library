"""Draws the DJ. She is an original character: short fluffy blue hair with cyan tips, cat-ear headphones,
a white and navy track jacket, and mitts on the rare moment a hand shows. What she feels is in her face,
hair and shoulders. Shapes are drawn big as curves and settled into clean single pixels."""
import numpy as np
from PIL import Image, ImageDraw

W, H, SS = 256, 272, 4
INK = "#2a1b5e"
HAIR = ["#2b3fb0", "#3460dc", "#4687f6", "#6cb8ff", "#8fe6ff", "#d9f8ff"]
LINE = "#22308f"
SKIN = ["#fff0ea", "#ffd9d6", "#ffb4c6", "#e8809f"]
PINK = ["#a81f7c", "#dc3397", "#ff55ad", "#ff90cc", "#ffd3ec"]
WHITE = ["#8f8ae0", "#bdb9f6", "#dedcff", "#fbf9ff"]
MITT = ["#c92f8f", "#ff6db8", "#ffa6d6", "#ffe3f4"]
NAVY = ["#211c6b", "#35339f", "#5452cc"]


def rgba(c):
    return tuple(int(c[i:i + 2], 16) for i in (1, 3, 5)) + (255,)


def curve(points):
    """A smooth closed line through the points; a third value marks a sharp corner."""
    n = len(points)
    p = [np.array(q[:2], float) for q in points]
    sharp = [len(q) > 2 for q in points]
    out = []
    for i in range(n):
        a, b = p[i], p[(i + 1) % n]
        before = a if sharp[i] else p[i - 1]
        after = b if sharp[(i + 1) % n] else p[(i + 2) % n]
        for t in np.linspace(0, 1, 14, endpoint=False):
            out.append(.5 * (2 * a + (b - before) * t + (2 * before - 5 * a + 4 * b - after) * t ** 2
                             + (3 * a - before - 3 * b + after) * t ** 3))
    return [tuple((q + .5) * SS) for q in out]


def settle(im):
    return np.array(im.resize((W, H), Image.BOX)) > 127


def blob(points):
    im = Image.new("L", (W * SS, H * SS))
    ImageDraw.Draw(im).polygon(curve(points), 255)
    return settle(im)


def oval(cx, cy, rx, ry, turn=0):
    a = np.linspace(0, 2 * np.pi, 24, endpoint=False)
    c, s = np.cos(np.radians(turn)), np.sin(np.radians(turn))
    return blob([(cx + rx * np.cos(t) * c - ry * np.sin(t) * s, cy + rx * np.cos(t) * s + ry * np.sin(t) * c) for t in a])


def brush(points, widths):
    """A stroke that swells and thins: widths are spread along the line."""
    pts = [np.array(q, float) for q in points]
    im = Image.new("L", (W * SS, H * SS))
    d = ImageDraw.Draw(im)
    last = len(pts) - 1
    for i in range(last):
        a, b, before, after = pts[i], pts[i + 1], pts[max(i - 1, 0)], pts[min(i + 2, last)]
        for t in np.linspace(0, 1, 60):
            q = .5 * (2 * a + (b - before) * t + (2 * before - 5 * a + 4 * b - after) * t ** 2 + (3 * a - before - 3 * b + after) * t ** 3)
            r = np.interp((i + t) / last * (len(widths) - 1), range(len(widths)), widths) / 2 * SS
            x, y = (q + .5) * SS
            d.ellipse((x - r, y - r, x + r, y + r), 255)
    return settle(im)


def mirror(points):
    return [(255 - q[0], *q[1:]) for q in points][::-1]


def ring(mask):
    out = np.zeros_like(mask)
    big = np.pad(mask, 1)
    for dy, dx in ((0, 1), (0, -1), (1, 0), (-1, 0)):
        out |= np.roll(big, (dy, dx), (0, 1))[1:-1, 1:-1]
    return out & ~mask


def moved(mask, dx, dy):
    return np.roll(np.pad(mask, 12), (dy, dx), (0, 1))[12:-12, 12:-12]


class Sheet:
    def __init__(self):
        self.px = np.zeros((H, W, 4), "u1")
        self.last = np.zeros((H, W), bool)

    def put(self, mask, colour, line=INK):
        """A flat shape with a line round it. Later details stay inside it."""
        if line:
            self.px[ring(mask)] = rgba(line)
        self.px[mask] = rgba(colour)
        self.last = mask
        return self

    def on(self, mask, colour, within=None):
        self.px[mask & (self.last if within is None else within)] = rgba(colour)
        return self

    def solid(self):
        return self.px[..., 3] > 0

    def under(self, other):
        keep = self.solid()
        out = other.px.copy()
        out[keep] = self.px[keep]
        self.px = out
        return self

    def image(self):
        return Image.fromarray(self.px)


Y, X = np.mgrid[0:H, 0:W]
CHECK = (X + Y) % 2 == 0


def strand(s, points, tip, lit=False):
    """One lock of hair: darker along one side, paler towards its tip."""
    m = blob(points)
    s.put(m, HAIR[2], LINE)
    s.on(m & ~moved(m, -4, 1), HAIR[1])
    s.on((Y > tip - 20) & ((Y > tip - 15) | CHECK), HAIR[3])
    s.on((Y > tip - 9) & ((Y > tip - 6) | CHECK), HAIR[4])
    if lit:
        s.on(m & ~moved(m, 3, 0), HAIR[3])
    return m


def hair_back():
    s = Sheet()
    shape = [(64, 64), (50, 104), (47, 142), (39, 168), (22, 181, 1), (43, 184), (37, 201, 1), (58, 193), (66, 207, 1), (84, 190),
             (128, 184), (172, 190), (190, 207, 1), (198, 193), (219, 201, 1), (213, 184), (234, 181, 1), (217, 168), (209, 142), (206, 104), (192, 64), (128, 30)]
    m = blob(shape)
    s.put(m, HAIR[0], INK)
    for side in (lambda p: p, mirror):
        for a, tip in (([(60, 120), (50, 158), (26, 180, 1), (50, 178), (68, 150)], 181),
                       ([(70, 130), (60, 176), (40, 199, 1), (62, 190), (80, 160)], 200),
                       ([(84, 140), (74, 180), (67, 204, 1), (84, 190), (96, 160)], 204)):
            k = blob(side(a)) & m
            s.on(k, HAIR[1], m)
            s.on(k & (Y > tip - 14) & ((Y > tip - 10) | CHECK), HAIR[2], m)
            s.on(k & (Y > tip - 6), HAIR[3], m)
    return s


def body():
    s = Sheet()
    neck = blob([(113, 160), (114, 190), (106, 206), (150, 206), (142, 190), (143, 160)])
    s.put(neck, SKIN[1])
    s.on(blob([(110, 160), (112, 184), (128, 194), (146, 180), (146, 160)]), SKIN[2])
    shirt = blob([(106, 198), (128, 206), (150, 198), (156, 272, 1), (100, 272, 1)])
    s.put(shirt, PINK[3]); s.on(blob([(118, 200), (128, 210), (150, 200), (150, 240), (122, 250)]), PINK[2])
    for flip in (False, True):
        side = mirror if flip else (lambda p: p)
        dark = flip
        sleeve = blob(side([(62, 210), (40, 222), (27, 246), (22, 276), (64, 276), (70, 236)]))
        s.put(sleeve, NAVY[1])
        s.on(sleeve & ~moved(sleeve, 4, 2), NAVY[2] if not flip else PINK[2])
        s.on(blob(side([(60, 232), (52, 250), (54, 276), (70, 276), (72, 226)])), NAVY[0])
        for dy in (0, 7):
            s.on(brush(side([(22, 250 + dy), (42, 246 + dy), (66, 250 + dy)]), [3.4]), WHITE[3])
        front = blob(side([(108, 196), (86, 204), (60, 211), (64, 236), (62, 276), (127, 276, 1), (125, 240), (112, 212)]))
        s.put(front, WHITE[3])
        s.on(blob(side([(62, 208), (70, 236), (66, 276), (84, 276), (80, 246), (74, 220)])), WHITE[2])
        s.on(blob(side([(112, 214), (116, 240), (110, 276), (127, 276), (126, 240)])), WHITE[2])
        s.on(blob(side([(84, 240), (92, 256), (90, 276), (100, 276), (98, 256)])), WHITE[1] if dark else WHITE[2])
        s.on(brush(side([(76, 226), (84, 236), (86, 250)]), [.5, 2, .5]), WHITE[1])
        s.on(brush(side([(125, 238), (126, 276)]), [2.5]), PINK[2])
        collar = blob(side([(107, 184), (94, 196), (98, 212), (118, 236), (127, 240, 1), (123, 222), (112, 204)]))
        s.put(collar, NAVY[1])
        s.on(collar & ~moved(collar, 3, 2), NAVY[2])
        s.on(brush(side([(99, 198), (106, 214), (122, 234)]), [1.6]), PINK[3])
    # a small star pin
    a = [np.pi * (i / 5 - .5) for i in range(10)]
    pin = blob([(82 + (7 if i % 2 == 0 else 3) * np.cos(t), 228 + (7 if i % 2 == 0 else 3) * np.sin(t), 1) for i, t in enumerate(a)])
    s.put(pin, "#ffe36e")
    return s


FACE = [(74, 80), (73, 112), (77, 138), (87, 157), (106, 173), (121, 181), (128, 182.5), (135, 181), (150, 173), (169, 157), (179, 138), (183, 112), (182, 80)]


def eye(s, flip, mood):
    side = mirror if flip else (lambda p: p)
    cx = 154 if flip else 101
    face = blob(FACE)
    brow = {"wide": -8, "star": -5, "sad": 0, "focus": 5}.get(mood, 0)
    tilt = {"focus": 5, "sad": -6}.get(mood, 0)   # towards the nose: down when focused, up when sad
    s.on(brush(side([(88, 111 + brow), (100, 107 + brow + tilt * .4), (113, 111 + brow + tilt)]), [1, 2.4, 1.4]), HAIR[1], face)
    if mood == "dizzy":            # a spiral
        turns = np.linspace(0, 4.4 * np.pi, 26)
        s.on(oval(cx, 135, 15, 18), "#ffffff", face)
        s.on(brush([(cx + (1 + t * .95) * np.cos(t) * (1 if not flip else -1), 135 + (1 + t * 1.12) * np.sin(t)) for t in turns], [2.6]), INK, face)
        return
    if mood == "heart":
        h = blob([(cx, 127), (cx + 7, 120), (cx + 15, 126), (cx + 13, 137), (cx, 152, 1), (cx - 13, 137), (cx - 15, 126), (cx - 7, 120)])
        s.on(h | ring(h), INK, face); s.on(h, PINK[2], face)
        s.on(h & ~moved(h, -3, -3), PINK[1], face); s.on(oval(cx - 7, 128, 3, 4, 30), "#ffffff", face)
        s.on(brush(side([(83, 124), (92, 116), (104, 114), (116, 119)]), [1.5, 3.6, 3.6, 1.5]), INK, face)
        return
    if mood in ("closed", "happy", "squeeze"):
        if mood == "squeeze":      # > <
            s.on(brush(side([(88, 126), (110, 136)]), [3.4, 3.6]), INK, face)
            s.on(brush(side([(110, 136), (89, 146)]), [3.6, 2.4]), INK, face)
            return
        up = mood == "happy"
        line = [(86, 141), (93, 131), (102, 128), (111, 132), (116, 141)] if up else [(85, 133), (93, 140), (102, 142), (111, 139), (116, 133)]
        s.on(brush(side(line), [1.5, 3.4, 3.8, 3, 1.5]), INK, face)
        for a in ([(87, 139), (82, 136)], [(90, 135), (85, 130)]) if up else ([(88, 137), (82, 140)], [(93, 140), (89, 146)]):
            s.on(brush(side(a), [2.4, .8]), INK, face)
        return
    drop = {"half": 11, "focus": 5, "sad": 3, "wide": -2}.get(mood, 0)
    look = {"left": -5, "right": 5}.get(mood, 0)
    white = blob(side([(86, 131), (91, 120 + min(drop, 0)), (102, 116 + min(drop, 0)), (113, 120 + min(drop, 0)), (117, 132), (115, 146), (108, 153), (96, 153), (88, 145)]))
    if drop > 0:
        white &= Y > 119 + drop
    s.on(white, "#ffffff", face)
    s.on(white & (Y < 124 + drop), WHITE[1], face)
    small = mood == "wide"
    px, py = cx + look, 135
    iris = oval(px, py, 9 if small else 13.4, 12 if small else 18) & white
    s.on(iris, "#3b1f9e", face)
    star = mood == "star"
    tones = ((126, "#a81f9e"), (132, "#e63fb0"), (138, "#ff6fc0"), (143, "#ff9ad4"), (147, "#ffd3ec")) if star else \
            ((128, "#5a34d6"), (134, "#8a4af0"), (139, "#d65cf0"), (143, "#ff86cf"), (147, "#ffc4e6"))
    for top, colour in tones:
        s.on(iris & ((Y > top) | ((Y > top - 2) & CHECK)), colour, face)
    s.on(iris & ~(oval(px, py, 7.8 if small else 12, 10.8 if small else 16.6)), "#3b1f9e", face)
    if star:
        a = [np.pi * (i / 5 - .5) for i in range(10)]
        s.on(blob([(px + (9.5 if i % 2 == 0 else 4) * np.cos(t), 135 + (9.5 if i % 2 == 0 else 4) * np.sin(t), 1) for i, t in enumerate(a)]) & iris, "#fff3a8", face)
        s.on(oval(px - 7, 125, 2.6, 3) & white, "#ffffff", face)
    else:
        s.on(oval(px, 134, 2.6 if small else 4.6, 3.6 if small else 7) & iris, INK, face)
        if not small:
            s.on(oval(px, 137.5, 2, 2.6) & iris, "#8a4af0", face)
        s.on(oval(px - (3.5 if small else 5), 127 + drop + (4 if small else 0), 2.6 if small else 4.8, 3 if small else 6, 20) & white, "#ffffff", face)
        s.on(oval(px + (3 if small else 6), 142 - (2 if small else 0), 1.6 if small else 2.4, 1.8 if small else 2.8) & white, "#ffffff", face)
    if mood == "sad":
        s.on(oval(px + 1, 149, 7, 3) & white, "#d9f8ff", face)
    lid = [(83, 133 + drop), (87, 123 + drop), (94, 117.5 + drop), (104, 115.5 + drop), (113, 119 + drop + tilt * .5), (118, 127 + drop + tilt * .5)]
    s.on(brush(side(lid), [2, 5, 5.2, 4.4, 3.4, 1.2]), INK, face)
    for a in ([(87, 124 + drop), (80, 121 + drop)], [(85, 129 + drop), (78, 129 + drop)], [(91, 119 + drop), (86, 114 + drop)]):
        s.on(brush(side(a), [3, .8]), INK, face)
    s.on(brush(side([(92, 153), (101, 155), (109, 153)]), [.8, 1.6, .8]), "#7a3b8c", face)


EYES = {"open": ("open",) * 2, "half": ("half",) * 2, "closed": ("closed",) * 2, "happy": ("happy",) * 2, "wink": ("open", "happy"),
        "star": ("star",) * 2, "wide": ("wide",) * 2, "focus": ("focus",) * 2, "sad": ("sad",) * 2, "squeeze": ("squeeze",) * 2,
        "left": ("left",) * 2, "right": ("right",) * 2,
        "heart": ("heart",) * 2, "dizzy": ("dizzy",) * 2, "smirk": ("half", "open")}


def eyes(mood):
    s = Sheet()
    eye(s, False, EYES[mood][0])
    eye(s, True, EYES[mood][1])
    return s


MOUTHS = ("smile", "laugh", "sing", "oh", "cat", "line", "pout", "shout", "grin", "tongue", "wavy", "yawn")


def mouth(kind):
    s = Sheet()
    everywhere = np.ones((H, W), bool)
    if kind in ("smile", "laugh"):
        w = 2 if kind == "laugh" else -2.5
        s.put(blob([(116 - w, 160), (128, 162.5), (140 + w, 160), (137 + w, 168), (128, 172 + w * 1.4), (119 - w, 168)]), "#a8205c", INK)
        s.on(oval(128, 174 + w * 1.4, 6.5, 5.5), "#ff7fa0")
        s.on(blob([(116, 159), (128, 162), (140, 159), (138, 163.5), (128, 165), (118, 163.5)]), "#ffffff")
    elif kind == "sing":
        s.put(blob([(121, 160), (128, 158.5), (135, 160), (136, 167), (128, 174.5), (120, 167)]), "#a8205c", INK)
        s.on(oval(128, 173.5, 6, 4.5), "#ff7fa0"); s.on(Y < 162, "#ffffff")
    elif kind == "oh":
        s.put(oval(128, 166, 4.2, 5.4), "#a8205c", INK); s.on(oval(128, 169.5, 3, 2.4), "#ff7fa0")
    elif kind == "shout":
        s.put(blob([(112, 157), (128, 155.5), (144, 157), (143, 168), (136, 178), (128, 180.5), (120, 178), (113, 168)]), "#a8205c", INK)
        s.on(oval(128, 180, 10, 7.5), "#ff7fa0"); s.on(Y < 160.5, "#ffffff")
    elif kind == "grin":
        m = blob([(112, 159, 1), (128, 162), (144, 159, 1), (139, 169), (128, 172.5), (117, 169)])
        s.put(m, "#ffffff", INK); s.on(brush([(115, 165), (128, 167.5), (141, 165)], [1]), WHITE[1])
        for x in (121, 128, 135):
            s.on((X == x) & (Y > 160), WHITE[2])
    elif kind == "tongue":
        t = blob([(127, 165), (137, 164), (138, 172), (133, 176.5), (128, 173)])
        s.put(t, "#ff7fa0", INK); s.on(brush([(132.5, 167), (133, 172)], [1.2]), "#e0507c")
        s.on(brush([(115, 161), (121, 166), (128, 166.5), (135, 166), (141, 161)], [1.4, 2.2, 2.2, 2.2, 1.4]), INK, everywhere)
    elif kind == "wavy":
        s.on(brush([(114, 166), (119, 162.5), (124, 166.5), (129, 162.5), (134, 166.5), (138, 163), (142, 166)], [1.4, 2.3, 2.3, 2.3, 2.3, 2.3, 1.4]), INK, everywhere)
    elif kind == "yawn":
        s.put(oval(128, 169, 8, 10.5), "#a8205c", INK); s.on(oval(128, 177, 6.5, 5), "#ff7fa0")
    elif kind == "cat":
        s.on(brush([(115, 161), (119, 166), (124, 166), (128, 161.5)], [1.4, 2.2, 2.2, 1.6]), INK, everywhere)
        s.on(brush([(128, 161.5), (132, 166), (137, 166), (141, 161)], [1.6, 2.2, 2.2, 1.4]), INK, everywhere)
    elif kind == "line":
        s.on(brush([(119, 163), (128, 166), (137, 163)], [1, 2.2, 1]), INK, everywhere)
    else:
        s.on(brush([(121, 167), (128, 163), (135, 167)], [1, 2.2, 1]), INK, everywhere)
    return s


def face():
    s = Sheet()
    m = blob(FACE)
    s.put(m, SKIN[0])
    s.on(m & ~moved(m, -5, -2) & (X > 128) & (Y > 120), SKIN[1])
    # shade cast by the fringe
    s.on(blob([(70, 70), (74, 124), (84, 112), (92, 122), (106, 112), (118, 126), (130, 116), (142, 124), (156, 112), (168, 122), (184, 124), (186, 70)]), SKIN[1])
    for cx in (87, 168):
        s.on(oval(cx, 153, 9, 4.6) & CHECK, SKIN[2], m)
        s.on(oval(cx, 153, 6.5, 3.2), SKIN[2], m)
        for i in (-3, 1, 5):
            s.on(brush([(cx + i, 151), (cx + i - 2, 155)], [1.2]), SKIN[3], m)
    s.on(brush([(127, 150), (129, 152.5)], [1.6, 1]), SKIN[3], m)
    s.on(brush([(126, 148), (126, 149)], [1]), "#ffffff", m)
    s.on(brush([(125, 178), (131, 178)], [.9]), SKIN[2], m)
    return s


def hair_front(s):
    crown = blob([(62, 128), (57, 96), (64, 60), (88, 32), (128, 21), (168, 32), (192, 60), (199, 96), (194, 128), (180, 104), (128, 92), (76, 104)])
    s.put(crown, HAIR[2], LINE)
    s.on(crown & ~moved(crown, -7, 2), HAIR[1])
    # long locks in front of the ears, then the fringe, outside to inside
    strand(s, [(68, 78), (61, 112), (64, 142), (76, 171, 1), (80, 146), (80, 122), (90, 92)], 171, True)
    strand(s, [(188, 78), (195, 112), (192, 142), (180, 171, 1), (176, 146), (176, 122), (166, 92)], 171)
    strand(s, [(84, 62), (70, 90), (68, 110), (71, 128, 1), (77, 119, 1), (83, 130, 1), (92, 112), (102, 92), (108, 70)], 130, True)
    strand(s, [(172, 62), (185, 90), (187, 112), (183, 134, 1), (177, 121, 1), (172, 128, 1), (164, 108), (152, 90), (148, 70)], 133)
    strand(s, [(152, 58), (167, 84), (171, 106), (170, 124, 1), (161, 111, 1), (155, 119, 1), (146, 102), (138, 86), (134, 64)], 123)
    strand(s, [(102, 56), (85, 86), (82, 104), (84, 121, 1), (91, 112, 1), (99, 126, 1), (109, 106), (117, 88), (122, 62)], 125, True)
    strand(s, [(146, 54), (154, 82), (157, 102), (154, 120, 1), (146, 107, 1), (140, 114, 1), (132, 98), (128, 82), (124, 58)], 119)
    strand(s, [(114, 52), (102, 82), (103, 102), (110, 117, 1), (115, 108, 1), (129, 131, 1), (134, 110), (136, 86), (132, 54)], 130, True)
    # blend the roots back into the crown
    roots = blob([(64, 84), (66, 58), (90, 34), (128, 24), (166, 34), (190, 58), (192, 84), (170, 72), (128, 66), (86, 72)])
    s.last = roots | crown
    s.on(roots, HAIR[2], roots)
    s.on(roots & ~moved(roots, -7, 3) & (X > 128), HAIR[1], roots)
    for a in ([(122, 27), (100, 44), (86, 78)], [(124, 27), (110, 46), (101, 78)], [(127, 27), (124, 46), (126, 66)],
              [(130, 27), (140, 46), (144, 66)], [(132, 27), (156, 44), (166, 70)], [(118, 27), (84, 46), (70, 80)], [(138, 27), (172, 46), (187, 80)]):
        s.on(brush(a, [.6, 1.7, 1.2]), HAIR[1], roots)
    for a in ([(95, 84), (89, 100), (90, 112)], [(113, 80), (110, 98), (118, 112)], [(122, 78), (122, 100), (127, 118)], [(141, 80), (147, 98), (151, 110)],
              [(156, 82), (162, 98), (166, 112)], [(174, 84), (180, 102), (181, 120)], [(78, 90), (74, 106), (77, 117)], [(69, 110), (71, 136), (75, 156)], [(187, 110), (185, 136), (181, 156)]):
        s.on(brush(a, [.5, 1.6, .5]), HAIR[1], s.solid())
    # the glossy ring: a zigzag band that breaks between the locks
    gloss = [(70, 76, 1), (77, 62), (89, 52), (104, 46), (118, 44, 1), (114, 53, 1), (108, 49, 1), (102, 62, 1), (96, 54, 1), (88, 72, 1), (84, 62, 1)]
    for g, pale in ((gloss, HAIR[4]), ([(134, 44, 1), (150, 46), (162, 51), (170, 57, 1), (164, 64, 1), (158, 55, 1), (152, 60, 1), (146, 51, 1), (138, 53, 1)], HAIR[3])):
        k = blob(g)
        s.on(k, pale, s.last)
        s.on(k & ~moved(k, 0, 3), HAIR[5] if pale == HAIR[4] else HAIR[4], s.last)


def headphones(s):
    a = np.linspace(np.pi * 1.03, np.pi * 1.97, 15)
    for cx, lean in ((78, -1), (177, 1)):    # cat ears stand on the band
        ear = blob([(cx - 17, 42 - 5 * lean, 1), (cx - 9 + 2 * lean, 20), (cx + 8 * lean, 1, 1), (cx + 11 + 2 * lean, 18), (cx + 17, 42 + 5 * lean, 1)])
        s.put(ear, PINK[2])
        s.on(ear & ~moved(ear, -4, 0), PINK[1])
        s.on(blob([(cx - 8, 38 - 4 * lean, 1), (cx + 7 * lean, 9, 1), (cx + 9, 38 + 4 * lean, 1)]), PINK[4])
        s.on(ear & ~moved(ear, 2, 1) & (X < cx + 4), PINK[3])
    arc = lambda r, dy=0: [(128 + (74 + r) * np.cos(t), 104 + dy + (86 + r) * np.sin(t)) for t in a]
    band = brush(arc(0), [11])
    s.put(band, PINK[2])
    s.on(brush(arc(-4), [3.4]), PINK[1])
    s.on(brush(arc(2.6)[2:10], [1, 2.6, 2.6, 1]), PINK[4])
    for cx, lean in ((56, -1), (199, 1)):
        cushion = oval(cx - 7 * lean, 128, 10, 27)
        s.put(cushion, NAVY[1]); s.on(cushion & ~moved(cushion, 3, 2), NAVY[2])
        cup = oval(cx, 128, 13.5, 30)
        s.put(cup, PINK[2])
        s.on(cup & ~moved(cup, -4, -3), PINK[1])
        s.on(oval(cx + 1, 129, 8.6, 21), PINK[0])
        s.on(oval(cx, 128, 8, 20.5), "#9ff2ff")
        s.on(oval(cx, 128, 5.8, 17.5), PINK[2])
        s.on(oval(cx - 1, 126, 3.6, 13.5), PINK[3])
        s.on(brush([(cx - 8, 110), (cx - 10, 122), (cx - 9, 134)], [1, 2.6, 1]), PINK[4])


def mitt(cx, cy, turn=0, heart=True):
    """A plump mitt with its thumb towards her face."""
    c, n = np.cos(np.radians(turn)), np.sin(np.radians(turn))
    at = lambda pts: [(cx + q[0] * c - q[1] * n, cy + q[0] * n + q[1] * c, *q[2:]) for q in pts]
    s = Sheet()
    thumb = blob(at([(-10, 14), (-20, 6), (-25, -4), (-20, -10), (-13, -6), (-7, 2), (-4, 12)]))
    s.put(thumb, MITT[1]); s.on(thumb & ~moved(thumb, 2, 2), MITT[2])
    m = blob(at([(-13, 17), (-15, 2), (-13, -14), (-3, -24), (8, -23), (16, -12), (17, 4), (14, 18), (0, 21)]))
    s.put(m, MITT[1])
    s.on(m & ~moved(m, -5, -3), MITT[0])
    s.on(m & ~moved(m, 3, 3), MITT[2])
    s.on(brush(at([(-9, -6), (-8, -13), (-3, -18)]), [1, 3, 1]), MITT[3])
    if heart:
        h = blob(at([(1, -6), (5, -10), (9, -6), (7, 0), (1, 6, 1), (-5, 0), (-7, -6), (-3, -10)]))
        s.on(h, WHITE[3], m); s.on(h & ~moved(h, -2, -2), PINK[4], m)
    return s


def wear(s, glove):
    """Puts a mitt on top of an arm."""
    on = glove.solid()
    s.px[on] = glove.px[on]
    return s


def cuff(s, points, stripe):
    m = blob(points)
    s.put(m, NAVY[1]); s.on(m & ~moved(m, 3, 2), NAVY[2]); s.on(brush(stripe, [1.6]), PINK[3])


def arm_ear():
    """A mitt resting on the headphones. It is the only hand she shows, and it keeps still."""
    s = Sheet()
    sleeve = blob([(212, 166), (208, 194), (196, 216), (206, 246), (226, 254), (243, 236), (244, 206), (238, 162)])
    s.put(sleeve, WHITE[3])
    s.on(blob([(232, 160), (234, 204), (222, 236), (212, 250), (240, 250), (250, 200), (242, 160)]), WHITE[2])
    s.on(blob([(239, 170), (241, 210), (228, 246), (250, 240), (250, 170)]), WHITE[1])
    s.on(brush([(212, 200), (222, 206), (226, 214)], [.6, 2, .6]), WHITE[1])
    s.on(brush([(204, 218), (214, 222), (220, 232)], [.6, 2, .6]), WHITE[1])
    wear(s, mitt(218, 138, -22, heart=False))
    cuff(s, [(210, 153), (210, 168), (225, 173), (241, 165), (239, 149), (224, 157)], [(210, 164), (225, 169), (241, 161)])
    return s


def hair():
    s = Sheet()
    hair_front(s)
    headphones(s)
    return s


def antenna():
    """The two loose hairs on top: they stand up, droop and wobble with her mood."""
    s = Sheet()
    for a in ([(122, 24), (127, 8), (141, 3)], [(130, 24), (140, 13), (153, 14)]):
        k = brush(a, [5, 4, 1.2])
        s.px[ring(k) & ~k] = rgba(INK); s.px[k] = rgba(HAIR[2]); s.px[k & ~moved(k, 1, 1)] = rgba(HAIR[4])
    return s


def blush():
    """Extra colour on her cheeks for the big feelings."""
    s = Sheet()
    for cx in (86, 169):
        s.px[oval(cx, 152, 12, 6.5) & CHECK] = rgba(SKIN[2])
        s.px[oval(cx, 152, 9.5, 5)] = rgba("#ff9cb8")
        for i in (-5, -1, 3, 7):
            s.px[brush([(cx + i, 149), (cx + i - 3, 155)], [1.3])] = rgba(SKIN[3])
    s.px[~blob(FACE)] = 0
    return s


def signs():
    """Little signs that pop up beside her head, 28 pixels each: heart, sparkle, !, ?, drop, z."""
    strip = Image.new("RGBA", (28 * 6, 28))
    def star4(cx, cy, r):
        return blob([(cx, cy - r, 1), (cx + r * .25, cy - r * .25, 1), (cx + r, cy, 1), (cx + r * .25, cy + r * .25, 1), (cx, cy + r, 1),
                     (cx - r * .25, cy + r * .25, 1), (cx - r, cy, 1), (cx - r * .25, cy - r * .25, 1)])
    for i, kind in enumerate(("heart", "sparkle", "bang", "what", "drop", "z")):
        s = Sheet()
        if kind == "heart":
            m = blob([(14, 9), (19, 4), (24, 9), (22, 16), (14, 24, 1), (6, 16), (4, 9), (9, 4)])
            s.put(m, PINK[2]); s.on(m & ~moved(m, -3, -2), PINK[1]); s.on(oval(9, 9, 2, 2.6, 30), PINK[4])
        elif kind == "sparkle":
            m = star4(12, 13, 11) | star4(22, 6, 5) | star4(22, 22, 4)
            s.put(m, "#ffe36e"); s.on(star4(12, 13, 6), "#ffffff")
        elif kind == "bang":
            m = blob([(10, 3), (18, 3), (16.5, 16), (11.5, 16)]) | oval(14, 22, 2.8, 2.8)
            s.put(m, "#ffe36e"); s.on(m & ~moved(m, -2, 0), "#ffb347")
        elif kind == "what":
            m = brush([(8, 9), (12, 4), (19, 6), (18, 12), (14, 17)], [4.6]) | oval(14, 23, 2.6, 2.6)
            s.put(m, "#ffffff"); s.on(m & ~moved(m, -2, 0), WHITE[1])
        elif kind == "drop":
            m = blob([(14, 3, 1), (21, 15), (14, 23), (7, 15)])
            s.put(m, HAIR[4]); s.on(m & ~moved(m, -3, -2), HAIR[3]); s.on(oval(11, 15, 1.6, 3), "#ffffff")
        else:
            m = brush([(7, 6), (21, 6)], [4]) | brush([(21, 6), (7, 21)], [4]) | brush([(7, 21), (21, 21)], [4])
            s.put(m, "#ffffff")
        strip.paste(s.image().crop((0, 0, 28, 28)), (28 * i, 0))
    return strip


EYE_BOX, MOUTH_BOX = (68, 92, 188, 162), (104, 150, 152, 184)   # Dj.kt knows these places


def parts():
    """Back to front: hair behind, body, face, eyes, mouth, hair in front, arms. Eyes and mouths are strips of cut-outs."""
    looks = [eyes(m).image().crop(EYE_BOX) for m in EYES]
    mouths = [mouth(m).image().crop(MOUTH_BOX) for m in MOUTHS]
    def strip(ims):
        out = Image.new("RGBA", (ims[0].width, ims[0].height * len(ims)))
        for i, im in enumerate(ims):
            out.paste(im, (0, i * im.height))
        return out
    return {"dj-back": hair_back().image(), "dj-body": body().image(), "dj-face": face().image(), "dj-eyes": strip(looks), "dj-mouths": strip(mouths),
            "dj-hair": hair().image(), "dj-antenna": antenna().image(), "dj-blush": blush().image(), "dj-arm-ear": arm_ear().image(), "signs": signs()}


def dressed(p, eye="open", mouth="smile", arm=False, red=False):
    im = Image.new("RGBA", (W, H))
    for k in ("dj-back", "dj-body", "dj-face") + (("dj-blush",) if red else ()):
        im.alpha_composite(p[k])
    h = EYE_BOX[3] - EYE_BOX[1]; i = list(EYES).index(eye); im.alpha_composite(p["dj-eyes"].crop((0, i * h, 120, i * h + h)), EYE_BOX[:2])
    h = MOUTH_BOX[3] - MOUTH_BOX[1]; i = MOUTHS.index(mouth); im.alpha_composite(p["dj-mouths"].crop((0, i * h, 48, i * h + h)), MOUTH_BOX[:2])
    for k in ("dj-hair", "dj-antenna") + (("dj-arm-ear",) if arm else ()):
        im.alpha_composite(p[k])
    return im


if __name__ == "__main__":
    p = parts()
    poses = [("open", "sing", False, False), ("heart", "laugh", False, True), ("star", "shout", False, True), ("dizzy", "wavy", False, False),
             ("closed", "line", True, True), ("wink", "tongue", False, False), ("smirk", "grin", False, False), ("half", "yawn", False, False)]
    look = Image.new("RGBA", (W * 4, H * 2), "#ff9fd6")
    for i, pose in enumerate(poses):
        look.alpha_composite(dressed(p, *pose), (i % 4 * W, i // 4 * H))
    look.resize((look.width * 2, look.height * 2), Image.NEAREST).save("/tmp/dj.png")
