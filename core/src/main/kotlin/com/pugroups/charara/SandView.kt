package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Mesh
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.Vector3
import com.pugroups.charara.logic.SandCfg
import com.pugroups.charara.logic.SandGame
import com.pugroups.charara.logic.Sands
import kotlin.math.hypot
import kotlin.math.sin

/** A glass case full of earth with pockets of coloured sand: the finger digs, the sand runs, and every bottle below is filled with its own colour. */
class SandView(private val api: GameApi, private val cfg: SandCfg) : GameView() {
    private val puzzle = Sands.make(cfg)
    private var game = SandGame(puzzle)
    private val n = puzzle.mouth.size
    private var t = 0f
    private var hints = 0
    private var over = false
    private var finishAt = -1f
    private var wonAt = -1f
    private var lostWhy = ""
    private var due = 0f
    private var lx = -1f
    private var ly = -1f
    private var hintB = -1
    private var hintAt = -10f
    private var dust = 0f
    private val last = IntArray(n)
    private val flow = FloatArray(n)
    private val bits = Bits()

    init { api.title(api.level.name); api.enableHint(true) }

    private fun restart() { game = SandGame(puzzle); over = false; finishAt = -1f; wonAt = -1f; hintB = -1; last.fill(0); seen = -1; api.sfx.swap() }

    override fun hint(): Boolean {
        if (over) return false
        hintB = (0 until n).firstOrNull { game.right[it] < puzzle.need[it] } ?: return false
        hintAt = t; hints++
        api.sfx.chime()
        return true
    }
    override fun demo(stage: Int) { if (stage == 0) hint() else for (w in puzzle.way.take(if (stage == 1) 1 else n)) { Sands.follow(game, w); if (stage > 1) repeat(700) { game.step() } } }

