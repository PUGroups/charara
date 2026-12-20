package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.pugroups.charara.logic.Arrow
import com.pugroups.charara.logic.ArrowBoard
import com.pugroups.charara.logic.Dirs
import kotlin.math.sin

/** The look of the arrow maze: a pale green dotted board and dark arrows that slide out along their own bodies. */
internal object ArrowsArt {
    private fun c(s: String) = Pal.hex(s)
    private val BOARD = c("#e3f0cc")
    private val BOARD_EDGE = c("#86a85f")
    private val DOT = c("#b3cf93")
    val INK = c("#2d3b49")
    val RED = c("#e0443a")
    val ORANGE = c("#f08a24")
    private val SHADOW = c("#16240c")

    class Geo(val w: Int, val h: Int, areaTop: Float, areaH: Float, areaW: Float = 660f) {
        val cs: Float = minOf(96f, areaW / w, (areaH - 12f) / h)
        val x0: Float = (720f - cs * w) / 2f
        val y0: Float = areaTop + (areaH - cs * h) / 2f
        fun px(cell: Int) = x0 + (cell % w + 0.5f) * cs
        fun py(cell: Int) = y0 + (cell / w + 0.5f) * cs
    }

    fun board(p: Painter, g: Geo) {
        val cs = g.cs
        p.rrect(g.x0 - 14f, g.y0 - 14f, cs * g.w + 28f, cs * g.h + 28f, 24f, BOARD_EDGE)
        p.rrect(g.x0 - 10f, g.y0 - 10f, cs * g.w + 20f, cs * g.h + 20f, 21f, BOARD)
        for (r in 0 until g.h) for (cc in 0 until g.w) p.circle(g.x0 + (cc + 0.5f) * cs, g.y0 + (r + 0.5f) * cs, maxOf(2.5f, cs * 0.055f), DOT)
    }

    private val xs = FloatArray(64)
    private val ys = FloatArray(64)

    /**
     * An arrow whose body has slid `s` pixels along its way (0 = lying still). `nudge` shoves it a little along its heading
     * (a blocked arrow that bumps), `col` is its colour, `halo` a colour glowing behind it.
     */
    fun draw(p: Painter, g: Geo, a: Arrow, s: Float, col: Color, alpha: Float = 1f, nudge: Float = 0f, halo: Color? = null, haloA: Float = 0f) {
        val cs = g.cs
        val n = a.cells.size
        val dx = Dirs.DC[a.dir].toFloat()
        val dy = Dirs.DR[a.dir].toFloat()
        for (i in 0 until n) { xs[i] = g.px(a.cells[i]) + dx * nudge; ys[i] = g.py(a.cells[i]) + dy * nudge }
        val ext = s + cs * 2f + 4f
        xs[n] = xs[n - 1] + dx * ext
        ys[n] = ys[n - 1] + dy * ext
        val body = (n - 1) * cs
        val from = s
        val to = s + body
        val bw = cs * 0.30f
        var hx = xs[n - 1]
        var hy = ys[n - 1]
        for (pass in 0..2) {
            if (pass == 0 && (halo == null || haloA <= 0f)) continue
            var acc = 0f
            for (i in 0 until n) {
                val len = if (i < n - 1) cs else ext
                val a0 = acc
                val a1 = acc + len
                acc = a1
                if (a1 <= from || a0 >= to) continue
                val u0 = (maxOf(from, a0) - a0) / len
                val u1 = (minOf(to, a1) - a0) / len
                val x1 = xs[i] + (xs[i + 1] - xs[i]) * u0
                val y1 = ys[i] + (ys[i + 1] - ys[i]) * u0
                val x2 = xs[i] + (xs[i + 1] - xs[i]) * u1
                val y2 = ys[i] + (ys[i + 1] - ys[i]) * u1
                when (pass) {
                    0 -> Kit.capsule(p, x1, y1, x2, y2, bw + cs * 0.34f, halo!!, haloA)
                    1 -> Kit.capsule(p, x1 + 2f, y1 + 4f, x2 + 2f, y2 + 4f, bw, SHADOW, 0.20f * alpha)
                    else -> Kit.capsule(p, x1, y1, x2, y2, bw, col, alpha)
                }
                hx = x2; hy = y2
            }
            val tx = hx + dx * cs * 0.40f
            val ty = hy + dy * cs * 0.40f
            when (pass) {
                0 -> Kit.arrowHead(p, tx, ty, dx, dy, cs * 0.62f, halo!!, haloA)
                1 -> Kit.arrowHead(p, tx + 2f, ty + 4f, dx, dy, cs * 0.56f, SHADOW, 0.20f * alpha)
                else -> Kit.arrowHead(p, tx, ty, dx, dy, cs * 0.56f, col, alpha)
            }
        }
    }

    /** A small ring marking an arrow that holds another one up. */
    fun mark(p: Painter, g: Geo, a: Arrow, t: Float, col: Color) {
        val k = 0.5f + 0.5f * sin(t * 14f)
        p.ring(g.px(a.head), g.py(a.head), g.cs * (0.55f + 0.08f * k), col, 0.8f)
    }

    /** Draws everything that lies still, with the pointed-at arrow glowing. */
    fun still(p: Painter, g: Geo, board: ArrowBoard, skip: (Int) -> Boolean, colorOf: (Int) -> Color, t: Float, hintId: Int) {
        for (a in board.arrows) {
            if (skip(a.id)) continue
            if (a.id == hintId) draw(p, g, a, 0f, colorOf(a.id), 1f, 0f, Pal.GOLD, 0.35f + 0.3f * sin(t * 8f))
            else draw(p, g, a, 0f, colorOf(a.id))
        }
    }
}
