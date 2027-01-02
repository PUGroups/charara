package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.Vector3
import com.pugroups.charara.logic.CarveLand
import com.pugroups.charara.logic.GorgeLand
import com.pugroups.charara.logic.NetsLand
import com.pugroups.charara.logic.NoriaLand
import com.pugroups.charara.logic.PyramidLand
import com.pugroups.charara.logic.ShibamLand
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** The carved star of the Alhambra. */
internal class CarveView(api: GameApi, private val l: CarveLand) : LandView(api, l) {
    private val n = l.n
    override val W = n + 0.7f
    override val H = n + 0.7f + TOP
    override val tilt = 16f
    override val sky = "#7a4630" to "#2a1612"
    override val tip = "المس مسمارًا لتدور القطع الأربع حوله"
    override val done = "اكتمل نقش الحمراء."
    override fun state() = "قطع في غير مكانها: " + s.indices.count { p -> var x = s[p] / 4 % n; var y = s[p] / 4 / n; repeat(s[p] % 4) { val q = x; x = n - 1 - y; y = q }; y * n + x != p }
    override fun tap(x: Float, y: Float) { val a = (x - 0.35f).let { Math.round(it) } - 1; val b = Math.round(y - TOP - 0.35f) - 1; if (a in 0..n - 2 && b in 0..n - 2 && hypot(x - 1.35f - a, y - TOP - 1.35f - b) < 0.5f) make(b * (n - 1) + a) { api.sfx.swap() } }
    override fun scene(g: Stage, dt: Float) {
        g.s.draw(frame, g.at(0f, TOP), Pal.WHITE)
        val small = 1.3f / n; g.s.draw(plate, g.at(W / 2, 0.75f), Pal.WHITE); for (p in s.indices) g.s.draw(piece[p], g.at(W / 2 + (p % n + 0.5f - n / 2f) * small, 0.75f + (p / n + 0.5f - n / 2f) * small, 0.05f).scale(small, small, small), Pal.WHITE, shadow = false)
        val k = going(); val m = last
        for (p in s.indices) {
            val x = p % n + 0.85f; val y = p / n + 0.85f + TOP
            val a = if (m >= 0) m / (n - 1) * n + m % (n - 1) else -9
            val moving = k < 1f && m >= 0 && p in intArrayOf(a, a + 1, a + n, a + n + 1)
            val wave = if (wonAt in 0f..t) { val q = (t - wonAt) * 6f - hypot(x - W / 2, y - H / 2); if (q in 0f..2f) 0.4f * sin(q / 2f * 3.1416f) else 0f } else 0f
            val mm = if (moving) { val cx = m % (n - 1) + 1.35f; val cy = m / (n - 1) + 1.35f + TOP; g.at(cx, cy, 0.12f * sin(k * 3.1416f)).rotate(Vector3.Z, 90f * (1f - k)).translate(x - cx, -(y - cy), 0f) } else g.at(x, y)
            g.s.draw(piece[s[p] / 4], mm.rotate(Vector3.Z, -90f * (s[p] % 4)), Pal.WHITE, glow = wave, shadow = moving)
        }
        for (b in 0..n - 2) for (a in 0..n - 2) { val q = b * (n - 1) + a; g.s.draw(pin, g.at(a + 1.35f, b + 1.35f + TOP, 0.14f).scale(if (hinted(q)) 1.35f else 1f, if (hinted(q)) 1.35f else 1f, 1f), if (hinted(q)) c("#39d07a") else Pal.GOLD, glow = if (hinted(q)) pulse() else 0f) }
        g.s.flush()
    }
    private val frame = Geo().run { paint(c("#3a2016")).surface(0.1f).box(W / 2, -W / 2, -0.25f, W, W, 0.2f, 0.1f, 0.03f, 2); paint(c("#c98a52")).surface(0.3f); for (e in 0..1) { box(W / 2, if (e == 0) -0.17f else -W + 0.17f, -0.2f, W, 0.3f, 0.4f, 0.05f, 0.05f, 2); box(if (e == 0) 0.17f else W - 0.17f, -W / 2, -0.2f, 0.3f, W, 0.4f, 0.05f, 0.05f, 2) }; keep() }
    private val plate = Geo().run { paint(c("#c98a52")).surface(0.3f).box(0f, 0f, -0.1f, 1.5f, 1.5f, 0.12f, 0.06f, 0.03f, 2); keep() }
    private val pin = Geo().run { paint(Color.WHITE, 1f).surface(0.9f, 0.7f).lathe(floatArrayOf(0.17f, -0.03f, 0.17f, 0.02f, 0.12f, 0.07f, 0f, 0.09f), 20); paint(c("#7a4a12")).lathe(floatArrayOf(0.05f, 0.083f, 0f, 0.1f), 8); keep() }
    /** Every piece is carved out of little blocks: how high and of which colour comes from a star with eight points round the middle of the whole. */
    private val piece = (0 until n * n).map { h -> Geo(6000).run {
        val m = if (n == 3) 12 else 9; val q = 0.97f / m
        paint(c("#8d5a3a")).surface(0.2f).box(0f, 0f, -0.05f, 0.985f, 0.985f, 0.08f, 0.02f, 0.01f, 1)
        for (j in 0 until m) for (i in 0 until m) { val x = -0.485f + (i + 0.5f) * q; val y = -0.485f + (j + 0.5f) * q; val gx = (h % n + 0.5f + x - n / 2f) / (n / 2f); val gy = (n - 1 - h / n + 0.5f + y - n / 2f) / (n / 2f)
            val a = atan2(gy, gx); val r = hypot(gx, gy); val v = r * (1f + 0.2f * cos(8f * a)) * 6.2f; val band = v.toInt(); val star = abs(((a / 0.7854f + 100f) % 1f) - 0.5f) < 0.11f && r > 0.25f
            paint(c(if (star) "#f2c75a" else TONE[band % TONE.size])).surface(if (star) 0.8f else 0.6f, if (star) 0.5f else 0f); box(x, y, 0.02f, q * 0.96f, q * 0.96f, 0.035f + (band % 2) * 0.04f + (if (star) 0.05f else 0f), 0f, 0.008f, 1) }
        keep() } }
    companion object { private const val TOP = 1.7f; private val TONE = listOf("#f6ecd6", "#1f8f8a", "#f6ecd6", "#c9543a", "#2b5f9e", "#f6ecd6", "#1f8f8a", "#c98a3a") }
}

