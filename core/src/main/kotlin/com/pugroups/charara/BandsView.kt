package com.pugroups.charara

import com.pugroups.charara.logic.Trail
import com.pugroups.charara.logic.Kept
import com.pugroups.charara.logic.Keep
import com.pugroups.charara.logic.J
import com.badlogic.gdx.graphics.Color
import com.pugroups.charara.logic.BandCfg
import com.pugroups.charara.logic.BandGen
import com.pugroups.charara.logic.TrayGame
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Rubber bands stretched round pegs, one over the other. A band that nothing lies on springs off when it is tapped, shrinks to a ring
 * and goes into the tray beside those of its colour; three of a colour burst. A full tray loses the level.
 */
class BandsView(private val api: GameApi, private val cfg: BandCfg) : GameView() {
    private val puzzle = BandGen.make(cfg)
    private var game = TrayGame(puzzle.tray)
    private val shapes = puzzle.bands.map { BandGen.outline(cfg, it.pegs, false) }
    private val dense = puzzle.bands.map { b -> even(BandGen.outline(cfg, b.pegs)) }
    private var t = 0f
    private var hints = 0
    private var hint = -1
    private var hintAt = -10f
    private var over = false
    private var finishAt = -1f
    /** The rings as they are shown in the tray: three that will burst stay until the last has arrived. */
    private val shelf = ArrayList<Int>()
    private val shelfX = HashMap<Int, Float>()
    private val takenAt = HashMap<Int, Float>()
    private val shookAt = HashMap<Int, Float>()
    private val bursts = ArrayList<Pair<Float, List<Int>>>()
    private val pegSize = FloatArray(cfg.w * cfg.h) { 1f }
    private val bits = Bits()
    private var x0 = 0f; private var y0 = 0f; private var cs = 1f
    private var startAt = 0f

    private val trail = Trail()

    init {
        api.title(api.level.name)
        api.enableHint(true)
    }

    private fun restart() {
        game = TrayGame(puzzle.tray)
        shelf.clear(); shelfX.clear(); takenAt.clear(); shookAt.clear(); bursts.clear(); bits.clear()
        pegSize.fill(1f)
        over = false; finishAt = -1f; hint = -1; startAt = t; trail.clear()
        api.sfx.swap()
    }

    /** Places that can still be bought. */
    private val closed get() = if (api.placePrice <= 0) 0 else BandCfg.MORE - (game.room - BandCfg.ROOM)

    private fun kind(i: Int) = game.kinds[i]

    private fun take(i: Int) {
        if (over) return
        val gone = game.take(i)
        if (gone == null) { shookAt[i] = t; api.sfx.jam(); return }
        val last = shelf.indexOfLast { kind(it) == kind(i) }
        shelf.add(if (last < 0) shelf.size else last + 1, i)
        trail.add(game.keep())
        takenAt[i] = t
        if (hint == i) hint = -1
        api.sfx.swap()
        if (gone.isNotEmpty()) bursts.add(t + FLY + 0.08f to gone)
        if (game.won) { over = true; finishAt = t + FLY + 0.9f }
        else if (game.lost) { over = true; finishAt = t + FLY + 0.6f }
    }

    override fun keep(lost: Boolean): Kept = from(trail, lost, hints, game::good)
    override fun resume(j: J) {
        game.resume(j)
        shelf.addAll(game.tray)
        for (i in shelf) takenAt[i] = -10f
        hints = j["hn"].int
        trail.add(game.keep())
    }

    override fun hint(): Boolean {
        if (over) return false
        val way = game.solve() ?: run { api.toast("لا مخرج من هنا بهذه الأماكن. افتح مكانًا أو ابدأ من جديد."); return false }
        hint = way[0]; hintAt = t; hints++
        api.sfx.chime()
        return true
    }

    override fun demo(stage: Int) {
        startAt = t - 10f
        // stage 2: fills the tray
        if (stage == 2) while (!over) take((0 until game.n).filter { game.free(it) }.minByOrNull { i -> game.tray.count { kind(it) == kind(i) } } ?: return)
        else if (stage == 0) hint() else for (i in puzzle.tray.solution.take(puzzle.tray.solution.size / 2)) take(i)
    }

