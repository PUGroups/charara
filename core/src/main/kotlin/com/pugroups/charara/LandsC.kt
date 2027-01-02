package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Mesh
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.Vector3
import com.pugroups.charara.logic.FalajLand
import com.pugroups.charara.logic.FerryLand
import com.pugroups.charara.logic.IncenseLand
import com.pugroups.charara.logic.Land
import com.pugroups.charara.logic.MillLand
import com.pugroups.charara.logic.MosaicLand
import com.pugroups.charara.logic.OasisLand
import com.pugroups.charara.logic.PearlsLand
import com.pugroups.charara.logic.PerfumeLand
import com.pugroups.charara.logic.SaltLand
import com.pugroups.charara.logic.TerracesLand
import com.pugroups.charara.logic.TrucksLand
import com.pugroups.charara.logic.VatsLand
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** A game that is played with strokes up, right, down and left. */
internal abstract class SwipeView(api: GameApi, land: Land) : LandView(api, land) {
    private var px = 0f; private var py = 0f; private var held = false
    /** How long a stroke has to be, and whether one touch may hold several. */
    open val reach = 0.7f
    open val many = true
    override fun press(x: Float, y: Float) { px = x; py = y; held = true }
    override fun drag(x: Float, y: Float) { if (!held) return; val dx = x - px; val dy = y - py; if (maxOf(abs(dx), abs(dy)) < reach) return; held = many; px = x; py = y; go(if (abs(dx) > abs(dy)) (if (dx > 0f) 1 else 3) else if (dy > 0f) 2 else 0) }
    open fun go(d: Int) { make(d) { api.sfx.tick() } }
    protected fun Stage.arrow(mesh: Mesh, x: Float, y: Float, z: Float) { if (hint !in 0..3 || !hinted(hint)) return; val (dx, dy) = VatsLand.AROUND[hint]; val f = (t * 1.5f) % 1f; s.draw(mesh, at(x + dx * (0.45f + f * 0.5f), y + dy * (0.45f + f * 0.5f), z).rotate(Vector3.Z, -90f * hint), c("#39d07a"), alpha = sin(f * 3.1416f), glow = 0.6f, shadow = false) }
    protected fun pointer(): Mesh = Geo().run { paint(Color.WHITE, 1f).surface(0.3f).arrow(0.55f, 0f); keep() }
}

/** The pearl banks of Bahrain. */
internal class PearlsView(api: GameApi, private val l: PearlsLand) : SwipeView(api, l) {
    override val W = l.w + 0.6f
    override val H = l.h + 1f
    override val tilt = -8f
    override val high = 0f
    override val sky = "#2fa3c8" to "#062a44"
    override val pace = 0.18f
    override val tip = "اسحب لتحريك السلة، وعد قبل نفاد الهواء"
    override val done = "صعدت السلة بكل اللآلئ."
    override fun state() = "اللآلئ: ${Integer.bitCount(s[2])} من ${l.pearls.size}"
    private fun cx(c: Int) = c % l.w + 0.8f
    private fun cy(c: Int) = c / l.w + 1f
    override fun go(d: Int) { val q = l.step(s, d); if (q == null) { val (dx, dy) = VatsLand.AROUND[d]; val x = s[0] % l.w + dx; val y = s[0] / l.w + dy; if (x in 0 until l.w && y in 0 until l.h && !l.rock[y * l.w + x]) api.toast("الهواء لا يكفي للعودة من هناك.", 1.8f) }; val had = s[2]; if (make(d) { api.sfx.tick() } && s[2] != had) api.sfx.chime() }
    override fun scene(g: Stage, dt: Float) {
        g.s.draw(sea, g.base, Pal.WHITE, shadow = false)
        for (i in 0..1) g.s.draw(wave, g.at(0.3f * sin(t * 0.9f + i * 2f), 1.02f + i * 0.1f + 0.04f * sin(t * 1.6f + i), -0.5f + i * 0.9f), c(if (i == 0) "#9fe4f2" else "#56c0da"), alpha = 0.55f, glow = 0.1f, shadow = false)
        for (i in l.rock.indices) if (l.rock[i]) g.s.draw(rock[i % 3], g.at(cx(i), cy(i)), Pal.WHITE)
        for ((i, p) in l.pearls.withIndex()) { val got = s[2] shr i and 1 == 1; g.s.draw(shell, g.at(cx(p), cy(p) + 0.12f), if (got) c("#8a7a88") else c("#e8a8b8")); if (!got) g.s.draw(pearl, g.at(cx(p), cy(p) + 0.03f + 0.03f * sin(t * 2f + i), 0.2f), Pal.WHITE, glow = 0.25f + 0.15f * sin(t * 3f + i), shadow = false) }
        val k = going(); val x = lerp(cx(prev[0]), cx(s[0]), k); val y = lerp(cy(prev[0]), cy(s[0]), k)
        g.s.draw(boat, g.at(x, 0.78f + 0.03f * sin(t * 1.6f), 0.1f), Pal.WHITE)
        if (y > 1.05f) g.s.draw(line, g.at(x, 0.75f).scale(1f, y - 0.9f, 1f), Pal.WHITE, shadow = false)
        g.s.draw(basket, g.at(x, y, 0.15f), Pal.WHITE, glow = 0.05f)
        for (i in 0 until Integer.bitCount(s[2])) g.s.draw(pearl, g.at(x + (i % 3 - 1) * 0.13f, y - 0.05f - i / 3 * 0.1f, 0.2f).scale(0.6f, 0.6f, 0.6f), Pal.WHITE, glow = 0.15f, shadow = false)
        for (i in 0..5) { val f = (t * 0.5f + i / 6f) % 1f; if (y > 1.1f) g.s.draw(bubble, g.at(x + 0.2f + 0.1f * sin(f * 9f + i), lerp(y - 0.2f, 1f, f), 0.3f), c("#dff6ff"), alpha = 0.7f, shadow = false) }
        g.arrow(arrow, x, y, 0.6f)
        g.s.flush()
        // the air that is left
        val o = g.on(0.3f, 0.35f); val e = g.on(W - 0.3f, 0.35f); val w = (e.x - o.x) / l.air; for (i in 0 until l.air) g.ui.rrect(o.x + i * w + 1.5f, o.y - 10f, w - 3f, 20f, 6f, if (i < s[1]) (if (s[1] <= 4) c("#ff6a4a") else c("#e8fbff")) else c("#0c3c58"), 0.95f)
    }
    private val sea = Geo().run { paint(c("#0e5f86")).surface(0.1f); for (i in 0..9) { paint(mix(c("#2f9cc0"), c("#0a3350"), i / 9f)).box(W / 2, -1f - (i + 0.5f) * l.h / 9f, -1.6f, W + 8f, l.h / 9f + 0.02f, 0.05f, 0f, 0f, 0) }; paint(c("#d9bc84")).surface(0.05f).box(W / 2, -H - 0.35f, -1.5f, W + 8f, 0.9f, 2.4f, 0f, 0.1f, 2); for (i in 0..7) { paint(c(if (i % 2 == 0) "#e0605a" else "#5ab88a")).surface(0.3f); val x = -0.5f + i * (W + 1f) / 7f; for (q in -1..1) put(Matrix4().translate(x + q * 0.1f, -H + 0.1f, -0.9f).rotate(Vector3.Z, -q * 22f)).box(0f, 0.2f, 0f, 0.07f, 0.45f, 0.07f, 0.03f, 0.02f, 1).home() }; keep() }
    private val wave = Geo().run { paint(Color.WHITE, 1f).surface(0.95f).box(W / 2, 0f, 0f, W + 9f, 0.09f, 0.1f, 0f, 0.02f, 1); keep() }
    private val rock = (0..2).map { v -> Geo().run { fun r(q: Float) = FloatArray(16) { i -> val a = i / 2 * 0.7854f; val d = q * (0.92f + 0.12f * sin(i / 2 * 2.1f + v * 3f)); if (i % 2 == 0) cos(a) * d else sin(a) * d }
        paint(c("#4a6a72")).surface(0.1f).slab(r(0.52f), -0.9f, 1f, 0.16f, 2, 0.99f); paint(c("#63868a")).slab(r(0.36f), 0.05f, 0.14f, 0.07f, 1, 0.99f); paint(c("#4f9a6a")); for (i in 0..3) put(Matrix4().translate(-0.25f + i * 0.17f, 0.42f, 0f).rotate(Vector3.Z, (i * 23 % 17 - 8f))).box(0f, 0.08f, 0f, 0.05f, 0.25f, 0.05f, 0.02f, 0.01f, 1).home(); keep() } }
    private val shell = Geo().run { paint(Color.WHITE, 1f).surface(0.6f).put(Matrix4().scale(1f, 0.5f, 0.8f)).ball(0.33f, 0f, -0.1f, 0f, 18); home(); paint(Color.WHITE, 0.75f).put(Matrix4().translate(0f, 0.12f, -0.16f).rotate(Vector3.X, -25f).scale(1f, 1f, 0.35f)).ball(0.33f, seg = 18).home(); keep() }
    private val pearl = Geo().run { paint(c("#fff6ee")).surface(0.98f, 0.1f).ball(0.13f, seg = 16); keep() }
    private val bubble = Geo().run { paint(Color.WHITE, 1f).surface(0.95f).ball(0.04f, seg = 8); keep() }
    private val boat = Geo().run { paint(c("#8a5230")).surface(0.4f, 0f, 1f).put(0f, 0f, -0.2f).slab(floatArrayOf(-0.72f, 0.22f, -0.42f, -0.12f, 0.42f, -0.12f, 0.78f, 0.24f), 0f, 0.4f, 0.04f, 1).home(); paint(c("#e2b65c")).box(0.02f, 0.2f, -0.21f, 1.3f, 0.05f, 0.42f, 0f, 0.01f, 1); paint(c("#6b4020")).box(0.05f, 0.5f, -0.02f, 0.05f, 0.75f, 0.05f, 0f, 0f, 0); paint(c("#fbf2dc")).surface(0.2f).put(0f, 0f, 0.03f).slab(floatArrayOf(0.08f, 0.28f, 0.58f, 0.3f, 0.08f, 0.9f), 0f, 0.02f, 0f, 0).home(); keep() }
    private val line = Geo().run { paint(c("#f0e0b8")).surface(0.2f).box(0f, -0.5f, -0.015f, 0.035f, 1f, 0.03f, 0f, 0f, 0); keep() }
    private val basket = Geo().run { put(Matrix4().translate(0f, -0.25f, 0f).rotate(Vector3.X, -90f)).paint(c("#d9a04a")).surface(0.2f, 0f, 0.6f).lathe(floatArrayOf(0f, 0f, 0.2f, 0f, 0.29f, 0.26f, 0.31f, 0.3f, 0.25f, 0.28f, 0f, 0.14f), 20); paint(c("#a8702a")); for (i in 0..2) lathe(floatArrayOf(0.215f + i * 0.03f, 0.05f + i * 0.085f, 0.24f + i * 0.03f, 0.07f + i * 0.085f, 0.225f + i * 0.03f, 0.1f + i * 0.085f), 20); home(); for (e in intArrayOf(-1, 1)) put(Matrix4().translate(e * 0.14f, 0.18f, 0f).rotate(Vector3.Z, e * 38f)).box(0f, 0f, -0.015f, 0.03f, 0.4f, 0.03f, 0f, 0f, 0).home(); keep() }
    private val arrow = pointer()
}

