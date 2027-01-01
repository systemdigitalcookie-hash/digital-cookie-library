"""Draws the DJ. She is an original character: short fluffy blue hair with cyan tips, cat-ear headphones,
a white and navy track jacket. Shapes are drawn big as curves and settled into clean single pixels."""
import numpy as np
from PIL import Image, ImageDraw

W, H, SS = 256, 272, 4
INK = "#2a1b5e"
HAIR = ["#2b3fb0", "#3460dc", "#4687f6", "#6cb8ff", "#8fe6ff", "#d9f8ff"]
LINE = "#22308f"
SKIN = ["#fff0ea", "#ffd9d6", "#ffb4c6", "#e8809f"]
PINK = ["#a81f7c", "#dc3397", "#ff55ad", "#ff90cc", "#ffd3ec"]
WHITE = ["#8f8ae0", "#bdb9f6", "#dedcff", "#fbf9ff"]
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


def eye(s, flip, mood):
    side = mirror if flip else (lambda p: p)
    cx = 154 if flip else 101
    face = s.last
    if mood in ("closed", "happy"):
        up = mood == "happy"
        line = [(86, 141), (93, 131), (102, 128), (111, 132), (116, 141)] if up else [(85, 133), (93, 140), (102, 142), (111, 139), (116, 133)]
        s.on(brush(side(line), [1.5, 3.4, 3.8, 3, 1.5]), INK, face)
        for a in ([(87, 139), (82, 136)], [(90, 135), (85, 130)]) if up else ([(88, 137), (82, 140)], [(93, 140), (89, 146)]):
            s.on(brush(side(a), [2.4, .8]), INK, face)
        return
    drop = 11 if mood == "half" else 0
    white = blob(side([(86, 131), (91, 120), (102, 116), (113, 120), (117, 132), (115, 146), (108, 153), (96, 153), (88, 145)]))
    if drop:
        white &= Y > 130
    s.on(white, "#ffffff", face)
    s.on(white & (Y < 124 + drop), WHITE[1], face)
    iris = oval(cx, 135, 13.4, 18) & white
    s.on(iris, "#3b1f9e", face)
    for top, colour in ((128, "#5a34d6"), (134, "#8a4af0"), (139, "#d65cf0"), (143, "#ff86cf"), (147, "#ffc4e6")):
        s.on(iris & ((Y > top) | ((Y > top - 2) & CHECK)), colour, face)
    s.on(iris & ~(oval(cx, 135, 12, 16.6)), "#3b1f9e", face)
    s.on(oval(cx, 134, 4.6, 7) & iris, INK, face)
    s.on(oval(cx, 137.5, 2, 2.6) & iris, "#8a4af0", face)
    s.on(oval(cx - 5, 127 + drop, 4.8, 6, 20) & white, "#ffffff", face)
    s.on(oval(cx + 6, 142, 2.4, 2.8) & white, "#ffffff", face)
    s.on(oval(cx - 6.5, 143, 1.2, 1.4) & white, "#ffe3f4", face)
    # lashes: a heavy lid that thins towards the nose, two flicks outside
    lid = [(83, 133 + drop), (87, 123 + drop), (94, 117.5 + drop), (104, 115.5 + drop), (113, 119 + drop), (118, 127 + drop)]
    s.on(brush(side(lid), [2, 5, 5.2, 4.4, 3.4, 1.2]), INK, face)
    for a in ([(87, 124 + drop), (80, 121 + drop)], [(85, 129 + drop), (78, 129 + drop)], [(91, 119 + drop), (86, 114 + drop)]):
        s.on(brush(side(a), [3, .8]), INK, face)
    s.on(brush(side([(92, 153), (101, 155), (109, 153)]), [.8, 1.6, .8]), "#7a3b8c", face)
    s.on(brush(side([(90, 112), (101, 109), (113, 112)]), [.8, 1.5, .8]), SKIN[3], face)


