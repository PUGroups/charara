package com.pugroups.charara

import com.pugroups.charara.logic.Trail
import com.pugroups.charara.logic.Kept
import com.pugroups.charara.logic.Keep
import com.pugroups.charara.logic.J
import com.badlogic.gdx.graphics.Color
import com.pugroups.charara.logic.Rng
import com.pugroups.charara.logic.TileCfg
import com.pugroups.charara.logic.TileGen
import com.pugroups.charara.logic.TrayGame
import kotlin.math.cos
import kotlin.math.sin

/**
 * A pile of picture tiles. One that nothing lies on can be taken; it goes into the tray beside those with its picture, and three alike
 * shatter. A full tray loses the level. One step can be taken back; a shuffle and one more place are bought.
 */
class TilesView(private val api: GameApi, private val cfg: TileCfg) : GameView() {
    private val puzzle = TileGen.make(cfg)
    private var game = TrayGame(puzzle.tray)
    private var t = 0f
    private var hints = 0
    private var hint = -1
    private var hintAt = -10f
    private var over = false
    private var finishAt = -1f
    private var undos = 1
    private var shuffles = 0
    private var shuffledAt = -10f
    private val rng = Rng(cfg.seed + 1)
    private val shelf = ArrayList<Int>()
    private val shelfX = HashMap<Int, Float>()
    private val takenAt = HashMap<Int, Float>()
    private val backAt = HashMap<Int, Pair<Float, Float>>()
    private val shookAt = HashMap<Int, Float>()
    private val past = ArrayList<Int>()
    private val bursts = ArrayList<Pair<Float, List<Int>>>()
    private val bits = Bits()
    private var startAt = 0f
    /** Which picture each kind has. */
    private val pictures = Rng(cfg.seed + 2).shuffle(PICTURES.indices.toMutableList())

    private val trail = Trail()

    init {
        api.title(api.level.name)
        api.enableHint(true)
    }

    private fun restart() {
        game = TrayGame(puzzle.tray)
        shelf.clear(); shelfX.clear(); takenAt.clear(); shookAt.clear(); backAt.clear(); past.clear(); bursts.clear(); bits.clear()
        over = false; finishAt = -1f; hint = -1; trail.clear(); undos = 1; shuffles = 0; startAt = t
        api.sfx.swap()
    }

    private fun take(i: Int) {
        if (over) return
        val gone = game.take(i)
        if (gone == null) { shookAt[i] = t; api.sfx.jam(); return }
        val last = shelf.indexOfLast { game.kinds[it] == game.kinds[i] }
        shelf.add(if (last < 0) shelf.size else last + 1, i)
        trail.add(game.keep())
        takenAt[i] = t
        backAt.remove(i)
        if (hint == i) hint = -1
        api.sfx.swap()
        if (gone.isEmpty()) past.add(i) else { past.clear(); bursts.add(t + FLY + 0.08f to gone) }
        if (game.won) { over = true; finishAt = t + FLY + 0.9f }
        else if (game.lost) { over = true; finishAt = t + FLY + 0.6f }
    }

    private fun undo() {
        val i = past.removeAt(past.lastIndex)
        if (!game.putBack(i)) return
        shelf.remove(i as Any)
        backAt[i] = t to (shelfX.remove(i) ?: 360f)
        undos--
        trail.cut(game.n - game.left)
        trail.add(game.keep())
        api.sfx.swap()
    }

    /** Places that can still be bought. */
    private val closed get() = if (api.placePrice <= 0) 0 else TileCfg.MORE - (game.room - TileCfg.ROOM)

    private fun shuffle(): Boolean {
        if (!game.shuffle(rng)) { api.toast("لا يمكن الخلط الآن."); return false }
        shuffles++; shuffledAt = t; hint = -1
        trail.add(game.keep())
        api.sfx.swap()
        return true
    }

    override fun keep(lost: Boolean): Kept {
        val k = from(trail, lost, hints, game::good)
        return if (k.isEmpty()) k else k + mapOf("sh" to shuffles, "u" to if (lost) 1 else undos)
    }
    override fun resume(j: J) {
        game.resume(j)
        shelf.addAll(game.tray)
        for (i in shelf) takenAt[i] = -10f
        hints = j["hn"].int; shuffles = j["sh"].int; undos = j["u"].int.coerceIn(0, 1)
        trail.add(game.keep())
    }

