package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.Vector3
import com.pugroups.charara.logic.DomesLand
import com.pugroups.charara.logic.DrumsLand
import com.pugroups.charara.logic.LanesLand
import com.pugroups.charara.logic.PetraLand
import com.pugroups.charara.logic.SpheresLand
import com.pugroups.charara.logic.TrainLand
import com.pugroups.charara.logic.VatsLand
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin

/** The dye vats of Fez. */
internal class VatsView(api: GameApi, private val l: VatsLand) : LandView(api, l) {
    override val W = l.w + 0.6f
    override val H = l.h + 0.6f
    override val tilt = 18f
    override val sky = "#9a6a48" to "#4a2c20"
    override val pace = 0.5f
    override val tip = "اختر صبغة لتنتشر من الحوض العلوي"
    override val done = "امتلأت كل الأحواض بلون واحد."
    override fun state() = "أحواض متصلة: ${l.pool(s).count { it }} من ${s.size}"
    override fun choices() = (0 until l.colors).toList()
    override fun choice(ui: Ui, v: Int, x: Float, y: Float, size: Float) { if (hinted(v)) ui.circle(x, y, size * 0.48f, Pal.WHITE, pulse()); ui.circle(x, y, size * 0.38f, mix(DYES[v], Pal.BLACK, 0.3f)); ui.circle(x, y - 2f, size * 0.33f, DYES[v]); ui.circle(x - size * 0.1f, y - size * 0.14f, size * 0.07f, Pal.WHITE, 0.6f) }
    override fun chosen(v: Int) { make(v) { api.sfx.lift() } }
    override fun tap(x: Float, y: Float) { val cx = (x - 0.3f).toInt(); val cy = (y - 0.3f).toInt(); if (cx in 0 until l.w && cy in 0 until l.h) chosen(s[cy * l.w + cx]) }
    override fun scene(g: Stage, dt: Float) {
        g.s.draw(clay, g.base, Pal.WHITE)
        val on = l.pool(s); val k = going()
        for (i in s.indices) { val x = i % l.w; val y = i / l.w; val far = (x + y).toFloat() / (l.w + l.h); val q = ((k * 1.6f - far) / 0.4f).coerceIn(0f, 1f)
            val col = if (prev[i] != s[i]) mix(DYES[s[i]], DYES[prev[i]], 1f - q) else DYES[s[i]]
            val up = if (prev[i] != s[i]) 0.12f * sin(q * 3.1416f) else if (on[i]) 0.015f * sin(t * 3f - x - y) else 0f
            g.s.draw(dye, g.at(x + 0.8f, y + 0.8f, up), col, glow = if (wonAt in 0f..t) 0.3f * maxOf(0f, sin((t - wonAt) * 7f - x - y)) else if (on[i]) 0.06f else 0f, shadow = false) }
        g.s.draw(here, g.at(0.8f, 0.8f, 0.2f + 0.05f * sin(t * 4f)), Pal.GOLD, glow = 0.3f)
        g.s.flush()
    }
    private val clay = Geo(9000).run { paint(c("#c9a27c")).surface(0.1f).box(W / 2, -H / 2, -0.5f, W, H, 0.2f, 0.1f, 0.05f, 2); for (i in 0 until l.w * l.h) { paint(c(if ((i % l.w + i / l.w) % 2 == 0) "#e6d2b4" else "#dcc4a2")).surface(0.15f); put(i % l.w + 0.8f, -(i / l.w) - 0.8f, 0f).nut(Geo.round(0f, 0f, 1f, 1f, 0.02f, 9), 0.4f, -0.35f, 0.45f, 0.05f, 2, 2f).home() }; keep() }
    private val dye = Geo().run { paint(Color.WHITE, 1f).surface(0.95f).lathe(floatArrayOf(0.44f, -0.2f, 0.43f, -0.02f, 0.3f, 0.005f, 0f, 0.01f), 26); paint(Color.WHITE, 0.55f).lathe(floatArrayOf(0.3f, 0.006f, 0.25f, 0.016f, 0.2f, 0.01f), 24); keep() }
    private val here = Geo().run { paint(Color.WHITE, 1f).surface(0.8f, 0.4f).star(0.17f, 0.07f); keep() }
    companion object { internal val DYES = listOf("#d9402e", "#f2b21e", "#2f7fd0", "#2f9e5a", "#8a4fb8", "#f4efe2").map { Pal.hex(it) } }
}

