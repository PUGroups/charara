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
        's' -> when (pz.amount) { 1 -> c("#f4b520"); 2 -> c("#ff9f43"); 3 -> c("#ff7043"); else -> c("#e0443a") }
        'c' -> when (pz.amount) { 2 -> c("#3aa6a0"); 3 -> c("#2f8fb5"); else -> c("#5a62c8") }
        else -> when (pz.amount) { 1 -> c("#ff6b8a"); 2 -> c("#e8505b"); else -> c("#b3263f") }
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

    fun draw(p: Painter, cx: Float, cy: Float, r: Float, rot: Float, glowSlice: Int, t: Float, icons: Boolean = true) {
        val n = WheelRules.slices.size
        val s = (2.0 * PI / n).toFloat()
        val k = r / 150f
        p.circle(cx, cy + 7f * k, r + 22f * k, Pal.BLACK, 0.3f)
        p.circle(cx, cy, r + 20f * k, c("#7a4d0a"))
        p.circle(cx, cy, r + 13f * k, c("#f4c34a"))
        p.circle(cx, cy, r + 5f * k, c("#8a5a0d"))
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
            val x = cx + cos(am) * r * 0.62f
            val y = cy + sin(am) * r * 0.62f
            when (prize.kind) {
                'n' -> Kit.cross(p, x, y, r * 0.3f, c("#cdbfa8"))
                's' -> p.star(x, y, r * 0.3f, Pal.WHITE)
                'c' -> Kit.coin(p, x, y, r * 0.3f)
                else -> Kit.heart(p, x, y, r * 0.3f, Pal.WHITE)
            }
            if (prize.kind != 'n' && prize.amount > 1) {
                p.text(prize.amount.toString(), cx + cos(am) * r * 0.86f, cy + sin(am) * r * 0.86f, r * 0.16f, Pal.WHITE, Al.C, Fonts.BOLD)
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
