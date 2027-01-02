package com.pugroups.charara

import com.badlogic.gdx.graphics.Mesh
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.Vector3
import com.pugroups.charara.logic.GoodsCfg
import com.pugroups.charara.logic.GoodsGame
import com.pugroups.charara.logic.GoodsGen
import com.pugroups.charara.logic.J
import com.pugroups.charara.logic.Kept
import com.pugroups.charara.logic.Trail
import kotlin.math.abs
import kotlin.math.sin

/**
 * The goods of a market on their shelves: a thing is dragged to an empty place of another shelf (or touched, and then the shelf). Three alike on one shelf
 * are sold, and the next row comes to the front. The moves are numbered; one more shelf can be bought.
 */
class GoodsView(private val api: GameApi, private val cfg: GoodsCfg) : GameView() {
    private val puzzle = GoodsGen.make(cfg)
    private var game = GoodsGame(puzzle)
    private val trail = Trail()
    private var t = 0f
    private var hints = 0
    private var over = false
    private var lost = false
    private var finishAt = -1f
    private var hintFrom = -1
    private var hintTo = -1
    private var hintAt = -10f

    /** A thing in front: where it is now, in cells (x to the right, y down, z to the player), and where it belongs. */
    private class Thing(val kind: Int, var x: Float, var y: Float, var z: Float) { var wait = 0f; var gone = -1f; var spin = 0f; var hop = 0f }
    private var things = arrayOfNulls<Thing>(game.front.size)
    private val sold = ArrayList<Thing>()
    private val bits = Bits()
    private var held = -1
    private var moved = false
    private var picked = -1
    private val open = FloatArray(cfg.shelves + GoodsCfg.MORE) { if (it < cfg.shelves && game.shut(it) > 0) 0f else 1f }

    private val rows = (cfg.shelves + cfg.cols - 1) / cfg.cols
    private val lines get() = rows + (if (api.placePrice > 0) 1 else 0)
    private var cs = 60f
    private val wide = cfg.cols * CELL + GAP
    /** How high a shelf is: as the screen allows, known from the first picture on. */
    private var high1 = 1.6f

    init {
        api.title(api.level.name)
        api.enableHint(true)
        lay()
    }

    private fun lay() {
        things = arrayOfNulls(game.front.size)
        sold.clear()
        for (p in game.front.indices) if (game.front[p] >= 0) things[p] = Thing(game.front[p], px(p), py(p), 0f)
        for (s in open.indices) open[s] = if (s < game.shelves && game.shut(s) > 0) 0f else 1f
    }

    private fun sx(s: Int) = if (s >= cfg.shelves) wide / 2f else GAP / 2f + CELL * (s % cfg.cols + 0.5f)
    private fun sy(s: Int) = HIGH * (if (s >= cfg.shelves) rows + 1f else s / cfg.cols + 1f)
    private fun px(p: Int) = sx(p / 3) + (p % 3 - 1) * 1f
    private fun py(p: Int) = sy(p / 3)

    private fun restart() {
        game = GoodsGame(puzzle); trail.clear(); bits.clear()
        held = -1; picked = -1; over = false; lost = false; finishAt = -1f; hintFrom = -1
        lay(); api.sfx.swap()
    }

    override fun keep(lost: Boolean): Kept = from(trail, lost, hints, game::good)
    override fun resume(j: J) { game.resume(j); hints = j["hn"].int; trail.add(game.keep()); lay() }

    override fun hint(): Boolean {
        if (over) return false
        val m = game.way()?.firstOrNull() ?: run { api.toast("لا طريق من هنا. ابدأ من جديد."); return false }
        hintFrom = m / 64; hintTo = m % 64; hintAt = t; hints++
        api.sfx.chime()
        return true
    }

    override fun demo(stage: Int) {
        if (stage == 0) { hint(); return }
        for (m in (game.way() ?: return).take(stage * 3)) go(m / 64, m % 64)
    }

