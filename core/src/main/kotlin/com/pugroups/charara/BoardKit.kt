package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Small drawing helpers that the puzzle boards share. They draw through `Painter` only, so a board can be looked at with the desktop preview. */
internal object Kit {
    fun smooth(t: Float): Float { val u = t.coerceIn(0f, 1f); return u * u * (3f - 2f * u) }
    fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

    /** A thick line with round ends (draw it opaque: where the parts overlap, a see-through colour would show it). */
    fun capsule(p: Painter, x1: Float, y1: Float, x2: Float, y2: Float, w: Float, c: Color, a: Float = 1f) {
        p.line(x1, y1, x2, y2, w, c, a)
        p.circle(x1, y1, w / 2f, c, a)
        if (x1 != x2 || y1 != y2) p.circle(x2, y2, w / 2f, c, a)
    }

    fun heart(p: Painter, cx: Float, cy: Float, s: Float, c: Color, a: Float = 1f) {
        val r = s * 0.27f
        p.circle(cx - s * 0.25f, cy - s * 0.12f, r, c, a)
        p.circle(cx + s * 0.25f, cy - s * 0.12f, r, c, a)
        p.poly(floatArrayOf(cx - s * 0.5f, cy - s * 0.02f, cx + s * 0.5f, cy - s * 0.02f, cx, cy + s * 0.5f), c, a)
    }

    /** A gold coin: a darker rim, a lit face with a groove, and a small crescent stamped on it. */
    fun coin(p: Painter, cx: Float, cy: Float, s: Float, a: Float = 1f) {
        val r = s * 0.5f
        p.circle(cx, cy + s * 0.05f, r, Pal.hex("#6b3f0a"), a * 0.55f)
        p.circle(cx, cy, r, Pal.hex("#b8780f"), a)
        p.circle(cx, cy, r * 0.84f, Pal.hex("#ffd34e"), a)
        p.ring(cx, cy, r * 0.66f, Pal.hex("#e2a21f"), a)
        // the crescent: a dark disc with a disc of the colour of the face cut out of it
        p.circle(cx - r * 0.04f, cy + r * 0.02f, r * 0.38f, Pal.hex("#b8780f"), a)
        p.circle(cx + r * 0.12f, cy - r * 0.06f, r * 0.32f, Pal.hex("#ffd34e"), a)
        p.ellipse(cx - r * 0.3f, cy - r * 0.5f, r * 0.34f, r * 0.12f, Pal.hex("#fff3b0"), a * 0.7f)
    }

    fun check(p: Painter, cx: Float, cy: Float, s: Float, c: Color, a: Float = 1f) {
        val w = s * 0.16f
        p.line(cx - s * 0.30f, cy + s * 0.02f, cx - s * 0.08f, cy + s * 0.25f, w, c, a)
        p.line(cx - s * 0.08f, cy + s * 0.25f, cx + s * 0.32f, cy - s * 0.22f, w, c, a)
        p.circle(cx - s * 0.30f, cy + s * 0.02f, w / 2f, c, a)
        p.circle(cx + s * 0.32f, cy - s * 0.22f, w / 2f, c, a)
    }

    fun cross(p: Painter, cx: Float, cy: Float, s: Float, c: Color, a: Float = 1f) {
        val w = s * 0.16f
        p.line(cx - s * 0.28f, cy - s * 0.28f, cx + s * 0.28f, cy + s * 0.28f, w, c, a)
        p.line(cx - s * 0.28f, cy + s * 0.28f, cx + s * 0.28f, cy - s * 0.28f, w, c, a)
    }

    /** Diagonal stripes inside a rectangle (45 degrees, rising to the right). */
    fun hatch(p: Painter, x: Float, y: Float, w: Float, h: Float, c: Color, a: Float = 1f, step: Float = 16f, width: Float = 4f) {
        var k = -h
        while (k < w) {
            val t0 = maxOf(0f, -k / h)
            val t1 = minOf(1f, (w - k) / h)
            if (t0 < t1) p.line(x + k + h * t0, y + h - h * t0, x + k + h * t1, y + h - h * t1, width, c, a)
            k += step
        }
    }

    /** A triangle whose tip is at (x, y), pointing along (dx, dy) (a unit vector). */
    fun arrowHead(p: Painter, x: Float, y: Float, dx: Float, dy: Float, size: Float, c: Color, a: Float = 1f) {
        val bx = x - dx * size
        val by = y - dy * size
        val nx = -dy * size * 0.62f
        val ny = dx * size * 0.62f
        p.poly(floatArrayOf(x, y, bx + nx, by + ny, bx - nx, by - ny), c, a)
    }

    /** A regular polygon (a hexagon, say) as a convex shape. */
    fun ngon(p: Painter, cx: Float, cy: Float, rx: Float, ry: Float, n: Int, rot: Float, c: Color, a: Float = 1f) {
        val pts = FloatArray(n * 2)
        for (i in 0 until n) {
            val ang = rot + 2.0 * PI * i / n
            pts[i * 2] = cx + (cos(ang) * rx).toFloat()
            pts[i * 2 + 1] = cy + (sin(ang) * ry).toFloat()
        }
        p.poly(pts, c, a)
    }

    /** Distance from a point to a segment. */
    fun segDist(px: Float, py: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x2 - x1
        val dy = y2 - y1
        val l2 = dx * dx + dy * dy
        var t = if (l2 == 0f) 0f else ((px - x1) * dx + (py - y1) * dy) / l2
        t = t.coerceIn(0f, 1f)
        return hypot(px - (x1 + t * dx), py - (y1 + t * dy))
    }

    /** A shade of `c`: `k` > 0 lightens, `k` < 0 darkens. */
    fun shade(c: Color, k: Float): Color =
        if (k >= 0f) Color(c.r + (1f - c.r) * k, c.g + (1f - c.g) * k, c.b + (1f - c.b) * k, 1f)
        else Color(c.r * (1f + k), c.g * (1f + k), c.b * (1f + k), 1f)
}
