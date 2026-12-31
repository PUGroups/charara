package com.pugroups.charara

import com.pugroups.charara.logic.StackSolver
import com.pugroups.charara.logic.Trail
import com.pugroups.charara.logic.Kept
import com.pugroups.charara.logic.Keep
import com.pugroups.charara.logic.J
import com.pugroups.charara.logic.StackCfg
import com.pugroups.charara.logic.StackGen
import com.pugroups.charara.logic.StackSort
import kotlin.math.PI
import kotlin.math.sin

/**
 * The colour-sorting levels. With `single` false they are tubes of coloured water (a whole run of one colour is poured);
 * with `single` true they are nuts on bolts (one nut moves at a time). Tap a tube to lift it, tap another to pour or move.
 * Five moves can be taken back; when nothing leads on any more and none is left, the level is lost, unless one more tube is bought.
 */
class StackView(private val api: GameApi, private val cfg: StackCfg, private val single: Boolean) : GameView() {
    private class Fly(val a: Int, val b: Int, val n: Int, val c: Int, val dur: Float, var t: Float = 0f)

    private var st: StackSort = fresh()
    private val pp = UiPainter(api.ui)
    private var sel = -1
    private var t = 0f
    private val lift = FloatArray(40)
    private var fly: Fly? = null
    private var hintFrom = -1
    private var hintTo = -1
    private var hintAt = -10f
    private var hints = 0
    private var over = false
    private var finishAt = -1f
    private var stuckShown = false
    private var undos = UNDOS
    private val counts get() = api.placePrice > 0
    private var lostAt = -1f
    private var looked = -1
    private var stuckNow = false
    private var shake = -10f
    private val sparks = ArrayList<FloatArray>()      // x, y, vx, vy, life, colour

    private val trail = Trail()

    init {
        api.title(api.level.name)
        api.enableHint(true)
    }

    private fun fresh(): StackSort = StackGen.make(cfg.colors, cfg.cap, cfg.empties, single, cfg.seed, cfg.scramble)

    private fun anyMove(): Boolean {
        for (a in 0 until st.count) for (b in 0 until st.count) if (st.canMove(a, b)) return true
        return false
    }

    private fun doneCount(): Int = (0 until st.count).count { st.isDone(it) }

    private fun stars(): Int = (3 - minOf(2, st.added) - (if (hints >= 3) 1 else 0)).coerceAtLeast(1)

    // ---------- input ----------
    private fun tapTube(i: Int) {
        if (over || fly != null) return
        lastTapped = i
        val sfx = api.sfx
        if (sel < 0) {
            if (st.cells(i).isEmpty() || st.isDone(i)) { sfx.miss(); shake = t; return }
            sel = i; sfx.lift(); return
        }
        if (sel == i) { sel = -1; sfx.tick(); return }
        if (st.canMove(sel, i)) { start(sel, i); return }
        if (st.cells(i).isNotEmpty() && !st.isDone(i)) { sel = i; sfx.lift() } else { sel = -1; sfx.miss(); shake = t }
    }

    private fun start(a: Int, b: Int) {
        fly = Fly(a, b, st.units(a, b), st.top(a), if (single) 0.62f else 1.0f + 0.12f * st.units(a, b))
        hintFrom = -1; hintTo = -1
        api.sfx.swap()
    }

    private fun landed(f: Fly) {
        st.move(f.a, f.b)
        trail.add(st.keep(base))
        sel = -1
        stuckShown = false
        api.sfx.snap()
        if (st.isDone(f.b)) { api.sfx.chime(); burst(f.b, f.c) }
        if (st.solved) {
            over = true
            finishAt = t + 1.0f
            api.sfx.win()
        }
    }

    private fun burst(i: Int, c: Int) {
        val lay = layout ?: return
        val cx = lay.cx(i)
        val cy = lay.y(i) - 20f
        for (k in 0 until 14) {
            val ang = k * 0.45f
            sparks.add(floatArrayOf(cx, cy, kotlin.math.cos(ang) * (60f + (k % 3) * 40f), kotlin.math.sin(ang) * (60f + (k % 3) * 40f) - 80f, 0.8f, c.toFloat()))
        }
    }

