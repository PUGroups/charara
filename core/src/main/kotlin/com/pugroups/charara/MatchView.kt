package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.pugroups.charara.logic.CoinRules
import com.pugroups.charara.logic.Match
import com.pugroups.charara.logic.MatchCfg
import com.pugroups.charara.logic.MatchEvent
import com.pugroups.charara.logic.Pos
import com.pugroups.charara.logic.Sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Plays [Match]. The rules already know the whole result of a move; this replays its event list as animation
 * (swap, clear, specials, fall, spawn, shuffle) and, when the last wave ends, snaps the picture to the state.
 */
class MatchView(private val api: GameApi, private val cfg: MatchCfg) : GameView() {
    private val s = Match.create(cfg.withSeed(((System.currentTimeMillis() xor (api.level.id.hashCode().toLong() * 7919L)) and 0x7fffffffL).toInt()))
    private val W = s.w
    private val H = s.h
    private val jl = Array(H) { r -> s.jl[r].copyOf() }
    private val jTotal = Match.goals(s).firstOrNull { it.t == "jelly" }?.need ?: 0
    private var vpScore = 0
    private val vpCol = IntArray(cfg.kinds)
    private var vpJelly = 0
    private var vpDrop = 0
    private var movesLeft = s.moves

    private class V(val id: Int, var k: Int, var sp: Sp, r: Float, c: Float) {
        var fr = r; var fc = c; var tr = r; var tc = c
        var t0 = 0f; var dur = 0f
        var bornAt = -10f; var outAt = -10f; var landAt = -10f
        var sel = false
        var hint = false
        fun r(t: Float): Float = if (dur <= 0f) tr else fr + (tr - fr) * Ease.outCubic(((t - t0) / dur).coerceIn(0f, 1f))
        fun c(t: Float): Float = if (dur <= 0f) tc else fc + (tc - fc) * Ease.outCubic(((t - t0) / dur).coerceIn(0f, 1f))
    }
    private val tiles = HashMap<Int, V>()
    private val dying = ArrayList<V>()

    private class Phase(var dur: Float, val start: () -> Unit = {}, val end: () -> Unit = {})
    private val phases = ArrayDeque<Phase>()
    private var cur: Phase? = null
    private var curT = 0f

    private class Fx(val kind: Int, val r: Float, val c: Float, val t0: Float, val dur: Float, val text: String = "", val chain: Boolean = false)
    private val fx = ArrayList<Fx>()
    private class Later(val at: Float, val run: () -> Unit)
    private val later = ArrayList<Later>()

    private var t = 0f
    private var busy = false
    private var over: String? = null
    private var sel: Pos? = null
    private var press: Pos? = null
    private var idleAt = 0f
    private var hintUntil = 0f

    init {
        api.title(cfg.name)
        api.pill("")
        api.enableHint(true)
        for (r in 0 until H) for (c in 0 until W) {
            val tl = s.g[r][c]
            if (tl != null) tiles[tl.id] = V(tl.id, tl.k, tl.sp, r.toFloat(), c.toFloat())
        }
        idleAt = 7.5f
    }

    // ---------- progress shown on the goal chips ----------
    private fun have(g: com.pugroups.charara.logic.Goal): Int = when (g.t) {
        "score" -> minOf(vpScore, g.n)
        "color" -> minOf(vpCol[g.k], g.n)
        "jelly" -> minOf(vpJelly, jTotal)
        else -> minOf(vpDrop, g.n)
    }
    private fun need(g: com.pugroups.charara.logic.Goal) = if (g.t == "jelly") jTotal else g.n

    // ---------- playing events ----------
    private fun phase(dur: Float, start: () -> Unit = {}, end: () -> Unit = {}) { phases.addLast(Phase(dur, start, end)) }

    private fun runPhases(dt: Float) {
        var left = dt
        while (true) {
            if (cur == null) {
                cur = phases.removeFirstOrNull() ?: return
                curT = 0f
                cur!!.start()
            }
            val c = cur!!
            curT += left
            if (curT >= c.dur) { left = curT - c.dur; cur = null; c.end() } else return
        }
    }