/** The bridges of Constantine, far above the gorge. */
internal class GorgeView(api: GameApi, private val l: GorgeLand) : LandView(api, l) {
    override val W = l.w * 1.3f + 0.5f
    override val H = l.h * 1.3f + 0.5f
    override val tilt = 30f
    override val high = 0.6f
    override val sky = "#8fc3d6" to "#4f7f8f"
    override val tip = "الجسور المتشابهة لونًا تدور معًا"
    override val done = "عبرت العربة كل الجسور."
    override fun state() = if (l.next(s, s[l.colors]) >= 0) "الطريق مفتوح أمام العربة" else "أدر جسرًا ليصل العربة"
    private fun px(c: Int) = (c % l.w + 0.5f) * 1.3f + 0.25f
    private fun py(c: Int) = (c / l.w + 0.5f) * 1.3f + 0.25f
    override fun tap(x: Float, y: Float) { val c = l.rock.indices.filter { l.rock[it] }.minByOrNull { hypot(px(it) - x, py(it) - y) }!!; if (hypot(px(c) - x, py(c) - y) > 0.75f) return
        if (c == s[l.colors] || c == l.next(s, s[l.colors])) { if (!make(GorgeLand.GO) { api.sfx.lift() } && c != l.to) make(l.color[c]) { api.sfx.swap() } } else make(l.color[c]) { api.sfx.swap() } }
    override fun choices() = listOf(GorgeLand.GO) + (0 until l.colors)
    override fun choice(ui: Ui, v: Int, x: Float, y: Float, size: Float) { if (v == GorgeLand.GO) ui.text("سر", x, y, 34f, if (hinted(v)) Pal.hex("#39d07a") else Pal.WHITE, Al.C, Fonts.BOLD) else { if (hinted(v)) ui.circle(x, y, size * 0.44f, Pal.WHITE, pulse()); ui.circle(x, y, size * 0.32f, COLORS[v]); ui.circle(x, y, size * 0.12f, Pal.WHITE, 0.85f) } }
    override fun chosen(v: Int) { make(v) { if (v == GorgeLand.GO) api.sfx.lift() else api.sfx.swap() } }
    override fun scene(g: Stage, dt: Float) {
        g.s.draw(river, g.at(0.12f * sin(t), 0f), Pal.WHITE, shadow = false)
        val k = going()
        for (r in l.rock.indices) { if (!l.rock[r]) continue
            g.s.draw(rock[r % 3], g.at(px(r), py(r)), Pal.WHITE)
            if (r == l.to) { g.s.draw(flag, g.at(px(r) + 0.3f, py(r) - 0.25f), Pal.WHITE); continue }
            val turn = if (last == l.color[r] && k < 1f) k - 1f else 0f
            g.s.draw(arm, g.at(px(r), py(r), 0.1f).rotate(Vector3.Z, -90f * (l.dir(s, r) + turn)), COLORS[l.color[r]], glow = if (hinted(l.color[r])) pulse() else 0f) }
        val a = if (last == GorgeLand.GO && k < 1f) prev[l.colors] else s[l.colors]; val b = s[l.colors]
        val x = lerp(px(a), px(b), k); val y = lerp(py(a), py(b), k)
        var d = l.dir(s, b); if (a != b) d = l.dir(s, a) else if (b == l.to) d = 1
        g.s.draw(cart, g.at(x, y, 0.2f + 0.02f * sin(t * 30f) * (if (k < 1f && last == GorgeLand.GO) 1f else 0f)).rotate(Vector3.Z, -90f * d), Pal.WHITE, glow = if (hinted(GorgeLand.GO)) pulse() else 0f)
        g.s.flush()
    }
    private val river = Geo().run { val w = W; val h = H; paint(c("#2f7f9e")).surface(0.95f).flat(Geo.round(w / 2, -h / 2, w + 9f, h + 16f, 0f, 0), -2.2f); paint(c("#8fd3e2")).surface(0.9f); for (i in 0..44) box((i * 37 % 100) / 100f * (w + 4f) - 2f, -(i * 61 % 100) / 100f * (h + 9f) + 5f, -2.2f, 0.5f, 0.05f, 0.02f, 0.02f, 0f, 0); keep() }
    private val rock = (0..2).map { v -> Geo().run { fun ring(r: Float) = FloatArray(18) { i -> val a = i / 2 * 2f * 3.14159f / 9f + v; val q = r * (0.9f + 0.14f * sin(i / 2 * 2.3f + v * 2f)); if (i % 2 == 0) cos(a) * q else sin(a) * q }
        paint(c("#a9835a")).surface(0.1f).slab(ring(0.62f), -2.3f, 0.9f, 0.1f, 1, 0.99f).slab(ring(0.55f), -1.5f, 0.9f, 0.06f, 1, 0.99f); paint(c("#c29a6c")).slab(ring(0.5f), -0.7f, 0.68f, 0.05f, 1, 0.99f); paint(c("#8fbf5e")).surface(0.1f).slab(ring(0.52f), -0.08f, 0.1f, 0.04f, 2, 0.99f); keep() } }
    private val arm = Geo().run { paint(Color.WHITE, 1f).surface(0.5f, 0f, 0.5f).lathe(floatArrayOf(0.24f, -0.08f, 0.24f, 0.03f, 0.2f, 0.06f, 0f, 0.06f), 22); for (i in 0..8) box(0f, 0.22f + i * 0.125f, 0f, 0.3f, 0.1f, 0.05f, 0.01f, 0.01f, 1); paint(Color.WHITE, 0.6f); for (e in intArrayOf(-1, 1)) { box(e * 0.16f, 0.7f, 0.02f, 0.04f, 1.12f, 0.12f, 0f, 0.01f, 1) }; paint(Pal.WHITE).surface(0.3f).put(0f, 0f, 0.062f).slab(floatArrayOf(-0.09f, -0.06f, 0.09f, -0.06f, 0f, 0.13f), 0f, 0.01f, 0f, 0).home(); keep() }
    private val cart = Geo().run { paint(c("#8a5a32")).surface(0.4f, 0f, 1f).box(0f, 0f, 0.08f, 0.3f, 0.44f, 0.07f, 0.02f, 0.02f, 1); paint(c("#f2b431")).surface(0.6f).box(0f, -0.03f, 0.15f, 0.24f, 0.28f, 0.2f, 0.03f, 0.03f, 2); paint(c("#d9483a")).box(0f, -0.03f, 0.16f, 0.25f, 0.06f, 0.2f, 0f, 0.02f, 1); paint(c("#2a2422")).surface(0.3f); for (x in floatArrayOf(-0.17f, 0.17f)) for (y in floatArrayOf(-0.14f, 0.14f)) put(Matrix4().translate(x, y, 0.07f).rotate(Vector3.Y, 90f)).lathe(floatArrayOf(0.08f, -0.03f, 0.08f, 0.03f, 0f, 0.03f), 14).home(); keep() }
    private val flag = Geo().run { paint(c("#f4ead2")).surface(0.4f).lathe(floatArrayOf(0.03f, 0f, 0.025f, 1f, 0f, 1f), 10); paint(c("#39b06a")).surface(0.4f).box(0.2f, 0f, 0.7f, 0.38f, 0.03f, 0.26f, 0f, 0f, 0, true); paint(c("#f2b431")).ball(0.05f, 0f, 0f, 1.02f, 10); keep() }
    companion object { internal val COLORS = listOf("#d9483a", "#2f86d9", "#e0a021", "#3fa35a").map { Pal.hex(it) } }
}

