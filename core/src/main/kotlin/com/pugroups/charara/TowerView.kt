package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Mesh
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.Vector3
import com.pugroups.charara.logic.Glaze
import com.pugroups.charara.logic.J
import com.pugroups.charara.logic.Kept
import com.pugroups.charara.logic.TowerCfg
import com.pugroups.charara.logic.TowerGame
import com.pugroups.charara.logic.Towers
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** A round tower covered with glazed tiles of four colours each: the missing ones are set in so that colours meet their like. */
internal class TowerView(api: GameApi, private val cfg: TowerCfg) : RoundView(api, cfg.n, cfg.rows, 1.3f, cfg.gaps + cfg.more) {
    private val puzzle = Towers.make(cfg)
    private var game = TowerGame(puzzle)

    init { api.title(api.level.name); api.enableHint(true); spin = puzzle.right.first { it >= 0 } % n + 0.5f }

    override fun on(i: Int) = game.on[i]
    override fun fixed(i: Int) = game.pinned[i]
    override fun can(i: Int, c: Int) = game.can(i, c)
    override fun put(i: Int, c: Int): Boolean { val ok = game.put(i, c); if (ok) trail.add(game.keep()); return ok }
    override fun wide(i: Int) = 1
    override fun high(i: Int) = 1
    override fun owner(c: Int) = game.who(c)
    override val gameWon get() = game.won
    override val gameLost get() = game.lost
    override val back get() = BACK
    override val above get() = 1.9f
    override val below get() = 0.9f

    private fun restart() { game = TowerGame(puzzle); begin() }
    override fun keep(lost: Boolean): Kept = from(trail, lost, hints, game::good)
    override fun resume(j: J) { game.resume(j); hints = j["hn"].int; trail.add(game.keep()); settle() }
    override fun hint(): Boolean { if (over) return false; val i = game.help(); if (i < 0) return false; hints++; trail.add(game.keep()); show(i); api.sfx.chime(); if (game.won) changed(false); return true }
    override fun demo(stage: Int) { if (stage == 0) hint() else { repeat(if (stage == 1) 2 else 30) { if (!game.won) game.help() }; if (game.won) changed(false) } }

    override fun draw(ui: Ui, dt: Float, top: Float) {
        if (finishAt in 0f..t) {
            finishAt = -1f
            if (game.won) api.win(if (hints == 0 && game.moved <= puzzle.gaps + 1) 3 else if (hints <= 1) 2 else 1, "اكتملت زخرفة البرج بعد ${game.moved} قطع.")
            else api.lose("انتهت المحاولات والزخرفة لم تكتمل.")
        }
        api.pill("القطع " + game.left)
        scene(ui, dt, top)
        bar(ui, "فراغات باقية: " + game.empty, "الألوان المتجاورة تتطابق") { restart() }
    }

    override fun piece(i: Int, row: Int): Mesh = art.tiles[i]
    override fun body(s: Solid, at: Matrix4) { s.draw(art.tower, at, Color.WHITE); s.draw(art.stand, at, Color.WHITE) }

