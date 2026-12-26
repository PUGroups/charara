package com.pugroups.charara

import com.pugroups.charara.logic.Kept
import com.pugroups.charara.logic.Keep
import com.pugroups.charara.logic.J
import com.badlogic.gdx.graphics.Color
import com.pugroups.charara.logic.CubeCfg
import com.pugroups.charara.logic.CubeDirs
import com.pugroups.charara.logic.CubeGame
import com.pugroups.charara.logic.CubeGen
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * A block of cardboard cubes, each with an arrow. A tapped cube flies the way its arrow points, unless another stands in
 * its way: then it knocks against that one and comes back, and
 * the fifth knock loses the level. Dragging turns the block.
 */
class CubesView(private val api: GameApi, private val cfg: CubeCfg) : GameView() {
    private val puzzle = CubeGen.make(cfg)
    private var game = CubeGame(puzzle)
    private val n = puzzle.cubes.size
    private var t = 0f
    private var hints = 0
    private val wrong = Mistakes(api, 5, "خمس صدمات. أدر الكتلة وانظر إلى طريق السهم قبل أن تضغط.")
    private var hint = -1
    private var hintAt = -10f
    private var finishAt = -1f
    private var startAt = 0f
    private var spin = view()
    private var swingX = 0f; private var swingY = 0f
    private var lastX = 0f; private var lastY = 0f; private var dragged = false
    private val goneAt = FloatArray(n) { -1f }
    private val knockAt = FloatArray(n) { -10f }
    private val knockFar = FloatArray(n)
    private val pushAt = FloatArray(n) { -10f }
    private val pushDir = IntArray(n)

    init {
        api.title(api.level.name)
        api.enableHint(true)
    }

    private fun view() = Spin(-0.42f, 0.5f)

    private fun restart() {
        game = CubeGame(puzzle)
        goneAt.fill(-1f); knockAt.fill(-10f); pushAt.fill(-10f)
        finishAt = -1f; hint = -1; startAt = t; spin = view(); swingX = 0f; swingY = 0f
        api.sfx.swap()
    }

    private fun tap(i: Int) {
        val room = game.room(i)
        if (game.tap(i)) {
            goneAt[i] = t
            if (hint == i) hint = -1
            api.sfx.swap()
            if (game.won) { finishAt = t + 1f; api.sfx.win() }
            return
        }
        if (t - knockAt[i] < 0.45f) return
        wrong.add("الطريق مسدود.")
        knockAt[i] = t; knockFar[i] = room + 0.12f
        // the cubes that stand one against the other behind the one it hits feel the push
        val d = puzzle.cubes[i].dir
        var x = puzzle.cubes[i].x; var y = puzzle.cubes[i].y; var z = puzzle.cubes[i].z
        repeat(room) { x += CubeDirs.X[d]; y += CubeDirs.Y[d]; z += CubeDirs.Z[d] }
        while (true) {
            x += CubeDirs.X[d]; y += CubeDirs.Y[d]; z += CubeDirs.Z[d]
            val k = at(x, y, z)
            if (k < 0) break
            pushAt[k] = t + reach(room) ; pushDir[k] = d
        }
        api.sfx.jam()
    }

    /** How long a cube takes over `room` free places. */
    private fun reach(room: Int) = 0.07f + 0.05f * room

    private fun at(x: Int, y: Int, z: Int): Int {
        for (k in 0 until n) if (!game.gone[k]) { val c = puzzle.cubes[k]; if (c.x == x && c.y == y && c.z == z) return k }
        return -1
    }

    override fun keep(lost: Boolean): Kept =
        if (game.won || (game.gone.none { it } && wrong.n == 0 && hints == 0)) emptyMap()
        else mapOf("g" to Keep.bits(game.gone), "hn" to hints, "w" to if (lost) 0 else wrong.n)
    override fun resume(j: J) {
        Keep.bits(j["g"], game.gone)
        require(!game.won)
        for (i in 0 until n) if (game.gone[i]) goneAt[i] = -100f
        hints = j["hn"].int
        wrong.resume(j["w"].int)
    }

    override fun hint(): Boolean {
        if (game.won) return false
        hint = best(); hintAt = t; hints++
        api.sfx.chime()
        return true
    }

    /** A free cube, the nearest to the viewer. */
    private fun best(): Int = (0 until n).filter { !game.gone[it] && game.room(it) < 0 }.minByOrNull { val c = puzzle.cubes[it]; spin.far(c.x - ox(), c.y - oy(), c.z - oz()) } ?: -1

    private fun ox() = (cfg.w - 1) / 2f
    private fun oy() = (cfg.h - 1) / 2f
    private fun oz() = (cfg.d - 1) / 2f

