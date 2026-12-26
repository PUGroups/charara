package com.pugroups.charara

import com.pugroups.charara.logic.Kept
import com.pugroups.charara.logic.Keep
import com.pugroups.charara.logic.J
import com.pugroups.charara.logic.BlockHint
import com.pugroups.charara.logic.BlockPlay
import com.pugroups.charara.logic.BlocksCfg
import com.pugroups.charara.logic.BlocksGame
import com.pugroups.charara.logic.Piece
import com.pugroups.charara.logic.Shapes
import kotlin.math.sin

/**
 * The block game: drag a piece from the tray onto the 8 x 8 board. A full row or column clears; chains of clears score more.
 * The level is won on reaching the target score and lost when no piece left can be put anywhere.
 */
class BlocksView(private val api: GameApi, private val cfg: BlocksCfg) : GameView() {
    private class Gone(val x: Float, val y: Float, val ci: Int, val at: Float)
    private class Float2(val text: String, val x: Float, val y: Float, val at: Float, val size: Float, val big: Boolean)

    private var game = fresh()
    private val pp = UiPainter(api.ui)
    private var t = 0f
    private var drag = -1
    private var dx = 0f
    private var dy = 0f
    private var dragK = 0f
    private var back = -1
    private var backAt = -10f
    private var backX = 0f
    private var backY = 0f
    private val appear = FloatArray(3) { -10f }
    private val gone = ArrayList<Gone>()
    private val popups = ArrayList<Float2>()
    private val placedAt = Array(8) { FloatArray(8) { -10f } }
    private var hint: BlockHint? = null
    private var hintAt = -10f
    private var over = false
    private var lost = false
    private var finishAt = -1f
    private var shakeAt = -10f

    init {
        api.title(api.level.name)
        api.enableHint(true)
        for (i in 0 until 3) appear[i] = 0f
    }

    private fun fresh(): BlocksGame = BlocksGame(cfg.target, cfg.seed, cfg.prefill, cfg.par)

    private fun restart() {
        game = fresh(); log.clear()
        gone.clear(); popups.clear(); drag = -1; back = -1; hint = null; over = false; lost = false; finishAt = -1f
        for (r in 0 until 8) for (c in 0 until 8) placedAt[r][c] = -10f
        for (i in 0 until 3) appear[i] = t
        api.sfx.swap()
    }

    /** Every piece put down so far: slot, row, column. The same pieces come again in the same order. */
    private val log = ArrayList<Int>()
    /** A full board leads nowhere, so after a loss the level starts anew. */
    override fun keep(lost: Boolean): Kept =
        if (lost || game.won || game.over || log.isEmpty()) emptyMap() else mapOf("l" to log.toList(), "hn" to game.hints)
    override fun resume(j: J) {
        for (m in Keep.ints(j["l"]).chunked(3)) { require(game.place(m[0], m[1], m[2]) != null); log.addAll(m) }
        require(!game.won && !game.over)
        game.hints = j["hn"].int
    }

    override fun hint(): Boolean {
        if (over) return false
        val h = game.hint()
        if (h == null) { api.toast("لا مكان لأي قطعة الآن."); return false }
        game.hints++
        hint = h; hintAt = t
        api.sfx.chime()
        return true
    }

    override fun onBack(): Boolean { if (drag >= 0) { drag = -1; return true }; return false }

    override fun demo(stage: Int) {
        if (stage == 0) hint()
        else if (stage == 1) {
            val h = game.hint()
            if (h != null) drop(h.slot, h.r, h.c)
        } else {
            // a row that is one block short and a single block to finish it: what clearing a line looks like (and a check that it runs)
            val b = game.board.g
            for (c in 0 until 8) b[6][c] = 1 + c % 7
            b[6][3] = 0
            game.tray[0] = Piece(Shapes.all[0])
            drop(0, 6, 3)
        }
    }

    private fun stars(): Int = game.stars()

    private fun drop(slot: Int, r: Int, c: Int) {
        val piece: Piece? = game.tray[slot]
        val play: BlockPlay = game.place(slot, r, c) ?: return
        log.add(slot); log.add(r); log.add(c)
        val g = lastGeo ?: return
        hint = null
        for (cell in play.clear.cells) gone.add(Gone(g.x0 + cell[1] * g.cs, g.y0 + cell[0] * g.cs, cell[2], t))
        val placedCells = piece?.cells ?: emptyList()
        for (cell in placedCells) placedAt[r + cell[0]][c + cell[1]] = t
        if (play.lines > 0) {
            api.sfx.pop(play.streak.coerceAtLeast(1))
            if (play.lines >= 2) api.sfx.combo()
            shakeAt = t
        } else api.sfx.snap()
        val px = g.x0 + (c + (piece?.shape?.w ?: 1) / 2f) * g.cs
        val py = g.y0 + (r + (piece?.shape?.h ?: 1) / 2f) * g.cs
        popups.add(Float2("+" + play.gained, px, py, t, 34f, false))
        val praise = play.praise
        if (praise != null) popups.add(Float2(praise, 360f, g.y0 + 4f * g.cs - 10f, t, 66f, true))
        // new pieces slide in when the whole tray was refilled
        val fresh = (0 until 3).count { game.tray[it] != null }
        if (fresh == 3) for (i in 0 until 3) appear[i] = t + 0.25f
        if (game.won) { over = true; finishAt = t + 1.5f; api.sfx.win() }
        else if (game.over) { over = true; lost = true; finishAt = t + 1.7f; api.sfx.lose() }
    }

