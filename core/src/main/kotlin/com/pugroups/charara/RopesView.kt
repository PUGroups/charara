package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.pugroups.charara.logic.RopeCfg
import com.pugroups.charara.logic.RopeGame
import com.pugroups.charara.logic.RopeGen
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Tangled ropes: drag a peg (or tap it, then tap a hole) to an empty hole. A rope wound round no other comes free. A
 * rope that lies on top lifts away; one that lies underneath wraps round the other. The moves are counted, and running out of them loses the level.
 */
class RopesView(private val api: GameApi, private val cfg: RopeCfg) : GameView() {
    private val puzzle = RopeGen.make(cfg)
    private var game = RopeGame(puzzle)
    private val limit = maxOf(10, puzzle.solution.size + 5)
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
        val rope = cs * 0.15f
        val ways = Array(cfg.ropes) { way(it, cs) }
        for (r in 0 until cfg.ropes) {
            val a = 1f - faded(r)
            if (a > 0f) for (i in 1 until ways[r].size) strand(ui, ways[r][i - 1], ways[r][i], rope, r, a)
        }
        // where two ropes meet, the one on top is drawn again over the other
        for (a in 0 until cfg.ropes) for (b in a + 1 until cfg.ropes) {
            val n = game.turns(a, b)
            if (n == 0) continue
            val meet = meetings(ways[a], ways[b])
            for ((k, m) in meet.withIndex()) {
                val side = if (meet.size < 2 || k < meet.size / 2) 0 else 1
                val top = if (meet.size == n && n % 2 == 1 && k == 1) a + b - game.topAt(a, b, 0) else game.topAt(a, b, side)
                val d = if (top == a) m.da else m.db
                val e = rope * 1.1f
                strand(ui, floatArrayOf(m.x - d[0] * e, m.y - d[1] * e), floatArrayOf(m.x + d[0] * e, m.y + d[1] * e), rope, top, 1f)
            }
        }
        for (r in 0 until cfg.ropes) {
            val fade = faded(r)
            if (fade >= 1f) continue
            val a = 1f - fade
            val c = COLORS[r % COLORS.size]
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

    private fun faded(r: Int) = if (!game.gone[r]) 0f else freedAt[r]?.let { ((t - it) / 0.7f).coerceIn(0f, 1f) } ?: 1f

    private fun strand(ui: Ui, p: FloatArray, q: FloatArray, w: Float, r: Int, a: Float) {
        val c = COLORS[r % COLORS.size]
        ui.line(p[0], p[1] + 7f, q[0], q[1] + 7f, w, Pal.BLACK, 0.14f * a)
        ui.line(p[0], p[1], q[0], q[1], w, mix(c, Pal.BLACK, 0.3f), a)
        // the bends, drawn solid only
        if (a >= 0.99f) ui.circle(q[0], q[1], w / 2f, mix(c, Pal.BLACK, 0.3f))
        ui.line(p[0], p[1] - 1f, q[0], q[1] - 1f, w * 0.68f, c, a)
        if (a >= 0.99f) ui.circle(q[0], q[1] - 1f, w * 0.34f, c)
        ui.line(p[0], p[1] - w * 0.2f, q[0], q[1] - w * 0.2f, w * 0.16f, mix(c, Pal.WHITE, 0.55f), 0.8f * a)
    }

    /** The points rope r runs through: its pegs, and the bends where it is hooked round another. */
    private fun way(r: Int, cs: Float): List<FloatArray> {
        val p = at[2 * r]; val q = at[2 * r + 1]
        val dx = q[0] - p[0]; val dy = q[1] - p[1]
        val bends = ArrayList<List<FloatArray>>()
        for (o in 0 until cfg.ropes) {
            val n = game.turns(r, o)
            if (n < 2) continue
            val a = minOf(r, o); val b = maxOf(r, o)
            val swap = game.crossed(a, b)
            val a0 = at[2 * a]; val a1 = at[2 * a + 1]
            val b0 = at[if (swap) 2 * b + 1 else 2 * b]; val b1 = at[if (swap) 2 * b else 2 * b + 1]
            val mx = (a0[0] + a1[0] + b0[0] + b1[0]) / 4f; val my = (a0[1] + a1[1] + b0[1] + b1[1]) / 4f
            var ux = a1[0] + b1[0] - a0[0] - b0[0]; var uy = a1[1] + b1[1] - a0[1] - b0[1]
            val l = hypot(ux, uy)
            if (l < 1f) { ux = 0f; uy = 1f } else { ux /= l; uy /= l }
            // beside side 0 rope a is on this side of the twist; it crosses over at every turn
            val beside = (a0[0] - b0[0]) * -uy + (a0[1] - b0[1]) * ux
            val first = (if (beside >= 0f) -1f else 1f) * (if (r == a) 1f else -1f)
            val step = cs * 0.34f
            bends.add((0 until n - 1).map { k ->
                val along = (k - (n - 2) / 2f) * step
                val out = first * (if (k % 2 == 0) 1f else -1f) * cs * 0.13f
                floatArrayOf(mx + ux * along - uy * out, my + uy * along + ux * out)
            }.let { if (r == b && swap) it.reversed() else it })
        }
        bends.sortBy { (it[0][0] - p[0]) * dx + (it[0][1] - p[1]) * dy }
        return listOf(p) + bends.flatten() + listOf(q)
    }

    private class Meet(val x: Float, val y: Float, val da: FloatArray, val db: FloatArray)

    /** Where two ways cross, in order along the first. */
    private fun meetings(a: List<FloatArray>, b: List<FloatArray>): List<Meet> {
        val out = ArrayList<Pair<Float, Meet>>()
        for (i in 1 until a.size) for (j in 1 until b.size) {
            val rx = a[i][0] - a[i - 1][0]; val ry = a[i][1] - a[i - 1][1]
            val sx = b[j][0] - b[j - 1][0]; val sy = b[j][1] - b[j - 1][1]
            val det = rx * sy - ry * sx
            if (kotlin.math.abs(det) < 1e-3f) continue
            val qx = b[j - 1][0] - a[i - 1][0]; val qy = b[j - 1][1] - a[i - 1][1]
            val u = (qx * sy - qy * sx) / det
            val v = (qx * ry - qy * rx) / det
            if (u < 0f || u > 1f || v < 0f || v > 1f) continue
            val lr = hypot(rx, ry); val ls = hypot(sx, sy)
            out.add(i + u to Meet(a[i - 1][0] + rx * u, a[i - 1][1] + ry * u, floatArrayOf(rx / lr, ry / lr), floatArrayOf(sx / ls, sy / ls)))
        }
        return out.sortedBy { it.first }.map { it.second }
    }

    companion object {
        private val COLORS: List<Color> = listOf("#2fbf55", "#f28c25", "#d846c8", "#22b8d8", "#e8404b", "#f2c11f").map { Pal.hex(it) }
    }
}