/** The stones of a pyramid, each as heavy as the two that carry it. */
internal class PyramidView(api: GameApi, private val l: PyramidLand) : LandView(api, l) {
    override val W = l.base + 1.2f
    override val H = l.base * 0.86f + 1.5f
    override val tilt = -12f
    override val high = 0f
    override val sky = "#f0b65a" to "#a8643a"
    override val tip = "كل حجر مجموع الحجرين تحته"
    override val done = "اكتمل بناء الهرم."
    override fun state() = "أحجار باقية: " + s.count { it < 0 }
    private val rows = (0 until l.base).flatMap { r -> (0 until l.base - r).map { x -> r to x } }
    private fun px(i: Int) = rows[i].let { (r, x) -> 1.1f + x + r * 0.5f }
    private fun py(i: Int) = H - 0.95f - rows[i].first * 0.86f
    override fun choices() = l.pile(s).distinct().reversed()
    override fun tap(x: Float, y: Float) { val i = rows.indices.firstOrNull { near(px(it), x, 0.5f) && near(py(it), y, 0.43f) } ?: return; if (s[i] >= 0) return
        if (sel < 0) { api.toast("اختر حجرًا من الأسفل أولًا.", 1.6f); return }; if (make(i * 32 + sel)) { if (sel !in l.pile(s)) sel = -1 } }
    override fun scene(g: Stage, dt: Float) {
        g.s.draw(ground, g.base, Pal.WHITE)
        for (i in rows.indices) { val x = px(i); val y = py(i); val open = s[i] < 0
            val shake = if (badMove / 32 == i && t - badAt < 0.4f) 0.06f * sin((t - badAt) * 50f) else 0f
            if (open) { g.s.draw(hole, g.at(x + shake, y), if (badMove / 32 == i && t - badAt < 0.5f) c("#e2483a") else c("#fff0cc"), alpha = 0.75f, shadow = false); continue }
            val drop = if (last / 32 == i) (1f - going(0.4f)) * 1.4f else 0f
            g.s.draw(stone, g.at(x, y - drop), if (l.start[i] >= 0) c("#d9b376") else c("#f2cf86"), glow = if (wonAt in 0f..t) 0.3f * maxOf(0f, sin((t - wonAt) * 6f - rows[i].first)) else 0f) }
        g.s.flush()
        for (i in rows.indices) if (s[i] >= 0) { val drop = if (last / 32 == i) (1f - going(0.4f)) * 1.4f else 0f; g.label("${s[i]}", px(i), py(i) - drop, 0.45f, 0.42f, c("#4a2a10"), null) } else g.label("؟", px(i), py(i), 0.1f, 0.36f, c("#8a5a2a"), null)
    }
    private val stone = Geo().run { paint(Color.WHITE, 1f).surface(0.15f).box(0f, 0f, -0.45f, 0.96f, 0.82f, 0.9f, 0.03f, 0.05f, 2); paint(Color.WHITE, 0.85f); for (k in 0..5) box(-0.36f + k * 0.14f, (k * 37 % 7 - 3) * 0.09f, 0.44f, 0.08f, 0.02f, 0.015f, 0f, 0f, 0); keep() }
    private val hole = Geo().run { paint(Color.WHITE, 1f).surface(0.1f).ring(Geo.round(0f, 0f, 0.9f, 0.76f, 0.08f, 4), Geo.round(0f, 0f, 0.8f, 0.66f, 0.06f, 4), 0f, 0.04f); keep() }
    private val ground = Geo().run { paint(c("#d9a050")).surface(0.05f).box(W / 2, -H - 4.48f, -4f, W + 9f, 10f, 7f, 0f, 0.04f, 1)
        for ((x, z, r) in listOf(Triple(-0.6f, -5f, 2.2f), Triple(W + 0.8f, -6f, 2.9f), Triple(W / 2 - 1f, -7.5f, 2.4f))) { paint(c("#e2b268")).surface(0f).put(Matrix4().translate(x, -H + 0.5f, z).rotate(Vector3.X, -90f).rotate(Vector3.Z, 20f)).lathe(floatArrayOf(r, 0f, 0f, r * 0.9f), 4).home() }; keep() }
}

