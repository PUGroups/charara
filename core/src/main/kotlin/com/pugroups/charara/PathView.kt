package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.pugroups.charara.logic.PathCfg
import com.pugroups.charara.logic.PathMaze
import com.badlogic.gdx.graphics.Mesh
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.Vector3
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Draw the way: the player draws a line with a finger from the ball to the star without crossing a wall; then the ball
 * rolls along it. A clock runs from the first touch, and a coin waits down a side way.
 */
class PathView(private val api: GameApi, private val cfg: PathCfg) : GameView() {
    private val maze = PathMaze(cfg)
    private var t = 0f
    /** The line, in cell units, as x, y pairs. */
    private val line = ArrayList<FloatArray>()
    private var drawing = false
    private var started = false
    private var left = cfg.seconds.toFloat()
    private var rolled = -1f          // how far the ball has rolled along the line, in cells (-1: still drawing)
    private var gotCoin = false
    private var over = false
    private var finishAt = -1f
    private var lost = false
    private var hints = 0
    private var hintUntil = -1f
    private var hintFrom = 0

    init {
        api.title(api.level.name)
        api.enableHint(true)
        line.add(floatArrayOf(maze.midX(maze.start).toFloat(), maze.midY(maze.start).toFloat()))
    }

    private fun clear() {
        line.clear()
        line.add(floatArrayOf(maze.midX(maze.start).toFloat(), maze.midY(maze.start).toFloat()))
        gotCoin = false
        drawing = false
        sent = 0
        if (run > 0f) { run = 0f; speed = 0f; hop = 1f }
    }

    private fun near(p: FloatArray, cell: Int, d: Float) = hypot(p[0] - maze.midX(cell).toFloat(), p[1] - maze.midY(cell).toFloat()) < d

    /** Carries the line on towards (x, y) as far as no wall is in the way. */
    private fun extend(x: Float, y: Float) {
        while (rolled < 0f) {
            val last = line.last()
            val d = hypot(x - last[0], y - last[1])
            if (d < 0.07f) return
            val s = minOf(1f, 0.12f / d)
            val nx = last[0] + (x - last[0]) * s
            val ny = last[1] + (y - last[1]) * s
            if (!maze.clear(last[0].toDouble(), last[1].toDouble(), nx.toDouble(), ny.toDouble(), PathMaze.GAP)) return
            val p = floatArrayOf(nx, ny)
            line.add(p)
            if (near(p, maze.coin, 0.3f)) gotCoin = true
            if (near(p, maze.goal, 0.3f)) { rolled = 0f; drawing = false; api.sfx.chime() }
        }
    }

    override fun hint(): Boolean {
        if (over || rolled >= 0f) return false
        // the next few cells of the way, from the one nearest to the end of the line
        val end = line.last()
        hintFrom = maze.solution.indices.minByOrNull { hypot(end[0] - maze.midX(maze.solution[it]).toFloat(), end[1] - maze.midY(maze.solution[it]).toFloat()) }!!
        hintUntil = t + 4f
        hints++
        api.sfx.chime()
        return true
    }

    override fun demo(stage: Int) {
        if (stage == 0) hint()
        else {
            started = true
            for (c in maze.solution.drop(1).take(maze.solution.size * 2 / 3)) extend(maze.midX(c).toFloat(), maze.midY(c).toFloat())
        }
    }