/** The blue and white domes of Sidi Bou Said. */
internal class DomesView(api: GameApi, private val l: DomesLand) : LandView(api, l) {
    override val W = l.w * 1.15f + 0.6f
    override val H = l.h * 1.15f + 0.9f
    override val tilt = 30f
    override val high = 0.9f
    override val sky = "#7cc4ea" to "#3a86b8"
    override val tip = "المس قبة لتنقلب هي وجاراتها"
    override val done = "صارت كل القباب زرقاء."
    override fun state() = "قباب بيضاء: " + s.count { it == 0 }
    private fun px(i: Int) = (i % l.w + 0.5f) * 1.15f + 0.3f
    private fun py(i: Int) = (i / l.w + 0.5f) * 1.15f + 0.6f
    override val pickZ = 0.5f
    override fun tap(x: Float, y: Float) { val i = s.indices.minByOrNull { hypot(px(it) - x, py(it) - y) }!!; if (hypot(px(i) - x, py(i) - y) < 0.65f) make(i) { api.sfx.swap() } }
    override fun scene(g: Stage, dt: Float) {
        g.s.draw(hill, g.base, Pal.WHITE)
        val k = going(0.4f)
        for (i in s.indices) { val turn = k < 1f && s[i] != prev[i]; val side = if (turn && k < 0.5f) prev[i] else s[i]; val q = if (turn) abs(1f - 2f * k) else 1f; val h = hinted(i)
            val wave = if (wonAt in 0f..t) 0.3f * maxOf(0f, sin((t - wonAt) * 7f - i % l.w - i / l.w)) else 0f
            g.s.draw(house, g.at(px(i), py(i)), Pal.WHITE)
            g.s.draw(dome, g.at(px(i), py(i), 0.5f).scale(0.25f + 0.75f * q, 0.25f + 0.75f * q, maxOf(0.05f, q)), if (side == 1) c("#1f6fd0") else c("#f6f2e8"), glow = if (h) pulse() else wave)
            g.s.draw(door, g.at(px(i), py(i)), if (side == 1) c("#1f6fd0") else c("#b8c4cc")) }
        g.s.flush()
    }
    private val hill = Geo().run { paint(c("#e9dcc0")).surface(0.1f).box(W / 2, -H / 2, -0.4f, W, H, 0.4f, 0.2f, 0.06f, 3); for (i in 0 until l.w * l.h) { paint(c("#f8f2e4")).box(px(i), -py(i), -0.01f, 1.08f, 1.08f, 0.04f, 0.06f, 0.01f, 1) }; paint(c("#2e9cc8")).surface(0.9f).flat(Geo.round(W / 2, -H / 2, W + 9f, H + 16f, 0f, 0), -0.5f); keep() }
    private val house = Geo().run { paint(c("#fbf8f0")).surface(0.15f).box(0f, 0f, 0f, 0.84f, 0.84f, 0.48f, 0.04f, 0.04f, 2).box(0f, 0f, 0.44f, 0.9f, 0.9f, 0.07f, 0.04f, 0.02f, 2); keep() }
    private val dome = Geo().run { paint(Color.WHITE, 1f).surface(0.75f).lathe(floatArrayOf(0.34f, 0f, 0.34f, 0.04f, 0.33f, 0.12f, 0.27f, 0.24f, 0.16f, 0.33f, 0f, 0.37f), 28); paint(c("#e9b83e")).surface(0.9f, 0.7f).lathe(floatArrayOf(0.03f, 0.35f, 0.02f, 0.5f, 0f, 0.52f), 10); keep() }
    private val door = Geo().run { paint(Color.WHITE, 1f).surface(0.5f).box(0f, -0.42f, 0f, 0.2f, 0.03f, 0.3f, 0f, 0.01f, 1); for (e in intArrayOf(-1, 1)) box(e * 0.27f, -0.42f, 0.16f, 0.13f, 0.03f, 0.15f, 0f, 0.01f, 1); keep() }
}

