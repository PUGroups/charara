package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.pugroups.charara.logic.Prize
import com.pugroups.charara.logic.WheelRules
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The lucky wheel: thirteen slices (see [WheelRules.slices]), a golden rim and a pointer at the top. Drawn with `Painter` only. */
internal object WheelArt {
    private fun c(s: String) = Pal.hex(s)

    fun color(pz: Prize): Color = when (pz.kind) {
        'n' -> c("#6b5a46")
        // stars of gold on blues and violets, red hearts on pale ground, coins on greens
        's' -> when (pz.amount) { 1 -> c("#3b7fdb"); 2 -> c("#5a62d6"); 3 -> c("#7b4fc9"); else -> c("#9a3fb5") }
        'c' -> when (pz.amount) { 2 -> c("#2fa37c"); 3 -> c("#1f8a8f"); else -> c("#46a758") }
        else -> when (pz.amount) { 1 -> c("#ffd9c9"); 2 -> c("#ffc9d3"); else -> c("#ffe2a8") }
    }

    /** The rotation (clockwise, radians) that puts the middle of slice `slice` under the pointer, plus `turns` whole turns more than `from`. */
    fun restAt(slice: Int, from: Float, turns: Int): Float {
        val s = (2.0 * PI / WheelRules.slices.size).toFloat()
        val base = -(slice + 0.5f) * s
        val twoPi = (2.0 * PI).toFloat()
        var k = Math.ceil(((from - base) / twoPi).toDouble()).toInt()
        k += turns
        return base + k * twoPi
    }

    /** Which slice is under the pointer at rotation `rot`. */
    fun sliceAt(rot: Float): Int {
        val n = WheelRules.slices.size
        val s = (2.0 * PI / n).toFloat()
        val a = (-rot / s)
        return Math.floorMod(Math.floor(a.toDouble()).toInt(), n)
    }

    /** A shape whose every edge point can be seen from its middle, filled, with rounded edges `soft` thick. `at` turns a point of the outline. */
    private fun blob(p: Painter, pts: FloatArray, cx: Float, cy: Float, k: Float, rot: Float, soft: Float, col: Color, dy: Float = 0f, a: Float = 1f) {
        val n = pts.size / 2
        val co = cos(rot) * k; val si = sin(rot) * k
        val xs = FloatArray(n) { cx + pts[2 * it] * co - pts[2 * it + 1] * si }
        val ys = FloatArray(n) { cy + dy + pts[2 * it] * si + pts[2 * it + 1] * co }
        for (i in 0 until n) { val j = (i + 1) % n; p.quad(cx, cy + dy, xs[i], ys[i], xs[j], ys[j], xs[j], ys[j], col, col, col, col, a) }
        if (soft > 0f) for (i in 0 until n) { val j = (i + 1) % n; p.line(xs[i], ys[i], xs[j], ys[j], soft, col, a); if (a >= 1f) p.circle(xs[i], ys[i], soft / 2f, col, a) }
    }

    private val HEART = FloatArray(64).also { h ->
        for (i in 0 until 32) {
            val a = i * 2.0 * PI / 32
            h[2 * i] = (Math.pow(Math.sin(a), 3.0) * 0.5).toFloat()
            h[2 * i + 1] = (-(13 * Math.cos(a) - 5 * Math.cos(2 * a) - 2 * Math.cos(3 * a) - Math.cos(4 * a)) / 32.0 - 0.04).toFloat()
        }
    }
    private val STAR = FloatArray(20).also { h ->
        for (i in 0 until 10) { val a = i * PI / 5 - PI / 2; val q = if (i % 2 == 0) 0.5 else 0.265; h[2 * i] = (Math.cos(a) * q).toFloat(); h[2 * i + 1] = (Math.sin(a) * q).toFloat() }
    }

    /** A shiny red heart with a white rim. */
    fun heart(p: Painter, x: Float, y: Float, s: Float, rot: Float) {
        blob(p, HEART, x, y, s, rot, s * 0.2f, Pal.BLACK, s * 0.06f, 0.16f)
        blob(p, HEART, x, y, s, rot, s * 0.18f, Pal.WHITE)
        blob(p, HEART, x, y, s, rot, s * 0.04f, c("#b3122f"))
        blob(p, HEART, x, y, s * 0.88f, rot, s * 0.02f, c("#ec2f4b"))
        blob(p, HEART, x, y, s * 0.62f, rot, s * 0.04f, c("#ff5a6e"), -s * 0.03f)
        shine(p, x, y, s, rot, -0.23f, -0.2f)
    }

    /** A rounded golden star with a white rim. */
    fun star(p: Painter, x: Float, y: Float, s: Float, rot: Float) {
        blob(p, STAR, x, y, s * 0.86f, rot, s * 0.32f, Pal.BLACK, s * 0.06f, 0.16f)
        blob(p, STAR, x, y, s * 0.86f, rot, s * 0.3f, Pal.WHITE)
        blob(p, STAR, x, y, s * 0.86f, rot, s * 0.17f, c("#c9770a"))
        blob(p, STAR, x, y, s * 0.8f, rot, s * 0.11f, c("#ffc21f"))
        blob(p, STAR, x, y, s * 0.5f, rot, s * 0.1f, c("#ffe06a"), -s * 0.015f)
        shine(p, x, y, s, rot, -0.09f, -0.2f)
    }