    override fun draw(ui: Ui, dt: Float, top: Float) {
        t += dt
        if (finishAt in 0f..t) {
            finishAt = -1f
            if (game.won) { val help = hints + game.room - BandCfg.ROOM; api.win(if (help == 0) 3 else if (help <= 2) 2 else 1, "اختفت كل الأربطة.") }
            else api.ranOut(game.rescue(closed), "مكان", "مكانان", "امتلأ الشريط بالحلقات.") { game.room++; over = false }
        }
        api.pill("الباقي " + game.left)

        val barH = 108f
        val areaTop = top + 14f
        ui.rrect(14f, areaTop, 692f, ui.h - barH - 14f - areaTop, 28f, Pal.hex("#f4eddc"))
        // the tray
        val room = game.room + closed
        val slot = 92f
        val trayW = room * slot + 28f
        val trayX = (Ui.DW - trayW) / 2f
        val trayY = areaTop + 20f
        ui.rrect(trayX - 4f, trayY - 4f, trayW + 8f, 108f, 54f, Pal.hex("#dfd3ba"))
        ui.rrect(trayX, trayY, trayW, 100f, 50f, Pal.hex("#ece3cf"))
        val slotY = trayY + 50f
        fun slotX(k: Int) = trayX + 14f + slot * (k + 0.5f)
        for (k in 0 until room) if (k < game.room) ui.circle(slotX(k), slotY, 34f, Pal.hex("#ddd1b9")) else {
            closedPlace(ui, slotX(k), slotY, 82f, 82f, 41f, api.placePrice, Pal.hex("#c9b48c"))
            if (!over && ui.tapped(slotX(k) - 44f, slotY - 46f, 88f, 92f)) api.offerPlace("مكان") { game.room++ }
        }

        val boardTop = trayY + 130f
        val boardH = ui.h - barH - 30f - boardTop
        cs = minOf(640f / cfg.w, boardH / cfg.h, 190f)
        x0 = (Ui.DW - cs * (cfg.w - 1)) / 2f
        y0 = boardTop + (boardH - cs * (cfg.h - 1)) / 2f

        // the shadows on the board, under pegs and bands alike
        val ground = Pal.hex("#ddd3bd")
        val low = cs * 0.075f
        if (t - startAt > 0.8f) for (i in shapes.indices) if (!game.taken[i]) {
            val s = shapes[i]
            for (k in 0 until s.size step 2) {
                val j = (k + 2) % s.size
                val ax = x0 + s[k].toFloat() * cs + 2f; val ay = y0 + s[k + 1].toFloat() * cs + low
                ui.line(ax, ay, x0 + s[j].toFloat() * cs + 2f, y0 + s[j + 1].toFloat() * cs + low, cs * BandGen.WIDE.toFloat(), ground)
                ui.circle(ax, ay, cs * BandGen.WIDE.toFloat() / 2f, ground)
            }
        }

        val used = BooleanArray(cfg.w * cfg.h)
        for ((i, b) in puzzle.bands.withIndex()) if (!game.taken[i]) for (p in b.pegs) used[p] = true
        for (p in pegSize.indices) {
            pegSize[p] += ((if (used[p]) 1f else 0.2f) - pegSize[p]) * minOf(1f, dt * 9f)
            val x = x0 + p % cfg.w * cs; val y = y0 + p / cfg.w * cs
            val r = cs * 0.13f * pegSize[p]
            ui.circle(x + 1f, y + r * 0.35f, r, Pal.hex("#a99f8b"), 0.6f)
            ui.circle(x, y, r, Pal.hex("#c9c3b6"))
            ui.circle(x - r * 0.15f, y - r * 0.2f, r * 0.66f, Pal.hex("#e6e2d8"))
        }

        val p = ui.ptr
        if (ui.enabled && !over && p.tap && t - startAt > 0.5f) {
            // the nearest band that can come off, or else the topmost one there
            val near = shapes.indices.filter { !game.taken[it] }.map { it to away(it, (p.tapX - x0) / cs, (p.tapY - y0) / cs) }.filter { it.second < 0.3f }
            val pick = near.filter { game.free(it.first) }.minByOrNull { it.second }?.first ?: near.lastOrNull()?.first
            if (pick != null) take(pick)
        }
        if (t - hintAt > 5f) hint = -1

        val wide = cs * BandGen.WIDE.toFloat()
        for (i in shapes.indices) if (!game.taken[i]) {
            val s = shapes[i]
            val n = s.size / 2
            val shake = shookAt[i]?.let { val a = t - it; if (a < 0.4f) sin(a * 48f) * (1f - a / 0.4f) * cs * 0.035f else 0f } ?: 0f
            val part = ((t - startAt - i * 0.04f) / 0.45f).coerceIn(0f, 1f)
            if (part <= 0f) continue
            val xs = FloatArray(n) { x0 + s[2 * it].toFloat() * cs + shake }
            val ys = FloatArray(n) { y0 + s[2 * it + 1].toFloat() * cs }
            val glow = if (i == hint) 0.5f + 0.5f * sin((t - hintAt) * 9f) else 0f
            tube(ui, xs, ys, wide * (1f + glow * 0.18f), color(i), part, glow)
        }

        // the tray's rings, the flying bands over them
        for ((k, i) in shelf.withIndex()) {
            val to = slotX(k)
            val x = shelfX[i]?.let { it + (to - it) * minOf(1f, dt * 14f) } ?: to
            shelfX[i] = x
            val u = (t - (takenAt[i] ?: 0f)) / FLY
            if (u >= 1f) ring(ui, x, slotY, color(i), 1f + 0.25f * maxOf(0f, 1f - (t - takenAt[i]!! - FLY) / 0.2f))
        }
        for (i in shelf) {
            val u = (t - (takenAt[i] ?: 0f)) / FLY
            if (u < 1f) flying(ui, i, u, shelfX[i]!!, slotY, wide)
        }
        val due = bursts.filter { it.first <= t }
        for ((_, three) in due) {
            for (i in three) shelfX[i]?.let { bits.burst(it, slotY, color(i), 16, 330f, 9f) }
            shelf.removeAll(three)
            api.sfx.chime()
            if (game.won && shelf.isEmpty()) api.sfx.win()
        }
        bursts.removeAll(due)
        bits.draw(ui, dt)

        val by = ui.h - barH
        ui.rect(-ui.ox, by, ui.w, barH, Pal.PANEL)
        ui.rect(-ui.ox, by, ui.w, 2f, Pal.LINE)
        if (ui.button(24f, by + 14f, 210f, 80f, "من جديد", false, !over, icon = "restart")) restart()
        ui.text("خذ الأربطة العليا أولًا", 696f, by + 54f, 26f, Pal.MUTED, Al.R, Fonts.MED)
    }

