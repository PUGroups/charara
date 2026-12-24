package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.pugroups.charara.logic.PlankCfg
import com.pugroups.charara.logic.PlankGame
import com.pugroups.charara.logic.PlankGen
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Boards and screws: tapping a screw lifts it, tapping a free hole puts it there. A board left on one screw swings down and
 * hangs; a board with no screw falls. The level is lost when no free hole (or no screw) is left while boards remain.
 */
class PlanksView(private val api: GameApi, private val cfg: PlankCfg) : GameView() {
    private val puzzle = PlankGen.make(cfg)
    private var game = PlankGame(puzzle)
    private var t = 0f
    private var hints = 0
    private var finishAt = -1f
    private var over = false
    private var lost = false
    private var hintId = NONE
    private var hintHole = 0
    private var hintAt = -10f
    private var bumpId = NONE
    private var bumpAt = -10f

    /** The screw that is lifted and waits for a hole (NONE: none). */
    private var lifted = NONE
    private class Fly(val from: Int, val to: Int, var t: Float = 0f)
    private var fly: Fly? = null
    private val fallAt = HashMap<Int, Float>()
    /** Angle of a board about its screw, for those that swing: now, and its speed. */
    private val angle = HashMap<Int, Float>()
    private val spin = HashMap<Int, Float>()
    /** The screw a board last hung from (where it falls from). */
    private val hung = HashMap<Int, Int>()

    init {
        api.title(api.level.name)
        api.enableHint(true)
    }

    private fun restart() {
        game = PlankGame(puzzle)
        fallAt.clear(); angle.clear(); spin.clear(); hung.clear(); fly = null; lifted = NONE
        over = false; lost = false; finishAt = -1f; hintId = NONE
        api.sfx.swap()
    }

    private fun lift(j: Int) {
        if (over || !(game.holds(j) || game.moved.containsValue(j))) return
        if (lifted == j) { lifted = NONE; api.sfx.swap(); return }
        if (!(if (game.holds(j)) game.reachable(j) else game.parked(j))) {
            bumpId = j; bumpAt = t
            api.sfx.jam()
            api.toast("هذا البرغي تحت لوح، فكّ ما فوقه أولاً.", 1.8f)
            return
        }
        lifted = j
        api.sfx.swap()
    }

    private fun drop(hole: Int) {
        val j = lifted
        if (over || j == NONE) return
        val before = puzzle.planks.indices.filter { game.present(it) }
        if (!game.tap(j, hole)) return
        lifted = NONE; hintId = NONE
        fly = Fly(j, hole)
        var fell = false
        for (p in before) {
            if (!game.present(p)) { fallAt[p] = t; fell = true }
            else if (game.pivot(p) >= 0 && p !in angle) {
                // starts where it was screwed, then swings
                hung[p] = game.pivot(p)
                angle[p] = restAngle(p, game.pivot(p))
                spin[p] = 0f
            }
        }
        if (fell) api.sfx.chime() else api.sfx.swap()
        if (game.won) { over = true; finishAt = t + 1.2f; api.sfx.win() }
        else if (game.lost) { over = true; lost = true; finishAt = t + 1.6f }
    }

    /** The direction from screw `from` to the other end of board p, as it was built (radians, y down). */
    private fun restAngle(p: Int, from: Int): Float {
        val pl = puzzle.planks[p]
        val to = if (pl.a == from) pl.b else pl.a
        return atan2((to / cfg.w - from / cfg.w).toFloat(), (to % cfg.w - from % cfg.w).toFloat())
    }

    /** A damped pendulum: every swinging board comes to rest pointing down. */
    private fun swing(dt: Float) {
        val step = minOf(dt, 0.033f)
        for (p in angle.keys.toList()) {
            if (!game.present(p)) continue
            var off = angle[p]!! - DOWN
            while (off > PI) off -= (2 * PI).toFloat()
            while (off < -PI) off += (2 * PI).toFloat()
            val w = (spin[p]!! - 30f * sin(off) * step) * (1f - 2.2f * step)
            spin[p] = w
            angle[p] = DOWN + off + w * step
        }
    }

    override fun hint(): Boolean {
        if (over) return false
        val path = game.solve()
        if (path == null || path.isEmpty()) { api.toast("انسدّ الطريق، ابدأ من جديد."); return false }
        hintId = path[0].first; hintHole = path[0].second; hintAt = t; hints++
        api.sfx.chime()
        return true
    }

    override fun demo(stage: Int) {
        if (stage == 0) hint()
        else {
            for ((j, h) in puzzle.solution.take(puzzle.solution.size / 2)) { lift(j); drop(h) }
            puzzle.solution.getOrNull(puzzle.solution.size / 2)?.let { lift(it.first) }
        }
    }

