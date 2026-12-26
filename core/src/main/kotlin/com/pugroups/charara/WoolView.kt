package com.pugroups.charara

import com.pugroups.charara.logic.Trail
import com.pugroups.charara.logic.Kept
import com.pugroups.charara.logic.Keep
import com.pugroups.charara.logic.J
import com.badlogic.gdx.graphics.Color
import com.pugroups.charara.logic.WoolCfg
import com.pugroups.charara.logic.WoolGame
import com.pugroups.charara.logic.WoolGen
import com.pugroups.charara.logic.WoolMove
import com.pugroups.charara.logic.WoolPart
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * A knitted thing that can be turned. A tapped piece is unravelled: its thread runs to the open box of its colour, or to a spare
 * peg, and what lies beneath comes out. A box with three balls closes and the next one comes.
 */
class WoolView(private val api: GameApi, private val cfg: WoolCfg) : GameView() {
    private val puzzle = WoolGen.make(cfg)
    private var game = WoolGame(puzzle)
    /** What is on the screen: the game as it was before the thread that is running. */
    private var shown = game.copy()
    private val meshes = puzzle.parts.map { Mesh(it) }
    private var t = 0f
    private var hints = 0
    private var hint = -1
    private var hintAt = -10f
    private var startAt = 0f
    private var finishAt = -1f
    private var over = false
    private var move: WoolMove? = null
    private var movedAt = 0f
    /** Pieces tapped while a thread was running. */
    private val next = ArrayList<Int>()
    private var jamPart = -1; private var jamAt = -10f
    private val cameAt = FloatArray(WoolCfg.OPEN) { 0f }
    /** Balls on their way from the spare pegs to a new box: colour, from peg, to place, to peg. */
    private var hops: List<IntArray> = emptyList()
    private var hopAt = -10f
    private val bits = Bits()
    private var spin = view()
    private var swingX = 0f; private var swingY = 0f
    private var lastX = 0f; private var lastY = 0f; private var dragged = false

    private val trail = Trail()

    init {
        api.title(api.level.name)
        api.enableHint(true)
    }

    /** Pegs that can still be bought. */
    private val closed get() = if (api.placePrice <= 0) 0 else WoolCfg.MORE - (game.pegs - WoolCfg.PEGS)
    private fun more() { game.pegs++; shown.pegs++ }

    private fun view() = Spin(-0.35f, 0.22f)

    private fun restart() {
        game = WoolGame(puzzle); shown = game.copy()
        move = null; next.clear(); hops = emptyList(); bits.clear()
        over = false; finishAt = -1f; hint = -1; startAt = t; spin = view(); swingX = 0f; swingY = 0f
        cameAt.fill(t); trail.clear()
        api.sfx.swap()
    }

    private fun tap(part: Int) {
        if (over) return
        if (move != null) { if (next.size < 3) next.add(part); return }
        val m = game.tap(part)
        if (m == null) {
            if (game.color(part) < 0) return
            jamPart = part; jamAt = t
            api.sfx.jam()
            api.toast("لا مكان لهذا الخيط: الأوتاد ممتلئة.")
            return
        }
        if (hint == part) hint = -1
        move = m; movedAt = t
        trail.add(game.keep())
        api.sfx.swap()
    }

    /** The thread has arrived and any full box has closed: the screen catches up with the game. */
    private fun settle(m: WoolMove) {
        val old = shown
        shown = game.copy()
        if (m.done.isNotEmpty()) {
            for (b in shown.open.indices) if (shown.open[b] != old.open[b]) cameAt[b] = t
            // which of the waiting balls went into the new boxes
            val stay = ArrayList(shown.waiting)
            val into = IntArray(WoolCfg.OPEN)
            hops = old.waiting.mapIndexedNotNull { peg, c ->
                if (stay.remove(c as Any)) null else shown.boxFor(c).let { b -> if (b < 0) null else intArrayOf(c, peg, b, into[b]++) }
            }
            hopAt = t
        }
        move = null
        if (game.won) { over = true; finishAt = t + 0.9f; api.sfx.win() }
        else if (game.lost) { over = true; finishAt = t + 0.7f }
        else while (next.isNotEmpty() && move == null) { val p = next.removeAt(0); if (game.color(p) >= 0) tap(p) }
    }