    private val base = cfg.colors + cfg.empties
    override fun keep(lost: Boolean): Kept {
        val k = from(trail, lost, hints) { s -> StackSolver.solve(fresh().also { it.resume(J(s)) }, 8000) != null }
        return if (k.isEmpty()) k else k + ("u" to if (lost) UNDOS else undos)
    }
    override fun resume(j: J) {
        st.resume(j)
        hints = j["hn"].int; undos = j["u"].int.coerceIn(0, UNDOS)
        trail.add(st.keep(base))
    }

    override fun hint(): Boolean {
        if (over || fly != null) return false
        val m = st.hint()
        if (m == null) { api.toast("لا يوجد ما يُنصح به الآن: جرّب التراجع."); return false }
        hints++
        hintFrom = m.from; hintTo = m.to; hintAt = t
        sel = m.from
        api.sfx.lift()
        if (hints == 3) api.toast("بعد ثلاثة تلميحات تنقص نجمة.", 2.4f)
        return true
    }

    override fun onBack(): Boolean { if (sel >= 0) { sel = -1; return true }; return false }

    override fun demo(stage: Int) {
        if (stage == 2) {
            // any moves at all, until nothing leads on
            var guard = 0
            while (!st.solved && !st.dead() && guard++ < 200) { val a = (0 until st.count).firstOrNull { a -> !st.isDone(a) && (0 until st.count).any { st.canMove(a, it) && (st.cells(it).isNotEmpty() || st.run(a) < st.cells(a).size) } } ?: break
                st.move(a, (0 until st.count).last { st.canMove(a, it) }) }
            undos = 0
        } else if (stage == 0) { val m = st.hint(); if (m != null) sel = m.from }
        else { val m = st.hint(); if (m != null) { sel = -1; start(m.from, m.to) } }
    }

    private var layout: StackArt.Layout? = null