/** Water wheels lift the river into basins. */
internal class NoriaView(api: GameApi, private val l: NoriaLand) : LandView(api, l) {
    private val n = l.cap.size
    override val W = n * 2f + 2.9f
    override val H = 6.4f
    override val tilt = -10f
    override val high = 0f
    override val sky = "#8fcbe6" to "#dfeec2"
    override val tip = "المس المصدر ثم المس مكان الصب"
    override val done = "وصل الماء إلى العلامة تمامًا."
    override fun state() = "المطلوب: ${l.goal} في أي حوض"
    private var from = -1
    override fun fresh() { from = -1 }
    private fun cx(i: Int) = if (i == 7) 1.25f else 3.3f + i * 2f
    private val unit = 3.4f / l.cap.max()
    private val floor = 5.2f
    override fun tap(x: Float, y: Float) { val a = (listOf(7) + l.cap.indices).minByOrNull { abs(cx(it) - x) }!!
        if (from < 0) { if (a != 7 && s[a] == 0) { api.sfx.miss(); return }; from = a; api.sfx.tick() } else if (from == a) { from = -1; api.sfx.tick() } else { make(from * 8 + a) { api.sfx.lift() }; from = -1 } }
    override fun scene(g: Stage, dt: Float) {
        g.s.draw(land0, g.base, Pal.WHITE)
        val run = last >= 0 && going(0.9f) < 1f
        g.s.draw(wheel, g.at(1.25f, 3.5f, 0.1f).rotate(Vector3.Z, -t * (if (run) 110f else 24f)), Pal.WHITE, glow = if (from == 7 || hint / 8 == 7 && hinted(hint)) pulse() else 0f)
        g.s.draw(post, g.at(1.25f, 3.5f), Pal.WHITE)
        for (i in 0..1) g.s.draw(wave, g.at(0.15f * sin(t * 1.3f + i), 5.55f + i * 0.14f, 0.5f + i * 0.5f), c(if (i == 0) "#3a9cc8" else "#56b6da"), alpha = 0.85f, shadow = false)
        val k = going(0.7f)
        for (i in l.cap.indices) { val h = l.cap[i] * unit; val now = lerp(prev.getOrElse(i) { 0 }.toFloat(), s[i].toFloat(), k) * unit
            val lift = if (from == i) 0.14f else 0f
            if (now > 0.02f) g.s.draw(water, g.at(cx(i), floor - lift).scale(1f, now, 1f), if (wonAt in 0f..t && s[i] == l.goal) c("#39d07a") else c("#39a9dc"), glow = 0.08f, shadow = false)
            g.s.draw(tank, g.at(cx(i), floor - lift).scale(1f, h, 1f), Pal.WHITE, glow = if (from == i || (hinted(hint) && (hint / 8 == i || hint % 8 == i))) pulse() else 0f)
            g.s.draw(rim, g.at(cx(i), floor - lift - h), c("#c98a52"))
            for (q in 1 until l.cap[i]) g.s.draw(tick, g.at(cx(i) + 0.55f, floor - lift - q * unit, 0.62f), if (q == l.goal) c("#e2483a") else c("#6a4a34"), shadow = false) }
        // what runs from one to the other
        if (run && last >= 0) { val a = last / 8; val b = last % 8; val x = lerp(cx(a), cx(b), 0.5f); for (q in 0..5) { val f = (t * 2.2f + q / 6f) % 1f; g.s.draw(dropM, g.at(lerp(cx(a), cx(b), f), (if (b == 7) 4f else floor - l.cap[b] * unit) - 0.4f - 0.9f * sin(f * 3.1416f) + (if (x > 99f) 1f else 0f), 0.6f), c("#6fd0f2"), glow = 0.2f, shadow = false) } }
        g.s.flush()
        g.label("النهر", 1.25f, 6.05f, 1.2f, 0.34f)
        for (i in l.cap.indices) g.label("${s[i]} / ${l.cap[i]}", cx(i), floor + 0.42f, 1f, 0.4f)
    }
    private val land0 = Geo().run { paint(c("#8fbf5e")).surface(0.1f).box(2.4f + W / 2 + 3f, -10.25f, -3f, W + 6f, 10f, 4.4f, 0f, 0.1f, 2); paint(c("#b98e62")).box(2.45f + W / 2 + 3f, -10.45f, -2.9f, W + 6f, 10f, 4.45f, 0f, 0.05f, 1); for (i in 0..4) { paint(c(if (i % 2 == 0) "#a5cf86" else "#b9dba0")).surface(0f).ball(2f + i % 3 * 0.4f, -1f + i * (W + 2f) / 4f, -6.2f, -6f, 24) }; keep() }
    private val wheel = Geo().run { paint(c("#8a5a32")).surface(0.35f, 0f, 1f).nut(Geo.poly(32, 1.5f), 1.3f, -0.1f, 0.2f, 0.03f, 1); for (i in 0..5) put(Matrix4().rotate(Vector3.Z, i * 30f)).box(0f, 0f, -0.06f, 2.8f, 0.1f, 0.12f, 0f, 0.02f, 1).home(); paint(c("#c07f43")); for (i in 0..11) put(Matrix4().rotate(Vector3.Z, i * 30f).translate(1.5f, 0f, 0f)).box(0f, 0f, -0.2f, 0.24f, 0.34f, 0.4f, 0.03f, 0.03f, 1).home(); paint(c("#e2b65c")).surface(0.7f, 0.5f).lathe(floatArrayOf(0.22f, -0.12f, 0.22f, 0.14f, 0.1f, 0.2f, 0f, 0.2f), 18); keep() }
    private val post = Geo().run { paint(c("#b9ad98")).surface(0.1f); for (e in intArrayOf(-1, 1)) put(Matrix4().translate(e * 0.55f, -1.15f, -0.45f).rotate(Vector3.Z, e * 22f)).box(0f, 0f, -0.1f, 0.24f, 2.7f, 0.2f, 0f, 0.03f, 1).home(); keep() }
    private val wave = Geo().run { paint(Color.WHITE, 1f).surface(0.9f).box(-0.6f, -6f, 0f, 6f, 12f, 0.05f, 0.1f, 0.02f, 1); keep() }
    /** A basin of glass and clay, one unit high. */
    private val tank = Geo().run { paint(c("#d9a06a")).surface(0.3f).box(0f, 0.01f, -0.65f, 1.5f, 0.02f, 1.3f, 0f, 0f, 0); for (e in intArrayOf(-1, 1)) box(e * 0.72f, 0.5f, -0.65f, 0.1f, 1f, 1.3f, 0f, 0.02f, 1); box(0f, 0.5f, -0.68f, 1.5f, 1f, 0.08f, 0f, 0.01f, 1); keep() }
    private val rim = Geo().run { paint(Color.WHITE, 1f).surface(0.4f); for (e in intArrayOf(-1, 1)) box(e * 0.72f, 0f, -0.68f, 0.2f, 0.12f, 1.4f, 0.02f, 0.03f, 1); keep() }
    private val water = Geo().run { paint(Color.WHITE, 1f).surface(0.95f).box(0f, 0.5f, -0.6f, 1.36f, 1f, 1.15f, 0f, 0f, 0); paint(Color.WHITE, 0.75f).box(0f, 0.97f, -0.58f, 1.34f, 0.05f, 1.14f, 0f, 0f, 0); keep() }
    private val tick = Geo().run { paint(Color.WHITE, 1f).surface(0.2f).box(0f, 0f, 0f, 0.26f, 0.05f, 0.03f, 0f, 0f, 0); keep() }
    private val dropM = Geo().run { paint(Color.WHITE, 1f).surface(0.95f).ball(0.12f, seg = 12); keep() }
}

