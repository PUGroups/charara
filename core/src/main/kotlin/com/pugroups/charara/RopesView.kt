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
        hooks.clear(); sag.fill(0f); sagV.fill(0f)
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

        for (h in 0 until game.holes) ui.circle(hx(h), hy(h), cs * 0.34f, Pal.hex("#d9bb9e"))
        hint?.let { ui.circle(hx(it.second), hy(it.second), cs * 0.3f, Pal.hex("#44b86a"), 0.6f + 0.3f * sin(t * 8f)) }

        for (i in at.indices) {
            var tx = hx(game.pegs[i]); var ty = hy(game.pegs[i])
            if (i == held && dragging) { tx = p.x; ty = p.y }
            if (at[i][0] < 0f) { at[i][0] = tx; at[i][1] = ty }
            val k = if (i == held && dragging) 1f else minOf(1f, dt * 16f)
            val mx = (tx - at[i][0]) * k; val my = (ty - at[i][1]) * k
            at[i][0] += mx; at[i][1] += my
            // a moved rope trails behind and then springs straight
            val o = at[i xor 1]
            val lx = at[i][0] - o[0]; val ly = at[i][1] - o[1]
            val l = hypot(lx, ly)
            if (l > 1f) {
                val side = if (sag[i / 2] < 0f) -1f else 1f
                sag[i / 2] += (-(mx * -ly + my * lx) / l * 0.45f + side * maxOf(0f, -(mx * lx + my * ly) / l) * 0.35f)
            }
        }
        for (r in sag.indices) {
            sagV[r] = (sagV[r] - sag[r] * 260f * minOf(dt, 0.02f)) * (1f - 11f * minOf(dt, 0.02f))
            sag[r] = (sag[r] + sagV[r] * minOf(dt, 0.02f)).coerceIn(-cs * 0.4f, cs * 0.4f)
        }

        for (r in 0 until cfg.ropes) {
            val fade = faded(r)
            if (fade >= 1f) continue
            val a = 1f - fade
            val c = COLORS[r % COLORS.size]
            for (e in 0 until 2) {
                val i = 2 * r + e
                val x = at[i][0]; val y = at[i][1] - fade * 60f
                val rad = cs * (if (i == held) 0.32f else 0.28f)
                if (hint?.first == i) ui.circle(x, y, rad * 1.5f, Pal.GOLD, 0.6f + 0.3f * sin(t * 8f))
                ui.circle(x + 2f, y + (if (i == held) 14f else 6f), rad, Pal.BLACK, 0.2f * a)
                ui.circle(x, y + 3f, rad, mix(c, Pal.BLACK, 0.4f), a)
                ui.circle(x, y - 1f, rad, mix(c, Pal.WHITE, 0.12f), a)
                ui.circle(x, y - 1f, rad * 0.72f, mix(c, Pal.WHITE, 0.28f), a)
                ui.circle(x, y - 1f, rad * 0.46f, mix(c, Pal.BLACK, 0.55f), a)
            }
        }

        // while a peg is dragged the ropes already lie the way they would if it were let go here
        val now = if (dragging && held >= 0) holeAt(p.x, p.y).let { if (it >= 0 && it != game.pegs[held] && game.empty(it)) shown(held, it) else game } else game
        pull(now, cs, dt)
        val rope = cs * 0.17f
        val ways = Array(cfg.ropes) { way(now, it, rope) }
        for (r in 0 until cfg.ropes) {
            val w = rope * (1f - faded(r))
            if (w > 1f) strand(ui, ways[r], 0f, ways[r].length, w, r)
        }
        // where two ropes meet, the one on top is drawn again over the other
        for (a in 0 until cfg.ropes) for (b in a + 1 until cfg.ropes) {
            val n = now.turns(a, b)
            if (n == 0) continue
            val meet = meetings(ways[a], ways[b])
            for ((k, m) in meet.withIndex()) {
                val top = if (meet.size == n || meet.size == 1) (if (k % 2 == 0) now.topAt(a, b, 0) else a + b - now.topAt(a, b, 0))
                    else now.topAt(a, b, if (k < meet.size / 2) 0 else 1)
                val u = if (top == a) m.a else m.b
                // as far as the other rope is wide here, but never as far as the next crossing
                var far = rope * (0.75f / maxOf(0.4f, m.sine) + 0.25f)
                for ((q, o) in meet.withIndex()) if (q != k) far = minOf(far, kotlin.math.abs((if (top == a) o.a else o.b) - u) * 0.5f)
                strand(ui, ways[top], u - far, u + far, rope, top)
            }
        }

        val by = ui.h - barH
        ui.rect(-ui.ox, by, ui.w, barH, Pal.PANEL)
        ui.rect(-ui.ox, by, ui.w, 2f, Pal.LINE)
        if (ui.button(24f, by + 14f, 210f, 80f, "من جديد", false, !over, icon = "restart")) restart()
        ui.text("اسحب وتدًا إلى ثقب فارغ", 696f, by + 54f, 26f, Pal.MUTED, Al.R, Fonts.MED)
    }

    private fun faded(r: Int) = if (!game.gone[r]) 0f else freedAt[r]?.let { ((t - it) / 0.7f).coerceIn(0f, 1f) } ?: 1f

    // ---------- how the ropes lie ----------

    /** How far each rope is bowed out just now, and how fast that changes. */
    private val sag = FloatArray(cfg.ropes)
    private val sagV = FloatArray(cfg.ropes)
    /** Where the ropes a < b are hooked round each other (key a * ropes + b): x, y. */
    private val hooks = HashMap<Int, FloatArray>()
    private var shownKey = -1
    private var shownGame: RopeGame? = null

    private fun shown(peg: Int, hole: Int): RopeGame {
        val key = (game.moves * 100 + peg) * 100 + hole
        if (key != shownKey || shownGame == null) { shownKey = key; shownGame = game.preview(peg, hole) }
        return shownGame!!
    }

    /** The hooks on rope r in order from its first peg: the other rope and the place. */
    private fun hooksOf(r: Int): List<Pair<Int, FloatArray>> {
        val p = at[2 * r]; val q = at[2 * r + 1]
        return hooks.entries.filter { it.key / cfg.ropes == r || it.key % cfg.ropes == r }
            .map { (if (it.key / cfg.ropes == r) it.key % cfg.ropes else it.key / cfg.ropes) to it.value }
            .sortedBy { (it.second[0] - p[0]) * (q[0] - p[0]) + (it.second[1] - p[1]) * (q[1] - p[1]) }
    }

    /** The two places rope r runs to from its hook with rope o: towards its first and its second peg. */
    private fun beside(r: Int, o: Int): Pair<FloatArray, FloatArray> {
        val list = hooksOf(r)
        val i = list.indexOfFirst { it.first == o }
        return (if (i > 0) list[i - 1].second else at[2 * r]) to (if (i < list.size - 1) list[i + 1].second else at[2 * r + 1])
    }

    /** Tight ropes: a hook is drawn to the place where the four strands that leave it pull equally hard. */
    private fun pull(g: RopeGame, cs: Float, dt: Float) {
        for (a in 0 until cfg.ropes) for (b in a + 1 until cfg.ropes) {
            val k = a * cfg.ropes + b
            if (g.turns(a, b) < 2) hooks.remove(k)
            else if (k !in hooks) hooks[k] = floatArrayOf(
                (at[2 * a][0] + at[2 * a + 1][0] + at[2 * b][0] + at[2 * b + 1][0]) / 4f,
                (at[2 * a][1] + at[2 * a + 1][1] + at[2 * b][1] + at[2 * b + 1][1]) / 4f)
        }
        repeat(6) {
            for ((k, h) in hooks) {
                val a = k / cfg.ropes; val b = k % cfg.ropes
                val (a0, a1) = beside(a, b)
                val (b0, b1) = beside(b, a)
                var sx = 0f; var sy = 0f; var sw = 0f
                for (n in listOf(a0, a1, b0, b1)) {
                    val w = 1f / maxOf(cs * 0.15f, hypot(n[0] - h[0], n[1] - h[1]))
                    sx += n[0] * w; sy += n[1] * w; sw += w
                }
                val e = minOf(1f, dt * 14f)
                h[0] += (sx / sw - h[0]) * e; h[1] += (sy / sw - h[1]) * e
                // off the pegs and off the other hooks, or nothing could be seen
                for (i in at.indices) if (!game.gone[i / 2]) push(h, at[i], cs * 0.5f)
                for ((k2, h2) in hooks) if (k2 != k) push(h, h2, cs * 0.55f)
            }
        }
    }

    private fun push(h: FloatArray, from: FloatArray, least: Float) {
        val dx = h[0] - from[0]; val dy = h[1] - from[1]
        val d = hypot(dx, dy)
        if (d >= least) return
        if (d < 0.5f) { h[0] += least * 0.3f; return }
        val m = (least - d) / d * 0.35f
        h[0] += dx * m; h[1] += dy * m
    }

    /** A rope as a line of many points; `s` is the length up to each. */
    private class Way(val x: FloatArray, val y: FloatArray) {
        val s = FloatArray(x.size)
        init { for (i in 1 until x.size) s[i] = s[i - 1] + hypot(x[i] - x[i - 1], y[i] - y[i - 1]) }
        val length get() = s[s.size - 1]
    }

    private fun way(g: RopeGame, r: Int, rope: Float): Way {
        // the corners: the pegs, and one for every half turn round another rope
        val corners = ArrayList<FloatArray>()
        corners.add(at[2 * r])
        for ((o, h) in hooksOf(r)) corners.addAll(turnsAt(g, r, o, h, rope))
        corners.add(at[2 * r + 1])
        val xs = ArrayList<Float>(); val ys = ArrayList<Float>()
        var px = corners[0][0]; var py = corners[0][1]
        fun leg(x: Float, y: Float) {
            // a straight leg, bowed out a little while the rope swings
            val dx = x - px; val dy = y - py
            val l = hypot(dx, dy)
            val bow = if (l < 1f) 0f else sag[r] * minOf(1f, l / (rope * 12f))
            for (i in 0..12) {
                val u = i / 12f
                val b = bow * 4f * u * (1f - u)
                xs.add(px + dx * u - (if (l < 1f) 0f else dy / l * b)); ys.add(py + dy * u + (if (l < 1f) 0f else dx / l * b))
            }
            px = x; py = y
        }
        for (i in 1 until corners.size - 1) {
            val c = corners[i]; val a = corners[i - 1]; val b = corners[i + 1]
            val la = hypot(a[0] - c[0], a[1] - c[1]); val lb = hypot(b[0] - c[0], b[1] - c[1])
            val ra = minOf(rope * BEND, la * 0.48f); val rb = minOf(rope * BEND, lb * 0.48f)
            val ax = c[0] + (a[0] - c[0]) / la * ra; val ay = c[1] + (a[1] - c[1]) / la * ra
            val bx = c[0] + (b[0] - c[0]) / lb * rb; val by = c[1] + (b[1] - c[1]) / lb * rb
            leg(ax, ay)
            for (k in 1..10) {
                val u = k / 10f; val v = 1f - u
                xs.add(v * v * ax + 2f * v * u * c[0] + u * u * bx); ys.add(v * v * ay + 2f * v * u * c[1] + u * u * by)
            }
            px = bx; py = by
        }
        leg(corners.last()[0], corners.last()[1])
        return Way(xs.toFloatArray(), ys.toFloatArray())
    }

    /** The corners of rope r where it winds round rope o at h: at each half turn it goes round the far side of the other. */
    private fun turnsAt(g: RopeGame, r: Int, o: Int, h: FloatArray, rope: Float): List<FloatArray> {
        val a = minOf(r, o); val b = maxOf(r, o)
        val n = g.turns(a, b)
        fun dir(p: FloatArray): FloatArray { val l = maxOf(1f, hypot(p[0] - h[0], p[1] - h[1])); return floatArrayOf((p[0] - h[0]) / l, (p[1] - h[1]) / l) }
        val (pa0, pa1) = beside(a, b)
        val (pb0, pb1) = beside(b, a)
        val swap = g.crossed(a, b)
        val a0 = dir(pa0); val a1 = dir(pa1)
        val b0 = dir(if (swap) pb1 else pb0); val b1 = dir(if (swap) pb0 else pb1)
        // along the twist, from side 0 to side 1
        var ux = a1[0] + b1[0] - a0[0] - b0[0]; var uy = a1[1] + b1[1] - a0[1] - b0[1]
        val l = hypot(ux, uy)
        if (l < 0.05f) { ux = -(a0[1] - b0[1]); uy = a0[0] - b0[0]; val m = maxOf(0.01f, hypot(ux, uy)); ux /= m; uy /= m } else { ux /= l; uy /= l }
        val nx = -uy; val ny = ux
        val lies = if ((a0[0] - b0[0]) * nx + (a0[1] - b0[1]) * ny >= 0f) 1f else -1f
        val mine = lies * (if (r == a) 1f else -1f)
        val d0 = if (r == a) a0 else b0
        val d1 = if (r == a) a1 else b1
        val out = (0 until n - 1).map { k ->
            val side = -mine * (if (k % 2 == 0) 1f else -1f)
            // the round bend cuts its corner, so the corner lies further out
            val first = if (k == 0) maxOf(0f, -side * (d0[0] * nx + d0[1] * ny)) else 0.5f
            val last = if (k == n - 2) maxOf(0f, -side * (d1[0] * nx + d1[1] * ny)) else 0.5f
            val far = rope * (0.62f + BEND * 0.25f * (first + last))
            val along = (k - (n - 2) / 2f) * rope * 2.4f
            floatArrayOf(h[0] + ux * along + nx * side * far, h[1] + uy * along + ny * side * far)
        }
        return if (r == b && swap) out.reversed() else out
    }

    /** A crossing: how far along the first and the second rope it is, and the sine of the angle between them. */
    private class Meet(val a: Float, val b: Float, val sine: Float)

    /** Where two ways cross, in order along the first. */
    private fun meetings(p: Way, q: Way): List<Meet> {
        val out = ArrayList<Meet>()
        for (i in 1 until p.x.size) {
            val rx = p.x[i] - p.x[i - 1]; val ry = p.y[i] - p.y[i - 1]
            val lr = p.s[i] - p.s[i - 1]
            if (lr < 1e-3f) continue
            for (j in 1 until q.x.size) {
                val sx = q.x[j] - q.x[j - 1]; val sy = q.y[j] - q.y[j - 1]
                val ls = q.s[j] - q.s[j - 1]
                val det = rx * sy - ry * sx
                if (ls < 1e-3f || kotlin.math.abs(det) < 1e-4f) continue
                val dx = q.x[j - 1] - p.x[i - 1]; val dy = q.y[j - 1] - p.y[i - 1]
                val u = (dx * sy - dy * sx) / det
                val v = (dx * ry - dy * rx) / det
                if (u < 0f || u >= 1f || v < 0f || v >= 1f) continue
                out.add(Meet(p.s[i - 1] + u * lr, q.s[j - 1] + v * ls, kotlin.math.abs(det) / (lr * ls)))
            }
        }
        return out.sortedBy { it.a }
    }

    /** The stretch of a rope between two lengths: a shadow, a round body lit from above and the slanting strands it is laid from. */
    private fun strand(ui: Ui, w: Way, from: Float, to: Float, wide: Float, r: Int) {
        val lo = maxOf(0f, from); val hi = minOf(w.length, to)
        if (hi <= lo) return
        val c = COLORS[r % COLORS.size]
        val xs = ArrayList<Float>(); val ys = ArrayList<Float>(); val at = ArrayList<Float>()
        fun put(s: Float) {
            at.add(s)
            var i = 1
            while (i < w.s.size - 1 && w.s[i] < s) i++
            val l = w.s[i] - w.s[i - 1]
            val u = if (l < 1e-4f) 0f else ((s - w.s[i - 1]) / l).coerceIn(0f, 1f)
            xs.add(w.x[i - 1] + (w.x[i] - w.x[i - 1]) * u); ys.add(w.y[i - 1] + (w.y[i] - w.y[i - 1]) * u)
        }
        put(lo)
        for (i in w.s.indices) if (w.s[i] > lo + 0.5f && w.s[i] < hi - 0.5f) { xs.add(w.x[i]); ys.add(w.y[i]); at.add(w.s[i]) }
        put(hi)
        fun pass(ox: Float, oy: Float, k: Float, col: Color, alpha: Float) {
            for (i in 1 until xs.size) {
                ui.line(xs[i - 1] + ox, ys[i - 1] + oy, xs[i] + ox, ys[i] + oy, wide * k, col, alpha)
                // round joints, but not where they would stick out of a cut end
                if (alpha >= 1f && i < xs.size - 1 && at[i] - lo > wide * k / 2f && hi - at[i] > wide * k / 2f) ui.circle(xs[i] + ox, ys[i] + oy, wide * k / 2f, col)
            }
        }
        pass(2f, wide * 0.42f, 1f, Pal.BLACK, 0.1f)
        pass(0f, 0f, 1f, mix(c, Pal.BLACK, 0.5f), 1f)
        pass(0f, 0f, 0.84f, mix(c, Pal.BLACK, 0.16f), 1f)
        pass(-wide * 0.05f, -wide * 0.09f, 0.52f, c, 1f)
        pass(-wide * 0.08f, -wide * 0.16f, 0.16f, mix(c, Pal.WHITE, 0.5f), 1f)
        // the strands
        val gap = wide * 0.5f
        var s = (kotlin.math.ceil(lo / gap)) * gap
        val dark = mix(c, Pal.BLACK, 0.5f)
        var i = 1
        while (s < hi) {
            while (i < w.s.size - 1 && w.s[i] < s) i++
            val l = w.s[i] - w.s[i - 1]
            if (l > 1e-4f) {
                val u = (s - w.s[i - 1]) / l
                val x = w.x[i - 1] + (w.x[i] - w.x[i - 1]) * u; val y = w.y[i - 1] + (w.y[i] - w.y[i - 1]) * u
                val dx = (w.x[i] - w.x[i - 1]) / l; val dy = (w.y[i] - w.y[i - 1]) / l
                val f = wide * 0.24f; val e = wide * 0.38f
                ui.line(x - dx * f - dy * e, y - dy * f + dx * e, x + dx * f + dy * e, y + dy * f - dx * e, wide * 0.09f, dark, 0.55f)
            }
            s += gap
        }
        // the ends go down into the pegs
        if (lo <= 0f) ui.circle(w.x[0], w.y[0], wide * 0.42f, mix(c, Pal.BLACK, 0.3f))
        if (hi >= w.length) ui.circle(w.x[w.x.size - 1], w.y[w.y.size - 1], wide * 0.42f, mix(c, Pal.BLACK, 0.3f))
    }

    companion object {
        /** How far from its corner a bend starts, in rope widths. */
        private const val BEND = 1.7f
        private val COLORS: List<Color> = listOf("#2fbf55", "#f28c25", "#d846c8", "#22b8d8", "#e8404b", "#f2c11f").map { Pal.hex(it) }
    }
}
