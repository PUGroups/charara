package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Mesh
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.Vector3
import com.pugroups.charara.logic.Trail
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * A round thing with fields all about it (`n` to go round, `rows` above each other, each `cw` wide and one unit high) that is turned with the finger, and pieces on a table
 * below that are dragged into the gaps. The tower and the jar are built on this. y goes down from the upper rim of the fields.
 */
internal abstract class RoundView(protected val api: GameApi, protected val n: Int, protected val rows: Int, private val cw: Float, private val pieces: Int) : GameView() {
    protected val R = n * cw / (2f * PI.toFloat())
    protected val trail = Trail()
    protected var t = 0f
    protected var hints = 0
    protected var over = false
    protected var finishAt = -1f
    protected var wonAt = -1f
    protected val bits = Bits()
    private var hintId = -1
    private var hintAt = -10f

    /** How far the thing is turned, in fields; field x is in front when x + 0.5 = spin. */
    protected var spin = 0f
    private var whirl = 0f
    private var held = -1
    private var turning = false
    private var goal = -1
    /** Where the pieces are drawn: how far they are on their way from the table (0) to their field (1), and where the dragged one is. */
    private val sit = FloatArray(pieces)
    private val dx = FloatArray(pieces)
    private val dy = FloatArray(pieces)
    private val loose = FloatArray(pieces)

    // ---- what the two games say ----
    protected abstract fun on(i: Int): Int
    protected abstract fun fixed(i: Int): Boolean
    /** Sits from the start and never lies on the table. */
    protected open fun always(i: Int) = false
    protected abstract fun can(i: Int, c: Int): Boolean
    protected abstract fun put(i: Int, c: Int): Boolean
    /** Fields that a piece is wide and high. */
    protected abstract fun wide(i: Int): Int
    protected abstract fun high(i: Int): Int
    protected abstract fun owner(c: Int): Int
    protected abstract fun piece(i: Int, row: Int): Mesh
    protected abstract fun body(s: Solid, at: Matrix4)
    protected abstract val gameWon: Boolean
    protected abstract val gameLost: Boolean
    protected abstract val back: Pair<Color, Color>
    protected abstract val above: Float
    protected abstract val below: Float

    protected fun settle() { for (i in 0 until pieces) sit[i] = if (on(i) >= 0) 1f else 0f }
    protected fun begin() { trail.clear(); over = false; finishAt = -1f; wonAt = -1f; held = -1; hintId = -1; api.sfx.swap() }
    protected fun show(i: Int) { hintId = i; hintAt = t; val c = on(i); if (c >= 0) face(c % n + wide(i) / 2f) }
    private var want = Float.NaN
    private fun face(x: Float) { want = spin + (((x - spin) % n + 1.5f * n) % n - n / 2f) }
    protected fun changed(ok: Boolean) {
        if (gameWon) { over = true; wonAt = t; finishAt = t + 2.8f; api.sfx.win() } else if (gameLost) { over = true; finishAt = t + 1f; api.sfx.jam() } else if (ok) api.sfx.snap()
    }

    private val table by lazy { (0 until pieces).filter { !always(it) } }
    private val lines by lazy { if (table.size > 5) 2 else 1 }
    private val per by lazy { (table.size + lines - 1) / lines }
    private val deep by lazy { if (table.maxOf { high(it) } > 1) 1.65f else 1.3f }
    private fun tableY(k: Int) = rows + below + 0.45f + deep * (k / per + 0.5f)