    override fun keep(lost: Boolean): Kept = from(trail, lost, hints, game::good)
    override fun resume(j: J) {
        game.resume(j)
        shown = game.copy()
        hints = j["hn"].int
        trail.add(game.keep())
    }

    override fun hint(): Boolean {
        if (over || move != null) return false
        val way = game.solve() ?: run { api.toast("لا مخرج من هنا بهذه الأوتاد. افتح وتدًا أو ابدأ من جديد."); return false }
        hint = way[0]; hintAt = t; hints++
        // turn it so that the piece can be seen
        if (meshes[hint].part.z < -0.05f || meshes[hint].part.x != 0f) spin = Spin(if (meshes[hint].part.z < 0f) 2.8f else -0.35f, 0.22f)
        api.sfx.chime()
        return true
    }

    override fun demo(stage: Int) {
        startAt = t - 10f; cameAt.fill(-10f)
        if (stage == 2) {
            while (!game.lost && !game.won) { val p = meshes.indices.firstOrNull { game.color(it) >= 0 && game.boxFor(game.color(it)) < 0 } ?: meshes.indices.first { game.color(it) >= 0 }; game.tap(p) ?: break }
            shown = game.copy()
            if (game.lost) { over = true; finishAt = t + 0.3f }
        } else if (stage == 0) hint() else {
            for (p in puzzle.solution.take(puzzle.solution.size / 2)) game.tap(p)
            shown = game.copy()
            for (p in meshes.indices) if (game.color(p) >= 0 && meshes[p].part.x == 0f) { tap(p); movedAt = t - 0.1f; break }
        }
    }

    /** The body of a part as rings of points; the profile runs from the middle of its foot round the outside to the middle of its top. */
    private class Mesh(val part: WoolPart) {
        val r: FloatArray; val y: FloatArray
        val around = maxOf(16, (6.283f * (maxOf(part.r0, part.r1) + part.belly) / 0.115f).toInt())
        init {
            val rs = ArrayList<Float>(); val ys = ArrayList<Float>()
            fun cap(rad: Float, at: Float, out: Boolean) {
                val k = (rad / 0.16f).toInt()
                for (i in 0..k) { val u = if (out) i / (k + 1f) else 1f - (i + 1) / (k + 1f); rs.add(rad * u); ys.add(at) }
            }
            if (part.r0 > 0.04f) cap(part.r0, part.y0, true)
            val rows = maxOf(5, ((part.y1 - part.y0) / 0.075f).toInt())
            for (i in 0..rows) {
                val u = i.toFloat() / rows
                rs.add(part.r0 + (part.r1 - part.r0) * u + part.belly * sqrt(maxOf(0f, 4f * u * (1f - u)))); ys.add(part.y0 + (part.y1 - part.y0) * u)
            }
            if (part.r1 > 0.04f) cap(part.r1, part.y1, false)
            r = rs.toFloatArray(); y = ys.toFloatArray()
        }
        val rows get() = r.size - 1
    }

    /** One small patch of a piece, ready to be drawn. */
    private class Patch(val q: FloatArray, val c: Color, val dark: Color, val near: Float, val part: Int)