    override fun draw(ui: Ui, dt: Float, top: Float) {
        t += dt
        if (finishAt in 0f..t) {
            finishAt = -1f
            if (wonAt >= 0f) { val share = (0 until n).minOf { game.right[it] * 100 / puzzle.poured[it] }; api.win(if (hints == 0 && share >= 88) 3 else if (share >= 70 && hints <= 1) 2 else 1, "امتلأت الزجاجات بالرمل الملوّن.") }
            else api.lose(lostWhy)
        }
        api.pill("الزجاجات ${(0 until n).count { game.right[it] >= puzzle.need[it] }}/$n")

        val barH = 108f
        val areaH = ui.h - barH - top
        ui.gradV(-ui.ox, top, ui.w, ui.h - top, Pal.hex("#c98f58"), Pal.hex("#5a3620"))
        val glassH = 176f
        val c = minOf(660f / W, (areaH - glassH - 44f) / H)
        val x0 = (Ui.DW - c * W) / 2f; val y0 = top + (areaH - glassH - c * H) * 0.45f

        // ---- the finger digs ----
        val p = ui.ptr
        if (ui.enabled && !over && p.down && p.downY > y0 - 20f && p.downY < y0 + c * H + 20f) {
            val gx = (p.x - x0) / c; val gy = (p.y - y0) / c
            if (p.pressed || lx < 0f) { lx = gx; ly = gy }
            val d = hypot(gx - lx, gy - ly); val k = maxOf(1, (d / 1.5f).toInt())
            var any = false
            for (i in 1..k) any = game.dig(lx + (gx - lx) * i / k, ly + (gy - ly) * i / k, SandGame.DIG) || any
            lx = gx; ly = gy
            if (any) { dust -= dt; if (dust <= 0f) { dust = 0.09f; api.sfx.tick(); bits.burst(p.x, p.y, Pal.hex("#a8744a"), 4, 120f, 7f) } }
        } else lx = -1f

        // ---- the sand runs ----
        if (wonAt < 0f || t < wonAt + 1f) {
            due = minOf(due + dt * 125f, 6f)
            while (due >= 1f) { due -= 1f; if (game.moving) game.step() }
        }
        for (b in 0 until n) { val m = game.right[b] + game.wrong[b]; flow[b] = if (m > last[b]) 1f else maxOf(0f, flow[b] - dt * 5f); if (last[b] < puzzle.need[b] && game.right[b] >= puzzle.need[b]) api.sfx.chime(); last[b] = m }
        if (!over) {
            if (game.won) { over = true; wonAt = t + 0.5f; finishAt = t + 2.8f; api.sfx.win() }
            else if (game.spoilt >= 0) { over = true; lostWhy = "اختلط في الزجاجة رمل بلون آخر."; finishAt = t + 1.3f; api.sfx.jam() }
            else if (!game.moving && game.short() >= 0) { over = true; lostWhy = "لم يبقَ رمل يكفي لملء الزجاجة."; finishAt = t + 1.3f; api.sfx.jam() }
        }

        paint()
        ui.rect(x0 - 2f, y0 - 2f, c * W + 4f, c * H + 4f, Pal.hex("#2b1a10"))
        ui.image(tex, x0, y0, c * W, c * H)
        if (hintB >= 0) {
            if (t - hintAt > 7f) hintB = -1 else {
                val w = puzzle.way[hintB]
                for (i in 1 until w.size) { val g = 0.5f + 0.5f * sin(t * 7f - i * 0.8f); ui.circle(x0 + (w[i] % W + 0.5f) * c, y0 + (w[i] / W + 0.5f) * c, 9f + 3f * g, Pal.WHITE, 0.35f + 0.5f * g) }
            }
        }

        // ---- the case and the bottles ----
        val s = ui.solid
        val yb = y0 + c * H
        s.board(-ui.ox, top, ui.w, areaH, 0f, 0f, 720f, 720f * areaH / ui.w, 0f, 0f, fov = 6f)
        // design units of this scene are those of the screen, measured from (0, top)
        fun at(x: Float, y: Float, z: Float) = Matrix4().translate(x, -(y - top) + ((720f * areaH / ui.w) - areaH) / 2f * 0f, z)
        val q0 = s.pick(0f, top, 0f).let { Vector3(it) }; val q1 = Vector3(s.pick(720f, top + areaH, 0f))
        val k = (q1.x - q0.x) / 720f
        val root = Matrix4().translate(q0.x, -q0.y, 0f).scale(k, k, k).translate(0f, top, 0f)
        s.draw(art.frame, Matrix4(root).translate(x0, -y0, 0f).scale(c, c, c), Pal.WHITE)
        val bw = minOf(c * W / n * 0.46f, 78f); val bh = glassH - 34f
        for (b in 0 until n) {
            val cx = x0 + (puzzle.mouth[b] + SandGame.MOUTH / 2f) * c
            val m = Matrix4(root).translate(cx, -(yb + 20f + bh), 0f)
            val neck = SandGame.MOUTH * c * 0.55f
            val col = Pal.hex(COLORS[b])
            // the sand in it, layer upon layer
            val full = puzzle.poured[b] * 1.06f
            var y = 0f
            for (r in game.inside[b]) { val h = r.n / full * (bh * 0.74f); s.draw(art.layer, Matrix4(m).translate(0f, 5f + y, 0f).scale(bw * 0.9f, h + 0.6f, bw * 0.9f), tint(r.color)); y += h }
            if (flow[b] > 0.1f) s.draw(art.layer, Matrix4(m).translate(0f, 5f + y, 0f).scale(c * 1.6f * flow[b], maxOf(1f, bh + 20f - y), c * 1.6f), tint(game.inside[b].lastOrNull()?.color ?: b), shadow = false)
            // how much is wanted
            val done = game.right[b] >= puzzle.need[b]
            val g = if (done) 0.35f + (if (wonAt >= 0f) 0.3f * sin(t * 8f) else 0f) else 0f
            s.draw(art.ring, Matrix4(m).translate(0f, 5f + puzzle.need[b] / full * (bh * 0.74f), 0f).scale(bw, 5f, bw), if (done) Pal.hex("#39d07a") else Pal.WHITE, glow = 0.3f + g, shadow = false)
            s.draw(art.collar, Matrix4(m).translate(0f, bh, 0f).scale(neck, 20f, neck), col, glow = g)
            s.draw(art.foot, Matrix4(m).scale(bw, 8f, bw), col, glow = g)
            s.glass(art.bottle(neck / bw), Matrix4(m).scale(bw, bh, bw), mix(col, Pal.WHITE, 0.65f), 0.3f)
        }
        s.flush()
        bits.draw(ui, dt)
        if (wonAt in 0f..t && (t * 9f).toInt() != ((t - dt) * 9f).toInt()) { val b = (t * 9f).toInt() % n; bits.burst(x0 + (puzzle.mouth[b] + 5f) * c, yb + 60f, Pal.hex(COLORS[b]), 8, 260f, 9f) }

        val byy = ui.h - barH
        ui.rect(-ui.ox, byy, ui.w, barH, Pal.PANEL)
        ui.rect(-ui.ox, byy, ui.w, 2f, Pal.LINE)
        if (ui.button(24f, byy + 14f, 210f, 80f, "من جديد", false, !over, icon = "restart")) restart()
        ui.text("احفر طريقًا لكل لون", 696f, byy + 36f, 26f, Pal.INK, Al.R, Fonts.MED)
        ui.text("كل زجاجة تريد لون عنقها فقط", 696f, byy + 74f, 23f, Pal.MUTED, Al.R, Fonts.MED)
    }
    private fun tint(c: Int) = Pal.hex(if (c < COLORS.size) COLORS[c] else "#8d8a86")

