package com.pugroups.charara

import com.pugroups.charara.logic.Kept
import com.pugroups.charara.logic.Keep
import com.pugroups.charara.logic.J
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Mesh
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.Vector3
import com.pugroups.charara.logic.Ring
import com.pugroups.charara.logic.RingCfg
import com.pugroups.charara.logic.RingGame
import com.pugroups.charara.logic.RingGen
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Linked rings: a ring turns under the finger, degree by degree, and stays where it is left. The clips of its neighbours
 * slide along it; let go while they are all in its gap, it breaks and falls. Rings that hold others do not turn, and rods
 * that hit a ring stop the turn with sparks. Pushing on against such a stop, or pulling a ring that holds others, is a mistake; the
 * fifth loses the level.
 */
class RingsView(private val api: GameApi, private val cfg: RingCfg) : GameView() {
    private val puzzle = RingGen.make(cfg)
    private var game = RingGame(puzzle)
    private val x0r = puzzle.rings.minOf { it.x }.toFloat()
    private val x1 = puzzle.rings.maxOf { it.x }.toFloat()
    private val y0r = puzzle.rings.minOf { it.y }.toFloat()
    private val y1 = puzzle.rings.maxOf { it.y }.toFloat()
    private val colors: List<Color> = paint()
    private var t = 0f
    private var turns = 0
    private var hints = 0
    private var finishAt = -1f
    private var over = false
    private var hintId = -1
    private var hintBy = 1
    private var hintAt = -10f
    private var bumpId = -1
    private var bumpAt = -10f
    /** The ring under the finger, where the finger was last seen (its angle), how far the ring still has to follow, and how far it has come. */
    private var grab = -1
    private var fingerAt = 0f
    private var owed = 0f
    private var came = 0
    private var stopped = false
    /** How far the finger went on against a stop during this turn, in degrees. */
    private var pushed = 0f
    private val wrong = Mistakes(api, 5, "خمسة أخطاء. حرّر أولًا الحلقة التي لا تمسك غيرها.")
    /** The angle each ring is drawn at (it catches up with the rules at once, but smoothly), and a little kick when it is stopped. */
    private val shown = FloatArray(puzzle.rings.size)
    private var kick = 0f

    private class Bit(var x: Float, var y: Float, var vx: Float, var vy: Float, var turn: Float, val spin: Float, val size: Float, val c: Color, var life: Float, val spark: Boolean)
    private val bits = ArrayList<Bit>()
    private var praise = ""
    private var praiseAt = -10f
    private var praiseX = 0f
    private var praiseY = 0f

    init {
        api.title(api.level.name)
        api.enableHint(true)
    }

    private fun restart() {
        game = RingGame(puzzle)
        turns = 0; over = false; finishAt = -1f; hintId = -1; grab = -1
        shown.fill(0f); bits.clear()
        api.sfx.swap()
    }

    override fun keep(lost: Boolean): Kept =
        if (game.won || (game.turned.all { it == 0 } && wrong.n == 0 && hints == 0)) emptyMap()
        else mapOf("t" to game.turned.toList(), "g" to Keep.bits(game.gone), "n" to turns, "hn" to hints, "w" to if (lost) 0 else wrong.n)
    override fun resume(j: J) {
        Keep.ints(j["t"], game.turned); Keep.bits(j["g"], game.gone)
        require(!game.won)
        for (i in shown.indices) shown[i] = game.turned[i].toFloat()
        turns = j["n"].int; hints = j["hn"].int
        wrong.resume(j["w"].int)
    }

    override fun hint(): Boolean {
        if (over) return false
        val step = game.nextBreak()?.firstOrNull() ?: run { api.toast("جرّب تدوير حلقة أخرى أولاً."); return false }
        hintId = step.id; hintBy = if (step.by > 0) 1 else -1; hintAt = t; hints++
        api.sfx.chime()
        return true
    }

