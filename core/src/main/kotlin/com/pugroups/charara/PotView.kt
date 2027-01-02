package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Mesh
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.Vector3
import com.pugroups.charara.logic.J
import com.pugroups.charara.logic.Kept
import com.pugroups.charara.logic.PotCfg
import com.pugroups.charara.logic.PotGame
import com.pugroups.charara.logic.PotPuzzle
import com.pugroups.charara.logic.Pots
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** A broken jar on the potter's wheel: its shards are set back one by one, as their shape and the painted bands tell. */
internal class PotView private constructor(api: GameApi, private val cfg: PotCfg, private val puzzle: PotPuzzle) : RoundView(api, cfg.n, cfg.rows, 1.42f, puzzle.shards.size) {
    constructor(api: GameApi, cfg: PotCfg) : this(api, cfg, Pots.make(cfg))
    private var game = PotGame(puzzle)

    init { api.title(api.level.name); api.enableHint(true); settle(); spin = (puzzle.fast.indexOfFirst { it }.let { if (it < 0) 0 else puzzle.homeX[it] }) + 2.2f }

    override fun always(i: Int) = puzzle.fast[i]
    override fun on(i: Int) = game.on[i]
    override fun fixed(i: Int) = game.pinned[i]
    override fun can(i: Int, c: Int) = game.can(i, c)
    override fun put(i: Int, c: Int): Boolean { val ok = game.put(i, c); if (ok) trail.add(game.keep()); return ok }
    override fun wide(i: Int) = puzzle.shards[i].w
    override fun high(i: Int) = puzzle.shards[i].h
    override fun owner(c: Int) = game.at(c)
    override val gameWon get() = game.won
    override val gameLost get() = game.lost
    override val back get() = BACK
    override val above get() = 1.55f
    override val below get() = 1.0f

    private fun restart() { game = PotGame(puzzle); begin() }
    override fun keep(lost: Boolean): Kept = from(trail, lost, hints, game::good)
    override fun resume(j: J) { game.resume(j); hints = j["hn"].int; trail.add(game.keep()); settle() }
    override fun hint(): Boolean { if (over) return false; val i = game.help(); if (i < 0) return false; hints++; trail.add(game.keep()); show(i); api.sfx.chime(); if (game.won) changed(false); return true }
    override fun demo(stage: Int) { if (stage == 0) hint() else { repeat(if (stage == 1) 2 else 30) { if (!game.won) game.help() }; if (game.won) changed(false) } }

    override fun draw(ui: Ui, dt: Float, top: Float) {
        if (finishAt in 0f..t) {
            finishAt = -1f
            val need = puzzle.fast.count { !it }
            if (game.won) api.win(if (hints == 0 && game.moved <= need + 2) 3 else if (hints <= 1) 2 else 1, "عادت الجرّة كاملة بعد ${game.moved} قطع.")
            else api.lose("انتهت المحاولات والجرّة ما زالت مكسورة.")
        }
        api.pill("القطع " + game.left)
        scene(ui, dt, top)
        bar(ui, "قطع باقية: " + game.on.count { it < 0 }, "تتبّع الشكل وخطوط الزخرفة") { restart() }
    }

    override fun piece(i: Int, row: Int): Mesh = art.shard(i, row)
    override fun body(s: Solid, at: Matrix4) { s.draw(art.inner, at, Color.WHITE); s.draw(art.neck, at, Color.WHITE) }

    /** How wide the jar is at a height (0: the upper rim of the fields, `rows`: the lower one). */
    private fun wideAt(y: Float): Float { val v = (y / rows).coerceIn(-0.2f, 1.2f); return R * (0.66f + 0.4f * sin((0.16f + v * 0.72f) * PI.toFloat())) }