    private fun color(i: Int) = COLORS[kind(i) % COLORS.size]

    /** How far (x, y), in peg steps, is from band i. */
    private fun away(i: Int, x: Float, y: Float): Float {
        val s = dense[i]
        var best = 9f
        for (k in 0 until s.size step 2) best = minOf(best, hypot(s[k] - x, s[k + 1] - y))
        return best
    }

    /** A band that has come off: it springs into a wavy loop, rises and draws together to a ring. */
    private fun flying(ui: Ui, i: Int, u: Float, tx: Float, ty: Float, wide: Float) {
        val s = dense[i]
        val n = s.size / 2
        var mx = 0f; var my = 0f; var len = 0f
        for (k in 0 until n) { mx += s[2 * k] / n; my += s[2 * k + 1] / n; val q = (k + 1) % n; len += hypot(s[2 * q] - s[2 * k], s[2 * q + 1] - s[2 * k + 1]) }
        val from = atan2(s[1] - my, s[0] - mx)
        val loose = ease(u / 0.4f)
        val away = ease((u - 0.3f) / 0.7f)
        val r = len / (2f * PI.toFloat()) * cs * 0.8f
        val ringR = 21f
        val cx = x0 + mx * cs; val cy = y0 + my * cs - loose * cs * 0.35f
        val age = u * FLY
        val xs = FloatArray(n); val ys = FloatArray(n)
        for (k in 0 until n) {
            val a = from + 2f * PI.toFloat() * k / n
            val wave = 1f + 0.16f * sin(3f * a + age * 26f) * (1f - away) + 0.08f * sin(2f * a - age * 31f) * (1f - away)
            val lx = cx + cos(a) * r * wave; val ly = cy + sin(a) * r * wave * 0.86f
            // the side away from the first peg lets go first
            val q = ease(loose * 1.6f - 0.6f * k / n)
            val px = x0 + s[2 * k] * cs; val py = y0 + s[2 * k + 1] * cs
            val wx = px + (lx - px) * q; val wy = py + (ly - py) * q
            xs[k] = wx + (tx + cos(a) * ringR - wx) * away
            ys[k] = wy + (ty + sin(a) * ringR - wy) * away
        }
        tube(ui, xs, ys, wide + (13f - wide) * away, color(i), 1f, 0f)
    }