    private fun go(from: Int, to: Int) {
        val s = to / 3; val o = from / 3
        val row0 = game.row.copyOf(); val before = game.threes
        val th = things[from]!!
        things[from] = null; things[to] = th
        if (held != from) th.hop = 1f
        val three = game.move(from, to)
        hintFrom = -1
        if (three) {
            for (k in 0..2) { val x = things[3 * s + k] ?: continue; things[3 * s + k] = null; x.gone = 0f; x.wait = 0.12f + k * 0.06f; x.spin = px(3 * s + k); sold.add(x) }
            api.sfx.chime()
        } else api.sfx.tick()
        for (q in intArrayOf(s, o)) if (q < row0.size && game.row[q] != row0[q]) for (k in 0..2) {
            val p = 3 * q + k
            if (game.front[p] >= 0) things[p] = Thing(game.front[p], px(p), py(p), BACK).also { it.wait = if (three && q == s) 0.55f else 0.12f }
        }
        if (game.threes != before) for (q in 0 until cfg.shelves) if (puzzle.shut[q] == game.threes) api.sfx.chime()
        trail.add(game.keep())
        if (game.won) { over = true; finishAt = t + 1.3f; api.sfx.win() }
        else if (game.lost) { over = true; lost = true; finishAt = t + 0.9f; api.sfx.jam() }
    }

    /** The empty place of shelf `s` nearest to x, or -1. */
    private fun spot(s: Int, x: Float): Int = (3 * s..3 * s + 2).filter { game.empty(it) }.minByOrNull { abs(px(it) - x) } ?: -1
    private fun shelfAt(x: Float, y: Float): Int = (0 until game.shelves).firstOrNull { abs(x - sx(it)) < CELL / 2f && y < sy(it) + 0.16f && y > sy(it) - HIGH + 0.16f } ?: -1

