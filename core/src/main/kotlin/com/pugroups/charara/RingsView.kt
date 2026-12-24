package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.pugroups.charara.logic.Ring
import com.pugroups.charara.logic.RingCfg
import com.pugroups.charara.logic.RingDirs
import com.pugroups.charara.logic.RingGame
import com.pugroups.charara.logic.RingGen
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Linked rings: dragging a ring round turns it either way, tapping it turns it a quarter to the right. A clip comes off a ring when the gap reaches it, and a ring with nothing
 * left on it falls away. Rings that hold others, and loose rods in the way, decide the order.
 */
class RingsView(private val api: GameApi, private val cfg: RingCfg) : GameView() {
    private val puzzle = RingGen.make(cfg)
    private var game = RingGame(puzzle)
    private val x0r = puzzle.rings.minOf { it.x }
    private val x1 = puzzle.rings.maxOf { it.x }
    private val y0r = puzzle.rings.minOf { it.y }
    private val y1 = puzzle.rings.maxOf { it.y }
    private var t = 0f
    private var taps = 0
    private var hints = 0
    private var finishAt = -1f
    private var over = false
    private var hintId = -1
    private var hintAt = -10f
    private var bumpId = -1
    private var bumpAt = -10f
    private val turnAt = HashMap<Int, Float>()
    private val turnBy = HashMap<Int, Int>()
    /** The ring under the finger, the angle the finger was last seen at and how far it has gone round since the last quarter. */
    private var grab = -1
    private var grabAngle = 0f
    private var grabbed = 0f
    private var hintBy = 1
    private val fallAt = HashMap<Int, Float>()

    init {
        api.title(api.level.name)
        api.enableHint(true)
    }

    private fun restart() {
        game = RingGame(puzzle)
        taps = 0; over = false; finishAt = -1f; hintId = -1; grab = -1
        turnAt.clear(); fallAt.clear()
        api.sfx.swap()
    }

    private fun turnRing(id: Int, by: Int) {
        if (over || id < 0 || !game.present(id)) return
        val before = puzzle.rings.filter { game.present(it.id) }.map { it.id }
        val off = game.turn(id, by)
        if (off == null) {
            bumpId = id; bumpAt = t
            api.sfx.jam()
            api.toast(if (puzzle.rings[id].hub || game.holds(id)) "هذه الحلقة تمسك غيرها، حرّر ما تمسكه أولاً." else "قضيب سائب يمنعها من هذا الاتجاه.", 1.8f)
            return
        }
        taps++
        turnAt[id] = t; turnBy[id] = by
        hintId = -1
        for (r in before) if (!game.present(r)) fallAt[r] = t
        if (off.isEmpty()) api.sfx.swap() else api.sfx.chime()
        if (game.won) { over = true; finishAt = t + 1.2f; api.sfx.win() }
    }

    override fun hint(): Boolean {
        if (over) return false
        val path = game.solve()
        if (path == null || path.isEmpty()) { api.toast("انسدّ الطريق، ابدأ من جديد."); return false }
        hintId = path[0].id; hintBy = path[0].by; hintAt = t; hints++
        api.sfx.chime()
        return true
    }

    override fun demo(stage: Int) {
        if (stage == 0) hint()
        else for (m in puzzle.solution.take(puzzle.solution.size / 2)) turnRing(m.id, m.by)
    }