/** The fishermen's net, mended with one thread. */
internal class NetsView(api: GameApi, private val l: NetsLand) : LandView(api, l) {
    override val W = l.w * 1.25f + 0.4f
    override val H = l.h * 1.25f + 0.4f
    override val tilt = 14f
    override val sky = "#2f8fae" to "#123f56"
    override val pace = 0.16f
    override val tip = "مرر الخيط على كل الفتحات مرة واحدة"
    override val done = "عادت الشبكة كاملة."
    override fun state() = "خيوط باقية: " + (l.edges.size - maxOf(0, s.size - 1))
    private fun px(k: Int) = (k % l.w + 0.5f) * 1.25f + 0.2f
    private fun py(k: Int) = (k / l.w + 0.5f) * 1.25f + 0.2f
    private var held = false
    private fun knot(x: Float, y: Float, r: Float) = l.knots.minByOrNull { hypot(px(it) - x, py(it) - y) }!!.takeIf { hypot(px(it) - x, py(it) - y) < r }
    override fun press(x: Float, y: Float) { held = true; val k = knot(x, y, 0.5f) ?: return; if (s.isEmpty() || s.last() != k) make(k) { api.sfx.tick() } }
    override fun drag(x: Float, y: Float) { if (!held) return; val k = knot(x, y, 0.34f) ?: return; if (s.isNotEmpty() && s.last() != k && game.land.step(s, k) != null) make(k) { api.sfx.tick() } }
    private fun rope(g: Stage, a: Float, b: Float, x: Float, y: Float, col: Color, thick: Float, z: Float, glow: Float = 0f) { val d = hypot(x - a, y - b); g.s.draw(thread, g.at((a + x) / 2, (b + y) / 2, z).rotate(Vector3.Z, Math.toDegrees(atan2(-(y - b), x - a).toDouble()).toFloat()).scale(d, thick, thick), col, glow = glow, shadow = z > 0.1f) }
    override fun scene(g: Stage, dt: Float) {
        g.s.draw(deck, g.base, Pal.WHITE, shadow = false)
        val sewn = l.sewn(s)
        for (e in l.edges) if ((minOf(e[0], e[1]) * 100 + maxOf(e[0], e[1])) !in sewn) rope(g, px(e[0]), py(e[0]), px(e[1]), py(e[1]), c("#e9dcc0"), 0.55f, 0.04f)
        for (i in 1 until s.size) { val k = if (i == s.size - 1 && s.size > prev.size) going() else 1f; rope(g, px(s[i - 1]), py(s[i - 1]), lerp(px(s[i - 1]), px(s[i]), k), lerp(py(s[i - 1]), py(s[i]), k), mix(c("#f2732e"), c("#ffc93c"), i.toFloat() / l.edges.size), 1.5f, 0.13f, if (wonAt in 0f..t) 0.3f else 0.05f) }
        for (k in l.knots) { val on = s.isNotEmpty() && s.last() == k; val can = s.isNotEmpty() && !on && k != s.getOrNull(s.size - 2) && l.step(s, k) != null && s.size > 1
            val h = hinted(k); val q = if (h) 1.4f + 0.2f * sin(t * 8f) else if (on) 1.35f else if (can) 1.12f else 0.9f; g.s.draw(bead, g.at(px(k), py(k), 0.14f).scale(q, q, q), if (h) c("#39d07a") else if (on) c("#ff5a3c") else if (can) c("#ffe08a") else c("#c98a52"), glow = if (h) pulse() else if (on) 0.25f else 0f) }
        g.s.flush()
    }
    private val deck = Geo().run { for (i in 0..(W / 0.7f).toInt() + 3) { paint(c(if (i % 2 == 0) "#8a6a4e" else "#7d5f45")).surface(0.15f, 0f, 1f).box(-0.9f + i * 0.7f, -H / 2, -0.15f, 0.67f, H + 12f, 0.1f, 0f, 0.02f, 1) }; keep() }
    private val thread = Geo().run { put(Matrix4().rotate(Vector3.Y, 90f)).paint(Color.WHITE, 1f).surface(0.3f).lathe(floatArrayOf(0.045f, -0.5f, 0.045f, 0.5f), 10); paint(Color.WHITE, 0.7f); for (i in 0..7) lathe(floatArrayOf(0.046f, -0.47f + i * 0.125f, 0.052f, -0.45f + i * 0.125f, 0.046f, -0.42f + i * 0.125f), 10); home(); keep() }
    private val bead = Geo().run { paint(Color.WHITE, 1f).surface(0.6f).ball(0.16f, seg = 18); keep() }
}

