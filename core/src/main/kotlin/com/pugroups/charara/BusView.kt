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
    private var queueY = 0f
    private val shapes = BusSolid()
    override fun dispose() = shapes.dispose()

    private val trail = Trail()

    init {
        api.title(api.level.name)
        api.enableHint(true)
    }

    private fun restart() {
        game = BusGame(puzzle)
        arriving.clear(); leaving.clear(); hops.clear(); ways.clear(); parked.clear()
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
                if (b.departed) { leaving.add(Drive(b.bus, b.slot, -HOP / LEAVE - 0.12f)); api.sfx.chime() } else api.sfx.swap()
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

        // everything stands on one ground that is seen at a slant; what is further off gets smaller, so the ground is longer than the screen
        val barH = 108f
        val deep = minOf((ui.h - barH - top) * 1.2f, 520f + cfg.h * 660f / cfg.w)
        queueY = 78f
        slotY = 184f
        val areaTop = slotY + SLOT_H + 74f
        val areaH = deep - 26f - areaTop
        cs = minOf(660f / cfg.w, areaH / cfg.h)
        lotX = (Ui.DW - cs * cfg.w) / 2f
        lotY = areaTop + (areaH - cs * cfg.h) / 2f
        val s = ui.solid
        ui.rect(-ui.ox, top, ui.w, ui.h - top, Pal.hex("#7d8b78"))
        s.board(-ui.ox, top, ui.w, ui.h - barH - top, 2f, 4f, 718f, deep - 4f, TILT, 40f)

        if (ui.ptr.tap && !over && ui.enabled) tapBus(busAt(s, ui.ptr.tapX, ui.ptr.tapY))
        if (hintId >= 0 && (t - hintAt > 4f || !game.isOnLot(hintId))) hintId = -1

        drawGround(s, deep)
        drawQueue(s)
        drawSlots(s)
        drawLot(s)
        for (d in arriving) drawArriving(s, d)
        for (d in leaving) drawLeaving(s, d)
        for (h in hops) drawHop(s, h)
        s.flush()
        overlay(ui, s)

        val by = ui.h - barH
        ui.rect(-ui.ox, by, ui.w, barH, Pal.PANEL)
        ui.rect(-ui.ox, by, ui.w, 2f, Pal.LINE)
        if (ui.button(24f, by + 14f, 210f, 80f, "من جديد", false, !over, icon = "restart")) restart()
        ui.text("المس حافلة طريقها خالٍ", 696f, by + 54f, 26f, Pal.MUTED, Al.R, Fonts.MED)
    }

    // ---------- the ground ----------
    private fun drawGround(s: Solid, deep: Float) = shapes.ground(s, "$cs $lotY $deep") {
        val w = cs * cfg.w; val h = cs * cfg.h
        fun rect(x: Float, y: Float, w: Float, h: Float, z: Float) = flat(floatArrayOf(x, -y - h, x + w, -y - h, x + w, -y, x, -y), z)
        // grass, the pavement where they wait, the road round the lot and the lot itself
        paint(Pal.hex("#86a877")).surface(0.05f); rect(-900f, -900f, 2520f, deep + 1800f, -7f)
        paint(Pal.hex("#50555f")).surface(0.12f); rect(-900f, 100f, 2520f, lotY + h + cs - 100f, -5f)
        paint(Pal.hex("#e2d6be")).surface(0.2f).box(360f, -(100f - 200f) / 1f, -5f, 1700f, 400f, 12f, 0f, 3f, 2)
        paint(Pal.hex("#cbbd9f")).surface(0.2f); for (i in -4..20) rect(i * 48f, -60f, 2f, 160f, 7.2f)
        paint(Pal.hex("#c9b48c")).surface(0.3f).box(360f, -100f, -5f, 1700f, 7f, 12.6f, 0f, 2f, 2)
        for (i in -5..14) { paint(Pal.hex(if (i % 2 == 0) "#5f9a52" else "#6ba95b")).surface(0.15f); ball(36f + (i * 7 % 3) * 4f, i * 58f, 78f + (i * 5 % 3) * 5f, 8f, 12); ball(40f, i * 58f + 25f, 122f, 4f, 12) }
        paint(Pal.hex("#f3e7b8")).surface(0.2f); for (i in -3..12) rect(i * 90f, 137f, 46f, 5f, -4.8f)
        paint(Pal.hex("#d5d2c8")).surface(0.3f).box(lotX + w / 2f, -(lotY + h / 2f), -5f, w + 26f, h + 26f, 5f, 18f, 2f, 2)
        paint(Pal.hex("#3f444e")).surface(0.16f).box(lotX + w / 2f, -(lotY + h / 2f), -5f, w + 12f, h + 12f, 5.4f, 12f, 0.4f, 1)
        paint(Pal.hex("#7f858f")).surface(0.1f)
        for (i in 1 until cfg.w) for (j in 0 until cfg.h) rect(lotX + i * cs - 1f, lotY + j * cs + cs * 0.12f, 2f, cs * 0.76f, 0.6f)
        for (j in 1 until cfg.h) for (i in 0 until cfg.w) rect(lotX + i * cs + cs * 0.12f, lotY + j * cs - 1f, cs * 0.76f, 2f, 0.6f)
    }

    // ---------- the queue ----------
    private fun queueX(i: Float) = 712f - i * 46f

    private fun drawQueue(s: Solid) {
        val shown = game.waiting(SHOWN)
        for (i in shown.indices) {
            val at = i + shuffle
            // the queue is folded: its second half stands behind the first
            val turn = (at - (ROW - 1)).coerceIn(0f, 1f)
            val x = if (at <= ROW - 1) queueX(at) else queueX(2 * ROW - 2 - maxOf(at - 1f, ROW - 1f))
            // each step is a small hop, one after the other
            val hop = if (shuffle > 0f) sin(shuffle * 3.14f) * 9f else ((t - i * 0.05f) % 6f - 1f).let { if (it in 0f..0.35f) sin(it / 0.35f * 3.1416f) * 6f else 0f }
            shapes.pill(s, x, queueY - turn * 62f, 7f + hop, 19f, COLORS[shown[i]], 1f + hop * 0.008f)
        }
    }

    private fun drawHop(s: Solid, h: Hop) {
        val b = game.slots[h.slot] ?: leaving.firstOrNull { it.slot == h.slot }?.bus ?: return
        val u = slotScale(b); val len = maxOf(b.w, b.h)
        val (sx, sy) = shapes.seat(len, b.seats, h.seat)
        val k = h.t.coerceIn(0f, 1f)
        val e = k * k * (3f - 2f * k)
        val tx = slotX(h.slot) + slotW() / 2f + sx * u; val ty = slotY + SLOT_H / 2f - sy * u
        val x0 = queueX(0f)
        shapes.pill(s, x0 + (tx - x0) * e, queueY + (ty - queueY) * e, 7f + (0.19f * u - 7f) * e + sin(k * 3.1416f) * 74f, 19f + (0.115f * u - 19f) * e, COLORS[h.color], 1f + 0.16f * sin(k * 3.1416f))
    }

    // ---------- the waiting places ----------
    /** Places that can still be bought. */
    private val closed get() = if (api.placePrice <= 0) 0 else BusCfg.MORE - (game.slots.size - cfg.slots)
    private fun slotW() = WIDE / (cfg.slots + (if (api.placePrice > 0) BusCfg.MORE else 0))
    private fun slotX(i: Int) = (Ui.DW - WIDE) / 2f + i * slotW()
    /** In its place a bus is as large as on the lot when it fits. */
    private fun slotScale(b: Bus) = minOf(cs, (SLOT_H - 14f) / maxOf(b.w, b.h), (slotW() - 22f) / 0.95f)

    private fun drawSlots(s: Solid) {
        val w = slotW()
        for (i in 0 until game.slots.size + closed) shapes.pad(s, slotX(i) + w / 2f, slotY + SLOT_H / 2f, w - 10f, SLOT_H, if (i < game.slots.size) PLACE else SHUT, 0f)
        for (i in game.slots.indices) {
            val b = game.slots[i]
            if (b != null && arriving.none { it.slot == i } && leaving.none { it.slot == i }) {
                val boarding = hops.count { it.slot == i }
                val seen = parked.getOrPut(b.id) { t }
                val shake = hops.filter { it.slot == i }.maxOfOrNull { it.t } ?: 0f
                shapes.bus(s, slotX(i) + w / 2f, slotY + SLOT_H / 2f, slotScale(b), 0f, maxOf(b.w, b.h), b.seats, COLORS[b.color], game.taken(b.id) - boarding,
                    ease((t - seen) / 0.22f), lean = if (shake > 0.8f) -1.5f * sin((shake - 0.8f) * 15.7f) else 0f)
            }
        }
    }
    /** When a bus reached its place: its roof comes off then. */
    private val parked = HashMap<Int, Float>()

    /** The flat things over the picture: locks and prices, how many more wait. */
    private fun overlay(ui: Ui, s: Solid) {
        for (i in game.slots.size until game.slots.size + closed) {
            val a = s.project(slotX(i) + 6f, slotY + 2f); val b = s.project(slotX(i) + slotW() - 6f, slotY + SLOT_H - 2f)
            closedPlace(ui, (a.x + b.x) / 2f, (a.y + b.y) / 2f, b.x - a.x - 8f, b.y - a.y - 8f, 14f, api.placePrice, Pal.hex("#6d7585"))
            if (!over && ui.tapped(a.x, a.y, b.x - a.x, b.y - a.y)) api.offerPlace("مكان") { game.addSlot() }
        }
        if (game.left > SHOWN) {
            val a = s.project(690f, -52f)
            val c = "+" + (game.left - SHOWN); val w = ui.textW(c, 24f) + 24f
            ui.rrect(a.x, a.y - 16f, w, 34f, 17f, Pal.hex("#5a4630"))
            ui.text(c, a.x + 12f, a.y + 1f, 24f, Pal.WHITE, Al.L, Fonts.BOLD)
        }
    }

    // ---------- the lot ----------
    private fun busAt(s: Solid, x: Float, y: Float): Int {
        // a finger is on the roof, or on the side of the bus
        for (z in floatArrayOf(0.53f, 0.25f, 0f)) {
            val p = s.pick(x, y, z * cs)
            if (p.x < lotX || p.y < lotY) continue
            val cx = ((p.x - lotX) / cs).toInt()
            val cy = ((p.y - lotY) / cs).toInt()
            val b = puzzle.buses.firstOrNull { game.isOnLot(it.id) && cx >= it.x && cx < it.x + it.w && cy >= it.y && cy < it.y + it.h }
            if (b != null) return b.id
        }
        return -1
    }
    private fun midX(b: Bus) = lotX + (b.x + b.w / 2f) * cs
    private fun midY(b: Bus) = lotY + (b.y + b.h / 2f) * cs
    private val aheadX = floatArrayOf(0f, 1f, 0f, -1f)
    private val aheadY = floatArrayOf(-1f, 0f, 1f, 0f)

    private fun drawLot(s: Solid) {
        for (b in puzzle.buses) {
            if (!game.isOnLot(b.id)) continue
            val since = t - bumpAt
            val bump = b.id == bumpId && since < 0.45f
            // it starts, meets the one before it and rocks back
            val k = if (bump) sin(minOf(1f, since / 0.45f) * 3.1416f) * cs * 0.09f * (1f - since) else 0f
            shapes.bus(s, midX(b) + aheadX[b.dir] * k, midY(b) + aheadY[b.dir] * k, cs, -90f * b.dir, maxOf(b.w, b.h), b.seats, COLORS[b.color], 0, 0f,
                glow = if (b.id == hintId) 0.45f + 0.35f * sin(t * 8f) else 0f, lean = if (bump) -4f * sin(since * 28f) * (1f - since / 0.45f) else 0f)
        }
    }

    /** A way with round corners through the given points: where it is after the part `u` of its length, and where it heads. */
    private class Way(vararg pts: Float) {
        private var p = pts
        private val at: FloatArray
        val out = FloatArray(3)
        init {
            repeat(4) {
                val q = ArrayList<Float>()
                q.add(p[0]); q.add(p[1])
                for (i in 0 until p.size / 2 - 1) for (k in floatArrayOf(0.25f, 0.75f)) {
                    q.add(p[2 * i] + (p[2 * i + 2] - p[2 * i]) * k); q.add(p[2 * i + 1] + (p[2 * i + 3] - p[2 * i + 1]) * k)
                }
                q.add(p[p.size - 2]); q.add(p[p.size - 1])
                p = q.toFloatArray()
            }
            at = FloatArray(p.size / 2)
            for (i in 1 until at.size) at[i] = at[i - 1] + kotlin.math.hypot(p[2 * i] - p[2 * i - 2], p[2 * i + 1] - p[2 * i - 1])
        }
        fun place(d: Float): FloatArray {
            val x = d.coerceIn(0f, at.last())
            var i = 1; while (i < at.size - 1 && at[i] < x) i++
            val k = (x - at[i - 1]) / maxOf(1e-4f, at[i] - at[i - 1])
            out[0] = p[2 * i - 2] + (p[2 * i] - p[2 * i - 2]) * k; out[1] = p[2 * i - 1] + (p[2 * i + 1] - p[2 * i - 1]) * k
            return out
        }
        /** Both axles stay on the way, so the bus turns as a bus does. */
        fun bus(u: Float, axle: Float): FloatArray {
            val d = axle + (at.last() - 2 * axle) * u
            val a = place(d + axle); val fx = a[0]; val fy = a[1]
            val b = place(d - axle)
            out[2] = Math.toDegrees(kotlin.math.atan2(-(fy - b[1]).toDouble(), (fx - b[0]).toDouble())).toFloat() - 90f
            out[0] = (fx + b[0]) / 2f; out[1] = (fy + b[1]) / 2f
            return out
        }
    }
    private val ways = HashMap<Drive, Way>()

    /** Straight ahead off the lot, along the road round it, and into its place from below. */
    private fun drawArriving(s: Solid, d: Drive) {
        val b = d.bus
        val len = maxOf(b.w, b.h)
        val u1 = slotScale(b)
        val way = ways.getOrPut(d) {
            val x = midX(b); val y = midY(b); val back = len * 0.3f * cs
            val lane = lotY - 40f
            val sx = slotX(d.slot) + slotW() / 2f; val sy = slotY + SLOT_H / 2f - len * 0.3f * u1
            val right = lotX + cs * cfg.w + cs * 0.55f; val left = lotX - cs * 0.55f; val low = lotY + cs * cfg.h + cs * 0.55f
            when (b.dir) {
                0 -> Way(x, y + back, x, lane, sx, lane, sx, sy)
                1 -> Way(x - back, y, right, y, right, lane, sx, lane, sx, sy)
                3 -> Way(x + back, y, left, y, left, lane, sx, lane, sx, sy)
                else -> { val side = if (x > Ui.DW / 2f) right else left; Way(x, y - back, x, low, side, low, side, lane, sx, lane, sx, sy) }
            }
        }
        val u = d.t.coerceIn(0f, 1f)
        val e = u * u * (3f - 2f * u) * 0.6f + u * 0.4f
        val size = cs + (u1 - cs) * ease((u - 0.6f) / 0.4f)
        val p = way.bus(e, len * 0.3f * size)
        shapes.bus(s, p[0], p[1], size, p[2], len, b.seats, COLORS[b.color], 0, 0f, lean = if (u < 0.2f) 2.5f * sin(u * 15.7f) else if (u > 0.85f) -2.5f * sin((u - 0.85f) * 20.9f) else 0f)
        if (u >= 0.98f) { ways.remove(d); parked[b.id] = t }
    }

    /** It waits for the last passenger, closes its roof and drives off along the pavement to the nearer side. */
    private fun drawLeaving(s: Solid, d: Drive) {
        val b = d.bus; val len = maxOf(b.w, b.h); val u1 = slotScale(b)
        val x = slotX(d.slot) + slotW() / 2f; val y = slotY + SLOT_H / 2f
        val boarding = if (d.t < 0f) hops.count { it.slot == d.slot } else 0
        val u = maxOf(0f, d.t)
        val way = ways.getOrPut(d) { val out = if (x < Ui.DW / 2f) -190f else 910f; Way(x, y + len * 0.3f * u1, x, 144f, out, 144f) }
        val p = way.bus(u * u, len * 0.3f * u1)
        shapes.bus(s, p[0], p[1], u1, p[2], len, b.seats, COLORS[b.color], b.seats - boarding, 1f - ease(u / 0.2f), lean = if (u < 0.3f) 2.5f * sin(u * 10.5f) else 0f)
        if (d.t >= 0.97f) { ways.remove(d); parked.remove(b.id) }
    }

    companion object {
        private const val SLOT_H = 196f
        private const val WIDE = 740f
        private const val ROW = 16
        private const val SHOWN = 32
        private const val DRIVE = 0.8f
        private const val LEAVE = 0.85f
        private const val HOP = 0.32f
        private const val TILT = 31f
        private val PLACE = Pal.hex("#5d6675")
        private val SHUT = Pal.hex("#434a56")
        private const val BOARD = 0.09f
        private val COLORS = listOf("#e8505b", "#3f8fe8", "#44b86a", "#f2b625", "#9b62d6", "#ef7fb8").map { Pal.hex(it) }
    }
}
