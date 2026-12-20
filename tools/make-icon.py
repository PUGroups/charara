#!/usr/bin/env python3
"""
Draws the app logo: a golden palace (dome, two towers, a horseshoe-arch gate) with a crescent and a star above the dome,
on a night-teal sky. No people and no animals, only architecture, a crescent and stars (the game's name is "Palace of the Spark").

Writes, from one drawing:
  android/res/mipmap-*/ic_launcher_{background,foreground,monochrome}.png   adaptive icon layers (108 dp canvas)
  android/res/mipmap-*/ic_launcher.png                                       the icon for phones older than Android 8
  assets/art/logo.png                                                        the logo shown in the game (rounded square)
  branding/icon-512.png, branding/logo-1024.png                              for the store page and for printing

Usage: python3 tools/make-icon.py [--preview /tmp/iconprev]      (needs: pip install cairocffi pillow)
"""
import math
import os
import sys

import cairocffi as cairo
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
N = 1024            # the master canvas = the 108 dp adaptive-icon canvas
S = 0.88            # scale of the palace inside it
OY = 572            # where the palace's (0,0) sits; y grows downwards


def rgb(h, a=1.0):
    h = h.lstrip('#')
    return (int(h[0:2], 16) / 255.0, int(h[2:4], 16) / 255.0, int(h[4:6], 16) / 255.0, a)


G_LIGHT = rgb('#fff0b0')
G_HI = rgb('#ffe48a')
G_MID = rgb('#f6c54b')
G_DARK = rgb('#dc9d2a')
G_DEEP = rgb('#a86a14')
G_SHADE = rgb('#7a4a0c')


def lin(x0, y0, x1, y1, stops):
    g = cairo.LinearGradient(x0, y0, x1, y1)
    for o, c in stops:
        g.add_color_stop_rgba(o, *c)
    return g


def rad(x0, y0, r0, x1, y1, r1, stops):
    g = cairo.RadialGradient(x0, y0, r0, x1, y1, r1)
    for o, c in stops:
        g.add_color_stop_rgba(o, *c)
    return g


def surface():
    s = cairo.ImageSurface(cairo.FORMAT_ARGB32, N, N)
    return s, cairo.Context(s)


def to_image(s):
    buf = s.get_data()
    # cairo keeps colours multiplied by alpha: read them as such, then convert to ordinary RGBA
    im = Image.frombuffer('RGBa', (N, N), bytes(buf), 'raw', 'BGRa', s.get_stride(), 1)
    return im.convert('RGBA')


# ---------------------------------------------------------------- shapes
def poly(c, pts):
    c.move_to(*pts[0])
    for p in pts[1:]:
        c.line_to(*p)
    c.close_path()


def rrect(c, x, y, w, h, r):
    c.new_sub_path()
    c.arc(x + w - r, y + r, r, -math.pi / 2, 0)
    c.arc(x + w - r, y + h - r, r, 0, math.pi / 2)
    c.arc(x + r, y + h - r, r, math.pi / 2, math.pi)
    c.arc(x + r, y + r, r, math.pi, 1.5 * math.pi)
    c.close_path()


def pointed(c, cx, yb, w, hs, ht):
    """A pointed-arch window: bottom edge at yb, straight sides for hs, then a point ht higher."""
    hw = w / 2.0
    ys = yb - hs
    c.move_to(cx - hw, yb)
    c.line_to(cx - hw, ys)
    c.curve_to(cx - hw, ys - ht * 0.55, cx - hw * 0.35, ys - ht * 0.86, cx, ys - ht)
    c.curve_to(cx + hw * 0.35, ys - ht * 0.86, cx + hw, ys - ht * 0.55, cx + hw, ys)
    c.line_to(cx + hw, yb)
    c.close_path()


def onion(c, cx, yb, hw, bulge, ytip):
    """An onion dome: base from cx-hw to cx+hw at yb, swelling by `bulge`, ending in a point at ytip."""
    h = yb - ytip
    c.move_to(cx - hw, yb)
    c.curve_to(cx - hw - bulge, yb - h * 0.30, cx - hw * 0.62, yb - h * 0.80, cx, ytip)
    c.curve_to(cx + hw * 0.62, yb - h * 0.80, cx + hw + bulge, yb - h * 0.30, cx + hw, yb)
    c.close_path()


