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
        pull(now, cs, dt)
        val rope = cs * 0.19f
        val ways = Array(cfg.ropes) { way(now, it, rope) }
        for (r in rise.indices) rise[r] = FloatArray(ways[r].x.size)
        lay(now, ways, rope, g)

        val m = Matrix4()
        fun at3(x: Float, y: Float, z: Float) = m.idt().translate(x, -y, z)
        s.draw(g.base, m.idt(), Pal.WHITE)
        for (h in 0 until game.holes) s.draw(g.hole, at3(hx(h), hy(h), 0f), Pal.WHITE)
        val goal = hint?.second ?: -1
        for (h in 0 until game.holes) if (h == goal || (held >= 0 && game.empty(h))) {
            val k = 1f + 0.05f * sin(t * 6f)
            s.draw(g.mark, at3(hx(h), hy(h), 0.8f).scale(k, k, 1f), if (h == goal) Pal.GOLD else Pal.hex("#3fd573"), alpha = if (h == goal) 1f else 0.55f, glow = 0.35f + 0.2f * sin(t * 6f), shadow = false)
        }
        for (i in at.indices) lift[i] += ((if (i == held) 1f else 0f) - lift[i]) * minOf(1f, dt * 14f)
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
            val b = cords[r]
            build(b, r, ways[r], rope, g)
            s.draw(b.mesh!!, at3(0f, 0f, away), c, alpha = 1f - fade)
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
    private class Cord { val live = Live(); var mesh: Mesh? = null; var sum = Float.NaN }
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

    /** Lifts the upper rope over the lower one at every place where two meet, and every rope over the pegs in its way. */
    private fun lay(g: RopeGame, ways: Array<Way>, rope: Float, sh: Shapes) {
        fun hump(r: Int, u: Float, wide: Float, high: Float) {
            val w = ways[r]
            for (i in w.s.indices) { val d = kotlin.math.abs(w.s[i] - u) / wide; if (d < 1f) { val k = 1f - d; rise[r][i] = maxOf(rise[r][i], high * ease(minOf(1f, k * 1.5f))) } }
        }
        for (a in 0 until cfg.ropes) for (b in a + 1 until cfg.ropes) {
            val n = g.turns(a, b)
            if (n == 0) continue
            val meet = meetings(ways[a], ways[b])
            for ((k, m) in meet.withIndex()) {
                val top = if (meet.size == n || meet.size == 1) (if (k % 2 == 0) g.topAt(a, b, 0) else a + b - g.topAt(a, b, 0))
                    else g.topAt(a, b, if (k < meet.size / 2) 0 else 1)
                val u = if (top == a) m.a else m.b
                var far = rope * (1.5f / maxOf(0.45f, m.sine) + 0.6f)
                for ((q, o) in meet.withIndex()) if (q != k) far = minOf(far, kotlin.math.abs((if (top == a) o.a else o.b) - u) * 0.8f)
                hump(top, u, maxOf(far, rope * 0.7f), rope * 1.04f)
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
        val gap = rope * 0.2f
        val n = maxOf(8, (w.length / gap).toInt())
        val xs = FloatArray(n + 5); val ys = FloatArray(n + 5); val zs = FloatArray(n + 5)
        val bend = sh.inner * 1.55f
        val over = sh.high + rad * 0.92f
        var i = 1
        var sum = w.length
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
            sum += x * 1.3f + y * 0.7f + z * 2.1f * (k % 7 + 1)
        }
        for (k in 0..1) { xs[k] = xs[2]; ys[k] = ys[2]; zs[k] = zs[2] - rad * (2 - k); xs[n + 3 + k] = xs[n + 2]; ys[n + 3 + k] = ys[n + 2]; zs[n + 3 + k] = zs[n + 2] - rad * (k + 1) }
        if (sum == c.sum) return
        c.sum = sum
        c.live.geo.clear().paint(Color.WHITE, 1f).surface(0.42f, 0f, 0.5f).tube(xs, ys, zs, n + 5, rad, 12, caps = false, twist = rope * 0.62f)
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
                for (i in at.indices) if (!game.gone[i / 2]) push(h, at[i], cs * 0.95f)
                for ((k2, h2) in hooks) if (k2 != k) push(h, h2, cs * 0.95f)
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
            val n = maxOf(12, (l / (rope * 0.45f)).toInt())
            for (i in 0..n) {
                val u = i / n.toFloat()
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
        val raw = Way(xs.toFloatArray(), ys.toFloatArray())
        if (corners.size == 2) return raw
        // a rope has no sharp corners: even steps, then each point drawn towards its neighbours
        val m = maxOf(8, (raw.length / (rope * 0.35f)).toInt())
        var x = FloatArray(m + 1); var y = FloatArray(m + 1)
        var i = 1
        for (k in 0..m) {
            val s = raw.length * k / m
            while (i < raw.s.size - 1 && raw.s[i] < s) i++
            val l = raw.s[i] - raw.s[i - 1]
            val u = if (l < 1e-4f) 0f else ((s - raw.s[i - 1]) / l).coerceIn(0f, 1f)
            x[k] = raw.x[i - 1] + (raw.x[i] - raw.x[i - 1]) * u; y[k] = raw.y[i - 1] + (raw.y[i] - raw.y[i - 1]) * u
        }
        repeat(9) {
            val a = x.copyOf(); val b = y.copyOf()
            for (k in 1 until m) { a[k] = (x[k - 1] + x[k] * 2f + x[k + 1]) / 4f; b[k] = (y[k - 1] + y[k] * 2f + y[k + 1]) / 4f }
            x = a; y = b
        }
        return Way(x, y)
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
        // the two meet on the line between them, again and again; from one meeting to the next each goes round the far side of the other
        val out = ArrayList<FloatArray>()
        for (k in 0 until n) {
            val along = (k - (n - 1) / 2f) * rope * STEP
            out.add(floatArrayOf(h[0] + ux * along, h[1] + uy * along))
            if (k == n - 1) break
            val side = -mine * (if (k % 2 == 0) 1f else -1f)
            val mid = along + rope * STEP / 2f
            out.add(floatArrayOf(h[0] + ux * mid + nx * side * rope * LOOP, h[1] + uy * mid + ny * side * rope * LOOP))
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

    companion object {
        /** How far from its corner a bend starts, in rope widths. */
        private const val BEND = 1.25f
        /** How far the bend of a rope goes past the line between the two it winds round, in rope widths: enough to see that they hold each other. */
        private const val LOOP = 2.5f
        /** How far apart two meetings of a twist lie. */
        private const val STEP = 2.9f
        private const val TILT = 19f
        private val COLORS: List<Color> = listOf("#2fbf55", "#f28c25", "#d846c8", "#22b8d8", "#e8404b", "#f2c11f").map { Pal.hex(it) }
    }
}
