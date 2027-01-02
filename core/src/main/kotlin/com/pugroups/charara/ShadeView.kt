package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Mesh
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.Vector3
import com.pugroups.charara.logic.J
import com.pugroups.charara.logic.Kept
import com.pugroups.charara.logic.Trail
import kotlin.math.abs
import kotlin.math.sin
import com.pugroups.charara.logic.ShadeCfg
import com.pugroups.charara.logic.ShadeGame
import com.pugroups.charara.logic.Shades

/** A yard between two walls: towers of cubes are built so that their shadows fill the picture on both walls at once, with as few cubes as there can be. */
class ShadeView(private val api: GameApi, private val cfg: ShadeCfg) : GameView() {
    private val puzzle = Shades.make(cfg)
    private var game = ShadeGame(puzzle)
    private val trail = Trail()
    private val w = cfg.w
    private val d = cfg.d
    private var t = 0f
    private var hints = 0
    private var over = false
    private var finishAt = -1f
    private var wonAt = -1f
    private var away = false
    private var yaw = 45f
    private var pitch = 33f
    private var yaw0 = 0f
    private var pitch0 = 0f
    private var turn = false
    private val popAt = FloatArray(w * d) { -9f }
    private var hintField = -1
    private var hintAt = -10f
    private val bits = Bits()

    init { api.title(api.level.name); api.enableHint(true) }

    private fun restart() { game = ShadeGame(puzzle); trail.clear(); over = false; finishAt = -1f; wonAt = -1f; hintField = -1; away = false; api.sfx.swap() }
    override fun keep(lost: Boolean): Kept = from(trail, lost, hints, game::good)
    override fun resume(j: J) { game.resume(j); hints = j["hn"].int; trail.add(game.keep()) }
    override fun hint(): Boolean {
        if (over) return false
        val c = game.help(); if (c < 0) return false
        hintField = c; hintAt = t; popAt[c] = t; hints++; api.sfx.chime(); trail.add(game.keep()); end()
        return true
    }
    override fun demo(stage: Int) { if (stage == 0) hint() else for (c in puzzle.tall.indices.filter { puzzle.tall[it] > 0 }.take(if (stage == 1) w / 2 else 99)) while (game.tall[c] < puzzle.tall[c] && game.add(c)) { popAt[c] = t; end() } }
    private fun end() { if (game.won) { over = true; wonAt = t; finishAt = t + 2.3f; api.sfx.win() } else if (game.lost) { over = true; finishAt = t + 1.3f } }

