"""Golden Steak, Golden Mutton (D299) and the Sanctuary Star block (D301), from the vanilla 26.3 textures.

The meats are vanilla cooked beef / cooked mutton recoloured along a gold ramp (the mutton's bone stays pale), with two
sparkles like the golden carrot. The star block is a darkened diamond block with the nether star on top.
Run: python3 tools/make_golden_food_textures.py  (reads the 26.3 client jar, writes into src/main/resources)."""
import os
import zipfile
from pngkit import read_png, write_png

JAR = os.path.expanduser("~/Library/Application Support/minecraft/versions/26.3/26.3.jar")
OUT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "permahearts", "textures")
RAMP = [(0x5a, 0x34, 0x00), (0x9a, 0x62, 0x00), (0xd8, 0xa0, 0x10), (0xf6, 0xd2, 0x3c), (0xff, 0xf4, 0x9c), (0xff, 0xff, 0xe8)]


def vanilla(path):
    with zipfile.ZipFile(JAR) as z:
        return read_png(z.read("assets/minecraft/textures/" + path))


def gold(c):
    l = (0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]) / 255
    l = min(1.0, l * 1.35)  # the meat is dark: lift it so the gold reads bright
    t = l * (len(RAMP) - 1)
    i = min(int(t), len(RAMP) - 2)
    f = t - i
    a, b = RAMP[i], RAMP[i + 1]
    return tuple(round(a[k] + (b[k] - a[k]) * f) for k in range(3)) + (c[3],)


def golden(src, keep_bone):
    px = [row[:] for row in vanilla(src)]
    for y, row in enumerate(px):
        for x, c in enumerate(row):
            if c[3] == 0:
                continue
            pale = min(c[:3]) > 150 and max(c[:3]) - min(c[:3]) < 60
            if not (keep_bone and pale):
                row[x] = gold(c)
    for x, y in ((3, 3), (12, 5)):  # sparkles on opaque pixels near the top
        if px[y][x][3]:
            px[y][x] = (255, 255, 255, 255)
    return px


def star_block():
    base = vanilla("block/diamond_block.png")
    star = vanilla("item/nether_star.png")
    px = []
    for y in range(16):
        row = []
        for x in range(16):
            b = base[y][x]
            b = (b[0] * 55 // 100, b[1] * 55 // 100, b[2] * 70 // 100, 255)
            s = star[y][x]
            a = s[3] / 255
            row.append(tuple(round(s[k] * a + b[k] * (1 - a)) for k in range(3)) + (255,))
        px.append(row)
    return px


write_png(os.path.join(OUT, "item", "golden_steak.png"), golden("item/cooked_beef.png", False))
write_png(os.path.join(OUT, "item", "golden_mutton.png"), golden("item/cooked_mutton.png", True))
write_png(os.path.join(OUT, "block", "sanctuary_star.png"), star_block())
