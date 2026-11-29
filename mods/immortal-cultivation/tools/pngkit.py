"""Shared helpers of the sprite scripts: RGBA colours and a stdlib-only PNG writer (8-bit RGBA, zlib level 9).
Import with `from pngkit import write_png, rgba, CLEAR`; run the scripts as `python3 tools/<script>.py`."""
import os
import struct
import zlib

CLEAR = (0, 0, 0, 0)


def rgba(h):
    """'rrggbb' hex string to an opaque (r, g, b, 255) tuple."""
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


def write_png(path, px):
    """Writes px, a list of rows of (r, g, b, a) tuples, as a PNG. Creates the folder if needed."""
    h, w = len(px), len(px[0])
    raw = b"".join(b"\x00" + bytes(v for c in row for v in c) for row in px)

    def chunk(t, c):
        return struct.pack(">I", len(c)) + t + c + struct.pack(">I", zlib.crc32(t + c) & 0xFFFFFFFF)

    os.makedirs(os.path.dirname(path) or ".", exist_ok=True)
    with open(path, "wb") as f:
        f.write(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0))
                + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))


def read_png(data):
    """Decodes PNG bytes (8-bit RGB/RGBA/grey, or palette at 1-8 bits with tRNS) into rows of (r, g, b, a) tuples."""
    pos, idat, plte, trns = 8, b"", [], b""
    w = h = bd = ct = 0
    while pos < len(data):
        n, t = struct.unpack(">I4s", data[pos:pos + 8])
        c = data[pos + 8:pos + 8 + n]
        pos += 12 + n
        if t == b"IHDR":
            w, h, bd, ct = struct.unpack(">IIBB", c[:10])
        elif t == b"PLTE":
            plte = [tuple(c[i:i + 3]) for i in range(0, len(c), 3)]
        elif t == b"tRNS":
            trns = c
        elif t == b"IDAT":
            idat += c
    raw = zlib.decompress(idat)
    channels = {0: 1, 2: 3, 3: 1, 4: 2, 6: 4}[ct]
    bpp = max(1, channels * bd // 8)
    stride = (w * channels * bd + 7) // 8
    rows, prev, i = [], bytearray(stride), 0
    for _ in range(h):
        f, line = raw[i], bytearray(raw[i + 1:i + 1 + stride])
        i += 1 + stride
        for x in range(stride):
            a = line[x - bpp] if x >= bpp else 0
            b = prev[x]
            cc = prev[x - bpp] if x >= bpp else 0
            if f == 1:
                line[x] = (line[x] + a) & 255
            elif f == 2:
                line[x] = (line[x] + b) & 255
            elif f == 3:
                line[x] = (line[x] + (a + b) // 2) & 255
            elif f == 4:
                p = a + b - cc
                pa, pb, pc = abs(p - a), abs(p - b), abs(p - cc)
                line[x] = (line[x] + (a if pa <= pb and pa <= pc else b if pb <= pc else cc)) & 255
        rows.append(line)
        prev = line
    px = []
    for line in rows:
        row = []
        for x in range(w):
            if ct == 3:
                per = 8 // bd
                v = (line[x // per] >> (8 - bd * (x % per + 1))) & ((1 << bd) - 1)
                r, g, b = plte[v]
                row.append((r, g, b, trns[v] if v < len(trns) else 255))
            elif ct == 6:
                row.append(tuple(line[x * 4:x * 4 + 4]))
            elif ct == 2:
                row.append(tuple(line[x * 3:x * 3 + 3]) + (255,))
            elif ct == 4:
                row.append((line[x * 2],) * 3 + (line[x * 2 + 1],))
            else:
                row.append((line[x],) * 3 + (255,))
        px.append(row)
    return px
