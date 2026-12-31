package com.pugroups.charara

import com.pugroups.charara.logic.Kept
import com.pugroups.charara.logic.Keep
import com.pugroups.charara.logic.J
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.Vector3
import com.pugroups.charara.logic.CubeCfg
import com.pugroups.charara.logic.CubeDirs
import com.pugroups.charara.logic.CubeGame
import com.pugroups.charara.logic.CubeGen
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * A block of cubes, each with an arrow. A tapped cube flies the way its arrow points, unless another stands in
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
        ui.gradV(-ui.ox, top, ui.w, ui.h - top, Pal.hex("#3a2f6e"), Pal.hex("#150f2e"))
        val half = sqrt((cfg.w * cfg.w + cfg.h * cfg.h + cfg.d * cfg.d).toFloat()) / 2f
        spin.cx = Ui.DW / 2f; spin.cy = areaTop + areaH / 2f
        spin.eye = half * 5f
        spin.scale = minOf(300f, areaH / 2f - 40f) / half * 1.08f
        spin.scale = minOf(spin.scale, 165f)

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
        // which cube the finger is on
        if (tapped) for (i in order) for (face in FACES) {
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
            if (!game.gone[i] && inQuad(q, p.tapX, p.tapY)) hit = i
        }
        val sd = ui.solid
        sd.near(-ui.ox, top, ui.w, ui.h - barH - top, spin.eye * spin.scale, half * spin.scale * 1.5f)
        val m = Matrix4()
        for (i in order) {
            val x = px[i]; val y = py[i]; val z = pz[i]
            m.idt().translate(spin.cx, -spin.cy, 0f).scale(spin.scale, spin.scale, spin.scale)
            spin.matrix(turned)
            m.mul(turned).translate(x, y, z).mul(TURNS[puzzle.cubes[i].dir]).scale(0.01f, 0.01f, 0.01f)
            val blink = if (i == hint) 0.35f + 0.35f * sin((t - hintAt) * 9f) else 0f
            sd.draw(box, m, shades[i], alpha = alpha[i], glow = blink)
        }
        sd.flush()
        if (hit >= 0) tap(hit)

        val by = ui.h - barH
        ui.rect(-ui.ox, by, ui.w, barH, Pal.PANEL)
        ui.rect(-ui.ox, by, ui.w, 2f, Pal.LINE)
        if (ui.button(24f, by + 14f, 210f, 80f, "من جديد", false, !game.won && !wrong.lost, icon = "restart")) restart()
        ui.text("المكعبات الباقية: " + game.left, 696f, by + 36f, 26f, Pal.INK, Al.R, Fonts.MED)
        ui.text("اسحب لتدوير المكعبات", 696f, by + 74f, 23f, Pal.MUTED, Al.R, Fonts.MED)
    }

    private val turned = Matrix4()
    /** The colours run through the whole block, from its upper left corner to its lower right one. */
    private val shades = Array(n) { i ->
        val c = puzzle.cubes[i]
        fun part(v: Int, of: Int) = if (of < 2) 0.5f else v / (of - 1f)
        val u = (part(c.y, cfg.h) * 0.55f + part(c.x, cfg.w) * 0.30f + part(c.z, cfg.d) * 0.15f) * (RUN.size - 1)
        val k = u.toInt().coerceIn(0, RUN.size - 2)
        mix(RUN[k], RUN[k + 1], u - k)
    }
    /** A smooth cube, 100 to the side, whose arrow points to +x and which grows brighter that way; the two faces its way runs through stay blank. */
    private val box = Geo().run {
        paint(Color.WHITE, 1f).surface(0.72f).cube(49.2f, 9f)
        for (k in 0 until vn) {
            val u = v[k * Geo.STRIDE] / 98.4f + 0.5f
            v[k * Geo.STRIDE + 6] = Color.toFloatBits(0.86f + 0.14f * u, 0.80f + 0.20f * u, 0.94f + 0.06f * u, 1f)
        }
        for (f in 0 until 4) {
            put(Matrix4().setToRotation(Vector3.X, 90f * f).rotate(Vector3.Z, -90f))
            paint(Pal.hex("#7a7290"), 1f).surface(0.3f)
            arrow(66f, 49.4f)
            paint(Pal.WHITE).surface(0.4f, 0f, 0f, 0.15f)
            arrow(54f, 49.7f)
            home()
        }
        mesh()
    }
    override fun dispose() = box.dispose()

    companion object {
        private val RUN: List<Color> = listOf("#45dcff", "#6f95ff", "#b877ff", "#ff74bd", "#ff9d6e", "#ffd957").map { Pal.hex(it) }
        /** Turns +x into each of the six directions. */
        private val TURNS = Array(6) { d -> Matrix4().also { m ->
            val x = CubeDirs.X[d].toFloat(); val y = CubeDirs.Y[d].toFloat(); val z = CubeDirs.Z[d].toFloat()
            if (z != 0f) m.setToRotation(Vector3.Y, -90f * z) else if (y != 0f) m.setToRotation(Vector3.Z, 90f * y) else if (x < 0f) m.setToRotation(Vector3.Z, 180f)
        } }
        private val FACES = listOf(
            Face(intArrayOf(1, 0, 0), intArrayOf(0, 0, 1), intArrayOf(0, 1, 0)), Face(intArrayOf(-1, 0, 0), intArrayOf(0, 0, 1), intArrayOf(0, 1, 0)),
            Face(intArrayOf(0, 1, 0), intArrayOf(1, 0, 0), intArrayOf(0, 0, 1)), Face(intArrayOf(0, -1, 0), intArrayOf(1, 0, 0), intArrayOf(0, 0, 1)),
            Face(intArrayOf(0, 0, 1), intArrayOf(1, 0, 0), intArrayOf(0, 1, 0)), Face(intArrayOf(0, 0, -1), intArrayOf(1, 0, 0), intArrayOf(0, 1, 0)))
    }
}
