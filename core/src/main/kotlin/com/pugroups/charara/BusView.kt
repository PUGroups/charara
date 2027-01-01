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
    private var slotH = 0f
    /** The middle lines of the road round the lot (left, top, right, bottom) and of the road by which full buses leave. */
    private var ringL = 0f
    private var ringT = 0f
    private var ringR = 0f
    private var ringB = 0f
    private var exitY = 0f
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
        if (finishAt in 0f..t && (lost || leaving.isEmpty())) {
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
        // from the front to the back: the lot with a road all round it, the waiting places, the road by which full buses leave, and the queue
        val around = cfg.w + 2f * (aside + EDGE)
        val rows = 2f * LANE + 0.35f + longest + 0.1f + GAP + 2f * aside + EDGE + cfg.h
        cs = minOf(716f / around, ((ui.h - barH - top) * 1.25f - KERB - 30f) / rows)
        queueY = 78f
        exitY = KERB + 8f + LANE * cs
        slotY = exitY + (LANE + 0.35f) * cs
        slotH = (longest + 0.1f) * cs
        ringT = slotY + slotH + GAP * cs
        lotX = (Ui.DW - cs * cfg.w) / 2f
        lotY = ringT + aside * cs
        ringL = lotX - aside * cs; ringR = lotX + (cfg.w + aside) * cs; ringB = lotY + (cfg.h + aside) * cs
        val deep = ringB + EDGE * cs + 18f
        val s = ui.solid
        ui.rect(-ui.ox, top, ui.w, ui.h - top, Pal.hex("#7d8b78"))
        s.board(-ui.ox, top, ui.w, ui.h - barH - top, 2f, 4f, 718f, deep, TILT, 40f)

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
    private fun drawGround(s: Solid, deep: Float) = shapes.ground(s, "$cs $lotY $deep $places") {
        val w = cs * cfg.w; val h = cs * cfg.h
        fun rect(x: Float, y: Float, w: Float, h: Float, z: Float) = flat(floatArrayOf(x, -y - h, x + w, -y - h, x + w, -y, x, -y), z)
        /** A flat piece with round corners between two corners of the design plane. */
        fun piece(x0: Float, y0: Float, x1: Float, y1: Float, r: Float, z: Float) = box((x0 + x1) / 2f, -(y0 + y1) / 2f, z - 4f, x1 - x0, y1 - y0, 4f, r, 0.3f, 1)
        val road = Pal.hex("#50555f"); val kerb = Pal.hex("#d5d2c8"); val grass = Pal.hex("#86a877"); val line = Pal.hex("#f3e7b8")
        paint(grass).surface(0.05f); rect(-900f, -900f, 2520f, deep + 1800f, -7f)
        // the pavement where they wait
        paint(Pal.hex("#e2d6be")).surface(0.2f).box(360f, 100f, -5f, 1700f, 400f, 12f, 0f, 3f, 2)
        paint(Pal.hex("#cbbd9f")).surface(0.2f); for (i in -4..20) rect(i * 48f, -60f, 2f, 160f, 7.2f)
        paint(Pal.hex("#c9b48c")).surface(0.3f).box(360f, -100f, -5f, 1700f, 7f, 12.6f, 0f, 2f, 2)
        val e = EDGE * cs; val half = LANE * cs; val k = 5f
        // kerbs first, the asphalt a little higher over them: the road round the lot, a way to every place and from there to the road out
        val lanes = (0 until places).map { placeX(it) }
        paint(kerb).surface(0.3f)
        piece(ringL - e - k, ringT - half - k, ringR + e + k, ringB + e + k, half * 1.5f, -3.4f)
        for (x in lanes) piece(x - half * 0.9f - k, exitY, x + half * 0.9f + k, ringT, 0f, -3.4f)
        rect(-900f, exitY - half - k, 2520f, 2f * half + 2f * k, -3.4f)
        paint(road).surface(0.12f)
        piece(ringL - e, ringT - half, ringR + e, ringB + e, half * 1.4f, -2f)
        for (x in lanes) piece(x - half * 0.9f, exitY, x + half * 0.9f, ringT, 0f, -2f)
        rect(-900f, exitY - half, 2520f, 2f * half, -2f)
        // dashes along the middle of the roads
        paint(line).surface(0.2f)
        val dash = cs * 0.42f
        fun along(a: Float, b: Float, put: (Float, Float) -> Unit) { val n = maxOf(1, ((b - a) / (cs * 0.9f)).toInt()); for (i in 0 until n) put(a + (b - a) * (i + 0.5f) / n - dash / 2f, dash) }
        along(ringL + cs * 0.7f, ringR - cs * 0.7f) { x, l -> rect(x, ringT - 2f, l, 4f, -0.9f); rect(x, ringB - 2f, l, 4f, -0.9f) }
        along(ringT + cs * 0.7f, ringB - cs * 0.7f) { y, l -> rect(ringL - 2f, y, 4f, l, -0.9f); rect(ringR - 2f, y, 4f, l, -0.9f) }
        along(-300f, 1020f) { x, l -> rect(x, exitY - 2f, l, 4f, -0.9f) }
        // the lot, with a line round it
        val m = 7f
        paint(kerb).surface(0.3f); piece(lotX - m - 4f, lotY - m - 4f, lotX + w + m + 4f, lotY + h + m + 4f, 14f, -1.1f)
        paint(Pal.hex("#3f444e")).surface(0.16f); piece(lotX - m, lotY - m, lotX + w + m, lotY + h + m, 11f, -0.3f)
        paint(Pal.hex("#7f858f")).surface(0.1f)
        for (i in 1 until cfg.w) for (j in 0 until cfg.h) rect(lotX + i * cs - 1f, lotY + j * cs + cs * 0.12f, 2f, cs * 0.76f, 0.5f)
        for (j in 1 until cfg.h) for (i in 0 until cfg.w) rect(lotX + i * cs + cs * 0.12f, lotY + j * cs - 1f, cs * 0.76f, 2f, 0.5f)
        // bushes on the grass between the ways to the places, and outside
        val r = minOf(cs * 0.24f, 15f)
        fun bush(x: Float, y: Float, k: Int) { paint(Pal.hex(if (k % 2 == 0) "#5f9a52" else "#6ba95b")).surface(0.15f); ball(r, x, -y, r * 0.2f - 4f, 12); ball(r * 0.7f, x + r * 0.95f, -y - r * 0.4f, -4f, 12) }
        val gap = (slotY + slotH + ringT - half) / 2f
        for (i in 0..places) bush(if (i == 0) lanes[0] - placeGap() / 2f else lanes[i - 1] + placeGap() / 2f, gap, i)
        for (i in -3..8) { bush(-70f - (i * 7 % 3) * 9f, deep * (i + 3) / 11f + 130f, i); bush(790f + (i * 5 % 3) * 9f, deep * (i + 3) / 11f + 130f, i + 1) }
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
        val u = cs; val len = maxOf(b.w, b.h)
        val (sx, sy) = shapes.seat(len, b.seats, h.seat)
        val k = h.t.coerceIn(0f, 1f)
        val e = k * k * (3f - 2f * k)
        val tx = placeX(h.slot) + sx * u; val ty = slotY + slotH / 2f - sy * u
        val x0 = queueX(0f)
        shapes.pill(s, x0 + (tx - x0) * e, queueY + (ty - queueY) * e, 7f + (0.19f * u - 7f) * e + sin(k * 3.1416f) * 74f, 19f + (0.115f * u - 19f) * e, COLORS[b.color], 1f + 0.16f * sin(k * 3.1416f))
    }

    // ---------- the waiting places ----------
    /** Places that can still be bought. */
    private val closed get() = if (api.placePrice <= 0) 0 else BusCfg.MORE - (game.slots.size - cfg.slots)
    private val places get() = maxOf(2, cfg.slots + (if (api.placePrice > 0) BusCfg.MORE else 0))
    /** The places stand as far apart as the road below them is wide, so that its two sides lead straight into the outer ones. */
    private fun placeGap() = (ringR - ringL) / (places - 1)
    private fun placeX(i: Int) = ringL + i * placeGap()
    private fun placeW() = minOf(placeGap() - 10f, maxOf(cs * 1.2f, 84f))

    private fun drawSlots(s: Solid) {
        for (i in 0 until game.slots.size + closed) shapes.pad(s, placeX(i), slotY + slotH / 2f, placeW(), slotH, if (i < game.slots.size) PLACE else SHUT, 0f)
        for (i in game.slots.indices) {
            val b = game.slots[i]
            if (b != null && arriving.none { it.bus === b }) {
                val boarding = hops.count { it.bus === b }
                val seen = parked.getOrPut(b.id) { t }
                val shake = hops.filter { it.bus === b }.maxOfOrNull { it.t } ?: 0f
                shapes.bus(s, placeX(i), slotY + slotH / 2f, cs, 0f, maxOf(b.w, b.h), b.seats, COLORS[b.color], game.taken(b.id) - boarding,
                    ease((t - seen) / 0.22f), lean = if (shake > 0.8f) -1.5f * sin((shake - 0.8f) * 15.7f) else 0f)
            }
        }
    }
    /** When a bus reached its place: its roof comes off then. */
    private val parked = HashMap<Int, Float>()

    /** The flat things over the picture: locks and prices, how many more wait. */
    private fun overlay(ui: Ui, s: Solid) {
        for (i in game.slots.size until game.slots.size + closed) {
            val a = s.project(placeX(i) - placeW() / 2f, slotY); val b = s.project(placeX(i) + placeW() / 2f, slotY + slotH)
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

    /** A way through the given points, with corners (right angles) rounded as far as `round` and the neighbouring points allow. */
    private class Way(round: Float, vararg c: Float) {
        private val p: FloatArray
        private val at: FloatArray
        val long get() = at.last()
        private val out = FloatArray(2)
        init {
            val q = ArrayList<Float>()
            val n = c.size / 2
            for (i in 0 until n) {
                val x = c[2 * i]; val y = c[2 * i + 1]
                if (i == 0 || i == n - 1) { q.add(x); q.add(y); continue }
                val ax = x - c[2 * i - 2]; val ay = y - c[2 * i - 1]; val bx = c[2 * i + 2] - x; val by = c[2 * i + 3] - y
                val la = kotlin.math.hypot(ax, ay); val lb = kotlin.math.hypot(bx, by)
                if (la < 0.5f || lb < 0.5f || kotlin.math.abs(ax * bx + ay * by) > 0.02f * la * lb) { q.add(x); q.add(y); continue }
                val r = minOf(round, if (i == 1) la else la / 2f, if (i == n - 2) lb else lb / 2f)
                for (k in 0..10) { val w = 1.5708f * k / 10f; val u = r * (1f - sin(w)); val v = r * (1f - kotlin.math.cos(w))
                    q.add(x - ax / la * u + bx / lb * v); q.add(y - ay / la * u + by / lb * v) }
            }
            p = q.toFloatArray()
            at = FloatArray(p.size / 2)
            for (i in 1 until at.size) at[i] = at[i - 1] + kotlin.math.hypot(p[2 * i] - p[2 * i - 2], p[2 * i + 1] - p[2 * i - 1])
        }
        private fun place(d: Float) {
            val x = d.coerceIn(0f, at.last())
            var i = 1; while (i < at.size - 1 && at[i] < x) i++
            val k = (x - at[i - 1]) / maxOf(1e-4f, at[i] - at[i - 1])
            out[0] = p[2 * i - 2] + (p[2 * i] - p[2 * i - 2]) * k; out[1] = p[2 * i - 1] + (p[2 * i + 1] - p[2 * i - 1]) * k
        }
        /** Both axles, `base` apart, stay on the way, so the bus turns as a bus does: its middle and its turn when the back one has come `d` far. */
        fun bus(d: Float, base: Float, to: FloatArray) {
            place(d + base); val fx = out[0]; val fy = out[1]
            place(d); val bx = out[0]; val by = out[1]
            to[0] = (fx + bx) / 2f; to[1] = (fy + by) / 2f
            to[2] = Math.toDegrees(kotlin.math.atan2(-(fy - by).toDouble(), (fx - bx).toDouble())).toFloat() - 90f
        }
    }
    private val spotA = FloatArray(3)
    private val spotB = FloatArray(3)

    private val longest = puzzle.buses.maxOf { maxOf(it.w, it.h) }
    /** How far the road lies from the lot, in cells: a bus must be out of its row before its back swings round. */
    private val aside = if (longest > 2) 2.1f else 1.05f
    private fun long(b: Bus) = maxOf(b.w, b.h)
    private fun axle(b: Bus) = (if (long(b) > 2) 1.2f else 0.68f) * cs
    private fun bend(b: Bus) = (if (long(b) > 2) 1f else 0.7f) * cs

    /** Ahead out of the lot, along the road round it, and up into its place. */
    private fun wayIn(d: Drive): Way = d.way ?: run {
        val b = d.bus; val a = axle(b)
        val x = midX(b); val y = midY(b); val x0 = x - aheadX[b.dir] * a; val y0 = y - aheadY[b.dir] * a
        val px = placeX(d.slot); val py = slotY + slotH / 2f - a
        fun side(x1: Float, vararg first: Float) = if (kotlin.math.abs(x1 - px) < 1f) Way(bend(b), *first, px, py) else Way(bend(b), *first, x1, ringT, px, ringT, px, py)
        when (b.dir) {
            1 -> side(ringR, x0, y0, ringR, y)
            3 -> side(ringL, x0, y0, ringL, y)
            2 -> { val r = if (ringR - x + ringR - px < x - ringL + px - ringL) ringR else ringL; side(r, x0, y0, x, ringB, r, ringB) }
            else -> if (kotlin.math.abs(x - px) >= 2f * bend(b)) Way(bend(b), x0, y0, x, ringT, px, ringT, px, py)
            else {
                // the place is nearly straight ahead: one soft sway over the road
                val from = lotY - 0.3f * cs * (long(b) - 1); val to = slotY + slotH / 2f
                val p = FloatArray(4 + 2 * 21)
                p[0] = x0; p[1] = y0
                for (i in 0..20) { val u = i / 20f; p[2 + 2 * i] = x + (px - x) * Kit.smooth(u); p[3 + 2 * i] = from + (to - from) * u }
                p[44] = px; p[45] = py
                Way(0f, *p)
            }
        }
    }.also { d.way = it }

    /** Out of its place to the front and away along the far road, all to the same side. */
    private fun wayOut(d: Drive): Way = d.way ?: run {
        val x = placeX(d.slot)
        Way(bend(d.bus), x, slotY + slotH / 2f + axle(d.bus), x, exitY, -6f * cs, exitY)
    }.also { d.way = it }

    private fun way(d: Drive, out: Boolean) = if (out) wayOut(d) else wayIn(d)
    /** How far it drives in all. */
    private fun end(d: Drive, out: Boolean) = way(d, out).long - 2f * axle(d.bus)
    /** Where a bus is after `at` of its way: x, y, turn. */
    private fun pose(d: Drive, out: Boolean, at: Float, to: FloatArray) = way(d, out).bus(at, 2f * axle(d.bus), to)

    /** Would bus `d`, `at` along its way, touch bus `o` anywhere on the rest of its way? */
    private fun meets(d: Drive, out: Boolean, at: Float, o: Drive, oOut: Boolean): Boolean {
        pose(d, out, at, spotA)
        // two rectangles, a little larger than the buses: they are apart when a line along a side of one of them parts them
        val w = 0.45f * cs; val l = (long(d.bus) / 2f - 0.01f) * cs; val m = (long(o.bus) / 2f - 0.01f) * cs
        val a = Math.toRadians(spotA[2].toDouble()); val ax = -sin(a).toFloat(); val ay = -kotlin.math.cos(a).toFloat()
        val end = end(o, oOut)
        var k = o.d
        while (true) {
            pose(o, oOut, minOf(k, end), spotB)
            val x = spotB[0] - spotA[0]; val y = spotB[1] - spotA[1]
            if (kotlin.math.hypot(x, y) < l + m + cs) {
                val b = Math.toRadians(spotB[2].toDouble()); val bx = -sin(b).toFloat(); val by = -kotlin.math.cos(b).toFloat()
                val c = kotlin.math.abs(ax * bx + ay * by); val n = kotlin.math.abs(ax * by - ay * bx)
                if (kotlin.math.abs(x * ax + y * ay) < l + m * c + w * n && kotlin.math.abs(x * ay - y * ax) < w + m * n + w * c &&
                    kotlin.math.abs(x * bx + y * by) < m + l * c + w * n && kotlin.math.abs(x * by - y * bx) < w + l * n + w * c) return true
            }
            if (k >= end) return false
            k += cs * 0.2f
        }
    }

    /**
     * The traffic rule: whoever set off first has the right of way. A bus only drives on as far as it cannot get in the way of those before it, on all the rest of
     * their ways; so nobody drives into anybody, and nobody waits for a bus that waits for him.
     */
    private fun traffic(dt: Float) {
        val step = minOf(dt, 0.04f)
        val brake = 34f * cs
        fun drive(d: Drive, out: Boolean, before: (Float) -> Boolean) {
            val end = end(d, out)
            // slower through the bends, and to a stop in its place
            pose(d, out, d.d, spotA); val h = spotA[2]
            pose(d, out, minOf(end, d.d + 0.5f * cs), spotA)
            val turn = kotlin.math.abs(((spotA[2] - h) % 360f + 540f) % 360f - 180f)
            var fast = (if (turn > 4f) 8.5f else 13f) * cs
            if (!out) fast = minOf(fast, kotlin.math.sqrt(1.6f * brake * (end - d.d)) + 0.6f * cs)
            // it brakes before the place where it would have to stop
            val blocked = before(minOf(end, d.d + d.v * d.v / (2f * brake) + 0.25f * cs))
            val want = if (blocked) 0f else fast
            d.v = if (want > d.v) minOf(want, d.v + 30f * cs * step) else maxOf(want, d.v - brake * 1.3f * step)
            val next = minOf(end, d.d + d.v * step)
            if (d.v > 0f && !(blocked && before(next))) d.d = next else d.v = 0f
            if (d.d >= end - 0.5f) d.done = true
        }
        for ((i, d) in leaving.withIndex()) {
            // the last passenger sits down and the roof closes
            if (hops.any { it.bus === d.bus }) continue
            d.t += dt
            if (d.t < 0.2f) continue
            // one after the other: the one before it must be on the road out, a bus length away
            if (i > 0 && d.d == 0f && leaving[i - 1].d < slotY + slotH / 2f - exitY + (long(leaving[i - 1].bus) / 2f + 1f) * cs) continue
            drive(d, true) { at -> (0 until i).any { meets(d, true, at, leaving[it], true) } }
        }
        for ((i, d) in arriving.withIndex()) {
            drive(d, false) { at -> leaving.any { meets(d, false, at, it, true) } || (0 until i).any { meets(d, false, at, arriving[it], false) } }
            if (d.done) { parked[d.bus.id] = t; api.sfx.tick() }
        }
        arriving.removeAll { it.done }
        for (d in leaving) if (d.done) parked.remove(d.bus.id)
        leaving.removeAll { it.done }
    }

    private fun drawArriving(s: Solid, d: Drive) {
        val b = d.bus
        pose(d, false, d.d, spotA)
        shapes.bus(s, spotA[0], spotA[1], cs, spotA[2], long(b), b.seats, COLORS[b.color], 0, 0f, lean = nod(d))
    }

    /** It waits for the last passenger, closes its roof and drives off. */
    private fun drawLeaving(s: Solid, d: Drive) {
        val b = d.bus
        pose(d, true, d.d, spotA)
        shapes.bus(s, spotA[0], spotA[1], cs, spotA[2], long(b), b.seats, COLORS[b.color], b.seats - hops.count { it.bus === b }, 1f - ease(d.t / 0.2f), lean = nod(d))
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
        private const val ROW = 16
        private const val SHOWN = 32
        /** Half the width of a road, how far the road round the lot reaches beyond its middle line, and the grass between it and the places; in cells. */
        private const val LANE = 0.62f
        private const val EDGE = 0.66f
        private const val GAP = 1.15f
        /** Where the pavement of the queue ends. */
        private const val KERB = 104f
        private const val HOP = 0.32f
        private const val TILT = 26f
        private val PLACE = Pal.hex("#5d6675")
        private val SHUT = Pal.hex("#434a56")
        private const val BOARD = 0.09f
        private val COLORS = listOf("#e8505b", "#3f8fe8", "#44b86a", "#f2b625", "#9b62d6", "#ef7fb8").map { Pal.hex(it) }
    }
}
