package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Mesh
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.Vector3
import com.pugroups.charara.logic.J
import com.pugroups.charara.logic.Kept
import com.pugroups.charara.logic.PortCfg
import com.pugroups.charara.logic.PortGame
import com.pugroups.charara.logic.Ports
import com.pugroups.charara.logic.Trail
import kotlin.math.abs
import kotlin.math.sin

/** A ship at the quay: boxes of different weight are dragged aboard. The farther from the mast, the more a box pulls; the ship sails when it lies level. */
class PortView(private val api: GameApi, private val cfg: PortCfg) : GameView() {
    private val puzzle = Ports.make(cfg)
    private var game = PortGame(puzzle)
    private val trail = Trail()
    private val n = puzzle.tons.size
    private var t = 0f
    private var hints = 0
    private var over = false
    private var finishAt = -1f
    private var wonAt = -1f
    private var tilt = 0f
    private val bits = Bits()
    private val bx = FloatArray(n); private val by = FloatArray(n); private val bz = FloatArray(n) { 1.7f }
    private var held = -1
    private var moved = false
    private var picked = -1
    /** The box that was too much: it touches the deck and is taken back. */
    private var bad = -1
    private var badPlace = 0
    private var badT = 0f
    private var hintPile = -1
    private var hintPlace = -1
    private var hintAt = -10f
    private var crane = 0f

    // one unit is the length of a box; x from the middle of the ship, y downwards
    private val deckY = 1.7f + cfg.high * HB
    private val quayY = deckY + 2.5f + minOf(4, puzzle.piles.maxOf { it.size } + 1) * HB
    private val half = cfg.half * 1.1f + 0.3f
    private fun placeX(s: Int) = game.arm(s).let { a -> (if (a < 0) -1f else 1f) * (0.3f + (abs(a) - 0.5f) * 1.1f) }
    private fun pileX(p: Int) = ((cfg.piles - 1) / 2f - p) * 1.75f

    init { api.title(api.level.name); api.enableHint(true); for (b in 0 until n) { val (x, y) = home(b); bx[b] = x; by[b] = y } }

    /** Where box b belongs now (its middle). On the ship it is counted in the ship's own frame. */
    private fun home(b: Int): Pair<Float, Float> {
        for ((p, q) in game.quay.withIndex()) { val i = q.indexOf(b); if (i >= 0) return pileX(p) to quayY - (i + 0.5f) * HB }
        for ((s, q) in game.deck.withIndex()) { val i = q.indexOf(b); if (i >= 0) return placeX(s) to deckY - (i + 0.5f) * HB }
        return 0f to 0f
    }
    private fun aboard(b: Int) = game.deck.any { b in it }

    private fun restart() { game = PortGame(puzzle); trail.clear(); over = false; finishAt = -1f; wonAt = -1f; held = -1; picked = -1; bad = -1; hintPile = -1; api.sfx.swap() }
    override fun keep(lost: Boolean): Kept = from(trail, lost, hints, game::good)
    override fun resume(j: J) { game.resume(j); hints = j["hn"].int; trail.add(game.keep()); for (b in 0 until n) { val (x, y) = home(b); bx[b] = x; by[b] = y } }

    override fun hint(): Boolean {
        if (over) return false
        val m = game.rest()?.firstOrNull()
        if (m == null) { val b = game.order.lastOrNull() ?: return false; hintPile = -2 - b; hintPlace = -1; api.toast("هذا الترتيب لا يوازن السفينة. أعد الصندوق المضيء إلى الرصيف.", 2.8f) } else { hintPile = m / 100; hintPlace = m % 100 }
        hintAt = t; hints++
        api.sfx.chime()
        return true
    }
    override fun demo(stage: Int) { if (stage == 0) hint() else for (m in (game.rest() ?: return).take(if (stage == 1) 2 else 30)) load(m / 100, m % 100) }

