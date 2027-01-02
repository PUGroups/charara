package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Mesh
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.Vector3
import com.pugroups.charara.logic.J
import com.pugroups.charara.logic.Kept
import com.pugroups.charara.logic.LockCfg
import com.pugroups.charara.logic.LockGame
import com.pugroups.charara.logic.Locks
import com.pugroups.charara.logic.Trail
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** The round door of a treasury: rings with a gap each are turned with the finger until the gaps stand in a row and the key falls through. A ring may turn others with it. */
class LockView(private val api: GameApi, private val cfg: LockCfg) : GameView() {
    private val puzzle = Locks.make(cfg)
    private var game = LockGame(puzzle)
    private val trail = Trail()
    private val n = cfg.rings
    private val step = 360f / cfg.steps
    private var t = 0f
    private var hints = 0
    private var over = false
    private var finishAt = -1f
    private var wonAt = -1f
    private var hintRing = -1
    private var hintBy = 1
    private var hintAt = -10f
    /** Where each ring is going and where it is, in degrees to the right. */
    private val goal = FloatArray(n) { game.at[it] * step }
    private val now = FloatArray(n) { goal[it] }
    private val glow = FloatArray(n)
    private var held = -1
    private var last = 0f
    private var pulled = 0f
    private val bits = Bits()

    init { api.title(api.level.name); api.enableHint(true) }

    private fun restart() {
        game = LockGame(puzzle); trail.clear(); over = false; finishAt = -1f; wonAt = -1f; hintRing = -1; held = -1
        // by the shortest way back
        for (r in 0 until n) { val g = game.at[r] * step; goal[r] = g + 360f * Math.round((goal[r] - g) / 360f) }
        api.sfx.swap()
    }
    override fun keep(lost: Boolean): Kept = from(trail, lost, hints, game::good)
    override fun resume(j: J) { game.resume(j); hints = j["hn"].int; trail.add(game.keep()); for (r in 0 until n) { goal[r] = game.at[r] * step; now[r] = goal[r] } }

    override fun hint(): Boolean {
        if (over) return false
        val m = game.next() ?: return false
        hintRing = m.first; hintBy = m.second; hintAt = t; hints++
        api.sfx.chime()
        return true
    }
    override fun demo(stage: Int) { if (stage == 0) hint() else repeat(if (stage == 1) 2 else 40) { game.next()?.let { turn(it.first, it.second) } } }

    private fun turn(r: Int, by: Int) {
        if (!game.turn(r, by)) return
        for (b in 0 until n) { val p = game.pull(r, b); if (p != 0) { goal[b] += by * p * step; glow[b] = 1f } }
        if (r == hintRing) hintRing = -1
        api.sfx.tick()
        trail.add(game.keep())
        if (game.won) { over = true; wonAt = t; finishAt = t + 2.7f; api.sfx.win() } else if (game.lost) { over = true; finishAt = t + 1f; api.sfx.jam() }
    }