/** The water of a mountain falaj, shared out by tipping gates. */
internal class FalajView(api: GameApi, private val l: FalajLand) : LandView(api, l) {
    private val bins = l.tops + l.rows
    override val W = bins * 1.15f + 0.5f
    override val H = l.rows * 1.25f + 3.6f
    override val tilt = -6f
    override val high = 0f
    override val sky = "#e8c48c" to "#9a6a48"
    override val pace = 1.1f
    override val tip = "المس منبعًا، وكل بوابة تنقلب بعد الماء"
    override val done = "أخذ كل حوض نصيبه."
    override fun state() = "ماء باق: " + (l.share.sum() - (0 until bins).sumOf { s[l.gates + it] })
    private fun gx(r: Int, x: Int) = W / 2 + (x - (l.tops + r - 1) / 2f) * 1.15f
    private fun gy(r: Int) = 1.75f + r * 1.25f
    private val floor = gy(l.rows) + 1.05f
    override fun tap(x: Float, y: Float) { if (t - movedAt < 0.5f) return; val m = (0 until l.tops).minByOrNull { abs(gx(0, it) - x) }!!; if (y < gy(0) + 0.5f) { if (l.step(s, m) == null) api.toast("حوضه ممتلئ، اختر منبعًا آخر.", 1.6f); make(m) { api.sfx.lift() } } }
    override fun scene(g: Stage, dt: Float) {
        g.s.draw(wall, g.base, Pal.WHITE)
        val run = last >= 0 && t - movedAt < pace; val (path, bin) = if (run) l.course(prev, last) else (emptyList<Int>() to -1); val k = if (run) (t - movedAt) / pace * (l.rows + 1.2f) else 99f
        for (m in 0 until l.tops) g.s.draw(spring, g.at(gx(0, m), 0.75f), Pal.WHITE, glow = if (hinted(m)) pulse() else 0f)
        for (r in 0 until l.rows) for (x in 0 until l.tops + r) { val q = l.gate(r, x); val a = if (run && q in path) { val f = ((k - path.indexOf(q) - 1f) * 3f).coerceIn(0f, 1f); lerp(prev[q].toFloat(), s[q].toFloat(), f) } else s[q].toFloat()
            g.s.draw(peg, g.at(gx(r, x), gy(r)), Pal.WHITE); g.s.draw(gateM, g.at(gx(r, x), gy(r), 0.1f).rotate(Vector3.Z, lerp(34f, -34f, a)), if (a < 0.5f) c("#2f9e8a") else c("#d9803a")) }
        for (b in 0 until bins) { val need = l.share[b]; val x = gx(l.rows, b); var have = s[l.gates + b]; if (run && b == bin && k < l.rows + 1f) have--; g.s.draw(basin, g.at(x, floor), Pal.WHITE)
            if (have > 0) g.s.draw(water, g.at(x, floor).scale(1f, 0.85f * have / maxOf(1, need), 1f), if (have == need) c("#39d0b0") else c("#39a9dc"), glow = if (have == need) 0.15f else 0.05f, shadow = false) }
        if (run) { val i = k.toInt(); val f = k - i; 
            fun p(q: Int): Pair<Float, Float> { if (q <= 0) return gx(0, last) to 0.8f; if (q > l.rows) return gx(l.rows, bin) to floor - 0.3f; var x = last; for (z in 0 until q - 1) { x += prev[path[z]] }; return gx(q - 1, x) to gy(q - 1) - 0.2f }
            val a = p(i); val b = p(i + 1); if (i <= l.rows) for (z in 0..3) { val w = (f - z * 0.07f).coerceAtLeast(0f); g.s.draw(dropM, g.at(lerp(a.first, b.first, w), lerp(a.second, b.second, w * w), 0.3f).scale(1f - z * 0.18f, 1f - z * 0.18f, 1f - z * 0.18f), c("#5cc8f0"), glow = 0.2f, shadow = false) } }
        g.s.flush()
        for (b in 0 until bins) { val x = gx(l.rows, b); g.label("${s[l.gates + b]} / ${l.share[b]}", x, floor + 0.35f, 0.5f, 0.34f) }
    }
    private val wall = Geo().run { paint(c("#c9a070")).surface(0.05f).box(W / 2, -H / 2, -0.7f, W + 9f, H + 16f, 0.3f, 0f, 0f, 0); paint(c("#b98d5e")); for (i in 0..40) box((i * 37 % 97) / 97f * (W + 4f) - 2f, -(i * 53 % 89) / 89f * (H + 6f) + 3f, -0.41f, 0.6f + i % 3 * 0.3f, 0.3f, 0.05f, 0.08f, 0.03f, 1); paint(c("#8a6238")).surface(0.3f, 0f, 1f).box(W / 2, -floor - 0.62f, -0.5f, W + 1f, 0.16f, 1.1f, 0.03f, 0.03f, 1); keep() }
    private val spring = Geo().run { paint(c("#8f8478")).surface(0.1f).box(0f, 0f, -0.45f, 0.9f, 0.6f, 0.7f, 0.1f, 0.08f, 2); paint(c("#39a9dc")).surface(0.95f).box(0f, -0.05f, 0.24f, 0.5f, 0.34f, 0.04f, 0.08f, 0.02f, 1); paint(c("#6b6058")).surface(0.2f).box(0f, -0.3f, 0f, 0.36f, 0.14f, 0.45f, 0.03f, 0.03f, 1); keep() }
    private val peg = Geo().run { paint(c("#6b4a2c")).surface(0.5f, 0.3f).lathe(floatArrayOf(0.12f, -0.4f, 0.12f, 0.24f, 0.08f, 0.28f, 0f, 0.28f), 16); keep() }
    private val gateM = Geo().run { paint(Color.WHITE, 1f).surface(0.4f, 0f, 0.5f).box(0f, 0.16f, -0.3f, 0.13f, 0.62f, 0.36f, 0.04f, 0.03f, 2); box(0f, 0f, -0.3f, 0.7f, 0.12f, 0.36f, 0.04f, 0.03f, 2); keep() }
    private val basin = Geo().run { paint(c("#b9704a")).surface(0.2f); for (e in intArrayOf(-1, 1)) box(e * 0.47f, -0.1f, -0.4f, 0.1f, 1.1f, 0.9f, 0.02f, 0.03f, 1); box(0f, -0.6f, -0.4f, 1.02f, 0.12f, 0.9f, 0.02f, 0.03f, 1); box(0f, -0.1f, -0.42f, 0.96f, 1.1f, 0.06f, 0f, 0f, 0); keep() }
    private val water = Geo().run { paint(Color.WHITE, 1f).surface(0.95f).box(0f, 0f, -0.34f, 0.84f, 1.1f, 0.72f, 0f, 0f, 0); keep() }
    private val dropM = Geo().run { paint(Color.WHITE, 1f).surface(0.95f).ball(0.15f, seg = 14); keep() }
}

