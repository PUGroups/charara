package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Mesh
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.Vector3
import com.pugroups.charara.logic.J
import com.pugroups.charara.logic.Kept
import com.pugroups.charara.logic.Trail
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin
import com.pugroups.charara.logic.Beam
import com.pugroups.charara.logic.BridgeCfg
import com.pugroups.charara.logic.BridgeGame
import com.pugroups.charara.logic.Bridges
import com.pugroups.charara.logic.Joint
import com.pugroups.charara.logic.Strain

/** A river between two banks: beams are drawn from joint to joint under or over the road, then the loaded cart drives over, and every beam shows how hard it has to hold. */
class BridgeView(private val api: GameApi, private val cfg: BridgeCfg) : GameView() {
    private val puzzle = Bridges.make(cfg)
    private var game = BridgeGame(puzzle)
    private val trail = Trail()
    private val gap = cfg.gap
    private var t = 0f
    private var hints = 0
    private var over = false
    private var finishAt = -1f
    private var ride: List<Strain> = emptyList()
    private var rideAt = -1f
    private var fallAt = -1f
    private var splash = false
    private var weak: Beam? = null
    private var hinted: Beam? = null
    private var hintAt = -10f
    private var held: Joint? = null
    private var moved = false
    private val since = HashMap<Beam, Float>()
    private val bits = Bits()
    private val low = -minOf(-cfg.down, puzzle.anchors.minOf { it.y })
    private val joints = (0..gap).flatMap { x -> (-cfg.down..cfg.up).map { Joint(x, it) } } + puzzle.anchors.filter { it.y < -cfg.down }

    init { api.title(api.level.name); api.enableHint(true) }

    private fun restart() { game = BridgeGame(puzzle); trail.clear(); since.clear(); over = false; finishAt = -1f; rideAt = -1f; fallAt = -1f; weak = null; hinted = null; held = null; api.sfx.swap() }
    override fun keep(lost: Boolean): Kept = from(trail, lost, hints, game::good)
    override fun resume(j: J) { game.resume(j); hints = j["hn"].int; trail.add(game.keep()) }
    override fun hint(): Boolean {
        if (over || rideAt >= 0f) return false
        val b = game.help() ?: run { api.toast("الجسر مكتمل. اضغط انطلق."); return false }
        since[b] = t; hinted = b; hintAt = t; hints++; trail.add(game.keep())
        api.sfx.chime()
        return true
    }
    override fun demo(stage: Int) { if (stage == 0) hint() else if (stage == 1) { for (b in puzzle.solution.take(puzzle.solution.size * 2 / 3)) add(b) } else { for (b in puzzle.solution) add(b); go() } }

    private fun add(b: Beam): Boolean { if (!game.add(b)) return false; since[b] = t; if (weak == b) weak = null; trail.add(game.keep()); api.sfx.snap(); return true }
    private fun go() {
        if (over || rideAt >= 0f) return
        ride = game.drive(); if (ride.isEmpty()) return
        rideAt = t; fallAt = -1f; splash = false; weak = null; hinted = null; held = null
        trail.add(game.keep()); api.sfx.swap()
        if (game.won || game.lost) over = true
    }

