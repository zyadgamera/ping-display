#!/usr/bin/env python3
"""Generates the Ping Display mod icon (128x128 PNG) with no third-party dependencies."""
import math, os, struct, sys, zlib

W = H = 128
SS = 3  # supersampling per axis


def sdf_rrect(px, py, x0, y0, x1, y1, r):
    cx, cy = (x0 + x1) / 2, (y0 + y1) / 2
    hw, hh = (x1 - x0) / 2 - r, (y1 - y0) / 2 - r
    dx, dy = abs(px - cx) - hw, abs(py - cy) - hh
    return math.hypot(max(dx, 0), max(dy, 0)) + min(max(dx, dy), 0) - r


BARS = [
    (26, 80, 42, 100, (85, 255, 120)),
    (49, 62, 65, 100, (170, 255, 90)),
    (72, 44, 88, 100, (255, 205, 70)),
    (95, 26, 111, 100, (255, 95, 90)),
]


def shade(x, y):
    d = sdf_rrect(x, y, 4, 4, 124, 124, 26)
    if d > 0:
        return (0, 0, 0, 0)
    t = y / H
    bg = (int(30 - 8 * t), int(34 - 8 * t), int(44 - 10 * t))
    out = bg
    for x0, y0, x1, y1, col in BARS:
        if sdf_rrect(x, y, x0, y0, x1, y1, 6) <= 0:
            out = col
    return (*out, 255)


def main(path):
    rows = bytearray()
    for j in range(H):
        rows.append(0)
        for i in range(W):
            acc = [0, 0, 0, 0]
            for sj in range(SS):
                for si in range(SS):
                    r, g, b, a = shade(i + (si + 0.5) / SS, j + (sj + 0.5) / SS)
                    acc[0] += r * a
                    acc[1] += g * a
                    acc[2] += b * a
                    acc[3] += a
            a = acc[3]
            if a == 0:
                rows += bytes((0, 0, 0, 0))
            else:
                rows += bytes((acc[0] // a, acc[1] // a, acc[2] // a, a // (SS * SS)))

    def chunk(tag, data):
        c = struct.pack('>I', len(data)) + tag + data
        return c + struct.pack('>I', zlib.crc32(tag + data) & 0xFFFFFFFF)

    png = b'\x89PNG\r\n\x1a\n'
    png += chunk(b'IHDR', struct.pack('>IIBBBBB', W, H, 8, 6, 0, 0, 0))
    png += chunk(b'IDAT', zlib.compress(bytes(rows), 9))
    png += chunk(b'IEND', b'')
    os.makedirs(os.path.dirname(os.path.abspath(path)), exist_ok=True)
    with open(path, 'wb') as f:
        f.write(png)


if __name__ == '__main__':
    main(sys.argv[1] if len(sys.argv) > 1 else 'icon.png')
