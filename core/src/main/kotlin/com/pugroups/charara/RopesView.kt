package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.pugroups.charara.logic.RopeCfg
import com.pugroups.charara.logic.RopeGame
import com.pugroups.charara.logic.RopeGen
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Tangled ropes: drag a peg (or tap it, then tap a hole) to an empty hole. A rope that crosses no other comes free. The
 * moves are counted, and running out of them loses the level.
 */
class RopesView(private val api: GameApi, private val cfg: RopeCfg) : GameView() {
    private val puzzle = RopeGen.make(cfg)
    private var game = RopeGame(puzzle)
    private val limit = puzzle.solution.size + 5
    private var t = 0f
    private var hints = 0
    private var held = -1
    private var dragging = false
    private var finishAt = -1f
    private var over = false
    private var lost = false
    private var hint: Pair<Int, Int>? = null
    private var hintAt = -10f
    private val freedAt = HashMap<Int, Float>()
    /** Where each peg is drawn (it glides to its hole). */
    private val at = Array(cfg.ropes * 2) { floatArrayOf(-1f, -1f) }

    init {
        api.title(api.level.name)
        api.enableHint(true)
    }

    private fun restart() {
        game = RopeGame(puzzle)
        held = -1; over = false; lost = false; finishAt = -1f; hint = null
        freedAt.clear()
        api.sfx.swap()
    }

    private fun drop(hole: Int) {
        if (over || held < 0) return
        val free = game.move(held, hole) ?: return
        held = -1; hint = null
        for (r in free) freedAt[r] = t
        if (free.isEmpty()) api.sfx.swap() else api.sfx.chime()
        if (game.won) { over = true; finishAt = t + 1.2f; api.sfx.win() }
        else if (game.moves >= limit) { over = true; lost = true; finishAt = t + 1.2f }
    }

    override fun hint(): Boolean {
        if (over) return false
        val step = game.nextMoves() ?: run { api.toast("ابدأ من جديد."); return false }
        hint = step[0]; hintAt = t; hints++
        api.sfx.chime()
        return true
    }

    override fun demo(stage: Int) {
        if (stage == 0) hint()
        else {
            for ((p, h) in puzzle.solution.take(puzzle.solution.size / 2)) { held = p; drop(h) }
            puzzle.solution.getOrNull(puzzle.solution.size / 2)?.let { held = it.first }
        }
    }

