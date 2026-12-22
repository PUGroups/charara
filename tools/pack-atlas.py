#!/usr/bin/env python3
"""Packs the small sprites exported from the old web version into one texture atlas (atlas.png + atlas.json) and copies
the big scene images next to it. Transparent pixels get the colour of their nearest opaque neighbour ("bleed") so that
bilinear scaling in the game does not leave dark fringes.

    python3 tools/pack-atlas.py /tmp/art assets/art
"""
import json, os, shutil, sys
import numpy as np
from PIL import Image

src, dst = sys.argv[1], sys.argv[2]
os.makedirs(dst, exist_ok=True)
manifest = json.load(open(os.path.join(src, "manifest.json")))
BIG = ("hs_", "at_")
PAGE = 2048
PAD = 2


def bleed(im, iters=6):
    a = np.asarray(im.convert("RGBA")).copy()
    rgb = a[..., :3].astype(np.float32)
    known = a[..., 3] > 0
    h, w = known.shape
    for _ in range(iters):
        if known.all():
            break
        s = np.zeros_like(rgb)
        c = np.zeros((h, w), np.float32)
        for dy in (-1, 0, 1):
            for dx in (-1, 0, 1):
                if dx == 0 and dy == 0:
                    continue
                ys, yd = (slice(max(0, -dy), h - max(0, dy)), slice(max(0, dy), h - max(0, -dy)))
                xs, xd = (slice(max(0, -dx), w - max(0, dx)), slice(max(0, dx), w - max(0, -dx)))
                k = known[ys, xs]
                s[yd, xd] += rgb[ys, xs] * k[..., None]
                c[yd, xd] += k
        m = (~known) & (c > 0)
        rgb[m] = s[m] / c[m][:, None]
        known = known | m
    a[..., :3] = np.clip(rgb + 0.5, 0, 255).astype(np.uint8)
    return Image.fromarray(a, "RGBA")


small, big = [], []
for name in sorted(manifest):
    (big if name.startswith(BIG) else small).append(name)

# shelf packing, tallest first
items = []
for n in small:
    im = Image.open(os.path.join(src, n + ".png")).convert("RGBA")
    items.append((n, im))
items.sort(key=lambda t: (-t[1].height, t[0]))
x = y = PAD
shelf = 0
pos = {}
for n, im in items:
    if x + im.width + PAD > PAGE:
        x = PAD
        y += shelf + PAD
        shelf = 0
    if y + im.height + PAD > PAGE:
        raise SystemExit("atlas page is full at " + n)
    pos[n] = (x, y)
    x += im.width + PAD
    shelf = max(shelf, im.height)
used = y + shelf + PAD
H = 1
while H < used:
    H *= 2
atlas = Image.new("RGBA", (PAGE, H), (0, 0, 0, 0))
meta = {}
for n, im in items:
    atlas.paste(im, pos[n])
    r = [pos[n][0], pos[n][1], im.width, im.height]
    extra = {k: v for k, v in manifest[n].items() if k not in ("w", "h")}
    meta[n] = dict(r=r, **extra)
atlas = bleed(atlas)
atlas.save(os.path.join(dst, "atlas.png"), optimize=True)
json.dump({"w": PAGE, "h": H, "sprites": meta}, open(os.path.join(dst, "atlas.json"), "w"), indent=0, sort_keys=True)

bigmeta = {}
for n in big:
    im = bleed(Image.open(os.path.join(src, n + ".png")))
    im.save(os.path.join(dst, n + ".png"), optimize=True)
    bigmeta[n] = manifest[n]
json.dump(bigmeta, open(os.path.join(dst, "big.json"), "w"), indent=0, sort_keys=True)
print("atlas", PAGE, "x", H, "sprites", len(meta), "big", len(bigmeta))