    private fun shine(p: Painter, x: Float, y: Float, s: Float, rot: Float, dx: Float, dy: Float) {
        val co = cos(rot) * s; val si = sin(rot) * s
        p.circle(x + dx * co - dy * si, y + dx * si + dy * co, s * 0.085f, Pal.WHITE, 0.85f)
        p.circle(x + (dx - 0.09f) * co - (dy + 0.13f) * si, y + (dx - 0.09f) * si + (dy + 0.13f) * co, s * 0.04f, Pal.WHITE, 0.7f)
    }

    fun draw(p: Painter, cx: Float, cy: Float, r: Float, rot: Float, glowSlice: Int, t: Float, icons: Boolean = true) {
        val n = WheelRules.slices.size
        val s = (2.0 * PI / n).toFloat()
        val k = r / 150f
        p.circle(cx, cy + 7f * k, r + 22f * k, Pal.BLACK, 0.3f)
        p.circle(cx, cy, r + 20f * k, c("#7a4d0a"))
        p.circle(cx, cy, r + 13f * k, c("#f4c34a"))
        p.circle(cx, cy, r + 5f * k, c("#8a5a0d"))
        // little lamps round the rim, every other one bright
        if (icons) for (i in 0 until 2 * n) {
            val a = i * s / 2f + 0.12f
            val on = (i + (t * 3f).toInt()) % 2 == 0
            p.circle(cx + cos(a) * (r + 9.5f * k), cy + sin(a) * (r + 9.5f * k), 4f * k, if (on) c("#fffbe0") else c("#d98a2a"))
        }
        for (i in 0 until n) {
            val a0 = rot + i * s - (PI / 2).toFloat()
            val prize = WheelRules.prizes[WheelRules.slices[i]]
            val pts = FloatArray((7 + 1) * 2)
            pts[0] = cx; pts[1] = cy
            for (k in 0..6) {
                val a = a0 + s * k / 6f
                pts[2 + k * 2] = cx + cos(a) * r
                pts[3 + k * 2] = cy + sin(a) * r
            }
            p.poly(pts, color(prize))
            if (i == glowSlice) p.poly(pts, Pal.WHITE, 0.25f + 0.2f * sin(t * 10f))
            p.line(cx, cy, cx + cos(a0) * r, cy + sin(a0) * r, maxOf(1.5f, 3f * k), Pal.WHITE, 0.45f)
        }
        p.circle(cx, cy, r, Pal.WHITE, 0f)
        if (icons) for (i in 0 until n) {
            val am = rot + (i + 0.5f) * s - (PI / 2).toFloat()
            val prize = WheelRules.prizes[WheelRules.slices[i]]
            val many = prize.kind != 'n' && prize.amount > 1
            val far = if (many) 0.62f else 0.7f
            val x = cx + cos(am) * r * far
            val y = cy + sin(am) * r * far
            val size = r * (if (i == glowSlice) 0.27f + 0.02f * sin(t * 8f) else 0.235f)
            // upright when the slice stands under the pointer
            val lean = am + (PI / 2).toFloat()
            when (prize.kind) {
                'n' -> { p.circle(x, y, r * 0.12f, c("#4c3e2f")); Kit.cross(p, x, y, r * 0.19f, c("#b9a88e")) }
                's' -> star(p, x, y, size * 1.12f, lean)
                'c' -> Kit.coin(p, x, y, size)
                else -> heart(p, x, y, size, lean)
            }
            if (many) {
                val nx = cx + cos(am) * r * 0.86f; val ny = cy + sin(am) * r * 0.86f
                p.circle(nx, ny + 1f, r * 0.095f, Pal.BLACK, 0.3f)
                p.circle(nx, ny, r * 0.092f, Pal.WHITE)
                p.text(prize.amount.toString(), nx, ny, r * 0.14f, c("#4a2c0f"), Al.C, Fonts.BOLD)
            }
        }
        // the hub
        p.circle(cx, cy, r * 0.17f, c("#7a4d0a"))
        p.circle(cx, cy, r * 0.14f, c("#f4c34a"))
        p.circle(cx - r * 0.03f, cy - r * 0.035f, r * 0.07f, c("#ffe58a"))
        // the pointer
        p.poly(floatArrayOf(cx - 26f * k, cy - r - 36f * k, cx + 26f * k, cy - r - 36f * k, cx, cy - r + 16f * k), c("#4a2c0f"))
        p.poly(floatArrayOf(cx - 20f * k, cy - r - 32f * k, cx + 20f * k, cy - r - 32f * k, cx, cy - r + 8f * k), c("#ff5a4a"))
    }
}
