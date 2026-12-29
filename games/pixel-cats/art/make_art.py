"""Draws the original pixel cats and the printable marker. Run: python3 art/make_art.py"""
import random
from pathlib import Path
from PIL import Image, ImageDraw

ASSETS = Path(__file__).resolve().parent.parent / "app/src/main/assets"
S = 32  # sprite size in pixels
INK = (58, 36, 58, 255)
WHITE = (255, 255, 255, 255)
PINK = (255, 143, 171, 255)
# name: fur, patch, iris
CATS = {
    "mochi": ((255, 250, 240, 255), (255, 214, 170, 255), (86, 160, 255, 255)),
    "mikan": ((255, 172, 82, 255), (226, 122, 48, 255), (70, 190, 120, 255)),
    "yoru": ((88, 80, 122, 255), (120, 110, 165, 255), (255, 205, 60, 255)),
    "sakura": ((255, 188, 208, 255), (255, 150, 186, 255), (150, 100, 230, 255)),
}


def outline(img):
    """Adds a one-pixel dark border around everything drawn so far."""
    src = img.copy().load()
    out = img.load()
    for y in range(S):
        for x in range(S):
            if src[x, y][3] == 0 and any(
                0 <= x + dx < S and 0 <= y + dy < S and src[x + dx, y + dy][3]
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))
            ):
                out[x, y] = INK


def cat(fur, patch, iris, frame):
    """frame 0: tail up. frame 1: tail swayed. frame 2: blink."""
    img = Image.new("RGBA", (S, S))
    d = ImageDraw.Draw(img)
    tail = [(21, 27), (26, 26), (28, 22), (27, 18)] if frame != 1 else [(21, 27), (26, 27), (29, 24), (30, 20)]
    d.line(tail, fill=patch, width=3)
    d.ellipse((9, 19, 23, 30), fill=fur)  # body
    outline(img)

    head = Image.new("RGBA", (S, S))
    h = ImageDraw.Draw(head)
    h.polygon([(5, 12), (6, 2), (14, 7)], fill=fur)
    h.polygon([(27, 12), (26, 2), (18, 7)], fill=fur)
    h.ellipse((4, 5, 28, 23), fill=fur)
    outline(head)
    img.alpha_composite(head)
    d = ImageDraw.Draw(img)

    d.polygon([(7, 8), (7, 5), (10, 7)], fill=PINK)  # inner ears
    d.polygon([(25, 8), (25, 5), (22, 7)], fill=PINK)
    d.polygon([(13, 6), (19, 6), (16, 10)], fill=patch)  # forehead tuft
    for x in (8, 19):  # eyes
        if frame == 2:
            d.line([(x, 16), (x + 2, 17), (x + 4, 16)], fill=INK)
            continue
        d.rectangle((x, 13, x + 4, 18), fill=INK)
        d.rectangle((x + 1, 16, x + 3, 17), fill=iris)
        d.rectangle((x + 1, 14, x + 2, 15), fill=WHITE)
        d.point((x + 3, 17), fill=WHITE)
    d.rectangle((6, 19, 8, 19), fill=PINK)  # blush
    d.rectangle((24, 19, 26, 19), fill=PINK)
    d.point([(15, 19), (16, 19)], fill=PINK)  # nose
    d.point([(14, 21), (15, 20), (16, 20), (17, 21)], fill=INK)  # mouth
    for x in (12, 18):  # front paws
        d.rectangle((x, 28, x + 2, 29), fill=WHITE)
        d.line([(x, 30), (x + 2, 30)], fill=INK)
    return img


def marker():
    """A busy, non-repeating picture that ARCore can recognise. Fixed seed, so it never changes."""
    rng = random.Random(7)
    size = 1024
    img = Image.new("RGB", (size, size), (250, 244, 228))
    d = ImageDraw.Draw(img)
    colors = [(58, 36, 58), (232, 93, 117), (255, 172, 82), (46, 134, 171), (70, 150, 100), (120, 90, 180)]
    for _ in range(420):
        x, y, r = rng.randrange(size), rng.randrange(size), rng.randrange(12, 70)
        c = rng.choice(colors)
        kind = rng.randrange(4)
        if kind == 0:
            d.polygon([(x + rng.randrange(-r, r), y + rng.randrange(-r, r)) for _ in range(3)], fill=c)
        elif kind == 1:
            d.rectangle((x, y, x + r, y + rng.randrange(8, r + 1)), outline=c, width=7)
        elif kind == 2:
            d.ellipse((x, y, x + r // 2, y + r // 2), fill=c)
        else:
            d.line((x, y, x + rng.randrange(-90, 90), y + rng.randrange(-90, 90)), fill=c, width=9)
    for i, (fur, patch, iris) in enumerate(CATS.values()):
        big = cat(fur, patch, iris, 0).resize((256, 256), Image.NEAREST)
        pos = [(90, 110), (640, 70), (130, 660), (610, 620)][i]
        img.paste(big, pos, big)
    d.rectangle((0, 0, size - 1, size - 1), outline=(58, 36, 58), width=16)
    return img


if __name__ == "__main__":
    ASSETS.mkdir(parents=True, exist_ok=True)
    for name, (fur, patch, iris) in CATS.items():
        sheet = Image.new("RGBA", (S * 3, S))
        for f in range(3):
            sheet.paste(cat(fur, patch, iris, f), (S * f, 0))
        sheet.save(ASSETS / f"{name}.png")
    marker().save(ASSETS / "marker.png")