    private fun moveTo(v: V, r: Int, c: Int, dur: Float) {
        v.fr = v.r(t); v.fc = v.c(t); v.tr = r.toFloat(); v.tc = c.toFloat(); v.t0 = t; v.dur = dur
    }

    private fun attempt(a: Pos, b: Pos) {
        if (busy || over != null || s.over != null) return
        if (b.r < 0 || b.c < 0 || b.r >= H || b.c >= W || s.m[b.r][b.c] == 0 || s.g[b.r][b.c] == null || s.g[a.r][a.c] == null) return
        busy = true
        clearHint()
        val ia = s.g[a.r][a.c]!!.id
        val ib = s.g[b.r][b.c]!!.id
        val res = Match.swap(s, a, b)
        if (!res.ok) {
            val ea = tiles[ia]; val eb = tiles[ib]
            if (ea != null && eb != null) {
                phase(0.13f, { api.sfx.miss(); moveTo(ea, b.r, b.c, 0.11f); moveTo(eb, a.r, a.c, 0.11f) })
                phase(0.13f, { moveTo(ea, a.r, a.c, 0.11f); moveTo(eb, b.r, b.c, 0.11f) })
            }
            phase(0f, end = { busy = false; idleAt = t + 7.5f })
            return
        }
        playEvents(res.events, a, b, ia, ib)
    }

    /** A power bought with coins: the same animation as a move, without the swap. */
    private fun usePower(kind: Int) {
        if (busy || over != null || s.over != null) return
        val res = Match.power(s, kind)
        if (!res.ok) return
        busy = true
        clearHint(); clearSel()
        api.sfx.combo()
        playEvents(res.events, Pos(0, 0), Pos(0, 0), -1, -1)
    }

    private fun playEvents(events: List<MatchEvent>, a: Pos, b: Pos, ia: Int, ib: Int) {
        for (ev in events) when (ev) {
            is MatchEvent.Swap -> phase(0.19f, {
                api.sfx.swap()
                movesLeft--
                tiles[ia]?.let { moveTo(it, b.r, b.c, 0.17f) }
                tiles[ib]?.let { moveTo(it, a.r, a.c, 0.17f) }
            })
            is MatchEvent.Wave -> wave(ev)
            is MatchEvent.Shuffle -> {
                phase(0.48f, {
                    if (ia >= 0) api.toast("لا توجد حركات متاحة. خُلطت الجواهر.")
                    for (p in ev.pos) tiles[p.id]?.let { moveTo(it, p.r, p.c, 0.4f) }
                })
            }
            is MatchEvent.End -> phase(0f, end = { over = ev.result })
            else -> {}
        }
        phase(0f, end = {
            reconcile()
            busy = false
            if (over != null) finish() else idleAt = t + 7.5f
        })
    }

