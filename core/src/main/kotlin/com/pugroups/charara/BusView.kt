package com.pugroups.charara

import com.pugroups.charara.logic.Trail
import com.pugroups.charara.logic.Kept
import com.pugroups.charara.logic.Keep
import com.pugroups.charara.logic.J
import com.badlogic.gdx.graphics.Color
import com.pugroups.charara.logic.Bus
import com.pugroups.charara.logic.BusCfg
import com.pugroups.charara.logic.BusGame
import com.pugroups.charara.logic.BusGen
import kotlin.math.sin

/**
 * The bus stop: passengers (little capsules) wait in a queue, buses stand on a lot. Tapping a bus whose way is clear drives it
 * to a waiting place, where passengers of its color get on; a full bus leaves. The level is lost when every place is taken by
 * buses the first passenger does not want.
 */
class BusView(private val api: GameApi, private val cfg: BusCfg) : GameView() {
    private val puzzle = BusGen.make(cfg)
    private var game = BusGame(puzzle)
    private var t = 0f
    private var finishAt = -1f
    private var over = false
    private var lost = false
    private var hints = 0
    private var hintId = -1
    private var hintAt = -10f
    private var bumpId = -1
    private var bumpAt = -10f
    private var boardWait = 0f

    /** A bus on its way: from the lot to a place (arriving), or from a place out of the screen (leaving). */
    private class Drive(val bus: Bus, val slot: Int, var t: Float = 0f)
    private class Hop(val color: Int, val slot: Int, val seat: Int, val seats: Int, var t: Float = 0f)
    private val arriving = ArrayList<Drive>()
    private val leaving = ArrayList<Drive>()
    private val hops = ArrayList<Hop>()
    /** How far the queue still has to step forward (1 = one passenger). */
    private var shuffle = 0f

    // where things are, set while drawing
    private var cs = 0f
    private var lotX = 0f
    private var lotY = 0f
    private var slotY = 0f

    private val trail = Trail()

    init {
        api.title(api.level.name)
        api.enableHint(true)
    }

    private fun restart() {
        game = BusGame(puzzle)
        arriving.clear(); leaving.clear(); hops.clear()
        over = false; lost = false; finishAt = -1f; hintId = -1; shuffle = 0f; trail.clear()
        api.sfx.swap()
    }

    private fun tapBus(id: Int) {
        if (over || id < 0 || !game.isOnLot(id)) return
        val slot = game.tap(id)
        if (slot < 0) {
            bumpId = id; bumpAt = t
            api.sfx.jam()
            if (game.used == game.slots.size) api.toast("كل أماكن الانتظار مشغولة.")
            return
        }
        arriving.add(Drive(puzzle.buses[id], slot))
        trail.add(game.keep())
        hintId = -1
        api.sfx.swap()
    }

    override fun keep(lost: Boolean): Kept = from(trail, lost, hints, game::good)
    override fun resume(j: J) {
        game.resume(j)
        hints = j["hn"].int
        trail.add(game.keep())
    }

    override fun hint(): Boolean {
        if (over) return false
        val id = game.hint()
        if (id < 0) { api.toast("لا مخرج من هنا بهذه الأماكن. افتح مكانًا أو ابدأ من جديد."); return false }
        hintId = id; hintAt = t; hints++
        api.sfx.chime()
        return true
    }

    override fun demo(stage: Int) {
        if (stage == 2) for (b in puzzle.buses) { if (game.used < game.slots.size && b.color != game.waiting(1)[0] && game.isOnLot(b.id) && game.clear(b.id)) tapBus(b.id) }
        else if (stage == 0) hint()
        else for (i in 0 until 3) {
            val id = puzzle.solution.firstOrNull { game.isOnLot(it) && game.clear(it) } ?: return
            tapBus(id)
        }
    }

    private fun step(dt: Float) {
        for (d in arriving) d.t += dt / DRIVE
        arriving.removeAll { it.t >= 1f }
        for (d in leaving) d.t += dt / LEAVE
        leaving.removeAll { it.t >= 1f }
        for (h in hops) h.t += dt / HOP
        hops.removeAll { it.t >= 1f }
        shuffle = maxOf(0f, shuffle - dt / BOARD)
        boardWait -= dt
        // one passenger at a time, and only into buses that have arrived
        if (!over && boardWait <= 0f && arriving.isEmpty()) {
            val b = game.board()
            if (b != null) {
                boardWait = BOARD
                shuffle = 1f
                hops.add(Hop(b.bus.color, b.slot, b.seat, b.bus.seats))
                if (b.departed) trail.add(game.keep())
                if (b.departed) { leaving.add(Drive(b.bus, b.slot, -0.5f)); api.sfx.chime() } else api.sfx.swap()
            } else if (game.won) {
                over = true; finishAt = t + 1.1f; api.sfx.win()
            } else if (game.lost) {
                over = true; lost = true; finishAt = t + 1.2f; api.sfx.jam()
            }
        }
    }