    override fun draw(ui: Ui, dt: Float, top: Float) {
        t += dt
        if (finishAt in 0f..t) {
            finishAt = -1f
            if (!lost) {
                val spare = game.moved - puzzle.solution.size
                api.win(if (hints == 0 && game.extra == 0 && spare <= 5) 3 else if (hints + game.extra <= 1) 2 else 1, "بيعت كل البضائع في ${game.moved} نقلة.")
            } else if (game.movesLeft <= 0) api.lose("انتهت الحركات وما زالت على الرفوف بضائع.")
            else api.ranOut(if (game.extra < GoodsCfg.MORE) 1 else 0, "رف", "رفان", "لم يبقَ مكان تنقل إليه شيئًا.") { shelf(); over = false; lost = false }
        }
        api.pill("الحركات " + maxOf(0, game.movesLeft))

        val barH = 108f
        ui.gradV(-ui.ox, top, ui.w, ui.h - top, Pal.hex("#6b4a34"), Pal.hex("#2a1a12"))
        val areaH = ui.h - barH - top
        if (made == null) { val u = 694f / (wide + 0.5f); high1 = ((areaH - 30f) / u - 1.5f).div(lines).coerceIn(1.5f, 1.95f); lay() }
        val high = lines * HIGH
        cs = minOf(694f / (wide + 0.5f), (areaH - 30f) / (high + 1.5f), 112f)
        val s = ui.solid
        val x0 = (Ui.DW - wide * cs) / 2f
        s.board(-ui.ox, top, ui.w, areaH, x0 - cs * 0.3f, -cs * 0.95f, x0 + (wide + 0.3f) * cs, (high + 0.35f) * cs, -9f, cs * 0.4f)
        val base = Matrix4().translate(x0, 0f, 0f).scale(cs, cs, cs)

        // the finger
        val p = ui.ptr
        val f = s.pick(p.x, p.y, cs * 0.3f); val fx = (f.x - x0) / cs; val fy = f.y / cs
        if (ui.enabled && !over) {
            if (p.pressed) {
                val q = game.front.indices.filter { things[it] != null && game.shut(it / 3) == 0 && abs(fx - px(it)) < 0.55f && fy < py(it) + 0.12f && fy > py(it) - 1.3f }.minByOrNull { abs(fx - px(it)) } ?: -1
                if (picked >= 0) {
                    val to = shelfAt(fx, fy).let { if (it < 0 || it == picked / 3) -1 else spot(it, fx) }
                    if (to >= 0) { go(picked, to); picked = -1 } else { picked = -1; if (q >= 0) { held = q; moved = false; api.sfx.tick() } }
                } else if (q >= 0) { held = q; moved = false; api.sfx.tick() }
            }
            if (held >= 0 && p.down) {
                val th = things[held]
                if (th != null) {
                    if (abs(fx - px(held)) > 0.35f || abs(fy + 0.5f - py(held)) > 0.9f) moved = true
                    if (moved) { th.x += (fx - th.x) * minOf(1f, dt * 30f); th.y += (fy + 0.45f - th.y) * minOf(1f, dt * 30f); th.z += (0.75f - th.z) * minOf(1f, dt * 20f) }
                }
            }
            if (held >= 0 && !p.down) {
                val th = things[held]
                if (moved && th != null) {
                    val to = shelfAt(th.x, th.y - 0.3f).let { if (it < 0 || it == held / 3) -1 else spot(it, th.x) }
                    if (to >= 0) go(held, to) else if (shelfAt(th.x, th.y - 0.3f).let { it >= 0 && it != held / 3 }) api.sfx.jam()
                } else picked = held
                held = -1
            }
        } else if (!p.down) { held = -1 }
        if (hintFrom >= 0 && t - hintAt > 5f) hintFrom = -1

        drawShelves(s, base)
        for (q in 0 until cfg.shelves) {
            val row = game.rows(q).getOrNull(game.row[q] + 1)
            if (row != null) for (k in 0..2) if (row[k] >= 0) thing(s, base, row[k], px(3 * q + k), py(3 * q), BACK, 0f, 0.94f, -0.42f)
        }
        for ((q, th) in things.withIndex()) {
            if (th == null) continue
            if (th.wait > 0f) { th.wait -= dt } else if (q != held || !moved) {
                val k = minOf(1f, dt * 13f)
                th.x += (px(q) - th.x) * k; th.y += (py(q) - th.y) * k; th.z += ((if (q == picked) 0.55f else 0f) - th.z) * k
                th.hop = maxOf(0f, th.hop - dt * 3.4f)
            }
            val lift = (if (q == picked) 0.12f + 0.04f * sin(t * 7f) else 0f) + sin(th.hop * 3.1416f) * 0.45f
            val glow = if (q == hintFrom) 0.3f + 0.3f * sin(t * 8f) else if (q == picked || (q == held && moved)) 0.16f else 0f
            thing(s, base, th.kind, th.x, th.y - lift, th.z, if (q == held && moved) 10f * sin(t * 9f) else if (q == picked) sin(t * 3f) * 22f else 0f, if (q == held && moved) 1.12f else 1f, glow)
        }
        // three that were sold come together, turn once and are gone
        val it = sold.iterator()
        while (it.hasNext()) {
            val th = it.next()
            if (th.wait > 0f) { th.wait -= dt; th.x += (th.spin - th.x) * minOf(1f, dt * 16f); th.z *= 1f - minOf(1f, dt * 10f) } else th.gone += dt / 0.5f
            val u = maxOf(0f, th.gone)
            val mid = shelfMid(th)
            thing(s, base, th.kind, th.x + (mid - th.x) * ease(u) * 0.7f, th.y - 0.55f * sin(minOf(1f, u * 1.2f) * 1.5708f), th.z + u * 0.8f, 360f * ease(u), if (u < 0.6f) 1f + 0.25f * u else maxOf(0.01f, 1.15f * (1f - (u - 0.6f) / 0.4f)), 0.5f * u)
            if (u >= 1f) { val at = s.project(x0 + mid * cs, (th.y - 0.8f) * cs, cs); bits.burst(at.x, at.y, Pal.hex(TINT[th.kind]), 9, cs * 4f, cs * 0.08f); it.remove() }
        }
        if (hintFrom >= 0 && hintTo >= 0) s.draw(art.mark, Matrix4(base).translate(px(hintTo), -py(hintTo) + 0.02f, 0f).rotate(Vector3.X, -90f), Pal.GOLD, glow = 0.5f + 0.4f * sin(t * 8f), shadow = false)
        s.flush()
        bits.draw(ui, dt)
        overlay(ui, s, x0)

        val by = ui.h - barH
        ui.rect(-ui.ox, by, ui.w, barH, Pal.PANEL)
        ui.rect(-ui.ox, by, ui.w, 2f, Pal.LINE)
        if (ui.button(24f, by + 14f, 210f, 80f, "من جديد", false, !over, icon = "restart")) restart()
        ui.text("البضائع الباقية: " + game.left, 696f, by + 36f, 26f, Pal.INK, Al.R, Fonts.MED)
        ui.text("اجمع ثلاثًا متشابهة على رف", 696f, by + 74f, 23f, Pal.MUTED, Al.R, Fonts.MED)
    }
    private fun shelfMid(th: Thing): Float { val s = (0 until game.shelves).minByOrNull { abs(sy(it) - th.y) * 9f + abs(sx(it) - th.spin) }!!; return sx(s) }

