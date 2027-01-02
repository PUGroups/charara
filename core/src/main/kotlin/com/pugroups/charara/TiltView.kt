package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Mesh
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.Quaternion
import com.badlogic.gdx.math.Vector3
import com.pugroups.charara.logic.J
import com.pugroups.charara.logic.Kept
import com.pugroups.charara.logic.Trail
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin
import com.pugroups.charara.logic.TiltCfg
import com.pugroups.charara.logic.TiltGame
import com.pugroups.charara.logic.Tilts

/** A wooden maze that leans under the finger: the steel ball rolls past the holes, picks up the stars and ends in the lit cup. */
class TiltView(private val api: GameApi, private val cfg: TiltCfg) : GameView() {
    private val puzzle = Tilts.make(cfg)
    private var game = TiltGame(puzzle)
    private val trail = Trail()
    private val w = cfg.w
    private val h = cfg.h
    private var t = 0f
    private var hints = 0
    private var over = false
    private var finishAt = -1f
    private var wonAt = -1f
    private var fellAt = -1f
    private var rest = 0f
    private var ax = 0f
    private var ay = 0f
    private var drag = false
    private var hintAt = -99f
    private var knockAt = -1f
    private val gotAt = FloatArray(puzzle.keys.size) { -1f }
    private val turned = Quaternion()
    private val bits = Bits()

    init { api.title(api.level.name); api.enableHint(true) }

    private fun restart() { game = TiltGame(puzzle); trail.clear(); over = false; finishAt = -1f; wonAt = -1f; fellAt = -1f; gotAt.fill(-1f); ax = 0f; ay = 0f; api.sfx.swap() }
    override fun keep(lost: Boolean): Kept = from(trail, lost, hints) { true }
    override fun resume(j: J) { game.resume(j); hints = j["hn"].int; trail.add(game.keep()); for (i in gotAt.indices) if (game.got[i]) gotAt[i] = -5f }
    override fun hint(): Boolean { if (over) return false; hintAt = t; hints++; api.sfx.chime(); return true }
    private var auto = -1
    override fun demo(stage: Int) { if (stage == 0) hint() else auto = 0 }