def horseshoe(c, hw, yb, ytop):
    """The gate: a pointed horseshoe arch, narrower at its feet than at its widest."""
    sp = yb - 102          # the spring line
    c.move_to(-hw, yb)
    c.line_to(-hw, sp)
    c.curve_to(-hw - 24, sp - 8, -hw - 20, sp - 56, -hw + 12, sp - 76)
    c.curve_to(-hw + 26, sp - 86, -6, ytop + 8, 0, ytop)
    c.curve_to(6, ytop + 8, hw - 26, sp - 86, hw - 12, sp - 76)
    c.curve_to(hw + 20, sp - 56, hw + 24, sp - 8, hw, sp)
    c.line_to(hw, yb)
    c.close_path()


def spark_path(c, cx, cy, rv, rh):
    """A four-point star with curved sides."""
    k = 0.11
    c.move_to(cx, cy - rv)
    c.curve_to(cx + rh * k, cy - rv * k, cx + rh * k, cy - rv * k, cx + rh, cy)
    c.curve_to(cx + rh * k, cy + rv * k, cx + rh * k, cy + rv * k, cx, cy + rv)
    c.curve_to(cx - rh * k, cy + rv * k, cx - rh * k, cy + rv * k, cx - rh, cy)
    c.curve_to(cx - rh * k, cy - rv * k, cx - rh * k, cy - rv * k, cx, cy - rv)
    c.close_path()


def star5(c, cx, cy, R, rot=-math.pi / 2, inner=0.42):
    """A five-point star, one point up (turned by rot)."""
    pts = []
    for i in range(10):
        a = rot + i * math.pi / 5
        rr = R if i % 2 == 0 else R * inner
        pts.append((cx + rr * math.cos(a), cy + rr * math.sin(a)))
    poly(c, pts)


def crescent(c, cx, cy, R, r, d, tilt=0.0):
    """A crescent (hilal): the circle of radius R without the circle of radius r whose centre is d to its right, so the horns
    point right; tilt turns it (radians, positive = clockwise on the screen)."""
    x = (d * d + R * R - r * r) / (2.0 * d)
    y = math.sqrt(R * R - x * x)
    a1, a2 = math.atan2(-y, x), math.atan2(y, x)
    b2, b1 = math.atan2(y, x - d), math.atan2(-y, x - d)
    c.save()
    c.translate(cx, cy)
    c.rotate(tilt)
    c.new_path()
    c.arc_negative(0, 0, R, a1, a2 - 2 * math.pi)
    c.arc(d, 0, r, b2, b1 + 2 * math.pi)
    c.close_path()
    c.restore()


# ---------------------------------------------------------------- the sky (the adaptive icon's background layer)
SPARKLES = [  # x, y, size, alpha: a few small stars, mostly towards the edges
    (258, 300, 26, 0.80), (776, 268, 28, 0.85), (196, 506, 18, 0.55), (840, 520, 22, 0.60),
    (352, 214, 15, 0.55), (676, 196, 16, 0.50), (130, 330, 12, 0.40), (905, 380, 13, 0.45),
    (300, 768, 14, 0.40), (742, 780, 17, 0.45), (512, 118, 12, 0.40),
]


def sky(c):
    c.set_source(lin(0, 0, 0, N, [(0, rgb('#1380a6')), (0.5, rgb('#0b5272')), (1, rgb('#062a3d'))]))
    c.paint()
    c.set_source(rad(512, 392, 0, 512, 392, 470, [(0, rgb('#ffe0a0', 0.52)), (0.38, rgb('#ffbf6a', 0.22)), (1, rgb('#ffb04a', 0.0))]))
    c.paint()
    c.set_source(rad(512, 540, 360, 512, 540, 780, [(0, (0, 0, 0, 0)), (1, rgb('#02121b', 0.62))]))
    c.paint()
    for x, y, sz, a in SPARKLES:
        c.save()
        star5(c, x, y, sz * 0.95, rot=-math.pi / 2 + (x % 7) * 0.05)
        c.set_source_rgba(*rgb('#fff4c8', a))
        c.fill()
        c.restore()


# ---------------------------------------------------------------- the palace (the foreground layer)
def mono_fill(c, mono, paint):
    if mono:
        c.set_source_rgba(1, 1, 1, 1)
    else:
        c.set_source(paint)


def hshade(x0, x1, flip, light=G_HI, mid=G_MID, dark=G_DARK):
    st = [(0, light), (0.5, mid), (1, dark)]
    if flip:
        st = [(1 - o, col) for o, col in st]
    return lin(x0, 0, x1, 0, st)


