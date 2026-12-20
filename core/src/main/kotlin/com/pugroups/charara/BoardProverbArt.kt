package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.pugroups.charara.logic.ProverbBoard
import com.pugroups.charara.logic.ProverbCfg
import kotlin.math.sin

/** The look of the saying levels: clue pictures, slots for the words, and a board of single letters that the player swipes over. */
internal object ProverbArt {
    private fun c(s: String) = Pal.hex(s)
    private val BOARD = c("#e9d9b4")
    private val BOARD_EDGE = c("#a88a54")
    private val CELL = c("#fbf4e2")
    private val INK = c("#3a2814")
    val SEL = c("#ffcf4a")
    val BAD = c("#ff8a7a")
    private val TILE_EDGE = c("#c9b385")
    private val SLOT = c("#3a2a1c")
    private val SLOT_EDGE = c("#6b4a2a")
    private val OK = c("#2fbf5b")
    private val OK_EDGE = c("#1f8f43")

    class Geo(val w: Int, val h: Int, areaTop: Float, areaH: Float, areaW: Float = 660f) {
        val cs: Float = minOf(118f, areaW / w, (areaH - 16f) / h)
        val x0: Float = (720f - cs * w) / 2f
        val y0: Float = areaTop + maxOf(80f, minOf((areaH - cs * h) / 2f, 130f))
        fun cx(cell: Int) = x0 + (cell % w + 0.5f) * cs
        fun cy(cell: Int) = y0 + (cell / w + 0.5f) * cs
        /** The cell under a point, only when the point is well inside it (so that a diagonal swipe does not jump a corner). */
        fun cellStrict(px: Float, py: Float, inner: Float = 0.82f): Int {
            val fc = (px - x0) / cs
            val fr = (py - y0) / cs
            if (fc < 0f || fr < 0f || fc >= w || fr >= h) return -1
            val ic = Math.floor(fc.toDouble()).toInt()
            val ir = Math.floor(fr.toDouble()).toInt()
            val m = (1f - inner) / 2f
            val dc = fc - ic
            val dr = fr - ir
            if (dc < m || dc > 1f - m || dr < m || dr > 1f - m) return -1
            return ir * w + ic
        }
    }

    /** A path through cells, drawn as a thick rounded line. */
    class Trail(val cells: IntArray, val len: Int, val color: Color)

    fun board(p: Painter, g: Geo, letters: Array<String>, trails: List<Trail>, pulse: Int, t: Float) {
        val cs = g.cs
        p.rrect(g.x0 - 14f, g.y0 - 14f, cs * g.w + 28f, cs * g.h + 28f, 24f, BOARD_EDGE)
        p.rrect(g.x0 - 11f, g.y0 - 11f, cs * g.w + 22f, cs * g.h + 22f, 22f, BOARD)
        for (r in 0 until g.h) for (cc in 0 until g.w) p.rrect(g.x0 + cc * cs + 3f, g.y0 + r * cs + 3f, cs - 6f, cs - 6f, cs * 0.16f, CELL)
        for (tr in trails) {
            if (tr.len == 1) p.circle(g.cx(tr.cells[0]), g.cy(tr.cells[0]), cs * 0.41f, tr.color)
            for (i in 0 until tr.len - 1) Kit.capsule(p, g.cx(tr.cells[i]), g.cy(tr.cells[i]), g.cx(tr.cells[i + 1]), g.cy(tr.cells[i + 1]), cs * 0.78f, tr.color)
        }
        if (pulse >= 0) {
            val k = 0.5f + 0.5f * sin(t * 8f)
            p.circle(g.cx(pulse), g.cy(pulse), cs * (0.5f + 0.05f * k), Pal.GOLD, 0.35f + 0.3f * k)
        }
        for (cell in letters.indices) {
            val l = letters[cell]
            if (l.isNotEmpty()) p.text(l, g.cx(cell), g.cy(cell) + cs * 0.02f, cs * 0.58f, INK, Al.C, Fonts.BOLD)
        }
    }