    private var lastGeo: BlocksArt.Geo? = null

    override fun draw(ui: Ui, dt: Float, top: Float) {
        t += dt
        if (finishAt in 0f..t) {
            finishAt = -1f
            if (lost) api.lose("لم يبقَ مكان لأي قطعة. بلغتَ " + game.score + " من " + cfg.target + ".")
            else api.win(stars(), "بلغتَ " + game.score + " نقطة بعد " + game.placements + " قطعة" + (if (game.bestStreak >= 2) "، وأطول سلسلة ×" + game.bestStreak + "." else "."))
        }
        api.pill(game.score.toString() + "/" + cfg.target)
        val barH = 100f
        val areaTop = top + 104f
        val areaH = ui.h - areaTop - barH - 12f
        val g = BlocksArt.Geo(areaTop, areaH)
        lastGeo = g

        // score and progress
        ui.text("النقاط " + game.score, 696f, top + 30f, 30f, Pal.GOLD, Al.R, Fonts.BOLD)
        ui.text("الهدف " + cfg.target, 24f, top + 30f, 24f, Pal.MUTED, Al.L, Fonts.MED)
        ui.rrect(24f, top + 58f, 672f, 18f, 9f, Pal.hex("#2a1b10"))
        val frac = (game.score.toFloat() / cfg.target).coerceIn(0f, 1f)
        if (frac > 0f) ui.rrect(24f, top + 58f, maxOf(18f, 672f * frac), 18f, 9f, Pal.GOLD)

        // input
        val ptr = ui.ptr
        if (!ui.enabled && drag >= 0) drag = -1
        if (!over && ui.enabled) {
            if (ptr.pressed) {
                for (i in 0 until 3) {
                    val pc = game.tray[i] ?: continue
                    if (t < appear[i]) continue
                    if (Math.abs(ptr.x - g.slotX(i)) < 112f && Math.abs(ptr.y - g.trayCy) < 110f) {
                        drag = i; dragK = 0f; dx = ptr.x; dy = ptr.y; hint = null; api.sfx.lift()
                    }
                }
            }
            if (drag >= 0 && ptr.down) { dx = ptr.x; dy = ptr.y }
        }
        val lift = g.cs * 1.9f
        var gr = -1
        var gc = -1
        var mark: Array<BooleanArray>? = null
        if (drag >= 0) {
            dragK = minOf(1f, dragK + dt * 9f)
            val pc = game.tray[drag]
            if (pc != null) {
                val k = Kit.lerp(g.ts, g.cs, Kit.smooth(dragK))
                val cx = Kit.lerp(g.slotX(drag), dx, Kit.smooth(dragK))
                val cy = Kit.lerp(g.trayCy, dy - lift, Kit.smooth(dragK))
                val tlx = cx - pc.shape.w * g.cs / 2f
                val tly = cy - pc.shape.h * g.cs / 2f
                val c0 = Math.round((tlx - g.x0) / g.cs)
                val r0 = Math.round((tly - g.y0) / g.cs)
                if (dragK > 0.6f && game.board.fits(pc, r0, c0)) { gr = r0; gc = c0; mark = completing(pc, r0, c0) }
                if (ptr.released) {
                    if (gr >= 0) { val s = drag; drag = -1; drop(s, gr, gc) }
                    else { back = drag; backAt = t; backX = cx; backY = cy; drag = -1; if (dragK > 0.6f) api.sfx.miss() }
                }
            } else drag = -1
        }
        if (hint != null && t - hintAt > 4.5f) hint = null

        // board
        val sh = if (t - shakeAt < 0.22f) sin((t - shakeAt) * 70f) * 4f * (1f - (t - shakeAt) / 0.22f) else 0f
        pp.ox = sh
        BlocksArt.board(pp, g, game.board.g, { r, c -> val u = (t - placedAt[r][c]) / 0.22f; if (u in 0f..1f) 1f - u else 0f }, mark, t)
        // the ghost of a dragged piece
        val dp = if (drag >= 0) game.tray[drag] else null
        if (dp != null && gr >= 0) {
            for (cell in dp.cells) BlocksArt.tile(pp, g.x0 + (gc + cell[1]) * g.cs, g.y0 + (gr + cell[0]) * g.cs, g.cs, dp.color, 0.5f)
        }
        // the hint
        val h = hint
        if (h != null) {
            val hp = game.tray[h.slot]
            if (hp != null) {
                val k = 0.5f + 0.5f * sin(t * 8f)
                for (cell in hp.cells) BlocksArt.tile(pp, g.x0 + (h.c + cell[1]) * g.cs, g.y0 + (h.r + cell[0]) * g.cs, g.cs, hp.color, 0.35f + 0.35f * k)
                pp.ring(g.slotX(h.slot), g.trayCy, 100f + 6f * k, Pal.GOLD, 0.8f)
            }
        }
        // tiles that just cleared
        val gi = gone.iterator()
        while (gi.hasNext()) {
            val q = gi.next()
            val u = (t - q.at) / 0.42f
            if (u >= 1f) { gi.remove(); continue }
            BlocksArt.tile(pp, q.x, q.y, g.cs, q.ci, 1f - u * u, 1f + 0.25f * u - 1.1f * u * u)
            if (u < 0.7f) for (k in 0 until 4) {
                val ang = k * 1.57f + q.x * 0.37f
                val rr = u * g.cs * 0.9f
                pp.circle(q.x + g.cs / 2f + kotlin.math.cos(ang) * rr, q.y + g.cs / 2f + sin(ang) * rr, 5f * (1f - u), BlocksArt.COLORS[q.ci], 1f - u)
            }
        }
        pp.ox = 0f

        // tray
        BlocksArt.trayPlates(pp, g)
        for (i in 0 until 3) {
            val pc = game.tray[i] ?: continue
            if (i == drag) continue
            var cx = g.slotX(i)
            var cy = g.trayCy
            var a = 1f
            var k = g.ts
            if (t < appear[i]) continue
            val ap = ((t - appear[i]) / 0.3f).coerceIn(0f, 1f)
            if (ap < 1f) { cy += (1f - Kit.smooth(ap)) * 90f; a = ap }
            if (i == back) {
                val u = Kit.smooth(((t - backAt) / 0.18f).coerceIn(0f, 1f))
                cx = Kit.lerp(backX, cx, u); cy = Kit.lerp(backY, cy, u); k = Kit.lerp(g.cs, g.ts, u)
                if (u >= 1f) back = -1
            }
            val fits = game.board.fitsAnywhere(pc)
            BlocksArt.piece(pp, cx, cy, pc.shape, k, if (fits) a else 0.35f * a)
        }
        if (drag >= 0) {
            val pc = game.tray[drag]
            if (pc != null) {
                val k = Kit.lerp(g.ts, g.cs, Kit.smooth(dragK))
                BlocksArt.piece(pp, Kit.lerp(g.slotX(drag), dx, Kit.smooth(dragK)), Kit.lerp(g.trayCy, dy - lift, Kit.smooth(dragK)), pc.shape, k, 1f, true)
            }
        }

        // popups
        val pi = popups.iterator()
        while (pi.hasNext()) {
            val q = pi.next()
            val life = if (q.big) 1.0f else 0.9f
            val u = (t - q.at) / life
            if (u >= 1f) { pi.remove(); continue }
            if (q.big) {
                val sc = if (u < 0.2f) 0.3f + 0.7f * Ease.outBack(u / 0.2f) else 1f
                val a = if (u > 0.7f) (1f - (u - 0.7f) / 0.3f) else 1f
                ui.text(q.text, q.x + 2f, q.y + 3f, q.size * sc, Pal.BLACK, Al.C, Fonts.BOLD, 0.5f * a)
                ui.text(q.text, q.x, q.y, q.size * sc, Pal.GOLD, Al.C, Fonts.BOLD, a)
            } else {
                ui.text(q.text, q.x, q.y - u * 60f, q.size, Pal.WHITE, Al.C, Fonts.BOLD, 1f - u)
            }
        }
        if (over && lost) {
            ui.rect(-ui.ox, g.y0 + 3f * g.cs, ui.w, 2f * g.cs, Pal.BLACK, 0.55f)
            ui.text("لا توجد حركة ممكنة", 360f, g.y0 + 4f * g.cs, 46f, Pal.hex("#ff8a7a"), Al.C, Fonts.BOLD)
        }

        // bottom bar
        val by = ui.h - barH
        ui.rect(-ui.ox, by - 8f, ui.w, barH + 8f, Pal.PANEL)
        ui.rect(-ui.ox, by - 8f, ui.w, 2f, Pal.LINE)
        if (ui.button(24f, by + 10f, 200f, 78f, "من جديد", false, !over, icon = "restart")) restart()
        ui.text("قطع " + game.placements + "  ·  3 نجوم حتى " + cfg.par, 696f, by + 49f, 24f, Pal.MUTED, Al.R, Fonts.MED)
    }

    /** The cells of the rows and columns that this drop would complete (for the glow). */
    private fun completing(pc: Piece, r0: Int, c0: Int): Array<BooleanArray>? {
        val b = game.board.g
        val f = Array(8) { y -> BooleanArray(8) { x -> b[y][x] != 0 } }
        for (cell in pc.cells) f[r0 + cell[0]][c0 + cell[1]] = true
        var any = false
        val m = Array(8) { BooleanArray(8) }
        for (y in 0 until 8) if ((0 until 8).all { f[y][it] }) { for (x in 0 until 8) m[y][x] = true; any = true }
        for (x in 0 until 8) if ((0 until 8).all { f[it][x] }) { for (y in 0 until 8) m[y][x] = true; any = true }
        return if (any) m else null
    }
}