    override fun demo(stage: Int) {
        if (stage == 2) { while (!wrong.add("هذه الحلقة تمسك غيرها.") && wrong.n < 3) { } }
        else if (stage == 3) { while (!wrong.add()) { }; over = true }
        else if (stage == 0) hint()
        else {
            val half = puzzle.solution.size / 2
            for (m in puzzle.solution.take(half)) { game.turned[m.id] += m.by; game.release() }
            puzzle.solution.getOrNull(half)?.let { game.turned[it.id] += it.by / 2 }
        }
    }

    private var cs = 100f
    private var x0 = 0f
    private var y0 = 0f
    private fun cx(r: Ring) = x0 + r.x.toFloat() * cs
    private fun cy(r: Ring) = y0 + r.y.toFloat() * cs

    /** Follows the finger as far as nothing is in the way. */
    private fun follow(p: Float) {
        val r = puzzle.rings[grab]
        var d = p - fingerAt
        if (d > 180f) d -= 360f
        if (d < -180f) d += 360f
        fingerAt = p
        owed += d
        if (stopped) pushed += abs(d)
        while (abs(owed) >= 1f) {
            val by = if (owed > 0f) 1 else -1
            if (!game.step(grab, by)) {
                // it is stopped: the finger may go on, but turning back works at once
                owed = by * 0.9f
                if (!stopped) {
                    stopped = true
                    kick = -by * 3.5f
                    sparks(x0 + game.hitX.toFloat() * cs, y0 + game.hitY.toFloat() * cs)
                    api.sfx.jam()
                }
                break
            }
            owed -= by; came += 1; stopped = false
        }
        if (hintId == r.id && came > 20) hintId = -1
    }

    private fun letGo() {
        grab = -1
        if (came > 0) turns++
        val broken = game.release()
        if (broken.isEmpty()) {
            // a touch against a neighbour is nothing; forcing it is
            if (pushed > 25f && wrong.add("الحلقة تصطدم بغيرها.")) over = true
            return
        }
        for (id in broken) shatter(puzzle.rings[id])
        hintId = -1
        val r = puzzle.rings[broken[0]]
        praise = PRAISE[(turns + broken.size) % PRAISE.size]; praiseAt = t; val at = api.ui.solid.project(cx(r), cy(r)); praiseX = at.x.coerceIn(130f, Ui.DW - 130f); praiseY = at.y
        api.sfx.chime()
        if (game.won) { over = true; finishAt = t + 1.2f; api.sfx.win() }
    }