    // ---------- drawing ----------
    override fun draw(ui: Ui, dt: Float, top: Float) {
        t += dt
        if (finishAt in 0f..t) { finishAt = -1f; api.win(stars(), "رتّبتَ كل الألوان في ${st.moves} حركة" + (if (st.added > 0) (if (single) " (ببرغي إضافي)." else " (بأنبوب إضافي).") else ".")) }
        api.pill("حركات " + st.moves)
        val areaTop = top + 78f
        val barH = 112f
        val areaH = ui.h - areaTop - barH - 24f
        val lay = StackArt.Layout(st.count, st.cap, single, areaTop, areaH)
        layout = lay

        ui.gradV(-ui.ox, top, ui.w, ui.h - top, Pal.hex(if (single) "#2c1d49" else "#17354f"), Pal.hex(if (single) "#170e29" else "#0a1725"))
        // status line
        ui.text("مكتمل " + doneCount() + "/" + cfg.colors, Ui.DW - 22f, top + 38f, 26f, Pal.MUTED, Al.R, Fonts.MED)
        ui.text(if (single) "انقل الصامولة إلى برغي بلونها أو فارغ" else "اسكب اللون على مثله أو في أنبوب فارغ", 22f, top + 38f, 22f, Pal.MUTED, Al.L, Fonts.MED)

        // input
        if (ui.ptr.tap && !over && ui.enabled) { val i = lay.hit(ui.ptr.tapX, ui.ptr.tapY); if (i >= 0) tapTube(i) }
        for (i in 0 until st.count) {
            val want = if (i == sel && fly == null) 1f else if (fly != null && i == fly!!.a) 1f else 0f
            lift[i] += (want - lift[i]) * minOf(1f, dt * 14f)
        }
        val f = fly
        if (f != null) { f.t += dt; if (f.t >= f.dur) { fly = null; landed(f) } }
        // looked at once after every change, as it takes a while
        val now = st.moves * 100 + st.count + undos * 100_000
        if (!over && fly == null && now != looked) { looked = now; stuckNow = !anyMove() || st.dead() }
        if (!over && fly == null && !stuckShown && stuckNow) {
            stuckShown = true
            if (counts && (undos == 0 || !st.canUndo)) { over = true; lostAt = t; api.sfx.jam() }
            else api.toast((if (anyMove()) "لا مخرج من هنا: " else "لا توجد حركة ممكنة: ") + "تراجع، أو اشترِ " + (if (single) "برغيًا" else "أنبوبًا") + " إضافيًا.", 3f)
        }
        if (lostAt >= 0f && t - lostAt > 0.9f) {
            lostAt = -1f
            api.ranOut(st.rescue(minOf(StackSort.MORE - st.added, 15 - st.count)), if (single) "برغي" else "أنبوب", if (single) "برغيان" else "أنبوبان",
                "لا مخرج من هنا، ونفد التراجع.") { st.addTube(); over = false; stuckShown = false }
        }
        if (hintFrom >= 0 && t - hintAt > 4f) { hintFrom = -1; hintTo = -1 }

        if (single) drawBolts(ui, lay) else drawTubes(ui, lay, dt)

        // sparks
        val it = sparks.iterator()
        while (it.hasNext()) {
            val s = it.next()
            s[4] -= dt
            if (s[4] <= 0f) { it.remove(); continue }
            s[0] += s[2] * dt; s[1] += s[3] * dt; s[3] += 260f * dt
            pp.circle(s[0], s[1], 6f * (s[4] / 0.8f) + 2f, StackArt.COLORS[s[5].toInt().coerceIn(1, 10)], s[4].coerceAtMost(1f))
        }

        // bottom bar
        val by = ui.h - barH
        ui.rect(-ui.ox, by - 8f, ui.w, barH + 8f, Pal.PANEL)
        ui.rect(-ui.ox, by - 8f, ui.w, 2f, Pal.LINE)
        if (ui.button(16f, by + 14f, 176f, 80f, if (counts) "تراجع ($undos)" else "تراجع", false, st.canUndo && (undos > 0 || !counts) && fly == null && !over, icon = "undo")) { st.undo(); trail.cut(st.moves); trail.add(st.keep(base)); if (counts) undos--; sel = -1; stuckShown = false; api.sfx.swap() }
        val price = api.placePrice
        val most = if (price > 0) StackSort.MORE else 1
        val addLabel = if (single) "برغي إضافي" else "أنبوب إضافي"
        if (ui.button(204f, by + 14f, 312f, 80f, addLabel, false, most > st.added && fly == null && !over && st.count < 15, 25f, if (single) "bolt" else "tube", price)) {
            fun add(): Boolean { st.addTube(); stuckShown = false; api.sfx.chime(); return true }
            if (price > 0) api.payFor(price, addLabel) { add() } else add()
        }
        if (ui.button(528f, by + 14f, 176f, 80f, "من جديد", false, fly == null && !over, icon = "restart")) { st = fresh(); trail.clear(); sel = -1; hints = 0; stuckShown = false; undos = UNDOS; looked = -1; api.sfx.swap() }
    }

    private fun layersOf(i: Int, trim: Float = 0f, addC: Int = 0, add: Float = 0f): List<Layer> {
        val out = ArrayList<Layer>()
        val cells = st.cells(i)
        var k = 0
        while (k < cells.size) {
            var j = k
            while (j < cells.size && cells[j] == cells[k]) j++
            out.add(Layer(cells[k], (j - k).toFloat()))
            k = j
        }
        var rem = trim
        while (rem > 0.001f && out.isNotEmpty()) {
            val l = out[out.size - 1]
            if (l.u <= rem + 1e-4f) { rem -= l.u; out.removeAt(out.size - 1) } else { out[out.size - 1] = Layer(l.c, l.u - rem); rem = 0f }
        }
        if (add > 0f) {
            if (out.isNotEmpty() && out[out.size - 1].c == addC) { val l = out.removeAt(out.size - 1); out.add(Layer(addC, l.u + add)) } else out.add(Layer(addC, add))
        }
        return out
    }

    private fun units(i: Int): Int = st.cells(i).size