    override fun draw(ui: Ui, dt: Float, top: Float) {
        t += dt
        step(dt)
        if (finishAt in 0f..t) {
            finishAt = -1f
            if (lost) api.ranOut(game.rescue(closed), "مكان", "مكانان", "امتلأت أماكن الانتظار بحافلات لا يريدها أول الركّاب.") { game.addSlot(); over = false; lost = false }
            else {
                val help = hints + game.slots.size - cfg.slots
                val stars = if (help == 0) 3 else if (help == 1) 2 else 1
                api.win(stars, "ركب كل المسافرين" + if (help == 0) " دون مساعدة." else ".")
            }
        }
        api.pill("الركّاب " + game.left)

        val queueY = top + 100f
        slotY = top + 196f
        val barH = 108f
        val areaTop = slotY + SLOT_H + 28f
        val areaH = ui.h - barH - 20f - areaTop
        cs = minOf(660f / cfg.w, areaH / cfg.h)
        lotX = (Ui.DW - cs * cfg.w) / 2f
        lotY = areaTop + (areaH - cs * cfg.h) / 2f

        if (ui.ptr.tap && !over && ui.enabled) tapBus(busAt(ui.ptr.tapX, ui.ptr.tapY))
        if (hintId >= 0 && (t - hintAt > 4f || !game.isOnLot(hintId))) hintId = -1

        drawQueue(ui, top, queueY)
        drawSlots(ui)
        drawLot(ui)
        for (d in arriving) drawArriving(ui, d)
        for (d in leaving) {
            // it waits in its place for the last passenger, then drives off
            val u = maxOf(0f, d.t)
            val boarding = if (d.t < 0f) hops.count { it.slot == d.slot } else 0
            bus(ui, slotX(d.slot) + 14f, slotY - u * u * 360f + 6f, slotW() - 28f, SLOT_H - 12f, 0, d.bus.color, d.bus.seats, d.bus.seats - boarding, 1f - u)
        }
        for (h in hops) drawHop(ui, h, queueY)

        val by = ui.h - barH
        ui.rect(-ui.ox, by, ui.w, barH, Pal.PANEL)
        ui.rect(-ui.ox, by, ui.w, 2f, Pal.LINE)
        if (ui.button(24f, by + 14f, 210f, 80f, "من جديد", false, !over, icon = "restart")) restart()
        ui.text("المس حافلة طريقها خالٍ", 696f, by + 54f, 26f, Pal.MUTED, Al.R, Fonts.MED)
    }

    // ---------- the queue ----------
    private fun queueX(i: Float) = 660f - i * 40f

    private fun drawQueue(ui: Ui, top: Float, y: Float) {
        ui.rrect(16f, top + 18f, 688f, 152f, 26f, Pal.hex("#d8cbb4"))
        ui.rrect(16f, y + 38f, 688f, 26f, 12f, Pal.hex("#b9a98c"))
        val shown = game.waiting(SHOWN)
        for (i in shown.indices.reversed()) {
            val x = queueX(i + shuffle)
            val bob = if (shuffle > 0f) -sin(shuffle * 3.14f) * 6f else sin(t * 2.4f + i) * 1.5f
            capsule(ui, x, y + bob, 34f, 70f, COLORS[shown[i]])
        }
        if (game.left > SHOWN) ui.text("+" + (game.left - SHOWN), 30f, top + 46f, 24f, Pal.hex("#5a4630"), Al.L, Fonts.BOLD)
    }

    /** A passenger: a capsule of his color, rounded at both ends, lit from the left. (x, y) is the middle. */
    private fun capsule(ui: Ui, x: Float, y: Float, w: Float, h: Float, c: Color, a: Float = 1f) {
        ui.ellipse(x, y + h / 2f, w * 0.55f, w * 0.18f, Pal.BLACK, 0.22f * a)
        ui.rrect(x - w / 2f, y - h / 2f, w, h, w / 2f, mix(c, Pal.BLACK, 0.34f), a)
        ui.rrect(x - w / 2f + 2f, y - h / 2f + 2f, w - 7f, h - 5f, (w - 7f) / 2f, c, a)
        ui.rrect(x - w * 0.28f, y - h * 0.34f, w * 0.17f, h * 0.4f, w * 0.085f, mix(c, Pal.WHITE, 0.6f), a)
    }