    override fun draw(ui: Ui, dt: Float, top: Float) {
        t += dt
        if (finishAt in 0f..t) {
            finishAt = -1f
            val spare = taps - puzzle.solution.size
            val stars = if (hints == 0 && spare <= 3) 3 else if (hints <= 1 && spare <= 10) 2 else 1
            api.win(stars, "فككتَ كل الحلقات في $taps دورة.")
        }
        api.pill("الحلقات " + game.left)

        val barH = 108f
        val areaTop = top + 20f
        val areaH = ui.h - barH - 40f - areaTop
        ui.rrect(14f, areaTop, 692f, areaH + 20f, 30f, Pal.hex("#f6ead2"))
        // the patch of rings fills the board, with room at the sides for loose rods
        val cs = minOf(680f / (x1 - x0r + 1.4f), (areaH - 10f) / (y1 - y0r + 1.4f), 210f)
        val x0 = Ui.DW / 2f - cs * (x0r + x1) / 2f
        val y0 = areaTop + 10f + areaH / 2f - cs * (y0r + y1) / 2f
        fun cx(r: Ring) = x0 + r.x * cs
        fun cy(r: Ring) = y0 + r.y * cs
        val rad = cs * 0.34f
        val th = cs * 0.11f

        val p = ui.ptr
        fun ringAt(x: Float, y: Float) = puzzle.rings.firstOrNull {
            val dx = x - cx(it); val dy = y - cy(it)
            game.present(it.id) && dx * dx + dy * dy < cs * cs * 0.21f
        }?.id ?: -1
        if (ui.enabled && !over) {
            if (p.pressed) {
                grab = ringAt(p.x, p.y); grabbed = 0f
                if (grab >= 0) grabAngle = atan2(p.y - cy(puzzle.rings[grab]), p.x - cx(puzzle.rings[grab]))
            }
            if (grab >= 0 && p.down) {
                val now = atan2(p.y - cy(puzzle.rings[grab]), p.x - cx(puzzle.rings[grab]))
                var d = now - grabAngle
                if (d > PI) d -= (2 * PI).toFloat()
                if (d < -PI) d += (2 * PI).toFloat()
                grabAngle = now
                grabbed += d
                if (kotlin.math.abs(grabbed) > PI / 4) {
                    val by = if (grabbed > 0f) 1 else -1
                    val id = grab
                    grabbed -= by * (PI / 2).toFloat()
                    turnRing(id, by)
                    // a ring that is stopped or gone is let go
                    if (turnAt[id] != t || !game.present(id)) grab = -1
                }
            }
            if (p.tap) ringAt(p.tapX, p.tapY).let { if (it >= 0 && turnAt[it] != t) turnRing(it, 1) }
        }
        if (!p.down) grab = -1
        if (hintId >= 0 && t - hintAt > 4f) hintId = -1

        // rods first, under the rings: each has the colour of the ring it belongs to
        for ((i, l) in puzzle.links.withIndex()) {
            if (!game.on[i]) continue
            val a = puzzle.rings[l.holder]
            val b = puzzle.rings[l.held]
            val ux = RingDirs.DX[l.dir].toFloat()
            val uy = RingDirs.DY[l.dir].toFloat()
            rod(ui, cx(a) - ux * rad, cy(a) - uy * rad, cx(b) + ux * rad, cy(b) + uy * rad, th * 0.7f, color(a), 1f)
        }
        for (r in puzzle.rings) {
            val fall = fallAt[r.id]
            if (!game.present(r.id) && fall == null) continue
            val f = if (fall != null) ((t - fall) / 0.7f).coerceIn(0f, 1f) else 0f
            if (f >= 1f) continue
            val a = 1f - f
            val shake = if (r.id == bumpId && t - bumpAt < 0.4f) sin((t - bumpAt) * 45f) * 6f * (1f - (t - bumpAt) / 0.4f) else 0f
            val x = cx(r) + shake
            val y = cy(r) + f * f * cs * 2f
            val turn = turnAt[r.id]
            // the turn is shown from a quarter back to where the ring now stands
            val back = if (turn != null) (1f - Ease.outCubic(((t - turn) / 0.18f).coerceIn(0f, 1f))) * -90f * (turnBy[r.id] ?: 1) else 0f
            if (r.id == hintId) ui.circle(x, y, rad + th * 1.4f, Pal.GOLD, 0.6f + 0.3f * sin(t * 8f))
            if (r.id == hintId) ui.circle(x, y, rad - th, Pal.hex("#f6ead2"))
            val c = color(r)
            val gapDeg = if (r.hub) -1000f else game.gap[r.id] * 90f - 90f + back
            arc(ui, x + 3f, y + 6f, rad, th, Pal.BLACK, 0.16f * a, gapDeg)
            for (d in 0 until 4) if (game.hasRod(r.id, d)) {
                val ang = Math.toRadians((d * 90f - 90f + back).toDouble())
                val ux = cos(ang).toFloat(); val uy = sin(ang).toFloat()
                val ex = x + ux * cs * 0.6f; val ey = y + uy * cs * 0.6f
                rod(ui, x + ux * rad, y + uy * rad, ex, ey, th * 0.75f, mix(c, Pal.BLACK, 0.15f), a)
                // the clip at its end
                ui.line(ex - uy * th * 0.8f, ey + ux * th * 0.8f, ex + uy * th * 0.8f, ey - ux * th * 0.8f, th * 0.9f, mix(c, Pal.BLACK, 0.3f), a)
                ui.line(ex - uy * th * 0.62f, ey + ux * th * 0.62f, ex + uy * th * 0.62f, ey - ux * th * 0.62f, th * 0.55f, mix(c, Pal.WHITE, 0.12f), a)
            }
            arc(ui, x, y, rad, th, mix(c, Pal.BLACK, 0.32f), a, gapDeg)
            arc(ui, x, y - 1.5f, rad, th * 0.74f, c, a, gapDeg)
            arc(ui, x - 1f, y - th * 0.22f, rad, th * 0.2f, mix(c, Pal.WHITE, 0.55f), 0.8f * a, gapDeg)
            if (r.hub) ui.circle(x, y, th * 0.55f, c, a)
            if (r.id == hintId) {
                // which way to turn it
                val s = rad * 0.4f
                ui.line(x - s * hintBy, y, x + s * hintBy, y, th * 0.5f, Pal.hex("#b9741a"))
                ui.line(x + s * hintBy, y, x + s * 0.35f * hintBy, y - s * 0.6f, th * 0.5f, Pal.hex("#b9741a"))
                ui.line(x + s * hintBy, y, x + s * 0.35f * hintBy, y + s * 0.6f, th * 0.5f, Pal.hex("#b9741a"))
            }
        }
        // the clips, over the rims
        for ((i, l) in puzzle.links.withIndex()) {
            if (!game.on[i]) continue
            val b = puzzle.rings[l.held]
            val x = cx(b) + RingDirs.DX[l.dir] * rad
            val y = cy(b) + RingDirs.DY[l.dir] * rad
            val along = l.dir % 2 == 1
            val w = if (along) th * 1.1f else th * 1.8f
            val h = if (along) th * 1.8f else th * 1.1f
            val c = color(puzzle.rings[l.holder])
            ui.rrect(x - w / 2f, y - h / 2f, w, h, th * 0.35f, mix(c, Pal.BLACK, 0.3f))
            ui.rrect(x - w / 2f + 2f, y - h / 2f + 2f, w - 4f, h - 5f, th * 0.3f, mix(c, Pal.WHITE, 0.12f))
        }

        val by = ui.h - barH
        ui.rect(-ui.ox, by, ui.w, barH, Pal.PANEL)
        ui.rect(-ui.ox, by, ui.w, 2f, Pal.LINE)
        if (ui.button(24f, by + 14f, 210f, 80f, "من جديد", false, !over)) restart()
        ui.text("اسحب الحلقة لتديرها", 696f, by + 54f, 26f, Pal.MUTED, Al.R, Fonts.MED)
    }