/** The covered lanes of Ghadames, lit by one lamp. */
internal class LanesView(api: GameApi, private val l: LanesLand) : LandView(api, l) {
    private val n = l.n
    override val W = n + 1.9f
    override val H = n + 0.9f
    override val tilt = 24f
    override val high = 0.5f
    override val sky = "#5a4030" to "#1a120e"
    override val pace = 0.18f
    override val tip = "حرّك الأزقة ليصل الضوء إلى الساحة"
    override val done = "وصل الضوء إلى الساحة."
    override fun state() = "أزقة مضاءة: " + l.light(s).count { it >= 0 }
    override fun tap(x: Float, y: Float) { val cx = (x - 0.95f).toInt(); val cy = (y - 0.45f).toInt(); if (x < 0.95f || y < 0.45f || cx >= n || cy >= n) return; make(cy * n + cx) { api.sfx.tick() } }
    override fun scene(g: Stage, dt: Float) {
        g.s.draw(frame, g.base, Pal.WHITE)
        val lit = l.light(s); val k = going(); val gap = s.indexOf(0); val was = prev.indexOf(0)
        for (i in s.indices) { if (s[i] == 0) continue
            val mv = if (i == was && k < 1f && was != gap) 1f - k else 0f; val x = i % n + 1.45f + (gap % n - i % n) * mv; val y = i / n + 0.95f + (gap / n - i / n) * mv; val at = lit.indexOf(i)
            g.s.draw(slab.getValue(s[i]), g.at(x, y), if (at >= 0) c("#f2d9a6") else c("#c9a878"), glow = if (hinted(i)) pulse() else if (at >= 0) 0.12f else -0.1f)
            if (at >= 0) for (d in 0..3) if (s[i] shr d and 1 == 1) { val (dx, dy) = VatsLand.AROUND[d]; for (q in 0..1) { val f = (t * 1.4f + q * 0.5f) % 1f; val into = at == 0 && d == 3; val r = if (into) 0.5f * (1f - f) else 0.5f * f; g.s.draw(spark, g.at(x + dx * r, y + dy * r, 0.14f), Pal.GOLD, glow = 0.7f, shadow = false) } } }
        g.s.draw(lamp, g.at(0.5f, l.gate + 0.95f), Pal.WHITE, glow = 0.1f); g.s.draw(flame, g.at(0.5f, l.gate + 0.95f, 0.34f), c("#ffd060"), glow = 0.7f + 0.1f * sin(t * 9f), shadow = false)
        val won = lit.lastOrNull() == -1
        g.s.draw(lamp, g.at(W - 0.5f, l.out + 0.95f), Pal.WHITE); g.s.draw(flame, g.at(W - 0.5f, l.out + 0.95f, 0.34f), if (won) c("#ffd060") else c("#4a4038"), glow = if (won) 0.8f else 0f, shadow = false)
        g.s.flush()
    }
    private val frame = Geo().run { paint(c("#2a1c14")).surface(0.1f).box(W / 2, -H / 2, -0.3f, n + 0.1f, n + 0.1f, 0.2f, 0f, 0f, 0); paint(c("#efe6d6")).surface(0.15f); for (e in 0..1) box(W / 2, if (e == 0) -0.25f else -H + 0.25f, -0.3f, W, 0.44f, 0.72f, 0.06f, 0.05f, 2)
        for (r in 0 until n) { if (r != l.gate) box(0.48f, -r - 0.95f, -0.3f, 0.94f, 1f, 0.72f, 0f, 0.04f, 1) else box(0.48f, -r - 0.95f, -0.3f, 0.94f, 1f, 0.3f, 0f, 0f, 0); if (r != l.out) box(W - 0.48f, -r - 0.95f, -0.3f, 0.94f, 1f, 0.72f, 0f, 0.04f, 1) else box(W - 0.48f, -r - 0.95f, -0.3f, 0.94f, 1f, 0.3f, 0f, 0f, 0) }; keep() }
    private val slab = (listOf(16, 5, 10, 3, 6, 12, 9)).associateWith { a -> Geo().run { paint(Color.WHITE, 0.7f).surface(0.1f).box(0f, 0f, -0.1f, 0.96f, 0.96f, 0.14f, 0.03f, 0.02f, 1)
        if (a == 16) { paint(Color.WHITE, 1f).box(0f, 0f, 0f, 0.94f, 0.94f, 0.42f, 0.04f, 0.05f, 2); for (e in 0..3) { val x = if (e % 2 == 0) -0.36f else 0.36f; val y = if (e < 2) -0.36f else 0.36f; paint(Pal.hex("#fbf6ea")).put(x, y, 0.4f).lathe(floatArrayOf(0.09f, 0f, 0f, 0.18f), 4).home() } }
        else for (y in -1..1) for (x in -1..1) { val open = (x == 0 && y == 0) || (x == 0 && y == 1 && a and 1 != 0) || (x == 1 && y == 0 && a and 2 != 0) || (x == 0 && y == -1 && a and 4 != 0) || (x == -1 && y == 0 && a and 8 != 0); if (open) continue
            paint(Color.WHITE, 1f).box(x * 0.325f, y * 0.325f, 0f, if (x == 0) 0.34f else 0.29f, if (y == 0) 0.34f else 0.29f, 0.4f, 0.02f, 0.03f, 1) }
        keep() } }
    private val spark = Geo().run { paint(Color.WHITE, 1f).surface(0.5f).ball(0.065f, seg = 10); keep() }
    private val lamp = Geo().run { paint(c("#8a5a2a")).surface(0.8f, 0.6f).lathe(floatArrayOf(0.2f, 0f, 0.14f, 0.05f, 0.05f, 0.1f, 0.05f, 0.24f, 0.17f, 0.3f, 0.17f, 0.34f, 0f, 0.34f), 18); keep() }
    private val flame = Geo().run { paint(Color.WHITE, 1f).surface(0.3f).lathe(floatArrayOf(0.02f, 0f, 0.1f, 0.08f, 0.06f, 0.2f, 0f, 0.32f), 14); keep() }
}

