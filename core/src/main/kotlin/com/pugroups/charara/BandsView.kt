package com.pugroups.charara

import com.pugroups.charara.logic.Trail
import com.pugroups.charara.logic.Kept
import com.pugroups.charara.logic.Keep
import com.pugroups.charara.logic.J
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Mesh
import com.badlogic.gdx.math.Matrix4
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
        ui.gradV(-ui.ox, top, ui.w, ui.h - top, Pal.hex("#5a6d8f"), Pal.hex("#27324a"))
        // the tray
        val room = game.room + closed
        val slot = 92f
        val trayY = areaTop + 14f
        val slotY = trayY + 50f
        fun slotX(k: Int) = Ui.DW / 2f + slot * (k + 0.5f - room / 2f)

        val boardTop = trayY + 130f
        val boardH = ui.h - barH - 30f - boardTop
        cs = minOf(640f / cfg.w, boardH / cfg.h, 190f)
        x0 = (Ui.DW - cs * (cfg.w - 1)) / 2f
        y0 = boardTop + (boardH - cs * (cfg.h - 1)) / 2f

        val wide = cs * BandGen.WIDE.toFloat()
        val s = ui.solid
        s.board(-ui.ox, top, ui.w, ui.h - barH - top, 14f, areaTop, 706f, ui.h - barH - 14f, 15f, wide * 3f, fov = 12f)
        val g = shapes(boardTop, boardH, slotY, room * slot + 36f, wide)

        val p = ui.ptr
        if (ui.enabled && !over && p.tap && t - startAt > 0.5f) {
            // the nearest band that can come off, or else the topmost one there; each at the height it lies at
            val near = shapes.indices.filter { !game.taken[it] }.map { val f = s.pick(p.tapX, p.tapY, high[it]); it to away(it, (f.x - x0) / cs, (f.y - y0) / cs) }.filter { it.second < 0.3f }
            val pick = near.filter { game.free(it.first) }.minByOrNull { it.second }?.first ?: near.maxByOrNull { high[it.first] }?.first
            if (pick != null) take(pick)
        }
        if (t - hintAt > 5f) hint = -1

        val m = Matrix4()
        s.draw(g.base, m.idt(), Pal.WHITE, shadow = false, flat = true)
        for (k in 0 until game.room) s.draw(g.dish, m.idt().translate(slotX(k), -slotY, 0f), Pal.WHITE, shadow = false, flat = true)
        // a band sinks when what was under it is gone
        for (i in shapes.indices) if (!game.taken[i]) {
            var l = 0
            for (o in under[i]) if (!game.taken[o]) l = maxOf(l, level[o] + 1)
            level[i] = l
            val to = wide * (0.52f + l * 0.74f)
            high[i] = if (high[i] == 0f) to else high[i] + (to - high[i]) * minOf(1f, dt * 9f)
        }
        val top3 = level.indices.filter { !game.taken[it] }.maxOfOrNull { level[it] } ?: 0
        val used = BooleanArray(cfg.w * cfg.h)
        for ((i, b) in puzzle.bands.withIndex()) if (!game.taken[i]) for (q in b.pegs) used[q] = true
        for (q in pegSize.indices) {
            // a peg that holds nothing any more goes down into the board
            pegSize[q] += ((if (used[q]) (top3 + 1) * 0.74f + 0.5f else 0.25f) - pegSize[q]) * minOf(1f, dt * 7f)
            s.draw(g.peg, m.idt().translate(x0 + q % cfg.w * cs, -(y0 + q / cfg.w * cs), wide * (pegSize[q] - PEG)), Pal.WHITE)
        }
        for (i in shapes.indices) if (!game.taken[i]) {
            val shake = shookAt[i]?.let { val a = t - it; if (a < 0.4f) sin(a * 48f) * (1f - a / 0.4f) * cs * 0.035f else 0f } ?: 0f
            val part = ((t - startAt - i * 0.045f) / 0.4f).coerceIn(0f, 1f)
            if (part <= 0f) continue
            val glow = if (i == hint) 0.4f + 0.35f * sin((t - hintAt) * 9f) else 0f
            // at the start they drop onto the pegs one after the other
            val drop = (1f - part) * (1f - part) * cs * 1.2f
            s.draw(g.bands[i], m.idt().translate(x0 + shake, -y0, high[i] + drop), color(i), alpha = minOf(1f, part * 2f), glow = glow)
        }
        // the tray's rings, the flying bands over them
        for ((k, i) in shelf.withIndex()) {
            val to = slotX(k)
            val x = shelfX[i]?.let { it + (to - it) * minOf(1f, dt * 14f) } ?: to
            shelfX[i] = x
            val u = (t - (takenAt[i] ?: 0f)) / FLY
            if (u >= 1f) {
                // it lands with a wobble
                val a = t - takenAt[i]!! - FLY
                val k2 = 1f + 0.22f * kotlin.math.exp(-a * 9f) * cos(a * 30f)
                s.draw(g.ring, m.idt().translate(x, -slotY, 8f).scale(k2, 2f - k2, 1f), color(i))
            }
        }
        for (i in shelf) {
            val u = (t - (takenAt[i] ?: 0f)) / FLY
            if (u < 1f) flying(s, i, u, shelfX[i]!!, slotY, wide)
        }
        s.flush()
        for (k in game.room until room) {
            val c = s.project(slotX(k), slotY)
            closedPlace(ui, c.x, c.y, 80f, 80f, 40f, api.placePrice, Pal.hex("#b09a70"))
            if (!over && ui.tapped(c.x - 44f, c.y - 46f, 88f, 92f)) api.offerPlace("مكان") { game.room++ }
        }
        val due = bursts.filter { it.first <= t }
        for ((_, three) in due) {
            for (i in three) shelfX[i]?.let { val c = s.project(it, slotY, 10f); bits.burst(c.x, c.y, color(i), 16, 330f, 9f) }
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
    private fun flying(solid: Solid, i: Int, u: Float, tx: Float, ty: Float, wide: Float) {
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
            val lx = cx + cos(a) * r * wave; val ly = cy + sin(a) * r * wave * 0.74f
            // the side away from the first peg lets go first
            val q = ease(loose * 1.6f - 0.6f * k / n)
            val px = x0 + s[2 * k] * cs; val py = y0 + s[2 * k + 1] * cs
            val wx = px + (lx - px) * q; val wy = py + (ly - py) * q
            xs[k] = wx + (tx + cos(a) * ringR - wx) * away
            ys[k] = wy + (ty + sin(a) * ringR - wy) * away
        }
        val z = high[i] + sin(u * 3.1416f) * cs * 1.1f + (8f - high[i]) * away
        val live = loops.getOrPut(i) { Live() }
        for (k in 0 until n) ys[k] = -ys[k]
        live.geo.clear().paint(Color.WHITE, 1f).surface(0.75f)
            .tube(xs, ys, FloatArray(n) { k -> z + sin(4f * PI.toFloat() * k / n + age * 22f) * cs * 0.12f * (1f - away) * loose }, n, (wide + (13f - wide) * away) / 2f, 10, closed = true)
        solid.draw(live.send(), NONE, color(i))
    }

    // ---------- the solid shapes ----------
    /** How many bands lie under each one, and the height of its middle over the board. */
    private val level = IntArray(shapes.size)
    private val high = FloatArray(shapes.size)
    /** The bands that lie under band i where the two meet. */
    private val under = shapes.indices.map { i -> (0 until i).filter { o -> val a = dense[i]; (0 until a.size step 2).any { away(o, a[it], a[it + 1]) < BandGen.WIDE * 1.15f } } }
    private val loops = HashMap<Int, Live>()

    private inner class Shapes(top: Float, tall: Float, slotY: Float, trayW: Float, wide: Float) {
        private val all = ArrayList<Mesh>()
        private fun Geo.keep(): Mesh = mesh().also { all.add(it) }
        fun dispose() { for (x in all) x.dispose() }
        val base = Geo().run {
            fun panel(cy: Float, w: Float, h: Float, r: Float) {
                paint(Pal.hex("#7b5638")).surface(0.5f, 0f, 0.9f).box(360f, -cy, -24f, w, h, 24f, r, 7f, 4)
                paint(Pal.hex("#50341f")).surface(0.2f).box(360f, -cy, -3f, w - 22f, h - 22f, 3.2f, r - 9f, 0.4f, 1)
                paint(Pal.hex("#e0d2b6")).surface(0.22f).box(360f, -cy, -3f, w - 27f, h - 27f, 3.7f, r - 11f, 1.2f, 2)
            }
            panel(top + tall / 2f + 6f, 692f, tall + 12f, 34f)
            panel(slotY, trayW, 112f, 52f)
            keep()
        }
        val dish = Geo().run { paint(Pal.hex("#c4b28f")).surface(0.2f).lathe(floatArrayOf(36f, 0.8f, 34f, 1.8f, 31f, 1.6f, 28f, 0.9f, 0f, 0.9f), 36); keep() }
        val peg = Geo().run {
            val r = cs * 0.125f; val h = wide * PEG
            paint(Pal.hex("#f2eee4")).surface(0.8f, 0.1f)
            val p = arrayListOf(r, -2f, r, h - r * 0.6f)
            for (k in 1..8) { val a = PI / 2 * k / 8; p.add((r * cos(a)).toFloat()); p.add(h - r * 0.6f + (r * 0.6f * sin(a)).toFloat()) }
            lathe(p.toFloatArray(), 24)
            keep()
        }
        val bands = shapes.map { o -> Geo().run {
            val n = o.size / 2
            paint(Color.WHITE, 1f).surface(0.75f)
            tube(FloatArray(n) { o[2 * it].toFloat() * cs }, FloatArray(n) { -o[2 * it + 1].toFloat() * cs }, FloatArray(n), n, wide / 2f, 12, closed = true)
            keep()
        } }
        val ring = Geo().run { paint(Color.WHITE, 1f).surface(0.75f); tube(FloatArray(28) { cos(it * 6.2832f / 28) * 21f }, FloatArray(28) { sin(it * 6.2832f / 28) * 21f }, FloatArray(28), 28, 6.5f, 12, closed = true); keep() }
    }
    private var made: Shapes? = null
    private var key = ""
    private fun shapes(top: Float, tall: Float, slotY: Float, trayW: Float, wide: Float): Shapes {
        val k = "$cs $trayW"
        if (k != key) { made?.dispose(); made = Shapes(top, tall, slotY, trayW, wide); key = k }
        return made!!
    }
    override fun dispose() { made?.dispose(); for (l in loops.values) l.dispose() }

    companion object {
        /** How tall a peg is, in widths of a band; the rest of it stands in the board. */
        private const val PEG = 9f
        private val NONE = Matrix4()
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
