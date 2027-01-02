package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Mesh
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.Vector3
import com.pugroups.charara.logic.Cog
import com.pugroups.charara.logic.CogCfg
import com.pugroups.charara.logic.CogGame
import com.pugroups.charara.logic.Cogs
import com.pugroups.charara.logic.J
import com.pugroups.charara.logic.Kept
import com.pugroups.charara.logic.Trail
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** The works of an old clock: gears from the tray are set on pegs until the motor drives every star wheel, each the way its arrow says. */
class CogsView(private val api: GameApi, private val cfg: CogCfg) : GameView() {
    private val puzzle = Cogs.make(cfg)
    private var game = CogGame(puzzle)
    private val trail = Trail()
    private val n = puzzle.tray.size
    private val first = game.first
    private var t = 0f
    private var hints = 0
    private var over = false
    private var finishAt = -1f
    private var wonAt = -1f
    private var speed = 0f
    private var held = -1
    private var hintId = -1
    private var hintAt = -10f
    private val bits = Bits()

    /** Every gear: its angle, and for those of the tray where they are drawn (units, y down), how high and how large. */
    private val ang = FloatArray(game.count) { it * 0.7f }
    private val x = FloatArray(n); private val y = FloatArray(n); private val z = FloatArray(n); private val k = FloatArray(n)
    private val shine = FloatArray(puzzle.ends.size)

    private val rows = if (n > 4) 2 else 1
    private val perRow = (n + rows - 1) / rows
    private val small = minOf(0.72f, cfg.w / perRow.toFloat() / 6.7f)
    private val rowH = 6.5f * small
    private val trayY = cfg.h + 1.15f
    private fun homeX(i: Int): Float { val r = i / perRow; val m = minOf(perRow, n - r * perRow); return cfg.w / 2f + (i % perRow - (m - 1) / 2f) * (cfg.w / perRow.toFloat()) }
    private fun homeY(i: Int) = trayY + rowH * (i / perRow + 0.5f)

    init { api.title(api.level.name); api.enableHint(true); lay() }
    private fun lay() { for (i in 0 until n) { val g = game.gear(first + i); x[i] = g?.x?.toFloat() ?: homeX(i); y[i] = g?.y?.toFloat() ?: homeY(i); k[i] = if (g == null) small else 1f; z[i] = 0f } }

    private fun restart() { game = CogGame(puzzle); trail.clear(); over = false; finishAt = -1f; wonAt = -1f; held = -1; hintId = -1; api.sfx.swap() }
    override fun keep(lost: Boolean): Kept = from(trail, lost, hints, game::good)
    override fun resume(j: J) { game.resume(j); hints = j["hn"].int; trail.add(game.keep()); lay() }

    /** The hint sets one gear where it belongs and fixes it there. */
    override fun hint(): Boolean {
        if (over) return false
        val i = game.help()
        if (i < 0) return false
        hintId = i; hintAt = t; hints++
        api.sfx.chime(); changed()
        return true
    }
    override fun demo(stage: Int) { if (stage == 0) hint() else repeat(if (stage == 1) 1 else 20) { if (!game.won) game.help() }; if (game.won) changed() }

    private fun changed() {
        trail.add(game.keep())
        if (game.won) { over = true; wonAt = t; finishAt = t + 2.6f; api.sfx.win() }
        else if (game.jammed) { api.sfx.jam(); api.toast("تعطّلت التروس: ترسان متجاوران يدوران في الاتجاه نفسه.", 2.4f); if (game.lost) { over = true; finishAt = t + 1.4f } }
        else if (game.lost) { over = true; finishAt = t + 1.1f; api.sfx.jam() }
    }