    private fun color(r: Ring) = COLORS[(r.x + r.y * 3) % COLORS.size]

    private fun rod(ui: Ui, x1: Float, y1: Float, x2: Float, y2: Float, w: Float, c: Color, a: Float) {
        ui.line(x1, y1, x2, y2, w, mix(c, Pal.BLACK, 0.28f), a)
        ui.line(x1, y1, x2, y2, w * 0.55f, c, a)
        ui.circle(x2, y2, w / 2f, mix(c, Pal.BLACK, 0.28f), a)
    }

    /** A ring of thickness `th`, open for 80 degrees around `gapDeg` (clockwise from the right), with rounded ends. */
    private fun arc(ui: Ui, x: Float, y: Float, rad: Float, th: Float, c: Color, a: Float, gapDeg: Float) {
        val open = gapDeg > -500f
        val from = if (open) gapDeg + 40f else 0f
        val sweep = if (open) 280f else 360f
        val steps = (sweep / 7f).toInt()
        var px = 0f
        var py = 0f
        for (i in 0..steps) {
            val ang = Math.toRadians((from + sweep * i / steps).toDouble())
            val nx = x + cos(ang).toFloat() * rad
            val ny = y + sin(ang).toFloat() * rad
            if (i > 0) ui.line(px, py, nx, ny, th, c, a)
            // the joints of the pieces; drawn solid only, so a faded ring does not look beaded
            if (a >= 0.99f || i == 0 || i == steps) ui.circle(nx, ny, th / 2f, c, a)
            px = nx; py = ny
        }
    }

    companion object {
        private val COLORS = listOf("#e8505b", "#3f8fe8", "#44b86a", "#f28c25", "#9b62d6", "#23b4c8", "#1f9b7d").map { Pal.hex(it) }
    }
}