/** The long ore train through the dunes. */
internal class TrainView(api: GameApi, private val l: TrainLand) : LandView(api, l) {
    override val W = l.w + 0.5f
    override val H = l.h + 0.5f
    override val tilt = 28f
    override val high = 0.4f
    override val sky = "#f2c078" to "#b9743c"
    override val pace = 0.16f
    override val tip = "اجمع العربات بترتيب أرقامها ثم اخرج"
    override val done = "انطلق القطار بكل عرباته."
    override fun state() = if (s[0] < l.cars.size) "العربة التالية: ${s[0] + 1}" else "اذهب إلى البوابة"
    private var px = 0f; private var py = 0f; private var held = false
    override fun press(x: Float, y: Float) { px = x; py = y; held = true }
    override fun drag(x: Float, y: Float) { if (!held) return; val dx = x - px; val dy = y - py; if (maxOf(abs(dx), abs(dy)) > 0.75f) { make(if (abs(dx) > abs(dy)) (if (dx > 0f) 1 else 3) else if (dy > 0f) 2 else 0) { api.sfx.tick() }; px = x; py = y } }
    override fun tap(x: Float, y: Float) { val dx = x - 0.75f - s[1] % l.w; val dy = y - 0.75f - s[1] / l.w; if (hypot(x - px, y - py) < 0.3f && maxOf(abs(dx), abs(dy)) > 0.45f) make(if (abs(dx) > abs(dy)) (if (dx > 0f) 1 else 3) else if (dy > 0f) 2 else 0) { api.sfx.tick() } }
    private fun cx(c: Int) = c % l.w + 0.75f
    private fun cy(c: Int) = c / l.w + 0.75f
    override fun scene(g: Stage, dt: Float) {
        g.s.draw(sand, g.base, Pal.WHITE)
        g.s.draw(gate, g.at(cx(l.exit), cy(l.exit)), if (s[0] == l.cars.size) c("#39d07a") else c("#8a8078"), glow = if (s[0] == l.cars.size) 0.2f + 0.15f * sin(t * 5f) else 0f)
        for ((i, q) in l.cars.withIndex()) if (i >= s[0]) g.s.draw(car, g.at(cx(q), cy(q)), CARS[i % CARS.size], glow = if (i == s[0]) 0.1f + 0.1f * sin(t * 5f) else -0.08f)
        val k = going(); val len = s[0] + 1
        for (i in 1..len) { val b = s[i]; if (b < 0) continue; val a = if (prev[1] == s[1]) b else if (i == 1) prev[1] else prev.getOrElse(i) { b }.let { if (it < 0) b else it }; val x = lerp(cx(a), cx(b), k); val y = lerp(cy(a), cy(b), k)
            val front = if (i == 1) (if (a != b) b else if (len > 1 && s[2] >= 0) b + (b - s[2]) else b + 1) else s[i - 1]; val fx = (if (i == 1) cx(b) + (if (a != b) cx(b) - cx(a) else if (len > 1 && s[2] >= 0) cx(b) - cx(s[2]) else 1f) else cx(front)) - cx(b); val fy = (if (i == 1) cy(b) + (if (a != b) cy(b) - cy(a) else if (len > 1 && s[2] >= 0) cy(b) - cy(s[2]) else 0f) else cy(front)) - cy(b)
            val turn = Math.toDegrees(kotlin.math.atan2(-fy, fx).toDouble()).toFloat()
            g.s.draw(if (i == 1) engine else car, g.at(x, y, 0.01f * sin(t * 20f + i)).rotate(Vector3.Z, turn), if (i == 1) Pal.WHITE else CARS[(s[0] - (i - 1)) % CARS.size], glow = if (i == 1 && hint >= 0 && hinted(hint)) 0.2f else 0f) }
        if (hint in 0..3 && hinted(hint)) { val (dx, dy) = VatsLand.AROUND[hint]; val f = (t * 1.5f) % 1f; g.s.draw(point, g.at(cx(s[1]) + dx * (0.5f + f * 0.5f), cy(s[1]) + dy * (0.5f + f * 0.5f), 0.5f).rotate(Vector3.Z, -90f * hint), c("#39d07a"), glow = 0.5f, shadow = false) }
        g.s.flush()
        for ((i, q) in l.cars.withIndex()) if (i >= s[0]) g.label("${i + 1}", cx(q), cy(q), 0.42f, 0.4f)
    }
    private val sand = Geo().run { paint(c("#e6b878")).surface(0.05f).box(W / 2, -H / 2, -0.5f, W + 9f, H + 16f, 0.48f, 0f, 0f, 0)
        for (i in 0 until l.w * l.h) { val x = cx(i); val y = -cy(i); if (l.dune[i]) { paint(c("#d9a25c")).surface(0.05f); put(Matrix4().translate(x - 0.05f, y, -0.03f).scale(1f, 0.8f, 0.9f)).lathe(floatArrayOf(0.5f, 0f, 0.36f, 0.16f, 0.16f, 0.36f, 0f, 0.42f), 16); put(Matrix4().translate(x + 0.22f, y - 0.16f, -0.03f).scale(0.6f, 0.5f, 0.5f)).lathe(floatArrayOf(0.5f, 0f, 0.36f, 0.16f, 0.16f, 0.36f, 0f, 0.42f), 14).home(); continue }
            paint(c("#8a6238")).surface(0.2f, 0f, 1f); for (q in -1..1) { box(x + q * 0.28f, y, -0.02f, 0.07f, 0.5f, 0.02f, 0f, 0f, 0) }; paint(c("#8f8a86")).surface(0.8f, 0.7f); for (e in intArrayOf(-1, 1)) box(x, y + e * 0.15f, 0f, 0.96f, 0.035f, 0.025f, 0f, 0f, 0) }; keep() }
    private val engine = Geo().run { paint(c("#c9302a")).surface(0.6f).box(0f, 0f, 0.08f, 0.84f, 0.42f, 0.2f, 0.05f, 0.03f, 2); put(Matrix4().translate(0.02f, 0f, 0.34f).rotate(Vector3.Y, 90f)).paint(c("#2f3138")).surface(0.7f, 0.3f).lathe(floatArrayOf(0f, -0.12f, 0.15f, -0.12f, 0.15f, 0.36f, 0.11f, 0.4f, 0f, 0.4f), 18).home(); paint(c("#c9302a")).box(-0.25f, 0f, 0.26f, 0.3f, 0.42f, 0.3f, 0.03f, 0.03f, 2); paint(c("#f2c75a")).surface(0.9f, 0.6f).box(-0.25f, 0f, 0.55f, 0.36f, 0.48f, 0.04f, 0.02f, 0.01f, 1); put(0.26f, 0f, 0.44f).lathe(floatArrayOf(0.06f, 0f, 0.05f, 0.12f, 0.08f, 0.2f, 0f, 0.2f), 12).home(); wheels(); keep() }
    private val car = Geo().run { paint(c("#4a4640")).surface(0.4f).box(0f, 0f, 0.08f, 0.8f, 0.36f, 0.08f, 0.02f, 0.02f, 1); paint(Color.WHITE, 1f).surface(0.45f).ring(Geo.round(0f, 0f, 0.76f, 0.44f, 0.03f, 2), Geo.round(0f, 0f, 0.66f, 0.34f, 0.02f, 2), 0.14f, 0.34f); paint(c("#6b3a2c")).surface(0.1f).box(0f, 0f, 0.16f, 0.66f, 0.34f, 0.15f, 0.02f, 0.06f, 2); wheels(); keep() }
    private fun Geo.wheels() { paint(c("#26221f")).surface(0.5f, 0.3f); for (x in floatArrayOf(-0.25f, 0f, 0.25f)) for (e in intArrayOf(-1, 1)) put(Matrix4().translate(x, e * 0.19f, 0.09f).rotate(Vector3.X, 90f)).lathe(floatArrayOf(0.085f, -0.02f, 0.085f, 0.02f, 0f, 0.02f), 12).home() }
    private val gate = Geo().run { paint(Color.WHITE, 1f).surface(0.5f); for (e in intArrayOf(-1, 1)) box(e * 0.42f, 0f, 0f, 0.1f, 0.12f, 0.6f, 0f, 0.02f, 1); box(0f, 0f, 0.56f, 0.98f, 0.14f, 0.12f, 0.03f, 0.03f, 1); keep() }
    private val point = Geo().run { paint(Color.WHITE, 1f).surface(0.3f).arrow(0.5f, 0f); keep() }
    companion object { private val CARS = listOf("#2f86d9", "#e0a021", "#3fa35a", "#8a4fb8", "#d9603a", "#2fa8a0", "#c04a7a").map { Pal.hex(it) } }
}

