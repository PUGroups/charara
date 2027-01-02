package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Mesh
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.Vector3
import com.pugroups.charara.logic.HeapCfg
import com.pugroups.charara.logic.HeapGame
import com.pugroups.charara.logic.Heaps
import com.pugroups.charara.logic.J
import com.pugroups.charara.logic.Kept
import com.pugroups.charara.logic.Rng
import com.pugroups.charara.logic.Trail
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin

/** An open chest full of treasure, one thing on the other. What lies on top goes to the shelf below; three alike turn to gold dust. */
class HeapView(private val api: GameApi, private val cfg: HeapCfg) : GameView() {
    private val puzzle = Heaps.make(cfg)
    private var game = HeapGame(puzzle)
    private val trail = Trail()
    private val n = puzzle.things.size
    private var t = 0f
    private var hints = 0
    private var over = false
    private var finishAt = -1f
    private var hint = -1
    private var hintAt = -10f
    private val takenAt = FloatArray(n) { -9f }
    private val fromX = FloatArray(n)
    private val shakeAt = FloatArray(n) { -9f }
    /** What the player sees on the shelf: three alike stay until the last has come. */
    private val shelf = ArrayList<Int>()
    private val sx = FloatArray(n)
    private val bursts = ArrayList<Pair<Float, List<Int>>>()
    private val goneAt = FloatArray(n) { -1f }
    private val bits = Bits()
    /** Which thing each kind is in this level. */
    private val looks = Rng(cfg.seed + 2).shuffle((0 until 14).toMutableList())
    private var startAt = 0f

    init { api.title(api.level.name); api.enableHint(true) }

    private fun restart() { game = HeapGame(puzzle); trail.clear(); shelf.clear(); bursts.clear(); goneAt.fill(-1f); takenAt.fill(-9f); over = false; finishAt = -1f; hint = -1; startAt = t; api.sfx.swap() }
    override fun keep(lost: Boolean): Kept = from(trail, lost, hints, game::good)
    override fun resume(j: J) { game.resume(j); hints = j["hn"].int; trail.add(game.keep()); shelf.addAll(game.tray); for (i in 0 until n) if (game.gone[i] && i !in shelf) goneAt[i] = -5f; for ((k, i) in shelf.withIndex()) sx[i] = slot(k) }
    override fun hint(): Boolean {
        if (over) return false
        hint = game.way()?.firstOrNull() ?: run { api.toast("لا مخرج من هنا. ابدأ من جديد أو افتح مكانًا."); return false }
        hintAt = t; hints++; api.sfx.chime()
        return true
    }
    override fun demo(stage: Int) { startAt = t - 9f; if (stage == 0) hint() else for (i in (game.way() ?: return).let { if (stage == 1) it.take(it.size / 2 + 1) else it }) take(i) }

    private val closed get() = if (api.placePrice <= 0) 0 else HeapCfg.MORE - game.extra
    private val places get() = game.places + closed
    private val step get() = minOf(1.15f, (Heaps.W + 1f) / places)
    private fun slot(k: Int) = Heaps.W / 2f + (k - (places - 1) / 2f) * step

    private fun take(i: Int) {
        if (!game.free(i)) { shakeAt[i] = t; api.sfx.jam(); return }
        val last = shelf.indexOfLast { puzzle.things[it].kind == puzzle.things[i].kind && goneAt[it] < 0f }
        val three = game.take(i)
        shelf.add(if (last < 0) shelf.size else last + 1, i)
        takenAt[i] = t; sx[i] = slot(shelf.indexOf(i)); hint = -1
        trail.add(game.keep()); api.sfx.lift()
        if (three.isNotEmpty()) bursts.add(t + FLY + 0.1f to three)
        if (game.won) { over = true; finishAt = t + FLY + 1.6f } else if (game.lost) { over = true; finishAt = t + FLY + 0.7f }
    }

