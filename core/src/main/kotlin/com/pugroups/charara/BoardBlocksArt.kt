package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.pugroups.charara.logic.Shape

/** The look of the block game: glossy tiles on a deep blue 8 x 8 board, a tray of three pieces, and the drop preview. */
internal object BlocksArt {
    private fun c(s: String) = Pal.hex(s)

    /** Colour 1..7 (index 0 is not used). */
    val COLORS: Array<Color> = arrayOf(
        c("#000000"), c("#ef5350"), c("#ff9f43"), c("#ffd93b"), c("#4cd964"), c("#38bdf8"), c("#5b7cfa"), c("#b46bff")
    )
    private val DARK: Array<Color> = Array(COLORS.size) { Kit.shade(COLORS[it], -0.32f) }
    private val LIGHT: Array<Color> = Array(COLORS.size) { Kit.shade(COLORS[it], 0.55f) }
    private val EDGE = c("#c8952e")
    private val FRAME = c("#0f1730")
    private val PANEL = c("#1b2646")
    private val CELL = c("#26345c")
    private val CELL2 = c("#2b3a66")

    class Geo(areaTop: Float, areaH: Float) {
        /** Board cell size. */
        val cs: Float = minOf(82f, (areaH - 250f) / 8f)
        val x0: Float = (720f - 8f * cs) / 2f
        val y0: Float = areaTop
        val trayCy: Float = areaTop + 8f * cs + 36f + 112f
        val ts: Float = 42f
        fun slotX(i: Int) = 120f + 240f * i
        fun cell(px: Float, py: Float): Int {
            val c = Math.floor(((px - x0) / cs).toDouble()).toInt()
            val r = Math.floor(((py - y0) / cs).toDouble()).toInt()
            return if (r in 0..7 && c in 0..7) r * 8 + c else -1
        }
    }

    /** One tile; (x, y) is the top left of its cell, `s` the cell size, `k` scales it about its centre. */
    fun tile(p: Painter, x: Float, y: Float, s: Float, ci: Int, a: Float = 1f, k: Float = 1f) {
        val g = s * 0.045f + s * (1f - k) / 2f
        val w = s - 2f * g
        val r = s * 0.2f
        val ix = x + g
        val iy = y + g
        p.rrect(ix, iy + s * 0.07f, w, w - s * 0.07f, r, DARK[ci], a)
        p.rrect(ix, iy, w, w - s * 0.07f, r, COLORS[ci], a)
        p.rrect(ix + w * 0.12f, iy + w * 0.09f, w * 0.76f, w * 0.26f, r * 0.7f, LIGHT[ci], 0.5f * a)
    }

    fun board(p: Painter, g: Geo, grid: Array<IntArray>, pop: (Int, Int) -> Float, mark: Array<BooleanArray>?, t: Float) {
        val cs = g.cs
        p.rrect(g.x0 - 16f, g.y0 - 16f, cs * 8f + 32f, cs * 8f + 32f, 26f, EDGE)
        p.rrect(g.x0 - 12f, g.y0 - 12f, cs * 8f + 24f, cs * 8f + 24f, 23f, FRAME)
        p.rrect(g.x0 - 6f, g.y0 - 6f, cs * 8f + 12f, cs * 8f + 12f, 18f, PANEL)
        for (r in 0 until 8) for (cc in 0 until 8) {
            val x = g.x0 + cc * cs
            val y = g.y0 + r * cs
            p.rrect(x + 2f, y + 2f, cs - 4f, cs - 4f, cs * 0.16f, if (((r / 4) + (cc / 4)) % 2 == 0) CELL else CELL2)
        }
        for (r in 0 until 8) for (cc in 0 until 8) {
            val ci = grid[r][cc]
            if (ci == 0) continue
            val bump = pop(r, cc)
            tile(p, g.x0 + cc * cs, g.y0 + r * cs, cs, ci, 1f, 1f + 0.22f * bump)
        }
        if (mark != null) for (r in 0 until 8) for (cc in 0 until 8) if (mark[r][cc]) {
            p.rrect(g.x0 + cc * cs + 3f, g.y0 + r * cs + 3f, cs - 6f, cs - 6f, cs * 0.16f, Pal.WHITE, 0.22f + 0.1f * kotlin.math.sin(t * 9f))
        }
    }

    /** A piece drawn about its centre; `s` is the size of one cell. */
    fun piece(p: Painter, cx: Float, cy: Float, shape: Shape, s: Float, a: Float = 1f, shadow: Boolean = false) {
        val x0 = cx - shape.w * s / 2f
        val y0 = cy - shape.h * s / 2f
        if (shadow) for (cell in shape.cells) p.rrect(x0 + cell[1] * s + s * 0.1f, y0 + cell[0] * s + s * 0.16f, s * 0.84f, s * 0.84f, s * 0.2f, Pal.BLACK, 0.28f * a)
        for (cell in shape.cells) tile(p, x0 + cell[1] * s, y0 + cell[0] * s, s, shape.color, a)
    }

    /** The tray: three slots with a soft plate each. */
    fun trayPlates(p: Painter, g: Geo) {
        for (i in 0 until 3) p.rrect(g.slotX(i) - 108f, g.trayCy - 104f, 216f, 208f, 26f, PANEL, 0.7f)
    }
}
