#!/usr/bin/env python3
"""Puts the generated drawing shapes of the UI (disc, ring, soft glow, rounded box, one white block) into the sprite atlas, so
that shapes and sprites are drawn from ONE texture and the sprite batch does not have to flush between them.

Run once from the repository root (it is safe to run again: the same cells are rewritten):
    python3 tools/add-shapes.py

The cells are 128 x 128 (the white block 8 x 8) and sit in the free lower part of assets/art/atlas.png, with a gap of 8 px around
each one. The formulas are the ones the game used to draw at start-up (signed distance fields with a 1 px soft edge).
"""
import json
import numpy as np
from PIL import Image

ATLAS = 'assets/art/atlas.png'
INDEX = 'assets/art/atlas.json'
Y0 = 1700  # the lower part of the atlas is empty


def sd_circle(x, y, r):
    return np.hypot(x, y) - r


def sd_round(x, y, hx, hy, r):
    qx = np.abs(x) - hx + r
    qy = np.abs(y) - hy + r
    return np.hypot(np.maximum(qx, 0), np.maximum(qy, 0)) + np.minimum(np.maximum(qx, qy), 0) - r


def cell(fn):
    n = 128
    j, i = np.mgrid[0:n, 0:n]
    x = i + 0.5 - n / 2
    y = j + 0.5 - n / 2
    alpha = fn(x, y)
    out = np.zeros((n, n, 4), np.uint8)
    out[..., :3] = 255
    out[..., 3] = np.round(np.clip(alpha, 0, 1) * 255).astype(np.uint8)
    return out


def shape_alpha(sd):
    return lambda x, y: 0.5 - sd(x, y)


def soft(x, y):
    d = np.hypot(x, y) / 64.0
    a = np.clip(1 - d, 0, 1)
    return a * a * (3 - 2 * a)


cells = {
    'shape_circle': cell(shape_alpha(lambda x, y: sd_circle(x, y, 63.2))),
    'shape_ring': cell(shape_alpha(lambda x, y: np.maximum(sd_circle(x, y, 63.2), -(sd_circle(x, y, 63.2 - 6.0))))),
    'shape_soft': cell(soft),
    'shape_rr': cell(shape_alpha(lambda x, y: sd_round(x, y, 63.0, 63.0, 60.0))),
}

im = Image.open(ATLAS).convert('RGBA')
a = np.array(im)
# clear the whole strip first so that a second run does not leave old cells behind
a[Y0 - 8:, :, :] = 0
a[Y0 - 8:, :, :3] = 255
index = json.load(open(INDEX))
sprites = index['sprites']
x = 8
for name, data in cells.items():
    a[Y0:Y0 + 128, x:x + 128] = data
    sprites[name] = {'r': [x, Y0, 128, 128]}
    x += 128 + 16
# a solid white block (its middle is used for plain rectangles and gradients)
a[Y0:Y0 + 8, x:x + 8] = (255, 255, 255, 255)
sprites['shape_white'] = {'r': [x, Y0, 8, 8]}
Image.fromarray(a).save(ATLAS)
json.dump(index, open(INDEX, 'w'), separators=(',', ':'), ensure_ascii=False)
print('added', list(cells) + ['shape_white'], 'at y', Y0)