    override fun draw(ui: Ui, dt: Float, top: Float) {
        t += dt
        if (finishAt in 0f..t) {
            finishAt = -1f
            if (game.won) api.win(if (hints == 0 && game.moved <= puzzle.least + 1) 3 else if (hints <= 1) 2 else 1, "دارت كل العجلات بعد ${game.moved} تركيبات.")
            else api.lose("انتهت التركيبات ولم تدُر كل العجلات.")
        }
        api.pill("التركيبات " + game.left)

        val barH = 108f
        val areaH = ui.h - barH - top
        ui.gradV(-ui.ox, top, ui.w, ui.h - top, Pal.hex("#54402f"), Pal.hex("#1e1510"))
        val w = cfg.w.toFloat(); val h = trayY + rows * rowH
        val u = minOf(676f / (w + 0.8f), areaH * 1.06f / (h + 1.2f))
        val x0 = (Ui.DW - u * w) / 2f
        val s = ui.solid
        s.board(-ui.ox, top, ui.w, areaH, x0 - u * 0.4f, -u * 0.5f, x0 + u * (w + 0.4f), u * (h + 0.3f), 17f, u * 0.5f)
        val base = Matrix4().translate(x0, 0f, 0f).scale(u, u, u)

        // ---- the finger ----
        val p = ui.ptr
        val f = s.pick(p.x, p.y, u * 0.4f); val fx = (f.x - x0) / u; val fy = f.y / u
        if (ui.enabled && !over) {
            if (p.pressed) {
                held = (0 until n).filter { !game.pinned[it] && hypot(x[it] - fx, y[it] - fy) < maxOf(1.35f, puzzle.tray[it] * k[it] + 0.35f) }.minByOrNull { hypot(x[it] - fx, y[it] - fy) } ?: -1
                if (held >= 0) api.sfx.lift()
            }
            if (held >= 0) {
                val i = held
                // the gear is drawn a little above the finger, so that the peg under it is seen
                val gx = fx; val gy = fy - 1f
                val peg = puzzle.pegs.indices.filter { game.on[i] == it || game.fits(i, it) }.minByOrNull { dist(it, gx, gy) }?.takeIf { dist(it, gx, gy) < 1.15f } ?: -1
                if (p.down) {
                    val tx = if (peg >= 0) puzzle.pegs[peg][0].toFloat() else gx; val ty = if (peg >= 0) puzzle.pegs[peg][1].toFloat() else gy
                    val e = minOf(1f, dt * 24f)
                    x[i] += (tx - x[i]) * e; y[i] += (ty - y[i]) * e; z[i] += ((if (peg >= 0) 0.45f else 1.1f) - z[i]) * e; k[i] += (1f - k[i]) * e
                } else {
                    held = -1
                    val was = game.on[i]
                    if (peg >= 0 && peg != was) { if (game.put(i, peg)) { api.sfx.snap(); if (game.won || game.jammed || game.lost) changed() else { trail.add(game.keep()) } } }
                    else if (peg < 0 && was >= 0 && gy > cfg.h - 0.2f) { game.put(i, -1); api.sfx.tick(); trail.add(game.keep()) }
                    else if (peg < 0 && gy < cfg.h) api.sfx.miss()
                }
            }
        } else held = -1
        if (hintId >= 0 && t - hintAt > 2f) hintId = -1

        for (i in 0 until n) if (i != held) {
            val g = game.gear(first + i); val e = minOf(1f, dt * 13f)
            x[i] += ((g?.x?.toFloat() ?: homeX(i)) - x[i]) * e; y[i] += ((g?.y?.toFloat() ?: homeY(i)) - y[i]) * e; z[i] += (0f - z[i]) * e; k[i] += ((if (g == null) small else 1f) - k[i]) * e
        }
        turn(dt)

        // ---- the picture ----
        s.draw(art.board, base, Pal.WHITE, flat = true)
        for ((i, q) in puzzle.pegs.withIndex()) {
            val can = held >= 0 && (game.on[held] == i || game.fits(held, i))
            s.draw(art.peg, Matrix4(base).translate(q[0].toFloat(), -q[1].toFloat(), 0f), Pal.WHITE, glow = if (can) 0.25f + 0.2f * sin(t * 7f) else 0f)
        }
        fun cog(mesh: Mesh, gx: Float, gy: Float, gz: Float, a: Float, size: Float, c: Color, glow: Float) =
            s.draw(mesh, Matrix4(base).translate(gx, -gy, 0.12f + gz).rotate(Vector3.Z, Math.toDegrees(a.toDouble()).toFloat()).scale(size, size, size), c, glow = glow)
        val jam = if (game.jammed) 0.12f * sin(t * 30f) else 0f
        cog(art.cogs[1], puzzle.motor.x.toFloat(), puzzle.motor.y.toFloat(), 0f, ang[0] + jam * 0.3f, 1f, Pal.hex("#f0552f"), 0.08f)
        cog(art.crank, puzzle.motor.x.toFloat(), puzzle.motor.y.toFloat(), 0f, ang[0] + jam * 0.3f, 1f, Pal.WHITE, 0f)
        for ((i, g) in puzzle.ends.withIndex()) {
            val sp = game.spin[1 + i]; val ok = sp != 0 && !game.jammed && (puzzle.want[i] == 0 || sp == puzzle.want[i])
            shine[i] += ((if (ok) 1f else 0f) - shine[i]) * minOf(1f, dt * 6f)
            cog(art.cogs[1], g.x.toFloat(), g.y.toFloat(), 0f, ang[1 + i], 1f, mix(Pal.hex("#4d6b86"), Pal.hex("#27c77c"), shine[i]), 0.25f * shine[i])
            cog(art.star, g.x.toFloat(), g.y.toFloat(), 0f, ang[1 + i], 1f + 0.06f * shine[i] * sin(t * 5f), mix(Pal.hex("#8fa3b5"), Pal.hex("#ffd84a"), shine[i]), 0.5f * shine[i])
            if (puzzle.want[i] != 0) s.draw(art.arrow, Matrix4(base).translate(g.x.toFloat(), -g.y.toFloat(), 0.72f).scale(puzzle.want[i].toFloat(), 1f, 1f).rotate(Vector3.Z, -t * 40f), if (sp != 0 && !ok) Pal.hex("#ff5a4a") else Pal.WHITE, glow = 0.4f, shadow = false)
        }
        for (i in 0 until n) {
            val r = puzzle.tray[i]
            val wrong = game.jammed && game.spin[first + i] != 0
            cog(art.cogs[r - 1], x[i], y[i], z[i], ang[first + i] + (if (wrong) jam * 0.3f else 0f), k[i], if (wrong) Pal.hex("#e8604a") else Pal.hex(METAL[r - 1]), if (i == held) 0.12f else if (i == hintId) 0.3f + 0.2f * sin(t * 9f) else 0f)
            if (game.pinned[i]) cog(art.nut, x[i], y[i], z[i], 0f, k[i], Pal.WHITE, 0f)
        }
        s.flush()
        bits.draw(ui, dt)
        if (wonAt >= 0f && (t * 9f).toInt() != ((t - dt) * 9f).toInt()) { val g = puzzle.ends[(t * 9f).toInt() % puzzle.ends.size]; val q = s.project(x0 + g.x * u, g.y * u, u * 0.7f); bits.burst(q.x, q.y, Pal.GOLD, 6, u * 6f, u * 0.14f) }

        val by = ui.h - barH
        ui.rect(-ui.ox, by, ui.w, barH, Pal.PANEL)
        ui.rect(-ui.ox, by, ui.w, 2f, Pal.LINE)
        if (ui.button(24f, by + 14f, 210f, 80f, "من جديد", false, !over, icon = "restart")) restart()
        val turning = puzzle.ends.indices.count { game.spin[it + 1] != 0 && !game.jammed && (puzzle.want[it] == 0 || puzzle.want[it] == game.spin[it + 1]) }
        ui.text("عجلات النجوم الدائرة: $turning من ${puzzle.ends.size}", 696f, by + 36f, 26f, Pal.INK, Al.R, Fonts.MED)
        ui.text(if (cfg.turning) "كل عجلة تدور باتجاه سهمها" else "اسحب التروس إلى الأوتاد", 696f, by + 74f, 23f, Pal.MUTED, Al.R, Fonts.MED)
    }
    private fun dist(p: Int, gx: Float, gy: Float) = hypot(puzzle.pegs[p][0] - gx, puzzle.pegs[p][1] - gy)