/** The columns of Baalbek, drum on drum. */
internal class DrumsView(api: GameApi, private val l: DrumsLand) : LandView(api, l) {
    private val n = l.start.size
    override val W = 7.2f
    override val H = n * 0.62f + 5.2f
    override val tilt = -12f
    override val high = 0f
    override val sky = "#8cc4e6" to "#f0dfb8"
    override val pace = 0.45f
    override val tip = "لا توضع قطعة عريضة فوق أضيق منها"
    override val done = "قامت الأعمدة كما في الرسم."
    override fun state() = "قطع في مكانها: ${s.indices.count { s[it] == l.goal[it] }} من $n"
    private var from = -1
    override fun fresh() { from = -1 }
    private fun cx(p: Int) = 1.2f + p * 2.4f
    private val floor = H - 1.25f
    private fun rad(d: Int) = 0.42f + d * 0.68f / maxOf(1, n - 1)
    private fun height(st: IntArray, d: Int) = (d + 1 until n).count { st[it] == st[d] }
    override fun tap(x: Float, y: Float) { val p = ((x - 0f) / 2.4f).toInt().coerceIn(0, 2); if (from < 0) { if (l.top(s, p) >= 0) { from = p; api.sfx.lift() } else api.sfx.miss() } else if (from == p) { from = -1; api.sfx.tick() } else { make(from * 3 + p); from = -1 } }
    override fun scene(g: Stage, dt: Float) {
        g.s.draw(ground, g.base, Pal.WHITE)
        for (p in 0..2) g.s.draw(stand, g.at(cx(p), floor), Pal.WHITE, glow = if (hint >= 0 && hinted(hint) && (hint / 3 == p || hint % 3 == p)) pulse() else 0f)
        val k = going(); val up = if (from >= 0) l.top(s, from) else -1
        for (d in s.indices) { var x = cx(s[d]); var y = floor - height(s, d) * DH
            if (prev[d] != s[d] && k < 1f) { val a = cx(prev[d]); val b = floor - height(prev, d) * DH; val over0 = floor - n * DH - 0.7f; if (k < 0.3f) { x = a; y = lerp(b, over0, k / 0.3f) } else if (k < 0.7f) { x = lerp(a, x, (k - 0.3f) / 0.4f); y = over0 } else y = lerp(over0, y, (k - 0.7f) / 0.3f) }
            if (d == up) y -= 0.3f + 0.05f * sin(t * 5f)
            g.s.draw(drum[d], g.at(x, y), if (s[d] == l.goal[d]) c("#f6e2b4") else c("#dcc49a"), glow = if (wonAt in 0f..t) 0.3f * maxOf(0f, sin((t - wonAt) * 7f - d)) else 0f) }
        // the drawing above
        g.s.draw(sheet, g.at(W / 2, 1.05f, -0.6f), Pal.WHITE, shadow = false)
        for (d in l.goal.indices) g.s.draw(drum[d], g.at(W / 2 + (l.goal[d] - 1) * 0.95f, 1.62f - height(l.goal, d) * DH * 0.36f, -0.3f).scale(0.36f, 0.36f, 0.36f), c("#f6e2b4"), shadow = false)
        g.s.flush()
    }
    private val drum = (0 until n).map { d -> Geo().run { val r = rad(d); put(Matrix4().rotate(Vector3.X, -90f)).paint(Color.WHITE, 1f).surface(0.15f).lathe(floatArrayOf(r * 0.9f, 0f, r, 0.04f, r, DH - 0.06f, r * 0.94f, DH - 0.01f, 0f, DH - 0.01f), 40); home(); paint(Color.WHITE, 0.72f); for (i in 0..15) { val a = i * 22.5f; put(Matrix4().rotate(Vector3.Y, a)).box(0f, DH / 2, r - 0.015f, 0.05f, DH * 0.72f, 0.02f, 0f, 0f, 0).home() }; keep() } }
    private val stand = Geo().run { put(Matrix4().rotate(Vector3.X, -90f)).paint(c("#a89a84")).surface(0.1f).lathe(floatArrayOf(1.18f, -0.35f, 1.18f, -0.12f, 1.08f, 0f, 0f, 0f), 36).home(); keep() }
    private val sheet = Geo().run { paint(c("#8a5a32")).surface(0.3f, 0f, 1f).box(0f, 0f, -0.1f, 3.4f, 2f, 0.1f, 0.08f, 0.03f, 2); paint(c("#2f4a5e")).surface(0.1f).box(0f, 0f, 0f, 3.2f, 1.8f, 0.03f, 0.05f, 0.01f, 1); paint(c("#f0e6cc")); for (p in -1..1) box(p * 0.95f, -0.62f, 0.03f, 0.84f, 0.05f, 0.02f, 0f, 0f, 0); keep() }
    private val ground = Geo().run { paint(c("#c9b183")).surface(0.05f).box(W / 2, -floor - 5.35f, -5f, W + 9f, 10f, 8f, 0f, 0.05f, 1); paint(c("#dcc79c")); for (i in 0..5) { val x = -0.8f + i * 1.75f; put(Matrix4().translate(x, -floor - 0.35f, -4f).rotate(Vector3.X, -90f)).lathe(floatArrayOf(0.34f, 0f, 0.34f, 0.15f, 0.26f, 0.2f, 0.24f, 3.6f + (i * 7 % 3) * 0.3f, 0.36f, 3.8f + (i * 7 % 3) * 0.3f, 0f, 3.8f + (i * 7 % 3) * 0.3f), 16).home() }; box(3.6f, -floor + 3.5f, -4.4f, 3.6f, 0.4f, 0.8f, 0f, 0.03f, 1); keep() }
    companion object { private const val DH = 0.62f }
}