    override fun draw(ui: Ui, dt: Float, top: Float) {
        t += dt
        // the clock stands still while a menu is open
        if (started && !over && rolled < 0f && ui.enabled) {
            left -= minOf(dt, 0.25f)
            if (left <= 0f) { left = 0f; over = true; lost = true; drawing = false; finishAt = t + 0.6f; api.sfx.jam() }
        }
        if (finishAt in 0f..t) {
            finishAt = -1f
            if (lost) api.lose("انتهى الوقت قبل أن يصل الخط إلى النجمة.")
            else {
                val stars = if (hints == 0 && gotCoin) 3 else if (hints <= 1) 2 else 1
                api.win(stars, "وصلت الكرة إلى النجمة" + if (gotCoin) " ومعها العملة." else ".")
            }
        }
        api.pill("الوقت " + kotlin.math.ceil(left).toInt())

        val barH = 108f
        val areaTop = top + 14f
        val areaH = ui.h - barH - 28f - areaTop
        ui.gradV(-ui.ox, top, ui.w, ui.h - top, Pal.hex("#3b5a4e"), Pal.hex("#1d3029"))
        // the board is seen at a slant, so it may be a little longer than the screen
        val cs = minOf(640f / cfg.w, (areaH * 1.02f - 40f) / cfg.h)
        val x0 = (Ui.DW - cs * cfg.w) / 2f
        val y0 = 0f
        val s = ui.solid
        s.board(-ui.ox, areaTop, ui.w, areaH + 14f, x0 - cs * 0.3f - 8f, -cs * 0.3f - 8f, x0 + cs * cfg.w + cs * 0.3f + 8f, cs * cfg.h + cs * 0.3f + 8f, TILT, cs * 0.4f)

        // the finger: a stroke starts near the end of the line
        val p = ui.ptr
        if (ui.enabled && !over && rolled < 0f) {
            val f = s.pick(p.x, p.y)
            val ux = (f.x - x0) / cs
            val uy = (f.y - y0) / cs
            if (p.pressed && hypot(ux - line.last()[0], uy - line.last()[1]) < 0.7f) { drawing = true; started = true }
            if (!p.down) drawing = false
            if (drawing) extend(ux, uy)
        }
        val base = Matrix4().setToTranslation(x0, -y0, 0f).scale(cs, cs, cs)
        fun at(x: Float, y: Float, z: Float) = Matrix4(base).translate(x, -y, z)
        for (m in walls) s.draw(m, base, Pal.WHITE)

        if (hintUntil > t) {
            for (i in hintFrom until minOf(maze.solution.size, hintFrom + 6)) {
                val c = maze.solution[i]
                val k = 0.5f + 0.5f * sin(t * 8f - i)
                s.draw(drop, at(maze.midX(c).toFloat(), maze.midY(c).toFloat(), 0.02f).scale(0.8f + 0.3f * k, 0.8f + 0.3f * k, 1f), Pal.hex("#ffb52e"), glow = 0.3f + 0.6f * k)
            }
        }
        // the line: a cord that lies on the floor
        if (line.size > 1) {
            if (line.size != sent) {
                sent = line.size
                val g = cord.geo.clear().paint(Color.WHITE, 1f).surface(0.55f)
                val n = line.size
                // drawn by a finger: a little smoothing takes the trembling out
                val xs = FloatArray(n) { k -> var a = 0f; var w = 0f; for (q in maxOf(0, k - 2)..minOf(n - 1, k + 2)) { a += line[q][0]; w++ }; if (k == 0 || k == n - 1) line[k][0] else a / w }
                val ys = FloatArray(n) { k -> var a = 0f; var w = 0f; for (q in maxOf(0, k - 2)..minOf(n - 1, k + 2)) { a += line[q][1]; w++ }; if (k == 0 || k == n - 1) -line[k][1] else -a / w }
                g.tube(xs, ys, FloatArray(n) { 0.03f }, n, 0.045f, 8)
                cordMesh = cord.send()
            }
            s.draw(cordMesh!!, base, Pal.hex("#e2343f"))
            if (rolled < 0f) { val e = line.last(); val k = 1f + 0.18f * sin(t * 6f); s.draw(drop, at(e[0], e[1], 0.02f).scale(k, k, 1f), Pal.hex("#ff5a62"), glow = 0.25f) }
        }

        if (!gotCoin) coinGone = -1f else if (coinGone < 0f) { coinGone = t; api.sfx.tick() }
        val cu = if (coinGone < 0f) 0f else ((t - coinGone) / 0.5f).coerceIn(0f, 1f)
        if (cu < 1f) s.draw(coin, at(maze.midX(maze.coin).toFloat(), maze.midY(maze.coin).toFloat(), 0.34f + 0.04f * sin(t * 2.6f) + cu * 0.9f)
            .rotate(Vector3.Z, t * 110f + cu * 900f).rotate(Vector3.X, 62f).scl3(1f - cu * 0.7f), Pal.WHITE, glow = 0.12f)
        val near = if (over && !lost) 1f + 0.5f * ease((t - finishAt + 0.8f) / 0.5f) else 1f
        val gx = maze.midX(maze.goal).toFloat(); val gy = maze.midY(maze.goal).toFloat()
        s.draw(halo, at(gx, gy, 0.006f).scl3(1f + 0.08f * sin(t * 3f)), Pal.hex("#ffd766"), glow = 0.4f + 0.2f * sin(t * 3f), shadow = false)
        s.draw(star, at(gx, gy, 0.36f + 0.05f * sin(t * 2.2f) + (near - 1f) * 0.8f).rotate(Vector3.Z, sin(t * 1.3f) * 38f + (near - 1f) * 720f).rotate(Vector3.X, 58f).scl3(near), Pal.WHITE, glow = 0.18f)

        // the ball rolls behind the finger, along the line; once the line has reached the star it runs on to it
        var length = 0f
        for (i in 1 until line.size) length += hypot(line[i][0] - line[i - 1][0], line[i][1] - line[i - 1][1])
        val far = length - run
        speed += ((if (far > 0.02f) minOf(1.5f + far * 2.6f, 9f) else 0f) - speed) * minOf(1f, dt * 7f)
        run = minOf(length, run + speed * dt)
        var rest = run
        var i = 1
        while (i < line.size) {
            val d = hypot(line[i][0] - line[i - 1][0], line[i][1] - line[i - 1][1])
            if (rest <= d) break
            rest -= d; i++
        }
        val bx: Float; val by: Float
        if (i >= line.size) { bx = line.last()[0]; by = line.last()[1] } else {
            val d = hypot(line[i][0] - line[i - 1][0], line[i][1] - line[i - 1][1]).coerceAtLeast(1e-4f)
            bx = line[i - 1][0] + (line[i][0] - line[i - 1][0]) * rest / d; by = line[i - 1][1] + (line[i][1] - line[i - 1][1]) * rest / d
        }
        if (rolled >= 0f && far < 0.05f && !over) { over = true; finishAt = t + 0.8f; api.sfx.win() }
        val dx = bx - ballX; val dy = by - ballY
        val moved = hypot(dx, dy)
        if (moved in 1e-5f..1f) turned.setToRotationRad(-(-dy), dx, 0f, moved / R).also { turned.mul(rolls); rolls.set(turned) }
        ballX = bx; ballY = by
        hop = maxOf(0f, hop - dt * 2.6f)
        s.draw(ball, at(bx, by, R + sin(hop * 3.1416f) * 0.5f).mul(rolls), Pal.WHITE)
        s.flush()

        val barY = ui.h - barH
        ui.rect(-ui.ox, barY, ui.w, barH, Pal.PANEL)
        ui.rect(-ui.ox, barY, ui.w, 2f, Pal.LINE)
        if (ui.button(24f, barY + 14f, 210f, 80f, "امسح الخط", false, !over && rolled < 0f, icon = "eraser")) { clear(); api.sfx.swap() }
        ui.text("ارسم طريق الكرة إلى النجمة", 696f, barY + 54f, 26f, Pal.MUTED, Al.R, Fonts.MED)
    }