    // ---------- the picture of the earth: two points to a cell ----------
    private val pix = Pixmap(W * 2, H * 2, Pixmap.Format.RGBA8888)
    private val tex = Texture(pix).also { it.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear) }
    private var seen = -1
    private val noise = IntArray(W * H * 4) { i -> var h = i * 374761393 + 668265263; h = (h xor (h ushr 13)) * 1274126177; ((h xor (h ushr 16)) and 255) - 128 }
    private val sands = Array(SandGame.GREY + 1) { c -> val k = tint(c); intArrayOf((k.r * 255).toInt(), (k.g * 255).toInt(), (k.b * 255).toInt()) }
    private fun paint() {
        if (seen == game.stamp) return
        seen = game.stamp
        val b = pix.pixels; val w = W * 2; val cell = game.cell
        fun v(x: Int, y: Int): Int = if (x < 0 || x >= W) 1 else if (y < 0) 1 else if (y >= H) 2 else cell[y * W + x].toInt()
        for (y in 0 until H * 2) for (x in 0 until w) {
            val cx = x shr 1; val cy = y shr 1; val dx = if (x and 1 == 0) -1 else 1; val dy = if (y and 1 == 0) -1 else 1
            var c = v(cx, cy)
            // corners of the earth are rounded off
            val a = v(cx + dx, cy); val d = v(cx, cy + dy)
            if (c == 1 && a == 0 && d == 0) c = 0 else if (c == 0 && a == 1 && d == 1 && v(cx + dx, cy + dy) == 1) c = 1
            val z = noise[y * w + x]
            var r: Int; var g: Int; var l: Int
            when {
                c == 1 -> {
                    val band = if ((cy + (sin(cx * 0.11f) * 3f).toInt()) % 19 < 3) -14 else 0
                    r = 176 + band + z / 11; g = 122 + band + z / 12; l = 76 + band + z / 14
                    if (v(cx, cy - 1) == 0) { r += 42; g += 36; l += 26 } else if (v(cx, cy + 1) == 0) { r -= 46; g -= 38; l -= 28 } else if (v(cx - 1, cy) == 0) { r += 18; g += 16; l += 10 } else if (v(cx + 1, cy) == 0) { r -= 24; g -= 20; l -= 14 }
                    if (z > 118) { r -= 34; g -= 30; l -= 24 }
                }
                c == 2 -> { r = 124 + z / 9; g = 126 + z / 9; l = 134 + z / 9; if (v(cx, cy - 1) != 2) { r += 52; g += 52; l += 50 } else if (v(cx, cy + 1) != 2) { r -= 46; g -= 46; l -= 44 } else if (v(cx - 1, cy) != 2) { r += 24; g += 24; l += 24 } else if (v(cx + 1, cy) != 2) { r -= 26; g -= 26; l -= 26 } }
                c >= 3 -> { val k = sands[c - 3]; val e = z / 6 + (if (v(cx, cy - 1) == 0) 22 else 0); r = k[0] + e; g = k[1] + e; l = k[2] + e }
                else -> {
                    // the back of the case, with the shadow of what stands in front of it
                    r = 70 + z / 22 - cy / 6; g = 44 + z / 24 - cy / 8; l = 30 + z / 26 - cy / 10
                    if (v(cx - 1, cy - 2) != 0) { r -= 26; g -= 18; l -= 12 } else if (v(cx - 2, cy - 3) != 0) { r -= 14; g -= 10; l -= 7 }
                }
            }
            val i = (y * w + x) * 4
            b.put(i, r.coerceIn(0, 255).toByte()); b.put(i + 1, g.coerceIn(0, 255).toByte()); b.put(i + 2, l.coerceIn(0, 255).toByte()); b.put(i + 3, -1)
        }
        tex.draw(pix, 0, 0)
    }

    private val art = Art()
    override fun dispose() { art.dispose(); tex.dispose(); pix.dispose() }
    /** Shapes that stand upright: turned round the y axis, one wide (radius) and one high. */
    private inner class Art {
        private val all = ArrayList<Mesh>()
        private fun Geo.keep(): Mesh = mesh().also { all.add(it) }
        fun dispose() { for (x in all) x.dispose() }
        private fun up(what: Geo.() -> Unit) = Geo().run { put(Matrix4().rotate(Vector3.X, -90f)); what(); home(); keep() }

        /** One unit is a cell; the upper left corner of the earth is at the origin. */
        val frame = Geo().run {
            val w = W.toFloat(); val h = H.toFloat(); val e = 2.6f
            paint(Pal.hex("#8a5630")).surface(0.5f, 0f, 1f)
            box(w / 2, e / 2, -1f, w + 2 * e + 1.2f, e, 6f, 0.5f, 0.6f, 3)
            for (x in floatArrayOf(-e / 2, w + e / 2)) box(x, -h / 2 - 0.6f, -1f, e, h + 1.2f, 5f, 0.4f, 0.6f, 3)
            // below only between the mouths
            var from = -e
            for (m in puzzle.mouth.toList() + listOf(W + 99)) { val to = minOf(m.toFloat(), w + e); if (to > from) box((from + to) / 2, -h - 0.9f, -1f, to - from, 1.9f, 5f, 0.3f, 0.5f, 2); from = m + SandGame.MOUTH.toFloat() }
            paint(Pal.hex("#e2b65c")).surface(0.85f, 0.7f); for (x in floatArrayOf(-e / 2, w + e / 2)) ball(1f, x, e / 2, 5f, 14)
            keep()
        }
        val layer = up { paint(Color.WHITE, 1f).surface(0.12f).lathe(floatArrayOf(1f, 0f, 1f, 1f, 0f, 1f), 28) }
        val ring = up { paint(Color.WHITE, 1f).surface(0.5f).lathe(floatArrayOf(0.97f, 0f, 1.03f, 0.5f, 0.97f, 1f), 32) }
        val collar = up { paint(Color.WHITE, 1f).surface(0.7f).lathe(floatArrayOf(1f, -0.2f, 1.12f, 0.2f, 1.5f, 0.95f, 1.42f, 1f, 1f, 0.3f), 30) }
        val foot = up { paint(Color.WHITE, 1f).surface(0.7f).lathe(floatArrayOf(0f, -0.4f, 1.02f, -0.4f, 1.06f, 0f, 1f, 0.6f, 0f, 0.6f), 30) }
        private val made = HashMap<Int, Mesh>()
        fun bottle(neck: Float): Mesh = made.getOrPut((neck * 100).toInt()) { up { paint(Color.WHITE, 1f).surface(1f).lathe(floatArrayOf(0.96f, 0.02f, 1f, 0.07f, 1f, 0.74f, 0.9f, 0.84f, neck, 0.95f, neck, 1f), 30) } }
    }

    companion object {
        private const val W = SandGame.W
        private const val H = SandGame.H
        private val COLORS = listOf("#ff4d5e", "#2fa8ff", "#ffc928", "#3fd07a")
    }
}