    override fun draw(ui: Ui, dt: Float, top: Float) {
        t += dt
        if (finishAt in 0f..t) {
            finishAt = -1f
            if (game.won) { val help = hints + game.extra; api.win(if (help == 0) 3 else if (help <= 2) 2 else 1, "فرغ الصندوق من كل الكنوز.") }
            else api.ranOut(game.rescue(closed), "مكان", "مكانان", "امتلأ الرف بالكنوز.") { game.addPlace(); over = false }
        }
        api.pill("الباقي " + game.left)
        val barH = 108f
        val areaH = ui.h - barH - top
        ui.gradV(-ui.ox, top, ui.w, ui.h - top, Pal.hex("#3c2a4d"), Pal.hex("#170f22"))
        val low = Heaps.D + 2.25f
        val u = minOf(680f / (Heaps.W + 1f), areaH * 0.99f / (low + 0.9f))
        val s = ui.solid
        val x0 = Ui.DW / 2f - Heaps.W / 2f * u
        s.board(-ui.ox, top, ui.w, areaH, x0 - 0.55f * u, -0.6f * u, x0 + (Heaps.W + 0.55f) * u, low * u, 13f, 1.2f * u)
        val base = Matrix4().translate(x0, 0f, 0f).scale(u, u, u)
        val shelfY = Heaps.D + 1.35f

        // ---- the finger ----
        val p = ui.ptr
        if (ui.enabled && !over && p.tap && p.tapY > top && p.tapY < ui.h - barH && t - startAt > 0.3f) {
            val hit = (0 until n).filter { !game.gone[it] }.map { i -> val o = puzzle.things[i]; val q = s.project(x0 + o.x * u, o.y * u, (o.z + 0.35f) * u); i to hypot(q.x - p.tapX, q.y - p.tapY) / u }.filter { it.second < 0.62f }
            // what lies free wins over what is buried
            (hit.filter { game.free(it.first) }.minByOrNull { it.second } ?: hit.maxByOrNull { puzzle.things[it.first].z })?.let { take(it.first) }
            for (k in game.places until places) { val q = s.project(x0 + slot(k) * u, shelfY * u, 0.1f * u); if (hypot(q.x - p.tapX, q.y - p.tapY) < step * u * 0.5f) api.offerPlace("مكان") { game.addPlace() } }
        }
        if (t - hintAt > 5f) hint = -1

        // ---- three alike burst ----
        val ready = bursts.filter { it.first <= t }
        for (b in ready) { bursts.remove(b); for (i in b.second) { goneAt[i] = t; val q = s.project(x0 + sx[i] * u, shelfY * u, 0.5f * u); bits.burst(q.x, q.y, Pal.GOLD, 12, u * 3f, u * 0.08f); bits.burst(q.x, q.y, GLOW[looks[puzzle.things[i].kind]], 8, u * 2.4f, u * 0.07f) }; api.sfx.chime(); if (game.won && bursts.isEmpty()) api.sfx.win() }
        shelf.removeAll { goneAt[it] >= 0f && t - goneAt[it] > 0.3f }

        // ---- the picture ----
        s.draw(art.chest, base, Pal.WHITE)
        for (k in 0 until places) s.draw(art.place, Matrix4(base).translate(slot(k), -shelfY, 0f).scale(step * 0.92f, 1f, 1f), if (k < game.places) Pal.hex("#5a3a24") else Pal.hex("#2c2030"), shadow = false)
        for (i in 0 until n) {
            val o = puzzle.things[i]; val look = looks[o.kind]
            val m = Matrix4(base)
            if (!game.gone[i]) {
                val fall = ease(((t - startAt) - o.z * 0.1f - i * 0.006f) / 0.4f)
                if (fall <= 0f) continue
                val shake = if (t - shakeAt[i] < 0.35f) 0.09f * sin((t - shakeAt[i]) * 50f) else 0f
                val free = game.free(i)
                m.translate(o.x + shake, -o.y, o.z + 0.3f + (1f - fall) * 5f).rotate(Vector3.Z, (o.a - 180f) * 0.42f).rotate(Vector3.X, (o.b - 0.5f) * 34f).rotate(Vector3.Y, ((o.b * 7.3f) % 1f - 0.5f) * 40f)
                if (i == hint) m.translate(0f, 0f, 0.15f + 0.12f * sin(t * 7f))
                s.draw(art.things[look], m, Pal.WHITE, glow = if (i == hint) 0.3f + 0.2f * sin(t * 7f) else if (free) 0.04f else -0.33f)
            } else {
                val k = shelf.indexOf(i); if (k < 0) continue
                sx[i] += (slot(minOf(k, places)) - sx[i]) * minOf(1f, dt * 14f)
                val f = ((t - takenAt[i]) / FLY).coerceIn(0f, 1f); val e = f * f * (3f - 2f * f)
                val g = if (goneAt[i] >= 0f) ((t - goneAt[i]) / 0.3f).coerceIn(0f, 1f) else 0f
                val z = Kit.lerp(o.z + 0.3f, 0.42f, e) + 2.2f * sin(f * 3.1416f) + g * 0.8f
                m.translate(Kit.lerp(o.x, sx[i], e), -Kit.lerp(o.y, shelfY, e), z).rotate(Vector3.Z, (o.a - 180f) * 0.42f * (1f - e)).rotate(Vector3.Y, 360f * e + 12f * sin(t * 1.6f + k)).rotate(Vector3.X, -12f * e)
                val q = Kit.lerp(1f, minOf(0.95f, step * 0.86f), e) * (1f - g); m.scale(q, q, q)
                s.draw(art.things[look], m, Pal.WHITE, glow = 0.05f + g * 0.6f)
            }
        }
        s.flush()
        for (k in game.places until places) { val q = s.project(x0 + slot(k) * u, shelfY * u, 0.08f * u); closedPlace(ui, q.x, q.y, step * u * 0.84f, u * 1.1f, 12f, api.placePrice, Pal.hex("#4a3550")) }
        bits.draw(ui, dt)

        val yy = ui.h - barH
        ui.rect(-ui.ox, yy, ui.w, barH, Pal.PANEL)
        ui.rect(-ui.ox, yy, ui.w, 2f, Pal.LINE)
        if (ui.button(24f, yy + 14f, 210f, 80f, "من جديد", false, !over, icon = "restart")) restart()
        ui.text("أماكن خالية: ${game.places - game.tray.size}", 696f, yy + 36f, 26f, Pal.INK, Al.R, Fonts.MED)
        ui.text("خذ ما لا يغطيه شيء", 696f, yy + 74f, 23f, Pal.MUTED, Al.R, Fonts.MED)
    }
    private fun ease(x: Float): Float { val k = x.coerceIn(0f, 1f); return 1f - (1f - k) * (1f - k) }