    override fun draw(ui: Ui, dt: Float, top: Float) {
        t += dt
        if (finishAt in 0f..t) {
            finishAt = -1f
            if (game.won) api.win(if (hints == 0 && game.tried == 1) 3 else if (hints <= 2 && game.tried <= 2) 2 else 1, if (game.tried == 1) "صمد الجسر من أول محاولة." else "صمد الجسر وعبرت العربة.")
            else api.lose("انتهت المحاولات ولم تعبر العربة.")
        }
        api.pill("المحاولات " + game.left)
        val barH = 108f
        val areaH = ui.h - barH - top
        ui.gradV(-ui.ox, top, ui.w, areaH * 0.7f, Pal.hex("#8fd0ee"), Pal.hex("#f6ead0"))
        ui.gradV(-ui.ox, top + areaH * 0.7f, ui.w, areaH * 0.3f, Pal.hex("#f6ead0"), Pal.hex("#e8d3a4"))
        val s = ui.solid
        val head = cfg.up + 1.9f; val foot = low + 2.3f
        val wide = gap + 2.1f
        val u = minOf(700f / wide, areaH * 0.97f / (head + foot))
        // the scene sits in the middle, and the ground goes on to the edges
        val mid = top + areaH * 0.5f
        val half = areaH / u / 2f
        val cy = (foot - head) / 2f
        s.board(-ui.ox, top, ui.w, areaH, 360f - wide / 2f * u, (cy - half) * u, 360f + wide / 2f * u, (cy + half) * u, -9f, 0f)
        val base = Matrix4().translate(360f - gap / 2f * u, 0f, 0f).scale(u, u, u)

        // ---- how far the cart is ----
        var at = -0.95f; var now: Strain? = null; var k = 0f
        if (rideAt >= 0f) {
            at = -0.95f + (t - rideAt) * 1.55f
            val last = ride.last()
            if (last.falls && at >= last.at && fallAt < 0f) { fallAt = t; api.sfx.jam(); weak = last.broken }
            if (fallAt >= 0f) { at = last.at; now = last; k = t - fallAt }
            else { at = minOf(at, gap + 0.95f); now = if (at in 0f..gap.toFloat()) ride[(at * 6f + 0.5f).toInt().coerceIn(0, ride.size - 1)] else null
                if (at >= gap + 0.95f && finishAt < 0f && t - rideAt < 100f && game.won && !splash) { splash = true; finishAt = t + 1.5f; api.sfx.win(); for (i in 0..5) bits.burst(120f + i * 96f, mid - 120f, if (i % 2 == 0) Pal.GOLD else Pal.hex("#39d07a"), 12, u * 4f, u * 0.1f) } }
            if (fallAt >= 0f && k > 0.55f && !splash) { splash = true; val q = s.project(360f + (at - gap / 2f) * u, (low + 1.1f) * u, 0f); bits.burst(q.x, q.y, Pal.hex("#d8f4ff"), 30, u * 5f, u * 0.12f) }
            if (fallAt >= 0f && k > 1.7f) { rideAt = -1f; fallAt = -1f; if (game.lost) finishAt = t else api.toast(if (weak != null) "انكسرت العارضة الحمراء. قوّ الجسر حولها." else "انهار الطريق. ادعمه بعوارض.", 2.6f) }
        }
        fun drop(j: Joint) = if (fallAt < 0f || j in puzzle.anchors) 0f else 5.5f * k * k * (1f - 0.35f * abs(j.x - at) / gap).coerceAtLeast(0.3f)
        fun pos(j: Joint, o: Int): Float { val d = now?.shift?.get(j); return (if (o == 0) j.x.toFloat() else j.y.toFloat()) + (d?.get(o) ?: 0f).coerceIn(-0.5f, 0.5f) - (if (o == 1) drop(j) else 0f) }

        // ---- the finger ----
        val p = ui.ptr
        val f = s.pick(p.x, p.y, 0.34f * u); val fx = (f.x - 360f) / u + gap / 2f; val fy = -f.y / u
        if (ui.enabled && !over && rideAt < 0f) {
            if (p.pressed && p.y > top && p.y < ui.h - barH) { moved = false; held = joints.minByOrNull { hypot(it.x - fx, it.y - fy) }?.takeIf { hypot(it.x - fx, it.y - fy) < 0.55f } }
            val h = held
            if (h != null && p.down) {
                if (hypot(p.x - p.downX, p.y - p.downY) > 24f) moved = true
                val q = joints.filter { Bridges.near(h, it) }.minByOrNull { hypot(it.x - fx, it.y - fy) }
                if (moved && q != null && hypot(q.x - fx, q.y - fy) < 0.34f) { val b = Bridges.beam(h, q); if (b !in game.beams && b !in puzzle.road && !(h in puzzle.anchors && q in puzzle.anchors)) { if (!add(b)) { api.sfx.miss(); if (game.spare <= 0) api.toast("لم تبق عوارض. المس عارضة لتزيلها.", 2f) } }; held = q }
            }
            if (!p.down) held = null
            if (p.tap && hypot(p.tapX - p.downX, p.tapY - p.downY) < 24f && p.tapY > top && p.tapY < ui.h - barH) {
                val b = game.beams.minByOrNull { hypot((it.a.x + it.b.x) / 2f - fx, (it.a.y + it.b.y) / 2f - fy) }
                if (b != null && hypot((b.a.x + b.b.x) / 2f - fx, (b.a.y + b.b.y) / 2f - fy) < 0.34f) { game.take(b); if (weak == b) weak = null; api.sfx.lift(); trail.add(game.keep()) }
            }
        } else held = null

        // ---- the picture ----
        s.draw(art.land, base, Pal.WHITE)
        for (i in 0..2) s.draw(art.water, Matrix4(base).translate(gap / 2f + ((t * (0.18f + i * 0.1f) + i * 2.7f) % 2f) - 1f, -(low + 1.15f + i * 0.07f) + 0.035f * sin(t * 1.4f + i * 2f), -1.3f + i * 0.95f), WATER[i], alpha = 0.85f, glow = 0.05f, shadow = false)
        fun bar(mesh: Mesh, b: Beam, z: Float, c: Color, glow: Float, grow: Float = 1f) {
            val x0 = pos(b.a, 0); val y0 = pos(b.a, 1); val x1 = pos(b.b, 0); val y1 = pos(b.b, 1)
            val snapped = b == weak && fallAt >= 0f
            s.draw(mesh, Matrix4(base).translate((x0 + x1) / 2f, (y0 + y1) / 2f - (if (snapped) 6f * k * k else 0f), z).rotate(Vector3.Z, Math.toDegrees(kotlin.math.atan2(y1 - y0, x1 - x0).toDouble()).toFloat() + (if (snapped) 150f * k else 0f)).scale(hypot(x1 - x0, y1 - y0) * grow, grow, grow), c, glow = glow)
        }
        for (b in puzzle.road) bar(art.road, b, 0f, Pal.WHITE, 0f)
        for (b in game.beams) {
            val v = now?.stress?.get(b)?.let { abs(it) }
            val c = if (v != null) (if (v < 0.5f) mix(Pal.hex("#3fcf7a"), Pal.hex("#ffc93c"), v * 2f) else mix(Pal.hex("#ffc93c"), Pal.hex("#f2382c"), minOf(1f, v * 2f - 1f))) else if (b == weak) Pal.hex("#f2382c") else WOOD
            val g = if (b == hinted && t - hintAt < 3f) 0.3f + 0.25f * sin(t * 8f) else if (v != null) 0.12f else if (b == weak) 0.15f + 0.15f * sin(t * 6f) else 0f
            val pop = ((t - (since[b] ?: -9f)) / 0.18f).coerceIn(0.2f, 1f)
            for (z in SIDES) bar(art.beam, b, z, c, g, pop)
        }
        // the joints; in reach of the finger they light up
        val used = HashSet<Joint>(); for (b in game.beams) { used.add(b.a); used.add(b.b) }
        for (j in joints) {
            val h = held; val near = h != null && (j == h || Bridges.near(h, j)) && !(h in puzzle.anchors && j in puzzle.anchors && j != h)
            val fixed = j in puzzle.anchors
            if (rideAt >= 0f && j !in used && !fixed && j.y != 0) continue
            val m = if (fixed) art.anchor else if (j in used || j.y == 0) art.joint else art.spot
            for (z in SIDES) { if (m === art.spot && z < 0f) continue
                s.draw(m, Matrix4(base).translate(pos(j, 0), pos(j, 1), z + 0.07f).scale(if (near) 1.25f else 1f, if (near) 1.25f else 1f, 1f), if (near) Pal.GOLD else if (m === art.spot) Pal.hex("#fff6e0") else if (fixed) Pal.hex("#d9483a") else Pal.hex("#e2b65c"), alpha = if (m === art.spot && !near) 0.8f else 1f, glow = if (near) 0.4f else if (m === art.spot) 0.2f else 0f, shadow = m !== art.spot) }
        }
        held?.let { h -> if (moved) { val l = hypot(fx - h.x, fy - h.y).coerceAtMost(1.45f); val a = Math.toDegrees(kotlin.math.atan2(fy - h.y, fx - h.x).toDouble()).toFloat()
            s.draw(art.beam, Matrix4(base).translate(h.x.toFloat(), h.y.toFloat(), SIDES[1]).rotate(Vector3.Z, a).translate(l / 2f, 0f, 0f).scale(maxOf(0.05f, l), 1f, 1f), Pal.GOLD, alpha = 0.6f, glow = 0.3f, shadow = false) } }
        // the cart goes between the two sides
        val cx = at; val i0 = at.coerceIn(0f, gap - 0.001f).toInt()
        val ya = pos(Joint(i0, 0), 1); val yb = pos(Joint(i0 + 1, 0), 1); val q = (at - i0).coerceIn(0f, 1f)
        val onRoad = at > 0f && at < gap
        val y = if (onRoad) ya + (yb - ya) * q else 0f
        val lean = if (onRoad) Math.toDegrees(kotlin.math.atan2(yb - ya, 1f).toDouble()).toFloat().coerceIn(-50f, 50f) else 0f
        val cm = Matrix4(base).translate(cx, maxOf(y, -low - 3.2f) + 0.06f, 0f).rotate(Vector3.Z, lean)
        s.draw(art.cart, cm, Pal.WHITE)
        for (x in floatArrayOf(-0.22f, 0.22f)) for (z in floatArrayOf(-0.23f, 0.21f)) s.draw(art.wheel, Matrix4(cm).translate(x, 0.12f, z).rotate(Vector3.Z, -at / 0.12f * 57.3f), Pal.WHITE)
        s.flush()
        bits.draw(ui, dt)
        val n = s.project(360f + (cx - gap / 2f) * u, -(y + 0.46f) * u, 0.24f * u)
        if (fallAt < 0f) { ui.text("${cfg.load}", n.x + 1.5f, n.y + 2f, u * 0.24f, Pal.hex("#3a2212"), Al.C, Fonts.BOLD, 0.6f); ui.text("${cfg.load}", n.x, n.y, u * 0.24f, Pal.WHITE, Al.C, Fonts.BOLD) }

        val yy = ui.h - barH
        ui.rect(-ui.ox, yy, ui.w, barH, Pal.PANEL)
        ui.rect(-ui.ox, yy, ui.w, 2f, Pal.LINE)
        if (ui.button(20f, yy + 14f, 200f, 80f, "انطلق", true, !over && rideAt < 0f, icon = "play")) go()
        if (ui.button(232f, yy + 14f, 176f, 80f, "من جديد", false, !over && rideAt < 0f, icon = "restart")) restart()
        ui.text("العوارض: ${game.spare}", 700f, yy + 36f, 27f, Pal.INK, Al.R, Fonts.MED)
        ui.text("اسحب من نقطة إلى نقطة", 700f, yy + 74f, 22f, Pal.MUTED, Al.R, Fonts.MED)
    }