    override fun draw(ui: Ui, dt: Float, top: Float) {
        t += dt
        fly?.let { it.t += dt / 0.28f; if (it.t >= 1f) fly = null }
        swing(dt)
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

        val holes = (1..cfg.spare).map { -it } + puzzle.joints
        if (ui.ptr.tap && !over && ui.enabled && fly == null) {
            val hit = holes.map { it to hypot(ui.ptr.tapX - px(it), ui.ptr.tapY - py(it)) }
                .filter { it.second < cs * 0.45f }.minByOrNull { it.second }?.first
            if (hit != null) { if ((hit >= 0 && game.holds(hit)) || game.moved.containsValue(hit)) lift(hit) else drop(hit) }
        }
        if (hintId != NONE && t - hintAt > 4f) hintId = NONE

        val open = game.freeHoles()
        for (h in holes) {
            hole(ui, px(h), py(h), if (h < 0) screwR else screwR * 0.8f)
            val wanted = hintId != NONE && h == hintHole
            if (h in open && (lifted != NONE || wanted))
                ui.circle(px(h), py(h), screwR * 0.5f, if (wanted) Pal.GOLD else Pal.hex("#44b86a"), 0.6f + 0.3f * sin(t * 8f))
        }

        // boards from the lowest up
        for ((i, p) in puzzle.planks.withIndex()) {
            val fall = fallAt[i]
            val f = if (fall != null) ((t - fall) / 0.8f).coerceIn(0f, 1f) else 0f
            if (!game.present(i) && (fall == null || f >= 1f)) continue
            var x1 = px(p.a); var y1 = py(p.a); var x2 = px(p.b); var y2 = py(p.b)
            val ang = angle[i]
            if (ang != null) {
                val o = hung[i]!!
                val len = puzzle.length(i).toFloat() * cs
                x1 = px(o); y1 = py(o)
                x2 = x1 + cos(ang) * len; y2 = y1 + sin(ang) * len
            }
            if (fall != null) {
                // tumbles as it drops
                val mx = (x1 + x2) / 2f; val my = (y1 + y2) / 2f + f * f * 620f
                val half0 = hypot(x2 - x1, y2 - y1) / 2f
                val turn = atan2(y2 - y1, x2 - x1) + f * 1.6f
                x1 = mx - cos(turn) * half0; y1 = my - sin(turn) * half0
                x2 = mx + cos(turn) * half0; y2 = my + sin(turn) * half0
            }
            plank(ui, x1, y1, x2, y2, half, WOODS[i % WOODS.size], 1f - f)
            // its two screw holes
            for ((x, y) in listOf(x1 to y1, x2 to y2)) ui.circle(x, y, screwR * 0.6f, Pal.hex("#3a220e"), 0.55f * (1f - f))
        }
        val f = fly
        for (j in puzzle.joints) {
            if (!game.screwed(j) || j == lifted) continue
            val k = if (j == bumpId && t - bumpAt < 0.4f) sin((t - bumpAt) * 45f) * 6f * (1f - (t - bumpAt) / 0.4f) else 0f
            if (j == hintId) ui.circle(px(j), py(j), screwR * 1.6f, Pal.GOLD, 0.75f + 0.25f * sin(t * 8f))
            // a screw under a board shows faintly through it
            screw(ui, px(j) + k, py(j), screwR, if (game.reachable(j) || !game.holds(j)) 1f else 0.38f)
        }
        for (spot in game.moved.values) {
            if (spot == lifted || (f != null && spot == f.to)) continue
            if (spot == hintId) ui.circle(px(spot), py(spot), screwR * 1.6f, Pal.GOLD, 0.75f + 0.25f * sin(t * 8f))
            screw(ui, px(spot), py(spot), screwR, if (spot < 0 || !game.covered(spot)) 1f else 0.38f)
        }
        if (lifted != NONE) {
            // unscrewed and held above its hole
            val x = px(lifted); val y = py(lifted)
            ui.line(x, y - screwR * 1.3f, x, y, screwR * 0.6f, Pal.hex("#8b929e"))
            screw(ui, x, y - screwR * 1.5f, screwR * 1.15f, 1f)
        }
        if (f != null) {
            val u = Ease.inOutCubic(f.t.coerceIn(0f, 1f))
            val lift = sin(u * 3.14f)
            screw(ui, px(f.from) + (px(f.to) - px(f.from)) * u, py(f.from) + (py(f.to) - py(f.from)) * u - lift * 40f, screwR * (1f + 0.35f * lift), 1f)
        }

        val by = ui.h - barH
        ui.rect(-ui.ox, by, ui.w, barH, Pal.PANEL)
        ui.rect(-ui.ox, by, ui.w, 2f, Pal.LINE)
        if (ui.button(24f, by + 14f, 210f, 80f, "من جديد", false, !over)) restart()
        ui.text(if (lifted != NONE) "اختر ثقبًا فارغًا" else "المس برغيًا لترفعه", 696f, by + 54f, 26f, Pal.MUTED, Al.R, Fonts.MED)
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
        /** No screw: the spare holes are -1, -2, ... */
        private const val NONE = Int.MIN_VALUE
        private const val DOWN = (PI / 2).toFloat()
        private val WOODS = listOf("#4a86b8", "#a65a2a", "#3fa62a", "#c9466a", "#d99a2b", "#7a5ab5").map { Pal.hex(it) }
    }
}