    private val art = Art()
    override fun dispose() = art.dispose()
    private inner class Art {
        private val all = ArrayList<Mesh>()
        private fun Geo.keep(): Mesh = mesh().also { all.add(it) }
        fun dispose() { for (x in all) x.dispose() }
        private val gold = Pal.hex("#f6b92e")
        private fun Geo.gold() = paint(gold).surface(0.9f, 0.75f)
        private fun Geo.wood(c: String) = paint(Pal.hex(c)).surface(0.45f, 0f, 1f)
        /** Turns a round body upright: its axis goes along y. */
        private fun up(y: Float = 0f, x: Float = 0f) = Matrix4().translate(x, y, 0f).rotate(Vector3.X, -90f)

        val chest = Geo(3000).run {
            val fw = Heaps.W; val fh = Heaps.D
            paint(Pal.hex("#5b1f38")).surface(0.1f).flat(Geo.round(fw / 2, -fh / 2, fw + 0.4f, fh + 0.4f, 0f, 0), -0.05f)
            for (i in 0..1) { wood("#9a5f2e").box(fw / 2, if (i == 0) 0.18f else -fh - 0.18f, -0.1f, fw + 0.9f, 0.42f, 1f, 0.06f, 0.05f, 2); box(if (i == 0) -0.22f else fw + 0.22f, -fh / 2, -0.1f, 0.42f, fh + 0.1f, 0.98f, 0.06f, 0.05f, 2) }
            gold(); for (a in 0..1) for (b in 0..1) { val x = -0.18f + a * (fw + 0.36f); val y = 0.15f - b * (fh + 0.3f); box(x, y, 0.5f, 0.62f, 0.6f, 0.44f, 0.08f, 0.04f, 2); ball(0.08f, x, y, 0.95f, 10) }
            for (x in floatArrayOf(fw * 0.3f, fw * 0.7f)) for (y in floatArrayOf(0.18f, -fh - 0.18f)) box(x, y, 0.5f, 0.24f, 0.48f, 0.43f, 0.02f, 0.03f, 1)
            put(fw / 2, -fh - 0.4f, 0.4f).box(0f, 0f, 0f, 0.7f, 0.16f, 0.5f, 0.06f, 0.04f, 2).home()
            wood("#7a4824").box(fw / 2, -(fh + 1.35f), -0.1f, fw + 1.1f, 1.45f, 0.12f, 0.1f, 0.03f, 2)
            keep()
        }
        val place = Geo().run { paint(Color.WHITE, 1f).surface(0.3f).box(0f, 0f, 0.02f, 1f, 1.15f, 0.03f, 0.1f, 0.01f, 1); keep() }

        /** A cut stone: an outline that goes out to the girdle and in again to the table. */
        private fun Geo.gem(k: Int, r: Float, c: String, turn: Float = 0f, sy: Float = 1f) = apply {
            paint(Pal.hex(c)).surface(0.98f, 0.25f)
            fun q(i: Int, f: Float, half: Float): FloatArray { val a = Math.toRadians((turn + (i + half) * 360.0 / k)); return floatArrayOf((kotlin.math.cos(a) * r * f).toFloat(), (kotlin.math.sin(a) * r * f * sy).toFloat()) }
            for (i in 0 until k) { val a = q(i, 1f, 0f); val b = q(i + 1, 1f, 0f); val c0 = q(i, 0.62f, 0.5f); val c1 = q(i - 1, 0.62f, 0.5f)
                flatTri(a[0], a[1], 0.02f, b[0], b[1], 0.02f, c0[0], c0[1], 0.27f); flatTri(a[0], a[1], 0.02f, c0[0], c0[1], 0.27f, c1[0], c1[1], 0.27f); flatTri(c0[0], c0[1], 0.27f, 0f, 0f, 0.29f, c1[0], c1[1], 0.27f)
                flatTri(b[0], b[1], 0.02f, a[0], a[1], 0.02f, 0f, 0f, -0.38f) }
        }
        private fun Geo.bow(r: Float, thick: Float, cx: Float = 0f, cy: Float = 0f) { val m = 30; tube(FloatArray(m) { cx + r * kotlin.math.cos(it * 2f * Math.PI.toFloat() / m) }, FloatArray(m) { cy + r * sin(it * 2f * Math.PI.toFloat() / m) }, FloatArray(m), m, thick, 12, closed = true) }

        val things = listOf(
            // a coin with a star
            Geo().run { gold().lathe(floatArrayOf(0f, -0.09f, 0.5f, -0.09f, 0.54f, -0.05f, 0.54f, 0.05f, 0.5f, 0.09f, 0.43f, 0.09f, 0.41f, 0.06f, 0f, 0.06f), 40); paint(Pal.hex("#d88a1c")).surface(0.9f, 0.7f).put(0f, 0f, 0.06f).star(0.3f, 0.05f).home(); keep() },
            Geo().gem(8, 0.52f, "#f0304a").keep(),
            Geo().gem(4, 0.6f, "#22c26a", 45f, 1.15f).keep(),
            // a pearl in its shell
            Geo().run { paint(Pal.hex("#f0b8a8")).surface(0.6f); put(Matrix4().scale(1f, 0.85f, 0.4f)).ball(0.56f, 0f, 0f, 0f, 24).home(); paint(Pal.hex("#d98f86")).surface(0.5f); for (i in -3..3) { val a = Math.toRadians(90.0 + i * 22); put(Matrix4().translate((kotlin.math.cos(a) * 0.3).toFloat(), (kotlin.math.sin(a) * 0.26).toFloat(), 0.17f).rotate(Vector3.Z, i * 22f)).box(0f, 0f, 0f, 0.03f, 0.36f, 0.05f, 0f, 0.01f, 1).home() }; paint(Pal.hex("#fff8ee")).surface(0.98f, 0.1f).ball(0.24f, 0f, -0.1f, 0.3f, 20); keep() },
            // a ring with a blue stone
            Geo().run { gold(); bow(0.36f, 0.085f, 0f, -0.14f); paint(Pal.hex("#2f7df0")).surface(0.98f, 0.2f).ball(0.21f, 0f, 0.34f, 0f, 9); gold().put(0f, 0.34f, 0f).lathe(floatArrayOf(0.2f, -0.06f, 0.24f, -0.03f, 0.24f, 0.03f, 0.2f, 0.06f), 20).home(); keep() },
            // a goblet
            Geo().run { put(up(-0.52f)); paint(Pal.hex("#dfe6ee")).surface(0.95f, 0.8f).lathe(floatArrayOf(0f, 0f, 0.3f, 0f, 0.28f, 0.06f, 0.08f, 0.12f, 0.07f, 0.4f, 0.16f, 0.46f, 0.33f, 0.62f, 0.38f, 0.85f, 0.37f, 1.06f, 0.32f, 1.06f, 0.33f, 0.85f, 0f, 0.7f), 30); gold().lathe(floatArrayOf(0.385f, 0.82f, 0.4f, 0.84f, 0.4f, 0.9f, 0.385f, 0.92f), 30); home(); paint(Pal.hex("#e8304a")).surface(0.95f).ball(0.08f, 0f, 0.35f, 0.37f, 12); keep() },
            // a crown
            Geo().run { put(up(-0.34f)); gold().lathe(floatArrayOf(0.44f, 0f, 0.48f, 0.02f, 0.48f, 0.24f, 0.45f, 0.26f, 0.42f, 0.24f, 0.42f, 0f), 36); home()
                for (i in 0 until 8) { val a = i * 45f; put(Matrix4().translate(0f, -0.1f, 0f).rotate(Vector3.Y, a).translate(0f, 0f, 0.45f)); gold().slab(floatArrayOf(-0.16f, 0f, 0.16f, 0f, 0f, 0.48f), -0.03f, 0.06f, 0.015f, 1, bottom = true); paint(Pal.hex(if (i % 2 == 0) "#e8304a" else "#2f7df0")).surface(0.95f).ball(0.07f, 0f, 0.5f, 0f, 10); ball(0.06f, 0f, -0.1f, 0.05f, 10); home() }; keep() },
            // a key
            Geo().run { gold(); bow(0.2f, 0.075f, 0f, 0.36f); box(0f, -0.2f, -0.06f, 0.13f, 0.74f, 0.12f, 0.03f, 0.03f, 2, bottom = true); box(0.14f, -0.46f, -0.05f, 0.22f, 0.1f, 0.1f, 0f, 0.02f, 1, bottom = true); box(0.12f, -0.28f, -0.05f, 0.17f, 0.09f, 0.1f, 0f, 0.02f, 1, bottom = true); keep() },
            Geo().run { paint(Pal.hex("#ffd84a")).surface(0.95f, 0.6f).star(0.58f, 0.2f); keep() },
            // an oil lamp
            Geo().run { put(up(-0.34f)); paint(Pal.hex("#e0912e")).surface(0.9f, 0.7f).lathe(floatArrayOf(0f, 0f, 0.22f, 0f, 0.2f, 0.05f, 0.1f, 0.1f, 0.24f, 0.18f, 0.36f, 0.32f, 0.3f, 0.46f, 0.12f, 0.54f, 0.06f, 0.6f, 0.07f, 0.68f, 0f, 0.72f), 28); home(); tube(floatArrayOf(0.28f, 0.42f, 0.54f, 0.62f), floatArrayOf(-0.08f, -0.06f, 0.04f, 0.16f), FloatArray(4), 4, 0.07f, 10)
                val m = 12; tube(FloatArray(m) { -0.4f - 0.17f * sin(it * 3.1416f / (m - 1)) + 0.08f }, FloatArray(m) { -0.16f + it * 0.3f / (m - 1) }, FloatArray(m), m, 0.04f, 8); keep() },
            // a bar of gold
            Geo().run { gold().put(0f, 0f, -0.18f).slab(Geo.round(0f, 0f, 1.06f, 0.6f, 0.03f, 2), 0f, 0.34f, 0.11f, 1, bottom = true).home(); paint(Pal.hex("#d88a1c")).surface(0.85f, 0.7f).box(0f, 0f, 0.155f, 0.5f, 0.2f, 0.02f, 0.03f, 0.006f, 1); keep() },
            Geo().gem(6, 0.55f, "#a050e8", 30f).keep(),
            // a small jar
            Geo().run { put(up(-0.52f)); paint(Pal.hex("#2aa7b8")).surface(0.92f).lathe(floatArrayOf(0f, 0f, 0.2f, 0f, 0.3f, 0.2f, 0.37f, 0.44f, 0.32f, 0.66f, 0.15f, 0.8f, 0.14f, 0.92f, 0.23f, 1.02f, 0.2f, 1.04f, 0f, 0.9f), 30); paint(Pal.hex("#fff3d6")).surface(0.8f).lathe(floatArrayOf(0.363f, 0.38f, 0.378f, 0.4f, 0.378f, 0.48f, 0.36f, 0.5f), 30); gold().lathe(floatArrayOf(0.15f, 0.82f, 0.17f, 0.84f, 0.17f, 0.88f, 0.15f, 0.9f), 24); home(); keep() },
            // a silver bell
            Geo().run { put(up(-0.44f)); paint(Pal.hex("#cfd8e4")).surface(0.95f, 0.8f).lathe(floatArrayOf(0.4f, 0f, 0.44f, 0.03f, 0.4f, 0.1f, 0.3f, 0.3f, 0.26f, 0.56f, 0.15f, 0.7f, 0f, 0.74f), 30); paint(Pal.hex("#e8304a")).surface(0.6f).lathe(floatArrayOf(0.33f, 0.22f, 0.345f, 0.24f, 0.32f, 0.32f, 0.3f, 0.34f), 30); home(); gold().ball(0.11f, 0f, -0.46f, 0f, 14); bow(0.1f, 0.035f, 0f, 0.38f); keep() },
        )
    }

    companion object {
        private const val FLY = 0.42f
        private val GLOW = listOf("#f6b92e", "#f0304a", "#22c26a", "#f0b8a8", "#2f7df0", "#dfe6ee", "#f6b92e", "#f6b92e", "#ffd84a", "#e0912e", "#f6b92e", "#a050e8", "#2aa7b8", "#cfd8e4").map { Pal.hex(it) }
    }
}
