package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Mesh
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.Vector3
import com.pugroups.charara.logic.CanalCfg
import com.pugroups.charara.logic.CanalGame
import com.pugroups.charara.logic.Canals
import com.pugroups.charara.logic.J
import com.pugroups.charara.logic.Kept
import com.pugroups.charara.logic.Trail
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Stone channels in a garden: a touch turns a stone, the water runs on as far as the channels meet, and every flower opens when its own water reaches it. */
class CanalView(private val api: GameApi, private val cfg: CanalCfg) : GameView() {
    private val puzzle = Canals.make(cfg)
    private var game = CanalGame(puzzle)
    private val trail = Trail()
    private val n = puzzle.n
    private var t = 0f
    private var hints = 0
    private var over = false
    private var finishAt = -1f
    private var glowId = -1
    private var glowAt = -10f
    /** How far each stone still has to turn, how wet it is (0 to 1), which water is in it, and how far its flower is open. */
    private val owed = FloatArray(n)
    private val wet = FloatArray(n)
    private val dye = IntArray(n)
    private val open = FloatArray(n)
    private val bits = Bits()

    init { api.title(api.level.name); api.enableHint(true) }

    private fun restart() {
        game = CanalGame(puzzle); trail.clear(); over = false; finishAt = -1f; owed.fill(0f); glowId = -1
        api.sfx.swap()
    }
    override fun keep(lost: Boolean): Kept = from(trail, lost, hints, game::good)
    override fun resume(j: J) { game.resume(j); hints = j["hn"].int; trail.add(game.keep()) }

    /** The hint lays the next wrong stone right and nails it down. */
    override fun hint(): Boolean {
        if (over) return false
        val was = game.turn.copyOf()
        val c = game.help()
        if (c < 0) return false
        owed[c] += 90f * ((game.turn[c] - was[c]) and 3)
        glowId = c; glowAt = t; hints++
        api.sfx.chime()
        trail.add(game.keep()); ended()
        return true
    }
    override fun demo(stage: Int) { if (stage == 0) hint() else for (c in (0 until n).filter { Canals.need(puzzle.arms[it], game.turn[it]) > 0 }.take(n * stage / 3)) { repeat(Canals.need(puzzle.arms[c], game.turn[c])) { tap(c) } } }

    private fun tap(c: Int) {
        if (!game.tap(c)) { if (game.pinned[c] && puzzle.arms[c] != 0) { api.sfx.jam(); api.toast("هذا الحجر مثبَّت في مكانه الصحيح.", 1.6f) }; return }
        owed[c] += 90f
        api.sfx.tick()
        trail.add(game.keep()); ended()
    }
    private fun ended() { if (game.won) { over = true; finishAt = t + 2.2f; api.sfx.win() } else if (game.lost) { over = true; finishAt = t + 1f; api.sfx.jam() } }