    override fun hint(): Boolean {
        if (over) return false
        val way = game.solve() ?: run { api.toast("لا مخرج من هنا. تراجع أو اخلط البلاطات."); return false }
        hint = way[0]; hintAt = t; hints++
        api.sfx.chime()
        return true
    }

    override fun demo(stage: Int) {
        startAt = t - 10f
        // stage 2: fills the tray
        if (stage == 2) while (!over) take((0 until game.n).filter { game.free(it) }.minByOrNull { i -> game.tray.count { game.kinds[it] == game.kinds[i] } } ?: return)
        else if (stage == 0) hint() else for (i in puzzle.tray.solution.take(puzzle.tray.solution.size / 2)) take(i)
    }

    override fun draw(ui: Ui, dt: Float, top: Float) {
        t += dt
        if (finishAt in 0f..t) {
            finishAt = -1f
            if (game.won) { val help = hints + shuffles + game.room - TileCfg.ROOM; api.win(if (help == 0) 3 else if (help <= 2) 2 else 1, "اختفت كل البلاطات.") }
            else api.ranOut(game.rescue(closed), "مكان", "مكانان", "امتلأ الشريط بالبلاطات.") { game.room++; over = false }
        }
        api.pill("الباقي " + game.left)

        val barH = 124f
        val areaTop = top + 8f
        val areaEnd = ui.h - barH
        // tan ground with a faint pattern of squares on their corners
        ui.rect(-ui.ox, areaTop, ui.w, areaEnd - areaTop, Pal.hex("#d9b866"))
        val q = 60f
        val light = Pal.hex("#e2c578")
        var row = 0
        while (areaTop + (2 * row + 1) * q <= areaEnd + q) {
            var x = -ui.ox
            val y = areaTop + (2 * row + 1) * q
            while (x < ui.w - ui.ox + q) {
                val up = maxOf(areaTop, y - q); val low = minOf(areaEnd, y + q)
                if (low > y) ui.quad(x, up, x + q, y, x, low, x - q, y, light, light, light, light, 0.55f)
                x += 2 * q
            }
            row++
        }

        // the tray
        val room = game.room + closed
        val slot = 676f / room
        val small = minOf(84f, slot * 0.9f)
        val trayX = (Ui.DW - room * slot) / 2f
        val trayY = areaTop + 16f
        ui.rrect(trayX - 14f, trayY - 4f, room * slot + 28f, 118f, 20f, Pal.BLACK, 0.18f)
        ui.rrect(trayX - 14f, trayY - 8f, room * slot + 28f, 116f, 20f, Pal.hex("#b9b2a4"))
        ui.rrect(trayX - 8f, trayY - 2f, room * slot + 16f, 104f, 15f, Pal.hex("#4a3d26"))
        val slotY = trayY + 48f
        fun slotX(k: Int) = trayX + slot * (k + 0.5f)
        for (k in 0 until room) if (k < game.room) ui.rrect(trayX + k * slot + 3f, trayY + 6f, slot - 6f, 88f, 13f, Pal.hex("#3a2f1c")) else {
            closedPlace(ui, slotX(k), slotY + 2f, slot - 6f, 88f, 13f, api.placePrice, Pal.hex("#8a7446"))
            if (!over && ui.tapped(slotX(k) - slot / 2f, trayY, slot, 100f)) api.offerPlace("مكان") { game.room++ }
        }

        val boardTop = trayY + 132f
        val boardH = areaEnd - 20f - boardTop
        val left = puzzle.tiles.minOf { it.x }; val right = puzzle.tiles.maxOf { it.x } + 2
        val head = puzzle.tiles.minOf { it.y }; val foot = puzzle.tiles.maxOf { it.y } + 2
        val hs = minOf(690f / (right - left), boardH / (foot - head + 0.2f), 62f)
        val size = hs * 2f
        val x0 = Ui.DW / 2f - (left + right) / 2f * hs
        val y0 = boardTop + boardH / 2f - (head + foot) / 2f * hs
        fun tx(i: Int) = x0 + (puzzle.tiles[i].x + 1) * hs
        fun ty(i: Int) = y0 + (puzzle.tiles[i].y + 1) * hs - puzzle.tiles[i].layer * hs * 0.05f

        val p = ui.ptr
        if (ui.enabled && !over && p.tap && t - startAt > 0.4f) {
            val hit = puzzle.tiles.indices.lastOrNull { !game.taken[it] && kotlin.math.abs(p.tapX - tx(it)) < hs && kotlin.math.abs(p.tapY - ty(it)) < hs }
            if (hit != null) take(hit)
        }
        if (t - hintAt > 5f) hint = -1

        val mixing = ((t - shuffledAt) / 0.5f).coerceIn(0f, 1f)
        for (i in puzzle.tiles.indices) if (!game.taken[i]) {
            var x = tx(i); var y = ty(i)
            val come = ease((t - startAt - puzzle.tiles[i].layer * 0.12f - puzzle.tiles[i].y * 0.012f) / 0.35f)
            if (come <= 0f) continue
            y -= (1f - come) * 260f
            var s = size
            shookAt[i]?.let { val a = t - it; if (a < 0.35f) x += sin(a * 50f) * (1f - a / 0.35f) * hs * 0.09f }
            backAt[i]?.let { (at, from) -> val u = ease((t - at) / 0.35f); x = from + (x - from) * u; y = slotY + (y - slotY) * u }
            if (mixing < 1f) { val a = sin(mixing * 3.1416f); x += (Ui.DW / 2f - x) * a * 0.7f; y += (boardTop + boardH / 2f - y) * a * 0.7f }
            val glow = if (i == hint) 0.5f + 0.5f * sin((t - hintAt) * 9f) else 0f
            s *= 1f + 0.05f * glow
            tile(ui, i, x, y, s, come, glow, !game.free(i))
        }

        for ((k, i) in shelf.withIndex()) {
            val to = slotX(k)
            val x = shelfX[i]?.let { it + (to - it) * minOf(1f, dt * 14f) } ?: to
            shelfX[i] = x
            val since = t - (takenAt[i] ?: 0f)
            if (since >= FLY) tile(ui, i, x, slotY, small * (1f + 0.12f * maxOf(0f, 1f - (since - FLY) / 0.15f)), 1f, 0f, false)
        }
        // a taken tile first grows where it lies, then flies to its place
        for (i in shelf) {
            val u = (t - (takenAt[i] ?: 0f)) / FLY
            if (u >= 1f) continue
            val grow = ease(u / 0.35f); val go = ease((u - 0.3f) / 0.7f)
            val x = tx(i) + (shelfX[i]!! - tx(i)) * go
            val y = ty(i) + (slotY - ty(i)) * go
            val big = size * (1f + 0.32f * grow)
            tile(ui, i, x, y, big + (small - big) * go, 1f, 0f, false, 0.12f * grow * (1f - go))
        }
        val due = bursts.filter { it.first <= t }
        for ((_, three) in due) {
            for (i in three) shelfX[i]?.let {
                bits.burst(it, slotY, Pal.hex("#f4f4f2"), 34, 420f, 9f, 60f)
                bits.burst(it, slotY, Pal.GOLD, 6, 300f, 5f)
            }
            shelf.removeAll(three)
            api.sfx.chime()
            if (game.won && shelf.isEmpty()) api.sfx.win()
        }
        bursts.removeAll(due)
        bits.draw(ui, dt)

        ui.rect(-ui.ox, areaEnd, ui.w, barH, Pal.PANEL)
        ui.rect(-ui.ox, areaEnd, ui.w, 2f, Pal.LINE)
        if (ui.button(24f, areaEnd + 20f, 190f, 84f, "من جديد", false, !over, icon = "restart")) restart()
        if (ui.button(222f, areaEnd + 20f, 196f, 84f, "تراجع ($undos)", false, !over && undos > 0 && past.isNotEmpty(), icon = "undo")) undo()
        if (ui.button(430f, areaEnd + 20f, 266f, 84f, "خلط", false, !over && mixing >= 1f, icon = "shuffle", price = api.placePrice)) {
            if (api.placePrice > 0) api.payFor(api.placePrice, "الخلط") { shuffle() } else shuffle()
        }
    }