    override fun draw(ui: Ui, dt: Float, top: Float) {
        t += dt
        wrong.tick(dt)
        if (finishAt in 0f..t) {
            finishAt = -1f
            val spare = turns - puzzle.solution.size
            val stars = if (hints == 0 && spare <= 5) 3 else if (hints <= 1 && spare <= 14) 2 else 1
            api.win(stars, "تكسّرت كل الحلقات بعد $turns تدويرة.")
        }
        api.pill(wrong.pill)

        val barH = 108f
        val areaTop = top + 20f
        val areaH = ui.h - barH - 40f - areaTop
        ui.gradV(-ui.ox, top, ui.w, ui.h - top, Pal.hex("#47627a"), Pal.hex("#22303f"))
        // the patch of rings fills the board, with room at the sides for loose rods
        cs = minOf(680f / (x1 - x0r + 1.3f), (areaH - 10f) / (y1 - y0r + 1.3f), 230f)
        x0 = Ui.DW / 2f - cs * (x0r + x1) / 2f
        y0 = areaTop + 10f + areaH / 2f - cs * (y0r + y1) / 2f

        val s = ui.solid
        s.board(-ui.ox, top, ui.w, ui.h - barH - top, 14f, areaTop - 4f, 706f, areaTop + areaH + 22f, 17f, 40f, fov = 13f)
        val g = shapes(areaTop, areaH)
        val ptr = ui.ptr
        val p = s.pick(ptr.x, ptr.y, cs * 0.1f)
        if (ui.enabled && !over) {
            if (ptr.pressed) {
                val r = puzzle.rings.filter { game.present(it.id) }.minByOrNull { hypot(p.x - cx(it), p.y - cy(it)) }
                if (r != null && hypot(p.x - cx(r), p.y - cy(r)) < cs * 0.55f) {
                    if (game.holds(r.id)) {
                        bumpId = r.id; bumpAt = t
                        api.sfx.jam()
                        if (wrong.add("هذه الحلقة تمسك غيرها.")) over = true
                    } else {
                        grab = r.id; came = 0; owed = 0f; stopped = false; pushed = 0f
                        fingerAt = angle(p.x - cx(r), p.y - cy(r))
                        api.sfx.swap()
                    }
                }
            }
            if (grab >= 0 && (ptr.down || ptr.released)) {
                val r = puzzle.rings[grab]
                val dx = p.x - cx(r); val dy = p.y - cy(r)
                // too near the middle the direction says nothing
                if (hypot(dx, dy) > cs * 0.12f) follow(angle(dx, dy)) else if (ptr.down) fingerAt = angle(dx, dy)
            }
        }
        if (grab >= 0 && !ptr.down) letGo()
        if (hintId >= 0 && t - hintAt > 5f) hintId = -1
        kick *= maxOf(0f, 1f - dt * 12f)
        for (i in shown.indices) shown[i] += (game.turned[i] - shown[i]) * minOf(1f, dt * 28f)

        val m = Matrix4()
        s.draw(g.base, m.idt(), Pal.WHITE, shadow = false, flat = true)
        for (r in puzzle.rings) if (game.present(r.id)) {
            val since = t - bumpAt
            // one that holds others rattles
            val shake = if (r.id == bumpId && since < 0.4f) sin(since * 45f) * 5f * (1f - since / 0.4f) else 0f
            // the one in the hand is lifted a little
            val up = lifted[r.id] + ((if (r.id == grab) 1f else 0f) - lifted[r.id]) * minOf(1f, dt * 12f)
            lifted[r.id] = up
            m.idt().translate(cx(r) + shake, -cy(r), cs * (0.085f + 0.05f * up)).rotate(Vector3.Z, -(shown[r.id] + (if (r.id == grab) kick else 0f)))
            val glow = if (r.id == hintId) 0.35f + 0.35f * sin(t * 8f) else 0.28f * up
            s.draw(g.rings[r.id], m, colors[r.id], glow = glow)
            if (r.id == hintId) {
                val k = (t * 90f) % 360f * hintBy
                s.draw(g.arrow, m.idt().translate(cx(r), -cy(r), 4f).rotate(Vector3.Z, -k).translate(0f, 0f, cs * 0.03f).rotate(Vector3.X, if (hintBy > 0) 180f else 0f), Pal.GOLD, glow = 0.4f, shadow = false)
            }
        }
        s.flush()
        drawBits(ui, dt)
        val u = (t - praiseAt) / 0.95f
        if (u in 0f..1f) {
            val size = 50f * (if (u < 0.2f) 0.5f + 2.7f * u else 1.04f)
            val a = if (u > 0.7f) (1f - u) / 0.3f else 1f
            ui.text(praise, praiseX + 2f, praiseY - u * 30f + 3f, size, Pal.BLACK, Al.C, Fonts.BOLD, 0.35f * a)
            ui.text(praise, praiseX, praiseY - u * 30f, size, Pal.hex("#2f9e3f"), Al.C, Fonts.BOLD, a)
        }

        val by = ui.h - barH
        ui.rect(-ui.ox, by, ui.w, barH, Pal.PANEL)
        ui.rect(-ui.ox, by, ui.w, 2f, Pal.LINE)
        if (ui.button(24f, by + 14f, 210f, 80f, "من جديد", false, !over, icon = "restart")) restart()
        ui.text("الحلقات الباقية: " + game.left, 696f, by + 36f, 26f, Pal.INK, Al.R, Fonts.MED)
        ui.text("أدر الحلقة بإصبعك ثم اتركها", 696f, by + 74f, 23f, Pal.MUTED, Al.R, Fonts.MED)
    }

    private fun angle(dx: Float, dy: Float) = Math.toDegrees(atan2(dy, dx).toDouble()).toFloat()