    /** A point on the arc a stream (or a nut) follows from (x0, y0) over a peak to (x1, y1). */
    private fun arc(x0: Float, y0: Float, x1: Float, y1: Float, peakY: Float, s: Float, out: FloatArray) {
        val cx = (x0 + x1) / 2f
        val u = 1f - s
        out[0] = u * u * x0 + 2f * u * s * cx + s * s * x1
        out[1] = u * u * y0 + 2f * u * s * peakY + s * s * y1
    }

    private val solid = StackSolid(api.ui, single, st.cap)
    override fun dispose() = solid.dispose()
    /** How the water of each tube tips after a movement, and how fast that changes. */
    private val slosh = FloatArray(40)
    private val sloshV = FloatArray(40)
    private val spot = FloatArray(2)

    private fun drawTubes(ui: Ui, lay: StackArt.Layout, dt: Float) {
        val f = fly
        val s = ui.solid
        // the glass fills its place; its height follows from the radius
        val r = minOf(lay.itemW * 0.44f, lay.itemH / ((solid.deep + 0.6f) * 0.96f))
        fun foot(i: Int) = lay.y(i) + lay.itemH - r * 0.35f
        s.front(0f, lay.y(0) - lay.unit * 3f, Ui.DW, ui.h - lay.y(0) + lay.unit * 3f)
        val step = minOf(dt, 0.03f)
        for (i in 0 until st.count) {
            sloshV[i] = (sloshV[i] - slosh[i] * 190f * step) * (1f - 5f * step)
            slosh[i] = (slosh[i] + sloshV[i] * step).coerceIn(-9f, 9f)
            if (i == shakeTarget() && t - shake < 0.05f) sloshV[i] = 90f
            var x = lay.cx(i)
            if (i == shakeTarget()) x += sin((t - shake) * 60f) * 5f * (1f - (t - shake) / 0.3f).coerceIn(0f, 1f)
            if (f != null && i == f.a) continue
            var add = 0f
            if (f != null && i == f.b) { add = f.n * poured(f); if (add > 0f && add < f.n) sloshV[i] += sin(t * 31f) * 260f * step }
            val glow = if (i == hintTo) Pal.hex("#8fe6d6") else if (i == hintFrom) Pal.GOLD else null
            val done = if (st.isDone(i)) StackArt.COLORS[st.cells(i)[0]] else null
            solid.tube(s, x, foot(i) - lift[i] * lay.unit * 0.55f, r, layersOf(i, 0f, f?.c ?: 0, add), 0f, slosh[i], done, glow)
        }
        if (f != null) {
            // it goes over to the other one, tips until the water runs over its lip, and comes back
            val u = (f.t / f.dur).coerceIn(0f, 1f)
            val k = poured(f)
            val side = if (lay.cx(f.b) > lay.cx(f.a) || (lay.cx(f.b) == lay.cx(f.a) && lay.cx(f.a) < Ui.DW / 2f)) 1f else -1f
            val left = units(f.a) - f.n * k
            val go = Kit.smooth(u / 0.26f) * (1f - Kit.smooth((u - 0.76f) / 0.24f))
            val full = solid.leanFor(solid.height(left)) + 2.5f
            val lean = side * full * Kit.smooth((u - 0.05f) / 0.22f) * (1f - Kit.smooth((u - 0.74f) / 0.2f))
            // the lip hangs over the middle of the other tube
            val fx = lay.cx(f.a); val fy = foot(f.a) - lay.unit * 0.55f
            solid.lip(0f, 0f, r, side * maxOf(1f, kotlin.math.abs(lean)), spot)
            val tx = lay.cx(f.b) - spot[0] - side * r * 0.1f
            val ty = foot(f.b) - solid.deep * r * 0.96f - r * 0.75f - spot[1]
            val x = fx + (tx - fx) * go; val y = fy + (ty - fy) * go - sin(go * PI.toFloat()) * r * 0.6f
            if (k > 0f && k < 1f || (u > 0.24f && u < 0.8f)) {
                val head = Kit.smooth((u - 0.24f) / 0.09f); val tail = Kit.smooth((u - 0.74f) / 0.07f)
                solid.lip(x, y, r, lean, spot)
                val from = spot[1] + r * 0.05f
                val to = foot(f.b) - solid.height(units(f.b) + f.n * k) * r * 0.955f + r * 0.1f
                solid.pour(s, lay.cx(f.b), from + (to - from) * tail, from + (to - from) * head, r * (0.17f - 0.05f * tail), StackArt.COLORS[f.c])
            }
            solid.tube(s, x, y, r, layersOf(f.a, f.n * k), lean, 0f, null, null, r * 5f)
        }
        s.flush()
        for (i in 0 until st.count) if (st.isDone(i) && (f == null || i != f.b)) {
            val ty = foot(i) - (solid.deep + 0.55f) * r * 0.96f - 22f
            pp.circle(lay.cx(i), ty, 15f, Pal.hex("#2fbf5b"))
            Kit.check(pp, lay.cx(i), ty, 24f, Pal.WHITE)
        }
    }