    override fun draw(ui: Ui, dt: Float, top: Float) {
        t += dt
        if (finishAt in 0f..t) {
            finishAt = -1f
            val spare = game.turned - puzzle.least
            if (game.won) api.win(if (hints == 0 && spare <= puzzle.least * cfg.spare / 200) 3 else if (hints <= 2) 2 else 1, "أزهرت الحديقة بعد ${game.turned} تدويرة.")
            else api.lose("انتهت التدويرات قبل أن يصل الماء إلى كل الأزهار.")
        }
        api.pill("التدويرات " + game.left)

        val barH = 108f
        val w = cfg.w; val h = cfg.h
        val areaH = ui.h - barH - top
        ui.gradV(-ui.ox, top, ui.w, ui.h - top, Pal.hex("#8cc069"), Pal.hex("#4f8a45"))
        val cs = minOf(664f / (w + 0.5f), areaH * 1.12f / (h + 0.9f), 150f)
        val x0 = (Ui.DW - cs * w) / 2f
        val s = ui.solid
        s.board(-ui.ox, top, ui.w, areaH, x0 - cs * 0.3f, -cs * 0.3f, x0 + cs * (w + 0.3f), cs * (h + 0.3f), 25f, cs * 0.5f)
        val base = Matrix4().translate(x0, 0f, 0f).scale(cs, cs, cs)
        fun at(c: Int, z: Float = 0f) = Matrix4(base).translate(c % w + 0.5f, -(c / w + 0.5f), z)

        if (ui.enabled && !over && ui.ptr.tap) { val p = s.pick(ui.ptr.tapX, ui.ptr.tapY, cs * 0.15f); val x = p.x - x0; if (x >= 0f && p.y >= 0f && x < cs * w && p.y < cs * h) tap((p.y / cs).toInt() * w + (x / cs).toInt()) }

        flow(dt)
        s.draw(art.ground, base, Pal.WHITE, shadow = false, flat = true)
        for (c in 0 until n) {
            owed[c] = maxOf(0f, owed[c] - dt * (420f + owed[c] * 4f))
            val arms = puzzle.arms[c]
            if (arms == 0) { s.draw(art.grass[c * 7 % 3], at(c).rotate(Vector3.Z, c * 90f), Pal.WHITE); continue }
            val lift = sin(minOf(1f, owed[c] / 90f) * 3.1416f) * 0.1f
            val m = at(c, lift).rotate(Vector3.Z, -90f * game.turn[c] + owed[c])
            val g = if (c == glowId && t - glowAt < 1.6f) 0.35f * sin((t - glowAt) * 9f).coerceAtLeast(0f) else 0f
            s.draw(art.stone(arms), m, if (game.pinned[c]) Pal.hex("#8f9fb0") else Pal.hex("#d9c9a4"), glow = g)
            if (game.pinned[c]) s.draw(art.nails, m, Pal.WHITE)
            water(s, c, at(c, lift), owed[c])
            if (puzzle.spring[c] >= 0) {
                s.draw(art.spring, at(c, lift), Pal.WHITE)
                val col = WATER[1 shl puzzle.spring[c]]
                s.draw(art.pool, at(c, lift), col, glow = 0.15f)
                // drops that leap out of the middle and fall back into the basin
                for (k in 0 until 9) { val u = Geo.fract(t * 1.1f + k / 9f); val a = k * 2.4f; val r = 0.19f * u
                    s.draw(art.drop, at(c, lift + 0.3f + 0.95f * u * (1f - u) * 1.3f).translate(cos(a) * r, sin(a) * r, 0f).scale(1f - 0.4f * u, 1f - 0.4f * u, 1f - 0.4f * u), mix(col, Pal.WHITE, 0.35f), glow = 0.3f, shadow = false) }
            } else if (Integer.bitCount(arms) == 1) {
                val on = game.blooms(c) && wet[c] > 0.98f
                if (on && open[c] < 0.02f && t > 0.5f) api.sfx.chime()
                open[c] = (open[c] + (if (on) dt * 1.7f else -dt * 2.5f)).coerceIn(0f, 1f)
                flower(s, at(c, lift), c, ease(open[c]))
            }
        }
        s.flush()
        bits.draw(ui, dt)
        if (game.won && finishAt > 0f && (t * 10f).toInt() != ((t - dt) * 10f).toInt()) { val c = puzzle.beds[(t * 10f).toInt() % puzzle.beds.size]; val p = s.project(x0 + (c % w + 0.5f) * cs, (c / w + 0.5f) * cs, cs * 0.6f); bits.burst(p.x, p.y, PETAL[puzzle.owner[c]], 5, cs * 2.4f, cs * 0.06f) }

        val by = ui.h - barH
        ui.rect(-ui.ox, by, ui.w, barH, Pal.PANEL)
        ui.rect(-ui.ox, by, ui.w, 2f, Pal.LINE)
        if (ui.button(24f, by + 14f, 210f, 80f, "من جديد", false, !over, icon = "restart")) restart()
        ui.text("الأزهار المتفتحة: ${puzzle.beds.count { game.blooms(it) }} من ${puzzle.beds.size}", 696f, by + 36f, 26f, Pal.INK, Al.R, Fonts.MED)
        ui.text("المس الحجر ليدور", 696f, by + 74f, 23f, Pal.MUTED, Al.R, Fonts.MED)
    }