    private fun shelf() { game.addShelf(); things = things.copyOf(game.front.size) }

    private fun overlay(ui: Ui, s: Solid, x0: Float) {
        for (q in 0 until cfg.shelves) if (game.shut(q) > 0) {
            val a = s.project(x0 + sx(q) * cs, (sy(q) - 0.62f) * cs, 0f)
            val r = cs * 0.5f
            ui.rrect(a.x - r * 1.25f, a.y - r * 0.55f, r * 2.5f, r * 1.1f, r * 0.55f, Pal.hex("#2b1a0f"), 0.86f)
            BtnIcons.draw(ui, "lock", a.x + r * 0.62f, a.y, r * 0.78f, Pal.hex("#ffe0a0"))
            ui.text(game.shut(q).toString(), a.x - r * 0.45f, a.y + 2f, r * 0.8f, Pal.WHITE, Al.C, Fonts.BOLD)
        }
        if (api.placePrice > 0 && game.extra < GoodsCfg.MORE) {
            val a = s.project(x0 + (wide - CELL) / 2f * cs + 6f, (sy(cfg.shelves) - HIGH + 0.3f) * cs, 0f); val b = s.project(x0 + (wide + CELL) / 2f * cs - 6f, sy(cfg.shelves) * cs - 4f, 0f)
            closedPlace(ui, (a.x + b.x) / 2f, (a.y + b.y) / 2f, b.x - a.x, b.y - a.y, 16f, api.placePrice, Pal.hex("#7a5638"))
            if (!over && ui.tapped(a.x, a.y, b.x - a.x, b.y - a.y)) api.offerPlace("رف") { shelf() }
        }
    }

    // ---------- the solid shapes ----------
    private var made: Art? = null
    private val art get() = made ?: Art().also { made = it }
    private val HIGH get() = high1
    override fun dispose() { made?.dispose() }

    /** Shapes are built standing on z = 0 with their front towards -y; here they are set on a shelf. */
    private val m = Matrix4()
    private fun thing(s: Solid, base: Matrix4, kind: Int, x: Float, y: Float, z: Float, turn: Float, k: Float, glow: Float) {
        m.set(base).translate(x, -y, z - 0.5f).rotate(Vector3.X, -90f).rotate(Vector3.Z, turn).scale(k * SIZE, k * SIZE, k * SIZE)
        s.draw(art.goods[kind], m, Pal.WHITE, glow = glow, shadow = z > -0.9f)
    }

    private fun drawShelves(s: Solid, base: Matrix4) {
        s.draw(art.cupboard, base, Pal.WHITE, flat = false)
        if (game.extra > 0) s.draw(art.more, m.set(base).translate(wide / 2f, -sy(cfg.shelves), 0f), Pal.WHITE)
        for (q in 0 until cfg.shelves) if (puzzle.shut[q] > 0) {
            val want = if (game.shut(q) > 0) 0f else 1f
            open[q] += (want - open[q]) * minOf(1f, 0.05f)
            if (open[q] < 0.97f) s.draw(art.door, m.set(base).translate(sx(q), -sy(q) + HIGH - 0.2f, 0.06f).scale(1f, maxOf(0.03f, 1f - open[q]), 1f), Pal.WHITE)
        }
    }