    override fun demo(stage: Int) {
        startAt = t - 10f
        if (stage >= 2) { do { val i = (0 until n).first { !game.gone[it] && game.room(it) >= 0 }; knockAt[i] = -10f; tap(i) } while (stage == 3 && !wrong.lost) }
        else if (stage == 0) hint() else {
            val order = puzzle.solution.take(n / 3)
            for (i in order) { tap(i); goneAt[i] = t - 5f }
            game.hint().let { if (it >= 0) { tap(it); goneAt[it] = t - 0.16f } }
            spin.turn(0.5f, 0.1f)
        }
    }

    private class Face(val normal: IntArray, val u: IntArray, val v: IntArray)

    override fun draw(ui: Ui, dt: Float, top: Float) {
        t += dt
        wrong.tick(dt)
        if (finishAt in 0f..t) {
            finishAt = -1f
            api.win(if (hints == 0 && wrong.n <= 1) 3 else if (hints <= 2 && wrong.n <= 3) 2 else 1, "طارت كل المكعبات.")
        }
        api.pill(wrong.pill)

        val barH = 108f
        val areaTop = top + 14f
        val areaH = ui.h - barH - 14f - areaTop
        ui.rrect(14f, areaTop, 692f, areaH, 28f, Pal.hex("#f5f4f0"))
        val half = sqrt((cfg.w * cfg.w + cfg.h * cfg.h + cfg.d * cfg.d).toFloat()) / 2f
        spin.cx = Ui.DW / 2f; spin.cy = areaTop + areaH / 2f
        spin.eye = half * 5f
        spin.scale = minOf(300f, areaH / 2f - 40f) / half * 1.08f
        spin.scale = minOf(spin.scale, 150f)

        // turning
        val p = ui.ptr
        if (ui.enabled && p.pressed && p.y > areaTop && p.y < areaTop + areaH) { dragged = true; lastX = p.x; lastY = p.y; swingX = 0f; swingY = 0f }
        if (dragged && p.down) {
            val dx = (p.x - lastX) * 0.0095f; val dy = (p.y - lastY) * 0.0095f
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

        val tapped = ui.enabled && !game.won && !wrong.lost && p.tap && t - startAt > 0.7f
        var hit = -1

        // the far cubes first
        val px = FloatArray(n); val py = FloatArray(n); val pz = FloatArray(n); val alpha = FloatArray(n) { 1f }; val far = FloatArray(n)
        val order = ArrayList<Int>()
        for (i in 0 until n) {
            val c = puzzle.cubes[i]
            px[i] = c.x - ox(); py[i] = c.y - oy(); pz[i] = c.z - oz()
            var go = 0f
            if (game.gone[i]) {
                val a = t - goneAt[i]
                go = 4f * a + 26f * a * a
                alpha[i] = 1f - ease((a - 0.12f) / 0.4f)
                if (alpha[i] <= 0f) continue
            } else {
                val a = t - knockAt[i]
                val r = reach((knockFar[i]).toInt())
                if (a < r) go = knockFar[i] * a / r else if (a < r + 0.25f) go = knockFar[i] * (1f - ease((a - r) / 0.25f))
                val b = t - pushAt[i]
                if (b in 0f..0.25f) { val s = 0.08f * sin(b / 0.25f * 3.1416f); val d = pushDir[i]; px[i] += CubeDirs.X[d] * s; py[i] += CubeDirs.Y[d] * s; pz[i] += CubeDirs.Z[d] * s }
            }
            px[i] += CubeDirs.X[c.dir] * go; py[i] += CubeDirs.Y[c.dir] * go; pz[i] += CubeDirs.Z[c.dir] * go
            // at the start the cubes fly in from all sides
            val come = ease((t - startAt - 0.25f * ((i * 7) % 10) / 10f) / 0.5f)
            if (come < 1f) {
                val a = i * 2.4f
                val s = (1f - come) * half * 2.4f
                px[i] += cos(a) * s; py[i] += sin(a) * s; pz[i] += cos(a * 1.7f) * s * 0.4f
                alpha[i] = minOf(1f, come * 3f)
            }
            far[i] = spin.far(px[i], py[i], pz[i])
            order.add(i)
        }
        order.sortByDescending { far[it] }
        val q = FloatArray(8)
        for (i in order) for ((f, face) in FACES.withIndex()) {
            // seen from the front?
            val fx = px[i] + face.normal[0] * 0.5f; val fy = py[i] + face.normal[1] * 0.5f; val fz = pz[i] + face.normal[2] * 0.5f
            val nx = spin.x(face.normal[0].toFloat(), face.normal[1].toFloat(), face.normal[2].toFloat())
            val ny = spin.y(face.normal[0].toFloat(), face.normal[1].toFloat(), face.normal[2].toFloat())
            val nz = spin.z(face.normal[0].toFloat(), face.normal[1].toFloat(), face.normal[2].toFloat())
            if (nx * -spin.x(fx, fy, fz) + ny * -spin.y(fx, fy, fz) + nz * (spin.eye - spin.z(fx, fy, fz)) <= 0f) continue
            fun corner(k: Int, u: Float, v: Float) {
                spin.project(fx + face.u[0] * u + face.v[0] * v, fy + face.u[1] * u + face.v[1] * v, fz + face.u[2] * u + face.v[2] * v)
                q[2 * k] = spin.sx; q[2 * k + 1] = spin.sy
            }
            corner(0, -0.5f, -0.5f); corner(1, 0.5f, -0.5f); corner(2, 0.5f, 0.5f); corner(3, -0.5f, 0.5f)
            if (tapped && !game.gone[i] && inQuad(q, p.tapX, p.tapY)) hit = i
            // lit from above and a little from the left; the faces are cardboard
            val lit = (0.62f + 0.4f * ny + 0.12f * nz - 0.1f * nx).coerceIn(0f, 1f)
            val blink = if (i == hint) 0.5f + 0.5f * sin((t - hintAt) * 9f) else 0f
            var c = SHADES[(lit * (SHADES.size - 1)).toInt()]
            if (blink > 0f) c = mix(c, Pal.hex("#fff3a0"), blink * 0.8f)
            val a = alpha[i]
            ui.quad(q[0], q[1], q[2], q[3], q[4], q[5], q[6], q[7], c, c, c, c, a)
            val w = maxOf(1.6f, spin.scale * 0.022f)
            for (e in 0 until 4) { val g = (e + 1) % 4; ui.line(q[2 * e], q[2 * e + 1], q[2 * g], q[2 * g + 1], w, EDGE, a) }
            arrow(ui, puzzle.cubes[i].dir, face, fx, fy, fz, a)
        }
        if (hit >= 0) tap(hit)

        val by = ui.h - barH
        ui.rect(-ui.ox, by, ui.w, barH, Pal.PANEL)
        ui.rect(-ui.ox, by, ui.w, 2f, Pal.LINE)
        if (ui.button(24f, by + 14f, 210f, 80f, "من جديد", false, !game.won && !wrong.lost, icon = "restart")) restart()
        ui.text("المكعبات الباقية: " + game.left, 696f, by + 36f, 26f, Pal.INK, Al.R, Fonts.MED)
        ui.text("اسحب لتدوير المكعبات", 696f, by + 74f, 23f, Pal.MUTED, Al.R, Fonts.MED)
    }

    /** The dashed arrow on a face the cube's way runs along; the two faces it runs through stay blank. */
    private fun arrow(ui: Ui, dir: Int, face: Face, fx: Float, fy: Float, fz: Float, a: Float) {
        val dx = CubeDirs.X[dir]; val dy = CubeDirs.Y[dir]; val dz = CubeDirs.Z[dir]
        if (dx * face.normal[0] + dy * face.normal[1] + dz * face.normal[2] != 0) return
        // across the arrow, on the face
        val sx = dy * face.normal[2] - dz * face.normal[1]
        val sy = dz * face.normal[0] - dx * face.normal[2]
        val sz = dx * face.normal[1] - dy * face.normal[0]
        val g = FloatArray(8)
        fun put(k: Int, u: Float, v: Float) {
            spin.project(fx + dx * u + sx * v, fy + dy * u + sy * v, fz + dz * u + sz * v)
            g[2 * k] = spin.sx; g[2 * k + 1] = spin.sy
        }
        fun bar(from: Float, to: Float, w0: Float, w1: Float) {
            put(0, from, -w0); put(1, to, -w1); put(2, to, w1); put(3, from, w0)
            ui.quad(g[0], g[1], g[2], g[3], g[4], g[5], g[6], g[7], INK, INK, INK, INK, a)
        }
        bar(-0.31f, -0.25f, 0.035f, 0.035f)
        bar(-0.2f, -0.11f, 0.035f, 0.035f)
        bar(-0.06f, 0.14f, 0.035f, 0.035f)
        bar(0.1f, 0.32f, 0.14f, 0.004f)
    }

    companion object {
        private val EDGE = Pal.hex("#4a3517")
        private val INK = Pal.hex("#2f2f33")
        private val SHADES: List<Color> = (0..16).map { mix(Pal.hex("#b57a30"), Pal.hex("#efc574"), it / 16f) }
        private val FACES = listOf(
            Face(intArrayOf(1, 0, 0), intArrayOf(0, 0, 1), intArrayOf(0, 1, 0)), Face(intArrayOf(-1, 0, 0), intArrayOf(0, 0, 1), intArrayOf(0, 1, 0)),
            Face(intArrayOf(0, 1, 0), intArrayOf(1, 0, 0), intArrayOf(0, 0, 1)), Face(intArrayOf(0, -1, 0), intArrayOf(1, 0, 0), intArrayOf(0, 0, 1)),
            Face(intArrayOf(0, 0, 1), intArrayOf(1, 0, 0), intArrayOf(0, 1, 0)), Face(intArrayOf(0, 0, -1), intArrayOf(1, 0, 0), intArrayOf(0, 1, 0)))
    }
}