    /** The water runs from stone to stone; where it is cut off it sinks away. */
    private fun flow(dt: Float) {
        for (c in 0 until n) {
            val from = puzzle.spring[c] >= 0 || (game.water[c] != 0 && owed[c] < 5f && (0..3).any { k ->
                val o = if (game.arms(c) shr k and 1 == 1) Canals.step(c, k, cfg.w, cfg.h) else -1
                o >= 0 && game.arms(o) shr (k xor 2) and 1 == 1 && game.far[o] == game.far[c] - 1 && wet[o] >= 0.99f && owed[o] < 5f })
            if (from) { if (wet[c] < 0.02f || dye[c] == 0) dye[c] = game.water[c] else if (dye[c] != game.water[c]) dye[c] = game.water[c]; wet[c] = minOf(1f, wet[c] + dt * 8.5f) }
            else wet[c] = maxOf(0f, wet[c] - dt * 5f)
        }
    }

    private fun water(s: Solid, c: Int, at: Matrix4, back: Float) {
        val u = if (puzzle.spring[c] >= 0) 1f else wet[c]
        if (u < 0.01f) return
        val col = WATER[if (dye[c] == 0) 1 shl maxOf(0, puzzle.spring[c]) else dye[c]]
        val arms = game.arms(c)
        // which side it comes from
        val inn = (0..3).firstOrNull { k -> arms shr k and 1 == 1 && Canals.step(c, k, cfg.w, cfg.h).let { it >= 0 && game.far[it] >= 0 && game.far[it] < game.far[c] && game.arms(it) shr (k xor 2) and 1 == 1 } } ?: -1
        val dry = game.water[c] == 0
        val sink = if (dry) 1f - u else 0f
        for (k in 0..3) if (arms shr k and 1 == 1) {
            val m = Matrix4(at).rotate(Vector3.Z, back - 90f * k)
            val g = if (dry || inn < 0) 1f else if (k == inn) minOf(1f, u * 2f) else (u * 2f - 1f).coerceIn(0f, 1f)
            if (g < 0.02f) continue
            // the strip lies along +y from the middle to the edge; the one it comes in by grows from the edge
            if (k == inn && !dry) m.translate(0f, 0.5f * (1f - g), 0f)
            m.translate(0f, 0f, -sink * 0.07f)
            s.draw(art.strip, Matrix4(m).scale(1f, g, 1f), col, glow = 0.16f, shadow = false)
            // light that drifts along
            if (g > 0.98f && !dry) for (q in 0..1) { val f = Geo.fract(t * 0.9f + q * 0.5f + c * 0.37f); val y = if (k == inn) 0.5f - f * 0.5f else f * 0.5f
                s.draw(art.gleam, Matrix4(m).translate((if (q == 0) -0.05f else 0.06f), y, 0f).scale(1f, 1f - kotlin.math.abs(f - 0.5f), 1f), mix(col, Pal.WHITE, 0.6f), alpha = 0.55f, glow = 0.4f, shadow = false) }
        }
        if (u > 0.5f || inn < 0) s.draw(art.mid, Matrix4(at).translate(0f, 0f, -sink * 0.07f), col, glow = 0.16f, shadow = false)
    }

    private fun flower(s: Solid, at: Matrix4, c: Int, o: Float) {
        val col = PETAL[puzzle.owner[c]]
        s.draw(art.bed, at, mix(col, Pal.WHITE, 0.12f))
        s.draw(art.stem, Matrix4(at).scale(1f, 1f, 0.55f + 0.45f * o), Pal.WHITE)
        val z = 0.2f + 0.34f * (0.4f + 0.6f * o)
        val sway = sin(t * 1.6f + c) * 4f * o
        for (k in 0 until 7) {
            // closed they stand up as a bud, open they lie round the middle
            val m = Matrix4(at).translate(0f, 0f, z).rotate(Vector3.X, sway).rotate(Vector3.Z, k * 51.43f).rotate(Vector3.Y, -72f + 58f * o).scale(0.62f + 0.48f * o, 0.62f + 0.48f * o, 1f)
            s.draw(art.petal, m, col, glow = -0.12f + 0.3f * o)
        }
        s.draw(art.heart, Matrix4(at).translate(0f, 0f, z).scale(0.5f + 0.6f * o, 0.5f + 0.6f * o, 0.5f + 0.6f * o), Pal.WHITE, glow = 0.2f * o)
    }

    // ---------- the solid shapes; one unit is a cell ----------
    private val art = Art()
    override fun dispose() = art.dispose()