    private inner class Art {
        private val all = ArrayList<Mesh>()
        private fun Geo.keep(): Mesh = mesh().also { all.add(it) }
        fun dispose() { for (x in all) x.dispose() }

        val mark = Geo().run { paint(Pal.WHITE, 1f).surface(0.4f).nut(Geo.poly(28, 0.4f), 0.3f, 0f, 0.03f, 0.01f, 1); keep() }
        val door = Geo().run {
            val n = 9; val h = (HIGH - 0.24f) / n
            for (i in 0 until n) { paint(Pal.hex(if (i % 2 == 0) "#a9793f" else "#9c6d36")).surface(0.45f, 0f, 1f); box(0f, -(i + 0.5f) * h, 0f, CELL - 0.16f, h * 0.94f, 0.1f, 0.03f, 0.03f, 2) }
            keep()
        }
        private fun plate(g: Geo, cx: Float, y: Float, w: Float) {
            g.paint(Pal.hex("#8a5a32")).surface(0.5f, 0f, 1f).box(cx, y - 0.07f, -2f, w, 0.14f, 2.16f, 0f, 0.03f, 2)
            g.paint(Pal.hex("#d9a45c")).surface(0.6f, 0f, 1f).box(cx, y - 0.07f, 0.1f, w, 0.1f, 0.1f, 0.03f, 0.03f, 2)
        }
        val cupboard = Geo().run {
            val h = rows * HIGH
            paint(Pal.hex("#4c2f1c")).surface(0.3f, 0f, 1f).box(wide / 2, -h / 2, -2.1f, wide, h, 0.1f, 0f, 0f, 0)
            // each shelf a box with its own back, so that they are seen apart
            for (i in 0 until rows) for (c in 0 until cfg.cols) { paint(Pal.hex(if ((i + c) % 2 == 0) "#70492c" else "#654126")).surface(0.3f, 0f, 1f).box(GAP / 2 + CELL * (c + 0.5f), -HIGH * (i + 0.5f), -2f, CELL - 0.1f, HIGH - 0.1f, 0.03f, 0f, 0f, 0) }
            for (i in 0..rows) plate(this, wide / 2, -i * HIGH, wide + 0.1f)
            paint(Pal.hex("#8a5a32")).surface(0.5f, 0f, 1f)
            for (c in 0..cfg.cols) box(GAP / 2 + CELL * c, -h / 2, -2f, 0.14f, h, 2.2f, 0f, 0.03f, 2)
            // a cornice with brass studs
            paint(Pal.hex("#a06c3a")).surface(0.55f, 0f, 1f).box(wide / 2, 0.16f, -2f, wide + 0.36f, 0.24f, 2.4f, 0f, 0.06f, 3)
            paint(Pal.hex("#e8c069")).surface(0.8f, 0.7f); val n = (wide * 1.5f).toInt(); for (i in 0..n) ball(0.055f, wide * i / n, 0.16f, 0.4f, 10)
            paint(Pal.hex("#7a4e2a")).surface(0.5f, 0f, 1f).box(wide / 2, -h - 0.22f, -2f, wide + 0.24f, 0.18f, 2.3f, 0f, 0.05f, 2)
            keep()
        }
        val more = Geo().run {
            paint(Pal.hex("#70492c")).surface(0.3f, 0f, 1f).box(0f, HIGH / 2, -2f, CELL, HIGH, 0.05f, 0f, 0f, 0)
            plate(this, 0f, 0f, CELL + 0.1f)
            paint(Pal.hex("#8a5a32")).surface(0.5f, 0f, 1f); for (e in intArrayOf(-1, 1)) box(e * CELL / 2, HIGH / 2, -2f, 0.14f, HIGH, 2.2f, 0f, 0.03f, 2)
            keep()
        }

        private val brass = Pal.hex("#e0ad4a"); private val dark = Pal.hex("#3a2a1c"); private val cream = Pal.hex("#f7ecd2")
        /** The goods: each has its own outline and its own colour, so that they are told apart at a glance. */
        val goods: List<Mesh> = (0 until 14).map { k -> Geo().run {
            when (k) {
                0 -> { // a lantern
                    val iron = Pal.hex("#39404f"); paint(iron).surface(0.75f, 0.4f).lathe(floatArrayOf(0f, 0f, 0.3f, 0f, 0.32f, 0.05f, 0.24f, 0.13f), 8)
                    paint(Pal.hex("#ffb52e")).surface(0.9f, 0f, 0f, 0.45f).lathe(floatArrayOf(0.24f, 0.13f, 0.31f, 0.34f, 0.22f, 0.62f), 8)
                    paint(iron).surface(0.75f, 0.4f).lathe(floatArrayOf(0.25f, 0.62f, 0.27f, 0.66f, 0.1f, 0.86f, 0.05f, 0.9f, 0f, 0.92f), 8)
                    for (i in 0 until 8) { val a = Math.toRadians(45.0 * i).toFloat(); tube(floatArrayOf(kotlin.math.cos(a) * 0.245f, kotlin.math.cos(a) * 0.315f, kotlin.math.cos(a) * 0.225f), floatArrayOf(sin(a) * 0.245f, sin(a) * 0.315f, sin(a) * 0.225f), floatArrayOf(0.13f, 0.34f, 0.62f), 3, 0.018f, 6) }
                    val n = 13; tube(FloatArray(n) { kotlin.math.cos(it * 0.5236f) * 0.08f }, FloatArray(n), FloatArray(n) { 0.97f + sin(it * 0.5236f) * 0.08f }, n, 0.018f, 6)
                }
                1 -> { // a coffee pot
                    paint(Pal.hex("#d9822b")).surface(0.85f, 0.55f).lathe(floatArrayOf(0f, 0f, 0.27f, 0f, 0.3f, 0.06f, 0.29f, 0.2f, 0.16f, 0.48f, 0.15f, 0.56f, 0.2f, 0.68f, 0.17f, 0.7f, 0.05f, 0.88f, 0.03f, 0.9f, 0.045f, 0.95f, 0f, 0.99f), 26)
                    tube(floatArrayOf(-0.14f, -0.27f, -0.36f, -0.4f), FloatArray(4), floatArrayOf(0.5f, 0.6f, 0.68f, 0.64f), 4, 0.045f, 8)
                    paint(dark).surface(0.5f).tube(floatArrayOf(0.15f, 0.34f, 0.36f, 0.26f), FloatArray(4), floatArrayOf(0.62f, 0.58f, 0.34f, 0.18f), 4, 0.035f, 8)
                }
                2 -> { // a glass of tea on its saucer
                    paint(cream).surface(0.8f).lathe(floatArrayOf(0f, 0f, 0.2f, 0f, 0.38f, 0.07f, 0.36f, 0.08f, 0f, 0.05f), 28)
                    paint(Pal.hex("#d3341f")).surface(0.95f, 0f, 0f, 0.15f).lathe(floatArrayOf(0f, 0.06f, 0.2f, 0.06f, 0.23f, 0.18f, 0.18f, 0.36f, 0.24f, 0.56f, 0f, 0.56f), 26)
                    paint(Pal.hex("#fff3e6")).surface(0.95f).lathe(floatArrayOf(0.235f, 0.54f, 0.26f, 0.68f, 0.235f, 0.68f, 0.22f, 0.57f), 26)
                    paint(Pal.hex("#3fae4e")).surface(0.4f).ball(0.07f, 0.06f, -0.05f, 0.58f, 10).ball(0.06f, -0.05f, 0.04f, 0.58f, 10)
                }
                3 -> { // a jar of honey
                    paint(Pal.hex("#f5a80f")).surface(0.92f, 0f, 0f, 0.12f).lathe(floatArrayOf(0f, 0f, 0.28f, 0f, 0.33f, 0.06f, 0.34f, 0.46f, 0.26f, 0.58f, 0.26f, 0.62f), 28)
                    paint(cream).surface(0.2f).lathe(floatArrayOf(0.37f, 0.56f, 0.28f, 0.68f, 0.26f, 0.78f, 0f, 0.8f), 12)
                    paint(Pal.hex("#c2402c")).surface(0.5f).lathe(floatArrayOf(0.285f, 0.64f, 0.31f, 0.665f, 0.285f, 0.69f), 24)
                    put(Matrix4().translate(0f, -0.325f, 0.27f).rotate(Vector3.X, 90f)).paint(cream).surface(0.3f).box(0f, 0f, 0f, 0.3f, 0.22f, 0.03f, 0.04f, 0.01f, 1).home()
                }
                4 -> { // a bottle of olive oil
                    paint(Pal.hex("#4f9a2e")).surface(0.95f).lathe(floatArrayOf(0f, 0f, 0.19f, 0f, 0.22f, 0.04f, 0.22f, 0.5f, 0.17f, 0.62f, 0.07f, 0.72f, 0.065f, 0.9f), 26)
                    paint(Pal.hex("#c99a5b")).surface(0.3f).lathe(floatArrayOf(0.08f, 0.88f, 0.085f, 1.02f, 0f, 1.03f), 16)
                    paint(Pal.hex("#f4efc9")).surface(0.3f).lathe(floatArrayOf(0.222f, 0.14f, 0.23f, 0.15f, 0.23f, 0.4f, 0.222f, 0.41f), 26)
                }
                5 -> { // a bottle of scent
                    paint(Pal.hex("#8d4fe0")).surface(0.98f, 0f, 0f, 0.08f); put(0f, 0f, 0.02f).slab(Geo.poly(6, 0.33f, 30f), 0f, 0.44f, 0.08f, 3); home()
                    paint(brass).surface(0.85f, 0.7f).lathe(floatArrayOf(0.13f, 0.44f, 0.13f, 0.54f, 0.09f, 0.57f, 0.07f, 0.62f), 20).ball(0.14f, 0f, 0f, 0.74f, 16)
                }
                6 -> { // a sack of spice
                    paint(Pal.hex("#cfae7c")).surface(0.12f).lathe(floatArrayOf(0f, 0f, 0.28f, 0f, 0.35f, 0.1f, 0.34f, 0.34f, 0.28f, 0.48f, 0.34f, 0.56f, 0.36f, 0.54f, 0.35f, 0.6f, 0.27f, 0.56f), 18)
                    paint(Pal.hex("#b9281d")).surface(0.1f).lathe(floatArrayOf(0.3f, 0.52f, 0.15f, 0.7f, 0f, 0.8f), 20)
                }
                7 -> { // a pomegranate
                    paint(Pal.hex("#c81e4a")).surface(0.7f).ball(0.36f, 0f, 0f, 0.36f, 24)
                    paint(Pal.hex("#a3163a")).surface(0.5f); lathe(floatArrayOf(0.09f, 0.7f, 0.08f, 0.78f), 12)
                    for (i in 0 until 6) { val a = i * 1.0472f; tube(floatArrayOf(kotlin.math.cos(a) * 0.08f, kotlin.math.cos(a) * 0.15f), floatArrayOf(sin(a) * 0.08f, sin(a) * 0.15f), floatArrayOf(0.77f, 0.86f), 2, 0.028f, 6) }
                }
                8 -> { // a blue vase
                    paint(Pal.hex("#2166d1")).surface(0.92f).lathe(floatArrayOf(0f, 0f, 0.15f, 0f, 0.17f, 0.04f, 0.3f, 0.3f, 0.28f, 0.44f, 0.12f, 0.64f, 0.1f, 0.76f, 0.19f, 0.92f, 0.17f, 0.93f, 0.08f, 0.8f), 28)
                    paint(Pal.WHITE).surface(0.8f).lathe(floatArrayOf(0.285f, 0.25f, 0.306f, 0.28f, 0.306f, 0.34f, 0.298f, 0.37f), 28).lathe(floatArrayOf(0.118f, 0.64f, 0.125f, 0.66f, 0.114f, 0.69f), 24)
                }
                9 -> { // a present
                    paint(Pal.hex("#ef5fa4")).surface(0.5f).box(0f, 0f, 0f, 0.58f, 0.58f, 0.5f, 0.05f, 0.03f, 2).box(0f, 0f, 0.46f, 0.64f, 0.64f, 0.14f, 0.05f, 0.03f, 2)
                    paint(Pal.hex("#fff2f8")).surface(0.6f).box(0f, 0f, 0.001f, 0.13f, 0.66f, 0.615f, 0f, 0.01f, 1).box(0f, 0f, 0.001f, 0.66f, 0.13f, 0.615f, 0f, 0.01f, 1)
                    for (e in intArrayOf(-1, 1)) { val n = 11; tube(FloatArray(n) { e * (0.13f - 0.13f * kotlin.math.cos(it * 0.6283f)) }, FloatArray(n), FloatArray(n) { 0.68f + 0.07f * sin(it * 0.6283f) * (if (it < 5) 1f else 0.6f) }, n, 0.035f, 7) }
                }
                10 -> { // a tin of tea
                    paint(Pal.hex("#12a08d")).surface(0.75f, 0.2f).box(0f, 0f, 0f, 0.5f, 0.42f, 0.74f, 0.06f, 0.03f, 2)
                    paint(brass).surface(0.85f, 0.7f).box(0f, 0f, 0.7f, 0.53f, 0.45f, 0.08f, 0.06f, 0.02f, 2).lathe(floatArrayOf(0.13f, 0.77f, 0.13f, 0.83f, 0f, 0.85f), 20)
                    put(Matrix4().translate(0f, -0.21f, 0.37f).rotate(Vector3.X, 90f)).paint(Pal.hex("#fff3cf")).surface(0.4f).slab(Geo.poly(20, 0.16f), 0f, 0.02f, 0.008f, 1); paint(Pal.hex("#d6402b")).slab(Geo.poly(4, 0.1f), 0.01f, 0.025f, 0.008f, 1); home()
                }
                11 -> { // an orange
                    paint(Pal.hex("#ff8a14")).surface(0.55f).ball(0.34f, 0f, 0f, 0.34f, 24)
                    paint(Pal.hex("#6a4a22")).surface(0.3f).lathe(floatArrayOf(0.03f, 0.66f, 0.025f, 0.74f, 0f, 0.74f), 8)
                    paint(Pal.hex("#3f9e35")).surface(0.6f); put(Matrix4().translate(0.13f, 0f, 0.72f).rotate(Vector3.Y, 20f).scale(1.5f, 0.7f, 0.25f)).ball(0.1f, 0f, 0f, 0f, 12).home()
                }
                12 -> { // a drum
                    paint(Pal.hex("#3bb5e6")).surface(0.7f).lathe(floatArrayOf(0.2f, 0f, 0.22f, 0.02f, 0.12f, 0.26f, 0.13f, 0.38f, 0.33f, 0.62f, 0.33f, 0.74f), 26)
                    paint(Pal.hex("#fffaf0")).surface(0.3f).lathe(floatArrayOf(0.345f, 0.68f, 0.35f, 0.76f, 0.32f, 0.79f, 0f, 0.79f), 26)
                    paint(Pal.hex("#f7c531")).surface(0.5f).lathe(floatArrayOf(0.15f, 0.36f, 0.165f, 0.38f, 0.15f, 0.41f), 24).lathe(floatArrayOf(0.34f, 0.6f, 0.355f, 0.64f, 0.34f, 0.67f), 26)
                }
                else -> { // three books
                    val c = listOf("#7a3b1f", "#2f6b45", "#8f2340")
                    for (i in 0..2) { put(Matrix4().translate(0f, 0f, i * 0.2f).rotate(Vector3.Z, (i - 1) * 9f)); paint(Pal.hex(c[i])).surface(0.45f).box(0f, 0f, 0f, 0.66f, 0.5f, 0.19f, 0.03f, 0.02f, 2); paint(cream).surface(0.2f).box(0.02f, -0.012f, 0.03f, 0.63f, 0.5f, 0.13f, 0f, 0f, 0); paint(brass).surface(0.8f, 0.6f).box(0f, 0f, 0.185f, 0.3f, 0.2f, 0.012f, 0.03f, 0f, 1); home() }
                }
            }
            keep()
        } }
    }

    companion object {
        private const val CELL = 3.3f
        private const val GAP = 0.16f
        private const val SIZE = 1.24f
        /** How far back the next row stands. */
        private const val BACK = -0.92f
        private val TINT = listOf("#ffb52e", "#d9822b", "#d3341f", "#f5a80f", "#4f9a2e", "#8d4fe0", "#cfae7c", "#c81e4a", "#2166d1", "#ef5fa4", "#12a08d", "#ff8a14", "#3bb5e6", "#8f2340")
    }
}