/** The incense scales of Somalia. */
internal class IncenseView(api: GameApi, private val l: IncenseLand) : LandView(api, l) {
    private val n = l.weights.size
    override val W = 7.4f
    override val H = 8.4f
    override val tilt = -12f
    override val high = 0f
    override val sky = "#5a3a5a" to "#d08a5a"
    override val pace = 0.45f
    override val tip = "المس وزنًا لتنقله بين الطاولة والكفتين"
    override val done = "توازن الميزان تمامًا."
    override fun state() = l.lean(s).let { if (it == 0) "الكفتان متوازنتان" else if (it > 0) "كفة البخور أثقل" else "الكفة الأخرى أثقل" }
    private var lean = 0f
    private val bx = FloatArray(n); private val by = FloatArray(n)
    private fun r(i: Int) = 0.27f + 0.016f * l.weights[i].coerceAtMost(20)
    private fun home(i: Int, dy: Float): Pair<Float, Float> { val p = s[i]; if (p == 0) return (W / 2 + (i - (n - 1) / 2f) * minOf(1.15f, 6.9f / n)) to 7.3f; val k = (0 until i).count { s[it] == p }; val side = if (p == 1) -1 else 1; val first = if (p == 1) 2 else 0; val q = k + first; return (W / 2 + side * 2.1f + (q % 3 - 1) * 0.66f) to (5.02f - q / 3 * 0.66f + side * dy) }
    init { for (i in 0 until n) { val (x, y) = home(i, 0f); bx[i] = x; by[i] = y } }
    override fun tap(x: Float, y: Float) { val i = (0 until n).minByOrNull { hypot(bx[it] - x, by[it] - 0.15f - y) }!!; if (hypot(bx[i] - x, by[i] - 0.15f - y) < 0.7f) make(i * 3 + (if (s[i] == 0) 2 else if (s[i] == 2) 1 else 0)) { api.sfx.tick() } }
    override fun scene(g: Stage, dt: Float) {
        g.s.draw(table, g.base, Pal.WHITE); val want = (-l.lean(s) * 1.6f).coerceIn(-11f, 11f); lean += (want - lean) * minOf(1f, dt * 4f)
        val px = W / 2; val py = 2.3f; g.s.draw(post, g.at(px, 5.9f), Pal.WHITE); g.s.draw(beam, g.at(px, py).rotate(Vector3.Z, -lean), Pal.WHITE)
        val a = Math.toRadians(lean.toDouble()); val dx = (cos(a) * 2.1).toFloat(); val dy = (sin(a) * 2.1).toFloat()
        for (e in intArrayOf(-1, 1)) g.s.draw(panM, g.at(px + e * dx, py + e * dy), Pal.WHITE)
        g.s.draw(sack, g.at(px - dx - 0.35f, 5.25f - dy), Pal.WHITE)
        for (i in 0..3) { val f = (t * 0.25f + i / 4f) % 1f; g.s.draw(smoke, g.at(px - dx - 0.35f + 0.15f * sin(f * 7f + i), 4.1f - dy - f * 1.8f, -0.2f).scale(0.5f + f, 0.5f + f, 0.5f), c("#e8dcd0"), alpha = 0.3f * (1f - f), shadow = false) }
        for (i in 0 until n) { val (hx, hy) = home(i, dy); val e = minOf(1f, dt * 11f); bx[i] += (hx - bx[i]) * e; by[i] += (hy - by[i]) * e; val q = r(i) / 0.4f; g.s.draw(weight, g.at(bx[i], by[i] + 0.28f, 0.15f).scale(q, q, q), c("#e0a83a"), glow = if (hint >= 0 && hint / 3 == i && hinted(hint)) pulse() else if (wonAt in 0f..t) 0.2f else 0f) }
        g.s.flush()
        for (i in 0 until n) g.label("${l.weights[i]}", bx[i], by[i] + 0.02f, 0.6f, 0.34f, c("#3a2208"), null)
    }
    private val table = Geo().run { paint(c("#6b3f20")).surface(0.4f, 0f, 1f).box(W / 2, -5.98f, -2.4f, W + 0.2f, 0.16f, 3.6f, 0f, 0.05f, 2).box(W / 2, -7.72f, -1.2f, W + 0.2f, 0.16f, 2.2f, 0f, 0.05f, 2); paint(c("#b9855a")).surface(0.05f).box(W / 2, -13f, -6f, W + 9f, 10f, 8f, 0f, 0f, 0)
        for (i in 0..3) { val x = -0.2f + i * 2.5f; paint(c("#4a3020")).surface(0.1f).put(Matrix4().translate(x, -8f, -4.5f).rotate(Vector3.X, -90f)).lathe(floatArrayOf(0.16f, 0f, 0.08f, 2f, 0f, 2.1f), 8).home(); paint(c("#6a8a4a")).ball(0.75f, x - 0.35f, -5.7f, -4.5f, 12).ball(0.6f, x + 0.5f, -5.5f, -4.6f, 12) }; keep() }
    private val post = Geo().run { paint(c("#c98a3a")).surface(0.85f, 0.7f).put(Matrix4().rotate(Vector3.X, -90f)).lathe(floatArrayOf(0.7f, 0f, 0.66f, 0.1f, 0.2f, 0.25f, 0.09f, 0.5f, 0.08f, 3.5f, 0.16f, 3.62f, 0f, 3.76f), 24).home(); keep() }
    private val beam = Geo().run { paint(c("#c98a3a")).surface(0.85f, 0.7f).box(0f, 0f, -0.06f, 4.3f, 0.12f, 0.12f, 0.03f, 0.03f, 2, true); for (e in intArrayOf(-1, 0, 1)) ball(0.11f, e * 2.1f, 0f, 0f, 14); keep() }
    private val panM = Geo().run { paint(c("#a8702a")).surface(0.8f, 0.6f); for (e in intArrayOf(-1, 1)) put(Matrix4().translate(e * 0.5f, -1.5f, 0f).rotate(Vector3.Z, e * 18.5f)).box(0f, 0f, -0.015f, 0.03f, 3.15f, 0.03f, 0f, 0f, 0).home(); paint(c("#c98a3a")).put(Matrix4().translate(0f, -3.1f, 0f).rotate(Vector3.X, -90f)).lathe(floatArrayOf(0f, -0.1f, 0.6f, -0.06f, 1.02f, 0.08f, 1.06f, 0.14f, 1f, 0.14f, 0.6f, 0.02f, 0f, 0f), 30).home(); keep() }
    private val sack = Geo().run { paint(c("#c9a878")).surface(0.05f).put(Matrix4().rotate(Vector3.X, -90f)).lathe(floatArrayOf(0f, 0f, 0.42f, 0.02f, 0.52f, 0.3f, 0.44f, 0.62f, 0.2f, 0.78f, 0.3f, 0.92f, 0.2f, 0.92f, 0f, 0.84f), 22).home(); paint(c("#8a5a2a")).put(Matrix4().translate(0f, 0.77f, 0f).rotate(Vector3.X, -90f)).lathe(floatArrayOf(0.2f, -0.04f, 0.24f, 0f, 0.2f, 0.04f), 18).home(); paint(c("#f2c75a")).surface(0.7f); for (i in 0..4) ball(0.08f, -0.14f + i % 3 * 0.14f, 0.9f + i / 3 * 0.06f, 0.05f - i % 2 * 0.1f, 8); keep() }
    private val smoke = Geo().run { paint(Color.WHITE, 1f).surface(0f).ball(0.2f, seg = 12); keep() }
    private val weight = Geo().run { paint(Color.WHITE, 1f).surface(0.9f, 0.6f).put(Matrix4().rotate(Vector3.X, -90f)).lathe(floatArrayOf(0f, 0f, 0.37f, 0f, 0.4f, 0.04f, 0.4f, 0.42f, 0.36f, 0.48f, 0.12f, 0.5f, 0.09f, 0.58f, 0.14f, 0.66f, 0.1f, 0.72f, 0f, 0.74f), 24).home(); keep() }
}

/** Crystals on the white shore of Lake Assal. */
internal class SaltView(api: GameApi, private val l: SaltLand) : SwipeView(api, l) {
    override val W = 4.7f
    override val H = 4.7f
    override val tilt = 20f
    override val sky = "#4fb8c8" to "#c8e8ea"
    override val pace = 0.2f
    override val many = false
    override val tip = "اسحب لتنزلق البلورات وتتحد المتشابهة"
    override val done = "تكوّنت البلورة الكبيرة."
    override fun state() = "أكبر بلورة ${1 shl (0 until 16).maxOf { s[it] }}، والمطلوب ${1 shl l.goal}"
    private fun x(i: Int) = i % 4 * 1.08f + 0.73f
    private fun y(i: Int) = i / 4 * 1.08f + 0.73f
    override fun scene(g: Stage, dt: Float) {
        g.s.draw(lake, g.base, Pal.WHITE); val k = going(); val move = k < 1f && last in 0..3
        val labels = ArrayList<Triple<Float, Float, Int>>()
        if (move) { val (_, to) = l.slide(prev, last); for (i in 0 until 16) if (prev[i] > 0) put(g, lerp(x(i), x(to[i]), k), lerp(y(i), y(to[i]), k), prev[i], 1f, labels) }
        else for (i in 0 until 16) if (s[i] > 0) { val grown = last in 0..3 && t - movedAt < pace + 0.18f && (l.slide(prev, last).first[i] != s[i] || (0 until 16).count { prev[it] > 0 && l.slide(prev, last).second[it] == i } > 1); val f = ((t - movedAt - pace) / 0.18f).coerceIn(0f, 1f); val fresh = last in 0..3 && l.slide(prev, last).first[i] == 0
            put(g, x(i), y(i), s[i], if (!grown) 1f else if (fresh) f else 1f + 0.18f * sin(f * 3.1416f), labels) }
        g.arrow(arrow, W / 2, H / 2, 0.9f)
        g.s.flush()
        for ((a, b, v) in labels) g.label("${1 shl v}", a, b + 0.28f, 0.2f, if (v > 6) 0.3f else 0.36f, c("#12384a"), Pal.WHITE)
    }
    private fun put(g: Stage, x: Float, y: Float, v: Int, q: Float, out: ArrayList<Triple<Float, Float, Int>>) { if (q <= 0.02f) return; g.s.draw(crystal[minOf(v, 8) - 1], g.at(x, y).scale(q, q, q), TONES[minOf(v, 8) - 1], glow = if (wonAt in 0f..t && v >= l.goal) 0.3f else 0.04f); if (q > 0.6f) out.add(Triple(x, y, v)) }
    private val lake = Geo().run { paint(c("#f4f8f8")).surface(0.3f).box(W / 2, -H / 2, -0.3f, W, H, 0.28f, 0.2f, 0.08f, 3); paint(c("#8fd6dc")).surface(0.95f); for (i in 0 until 16) box(x(i), -y(i), -0.03f, 1f, 1f, 0.03f, 0.14f, 0.01f, 1); paint(c("#9cc4c8")).surface(0.1f).flat(Geo.round(W / 2, -H / 2, W + 9f, H + 16f, 0f, 0), -0.32f); keep() }
    private val crystal = (1..8).map { v -> Geo().run { paint(Color.WHITE, 1f).surface(0.95f, 0.15f); val n = minOf(6, 1 + v)
        for (i in 0 until n) { val a = i * 2.4f; val d = if (i == 0) 0f else 0.17f + 0.02f * (i % 3); val h = (if (i == 0) 0.34f + v * 0.07f else 0.2f + v * 0.035f + i % 2 * 0.06f); val r = if (i == 0) 0.17f + v * 0.011f else 0.1f + v * 0.006f
            put(Matrix4().translate(cos(a) * d, sin(a) * d + 0.05f, 0f).rotate(Vector3(-sin(a), cos(a), 0f), if (i == 0) 0f else 20f)).lathe(floatArrayOf(r, 0f, r * 0.92f, h * 0.72f, 0f, h), 6).home() }; keep() } }
    private val arrow = pointer()
    companion object { private val TONES = listOf("#f2f6f8", "#bfe6ee", "#7fd0e8", "#f2c8d8", "#f09ab8", "#ffd27a", "#ffa94a", "#c48af0").map { Pal.hex(it) } }
}

