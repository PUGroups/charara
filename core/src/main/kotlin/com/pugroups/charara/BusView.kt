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
    private class Drive(val bus: Bus, val slot: Int) {
        /** Seconds since it was ready to go; how far it has come on its way, and how fast it is. */
        var t = 0f
        var d = 0f
        var v = 0f
        var way: Way? = null
        var done = false
        /** Arriving: from where on it flies, where it comes down, whether it has taken off, and how long it has been coming down. */
        var gate = 0f
        var air = false
        var down = -1f
    }
    private class Hop(val bus: Bus, val slot: Int, val seat: Int, var t: Float = 0f)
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
        arriving.clear(); leaving.clear(); hops.clear(); parked.clear()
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
        if (cs > 0f) traffic(dt)
        for (h in hops) h.t += dt / HOP
        hops.removeAll { it.t >= 1f }
        shuffle = maxOf(0f, shuffle - dt / BOARD)
        boardWait -= dt
        // one passenger at a time, and only into buses that have arrived
        val want = if (game.won) -1 else game.slots.indexOfFirst { it != null && it.color == game.waiting(1)[0] }
        // the bus he wants may still be on its way; whether all is lost is only said when everything stands
        if (!over && boardWait <= 0f && (if (want >= 0) arriving.none { it.slot == want } else arriving.isEmpty())) {
            val b = game.board()
            if (b != null) {
                boardWait = BOARD
                shuffle = 1f
                hops.add(Hop(b.bus, b.slot, b.seat))
                if (b.departed) trail.add(game.keep())
                if (b.departed) { leaving.add(Drive(b.bus, b.slot)); api.sfx.chime() } else api.sfx.swap()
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
        val b = h.bus
        val u = slotScale(b); val len = maxOf(b.w, b.h)
        val (sx, sy) = shapes.seat(len, b.seats, h.seat)
        val k = h.t.coerceIn(0f, 1f)
        val e = k * k * (3f - 2f * k)
        val tx = slotX(h.slot) + slotW() / 2f + sx * u; val ty = slotY + SLOT_H / 2f - sy * u
        val x0 = queueX(0f)
        shapes.pill(s, x0 + (tx - x0) * e, queueY + (ty - queueY) * e, 7f + (0.19f * u - 7f) * e + sin(k * 3.1416f) * 74f, 19f + (0.115f * u - 19f) * e, COLORS[b.color], 1f + 0.16f * sin(k * 3.1416f))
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
            if (b != null && arriving.none { it.bus === b }) {
                val boarding = hops.count { it.bus === b }
                val seen = parked.getOrPut(b.id) { t }
                val shake = hops.filter { it.bus === b }.maxOfOrNull { it.t } ?: 0f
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
    private class Way(round: Boolean, vararg pts: Float) {
        val long get() = at.last()
        private var p = pts
        private val at: FloatArray
        val out = FloatArray(3)
        init {
            if (round) repeat(4) {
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
    private val spotA = FloatArray(3)
    private val spotB = FloatArray(3)

    /** Straight ahead to the edge of the lot, and from there over the others into its place: there is no room on the ground to turn beside them. */
    private fun wayIn(d: Drive): Way = d.way ?: run {
        val b = d.bus
        val x = midX(b); val y = midY(b); val hx = aheadX[b.dir]; val hy = aheadY[b.dir]
        // until its front is at the edge
        val run = when (b.dir) { 0 -> b.y; 1 -> cfg.w - b.x - b.w; 2 -> cfg.h - b.y - b.h; else -> b.x } * cs
        d.gate = run
        val ex = x + hx * run; val ey = y + hy * run
        val sx = slotX(d.slot) + slotW() / 2f; val sy = slotY + SLOT_H / 2f
        val far = kotlin.math.hypot(sx - ex, sy - ey)
        val c1x = ex + hx * cs * 1.1f; val c1y = ey + hy * cs * (if (b.dir == 2) 0.5f else 1.1f)
        val c2y = sy + minOf(far * 0.4f, cs * 1.4f)
        val n = 24
        val p = FloatArray(4 + 2 * n)
        p[0] = x; p[1] = y
        for (i in 0..n) { val u = i / n.toFloat(); val v = 1f - u
            p[2 + 2 * i] = v * v * v * ex + 3f * v * v * u * c1x + 3f * v * u * u * sx + u * u * u * sx
            p[3 + 2 * i] = v * v * v * ey + 3f * v * v * u * c1y + 3f * v * u * u * c2y + u * u * u * sy }
        Way(false, *p)
    }.also { d.way = it }

    /** How much of its flight lies behind it, 0 to 1. */
    private fun flown(d: Drive, at: Float): Float { val w = wayIn(d); return ((at - d.gate) / maxOf(1f, w.long - d.gate)).coerceIn(0f, 1f) }
    private fun height(d: Drive): Float {
        if (d.down >= 0f) { val k = d.down / LAND; return if (k < 1f) cs * FLY * (1f - k * k) else 0f }
        return if (!d.air) 0f else cs * FLY * Kit.smooth((d.d - d.gate + cs * 0.15f) / (cs * 0.5f))
    }

    /** Out of its place to the front and along the road to the nearer side. */
    private fun wayOut(d: Drive): Way = d.way ?: run {
        val b = d.bus; val u1 = slotScale(b)
        val x = slotX(d.slot) + slotW() / 2f; val y = slotY + SLOT_H / 2f
        val out = if (x < Ui.DW / 2f) -230f else 950f
        Way(true, x, y + maxOf(b.w, b.h) * 0.3f * u1, x, 144f, out, 144f)
    }.also { d.way = it }

    /** Where a bus is after `at` of its way: x, y, turn. Returns its size. */
    private fun pose(d: Drive, out: Boolean, at: Float, to: FloatArray): Float {
        val len = maxOf(d.bus.w, d.bus.h)
        val u1 = slotScale(d.bus)
        if (out) { wayOut(d).bus((at / wayOut(d).long).coerceIn(0f, 1f), len * 0.3f * u1).copyInto(to); return u1 }
        wayIn(d).place(at).copyInto(to)
        // in the air it turns to face the queue and takes the size of its place
        val k = ease((flown(d, at) - 0.05f) / 0.8f)
        val dir = d.bus.dir
        val from = if (dir == 1) -90f else if (dir == 3) 90f else if (dir == 2) (if (midX(d.bus) > Ui.DW / 2f) 180f else -180f) else 0f
        to[2] = from * (1f - k)
        return cs + (u1 - cs) * k
    }

    /** Would bus `d`, `at` along its way, touch bus `o` anywhere on the rest of its way? */
    private fun meets(d: Drive, out: Boolean, at: Float, o: Drive, oOut: Boolean): Boolean {
        val u = pose(d, out, at, spotA); val l = maxOf(d.bus.w, d.bus.h)
        // on the ground only: one that flies is high over the others
        val end = if (oOut) wayOut(o).long else { wayIn(o); o.gate }
        if (!oOut && o.air) return false
        var k = o.d
        while (true) {
            val w = pose(o, oOut, minOf(k, end), spotB); val m = maxOf(o.bus.w, o.bus.h)
            val near = (u + w) * 0.47f
            val ax = -sin(Math.toRadians(spotA[2].toDouble())).toFloat(); val ay = -kotlin.math.cos(Math.toRadians(spotA[2].toDouble())).toFloat()
            val bx = -sin(Math.toRadians(spotB[2].toDouble())).toFloat(); val by = -kotlin.math.cos(Math.toRadians(spotB[2].toDouble())).toFloat()
            for (i in 0..2) for (j in 0..2) {
                val p = (i - 1) * (l / 2f - 0.5f) * u; val q = (j - 1) * (m / 2f - 0.5f) * w
                if (kotlin.math.hypot(spotA[0] + ax * p - spotB[0] - bx * q, spotA[1] + ay * p - spotB[1] - by * q) < near) return true
            }
            if (k >= end) return false
            k += 26f
        }
    }

    /**
     * The traffic rule: whoever set off first has the right of way. A bus only drives on as far as it cannot get in the way of those before it, on all the rest of
     * their ways; so nobody drives into anybody, and nobody waits for a bus that waits for him.
     */
    private fun traffic(dt: Float) {
        val step = minOf(dt, 0.04f)
        fun drive(d: Drive, fast: Float, before: (Float) -> Boolean) {
            val end = wayOut(d).long
            // it brakes before the place where it would have to stop, and at the end of its way
            val stop = d.v * d.v / (2f * BRAKE)
            val blocked = before(minOf(end, d.d + stop + 22f))
            val want = if (blocked) 0f else fast
            d.v = if (want > d.v) minOf(want, d.v + 2600f * step) else maxOf(want, d.v - BRAKE * 1.3f * step)
            val next = minOf(end, d.d + d.v * step)
            if (d.v > 0f && !(blocked && before(next))) d.d = next else d.v = 0f
            if (d.d >= end - 0.5f) d.done = true
        }
        for ((i, d) in leaving.withIndex()) {
            // the last passenger sits down and the roof closes
            if (hops.any { it.bus === d.bus }) continue
            d.t += dt
            if (d.t < 0.2f) continue
            drive(d, 1150f) { at -> (0 until i).any { meets(d, true, at, leaving[it], true) } }
        }
        for ((i, d) in arriving.withIndex()) {
            d.t += dt
            val way = wayIn(d)
            if (d.down >= 0f) { d.down += step; if (d.down >= LAND + 0.12f) { d.done = true; parked[d.bus.id] = t }; continue }
            if (!d.air) {
                // to the edge of the lot, behind those who set off before it
                val stop = d.v * d.v / (2f * BRAKE)
                val blocked = (0 until i).any { meets(d, false, minOf(d.gate, d.d + stop + 22f), arriving[it], false) }
                // one after the other takes off, and only once its place is free
                val clear = d.gate - d.d < 2f + stop && leaving.none { it.slot == d.slot } && arriving.all { it === d || !it.air || flown(it, it.d) > 0.72f }
                val want = if (blocked) 0f else if (clear) 1100f else minOf(1300f, kotlin.math.sqrt(2f * BRAKE * maxOf(0f, d.gate - d.d)))
                d.v = if (want > d.v) minOf(want, d.v + 2800f * step) else maxOf(want, d.v - BRAKE * 1.3f * step)
                if (clear && !blocked) { d.air = true; d.v = maxOf(d.v, 260f) }
                d.d = if (d.air) d.d + d.v * step else minOf(d.gate, d.d + d.v * step)
            } else {
                d.v = minOf(d.v + 3600f * step, 1500f, 260f + 3.6f * (way.long - d.d) * 2.2f)
                d.d = minOf(way.long, d.d + d.v * step)
                if (d.d >= way.long - 0.5f) { d.down = 0f; api.sfx.tick() }
            }
        }
        arriving.removeAll { it.done }
        for (d in leaving) if (d.done) parked.remove(d.bus.id)
        leaving.removeAll { it.done }
    }

    private fun drawArriving(s: Solid, d: Drive) {
        val b = d.bus
        val size = pose(d, false, d.d, spotA)
        shapes.bus(s, spotA[0], spotA[1], size, spotA[2], maxOf(b.w, b.h), b.seats, COLORS[b.color], 0, 0f, lean = if (d.air) (if (d.down > LAND) 2.5f * sin((d.down - LAND) / 0.12f * 3.14f) else 7f * sin(flown(d, d.d) * 3.14f)) else nod(d), up = height(d))
    }

    /** It waits for the last passenger, closes its roof and drives off. */
    private fun drawLeaving(s: Solid, d: Drive) {
        val b = d.bus
        val size = pose(d, true, d.d, spotA)
        shapes.bus(s, spotA[0], spotA[1], size, spotA[2], maxOf(b.w, b.h), b.seats, COLORS[b.color], b.seats - hops.count { it.bus === b }, 1f - ease(d.t / 0.2f), lean = nod(d))
    }

    /** A bus dips its nose when it brakes and lifts it when it starts. */
    private val nods = HashMap<Drive, FloatArray>()
    private fun nod(d: Drive): Float {
        nods.keys.removeAll { it.done }
        val n = nods.getOrPut(d) { floatArrayOf(0f, 0f) }
        val push = ((d.v - n[0]) * 0.02f).coerceIn(-2.5f, 2.5f)
        n[0] = d.v; n[1] += (push - n[1]) * 0.25f
        return n[1]
    }

    companion object {
        private const val SLOT_H = 196f
        private const val WIDE = 740f
        private const val ROW = 16
        private const val SHOWN = 32
        private const val BRAKE = 2800f
        /** How high a bus flies over the others, in cells, and how long it takes to come down. */
        private const val FLY = 0.85f
        private const val LAND = 0.15f
        private const val HOP = 0.32f
        private const val TILT = 31f
        private val PLACE = Pal.hex("#5d6675")
        private val SHUT = Pal.hex("#434a56")
        private const val BOARD = 0.09f
        private val COLORS = listOf("#e8505b", "#3f8fe8", "#44b86a", "#f2b625", "#9b62d6", "#ef7fb8").map { Pal.hex(it) }
    }
}