    private fun tile(ui: Ui, i: Int, x: Float, y: Float, s: Float, a: Float, glow: Float, under: Boolean, lift: Float = 0f) {
        val r = s * 0.2f
        val h = s * 0.97f
        val l = x - h / 2f; val u = y - h / 2f
        ui.rrect(l - 1f, u + s * (0.12f + lift), h + 2f, h, r, Pal.BLACK, 0.2f * a)
        if (glow > 0f) ui.rrect(l - 7f, u - 7f, h + 14f, h + 16f, r + 6f, Pal.hex("#ff9d2e"), glow)
        ui.rrect(l, u + s * 0.04f, h, h, r, Pal.hex("#a9adb3"), a)
        ui.rrect(l, u, h, h * 0.97f, r, Pal.hex("#dfe2e6"), a)
        ui.rrect(l + s * 0.03f, u + s * 0.02f, h - s * 0.06f, h * 0.89f, r * 0.9f, Pal.hex("#fbfbfa"), a)
        picture(ui, pictures[game.kinds[i] % pictures.size], x, y - s * 0.03f, s * 0.74f, a)
        // what lies under another tile is a shade darker
        if (under) ui.rrect(l, u, h, h, r, Pal.hex("#3a2c12"), 0.13f * a)
    }

    private fun picture(ui: Ui, k: Int, x: Float, y: Float, s: Float, a: Float) {
        val name = PICTURES[k]
        when (name) {
            "rose" -> flower(ui, x, y, s, Pal.hex("#e2304e"), Pal.hex("#ffd34d"), 5, a)
            "marigold" -> flower(ui, x, y, s, Pal.hex("#ffae1f"), Pal.hex("#c9660f"), 8, a)
            "violet" -> flower(ui, x, y, s, Pal.hex("#7f6bea"), Pal.hex("#fff0a8"), 6, a)
            "cherries" -> {
                val stem = Pal.hex("#4b8b2c")
                ui.line(x - s * 0.2f, y + s * 0.1f, x + s * 0.12f, y - s * 0.4f, s * 0.05f, stem, a)
                ui.line(x + s * 0.24f, y + s * 0.14f, x + s * 0.12f, y - s * 0.4f, s * 0.05f, stem, a)
                ui.ellipse(x + s * 0.27f, y - s * 0.36f, s * 0.19f, s * 0.09f, Pal.hex("#5fb236"), a)
                for ((dx, dy) in listOf(-0.21f to 0.17f, 0.24f to 0.23f)) {
                    ui.circle(x + dx * s, y + dy * s, s * 0.225f, Pal.hex("#8f1024"), a)
                    ui.circle(x + dx * s, y + dy * s, s * 0.2f, Pal.hex("#d8213c"), a)
                    ui.circle(x + (dx - 0.07f) * s, y + (dy - 0.08f) * s, s * 0.05f, Pal.WHITE, 0.8f * a)
                }
            }
            else -> ui.sprite(name, x, y, s, s, 0f, Pal.WHITE, a)
        }
    }