    override fun draw(ui: Ui, dt: Float, top: Float) {
        t += dt
        if (finishAt in 0f..t) {
            finishAt = -1f
            if (game.won) api.win(if (hints == 0 && game.moved <= puzzle.cubes + 1) 3 else if (hints <= 1) 2 else 1, "اكتمل الظلان بـ ${puzzle.cubes} مكعبًا.")
            else api.lose("انتهت الوضعات ولم يكتمل الظلان.")
        }
        api.pill("الوضعات " + game.left)
        val barH = 124f
        val areaH = ui.h - barH - top
        ui.gradV(-ui.ox, top, ui.w, ui.h - top, Pal.hex("#f3b26a"), Pal.hex("#7c4a6e"))
        val s = ui.solid
        // the whole yard with its walls, seen over a corner
        val rad = (w + d) * 0.3536f
        val u = minOf(690f / (rad * 2f + 0.7f), areaH * 0.95f / (rad * 1.25f + cfg.h * 0.95f + 1.2f))
        s.board(-ui.ox, top, ui.w, areaH, 360f - 345f, -areaH / 2f * 0.96f, 360f + 345f, areaH / 2f * 0.96f, 0f, 0f)

        // ---- the finger: a stroke turns the yard, a tap sets a cube ----
        val p = ui.ptr
        if (p.pressed) { turn = ui.enabled && p.y > top && p.y < ui.h - barH; yaw0 = yaw; pitch0 = pitch }
        if (!p.down) turn = false
        if (turn && abs(p.x - p.downX) + abs(p.y - p.downY) > 26f) { yaw = (yaw0 + (p.x - p.downX) * 0.16f).coerceIn(14f, 76f); pitch = (pitch0 + (p.y - p.downY) * 0.12f).coerceIn(20f, 66f) }
        val base = Matrix4().translate(360f, 0f, 0f).scale(u, u, u).rotate(Vector3.X, pitch).rotate(Vector3.Y, yaw).translate(-w / 2f, -cfg.h * 0.42f, -d / 2f)
        fun at(x: Float, y: Float, z: Float): Vector3 { val q = Vector3(x, y, z).mul(base); return s.project(q.x, -q.y, q.z) }
        if (ui.enabled && !over && p.tap && abs(p.tapX - p.downX) + abs(p.tapY - p.downY) < 26f && p.tapY > top && p.tapY < ui.h - barH) {
            fun inside(vararg v: Vector3): Boolean { var sign = 0; for (i in v.indices) { val a = v[i]; val b = v[(i + 1) % v.size]; val k = (b.x - a.x) * (p.tapY - a.y) - (b.y - a.y) * (p.tapX - a.x); val g = if (k > 0) 1 else -1; if (sign == 0) sign = g else if (g != sign) return false }; return true }
            // what is nearest to the eye comes first: small x, large y
            val hit = game.tall.indices.sortedByDescending { it / w - it % w }.firstOrNull { c -> val x = (c % w).toFloat(); val z = (c / w).toFloat(); val h = game.tall[c].toFloat()
                inside(at(x, h, z), at(x + 1, h, z), at(x + 1, h, z + 1), at(x, h, z + 1)) || h > 0f && (inside(at(x, 0f, z + 1), at(x + 1, 0f, z + 1), at(x + 1, h, z + 1), at(x, h, z + 1)) || inside(at(x, 0f, z), at(x, 0f, z + 1), at(x, h, z + 1), at(x, h, z))) }
            if (hit != null) {
                if (away) { if (game.take(hit)) { api.sfx.lift(); popAt[hit] = t; trail.add(game.keep()) } else api.sfx.miss() }
                else if (game.add(hit)) { api.sfx.snap(); popAt[hit] = t; trail.add(game.keep()); end() }
                else { api.sfx.miss(); if (puzzle.shut[hit]) api.toast("هنا ماء لا يُبنى فيه.", 1.6f) else if (game.standing >= puzzle.cubes) api.toast("كل المكعبات في الساحة. أزل مكعبًا لتنقله.", 2.2f) else if (game.pinned[hit]) api.toast("هذا البرج في مكانه الصحيح.", 1.8f) }
            }
        }

        // ---- the picture ----
        s.draw(art.yard, base, Pal.WHITE)
        fun cell(m: Matrix4, want: Boolean, dark: Boolean, wave: Float) {
            if (!want && !dark) return
            s.draw(if (want && !dark) art.frame else art.cell, m, if (want && dark) Pal.hex("#3b2a5c") else if (want) Pal.hex("#5b4684") else Pal.hex("#e2483a"), glow = wave, shadow = false)
        }
        for (h in 0 until cfg.h) {
            for (x in 0 until w) cell(Matrix4(base).translate(x + 0.5f, h + 0.5f, 0.012f), h < puzzle.back[x], h < game.back(x), glow(x + h))
            for (y in 0 until d) cell(Matrix4(base).translate(w - 0.012f, h + 0.5f, y + 0.5f).rotate(Vector3.Y, -90f), h < puzzle.side[y], h < game.side(y), glow(d - y + h))
        }
        for (c in game.tall.indices) {
            val x = c % w + 0.5f; val z = c / w + 0.5f
            val pop = ((t - popAt[c]) / 0.22f).coerceIn(0f, 1f)
            for (h in 0 until game.tall[c]) { val last = h == game.tall[c] - 1
                val fall = if (last && !away) (1f - pop) * (1f - pop) * 1.2f else 0f
                s.draw(art.cube, Matrix4(base).translate(x, h + 0.5f + fall, z), if (game.pinned[c]) Pal.hex("#f2b431") else CUBES[(c % w + c / w + h) % 2], glow = if (c == hintField && t - hintAt < 3f) 0.25f + 0.2f * sin(t * 8f) else glow(c % w + h)) }
        }
        s.flush()
        for (c in game.tall.indices) if (game.tall[c] > 1) { val q = at(c % w + 0.5f, game.tall[c] + 0.02f, c / w + 0.5f); ui.text("${game.tall[c]}", q.x, q.y, u * 0.34f, Pal.hex("#4a2a14"), Al.C, Fonts.BOLD, 0.75f) }
        bits.draw(ui, dt)
        if (wonAt >= 0f && t - wonAt < 1.6f && (t * 8f).toInt() != ((t - dt) * 8f).toInt()) bits.burst(360f + sin(t * 37f) * 240f, top + areaH * (0.35f + 0.15f * sin(t * 23f)), Pal.GOLD, 10, u * 3f, u * 0.08f)

        val yy = ui.h - barH
        ui.rect(-ui.ox, yy, ui.w, barH, Pal.PANEL)
        ui.rect(-ui.ox, yy, ui.w, 2f, Pal.LINE)
        if (ui.button(20f, yy + 20f, 128f, 84f, "ضع", !away, !over)) { away = false; api.sfx.tick() }
        if (ui.button(158f, yy + 20f, 128f, 84f, "أزل", away, !over)) { away = true; api.sfx.tick() }
        if (ui.iconButton("restart", 298f, yy + 22f, 80f) && !over) restart()
        ui.text("المكعبات: ${puzzle.cubes - game.standing}", 700f, yy + 42f, 27f, Pal.INK, Al.R, Fonts.MED)
        ui.text("املأ الظل على الجدارين", 700f, yy + 82f, 22f, Pal.MUTED, Al.R, Fonts.MED)
    }
    private fun glow(k: Int): Float = if (wonAt < 0f) 0f else { val q = (t - wonAt) * 9f - k; if (q in 0f..3f) 0.45f * sin(q / 3f * 3.1416f) else 0f }