    private inner class Art {
        private val all = ArrayList<Mesh>()
        private fun Geo.keep(): Mesh = mesh().also { all.add(it) }
        fun dispose() { for (x in all) x.dispose() }
        private val stones = HashMap<Int, Mesh>()

        /** A paving stone with a channel to each side in `arms`: low in the channel, high in the corners. */
        fun stone(arms: Int): Mesh = stones.getOrPut(arms) { Geo().run {
            val e = 0.487f; val q = (e - HALF)
            paint(Pal.hex("#8d8a80")).surface(0.3f).box(0f, 0f, 0f, 2 * e, 2 * e, 0.07f, 0.03f, 0.01f, 1)
            paint(Color.WHITE, 1f).surface(0.35f)
            for (x in intArrayOf(-1, 1)) for (y in intArrayOf(-1, 1)) box(x * (HALF + q / 2), y * (HALF + q / 2), 0.02f, q, q, DEEP, 0.03f, 0.022f, 2)
            for (k in 0..3) if (arms shr k and 1 == 0) { put(Matrix4().rotate(Vector3.Z, -90f * k)).box(0f, HALF + q / 2, 0.02f, 2 * HALF + 0.045f, q, DEEP - 0.001f, 0.01f, 0.022f, 2).home() }
            // a thin edge of glazed tile along the channel
            paint(Pal.hex("#2f8fa8")).surface(0.85f)
            for (k in 0..3) if (arms shr k and 1 == 1) { put(Matrix4().rotate(Vector3.Z, -90f * k)); for (x in intArrayOf(-1, 1)) box(x * (HALF + 0.035f), HALF + q / 2, 0.03f, 0.05f, q - 0.02f, DEEP - 0.002f, 0.01f, 0.012f, 1); home() }
            keep()
        } }
        val nails = Geo().run { paint(Pal.hex("#e2b04a")).surface(0.85f, 0.7f); for (x in intArrayOf(-1, 1)) for (y in intArrayOf(-1, 1)) { put(x * 0.37f, y * 0.37f, DEEP + 0.015f).lathe(floatArrayOf(0.06f, 0f, 0.05f, 0.025f, 0f, 0.04f), 14).home() }; keep() }
        val strip = Geo().run { paint(Color.WHITE, 1f).surface(0.95f).box(0f, 0.25f, LEVEL - 0.04f, 2 * HALF, 0.5f, 0.04f, 0f, 0f, 0); keep() }
        val mid = Geo().run { paint(Color.WHITE, 1f).surface(0.95f).box(0f, 0f, LEVEL - 0.04f, 2 * HALF, 2 * HALF, 0.041f, 0f, 0f, 0); keep() }
        val gleam = Geo().run { paint(Color.WHITE, 1f).surface(0.5f).flat(Geo.round(0f, 0f, 0.035f, 0.16f, 0.017f, 3), LEVEL + 0.004f); keep() }
        val drop = Geo().run { paint(Color.WHITE, 1f).surface(0.9f).ball(0.032f, 0f, 0f, 0f, 8); keep() }
        val spring = Geo().run {
            paint(Pal.hex("#f3ead6")).surface(0.6f).lathe(floatArrayOf(0.33f, 0.06f, 0.36f, 0.12f, 0.35f, 0.3f, 0.32f, 0.33f, 0.28f, 0.32f, 0.27f, 0.2f), 32)
            paint(Pal.hex("#2f8fa8")).surface(0.85f).lathe(floatArrayOf(0.355f, 0.17f, 0.368f, 0.19f, 0.366f, 0.24f, 0.352f, 0.26f), 32)
            paint(Pal.hex("#f3ead6")).surface(0.6f).lathe(floatArrayOf(0.07f, 0.2f, 0.05f, 0.34f, 0.07f, 0.36f, 0f, 0.36f), 16)
            keep()
        }
        val pool = Geo().run { paint(Color.WHITE, 1f).surface(0.95f).flat(Geo.poly(32, 0.29f), 0.26f); keep() }
        val bed = Geo().run {
            paint(Color.WHITE, 1f).surface(0.8f).lathe(floatArrayOf(0.26f, 0.06f, 0.29f, 0.1f, 0.31f, 0.24f, 0.3f, 0.27f, 0.26f, 0.27f, 0.25f, 0.22f), 30)
            paint(Pal.hex("#5b3a22")).surface(0.05f).lathe(floatArrayOf(0.26f, 0.22f, 0.15f, 0.245f, 0f, 0.25f), 24)
            keep()
        }
        val stem = Geo().run {
            paint(Pal.hex("#3f9a3a")).surface(0.4f).tube(floatArrayOf(0f, 0.01f, 0f), FloatArray(3), floatArrayOf(0.2f, 0.4f, 0.54f), 3, 0.022f, 8)
            for (k in 0 until 5) { put(Matrix4().translate(0f, 0f, 0.27f).rotate(Vector3.Z, k * 72f).rotate(Vector3.Y, -28f).translate(0.14f, 0f, 0f).scale(1.5f, 0.62f, 0.18f)).ball(0.1f, 0f, 0f, 0f, 12) }
            home(); keep()
        }
        /** A petal from the origin towards +x. */
        val petal = Geo().run { paint(Color.WHITE, 1f).surface(0.45f).put(Matrix4().translate(0.16f, 0f, 0f).scale(1.45f, 0.78f, 0.26f)).ball(0.11f, 0f, 0f, 0f, 14).home(); keep() }
        val heart = Geo().run { paint(Pal.hex("#ffcf33")).surface(0.3f).ball(0.085f, 0f, 0f, 0.02f, 16); paint(Pal.hex("#e59a12")); for (i in 0 until 7) ball(0.02f, cos(i * 0.9f) * 0.05f, sin(i * 0.9f) * 0.05f, 0.085f, 6); keep() }
        val ground = Geo().run {
            val w = cfg.w.toFloat(); val h = cfg.h.toFloat()
            paint(Pal.hex("#6ba64c")).surface(0.05f).flat(Geo.round(w / 2, -h / 2, w + 30f, h + 30f, 0f, 0), -0.12f)
            paint(Pal.hex("#b79b6a")).surface(0.25f).box(w / 2, -h / 2, -0.12f, w + 0.44f, h + 0.44f, 0.11f, 0.12f, 0.03f, 2)
            for (i in 0 until 90) { val a = i * 2.39996f; val r = 1f + i % 7 * 0.35f
                val x = w / 2 + cos(a) * (w / 2 + r); val y = -h / 2 + sin(a) * (h / 2 + r)
                if (x > -0.5f && x < w + 0.5f && y < 0.5f && y > -h - 0.5f) continue
                paint(Pal.hex(if (i % 3 == 0) "#4f8f3a" else "#5b9a42")).surface(0.1f).ball(0.16f + i % 4 * 0.05f, x, y, -0.06f, 10) }
            keep()
        }
        val grass: List<Mesh> = (0..2).map { k -> Geo().run {
            paint(Pal.hex("#7cb956")).surface(0.08f).box(0f, 0f, 0f, 0.974f, 0.974f, 0.13f, 0.06f, 0.05f, 2)
            val c = listOf("#ff7aa8", "#ffd34a", "#ffffff")
            for (i in 0 until 7) { val a = i * 2.4f + k; val r = 0.1f + 0.3f * ((i * 5 + k * 3) % 7) / 7f; val x = cos(a) * r; val y = sin(a) * r
                if (i % 2 == 0) { paint(Pal.hex(if (i % 4 == 0) "#4f9440" else "#5da54a")).surface(0.15f).ball(0.11f + 0.02f * (i % 3), x, y, 0.16f, 12) }
                else { paint(Pal.hex(c[(i + k) % 3])).surface(0.3f).ball(0.035f, x, y, 0.17f, 8) } }
            keep()
        } }
    }

    companion object {
        private const val HALF = 0.17f
        private const val DEEP = 0.2f
        private const val LEVEL = 0.155f
        /** Turquoise, rose and gold; where they mix the water is murky. */
        private val WATER = listOf("#35c4e8", "#2fc0ea", "#ff6fa8", "#8a7f73", "#ffc02e", "#8a7f73", "#8a7f73", "#8a7f73").map { Pal.hex(it) }
        private val PETAL = listOf("#4f8dff", "#ff4f93", "#ffab1a").map { Pal.hex(it) }
    }
}
