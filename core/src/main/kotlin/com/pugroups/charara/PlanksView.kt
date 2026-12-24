package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.pugroups.charara.logic.PlankCfg
import com.pugroups.charara.logic.PlankGame
import com.pugroups.charara.logic.PlankGen
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Boards and screws: tapping a screw moves it to a free hole. A screw under a higher board cannot be reached, and a board
 * with no screw left falls. The level is lost when no free hole is left while boards still hang.
 */
class PlanksView(private val api: GameApi, private val cfg: PlankCfg) : GameView() {
    private val puzzle = PlankGen.make(cfg)
    private var game = PlankGame(puzzle)
    private var t = 0f
    private var hints = 0
    private var finishAt = -1f
    private var over = false
    private var lost = false
    private var hintId = -1
    private var hintAt = -10f
    private var bumpId = -1
    private var bumpAt = -10f

    /** Where each taken screw sits: a spare hole (-1, -2, ...) or an emptied grid point. */
    private val parked = ArrayList<Int>()
    private class Fly(val from: Int, val to: Int, var t: Float = 0f)
    private var fly: Fly? = null
    private val fallAt = HashMap<Int, Float>()

    init {
        api.title(api.level.name)
        api.enableHint(true)
    }

    private fun restart() {
        game = PlankGame(puzzle)
        parked.clear(); fallAt.clear(); fly = null
        over = false; lost = false; finishAt = -1f; hintId = -1
        api.sfx.swap()
    }

    private fun tapScrew(j: Int) {
        if (over || j < 0 || !game.holds(j)) return
        val before = puzzle.planks.indices.filter { game.present(it) }
        if (!game.tap(j)) {
            bumpId = j; bumpAt = t
            api.sfx.jam()
            api.toast(if (game.free <= 0) "لا يوجد ثقب فارغ." else "هذا البرغي تحت لوح، فكّ ما فوقه أولاً.", 1.8f)
            return
        }
        hintId = -1
        for (p in before) if (!game.present(p)) fallAt[p] = t
        // a spare hole first, else an emptied point that no board lies over
        var spot = (1..cfg.spare).map { -it }.firstOrNull { it !in parked }
        if (spot == null) spot = game.pulled.firstOrNull { !game.covered(it) && it !in parked }
        val to = spot ?: j
        parked.add(to)
        fly = Fly(j, to)
        api.sfx.swap()
        if (fallAt.values.any { it == t }) api.sfx.chime()
        if (game.won) { over = true; finishAt = t + 1.2f; api.sfx.win() }
        else if (game.lost) { over = true; lost = true; finishAt = t + 1.2f }
    }

    override fun hint(): Boolean {
        if (over) return false
        val path = game.solve()
        if (path == null || path.isEmpty()) { api.toast("انسدّ الطريق، ابدأ من جديد."); return false }
        hintId = path[0]; hintAt = t; hints++
        api.sfx.chime()
        return true
    }

    override fun demo(stage: Int) {
        if (stage == 0) hint()
        else for (j in puzzle.solution.take(puzzle.solution.size / 2)) tapScrew(j)
    }