    private fun drawHop(ui: Ui, h: Hop, queueY: Float) {
        val u = Ease.inOutCubic(h.t.coerceIn(0f, 1f))
        val tx = slotX(h.slot) + slotW() / 2f
        val ty = slotY + SLOT_H / 2f
        val x = queueX(0f) + (tx - queueX(0f)) * u
        val y = queueY + (ty - queueY) * u - sin(u * 3.14f) * 50f
        val s = 1f - 0.5f * u
        capsule(ui, x, y, 34f * s, 70f * s, COLORS[h.color])
    }

    // ---------- the waiting places ----------
    /** Places that can still be bought. */
    private val closed get() = if (api.placePrice <= 0) 0 else BusCfg.MORE - (game.slots.size - cfg.slots)
    private fun slotW() = 688f / (cfg.slots + (if (api.placePrice > 0) BusCfg.MORE else 0))
    private fun slotX(i: Int) = 16f + i * slotW()

    private fun drawSlots(ui: Ui) {
        for (i in game.slots.size until game.slots.size + closed) {
            closedPlace(ui, slotX(i) + slotW() / 2f, slotY + SLOT_H / 2f, slotW() - 10f, SLOT_H, 18f, api.placePrice, Pal.hex("#6d7585"))
            if (!over && ui.tapped(slotX(i), slotY, slotW(), SLOT_H)) api.offerPlace("مكان") { game.addSlot() }
        }
        for (i in game.slots.indices) {
            val x = slotX(i)
            val w = slotW()
            ui.rrect(x + 5f, slotY, w - 10f, SLOT_H, 18f, Pal.hex("#59606d"))
            ui.rrect(x + 9f, slotY + 4f, w - 18f, SLOT_H - 8f, 15f, Pal.hex("#6d7585"))
            val b = game.slots[i]
            if (b != null && arriving.none { it.slot == i } && leaving.none { it.slot == i }) {
                val boarding = hops.count { it.slot == i }
                bus(ui, x + 14f, slotY + 6f, w - 28f, SLOT_H - 12f, 0, b.color, b.seats, game.taken(b.id) - boarding)
            }
        }
    }

    // ---------- the lot ----------
    private fun rectOf(b: Bus): FloatArray = floatArrayOf(lotX + b.x * cs + 3f, lotY + b.y * cs + 3f, b.w * cs - 6f, b.h * cs - 6f)

    private fun busAt(x: Float, y: Float): Int {
        val cx = ((x - lotX) / cs).toInt()
        val cy = ((y - lotY) / cs).toInt()
        if (x < lotX || y < lotY) return -1
        return puzzle.buses.firstOrNull { game.isOnLot(it.id) && cx >= it.x && cx < it.x + it.w && cy >= it.y && cy < it.y + it.h }?.id ?: -1
    }

    private fun drawLot(ui: Ui) {
        val w = cs * cfg.w
        val h = cs * cfg.h
        ui.rrect(lotX - 14f, lotY - 14f, w + 28f, h + 28f, 24f, Pal.hex("#9aa0a8"))
        ui.rrect(lotX - 6f, lotY - 6f, w + 12f, h + 12f, 18f, Pal.hex("#4b515c"))
        for (i in 0..cfg.w) for (j in 0..cfg.h) ui.circle(lotX + i * cs, lotY + j * cs, 3f, Pal.WHITE, 0.25f)
        for (b in puzzle.buses) {
            if (!game.isOnLot(b.id)) continue
            val r = rectOf(b)
            val k = if (b.id == bumpId && t - bumpAt < 0.4f) sin((t - bumpAt) * 45f) * 6f * (1f - (t - bumpAt) / 0.4f) else 0f
            val dx = if (b.dir % 2 == 1) k else 0f
            val dy = if (b.dir % 2 == 0) k else 0f
            if (b.id == hintId) ui.rrect(r[0] - 9f, r[1] - 9f, r[2] + 18f, r[3] + 18f, 24f, Pal.GOLD, 0.8f + 0.2f * sin(t * 8f))
            bus(ui, r[0] + dx, r[1] + dy, r[2], r[3], b.dir, b.color, b.seats, 0)
        }
    }

    /** First straight ahead off the lot, then into its place. */
    private fun drawArriving(ui: Ui, d: Drive) {
        val b = d.bus
        val r = rectOf(b)
        val outX = when (b.dir) { 1 -> lotX + cs * cfg.w; 3 -> lotX - r[2]; else -> r[0] }
        val outY = when (b.dir) { 0 -> lotY - r[3]; 2 -> lotY + cs * cfg.h; else -> r[1] }
        val u = d.t.coerceIn(0f, 1f)
        if (u < 0.5f) {
            val k = u / 0.5f
            val e = k * k
            bus(ui, r[0] + (outX - r[0]) * e, r[1] + (outY - r[1]) * e, r[2], r[3], b.dir, b.color, b.seats, 0)
        } else {
            val e = Ease.outCubic((u - 0.5f) / 0.5f)
            val tx = slotX(d.slot) + 14f
            val ty = slotY + 6f
            val tw = slotW() - 28f
            val th = SLOT_H - 12f
            bus(ui, outX + (tx - outX) * e, outY + (ty - outY) * e, r[2] + (tw - r[2]) * e, r[3] + (th - r[3]) * e, 0, b.color, b.seats, 0)
        }
    }