    /** A clue picture on a cream tile. */
    fun clue(p: Painter, x: Float, y: Float, size: Float, icon: String) {
        p.rrect(x, y + 5f, size, size, size * 0.2f, TILE_EDGE)
        p.rrect(x, y, size, size, size * 0.2f, CELL)
        Icons.draw(p, icon, x + size / 2f, y + size / 2f, size * 0.66f, CELL)
    }

    /** A slot for one word of the saying. `letters` is how many letters it has; `text` is shown once it is found. */
    fun slot(p: Painter, x: Float, y: Float, w: Float, h: Float, letters: Int, text: String?, flash: Float, t: Float) {
        if (text != null) {
            val k = 1f + 0.08f * sin(flash * 3.1416f)
            val ww = w * k
            val hh = h * k
            p.rrect(x - (ww - w) / 2f, y - (hh - h) / 2f + 3f, ww, hh, h * 0.32f, OK_EDGE)
            p.rrect(x - (ww - w) / 2f, y - (hh - h) / 2f, ww, hh, h * 0.32f, OK)
            p.text(text, x + w / 2f, y + h / 2f, h * 0.5f, Pal.WHITE, Al.C, Fonts.BOLD)
        } else {
            p.rrect(x, y, w, h, h * 0.32f, SLOT_EDGE)
            p.rrect(x + 2f, y + 2f, w - 4f, h - 4f, h * 0.3f, SLOT)
            val step = minOf(22f, (w - 34f) / letters)
            val x0 = x + w / 2f - (letters - 1) * step / 2f
            val a = 0.55f + 0.2f * sin(t * 2f)
            for (i in 0 until letters) p.circle(x0 + i * step, y + h / 2f, 5f, Pal.hex("#b8a583"), a)
        }
    }

    /** The clue pictures, a line of help and the slots (flowing right to left). Returns the y where the board's area starts. */
    fun header(p: Painter, cfg: ProverbCfg, board: ProverbBoard, top: Float, t: Float, flashOf: (Int) -> Float, hintWord: Int): Float {
        val n = cfg.icons.size
        val ts = if (n <= 3) 112f else 96f
        val tilesW = n * ts + (n - 1) * 14f
        val ty = top + 22f
        for (i in 0 until n) clue(p, 360f + tilesW / 2f - (i + 1) * ts - i * 14f, ty, ts, cfg.icons[i])
        p.text("الرموز تعبّر عن مثل أو حكمة. هل تعرفها؟", 360f, ty + ts + 26f, 23f, Pal.MUTED, Al.C, Fonts.MED)
        val sh = 60f
        val widths = FloatArray(board.words.size) { maxOf(88f, board.words[it].length * 30f + 44f) }
        val rows = ArrayList<MutableList<Int>>()
        var cur = ArrayList<Int>()
        var curW = 0f
        for (i in widths.indices) {
            val need = widths[i] + (if (cur.isEmpty()) 0f else 14f)
            if (cur.isNotEmpty() && curW + need > 676f) { rows.add(cur); cur = ArrayList(); curW = 0f }
            curW += widths[i] + (if (cur.isEmpty()) 0f else 14f)
            cur.add(i)
        }
        if (cur.isNotEmpty()) rows.add(cur)
        var sy = ty + ts + 56f
        for (row in rows) {
            val rw = row.sumOf { widths[it].toDouble() }.toFloat() + 14f * (row.size - 1)
            var x = 360f + rw / 2f
            for (i in row) {
                x -= widths[i]
                val isFound = board.found[i]
                slot(p, x, sy, widths[i], sh, board.words[i].length, if (isFound) cfg.words[i] else null, flashOf(i), t)
                if (i == hintWord && !isFound) p.rrect(x - 4f, sy - 4f, widths[i] + 8f, sh + 8f, sh * 0.36f, Pal.GOLD, 0.25f + 0.25f * sin(t * 8f))
                x -= 14f
            }
            sy += sh + 12f
        }
        return sy + 20f
    }
}
