#!/usr/bin/env python3
"""Composites a SHADOW QUEST scene from the generated PNGs so art can be
reviewed at true pixel scale (no PIL in this sandbox, so PNG I/O is hand-rolled).

    python3 tools/preview_quest.py            # writes .preview/frame_*.png

It reads the project asset folder dumped by ShadowQuestTest.previewDump().
"""
import os
import struct
import zlib

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, ".preview")
OUT = SRC


def read_png(path):
    data = open(path, "rb").read()
    assert data[:8] == b"\x89PNG\r\n\x1a\n", path
    pos = 8
    w = h = None
    idat = b""
    while pos < len(data):
        (ln,) = struct.unpack(">I", data[pos:pos + 4])
        typ = data[pos + 4:pos + 8]
        body = data[pos + 8:pos + 8 + ln]
        pos += 12 + ln
        if typ == b"IHDR":
            w, h, depth, ctype = struct.unpack(">IIBB", body[:10])
            assert depth == 8 and ctype in (6, 2), (path, depth, ctype)
            channels = 4 if ctype == 6 else 3
        elif typ == b"IDAT":
            idat += body
        elif typ == b"IEND":
            break
    raw = zlib.decompress(idat)
    stride = w * channels
    rows = []
    prev = bytearray(stride)
    p = 0
    for _ in range(h):
        f = raw[p]; p += 1
        line = bytearray(raw[p:p + stride]); p += stride
        if f == 1:
            for i in range(channels, stride):
                line[i] = (line[i] + line[i - channels]) & 255
        elif f == 2:
            for i in range(stride):
                line[i] = (line[i] + prev[i]) & 255
        elif f == 3:
            for i in range(stride):
                a = line[i - channels] if i >= channels else 0
                line[i] = (line[i] + ((a + prev[i]) >> 1)) & 255
        elif f == 4:
            for i in range(stride):
                a = line[i - channels] if i >= channels else 0
                b = prev[i]
                c = prev[i - channels] if i >= channels else 0
                pp = a + b - c
                pa, pb, pc = abs(pp - a), abs(pp - b), abs(pp - c)
                pr = a if (pa <= pb and pa <= pc) else (b if pb <= pc else c)
                line[i] = (line[i] + pr) & 255
        prev = line
        if channels == 4:
            rows.append([tuple(line[i:i + 4]) for i in range(0, stride, 4)])
        else:
            rows.append([tuple(line[i:i + 3]) + (255,) for i in range(0, stride, 3)])
    return w, h, rows


def write_png(path, w, h, rows):
    raw = bytearray()
    for row in rows:
        raw.append(0)
        for px in row:
            raw.extend(px[:3])
    def chunk(typ, body):
        return struct.pack(">I", len(body)) + typ + body + struct.pack(">I", zlib.crc32(typ + body) & 0xFFFFFFFF)
    png = b"\x89PNG\r\n\x1a\n"
    png += chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 2, 0, 0, 0))
    png += chunk(b"IDAT", zlib.compress(bytes(raw), 9))
    png += chunk(b"IEND", b"")
    open(path, "wb").write(png)


def frame_at(tex, index, count):
    """Crop one frame out of a horizontal strip."""
    w, h, rows = tex
    fw = w // count
    return fw, h, [r[index * fw:(index + 1) * fw] for r in rows]