    override fun draw(ui: Ui, dt: Float, top: Float) {
        t += dt
        if (finishAt in 0f..t) {
            finishAt = -1f
            if (lost) api.lose("نفدت الحركات قبل أن تنفكّ كل الحبال.")
            else {
                val spare = game.moves - puzzle.solution.size
                api.win(if (hints == 0 && spare <= 1) 3 else if (hints <= 1 && spare <= 3) 2 else 1, "انفكّت كل الحبال.")
            }
        }
        api.pill("الحركات " + (limit - game.moves))

        val barH = 108f
        val areaTop = top + 14f
        val areaH = ui.h - barH - 28f - areaTop
        ui.rrect(14f, areaTop, 692f, areaH + 14f, 28f, Pal.hex("#f0d9c4"))
        val cs = minOf(660f / cfg.w, areaH / cfg.h)
        val x0 = (Ui.DW - cs * cfg.w) / 2f + cs / 2f
        val y0 = areaTop + 7f + (areaH - cs * cfg.h) / 2f + cs / 2f
        fun hx(h: Int) = x0 + (h % cfg.w) * cs
        fun hy(h: Int) = y0 + (h / cfg.w) * cs
        fun holeAt(x: Float, y: Float) = (0 until game.holes).firstOrNull { hypot(x - hx(it), y - hy(it)) < cs * 0.45f } ?: -1

        val p = ui.ptr
        if (ui.enabled && !over) {
            if (p.pressed) {
                val h = holeAt(p.x, p.y)
                val peg = game.pegs.indices.firstOrNull { !game.gone[it / 2] && game.pegs[it] == h } ?: -1
                if (peg >= 0) { held = peg; dragging = true; api.sfx.swap() }
                else if (held >= 0 && h >= 0) drop(h)
            }
            if (dragging && p.released) {
                val h = holeAt(p.x, p.y)
                if (held >= 0 && h >= 0 && h != game.pegs[held]) drop(h)
                dragging = false
            }
            if (!p.down) dragging = false
        }
        if (hint != null && t - hintAt > 4f) hint = null

        for (h in 0 until game.holes) ui.circle(hx(h), hy(h), cs * 0.3f, Pal.hex("#d9bb9e"))
        hint?.let { ui.circle(hx(it.second), hy(it.second), cs * 0.3f, Pal.hex("#44b86a"), 0.6f + 0.3f * sin(t * 8f)) }

        for (i in at.indices) {
            var tx = hx(game.pegs[i]); var ty = hy(game.pegs[i])
            if (i == held && dragging) { tx = p.x; ty = p.y }
            if (at[i][0] < 0f) { at[i][0] = tx; at[i][1] = ty }
            val k = if (i == held && dragging) 1f else minOf(1f, dt * 16f)
            at[i][0] += (tx - at[i][0]) * k
            at[i][1] += (ty - at[i][1]) * k
        }
        for (r in 0 until cfg.ropes) {
            val fade = freedAt[r]?.let { ((t - it) / 0.7f).coerceIn(0f, 1f) } ?: 0f
            if (game.gone[r] && fade >= 1f) continue
            val a = 1f - fade
            val c = COLORS[r % COLORS.size]
            val x1 = at[2 * r][0]; val y1 = at[2 * r][1]; val x2 = at[2 * r + 1][0]; val y2 = at[2 * r + 1][1]
            val rope = cs * 0.15f
            ui.line(x1, y1 + 8f, x2, y2 + 8f, rope, Pal.BLACK, 0.14f * a)
            ui.line(x1, y1, x2, y2, rope, mix(c, Pal.BLACK, 0.3f), a)
            ui.line(x1, y1 - 1f, x2, y2 - 1f, rope * 0.68f, c, a)
            ui.line(x1, y1 - rope * 0.2f, x2, y2 - rope * 0.2f, rope * 0.16f, mix(c, Pal.WHITE, 0.55f), 0.8f * a)
            for (e in 0 until 2) {
                val i = 2 * r + e
                val x = at[i][0]; val y = at[i][1] - fade * 60f
                val up = if (i == held) cs * 0.12f else 0f
                val rad = cs * (if (i == held) 0.3f else 0.26f)
                if (hint?.first == i) ui.circle(x, y, rad * 1.5f, Pal.GOLD, 0.6f + 0.3f * sin(t * 8f))
                ui.circle(x + 2f, y + 5f, rad, Pal.BLACK, 0.2f * a)
                ui.circle(x, y - up, rad, mix(c, Pal.BLACK, 0.25f), a)
                ui.circle(x, y - up - 2f, rad * 0.86f, c, a)
                ui.circle(x, y - up - 2f, rad * 0.38f, mix(c, Pal.BLACK, 0.45f), a)
            }
        }

        val by = ui.h - barH
        ui.rect(-ui.ox, by, ui.w, barH, Pal.PANEL)
        ui.rect(-ui.ox, by, ui.w, 2f, Pal.LINE)
        if (ui.button(24f, by + 14f, 210f, 80f, "من جديد", false, !over)) restart()
        ui.text("اسحب وتدًا إلى ثقب فارغ", 696f, by + 54f, 26f, Pal.MUTED, Al.R, Fonts.MED)
    }

    companion object {
        private val COLORS: List<Color> = listOf("#2fbf55", "#f28c25", "#d846c8", "#22b8d8", "#e8404b", "#f2c11f").map { Pal.hex(it) }
    }
}