/** The perfumer of the Comoros. */
internal class PerfumeView(api: GameApi, private val l: PerfumeLand) : LandView(api, l) {
    override val W = l.size * 1.1f + 2.6f
    override val H = l.budget * 1.02f + 0.6f
    override val tilt = 16f
    override val sky = "#4a6a4a" to "#16241a"
    override val tip = "أصفر: في مكانه، أبيض: موجود في غير مكانه"
    override val done = "عرفت سر العطر."
    private val mix0 = ArrayList<Int>()
    private val told = HashMap<Int, Int>()
    override fun fresh() { mix0.clear() }
    override fun state() = if (told.isNotEmpty() && hint >= 0) "التلميح: " + told.keys.sorted().joinToString("، ") { "الزيت ${it + 1}" } + " ظاهر" else "اختر ${l.size} زيوت بالترتيب"
    override fun choices() = (0 until l.oils).toList()
    override fun choice(ui: Ui, v: Int, x: Float, y: Float, size: Float) { ui.circle(x, y, size * 0.36f, mix(OILS[v], Pal.BLACK, 0.3f)); ui.circle(x, y - 2f, size * 0.31f, OILS[v]); ui.circle(x - size * 0.1f, y - size * 0.13f, size * 0.07f, Pal.WHITE, 0.6f) }
    override fun chosen(v: Int) { if (over) return; mix0.add(v); api.sfx.tick(); if (mix0.size == l.size) { val m = l.code(mix0.toIntArray()); mix0.clear(); make(m) { api.sfx.lift() } } }
    override fun tap(x: Float, y: Float) { if (mix0.isNotEmpty()) { mix0.removeAt(mix0.size - 1); api.sfx.tick() } }
    /** A hint shows one oil of the secret in its place. */
    override fun hint(): Boolean { if (over || told.size == l.size - 1) return false; val p = (0 until l.size).first { it !in told }; told[p] = l.parts(l.secret)[p]; val r = super.hint(); return r }
    override fun demo(stage: Int) { if (stage == 0) hint() else if (stage == 1) { make(7); make(23); chosen(1) } else super.demo(stage) }
    private fun px(i: Int) = 0.85f + i * 1.1f
    private fun py(r: Int) = H - 0.8f - r * 1.02f
    override fun scene(g: Stage, dt: Float) {
        g.s.draw(tray, g.base, Pal.WHITE); val rows = s.count { it >= 0 }
        for (r in 0 until l.budget) for (i in 0 until l.size) { val v = if (r < rows) l.parts(s[r])[i] else if (r == rows && i < mix0.size) mix0[i] else -1; val tell = if (r == rows && v < 0) told[i] else null
            val q = if (r == rows - 1) going() else 1f; if (v >= 0) { g.s.draw(oil, g.at(px(i), py(r), 0.02f), OILS[v], glow = if (wonAt in 0f..t && r == rows - 1) 0.3f else 0.05f); g.s.draw(flask, g.at(px(i), py(r), 0.3f * (1f - q)), c("#e8f4f0")) } else if (tell != null) g.s.draw(oil, g.at(px(i), py(r), -0.06f), OILS[tell], alpha = 0.5f, glow = pulse(), shadow = false) }
        for (r in 0 until rows) { val (a, b) = l.answer(s[r]); for (i in 0 until a + b) g.s.draw(dot, g.at(W - 1.25f + i % 2 * 0.4f, py(r) - 0.18f + i / 2 * 0.38f, 0.02f), if (i < a) c("#ffc93c") else c("#fff8ec"), glow = 0.1f) }
        if (rows < l.budget && !over) g.s.draw(mark, g.at(0.22f, py(rows), 0.1f), Pal.GOLD, glow = 0.3f)
        g.s.flush()
    }
    private val tray = Geo().run { paint(c("#7a4a2a")).surface(0.4f, 0f, 1f).box(W / 2, -H / 2, -0.3f, W, H, 0.26f, 0.15f, 0.05f, 2); for (r in 0 until l.budget) { paint(c(if (r % 2 == 0) "#a8703f" else "#9a6436")).box(W / 2, -py(r), -0.06f, W - 0.3f, 0.94f, 0.05f, 0.1f, 0.02f, 1); paint(c("#4a2a16")); for (i in 0 until l.size) put(px(i), -py(r), 0f).lathe(floatArrayOf(0.4f, 0f, 0.38f, 0.01f, 0f, 0.01f), 22).home(); paint(c("#5f381e")).box(W - 1.05f, -py(r), -0.02f, 0.9f, 0.84f, 0.03f, 0.08f, 0.01f, 1) }; keep() }
    private val flask = Geo().run { paint(Color.WHITE, 1f).surface(0.95f, 0.2f).lathe(floatArrayOf(0.42f, 0f, 0.42f, 0.06f, 0.37f, 0.06f, 0.37f, 0f), 26); paint(c("#e9b83e")).surface(0.9f, 0.7f).put(0f, 0.36f, 0.03f).box(0f, 0.04f, 0f, 0.2f, 0.14f, 0.16f, 0.03f, 0.03f, 2).home(); keep() }
    private val oil = Geo().run { paint(Color.WHITE, 1f).surface(0.95f).put(Matrix4().scale(1f, 1f, 0.55f)).ball(0.36f, seg = 24).home(); keep() }
    private val dot = Geo().run { paint(Color.WHITE, 1f).surface(0.8f, 0.3f).ball(0.13f, seg = 14); keep() }
    private val mark = Geo().run { paint(Color.WHITE, 1f).surface(0.5f).put(Matrix4().rotate(Vector3.Z, -90f)).arrow(0.36f, 0f).home(); keep() }
    companion object { internal val OILS = listOf("#e04a5a", "#f2b21e", "#5ab84a", "#3a8fe0", "#9a5ad0", "#f08ac0").map { Pal.hex(it) } }
}