def cut(c, drawer, *args):
    c.save()
    c.set_operator(cairo.OPERATOR_CLEAR)
    drawer(c, *args)
    c.fill()
    c.restore()


def palace(c, mono=False):
    c.save()
    c.translate(N / 2.0, OY)
    c.scale(S, S)

    # the platform and its step
    mono_fill(c, mono, lin(0, 166, 0, 222, [(0, G_DARK), (1, G_DEEP)]))
    rrect(c, -250, 166, 500, 30, 6)
    c.fill()
    mono_fill(c, mono, lin(0, 196, 0, 222, [(0, G_DEEP), (1, G_SHADE)]))
    rrect(c, -188, 196, 376, 26, 6)
    c.fill()

    # the two towers, with a small dome and a spire each
    for sx in (1, -1):
        c.save()
        c.scale(sx, 1)
        mono_fill(c, mono, hshade(186, 242, sx < 0))
        rrect(c, 186, -72, 56, 242, 3)
        c.fill()
        mono_fill(c, mono, lin(0, -90, 0, -70, [(0, G_DARK), (1, G_DEEP)]))
        rrect(c, 178, -90, 72, 18, 4)
        c.fill()
        mono_fill(c, mono, hshade(184, 244, sx < 0))
        onion(c, 214, -88, 30, 6, -186)
        c.fill()
        mono_fill(c, mono, lin(0, -190, 0, -224, [(0, G_DARK), (1, G_MID)]))
        rrect(c, 211, -222, 6, 40, 3)
        c.fill()
        c.arc(214, -226, 9, 0, 2 * math.pi)
        c.fill()
        c.restore()

    # the wings between the hall and the towers
    for sx in (1, -1):
        c.save()
        c.scale(sx, 1)
        mono_fill(c, mono, hshade(140, 190, sx < 0, G_MID, G_DARK, G_DEEP))
        rrect(c, 140, 22, 52, 150, 2)
        c.fill()
        c.restore()

    # the great hall with its cornice
    mono_fill(c, mono, lin(-150, 0, 150, 0, [(0, G_HI), (0.5, G_MID), (1, G_DARK)]))
    rrect(c, -150, -50, 300, 220, 3)
    c.fill()
    mono_fill(c, mono, lin(0, -66, 0, -46, [(0, G_DARK), (1, G_DEEP)]))
    rrect(c, -162, -66, 324, 20, 4)
    c.fill()

    # the drum and the great dome
    mono_fill(c, mono, lin(-108, 0, 108, 0, [(0, G_HI), (0.5, G_MID), (1, G_DARK)]))
    rrect(c, -108, -122, 216, 60, 3)
    c.fill()
    mono_fill(c, mono, lin(-120, 0, 120, 0, [(0, G_LIGHT), (0.38, G_HI), (0.7, G_MID), (1, G_DARK)]))
    onion(c, 0, -116, 106, 46, -262)
    c.fill()
    if not mono:
        # a soft highlight down the left side of the dome, and a shadow where it meets the drum
        c.save()
        onion(c, 0, -116, 106, 46, -262)
        c.clip()
        c.set_source(lin(0, -262, 0, -116, [(0, rgb('#ffffff', 0.35)), (0.7, rgb('#ffffff', 0.0))]))
        c.rectangle(-170, -270, 120, 160)
        c.fill()
        c.set_source(lin(0, -140, 0, -108, [(0, rgb('#7a4a0c', 0.0)), (1, rgb('#7a4a0c', 0.38))]))
        c.rectangle(-170, -140, 340, 32)
        c.fill()
        c.restore()
        c.save()
        c.set_source(lin(0, -122, 0, -90, [(0, rgb('#7a4a0c', 0.40)), (1, rgb('#7a4a0c', 0.0))]))
        c.rectangle(-108, -122, 216, 32)
        c.fill()
        c.restore()
    mono_fill(c, mono, lin(0, -280, 0, -258, [(0, G_HI), (1, G_MID)]))
    rrect(c, -7, -282, 14, 30, 4)
    c.fill()
    c.arc(0, -290, 13, 0, 2 * math.pi)
    c.fill()

    # windows (see-through) and the gate
    for sx in (1, -1):
        c.save()
        c.scale(sx, 1)
        cut(c, lambda cc: pointed(cc, 214, 112, 20, 44, 28))
        cut(c, lambda cc: pointed(cc, 214, 8, 20, 44, 28))
        cut(c, lambda cc: pointed(cc, 166, 118, 20, 40, 24))
        cut(c, lambda cc: pointed(cc, 100, 80, 34, 66, 40))
        c.restore()
    for x in (-52, 0, 52):
        cut(c, lambda cc, x=x: pointed(cc, x, -72, 18, 12, 16))

    # the gate: a darker frame, then the opening, then the light of the hall inside
    if not mono:
        c.save()
        horseshoe(c, 46, 168, -34)
        c.set_line_width(20)
        c.set_source_rgba(*G_DEEP)
        c.stroke()
        c.restore()
    cut(c, lambda cc: horseshoe(cc, 46, 168, -34))
    if not mono:
        c.save()
        horseshoe(c, 46, 168, -34)
        c.clip()
        c.set_source(lin(0, -34, 0, 168, [(0, rgb('#ffcf62', 0.0)), (0.5, rgb('#ffcf62', 0.20)), (1, rgb('#ffd978', 0.95))]))
        c.paint()
        c.restore()

    # the crescent above the dome, with a star in its mouth, in their own light
    CX, CY = 0, -352
    if not mono:
        c.set_source(rad(CX, CY, 0, CX, CY, 190, [(0, rgb('#fff7d2', 0.80)), (0.25, rgb('#ffe58a', 0.38)), (1, rgb('#ffe58a', 0.0))]))
        c.arc(CX, CY, 190, 0, 2 * math.pi)
        c.fill()
    mono_fill(c, mono, lin(0, CY - 72, 0, CY + 72, [(0, rgb('#ffffff')), (0.55, rgb('#ffe9a0')), (1, rgb('#f6c54b'))]))
    crescent(c, CX, CY, 72, 58, 26, tilt=-0.42)
    c.fill()
    mono_fill(c, mono, lin(0, CY - 30, 0, CY + 30, [(0, rgb('#ffffff')), (1, rgb('#ffe27a'))]))
    star5(c, CX + 41, CY - 17, 24, rot=-math.pi / 2 - 0.42 + 0.0)
    c.fill()
    for x, y, r in ((-112, -384, 15), (112, -318, 12)):
        star5(c, x, y, r)
        c.fill()
    c.restore()