    /** The motor turns; every gear that meshes with another stands so that its teeth lie in the other's gaps. */
    private fun turn(dt: Float) {
        speed += ((if (game.jammed) 0f else if (wonAt >= 0f) 3.2f else 1.3f) - speed) * minOf(1f, dt * 5f)
        ang[0] -= speed * dt
        val g = Array<Cog?>(game.count) { if (it - first == held) null else game.gear(it) }
        val seen = BooleanArray(g.size)
        val q = ArrayDeque<Int>()
        for (root in g.indices) {
            if (seen[root] || g[root] == null) continue
            seen[root] = true; q.add(root)
            while (q.isNotEmpty()) {
                val a = q.removeFirst(); val ga = g[a]!!
                for (b in g.indices) {
                    val gb = g[b] ?: continue
                    if (seen[b] || Cogs.meet(ga, gb) != 0) continue
                    seen[b] = true; q.add(b)
                    val to = atan2(-(gb.y - ga.y).toFloat(), (gb.x - ga.x).toFloat())
                    val na = ga.r * TEETH; val nb = gb.r * TEETH; val full = 2f * PI.toFloat()
                    ang[b] = to + PI.toFloat() - full / nb * (0.5f - na * (to - ang[a]) / full)
                }
            }
        }
    }

    // ---------- the solid shapes; one unit is a unit ----------
    private val art = Art()
    override fun dispose() = art.dispose()

