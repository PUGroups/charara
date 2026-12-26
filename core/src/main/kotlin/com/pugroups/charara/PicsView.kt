package com.pugroups.charara

import com.pugroups.charara.logic.Kept
import com.pugroups.charara.logic.Keep
import com.pugroups.charara.logic.J
import com.pugroups.charara.logic.PicsBoard
import com.pugroups.charara.logic.PicsCfg
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * The picture word search: each picture stands for a word hidden in the grid of letters. Drag over its letters in a straight
 * line (any of the eight directions, either way); the word is found and its picture lights up.
 */
class PicsView(private val api: GameApi, private val cfg: PicsCfg) : GameView() {
    private val board = PicsBoard(cfg)
    private val pp = UiPainter(api.ui)
    private var t = 0f
    private var from = -1
    private var to = -1
    private var dragging = false
    private val foundAt = FloatArray(cfg.words.size) { -10f }
    private var badA = -1
    private var badB = -1
    private var badAt = -10f
    private var hintWord = -1
    private var hintCell = -1
    private var hintAt = -10f
    private var over = false
    private val wrong = Mistakes(api, 5, "خمس كلمات خاطئة. انظر إلى الصور ثم ابحث عن أول حرف.")
    private var finishAt = -1f

    init {
        api.title(api.level.name)
        api.enableHint(true)
    }

    private fun snapEnd(g: PicsArt.Geo, start: Int, px: Float, py: Float): Int {
        val sx = g.cx(start % board.w)
        val sy = g.cy(start / board.w)
        val vx = px - sx
        val vy = py - sy
        val dist = hypot(vx, vy)
        if (dist < g.cs * 0.5f) return start
        val k = Math.round(atan2(vy, vx) / (Math.PI / 4)).toInt()
        val dc = Math.round(cos(k * Math.PI / 4)).toInt()
        val dr = Math.round(sin(k * Math.PI / 4)).toInt()
        val diag = dc != 0 && dr != 0
        val ux = if (diag) dc * 0.7071f else dc.toFloat()
        val uy = if (diag) dr * 0.7071f else dr.toFloat()
        val step = if (diag) g.cs * 1.4142f else g.cs
        var n = Math.round((vx * ux + vy * uy) / step)
        if (n < 0) n = 0
        val r = start / board.w
        val c = start % board.w
        while (n > 0 && (r + dr * n !in 0 until board.h || c + dc * n !in 0 until board.w)) n--
        return (r + dr * n) * board.w + c + dc * n
    }

    private fun judge(a: Int, b: Int) {
        if (a == b) return
        when (val idx = board.select(a, b)) {
            -2 -> api.sfx.tick()
            -1 -> {
                badA = a; badB = b; badAt = t; api.sfx.wrong()
                // two letters are a slip of the finger, not a try
                if (maxOf(Math.abs(a / board.w - b / board.w), Math.abs(a % board.w - b % board.w)) >= 2 && wrong.add()) over = true
            }
            else -> {
                foundAt[idx] = t
                hintCell = -1
                api.sfx.found()
                if (board.done) { over = true; finishAt = t + 1.2f; api.sfx.win() }
            }
        }
    }

    override fun keep(lost: Boolean): Kept =
        if (board.done || (board.foundCount() == 0 && board.wrong == 0 && board.hints == 0)) emptyMap()
        else mapOf("f" to Keep.bits(board.found), "x" to board.wrong, "hn" to board.hints, "w" to if (lost) 0 else wrong.n)
    override fun resume(j: J) {
        Keep.bits(j["f"], board.found)
        require(!board.done)
        board.wrong = j["x"].int; board.hints = j["hn"].int
        wrong.resume(j["w"].int)
    }

    override fun hint(): Boolean {
        if (over) return false
        val h = board.hint()
        if (h == null) { api.toast("كل الكلمات وُجدت."); return false }
        hintWord = h.first; hintCell = h.second; hintAt = t
        api.sfx.chime()
        return true
    }

