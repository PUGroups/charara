package com.pugroups.charara

import com.pugroups.charara.logic.Trail
import com.pugroups.charara.logic.Kept
import com.pugroups.charara.logic.Keep
import com.pugroups.charara.logic.J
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
 * Boards and screws: tapping a screw lifts it, tapping a free hole puts it there. A board left on one screw swings down until
 * it hangs or leans on a screw or on a board of its colour (the rules say where); a board with no screw falls. The level is lost when no free hole (or no screw) is left while boards remain.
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

    private val trail = Trail()

    init {
        api.title(api.level.name)
        api.enableHint(true)
    }

    private fun restart() {
        game = PlankGame(puzzle)
        fallAt.clear(); angle.clear(); spin.clear(); arcs.clear(); hung.clear(); fly = null; lifted = NONE
        over = false; lost = false; finishAt = -1f; hintId = NONE; trail.clear()
        api.sfx.swap()
    }

    /** Holes that can still be bought. */
    private val closed get() = if (api.placePrice <= 0) 0 else PlankCfg.MORE - (game.spare - cfg.spare)

    private fun lift(j: Int) {
        if (over || !(game.holds(j) || game.moved.containsValue(j))) return
        if (lifted == j) { lifted = NONE; api.sfx.swap(); return }
        lifted = j
        api.sfx.swap()
    }

    private fun drop(hole: Int) {
        val j = lifted
        if (over || j == NONE) return
        val before = puzzle.planks.indices.filter { game.present(it) }
        if (!game.tap(j, hole)) return
        trail.add(game.keep())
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
        findArcs()
        if (fell) api.sfx.chime() else api.sfx.swap()
        if (game.won) { over = true; finishAt = t + 1.2f; api.sfx.win() }
        else if (game.lost) { over = true; lost = true; finishAt = t + 1.6f }
    }

    private fun restAngle(p: Int, from: Int) = Math.toRadians(puzzle.builtAngle(p, from).toDouble()).toFloat()

    /** Where each loose board may swing: the direction it comes to rest in, and how far it can go to either side before it hits something. */
    private class Arc(val rest: Float, val back: Float, val on: Float)
    private val arcs = HashMap<Int, Arc>()

    private fun findArcs() {
        arcs.clear()
        for (p in puzzle.planks.indices) if (game.present(p) && game.pivot(p) >= 0) {
            fun rad(d: Int) = Math.toRadians(d.toDouble()).toFloat()
            arcs[p] = Arc(rad(game.angle[p]), rad(game.sweep(p, -1)), rad(game.sweep(p, 1)))
        }
    }

    /** Damped pendulums. A board bounces a little off what is in its way and comes to rest where the rules put it. */
    private fun swing(dt: Float) {
        var left = minOf(dt, 0.05f)
        while (left > 0f) {
            val step = minOf(left, 0.008f)
            left -= step
            for (p in angle.keys.toList()) {
                val arc = arcs[p] ?: continue
                if (!game.present(p)) continue
                var off = angle[p]!! - arc.rest
                while (off > PI) off -= (2 * PI).toFloat()
                while (off < -PI) off += (2 * PI).toFloat()
                // gravity, a little stronger on short boards
                val pull = 34f / puzzle.length(p).toFloat().coerceIn(1f, 3f)
                var w = (spin[p]!! - pull * sin(arc.rest + off - DOWN) * step) * (1f - 1.7f * step)
                off += w * step
                if (off > arc.on) { off = maxOf(arc.on, off - 6f * step); if (w > 0f) { if (w > 1.2f) api.sfx.tick(); w *= -0.32f } }
                if (off < -arc.back) { off = minOf(-arc.back, off + 6f * step); if (w < 0f) { if (w < -1.2f) api.sfx.tick(); w *= -0.32f } }
                spin[p] = w
                angle[p] = arc.rest + off
            }
        }
    }

    override fun keep(lost: Boolean): Kept = from(trail, lost, hints, game::good)
    override fun resume(j: J) {
        game.resume(j)
        findArcs()
        // the loose boards hang where they had come to rest
        for (p in arcs.keys) { hung[p] = game.pivot(p); angle[p] = arcs[p]!!.rest; spin[p] = 0f }
        hints = j["hn"].int
        trail.add(game.keep())
    }

    override fun hint(): Boolean {
        if (over) return false
        val path = game.solve()
        if (path == null || path.isEmpty()) { api.toast("انسدّ الطريق. افتح ثقبًا أو ابدأ من جديد."); return false }
        hintId = path[0].first; hintHole = path[0].second; hintAt = t; hints++
        api.sfx.chime()
        return true
    }

    override fun demo(stage: Int) {
        if (stage == 2) {
            // puts screws away without thinking until no hole is left
            var guard = 0
            while (!over && guard++ < 60) { val h = game.freeHoles().firstOrNull() ?: return; lift(puzzle.joints.firstOrNull { game.holds(it) } ?: return); drop(h) }
        } else if (stage == 0) hint()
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
            if (lost) api.ranOut(game.rescue(closed), "ثقب", "ثقبان", "امتلأت الثقوب ولم تسقط كل الألواح.") { game.spare++; over = false; lost = false }
            else { val help = hints + game.spare - cfg.spare; api.win(if (help == 0) 3 else if (help == 1) 2 else 1, "سقطت كل الألواح.") }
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
        fun px(spot: Int) = if (spot < 0) Ui.DW / 2f + ((-spot - 1) - (game.spare + closed - 1) / 2f) * 110f else x0 + (spot % cfg.w) * cs
        fun py(spot: Int) = if (spot < 0) spareY else y0 + (spot / cfg.w) * cs
        val half = cs * 0.2f
        val screwR = cs * 0.165f

        val holes = (1..game.spare).map { -it } + puzzle.joints
        if (ui.ptr.tap && !over && ui.enabled && fly == null) {
            val hit = holes.map { it to hypot(ui.ptr.tapX - px(it), ui.ptr.tapY - py(it)) }
                .filter { it.second < (if (it.first < 0) 54f else cs * 0.45f) }.minByOrNull { it.second }?.first
            if (hit != null) { if ((hit >= 0 && game.holds(hit)) || game.moved.containsValue(hit)) lift(hit) else drop(hit) }
        }
        if (hintId != NONE && t - hintAt > 4f) hintId = NONE

        for (k in game.spare + 1..game.spare + closed) {
            closedPlace(ui, px(-k), spareY, 84f, 84f, 42f, api.placePrice, Pal.hex("#b98a4e"))
            if (!over && fly == null && ui.tapped(px(-k) - 54f, spareY - 48f, 108f, 96f)) api.offerPlace("ثقب") { game.spare++ }
        }
        val open = game.freeHoles()
        for (h in holes) {
            hole(ui, px(h), py(h), if (h < 0) screwR else screwR * 0.8f)
            val wanted = hintId != NONE && h == hintHole
            if (h in open && (lifted != NONE || wanted))
                ui.circle(px(h), py(h), screwR * 0.5f, if (wanted) Pal.GOLD else Pal.hex("#44b86a"), 0.6f + 0.3f * sin(t * 8f))
        }

        // boards from the lowest up
        for ((i, p) in puzzle.planks.withIndex().sortedBy { it.value.layer }) {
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
            plank(ui, x1, y1, x2, y2, half, WOODS[p.layer % WOODS.size], 1f - f)
            // its two screw holes: through an empty one the board behind is seen
            for ((x, y) in listOf(x1 to y1, x2 to y2)) {
                ui.circle(x, y, screwR * 0.8f, Pal.hex("#5b3a1a"), 1f - f)
                ui.circle(x, y + 1.5f, screwR * 0.66f, Pal.hex("#e3bd80"), 1f - f)
            }
        }
        val f = fly
        for (j in puzzle.joints) {
            if (!game.screwed(j) || j == lifted) continue
            if (j == hintId) ui.circle(px(j), py(j), screwR * 1.6f, Pal.GOLD, 0.75f + 0.25f * sin(t * 8f))
            screw(ui, px(j), py(j), screwR, 1f)
        }
        for (spot in game.moved.values) {
            if (spot == lifted || (f != null && spot == f.to)) continue
            if (spot == hintId) ui.circle(px(spot), py(spot), screwR * 1.6f, Pal.GOLD, 0.75f + 0.25f * sin(t * 8f))
            screw(ui, px(spot), py(spot), screwR, 1f)
        }
        if (lifted != NONE) {
            // unscrewed and held above its hole
            val x = px(lifted); val y = py(lifted)
            ui.line(x, y - screwR * 1.3f, x, y, screwR * 0.6f, Pal.hex("#7a5326"))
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
        if (ui.button(24f, by + 14f, 210f, 80f, "من جديد", false, !over, icon = "restart")) restart()
        ui.text(if (lifted != NONE) "اختر ثقبًا فارغًا" else "المس برغيًا لترفعه", 696f, by + 54f, 26f, Pal.MUTED, Al.R, Fonts.MED)
    }

    private fun hole(ui: Ui, x: Float, y: Float, r: Float) {
        ui.circle(x, y, r * 0.85f, Pal.hex("#8a5a2b"))
        ui.circle(x, y + 2f, r * 0.65f, Pal.hex("#fff4df"))
    }

    /** A wooden board with square ends that reach a little past its two holes, with a dark edge, a shadow and grain. */
    private fun plank(ui: Ui, x1: Float, y1: Float, x2: Float, y2: Float, half: Float, c: Color, a: Float) {
        val len = hypot(x2 - x1, y2 - y1)
        val dx = (x2 - x1) / len; val dy = (y2 - y1) / len
        fun bar(oy: Float, past: Float, w: Float, col: Color, alpha: Float) =
            ui.line(x1 - dx * past, y1 + oy - dy * past, x2 + dx * past, y2 + oy + dy * past, w, col, alpha)
        bar(7f, half, half * 2f, Pal.BLACK, 0.2f * a)
        bar(0f, half, half * 2f - 5f, mix(c, Pal.BLACK, 0.55f), a)
        bar(0f, half - 2.5f, half * 2f, mix(c, Pal.BLACK, 0.55f), a)
        bar(0f, half - 4f, half * 2f - 6f, c, a)
        val nx = -dy; val ny = dx
        // a light upper edge and wavy grain
        val lit = if (ny < 0f) 1f else -1f
        ui.line(x1 - dx * (half - 6f) + nx * lit * half * 0.72f, y1 - dy * (half - 6f) + ny * lit * half * 0.72f,
            x2 + dx * (half - 6f) + nx * lit * half * 0.72f, y2 + dy * (half - 6f) + ny * lit * half * 0.72f, 3f, mix(c, Pal.WHITE, 0.35f), 0.7f * a)
        val dark = mix(c, Pal.BLACK, 0.28f)
        val total = len + 2f * (half - 8f)
        val steps = (total / 22f).toInt().coerceAtLeast(3)
        for ((g, o) in floatArrayOf(-0.42f, 0f, 0.42f).withIndex()) for (k in 0 until steps) {
            fun wave(q: Int) = half * (o + 0.1f * sin(q * 0.9f + g * 2.1f))
            val u = k * total / steps - (half - 8f); val v = (k + 1) * total / steps - (half - 8f)
            ui.line(x1 + dx * u + nx * wave(k), y1 + dy * u + ny * wave(k), x1 + dx * v + nx * wave(k + 1), y1 + dy * v + ny * wave(k + 1), 2f, dark, 0.65f * a)
        }
    }

    private fun screw(ui: Ui, x: Float, y: Float, r: Float, a: Float) {
        ui.circle(x + 2f, y + 4f, r, Pal.BLACK, 0.25f * a)
        ui.circle(x, y, r, Pal.hex("#6b4a1f"), a)
        ui.circle(x, y - 1f, r * 0.84f, Pal.hex("#d8b066"), a)
        ui.circle(x - r * 0.25f, y - r * 0.3f, r * 0.3f, Pal.WHITE, 0.6f * a)
        val s = r * 0.45f
        ui.line(x - s, y - s - 1f, x + s, y + s - 1f, r * 0.22f, Pal.hex("#5b3a14"), a)
        ui.line(x - s, y + s - 1f, x + s, y - s - 1f, r * 0.22f, Pal.hex("#5b3a14"), a)
    }

    companion object {
        /** No screw: the spare holes are -1, -2, ... */
        private const val NONE = Int.MIN_VALUE
        private const val DOWN = (PI / 2).toFloat()
        private val WOODS = listOf("#4a86b8", "#a0522a", "#4fae26", "#c9466a").map { Pal.hex(it) }
    }
}
