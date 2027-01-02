package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Mesh
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.Quaternion
import com.badlogic.gdx.math.Vector3
import com.pugroups.charara.logic.FloorCfg
import com.pugroups.charara.logic.FloorGame
import com.pugroups.charara.logic.Floors
import com.pugroups.charara.logic.J
import com.pugroups.charara.logic.Kept
import com.pugroups.charara.logic.Trail
import kotlin.math.abs
import kotlin.math.sin

/** A hall with a bare floor: the ball of colour rolls until a wall stops it and glazes every tile on its way. All tiles, with few rolls. */
class FloorView(private val api: GameApi, private val cfg: FloorCfg) : GameView() {
    private val puzzle = Floors.make(cfg)
    private var game = FloorGame(puzzle)
    private val trail = Trail()
    private val w = puzzle.w
    private val h = puzzle.h
    private var t = 0f
    private var hints = 0
    private var over = false
    private var finishAt = -1f
    private var wonAt = -1f
    private var hintDir = -1
    private var hintAt = -10f
    private val bits = Bits()

    /** The cells that the picture of the ball still has to roll over, where it is, and when each tile was painted. */
    private val path = ArrayDeque<Int>()
    private var bx = (puzzle.start % w) + 0.5f
    private var by = (puzzle.start / w) + 0.5f
    private var squash = 0f
    private var squashX = false
    private val turned = Quaternion()
    private val since = FloatArray(w * h) { -1f }
    private var px = 0f
    private var py = 0f
    private var drag = false
    private val hue = Math.floorMod(api.level.ch * 3 + api.level.ref, GLAZE.size)

    init { api.title(api.level.name); api.enableHint(true); since[puzzle.start] = 0f }

    private fun place() { bx = game.at % w + 0.5f; by = game.at / w + 0.5f; path.clear(); for (c in since.indices) since[c] = if (game.done[c]) maxOf(0f, t - 9f) else -1f }
    private fun restart() { game = FloorGame(puzzle); trail.clear(); over = false; finishAt = -1f; wonAt = -1f; hintDir = -1; place(); api.sfx.swap() }
    override fun keep(lost: Boolean): Kept = from(trail, lost, hints, game::good)
    override fun resume(j: J) { game.resume(j); hints = j["hn"].int; trail.add(game.keep()); place() }

    override fun hint(): Boolean {
        if (over) return false
        hintDir = game.rest()?.firstOrNull() ?: return false
        hintAt = t; hints++
        api.sfx.chime()
        return true
    }
    override fun demo(stage: Int) { if (stage == 0) hint() else for (d in (game.rest() ?: return).take(if (stage == 1) 4 else 99)) roll(d) }

    private fun roll(d: Int) {
        val p = game.roll(d)
        if (p.isEmpty()) { api.sfx.miss(); return }
        path.addAll(p)
        hintDir = -1
        api.sfx.swap()
        trail.add(game.keep())
        if (game.won) over = true else if (game.lost) { over = true; finishAt = t + 1.4f }
    }

