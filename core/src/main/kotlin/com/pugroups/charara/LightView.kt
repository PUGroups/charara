package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Mesh
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.Vector3
import com.pugroups.charara.logic.J
import com.pugroups.charara.logic.Kept
import com.pugroups.charara.logic.LightCfg
import com.pugroups.charara.logic.LightGame
import com.pugroups.charara.logic.LightGen
import com.pugroups.charara.logic.LightTrace
import com.pugroups.charara.logic.Lit
import com.pugroups.charara.logic.Trail
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** A dark hall with lanterns: coloured light falls in, a touch turns a mirror, and every lantern wants light of its own colour. The turns are numbered. */
class LightView(private val api: GameApi, private val cfg: LightCfg) : GameView() {
    private val puzzle = LightGen.make(cfg)
    private var game = LightGame(puzzle)
    private val trail = Trail()
    private var t = 0f
    private var hints = 0
    private var over = false
    private var finishAt = -1f
    private var hintId = -1
    private var hintAt = -10f
    private val turn = FloatArray(puzzle.kind.size) { angle(it) }
    private val shine = FloatArray(puzzle.kind.size)
    private val bits = Bits()
    /** How far each piece of light has come, in cells, by where it starts. */
    private var grown = HashMap<Long, Float>()

    private fun angle(c: Int) = if (game.way[c] == 0) 45f else -45f

    init { api.title(api.level.name); api.enableHint(true) }

    private fun restart() {
        game = LightGame(puzzle); trail.clear(); over = false; finishAt = -1f; hintId = -1; grown.clear()
        api.sfx.swap()
    }
    override fun keep(lost: Boolean): Kept = from(trail, lost, hints, game::good)
    override fun resume(j: J) { game.resume(j); hints = j["hn"].int; trail.add(game.keep()); for (c in turn.indices) turn[c] = angle(c) }

    override fun hint(): Boolean {
        if (over) return false
        hintId = game.way()?.firstOrNull() ?: return false
        hintAt = t; hints++; api.sfx.chime()
        return true
    }
    override fun demo(stage: Int) { if (stage == 0) hint() else for (c in (game.way() ?: return).take(stage * 2)) tap(c) }

    private fun tap(c: Int) {
        val before = puzzle.lamps.count { game.trace.got[it] == puzzle.color[it] }
        if (!game.turn(c)) return
        if (c == hintId) hintId = -1
        trail.add(game.keep())
        if (puzzle.lamps.count { game.trace.got[it] == puzzle.color[it] } > before) api.sfx.chime() else api.sfx.tick()
        if (game.won) { over = true; finishAt = t + 2f; api.sfx.win() } else if (game.lost) { over = true; finishAt = t + 1.1f; api.sfx.jam() }
    }