    /** The part of the water that has run over so far. */
    private fun poured(f: Fly) = ((f.t / f.dur - 0.31f) / 0.43f).coerceIn(0f, 1f)

    private fun shakeTarget(): Int = if (t - shake < 0.3f) lastTapped else -1
    private var lastTapped = -1

    private fun drawBolts(ui: Ui, lay: StackArt.Layout) {
        val f = fly
        val s = ui.solid
        // as wide as the place allows, and so high that the nuts just touch
        val r = minOf(lay.itemW * 0.44f, lay.unit / (StackSolid.NUT * 0.8387f))
        val step = r * StackSolid.NUT
        fun foot(i: Int) = lay.y(i) + lay.itemH - r * 0.75f
        s.front(0f, lay.y(0) - lay.unit * 3f, Ui.DW, ui.h - lay.y(0) + lay.unit * 3f)
        val turns = 380f / step
        for (i in 0 until st.count) {
            val glow = if (i == hintTo || i == hintFrom) 0.35f + 0.25f * sin(t * 6f) else 0f
            val cells = st.cells(i)
            val shown = if (f != null && i == f.a) cells.size - 1 else cells.size
            // a nut that is lifted is unscrewed: it turns while it rises over the end of the rod
            val top = st.cap * step + r * 0.75f
            val list = (0 until shown).map { j ->
                val rest = j * step
                val h = if (j == cells.size - 1) rest + (top - rest) * lift[i] else rest
                StackSolid.Nut(cells[j], h, (rest - h) * turns * 0.5f, if (i == shakeTarget() && j == shown - 1) sin((t - shake) * 60f) * 5f * (1f - (t - shake) / 0.3f).coerceIn(0f, 1f) else 0f)
            }
            solid.drawBolt(s, lay.cx(i), foot(i), r, list, glow)
        }
        if (f != null) {
            val u = (f.t / f.dur).coerceIn(0f, 1f)
            val top = st.cap * step + r * 0.75f
            val rest = st.cells(f.b).size * step
            // over to the other bolt, then down it, turning all the way
            val over = Kit.smooth(u / 0.42f)
            val down = ((u - 0.40f) / 0.60f).coerceIn(0f, 1f).let { it * (1.35f - 0.35f * it) }
            val x = lay.cx(f.a) + (lay.cx(f.b) - lay.cx(f.a)) * over
            val y = foot(f.a) + (foot(f.b) - foot(f.a)) * over - sin(over * PI.toFloat()) * r * 0.35f
            val h = top + (rest - top) * down
            solid.nut(s, x, y, r, f.c, h, (rest - h) * turns * 0.5f + 60f * (1f - over))
        }
        s.flush()
        for (i in 0 until st.count) if (st.isDone(i) && (f == null || i != f.b)) {
            val ty = solid.rise(foot(i), st.cap * step + r * 0.9f) - 22f
            pp.circle(lay.cx(i), ty, 15f, Pal.hex("#2fbf5b"))
            Kit.check(pp, lay.cx(i), ty, 24f, Pal.WHITE)
        }
    }

    private companion object {
        /** How many moves can be taken back in one try. */
        const val UNDOS = 5
    }
}
