package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.pugroups.charara.logic.Box
import com.pugroups.charara.logic.BoxCheck
import com.pugroups.charara.logic.Shikaku
import kotlin.math.sin

/** The look of the number-rectangle boards: a cream board of tiles, pastel blocks over it, and the drag preview. */
internal object RectsArt {
    private fun c(s: String) = Pal.hex(s)

    val TILES: Array<Color> = arrayOf(
        c("#ffb4a2"), c("#ffd08a"), c("#f6e98e"), c("#bfe39c"), c("#98dccb"),
        c("#9cc9f0"), c("#c2b3f4"), c("#f2aedd"), c("#e3c79b"), c("#b3d5bf")
    )
    private val BOARD = c("#e9d9b4")
    private val BOARD_EDGE = c("#a88a54")
    private val CELL_A = c("#fbf4e2")
    private val CELL_B = c("#f4ead0")
    private val INK = c("#3a2814")
    private val GOOD = c("#2fbf5b")
    private val BAD = c("#e0443a")

    /** Where the board stands: cell size and the corner of cell (0, 0). */
    class Geo(val w: Int, val h: Int, areaTop: Float, areaH: Float, areaW: Float = 660f) {
        val cs: Float = minOf(128f, areaW / w, (areaH - 20f) / h)
        val x0: Float = (720f - cs * w) / 2f
        val y0: Float = areaTop + (areaH - cs * h) / 2f
        fun cx(c: Int) = x0 + (c + 0.5f) * cs
        fun cy(r: Int) = y0 + (r + 0.5f) * cs
        /** The cell under a point, or -1 (a finger a little outside the board still counts as the nearest cell). */
        fun cell(px: Float, py: Float, slack: Float = 0.45f): Int {
            val c = Math.floor(((px - x0) / cs).toDouble()).toInt()
            val r = Math.floor(((py - y0) / cs).toDouble()).toInt()
            val fc = (px - x0) / cs
            val fr = (py - y0) / cs
            if (fc < -slack || fr < -slack || fc > w + slack || fr > h + slack) return -1
            return r.coerceIn(0, h - 1) * w + c.coerceIn(0, w - 1)
        }
    }

    /** `appear(b)` is 0..1 while a block is dropping in; `pulse` is the box the hint points at. */
    fun draw(
        p: Painter, g: Geo, st: Shikaku, t: Float, appear: (Box) -> Float, preview: Box?, previewCheck: BoxCheck?,
        pulse: Box?, win: Float
    ) {
        val cs = g.cs
        p.rrect(g.x0 - 14f, g.y0 - 14f, cs * g.w + 28f, cs * g.h + 28f, 22f, BOARD_EDGE)
        p.rrect(g.x0 - 11f, g.y0 - 11f, cs * g.w + 22f, cs * g.h + 22f, 20f, BOARD)
        for (r in 0 until g.h) for (cc in 0 until g.w) {
            p.rrect(g.x0 + cc * cs + 2f, g.y0 + r * cs + 2f, cs - 4f, cs - 4f, cs * 0.12f, if ((r + cc) % 2 == 0) CELL_A else CELL_B)
        }
        // placed blocks
        for ((i, b) in st.boxes.withIndex()) {
            val col = TILES[(b.r0 * 3 + b.c0 * 7 + b.area) % TILES.size]
            val a = Kit.smooth(appear(b))
            val bx = g.x0 + b.c0 * cs
            val by = g.y0 + b.r0 * cs
            val bw = b.w * cs
            val bh = b.h * cs
            val k = 0.82f + 0.18f * a
            val ww = (bw - 6f) * k
            val hh = (bh - 6f) * k
            val x = bx + (bw - ww) / 2f
            val y = by + (bh - hh) / 2f
            val lift = if (win > 0f) -sin((win * 6f - i * 0.5f).coerceAtLeast(0f)) * 3f * (1f - win).coerceAtLeast(0f) else 0f
            p.rrect(x, y + 3f + lift, ww, hh, cs * 0.18f, Kit.shade(col, -0.28f), a)
            p.rrect(x, y + lift, ww, hh, cs * 0.18f, col, a)
            p.rrect(x + 4f, y + 4f + lift, ww - 8f, hh * 0.34f, cs * 0.12f, Kit.shade(col, 0.35f), 0.35f * a)
        }
        if (pulse != null) {
            val k = 0.55f + 0.45f * sin(t * 7f)
            val x = g.x0 + pulse.c0 * cs
            val y = g.y0 + pulse.r0 * cs
            p.rrect(x - 2f, y - 2f, pulse.w * cs + 4f, pulse.h * cs + 4f, cs * 0.2f, Pal.GOLD, 0.25f + 0.35f * k)
            p.rrect(x + 3f, y + 3f, pulse.w * cs - 6f, pulse.h * cs - 6f, cs * 0.18f, Pal.hex("#fff3c4"), 0.28f * k)
        }
        // numbers
        for (r in 0 until g.h) for (cc in 0 until g.w) {
            val v = st.clueAt(r, cc)
            if (v > 0) p.text(v.toString(), g.cx(cc), g.cy(r) + 1f, cs * (if (v > 9) 0.42f else 0.5f), INK, Al.C, Fonts.BOLD)
        }
        // drag preview
        if (preview != null && previewCheck != null) {
            val ok = previewCheck == BoxCheck.OK
            val x = g.x0 + preview.c0 * cs
            val y = g.y0 + preview.r0 * cs
            val bw = preview.w * cs
            val bh = preview.h * cs
            val col = if (ok) GOOD else BAD
            p.rrect(x + 2f, y + 2f, bw - 4f, bh - 4f, cs * 0.16f, col, if (ok) 0.34f else 0.22f)
            if (!ok) Kit.hatch(p, x + 4f, y + 4f, bw - 8f, bh - 8f, BAD, 0.5f, cs * 0.28f, 5f)
            p.rrect(x + 2f, y + 2f, bw - 4f, 4f, 2f, col)
            p.rrect(x + 2f, y + bh - 6f, bw - 4f, 4f, 2f, col)
            p.rrect(x + 2f, y + 2f, 4f, bh - 4f, 2f, col)
            p.rrect(x + bw - 6f, y + 2f, 4f, bh - 4f, 2f, col)
            val label = preview.h.toString() + "×" + preview.w
            val cw = maxOf(76f, p.textW(label, 28f, Fonts.BOLD) + 28f)
            val cy = if (y - 34f > g.y0 - 40f) y - 30f else y + bh + 30f
            val ccx = (x + bw / 2f).coerceIn(cw / 2f + 8f, 720f - cw / 2f - 8f)
            p.rrect(ccx - cw / 2f, cy - 22f, cw, 44f, 22f, col)
            p.text(label, ccx, cy, 28f, Pal.WHITE, Al.C, Fonts.BOLD)
        }
    }
}