    // ---------- the solid shapes; one unit is a cell ----------
    private val meshes = ArrayList<Mesh>()
    private fun Geo.keep(): Mesh = mesh().also { meshes.add(it) }
    private val cord = Live()
    private var cordMesh: Mesh? = null
    private var sent = 0
    private var run = 0f
    private var speed = 0f
    private var hop = 0f
    private var coinGone = -1f
    private var ballX = 0f
    private var ballY = 0f
    private val rolls = Matrix4().setToRotation(1f, 0.4f, 0.2f, 40f)
    private val turned = Matrix4()
    override fun dispose() { for (m in meshes) m.dispose(); cord.dispose() }
    private fun Matrix4.scl3(k: Float) = scale(k, k, k)

    /** The box with its floor of planks and its frame, and the walls: rounded bars of dark wood with a polished upper side. */
    private val walls: List<Mesh> = run {
        val w = cfg.w.toFloat(); val h = cfg.h.toFloat()
        val out = ArrayList<Mesh>()
        val g = Geo()
        g.paint(Pal.hex("#6b4226")).surface(0.5f, 0f, 1f)
        fun bar(ax: Float, ay: Float, bx: Float, by: Float, thick: Float, high: Float) {
            val l = hypot(bx - ax, by - ay)
            g.put(Matrix4().translate((ax + bx) / 2f, -(ay + by) / 2f, 0f).rotate(Vector3.Z, Math.toDegrees(kotlin.math.atan2(-(by - ay), bx - ax).toDouble()).toFloat()))
            g.slab(Geo.round(0f, 0f, l + thick, thick, thick / 2f, 4), -0.02f, high, thick * 0.3f, 2)
            g.home()
        }
        g.paint(Pal.hex("#5b3720")).box(w / 2, -h / 2, -0.35f, w + 0.62f, h + 0.62f, 0.34f, 0.3f, 0.08f, 3)
        // the floor: boards side by side
        val boards = cfg.w
        for (i in 0 until boards) {
            g.paint(if (i % 2 == 0) Pal.hex("#e9c893") else Pal.hex("#e2be86")).surface(0.4f)
            g.box(i + 0.5f, -h / 2, -0.03f, 0.992f, h + 0.24f, 0.03f, 0f, 0.008f, 1)
        }
        for ((n, x) in maze.walls.withIndex()) {
            g.paint(Pal.hex("#8a4f2a")).surface(0.72f)
            bar(x.x1.toFloat(), x.y1.toFloat(), x.x2.toFloat(), x.y2.toFloat(), 0.15f, 0.34f)
            if (n % 100 == 99) { out.add(g.keep()); g.clear() }
        }
        if (g.vn > 0) out.add(g.keep())
        out
    }
    private val drop: Mesh = Geo().run { paint(Color.WHITE, 1f).surface(0.6f).lathe(floatArrayOf(0.12f, 0f, 0.12f, 0.02f, 0.1f, 0.045f, 0.06f, 0.06f, 0f, 0.066f), 20); keep() }
    private val halo: Mesh = Geo().run { paint(Color.WHITE, 1f).surface(0.1f).nut(Geo.poly(32, 0.36f), 0.27f, -0.005f, 0.012f, 0.004f, 1); keep() }
    private val star: Mesh = Geo().run { paint(Pal.hex("#ffc52e")).surface(0.75f, 0.35f).star(0.30f, 0.10f); keep() }
    private val coin: Mesh = Geo().run {
        paint(Pal.hex("#ffc83a")).surface(0.8f, 0.6f)
        lathe(floatArrayOf(0f, -0.028f, 0.17f, -0.028f, 0.175f, -0.045f, 0.21f, -0.045f, 0.225f, -0.03f, 0.225f, 0.03f, 0.21f, 0.045f, 0.175f, 0.045f, 0.17f, 0.028f, 0f, 0.028f), 32)
        paint(Pal.hex("#e79a10")).surface(0.7f, 0.4f).star(0.12f, 0.05f)
        keep()
    }
    /** A ball of two colours with a white belt, so that its rolling is seen. */
    private val ball: Mesh = Geo().run {
        fun zone(from: Int, to: Int, c: String) {
            paint(Pal.hex(c)).surface(0.92f)
            val p = ArrayList<Float>()
            for (a in from..to step 6) { val q = Math.toRadians(a.toDouble()); p.add((kotlin.math.cos(q) * R).toFloat()); p.add((kotlin.math.sin(q) * R).toFloat()) }
            lathe(p.toFloatArray(), 32)
        }
        zone(-90, -66, "#ffd13d"); zone(-66, -12, "#1f78d8"); zone(-12, 12, "#ffffff"); zone(12, 66, "#1f78d8"); zone(66, 90, "#ffd13d")
        keep()
    }

    private companion object { const val R = 0.24f; const val TILT = 24f }
}