/** Tiles for a wall in Samarkand. */
internal class MosaicView(api: GameApi, private val l: MosaicLand) : LandView(api, l) {
    private val n = l.n
    override val W = n + 0.8f
    override val H = n + 0.8f
    override val tilt = 14f
    override val sky = "#2a6a8a" to "#123048"
    override val tip = "لا يتكرر لون ولا شكل في صف أو عمود"
    override val done = "اكتمل جدار سمرقند."
    override fun state() = "بلاطات باقية: " + s.count { it < 0 }
    override fun choices() = l.pile(s)
    override fun choice(ui: Ui, v: Int, x: Float, y: Float, size: Float) { ui.rrect(x - size * 0.42f, y - size * 0.42f, size * 0.84f, size * 0.84f, 8f, TONE[v / n]); shape(UiPainter(ui), v % n, x, y, size * 0.3f) }
    private fun shape(p: Painter, k: Int, x: Float, y: Float, r: Float) { when (k) { 0 -> { p.rect(x - r * 0.7f, y - r * 0.7f, r * 1.4f, r * 1.4f, Pal.WHITE); p.quad(x, y - r, x + r, y, x, y + r, x - r, y, Pal.WHITE, Pal.WHITE, Pal.WHITE, Pal.WHITE) }; 1 -> { p.circle(x, y, r * 0.8f, Pal.WHITE); p.circle(x, y, r * 0.42f, Pal.hex("#1c3a50")) }; 2 -> { p.rect(x - r * 0.28f, y - r * 0.9f, r * 0.56f, r * 1.8f, Pal.WHITE); p.rect(x - r * 0.9f, y - r * 0.28f, r * 1.8f, r * 0.56f, Pal.WHITE) }; else -> p.tri(x - r * 0.9f, y + r * 0.7f, x + r * 0.9f, y + r * 0.7f, x, y - r * 0.9f, Pal.WHITE) } }
    override fun tap(x: Float, y: Float) { val cx = (x - 0.4f).toInt(); val cy = (y - 0.4f).toInt(); if (x < 0.4f || y < 0.4f || cx >= n || cy >= n) return; val i = cy * n + cx; if (s[i] >= 0) return; if (sel < 0) { api.toast("اختر بلاطة من الأسفل أولًا.", 1.6f); return }; if (make(i * 32 + sel)) sel = -1 }
    override fun scene(g: Stage, dt: Float) {
        g.s.draw(wall, g.base, Pal.WHITE)
        for (i in s.indices) { val x = i % n + 0.9f; val y = i / n + 0.9f; val bad = badMove / 32 == i && t - badAt < 0.5f; if (s[i] < 0) { if (bad) g.s.draw(body, g.at(x + 0.04f * sin(t * 60f), y, -0.08f), c("#e2483a"), alpha = 0.7f, glow = 0.2f, shadow = false); continue }
            val z = if (last / 32 == i) 0.9f * (1f - going(0.3f)) else 0f; val glow = if (wonAt in 0f..t) 0.35f * maxOf(0f, sin((t - wonAt) * 7f - i % n - i / n)) else 0f; g.s.draw(body, g.at(x, y, z), TONE[s[i] / n], glow = glow); g.s.draw(star[s[i] % n], g.at(x, y, z + 0.13f), c("#fff8ea"), glow = glow, shadow = false) }
        g.s.flush()
    }
    private val wall = Geo().run { paint(c("#c9a46a")).surface(0.1f).box(W / 2, -H / 2, -0.25f, W, H, 0.2f, 0.08f, 0.04f, 2); paint(c("#1b7f95")).surface(0.9f); for (i in 0..n * 4) for (e in 0..1) { val q = 0.2f + i * (W - 0.4f) / (n * 4); box(q, if (e == 0) -0.2f else -H + 0.2f, -0.06f, 0.15f, 0.2f, 0.05f, 0.02f, 0.01f, 1); box(if (e == 0) 0.2f else W - 0.2f, -q, -0.06f, 0.2f, 0.15f, 0.05f, 0.02f, 0.01f, 1) }; paint(c("#8a6a42")).surface(0.05f); for (i in 0 until n * n) box(i % n + 0.9f, -(i / n) - 0.9f, -0.06f, 0.94f, 0.94f, 0.02f, 0.03f, 0f, 1); keep() }
    private val body = Geo().run { paint(Color.WHITE, 1f).surface(0.95f).box(0f, 0f, -0.04f, 0.94f, 0.94f, 0.17f, 0.04f, 0.04f, 3); paint(Color.WHITE, 0.72f).surface(0.9f).ring(Geo.round(0f, 0f, 0.84f, 0.84f, 0.04f, 4), Geo.round(0f, 0f, 0.76f, 0.76f, 0.04f, 4), 0.1f, 0.142f); keep() }
    private val star = (0..3).map { k -> Geo().run { paint(Color.WHITE, 1f).surface(0.9f); when (k) { 0 -> { box(0f, 0f, 0f, 0.38f, 0.38f, 0.03f, 0f, 0.01f, 1); put(Matrix4().rotate(Vector3.Z, 45f)).box(0f, 0f, 0f, 0.38f, 0.38f, 0.03f, 0f, 0.01f, 1).home() }; 1 -> lathe(floatArrayOf(0.25f, 0f, 0.25f, 0.03f, 0.14f, 0.03f, 0.14f, 0f), 28); 2 -> { box(0f, 0f, 0f, 0.18f, 0.56f, 0.03f, 0f, 0.01f, 1); box(0f, 0f, 0f, 0.56f, 0.18f, 0.03f, 0f, 0.01f, 1) }; else -> slab(floatArrayOf(-0.28f, -0.22f, 0.28f, -0.22f, 0f, 0.28f), 0f, 0.03f, 0.01f, 1) }; keep() } }
    companion object { private val TONE = listOf("#1f8fb8", "#d9573a", "#3f9e5a", "#7a55b8").map { Pal.hex(it) } }
}

/** Painted trucks in a yard in Pakistan. */
internal class TrucksView(api: GameApi, private val l: TrucksLand) : LandView(api, l) {
    override val W = 7f
    override val H = 6.8f
    override val tilt = 26f
    override val high = 0.6f
    override val sky = "#c9a070" to "#7a5638"
    override val pace = 0.16f
    override val tip = "اسحب الشاحنات لتخرج الحمراء من البوابة"
    override val done = "خرجت الشاحنة الحمراء."
    override fun state() = "الطريق أمامها: " + (l.cars[0].let { a -> val b = l.taken(s, 0); (s[0] + a.len until 6).count { b[a.line * 6 + it] } }).let { when (it) { 0 -> "خالٍ"; 1 -> "عائق واحد"; 2 -> "عائقان"; else -> "$it عوائق" } }
    private var held = -1; private var from = 0f; private var off = 0f; private val show = FloatArray(l.cars.size) { l.cars[it].at.toFloat() }
    override val pickZ = 0.3f
    override fun press(x: Float, y: Float) { val cx = (x - 0.4f).toInt(); val cy = (y - 0.4f).toInt(); held = l.cars.indices.firstOrNull { i -> val c = l.cars[i]; if (c.along) c.line == cy && cx in s[i] until s[i] + c.len else c.line == cx && cy in s[i] until s[i] + c.len } ?: -1; if (held >= 0) { from = if (l.cars[held].along) x else y; off = 0f } }
    override fun drag(x: Float, y: Float) { if (held < 0) return; val r = l.reach(s, held); off = ((if (l.cars[held].along) x else y) - from).coerceIn(r.first.toFloat(), r.last.toFloat()) }
    override fun scene(g: Stage, dt: Float) {
        if (held >= 0 && !g.ui.ptr.down) { val d = Math.round(off); val h = held; held = -1; if (d != 0) { show[h] = s[h] + off; make(h * 16 + 8 + d) } else if (abs(off) > 0.05f) show[h] = s[h] + off }
        g.s.draw(yard, g.base, Pal.WHITE)
        for (i in s.indices) { val goal = if (i == held) s[i] + off else s[i].toFloat() + (if (i == 0 && wonAt in 0f..t) (t - wonAt) * 4f else 0f); show[i] += (goal - show[i]) * (if (i == held) 1f else minOf(1f, dt * 14f)); val a = l.cars[i]; val mid = show[i] + a.len / 2f; val x = if (a.along) 0.4f + mid else a.line + 0.9f; val y = if (a.along) a.line + 0.9f else 0.4f + mid; if (x > W + 2f) continue
            val h = hint >= 0 && hint / 16 == i && hinted(hint); g.s.draw(truck[a.len - 2], g.at(x, y).rotate(Vector3.Z, if (a.along) 0f else -90f), if (i == 0) c("#e0342a") else PAINT[i % PAINT.size], glow = if (h) pulse() else if (i == held) 0.1f else 0f)
            if (h) { val d = hint % 16 - 8; g.s.draw(arrow, g.at(x, y, 1f).rotate(Vector3.Z, if (a.along) (if (d > 0) -90f else 90f) else (if (d > 0) 180f else 0f)), c("#39d07a"), glow = 0.5f, shadow = false) } }
        g.s.flush()
    }
    private val yard = Geo().run { paint(c("#8f8a80")).surface(0.1f).box(W / 2 - 0.1f, -H / 2, -0.2f, 6.2f, 6.2f, 0.18f, 0.05f, 0.02f, 1); paint(c("#a39d90")); for (i in 0 until 36) if ((i % 6 + i / 6) % 2 == 0) box(i % 6 + 0.9f, -(i / 6) - 0.9f, -0.04f, 0.98f, 0.98f, 0.025f, 0f, 0f, 0); paint(c("#b9704a")).surface(0.2f); box(W / 2 - 0.1f, -0.2f, -0.2f, 6.6f, 0.3f, 0.6f, 0.04f, 0.05f, 2); box(W / 2 - 0.1f, -H + 0.2f, -0.2f, 6.6f, 0.3f, 0.6f, 0.04f, 0.05f, 2); box(0.2f, -H / 2, -0.2f, 0.3f, 6.2f, 0.6f, 0.04f, 0.05f, 2)
        box(6.6f, -1.4f, -0.2f, 0.3f, 2.1f, 0.6f, 0.04f, 0.05f, 2); box(6.6f, -4.9f, -0.2f, 0.3f, 3f, 0.6f, 0.04f, 0.05f, 2); paint(c("#39d07a")).surface(0.3f).box(6.75f, -2.9f, -0.19f, 0.9f, 0.9f, 0.03f, 0.05f, 0f, 1); paint(c("#f2c75a")).surface(0.8f, 0.5f); for (y in floatArrayOf(2.35f, 3.45f)) put(6.6f, -y, 0.38f).lathe(floatArrayOf(0.14f, 0f, 0.14f, 0.12f, 0f, 0.25f), 14).home(); keep() }
    /** Along +x, its cabin in front; the sides are covered with painted panels. */
    private val truck = (2..3).map { n -> Geo().run { val x0 = -n / 2f + 0.07f; val x1 = n / 2f - 0.07f
        paint(c("#2a2622")).surface(0.4f).box(0f, 0f, 0.08f, n - 0.16f, 0.66f, 0.08f, 0.03f, 0.02f, 1); for (x in (if (n == 2) floatArrayOf(-0.6f, 0.6f) else floatArrayOf(-1.1f, -0.6f, 1.05f))) for (e in intArrayOf(-1, 1)) put(Matrix4().translate(x, e * 0.34f, 0.12f).rotate(Vector3.X, 90f)).lathe(floatArrayOf(0.13f, -0.05f, 0.13f, 0.05f, 0f, 0.05f), 14).home()
        paint(Color.WHITE, 1f).surface(0.7f).box(x1 - 0.28f, 0f, 0.14f, 0.54f, 0.72f, 0.42f, 0.08f, 0.06f, 3); paint(c("#22303c")).surface(0.95f).box(x1 - 0.1f, 0f, 0.34f, 0.21f, 0.58f, 0.18f, 0.03f, 0.02f, 1); paint(Color.WHITE, 1f).surface(0.6f).box((x0 + x1 - 0.6f) / 2f, 0f, 0.14f, x1 - x0 - 0.62f, 0.76f, 0.44f, 0.04f, 0.04f, 2)
        // the crown over the cabin, chains, flowers and mirrors
        paint(c("#f2c75a")).surface(0.9f, 0.6f).box(x1 - 0.34f, 0f, 0.55f, 0.42f, 0.66f, 0.1f, 0.06f, 0.04f, 2); paint(c("#ffe9a0")); for (e in intArrayOf(-1, 1)) ball(0.05f, x1, e * 0.24f, 0.26f, 8)
        val len = x1 - x0 - 0.7f; val k = (len / 0.26f).toInt(); for (i in 0 until k) { val x = x0 + 0.1f + (i + 0.5f) * len / k; paint(c(listOf("#ffe066", "#3fd0c0", "#ff8ad0", "#7ab8ff")[i % 4])).surface(0.7f); put(x, 0f, 0.58f).lathe(floatArrayOf(0.1f, 0f, 0.07f, 0.03f, 0f, 0.035f), 8).home(); for (e in intArrayOf(-1, 1)) { put(x, e * 0.25f, 0.58f).lathe(floatArrayOf(0.05f, 0f, 0f, 0.03f), 4).home(); box(x, e * 0.385f, 0.24f, 0.14f, 0.02f, 0.22f, 0f, 0f, 0) } }
        keep() } }
    private val arrow = Geo().run { paint(Color.WHITE, 1f).surface(0.3f).arrow(0.8f, 0f); keep() }
    companion object { private val PAINT = listOf("#2f86d9", "#3fa35a", "#e0a021", "#8a4fb8", "#2fa8a0", "#d9703a", "#4a5ad0", "#c04a8a", "#7a9a30").map { Pal.hex(it) } }
}

