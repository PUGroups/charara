package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Mesh
import com.badlogic.gdx.math.Matrix4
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
        hooks.clear(); lastGame = null; sag.fill(0f); sagV.fill(0f)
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
        ui.gradV(-ui.ox, top, ui.w, ui.h - top, Pal.hex("#6f4c63"), Pal.hex("#36202f"))
        val cs = minOf(660f / cfg.w, areaH / cfg.h)
        val x0 = (Ui.DW - cs * cfg.w) / 2f + cs / 2f
        val y0 = areaTop + 7f + (areaH - cs * cfg.h) / 2f + cs / 2f
        fun hx(h: Int) = x0 + (h % cfg.w) * cs
        fun hy(h: Int) = y0 + (h / cfg.w) * cs
        fun holeAt(x: Float, y: Float) = (0 until game.holes).firstOrNull { hypot(x - hx(it), y - hy(it)) < cs * 0.45f } ?: -1

        val s = ui.solid
        s.board(-ui.ox, top, ui.w, ui.h - barH - top, 16f, areaTop - 2f, 704f, areaTop + areaH + 16f, TILT, cs * 0.3f, fov = 13f)
        val g = shapes(cs, areaTop, areaH)
        val p = s.pick(ui.ptr.x, ui.ptr.y, g.high)
        if (ui.enabled && !over) {
            if (ui.ptr.pressed) {
                val h = holeAt(p.x, p.y)
                val peg = game.pegs.indices.firstOrNull { !game.gone[it / 2] && game.pegs[it] == h } ?: -1
                if (peg >= 0) { held = peg; dragging = true; api.sfx.swap() }
                else if (held >= 0 && h >= 0) drop(h)
            }
            if (dragging && ui.ptr.released) {
                val h = holeAt(p.x, p.y)
                if (held >= 0 && h >= 0 && h != game.pegs[held]) drop(h)
                dragging = false
            }
            if (!ui.ptr.down) dragging = false
        }
        if (hint != null && t - hintAt > 4f) hint = null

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

        // while a peg is dragged the ropes already lie the way they would if it were let go here
        val now = if (dragging && held >= 0) holeAt(p.x, p.y).let { if (it >= 0 && it != game.pegs[held] && game.empty(it)) shown(held, it) else game } else game
        pull(now, cs, dt, x0, y0)
        val rope = cs * 0.19f
        for (i in at.indices) lift[i] += ((if (i == held) 1f else 0f) - lift[i]).let { if (kotlin.math.abs(it) < 0.004f) it else it * minOf(1f, dt * 14f) }
        // the ropes are only laid anew while something about them moves
        val still = still(now)
        if (!still) {
            findTwists(now, rope)
            val ways = Array(cfg.ropes) { way(it, rope) }
            for (r in rise.indices) rise[r] = ways[r].z.copyOf()
            lay(now, ways, rope, g)
            for (r in 0 until cfg.ropes) if (faded(r) < 1f) build(cords[r], r, ways[r], rope, g)
        }

        val m = Matrix4()
        fun at3(x: Float, y: Float, z: Float) = m.idt().translate(x, -y, z)
        s.draw(g.base, m.idt(), Pal.WHITE, shadow = false, flat = true)
        for (h in 0 until game.holes) s.draw(g.hole, at3(hx(h), hy(h), 0f), Pal.WHITE, shadow = false, flat = true)
        val goal = hint?.second ?: -1
        for (h in 0 until game.holes) if (h == goal || (held >= 0 && game.empty(h))) {
            val k = 1f + 0.05f * sin(t * 6f)
            s.draw(g.mark, at3(hx(h), hy(h), 0.8f).scale(k, k, 1f), if (h == goal) Pal.GOLD else Pal.hex("#3fd573"), alpha = if (h == goal) 1f else 0.55f, glow = 0.35f + 0.2f * sin(t * 6f), shadow = false)
        }
        for (r in 0 until cfg.ropes) {
            val fade = faded(r)
            if (fade >= 1f) continue
            val c = COLORS[r % COLORS.size]
            // a rope that came free flies up off the board
            val away = fade * fade * cs * 2.2f
            for (e in 0 until 2) {
                val i = 2 * r + e
                s.draw(g.peg, at3(at[i][0], at[i][1], lift[i] * g.high * 0.9f + away), c, alpha = 1f - fade, glow = if (hint?.first == i) 0.45f + 0.35f * sin(t * 8f) else 0f)
            }
            s.draw(cords[r].mesh ?: continue, at3(0f, 0f, away), c, alpha = 1f - fade)
        }
        s.flush()

        val by = ui.h - barH
        ui.rect(-ui.ox, by, ui.w, barH, Pal.PANEL)
        ui.rect(-ui.ox, by, ui.w, 2f, Pal.LINE)
        if (ui.button(24f, by + 14f, 210f, 80f, "من جديد", false, !over, icon = "restart")) restart()
        ui.text("اسحب وتدًا إلى ثقب فارغ", 696f, by + 54f, 26f, Pal.MUTED, Al.R, Fonts.MED)
    }

    // ---------- the solid shapes ----------
    /** How far each peg is lifted, 0 to 1. */
    private val lift = FloatArray(cfg.ropes * 2)
    /** How much higher each point of a rope lies because it goes over another rope or a peg. */
    private val rise = Array(cfg.ropes) { FloatArray(0) }
    private class Cord { val live = Live(); var mesh: Mesh? = null }
    private val cords = Array(cfg.ropes) { Cord() }

    private class Shapes(val cs: Float, top: Float, tall: Float) {
        /** The height of a peg, the inner edge of its opening and its outer edge. */
        val high = cs * 0.17f
        val inner = cs * 0.125f
        val outer = cs * 0.285f
        private val all = ArrayList<Mesh>()
        private fun Geo.keep(): Mesh = mesh().also { all.add(it) }
        fun dispose() { for (x in all) x.dispose() }
        val base = Geo().run {
            val cy = -(top + tall / 2f + 7f)
            paint(Pal.hex("#8d5a3c")).surface(0.5f, 0f, 0.9f).box(360f, cy, -24f, 692f, tall + 14f, 24f, 34f, 7f, 4)
            paint(Pal.hex("#5f3a26")).surface(0.2f).box(360f, cy, -3f, 668f, tall - 10f, 3.2f, 26f, 0.4f, 1)
            paint(Pal.hex("#d9bfa4")).surface(0.25f).box(360f, cy, -3f, 663f, tall - 15f, 3.7f, 24f, 1.2f, 2)
            keep()
        }
        /** An empty place: a shallow dish with a well in its middle. */
        val hole = Geo().run {
            paint(Pal.hex("#b99474")).surface(0.2f)
            lathe(floatArrayOf(outer * 1.12f, 0.7f, outer * 1.08f, 1.6f, outer * 1.0f, 1.6f, outer * 0.94f, 0.8f, inner * 1.1f, 0.8f), 40)
            paint(Pal.hex("#6d4a30")).surface(0.1f).flat(Geo.poly(28, inner * 1.12f), 0.85f)
            keep()
        }
        val mark = Geo().run { paint(Color.WHITE, 1f).surface(0.3f).nut(Geo.poly(40, outer * 1.16f), outer * 0.92f, 0f, 1.6f, 0.6f, 2); keep() }
        /** A peg: a foot, a round body and a thick lip about the opening that the rope goes down into. */
        val peg = Geo().run {
            paint(Color.WHITE, 1f).surface(0.78f)
            val p = ArrayList<Float>()
            fun arc(cx: Float, cz: Float, rx: Float, rz: Float, from: Float, to: Float, n: Int) { for (i in 0..n) { val a = Math.toRadians((from + (to - from) * i / n).toDouble()); p.add(cx + (Math.cos(a) * rx).toFloat()); p.add(cz + (Math.sin(a) * rz).toFloat()) } }
            p.add(outer); p.add(0f)
            arc(outer - high * 0.22f, high * 0.24f, high * 0.22f, high * 0.22f, 0f, 90f, 4)
            // the lip
            val mid = (inner + outer * 0.86f) / 2f; val half = (outer * 0.86f - inner) / 2f
            p.add(mid + half); p.add(high * 0.52f)
            arc(mid, high * 0.62f, half, high * 0.38f, 0f, 180f, 12)
            lathe(p.toFloatArray(), 40)
            paint(Pal.hex("#6a6a6a"), 1f).surface(0.3f).lathe(floatArrayOf(inner, high * 0.62f, inner * 0.97f, high * 0.1f), 30)
            paint(Pal.hex("#2a2a2a"), 1f).surface(0.05f).flat(Geo.poly(28, inner), high * 0.1f)
            keep()
        }
    }
    private var made: Shapes? = null
    private fun shapes(cs: Float, top: Float, tall: Float): Shapes = made?.takeIf { it.cs == cs } ?: Shapes(cs, top, tall).also { made?.dispose(); made = it }
    override fun dispose() { made?.dispose(); for (c in cords) c.live.dispose() }

    private var last = 0L
    private var lastGame: RopeGame? = null
    /** Do all ropes lie as they did in the last picture? */
    private fun still(g: RopeGame): Boolean {
        var h = 17L
        fun add(f: Float) { h = h * 31 + (f * 8f).toInt() }
        for (a in at) { add(a[0]); add(a[1]) }
        for (l in lift) add(l * 60f)
        for (x in sag) add(x)
        for (x in hooks.values) { add(x[0]); add(x[1]) }
        h = h * 31 + game.left * 100 + game.moves
        val same = h == last && g === lastGame
        last = h; lastGame = g
        return same
    }

    /** Lifts the upper rope over the lower one at every place where two meet, and every rope over the pegs in its way. */
    private fun lay(g: RopeGame, ways: Array<Way>, rope: Float, sh: Shapes) {
        /** Raises rope r about `u`; where it is wound round another one, that one goes up with it. */
        fun hump(r: Int, u: Float, wide: Float, high: Float, alone: Boolean = false) {
            val w = ways[r]
            val here = w.height(rise[r], u)
            for (i in w.s.indices) {
                val d = kotlin.math.abs(w.s[i] - u) / wide
                if (d < 1f) { val e = ease(minOf(1f, (1f - d) * 1.5f)); rise[r][i] = maxOf(rise[r][i], if (w.wound(w.s[i]) != null) rise[r][i] + (high - here) * e else high * e) }
            }
            if (alone) return
            val q = w.wound(u) ?: return
            val o = ways[q.other].parts.firstOrNull { it.other == r } ?: return
            val f = (u - q.from) / (q.to - q.from)
            val v = o.from + (o.to - o.from) * (if (q.back != o.back) 1f - f else f)
            hump(q.other, v, wide, ways[q.other].height(rise[q.other], v) + high - here, true)
        }
        for (a in 0 until cfg.ropes) for (b in a + 1 until cfg.ropes) {
            val n = g.turns(a, b)
            if (n == 0) continue
            val meet = meetings(ways[a], ways[b]).filter { ways[a].wound(it.a)?.other != b }
            for ((k, m) in meet.withIndex()) {
                val top = if (n >= 2) g.topAt(a, b, if (k == 0) 0 else 1) else if (k % 2 == 0) g.topAt(a, b, 0) else a + b - g.topAt(a, b, 0)
                val u = if (top == a) m.a else m.b
                val low = a + b - top; val v = if (top == a) m.b else m.a
                var under = ways[low].height(rise[low], v)
                if (ways[low].wound(v) != null) under = maxOf(under, rope * RADIUS * 2f)
                hump(top, u, rope * (1.5f / maxOf(0.45f, m.sine) + 0.8f), under + rope * 1.04f)
            }
        }
        for (r in 0 until cfg.ropes) {
            if (game.gone[r]) continue
            val w = ways[r]
            for (i in at.indices) if (i / 2 != r && !game.gone[i / 2]) for (k in w.s.indices) {
                val d = hypot(w.x[k] - at[i][0], w.y[k] - at[i][1])
                val e = 1f - (d - sh.outer) / (rope * 1.6f)
                if (e > 0f) rise[r][k] = maxOf(rise[r][k], (sh.high + rope * 0.55f) * ease(e))
            }
        }
    }

    /** The rope as a round body: up out of one peg, over its lip, along the board and down into the other peg. */
    private fun build(c: Cord, r: Int, w: Way, rope: Float, sh: Shapes) {
        val rad = rope / 2f
        val gap = rope * 0.24f
        val n = maxOf(8, (w.length / gap).toInt())
        val xs = FloatArray(n + 5); val ys = FloatArray(n + 5); val zs = FloatArray(n + 5)
        val bend = sh.inner * 1.55f
        val over = sh.high + rad * 0.92f
        var i = 1
        for (k in 0..n) {
            val s = w.length * k / n
            while (i < w.s.size - 1 && w.s[i] < s) i++
            val l = w.s[i] - w.s[i - 1]
            val u = if (l < 1e-4f) 0f else ((s - w.s[i - 1]) / l).coerceIn(0f, 1f)
            val x = w.x[i - 1] + (w.x[i] - w.x[i - 1]) * u; val y = w.y[i - 1] + (w.y[i] - w.y[i - 1]) * u
            var z = rad + rise[r][i - 1] + (rise[r][i] - rise[r][i - 1]) * u
            for (e in 0..1) {
                // away from the peg it comes down to the board; over the opening it turns down
                val q = at[2 * r + e]; val d = hypot(x - q[0], y - q[1]); val up = lift[2 * r + e] * sh.high * 0.9f
                val slope = ease(1f - (d - sh.outer * 0.75f) / (sh.cs * 0.42f))
                z = maxOf(z, rad + (over - rad + up) * slope)
                if (d < bend) { val f = bend - d; z -= bend - kotlin.math.sqrt(maxOf(0f, bend * bend - f * f)) }
            }
            xs[k + 2] = x; ys[k + 2] = -y; zs[k + 2] = z
        }
        for (k in 0..1) { xs[k] = xs[2]; ys[k] = ys[2]; zs[k] = zs[2] - rad * (2 - k); xs[n + 3 + k] = xs[n + 2]; ys[n + 3 + k] = ys[n + 2]; zs[n + 3 + k] = zs[n + 2] - rad * (k + 1) }
        // even steps along the rope itself, up and down as well, or its strands would tear where it climbs
        val all = n + 5
        val run = FloatArray(all)
        for (k in 1 until all) { val a = xs[k] - xs[k - 1]; val b = ys[k] - ys[k - 1]; val d = zs[k] - zs[k - 1]; run[k] = run[k - 1] + kotlin.math.sqrt(a * a + b * b + d * d) }
        val m = maxOf(8, (run[all - 1] / (rope * 0.21f)).toInt())
        val ex = FloatArray(m + 1); val ey = FloatArray(m + 1); val ez = FloatArray(m + 1)
        var q = 1
        for (k in 0..m) {
            val d = run[all - 1] * k / m
            while (q < all - 1 && run[q] < d) q++
            val l = run[q] - run[q - 1]; val u = if (l < 1e-4f) 0f else ((d - run[q - 1]) / l).coerceIn(0f, 1f)
            ex[k] = xs[q - 1] + (xs[q] - xs[q - 1]) * u; ey[k] = ys[q - 1] + (ys[q] - ys[q - 1]) * u; ez[k] = zs[q - 1] + (zs[q] - zs[q - 1]) * u
        }
        // no sharp bends in height
        repeat(3) { var b = ez[0]; for (k in 1 until m) { val z = (b + ez[k] * 2f + ez[k + 1]) / 4f; b = ez[k]; ez[k] = z } }
        c.live.geo.clear().paint(Color.WHITE, 1f).surface(0.42f, 0f, 0.5f).tube(ex, ey, ez, m + 1, rad, 10, caps = false, twist = rope * 0.66f)
        c.mesh = c.live.send()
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
    private fun pull(g: RopeGame, cs: Float, dt: Float, x0: Float, y0: Float) {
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
                for (i in at.indices) if (!game.gone[i / 2]) push(h, at[i], cs * 0.95f)
                for ((k2, h2) in hooks) if (k2 != k) push(h, h2, cs * 1.2f)
                // and not over the edge of the board
                h[0] = h[0].coerceIn(x0 - cs * 0.05f, x0 + (cfg.w - 0.95f) * cs); h[1] = h[1].coerceIn(y0 - cs * 0.05f, y0 + (cfg.h - 0.95f) * cs)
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

    /** The part of a way that is wound round rope `other`; `back`: it runs from side 1 to side 0. */
    private class Part(val other: Int, val from: Float, val to: Float, val back: Boolean)

    /** A rope as a line of many points; `s` is the length up to each, `z` how high over the board it lies because it is wound. */
    private class Way(val x: FloatArray, val y: FloatArray, val z: FloatArray, marks: List<Triple<Int, IntArray, Boolean>>) {
        val s = FloatArray(x.size)
        init { for (i in 1 until x.size) s[i] = s[i - 1] + hypot(x[i] - x[i - 1], y[i] - y[i - 1]) }
        val length get() = s[s.size - 1]
        val parts = marks.map { Part(it.first, s[it.second[0]], s[it.second[1]], it.third) }
        fun wound(u: Float) = parts.firstOrNull { u >= it.from && u <= it.to }
        fun height(h: FloatArray, u: Float): Float { var i = 1; while (i < s.size - 1 && s[i] < u) i++; val l = s[i] - s[i - 1]; return if (l < 1e-4f) h[i] else h[i - 1] + (h[i] - h[i - 1]) * ((u - s[i - 1]) / l).coerceIn(0f, 1f) }
    }

    /**
     * Two ropes wound round each other like the strands of a cord: the middle of the twist, the way it runs (u) from side 0 to side 1, on which side of it rope a
     * starts, how many half turns are drawn, and whether a goes over b at the first of them.
     */
    private class Twist(val x: Float, val y: Float, val ux: Float, val uy: Float, val side: Float, val half: Int, val over: Boolean, val swap: Boolean)
    private val twists = HashMap<Int, Twist>()

    private fun findTwists(g: RopeGame, rope: Float) {
        twists.clear()
        for ((k, h) in hooks) {
            val a = k / cfg.ropes; val b = k % cfg.ropes
            fun dir(p: FloatArray): FloatArray { val l = maxOf(1f, hypot(p[0] - h[0], p[1] - h[1])); return floatArrayOf((p[0] - h[0]) / l, (p[1] - h[1]) / l) }
            val (pa0, pa1) = beside(a, b)
            val (pb0, pb1) = beside(b, a)
            val swap = g.crossed(a, b)
            val a0 = dir(pa0); val a1 = dir(pa1)
            val b0 = dir(if (swap) pb1 else pb0); val b1 = dir(if (swap) pb0 else pb1)
            var ux = a1[0] + b1[0] - a0[0] - b0[0]; var uy = a1[1] + b1[1] - a0[1] - b0[1]
            val l = hypot(ux, uy)
            if (l < 0.05f) { ux = -(a0[1] - b0[1]); uy = a0[0] - b0[0]; val m = maxOf(0.01f, hypot(ux, uy)); ux /= m; uy /= m } else { ux /= l; uy /= l }
            val side = if ((a0[0] - b0[0]) * -uy + (a0[1] - b0[1]) * ux >= 0f) 1f else -1f
            // more turns are drawn than are counted, always by two, so that both still leave on their own sides: a tight winding is seen at once
            // where there is little room between the pegs only the real ones are
            val room = listOf(pa0, pa1, pb0, pb1).minOf { hypot(it[0] - h[0], it[1] - h[1]) }
            twists[k] = Twist(h[0], h[1], ux, uy, side, if (room < rope * 4.2f) g.turns(a, b) else minOf(7, g.turns(a, b) + 2), g.topAt(a, b, 0) == a, swap)
        }
    }

    private fun way(r: Int, rope: Float): Way {
        val xs = ArrayList<Float>(); val ys = ArrayList<Float>(); val zs = ArrayList<Float>()
        val marks = ArrayList<Triple<Int, IntArray, Boolean>>()
        val rad = rope * RADIUS
        var px = at[2 * r][0]; var py = at[2 * r][1]
        // which way it runs where the last leg ended, nothing at a peg
        var tx = 0f; var ty = 0f
        fun leg(x: Float, y: Float, ex: Float, ey: Float) {
            val dx = x - px; val dy = y - py
            val l = maxOf(0.01f, hypot(dx, dy))
            val reach = minOf(l * 0.42f, rope * 5f)
            val wound0 = tx != 0f || ty != 0f; val wound1 = ex != 0f || ey != 0f
            // it leaves the winding along it and bends softly towards its peg
            val c2x = if (wound1) x - ex * reach else x - dx * 0.33f; val c2y = if (wound1) y - ey * reach else y - dy * 0.33f
            val c1x = if (wound0) px + tx * reach else px + dx * 0.33f; val c1y = if (wound0) py + ty * reach else py + dy * 0.33f
            val bow = sag[r] * minOf(1f, l / (rope * 12f))
            val n = maxOf(10, (l / (rope * 0.42f)).toInt())
            for (i in 0..n) {
                val u = i / n.toFloat(); val v = 1f - u
                val b = bow * 4f * u * v
                xs.add(v * v * v * px + 3f * v * v * u * c1x + 3f * v * u * u * c2x + u * u * u * x - dy / l * b)
                ys.add(v * v * v * py + 3f * v * v * u * c1y + 3f * v * u * u * c2y + u * u * u * y + dx / l * b)
                zs.add(maxOf(if (wound0) rad * ease(1f - l * u / (rope * 3.2f)) else 0f, if (wound1) rad * ease(1f - l * v / (rope * 3.2f)) else 0f))
            }
            px = x; py = y
        }
        for ((o, _) in hooksOf(r)) {
            val a = minOf(r, o); val b = maxOf(r, o)
            val w = twists[a * cfg.ropes + b] ?: continue
            val back = r == b && w.swap
            val side = if (r == a) w.side else -w.side
            val up = if ((r == a) == w.over) 1f else -1f
            val nx = -w.uy; val ny = w.ux
            val steps = w.half * 6
            fun point(i: Int): FloatArray {
                val q = (if (back) steps - i else i) / 6f
                val along = (q - w.half / 2f) * rope * PITCH
                val out = kotlin.math.cos(q * 3.14159f) * side * rad
                return floatArrayOf(w.x + w.ux * along + nx * out, w.y + w.uy * along + ny * out, rad + up * rad * sin(q * 3.14159f))
            }
            val dir = if (back) -1f else 1f
            val first = point(0)
            leg(first[0], first[1], w.ux * dir, w.uy * dir)
            val from = xs.size - 1
            for (i in 1..steps) { val p = point(i); xs.add(p[0]); ys.add(p[1]); zs.add(p[2]) }
            marks.add(Triple(o, intArrayOf(from, xs.size - 1), back))
            px = xs.last(); py = ys.last(); tx = w.ux * dir; ty = w.uy * dir
        }
        leg(at[2 * r + 1][0], at[2 * r + 1][1], 0f, 0f)
        return Way(xs.toFloatArray(), ys.toFloatArray(), zs.toFloatArray(), marks)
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

    companion object {
        /** How far the middle of a wound rope is from the middle of the winding, and how long half a turn is, in rope widths. */
        private const val RADIUS = 0.53f
        private const val PITCH = 1.3f
        private const val TILT = 19f
        private val COLORS: List<Color> = listOf("#2fbf55", "#f28c25", "#d846c8", "#22b8d8", "#e8404b", "#f2c11f").map { Pal.hex(it) }
    }
}
