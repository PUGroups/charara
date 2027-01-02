package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Mesh
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.Vector3
import com.pugroups.charara.logic.J
import com.pugroups.charara.logic.Kept
import com.pugroups.charara.logic.Loom
import com.pugroups.charara.logic.LoomCfg
import com.pugroups.charara.logic.LoomGame
import com.pugroups.charara.logic.Trail
import kotlin.math.sin

/** A loom: every spool lays its thread across the whole carpet, over all that lie already. In the right order they make the carpet of the pattern. */
class LoomView(private val api: GameApi, private val cfg: LoomCfg) : GameView() {
    private val puzzle = Loom.make(cfg)
    private var game = LoomGame(puzzle)
    private val trail = Trail()
    private val w = cfg.w
    private val h = cfg.h
    private val n = puzzle.n
    private var t = 0f
    private var hints = 0
    private var over = false
    private var finishAt = -1f
    private var wonAt = -1f
    private var hintId = -1
    private var hintAt = -10f
    /** How far each thread is laid (0 to 1), how high it lies, and how its spool turns. */
    private val laid = FloatArray(n)
    private val high = FloatArray(n)
    private val roll = FloatArray(n)
    private val bits = Bits()

    init { api.title(api.level.name); api.enableHint(true) }

    private fun restart() { game = LoomGame(puzzle); trail.clear(); over = false; finishAt = -1f; wonAt = -1f; hintId = -1; api.sfx.swap() }
    override fun keep(lost: Boolean): Kept = from(trail, lost, hints, game::good)
    override fun resume(j: J) { game.resume(j); hints = j["hn"].int; trail.add(game.keep()); for ((i, x) in game.order.withIndex()) { laid[x] = 1f; high[x] = i * THICK } }

    override fun hint(): Boolean {
        if (over) return false
        hintId = game.rest().firstOrNull() ?: return false
        hintAt = t; hints++
        api.sfx.chime()
        return true
    }
    override fun demo(stage: Int) { if (stage == 0) hint() else repeat(if (stage == 1) 4 else 40) { if (!game.won) game.rest().firstOrNull()?.let { lay(it) } } }

    private fun lay(c: Int) {
        if (!game.lay(c)) { api.sfx.miss(); return }
        laid[c] = 0.001f; high[c] = (game.order.size + 1) * THICK
        if (c == hintId) hintId = -1
        api.sfx.swap()
        trail.add(game.keep())
        if (game.won) { over = true; wonAt = t + 0.5f; finishAt = t + 2.5f; api.sfx.win() } else if (game.lost) { over = true; finishAt = t + 1.2f; api.sfx.jam() }
    }