    private val art = Art()
    override fun dispose() = art.dispose()
    private inner class Art {
        private val all = ArrayList<Mesh>()
        private fun Geo.keep(): Mesh = mesh().also { all.add(it) }
        fun dispose() { for (x in all) x.dispose() }

        /** The banks with their cliffs, grass and far hills, and the rock. */
        val land = Geo(9000).run {
            val g = gap.toFloat()
            for (side in 0..1) { val x = if (side == 0) -4f else g + 4f
                val d = if (side == 0) -1f else 1f
                paint(Pal.hex("#b98e62")).surface(0.1f).box(x + d * 0.03f, -9.1f, -1.5f, 8f, 18f, 2.6f, 0f, 0.06f, 2)
                for (i in 0..17) { paint(Pal.hex(if (i % 2 == 0) "#a87c52" else "#c9a073")).box(x + d * 0.01f, -0.55f - i * 0.8f, -1.49f, 8f, 0.34f, 2.62f, 0f, 0.05f, 2) }
                paint(Pal.hex("#6fb552")).surface(0.1f).box(x + d * 0.02f, -0.09f, -1.52f, 8f, 0.2f, 2.66f, 0f, 0.07f, 2)
                paint(Pal.hex("#8d8478")).surface(0.15f).box(x + d * 0.02f, 0.008f, -0.36f, 8f, 0.03f, 0.72f, 0f, 0f, 0)
                // trees stand behind the road
                for (i in 0..1) { val tx = (if (side == 0) -0.72f - i * 0.75f else g + 0.72f + i * 0.75f)
                    put(Matrix4().translate(tx, 0f, -1.05f - i * 0.2f).rotate(Vector3.X, -90f)).paint(Pal.hex("#7a5230")).surface(0.2f, 0f, 1f).lathe(floatArrayOf(0.07f, 0f, 0.05f, 0.5f), 10).home()
                    paint(Pal.hex(if (i == 0) "#4f9a48" else "#3f8a4c")).surface(0.1f).ball(0.34f, tx, 0.72f, -1.05f - i * 0.2f, 18).ball(0.24f, tx + 0.18f, 0.98f, -1.05f - i * 0.2f, 14) } }
            // far hills
            for (i in 0..5) { paint(Pal.hex(if (i % 2 == 0) "#a9c7a0" else "#bcd3ac")).surface(0f).ball(2.1f + i % 3 * 0.5f, -3f + i * (g + 6f) / 5f, -low - 1.6f, -6f, 26) }
            for (j in puzzle.anchors) if (j.x in 1 until gap) { paint(Pal.hex("#9a8f86")).surface(0.15f).put(Matrix4().translate(j.x.toFloat(), -low - 9f, 0f).rotate(Vector3.X, -90f)).lathe(floatArrayOf(1.1f, 0f, 0.62f, 7.4f, 0.42f, 8.2f, 0.34f, 8.75f, 0.26f, 8.93f, 0f, 8.96f), 9).home() }
            keep()
        }
        val water = Geo().run {
            val m = 90; val l = -gap / 2f - 2f; val w = gap + 4f
            paint(Color.WHITE, 1f).surface(0.9f)
            for (i in 0 until m) { val x0 = l + w * i / m; val x1 = l + w * (i + 1) / m; fun y(x: Float) = 0.05f * sin(x * 3.1416f)
                face(vert(x0, -16f, 0f, 0f, 0.3f, 1f), vert(x1, -16f, 0f, 0f, 0.3f, 1f), vert(x1, y(x1), 0f, 0f, 0.5f, 1f), vert(x0, y(x0), 0f, 0f, 0.5f, 1f)) }
            keep()
        }
        /** A beam of length one along x. */
        val beam = Geo().run { paint(Color.WHITE, 1f).surface(0.45f, 0f, 1f).box(0f, 0f, -0.05f, 1f, 0.12f, 0.1f, 0f, 0.02f, 2, bottom = true); keep() }
        val road = Geo().run { paint(Pal.hex("#a9784a")).surface(0.3f, 0f, 1f).box(0f, -0.02f, -0.36f, 1f, 0.09f, 0.72f, 0f, 0.015f, 1)
            for (i in 0..5) { paint(Pal.hex(if (i % 2 == 0) "#c89a66" else "#b98a56")).box(-0.5f + (i + 0.5f) / 6f, 0.045f, -0.35f, 0.15f, 0.04f, 0.7f, 0f, 0.008f, 1) }; keep() }
        val joint = Geo().run { paint(Color.WHITE, 1f).surface(0.85f, 0.6f).lathe(floatArrayOf(0.1f, -0.03f, 0.1f, 0.02f, 0.07f, 0.04f, 0f, 0.04f), 18); keep() }
        val anchor = Geo().run { paint(Color.WHITE, 1f).surface(0.6f, 0.2f).lathe(floatArrayOf(0.15f, -0.05f, 0.15f, 0.02f, 0.12f, 0.045f, 0.06f, 0.045f), 22); paint(Pal.hex("#f4e9d2")).surface(0.8f, 0.6f).lathe(floatArrayOf(0.06f, 0.05f, 0f, 0.055f), 14); keep() }
        val spot = Geo().run { paint(Color.WHITE, 1f).surface(0.2f).lathe(floatArrayOf(0.075f, 0f, 0f, 0.01f), 18); keep() }
        val cart = Geo().run {
            paint(Pal.hex("#8a5a32")).surface(0.4f, 0f, 1f).box(0f, 0.22f, -0.2f, 0.74f, 0.1f, 0.4f, 0f, 0.02f, 1)
            paint(Pal.hex("#d8703a")).surface(0.35f, 0f, 0.6f).box(0f, 0.47f, -0.19f, 0.56f, 0.4f, 0.38f, 0f, 0.03f, 2)
            paint(Pal.hex("#a84e24")).surface(0.35f, 0f, 0.6f); for (y in floatArrayOf(0.3f, 0.64f)) box(0f, y, 0.17f, 0.56f, 0.05f, 0.04f, 0f, 0.01f, 1)
            for (x in floatArrayOf(-0.255f, 0.255f)) box(x, 0.47f, 0.17f, 0.05f, 0.4f, 0.04f, 0f, 0.01f, 1); keep() }
        val wheel = Geo().run { paint(Pal.hex("#2f2a28")).surface(0.4f).lathe(floatArrayOf(0.13f, 0f, 0.13f, 0.05f, 0.09f, 0.055f), 22); paint(Pal.hex("#e2b65c")).surface(0.7f, 0.5f).lathe(floatArrayOf(0.09f, 0.045f, 0f, 0.045f), 22); paint(Pal.hex("#6b4a20")).box(0f, 0f, 0.046f, 0.16f, 0.03f, 0.008f, 0f, 0f, 0).box(0f, 0f, 0.046f, 0.03f, 0.16f, 0.008f, 0f, 0f, 0); keep() }
    }

    companion object {
        private val SIDES = floatArrayOf(-0.4f, 0.4f)
        private val WOOD = Pal.hex("#c07f43")
        private val WATER = listOf("#2f93b8", "#45add0", "#257fa6").map { Pal.hex(it) }
    }
}
