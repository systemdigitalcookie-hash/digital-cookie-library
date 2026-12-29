"""The 3D pixel cat, as coloured boxes. Run: python3 art/make_model.py

Units are cat "pixels". x: the cat's left, y: up, z: the way it faces.
Each box is [x0, y0, z0, x1, y1, z1, colour, part]. The app animates the parts.
"""
import json
from pathlib import Path

boxes = []


def box(x0, y0, z0, x1, y1, z1, colour, part="body"):
    boxes.append([x0, y0, z0, x1, y1, z1, colour, part])


box(-4, 3, -7, 4, 9, 3, "fur")  # body
box(-2, 9, -5, 2, 9.3, -3, "patch")  # back stripes
box(-2, 9, -1, 2, 9.3, 1, "patch")

# Head, big for the anime look.
box(-6, 6, 1, 6, 16, 9, "fur", "head")
for side in (-1, 1):
    a, b = sorted((side * 2, side * 6))
    box(a, 16, 3, b, 17.5, 6, "fur", "head")  # ear base
    a, b = sorted((side * 3.5, side * 6))
    box(a, 17.5, 3, b, 19, 6, "fur", "head")  # ear tip
    a, b = sorted((side * 3, side * 5))
    box(a, 16, 6, b, 17.5, 6.2, "pink", "head")
    a, b = sorted((side * 1.5, side * 4.5))
    box(a, 9, 9, b, 13, 9.2, "ink", "eyes")  # eye
    box(a + 0.5, 9.5, 9.2, b - 0.5, 11, 9.3, "iris", "eyes")
    x = a + 0.5
    box(x, 11.3, 9.2, x + 1.2, 12.5, 9.35, "white", "eyes")  # sparkle
    box(a, 10.5, 9, b, 11, 9.2, "ink", "lids")  # closed eye, shown when blinking
    a, b = sorted((side * 4, side * 5.8))
    box(a, 8, 9, b, 9, 9.2, "pink", "head")  # blush
box(-2, 16, 4, 2, 16.3, 9, "patch", "head")  # forehead tuft
box(-1, 14, 9, 1, 16, 9.2, "patch", "head")
box(-0.6, 8.3, 9, 0.6, 9, 9.3, "pink", "head")  # nose
box(-1.5, 7.2, 9, -0.3, 7.7, 9.2, "ink", "head")  # mouth
box(0.3, 7.2, 9, 1.5, 7.7, 9.2, "ink", "head")

# Legs: front/back, left/right. Diagonal pairs move together.
for name, x, z in (("leg_a", 1, 0), ("leg_b", -4, 0), ("leg_b", 1, -7), ("leg_a", -4, -7)):
    box(x, 1, z, x + 3, 4, z + 3, "fur", name)
    box(x, 0, z, x + 3, 1, z + 3, "white", name)

# Tail.
box(-1.2, 7, -9, 1.2, 9.4, -7, "patch", "tail")
box(-1.2, 9, -10.5, 1.2, 13, -8.5, "patch", "tail")
box(-1.2, 13, -10, 1.2, 15, -8, "patch", "tail")

if __name__ == "__main__":
    out = Path(__file__).resolve().parent.parent / "app/src/main/assets/cat.json"
    out.write_text(json.dumps(boxes))
