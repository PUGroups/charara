#!/usr/bin/env python3
"""Makes the pictures of the game smaller for the download. Safe to run again: a picture that is small already is left alone.

The painted backgrounds become pictures of 256 colours (the eye sees no difference, dithered), a third of the size. The atlas of the small
sprites and signs keeps every colour and is only packed tighter.

    pip install imagequant pyoxipng pillow
    python3 tools/shrink-art.py
"""
import glob, os
import imagequant, oxipng
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ART = os.path.join(ROOT, "assets", "art")
PAINTED = sorted(glob.glob(ART + "/hs_*.png") + glob.glob(ART + "/at_*.png") + glob.glob(os.path.join(ROOT, "android", "res", "mipmap-*", "ic_launcher_background.png")))


def few_colours(path):
    im = Image.open(path)
    if im.mode == "P":
        return
    out = imagequant.quantize_pil_image(im.convert("RGBA"), dithering_level=1.0, max_colors=256, min_quality=0, max_quality=100)
    # what is clear must also be dark: smooth scaling mixes its colour into the edges
    mode = out.palette.mode
    pal = bytearray(out.palette.palette)
    n = len(pal) // len(mode)
    rgb, alpha = bytearray(), bytearray()
    for k in range(n):
        c = pal[k * len(mode):(k + 1) * len(mode)]
        a = c[3] if len(mode) == 4 else 255
        alpha.append(a)
        rgb += bytes([2, 2, 1]) if a == 0 else c[:3]
    flat = Image.frombytes("P", out.size, out.tobytes())
    flat.putpalette(bytes(rgb))
    flat.save(path, transparency=bytes(alpha), optimize=True)


for p in PAINTED:
    before = os.path.getsize(p)
    few_colours(p)
    oxipng.optimize(p, level=6)
    print(os.path.relpath(p, ROOT), before, "->", os.path.getsize(p))
for p in (os.path.join(ART, "atlas.png"), os.path.join(ART, "logo.png")):
    before = os.path.getsize(p)
    oxipng.optimize(p, level=6)
    print(os.path.relpath(p, ROOT), before, "->", os.path.getsize(p))