    override fun draw(ui: Ui, dt: Float, top: Float) {
        t += dt
        if (finishAt in 0f..t) {
            finishAt = -1f
            if (game.won) api.win(if (hints == 0 && game.rolled <= puzzle.solution.size + 1) 3 else if (hints <= 1 && game.rolled <= puzzle.solution.size + cfg.spare / 2) 2 else 1, "اكتمل البلاط بعد ${game.rolled} دحرجات.")
            else { api.sfx.jam(); api.lose("انتهت الدحرجات وبقي بلاط بلا لون.") }
        }
        api.pill("الدحرجات " + game.left)

        val barH = 108f
        val areaH = ui.h - barH - top
        val (light, dark) = GLAZE[hue]
        ui.gradV(-ui.ox, top, ui.w, ui.h - top, mix(dark, Pal.hex("#101522"), 0.55f), mix(dark, Pal.hex("#080a12"), 0.8f))
        val u = minOf(660f / (w + 0.8f), areaH * 1.1f / (h + 1.2f), 120f)
        val x0 = (Ui.DW - u * w) / 2f
        val s = ui.solid
        s.board(-ui.ox, top, ui.w, areaH, x0 - u * 0.45f, -u * 0.45f, x0 + u * (w + 0.45f), u * (h + 0.45f), 24f, u * 0.5f)
        val base = Matrix4().translate(x0, 0f, 0f).scale(u, u, u)

        // a stroke of the finger; one long stroke with bends is several rolls
        val p = ui.ptr
        if (ui.enabled && !over) {
            if (p.pressed) { px = p.x; py = p.y; drag = p.y > top && p.y < ui.h - barH }
            if (p.down && drag) { val dx = p.x - px; val dy = p.y - py
                if (maxOf(abs(dx), abs(dy)) > 46f) { roll(if (abs(dx) > abs(dy)) (if (dx > 0f) 1 else 3) else if (dy > 0f) 2 else 0); px = p.x; py = p.y; drag = game.left > 0 && !over; if (drag) drag = false } }
        }
        if (!p.down) drag = false
        if (hintDir >= 0 && t - hintAt > 5f) hintDir = -1

        move(dt, s, x0, u)
        s.draw(art.hall, base, Pal.WHITE)
        for (c in since.indices) {
            if (!puzzle.floor[c]) continue
            val x = c % w + 0.5f; val y = c / w + 0.5f
            val a = if (since[c] < 0f) -1f else t - since[c]
            if (a < 0f) { s.draw(art.bare, Matrix4(base).translate(x, -y, 0f), Pal.WHITE, shadow = false); continue }
            // it springs up when it gets its colour; at the end a wave goes over the floor
            val pop = if (a < 0.4f) sin(a / 0.4f * 3.1416f) * 0.14f else 0f
            val wave = if (wonAt >= 0f) { val q = (t - wonAt) * 9f - abs(x - bx) - abs(y - by); if (q in 0f..3f) sin(q / 3f * 3.1416f) else 0f } else 0f
            s.draw(art.tile, Matrix4(base).translate(x, -y, pop + wave * 0.22f), if ((c % w + c / w) % 2 == 0) light else dark, glow = pop * 1.6f + wave * 0.35f, shadow = false)
        }
        // the ball
        val k = 1f - squash * 0.13f
        val m = Matrix4(base).translate(bx, -by, 0.02f + R * k)
        m.scale(if (squashX) k else 1f + squash * 0.07f, if (squashX) 1f + squash * 0.07f else k, 1f)
        m.rotate(turned)
        s.draw(art.ball, m, mix(light, Pal.WHITE, 0.1f), glow = 0.08f)
        if (hintDir >= 0) for (q in 0..2) { val f = (t * 1.3f + q / 3f) % 1f; val d = 0.6f + f * 1.1f
            s.draw(art.point, Matrix4(base).translate(bx + DX[hintDir] * d, -(by + DY[hintDir] * d), 0.5f).rotate(Vector3.Z, -90f * hintDir), Pal.GOLD, alpha = sin(f * 3.1416f), glow = 0.6f, shadow = false) }
        s.flush()
        bits.draw(ui, dt)

        val yy = ui.h - barH
        ui.rect(-ui.ox, yy, ui.w, barH, Pal.PANEL)
        ui.rect(-ui.ox, yy, ui.w, 2f, Pal.LINE)
        if (ui.button(24f, yy + 14f, 210f, 80f, "من جديد", false, !over, icon = "restart")) restart()
        ui.text("بلاط بلا لون: " + since.indices.count { puzzle.floor[it] && since[it] < 0f }, 696f, yy + 36f, 26f, Pal.INK, Al.R, Fonts.MED)
        ui.text("اسحب بإصبعك لتتدحرج الكرة", 696f, yy + 74f, 23f, Pal.MUTED, Al.R, Fonts.MED)
    }

    private fun move(dt: Float, s: Solid, x0: Float, u: Float) {
        squash = maxOf(0f, squash - dt * 6f)
        var left = dt * (15f + path.size * 0.9f)
        while (left > 0f && path.isNotEmpty()) {
            val c = path.first(); val tx = c % w + 0.5f; val ty = c / w + 0.5f
            val dx = tx - bx; val dy = ty - by; val d = abs(dx) + abs(dy)
            val go = minOf(left, d)
            if (d > 1e-4f) {
                bx += dx / d * go; by += dy / d * go
                // it turns as far as it rolls
                turned.mulLeft(Quaternion(Vector3(dy, dx, 0f).nor(), Math.toDegrees((go / R).toDouble()).toFloat())).nor()
            }
            left -= maxOf(go, 1e-4f)
            if (go >= d - 1e-4f) {
                bx = tx; by = ty; path.removeFirst()
                if (since[c] < 0f) { since[c] = t; val q = s.project(x0 + bx * u, by * u, 0f); if (path.size % 2 == 0) bits.burst(q.x, q.y, GLAZE[hue].first, 3, u * 2f, u * 0.06f) }
                val next = path.firstOrNull()
                if (next == null || (next % w + 0.5f - tx) * dy != (next / w + 0.5f - ty) * dx) { squash = 1f; squashX = abs(dx) > abs(dy); api.sfx.tick() }
                if (path.isEmpty() && game.won && wonAt < 0f) { wonAt = t; finishAt = t + 2.1f; api.sfx.win() }
            }
        }
    }