    private val art = Art()
    override fun dispose() = art.dispose()
    private inner class Art {
        private val all = ArrayList<Mesh>()
        private fun Geo.keep(): Mesh = mesh().also { all.add(it) }
        fun dispose() { for (x in all) x.dispose() }
        private val made = HashMap<Int, Mesh>()

        /** Shard i as it is at this row of the jar (they bulge differently); -1: as it lies on the table. */
        fun shard(i: Int, row: Int): Mesh = made.getOrPut(i * 20 + row + 1) { Geo().run {
            val s = puzzle.shards[i]
            val own = s.xs.indices.map { s.xs[it] to s.ys[it] }.toSet()
            for ((x, y) in own) field(x - s.w / 2f, y.toFloat(), { r -> if (row < 0) R else wideAt(row + r) }, s.bands[y], (x - 1 to y) !in own, (x + 1 to y) !in own, (x to y - 1) !in own, (x to y + 1) !in own)
            keep()
        } }

        /** One painted field with its upper left corner at (x, y); the sides that are open are drawn in a little and slope down. */
        private fun Geo.field(x: Float, y: Float, r: (Float) -> Float, band: Int, l: Boolean, rt: Boolean, u: Boolean, d: Boolean) {
            val g = 0.035f; val nx = 8; val ny = 8
            val x0 = x + (if (l) g / 1.42f else 0f); val x1 = x + 1f - (if (rt) g / 1.42f else 0f); val y0 = y + (if (u) g else 0f); val y1 = y + 1f - (if (d) g else 0f)
            val (ground, ink, gold) = PAINT[band % PAINT.size]
            fun p(a: Float, b: Float, out: Float): Int { val yy = y0 + (y1 - y0) * b; val k = (r(yy + 0.02f) - r(yy - 0.02f)) / 0.04f; return bend(x0 + (x1 - x0) * a, yy, r(yy) + out, k) }
            fun quad(a0: Float, a1: Float, b0: Float, b1: Float, out: Float) { face(p(a0, b0, out), p(a0, b1, out), p(a1, b1, out), p(a1, b0, out)) }
            paint(ground).surface(0.72f)
            for (j in 0 until ny) for (i in 0 until nx) quad(i / nx.toFloat(), (i + 1f) / nx, j / ny.toFloat(), (j + 1f) / ny, 0.07f)
            // the thickness of the clay at open sides
            paint(Pal.hex("#b5673a")).surface(0.15f)
            fun wall(a0: Float, b0: Float, a1: Float, b1: Float) { val q = intArrayOf(p(a0, b0, 0.07f), p(a1, b1, 0.07f), p(a1, b1, -0.02f), p(a0, b0, -0.02f)); face(q[0], q[1], q[2], q[3]); face(q[3], q[2], q[1], q[0]) }
            for (j in 0 until ny) { val b0 = j / ny.toFloat(); val b1 = (j + 1f) / ny; if (l) wall(0f, b0, 0f, b1); if (rt) wall(1f, b0, 1f, b1) }
            for (i in 0 until nx) { val a0 = i / nx.toFloat(); val a1 = (i + 1f) / nx; if (u) wall(a0, 0f, a1, 0f); if (d) wall(a0, 1f, a1, 1f) }
            // the paint: two lines and a figure that goes on from field to field
            paint(ink).surface(0.75f)
            for (i in 0 until nx) { quad(i / nx.toFloat(), (i + 1f) / nx, 0.07f, 0.13f, 0.075f); quad(i / nx.toFloat(), (i + 1f) / nx, 0.87f, 0.93f, 0.075f) }
            fun blob(cx: Float, cy: Float, rx: Float, ry: Float, sides: Int, turn: Float, out: Float) { val m = p(cx, cy, out); var a = p(cx + sin(turn) * rx, cy - cos(turn) * ry, out)
                for (i in 1..sides) { val w = turn + i * 2f * PI.toFloat() / sides; val b = p(cx + sin(w) * rx, cy - cos(w) * ry, out); tri(m, b, a); a = b } }
            when (band % PAINT.size) {
                0 -> { for (k in 0..1) { paint(ink); blob(0.25f + 0.5f * k, 0.5f, 0.2f, 0.28f, 4, 0f, 0.076f); paint(gold); blob(0.25f + 0.5f * k, 0.5f, 0.1f, 0.14f, 4, 0f, 0.082f) } }
                1 -> { for (i in 0 until 12) { val a = i / 12f; val c = (i + 1) / 12f; fun w(v: Float) = 0.5f + 0.2f * sin(v * 2f * PI.toFloat())
                    face(p(a, w(a) - 0.06f, 0.076f), p(a, w(a) + 0.06f, 0.076f), p(c, w(c) + 0.06f, 0.076f), p(c, w(c) - 0.06f, 0.076f)) }; paint(gold); blob(0.25f, 0.34f, 0.06f, 0.08f, 12, 0f, 0.076f); blob(0.75f, 0.66f, 0.06f, 0.08f, 12, 0f, 0.076f) }
                2 -> { for (k in 0 until 6) { val a = k * 1.0472f; blob(0.5f + sin(a) * 0.15f, 0.5f - cos(a) * 0.19f, 0.07f, 0.1f, 10, 0f, 0.076f) }; paint(gold); blob(0.5f, 0.5f, 0.08f, 0.11f, 12, 0f, 0.08f); paint(ink); blob(0f + 0.06f, 0.5f, 0.05f, 0.12f, 8, 0f, 0.076f); blob(0.94f, 0.5f, 0.05f, 0.12f, 8, 0f, 0.076f) }
                3 -> { for (k in 0..3) { val a = k / 4f; tri(p(a, 0.76f, 0.076f), p(a + 0.25f, 0.76f, 0.076f), p(a + 0.125f, 0.28f, 0.076f)) }; paint(gold); for (k in 0..3) blob(k / 4f + 0.125f, 0.6f, 0.035f, 0.05f, 10, 0f, 0.081f) }
                else -> { for (k in 0..1) { val a = 0.25f + 0.5f * k; blob(a, 0.5f, 0.17f, 0.25f, 16, 0f, 0.076f); paint(ground); blob(a, 0.5f, 0.11f, 0.17f, 16, 0f, 0.079f); paint(gold); blob(a, 0.5f, 0.06f, 0.09f, 12, 0f, 0.083f); paint(ink) } }
            }
        }
        val inner = Geo().run {
            val p = ArrayList<Float>(); for (i in 0..24) { val y = rows * (24 - i) / 24f; p.add(wideAt(y) - 0.05f); p.add(-y) }
            put(Matrix4().rotate(Vector3.X, -90f)).paint(Pal.hex("#5a3220")).surface(0.05f).lathe(p.toFloatArray(), 56)
            // the seams where shards belong are seen as fine lines
            home(); paint(Pal.hex("#7a4930")).surface(0.05f)
            for (y in 1 until rows) for (i in 0 until n * 6) { val a = i / 6f; val b = (i + 1) / 6f; val r = wideAt(y.toFloat()) - 0.04f; face(bend(a, y - 0.012f, r), bend(a, y + 0.012f, r), bend(b, y + 0.012f, r), bend(b, y - 0.012f, r)) }
            for (x in 0 until n) for (i in 0 until rows * 5) { val a = i / 5f; val b = (i + 1) / 5f; face(bend(x - 0.009f, a, wideAt(a) - 0.04f), bend(x - 0.009f, b, wideAt(b) - 0.04f), bend(x + 0.009f, b, wideAt(b) - 0.04f), bend(x + 0.009f, a, wideAt(a) - 0.04f)) }
            keep()
        }
        val neck = Geo().run {
            val h = rows.toFloat(); val a = wideAt(0f); val b = wideAt(h)
            put(Matrix4().rotate(Vector3.X, -90f))
            paint(Pal.hex("#d98a4e")).surface(0.6f).lathe(floatArrayOf(a + 0.07f, 0f, a * 0.86f, 0.22f, a * 0.62f, 0.42f, a * 0.58f, 0.78f, a * 0.84f, 1.06f, a * 0.86f, 1.12f, a * 0.76f, 1.13f, a * 0.48f, 0.8f, a * 0.48f, 0.5f), 52)
            paint(Pal.hex("#1f5f8f")).surface(0.75f).lathe(floatArrayOf(a * 0.595f, 0.56f, a * 0.62f, 0.6f, a * 0.605f, 0.66f), 52)
            paint(Pal.hex("#d98a4e")).surface(0.6f).lathe(floatArrayOf(0f, -h - 0.3f, b * 0.92f, -h - 0.3f, b * 0.94f, -h - 0.16f, b * 0.86f, -h - 0.1f, b + 0.07f, -h), 52)
            // the wheel
            paint(Pal.hex("#8a6a48")).surface(0.4f, 0f, 1f).lathe(floatArrayOf(0f, -h - 0.62f, R + 0.5f, -h - 0.62f, R + 0.55f, -h - 0.5f, R + 0.5f, -h - 0.34f, R + 0.3f, -h - 0.3f, 0f, -h - 0.3f), 56)
            paint(Pal.hex("#5c4028")).surface(0.3f, 0f, 1f).lathe(floatArrayOf(0.34f, -h - 0.95f, 0.34f, -h - 0.6f), 24)
            home(); keep()
        }
    }

    companion object {
        private val BACK = Pal.hex("#8a5a3c") to Pal.hex("#2a1810")
        private val PAINT = listOf(Triple(Pal.hex("#f3e2bf"), Pal.hex("#1f5f9f"), Pal.hex("#e0a02a")), Triple(Pal.hex("#e39a56"), Pal.hex("#7a2b1c"), Pal.hex("#ffe09a")), Triple(Pal.hex("#8fd0c4"), Pal.hex("#14605e"), Pal.hex("#fff0c2")),
            Triple(Pal.hex("#f0c65c"), Pal.hex("#a33a24"), Pal.hex("#fff6dc")), Triple(Pal.hex("#c9d8ee"), Pal.hex("#3b4f9c"), Pal.hex("#f0b23a")))
    }
}