    override fun draw(ui: Ui, dt: Float, top: Float) {
        t += dt
        if (finishAt in 0f..t) {
            finishAt = -1f
            val used = cfg.balls - game.balls
            if (game.won) api.win(if (hints == 0 && used <= 1) 3 else if (hints <= 1 && used <= 2) 2 else 1, if (used == 0) "وصلت الكرة من أول مرة." else "وصلت الكرة إلى الكأس.")
            else api.lose("سقطت كل الكرات في الحفر.")
        }
        api.pill("الكرات " + game.balls)
        val barH = 108f
        val areaH = ui.h - barH - top
        ui.gradV(-ui.ox, top, ui.w, ui.h - top, Pal.hex("#2d4a4a"), Pal.hex("#121f24"))
        val u = minOf(660f / (w + 0.8f), areaH * 1.02f / (h + 1f))
        val s = ui.solid
        val x0 = Ui.DW / 2f - w * u / 2f
        s.board(-ui.ox, top, ui.w, areaH, x0 - u * 0.5f, -u * 0.5f, x0 + u * (w + 0.5f), u * (h + 0.5f), 16f, u * 0.5f)

        // ---- the finger leans the board ----
        val p = ui.ptr
        if (p.pressed) drag = ui.enabled && p.y > top && p.y < ui.h - barH
        if (!p.down) drag = false
        var gx = 0f; var gy = 0f
        if (drag && !over) { gx = (p.x - p.downX) / 120f; gy = (p.y - p.downY) / 120f; val l = hypot(gx, gy); if (l > 1f) { gx /= l; gy /= l } }
        if (auto >= 0 && !over) { val q = puzzle.way[minOf(auto, puzzle.way.size - 1)]; val ex = q % w + 0.5f - game.x; val ey = q / w + 0.5f - game.y
            if (abs(ex) < 0.1f && abs(ey) < 0.1f) auto++
            gx = ((ex * 2.2f - game.vx * 0.55f) * 0.5f).coerceIn(-0.5f, 0.5f); gy = ((ey * 2.2f - game.vy * 0.55f) * 0.5f).coerceIn(-0.5f, 0.5f); ax = gx; ay = gy }
        val e = minOf(1f, dt * 14f); ax += (gx - ax) * e; ay += (gy - ay) * e

        // ---- the ball ----
        if (ui.enabled && !over && fellAt < 0f) {
            rest = minOf(0.05f, rest + dt)
            val had = game.got.clone()
            while (rest >= TiltGame.DT) {
                rest -= TiltGame.DT
                val ox = game.x; val oy = game.y
                game.step(ax, ay)
                val dx = game.x - ox; val dy = game.y - oy; val d = hypot(dx, dy)
                if (d > 1e-6f) turned.mulLeft(Quaternion(Vector3(dy, dx, 0f).nor(), Math.toDegrees((d / TiltGame.R).toDouble()).toFloat())).nor()
                if (game.knock > 1.3f && t - knockAt > 0.12f) { knockAt = t; api.sfx.tick() }
            }
            for (i in had.indices) if (!had[i] && game.got[i]) { gotAt[i] = t; api.sfx.chime(); trail.add(game.keep()); val c = puzzle.keys[i]; val q = s.project(x0 + (c % w + 0.5f) * u, (c / w + 0.5f) * u, 0.4f * u); bits.burst(q.x, q.y, Pal.GOLD, 16, u * 3.4f, u * 0.08f) }
            if (game.fell >= 0) { fellAt = t; api.sfx.jam(); trail.add(game.keep()); if (game.lost) { over = true; finishAt = t + 1.3f } }
            if (game.won) { over = true; wonAt = t; finishAt = t + 2.2f; api.sfx.win() }
        }
        if (fellAt >= 0f && !over && t - fellAt > 0.9f) { fellAt = -1f; game.place(); auto = if (auto >= 0) 0 else -1 }

        // ---- the picture ----
        val base = Matrix4().translate(Ui.DW / 2f, -h * u / 2f, 0f).scale(u, u, u).rotate(Vector3.X, ay * 9f).rotate(Vector3.Y, ax * 9f).translate(-w / 2f, h / 2f, 0f)
        s.draw(art.board, base, Pal.WHITE)
        for (i in puzzle.keys.indices) { val c = puzzle.keys[i]; val a = if (gotAt[i] < 0f && !game.got[i]) 0f else ((t - gotAt[i]) / 0.45f).coerceIn(0f, 1f)
            if (a < 1f) s.draw(art.star, Matrix4(base).translate(c % w + 0.5f, -(c / w + 0.5f), 0.3f + 0.05f * sin(t * 3f + i) + a * 1.2f).rotate(Vector3.Z, 15f * sin(t * 1.5f + i) + a * 240f).rotate(Vector3.Y, 22f * sin(t * 2f + i)).scale(1f - a, 1f - a, 1f - a), Pal.hex("#ffc93c"), glow = 0.15f) }
        val g = puzzle.goal
        val gm = Matrix4(base).translate(g % w + 0.5f, -(g / w + 0.5f), 0f)
        s.draw(art.cup, gm, if (game.open) Pal.hex("#3ddc84") else Pal.hex("#8a8f99"), glow = if (game.open) 0.25f + 0.2f * sin(t * 5f) else 0f, shadow = false)
        if (!game.open) s.draw(art.bars, gm, Pal.hex("#c9ced8"))
        if (t - hintAt < 9f) { // dots that run along the way
            val n = puzzle.way.size
            for (k in 0 until n * 2) { val f = k / 2f; val i = f.toInt(); if (i + 1 >= n && f > i) break; val a = puzzle.way[i]; val b = puzzle.way[minOf(i + 1, n - 1)]; val q = f - i
                val lit = 0.5f + 0.5f * sin(k * 0.6f - t * 7f)
                s.draw(art.dot, Matrix4(base).translate(Kit.lerp(a % w + 0.5f, b % w + 0.5f, q), -Kit.lerp(a / w + 0.5f, b / w + 0.5f, q), 0.02f), Pal.GOLD, alpha = 0.35f + 0.65f * lit, glow = 0.5f, shadow = false) }
        }
        var bx = game.x; var by = game.y; var z = TiltGame.R
        if (fellAt >= 0f) { val k = t - fellAt; val c = game.fell; val q = minOf(1f, k * 9f); if (c >= 0) { bx += (c % w + 0.5f - bx) * q; by += (c / w + 0.5f - by) * q }; z -= 9f * k * k }
        if (wonAt >= 0f) { val k = minOf(1f, (t - wonAt) * 6f); bx += (g % w + 0.5f - bx) * k; by += (g / w + 0.5f - by) * k; z += 0.5f * sin(minOf(1f, (t - wonAt) * 1.6f) * 3.1416f) }
        if (z > -2f) s.draw(art.ball, Matrix4(base).translate(bx, -by, z).rotate(turned), Pal.WHITE, shadow = z > 0f)
        s.flush()
        bits.draw(ui, dt)
        if (wonAt >= 0f && t - wonAt < 1.4f && (t * 9f).toInt() != ((t - dt) * 9f).toInt()) { val q = s.project(x0 + (g % w + 0.5f) * u, (g / w + 0.5f) * u, 0.5f * u); bits.burst(q.x, q.y, if ((t * 9f).toInt() % 2 == 0) Pal.GOLD else Pal.hex("#3ddc84"), 9, u * 3.5f, u * 0.09f) }
        if (drag && !over) { ui.circle(p.downX, p.downY, 62f, Pal.WHITE, 0.1f); ui.circle(p.downX + gx * 52f, p.downY + gy * 52f, 27f, Pal.WHITE, 0.32f) }

        val yy = ui.h - barH
        ui.rect(-ui.ox, yy, ui.w, barH, Pal.PANEL)
        ui.rect(-ui.ox, yy, ui.w, 2f, Pal.LINE)
        if (ui.button(24f, yy + 14f, 210f, 80f, "من جديد", false, !over, icon = "restart")) restart()
        val left = game.got.count { !it }
        ui.text(if (left == 0) "الكأس مفتوحة" else "نجوم باقية: $left", 696f, yy + 36f, 26f, Pal.INK, Al.R, Fonts.MED)
        ui.text("اضغط واسحب لتميل اللوحة", 696f, yy + 74f, 23f, Pal.MUTED, Al.R, Fonts.MED)
    }