    override fun draw(ui: Ui, dt: Float, top: Float) {
        t += dt
        if (finishAt in 0f..t) {
            finishAt = -1f
            if (game.won) { val help = hints + game.pegs - WoolCfg.PEGS; api.win(if (help == 0) 3 else if (help <= 2) 2 else 1, "كل خيط في صندوقه.") }
            else api.ranOut(game.rescue(closed), "وتد", "وتدان", "امتلأت الأوتاد ولا صندوق للخيوط الباقية.") { more(); over = false }
        }
        api.pill("${shown.done}/${game.total}")

        val barH = 108f
        val areaTop = top + 14f
        val areaH = ui.h - barH - 14f - areaTop
        ui.rrect(14f, areaTop, 692f, areaH, 28f, Pal.hex("#a9cfe0"))
        ui.gradV(14f, areaTop + 40f, 692f, areaH * 0.5f, Pal.hex("#a9cfe0"), Pal.hex("#c9e2ec"))
        ui.gradV(14f, areaTop + 40f + areaH * 0.5f, 692f, areaH * 0.5f - 68f, Pal.hex("#c9e2ec"), Pal.hex("#a9cfe0"))

        val boxY = areaTop + 92f
        val pegY = areaTop + 212f
        fun boxX(b: Int) = Ui.DW / 2f + (b - (WoolCfg.OPEN - 1) / 2f) * 176f
        fun pegX(k: Int) = Ui.DW / 2f + (k - (game.pegs + closed - 1) / 2f) * 92f
        fun ballX(b: Int, k: Int) = boxX(b) + (if (k == 0) 0f else if (k == 1) -30f else 30f)
        fun ballY(k: Int) = boxY + (if (k == 0) -24f else 22f)

        // the running thread and what follows it
        val m = move
        val run = if (m == null) 0f else ((t - movedAt) / THREAD).coerceIn(0f, 1f)
        val shut = if (m == null || m.done.isEmpty()) 0f else ((t - movedAt - THREAD) / SHUT).coerceIn(0f, 1f)

        // the knitted thing
        val threads = pieces(ui, dt, areaTop + 262f, areaTop + areaH, m, run)

        // the boxes
        for (b in 0 until WoolCfg.OPEN) {
            if (shown.open[b] < 0) continue
            val closing = if (m != null && b == m.box) shut else 0f
            val come = ease((t - cameAt[b]) / 0.3f)
            val up = ease((closing - 0.45f) / 0.55f)
            if (up >= 1f) continue
            val c = COLORS[puzzle.queue[shown.open[b]] % COLORS.size]
            val k = (0.6f + 0.4f * come) * (1f - 0.35f * up)
            val y = boxY - (1f - come) * 50f - up * 70f
            box(ui, boxX(b), y, k, c, come * (1f - up))
            if (closing < 0.25f) for (g in 0 until WoolCfg.BOX) {
                val dx = (ballX(b, g) - boxX(b)) * k; val dy = (ballY(g) - boxY) * k
                peg(ui, boxX(b) + dx, y + dy, 0.8f * k, come)
                val hop = hops.any { it[2] == b && it[3] == g } && t - hopAt < HOP
                if (g < shown.filled[b] && !hop) ball(ui, boxX(b) + dx, y + dy, 21f * k, c, 1f)
                else if (m != null && b == m.box && g == m.peg) ball(ui, boxX(b) + dx, y + dy, 21f * k * run, c, 1f)
            }
            if (closing > 0f) { val lid = ease(closing / 0.4f); ui.rrect(boxX(b) - 52f * k, y - 50f * k, 104f * k, 100f * k * lid, 26f * k * lid, mix(c, Pal.WHITE, 0.2f), 1f - up) }
            if (up > 0f && t - puffAt > 0.5f) { puffAt = t; bits.burst(boxX(b), boxY, Pal.WHITE, 14, 210f, 9f, 80f); api.sfx.chime() }
        }
        for (g in game.pegs until game.pegs + closed) {
            closedPlace(ui, pegX(g), pegY, 76f, 76f, 24f, api.placePrice, Pal.hex("#7fa6b8"))
            if (!over && move == null && ui.tapped(pegX(g) - 44f, pegY - 44f, 88f, 88f)) api.offerPlace("وتد") { more() }
        }
        for (g in 0 until game.pegs) {
            peg(ui, pegX(g), pegY, 1f, 1f)
            if (g < shown.waiting.size) ball(ui, pegX(g), pegY - 6f, 24f, COLORS[shown.waiting[g] % COLORS.size], 1f)
            else if (m != null && m.box < 0 && g == m.peg) ball(ui, pegX(g), pegY - 6f, 24f * run, COLORS[m.color % COLORS.size], 1f)
        }
        val hop = ease((t - hopAt) / HOP)
        if (hop < 1f) for (h in hops) {
            val x = pegX(h[1]) + (ballX(h[2], h[3]) - pegX(h[1])) * hop; val y = pegY + (ballY(h[3]) - pegY) * hop - sin(hop * 3.14f) * 40f
            ball(ui, x, y, 22f, COLORS[h[0] % COLORS.size], 1f)
        }

        // the thread swings between the piece and its ball
        if (m != null && run < 1f && threads != null) {
            val ex = if (m.box >= 0) ballX(m.box, m.peg) else pegX(m.peg)
            val ey = if (m.box >= 0) ballY(m.peg) else pegY - 6f
            val c = COLORS[m.color % COLORS.size]
            val out = minOf(1f, run * 6f)
            val back = maxOf(0f, run * 6f - 5f)
            var px = 0f; var py = 0f
            for (i in 0..26) {
                val u = back + (out - back) * i / 26f
                val sway = sin(u * 3.1416f) * (26f * sin(u * 5f + t * 9f) + 34f)
                val x = threads[0] + (ex - threads[0]) * u + sway
                val y = threads[1] + (ey - threads[1]) * u
                if (i > 0) { ui.line(px, py + 1.5f, x, y + 1.5f, 7f, mix(c, Pal.BLACK, 0.3f)); ui.line(px, py, x, y, 5f, mix(c, Pal.WHITE, 0.2f)); ui.circle(x, y, 2.5f, mix(c, Pal.WHITE, 0.2f)) }
                px = x; py = y
            }
        }
        if (m != null && run >= 1f && (m.done.isEmpty() || shut >= 1f)) settle(m)
        bits.draw(ui, dt)

        val by = ui.h - barH
        ui.rect(-ui.ox, by, ui.w, barH, Pal.PANEL)
        ui.rect(-ui.ox, by, ui.w, 2f, Pal.LINE)
        if (ui.button(24f, by + 14f, 210f, 80f, "من جديد", false, !over, icon = "restart")) restart()
        ui.text("اسحب للتدوير واضغط على الخيط", 696f, by + 54f, 26f, Pal.MUTED, Al.R, Fonts.MED)
    }

