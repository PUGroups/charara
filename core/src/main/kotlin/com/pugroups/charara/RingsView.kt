package com.pugroups.charara

import com.pugroups.charara.logic.Kept
import com.pugroups.charara.logic.Keep
import com.pugroups.charara.logic.J
import com.badlogic.gdx.graphics.Color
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
        praise = PRAISE[(turns + broken.size) % PRAISE.size]; praiseAt = t; praiseX = cx(r).coerceIn(130f, Ui.DW - 130f); praiseY = cy(r)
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
        ui.rrect(14f, areaTop, 692f, areaH + 20f, 30f, Pal.hex("#f6ead2"))
        // the patch of rings fills the board, with room at the sides for loose rods
        cs = minOf(680f / (x1 - x0r + 1.3f), (areaH - 10f) / (y1 - y0r + 1.3f), 230f)
        x0 = Ui.DW / 2f - cs * (x0r + x1) / 2f
        y0 = areaTop + 10f + areaH / 2f - cs * (y0r + y1) / 2f

        val p = ui.ptr
        if (ui.enabled && !over) {
            if (p.pressed) {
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
            if (grab >= 0 && (p.down || p.released)) {
                val r = puzzle.rings[grab]
                val dx = p.x - cx(r); val dy = p.y - cy(r)
                // too near the middle the direction says nothing
                if (hypot(dx, dy) > cs * 0.12f) follow(angle(dx, dy)) else if (p.down) fingerAt = angle(dx, dy)
            }
        }
        if (grab >= 0 && !p.down) letGo()
        if (hintId >= 0 && t - hintAt > 5f) hintId = -1
        kick *= maxOf(0f, 1f - dt * 12f)
        for (i in shown.indices) shown[i] += (game.turned[i] - shown[i]) * minOf(1f, dt * 28f)

        val rad = cs * RingGame.RAD.toFloat()
        val th = cs * 0.1f
        val live = puzzle.rings.filter { game.present(it.id) }
        fun turnOf(r: Ring) = shown[r.id] + (if (r.id == grab) kick else 0f)
        fun shake(r: Ring) = if (r.id == bumpId && t - bumpAt < 0.4f) sin((t - bumpAt) * 45f) * 6f * (1f - (t - bumpAt) / 0.4f) else 0f

        for (r in live) {
            val x = cx(r) + shake(r); val y = cy(r)
            val g = if (r.gap == Ring.NONE) -1000f else r.gap + turnOf(r)
            arc(ui, x + 3f, y + 8f, rad, th, Pal.BLACK, 0.1f, g)
        }
        for (r in live) {
            val x = cx(r) + shake(r); val y = cy(r)
            val c = colors[r.id]
            val g = if (r.gap == Ring.NONE) -1000f else r.gap + turnOf(r)
            for (d in r.rods) rod(ui, x, y, d + turnOf(r), rad, th, c, r.id == grab)
            if (r.id == hintId) arc(ui, x, y, rad, th * (1.7f + 0.25f * sin(t * 8f)), Pal.GOLD, 1f, g)
            if (r.id == grab) arc(ui, x, y, rad, th * 1.36f, GLOW, 1f, g)
            arc(ui, x, y, rad, th, mix(c, Pal.BLACK, 0.42f), 1f, g)
            arc(ui, x, y, rad, th * 0.8f, mix(c, Pal.BLACK, 0.12f), 1f, g)
            arc(ui, x - th * 0.05f, y - th * 0.08f, rad, th * 0.5f, c, 1f, g)
            arc(ui, x - th * 0.08f, y - th * 0.16f, rad, th * 0.16f, mix(c, Pal.WHITE, 0.55f), 1f, g)
            if (r.id == hintId) arrow(ui, x, y, rad * 0.52f, th * 0.5f)
        }
        // the clips, over the rims they close on
        for (r in live) for (d in r.rods) clip(ui, cx(r) + shake(r), cy(r), d + turnOf(r), th, colors[r.id], r.id == grab)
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

    private fun rod(ui: Ui, x: Float, y: Float, deg: Float, rad: Float, th: Float, c: Color, lit: Boolean) {
        val a = Math.toRadians(deg.toDouble())
        val ux = cos(a).toFloat(); val uy = sin(a).toFloat()
        val far = cs * RingGame.TIP.toFloat()
        if (lit) ui.line(x + ux * rad, y + uy * rad, x + ux * far, y + uy * far, th * 0.95f, GLOW)
        ui.line(x + ux * rad, y + uy * rad, x + ux * far, y + uy * far, th * 0.62f, mix(c, Pal.BLACK, 0.42f))
        ui.line(x + ux * rad, y + uy * rad, x + ux * far, y + uy * far, th * 0.4f, c)
    }

    /** The clip at the end of a rod: a block across it. */
    private fun clip(ui: Ui, x: Float, y: Float, deg: Float, th: Float, c: Color, lit: Boolean) {
        val a = Math.toRadians(deg.toDouble())
        val ux = cos(a).toFloat(); val uy = sin(a).toFloat()
        val mx = x + ux * cs * RingGame.TIP.toFloat(); val my = y + uy * cs * RingGame.TIP.toFloat()
        fun block(half: Float, w: Float, col: Color, off: Float = 0f) =
            ui.line(mx + uy * half + ux * off, my - ux * half + uy * off, mx - uy * half + ux * off, my + ux * half + uy * off, w, col)
        if (lit) block(th * 0.98f, th * 1.5f, GLOW)
        block(th * 0.82f, th * 1.18f, mix(c, Pal.BLACK, 0.45f))
        block(th * 0.7f, th * 0.94f, mix(c, Pal.BLACK, 0.08f))
        block(th * 0.7f, th * 0.26f, mix(c, Pal.WHITE, 0.4f), -th * 0.22f)
    }

    /** Which way to turn it: a bent arrow inside the ring. */
    private fun arrow(ui: Ui, x: Float, y: Float, r: Float, w: Float) {
        val c = Pal.hex("#b9741a")
        var px = 0f; var py = 0f
        for (i in 0..14) {
            val a = Math.toRadians((-90 + hintBy * (-70 + i * 10)).toDouble())
            val nx = x + cos(a).toFloat() * r; val ny = y + sin(a).toFloat() * r
            if (i > 0) { ui.line(px, py, nx, ny, w, c); ui.circle(nx, ny, w / 2f, c) }
            px = nx; py = ny
        }
        val a = Math.toRadians((-90 + hintBy * 70).toDouble())
        val tx = -sin(a).toFloat() * hintBy; val ty = cos(a).toFloat() * hintBy
        val ox = cos(a).toFloat(); val oy = sin(a).toFloat()
        for (s in intArrayOf(-1, 1)) ui.line(px + tx * w, py + ty * w, px - tx * w * 1.4f + ox * w * 2f * s, py - ty * w * 1.4f + oy * w * 2f * s, w, c)
    }

    /** A ring that comes free breaks into lumps that fall off the board. */
    private fun shatter(r: Ring) {
        val c = colors[r.id]
        val rad = cs * RingGame.RAD.toFloat()
        fun lump(x: Float, y: Float) {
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

    private fun sparks(x: Float, y: Float) {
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

    /** A ring of thickness `th`, open around `gapDeg` (below -500: closed), with rounded ends. */
    private fun arc(ui: Ui, x: Float, y: Float, rad: Float, th: Float, c: Color, a: Float, gapDeg: Float) {
        val open = gapDeg > -500f
        // the round ends reach a little into the gap
        val from = if (open) gapDeg + RingGame.OPEN else 0f
        val sweep = if (open) 360f - 2 * RingGame.OPEN else 360f
        val steps = (sweep / 6f).toInt()
        var px = 0f
        var py = 0f
        for (i in 0..steps) {
            val ang = Math.toRadians((from + sweep * i / steps).toDouble())
            val nx = x + cos(ang).toFloat() * rad
            val ny = y + sin(ang).toFloat() * rad
            if (i > 0) ui.line(px, py, nx, ny, th, c, a)
            // the joints of the pieces; drawn solid only, so a shadow does not look beaded
            if (a >= 0.99f || i == 0 || i == steps) ui.circle(nx, ny, th / 2f, c, a)
            px = nx; py = ny
        }
    }

    companion object {
        private val GLOW: Color = Pal.hex("#37e0d0")
        private val PRAISE = listOf("رائع!", "ممتاز!", "أحسنت!")
        private val COLORS = listOf("#d8283f", "#2f5fe0", "#4ccf22", "#f07d12", "#7a22e0", "#1fa9e0", "#18a070").map { Pal.hex(it) }
    }
}