/** The mud towers of Shibam. */
internal class ShibamView(api: GameApi, private val l: ShibamLand) : LandView(api, l) {
    private val n = l.n
    override val W = n + 1.5f
    override val H = n + 1.9f
    override val tilt = 28f
    override val high = 1.2f
    override val sky = "#e9b478" to "#8a5238"
    override val tip = "الرقم عند الطرف: كم برجًا يُرى من هناك"
    override val done = "قامت أبراج شبام."
    override fun state() = "أبراج باقية: " + s.count { it < 0 }
    override fun choices() = (n downTo 1).toList()
    override fun tap(x: Float, y: Float) { val cx = (x - 0.75f).toInt(); val cy = (y - 1.15f).toInt(); if (x < 0.75f || y < 1.15f || cx >= n || cy >= n) return; val i = cy * n + cx; if (s[i] >= 0) return
        if (sel < 0) { api.toast("اختر ارتفاع البرج من الأسفل أولًا.", 1.6f); return }; make(i * 32 + sel) }
    override fun scene(g: Stage, dt: Float) {
        g.s.draw(ground, g.base, Pal.WHITE, shadow = false)
        for (i in s.indices) { val x = i % n + 1.25f; val y = i / n + 1.65f
            if (s[i] < 0) { val bad = badMove / 32 == i && t - badAt < 0.5f; g.s.draw(plot, g.at(x, y), if (bad) c("#e2483a") else c("#f6dcae"), glow = if (bad) 0.3f else 0f, shadow = false); continue }
            val up = if (last / 32 == i) going(0.5f) else 1f
            g.s.draw(tower[s[i] - 1], g.at(x, y).scale(1f, 1f, maxOf(0.03f, up)), Pal.WHITE, glow = if (wonAt in 0f..t) 0.25f * maxOf(0f, sin((t - wonAt) * 7f - i % n - i / n)) else 0f) }
        g.s.flush()
        for (i in s.indices) if (s[i] >= 0) g.label("${s[i]}", i % n + 1.25f, i / n + 1.65f, s[i] * FLOOR * (if (last / 32 == i) going(0.5f) else 1f) + 0.06f, 0.3f, c("#5a3a22"), null)
        for (i in 0 until n) { fun tell(v: Int, x: Float, y: Float) { if (v > 0) g.label("$v", x, y, 0f, 0.46f, Pal.hex("#fff3d6")) }; tell(l.see[0][i], i + 1.25f, 0.36f); tell(l.see[2][i], i + 1.25f, n + 1.54f); tell(l.see[3][i], 0.36f, i + 1.65f); tell(l.see[1][i], n + 1.14f, i + 1.65f) }
    }
    private val ground = Geo().run { paint(c("#c9935c")).surface(0.05f).box(W / 2, -n / 2f - 1.15f, -0.3f, n + 0.1f, n + 0.1f, 0.28f, 0.05f, 0.04f, 2); keep() }
    private val plot = Geo().run { paint(Color.WHITE, 1f).surface(0.1f).box(0f, 0f, -0.05f, 0.88f, 0.88f, 0.06f, 0.05f, 0.015f, 1); paint(Color.WHITE, 0.75f).ring(Geo.round(0f, 0f, 0.7f, 0.7f, 0.05f, 4), Geo.round(0f, 0f, 0.6f, 0.6f, 0.04f, 4), 0.01f, 0.03f); keep() }
    private val tower = (1..n).map { f -> Geo().run { val h = f * FLOOR
        paint(c("#c8955e")).surface(0.1f); val a = 0.4f; val b = 0.33f
        for (q in 0..3) { put(Matrix4().rotate(Vector3.Z, q * 90f)); val d = a - b; val v = vert(-a, -a, 0f, 0f, -1f, 0.1f); val w = vert(a, -a, 0f, 0f, -1f, 0.1f); val x = vert(b, -b, h, 0f, -1f, 0.1f); val y = vert(-b, -b, h, 0f, -1f, 0.1f); face(v, w, x, y); if (d < 0) continue
            for (r in 0 until f) for (i in -1..1) { val z = r * FLOOR + 0.06f; val out = a - (a - b) * (z / h); paint(c("#5a3420")).box(i * 0.2f, -out + 0.01f, z, 0.08f, 0.05f, 0.12f, 0f, 0f, 0); paint(c("#f6ecd6")).box(i * 0.2f, -out + 0.012f, z + 0.12f, 0.12f, 0.055f, 0.03f, 0f, 0f, 0) }; paint(c("#c8955e")) }
        home(); paint(c("#f8f0e0")).surface(0.2f).box(0f, 0f, h - 0.1f, b * 2.06f, b * 2.06f, 0.1f, 0.02f, 0.02f, 1); paint(c("#f8f0e0")); for (e in 0..3) put(Matrix4().rotate(Vector3.Z, e * 90f)).box(0f, -b + 0.03f, h, b * 2f, 0.06f, 0.06f, 0f, 0.01f, 1).home(); keep() } }
    companion object { private const val FLOOR = 0.26f }
}
