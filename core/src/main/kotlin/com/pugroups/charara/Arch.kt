package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * A painter that draws everything `s` times larger around the point (ax, ay): the landmarks are drawn once at their own size and
 * placed at any scale. Text is not used by them.
 */
internal class Scaled(private val p: Painter, private val ax: Float, private val ay: Float, private val s: Float) : Painter {
    override var oy: Float
        get() = p.oy
        set(v) { p.oy = v }
    override val viewH: Float get() = p.viewH
    override val time: Float get() = p.time
    private fun x(v: Float) = ax + (v - ax) * s
    private fun y(v: Float) = ay + (v - ay) * s

    override fun rect(x: Float, y: Float, w: Float, h: Float, c: Color, a: Float) = p.rect(x(x), y(y), w * s, h * s, c, a)
    override fun rrect(x: Float, y: Float, w: Float, h: Float, r: Float, c: Color, a: Float) = p.rrect(x(x), y(y), w * s, h * s, r * s, c, a)
    override fun circle(cx: Float, cy: Float, r: Float, c: Color, a: Float) = p.circle(x(cx), y(cy), r * s, c, a)
    override fun ellipse(cx: Float, cy: Float, rx: Float, ry: Float, c: Color, a: Float) = p.ellipse(x(cx), y(cy), rx * s, ry * s, c, a)
    override fun ring(cx: Float, cy: Float, r: Float, c: Color, a: Float) = p.ring(x(cx), y(cy), r * s, c, a)
    override fun glow(cx: Float, cy: Float, r: Float, c: Color, a: Float) = p.glow(x(cx), y(cy), r * s, c, a)
    override fun line(x1: Float, y1: Float, x2: Float, y2: Float, width: Float, c: Color, a: Float) = p.line(x(x1), y(y1), x(x2), y(y2), width * s, c, a)
    override fun quad(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float, x4: Float, y4: Float,
                      c1: Color, c2: Color, c3: Color, c4: Color, a: Float) =
        p.quad(x(x1), y(y1), x(x2), y(y2), x(x3), y(y3), x(x4), y(y4), c1, c2, c3, c4, a)
    override fun gradV(x: Float, y: Float, w: Float, h: Float, top: Color, bottom: Color, a: Float) = p.gradV(x(x), y(y), w * s, h * s, top, bottom, a)
    override fun poly(pts: FloatArray, c: Color, a: Float) {
        val q = FloatArray(pts.size)
        var i = 0
        while (i < pts.size) { q[i] = x(pts[i]); q[i + 1] = y(pts[i + 1]); i += 2 }
        p.poly(q, c, a)
    }
    override fun text(s: String, x: Float, y: Float, size: Float, c: Color, al: Al, weight: Int, a: Float) = p.text(s, x(x), y(y), size * this.s, c, al, weight, a)
    override fun textW(s: String, size: Float, weight: Int) = p.textW(s, size * this.s, weight)
    override fun star(cx: Float, cy: Float, size: Float, c: Color, a: Float) = p.star(x(cx), y(cy), size * s, c, a)
}

/**
 * The building blocks of the landmarks: walls, arches, domes, towers, columns. Everything is seen from the front, `base` is the y of
 * the bottom edge and things grow upwards. Draw the dome before the wall it stands on: its lower half is meant to be covered.
 */
internal object Arch {
    /** A wall face with a shaded strip on its right. (x, y) is the top left corner. */
    fun box(p: Painter, x: Float, y: Float, w: Float, h: Float, c: Color, sh: Color, shW: Float = w * 0.26f) {
        p.rect(x, y, w, h, c)
        if (shW > 0f) p.rect(x + w - shW, y, shW, h, sh)
    }

    /** A band across a wall (cornice, string course). */
    fun band(p: Painter, x: Float, y: Float, w: Float, h: Float, c: Color, sh: Color? = null) {
        p.rect(x, y, w, h, c)
        if (sh != null) p.rect(x, y + h - h * 0.35f, w, h * 0.35f, sh)
    }

    /** The teeth of a battlement standing on y: `n` merlons spread over the width. */
    fun merlons(p: Painter, x: Float, y: Float, w: Float, n: Int, mh: Float, c: Color, sh: Color) {
        val mw = w / (n * 2f - 1f)
        for (i in 0 until n) {
            val mx = x + i * mw * 2f
            p.rect(mx, y - mh, mw, mh + 1f, c)
            p.rect(mx + mw * 0.62f, y - mh, mw * 0.38f, mh + 1f, sh)
        }
    }

    fun roundOpen(p: Painter, cx: Float, base: Float, w: Float, h: Float, c: Color, a: Float = 1f) {
        p.rect(cx - w / 2f, base - h + w / 2f, w, h - w / 2f, c, a)
        p.circle(cx, base - h + w / 2f, w / 2f, c, a)
    }