    private fun wave(ev: MatchEvent.Wave) {
        phase(if (ev.clear.isNotEmpty()) 0.23f else 0.33f, {
            var sr = 0; var sc = 0; var n = 0
            for (cl in ev.clear) {
                tiles.remove(cl.id)?.let { v -> v.outAt = t; dying.add(v) }
                when (cl.sp) {
                    Sp.H -> fx.add(Fx(0, cl.r.toFloat(), 0f, t, 0.52f))
                    Sp.V -> fx.add(Fx(1, 0f, cl.c.toFloat(), t, 0.52f))
                    Sp.B -> fx.add(Fx(2, cl.r.toFloat(), cl.c.toFloat(), t, 0.52f))
                    Sp.C -> fx.add(Fx(3, 0f, 0f, t, 0.6f))
                    else -> {}
                }
                if (cl.k >= 0) vpCol[cl.k]++
                if (jl[cl.r][cl.c] > 0) { jl[cl.r][cl.c]--; vpJelly++ }
                sr += cl.r; sc += cl.c; n++
            }
            if (n > 0) {
                if (ev.make.isNotEmpty() || ev.clear.any { it.sp != Sp.NONE }) api.sfx.combo() else api.sfx.pop(ev.chain)
                vpScore += ev.score
                val txt = "+" + ev.score + (if (ev.chain > 1) "  ×" + ev.chain else "")
                fx.add(Fx(5, Math.round(sr.toFloat() / n).toFloat(), Math.round(sc.toFloat() / n).toFloat(), t, 0.9f, txt, ev.chain > 1))
            }
            for (d in ev.drop) {
                tiles.remove(d.id)?.let { v -> v.landAt = t; dying.add(v) }
                vpDrop++
                api.sfx.chime()
                fx.add(Fx(4, d.r.toFloat(), d.c.toFloat(), t, 0.6f))
            }
        })
        phase(0.12f, {
            var rows = 0
            for (m in ev.make) tiles[m.id] = V(m.id, m.k, m.sp, m.r.toFloat(), m.c.toFloat()).also { it.bornAt = t }
            for (f in ev.fall) tiles[f.id]?.let { v -> val d = f.r1 - f.r0; rows = maxOf(rows, d); moveTo(v, f.r1, f.c1, 0.13f + 0.065f * d) }
            for (sp in ev.spawn) {
                val v = V(sp.id, sp.k, Sp.NONE, sp.r0.toFloat(), sp.c0.toFloat())
                tiles[sp.id] = v
                val d = sp.r1 - sp.r0
                rows = maxOf(rows, d)
                moveTo(v, sp.r1, sp.c1, 0.13f + 0.065f * d)
            }
            // how long to wait depends on how far things fall
            cur?.dur = if (rows > 0) 0.13f + 0.065f * rows + 0.04f else 0.12f
        })
    }

    private fun reconcile() {
        val seen = HashSet<Int>()
        for (r in 0 until H) for (c in 0 until W) {
            val tl = s.g[r][c] ?: continue
            seen.add(tl.id)
            var v = tiles[tl.id]
            if (v == null) { v = V(tl.id, tl.k, tl.sp, r.toFloat(), c.toFloat()); tiles[tl.id] = v }
            v.k = tl.k; v.sp = tl.sp
            v.fr = r.toFloat(); v.fc = c.toFloat(); v.tr = r.toFloat(); v.tc = c.toFloat(); v.dur = 0f
        }
        tiles.keys.removeAll { it !in seen }
        for (r in 0 until H) for (c in 0 until W) jl[r][c] = s.jl[r][c]
        val gs = Match.goals(s)
        cfg.goals.forEachIndexed { i, g ->
            when (g.t) {
                "jelly" -> vpJelly = gs[i].have
                "drop" -> vpDrop = gs[i].have
                "color" -> vpCol[g.k] = maxOf(vpCol[g.k], gs[i].have)
            }
        }
        vpScore = s.score
        movesLeft = s.moves
    }

    private fun finish() {
        val result = over ?: return
        busy = true
        if (result == "win") {
            api.sfx.win()
            later.add(Later(t + 0.65f) { api.win(Match.stars(s), if (s.moves > 0) "تبقّت " + s.moves + " حركات" else "في آخر حركة!") })
        } else {
            api.sfx.lose()
            later.add(Later(t + 0.65f) { api.lose("نفدت الحركات قبل أن تكتمل الأهداف.") })
        }
    }

    // ---------- hints ----------
    private fun clearHint() { for (v in tiles.values) v.hint = false; hintUntil = 0f }

    override fun hint(): Boolean = showHint()

    override fun demo(stage: Int) {
        val h = Match.hint(s) ?: return
        attempt(h.first, h.second)
    }

    private fun showHint(): Boolean {
        if (busy || over != null || s.over != null) return false
        val h = Match.hint(s) ?: return false
        clearHint()
        for (p in listOf(h.first, h.second)) s.g[p.r][p.c]?.let { tiles[it.id]?.hint = true }
        hintUntil = t + 2.6f
        idleAt = t + 7.5f
        return true
    }

    // ---------- drawing ----------
    private val gemNames = listOf("ياقوت", "زفير", "زمرد", "توباز", "جمشت", "فيروز")