    override fun draw(ui: Ui, dt: Float, top: Float) {
        t += dt
        if (finishAt in 0f..t) {
            finishAt = -1f
            if (game.won) api.win(if (hints == 0 && game.turned <= puzzle.least) 3 else if (hints <= 1 && game.turned <= puzzle.least + 2) 2 else 1, "أضاءت كل الفوانيس بعد ${game.turned} تدويرات.")
            else api.lose("انتهت التدويرات وما زالت فوانيس مطفأة.")
        }
        api.pill("التدويرات " + game.left)

        val barH = 108f
        val w = cfg.w; val h = cfg.h
        val areaH = ui.h - barH - top
        ui.gradV(-ui.ox, top, ui.w, ui.h - top, Pal.hex("#1b2340"), Pal.hex("#0b0f1f"))
        val cs = minOf(660f / (w + 0.5f), areaH * 1.12f / (h + 1f))
        val x0 = (Ui.DW - cs * w) / 2f
        val s = ui.solid
        s.board(-ui.ox, top, ui.w, areaH, x0 - cs * 0.34f, -cs * 0.34f, x0 + cs * (w + 0.34f), cs * (h + 0.34f), 27f, cs * 0.9f)
        val base = Matrix4().translate(x0, 0f, 0f).scale(cs, cs, cs)
        fun at(c: Int, z: Float = 0f) = Matrix4(base).translate(c % w + 0.5f, -(c / w + 0.5f), z)

        if (ui.enabled && !over && ui.ptr.tap) {
            // a finger points at the foot of a mirror or at its pane
            val hit = floatArrayOf(0.1f, 0.4f).map { z -> s.pick(ui.ptr.tapX, ui.ptr.tapY, cs * z).let { ((it.x - x0) / cs) to (it.y / cs) } }
            val c = hit.mapNotNull { (x, y) -> if (x < 0f || y < 0f || x >= w || y >= h) null else y.toInt() * w + x.toInt() }.firstOrNull { it in puzzle.turnable }
            if (c != null) tap(c)
        }
        if (hintId >= 0 && t - hintAt > 5f) hintId = -1

        s.draw(art.floor, base, Pal.WHITE, shadow = false, flat = true)
        s.draw(art.wall, base, Pal.WHITE)
        for (c in puzzle.kind.indices) {
            turn[c] += (angle(c) - turn[c]) * minOf(1f, dt * 14f)
            when (puzzle.kind[c]) {
                Lit.MIRROR, Lit.GLASS -> {
                    val g = if (c == hintId) 0.4f + 0.4f * sin(t * 8f) else 0f
                    s.draw(art.foot, at(c), Pal.WHITE, glow = g)
                    val m = at(c).rotate(Vector3.Z, turn[c])
                    if (puzzle.kind[c] == Lit.MIRROR) s.draw(art.mirror, m, Pal.WHITE, glow = g + (if (game.trace.lit[c] != 0) 0.12f else 0f))
                    else { s.draw(art.frame, m, Pal.WHITE, glow = g); s.draw(art.pane, m, Pal.hex("#9fe6ff"), alpha = 0.42f, glow = 0.35f, shadow = false) }
                }
                Lit.WALL -> s.draw(art.block, at(c), Pal.WHITE)
                Lit.SOURCE -> s.draw(art.source, at(c).rotate(Vector3.Z, -90f * puzzle.dir[c]), COLORS[puzzle.color[c]], glow = 0.25f + 0.1f * sin(t * 3f))
                Lit.LAMP -> {
                    val on = arrived(c)
                    shine[c] += ((if (on) 1f else 0f) - shine[c]) * minOf(1f, dt * 7f)
                    val col = COLORS[puzzle.color[c]]
                    val k = shine[c]
                    s.draw(art.halo, at(c, 0.012f).scale(0.75f + 0.5f * k + 0.05f * sin(t * 4f + c), 0.75f + 0.5f * k + 0.05f * sin(t * 4f + c), 1f), col, alpha = 0.16f + 0.5f * k, glow = k, shadow = false)
                    val hop = at(c).scale(1f + 0.1f * k, 1f + 0.1f * k, 1f + 0.1f * k)
                    s.draw(art.lamp, hop, Pal.WHITE, glow = 0.25f * k)
                    s.draw(art.glass, hop, if (k > 0.05f) mix(col, Pal.WHITE, 0.25f * k) else col, glow = 0.05f + 0.8f * k)
                }
                else -> { }
            }
        }
        light(s, base, dt)
        s.flush()
        bits.draw(ui, dt)
        if (game.won && finishAt > 0f && (t * 12f).toInt() != ((t - dt) * 12f).toInt()) { val c = puzzle.lamps[(t * 12f).toInt() % puzzle.lamps.size]; val p = s.project(x0 + (c % w + 0.5f) * cs, (c / w + 0.5f) * cs, cs * 0.7f); bits.burst(p.x, p.y, COLORS[puzzle.color[c]], 5, cs * 3f, cs * 0.06f) }

        val by = ui.h - barH
        ui.rect(-ui.ox, by, ui.w, barH, Pal.PANEL)
        ui.rect(-ui.ox, by, ui.w, 2f, Pal.LINE)
        if (ui.button(24f, by + 14f, 210f, 80f, "من جديد", false, !over, icon = "restart")) restart()
        ui.text("الفوانيس المضاءة: ${puzzle.lamps.count { game.trace.got[it] == puzzle.color[it] }} من ${puzzle.lamps.size}", 696f, by + 36f, 26f, Pal.INK, Al.R, Fonts.MED)
        ui.text("المس مرآة لتديرها", 696f, by + 74f, 23f, Pal.MUTED, Al.R, Fonts.MED)
    }

