"""Generates the animated blue portal texture (16x16 frames, vertical strip, seamless loop)."""
import math
from PIL import Image

SIZE, FRAMES = 16, 32


def value(x, y, t):
    a = 2 * math.pi * t / FRAMES
    v = math.sin(x * 0.9 + a) + math.sin(y * 0.7 - a) + math.sin((x + y) * 0.5 + 2 * a)
    v += math.sin(math.hypot(x - 8, y - 8) * 0.8 - 3 * a)
    return (v + 4) / 8


img = Image.new("RGBA", (SIZE, SIZE * FRAMES))
for f in range(FRAMES):
    for y in range(SIZE):
        for x in range(SIZE):
            v = value(x, y, f)
            r = int(10 + 60 * v)
            g = int(60 + 120 * v)
            b = int(180 + 75 * v)
            img.putpixel((x, f * SIZE + y), (r, g, b, int(150 + 90 * v)))
img.save("src/main/resources/assets/miningportal/textures/block/mining_portal.png")