# ---------------------------------------------------------------- outputs
def layer(draw, **kw):
    s, c = surface()
    draw(c, **kw)
    return to_image(s)


def mono_layer():
    im = layer(palace, mono=True)
    return im


def rounded(im, radius_frac):
    w = im.width
    m = Image.new('L', (w * 4, w * 4), 0)
    ImageDraw.Draw(m).rounded_rectangle((0, 0, w * 4 - 1, w * 4 - 1), radius=int(w * 4 * radius_frac), fill=255)
    m = m.resize((w, w), Image.LANCZOS)
    out = im.copy()
    a = out.getchannel('A')
    out.putalpha(Image.composite(a, Image.new('L', a.size, 0), m))
    return out


def composite(bg, fg, crop):
    """The picture phones older than Android 8 show: the layers together, cropped to the part an adaptive icon shows."""
    im = Image.alpha_composite(bg, fg)
    o = (N - crop) // 2
    return im.crop((o, o, o + crop, o + crop))


DENS = {'mdpi': 108, 'hdpi': 162, 'xhdpi': 216, 'xxhdpi': 324, 'xxxhdpi': 432}
LEGACY = {'mdpi': 48, 'hdpi': 72, 'xhdpi': 96, 'xxhdpi': 144, 'xxxhdpi': 192}