    private fun load(p: Int, s: Int) {
        if (!game.can(p, s)) { api.sfx.miss(); return }
        val b = game.quay[p].last()
        hintPile = -1
        if (game.load(p, s)) { api.sfx.snap(); trail.add(game.keep()) }
        else { bad = b; badPlace = s; badT = 1.1f; api.sfx.jam(); api.toast("السفينة تميل كثيرًا!", 1.8f); trail.add(game.keep()) }
        if (game.won) { over = true; wonAt = t + 0.6f; finishAt = t + 3.4f; api.sfx.win() } else if (game.lost) { over = true; finishAt = t + 1.5f }
    }
    private fun back(s: Int) { if (game.back(s)) { api.sfx.lift(); trail.add(game.keep()); hintPile = -1 } else { api.sfx.miss(); if (game.deck[s].isNotEmpty()) api.toast("لو رفعت هذا الصندوق لمالت السفينة كثيرًا.", 2f) } }

    override fun draw(ui: Ui, dt: Float, top: Float) {
        t += dt
        if (finishAt in 0f..t) {
            finishAt = -1f
            if (game.won) api.win(if (hints == 0 && game.moved <= n + 1) 3 else if (hints <= 1 && game.moved <= n + cfg.spare / 2) 2 else 1, "أبحرت السفينة متوازنة بعد ${game.moved} رفعات.")
            else api.lose("انتهت الرفعات والسفينة غير متوازنة.")
        }
        api.pill("الرفعات " + game.left)

        val barH = 108f
        val areaH = ui.h - barH - top
        ui.gradV(-ui.ox, top, ui.w, areaH * 0.55f, Pal.hex("#7cc4ea"), Pal.hex("#d8f0f6"))
        ui.gradV(-ui.ox, top + areaH * 0.55f, ui.w, areaH * 0.45f, Pal.hex("#2a86ad"), Pal.hex("#0f4562"))
        val w = half + 1.5f; val h = quayY + 1.1f
        val u = minOf(352f / w, areaH * 0.98f / (h + 0.3f))
        val s = ui.solid
        s.board(-ui.ox, top, ui.w, areaH, Ui.DW / 2f - w * u, -0.2f * u, Ui.DW / 2f + w * u, h * u, -7f, 0f)
        val base = Matrix4().translate(Ui.DW / 2f, 0f, 0f).scale(u, u, u)

        badT = maxOf(0f, badT - dt)
        if (badT <= 0f) bad = -1
        val lean = if (bad >= 0 && badT < 0.8f) (game.pull + puzzle.tons[bad] * game.arm(badPlace)).toFloat() / cfg.lean * 7.5f else game.pull.toFloat() / cfg.lean * 7.5f
        tilt += (lean.coerceIn(-13f, 13f) + 0.5f * sin(t * 1.3f) - tilt) * minOf(1f, dt * 4f)
        val sail = if (wonAt in 0f..t) (t - wonAt).let { it * it * 1.5f } else 0f
        val ship = Matrix4(base).translate(sail, -(deckY + 0.75f) + 0.05f * sin(t * 1.7f), 0f).rotate(Vector3.Z, -tilt).translate(0f, deckY + 0.75f, 0f)

        // ---- the finger ----
        val p = ui.ptr
        val f = s.pick(p.x, p.y, 0.3f * u); val fx = (f.x - Ui.DW / 2f) / u; val fy = f.y / u
        fun place(x: Float) = game.deck.indices.minByOrNull { abs(placeX(it) - x) }!!.takeIf { abs(placeX(it) - x) < 0.7f } ?: -1
        if (ui.enabled && !over && bad < 0) {
            if (p.pressed) {
                moved = false; held = -1
                val pile = game.quay.indices.firstOrNull { game.quay[it].isNotEmpty() && abs(pileX(it) - fx) < 0.85f && fy > quayY - 4 * HB - 0.3f }
                if (pile != null) { held = game.quay[pile].last(); picked = if (picked == held) -1 else held; api.sfx.tick() }
                else if (fy < deckY + 0.7f) { val q = place(fx); if (q >= 0) { if (picked >= 0) { load(game.pile(picked), q); picked = -1 } else if (game.deck[q].isNotEmpty()) { held = game.deck[q].last() } } }
            }
            if (held >= 0 && p.down) { if (abs(p.x - p.downX) + abs(p.y - p.downY) > 26f) moved = true; if (moved) { val e = minOf(1f, dt * 26f); bx[held] += (fx - bx[held]) * e; by[held] += (fy - 0.5f - by[held]) * e; picked = -1 } }
            if (held >= 0 && !p.down) {
                val b = held; held = -1
                if (aboard(b)) { if (moved && fy > deckY + 1.4f || !moved) back(game.deck.indexOfFirst { b in it }) }
                else if (moved) { val q = if (fy < deckY + 1.3f) place(bx[b]) else -1; if (q >= 0) load(game.pile(b), q) else api.sfx.tick() }
            }
        } else held = -1
        if (hintPile != -1 && t - hintAt > 5f) hintPile = -1

        // ---- the picture ----
        for (i in 0..2) s.draw(art.wave, Matrix4(base).translate(((t * (0.25f + i * 0.12f) + i * 3.3f) % 2f) - 1f, -(deckY + 1.02f + i * 0.1f) + 0.04f * sin(t * 1.5f + i * 2f), -0.5f + i * 0.75f), if (i == 0) SEA[0] else SEA[i], alpha = 0.82f, glow = 0.05f, shadow = false)
        s.draw(art.ship, ship, Pal.WHITE)
        s.draw(art.quay, Matrix4(base).translate(0f, 0f, 1.7f), Pal.WHITE)
        // the crane goes with the box that moves
        val busy = if (held >= 0 && moved) held else if (bad >= 0) bad else (0 until n).firstOrNull { val (x, y) = home(it); abs(bx[it] - x) + abs(by[it] - y) > 0.25f } ?: if (picked >= 0) picked else -1
        crane += ((if (busy >= 0) bx[busy] else 0f) - crane) * minOf(1f, dt * 9f)
        s.draw(art.rail, base, Pal.WHITE)
        s.draw(art.trolley, Matrix4(base).translate(crane, -0.35f, 0f), Pal.WHITE)
        val low = if (busy >= 0) by[busy] - HB / 2f else 1.2f + 0.05f * sin(t * 2f)
        if (sail < 0.5f) { s.draw(art.rope, Matrix4(base).translate(crane, -0.5f, 0f).scale(1f, maxOf(0.1f, low - 0.5f), 1f), Pal.WHITE); s.draw(art.hook, Matrix4(base).translate(crane, -low, 0f), Pal.WHITE) }
        val hx = if (hintPile >= 0) game.quay[hintPile].lastOrNull() ?: -1 else if (hintPile <= -2) -2 - hintPile else -1
        if (hintPile >= 0 && hintPlace >= 0) s.draw(art.mark, Matrix4(ship).translate(placeX(hintPlace), -(deckY - game.deck[hintPlace].size * HB) + 0.02f, 0f), Pal.GOLD, glow = 0.5f + 0.3f * sin(t * 8f), shadow = false)
        val marks = ArrayList<Triple<Vector3, Int, Float>>()
        for (b in 0 until n) {
            val on = aboard(b) || (b == bad)
            val (x, y) = if (b == bad) { if (badT > 0.35f) placeX(badPlace) to deckY - (game.deck[badPlace].size + 0.5f) * HB else home(b) } else home(b)
            if (b != held || !moved) {
                // up first, then over, then down
                val e = minOf(1f, dt * 9f)
                val far = abs(x - bx[b]) > 0.12f
                bx[b] += (x - bx[b]) * (if (far && by[b] > 1.9f && abs(y - by[b]) > 0.9f) e * 0.25f else e)
                by[b] += ((if (far && abs(x - bx[b]) > 0.5f) 1.6f else y - (if (b == picked) 0.28f + 0.05f * sin(t * 6f) else 0f)) - by[b]) * e
            }
            // the quay is nearer than the ship
            bz[b] += ((if (by[b] > deckY + 1.2f) 1.7f else 0f) - bz[b]) * minOf(1f, dt * 8f)
            val landed = on && b != bad && (b != held || !moved) && abs(bx[b] - x) < 0.3f && abs(by[b] - y) < 0.3f
            val m = Matrix4(if (landed || (b == bad && badT > 0.35f)) ship else base).translate(bx[b], -by[b], if (landed) 0f else bz[b])
            s.draw(art.box, m, Pal.hex(TINT[puzzle.tons[b] - 1]), glow = if (b == hx) 0.3f + 0.25f * sin(t * 8f) else if (b == picked) 0.15f else 0f)
            marks.add(Triple(Vector3(-0.0f, 0f, 0.4f).mul(m), puzzle.tons[b], 1f))
        }
        s.flush()
        for ((v, k, _) in marks) { val q = s.project(v.x, -v.y, v.z); ui.text("$k", q.x, q.y, u * 0.46f, Pal.hex("#1c1410"), Al.C, Fonts.BOLD, 0.45f); ui.text("$k", q.x - 1.5f, q.y - 2f, u * 0.46f, Pal.WHITE, Al.C, Fonts.BOLD) }
        bits.draw(ui, dt)
        if (wonAt in 0f..t && (t * 8f).toInt() != ((t - dt) * 8f).toInt()) { val q = s.project(Ui.DW / 2f + sail * u + sin(t * 31f) * half * u, deckY * u * 0.7f, 0f); bits.burst(q.x, q.y, Pal.GOLD, 7, u * 3f, u * 0.09f) }

        // ---- the level: how far the ship leans and how far it may ----
        val ly = top + 26f
        ui.rrect(140f, ly - 13f, 440f, 26f, 13f, Pal.hex("#0f3a52"), 0.75f)
        ui.rrect(352f, ly - 13f, 16f, 26f, 6f, Pal.hex("#39d07a"))
        val lv = ((if (bad >= 0) lean / 7.5f else game.pull / cfg.lean.toFloat())).coerceIn(-1.05f, 1.05f)
        ui.circle(360f + lv * 205f, ly, 17f, Pal.WHITE); ui.circle(360f + lv * 205f, ly, 13f, if (game.pull == 0 && bad < 0) Pal.hex("#39d07a") else if (abs(lv) > 0.75f) Pal.hex("#ff5a46") else Pal.hex("#ffb52e"))
        ui.text("${cfg.lean}", 622f, ly + 1f, 22f, Pal.hex("#0f3a52"), Al.C, Fonts.BOLD); ui.text("${cfg.lean}", 98f, ly + 1f, 22f, Pal.hex("#0f3a52"), Al.C, Fonts.BOLD)

        val byy = ui.h - barH
        ui.rect(-ui.ox, byy, ui.w, barH, Pal.PANEL)
        ui.rect(-ui.ox, byy, ui.w, 2f, Pal.LINE)
        if (ui.button(24f, byy + 14f, 210f, 80f, "من جديد", false, !over, icon = "restart")) restart()
        val pull = game.pull
        ui.text(if (pull == 0) "السفينة متوازنة" else "الميل: ${abs(pull)} إلى " + (if (pull > 0) "اليمين" else "اليسار"), 696f, byy + 36f, 26f, Pal.INK, Al.R, Fonts.MED)
        ui.text("الأبعد عن الصاري أثقل أثرًا", 696f, byy + 74f, 23f, Pal.MUTED, Al.R, Fonts.MED)
    }

