package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.pugroups.charara.logic.PathCfg
import com.pugroups.charara.logic.PathMaze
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
        clear()
    }

    private fun clear() {
        line.clear()
        line.add(floatArrayOf(maze.midX(maze.start).toFloat(), maze.midY(maze.start).toFloat()))
        gotCoin = false
        drawing = false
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
        ui.rrect(14f, areaTop, 692f, areaH + 14f, 28f, Pal.hex("#f3e4c4"))
        val cs = minOf(660f / cfg.w, (areaH - 20f) / cfg.h)
        val x0 = (Ui.DW - cs * cfg.w) / 2f
        val y0 = areaTop + 7f + (areaH - cs * cfg.h) / 2f
        fun px(x: Float) = x0 + x * cs
        fun py(y: Float) = y0 + y * cs

        // the finger: a stroke starts near the end of the line
        val p = ui.ptr
        if (ui.enabled && !over && rolled < 0f) {
            val ux = (p.x - x0) / cs
            val uy = (p.y - y0) / cs
            if (p.pressed && hypot(ux - line.last()[0], uy - line.last()[1]) < 0.7f) { drawing = true; started = true }
            if (!p.down) drawing = false
            if (drawing) extend(ux, uy)
        }

        for (w in maze.walls) {
            val ax = px(w.x1.toFloat()); val ay = py(w.y1.toFloat()); val bx = px(w.x2.toFloat()); val by = py(w.y2.toFloat())
            ui.line(ax, ay + 3f, bx, by + 3f, 11f, Pal.hex("#7b6a4d"))
            ui.circle(ax, ay + 3f, 5.5f, Pal.hex("#7b6a4d"))
            ui.circle(bx, by + 3f, 5.5f, Pal.hex("#7b6a4d"))
            ui.line(ax, ay, bx, by, 9f, Pal.hex("#a8977a"))
            ui.circle(ax, ay, 4.5f, Pal.hex("#a8977a"))
            ui.circle(bx, by, 4.5f, Pal.hex("#a8977a"))
        }

        if (hintUntil > t) {
            for (i in hintFrom until minOf(maze.solution.size, hintFrom + 6)) {
                val c = maze.solution[i]
                ui.circle(px(maze.midX(c).toFloat()), py(maze.midY(c).toFloat()), cs * 0.09f, Pal.hex("#f4a020"), 0.6f + 0.35f * sin(t * 8f - i))
            }
        }

        val red = Pal.hex("#e2343f")
        for (i in 1 until line.size) {
            val a = line[i - 1]; val b = line[i]
            ui.line(px(a[0]), py(a[1]), px(b[0]), py(b[1]), 9f, red)
            ui.circle(px(b[0]), py(b[1]), 4.5f, red)
        }
        if (rolled < 0f && line.size > 1) ui.circle(px(line.last()[0]), py(line.last()[1]), 11f + 2f * sin(t * 6f), red)

        val r = cs * 0.24f
        if (!gotCoin) Kit.coin(UiPainter(ui), px(maze.midX(maze.coin).toFloat()), py(maze.midY(maze.coin).toFloat()), r * 1.7f)
        val gx = px(maze.midX(maze.goal).toFloat())
        val gy = py(maze.midY(maze.goal).toFloat())
        ui.circle(gx, gy, r * (1.25f + 0.1f * sin(t * 4f)), Pal.GOLD, 0.35f)
        ui.icon("star", gx, gy, r * 2.1f, Pal.hex("#f2a900"))

        // the ball: rolls along the line once it is complete
        var bx = line[0][0]
        var by = line[0][1]
        if (rolled >= 0f) {
            var length = 0f
            for (i in 1 until line.size) length += hypot(line[i][0] - line[i - 1][0], line[i][1] - line[i - 1][1])
            rolled += dt * maxOf(4f, length / 2f)
            var rest = rolled
            var i = 1
            while (i < line.size) {
                val d = hypot(line[i][0] - line[i - 1][0], line[i][1] - line[i - 1][1])
                if (rest <= d) break
                rest -= d
                i++
            }
            if (i >= line.size) {
                bx = line.last()[0]; by = line.last()[1]
                if (!over) { over = true; finishAt = t + 0.8f; api.sfx.win() }
            } else {
                val d = hypot(line[i][0] - line[i - 1][0], line[i][1] - line[i - 1][1]).coerceAtLeast(1e-4f)
                bx = line[i - 1][0] + (line[i][0] - line[i - 1][0]) * rest / d
                by = line[i - 1][1] + (line[i][1] - line[i - 1][1]) * rest / d
            }
        }
        ball(ui, px(bx), py(by), r, rolled)

        val barY = ui.h - barH
        ui.rect(-ui.ox, barY, ui.w, barH, Pal.PANEL)
        ui.rect(-ui.ox, barY, ui.w, 2f, Pal.LINE)
        if (ui.button(24f, barY + 14f, 210f, 80f, "امسح الخط", false, !over && rolled < 0f, icon = "eraser")) { clear(); api.sfx.swap() }
        ui.text("ارسم طريق الكرة إلى النجمة", 696f, barY + 54f, 26f, Pal.MUTED, Al.R, Fonts.MED)
    }

    private fun ball(ui: Ui, x: Float, y: Float, r: Float, spin: Float) {
        val blue: Color = Pal.hex("#2f86d6")
        ui.ellipse(x, y + r * 0.95f, r * 0.9f, r * 0.3f, Pal.BLACK, 0.22f)
        ui.circle(x, y, r, mix(blue, Pal.BLACK, 0.3f))
        ui.circle(x, y - 1.5f, r * 0.86f, blue)
        val a = maxOf(0f, spin) * 5f
        ui.circle(x + kotlin.math.cos(a) * r * 0.45f, y + sin(a) * r * 0.45f, r * 0.16f, Pal.WHITE, 0.85f)
        ui.circle(x - r * 0.3f, y - r * 0.38f, r * 0.24f, Pal.WHITE, 0.55f)
    }
}