/** The sand that hides the front of Petra. */
internal class PetraView(api: GameApi, private val l: PetraLand) : LandView(api, l) {
    override val W = l.w + 0.5f
    override val H = l.h + 0.5f
    override val tilt = 14f
    override val sky = "#c9744e" to "#5a2c20"
    override val pace = 0.35f
    override val tip = "الرقم يدل على عدد الشقوق حول الخانة"
    override val done = "ظهرت واجهة البتراء سليمة."
    override fun state() = "خانات باقية: " + s.indices.count { s[it] == 0 && !l.crack[it] }
    private val flags = HashSet<Int>()
    override fun fresh() { flags.clear(); sel = 0 }
    override fun choices() = listOf(0, 1)
    override fun choice(ui: Ui, v: Int, x: Float, y: Float, size: Float) { ui.text(if (v == 0) "فرشاة" else "علامة", x, y, 24f, Pal.WHITE, Al.C, Fonts.BOLD) }
    override fun chosen(v: Int) { sel = v; api.sfx.tick() }
    override fun tap(x: Float, y: Float) { val cx = (x - 0.25f).toInt(); val cy = (y - 0.25f).toInt(); if (x < 0.25f || y < 0.25f || cx >= l.w || cy >= l.h) return; val i = cy * l.w + cx; if (s[i] == 1) return
        if (sel == 1) { if (!flags.remove(i)) flags.add(i); api.sfx.tick() } else if (i !in flags) { if (!make(i) { api.sfx.lift() } && l.crack[i]) { flags.add(i); api.toast("انتبه، هنا شق!", 1.6f) } } }
    override fun scene(g: Stage, dt: Float) {
        g.s.draw(face, g.base, Pal.WHITE)
        val k = going()
        for (i in s.indices) { val x = i % l.w + 0.75f; val y = i / l.w + 0.75f
            if (s[i] == 1) { if (prev[i] == 0 && k < 1f) { val far = if (last >= 0) hypot((last % l.w - i % l.w).toFloat(), (last / l.w - i / l.w).toFloat()) * 0.08f else 0f; val q = ((k * 1.5f - far)).coerceIn(0f, 1f); if (q < 1f) g.s.draw(sand[i % 3], g.at(x + q * 0.3f, y, q * 0.9f).scale(1f - q, 1f - q, 1f - q), SAND[(i % l.w + i / l.w) % 2], shadow = false) }; continue }
            val bad = badMove == i && t - badAt < 0.6f
            val show = wonAt in 0f..t
            if (show) { g.s.draw(crack, g.at(x, y, 0.03f), c("#4a1f18"), shadow = false); continue }
            g.s.draw(sand[i % 3], g.at(x + (if (bad) 0.05f * sin(t * 60f) else 0f), y), if (bad) c("#e2483a") else SAND[(i % l.w + i / l.w) % 2])
            if (i in flags) g.s.draw(flag, g.at(x, y, 0.3f), Pal.WHITE) }
        g.s.flush()
        for (i in s.indices) if (s[i] == 1 && l.count(i) > 0) g.label("${l.count(i)}", i % l.w + 0.75f, i / l.w + 0.75f, 0.06f, 0.5f, NUM[minOf(4, l.count(i)) - 1], Pal.hex("#fff0dc"))
    }
    /** The carved front: pillars, a round house in the middle and the gate. */
    private val face = Geo().run { val w = l.w.toFloat(); val h = l.h.toFloat(); paint(c("#a8503a")).surface(0.1f).box(W / 2, -H / 2, -0.4f, W, H, 0.3f, 0.1f, 0.05f, 2); paint(c("#e09a78")).box(W / 2, -H / 2, -0.1f, w, h, 0.06f, 0f, 0f, 0)
        paint(c("#d2805e")); for (i in 0 until l.w * l.h) if ((i % l.w + i / l.w) % 2 == 0) box(i % l.w + 0.75f, -(i / l.w) - 0.75f, -0.05f, 1f, 1f, 0.025f, 0f, 0f, 0)
        paint(c("#eab094")); val x0 = W / 2; for (e in floatArrayOf(-0.42f, -0.25f, 0.25f, 0.42f)) for (r in 0..1) box(x0 + e * w, -H * (0.3f + r * 0.44f), -0.03f, 0.16f, h * 0.34f, 0.07f, 0.02f, 0.03f, 1); box(x0, -H * 0.52f, -0.03f, w * 0.98f, 0.14f, 0.08f, 0f, 0.02f, 1); box(x0, -H * 0.1f, -0.03f, w * 0.5f, 0.12f, 0.08f, 0f, 0.02f, 1); paint(c("#8a3a2a")); box(x0, -H * 0.76f, -0.03f, w * 0.2f, h * 0.32f, 0.015f, 0.05f, 0f, 1); keep() }
    private val sand = (0..2).map { v -> Geo().run { paint(Color.WHITE, 1f).surface(0.05f).box(0f, 0f, -0.05f, 0.96f, 0.96f, 0.3f, 0.12f, 0.12f, 3); paint(Color.WHITE, 0.82f); for (q in 0..2) put(Matrix4().translate(((q * 31 + v * 17) % 7 - 3) * 0.09f, ((q * 23 + v * 29) % 7 - 3) * 0.1f, 0.25f).scale(1f, 0.5f, 0.35f)).ball(0.11f, seg = 10).home(); keep() } }
    private val crack = Geo().run { paint(Color.WHITE, 1f).surface(0.1f); val xs = floatArrayOf(-0.3f, -0.1f, 0.02f, 0.2f, 0.34f); val ys = floatArrayOf(0.28f, 0.1f, 0.12f, -0.12f, -0.3f); tube(xs, ys, FloatArray(5), 5, 0.03f, 6); keep() }
    private val flag = Geo().run { paint(c("#f4ead2")).surface(0.4f).lathe(floatArrayOf(0.03f, 0f, 0.02f, 0.45f, 0f, 0.45f), 8); paint(c("#d9302a")).box(0.14f, 0f, 0.24f, 0.26f, 0.03f, 0.18f, 0f, 0f, 0, true); keep() }
    init { sel = 0 }
    companion object { private val SAND = listOf(Pal.hex("#f0cf92"), Pal.hex("#e6c080")); private val NUM = listOf("#1f5fa8", "#1f7a3c", "#b02a1e", "#6a2a8a").map { Pal.hex(it) } }
}