    private val art = Art()
    override fun dispose() = art.dispose()
    private inner class Art {
        private val all = ArrayList<Mesh>()
        private fun Geo.keep(): Mesh = mesh().also { all.add(it) }
        fun dispose() { for (x in all) x.dispose() }
        private val steel = Pal.hex("#f2b431")

        /** A steel box with ribs and a plate for its number; its middle is at the origin. */
        val box = Geo().run {
            val a = 1f - 0.05f; val h = HB - 0.03f
            paint(Color.WHITE, 1f).surface(0.45f, 0.1f).put(0f, 0f, -0.36f).box(0f, 0f, 0f, a, h, 0.72f, 0.03f, 0.02f, 1).home()
            paint(Color.WHITE, 0.72f).surface(0.45f, 0.1f); for (i in 0..8) { val x = -a / 2 + a * (i + 0.5f) / 9f; if (i in 3..5) continue; box(x, 0f, 0.355f, 0.05f, h * 0.84f, 0.03f, 0f, 0.008f, 1) }
            paint(Color.WHITE, 0.85f).surface(0.5f); for (y in intArrayOf(-1, 1)) box(0f, y * (h / 2 - 0.035f), 0.355f, a, 0.07f, 0.035f, 0f, 0.01f, 1)
            paint(Pal.hex("#2a2f38")).surface(0.3f).put(0f, 0f, 0.36f).slab(Geo.poly(20, 0.26f), 0f, 0.02f, 0.006f, 1).home()
            keep()
        }
        val ship = Geo().run {
            val l = half; val d = deckY
            // the hull: wide above, drawn in below, pointed at the bow
            fun hull(y0: Float, y1: Float, z: Float, c: String) { paint(Pal.hex(c)).surface(0.55f); val k = 0.28f
                put(0f, 0f, -z).slab(floatArrayOf(-l - 0.45f + (y0 - d) * k, -y0, -l - 0.45f + (y1 - d) * k, -y1, l + 0.95f - (y1 - d) * 0.62f, -y1, l + 0.95f - (y0 - d) * 0.62f, -y0), 0f, 2 * z, 0.05f, 2).home() }
            hull(d + 0.02f, d + 0.5f, 0.66f, "#f5f1e6"); hull(d + 0.5f, d + 0.62f, 0.67f, "#e8b43a"); hull(d + 0.62f, d + 1.35f, 0.62f, "#b5322e")
            paint(Pal.hex("#c99a62")).surface(0.3f, 0f, 1f).box(0.1f, -d, -0.64f, 2 * l + 1.1f, 0.06f, 1.28f, 0f, 0.01f, 1)
            // the mast with its flag, and round windows
            put(Matrix4().translate(0f, -d, 0f).rotate(Vector3.X, -90f)).paint(Pal.hex("#8a5a32")).surface(0.4f, 0f, 1f).lathe(floatArrayOf(0.1f, 0f, 0.07f, cfg.high * HB + 0.65f, 0f, cfg.high * HB + 0.68f), 14).home()
            paint(Pal.hex("#39d07a")).surface(0.5f).box(-0.26f, -d + cfg.high * HB + 0.5f, -0.01f, 0.44f, 0.26f, 0.03f, 0f, 0f, 0)
            for (s in 0 until game.places) { val x = placeX(s); put(x, -d - 0.27f, 0.66f).paint(Pal.hex("#e0b04a")).surface(0.85f, 0.7f).lathe(floatArrayOf(0.13f, 0f, 0.12f, 0.03f, 0.09f, 0.03f), 20); paint(Pal.hex("#2d5f86")).surface(0.95f).lathe(floatArrayOf(0.095f, 0.01f, 0f, 0.015f), 20).home()
                paint(Pal.hex("#f2d79a")).surface(0.3f).box(x, -d + 0.035f, -0.4f, 0.98f, 0.012f, 0.8f, 0f, 0f, 0) }
            keep()
        }
        val wave = Geo().run {
            val m = 80; val l = -half - 9f; val w = 2 * half + 18f
            paint(Color.WHITE, 1f).surface(0.9f)
            for (i in 0 until m) { val x0 = l + w * i / m; val x1 = l + w * (i + 1) / m; fun y(x: Float) = 0.07f * sin(x * 3.1416f)
                face(vert(x0, -3.2f, 0f, 0f, 0.3f, 1f), vert(x1, -3.2f, 0f, 0f, 0.3f, 1f), vert(x1, y(x1), 0f, 0f, 0.5f, 1f), vert(x0, y(x0), 0f, 0f, 0.5f, 1f)) }
            keep()
        }
        val quay = Geo().run {
            val w = half + 6f
            paint(Pal.hex("#b9ad98")).surface(0.15f).box(0f, -quayY - 2.4f, -1f, 2 * w, 4.8f, 2.4f, 0f, 0.05f, 2)
            paint(Pal.hex("#d8cdb6")).surface(0.2f).box(0f, -quayY - 0.05f, -1.02f, 2 * w, 0.1f, 2.5f, 0f, 0.03f, 2)
            paint(Pal.hex("#3a3f48")).surface(0.3f); for (i in 0..8) put(-w + 1f + i * (2 * w - 2f) / 8f, -quayY - 0.55f, 1.4f).lathe(floatArrayOf(0.22f, 0f, 0.22f, 0.08f, 0.12f, 0.1f, 0.12f, 0.02f), 18).home()
            paint(Pal.hex("#f0c44a")).surface(0.2f); for (p in 0 until cfg.piles) box(pileX(p), -quayY + 0.008f, -0.45f, 1.1f, 0.012f, 0.9f, 0f, 0f, 0)
            keep()
        }
        val rail = Geo().run {
            val w = half + 1.3f
            paint(steel).surface(0.55f, 0.2f).box(0f, -0.1f, -0.24f, 2 * w + 8f, 0.2f, 0.14f, 0f, 0.02f, 1).box(0f, -0.1f, 0.1f, 2 * w + 8f, 0.2f, 0.14f, 0f, 0.02f, 1)
            paint(Pal.hex("#c98a1c")).surface(0.5f); for (i in -14..14) { put(Matrix4().translate(i * 0.55f, -0.1f, 0.245f).rotate(Vector3.Z, if (i % 2 == 0) 32f else -32f)).box(0f, 0f, 0f, 0.56f, 0.04f, 0.02f, 0f, 0f, 0).home() }
            keep()
        }
        val trolley = Geo().run { paint(Pal.hex("#d9483a")).surface(0.6f, 0.2f).box(0f, 0.03f, -0.3f, 0.62f, 0.24f, 0.62f, 0.05f, 0.03f, 2); paint(Pal.hex("#2a2f38")).surface(0.5f); for (x in intArrayOf(-1, 1)) put(x * 0.2f, 0.17f, 0.24f).lathe(floatArrayOf(0.08f, 0f, 0.08f, 0.08f, 0f, 0.08f), 16).home(); keep() }
        /** A cable of length one that hangs down from the origin. */
        val rope = Geo().run { paint(Pal.hex("#2a2f38")).surface(0.3f); for (x in floatArrayOf(-0.16f, 0.16f)) box(x, -0.5f, -0.015f, 0.035f, 1f, 0.03f, 0f, 0f, 0); keep() }
        val hook = Geo().run { paint(steel).surface(0.55f, 0.2f).box(0f, 0.05f, -0.2f, 0.84f, 0.1f, 0.4f, 0.03f, 0.02f, 1); keep() }
        val mark = Geo().run { paint(Color.WHITE, 1f).surface(0.3f).box(0f, 0.03f, -0.42f, 1f, 0.06f, 0.84f, 0f, 0.01f, 1); keep() }
    }

    companion object {
        /** How high a box is. */
        private const val HB = 0.72f
        private val SEA = listOf("#2b8db8", "#3aa3cc", "#2379a2").map { Pal.hex(it) }
        private val TINT = listOf("#7fc96a", "#3fb5a0", "#3d8fe0", "#6a6ae0", "#a45ad8", "#e05aa0", "#e8503c", "#e07a28", "#8a5a3a")
    }
}