    override fun draw(ui: Ui, dt: Float, top: Float) {
        t += dt
        runPhases(dt)
        for (l in later.toList()) if (t >= l.at) { later.remove(l); l.run() }
        if (hintUntil > 0f && t > hintUntil) clearHint()
        if (!busy && over == null && t > idleAt) showHint()

        // goals row
        val gy = top + 12f
        val n = cfg.goals.size
        val gw = (Ui.DW - 28f - (n - 1) * 10f) / n
        for ((i, g) in cfg.goals.withIndex()) {
            val x = Ui.DW - 14f - gw - i * (gw + 10f)
            val h = have(g)
            val nd = need(g)
            val done = h >= nd
            ui.card(x, gy, gw, 54f, 27f, Pal.PANEL2, if (done) Pal.TEAL else Pal.hex("#46321f"), 2f)
            val icon = when (g.t) { "score" -> "starG"; "color" -> "gem" + g.k; "jelly" -> "jelly"; else -> "gemL" }
            val label = when (g.t) { "score" -> "نقاط"; "color" -> gemNames[g.k]; "jelly" -> "هلام"; else -> "فوانيس" }
            ui.sprite(icon, x + gw - 30f, gy + 27f, 38f)
            ui.text(label, x + gw - 56f, gy + 27f, 20f, Pal.MUTED, Al.R, Fonts.MED)
            ui.text("$h/$nd", x + 16f + (if (done) 30f else 0f), gy + 27f, 24f, Pal.INK, Al.L)
            if (done) { ui.circle(x + 28f, gy + 27f, 13f, Pal.TEAL); ui.icon("check", x + 28f, gy + 27f, 18f, Pal.hex("#0c2a26")) }
        }
        // moves and score
        val sy = gy + 66f
        val low = movesLeft <= 3
        for (i in 0 until 2) {
            val x = if (i == 0) Ui.DW - 20f - 330f else 20f
            ui.card(x, sy, 330f, 66f, 16f, Pal.hex("#251810"), Pal.LINE, 2f)
            ui.text(if (i == 0) "الحركات" else "النقاط", x + 330f / 2f, sy + 16f, 20f, Pal.MUTED, Al.C, Fonts.MED)
            val blink = if (i == 0 && low) 0.55f + 0.45f * sin(t * 6f) else 1f
            ui.text(if (i == 0) movesLeft.toString() else vpScore.toString(), x + 330f / 2f, sy + 43f, 34f, if (i == 0 && low) Pal.RED else Pal.INK, Al.C, Fonts.BOLD, blink)
        }

        // board geometry
        val availH = ui.h - (sy + 66f + 22f) - 24f - 86f
        val cell = floor(minOf((Ui.DW - 36f) / W, availH / H, 112f))
        val bw = W * cell
        val bh = H * cell
        val bx = (Ui.DW - bw) / 2f
        val by = sy + 66f + 22f + (availH - bh) * 0.4f
        ui.card(bx - 8f, by - 8f, bw + 16f, bh + 16f, 22f, Pal.hex("#120b07"), Pal.hex("#5a4028"), 4f)

        // cells and jelly
        for (r in 0 until H) for (c in 0 until W) {
            if (s.m[r][c] == 0) continue
            ui.rect(bx + c * cell, by + r * cell, cell, cell, Pal.hex("#ffecc8"), if ((r + c) % 2 == 1) 0.12f else 0.06f)
            val j = jl[r][c]
            if (j > 0) {
                val col = when (j) { 1 -> Pal.hex("#ff8cbe"); 2 -> Pal.hex("#ff6eaf"); else -> Pal.hex("#f04696") }
                ui.rect(bx + c * cell, by + r * cell, cell, cell, col, when (j) { 1 -> 0.34f; 2 -> 0.52f; else -> 0.66f })
                val bo = if (j == 3) 5f else 3f
                val edge = if (j == 3) Pal.WHITE else Pal.hex("#ffd0e6")
                ui.rect(bx + c * cell, by + r * cell, cell, bo, edge, 0.7f); ui.rect(bx + c * cell, by + r * cell + cell - bo, cell, bo, edge, 0.7f)
                ui.rect(bx + c * cell, by + r * cell, bo, cell, edge, 0.7f); ui.rect(bx + c * cell + cell - bo, by + r * cell, bo, cell, edge, 0.7f)
            }
        }

        // the powers, bought with coins
        val py = by + bh + 22f
        val names = arrayOf("ترتيب", "قنبلة لون", "قنبلة كبرى")
        val bwid = (Ui.DW - 28f - 20f) / 3f
        for (i in 0..2) {
            val x = 14f + i * (bwid + 10f)
            if (ui.button(x, py, bwid, 64f, names[i], false, !busy && over == null, 21f, arrayOf("shuffle", "drops", "bomb")[i], CoinRules.POWERS[i])) api.payFor(CoinRules.POWERS[i], names[i]) { usePower(i); true }
        }

        // input
        input(ui, bx, by, cell)

        // tiles
        for (v in tiles.values) drawTile(ui, v, bx, by, cell, false)
        for (v in dying) drawTile(ui, v, bx, by, cell, true)
        dying.removeAll { t - maxOf(it.outAt, it.landAt) > (if (it.landAt > 0f) 0.7f else 0.26f) }

        // effects
        for (f in fx) drawFx(ui, f, bx, by, cell, bw, bh)
        fx.removeAll { t - it.t0 > it.dur }
    }