    /** Neighbours never have the same colour. */
    private fun paint(): List<Color> {
        val out = ArrayList<Int>()
        for (r in puzzle.rings) {
            val used = puzzle.rings.take(out.size).filter { hypot(it.x - r.x, it.y - r.y) < 1.1 }.map { out[it.id] }
            out.add((COLORS.indices).map { (it + r.id) % COLORS.size }.first { it !in used })
        }
        return out.map { COLORS[it] }
    }

    // ---------- the solid shapes ----------
    private val lifted = FloatArray(puzzle.rings.size)

    private inner class Shapes(top: Float, high: Float) {
        private val all = ArrayList<Mesh>()
        private fun Geo.keep(): Mesh = mesh().also { all.add(it) }
        fun dispose() { for (x in all) x.dispose() }
        val base = Geo().run {
            val cy = -(top + high / 2f + 10f)
            paint(Pal.hex("#6e4a30")).surface(0.5f, 0f, 0.9f).box(360f, cy, -24f, 692f, high + 24f, 24f, 34f, 7f, 4)
            paint(Pal.hex("#4a3020")).surface(0.2f).box(360f, cy, -3f, 668f, high, 3.2f, 26f, 0.4f, 1)
            paint(Pal.hex("#dccdb0")).surface(0.2f).box(360f, cy, -3f, 663f, high - 5f, 3.7f, 24f, 1.2f, 2)
            keep()
        }
        /** A ring as it was built, about its own middle: the round bar with its opening, and rods that end in sleeves which run on the neighbours' bars. */
        val rings = puzzle.rings.map { r -> Geo().run {
            val rad = cs * RingGame.RAD.toFloat(); val th = cs * 0.052f
            val open = r.gap != Ring.NONE
            val from = if (open) (r.gap + RingGame.OPEN).toFloat() else 0f
            val sweep = if (open) 360f - 2 * RingGame.OPEN else 360f
            val n = if (open) 65 else 72
            fun a(i: Int) = Math.toRadians((from + sweep * i / (if (open) n - 1 else n)).toDouble())
            paint(Color.WHITE, 1f).surface(0.85f, 0.12f)
            tube(FloatArray(n) { cos(a(it)).toFloat() * rad }, FloatArray(n) { -sin(a(it)).toFloat() * rad }, FloatArray(n), n, th, 14, closed = !open)
            for (d in r.rods) {
                val tip = cs * RingGame.TIP.toFloat()
                put(Matrix4().setToRotation(Vector3.Z, -d.toFloat()))
                paint(Color.WHITE, 1f).surface(0.8f, 0.12f)
                tube(floatArrayOf(rad, tip - th * 0.9f), FloatArray(2), FloatArray(2), 2, th * 0.62f, 12, caps = false)
                // the sleeve lies across the rod
                put(Matrix4().setToRotation(Vector3.Z, -d.toFloat()).translate(tip, 0f, 0f).rotate(Vector3.X, 90f))
                val w = th * 1.75f; val out = th * 1.75f; val inn = th * 1.12f; val b = th * 0.3f
                lathe(floatArrayOf(inn, -w, out - b, -w, out - b * 0.3f, -w + b * 0.3f, out, -w + b, out, w - b, out - b * 0.3f, w - b * 0.3f, out - b, w, inn, w, inn, -w), 26)
                paint(Pal.hex("#f2f2f2")).surface(0.9f, 0.8f)
                lathe(floatArrayOf(out, -th * 0.3f, out * 1.045f, -th * 0.2f, out * 1.045f, th * 0.2f, out, th * 0.3f), 26)
                home()
            }
            keep()
        } }
        /** A bent arrow that lies inside a ring. */
        val arrow = Geo().run {
            paint(Color.WHITE, 1f).surface(0.5f)
            val r = cs * 0.2f; val n = 22; val w = cs * 0.03f
            tube(FloatArray(n) { cos(Math.toRadians(it * 10.0)).toFloat() * r }, FloatArray(n) { sin(Math.toRadians(it * 10.0)).toFloat() * r }, FloatArray(n) { w }, n, w, 8)
            put(Matrix4().setToRotation(Vector3.Z, 210f).translate(r, w * 1.5f, w).rotate(Vector3.X, -90f)).lathe(floatArrayOf(0f, 0f, w * 2.6f, 0f, 0f, w * 5f), 16)
            keep()
        }
    }
    private var made: Shapes? = null
    private var key = 0f
    private fun shapes(top: Float, high: Float): Shapes { if (key != cs) { made?.dispose(); made = Shapes(top, high); key = cs }; return made!! }
    override fun dispose() { made?.dispose() }