def face(s, mood):
    m = blob([(74, 80), (73, 112), (77, 138), (87, 157), (106, 173), (121, 181), (128, 182.5), (135, 181), (150, 173), (169, 157), (179, 138), (183, 112), (182, 80)])
    s.put(m, SKIN[0])
    s.on(m & ~moved(m, -5, -2) & (X > 128) & (Y > 120), SKIN[1])
    # shade cast by the fringe
    s.on(blob([(70, 70), (74, 124), (84, 112), (92, 122), (106, 112), (118, 126), (130, 116), (142, 124), (156, 112), (168, 122), (184, 124), (186, 70)]), SKIN[1])
    for cx in (87, 168):
        s.on(oval(cx, 153, 9, 4.6) & CHECK, SKIN[2], m)
        s.on(oval(cx, 153, 6.5, 3.2), SKIN[2], m)
        for i in (-3, 1, 5):
            s.on(brush([(cx + i, 151), (cx + i - 2, 155)], [1.2]), SKIN[3], m)
    s.last = m
    eye(s, False, mood)
    s.last = m
    eye(s, True, mood)
    s.on(brush([(127, 150), (129, 152.5)], [1.6, 1]), SKIN[3], m)
    s.on(brush([(126, 148), (126, 149)], [1]), "#ffffff", m)
    wide = 2 if mood == "happy" else -2.5
    mouth = blob([(116 - wide, 160), (128, 162.5), (140 + wide, 160), (137 + wide, 168), (128, 172 + wide * 1.4), (119 - wide, 168)])
    s.put(mouth, "#a8205c", INK)
    s.on(oval(128, 174 + wide * 1.4, 6.5, 5.5), "#ff7fa0")
    s.on(blob([(116, 159), (128, 162), (140, 159), (138, 163.5), (128, 165), (118, 163.5)]), "#ffffff")
    s.on(brush([(125, 178), (131, 178)], [.9]), SKIN[2], m)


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


def arm(s):
    sleeve = blob([(216, 168), (211, 196), (196, 216), (206, 246), (226, 254), (243, 236), (244, 206), (238, 166)])
    s.put(sleeve, WHITE[3])
    s.on(blob([(232, 166), (234, 204), (222, 236), (212, 250), (240, 250), (250, 200), (242, 164)]), WHITE[2])
    s.on(blob([(239, 176), (241, 210), (228, 246), (250, 240), (250, 176)]), WHITE[1])
    s.on(brush([(212, 200), (222, 206), (226, 214)], [.6, 2, .6]), WHITE[1])
    s.on(brush([(204, 218), (214, 222), (220, 232)], [.6, 2, .6]), WHITE[1])
    cuff = blob([(213, 158), (212, 172), (226, 176), (241, 171), (239, 157), (226, 162)])
    s.put(cuff, NAVY[1]); s.on(cuff & ~moved(cuff, 3, 2), NAVY[2]); s.on(brush([(212, 168), (226, 172), (241, 167)], [1.6]), PINK[3])
    palm = blob([(213, 160), (208, 142), (212, 122), (224, 112), (235, 120), (238, 142), (236, 160), (225, 164)])
    s.put(palm, SKIN[0]); s.on(palm & ~moved(palm, -5, 0), SKIN[1])
    thumb = brush([(215, 156), (205, 153), (197, 146)], [11, 9, 7])
    s.put(thumb, SKIN[0]); s.on(thumb & ~moved(thumb, 0, -3), SKIN[1])
    for i, (x, y, r) in enumerate(((198, 137, 8.6), (194, 127, 9), (194, 116.5, 9), (199, 107, 8))):
        finger = brush([(226, 131 - 5 * i), (212, y + 3), (x, y)], [9.5, r + .6, r - .6])
        s.put(finger, SKIN[0])
        s.on(finger & ~moved(finger, 0, -3), SKIN[1])
        nail = oval(x - .5, y - .5, 2.9, 2.3, 15)
        s.on(nail, PINK[2], finger); s.on(nail & (X < x - 1) & (Y < y), PINK[4], finger)
    knuckles = blob([(222, 110), (232, 118), (236, 140), (226, 142), (222, 128)])
    s.on(knuckles, SKIN[0], knuckles & palm)


def head(mood):
    s = Sheet()
    face(s, mood)
    hair_front(s)
    headphones(s)
    # two loose hairs on top, over the band
    for a in ([(122, 22), (128, 8), (142, 4)], [(130, 22), (140, 14), (152, 15)]):
        k = brush(a, [4.5, 3.6, 1])
        s.px[ring(k) & ~k] = rgba(INK); s.px[k] = rgba(HAIR[2]); s.px[k & ~moved(k, 1, 1)] = rgba(HAIR[4])
    # evening light from behind: a thin warm edge down her left side
    solid = s.solid()
    inner = solid & ~ring(~solid)
    edge = inner & ~moved(inner, 2, 0) & (X < 75) & (Y > 60)
    blue = s.px[..., 2].astype(int) - s.px[..., 0] > 90
    s.px[edge & blue] = rgba("#ffb0e0")
    arm(s)
    return s


MOODS = ("open", "half", "closed", "happy")


def parts():
    """Back to front: hair behind, body, then the head once per mood."""
    return {"dj-back": hair_back().image(), "dj-body": body().image(), **{f"dj-{m}": head(m).image() for m in MOODS}}


if __name__ == "__main__":
    p = parts()
    look = Image.new("RGBA", (W * 2, H), "#ff7cc6")
    for i, m in enumerate(("open", "happy")):
        for k in ("dj-back", "dj-body", f"dj-{m}"):
            look.alpha_composite(p[k], (i * W, 0))
    look.resize((W * 6, H * 3), Image.NEAREST).save("/tmp/dj.png")