/** Water from terrace to terrace. */
internal class TerracesView(api: GameApi, private val l: TerracesLand) : LandView(api, l) {
    override val W = l.w + 0.6f
    override val H = l.h + 0.6f
    override val tilt = 26f
    override val high = 0.6f
    override val sky = "#9fd6c0" to "#4f9a7a"
    override val pace = 0.14f
    override val tip = "اسحب الماء على كل المدرجات بترتيب الأرقام"
    override val done = "ارتوت كل المدرجات."
    override fun state() = "مدرجات مروية: ${s.size} من ${l.w * l.h}"
    /** The terraces go down from the back to the front. */
    private fun z(c: Int) = (l.h - 1 - c / l.w) * 0.09f
    private fun cx(c: Int) = c % l.w + 0.8f
    private fun cy(c: Int) = c / l.w + 0.8f
    private var held = false
    private fun field(x: Float, y: Float): Int { // the higher fields seem to lie a little further back
        val cx = Math.floor((x - 0.3f).toDouble()).toInt(); for (r in 0 until l.h) { val yy = y + (l.h - 1 - r) * 0.09f * 0.49f; if (yy - 0.3f >= r && yy - 0.3f < r + 1 && cx in 0 until l.w) return r * l.w + cx }; return -1 }
    override fun press(x: Float, y: Float) { held = true; drag(x, y) }
    override fun drag(x: Float, y: Float) { if (!held) return; val c = field(x, y); if (c >= 0 && c != s.last() && l.step(s, c) != null) make(c) { api.sfx.tick() } }
    override fun scene(g: Stage, dt: Float) {
        g.s.draw(hill, g.base, Pal.WHITE); val k = going()
        for (c in 0 until l.w * l.h) { val i = s.indexOf(c); g.s.draw(bed, g.at(cx(c), cy(c), z(c)), if ((c % l.w + c / l.w) % 2 == 0) c("#8fc85a") else c("#7fba4e"), glow = if (hinted(c)) pulse() else 0f)
            val q = if (i < 0) 0f else if (i == s.size - 1 && s.size > prev.size) k else 1f; if (q > 0f) { g.s.draw(pool, g.at(cx(c), cy(c), z(c) + 0.06f).scale(q, q, 1f), if (wonAt in 0f..t) mix(c("#4ac0e8"), c("#9ff0ff"), 0.5f + 0.5f * sin(t * 6f - i * 0.5f)) else c("#4ac0e8"), glow = 0.1f, shadow = false)
                if (i > 0) { val p = s[i - 1]; g.s.draw(link, g.at((cx(c) + cx(p)) / 2, (cy(c) + cy(p)) / 2, maxOf(z(c), z(p)) + 0.065f).rotate(Vector3.Z, if (c / l.w == p / l.w) 0f else 90f), c("#7fdcf6"), glow = 0.15f, shadow = false) } }
            if (l.stone[c] > 0) g.s.draw(stone, g.at(cx(c), cy(c), z(c) + 0.06f), if (i >= 0) c("#ffd873") else c("#f2ead8"), glow = if (i >= 0) 0.12f else 0f) else if (i >= 0) g.s.draw(rice, g.at(cx(c), cy(c), z(c) + 0.06f).scale(q, q, maxOf(0.05f, q)), Pal.WHITE) }
        val h = s.last(); g.s.draw(drop, g.at(cx(h), cy(h), z(h) + 0.4f + 0.06f * sin(t * 5f)), c("#2f9fe0"), glow = 0.2f)
        g.s.flush()
        for (c in l.stone.indices) if (l.stone[c] > 0 && c != h) g.label("${l.stone[c]}", cx(c), cy(c), z(c) + 0.22f, 0.38f, c("#4a3418"), null)
    }
    private val hill = Geo().run { paint(c("#6a8a4a")).surface(0.05f).flat(Geo.round(W / 2, -H / 2, W + 9f, H + 16f, 0f, 0), -0.4f); for (r in 0 until l.h) { paint(c("#9a7248")).surface(0.05f).box(W / 2, -r - 0.8f, -0.38f, W, 1.02f, 0.38f + (l.h - 1 - r) * 0.09f, 0.06f, 0.03f, 1) }; keep() }
    private val bed = Geo().run { paint(Color.WHITE, 1f).surface(0.15f).ring(Geo.round(0f, 0f, 0.96f, 0.96f, 0.12f, 4), Geo.round(0f, 0f, 0.8f, 0.8f, 0.1f, 4), 0f, 0.1f); paint(Color.WHITE, 0.7f).box(0f, 0f, -0.02f, 0.84f, 0.84f, 0.05f, 0f, 0f, 0); keep() }
    private val pool = Geo().run { paint(Color.WHITE, 1f).surface(0.95f).box(0f, 0f, -0.03f, 0.8f, 0.8f, 0.04f, 0.1f, 0.01f, 1); keep() }
    private val link = Geo().run { paint(Color.WHITE, 1f).surface(0.95f).box(0f, 0f, -0.02f, 0.5f, 0.3f, 0.06f, 0.05f, 0.01f, 1); keep() }
    private val stone = Geo().run { paint(Color.WHITE, 1f).surface(0.25f).lathe(floatArrayOf(0.33f, 0f, 0.33f, 0.08f, 0.27f, 0.14f, 0f, 0.15f), 22); keep() }
    private val rice = Geo().run { paint(c("#4f9a38")).surface(0.2f); for (i in 0..5) { val x = -0.22f + i % 3 * 0.22f; val y = -0.14f + i / 3 * 0.28f; for (e in intArrayOf(-1, 1)) flatTri(x - 0.05f, y, 0f, x + 0.05f, y, 0f, x + e * 0.07f, y + 0.03f, 0.22f) }; keep() }
    private val drop = Geo().run { paint(Color.WHITE, 1f).surface(0.95f).lathe(floatArrayOf(0f, -0.14f, 0.1f, -0.11f, 0.14f, 0f, 0.09f, 0.12f, 0f, 0.3f), 18); keep() }
}