    private var puffAt = -10f

    /** Turns and draws the thing; returns where the running thread leaves it. */
    private fun pieces(ui: Ui, dt: Float, y0: Float, y1: Float, m: WoolMove?, run: Float): FloatArray? {
        spin.cx = Ui.DW / 2f; spin.cy = (y0 + y1) / 2f
        spin.scale = minOf((y1 - y0) / 2.95f, 250f); spin.eye = 7f
        val p = ui.ptr
        if (ui.enabled && p.pressed && p.y > y0 && p.y < y1) { dragged = true; lastX = p.x; lastY = p.y; swingX = 0f; swingY = 0f }
        if (dragged && p.down) {
            val dx = (p.x - lastX) * 0.009f; val dy = (p.y - lastY) * 0.009f
            spin.turn(dx, dy)
            swingX = dx / maxOf(dt, 0.004f); swingY = dy / maxOf(dt, 0.004f)
            lastX = p.x; lastY = p.y
        } else {
            dragged = false
            spin.turn(swingX * dt, swingY * dt)
            val k = maxOf(0f, 1f - 5f * dt)
            swingX *= k; swingY *= k
        }
        if (t - hintAt > 5f) hint = -1

        val patches = ArrayList<Patch>()
        var end: FloatArray? = null
        val come = ease((t - startAt) / 0.5f)
        for ((k, mesh) in meshes.withIndex()) {
            val outer = shown.color(k)
            if (outer < 0) continue
            val running = m != null && m.part == k
            val inner = if (running) puzzle.layers[k].getOrElse(shown.peeled[k] + 1) { -1 } else -1
            val n = mesh.around
            val cut = if (running) run * mesh.rows * n else -1f
            var shake = 0f
            if (k == jamPart && t - jamAt < 0.35f) shake = sin((t - jamAt) * 50f) * 0.03f * (1f - (t - jamAt) / 0.35f)
            val glow = if (k == hint) 0.5f + 0.5f * sin((t - hintAt) * 9f) else if (running) 0.35f * (1f - run) else 0f
            // the points of all rings, for the outer layer and the one beneath
            for (layer in 0..1) {
                val color = if (layer == 0) outer else inner
                if (color < 0) continue
                val shrink = come * (1f - (shown.peeled[k] + layer) * 0.025f)
                val sx = FloatArray((mesh.rows + 1) * n); val sy = FloatArray(sx.size); val sz = FloatArray(sx.size)
                for (i in 0..mesh.rows) for (j in 0 until n) {
                    val a = j * 6.2832f / n
                    spin.project(mesh.part.x + shake + sin(a) * mesh.r[i] * shrink, mesh.y[i], mesh.part.z + cos(a) * mesh.r[i] * shrink)
                    val o = i * n + j
                    sx[o] = spin.sx; sy[o] = spin.sy; sz[o] = spin.sz
                }
                for (i in 0 until mesh.rows) {
                    // rows are unravelled from the top down
                    val fromTop = (mesh.rows - 1 - i) * n
                    val dr = mesh.r[i + 1] - mesh.r[i]; val dy = mesh.y[i + 1] - mesh.y[i]
                    val l = maxOf(1e-4f, hypot(dr, dy))
                    for (j in 0 until n) {
                        val isGone = running && fromTop + j < cut
                        if (isGone != (layer == 1)) continue
                        val a = i * n + j; val b = i * n + (j + 1) % n; val c = b + n; val d = a + n
                        val q = floatArrayOf(sx[a], sy[a], sx[b], sy[b], sx[c], sy[c], sx[d], sy[d])
                        // anticlockwise on the screen (y down) is the outside
                        val turn = (q[4] - q[0]) * (q[7] - q[3]) - (q[5] - q[1]) * (q[6] - q[2])
                        if (turn >= 0f) continue
                        val g = (j + 0.5f) * 6.2832f / n
                        val nx = sin(g) * dy / l; val ny = -dr / l; val nz = cos(g) * dy / l
                        val lit = (0.52f + 0.34f * spin.y(nx, ny, nz) + 0.3f * spin.z(nx, ny, nz) - 0.12f * spin.x(nx, ny, nz)).coerceIn(0f, 1f)
                        val s = SHADES[color % COLORS.size]
                        val z = (lit * (s.size - 1)).toInt()
                        val col = if (glow > 0f) mix(s[z], Pal.WHITE, glow * 0.6f) else s[z]
                        patches.add(Patch(q, col, s[maxOf(0, z - 5)], (sz[a] + sz[b] + sz[c] + sz[d]) / 4f, k))
                    }
                }
                if (running && layer == 0) {
                    val at = minOf(mesh.rows * n - 1, cut.toInt())
                    val i = mesh.rows - 1 - at / n; val j = at % n
                    end = floatArrayOf(sx[i * n + j], sy[i * n + j])
                }
            }
        }
        patches.sortBy { it.near }
        for (s in patches) {
            val q = s.q
            ui.quad(q[0], q[1], q[2], q[3], q[4], q[5], q[6], q[7], s.c, s.c, s.c, s.c)
            // the stitch: a small V
            val mx = (q[0] + q[2]) / 2f; val my = (q[1] + q[3]) / 2f
            val w = maxOf(1f, spin.scale * 0.008f)
            ui.line(q[6] + (q[0] - q[6]) * 0.35f, q[7] + (q[1] - q[7]) * 0.35f, mx, my, w, s.dark, 0.75f)
            ui.line(q[4] + (q[2] - q[4]) * 0.35f, q[5] + (q[3] - q[5]) * 0.35f, mx, my, w, s.dark, 0.75f)
        }
        if (ui.enabled && !over && p.tap && p.tapY > y0 && p.tapY < y1) patches.lastOrNull { inQuad(it.q, p.tapX, p.tapY) }?.let { tap(it.part) }
        return end
    }