    private fun drawTile(ui: Ui, v: V, bx: Float, by: Float, cell: Float, dead: Boolean) {
        val cx = bx + (v.c(t) + 0.5f) * cell
        var cy = by + (v.r(t) + 0.5f) * cell
        var scale = 1f
        var alpha = 1f
        if (v.bornAt > -5f) { val u = ((t - v.bornAt) / 0.34f).coerceIn(0f, 1f); scale = 0.2f + 0.8f * Ease.outBack(u) }
        if (v.outAt > -5f) { val u = ((t - v.outAt) / 0.24f).coerceIn(0f, 1f); scale = 1f + 0.35f * u; alpha = 1f - u }
        if (v.landAt > -5f) { val u = ((t - v.landAt) / 0.7f).coerceIn(0f, 1f); cy += cell * 0.5f * u; scale = 1f + 0.25f * u; alpha = 1f - u * u }
        if (v.sel) { scale *= 1.14f; ui.glow(cx, cy, cell * 0.8f, Pal.WHITE, 0.55f) }
        if (v.hint) scale *= 1f + 0.12f * (0.5f + 0.5f * sin(t * 9f))
        val size = cell * 0.88f * scale
        // soft shadow
        ui.circle(cx, cy + cell * 0.05f, size * 0.42f, Pal.BLACK, 0.18f * alpha)
        val name = when {
            v.k == Match.DROP -> "gemL"
            v.k == Match.WILD || v.sp == Sp.C -> "gemW"
            else -> "gem" + v.k
        }
        ui.sprite(name, cx, cy, size, size, 0f, Pal.WHITE, alpha)
        if (v.k >= 0 && v.sp != Sp.C) when (v.sp) {
            Sp.H -> ui.sprite("spH", cx, cy, size, size, 0f, Pal.WHITE, alpha)
            Sp.V -> ui.sprite("spV", cx, cy, size, size, 0f, Pal.WHITE, alpha)
            Sp.B -> ui.sprite("spB", cx, cy, size, size, 0f, Pal.WHITE, alpha)
            else -> {}
        }
    }

    private val gold = Pal.hex("#ffe28a")
    private val clear = Color(1f, 1f, 1f, 0f)

