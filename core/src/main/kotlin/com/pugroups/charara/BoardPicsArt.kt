package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import kotlin.math.sin

/** The look of the picture word search: picture tiles above, a cream board of single letters below, capsules for the words. */
internal object PicsArt {
    private fun c(s: String) = Pal.hex(s)
    val WORD_COLORS: Array<Color> = arrayOf(
        c("#ffb4a2"), c("#ffd08a"), c("#f6e98e"), c("#bfe39c"), c("#98dccb"), c("#9cc9f0"), c("#c2b3f4"), c("#f2aedd")
    )
    val SEL = c("#ffcf4a")
    val BAD = c("#ff8a7a")
    private val BOARD = c("#e9d9b4")
    private val BOARD_EDGE = c("#a88a54")
    private val CELL = c("#fbf4e2")
    val INK = c("#3a2814")
    private val TILE = c("#fbf4e2")
    private val TILE_EDGE = c("#c9b385")

    class Geo(val w: Int, val h: Int, areaTop: Float, areaH: Float, areaW: Float = 660f) {
        val cs: Float = minOf(92f, areaW / w, (areaH - 16f) / h)
        val x0: Float = (720f - cs * w) / 2f
        val y0: Float = areaTop + (areaH - cs * h) / 2f
        fun cx(c: Int) = x0 + (c + 0.5f) * cs
        fun cy(r: Int) = y0 + (r + 0.5f) * cs
        fun cell(px: Float, py: Float, slack: Float = 0.3f): Int {
            val fc = (px - x0) / cs
            val fr = (py - y0) / cs
            if (fc < -slack || fr < -slack || fc > w + slack || fr > h + slack) return -1
            return Math.floor(fr.toDouble()).toInt().coerceIn(0, h - 1) * w + Math.floor(fc.toDouble()).toInt().coerceIn(0, w - 1)
        }
    }

    /** A highlight from cell `a` to cell `b` (a straight line of cells); `grow` 0..1 draws only the first part. */
    class Mark(val a: Int, val b: Int, val color: Color, val grow: Float = 1f)

    fun board(p: Painter, g: Geo, letters: List<String>, marks: List<Mark>, pulseCell: Int, t: Float) {
        val cs = g.cs
        p.rrect(g.x0 - 14f, g.y0 - 14f, cs * g.w + 28f, cs * g.h + 28f, 22f, BOARD_EDGE)
        p.rrect(g.x0 - 11f, g.y0 - 11f, cs * g.w + 22f, cs * g.h + 22f, 20f, BOARD)
        for (r in 0 until g.h) for (cc in 0 until g.w) p.rrect(g.x0 + cc * cs + 2f, g.y0 + r * cs + 2f, cs - 4f, cs - 4f, cs * 0.14f, CELL)
        for (m in marks) {
            val x1 = g.cx(m.a % g.w)
            val y1 = g.cy(m.a / g.w)
            val x2 = x1 + (g.cx(m.b % g.w) - x1) * m.grow
            val y2 = y1 + (g.cy(m.b / g.w) - y1) * m.grow
            Kit.capsule(p, x1, y1, x2, y2, cs * 0.82f, m.color)
        }
        if (pulseCell >= 0) {
            val k = 0.5f + 0.5f * sin(t * 8f)
            p.circle(g.cx(pulseCell % g.w), g.cy(pulseCell / g.w), cs * (0.5f + 0.06f * k), Pal.GOLD, 0.35f + 0.3f * k)
        }
        for (r in 0 until g.h) for (cc in 0 until g.w) {
            val l = letters[r * g.w + cc]
            if (l.isNotEmpty()) p.text(l, g.cx(cc), g.cy(r) + cs * 0.02f, cs * 0.6f, INK, Al.C, Fonts.BOLD)
        }
    }

    /** A picture tile; `pop` 0..1 bounces it when its word has just been found. */
    fun tile(p: Painter, x: Float, y: Float, size: Float, pic: String, found: Boolean, color: Color, pop: Float, pulse: Boolean, t: Float) {
        val k = 1f + 0.16f * sin(pop * 3.1416f)
        val s = size * k
        val tx = x + (size - s) / 2f
        val ty = y + (size - s) / 2f
        p.rrect(tx, ty + 4f, s, s, s * 0.2f, TILE_EDGE)
        p.rrect(tx, ty, s, s, s * 0.2f, if (found) color else TILE)
        if (pic in Icons2.ids) Icons2.draw(p, pic, tx + s / 2f, ty + s / 2f, s * 0.72f, TILE, if (found) 0.9f else 1f)
        else p.sprite("item_$pic", tx + s / 2f, ty + s / 2f, s * 0.84f, if (found) 0.9f else 1f)
        if (pulse) {
            val q = 0.5f + 0.5f * sin(t * 8f)
            p.rrect(tx - 4f, ty - 4f, s + 8f, s + 8f, s * 0.24f, Pal.GOLD, 0.25f + 0.3f * q)
        }
        if (found) {
            p.circle(tx + s - 12f, ty + 12f, size * 0.17f, c("#2fbf5b"))
            Kit.check(p, tx + s - 12f, ty + 12f, size * 0.26f, Pal.WHITE)
        }
    }
}