    override fun draw(ui: Ui, dt: Float, top: Float) {
        t += dt
        if (finishAt in 0f..t) {
            finishAt = -1f
            if (game.won) api.win(if (hints == 0 && game.turned <= puzzle.least + 1) 3 else if (hints <= 1 && game.turned <= puzzle.least + cfg.spare / 2) 2 else 1, "انفتحت الخزنة بعد ${game.turned} لفّات.")
            else api.lose("انتهت اللفّات والخزنة ما زالت مقفلة.")
        }
        api.pill("اللفّات " + game.left)

        val barH = 108f
        val areaH = ui.h - barH - top
        ui.gradV(-ui.ox, top, ui.w, ui.h - top, Pal.hex("#3a2c4a"), Pal.hex("#150f1f"))
        val big = CORE + n * WIDE + 0.55f
        val u = 660f / (2f * big)
        val cx = Ui.DW / 2f; val cy = big * u
        val s = ui.solid
        s.board(-ui.ox, top, ui.w, areaH, cx - (big + 0.25f) * u, -u * 1.15f, cx + (big + 0.25f) * u, (2f * big + 0.25f) * u, 20f, u * 0.5f)
        val base = Matrix4().translate(cx, -cy, 0f).scale(u, u, u)

        // the finger on a ring
        val p = ui.ptr
        val f = s.pick(p.x, p.y, u * 0.4f); val fx = (f.x - cx) / u; val fy = (cy - f.y) / u
        val far = hypot(fx, fy); val a = Math.toDegrees(atan2(fx, fy).toDouble()).toFloat()
        if (ui.enabled && !over) {
            if (p.pressed) { held = if (far < CORE || far > CORE + n * WIDE) -1 else ((far - CORE) / WIDE).toInt().coerceIn(0, n - 1); last = a; pulled = 0f }
            else if (held >= 0 && p.down) {
                pulled += ((a - last) % 360f + 540f) % 360f - 180f; last = a
                while (held >= 0 && abs(pulled) > step * 0.6f) { val by = if (pulled > 0f) 1 else -1; pulled -= by * step; turn(held, by); if (over) held = -1 }
            }
        }
        if (!p.down || over) { held = -1; pulled = 0f }
        if (hintRing >= 0 && t - hintAt > 6f) hintRing = -1

        s.draw(art.door, base, Pal.WHITE)
        val open = if (wonAt < 0f) 0f else ease(((t - wonAt - 0.9f) / 0.7f).coerceIn(0f, 1f))
        for (r in 0 until n) {
            now[r] += (goal[r] - now[r]) * minOf(1f, dt * 14f)
            glow[r] = maxOf(0f, glow[r] - dt * 2.4f)
            // the rings that hang on the held one lean a little with it
            val lean = if (held >= 0) game.pull(held, r) * pulled.coerceIn(-step * 0.5f, step * 0.5f) else 0f
            val g = glow[r] * 0.22f + (if (r == hintRing) 0.2f + 0.2f * sin(t * 8f) else 0f) + (if (held >= 0 && r == held) 0.1f else 0f) + (if (wonAt >= 0f) 0.15f else 0f)
            s.draw(art.rings[r], Matrix4(base).rotate(Vector3.Z, -(now[r] + lean)), Pal.WHITE, glow = g)
        }
        if (hintRing >= 0) {
            val r = CORE + (hintRing + 0.5f) * WIDE
            for (k in 0..2) { val w = ((t * 0.9f + k / 3f) % 1f); val deg = hintBy * (14f + w * 62f)
                s.draw(art.pointer, Matrix4(base).rotate(Vector3.Z, -deg).translate(0f, r, 0.47f).rotate(Vector3.Z, -90f * hintBy), Pal.WHITE, alpha = sin(w * 3.1416f), glow = 0.6f, shadow = false) }
        }
        // the treasure behind the two halves of the middle
        s.draw(art.hollow, base, Pal.WHITE)
        if (open > 0f) s.draw(art.gem, Matrix4(base).translate(0f, 0f, 0.1f + 0.75f * open).rotate(Vector3.Z, t * 70f).scale(0.4f + 0.75f * open, 0.4f + 0.75f * open, 0.4f + 0.75f * open), Pal.hex("#ff4f7f"), glow = 0.25f + 0.2f * sin(t * 6f))
        for (e in intArrayOf(-1, 1)) s.draw(art.half, Matrix4(base).rotate(Vector3.Z, if (e < 0) 180f else 0f).translate(open * 0.8f, 0f, -0.48f * minOf(1f, open * 4f)), Pal.WHITE)
        // the key waits above and falls through the gaps
        val fall = if (wonAt < 0f) 0f else ((t - wonAt - 0.15f) / 0.6f).coerceIn(0f, 1f)
        val ky = Kit.lerp(big + 0.15f + 0.05f * sin(t * 2.4f), 0.35f, fall * fall)
        if (open < 0.9f) s.draw(art.key, Matrix4(base).translate(0f, ky, 0.36f).scale(1f - open, 1f - open, 1f - open), Pal.WHITE, glow = 0.1f + 0.15f * sin(t * 4f))
        s.flush()
        bits.draw(ui, dt)
        if (wonAt >= 0f && t - wonAt > 1.2f && t - dt - wonAt <= 1.2f) { val q = s.project(cx, cy, u * 0.5f); bits.burst(q.x, q.y, Pal.GOLD, 40, u * 7f, u * 0.13f); api.sfx.chime() }

        val by = ui.h - barH
        ui.rect(-ui.ox, by, ui.w, barH, Pal.PANEL)
        ui.rect(-ui.ox, by, ui.w, 2f, Pal.LINE)
        if (ui.button(24f, by + 14f, 210f, 80f, "من جديد", false, !over, icon = "restart")) restart()
        ui.text("الفتحات المصطفّة: ${game.at.count { it == 0 }} من $n", 696f, by + 36f, 26f, Pal.INK, Al.R, Fonts.MED)
        ui.text("أدر الحلقات حتى يمر المفتاح", 696f, by + 74f, 23f, Pal.MUTED, Al.R, Fonts.MED)
    }