    /** An open box in the colour of its wool, with a pale inside. */
    private fun box(ui: Ui, x: Float, y: Float, k: Float, c: Color, a: Float) {
        ui.rrect(x - 74f * k, y - 62f * k, 148f * k, 142f * k, 34f * k, Pal.BLACK, 0.14f * a)
        ui.rrect(x - 74f * k, y - 68f * k, 148f * k, 142f * k, 34f * k, mix(c, Pal.BLACK, 0.25f), a)
        ui.rrect(x - 74f * k, y - 72f * k, 148f * k, 138f * k, 34f * k, c, a)
        // stitches round the rim
        val seam = mix(c, Pal.WHITE, 0.45f)
        for (i in 0 until 9) {
            val u = x + (i - 4) * 13f * k
            ui.rrect(u - 4f * k, y - 65f * k, 8f * k, 4f * k, 2f * k, seam, a); ui.rrect(u - 4f * k, y + 55f * k, 8f * k, 4f * k, 2f * k, seam, a)
            val v = y + ((i - 4) * 12f - 3f) * k
            ui.rrect(x - 67f * k, v - 4f * k, 4f * k, 8f * k, 2f * k, seam, a); ui.rrect(x + 63f * k, v - 4f * k, 4f * k, 8f * k, 2f * k, seam, a)
        }
        ui.rrect(x - 54f * k, y - 52f * k, 108f * k, 100f * k, 26f * k, mix(c, Pal.BLACK, 0.3f), a)
        ui.rrect(x - 52f * k, y - 48f * k, 104f * k, 96f * k, 24f * k, Pal.hex("#f3f6f8"), a)
    }