    /** A lancet opening: straight sides, a pointed head. */
    fun pointedOpen(p: Painter, cx: Float, base: Float, w: Float, h: Float, c: Color, a: Float = 1f) {
        val sp = base - h + w * 0.95f
        p.rect(cx - w / 2f, sp, w, base - sp, c, a)
        p.quad(cx - w / 2f, sp + 1f, cx - w * 0.28f, sp - w * 0.42f, cx, base - h, cx, base - h, c, c, c, c, a)
        p.quad(cx + w / 2f, sp + 1f, cx + w * 0.28f, sp - w * 0.42f, cx, base - h, cx, base - h, c, c, c, c, a)
        p.rect(cx - w * 0.28f, sp - w * 0.42f, w * 0.56f, w * 0.44f, c, a)
    }

    /** A Moorish opening: the arch swells beyond the posts. */
    fun horseshoe(p: Painter, cx: Float, base: Float, w: Float, h: Float, c: Color, a: Float = 1f) {
        val r = w * 0.56f
        val cy = base - h + r
        p.circle(cx, cy, r, c, a)
        p.rect(cx - w * 0.43f, cy, w * 0.86f, base - cy, c, a)
    }

    /** A ring of alternating stones around a horseshoe arch (the red and white of Cordoba). */
    fun voussoirs(p: Painter, cx: Float, base: Float, w: Float, h: Float, c1: Color, c2: Color, thick: Float = 5f) {
        val r = w * 0.56f + thick / 2f
        val cy = base - h + w * 0.56f
        val n = 11
        for (i in 0 until n) {
            val a0 = -22f + i * (224f / n)
            p.arcLine(cx, cy, r, a0, a0 + 224f / n + 0.5f, thick, if (i % 2 == 0) c1 else c2, 1f, 2)
        }
    }

    /** A half dome whose lower half is hidden by what is drawn after it. */
    fun dome(p: Painter, cx: Float, base: Float, rx: Float, ry: Float, c: Color, hi: Color, a: Float = 1f) {
        p.ellipse(cx, base, rx, ry, c, a)
        p.ellipse(cx - rx * 0.28f, base - ry * 0.46f, rx * 0.52f, ry * 0.4f, hi, 0.42f * a)
    }

    /** The upper half of a dome alone, for one that stands on what is drawn already. */
    fun cap(p: Painter, cx: Float, base: Float, rx: Float, ry: Float, c: Color, hi: Color) {
        p.poly(arcPoly(cx, base + 1f, rx, ry, 0f, 180f, 18), c)
        p.ellipse(cx - rx * 0.3f, base - ry * 0.5f, rx * 0.4f, ry * 0.3f, hi, 0.42f)
    }

    /** A pointed bulb ("onion") dome standing on its base line, fully drawn. */
    fun bulb(p: Painter, cx: Float, base: Float, w: Float, h: Float, c: Color, hi: Color) {
        val r = w / 2f
        p.circle(cx, base - r * 0.95f, r, c)
        p.tri(cx - r * 0.78f, base - r * 1.5f, cx + r * 0.78f, base - r * 1.5f, cx, base - h, c)
        p.ellipse(cx - r * 0.3f, base - r * 1.15f, r * 0.34f, r * 0.5f, hi, 0.45f)
    }

    /** A cone roof. */
    fun cone(p: Painter, cx: Float, base: Float, w: Float, h: Float, c: Color, hi: Color) {
        p.tri(cx - w / 2f, base, cx + w / 2f, base, cx, base - h, c)
        p.tri(cx - w / 2f, base, cx, base, cx, base - h, hi, hi, hi, 0.5f)
    }

    /** A gold pole with a ball, and (for a mosque) a crescent. */
    fun finial(p: Painter, cx: Float, y: Float, h: Float = 16f, crescent: Boolean = true, c: Color = K.GOLD) {
        p.line(cx, y, cx, y - h, 2.6f, c)
        p.circle(cx, y - h * 0.55f, 3.6f, c)
        if (crescent) p.arcLine(cx, y - h - 6f, 6f, 45f, 315f, 2.4f, c, 1f, 8)
        else p.circle(cx, y - h - 2f, 3f, c)
    }

    fun column(p: Painter, cx: Float, base: Float, h: Float, w: Float, c: Color, sh: Color) {
        p.rect(cx - w / 2f, base - h, w, h, c)
        p.rect(cx + w * 0.12f, base - h, w * 0.38f, h, sh)
        p.rect(cx - w * 0.78f, base - w * 0.5f, w * 1.56f, w * 0.5f, c)
        p.rect(cx - w * 0.8f, base - h - w * 0.55f, w * 1.6f, w * 0.55f, c)
        p.rect(cx - w * 0.8f, base - h - w * 0.55f, w * 1.6f, w * 0.2f, sh, 0.55f)
    }

    /** A grid of lozenges (the sebka of the Almohad minarets). */
    fun sebka(p: Painter, x: Float, y: Float, w: Float, h: Float, c: Color, a: Float = 0.5f) {
        val d = 10f
        val cols = (w / d).toInt()
        val rows = (h / d).toInt()
        for (j in 0 until rows) for (i in 0 until cols) {
            val cx = x + d / 2f + i * d + (if (j % 2 == 0) 0f else d / 2f)
            if (cx > x + w - d / 2f + 0.5f) continue
            val cy = y + d / 2f + j * d
            p.quad(cx, cy - d * 0.42f, cx + d * 0.42f, cy, cx, cy + d * 0.42f, cx - d * 0.42f, cy, c, c, c, c, a)
        }
    }