    private fun flower(ui: Ui, x: Float, y: Float, s: Float, c: Color, heart: Color, n: Int, a: Float) {
        val dark = mix(c, Pal.BLACK, 0.35f); val pale = mix(c, Pal.WHITE, 0.25f)
        val pr = s * (if (n > 6) 0.145f else 0.185f)
        for (pass in 0..2) for (k in 0 until n) {
            val g = k * 6.2832f / n - 1.57f
            val far = s * (if (pass == 2) 0.33f else 0.29f)
            ui.circle(x + cos(g) * far, y + sin(g) * far, if (pass == 0) pr + s * 0.025f else if (pass == 1) pr else pr * 0.5f, if (pass == 0) dark else if (pass == 1) c else pale, a)
        }
        ui.circle(x, y, s * 0.2f, c, a)
        ui.circle(x, y, s * 0.13f, mix(heart, Pal.BLACK, 0.3f), a)
        ui.circle(x, y, s * 0.11f, heart, a)
    }

    companion object {
        private const val FLY = 0.5f
        private val PICTURES = listOf("rose", "marigold", "violet", "cherries", "item_wateringcan", "gem4", "gem2", "item_pot", "item_basket",
            "item_teapot", "item_lantern", "item_key", "item_book", "item_globe", "item_cup", "item_crescent", "item_candle")
    }
}