    /** The light runs along its way; a piece that was there before the last turn stays. */
    private fun light(s: Solid, base: Matrix4, dt: Float) {
        val next = HashMap<Long, Float>()
        val w = cfg.w
        val m = Matrix4()
        for (r in game.trace.rays) {
            val key = r.a * 64L + r.dir * 8 + r.color
            // a piece only starts once the light before it has arrived
            val ready = puzzle.kind[r.a] == Lit.SOURCE || game.trace.rays.any { q -> q.far + q.len == r.far && !q.out && q.color == r.color && q.a + (LightTrace.DX[q.dir] + LightTrace.DY[q.dir] * w) * q.len == r.a && (grown[q.a * 64L + q.dir * 8 + q.color] ?: 0f) >= q.len - 0.05f }
            val most = r.len + if (r.out) 0.5f else 0f
            val g = if (!ready) 0f else minOf(most, (grown[key] ?: 0f) + dt * 24f)
            next[key] = g
            if (g <= 0.02f) continue
            val c = mix(COLORS[r.color], Pal.WHITE, 0.15f)
            m.set(base).translate(r.a % w + 0.5f, -(r.a / w + 0.5f), BEAM).rotate(Vector3.Z, 90f - 90f * r.dir)
            val from = if (puzzle.kind[r.a] == Lit.SOURCE) 0.3f else 0f
            if (g <= from) continue
            m.translate(from, 0f, 0f)
            s.draw(art.beam, Matrix4(m).scale(g - from, 1f, 1f), mix(c, Pal.WHITE, 0.55f), glow = 1.1f, shadow = false)
            val k = 2.5f + 0.25f * sin(t * 9f + r.a)
            s.draw(art.beam, Matrix4(m).scale(g - from, k, k), c, alpha = 0.34f, glow = 0.8f, shadow = false)
        }
        grown = next
    }
    private fun arrived(c: Int): Boolean {
        if (game.trace.got[c] != puzzle.color[c]) return false
        return game.trace.rays.none { r -> !r.out && r.a + (LightTrace.DX[r.dir] + LightTrace.DY[r.dir] * cfg.w) * r.len == c && (grown[r.a * 64L + r.dir * 8 + r.color] ?: 0f) < r.len - 0.05f }
    }

    // ---------- the solid shapes; one unit is a cell ----------
    private val art = Art()
    override fun dispose() = art.dispose()