def tile(dst, sheet, x0, y0, scale, index, cols=4):
    """Draw one cell of a cols x rows tileset."""
    w, h, rows = sheet
    tw, th = w // cols, h // cols
    tx0, ty0 = (index % cols) * tw, (index // cols) * th
    for y in range(th * scale):
        for x in range(tw * scale):
            r, g, b, a = rows[ty0 + y // scale][tx0 + x // scale]
            if a <= 0:
                continue
            px, py = x0 + x, y0 + y
            if 0 <= px < len(dst[0]) and 0 <= py < len(dst):
                dst[py][px] = (r, g, b)


def sprite(dst, tex, x0, y0, scale, index=0, count=1, alpha=1.0):
    fw, fh, rows = frame_at(tex, index, count) if count > 1 else tex
    for y in range(fh * scale):
        for x in range(fw * scale):
            r, g, b, a = rows[y // scale][x // scale]
            a = a / 255.0 * alpha
            if a <= 0:
                continue
            tx, ty = x0 + x, y0 + y
            if not (0 <= tx < len(dst[0]) and 0 <= ty < len(dst)):
                continue
            dr, dg, db = dst[ty][tx]
            dst[ty][tx] = (int(r * a + dr * (1 - a)), int(g * a + dg * (1 - a)), int(b * a + db * (1 - a)))


def blank(w, h, color=(0, 0, 0)):
    return [[color for _ in range(w)] for _ in range(h)]


def blend(dst, src, x0, y0, scale=1, alpha=1.0):
    w, h, rows = src
    for y in range(h * scale):
        sy = y // scale
        for x in range(w * scale):
            sx = x // scale
            r, g, b, a = rows[sy][sx]
            a = a / 255.0 * alpha
            if a <= 0:
                continue
            tx, ty = x0 + x, y0 + y
            if not (0 <= tx < len(dst[0]) and 0 <= ty < len(dst)):
                continue
            dr, dg, db = dst[ty][tx]
            dst[ty][tx] = (int(r * a + dr * (1 - a)), int(g * a + dg * (1 - a)), int(b * a + db * (1 - a)))


def tile_fill(dst, tex, x0, y0, w, h, tw):
    """Repeat [tex] across the rect (used for skies and parallax layers)."""
    tw_, th_, rows = tex
    for y in range(h):
        for x in range(w):
            r, g, b, a = rows[y % th_][x % tw_]
            if a <= 0:
                continue
            tx, ty = x0 + x, y0 + y
            if 0 <= tx < len(dst[0]) and 0 <= ty < len(dst):
                dr, dg, db = dst[ty][tx]
                aa = a / 255
                dst[ty][tx] = (int(r * aa + dr * (1 - aa)), int(g * aa + dg * (1 - aa)), int(b * aa + db * (1 - aa)))


def main():
    get = lambda n: read_png(os.path.join(SRC, n))
    W, H = 1280, 720
    S = 4                      # 16 px tiles at 4x = 64 px on screen
    ground_row = 9             # tiles
    ground_y = ground_row * 16 * S

    # ---------------- world 1 frame
    frame = blank(W, H)
    tile_fill(frame, get("bg_forest_sky.png"), 0, 0, W, H, 64)
    blend(frame, get("bg_forest_2.png"), 0, ground_y - 160 * 2, 2, 0.95)
    blend(frame, get("bg_forest_1.png"), 0, ground_y - 160 * 3 + 40, 3, 0.95)
    blend(frame, get("bg_forest_0.png"), 0, ground_y - 160 * 4 + 120, 4, 1.0)

    tiles = get("tiles_forest.png")
    # pick tile index 1 (top-left) for the surface, 2 for the fill below
    tile_w = 16 * S
    for ty in range(ground_row, 11):
        for tx in range(0, W // tile_w + 1):
            # surface row shows grass-capped variants, deeper rows solid fill
            # row 0 of the atlas = solid ground, row 1 = grass-capped surface
            idx = (tx * 7 + ty * 3) % 4 if ty == ground_row else 4 + (tx * 5 + ty) % 4
            tile(frame, tiles, tx * tile_w, ty * tile_w, S, idx)
    sprite(frame, get("hero_idle.png"), 180, ground_y - 17 * S, S, 0, 4)
    sprite(frame, get("slime.png"), 470, ground_y - 16 * S, S, 0, 4)
    sprite(frame, get("coin.png"), 330, ground_y - 12 * S - 48, S, 2, 6)
    sprite(frame, get("gem.png"), 380, ground_y - 14 * S - 48, S, 3, 6)
    sprite(frame, get("prop_torch.png"), 260, ground_y - 20 * S, S, 0, 3)
    sprite(frame, get("boss_treant.png"), 760, ground_y - 48 * S + 24, S, 0, 2)
    sprite(frame, get("ui_panel.png"), 20, 16, 2)
    sprite(frame, get("logo.png"), 330, 6, 1)
    write_png(os.path.join(OUT, "frame_world1.png"), W, H, frame)

    # ---------------- title screen
    title = blank(W, H)
    tile_fill(title, get("bg_forest_sky.png"), 0, 0, W, H, 64)
    blend(title, get("bg_forest_1.png"), 0, 260, 3)
    blend(title, get("bg_forest_0.png"), 0, 380, 3)
    sprite(title, get("prop_torch.png"), 150, 470, 6, 0, 3)
    sprite(title, get("hero_idle.png"), 230, 470, 6, 0, 4)
    sprite(title, get("logo.png"), 380, 70, 2)
    sprite(title, get("ui_panel.png"), 776, 300, 2)
    write_png(os.path.join(OUT, "frame_title.png"), W, H, title)
    print("wrote frame_world1.png, frame_title.png")


if __name__ == "__main__":
    main()