    // ---------- the solid shapes; one unit is a tile ----------
    private val art = Art()
    override fun dispose() = art.dispose()

    private inner class Art {
        private val all = ArrayList<Mesh>()
        private fun Geo.keep(): Mesh = mesh().also { all.add(it) }
        fun dispose() { for (x in all) x.dispose() }

        /** The walls: blocks of pale stone with a flat top, and a rim round the hall. */
        val hall = Geo(9000).run {
            val fw = w.toFloat(); val fh = h.toFloat()
            paint(Pal.hex("#4a3f38")).surface(0.1f).flat(Geo.round(fw / 2, -fh / 2, fw + 0.2f, fh + 0.2f, 0f, 0), -0.06f)
            paint(Pal.hex("#e6d8bd")).surface(0.3f)
            for (c in 0 until w * h) if (!puzzle.floor[c]) { val x = c % w; val y = c / w
                box(x + 0.5f, -y - 0.5f, -0.06f, 1.001f, 1.001f, 0.46f, 0f, 0.05f, 2)
                paint(Pal.hex("#cdb993")).box(x + 0.5f, -y - 0.5f, 0.395f, 0.62f, 0.62f, 0.03f, 0.08f, 0.02f, 1); paint(Pal.hex("#e6d8bd")) }
            paint(Pal.hex("#b58d5a")).surface(0.5f, 0f, 1f)
            for (y in floatArrayOf(0.2f, -fh - 0.2f)) box(fw / 2, y, -0.06f, fw + 0.8f, 0.4f, 0.52f, 0.06f, 0.06f, 2)
            for (x in floatArrayOf(-0.2f, fw + 0.2f)) box(x, -fh / 2, -0.06f, 0.4f, fh + 0.1f, 0.52f, 0.06f, 0.06f, 2)
            paint(Pal.hex("#e2b65c")).surface(0.85f, 0.7f); for (a in 0..1) for (b in 0..1) ball(0.13f, -0.2f + a * (fw + 0.4f), 0.2f - b * (fh + 0.4f), 0.48f, 14)
            keep()
        }
        val bare = Geo().run { paint(Pal.hex("#a89f92")).surface(0.15f).box(0f, 0f, -0.06f, 0.95f, 0.95f, 0.07f, 0.05f, 0.015f, 1); keep() }
        /** A glazed tile with a star of eight points. */
        val tile = Geo().run {
            paint(Color.WHITE, 1f).surface(0.92f).box(0f, 0f, -0.06f, 0.96f, 0.96f, 0.1f, 0.05f, 0.022f, 2)
            paint(Color.WHITE, 0.35f).surface(0.9f); for (q in 0..1) put(Matrix4().translate(0f, 0f, 0.0415f + q * 0.0008f).rotate(Vector3.Z, 45f * q)).flat(Geo.round(0f, 0f, 0.5f, 0.5f, 0f, 0), 0f).home()
            paint(Color.WHITE, 1f).surface(0.9f); for (q in 0..1) put(Matrix4().translate(0f, 0f, 0.0435f + q * 0.0008f).rotate(Vector3.Z, 45f * q)).flat(Geo.round(0f, 0f, 0.3f, 0.3f, 0f, 0), 0f).home()
            keep()
        }
        val ball = Geo().run {
            paint(Color.WHITE, 1f).surface(0.95f).ball(R, 0f, 0f, 0f, 30)
            // bands round it show how it rolls
            paint(Pal.WHITE).surface(0.9f)
            for (q in 0..2) { val m = Matrix4(); when (q) { 1 -> m.rotate(Vector3.X, 90f); 2 -> m.rotate(Vector3.Y, 90f) }; put(m).lathe(floatArrayOf(R * 0.995f, -0.035f, R + 0.006f, -0.02f, R + 0.006f, 0.02f, R * 0.995f, 0.035f), 36).home() }
            keep()
        }
        /** An arrow head towards +y. */
        val point = Geo().run { paint(Color.WHITE, 1f).surface(0.3f).flat(floatArrayOf(-0.2f, -0.14f, 0.2f, -0.14f, 0f, 0.2f), 0f); keep() }
    }

    companion object {
        private const val R = 0.36f
        private val DX = intArrayOf(0, 1, 0, -1)
        private val DY = intArrayOf(-1, 0, 1, 0)
        private val GLAZE = listOf("#2fb9d6" to "#1a78b8", "#f2a03d" to "#d9602b", "#4fc07a" to "#1f8a5e", "#e8688f" to "#b8336a", "#9a7be0" to "#6242b8", "#f0c84a" to "#cf9420").map { Pal.hex(it.first) to Pal.hex(it.second) }
    }
}