    private inner class Art {
        private val all = ArrayList<Mesh>()
        private fun Geo.keep(): Mesh = mesh().also { all.add(it) }
        fun dispose() { for (x in all) x.dispose() }
        private val brass = Pal.hex("#d8a748")
        private val w = cfg.w.toFloat(); private val h = cfg.h.toFloat()

        val floor = Geo().run {
            for (y in 0 until cfg.h) for (x in 0 until cfg.w) {
                paint(Pal.hex(if ((x + y) % 2 == 0) "#39456e" else "#303b61")).surface(0.55f).box(x + 0.5f, -y - 0.5f, -0.1f, 0.985f, 0.985f, 0.1f, 0.02f, 0.012f, 1)
                // an eight-pointed star in every other tile
                if ((x + y) % 2 == 0) { paint(Pal.hex("#4a588a")).surface(0.6f); for (k in 0..1) { put(Matrix4().translate(x + 0.5f, -y - 0.5f, 0.001f + k * 0.0006f).rotate(Vector3.Z, 45f * k)).flat(Geo.round(0f, 0f, 0.46f, 0.46f, 0f, 0), 0f) }; home() }
            }
            paint(Pal.hex("#151a30")).flat(Geo.round(w / 2, -h / 2, w + 0.02f, h + 0.02f, 0f, 0), -0.05f)
            keep()
        }
        val wall = Geo().run {
            paint(Pal.hex("#6a5230")).surface(0.5f, 0f, 1f)
            box(w / 2, 0.15f, -0.1f, w + 0.6f, 0.28f, 0.3f, 0.05f, 0.05f, 2); box(w / 2, -h - 0.15f, -0.1f, w + 0.6f, 0.28f, 0.3f, 0.05f, 0.05f, 2)
            box(-0.15f, -h / 2, -0.1f, 0.28f, h + 0.1f, 0.3f, 0.05f, 0.05f, 2); box(w + 0.15f, -h / 2, -0.1f, 0.28f, h + 0.1f, 0.3f, 0.05f, 0.05f, 2)
            paint(brass).surface(0.85f, 0.7f); for (x in intArrayOf(0, 1)) for (y in intArrayOf(0, 1)) ball(0.13f, -0.15f + x * (w + 0.3f), 0.15f - y * (h + 0.3f), 0.24f, 14)
            keep()
        }
        val foot = Geo().run {
            paint(brass).surface(0.85f, 0.7f).lathe(floatArrayOf(0.34f, 0f, 0.36f, 0.03f, 0.3f, 0.07f, 0.12f, 0.09f, 0.07f, 0.13f, 0.07f, 0.17f, 0f, 0.17f), 30)
            keep()
        }
        /** A pane that stands along the x axis, in a brass frame. */
        private fun Geo.rim() = apply {
            paint(brass).surface(0.85f, 0.7f)
            box(0f, 0f, 0.14f, 0.86f, 0.1f, 0.05f, 0.03f, 0.015f, 1); box(0f, 0f, 0.62f, 0.86f, 0.1f, 0.05f, 0.03f, 0.02f, 2)
            for (e in intArrayOf(-1, 1)) { box(e * 0.41f, 0f, 0.14f, 0.05f, 0.1f, 0.52f, 0.02f, 0.015f, 1); ball(0.05f, e * 0.41f, 0f, 0.7f, 10) }
        }
        val mirror = Geo().run {
            rim(); paint(Pal.hex("#e6f6ff")).surface(1f, 0.55f, 0f, 0.18f).box(0f, 0f, 0.19f, 0.78f, 0.05f, 0.44f, 0f, 0f, 0)
            // a slanting gleam on each side
            paint(Pal.WHITE).surface(0.9f, 0f, 0f, 0.6f)
            for (e in intArrayOf(-1, 1)) { put(Matrix4().translate(0f, e * 0.027f, 0f).rotate(Vector3.Z, if (e > 0) 180f else 0f).rotate(Vector3.X, 90f)).face(vert(-0.2f, 0.24f, 0f, 0f, 0f, 1f), vert(-0.1f, 0.24f, 0f, 0f, 0f, 1f), vert(0.12f, 0.58f, 0f, 0f, 0f, 1f), vert(0.02f, 0.58f, 0f, 0f, 0f, 1f)) }
            home(); keep()
        }
        val frame = Geo().run { rim(); keep() }
        val pane = Geo().run { paint(Color.WHITE, 1f).surface(1f).box(0f, 0f, 0.19f, 0.78f, 0.05f, 0.44f, 0f, 0f, 0); keep() }
        val block = Geo().run {
            paint(Pal.hex("#8f8674")).surface(0.25f).box(0f, 0f, 0f, 0.84f, 0.84f, 0.5f, 0.08f, 0.06f, 3)
            paint(Pal.hex("#a79d88")).surface(0.3f).box(0f, 0f, 0.48f, 0.58f, 0.58f, 0.07f, 0.06f, 0.03f, 2)
            keep()
        }
        /** A brass window whose lens looks towards +y. */
        val source = Geo().run {
            paint(Pal.hex("#8a6a2c")).surface(0.7f, 0.5f).box(0f, -0.1f, 0f, 0.7f, 0.6f, 0.62f, 0.1f, 0.06f, 3)
            put(Matrix4().translate(0f, 0.18f, BEAM).rotate(Vector3.X, -90f)).paint(brass).surface(0.85f, 0.7f).lathe(floatArrayOf(0.27f, 0f, 0.27f, 0.1f, 0.23f, 0.13f, 0.2f, 0.1f), 24)
            paint(Color.WHITE, 1f).surface(0.9f, 0f, 0f, 0.6f).lathe(floatArrayOf(0.21f, 0.08f, 0.12f, 0.14f, 0f, 0.16f), 24).home()
            paint(Color.WHITE, 1f).surface(0.9f, 0f, 0f, 0.5f).put(0f, -0.1f, 0.6f).lathe(floatArrayOf(0.2f, 0f, 0.16f, 0.09f, 0f, 0.14f), 20).home()
            keep()
        }
        val lamp = Geo().run {
            paint(brass).surface(0.85f, 0.7f).lathe(floatArrayOf(0f, 0f, 0.3f, 0f, 0.32f, 0.04f, 0.2f, 0.12f), 8).lathe(floatArrayOf(0.2f, 0.62f, 0.25f, 0.64f, 0.23f, 0.69f, 0.07f, 0.88f, 0.05f, 0.94f, 0f, 0.96f), 8)
            for (i in 0 until 8) { val a = (PI / 4 * i).toFloat(); tube(floatArrayOf(cos(a) * 0.2f, cos(a) * 0.285f, cos(a) * 0.2f), floatArrayOf(sin(a) * 0.2f, sin(a) * 0.285f, sin(a) * 0.2f), floatArrayOf(0.12f, 0.36f, 0.63f), 3, 0.02f, 6) }
            keep()
        }
        val glass = Geo().run { paint(Color.WHITE, 1f).surface(0.9f).lathe(floatArrayOf(0.19f, 0.12f, 0.27f, 0.36f, 0.19f, 0.63f), 8); keep() }
        val halo = Geo().run { paint(Color.WHITE, 1f).surface(0.1f).flat(Geo.poly(40, 0.46f), 0f); keep() }
        val beam = Geo().run { paint(Color.WHITE, 1f).surface(0f).put(Matrix4().rotate(Vector3.Y, 90f)).lathe(floatArrayOf(0.028f, 0f, 0.028f, 1f), 10).home(); keep() }
    }

    companion object {
        private const val BEAM = 0.37f
        /** Red, yellow and blue, and what two of them make. */
        private val COLORS = listOf("#ffffff", "#ff4038", "#ffd21a", "#ff8a14", "#2f86ff", "#b04cff", "#2fd45f", "#ffffff").map { Pal.hex(it) }
    }
}