    private val art = Art()
    override fun dispose() = art.dispose()
    private inner class Art {
        private val all = ArrayList<Mesh>()
        private fun Geo.keep(): Mesh = mesh().also { all.add(it) }
        fun dispose() { for (x in all) x.dispose() }

        /** The yard: y is up, x along the back wall, z towards the front. */
        val yard = Geo(6000).run {
            val fw = w.toFloat(); val fd = d.toFloat(); val fh = cfg.h.toFloat()
            fun up(x: Float, z: Float) = Matrix4().translate(x, 0f, z).rotate(Vector3.X, -90f)
            put(up(fw / 2, fd / 2)).paint(Pal.hex("#8a5f42")).surface(0.15f).box(0f, 0f, -0.45f, fw + 0.5f, fd + 0.5f, 0.4f, 0.1f, 0.05f, 2).home()
            for (c in 0 until w * d) put(up(c % w + 0.5f, c / w + 0.5f)).let { if (puzzle.shut[c]) { paint(Pal.hex("#35a9d0")).surface(0.95f).box(0f, 0f, -0.1f, 0.86f, 0.86f, 0.07f, 0.1f, 0.02f, 1); paint(Pal.hex("#c9b48e")).surface(0.3f).ring(Geo.round(0f, 0f, 0.96f, 0.96f, 0.12f, 5), Geo.round(0f, 0f, 0.8f, 0.8f, 0.1f, 5), -0.1f, 0.05f) }
                else paint(Pal.hex(if ((c % w + c / w) % 2 == 0) "#f0dcb4" else "#e2c897")).surface(0.3f).box(0f, 0f, -0.08f, 0.97f, 0.97f, 0.08f, 0.04f, 0.02f, 1) }.home()
            // two plastered walls with a grid, and a coping on top
            paint(Pal.hex("#fbf0dc")).surface(0.15f).box(fw / 2, fh / 2, -0.25f, fw + 0.02f, fh, 0.25f, 0f, 0f, 0)
            put(Matrix4().translate(fw, 0f, 0f).rotate(Vector3.Y, -90f)).box(fd / 2, fh / 2, -0.25f, fd + 0.02f, fh, 0.25f, 0f, 0f, 0).home()
            paint(Pal.hex("#e8d6b6")).surface(0.1f)
            for (i in 1 until w) box(i.toFloat(), fh / 2, 0f, 0.02f, fh, 0.004f, 0f, 0f, 0); for (i in 1 until cfg.h) box(fw / 2, i.toFloat(), 0f, fw, 0.02f, 0.004f, 0f, 0f, 0)
            put(Matrix4().translate(fw, 0f, 0f).rotate(Vector3.Y, -90f)); for (i in 1 until d) box(i.toFloat(), fh / 2, 0f, 0.02f, fh, 0.004f, 0f, 0f, 0); for (i in 1 until cfg.h) box(fd / 2, i.toFloat(), 0f, fd, 0.02f, 0.004f, 0f, 0f, 0); home()
            paint(Pal.hex("#c8713c")).surface(0.3f)
            put(up(fw / 2 + 0.12f, -0.13f)).box(0f, 0f, fh, fw + 0.55f, 0.36f, 0.14f, 0.03f, 0.04f, 2); put(up(fw + 0.13f, fd / 2)).box(0f, 0f, fh, 0.36f, fd + 0.2f, 0.14f, 0.03f, 0.04f, 2).home()
            keep()
        }
        val cell = Geo().run { paint(Color.WHITE, 1f).surface(0.2f).box(0f, 0f, 0f, 0.97f, 0.97f, 0.01f, 0f, 0f, 0); keep() }
        val frame = Geo().run { paint(Color.WHITE, 1f).surface(0.2f).ring(Geo.round(0f, 0f, 0.94f, 0.94f, 0.08f, 4), Geo.round(0f, 0f, 0.72f, 0.72f, 0.05f, 4), 0f, 0.012f); paint(Color.WHITE, 1f).put(Matrix4().rotate(Vector3.Z, 45f)).flat(Geo.round(0f, 0f, 0.2f, 0.2f, 0f, 0), 0.01f).home(); keep() }
        val cube = Geo().run { paint(Color.WHITE, 1f).surface(0.55f).cube(0.485f, 0.05f); keep() }
    }
    companion object { private val CUBES = listOf(Pal.hex("#3fb5a8"), Pal.hex("#57c8b4")) }
}