def main():
    bg_s, bg_c = surface()
    sky(bg_c)
    bg = to_image(bg_s)
    fg = layer(palace)
    mono = mono_layer()
    full = composite(bg, fg, 740)
    logo = rounded(full.resize((1024, 1024), Image.LANCZOS), 0.22)

    res = os.path.join(ROOT, 'android', 'res')
    for d, sz in DENS.items():
        folder = os.path.join(res, 'mipmap-' + d)
        os.makedirs(folder, exist_ok=True)
        bg.resize((sz, sz), Image.LANCZOS).save(os.path.join(folder, 'ic_launcher_background.png'))
        fg.resize((sz, sz), Image.LANCZOS).save(os.path.join(folder, 'ic_launcher_foreground.png'))
        mono.resize((sz, sz), Image.LANCZOS).save(os.path.join(folder, 'ic_launcher_monochrome.png'))
    for d, sz in LEGACY.items():
        folder = os.path.join(res, 'mipmap-' + d)
        logo.resize((sz, sz), Image.LANCZOS).save(os.path.join(folder, 'ic_launcher.png'))
    anydpi = os.path.join(res, 'mipmap-anydpi-v26')
    os.makedirs(anydpi, exist_ok=True)
    with open(os.path.join(anydpi, 'ic_launcher.xml'), 'w') as f:
        f.write('<?xml version="1.0" encoding="utf-8"?>\n'
                '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
                '    <background android:drawable="@mipmap/ic_launcher_background" />\n'
                '    <foreground android:drawable="@mipmap/ic_launcher_foreground" />\n'
                '    <monochrome android:drawable="@mipmap/ic_launcher_monochrome" />\n'
                '</adaptive-icon>\n')

    art = os.path.join(ROOT, 'assets', 'art')
    os.makedirs(art, exist_ok=True)
    logo.resize((512, 512), Image.LANCZOS).save(os.path.join(art, 'logo.png'), optimize=False)
    brand = os.path.join(ROOT, 'branding')
    os.makedirs(brand, exist_ok=True)
    logo.save(os.path.join(brand, 'logo-1024.png'))
    Image.alpha_composite(bg, fg).crop((0, 0, N, N)).resize((512, 512), Image.LANCZOS).convert('RGB').save(os.path.join(brand, 'icon-512.png'))

    if '--preview' in sys.argv:
        out = sys.argv[sys.argv.index('--preview') + 1]
        os.makedirs(out, exist_ok=True)
        preview(bg, fg, mono, logo, out)


def preview(bg, fg, mono, logo, out):
    """The adaptive icon under four masks (circle, squircle, rounded square, square) with its safe zone, and small sizes."""
    tile = 300
    sheet = Image.new('RGBA', (tile * 4 + 50, tile * 2 + 30 + 120), (52, 52, 56, 255))
    adaptive = Image.alpha_composite(bg, fg)
    vis = int(N * 72 / 108)
    o = (N - vis) // 2
    core = adaptive.crop((o, o, o + vis, o + vis)).resize((tile - 40, tile - 40), Image.LANCZOS)
    shapes = ['circle', 'squircle', 'round', 'square']
    for i, sh in enumerate(shapes):
        m = Image.new('L', (core.width * 4, core.height * 4), 0)
        d = ImageDraw.Draw(m)
        w4 = core.width * 4
        if sh == 'circle':
            d.ellipse((0, 0, w4 - 1, w4 - 1), fill=255)
        elif sh == 'squircle':
            d.rounded_rectangle((0, 0, w4 - 1, w4 - 1), radius=int(w4 * 0.36), fill=255)
        elif sh == 'round':
            d.rounded_rectangle((0, 0, w4 - 1, w4 - 1), radius=int(w4 * 0.18), fill=255)
        else:
            d.rectangle((0, 0, w4 - 1, w4 - 1), fill=255)
        m = m.resize(core.size, Image.LANCZOS)
        t = core.copy()
        t.putalpha(m)
        sheet.alpha_composite(t, (10 + i * (tile + 10) + 20, 20))
    # the safe zone (66 dp of 72 dp visible) drawn over the first one
    d = ImageDraw.Draw(sheet)
    cx, cy, r = 10 + 20 + (tile - 40) // 2, 20 + (tile - 40) // 2, int((tile - 40) / 2 * 66 / 72)
    d.ellipse((cx - r, cy - r, cx + r, cy + r), outline=(255, 80, 80, 255), width=2)
    # the layers on their own
    lay = Image.new('RGBA', (tile - 40, tile - 40), (255, 255, 255, 255))
    lay.alpha_composite(fg.resize(lay.size, Image.LANCZOS))
    sheet.alpha_composite(lay, (30, tile + 30))
    ml = Image.new('RGBA', lay.size, (235, 235, 240, 255))
    tint = Image.new('RGBA', lay.size, (60, 70, 110, 255))
    ml.paste(tint, (0, 0), mono.resize(lay.size, Image.LANCZOS).getchannel('A'))
    sheet.alpha_composite(ml, (30 + tile + 10, tile + 30))
    # the legacy icon at real sizes
    x = 30 + 2 * (tile + 10)
    for sz in (192, 96, 48):
        sheet.alpha_composite(logo.resize((sz, sz), Image.LANCZOS), (x, tile + 30))
        x += sz + 14
    sheet.convert('RGB').save(os.path.join(out, 'icon_sheet.png'))
    logo.resize((600, 600), Image.LANCZOS).save(os.path.join(out, 'logo_600.png'))


if __name__ == '__main__':
    main()