    /**
     * A bus seen from above, a little from the front: a darker side under the roof, the windshield at its front, and its seats
     * as two rows of dots that fill with heads. The white arrow shows where it drives.
     */
    private fun bus(ui: Ui, x: Float, y: Float, w: Float, h: Float, dir: Int, color: Int, seats: Int, taken: Int, a: Float = 1f) {
        val c = COLORS[color]
        val r = minOf(w, h) * 0.28f
        ui.rrect(x + 3f, y + 7f, w, h, r, Pal.BLACK, 0.28f * a)
        ui.rrect(x, y, w, h, r, mix(c, Pal.BLACK, 0.38f), a)
        ui.rrect(x + 2f, y + 1f, w - 4f, h - 8f, r - 2f, c, a)
        val along = dir % 2 == 1
        val glass = Pal.hex("#cfeeff")
        val g = minOf(w, h) * 0.16f
        when (dir) {
            0 -> ui.rrect(x + w * 0.14f, y + 6f, w * 0.72f, g, g / 2f, glass, a)
            1 -> ui.rrect(x + w - g - 6f, y + h * 0.14f, g, h * 0.66f, g / 2f, glass, a)
            2 -> ui.rrect(x + w * 0.14f, y + h - g - 11f, w * 0.72f, g, g / 2f, glass, a)
            else -> ui.rrect(x + 6f, y + h * 0.14f, g, h * 0.66f, g / 2f, glass, a)
        }
        // seats: two rows along the bus
        val long = (if (along) w else h) - g - 14f
        val short = if (along) h - 8f else w
        val start = (if (along) x else y) + (if (dir == 0 || dir == 3) g + 10f else 6f)
        val rows = seats / 2
        val dot = minOf(long / rows, short / 2f) * 0.32f
        for (s in 0 until seats) {
            val p = start + long * (s / 2 + 0.5f) / rows
            val q = short * (if (s % 2 == 0) 0.27f else 0.73f)
            val sx = if (along) p else x + q
            val sy = if (along) y + q else p
            ui.circle(sx, sy, dot, mix(c, Pal.BLACK, 0.22f), a)
            if (s < taken) {
                ui.circle(sx, sy - 2f, dot * 1.05f, mix(c, Pal.WHITE, 0.3f), a)
                ui.circle(sx - dot * 0.3f, sy - 2f - dot * 0.3f, dot * 0.3f, Pal.WHITE, 0.7f * a)
            }
        }
        if (taken == 0) arrow(ui, x + w / 2f, y + h / 2f - 3f, minOf(w, h) * 0.42f, dir, a)
    }

    private fun arrow(ui: Ui, cx: Float, cy: Float, s: Float, dir: Int, a: Float) {
        val dx = floatArrayOf(0f, 1f, 0f, -1f)[dir]
        val dy = floatArrayOf(-1f, 0f, 1f, 0f)[dir]
        val nx = -dy
        val ny = dx
        // head
        val tipX = cx + dx * s * 0.6f; val tipY = cy + dy * s * 0.6f
        val lx = cx + nx * s * 0.45f; val ly = cy + ny * s * 0.45f
        val rx = cx - nx * s * 0.45f; val ry = cy - ny * s * 0.45f
        ui.quad(tipX, tipY, lx, ly, cx, cy, rx, ry, Pal.WHITE, Pal.WHITE, Pal.WHITE, Pal.WHITE, a)
        // tail
        val bx = cx - dx * s * 0.55f; val by = cy - dy * s * 0.55f
        val k = s * 0.16f
        ui.quad(cx + nx * k, cy + ny * k, cx - nx * k, cy - ny * k, bx - nx * k, by - ny * k, bx + nx * k, by + ny * k, Pal.WHITE, Pal.WHITE, Pal.WHITE, Pal.WHITE, a)
    }

    companion object {
        private const val SLOT_H = 150f
        private const val SHOWN = 16
        private const val DRIVE = 0.55f
        private const val LEAVE = 0.45f
        private const val HOP = 0.24f
        private const val BOARD = 0.09f
        private val COLORS = listOf("#e8505b", "#3f8fe8", "#44b86a", "#f2b625", "#9b62d6", "#ef7fb8").map { Pal.hex(it) }
    }
}