    private val art = Art()
    override fun dispose() = art.dispose()
    private inner class Art {
        private val all = ArrayList<Mesh>()
        private fun Geo.keep(): Mesh = mesh().also { all.add(it) }
        fun dispose() { for (x in all) x.dispose() }

        /** Four triangles round the middle of the tile, a little raised, and a star in the middle. */
        private fun Geo.tile(g: Glaze, x0: Float, y0: Float) {
            val e = 0.478f
            for ((k, c) in intArrayOf(g.up, g.right, g.down, g.left).withIndex()) {
                val col = if (c == TowerGame.EDGE) RIM else Pal.hex(COLORS[c])
                for (ring in 0 until 3) {
                    val a0 = if (ring == 0) 0f else if (ring == 1) 0.5f else 0.93f; val a1 = if (ring == 0) 0.5f else if (ring == 1) 0.93f else 1f
                    paint(mix(col, Pal.WHITE, if (ring == 0) 0.16f else 0f)).surface(0.9f)
                    val r0 = R + (if (ring == 0) 0.075f else 0.065f); val r1 = R + (if (ring == 2) 0.02f else 0.065f)
                    val m = 6
                    fun pt(s: Float, a: Float, r: Float): Int { val u = s * a * e; val v = a * e; val (px, py) = when (k) { 0 -> u to -v; 1 -> v to u; 2 -> -u to v; else -> -v to -u }; return bend(x0 + px, y0 + py, r) }
                    for (i in 0 until m) { val s0 = -1f + 2f * i / m; val s1 = -1f + 2f * (i + 1) / m; face(pt(s0, a1, r1), pt(s0, a0, r0), pt(s1, a0, r0), pt(s1, a1, r1)) }
                }
            }
            paint(Pal.hex("#fff4d8")).surface(0.8f, 0.2f)
            val q = 8; for (i in 0 until q) { val a = i * 2f * PI.toFloat() / q; val b = (i + 1) * 2f * PI.toFloat() / q; val c = (a + b) / 2f
                fun p(w: Float, l: Float) = bend(x0 + sin(w) * l / 1.3f, y0 - cos(w) * l, R + 0.085f)
                tri(p(0f, 0f), p(c, 0.07f), p(a, 0.13f)); tri(p(0f, 0f), p(b, 0.13f), p(c, 0.07f)) }
        }
        val tiles: List<Mesh> = puzzle.tray.map { g -> Geo().run { tile(g, 0f, 0.5f); keep() } }
        val tower = Geo(9000).run {
            val h = rows.toFloat()
            put(Matrix4().rotate(Vector3.X, -90f)).paint(Pal.hex("#33291f")).surface(0.15f).lathe(floatArrayOf(R, -h, R, 0f), 64).home()
            for (c in puzzle.wall.indices) puzzle.wall[c]?.let { tile(it, c % n + 0.5f, c / n + 0.5f) }
            keep()
        }
        /** The cornice with its battlement and the roof above, the steps below; built upright round the y axis. */
        val stand = Geo().run {
            val h = rows.toFloat(); val stone = Pal.hex("#e3cfa2"); val dark = Pal.hex("#b8996a")
            put(Matrix4().rotate(Vector3.X, -90f))
            paint(stone).surface(0.25f).lathe(floatArrayOf(R, 0.0f, R + 0.16f, 0.06f, R + 0.16f, 0.24f, R + 0.05f, 0.3f, 0f, 0.3f), 56)
            paint(dark).surface(0.3f).lathe(floatArrayOf(R + 0.165f, 0.11f, R + 0.18f, 0.13f, R + 0.165f, 0.17f), 56)
            paint(Pal.hex("#2b8c9c")).surface(0.85f).lathe(floatArrayOf(R * 0.86f, 0.28f, R * 0.62f, 0.66f, 0.14f, 1.22f, 0f, 1.24f), 12)
            paint(Pal.hex("#f0c355")).surface(0.9f, 0.7f).lathe(floatArrayOf(0.06f, 1.2f, 0.13f, 1.32f, 0.06f, 1.42f, 0.03f, 1.66f, 0f, 1.7f), 16)
            paint(stone).surface(0.25f).lathe(floatArrayOf(0f, -h - 0.8f, R + 0.55f, -h - 0.8f, R + 0.55f, -h - 0.55f, R + 0.33f, -h - 0.52f, R + 0.33f, -h - 0.28f, R + 0.12f, -h - 0.25f, R + 0.12f, -h, R, -h), 56)
            home()
            for (i in 0 until 16) { val a = i * 22.5f; put(Matrix4().rotate(Vector3.Y, a).translate(0f, 0.3f, R + 0.04f).rotate(Vector3.X, -90f)).paint(stone).surface(0.25f).box(0f, 0f, 0f, 0.26f, 0.15f, 0.2f, 0f, 0.03f, 1).home() }
            keep()
        }
    }

    companion object {
        private val BACK = Pal.hex("#3d6f8f") to Pal.hex("#132638")
        private val RIM = Pal.hex("#f6ead0")
        private val COLORS = listOf("#1f74d6", "#f0b323", "#d8383a", "#22a06b", "#8a45c4", "#1db4c8")
    }
}