    override fun draw(ui: Ui, dt: Float, top: Float) {
        t += dt
        if (finishAt in 0f..t) {
            finishAt = -1f
            if (game.won) api.win(if (hints == 0 && game.used <= puzzle.solution.size) 3 else if (hints <= 1 && game.used <= puzzle.solution.size + 1) 2 else 1, "اكتملت السجادة بـ ${game.used} خيطًا.")
            else api.lose("انتهت الخيوط والسجادة لا تشبه النموذج.")
        }
        api.pill("الخيوط " + game.left)

        val barH = 108f
        ui.gradV(-ui.ox, top, ui.w, ui.h - top, Pal.hex("#7b4a3a"), Pal.hex("#2c1714"))
        // ---- the pattern ----
        val q = minOf(300f / w, 260f / h, 46f)
        val pw = q * w; val ph = q * h; val px = (Ui.DW - pw) / 2f; val py = top + 52f
        ui.text("النموذج", Ui.DW / 2f, top + 24f, 24f, Pal.hex("#ffe6bf"), Al.C, Fonts.MED)
        ui.rrect(px - 16f, py - 12f, pw + 32f, ph + 24f, 12f, Pal.hex("#f3e3c4"))
        ui.rrect(px - 7f, py - 5f, pw + 14f, ph + 10f, 4f, Pal.hex("#8e2f34"))
        for (y in 0 until h) for (x in 0 until w) {
            val c = COLORS[puzzle.cloth[y * w + x]]
            ui.rect(px + x * q, py + y * q, q, q, c)
            // stitches
            for (i in 0..2) ui.rect(px + x * q + q * (0.1f + 0.3f * i), py + y * q + q * 0.12f, q * 0.18f, q * 0.76f, Pal.WHITE, 0.13f)
            if (game.shows(x, y) == puzzle.cloth[y * w + x] && !over) { ui.circle(px + (x + 0.5f) * q, py + (y + 0.5f) * q, q * 0.2f, Pal.hex("#2c1714"), 0.55f); ui.circle(px + (x + 0.5f) * q, py + (y + 0.5f) * q, q * 0.13f, Pal.WHITE) }
        }

        // ---- the loom ----
        val y1 = py + ph + 22f
        val areaH = ui.h - barH - y1
        val u = minOf(650f / (w + 2.5f), areaH * 1.04f / (h + 2.6f), 118f)
        // the spools of the threads across stand on the left, those of the hanging ones below
        val x0 = (Ui.DW - u * (w + 1.2f)) / 2f + u * 1.2f
        val s = ui.solid
        s.board(-ui.ox, y1, ui.w, areaH, x0 - u * 1.75f, -u * 0.55f, x0 + u * (w + 0.55f), u * (h + 1.75f), 19f, u * 0.6f)
        val base = Matrix4().translate(x0, 0f, 0f).scale(u, u, u)
        fun spoolX(c: Int) = if (c < w) c + 0.5f else -1.05f
        fun spoolY(c: Int) = if (c < w) h + 1.05f else c - w + 0.5f

        if (ui.enabled && !over && ui.ptr.tap) {
            val f = s.pick(ui.ptr.tapX, ui.ptr.tapY, u * 0.25f); val fx = (f.x - x0) / u; val fy = f.y / u
            val c = if (fy > h + 0.25f && fy < h + 1.9f && fx >= 0f && fx < w) fx.toInt() else if (fx < -0.25f && fx > -1.9f && fy >= 0f && fy < h) w + fy.toInt() else -1
            if (c >= 0) lay(c)
        }
        if (hintId >= 0 && t - hintAt > 5f) hintId = -1

        s.draw(art.frame, base, Pal.WHITE)
        for (c in 0 until n) {
            val at = game.order.indexOf(c)
            if (at < 0) { laid[c] = 0f } else { laid[c] = minOf(1f, laid[c] + dt * 2.6f); high[c] += (at * THICK - high[c]) * minOf(1f, dt * 8f) }
            if (laid[c] > 0f && laid[c] < 1f) roll[c] += dt * 900f
            val col = COLORS[puzzle.color[c]]
            val lie = wonAt >= 0f && t > wonAt
            val g = if (lie) 0.1f * sin((t - wonAt) * 5f - c * 0.5f).coerceAtLeast(0f) else 0f
            val spin = Matrix4(base).translate(spoolX(c), -spoolY(c), 0.3f)
            if (c >= w) spin.rotate(Vector3.Z, 90f)
            spin.rotate(Vector3.X, roll[c] * (if (c < w) 1f else -1f))
            val hot = if (c == hintId) 0.35f + 0.3f * sin(t * 8f) else 0f
            s.draw(art.spool, spin, Pal.WHITE, glow = hot)
            val fat = if (at >= 0) 1f - 0.28f * laid[c] else 1f
            s.draw(art.wound, Matrix4(spin).scale(1f, fat, fat), col, glow = hot)
            if (laid[c] <= 0f) continue
            val len = if (c < w) h else w
            val ribs = len * RIBS
            val m = Matrix4(base)
            // across: from the left to the right; hanging: from below upwards
            if (c < w) m.translate(c + 0.5f, -h.toFloat(), 0.05f + high[c]).rotate(Vector3.Z, 90f) else m.translate(0f, -(c - w + 0.5f), 0.05f + high[c])
            val k = ease(laid[c])
            val band = if (c < w) art.up else art.along
            s.draw(band, m, col, glow = g, count = if (laid[c] >= 1f) -1 else maxOf(1, (ribs * k).toInt()) * (art.corners(band) / ribs))
            if (laid[c] < 1f) s.draw(art.shuttle, Matrix4(m).translate(len * k, 0f, 0.14f), Pal.WHITE)
        }
        s.flush()
        bits.draw(ui, dt)
        if (wonAt in 0f..t && (t * 10f).toInt() != ((t - dt) * 10f).toInt()) { val i = (t * 10f).toInt(); val a = s.project(x0 + (i * 7 % w + 0.5f) * u, (i * 5 % h + 0.5f) * u, u * 0.5f); bits.burst(a.x, a.y, COLORS[puzzle.color[i % n]], 6, u * 3.4f, u * 0.08f) }

        val by = ui.h - barH
        ui.rect(-ui.ox, by, ui.w, barH, Pal.PANEL)
        ui.rect(-ui.ox, by, ui.w, 2f, Pal.LINE)
        if (ui.button(24f, by + 14f, 210f, 80f, "من جديد", false, !over, icon = "restart")) restart()
        ui.text("كل خيط جديد يمر فوق ما سبقه", 696f, by + 36f, 26f, Pal.INK, Al.R, Fonts.MED)
        ui.text("المس بكرة لتنسج خيطها", 696f, by + 74f, 23f, Pal.MUTED, Al.R, Fonts.MED)
    }