    protected fun scene(ui: Ui, dt: Float, top: Float) {
        t += dt
        val barH = 108f
        val areaH = ui.h - barH - top
        ui.gradV(-ui.ox, top, ui.w, ui.h - top, back.first, back.second)
        val tall = above + rows + below + 0.6f + lines * deep
        val u = minOf(areaH * 0.97f / tall, 700f / (2f * R + 2.6f))
        val w = 704f / u
        val s = ui.solid
        s.board(-ui.ox, top, ui.w, areaH, Ui.DW / 2f - w / 2f * u, -above * u, Ui.DW / 2f + w / 2f * u, (tall - above) * u, -8f, 0f)
        val base = Matrix4().translate(Ui.DW / 2f, 0f, 0f).scale(u, u, u)
        fun size(i: Int) = minOf(0.72f, 0.9f * w / per / (wide(i) * cw), 0.86f * deep / high(i))
        fun tableX(k: Int): Float { val r = k / per; val m = minOf(per, table.size - r * per); return ((m - 1) / 2f - k % per) * (w / per) }

        // ---- the finger ----
        val p = ui.ptr
        fun flat(z: Float): Pair<Float, Float> { val f = s.pick(p.x, p.y, z * u); return (f.x - Ui.DW / 2f) / u to f.y / u }
        /** The field under a point of the front plane: the line of sight meets the round wall. */
        fun field(px: Float, py: Float): Pair<Float, Float>? {
            val q = s.project(Ui.DW / 2f + px * u, py * u, (R + LIFT) * u); val a = Vector3(s.pick(q.x, q.y, 4f * u)); val b = Vector3(s.pick(q.x, q.y, -4f * u))
            val ax = (a.x - Ui.DW / 2f) / u; val bx = (b.x - Ui.DW / 2f) / u; val ex = bx - ax; val ez = -8f
            val aa = ex * ex + ez * ez; val bb = 2f * (ax * ex + 4f * ez); val cc = ax * ax + 16f - R * R; val dd = bb * bb - 4f * aa * cc
            if (dd < 0f) return null
            val k = (-bb - sqrt(dd)) / (2f * aa)
            val x = ax + ex * k; val z = 4f + ez * k
            return spin + kotlin.math.atan2(x, z) / (2f * PI.toFloat()) * n to (a.y + (b.y - a.y) * k) / u
        }
        val (fx, fy) = flat(R)
        if (ui.enabled && !over) {
            if (p.pressed) {
                held = -1; turning = false
                val (gx, gy) = flat(0.4f)
                val k = table.indices.filter { on(table[it]) < 0 && !fixed(table[it]) && abs(tableX(it) - gx) < w / per / 2f && abs(tableY(it) - gy) < deep / 2f }.firstOrNull()
                if (k != null) { held = table[k]; dx[held] = tableX(k); dy[held] = tableY(k) }
                else if (fy < rows + below && fy > -above) {
                    val f = field(fx, fy)
                    val c = if (f == null || f.second < 0f || f.second >= rows) -1 else f.second.toInt() * n + Math.floorMod(kotlin.math.floor(f.first).toInt(), n)
                    val i = if (c >= 0) owner(c) else -1
                    if (i >= 0 && !fixed(i)) grab = i
                    turning = true
                }
                if (held >= 0) { api.sfx.lift(); loose[held] = 1f }
            }
            // a piece in the wall comes out when it is drawn down, otherwise the whole turns
            if (turning && grab >= 0 && p.down && (p.y - p.downY) > 42f && abs(p.x - p.downX) < (p.y - p.downY)) { held = grab; grab = -1; turning = false; dx[held] = fx; dy[held] = fy; loose[held] = 1f; api.sfx.lift() }
            if (turning && p.down) { val d = -p.dx / u / cw; spin += d; whirl = d / maxOf(dt, 0.001f); want = Float.NaN; if (abs(p.x - p.downX) > 30f) grab = -1 }
            if (!p.down) { turning = false; grab = -1 }
            if (held >= 0) {
                val i = held
                val tx = fx; val ty = fy - 0.75f
                val e = minOf(1f, dt * 24f)
                // at the side of the wall it turns by itself
                if (p.down && ty < rows + 0.6f && abs(tx) > R * 0.72f) { spin += (if (tx > 0f) 1f else -1f) * dt * 2.6f; want = Float.NaN }
                val f = field(tx, ty)
                goal = -1
                if (f != null) {
                    var near = 0.95f
                    val cx = f.first - wide(i) / 2f; val cy = f.second - high(i) / 2f
                    for (y in 0..rows - high(i)) for (x in kotlin.math.floor(cx).toInt() - 1..kotlin.math.floor(cx).toInt() + 2) { val c = y * n + Math.floorMod(x, n); val d = hypot((x - cx) * cw, y - cy); if (d < near && (on(i) == c || can(i, c))) { near = d; goal = c } }
                }
                if (p.down) { dx[i] += (tx - dx[i]) * e; dy[i] += (ty - dy[i]) * e; whirl = 0f }
                else {
                    held = -1
                    val was = on(i)
                    if (goal >= 0 && goal != was) { if (put(i, goal)) { sit[i] = 1f; changed(true) } }
                    else if (goal < 0 && was >= 0) { put(i, -1); api.sfx.tick() }
                    else if (goal < 0 && f != null && f.second > -0.3f && f.second < rows) api.sfx.miss()
                    goal = -1
                }
            }
        } else { held = -1; turning = false; goal = -1 }
        if (!turning) { spin += whirl * dt; whirl *= Math.pow(0.02, dt.toDouble()).toFloat() }
        if (!want.isNaN()) { spin += (want - spin) * minOf(1f, dt * 7f); if (abs(want - spin) < 0.01f) want = Float.NaN }
        if (wonAt >= 0f) spin += dt * n * 0.42f * sin(minOf(1f, (t - wonAt) / 2.6f) * 3.1416f)
        if (hintId >= 0 && t - hintAt > 2.4f) hintId = -1

        // ---- the picture ----
        body(s, Matrix4(base).rotate(Vector3.Y, -spin * 360f / n))
        fun wall(i: Int, c: Int, lift: Float): Matrix4 {
            val x = c % n + wide(i) / 2f - spin
            return Matrix4(base).translate(0f, -(c / n).toFloat(), 0f).rotate(Vector3.Y, x * 360f / n).translate(0f, 0f, lift)
        }
        if (goal >= 0 && held >= 0) s.draw(piece(held, goal / n), wall(held, goal, 0.005f), Color.WHITE, alpha = 0.45f + 0.15f * sin(t * 9f), glow = 0.45f, shadow = false)
        val won = if (wonAt >= 0f) 0.14f * sin((t - wonAt) * 6f).coerceAtLeast(0f) else 0f
        for (i in 0 until pieces) {
            val c = on(i); val k = table.indexOf(i)
            val g = (if (i == hintId) 0.3f + 0.25f * sin(t * 9f) else 0f) + won
            loose[i] = if (i == held) 1f else maxOf(0f, loose[i] - dt * 6f)
            sit[i] += ((if (c >= 0) 1f else 0f) - sit[i]) * minOf(1f, dt * 12f)
            if (i == held) { s.draw(piece(i, if (goal >= 0) goal / n else -1), Matrix4(base).translate(dx[i], -(dy[i] - high(i) / 2f), LIFT), Color.WHITE, glow = 0.1f); continue }
            if (c >= 0) { s.draw(piece(i, c / n), wall(i, c, loose[i] * 0.5f), Color.WHITE, glow = g); continue }
            if (k < 0) continue
            val m = Matrix4(base).translate(Kit.lerp(tableX(k), dx[i], loose[i]), -Kit.lerp(tableY(k), dy[i], loose[i]), 0.2f)
            val z = Kit.lerp(size(i), 1f, loose[i])
            s.draw(piece(i, -1), m.scale(z, z, z).translate(0f, high(i) / 2f, -R), Color.WHITE, glow = g)
        }
        s.flush()
        bits.draw(ui, dt)
        if (wonAt >= 0f && (t * 10f).toInt() != ((t - dt) * 10f).toInt()) { val q = s.project(Ui.DW / 2f + sin(t * 17f) * R * u, (0.5f + (t * 7f) % rows) * u, R * 0.6f * u); bits.burst(q.x, q.y, Pal.GOLD, 6, u * 3f, u * 0.08f) }
        if (!over && t < 6f && hints == 0 && trail.last().isEmpty()) ui.text("أدرها بإصبعك لترى كل الجهات", Ui.DW / 2f, top + 30f, 24f, Pal.WHITE, Al.C, Fonts.MED, (6f - t).coerceIn(0f, 1f) * 0.85f)
    }
    private var grab = -1

    protected fun bar(ui: Ui, line: String, line2: String, again: () -> Unit) {
        val barH = 108f; val by = ui.h - barH
        ui.rect(-ui.ox, by, ui.w, barH, Pal.PANEL)
        ui.rect(-ui.ox, by, ui.w, 2f, Pal.LINE)
        if (ui.button(24f, by + 14f, 210f, 80f, "من جديد", false, !over, icon = "restart")) again()
        ui.text(line, 696f, by + 36f, 26f, Pal.INK, Al.R, Fonts.MED)
        ui.text(line2, 696f, by + 74f, 23f, Pal.MUTED, Al.R, Fonts.MED)
    }

    /** The point of the wall at `x` fields right of the middle and `y` below the piece's upper edge, `out` above radius `r`. */
    fun Geo.bend(x: Float, y: Float, r: Float, slope: Float = 0f): Int { val a = x * 2f * PI.toFloat() / n; val k = 1f / sqrt(1f + slope * slope); return vert(sin(a) * r, -y, cos(a) * r, sin(a) * k, slope * k, cos(a) * k) }

    companion object { private const val LIFT = 0.55f }
}