    /** A narrow lit window. */
    fun window(p: Painter, cx: Float, y: Float, w: Float, h: Float, dark: Color = K.WIN, glow: Boolean = true) {
        p.rrect(cx - w / 2f, y, w, h, w / 2f, dark)
        if (glow) p.rrect(cx - w / 2f + 2f, y + h * 0.4f, w - 4f, h * 0.6f - 2f, (w - 4f) / 2f, K.WIN_GLOW, 0.8f)
    }

    /** A square tower of the western Islamic world: a plain shaft, a panelled upper part, a lantern. */
    fun squareMinaret(p: Painter, cx: Float, base: Float, w: Float, h: Float, c: Color, sh: Color, trim: Color, panels: Boolean = true) {
        p.rect(cx - w / 2f, base - h, w, h, c)
        p.rect(cx + w * 0.16f, base - h, w * 0.34f, h, sh)
        if (panels) {
            val ph = h * 0.5f
            p.rect(cx - w / 2f + 4f, base - h + 12f, w - 8f, ph, sh, 0.35f)
            sebka(p, cx - w / 2f + 6f, base - h + 16f, w - 12f, ph - 8f, sh, 0.7f)
            // blind arches in the panel
            for (k in -1..1) roundOpen(p, cx + k * w * 0.28f, base - h + 12f + ph * 0.62f, w * 0.18f, ph * 0.5f, sh, 0.8f)
        }
        band(p, cx - w / 2f - 3f, base - h - 4f, w + 6f, 8f, trim, sh)
        p.rect(cx - w / 2f - 2f, base - h * 0.62f, w + 4f, 5f, trim)
        // lantern
        val lw = w * 0.56f
        p.rect(cx - lw / 2f, base - h - 4f - lw * 0.9f, lw, lw * 0.9f, c)
        p.rect(cx + lw * 0.1f, base - h - 4f - lw * 0.9f, lw * 0.4f, lw * 0.9f, sh)
        roundOpen(p, cx, base - h - 6f, lw * 0.34f, lw * 0.6f, K.WIN)
        dome(p, cx, base - h - 4f - lw * 0.9f, lw * 0.5f, lw * 0.42f, trim, K.GOLD_L)
    }

    /** A little whitewashed house with a flat roof, a door and a window; the shade falls on its right. */
    fun house(p: Painter, x: Float, base: Float, w: Float, h: Float, wall: Color = K.WASH, sh: Color = K.WASH_SH, door: Color = K.BLUE_DOOR, roof: Color? = null) {
        p.rect(x, base - h, w, h, wall)
        p.rect(x + w * 0.72f, base - h, w * 0.28f, h, sh)
        if (roof != null) {
            p.quad(x - 3f, base - h, x + w + 3f, base - h, x + w - 2f, base - h - h * 0.34f, x + 2f, base - h - h * 0.34f, roof, roof, roof, roof)
        } else p.rect(x - 1.5f, base - h - 3f, w + 3f, 4f, sh)
        roundOpen(p, x + w * 0.3f, base, w * 0.24f, h * 0.55f, door)
        p.rect(x + w * 0.58f, base - h * 0.7f, w * 0.16f, h * 0.2f, door)
    }

    /** A date palm or a cypress etc. live in CountryArt; here only what a landmark needs. */
    fun cypress(p: Painter, x: Float, base: Float, s: Float = 1f) {
        p.ellipse(x + 3f * s, base, 14f * s, 4f * s, K.BLACK, 0.16f)
        p.rect(x - 2f * s, base - 10f * s, 4f * s, 10f * s, K.TRUNK_D)
        p.ellipse(x, base - 40f * s, 11f * s, 36f * s, K.CYPRESS)
        p.ellipse(x - 3f * s, base - 46f * s, 6f * s, 26f * s, K.CYPRESS_L, 0.8f)
    }

    fun tree(p: Painter, x: Float, base: Float, s: Float = 1f, c: Color = K.LEAF, cl: Color = K.LEAF_L, cd: Color = K.LEAF_D) {
        p.ellipse(x + 6f * s, base, 24f * s, 7f * s, K.BLACK, 0.16f)
        p.rect(x - 3.5f * s, base - 26f * s, 7f * s, 26f * s, K.TRUNK)
        p.circle(x, base - 42f * s, 23f * s, cd)
        p.circle(x - 5f * s, base - 46f * s, 19f * s, c)
        p.circle(x - 9f * s, base - 51f * s, 10f * s, cl, 0.9f)
    }

    /** Points of an arc as a polygon (for the domes and arches that need a clean outline). */
    fun arcPoly(cx: Float, cy: Float, rx: Float, ry: Float, a0: Float, a1: Float, n: Int): FloatArray {
        val out = FloatArray((n + 1) * 2)
        for (i in 0..n) {
            val a = (a0 + (a1 - a0) * i / n) * (PI / 180.0).toFloat()
            out[i * 2] = cx + cos(a) * rx
            out[i * 2 + 1] = cy - sin(a) * ry
        }
        return out
    }
}
