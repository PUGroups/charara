package com.pugroups.charara

import com.pugroups.charara.logic.Trail
import com.pugroups.charara.logic.Kept
import com.pugroups.charara.logic.Keep
import com.pugroups.charara.logic.J
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Mesh
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.Vector3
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
    /** The way of a board that fell or was caught, as the rules went it: x, y of its middle and its angle; `at` is how far along it is. */
    private class Fall(val way: ArrayList<Double>, var at: Float = 0f, var v: Float = 0f, var dx: Float, var dy: Float, var da: Float) { val steps get() = way.size / 3; var done = false; var since = 0f }
    private val falls = HashMap<Int, Fall>()
    private val bits = Bits()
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
        falls.clear(); angle.clear(); spin.clear(); arcs.clear(); hung.clear(); fly = null; lifted = NONE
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
        val pose = before.associateWith { seen(it) }
        val ways = HashMap<Int, ArrayList<Double>>()
        game.ways = ways
        if (!game.tap(j, hole)) return
        game.ways = null
        trail.add(game.keep())
        lifted = NONE; hintId = NONE
        fly = Fly(j, hole)
        var fell = false
        for (p in before) {
            val way = ways[p]
            if (game.free(p)) {
                val old = falls[p]
                if (old != null && !old.done) { if (way != null) old.way.addAll(way) }
                else if (old == null || way != null) {
                    // from where it is seen now into the way that the rules give
                    val w = way ?: arrayListOf(game.midX[p], game.midY[p], game.angle[p].toDouble())
                    val s = pose[p]!!
                    var da = s[2] - w[2].toFloat()
                    while (da > 90f) da -= 180f
                    while (da < -90f) da += 180f
                    falls[p] = Fall(w, dx = s[0] - w[0].toFloat(), dy = s[1] - w[1].toFloat(), da = da)
                }
                angle.remove(p); fell = true
            } else if (game.pivot(p) >= 0 && p !in angle) {
                // starts where it was screwed, then swings
                hung[p] = game.pivot(p)
                angle[p] = restAngle(p, game.pivot(p))
                spin[p] = 0f
            }
        }
        findArcs()
        api.sfx.swap()
        if (game.won) { over = true; finishAt = t + 1.6f; api.sfx.win() }
        else if (game.lost) { over = true; lost = true; finishAt = t + 2.1f }
    }

    /** Where board p is seen now: x, y of its middle in grid steps and its angle in degrees. */
    private fun seen(p: Int): FloatArray {
        val f = falls[p]
        if (f != null) {
            val i = f.at.toInt().coerceIn(0, f.steps - 1); val j = minOf(i + 1, f.steps - 1); val k = (f.at - i).coerceIn(0f, 1f)
            fun at(o: Int) = (f.way[3 * i + o] + (f.way[3 * j + o] - f.way[3 * i + o]) * k).toFloat()
            var da = (f.way[3 * j + 2] - f.way[3 * i + 2]).toFloat()
            while (da > 180f) da -= 360f
            while (da < -180f) da += 360f
            // a caught board knocks on what holds it and rocks a little
            val rock = if (f.done) kotlin.math.exp(-f.since * 7f) * sin(f.since * 34f) * 1.6f else 0f
            return floatArrayOf(at(0) + f.dx, at(1) + f.dy, f.way[3 * i + 2].toFloat() + da * k + f.da + rock)
        }
        val pl = puzzle.planks[p]
        val a = angle[p]
        if (a != null) {
            val o = hung[p]!!; val l = puzzle.length(p).toFloat() / 2f
            return floatArrayOf(o % cfg.w + cos(a) * l, o / cfg.w + sin(a) * l, Math.toDegrees(a.toDouble()).toFloat())
        }
        return floatArrayOf((pl.a % cfg.w + pl.b % cfg.w) / 2f, (pl.a / cfg.w + pl.b / cfg.w) / 2f, puzzle.builtAngle(p, pl.a).toFloat())
    }

    /** Falling boards gain speed along their way. */
    private fun drops(dt: Float) {
        val d = minOf(dt, 0.05f)
        for ((p, f) in falls) {
            val k = kotlin.math.exp(-d * 11f)
            f.dx *= k; f.dy *= k; f.da *= k
            if (f.done) { f.since += d; continue }
            f.v = minOf(f.v + 300f * d, 260f)
            f.at += f.v * d
            if (f.at >= f.steps - 1) { f.at = (f.steps - 1).toFloat(); f.done = true; f.v = 0f; if (game.present(p)) api.sfx.jam() else api.sfx.chime() }
        }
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
                if (!game.present(p) || game.free(p)) continue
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
        for (p in puzzle.planks.indices) if (game.free(p)) falls[p] = Fall(arrayListOf(game.midX[p], game.midY[p], game.angle[p].toDouble()), dx = 0f, dy = 0f, da = 0f).also { it.done = true; it.since = 9f }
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
        fly?.let { it.t += dt / 0.42f; if (it.t >= 1f) fly = null }
        swing(dt)
        drops(dt)
        if (finishAt in 0f..t) {
            finishAt = -1f
            if (lost) api.ranOut(game.rescue(closed), "ثقب", "ثقبان", "لم يبقَ ثقب فارغ: امتلأت الثقوب أو غطّتها الألواح.") { game.spare++; over = false; lost = false }
            else { val help = hints + game.spare - cfg.spare; api.win(if (help == 0) 3 else if (help == 1) 2 else 1, "سقطت كل الألواح.") }
        }
        api.pill("الألواح " + game.left)

        val barH = 108f
        val spareY = top + 74f
        val boardTop = top + 146f
        val boardH = ui.h - barH - 22f - boardTop
        val cs = minOf(600f / cfg.w, (boardH - 20f) / cfg.h)
        val x0 = (Ui.DW - cs * cfg.w) / 2f + cs / 2f
        val y0 = boardTop + (boardH - cs * cfg.h) / 2f + cs / 2f
        fun px(spot: Int) = if (spot < 0) Ui.DW / 2f + ((-spot - 1) - (game.spare + closed - 1) / 2f) * 116f else x0 + (spot % cfg.w) * cs
        fun py(spot: Int) = if (spot < 0) spareY else y0 + (spot / cfg.w) * cs
        ui.gradV(-ui.ox, top, ui.w, ui.h - top, Pal.hex("#5a7f86"), Pal.hex("#2c4148"))
        val s = ui.solid
        s.board(-ui.ox, top, ui.w, ui.h - barH - top, 18f, top + 8f, 702f, ui.h - barH - 8f, TILT, 30f, fov = 12f)
        val g = shapes(cs, boardTop, boardH, spareY, x0, y0)

        val holes = (1..game.spare).map { -it } + puzzle.joints
        val pt = s.pick(ui.ptr.tapX, ui.ptr.tapY, g.head)
        if (ui.ptr.tap && !over && ui.enabled && fly == null) {
            val hit = holes.map { it to hypot(pt.x - px(it), pt.y - py(it)) }
                .filter { it.second < (if (it.first < 0) 54f else cs * 0.45f) }.minByOrNull { it.second }?.first
            if (hit != null) { if ((hit >= 0 && game.holds(hit)) || game.moved.containsValue(hit)) lift(hit) else drop(hit) }
        }
        if (hintId != NONE && t - hintAt > 4f) hintId = NONE

        val m = Matrix4()
        fun at(x: Float, y: Float, z: Float) = m.idt().translate(x, -y, z)
        for (x in g.base) s.draw(x, m.idt(), Pal.WHITE, shadow = false, flat = true)
        val open = game.freeHoles()
        for (h in holes) {
            s.draw(g.hole, at(px(h), py(h), 0f), Pal.WHITE, shadow = false, flat = true)
            val wanted = hintId != NONE && h == hintHole
            if (h in open && (lifted != NONE || wanted)) {
                val k = 1f + 0.12f * sin(t * 7f)
                s.draw(g.mark, at(px(h), py(h), 1.6f).scale(k, k, 1f), if (wanted) Pal.GOLD else Pal.hex("#3fd573"), glow = 0.6f + 0.3f * sin(t * 7f), shadow = false)
            }
        }
        for ((i, p) in puzzle.planks.withIndex()) {
            val fall = falls[i]
            if (!game.present(i) && (fall == null || fall.done)) continue
            val q = seen(i)
            s.draw(g.boards[i], at(x0 + q[0] * cs, y0 + q[1] * cs, 1f + p.layer * g.step).rotate(Vector3.Z, -q[2]), WOODS[p.layer % WOODS.size])
        }
        val f = fly
        val head = 1f + layers * g.step
        fun screw(x: Float, y: Float, z: Float, turn: Float, glow: Float = 0f, lean: Float = 0f) = s.draw(g.screw, at(x, y, z).rotate(Vector3.X, lean).rotate(Vector3.Z, turn), Pal.WHITE, glow = glow)
        fun glow(spot: Int) = if (spot == hintId) 0.55f + 0.4f * sin(t * 8f) else 0f
        // unscrewed, it stands high over its hole and sways
        up += ((if (lifted != NONE) 1f else 0f) - up) * minOf(1f, dt * 13f)
        fun one(spot: Int) {
            if (spot == lifted) screw(px(spot), py(spot), head + up * cs * 0.62f, 35f + spot * 47f + up * 540f, glow(spot), up * 7f * sin(t * 3f))
            else screw(px(spot), py(spot), head, 35f + spot * 47f, glow(spot))
        }
        for (j in puzzle.joints) if (game.screwed(j)) one(j)
        for (spot in game.moved.values) if (f == null || spot != f.to) one(spot)
        if (f != null) {
            val u = f.t.coerceIn(0f, 1f)
            // over to the other hole, then down it, turning
            val over = ease(u / 0.55f); val down = ((u - 0.5f) / 0.5f).coerceIn(0f, 1f)
            screw(px(f.from) + (px(f.to) - px(f.from)) * over, py(f.from) + (py(f.to) - py(f.from)) * over, head + (1f - ease(down)) * cs * 0.62f + sin(over * 3.14f) * cs * 0.2f,
                35f + f.to * 47f + (1f - down) * 720f, lean = -8f * sin(over * 3.14f))
        }
        s.flush()
        for (k in game.spare + 1..game.spare + closed) {
            val c = s.project(px(-k), spareY)
            closedPlace(ui, c.x, c.y, 84f, 84f, 42f, api.placePrice, Pal.hex("#b98a4e"))
            if (!over && fly == null && ui.tapped(c.x - 54f, c.y - 48f, 108f, 96f)) api.offerPlace("ثقب") { game.spare++ }
        }
        bits.draw(ui, dt)

        val by = ui.h - barH
        ui.rect(-ui.ox, by, ui.w, barH, Pal.PANEL)
        ui.rect(-ui.ox, by, ui.w, 2f, Pal.LINE)
        if (ui.button(24f, by + 14f, 210f, 80f, "من جديد", false, !over, icon = "restart")) restart()
        ui.text(if (lifted != NONE) "اختر ثقبًا فارغًا" else "المس برغيًا لترفعه", 696f, by + 54f, 26f, Pal.MUTED, Al.R, Fonts.MED)
    }

    // ---------- the solid shapes ----------
    private val layers = puzzle.planks.maxOf { it.layer } + 1
    private var up = 0f

    /** Everything for one size of the board; `step` is how much higher the next layer lies. */
    private inner class Shapes(cs: Float, top: Float, high: Float, spareY: Float, x0: Float, y0: Float) {
        private val all = ArrayList<Mesh>()
        private fun Geo.keep(): Mesh = mesh().also { all.add(it) }
        fun dispose() { for (x in all) x.dispose() }
        val step = cs * 0.085f
        val head = 1f + layers * step
        private val r = cs * 0.15f

        /** The wall the boards are screwed to, with a frame, and the ledge for the spare screws over it. */
        val base = listOf(Geo().run {
            fun panel(cx: Float, cy: Float, w: Float, h: Float) {
                paint(Pal.hex("#7d4f28")).surface(0.5f, 0f, 1f).box(cx, -cy, -26f, w, h, 26f, 30f, 7f, 4)
                paint(Pal.hex("#5b371a")).surface(0.3f).box(cx, -cy, -3f, w - 22f, h - 22f, 3.2f, 22f, 0.5f, 1)
                paint(Pal.hex("#e3bb82")).surface(0.3f, 0f, 0.66f).box(cx, -cy, -3f, w - 27f, h - 27f, 3.8f, 20f, 1.4f, 2)
            }
            panel(360f, top + high / 2f, 664f, high)
            panel(360f, spareY, 664f, 112f)
            keep()
        })
        /** An empty hole: a dark well with a worn edge. */
        val hole = Geo().run {
            paint(Pal.hex("#a87440")).surface(0.35f).lathe(floatArrayOf(r * 1.02f, 0.7f, r * 0.96f, 1.5f, r * 0.84f, 1.3f, r * 0.8f, 0.9f), 28)
            paint(Pal.hex("#2a180b")).surface(0.05f).flat(Geo.poly(28, r * 0.82f), 0.95f)
            keep()
        }
        val mark = Geo().run { paint(Color.WHITE, 1f).surface(0.3f).nut(Geo.poly(32, r * 1.32f), r * 1.02f, 0f, 2f, 0.7f, 2); keep() }
        val boards = puzzle.planks.indices.map { i -> Geo().run {
            paint(Color.WHITE, 1f).surface(0.42f, 0f, 0.88f).plank(puzzle.length(i).toFloat() * cs, cs * 0.2f, cs * 0.115f, step * 0.94f, step * 0.3f, cs * 0.075f); keep() } }
        /** Its head lies on z = 0: a domed steel head with a cross, a washer and a thread below. */
        val screw = Geo().run {
            paint(Pal.hex("#f1c75c")).surface(0.72f, 0.72f)
            val p = ArrayList<Float>()
            p.add(r * 0.6f); p.add(0f); p.add(r * 1.0f); p.add(0f); p.add(r * 1.05f); p.add(r * 0.1f)
            for (i in 0..7) { val a = PI / 2 * i / 7; p.add((r * 0.98f * cos(a)).toFloat()); p.add((r * (0.14f + 0.34f * sin(a))).toFloat()) }
            lathe(p.toFloatArray(), 32)
            // the cross: two grooves with a dark floor, following the dome
            paint(Pal.hex("#4a3410")).surface(0.15f)
            val c = r * 0.09f
            for (q in 0 until 4) {
                put(Matrix4().setToRotation(Vector3.Z, q * 90f))
                val n = 6
                for (k in 0 until n) {
                    fun x(i: Int) = r * 0.62f * i / n
                    fun z(i: Int): Float { val d = x(i) / (r * 0.98f); return r * (0.14f + 0.34f * kotlin.math.sqrt(1f - d * d)) + r * 0.012f }
                    face(vert(x(k), -c, z(k), 0f, 0f, 1f), vert(x(k + 1), -c, z(k + 1), 0.2f, 0f, 0.98f), vert(x(k + 1), c, z(k + 1), 0.2f, 0f, 0.98f), vert(x(k), c, z(k), 0f, 0f, 1f))
                }
                home()
            }
            paint(Pal.hex("#c9a04a")).surface(0.6f, 0.7f)
            val w = ArrayList<Float>(); val rod = r * 0.55f; val deep = cs * 0.55f
            var z = -deep; w.add(0f); w.add(z - rod * 0.8f)
            while (z < -rod * 0.3f) { w.add(rod); w.add(z); w.add(rod); w.add(z + rod * 0.14f); w.add(rod * 0.8f); w.add(z + rod * 0.22f); w.add(rod * 0.8f); w.add(z + rod * 0.34f); z += rod * 0.4f }
            w.add(rod); w.add(z); w.add(rod); w.add(0f)
            lathe(w.toFloatArray(), 18)
            keep()
        }
    }
    private var made: Shapes? = null
    private var key = ""
    private fun shapes(cs: Float, top: Float, high: Float, spareY: Float, x0: Float, y0: Float): Shapes {
        val k = "$cs $top $high"
        if (k != key) { made?.dispose(); made = Shapes(cs, top, high, spareY, x0, y0); key = k }
        return made!!
    }
    override fun dispose() { made?.dispose() }

    companion object {
        private const val TILT = 15f
        /** No screw: the spare holes are -1, -2, ... */
        private const val NONE = Int.MIN_VALUE
        private const val DOWN = (PI / 2).toFloat()
        private val WOODS = listOf("#4a86b8", "#a0522a", "#4fae26", "#c9466a").map { Pal.hex(it) }
    }
}