/** The spheres of Kuwait and the one that is not like the others. */
internal class SpheresView(api: GameApi, private val l: SpheresLand) : LandView(api, l) {
    private val n = l.n
    override val W = 7.4f
    override val H = 8.6f
    override val tilt = -12f
    override val high = 0f
    override val sky = "#2a4a7a" to "#e0a070"
    override val pace = 0.5f
    override val tip = "المس كرة لتنقلها بين الطاولة والكفتين"
    override val done = "عرفت الكرة المختلفة."
    override fun state() = if (l.known) (if (l.heavy) "كرة واحدة أثقل من غيرها" else "كرة واحدة أخف من غيرها") else "كرة واحدة أثقل أو أخف"
    private val pan = IntArray(n)
    private var lean = 0f
    private var want = 0f
    private val bx = FloatArray(n) { home(it).first }
    private val by = FloatArray(n) { home(it).second }
    override fun fresh() { pan.fill(0); want = 0f; sel = -1 }
    override fun choices() = listOf(0, 1)
    override fun choice(ui: Ui, v: Int, x: Float, y: Float, size: Float) { ui.text(if (v == 0) "زِن" else "هذه هي", x, y, if (v == 0) 32f else 22f, Pal.WHITE, Al.C, Fonts.BOLD) }
    override fun chosen(v: Int) { if (v == 1) { sel = if (sel == 1) -1 else 1; api.sfx.tick(); if (sel == 1) api.toast("المس الكرة المختلفة.", 1.8f); return }
        sel = -1; if (pan.count { it == 1 } != pan.count { it == 2 } || pan.none { it == 1 }) { api.toast("ضع العدد نفسه في كل كفة.", 1.8f); api.sfx.miss(); return }; if (make(l.code(pan)) { api.sfx.chime() }) want = l.lean(pan).toFloat() }
    private fun home(i: Int): Pair<Float, Float> { val p = pan.getOrElse(i) { 0 }; if (p == 0) return (W / 2 + (i - (n - 1) / 2f) * minOf(0.84f, 6.8f / n)) to 7.35f
        val k = (0 until i).count { pan[it] == p }; val side = if (p == 1) -1 else 1; return (W / 2 + side * 2.1f + (k % 3 - 1) * 0.62f) to (5.05f - k / 3 * 0.55f) }
    override fun tap(x: Float, y: Float) { val i = (0 until n).minByOrNull { hypot(bx[it] - x, by[it] - y) }!!; if (hypot(bx[i] - x, by[i] - y) > 0.6f) return
        if (sel == 1) { sel = -1; if (make(i) && !game.won) api.toast("ليست هذه.", 1.6f); return }
        pan[i] = (pan[i] + 1) % 3; if (pan[i] == 1 && pan.count { it == 1 } > 6) pan[i] = 2; if (pan[i] == 2 && pan.count { it == 2 } > 6) pan[i] = 0; want = 0f; api.sfx.tick() }
    override fun hint(): Boolean { val r = super.hint(); return r }
    override fun scene(g: Stage, dt: Float) {
        g.s.draw(table, g.base, Pal.WHITE); lean += (want * 9f - lean) * minOf(1f, dt * 4f)
        val px = W / 2; val py = 2.5f; g.s.draw(post, g.at(px, 5.9f), Pal.WHITE); g.s.draw(beam, g.at(px, py).rotate(Vector3.Z, -lean), Pal.WHITE)
        val a = Math.toRadians(lean.toDouble()); val dx = (kotlin.math.cos(a) * 2.1).toFloat(); val dy = (sin(a) * 2.1).toFloat()
        for (e in intArrayOf(-1, 1)) g.s.draw(panM, g.at(px + e * dx, py + e * dy), Pal.WHITE)
        for (i in 0 until n) { val (hx, hy) = home(i); val e = minOf(1f, dt * 12f); bx[i] += (hx - bx[i]) * e; val dip = if (pan[i] == 1) -dy else if (pan[i] == 2) dy else 0f; by[i] += (hy + dip - by[i]) * e
            val found = wonAt in 0f..t && i == l.odd; g.s.draw(ball, g.at(bx[i], by[i], 0.1f).scale(if (found) 1.25f else 1f, if (found) 1.25f else 1f, 1f), if (found) Pal.GOLD else if (i % 2 == 0) c("#2fa8c0") else c("#3f8fe0"), glow = if (hinted(i)) pulse() else if (found) 0.3f else if (sel == 1) 0.1f + 0.1f * sin(t * 6f) else 0f) }
        g.s.flush()
        for (i in 0 until n) g.label("${i + 1}", bx[i], by[i], 0.45f, 0.34f)
        // what the scales have told so far
        val log = (n + 1 until s.size).map { s[it] }.filter { it >= 100 }; for ((q, m) in log.withIndex()) { val p = l.pans(m); fun side(v: Int) = p.indices.filter { p[it] == v }.joinToString(" ") { "${it + 1}" }
            val r = l.lean(p); val o = g.on(W / 2, 0.45f + q * 0.42f)
            ui(g, "${side(1)}   ${if (r < 0) "أثقل من" else if (r > 0) "أخف من" else "يساوي"}   ${side(2)}", o.x, o.y) }
    }
    private fun ui(g: Stage, text: String, x: Float, y: Float) { g.ui.rrect(x - 250f, y - 19f, 500f, 38f, 12f, Pal.hex("#101a2c"), 0.6f); val parts = text.split("   "); g.ui.text(parts[1], x, y, 24f, Pal.GOLD, Al.C, Fonts.BOLD); g.ui.text(parts[0], x - 155f, y, 24f, Pal.WHITE, Al.C, Fonts.BOLD); g.ui.text(parts[2], x + 155f, y, 24f, Pal.WHITE, Al.C, Fonts.BOLD) }
    private val table = Geo().run { paint(c("#8a5a32")).surface(0.4f, 0f, 1f).box(W / 2, -5.98f, -2.4f, W + 0.2f, 0.16f, 3.6f, 0f, 0.05f, 2).box(W / 2, -7.8f, -1.2f, W + 0.2f, 0.16f, 2.2f, 0f, 0.05f, 2); paint(c("#d9b98a")).surface(0.05f).box(W / 2, -13.2f, -6f, W + 9f, 10f, 8f, 0f, 0f, 0)
        // the towers stand far off on the shore
        for ((x, h, r) in listOf(Triple(1.2f, 4.6f, 0.5f), Triple(2.6f, 3.6f, 0.36f), Triple(6.3f, 2.8f, 0f))) { paint(c("#e8e2d6")).surface(0.3f).put(Matrix4().translate(x, -8f, -5.5f).rotate(Vector3.X, -90f)).lathe(floatArrayOf(0.3f, 0f, 0.05f, h + 2.6f, 0f, h + 2.8f), 16).home(); if (r > 0f) { paint(c("#2fa8c0")).surface(0.9f).ball(r, x, -8f + h, -5.5f, 20); if (r > 0.4f) ball(0.26f, x, -8f + h + 1.5f, -5.5f, 16) } }; keep() }
    private val post = Geo().run { paint(c("#e2b65c")).surface(0.85f, 0.7f).put(Matrix4().rotate(Vector3.X, -90f)).lathe(floatArrayOf(0.7f, 0f, 0.66f, 0.1f, 0.2f, 0.25f, 0.09f, 0.5f, 0.08f, 3.3f, 0.16f, 3.42f, 0f, 3.56f), 24).home(); keep() }
    private val beam = Geo().run { paint(c("#e2b65c")).surface(0.85f, 0.7f).box(0f, 0f, -0.06f, 4.3f, 0.12f, 0.12f, 0.03f, 0.03f, 2, true); for (e in intArrayOf(-1, 0, 1)) ball(0.11f, e * 2.1f, 0f, 0f, 14); keep() }
    private val panM = Geo().run { paint(c("#b98a3a")).surface(0.8f, 0.6f); for (e in intArrayOf(-1, 1)) put(Matrix4().translate(e * 0.5f, -1.4f, 0f).rotate(Vector3.Z, e * 20f)).box(0f, 0f, -0.015f, 0.03f, 2.95f, 0.03f, 0f, 0f, 0).home(); paint(c("#e2b65c")).put(Matrix4().translate(0f, -2.95f, 0f).rotate(Vector3.X, -90f)).lathe(floatArrayOf(0f, -0.1f, 0.6f, -0.06f, 1.02f, 0.08f, 1.06f, 0.14f, 1f, 0.14f, 0.6f, 0.02f, 0f, 0f), 30).home(); keep() }
    private val ball = Geo().run { paint(Color.WHITE, 1f).surface(0.95f, 0.1f).ball(0.29f, seg = 24); paint(c("#dff2f8")).surface(0.9f).put(Matrix4().rotate(Vector3.X, -70f)).lathe(floatArrayOf(0.285f, -0.03f, 0.296f, 0f, 0.285f, 0.03f), 28).home(); keep() }
}