/** A ferry over the Niger and goods that do not get on with one another. */
internal class FerryView(api: GameApi, private val l: FerryLand) : LandView(api, l) {
    private val n = l.n
    override val W = 7f
    override val H = 9f
    override val head = 1f + (if (l.foes.size > 3) 3 else l.foes.size) * 0.45f
    override val tilt = 30f
    override val high = 0.7f
    override val sky = "#3a9ab8" to "#1f6a8a"
    override val pace = 1f
    override val tip = "المس البضائع لتحمّلها، ثم اضغط اعبر"
    override val done = "عبرت كل البضائع سالمة."
    override fun state() = "يتسع القارب لـ${l.room}، عبر ${(0 until n).count { s[it] == 1 }} من $n"
    private val load = HashSet<Int>()
    override fun fresh() { load.clear() }
    override fun choices() = listOf(0)
    override fun choice(ui: Ui, v: Int, x: Float, y: Float, size: Float) { ui.text("اعبر", x, y, 32f, if (hint >= 0 && hinted(hint) && load.sumOf { 1 shl it } == hint) c("#39d07a") else Pal.WHITE, Al.C, Fonts.BOLD) }
    override fun chosen(v: Int) { if (over || t - movedAt < pace) return; val m = load.sumOf { 1 shl it }; if (l.step(s, m) == null) { val side = s[n]; val f = l.foes.firstOrNull { (a, b) -> s[a] == side && s[b] == side && a !in load && b !in load }; if (f != null) api.toast("لا يبقى ${NAME[f.first]} مع ${NAME[f.second]} وحدهما.", 2.2f); api.sfx.miss(); return }; if (make(m) { api.sfx.lift() }) load.clear() }
    private fun spot(i: Int, side: Int): Pair<Float, Float> = (0.9f + (i % 3) * 2.6f).let { x -> if (n <= 3) x else 0.9f + (i % 3) * 2.6f } to (if (side == 0) 7.45f + i / 3 * 1f else 1.55f - i / 3 * 1f + (if (n > 3) 0.35f else 0f))
    private fun boat(k: Float): Float { val a = if (prev.size > n) prev[n] else 0; return lerp(if (a == 0) 5.7f else 3.3f, if (s[n] == 0) 5.7f else 3.3f, k) }
    override fun tap(x: Float, y: Float) { if (over || t - movedAt < pace) return; val i = (0 until n).minByOrNull { i -> val p = place(i, 1f); hypot(p.first - x, p.second - y) }!!; val p = place(i, 1f); if (hypot(p.first - x, p.second - y) > 0.8f) return
        if (i in load) load.remove(i) else if (s[i] != s[n]) { api.sfx.miss(); return } else { if (load.size >= l.room) load.remove(load.first()); load.add(i) }; api.sfx.tick() }
    private fun place(i: Int, k: Float): Pair<Float, Float> { val y = boat(k); val moved = last >= 0 && k < 1f && last shr i and 1 == 1; if (i in load) { val q = load.sorted().indexOf(i); return (W / 2 - 0.2f + (q - (load.size - 1) / 2f) * 0.95f) to y }; if (moved) { val q = (0 until i).count { last shr it and 1 == 1 }; return (W / 2 - 0.2f + (q - (Integer.bitCount(last) - 1) / 2f) * 0.95f) to y }; return spot(i, s[i]) }
    private val bx = FloatArray(n) { spot(it, 0).first }; private val by = FloatArray(n) { spot(it, 0).second }
    override fun scene(g: Stage, dt: Float) {
        g.s.draw(river, g.base, Pal.WHITE); val k = going()
        for (i in 0..9) g.s.draw(ripple, g.at(((i * 0.77f + t * 0.35f) % 1.2f - 0.1f) * W, 2.9f + (i * 37 % 31) / 31f * 3.3f, -0.06f), c("#8fdcee"), alpha = 0.6f, shadow = false)
        val y = boat(k); g.s.draw(boatM, g.at(W / 2, y, 0.03f * sin(t * 2f)), Pal.WHITE)
        for (i in 0 until n) { val (hx, hy) = place(i, k); val e = minOf(1f, dt * 10f); val on = i in load || (last >= 0 && k < 1f && last shr i and 1 == 1); if (k < 1f && on) { bx[i] = hx; by[i] = hy } else { bx[i] += (hx - bx[i]) * e; by[i] += (hy - by[i]) * e }; val h = hint >= 0 && hinted(hint) && hint shr i and 1 == 1; g.s.draw(goods[i], g.at(bx[i], by[i], if (on) 0.16f else 0.02f), Pal.WHITE, glow = if (h) pulse() else if (wonAt in 0f..t) 0.2f else 0f) }
        g.s.flush()
        // what does not get on
        for ((q, f) in l.foes.withIndex()) { val cols = if (l.foes.size > 3) 2 else 1; val o = g.on(W / 2, -0.35f - head * 0.5f); val x = o.x + (if (cols == 1) 0f else (q % 2 - 0.5f) * 330f); val yy = o.y + (q / cols - (l.foes.size / cols - 1) / 2f) * 42f; g.ui.rrect(x - 155f, yy - 18f, 310f, 36f, 12f, c("#0c3a50"), 0.55f); g.ui.text("${NAME[f.first]} ✕ ${NAME[f.second]}".replace("✕", "لا يجاور"), x, yy, 22f, c("#ffe2b0"), Al.C, Fonts.MED) }
    }
    private val river = Geo().run { paint(c("#3aa0c0")).surface(0.95f).flat(Geo.round(W / 2, -H / 2, W + 9f, 5f, 0f, 0), -0.1f); for (e in 0..1) { val y = if (e == 0) -H - 1.2f else 1.3f; paint(c("#c9955e")).surface(0.05f).box(W / 2, y, -0.4f, W + 9f, 7.4f, 0.4f, 0f, 0.12f, 3) }; for (i in 0..8) { paint(c("#4f8a3a")).surface(0.1f); val x = i * 0.9f - 0.1f; for (e in 0..1) { val y = if (e == 0) -6.75f else -2.3f; for (q in -1..1) flatTri(x + q * 0.07f - 0.03f, y, 0f, x + q * 0.07f + 0.03f, y, 0f, x + q * 0.11f, y, 0.35f) } }
        for (x in floatArrayOf(0.5f, 6.4f)) { paint(c("#b9804a")).box(x, -0.3f, 0f, 0.9f, 0.8f, 0.55f, 0.1f, 0.08f, 2) }; keep() }
    private val ripple = Geo().run { paint(Color.WHITE, 1f).surface(0.9f).box(0f, 0f, 0f, 0.6f, 0.05f, 0.02f, 0.02f, 0f, 1); keep() }
    private val boatM = Geo().run { val o = FloatArray(40) { i -> val a = i / 2 * 2f * 3.14159f / 20f; if (i % 2 == 0) cos(a) * 1.9f else sin(a) * 0.62f * (1f - 0.25f * abs(cos(a))) }; paint(c("#7a4a28")).surface(0.35f, 0f, 1f).slab(o, -0.12f, 0.2f, 0.05f, 1, 0.99f); val inn = FloatArray(40) { o[it] * 0.88f }; paint(c("#d9703a")).surface(0.5f).ring(o, inn, 0.06f, 0.26f); paint(c("#f2c75a")); for (e in intArrayOf(-1, 1)) ball(0.12f, e * 1.84f, 0f, 0.3f, 12); keep() }
    private val goods = (0 until n).map { i -> Geo().run { when (i) {
        0 -> { paint(c("#f6f8fa")).surface(0.6f).box(0f, 0f, 0f, 0.8f, 0.56f, 0.34f, 0.03f, 0.05f, 2); paint(c("#dfe8ee")).box(0.04f, 0.02f, 0.32f, 0.66f, 0.44f, 0.18f, 0.03f, 0.04f, 2) }
        1 -> { paint(c("#b9603a")).surface(0.35f).lathe(floatArrayOf(0.2f, 0f, 0.36f, 0.16f, 0.38f, 0.34f, 0.22f, 0.54f, 0.16f, 0.6f, 0.24f, 0.7f, 0.18f, 0.7f, 0f, 0.6f), 24); paint(c("#3aa9dc")).surface(0.95f).lathe(floatArrayOf(0.17f, 0.64f, 0f, 0.65f), 18) }
        2 -> { paint(c("#8a5a2a")).surface(0.3f, 0f, 1f); for (q in 0..3) put(Matrix4().translate(0f, 0f, 0.08f).rotate(Vector3.Z, q * 45f)).box(0f, 0f, 0f, 0.72f, 0.12f, 0.12f, 0.04f, 0.03f, 1).home(); paint(c("#ff8a2a")).surface(0.2f).lathe(floatArrayOf(0.1f, 0.18f, 0.24f, 0.32f, 0.16f, 0.56f, 0f, 0.86f), 16); paint(c("#ffe06a")).put(0f, -0.12f, 0f).lathe(floatArrayOf(0.06f, 0.2f, 0.14f, 0.32f, 0.08f, 0.5f, 0f, 0.66f), 12).home() }
        3 -> { paint(c("#fbfaf4")).surface(0f); for (q in 0..6) ball(0.2f + q % 2 * 0.05f, cos(q * 0.9f) * 0.2f, sin(q * 0.9f) * 0.16f, 0.2f + q % 3 * 0.14f, 12); paint(c("#a8743a")).surface(0.1f).box(0f, 0f, 0f, 0.72f, 0.6f, 0.2f, 0.08f, 0.04f, 2) }
        4 -> { paint(c("#d9b04a")).surface(0.1f).lathe(floatArrayOf(0.3f, 0f, 0.36f, 0.2f, 0.28f, 0.48f, 0.14f, 0.56f, 0.2f, 0.66f, 0f, 0.62f), 18); paint(c("#8a5a2a")).lathe(floatArrayOf(0.15f, 0.52f, 0.18f, 0.56f, 0.15f, 0.6f), 16) }
        else -> { paint(c("#c9402e")).surface(0.3f).put(Matrix4().translate(0f, 0f, 0.3f).rotate(Vector3.Y, 90f)).lathe(floatArrayOf(0f, -0.4f, 0.29f, -0.4f, 0.29f, 0.4f, 0f, 0.4f), 22).home(); paint(c("#f2c75a")); for (q in intArrayOf(-1, 1)) put(Matrix4().translate(q * 0.22f, 0f, 0.3f).rotate(Vector3.Y, 90f)).lathe(floatArrayOf(0.295f, -0.03f, 0.31f, 0f, 0.295f, 0.03f), 22).home() } }; keep() } }
    companion object { private val NAME = listOf("الملح", "الماء", "النار", "القطن", "الحبوب", "السجاد") }
}