    // ---------- the solid shapes; the middle of the door is at the origin ----------
    private val art = Art()
    override fun dispose() = art.dispose()

    private inner class Art {
        private val all = ArrayList<Mesh>()
        private fun Geo.keep(): Mesh = mesh().also { all.add(it) }
        fun dispose() { for (x in all) x.dispose() }
        private val brass = Pal.hex("#dcae4f")
        private val big = CORE + n * WIDE

        val door = Geo().run {
            paint(Pal.hex("#4d5566")).surface(0.6f, 0.45f).lathe(floatArrayOf(big + 0.52f, -0.3f, big + 0.52f, 0.28f, big + 0.44f, 0.38f, big + 0.14f, 0.38f, big + 0.06f, 0.3f, big + 0.06f, -0.05f), 72)
            paint(Pal.hex("#20242f")).surface(0.3f).flat(Geo.poly(64, big + 0.1f), -0.04f)
            // the groove in which the key falls
            paint(Pal.hex("#ffd76a")).surface(0.3f, 0f, 0f, 0.5f).flat(Geo.round(0f, big / 2f, GAPW * 0.5f, big, 0f, 0), -0.03f)
            for (i in 0 until 16) { val a = (PI / 8 * i + PI / 16).toFloat(); put(cos(a) * (big + 0.29f), sin(a) * (big + 0.29f), 0.37f).paint(brass).surface(0.85f, 0.7f).lathe(floatArrayOf(0.1f, 0f, 0.09f, 0.06f, 0f, 0.1f), 14).home() }
            keep()
        }
        /** A ring with a gap at the top, its own gem opposite, a stud for each place, and next to the gap a gem for every ring that it turns. */
        val rings: List<Mesh> = (0 until n).map { r -> Geo().run {
            val i = CORE + r * WIDE + 0.035f; val o = CORE + (r + 1) * WIDE - 0.035f; val m = (i + o) / 2f
            val cut = Math.toDegrees(asin(GAPW / 2f / m).toDouble()).toFloat()
            paint(Pal.hex(METAL[r])).surface(0.8f, 0.6f).lathe(floatArrayOf(o, 0f, o, 0.3f, o - 0.02f, 0.345f, o - 0.06f, 0.36f, i + 0.06f, 0.36f, i + 0.02f, 0.345f, i, 0.3f, i, 0f), 84, 90f + cut, 360f - 2f * cut)
            for (e in intArrayOf(-1, 1)) { val w = Math.toRadians((90f + e * cut).toDouble()); val c = cos(w).toFloat(); val k = sin(w).toFloat(); val nx = k * -e * -1f; val ny = -c * -e * -1f
                val q = intArrayOf(vert(c * i, k * i, 0f, nx, ny, 0f), vert(c * o, k * o, 0f, nx, ny, 0f), vert(c * o, k * o, 0.34f, nx, ny, 0f), vert(c * i, k * i, 0.34f, nx, ny, 0f))
                face(q[0], q[1], q[2], q[3]); face(q[3], q[2], q[1], q[0]) }
            // an engraved line along the ring
            paint(Pal.hex(DEEP[r])).surface(0.5f, 0.3f).lathe(floatArrayOf(m + 0.05f, 0.358f, m + 0.05f, 0.366f, m - 0.05f, 0.366f, m - 0.05f, 0.358f), 84, 90f + cut + 4f, 352f - 2f * cut)
            paint(brass).surface(0.85f, 0.7f)
            for (k in 1 until cfg.steps) { val a = Math.toRadians(90.0 + k * step); put(cos(a).toFloat() * m, sin(a).toFloat() * m, 0.35f).lathe(floatArrayOf(0.085f, 0f, 0.07f, 0.05f, 0f, 0.075f), 14).home() }
            // the gems that tell which rings go along; one that goes the other way sits on the left of the gap
            var right = 0; var left = 0
            for (b in 0 until n) { val p = puzzle.link[r * n + b]; if (p == 0) continue
                val d = cut + 0.24f / m * 57.3f + (if (p > 0) right++ else left++) * 0.33f / m * 57.3f
                val a = Math.toRadians(90.0 - p * d)
                put(cos(a).toFloat() * m, sin(a).toFloat() * m, 0.35f); paint(Pal.hex("#2a2130")).surface(0.5f).lathe(floatArrayOf(0.155f, 0f, 0.14f, 0.05f, 0f, 0.05f), 16)
                paint(Pal.hex(GEM[b])).surface(0.95f, 0f, 0f, 0.35f).lathe(floatArrayOf(0.115f, 0.04f, 0.1f, 0.1f, 0.05f, 0.14f, 0f, 0.14f), 6).home() }
            put(0f, -m, 0.35f); paint(Pal.hex("#2a2130")).surface(0.5f).lathe(floatArrayOf(0.25f, 0f, 0.23f, 0.07f, 0f, 0.07f), 24)
            paint(Pal.hex(GEM[r])).surface(0.95f, 0f, 0f, 0.35f).lathe(floatArrayOf(0.19f, 0.06f, 0.17f, 0.14f, 0.09f, 0.2f, 0f, 0.2f), 8).home()
            keep()
        } }
        val hollow = Geo().run { paint(Pal.hex("#0f0b16")).surface(0.3f).flat(Geo.poly(40, CORE), 0.01f); paint(Pal.hex("#ffcf5a")).surface(0.7f, 0.6f, 0f, 0.2f); for (i in 0 until 14) { val a = i * 2.4f; val r = 0.14f * kotlin.math.sqrt(i.toFloat()); put(Matrix4().translate(cos(a) * r, sin(a) * r, 0.02f + 0.02f * (i % 3)).rotate(Vector3.X, 12f * (i % 3 - 1))).lathe(floatArrayOf(0.15f, 0f, 0.15f, 0.035f, 0f, 0.035f), 18).home() }; keep() }
        /** The right half of the disc in the middle, with half a keyhole. */
        val half = Geo().run {
            paint(brass).surface(0.85f, 0.65f).lathe(floatArrayOf(CORE - 0.05f, 0.12f, CORE - 0.05f, 0.36f, CORE - 0.13f, 0.42f, 0f, 0.42f), 30, -90f, 180f)
            paint(Pal.hex("#8a6425")).surface(0.6f, 0.5f).lathe(floatArrayOf(0.62f, 0.418f, 0.6f, 0.45f, 0.54f, 0.45f, 0.52f, 0.418f), 30, -90f, 180f)
            paint(Pal.hex("#1a1420")).surface(0.3f).lathe(floatArrayOf(0.14f, 0.424f, 0f, 0.424f), 16, -90f, 180f); box(0.05f, -0.2f, 0.36f, 0.1f, 0.3f, 0.066f, 0f, 0f, 0)
            keep()
        }
        val key = Geo().run {
            paint(Pal.hex("#ffd35c")).surface(0.9f, 0.7f)
            val k = 21; tube(FloatArray(k) { cos(it * 2f * PI.toFloat() / (k - 1)) * 0.2f }, FloatArray(k) { 0.5f + sin(it * 2f * PI.toFloat() / (k - 1)) * 0.2f }, FloatArray(k) { 0.08f }, k, 0.06f, 8)
            tube(FloatArray(2), floatArrayOf(0.32f, -0.42f), floatArrayOf(0.08f, 0.08f), 2, 0.055f, 8)
            box(0.1f, -0.36f, 0.03f, 0.16f, 0.07f, 0.1f, 0f, 0.015f, 1); box(0.08f, -0.22f, 0.03f, 0.12f, 0.06f, 0.1f, 0f, 0.015f, 1)
            keep()
        }
        val gem = Geo().run { paint(Color.WHITE, 1f).surface(1f, 0f, 0f, 0.1f).lathe(floatArrayOf(0f, -0.38f, 0.42f, 0.05f, 0.3f, 0.26f, 0f, 0.26f), 8); keep() }
        /** A flat arrow head towards +y. */
        val pointer = Geo().run { paint(Color.WHITE, 1f).surface(0.3f).flat(floatArrayOf(-0.17f, -0.12f, 0.17f, -0.12f, 0f, 0.2f), 0f); keep() }
    }

    companion object {
        private const val CORE = 1.05f
        private const val WIDE = 0.84f
        private const val GAPW = 0.5f
        private val METAL = listOf("#c9a25a", "#7f93ad", "#b9764a", "#6f9a86", "#9a82b4")
        private val DEEP = listOf("#8a6a30", "#4f6078", "#7c4a2a", "#456a58", "#665080")
        private val GEM = listOf("#ffd21a", "#3b9bff", "#ff5a3c", "#2fd46c", "#c05cff")
    }
}