    // ---------- the solid shapes; one unit is a crossing ----------
    private val art = Art()
    override fun dispose() = art.dispose()

    private inner class Art {
        private val all = ArrayList<Mesh>()
        private fun Geo.keep(): Mesh = mesh().also { all.add(it) }
        fun dispose() { for (x in all) x.dispose() }
        fun corners(m: Mesh) = m.numIndices

        /** A band of wool along +x, made of knots one behind the other, so that a part of it can be drawn. */
        private fun band(len: Int) = Geo().run {
            paint(Color.WHITE, 1f).surface(0.16f)
            for (i in 0 until len * RIBS) { val a = (i + 0.5f) / RIBS; box(a, 0f, 0f, 1f / RIBS * 0.97f, 0.93f, 0.075f, 0.055f, 0.04f, 2) }
            keep()
        }
        val along = band(w)
        val up = band(h)
        val frame = Geo().run {
            val fw = w.toFloat(); val fh = h.toFloat()
            paint(Pal.hex("#5a3222")).surface(0.1f).flat(Geo.round(fw / 2, -fh / 2, fw + 0.5f, fh + 0.5f, 0f, 0), -0.02f)
            // the bare strings of the loom
            paint(Pal.hex("#ead9b8")).surface(0.15f); for (i in 0 until w * 3) box((i + 0.5f) / 3f, -fh / 2, -0.01f, 0.07f, fh + 0.4f, 0.03f, 0f, 0f, 0)
            paint(Pal.hex("#a8703f")).surface(0.5f, 0f, 1f)
            for (y in floatArrayOf(0.34f, -fh - 0.34f)) box(fw / 2, y, -0.1f, fw + 1.1f, 0.34f, 0.42f, 0.12f, 0.06f, 3)
            for (x in floatArrayOf(-0.34f, fw + 0.34f)) box(x, -fh / 2, -0.1f, 0.34f, fh + 0.9f, 0.36f, 0.12f, 0.06f, 3)
            paint(Pal.hex("#e2b65c")).surface(0.85f, 0.7f); for (a in 0..1) for (b in 0..1) ball(0.11f, -0.34f + a * (fw + 0.68f), 0.34f - b * (fh + 0.68f), 0.33f, 14)
            keep()
        }
        /** The spool lies along the x axis. */
        val spool = Geo().run {
            paint(Pal.hex("#d9a765")).surface(0.5f, 0f, 1f)
            for (e in intArrayOf(-1, 1)) { put(Matrix4().translate(e * 0.34f, 0f, 0f).rotate(Vector3.Y, 90f * e)).lathe(floatArrayOf(0.3f, -0.05f, 0.32f, 0f, 0.3f, 0.05f, 0.14f, 0.07f, 0f, 0.07f), 26); lathe(floatArrayOf(0f, -0.05f, 0.3f, -0.05f), 26); home() }
            paint(Pal.hex("#6b4526")).surface(0.3f); for (e in intArrayOf(-1, 1)) put(Matrix4().translate(e * 0.415f, 0f, 0f).rotate(Vector3.Y, 90f * e)).flat(Geo.poly(14, 0.08f), 0f).home()
            keep()
        }
        val wound = Geo().run {
            paint(Color.WHITE, 1f).surface(0.3f).put(Matrix4().translate(-0.29f, 0f, 0f).rotate(Vector3.Y, 90f))
            val p = ArrayList<Float>(); for (i in 0..14) { p.add(0.255f - 0.018f * (i % 2)); p.add(i * 0.58f / 14f) }
            lathe(p.toFloatArray(), 24).home(); keep()
        }
        /** The shuttle that carries the thread. */
        val shuttle = Geo().run { paint(Pal.hex("#e8c184")).surface(0.6f, 0f, 1f).put(Matrix4().scale(1.9f, 1f, 0.55f)).ball(0.2f, 0f, 0f, 0f, 18).home(); keep() }
    }

    companion object {
        private const val THICK = 0.034f
        private const val RIBS = 5
        private val COLORS = listOf("#d8343a", "#f4c02e", "#1f6fd0", "#f6ead2", "#1f9a66", "#7a3fa8").map { Pal.hex(it) }
    }
}