    private inner class Art {
        private val all = ArrayList<Mesh>()
        private fun Geo.keep(): Mesh = mesh().also { all.add(it) }
        fun dispose() { for (x in all) x.dispose() }
        private val brass = Pal.hex("#dcae4f")

        val board = Geo().run {
            val w = cfg.w.toFloat(); val h = cfg.h.toFloat()
            paint(Pal.hex("#7a5335")).surface(0.45f, 0f, 1f).box(w / 2, -h / 2, -0.5f, w + 0.5f, h + 0.5f, 0.42f, 0.4f, 0.08f, 2)
            paint(Pal.hex("#c9ab7c")).surface(0.35f, 0f, 0.5f).box(w / 2, -h / 2, -0.5f, w + 0.1f, h + 0.1f, 0.47f, 0.3f, 0.03f, 1)
            // fine engraved circles
            paint(Pal.hex("#b89666")).surface(0.3f)
            for ((i, c) in listOf(w * 0.3f to -h * 0.3f, w * 0.72f to -h * 0.66f).withIndex()) for (q in 1..2) { put(c.first, c.second, 0f).lathe(floatArrayOf(q * 1.1f + i * 0.3f + 0.04f, -0.026f, q * 1.1f + i * 0.3f - 0.04f, -0.026f), 60).home() }
            paint(Pal.hex("#4a3021")).surface(0.3f, 0f, 1f).box(w / 2, -(trayY + rows * rowH / 2), -0.5f, w + 0.5f, rows * rowH + 0.5f, 0.45f, 0.4f, 0.08f, 2)
            paint(brass).surface(0.85f, 0.7f); for (a in 0..1) for (b in 0..1) put(a * (w - 0.5f) + 0.25f, -b * (h - 0.5f) - 0.25f, -0.04f).lathe(floatArrayOf(0.16f, 0f, 0.14f, 0.06f, 0f, 0.1f), 16).home()
            keep()
        }
        val peg = Geo().run {
            paint(Pal.hex("#8a6a3a")).surface(0.6f, 0.4f).lathe(floatArrayOf(0.34f, -0.03f, 0.32f, 0.05f, 0.18f, 0.07f), 24)
            paint(Pal.hex("#f2d79a")).surface(0.9f, 0.7f).lathe(floatArrayOf(0.17f, 0f, 0.17f, 0.6f, 0.12f, 0.68f, 0f, 0.7f), 20)
            keep()
        }
        /** Gears of radius 1, 2 and 3 with 8 teeth to the unit; a tooth points along +x. */
        val cogs: List<Mesh> = (1..3).map { r -> Geo().run {
            val n = r * TEETH; val pts = FloatArray(n * 8)
            for (i in 0 until n) for ((q, f) in listOf(-0.3f to -0.13f, -0.15f to 0.1f, 0.15f to 0.1f, 0.3f to -0.13f).withIndex()) { val a = (i + f.first) / n * 2f * PI.toFloat(); val l = r + f.second; pts[(i * 4 + q) * 2] = cos(a) * l; pts[(i * 4 + q) * 2 + 1] = sin(a) * l }
            paint(Color.WHITE, 1f).surface(0.75f, 0.5f).slab(pts, 0f, 0.34f, 0.035f, 2)
            // a raised rim, a hub, and round openings between them
            val o = r - 0.3f
            paint(Color.WHITE, 0.8f).surface(0.8f, 0.55f).lathe(floatArrayOf(o, 0.335f, o - 0.02f, 0.4f, o - 0.12f, 0.4f, o - 0.14f, 0.335f), 20 + r * 12)
            if (r > 1) { val m = (o - 0.14f + 0.36f) / 2f; val c = if (r == 2) 5 else 8; val hole = minOf((o - 0.14f - 0.36f) * 0.4f, m * sin(PI.toFloat() / c) - 0.1f)
                for (i in 0 until c) { val a = i * 2f * PI.toFloat() / c; put(cos(a) * m, sin(a) * m, 0.342f); paint(Pal.hex("#2b2119")).surface(0.25f).flat(Geo.poly(22, hole), 0f); paint(Color.WHITE, 0.7f).surface(0.8f, 0.55f).lathe(floatArrayOf(hole + 0.05f, -0.004f, hole + 0.03f, 0.03f, hole, 0.03f, hole - 0.01f, -0.004f), 22).home() } }
            paint(brass).surface(0.88f, 0.7f).lathe(floatArrayOf(0.34f, 0.33f, 0.31f, 0.47f, 0.24f, 0.5f, 0f, 0.5f), 26)
            paint(Pal.hex("#6a4a1e")).surface(0.5f).flat(Geo.poly(20, 0.13f), 0.504f)
            keep()
        } }
        val star = Geo().run { put(0f, 0f, 0.5f).paint(Color.WHITE, 1f).surface(0.8f, 0.3f).slab(FloatArray(20) { val i = it / 2; val a = i * PI.toFloat() / 5; val l = if (i % 2 == 0) 0.95f else 0.44f; if (it % 2 == 0) cos(a) * l else sin(a) * l }, 0f, 0.14f, 0.05f, 2).home(); keep() }
        val crank = Geo().run {
            paint(Pal.hex("#f7e3b5")).surface(0.8f, 0.4f).box(0.5f, 0f, 0.5f, 1.35f, 0.36f, 0.12f, 0.17f, 0.03f, 2)
            put(1f, 0f, 0.6f).paint(Pal.hex("#3a2a1c")).surface(0.6f).lathe(floatArrayOf(0.2f, 0f, 0.22f, 0.3f, 0.14f, 0.42f, 0f, 0.44f), 20).home()
            put(0f, 0f, 0.6f).paint(brass).surface(0.88f, 0.7f).lathe(floatArrayOf(0.22f, 0f, 0.18f, 0.1f, 0f, 0.13f), 20).home()
            keep()
        }
        /** Two bent arrows that go round to the right. */
        val arrow = Geo().run {
            paint(Color.WHITE, 1f).surface(0.3f)
            for (q in 0..1) { put(Matrix4().rotate(Vector3.Z, 180f * q)); val r = 1.32f
                lathe(floatArrayOf(r + 0.07f, 0f, r - 0.07f, 0f), 20, 20f, 100f).lathe(floatArrayOf(r - 0.07f, 0f, r + 0.07f, 0f), 20, 20f, 100f)
                val a = Math.toRadians(20.0); val c = cos(a).toFloat(); val k = sin(a).toFloat()
                val a1 = vert(c * (r - 0.24f), k * (r - 0.24f), 0f, 0f, 0f, 1f); val a2 = vert(c * r + k * 0.42f, k * r - c * 0.42f, 0f, 0f, 0f, 1f); val a3 = vert(c * (r + 0.24f), k * (r + 0.24f), 0f, 0f, 0f, 1f); tri(a1, a2, a3); tri(a3, a2, a1); home() }
            keep()
        }
        val nut = Geo().run { put(0f, 0f, 0.5f).paint(Pal.hex("#f5e6bd")).surface(0.9f, 0.7f).slab(Geo.poly(6, 0.27f), 0f, 0.13f, 0.03f, 2).home(); keep() }
    }

    companion object {
        private const val TEETH = 8
        private val METAL = listOf("#e08a52", "#e6c05a", "#8fb4d6")
    }
}