    private val art = Art()
    override fun dispose() = art.dispose()
    private inner class Art {
        private val all = ArrayList<Mesh>()
        private fun Geo.keep(): Mesh = mesh().also { all.add(it) }
        fun dispose() { for (x in all) x.dispose() }

        val board = Geo(12000).run {
            val fw = w.toFloat(); val fh = h.toFloat()
            paint(Pal.hex("#0b0806")).surface(0.05f).flat(Geo.round(fw / 2, -fh / 2, fw + 0.2f, fh + 0.2f, 0f, 0), -0.95f)
            for (c in 0 until w * h) { val x = c % w + 0.5f; val y = -(c / w + 0.5f)
                paint(Pal.hex(if ((c % w + c / w) % 2 == 0) "#e9c48d" else "#dfb57a")).surface(0.35f, 0f, 1f)
                if (!puzzle.hole[c]) box(x, y, -0.25f, 1f, 1f, 0.25f, 0f, 0f, 0)
                else { // the cell with a real hole in it: the outline has points all round so that the hole is round
                    val n = 40; val o = FloatArray(2 * n) { k -> val a = (k / 2 + 0.5f) * 2f * Math.PI.toFloat() / n; val cx = kotlin.math.cos(a); val sy = sin(a); val r = 0.5f / maxOf(abs(cx), abs(sy)); if (k % 2 == 0) cx * r else sy * r }
                    put(x, y, -0.6f).nut(o, 0.35f, 0f, 0.6f, 0.004f, 1, 2f).home()
                    put(x, y, 0f).paint(Pal.hex("#7a2f22")).surface(0.6f).lathe(floatArrayOf(0.42f, 0f, 0.41f, 0.016f, 0.37f, 0.016f, 0.34f, -0.02f, 0.335f, -0.5f), 36).home() }
            }
            paint(Pal.hex("#8f5a30")).surface(0.5f, 0f, 1f)
            // walls in one piece where they go on
            for (y in 0 until h - 1) { var x = 0; while (x < w) { if (!puzzle.down[y * w + x]) { x++; continue }; val a = x; while (x < w && puzzle.down[y * w + x]) x++
                box((a + x) / 2f, -(y + 1f), -0.02f, x - a + 0.14f, 0.14f, 0.42f, 0.05f, 0.03f, 2) } }
            for (x in 0 until w - 1) { var y = 0; while (y < h) { if (!puzzle.right[y * w + x]) { y++; continue }; val a = y; while (y < h && puzzle.right[y * w + x]) y++
                box(x + 1f, -(a + y) / 2f, -0.02f, 0.14f, y - a + 0.14f, 0.425f, 0.05f, 0.03f, 2) } }
            paint(Pal.hex("#6b3f20")).surface(0.55f, 0f, 1f)
            for (y in floatArrayOf(0.13f, -fh - 0.13f)) box(fw / 2, y, -0.95f, fw + 0.92f, 0.4f, 1.48f, 0.08f, 0.06f, 3)
            for (x in floatArrayOf(-0.13f, fw + 0.13f)) box(x, -fh / 2, -0.95f, 0.4f, fh + 0.2f, 1.48f, 0.08f, 0.06f, 3)
            paint(Pal.hex("#e2b65c")).surface(0.85f, 0.7f); for (a in 0..1) for (b in 0..1) put(-0.15f + a * (fw + 0.3f), 0.15f - b * (fh + 0.3f), 0.53f).lathe(floatArrayOf(0.14f, 0f, 0.13f, 0.03f, 0.05f, 0.05f, 0f, 0.05f), 18).home()
            val st = puzzle.start; paint(Pal.hex("#4a7fd0")).surface(0.5f).put(st % w + 0.5f, -(st / w + 0.5f), 0f).lathe(floatArrayOf(0.4f, 0f, 0.4f, 0.008f, 0.33f, 0.008f, 0.33f, 0f), 36).home()
            keep()
        }
        val ball = Geo().run { paint(Pal.hex("#c4cdd9")).surface(0.98f, 0.75f).ball(TiltGame.R, 0f, 0f, 0f, 30)
            paint(Pal.hex("#5d83b8")).surface(0.95f, 0.6f).lathe(floatArrayOf(0.268f, -0.03f, 0.274f, -0.018f, 0.274f, 0.018f, 0.268f, 0.03f), 36); keep() }
        val star = Geo().run { paint(Color.WHITE, 1f).surface(0.9f, 0.5f).star(0.27f, 0.12f); keep() }
        val cup = Geo().run { paint(Color.WHITE, 1f).surface(0.8f, 0.3f).lathe(floatArrayOf(0.44f, 0f, 0.43f, 0.035f, 0.36f, 0.035f, 0.35f, 0.01f), 40); paint(Color.WHITE, 0.55f).lathe(floatArrayOf(0.35f, 0.006f, 0f, 0.008f), 40); paint(Color.WHITE, 1f).lathe(floatArrayOf(0.2f, 0.012f, 0.14f, 0.012f), 30); keep() }
        val bars = Geo().run { paint(Color.WHITE, 1f).surface(0.8f, 0.7f); for (i in -1..1) { box(i * 0.2f, 0f, 0.1f, 0.05f, 0.84f, 0.05f, 0f, 0.012f, 1); box(0f, i * 0.2f, 0.07f, 0.84f, 0.05f, 0.05f, 0f, 0.012f, 1) }; keep() }
        val dot = Geo().run { paint(Color.WHITE, 1f).surface(0.3f).lathe(floatArrayOf(0.07f, 0f, 0f, 0.01f), 16); keep() }
    }
}