    /** A white spool peg. */
    private fun peg(ui: Ui, x: Float, y: Float, k: Float, a: Float) {
        ui.ellipse(x, y + 17f * k, 23f * k, 10f * k, Pal.hex("#8fa9b6"), 0.5f * a)
        ui.ellipse(x, y + 13f * k, 22f * k, 10f * k, Pal.hex("#e8eef2"), a)
        ui.rrect(x - 8f * k, y - 18f * k, 16f * k, 32f * k, 7f * k, Pal.hex("#b7c6cf"), a)
        ui.rrect(x - 8f * k, y - 18f * k, 10f * k, 32f * k, 5f * k, Pal.hex("#f7fafb"), a)
    }

    private fun ball(ui: Ui, x: Float, y: Float, r: Float, c: Color, a: Float) {
        if (r < 1f) return
        ui.circle(x, y + r * 0.14f, r, mix(c, Pal.BLACK, 0.35f), a)
        ui.circle(x, y, r, c, a)
        val dark = mix(c, Pal.BLACK, 0.24f); val pale = mix(c, Pal.WHITE, 0.4f)
        for (i in -2..2) {
            val o = i * r * 0.34f
            val h = sqrt(maxOf(0f, r * r * 0.92f - o * o))
            ui.line(x + o * 0.8f - h * 0.6f, y + o * 0.8f + h * 0.6f, x + o * 0.8f + h * 0.6f, y + o * 0.8f - h * 0.6f, r * 0.09f, if (i < 0) pale else dark, a)
        }
    }

    companion object {
        private const val THREAD = 0.6f
        private const val SHUT = 0.55f
        private const val HOP = 0.4f
        private val COLORS: List<Color> = listOf("#4fdcd0", "#f0a040", "#f2768c", "#35ad5c", "#f3d04a", "#a47be6", "#4d8cea").map { Pal.hex(it) }
        private val SHADES: List<List<Color>> = COLORS.map { c -> (0..15).map { if (it < 9) mix(mix(c, Pal.BLACK, 0.48f), c, it / 9f) else mix(c, Pal.WHITE, (it - 9) / 6f * 0.28f) } }
    }
}