    override fun draw(ui: Ui, dt: Float, top: Float) {
        t += dt
        fly?.let { it.t += dt / 0.28f; if (it.t >= 1f) fly = null }
        if (finishAt in 0f..t) {
            finishAt = -1f
            if (lost) api.lose("امتلأت الثقوب ولم تسقط كل الألواح.")
            else api.win(if (hints == 0) 3 else if (hints == 1) 2 else 1, "سقطت كل الألواح.")
        }
        api.pill("الألواح " + game.left)

        val barH = 108f
        val spareY = top + 70f
        val boardTop = top + 140f
        val boardH = ui.h - barH - 16f - boardTop
        ui.rrect(30f, top + 18f, 660f, 104f, 26f, Pal.hex("#8a5a2b"))
        ui.rrect(36f, top + 24f, 648f, 92f, 22f, Pal.hex("#e3b877"))
        ui.rrect(30f, boardTop, 660f, boardH + 6f, 30f, Pal.hex("#8a5a2b"))
        ui.rrect(36f, boardTop + 5f, 648f, boardH - 6f, 26f, Pal.hex("#eac68a"))

        val cs = minOf(600f / cfg.w, (boardH - 20f) / cfg.h)
        val x0 = (Ui.DW - cs * cfg.w) / 2f + cs / 2f
        val y0 = boardTop + (boardH - cs * cfg.h) / 2f + cs / 2f
        fun px(spot: Int) = if (spot < 0) Ui.DW / 2f + ((-spot - 1) - (cfg.spare - 1) / 2f) * 110f else x0 + (spot % cfg.w) * cs
        fun py(spot: Int) = if (spot < 0) spareY else y0 + (spot / cfg.w) * cs
        val half = cs * 0.2f
        val screwR = cs * 0.2f

        if (ui.ptr.tap && !over && ui.enabled && fly == null) {
            val hit = puzzle.joints.firstOrNull { game.holds(it) && hypot(ui.ptr.tapX - px(it), ui.ptr.tapY - py(it)) < cs * 0.45f }
            if (hit != null) tapScrew(hit)
        }
        if (hintId >= 0 && t - hintAt > 4f) hintId = -1

        for (i in 1..cfg.spare) hole(ui, px(-i), spareY, screwR)
        for (j in puzzle.joints) hole(ui, px(j), py(j), screwR * 0.8f)

        // boards from the lowest up, each with the screw heads that hold it drawn after the pile
        for ((i, p) in puzzle.planks.withIndex()) {
            val fall = fallAt[i]
            val f = if (fall != null) ((t - fall) / 0.7f).coerceIn(0f, 1f) else 0f
            if (!game.present(i) && (fall == null || f >= 1f)) continue
            val dy = f * f * 500f
            plank(ui, px(p.a), py(p.a) + dy, px(p.b), py(p.b) + dy, half, WOODS[i % WOODS.size], 1f - f)
            // its screw holes show through at the ends
            for (e in intArrayOf(p.a, p.b)) ui.circle(px(e), py(e) + dy, screwR * 0.62f, Pal.hex("#5a3413"), 0.55f * (1f - f))
        }
        for (j in puzzle.joints) {
            if (!game.holds(j)) continue
            val k = if (j == bumpId && t - bumpAt < 0.4f) sin((t - bumpAt) * 45f) * 6f * (1f - (t - bumpAt) / 0.4f) else 0f
            if (j == hintId) ui.circle(px(j), py(j), screwR * 1.6f, Pal.GOLD, 0.75f + 0.25f * sin(t * 8f))
            // a screw under a board shows faintly through it
            screw(ui, px(j) + k, py(j), screwR, if (game.reachable(j)) 1f else 0.38f)
        }
        val f = fly
        for (spot in parked) if (f == null || spot != f.to) screw(ui, px(spot), py(spot), screwR, 1f)
        if (f != null) {
            val u = Ease.inOutCubic(f.t.coerceIn(0f, 1f))
            val lift = sin(u * 3.14f)
            screw(ui, px(f.from) + (px(f.to) - px(f.from)) * u, py(f.from) + (py(f.to) - py(f.from)) * u - lift * 40f, screwR * (1f + 0.35f * lift), 1f)
        }

        val by = ui.h - barH
        ui.rect(-ui.ox, by, ui.w, barH, Pal.PANEL)
        ui.rect(-ui.ox, by, ui.w, 2f, Pal.LINE)
        if (ui.button(24f, by + 14f, 210f, 80f, "من جديد", false, !over)) restart()
        ui.text("المس برغيًا لتنقله إلى ثقب فارغ", 696f, by + 54f, 26f, Pal.MUTED, Al.R, Fonts.MED)
    }

    private fun hole(ui: Ui, x: Float, y: Float, r: Float) {
        ui.circle(x, y, r * 0.85f, Pal.hex("#8a5a2b"))
        ui.circle(x, y + 2f, r * 0.65f, Pal.hex("#fff4df"))
    }

    /** A wooden board between two points, rounded past them, with a darker edge and two lines of grain. */
    private fun plank(ui: Ui, x1: Float, y1: Float, x2: Float, y2: Float, half: Float, c: Color, a: Float) {
        fun bar(dy: Float, w: Float, col: Color, alpha: Float) {
            ui.line(x1, y1 + dy, x2, y2 + dy, w, col, alpha)
            if (a >= 0.99f && alpha >= 0.99f) { ui.circle(x1, y1 + dy, w / 2f, col); ui.circle(x2, y2 + dy, w / 2f, col) }
        }
        bar(8f, half * 2f, mix(c, Pal.BLACK, 0.6f), if (a >= 0.99f) 1f else 0.3f * a)
        bar(0f, half * 2f, mix(c, Pal.BLACK, 0.3f), a)
        bar(-1f, half * 2f - 8f, c, a)
        val len = hypot(x2 - x1, y2 - y1)
        val nx = -(y2 - y1) / len
        val ny = (x2 - x1) / len
        for ((o, w) in listOf(-0.45f to 3f, 0.3f to 2f))
            ui.line(x1 + nx * half * o, y1 + ny * half * o, x2 + nx * half * o, y2 + ny * half * o, w, mix(c, Pal.WHITE, 0.35f), 0.7f * a)
    }

    private fun screw(ui: Ui, x: Float, y: Float, r: Float, a: Float) {
        ui.circle(x + 2f, y + 4f, r, Pal.BLACK, 0.25f * a)
        ui.circle(x, y, r, Pal.hex("#6b7280"), a)
        ui.circle(x, y - 1f, r * 0.84f, Pal.hex("#d5dae3"), a)
        ui.circle(x - r * 0.25f, y - r * 0.3f, r * 0.3f, Pal.WHITE, 0.6f * a)
        val s = r * 0.45f
        ui.line(x - s, y - s - 1f, x + s, y + s - 1f, r * 0.22f, Pal.hex("#4b515c"), a)
        ui.line(x - s, y + s - 1f, x + s, y - s - 1f, r * 0.22f, Pal.hex("#4b515c"), a)
    }

    companion object {
        private val WOODS = listOf("#c9823f", "#a95f32", "#dca45a", "#b8743c", "#cf9250", "#9c5a2e").map { Pal.hex(it) }
    }
}