    /** A ring that comes free breaks into lumps that fall off the board. */
    private fun shatter(r: Ring) {
        val c = colors[r.id]
        val rad = cs * RingGame.RAD.toFloat()
        fun lump(wx: Float, wy: Float) {
            val at = api.ui.solid.project(wx, wy, cs * 0.1f)
            val x = at.x; val y = at.y
            val a = Math.random().toFloat() * 6.28f
            val v = cs * (0.3f + Math.random().toFloat() * 0.9f)
            bits.add(Bit(x, y, cos(a) * v, sin(a) * v - cs * 0.8f, a, (Math.random().toFloat() - 0.5f) * 14f, cs * (0.06f + 0.05f * Math.random().toFloat()),
                mix(c, if (Math.random() < 0.5) Pal.BLACK else Pal.WHITE, 0.16f), 2f, false))
        }
        for (i in 0 until 32) {
            val d = i * 360f / 32f
            if (r.gap != Ring.NONE && abs(RingGame.diff(d.toDouble(), (r.gap + shown[r.id]).toDouble())) < RingGame.OPEN) continue
            val a = Math.toRadians(d.toDouble())
            repeat(2) { lump(cx(r) + cos(a).toFloat() * rad, cy(r) + sin(a).toFloat() * rad) }
        }
        for (d in r.rods) { val a = Math.toRadians((d + shown[r.id]).toDouble()); repeat(3) { lump(cx(r) + cos(a).toFloat() * cs * 0.55f, cy(r) + sin(a).toFloat() * cs * 0.55f) } }
    }

    private fun sparks(wx: Float, wy: Float) {
        val at = api.ui.solid.project(wx, wy, cs * 0.1f)
        val x = at.x; val y = at.y
        for (i in 0 until 9) {
            val a = Math.random().toFloat() * 6.28f
            val v = cs * (0.6f + Math.random().toFloat() * 1.4f)
            bits.add(Bit(x, y, cos(a) * v, sin(a) * v, a, 0f, cs * 0.028f, if (i % 2 == 0) Pal.hex("#ffb400") else Pal.hex("#ff7a1a"), 0.35f, true))
        }
    }

    private fun drawBits(ui: Ui, dt: Float) {
        val it = bits.iterator()
        while (it.hasNext()) {
            val b = it.next()
            b.life -= dt
            if (b.life <= 0f || b.y > ui.h) { it.remove(); continue }
            if (!b.spark) b.vy += cs * 11f * dt
            b.x += b.vx * dt; b.y += b.vy * dt; b.turn += b.spin * dt
            if (b.spark) { ui.circle(b.x, b.y, b.size * (b.life / 0.35f), b.c); continue }
            // a lump with a light and a dark side
            val ux = cos(b.turn) * b.size; val uy = sin(b.turn) * b.size
            ui.line(b.x - ux, b.y - uy, b.x + ux, b.y + uy, b.size * 1.9f, mix(b.c, Pal.BLACK, 0.3f))
            ui.line(b.x - ux * 0.8f, b.y - uy * 0.8f - 1f, b.x + ux * 0.6f, b.y + uy * 0.6f - 1f, b.size * 1.3f, b.c)
        }
    }

    companion object {
        private val PRAISE = listOf("رائع!", "ممتاز!", "أحسنت!")
        private val COLORS = listOf("#d8283f", "#2f5fe0", "#4ccf22", "#f07d12", "#7a22e0", "#1fa9e0", "#18a070").map { Pal.hex(it) }
    }
}