    override fun onBack(): Boolean { if (dragging) { dragging = false; from = -1; return true }; return false }

    override fun demo(stage: Int) {
        if (stage == 0) hint()
        else {
            val i = (0 until board.count).firstOrNull { !board.found[it] } ?: return
            val sp = board.spots[i]
            if (sp.isNotEmpty()) judge(sp[0], sp[sp.size - 1])
        }
    }

    override fun draw(ui: Ui, dt: Float, top: Float) {
        t += dt
        wrong.tick(dt)
        if (finishAt in 0f..t) {
            finishAt = -1f
            api.win(board.stars(), "وجدتَ الكلمات كلها" + (if (board.hints > 0) " (${board.hints} تلميح)." else "."))
        }
        api.pill(wrong.pill)
        val n = board.count
        val ps = minOf(100f, (676f - (n - 1) * 12f) / n)
        val tilesY = top + 58f
        val g = PicsArt.Geo(board.w, board.h, tilesY + ps + 74f, ui.h - (tilesY + ps + 74f) - 84f)

        ui.text(cfg.title, 696f, top + 28f, 30f, Pal.GOLD, Al.R, Fonts.BOLD)
        ui.text("ابحث عن الكلمة التي تدلّ عليها كل صورة", 24f, top + 28f, 22f, Pal.MUTED, Al.L, Fonts.MED)

        // pictures, right to left
        for (i in 0 until n) {
            val x = 720f - 22f - (i + 1) * ps - i * 12f
            val u = ((t - foundAt[i]) / 0.5f).coerceIn(0f, 1f)
            PicsArt.tile(pp, x, tilesY, ps, cfg.words[i].pic, board.found[i], PicsArt.WORD_COLORS[i % 8], if (foundAt[i] > 0f) u else 1f, i == hintWord && !board.found[i] && t - hintAt < 4f, t)
            val cx = x + ps / 2f
            if (board.found[i]) ui.text(cfg.words[i].word, cx, tilesY + ps + 28f, 24f, Pal.INK, Al.C, Fonts.BOLD)
            else {
                val len = board.spots[i].size
                val tw = len * 16f
                for (k in 0 until len) ui.circle(cx - tw / 2f + 8f + k * 16f, tilesY + ps + 28f, 5f, Pal.hex("#6b4a2a"))
            }
        }

        // input
        val ptr = ui.ptr
        if (!ui.enabled) { dragging = false; from = -1 }
        if (!over && ui.enabled) {
            if (ptr.pressed) {
                val k = g.cell(ptr.x, ptr.y, 0.05f)
                if (k >= 0) { from = k; to = k; dragging = true } else dragging = false
            }
            if (dragging && ptr.down) to = snapEnd(g, from, ptr.x, ptr.y)
            if (dragging && ptr.released) {
                dragging = false
                if (from >= 0 && to >= 0) judge(from, to)
                from = -1
            }
        }
        if (hintCell >= 0 && t - hintAt > 4f) { hintCell = -1; hintWord = -1 }

        val marks = ArrayList<PicsArt.Mark>()
        for (i in 0 until n) if (board.found[i]) {
            val sp = board.spots[i]
            marks.add(PicsArt.Mark(sp[0], sp[sp.size - 1], PicsArt.WORD_COLORS[i % 8], Kit.smooth((t - foundAt[i]) / 0.25f).let { if (foundAt[i] < 0f) 1f else it }))
        }
        if (badA >= 0 && t - badAt < 0.4f) marks.add(PicsArt.Mark(badA, badB, PicsArt.BAD))
        if (dragging && from >= 0 && to >= 0) marks.add(PicsArt.Mark(from, to, PicsArt.SEL))
        PicsArt.board(pp, g, board.letters, marks, hintCell, t)

        ui.text("اسحب فوق الحروف في خط مستقيم، حتى قُطريًا، من أي طرف", 360f, ui.h - 44f, 22f, Pal.MUTED, Al.C, Fonts.MED)
    }
}