/** The millstone of an old olive press. */
internal class MillView(api: GameApi, private val l: MillLand) : SwipeView(api, l) {
    override val W = l.w + 0.6f
    override val H = l.h + 0.6f
    override val tilt = 32f
    override val high = 1.2f
    override val sky = "#8a9a5a" to "#3a4424"
    override val pace = 0.24f
    override val tip = "اسحب ليتدحرج الحجر حتى يقف في الحفرة"
    override val done = "استقر حجر الرحى في مكانه."
    override fun state() = if (s[2] == 0) "الحجر واقف" else "الحجر نائم"
    override fun go(d: Int) { make(d) { api.sfx.snap() } }
    /** The middle of the stone and its height. */
    private fun mid(a: IntArray) = floatArrayOf(a[0] + 0.8f + (if (a[2] == 1) 0.5f else 0f), a[1] + 0.8f + (if (a[2] == 2) 0.5f else 0f), if (a[2] == 0) 1f else 0.5f)
    private fun lie(m: Matrix4, o: Int) = when (o) { 1 -> m.rotate(Vector3.Y, 90f); 2 -> m.rotate(Vector3.X, 90f); else -> m }
    override fun scene(g: Stage, dt: Float) {
        g.s.draw(floor, g.base, Pal.WHITE); g.s.draw(hole, g.at(l.goal % l.w + 0.8f, l.goal / l.w + 0.8f), c("#39d07a"), glow = 0.15f + 0.12f * sin(t * 4f), shadow = false)
        val k = going()
        if (k < 1f && last in 0..3) { // it tips over the edge it rolls on
            val p = mid(prev); val d = last; val hx = if (prev[2] == 1) 1f else 0.5f; val hy = if (prev[2] == 2) 1f else 0.5f; val ex = p[0] + (if (d == 1) hx else if (d == 3) -hx else 0f); val ey = p[1] + (if (d == 2) hy else if (d == 0) -hy else 0f); val m = g.at(ex, ey, 0f); val a = 90f * k
            when (d) { 1 -> m.rotate(Vector3.Y, a); 3 -> m.rotate(Vector3.Y, -a); 0 -> m.rotate(Vector3.X, -a); else -> m.rotate(Vector3.X, a) }; m.translate(p[0] - ex, -(p[1] - ey), p[2]); g.s.draw(stone, lie(m, prev[2]), Pal.WHITE) }
        else { val p = mid(s); val sink = if (wonAt in 0f..t) minOf(0.8f, (t - wonAt) * 1.6f) else 0f; g.s.draw(stone, lie(g.at(p[0], p[1], p[2] - sink), s[2]), Pal.WHITE, glow = if (sink > 0f) 0.15f else 0f) }
        val p = mid(s); g.arrow(arrow, p[0], p[1], p[2] * 2f + 0.1f)
        g.s.flush()
    }
    private val floor = Geo().run { paint(c("#2c3018")).surface(0f).flat(Geo.round(W / 2, -H / 2, W + 9f, H + 16f, 0f, 0), -1.6f); for (i in l.floor.indices) { if (!l.floor[i]) continue; val x = i % l.w + 0.8f; val y = -(i / l.w) - 0.8f; if (i == l.goal) { paint(c("#8a6a42")).surface(0.1f).put(x, y, 0f).nut(Geo.round(0f, 0f, 0.98f, 0.98f, 0.02f, 6), 0.44f, -0.7f, 0.7f, 0.03f, 1, 2f).home(); continue }; paint(c(if ((i % l.w + i / l.w) % 2 == 0) "#e0cba0" else "#d2b988")).surface(0.15f).box(x, y, -0.35f, 0.97f, 0.97f, 0.35f, 0.03f, 0.05f, 2) }; keep() }
    private val hole = Geo().run { paint(Color.WHITE, 1f).surface(0.5f).lathe(floatArrayOf(0.47f, 0f, 0.47f, 0.02f, 0.43f, 0.02f, 0.43f, -0.05f), 28); keep() }
    /** Upright: two units high, its middle at the origin. */
    private val stone = Geo().run { paint(c("#b8b0a4")).surface(0.12f).slab(Geo.round(0f, 0f, 0.94f, 0.94f, 0.14f, 5), -0.98f, 1.96f, 0.1f, 3, bottom = true); paint(c("#8f867a")); for (z in floatArrayOf(-0.5f, 0f, 0.5f)) ring(Geo.round(0f, 0f, 0.965f, 0.965f, 0.15f, 5), Geo.round(0f, 0f, 0.9f, 0.9f, 0.14f, 5), z - 0.03f, z + 0.03f); paint(c("#6a8a3a")).surface(0.5f); for (e in intArrayOf(-1, 1)) put(Matrix4().translate(0f, 0f, e * 0.975f).rotate(Vector3.X, if (e > 0) 0f else 180f)).lathe(floatArrayOf(0.26f, 0f, 0.24f, 0.02f, 0f, 0.02f), 20).home(); keep() }
    private val arrow = pointer()
}

/** Palms beside the wells of an oasis. */
internal class OasisView(api: GameApi, private val l: OasisLand) : LandView(api, l) {
    private val n = l.n
    override val W = n + 1.2f
    override val H = n + 1.5f
    override val tilt = 28f
    override val high = 0.8f
    override val sky = "#f0c888" to "#b98048"
    override val tip = "لكل بئر نخلة بجانبها، ولا تتلامس نخلتان"
    override val done = "اخضرت الواحة."
    override fun state() = "نخيل باق: " + (l.way.size - s.count { it == 1 })
    private val marks = HashSet<Int>()
    override fun fresh() { marks.clear(); sel = 0 }
    override fun choices() = listOf(0, 1)
    override fun choice(ui: Ui, v: Int, x: Float, y: Float, size: Float) { ui.text(if (v == 0) "نخلة" else "علامة", x, y, 25f, Pal.WHITE, Al.C, Fonts.BOLD) }
    override fun chosen(v: Int) { sel = v; api.sfx.tick() }
    override fun tap(x: Float, y: Float) { val cx = (x - 0.9f).toInt(); val cy = (y - 1.1f).toInt(); if (x < 0.9f || y < 1.1f || cx >= n || cy >= n) return; val i = cy * n + cx; if (l.well[i] || s[i] == 1) return; if (sel == 1) { if (!marks.remove(i)) marks.add(i); api.sfx.tick() } else if (i in marks) marks.remove(i) else if (!make(i) { api.sfx.chime() }) marks.add(i) }
    override fun scene(g: Stage, dt: Float) {
        g.s.draw(sand, g.base, Pal.WHITE)
        for (i in s.indices) { val x = i % n + 1.4f; val y = i / n + 1.6f; if (badMove == i && t - badAt < 0.5f) g.s.draw(spot, g.at(x, y), c("#e2483a"), glow = 0.3f, shadow = false)
            if (l.well[i]) g.s.draw(well, g.at(x, y), Pal.WHITE) else if (s[i] == 1) { val q = if (last == i) going(0.5f) else 1f; g.s.draw(palm, g.at(x, y).rotate(Vector3.Z, i * 47f).scale(q, q, maxOf(0.03f, q)).rotate(Vector3.X, 2f * sin(t * 1.5f + i)), Pal.WHITE, glow = if (wonAt in 0f..t) 0.15f else 0f); g.s.draw(spot, g.at(x, y), c("#7fb84a"), shadow = false) } else if (i in marks) g.s.draw(stone, g.at(x, y), Pal.WHITE) }
        g.s.flush()
        for (i in 0 until n) { val a = l.cols[i] - (0 until n).count { s[it * n + i] == 1 }; val b = l.rows[i] - (0 until n).count { s[i * n + it] == 1 }; g.label("${l.cols[i]}", i + 1.4f, 0.62f, 0f, 0.46f, if (a == 0) c("#4f9a3a") else c("#5a3212"), Pal.hex("#fff0d0")); g.label("${l.rows[i]}", 0.45f, i + 1.6f, 0f, 0.46f, if (b == 0) c("#4f9a3a") else c("#5a3212"), Pal.hex("#fff0d0")) }
    }
    init { sel = 0 }
    private val sand = Geo().run { paint(c("#e6bd7c")).surface(0.05f).flat(Geo.round(W / 2, -H / 2, W + 9f, H + 16f, 0f, 0), -0.12f); for (i in 0 until n * n) { paint(c(if ((i % n + i / n) % 2 == 0) "#f4d79a" else "#eccb88")).box(i % n + 1.4f, -(i / n) - 1.6f, -0.1f, 0.97f, 0.97f, 0.1f, 0.06f, 0.03f, 2) }; keep() }
    private val spot = Geo().run { paint(Color.WHITE, 1f).surface(0.1f).box(0f, 0f, 0f, 0.86f, 0.86f, 0.015f, 0.16f, 0f, 1); keep() }
    private val well = Geo().run { paint(c("#b9a080")).surface(0.1f).lathe(floatArrayOf(0.38f, 0f, 0.38f, 0.26f, 0.28f, 0.26f, 0.28f, 0.12f), 22); paint(c("#8f7a5e")); for (i in 0..9) put(Matrix4().rotate(Vector3.Z, i * 36f)).box(0.36f, 0f, 0.06f, 0.06f, 0.18f, 0.1f, 0f, 0.01f, 1).home(); paint(c("#2f9fd0")).surface(0.95f).lathe(floatArrayOf(0.29f, 0.14f, 0f, 0.15f), 20); paint(c("#7a4a28")).surface(0.3f, 0f, 1f); for (e in intArrayOf(-1, 1)) box(e * 0.34f, 0f, 0.2f, 0.06f, 0.06f, 0.45f, 0f, 0.01f, 1); put(Matrix4().translate(0f, 0f, 0.62f).rotate(Vector3.Y, 90f)).lathe(floatArrayOf(0.04f, -0.38f, 0.04f, 0.38f), 10).home(); keep() }
    private val palm = Geo().run { paint(c("#9a6a3a")).surface(0.1f); for (i in 0..6) put(0.02f * sin(i * 0.9f), 0f, i * 0.1f).lathe(floatArrayOf(0.085f, 0f, 0.1f, 0.08f, 0.07f, 0.1f), 10).home(); for (i in 0..8) { paint(c(if (i % 2 == 0) "#3f9a3e" else "#57b04c")).surface(0.3f); val a = i * 40f; for (q in 0..3) { val r0 = q * 0.13f; val r1 = r0 + 0.135f; val z0 = 0.74f + 0.1f * sin(q * 0.9f) - q * q * 0.02f; val z1 = 0.74f + 0.1f * sin((q + 1) * 0.9f) - (q + 1) * (q + 1) * 0.02f; val w0 = 0.07f - q * 0.008f; val w1 = if (q == 3) 0.005f else 0.07f - (q + 1) * 0.008f; put(Matrix4().rotate(Vector3.Z, a)); flatTri(r0, -w0, z0 - 0.02f, r1, -w1, z1 - 0.02f, r1, 0f, z1); flatTri(r0, -w0, z0 - 0.02f, r1, 0f, z1, r0, 0f, z0); flatTri(r0, 0f, z0, r1, 0f, z1, r1, w1, z1 - 0.02f); flatTri(r0, 0f, z0, r1, w1, z1 - 0.02f, r0, w0, z0 - 0.02f) } }; home(); paint(c("#c9762a")).surface(0.5f); for (i in 0..5) ball(0.05f, cos(i * 1.05f) * 0.1f, sin(i * 1.05f) * 0.1f, 0.66f, 8); keep() }
    private val stone = Geo().run { paint(c("#8a8078")).surface(0.15f).put(Matrix4().scale(1f, 0.8f, 0.5f)).ball(0.13f, seg = 10).home(); keep() }
}