    private fun drawFx(ui: Ui, f: Fx, bx: Float, by: Float, cell: Float, bw: Float, bh: Float) {
        val u = ((t - f.t0) / f.dur).coerceIn(0f, 1f)
        when (f.kind) {
            0, 1 -> {
                val horiz = f.kind == 0
                val a = (if (u < 0.3f) u / 0.3f else 1f - (u - 0.3f) / 0.7f).coerceIn(0f, 1f)
                val th = cell * 0.7f * (0.5f + 0.5f * a)
                val len = if (horiz) bw else bh
                val x0 = if (horiz) bx else bx + f.c * cell + (cell - th) / 2f
                val y0 = if (horiz) by + f.r * cell + (cell - th) / 2f else by
                val seg = floatArrayOf(0f, 0.2f, 0.5f, 0.8f, 1f)
                val cols = arrayOf(clear, Pal.WHITE, gold, Pal.WHITE, clear)
                for (i in 0 until 4) {
                    val a0 = len * seg[i]; val a1 = len * seg[i + 1]
                    if (horiz) ui.quad(x0 + a0, y0, x0 + a1, y0, x0 + a1, y0 + th, x0 + a0, y0 + th, cols[i], cols[i + 1], cols[i + 1], cols[i], a)
                    else ui.quad(x0, y0 + a0, x0 + th, y0 + a0, x0 + th, y0 + a1, x0, y0 + a1, cols[i], cols[i], cols[i + 1], cols[i + 1], a)
                }
            }
            2 -> {
                val r = cell * 1.5f * (0.35f + 0.8f * Ease.outCubic(u))
                ui.glow(bx + (f.c + 0.5f) * cell, by + (f.r + 0.5f) * cell, r * 1.2f, Pal.hex("#ffd45a"), 0.6f * (1f - u))
                ui.ring(bx + (f.c + 0.5f) * cell, by + (f.r + 0.5f) * cell, r, Pal.WHITE, 1f - u)
            }
            3 -> ui.glow(bx + bw / 2f, by + bh / 2f, maxOf(bw, bh) * (0.3f + 0.7f * Ease.outCubic(u)), Pal.hex("#cbb2ff"), 0.9f * (1f - u))
            4 -> {
                val r = cell * (0.4f + 0.9f * Ease.outCubic(u))
                ui.ring(bx + (f.c + 0.5f) * cell, by + (f.r + 0.5f) * cell, r, Pal.hex("#ffd45a"), 1f - u)
            }
            5 -> {
                val x = bx + (f.c + 0.5f) * cell
                val y = by + (f.r + 0.5f) * cell - cell * 0.9f * Ease.outCubic(u)
                val a = if (u < 0.7f) 1f else 1f - (u - 0.7f) / 0.3f
                ui.text(f.text, x + 1.5f, y + 2f, if (f.chain) 38f else 34f, Pal.BLACK, Al.C, Fonts.BOLD, 0.6f * a)
                ui.text(f.text, x, y, if (f.chain) 38f else 34f, if (f.chain) Pal.hex("#7dffd9") else Pal.hex("#fff3c4"), Al.C, Fonts.BOLD, a)
            }
        }
    }

    // ---------- touch ----------
    private fun cellAt(x: Float, y: Float, bx: Float, by: Float, cell: Float): Pos? {
        val c = floor((x - bx) / cell).toInt()
        val r = floor((y - by) / cell).toInt()
        if (r < 0 || c < 0 || r >= H || c >= W || s.m[r][c] == 0 || s.g[r][c] == null) return null
        return Pos(r, c)
    }

    private fun selectTile(p: Pos?, on: Boolean) {
        if (p == null) return
        s.g[p.r][p.c]?.let { tiles[it.id]?.sel = on }
    }
    private fun clearSel() { selectTile(sel, false); sel = null }

    private fun tap(p: Pos) {
        val a = sel
        if (a != null && a.r == p.r && a.c == p.c) { clearSel(); return }
        if (a != null && abs(a.r - p.r) + abs(a.c - p.c) == 1) { clearSel(); attempt(a, p); return }
        clearSel(); sel = p; selectTile(p, true)
        api.sfx.tick()
    }

    private fun input(ui: Ui, bx: Float, by: Float, cell: Float) {
        val p = ui.ptr
        if (!ui.enabled) { press = null; return }
        if (p.pressed && !busy && over == null) {
            val c = cellAt(p.x, p.y, bx, by, cell)
            if (c != null) { press = c; clearHint(); idleAt = t + 7.5f }
        }
        val from = press
        if (from != null && p.down) {
            val dx = p.x - p.downX
            val dy = p.y - p.downY
            if (hypot(dx, dy) >= cell * 0.38f) {
                press = null
                clearSel()
                attempt(from, if (abs(dx) > abs(dy)) Pos(from.r, from.c + (if (dx > 0) 1 else -1)) else Pos(from.r + (if (dy > 0) 1 else -1), from.c))
            }
        }
        if (p.released && press != null) { val q = press!!; press = null; tap(q) }
    }
}