    private fun ring(ui: Ui, x: Float, y: Float, c: Color, k: Float) {
        val n = 20
        tube(ui, FloatArray(n) { x + cos(it * 6.2832f / n) * 21f * k }, FloatArray(n) { y + sin(it * 6.2832f / n) * 21f * k }, 13f * k, c, 1f, 0f)
    }

    /** A closed rubber tube; `part` is how much of it is laid already. */
    private fun tube(ui: Ui, xs: FloatArray, ys: FloatArray, w: Float, c: Color, part: Float, glow: Float) {
        val n = xs.size
        var len = 0f
        for (i in 0 until n) { val j = (i + 1) % n; len += hypot(xs[j] - xs[i], ys[j] - ys[i]) }
        val end = len * part
        fun pass(dx: Float, dy: Float, k: Float, col: Color, a: Float) {
            var s = 0f
            for (i in 0 until n) {
                val j = (i + 1) % n
                val l = hypot(xs[j] - xs[i], ys[j] - ys[i])
                val f = if (l < 1e-3f) 1f else minOf(1f, (end - s) / l)
                if (f <= 0f) break
                val ex = xs[i] + (xs[j] - xs[i]) * f; val ey = ys[i] + (ys[j] - ys[i]) * f
                ui.line(xs[i] + dx, ys[i] + dy, ex + dx, ey + dy, w * k, col, a)
                if (a >= 1f) { if (i == 0 && part < 1f) ui.circle(xs[0] + dx, ys[0] + dy, w * k / 2f, col); ui.circle(ex + dx, ey + dy, w * k / 2f, col) }
                s += l
            }
        }
        if (glow > 0f) pass(0f, 0f, 1.35f, Pal.hex("#ffd84d"), 1f)
        pass(0f, 0f, 1f, mix(c, Pal.BLACK, 0.42f), 1f)
        pass(0f, 0f, 0.78f, c, 1f)
        pass(-w * 0.05f, -w * 0.1f, 0.26f, mix(c, Pal.WHITE, 0.38f), 1f)
    }

    companion object {
        private const val FLY = 0.62f
        private val COLORS: List<Color> = listOf("#4a78e0", "#d8405f", "#5fc23a", "#f0a02c", "#9a5bd6", "#2cbcc4").map { Pal.hex(it) }

        /** The outline as 72 points the same length apart. */
        private fun even(s: DoubleArray): FloatArray {
            val n = s.size / 2
            val at = DoubleArray(n + 1)
            for (i in 0 until n) { val j = (i + 1) % n; at[i + 1] = at[i] + kotlin.math.hypot(s[2 * j] - s[2 * i], s[2 * j + 1] - s[2 * i + 1]) }
            val out = FloatArray(144)
            var i = 0
            for (k in 0 until 72) {
                val d = at[n] * k / 72
                while (i < n - 1 && at[i + 1] < d) i++
                val l = at[i + 1] - at[i]
                val f = if (l < 1e-9) 0.0 else (d - at[i]) / l
                val j = (i + 1) % n
                out[2 * k] = (s[2 * i] + (s[2 * j] - s[2 * i]) * f).toFloat()
                out[2 * k + 1] = (s[2 * i + 1] + (s[2 * j + 1] - s[2 * i + 1]) * f).toFloat()
            }
            return out
        }
    }
}
