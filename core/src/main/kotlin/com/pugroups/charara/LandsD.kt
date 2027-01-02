package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Mesh
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.Vector3
import com.pugroups.charara.logic.BalloonsLive
import com.pugroups.charara.logic.DhowsLive
import com.pugroups.charara.logic.DrumsLive
import com.pugroups.charara.logic.HelixLive
import com.pugroups.charara.logic.KitesLive
import com.pugroups.charara.logic.Live
import com.pugroups.charara.logic.NilesLive
import com.pugroups.charara.logic.SkyLive
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** What the games against the clock share. They wait for the first touch; a hint makes time go slowly for a while. */
internal abstract class LiveView<G : Live>(protected val api: GameApi, private val fresh: (Int) -> G) : GameView() {
    protected var game: G = fresh(0)
    protected var t = 0f
    private var tries = 0
    private var rest = 0f
    private var hints = 0
    private var slow = 0f
    protected var on = false
    protected var over = false
    private var finishAt = -1f
    protected var wonAt = -1f
    private var lives = 3
    private var score = 0
    private var auto = false
    protected val bits = Bits()

    abstract val W: Float
    abstract val H: Float
    open val tilt = 20f
    open val high = 0.5f
    open val sky = "#3a5068" to "#141c28"
    abstract val tip: String
    abstract fun state(): String
    abstract val done: String
    abstract fun scene(g: Stage, dt: Float)
    /** The finger, in units of the board; `down`: it has just come down. */
    open fun touch(ui: Ui, x: Float, y: Float, down: Boolean, held: Boolean) {}
    open fun gained(g: Stage) { api.sfx.tick() }

    init { api.title(api.level.name); api.enableHint(true) }
    private fun restart() { game = fresh(++tries); over = false; on = false; finishAt = -1f; wonAt = -1f; lives = 3; score = 0; slow = 0f; begin(); api.sfx.swap() }
    open fun begin() {}
    override fun hint(): Boolean { if (over) return false; slow = 8f; hints++; api.toast("تباطأ الوقت قليلًا.", 1.8f); api.sfx.chime(); return true }
    override fun hintLeft(): Int = if (slow > 0f) slow.toInt() + 1 else 0
    override fun demo(stage: Int) { on = true; auto = true }

    override fun draw(ui: Ui, dt: Float, top: Float) {
        t += dt
        if (finishAt in 0f..t) { finishAt = -1f; if (game.won) api.win(if (game.lives == 3 && hints == 0) 3 else if (game.lives >= 2) 2 else 1, done) else api.lose("انتهت المحاولات الثلاث.") }
        api.pill("المحاولات " + maxOf(0, game.lives))
        val barH = 108f; val areaH = ui.h - barH - top
        ui.gradV(-ui.ox, top, ui.w, ui.h - top, c(sky.first), c(sky.second))
        val u = minOf(690f / W, areaH * 0.98f / H); val so = ui.solid; val x0 = Ui.DW / 2f - W * u / 2f
        so.board(-ui.ox, top, ui.w, areaH, x0, 0f, x0 + W * u, H * u, tilt, high * u)
        val g = Stage(ui, so, x0, u, Matrix4().translate(x0, 0f, 0f).scale(u, u, u))
        val p = ui.ptr; val inside = p.downY > top && p.downY < top + areaH
        if (ui.enabled && !over) {
            val f = so.pick(p.x, p.y, 0f); val down = p.pressed && inside
            if (down && !on) { on = true; api.sfx.chime() }
            touch(ui, (f.x - x0) / u, f.y / u, down, p.down && inside)
            if (on) { slow = maxOf(0f, slow - dt); rest = minOf(0.1f, rest + dt * (if (slow > 0f) 0.5f else 1f)); while (rest >= STEP) { rest -= STEP; if (auto) game.bot(); game.tick(STEP) } }
            if (game.score > score) { score = game.score; gained(g) }
            if (game.lives < lives) { lives = game.lives; api.sfx.jam() }
            if (game.won) { over = true; wonAt = t; finishAt = t + 2f; api.sfx.win() } else if (game.lost) { over = true; finishAt = t + 1.3f }
        }
        scene(g, dt)
        bits.draw(ui, dt)
        if (wonAt in 0f..t && t - wonAt < 1.5f && (t * 9f).toInt() != ((t - dt) * 9f).toInt()) bits.burst(Ui.DW / 2f + sin(t * 31f) * 250f, top + areaH * (0.4f + 0.2f * sin(t * 17f)), if ((t * 9f).toInt() % 2 == 0) Pal.GOLD else c("#39d07a"), 9, 260f, 8f)
        // how far it is
        val w = 420f; val k = game.score / game.goal.toFloat(); ui.rrect(Ui.DW / 2f - w / 2f, top + 18f, w, 22f, 11f, c("#101a24"), 0.6f); if (k > 0.02f) ui.rrect(Ui.DW / 2f - w / 2f + 3f, top + 21f, (w - 6f) * k, 16f, 8f, Pal.GOLD); ui.text("${game.score} / ${game.goal}", Ui.DW / 2f, top + 60f, 26f, Pal.WHITE, Al.C, Fonts.BOLD)
        if (!on && !over) { ui.rrect(Ui.DW / 2f - 190f, top + areaH * 0.5f - 42f, 380f, 84f, 42f, c("#101a24"), 0.72f); ui.text("المس لتبدأ", Ui.DW / 2f, top + areaH * 0.5f, 38f, Pal.GOLD, Al.C, Fonts.BOLD, 0.7f + 0.3f * sin(t * 5f)) }
        if (game.time - game.hurtAt < 0.35f) ui.rect(-ui.ox, top, ui.w, areaH, c("#e2301e"), 0.28f * (1f - (game.time - game.hurtAt) / 0.35f))
        val yy = ui.h - barH; ui.rect(-ui.ox, yy, ui.w, barH, Pal.PANEL); ui.rect(-ui.ox, yy, ui.w, 2f, Pal.LINE)
        if (ui.button(24f, yy + 14f, 200f, 80f, "من جديد", false, !over, icon = "restart")) restart()
        ui.text(state(), 696f, yy + 36f, 26f, Pal.INK, Al.R, Fonts.MED); val q = minOf(23f, 23f * 450f / maxOf(1f, ui.textW(tip, 23f, Fonts.MED))); ui.text(tip, 696f, yy + 74f, q, Pal.MUTED, Al.R, Fonts.MED)
    }
    /** It blinks for a moment after a life was lost. */
    protected fun blink() = game.time - game.hurtAt < 1.2f && (t * 12f).toInt() % 2 == 0

    private val all = ArrayList<Mesh>()
    protected fun Geo.keep(): Mesh = mesh().also { all.add(it) }
    override fun dispose() { for (x in all) x.dispose(); all.clear() }
    protected fun c(s: String): Color = Pal.hex(s)
    protected fun lerp(a: Float, b: Float, k: Float) = a + (b - a) * k
    companion object { const val STEP = 1f / 120f }
}

/** The winding tower of Babel. */
internal class HelixView(api: GameApi, k: Int, seed: Int) : LiveView<HelixLive>(api, { HelixLive(k, seed + it) }) {
    override val W = 5.4f
    override val H = 8.2f
    override val tilt = -24f
    override val high = 0f
    override val sky = "#e8b070" to "#7a4630"
    override val tip = "اسحب لتدير البرج، واحذر الأجزاء الحمراء"
    override val done = "نزلت الكرة إلى قاعدة البرج."
    override fun state() = "طوابق باقية: " + (game.goal - game.score)
    private var px = 0f
    private var deep = 0f
    override fun begin() { deep = 0f }
    override fun touch(ui: Ui, x: Float, y: Float, down: Boolean, held: Boolean) { if (down) px = ui.ptr.x; if (held) { game.turn += (ui.ptr.x - px) * 0.55f; px = ui.ptr.x } }
    override fun gained(g: Stage) { api.sfx.lift() }
    override fun scene(g: Stage, dt: Float) {
        deep += (game.score - deep) * minOf(1f, dt * 7f)
        val cx = W / 2; val y0 = 3.1f; fun up(y: Float) = g.at(cx, y).rotate(Vector3.X, -90f)
        g.s.draw(core, up(H + 3f), Pal.WHITE)
        for (i in maxOf(0, game.score - 2)..minOf(game.goal, game.score + 6)) { val y = y0 + (i - deep) * FLOOR; if (i == game.goal) { g.s.draw(base, up(y), Pal.WHITE); continue }
            // the middle of a part lies towards the eye when its angle is 0: along -y of the lathe
            val flat = if (i < game.score) 0.35f * minOf(1f, deep - i + 0.3f) else 0f
            g.s.draw(ring, up(y - flat * 2f).rotate(Vector3.Z, game.gap[i] + game.turn - 90f), if (i % 2 == 0) c("#d9a25c") else c("#c98a48"), alpha = if (i < game.score) 0.35f else 1f, shadow = i >= game.score)
            for (h in game.hot[i]) g.s.draw(hotM, up(y - 0.012f).rotate(Vector3.Z, h.first + game.turn - 90f), c("#f2401e"), alpha = if (i < game.score) 0.3f else 1f, glow = 0.25f + 0.15f * sin(t * 5f), shadow = false) }
        if (!blink()) { val fall = (game.score - deep) * FLOOR; val sq = if (game.time - game.bounced < 0.12f) 0.8f else 1f; g.s.draw(ball, g.at(cx, y0 - game.y * 0.95f - 0.2f + fall, R - 0.42f).scale(1f / sq, sq, 1f), c("#2f8fe0"), glow = 0.1f) }
        g.s.flush()
    }
    private fun sector(a: Float, b: Float, r0: Float, r1: Float, h: Float): Geo.() -> Unit = { lathe(floatArrayOf(r0, -h, r1, -h, r1, 0f, r0, 0f), maxOf(3, ((b - a) / 7f).toInt()), a, b - a); for (e in 0..1) { val q = Math.toRadians((if (e == 0) a else b).toDouble()); val x = cos(q).toFloat(); val y = sin(q).toFloat(); val nx = if (e == 0) y else -y; val ny = if (e == 0) -x else x; val i = vert(x * r0, y * r0, -h, nx, ny, 0f); val j = vert(x * r1, y * r1, -h, nx, ny, 0f); val m = vert(x * r1, y * r1, 0f, nx, ny, 0f); val n = vert(x * r0, y * r0, 0f, nx, ny, 0f); if (e == 0) face(i, j, m, n) else face(j, i, n, m) } }
    private val ring = Geo().run { paint(Color.WHITE, 1f).surface(0.2f); val w = game.wide / 2f; sector(w, 360f - w, 0.8f, R, 0.24f)(this); paint(Color.WHITE, 0.72f); for (i in 0..((360f - 2 * w) / 15f).toInt() - 1) { val a = w + 7f + i * 15f; put(Matrix4().rotate(Vector3.Z, a)).box(R, 0f, -0.2f, 0.03f, 0.2f, 0.16f, 0f, 0f, 0).home() }; keep() }
    private val hotM = Geo().run { paint(Color.WHITE, 1f).surface(0.5f); val w = (34f + 6f * api.level.ref) / 2f; sector(-w, w, 0.82f, R + 0.02f, 0.2f)(this); keep() }
    private val core = Geo().run { paint(c("#b9784a")).surface(0.1f).lathe(floatArrayOf(0.85f, 0f, 0.8f, 16f, 0f, 16f), 30); paint(c("#8f5632")); for (i in 0..59) { val a = i * 24f; put(Matrix4().rotate(Vector3.Z, a).translate(0.82f, 0f, i * 0.26f)).box(0f, 0f, 0f, 0.08f, 0.38f, 0.1f, 0f, 0.02f, 1).home() }; keep() }
    private val base = Geo().run { paint(c("#8fbf5e")).surface(0.1f).lathe(floatArrayOf(R + 0.6f, -0.5f, R + 0.5f, 0f, 0f, 0f), 40); keep() }
    private val ball = Geo().run { paint(Color.WHITE, 1f).surface(0.95f).ball(0.24f, seg = 22); keep() }
    companion object { private const val FLOOR = 1.25f; private const val R = 1.95f }
}

/** Where the Blue Nile meets the White. */
internal class NilesView(api: GameApi, k: Int, seed: Int) : LiveView<NilesLive>(api, { NilesLive(k, seed + it) }) {
    private val n = k + 2
    override val W = n * 1.7f + 0.6f
    override val H = NilesLive.GATE + (n - 2) * NilesLive.GAP + 3.9f
    override val tilt = 24f
    override val sky = "#8fc06a" to "#5a8a44"
    override val tip = "المس البوابات لتوجه كل قارب إلى مرفئه"
    override val done = "وصلت القوارب كلها إلى مرافئها."
    override fun state() = "قوارب باقية: " + (game.goal - game.score)
    private fun hx(h: Int) = 1.15f + h * 1.7f
    private fun gy(j: Int) = NilesLive.GATE + j * NilesLive.GAP + 0.3f
    private fun gx(j: Int) = hx(j) + 0.85f
    private val foot = H - 1.3f
    override fun touch(ui: Ui, x: Float, y: Float, down: Boolean, held: Boolean) { if (!down) return; val j = (0 until n - 1).minByOrNull { hypot(gx(it) - x, gy(it) - y) }!!; if (hypot(gx(j) - x, gy(j) - y) < 1f) { game.tap(j); api.sfx.tick() } }
    override fun gained(g: Stage) { api.sfx.chime(); val q = g.on(hx(game.right), foot); bits.burst(q.x, q.y, BOATS[game.right], 12, 200f, 7f) }
    /** Where a boat is on its way. */
    private fun place(b: NilesLive.Boat): Triple<Float, Float, Float> { val y = b.at + 0.3f; val g0 = gx(0)
        if (b.goes < 0) { val j = b.gate; if (j == 0) return Triple(g0, y, 0f); val f = ((b.at - NilesLive.GATE - (j - 1) * NilesLive.GAP) / NilesLive.GAP).coerceIn(0f, 1f); return Triple(lerp(gx(j - 1), gx(j), f), y, 42f) }
        val j = minOf(b.goes, n - 2); val f = ((b.at - NilesLive.GATE - j * NilesLive.GAP) / 1.1f).coerceIn(0f, 1f); return Triple(lerp(gx(j), hx(b.goes), f), y, if (f < 1f) (if (hx(b.goes) > gx(j)) 38f else -38f) else 0f) }
    override fun scene(g: Stage, dt: Float) {
        g.s.draw(land, g.base, Pal.WHITE)
        for (i in 0..13) { val y = (i * 0.9f + t * 0.5f) % (H + 1f) - 0.5f; val x = if (y < gy(0)) gx(0) else hx(i % n); g.s.draw(ripple, g.at(x + 0.15f * sin(i * 3f), y, 0.01f), c("#a9e2f2"), alpha = 0.5f, shadow = false) }
        for (h in 0 until n) g.s.draw(pier, g.at(hx(h), foot + 0.55f), BOATS[h], glow = if (game.right == h && game.time - game.rightAt < 0.5f) 0.4f else 0f)
        for (j in 0 until n - 1) g.s.draw(gate, g.at(gx(j), gy(j), 0.05f).rotate(Vector3.Z, if (game.open[j]) 40f else -40f), c("#f2c75a"), glow = 0.08f)
        for (b in game.boats) { val (x, y, a) = place(b); b.side += (a - b.side) * minOf(1f, dt * 8f); g.s.draw(boat, g.at(x, y, 0.05f + 0.02f * sin(t * 3f + b.at)).rotate(Vector3.Z, b.side), BOATS[b.color]) }
        g.s.flush()
    }
    private val land = Geo().run { paint(c("#4f8a3a")).surface(0.05f).flat(Geo.round(W / 2, -H / 2, W + 9f, H + 16f, 0f, 0), -0.1f); for (i in 0..26) { val x = (i * 41 % 97) / 97f * (W + 3f) - 1.5f; val y = -(i * 59 % 89) / 89f * H; paint(c("#3f7a34")).surface(0.1f).ball(0.2f, x, y, -0.05f, 10) }; paint(c("#2f93c0")).surface(0.95f)
        fun run(a: Float, b: Float, x: Float, y: Float) { val d = hypot(x - a, y - b); put(Matrix4().translate((a + x) / 2, -(b + y) / 2, 0f).rotate(Vector3.Z, Math.toDegrees(kotlin.math.atan2(-(y - b), x - a).toDouble()).toFloat())).box(0f, 0f, -0.08f, d, 1f, 0.06f, 0f, 0f, 0).home(); for ((p, q) in listOf(a to b, x to y)) put(p, -q, -0.08f).lathe(floatArrayOf(0.5f, 0f, 0.5f, 0.06f, 0f, 0.06f), 20).home() }
        run(gx(0), -6f, gx(0), gy(0)); for (j in 0 until n - 1) { run(gx(j), gy(j), hx(j), gy(j) + 1.1f); run(hx(j), gy(j) + 1.1f, hx(j), H + 6f); if (j < n - 2) run(gx(j), gy(j), gx(j + 1), gy(j + 1)) else { run(gx(j), gy(j), hx(j + 1), gy(j) + 1.1f); run(hx(j + 1), gy(j) + 1.1f, hx(j + 1), H + 6f) } }; keep() }
    private val ripple = Geo().run { paint(Color.WHITE, 1f).surface(0.9f).box(0f, 0f, 0f, 0.34f, 0.05f, 0.015f, 0.02f, 0f, 1); keep() }
    private val pier = Geo().run { paint(Color.WHITE, 1f).surface(0.4f).box(0f, 0f, 0f, 1.3f, 0.5f, 0.2f, 0.08f, 0.05f, 2); paint(c("#8a5a32")).surface(0.3f, 0f, 1f); for (e in intArrayOf(-1, 1)) box(e * 0.56f, 0.35f, -0.05f, 0.14f, 0.9f, 0.3f, 0.05f, 0.03f, 1); keep() }
    private val gate = Geo().run { paint(Color.WHITE, 1f).surface(0.7f, 0.3f).box(0f, -0.3f, 0f, 0.14f, 0.9f, 0.26f, 0.05f, 0.04f, 2); paint(c("#8a5a32")).lathe(floatArrayOf(0.26f, 0f, 0.26f, 0.3f, 0.18f, 0.36f, 0f, 0.36f), 20); keep() }
    private val boat = Geo().run { val o = floatArrayOf(-0.2f, 0.42f, -0.27f, 0f, -0.16f, -0.36f, 0f, -0.56f, 0.16f, -0.36f, 0.27f, 0f, 0.2f, 0.42f); paint(Color.WHITE, 1f).surface(0.5f).slab(o, 0f, 0.2f, 0.05f, 2); paint(c("#f6ecd6")).surface(0.2f).put(0f, 0.05f, 0.2f).slab(floatArrayOf(-0.13f, -0.2f, 0.13f, -0.2f, 0.13f, 0.24f, -0.13f, 0.24f), 0f, 0.05f, 0.01f, 1).home(); paint(Color.WHITE, 1f); put(Matrix4().translate(0f, 0.02f, 0.25f).rotate(Vector3.X, 90f)).slab(floatArrayOf(-0.02f, 0f, 0.3f, 0.06f, -0.02f, 0.62f), 0f, 0.02f, 0f, 0, bottom = true).home(); keep() }
    companion object { internal val BOATS = listOf("#2f6fd9", "#f4f0e6", "#e0752a", "#3fa35a").map { Pal.hex(it) } }
}

/** A race of dhows before Doha. */
internal class DhowsView(api: GameApi, k: Int, seed: Int) : LiveView<DhowsLive>(api, { DhowsLive(k, seed + it) }) {
    override val W = 4.6f
    override val H = 8.4f
    override val tilt = 46f
    override val high = 0.6f
    override val sky = "#9fdcf0" to "#1f8fb0"
    override val tip = "المس يمين القارب أو يساره ليغير مساره"
    override val done = "وصل محملك أولًا."
    override fun state() = if (game.wind > 0f) "ريح قوية!" else "أعلام الريح: ${game.flags}"
    private var px = 0f; private var used = false
    override fun touch(ui: Ui, x: Float, y: Float, down: Boolean, held: Boolean) { val p = ui.ptr; if (down) { px = p.x; used = false }; if (held && !used && abs(p.x - px) > 46f) { game.steer(if (p.x > px) 1 else -1); used = true; api.sfx.tick() }; if (p.tap && !used && p.tapY < ui.h - 108f && p.tapY > 110f) { game.steer(if (x > bx()) 1 else -1); api.sfx.tick() } }
    private fun bx() = W / 2 + (game.x - 1f) * 1.45f
    override fun gained(g: Stage) { }
    override fun scene(g: Stage, dt: Float) {
        g.s.draw(sea, g.base, Pal.WHITE, shadow = false); val by = H - 1.5f
        for (i in 0..23) { val y = ((i * 0.83f + game.way) % 20f) - 8f; g.s.draw(foam, g.at((i * 37 % 29) / 29f * (W + 3f) - 1.5f, y, 0f), c("#d6f4fa"), alpha = 0.6f, shadow = false) }
        for (r in maxOf(0, game.score - 1) until minOf(game.goal, game.score + 7)) { val y = by - ((r + 1) * DhowsLive.ROW + 2f - game.way); if (y > H + 2f) continue
            for (l in 0..2) { val x = W / 2 + (l - 1) * 1.45f; when (game.rows[r][l]) { 1 -> g.s.draw(rock[(r + l) % 2], g.at(x, y), Pal.WHITE); 2 -> if (r >= game.score) { g.s.draw(buoy, g.at(x, y, 0.06f * sin(t * 3f + r)), Pal.WHITE); g.s.draw(flag, g.at(x, y, 0.5f).rotate(Vector3.Z, 10f * sin(t * 6f)), c("#ffc93c"), glow = 0.2f) } } } }
        val fy = by - (game.goal * DhowsLive.ROW + 3.4f - game.way); if (fy > -12f) g.s.draw(finish, g.at(W / 2, fy), Pal.WHITE)
        if (!blink()) { val lean = (game.lane - game.x) * 22f; val m = g.at(bx(), by, 0.05f + 0.05f * sin(t * 4f)).rotate(Vector3.Z, -lean).rotate(Vector3.Y, lean * 0.6f).rotate(Vector3.X, 2f * sin(t * 3f)); g.s.draw(dhow, m, Pal.WHITE, glow = if (game.wind > 0f) 0.15f else 0f) }
        for (i in 0..5) { val f = (t * 1.6f + i / 6f) % 1f; val e = if (i % 2 == 0) -1 else 1; if (on) g.s.draw(foam, g.at(bx() + e * (0.3f + f * 0.5f), by + 0.5f + f * 1.3f, 0.02f), Pal.WHITE, alpha = 0.7f * (1f - f), shadow = false) }
        g.s.flush()
    }
    private val sea = Geo().run { paint(c("#1f8fb5")).surface(0.95f).flat(Geo.round(W / 2, -H / 2, W + 16f, H + 36f, 0f, 0), -0.05f); paint(c("#57b8d4")).surface(0.8f); for (e in intArrayOf(-1, 1)) for (i in 0..13) box(W / 2 + e * 0.725f, 8f - i * 1.6f, -0.05f, 0.04f, 0.7f, 0.015f, 0f, 0f, 0); keep() }
    private val foam = Geo().run { paint(Color.WHITE, 1f).surface(0.3f).box(0f, 0f, 0f, 0.3f, 0.06f, 0.02f, 0.02f, 0f, 1); keep() }
    private val rock = (0..1).map { v -> Geo().run { fun r(q: Float): FloatArray { return FloatArray(18) { i -> val a = i / 2 * 0.698f; val d = q * (0.88f + 0.2f * sin(i / 2 * 2.3f + v * 3f)); if (i % 2 == 0) cos(a) * d else sin(a) * d } }; paint(c("#6b5a4e")).surface(0.15f).slab(r(0.52f), -0.1f, 0.35f, 0.12f, 2, 0.99f); paint(c("#8a7664")).slab(r(0.34f), 0.2f, 0.32f, 0.12f, 2, 0.99f); paint(c("#eafaff")).surface(0.2f).lathe(floatArrayOf(0.6f, -0.04f, 0.58f, 0f, 0.48f, 0f), 20); keep() } }
    private val buoy = Geo().run { paint(c("#e0402e")).surface(0.7f).lathe(floatArrayOf(0.24f, -0.05f, 0.27f, 0.08f, 0.2f, 0.24f, 0.05f, 0.34f, 0.025f, 1.05f, 0f, 1.05f), 18); paint(c("#ffffff")).lathe(floatArrayOf(0.272f, 0.07f, 0.285f, 0.1f, 0.262f, 0.14f), 18); keep() }
    private val flag = Geo().run { paint(Color.WHITE, 1f).surface(0.4f); put(Matrix4().rotate(Vector3.X, 90f)).slab(floatArrayOf(0.03f, 0.12f, 0.5f, 0.32f, 0.03f, 0.52f), -0.01f, 0.02f, 0f, 0, bottom = true).home(); keep() }
    private val finish = Geo().run { for (e in intArrayOf(-1, 1)) { paint(c("#7a1f3a")).surface(0.5f).put(e * 2.2f, 0f, 0f).lathe(floatArrayOf(0.12f, -0.1f, 0.1f, 2.2f, 0.16f, 2.3f, 0f, 2.5f), 14).home() }; for (i in 0..8) { paint(c(if (i % 2 == 0) "#7a1f3a" else "#ffffff")).box(-2f + i * 0.5f, 0f, 1.7f, 0.5f, 0.06f, 0.45f, 0f, 0f, 0, true) }; keep() }
    private val dhow = Geo().run { val o = floatArrayOf(-0.3f, -0.62f, -0.36f, -0.1f, -0.2f, 0.55f, 0f, 0.98f, 0.2f, 0.55f, 0.36f, -0.1f, 0.3f, -0.62f); val o2 = floatArrayOf(-0.3f, -0.62f, 0.3f, -0.62f, 0.36f, -0.1f, 0.2f, 0.55f, 0f, 0.98f, -0.2f, 0.55f, -0.36f, -0.1f); if (o.size == o2.size) { paint(c("#8a5230")).surface(0.45f, 0f, 1f).slab(o2, -0.1f, 0.36f, 0.04f, 2) }; paint(c("#d9a860")).surface(0.4f, 0f, 1f).put(Matrix4().scale(0.86f, 0.86f, 1f)).slab(o2, 0.24f, 0.04f, 0f, 0).home(); paint(c("#6b3f20")).box(0f, -0.5f, 0.2f, 0.56f, 0.3f, 0.22f, 0.04f, 0.03f, 1); put(0f, 0.1f, 0.2f).lathe(floatArrayOf(0.04f, 0f, 0.03f, 1.5f, 0f, 1.5f), 10).home()
        // the big slanting sail
        paint(c("#fff8ea")).surface(0.15f, 0f, 0f, 0.35f); val n = 6; for (i in 0 until n) { val a = i / n.toFloat(); val b = (i + 1) / n.toFloat(); fun pt(u: Float, top: Boolean): FloatArray { val x = -0.75f + 1.5f * u; return if (top) floatArrayOf(x, 0.1f + 0.1f * sin(u * 3.14f), 0.55f + 1.25f * u) else floatArrayOf(x * 0.95f, 0.02f + 0.3f * sin(u * 3.14f), 0.42f + 0.25f * u) }; val p = pt(a, false); val q = pt(b, false); val r = pt(b, true); val s = pt(a, true); flatTri(p[0], p[1], p[2], r[0], r[1], r[2], q[0], q[1], q[2]); flatTri(p[0], p[1], p[2], s[0], s[1], s[2], r[0], r[1], r[2]); flatTri(p[0], p[1], p[2], q[0], q[1], q[2], r[0], r[1], r[2]); flatTri(p[0], p[1], p[2], r[0], r[1], r[2], s[0], s[1], s[2]) }
        paint(c("#6b3f20")).surface(0.4f); tube(floatArrayOf(-0.82f, 0f, 0.82f), floatArrayOf(0.1f, 0.2f, 0.1f), floatArrayOf(0.48f, 1.2f, 1.88f), 3, 0.03f, 8); keep() }
}

/** A tower that grows over the Emirates. */
internal class SkyView(api: GameApi, k: Int, seed: Int) : LiveView<SkyLive>(api, { SkyLive(k, seed + it) }) {
    override val W = 6.6f
    override val H = 9.6f
    override val tilt = 0f
    override val high = 0f
    override val sky = "#f0a878" to "#3a5a8a"
    override val tip = "المس لتضع الطابق فوق الذي تحته تمامًا"
    override val done = "اكتملت ناطحة السحاب."
    override fun state() = if (game.time - game.perfect < 1f) "مطابق تمامًا!" else "طوابق باقية: " + (game.goal - game.score)
    private var up = 0f
    override fun begin() { up = 0f }
    private var skip = true
    override fun touch(ui: Ui, x: Float, y: Float, down: Boolean, held: Boolean) { if (down) { if (skip) { skip = false; return }; game.drop() } }
    override fun gained(g: Stage) { if (game.time - game.perfect < 0.1f) { api.sfx.chime(); val q = g.on(W / 2, H * 0.56f); bits.burst(q.x, q.y, Pal.GOLD, 14, 240f, 7f) } else api.sfx.snap() }
    private fun tone(i: Int) = mix(mix(c("#2f9fc0"), c("#f2f6f8"), (i % 12) / 12f), c("#e0a850"), if (i % 6 == 0) 0.6f else 0f)
    override fun scene(g: Stage, dt: Float) {
        val n = game.floors.size; up += (n - up) * minOf(1f, dt * 5f)
        // seen over a corner from above
        val iso = g.at(W / 2, H * 0.6f).rotate(Vector3.X, 28f).rotate(Vector3.Y, 42f).translate(0f, -(up - 1f) * FH, 0f)
        fun slab(x: Float, y: Float, lv: Float, w: Float, d: Float) = Matrix4(iso).translate(x, lv * FH, y).scale(w, 1f, d)
        g.s.draw(city, Matrix4(iso), Pal.WHITE)
        for (i in maxOf(0, n - 14) until n) { val f = game.floors[i]; g.s.draw(floorM, slab(f.x, f.y, i.toFloat(), f.w, f.d), tone(i), glow = if (i == n - 1 && game.time - game.perfect < 0.4f) 0.4f else if (wonAt in 0f..t) 0.2f * maxOf(0f, sin((t - wonAt) * 8f - (n - i) * 0.5f)) else 0f) }
        if (!game.won && !game.lost) { val f = game.floors.last(); val p = game.swing; g.s.draw(floorM, slab(if (game.along) p else f.x, if (game.along) f.y else p, n.toFloat(), f.w, f.d), tone(n), glow = 0.08f) }
        for (q in game.scraps) { val a = game.time - q.at; if (a > 1.6f) continue; val f = a * a * 5f; g.s.draw(floorM, Matrix4(iso).translate(q.x + (if (q.along) q.side * a * 0.9f else 0f), q.level * FH - f, q.y + (if (q.along) 0f else q.side * a * 0.9f)).rotate(if (q.along) Vector3.Z else Vector3.X, (if (q.along) -1f else 1f) * q.side * a * 130f).scale(q.w, 1f, q.d), tone(q.level)) }
        g.s.flush()
    }
    private val floorM = Geo().run { paint(Color.WHITE, 1f).surface(0.8f, 0.1f).box(0f, 0f, -0.5f, 1f, FH * 0.98f, 1f, 0f, 0f, 0); put(Matrix4().rotate(Vector3.Y, -90f)).box(0f, 0f, -0.5f, 1f, FH * 0.98f, 1f, 0f, 0f, 0); put(Matrix4().rotate(Vector3.X, -90f)).box(0f, 0f, -FH * 0.49f, 1f, 1f, FH * 0.98f, 0f, 0f, 0); home(); paint(c("#1f3f58")).surface(0.95f, 0.2f); for (i in 0..5) { val x = -0.42f + i * 0.168f; box(x, 0f, 0.5f, 0.1f, FH * 0.5f, 0.002f, 0f, 0f, 0); put(Matrix4().rotate(Vector3.Y, -90f)).box(x, 0f, 0.5f, 0.1f, FH * 0.5f, 0.002f, 0f, 0f, 0).home() }; keep() }
    private val city = Geo().run { put(Matrix4().rotate(Vector3.X, -90f)).paint(c("#d9b98a")).surface(0.05f).flat(Geo.round(0f, 0f, 26f, 26f, 0f, 0), -0.25f); paint(c("#2f8fb0")).surface(0.95f).flat(Geo.round(8f, 3f, 7f, 26f, 0f, 0), -0.24f); home(); for (i in 0..15) { val a = i * 0.9f + 0.4f; val r = 3.6f + (i * 7 % 5) * 0.8f; val x = cos(a) * r; val z = sin(a) * r; if (x > 4f) continue; val h = 0.7f + (i * 11 % 7) * 0.4f; paint(c(listOf("#c9ced6", "#b8a890", "#8fa8b8", "#e0d4c0")[i % 4])).surface(0.5f); put(Matrix4().translate(x, -0.25f, z).rotate(Vector3.X, -90f)).box(0f, 0f, 0f, 0.8f, 0.8f, h, 0.05f, 0.04f, 1).home() }; keep() }
    companion object { private const val FH = 0.42f }
}

/** Balloons among the chimneys of Cappadocia. */
internal class BalloonsView(api: GameApi, k: Int, seed: Int) : LiveView<BalloonsLive>(api, { BalloonsLive(k, seed + it) }) {
    override val W = 5.2f
    override val H = 7.6f
    override val tilt = -6f
    override val high = 0f
    override val sky = "#f8b88a" to "#8fb8e0"
    override val tip = "اضغط ليعلو المنطاد، وارفع إصبعك ليهبط"
    override val done = "حلّق المنطاد فوق كبادوكيا."
    override fun state() = if (game.fire) "النار مشتعلة" else "المنطاد يهبط"
    override fun touch(ui: Ui, x: Float, y: Float, down: Boolean, held: Boolean) { if (!auto0) game.fire = held }
    private var auto0 = false
    override fun demo(stage: Int) { auto0 = true; super.demo(stage) }
    private fun sy(y: Float) = H - 0.6f - y
    override fun scene(g: Stage, dt: Float) {
        val bx = 1.5f; val shift = game.x
        for (i in 0..6) { val x = ((i * 2.3f - shift * 0.25f) % 16f + 16f) % 16f - 4f; g.s.draw(far, g.at(x, H + 0.4f, -5f).scale(1f + i % 3 * 0.25f, 1f + i % 2 * 0.3f, 1f), if (i % 2 == 0) c("#d9a88a") else c("#c9987a"), shadow = false) }
        for (i in 0..3) { val x = ((i * 3.1f - shift * 0.5f) % 12f + 12f) % 12f - 3f; g.s.draw(small, g.at(x, 1.7f + i % 2 * 1.2f + 0.1f * sin(t + i), -3f), listOf(c("#f2b431"), c("#5ab88a"), c("#c04a8a"), c("#3d8fe0"))[i], shadow = false) }
        g.s.draw(ground, g.at(-(shift % 1.3f), 0f), Pal.WHITE)
        for (i in maxOf(0, game.score - 1) until minOf(game.goal, game.score + 3)) { val x = bx + game.place(i) - shift; val low = game.middle[i] - game.room; val top = game.middle[i] + game.room; g.s.draw(chimney, g.at(x, sy(low)), Pal.WHITE); g.s.draw(cloud, g.at(x + 0.05f * sin(t * 2f + i), sy(top)), Pal.WHITE) }
        if (!blink()) { val m = g.at(bx, sy(game.y)).rotate(Vector3.Z, -game.v * 3f); g.s.draw(balloon, m, Pal.WHITE); if (game.fire) g.s.draw(flame, Matrix4(m).translate(0f, -0.2f, 0f).scale(1f, 0.8f + 0.3f * sin(t * 40f), 1f), c("#ffb02a"), glow = 0.7f, shadow = false) }
        g.s.flush()
    }
    private fun upright(x: Float = 0f, y: Float = 0f, z: Float = 0f) = Matrix4().translate(x, y, z).rotate(Vector3.X, -90f)
    private val far = Geo().run { paint(Color.WHITE, 1f).surface(0f).put(upright()).lathe(floatArrayOf(1.3f, 0f, 0.8f, 1.4f, 0.35f, 2.6f, 0f, 2.8f), 12).home(); keep() }
    private val small = Geo().run { paint(Color.WHITE, 1f).surface(0.3f).put(upright()).lathe(floatArrayOf(0.1f, -0.5f, 0.36f, -0.1f, 0.4f, 0.1f, 0.3f, 0.36f, 0f, 0.46f), 18).home(); paint(c("#7a4a2a")).box(0f, -0.66f, -0.07f, 0.15f, 0.12f, 0.14f, 0.02f, 0.01f, 1); keep() }
    private val ground = Geo().run { paint(c("#c98a5e")).surface(0.05f).box(W / 2, -H - 2.35f, -3f, W + 9f, 5f, 4.4f, 0f, 0.1f, 2); paint(c("#6a9a4a")).surface(0.1f); for (i in -3..8) put(Matrix4().translate(i * 1.3f, -H + 0.12f, 1.15f).scale(1f, 0.6f, 0.6f)).ball(0.28f, seg = 10).home(); keep() }
    private val chimney = Geo().run { put(upright()); paint(c("#ecd0a8")).surface(0.1f).lathe(floatArrayOf(1f, -8f, 0.72f, -3f, 0.5f, -0.5f, 0.46f, -0.42f), 20); paint(c("#8f6a50")).lathe(floatArrayOf(0.4f, -0.46f, 0.68f, -0.42f, 0.6f, -0.26f, 0.3f, -0.08f, 0f, 0f), 20); paint(c("#c9a47c")); for (i in 0..5) lathe(floatArrayOf(0.53f + i * 0.055f, -1f - i * 0.9f, 0.56f + i * 0.055f, -1.05f - i * 0.9f, 0.55f + i * 0.055f, -1.12f - i * 0.9f).let { a -> floatArrayOf(a[4], a[5], a[2], a[3], a[0], a[1]) }, 20); home(); paint(c("#4a2c1c")); for (i in 0..1) box(0.02f, -1.5f - i * 1.3f, 0.56f + i * 0.08f, 0.2f, 0.32f, 0.03f, 0.08f, 0f, 1); keep() }
    private val cloud = Geo().run { paint(c("#ffffff")).surface(0f); for ((x, y, r) in listOf(Triple(0f, 0.45f, 0.46f), Triple(-0.45f, 0.62f, 0.36f), Triple(0.46f, 0.6f, 0.38f), Triple(-0.15f, 0.95f, 0.5f), Triple(0.3f, 1f, 0.45f))) ball(r, x, y, 0f, 16); paint(c("#eef4fa")); for (i in 0..5) ball(0.55f, (i % 2 - 0.5f) * 0.4f, 1.6f + i * 0.8f, -0.1f, 14); keep() }
    private val balloon = Geo().run { val cols = listOf("#e0402e", "#ffe0a0"); for (i in 0..11) { paint(c(cols[i % 2])).surface(0.35f).put(Matrix4().translate(0f, 0.25f, 0f).rotate(Vector3.X, -90f)).lathe(floatArrayOf(0.1f, -0.52f, 0.34f, -0.2f, 0.44f, 0.06f, 0.4f, 0.28f, 0.22f, 0.44f, 0f, 0.48f), 3, i * 30f, 30f).home() }; paint(c("#6b4020")).surface(0.3f); for (e in intArrayOf(-1, 1)) box(e * 0.08f, -0.36f, 0f, 0.015f, 0.2f, 0.015f, 0f, 0f, 0); paint(c("#a8703a")).surface(0.2f, 0f, 0.5f).box(0f, -0.52f, -0.11f, 0.24f, 0.17f, 0.22f, 0.04f, 0.03f, 1); keep() }
    private val flame = Geo().run { paint(Color.WHITE, 1f).surface(0.2f).put(upright(0f, -0.2f)).lathe(floatArrayOf(0.03f, 0f, 0.07f, 0.06f, 0.04f, 0.16f, 0f, 0.28f), 10).home(); keep() }
}

/** A great wau over the fields of Kelantan. */
internal class KitesView(api: GameApi, k: Int, seed: Int) : LiveView<KitesLive>(api, { KitesLive(k, seed + it) }) {
    override val W = 7f
    override val H = 9.6f
    override val tilt = 0f
    override val high = 0f
    override val sky = "#4aa8e0" to "#d8f0e0"
    override val tip = "اسحب الطائرة لتمر داخل الحلقات"
    override val done = "مرت الطائرة في السماء بكل الحلقات."
    override fun state() = game.windX.let { if (abs(it) < 0.25f) "الريح هادئة" else if (it > 0f) "الريح تدفع يمينًا" else "الريح تدفع يسارًا" }
    private var ax = 0f; private var ay = 0f; private var bx = 0f; private var by = 0f
    private val cy = H / 2 - 0.3f
    override fun touch(ui: Ui, x: Float, y: Float, down: Boolean, held: Boolean) { if (down) { ax = x; ay = y; bx = game.tx; by = game.ty }; if (held) { game.tx = (bx + (x - ax) * 1.25f).coerceIn(-2.9f, 2.9f); game.ty = (by - (y - ay) * 1.25f).coerceIn(-3.7f, 3.7f) } }
    override fun gained(g: Stage) { if (game.time - game.hitAt < 0.1f) { api.sfx.chime(); val q = g.on(W / 2 + game.x, cy - game.y); bits.burst(q.x, q.y, Pal.GOLD, 10, 220f, 7f) } }
    override fun scene(g: Stage, dt: Float) {
        for (i in 0..5) { val x = ((i * 2.1f + t * 0.25f) % 11f) - 2f; g.s.draw(cloud, g.at(x, 1f + i * 37 % 7, -6f).scale(0.7f + i % 3 * 0.3f, 0.7f + i % 3 * 0.3f, 0.5f), Pal.WHITE, alpha = 0.85f, shadow = false) }
        g.s.draw(field, g.base, Pal.WHITE, shadow = false)
        // the rings come from far: what is twice as far looks half as large
        for (i in minOf(game.goal - 1, game.score + 3) downTo game.score) { val d = game.ring(i) - game.way; if (d < 0f || i >= game.goal) continue; val q = 1f / (1f + d * 0.16f); val next = i == game.score; val rad = game.size / 1f; g.s.draw(hoop, g.at(W / 2 + game.rx[i] * q, cy - game.ry[i] * q, -d * 0.1f + 1.2f).scale(rad * q, rad * q, q), if (next) c("#ffc93c") else c("#ffe9b0"), alpha = minOf(1f, 24f / (d + 1f) * 0.35f + 0.25f), glow = if (next) 0.25f else 0f, shadow = false) }
        if (!blink()) { val m = g.at(W / 2 + game.x, cy - game.y, 1f).rotate(Vector3.Z, (game.x - game.tx) * 14f + 4f * sin(t * 3f)).rotate(Vector3.X, (game.ty - game.y) * 12f - 12f); g.s.draw(kite, m, Pal.WHITE, glow = if (game.time - game.hitAt < 0.3f) 0.3f else 0f)
            for (i in 1..7) g.s.draw(tail, g.at(W / 2 + game.x + sin(t * 5f - i * 0.7f) * 0.05f * i + (game.x - game.tx) * i * 0.05f, cy - game.y + 0.85f + i * 0.16f, 0.9f), if (i % 2 == 0) c("#ffe066") else c("#e0402e")) }
        g.s.flush()
    }
    private val cloud = Geo().run { paint(c("#ffffff")).surface(0f); for ((x, y, r) in listOf(Triple(0f, 0f, 0.6f), Triple(-0.6f, -0.1f, 0.42f), Triple(0.62f, -0.08f, 0.45f), Triple(0.2f, 0.28f, 0.45f))) ball(r, x, y, 0f, 14); keep() }
    private val field = Geo().run { paint(c("#6ab84a")).surface(0.05f).box(W / 2, -H - 5.2f, -8f, W + 12f, 10f, 3f, 0f, 0.1f, 1); for (i in 0..10) { paint(c("#4f9a3a")); val x = -2f + i * 1.1f; put(Matrix4().translate(x, -H - 0.2f, -6f)).ball(0.5f + i % 3 * 0.15f, seg = 12).home() }; keep() }
    private val hoop = Geo().run { val n = 40; val a = FloatArray(n) { it * 2f * 3.14159f / n }; paint(Color.WHITE, 1f).surface(0.8f, 0.3f).tube(FloatArray(n) { cos(a[it]) * 1.16f }, FloatArray(n) { sin(a[it]) * 1.16f }, FloatArray(n), n, 0.085f, 10, closed = true); for (i in 0..7) { paint(c(if (i % 2 == 0) "#e0402e" else "#3fa35a")).ball(0.13f, cos(i * 0.785f) * 1.16f, sin(i * 0.785f) * 1.16f, 0.05f, 10) }; keep() }
    /** Wau bulan: broad wings above, a crescent below. */
    private val kite = Geo().run { val wing = FloatArray(44) { i -> val a = i / 2 * 2f * 3.14159f / 22f; if (i % 2 == 0) cos(a) * 1.05f else sin(a) * 0.3f + 0.28f }; paint(c("#e0402e")).surface(0.4f).slab(wing, 0f, 0.05f, 0.02f, 1, 0.99f); val inn = FloatArray(44) { if (it % 2 == 0) wing[it] * 0.8f else (wing[it] - 0.28f) * 0.7f + 0.28f }; paint(c("#ffd24a")).slab(inn, 0.05f, 0.015f, 0f, 0, 0.99f); paint(c("#2f7a4a")); for (i in -3..3) put(i * 0.24f, 0.28f, 0.065f).lathe(floatArrayOf(0.085f, 0f, 0.05f, 0.02f, 0f, 0.02f), 6).home()
        paint(c("#8a5a2a")).surface(0.3f).box(0f, -0.08f, 0.02f, 0.06f, 1.5f, 0.05f, 0f, 0.01f, 1); val m = 14; val xs = FloatArray(m) { cos((200f + it * 140f / (m - 1)) * 0.017453f) * 0.55f }; val ys = FloatArray(m) { sin((200f + it * 140f / (m - 1)) * 0.017453f) * 0.55f - 0.28f }; paint(c("#2f6fd0")).surface(0.4f).tube(xs, ys, FloatArray(m) { 0.03f }, m, 0.1f, 8); paint(c("#ffd24a")); for (i in 1 until m - 1 step 2) ball(0.05f, xs[i], ys[i], 0.11f, 8); paint(c("#e0402e")).slab(floatArrayOf(-0.16f, 0.5f, 0.16f, 0.5f, 0f, 0.95f), 0f, 0.05f, 0.01f, 1); keep() }
    private val tail = Geo().run { paint(Color.WHITE, 1f).surface(0.3f); for (e in intArrayOf(-1, 1)) put(Matrix4().translate(e * 0.07f, 0f, 0f).rotate(Vector3.Z, e * 90f)).slab(floatArrayOf(-0.06f, -0.06f, 0.06f, -0.06f, 0f, 0.05f), 0f, 0.02f, 0f, 0).home(); keep() }
}

/** The sabar drums of Senegal. */
internal class DrumsPlayView(api: GameApi, k: Int, seed: Int) : LiveView<DrumsLive>(api, { DrumsLive(k, seed + it) }) {
    private val n = game.drums
    override val W = 6.6f
    override val H = 7.6f
    override val tilt = 34f
    override val high = 1.2f
    override val sky = "#e08a4a" to "#6a2a3a"
    override val tip = "اسمع الإيقاع ثم أعده على الطبول بالترتيب"
    override val done = "عزفت الإيقاع كله."
    override fun state() = if (!on) "إيقاع من ${game.length} ضربات" else if (game.listening) "اسمع..." else "دورك: ${game.heard} من ${game.length}"
    private val at = if (n == 4) listOf(1.9f to 2.5f, 4.7f to 2.5f, 1.9f to 5.3f, 4.7f to 5.3f) else listOf(1.5f to 2.3f, 5.1f to 2.3f, 3.3f to 3.9f, 1.5f to 5.6f, 5.1f to 5.6f)
    private var skip = true; private var shown = -9f
    override fun begin() { skip = true; shown = -9f }
    override fun touch(ui: Ui, x: Float, y: Float, down: Boolean, held: Boolean) { if (!down) return; if (skip) { skip = false; return }; if (game.listening) return; val q = at.indices.minByOrNull { hypot(at[it].first - x, at[it].second - 0.45f - y) }!!; if (hypot(at[q].first - x, at[q].second - 0.45f - y) < 1.3f) game.strike(q) }
    override fun gained(g: Stage) { api.sfx.chime() }
    override fun scene(g: Stage, dt: Float) {
        if (game.lastAt > shown) { shown = game.lastAt; if (game.good) when (game.last) { 0 -> api.sfx.snap(); 1 -> api.sfx.lift(); 2 -> api.sfx.tick(); 3 -> api.sfx.swap(); else -> api.sfx.chime() } }
        g.s.draw(mat, g.base, Pal.WHITE)
        for (i in 0 until n) { val (x, y) = at[i]; val a = game.time - game.lastAt; val hit = game.last == i && a < 0.4f; val k = if (hit) 1f - a / 0.4f else 0f; val col = if (hit && !game.good) c("#e2301e") else TONE[i]
            g.s.draw(body, g.at(x, y).scale(1f + 0.06f * k, 1f + 0.06f * k, 1f - 0.06f * k), col, glow = k * 0.35f); g.s.draw(skin, g.at(x, y, 1.02f - 0.06f * k), if (hit) mix(Pal.WHITE, col, 0.45f) else c("#f6e6c8"), glow = k * 0.6f)
            if (hit) g.s.draw(wave, g.at(x, y, 1.1f).scale(1f + (1f - k) * 0.9f, 1f + (1f - k) * 0.9f, 1f), col, alpha = k, glow = 0.5f, shadow = false) }
        g.s.flush()
        for (i in 0 until game.length) { val w = minOf(44f, 420f / game.length); val x = Ui.DW / 2f + ((game.length - 1) / 2f - i) * w; val q = g.on(0f, 0.35f); g.ui.circle(x, q.y, 13f, c("#2a1010"), 0.6f); if (!game.listening && i < game.heard) g.ui.circle(x, q.y, 10f, Pal.GOLD) else if (game.listening && i < game.heard) g.ui.circle(x, q.y, 10f, Pal.WHITE, 0.8f) }
    }
    private val mat = Geo().run { paint(c("#c9733e")).surface(0.05f).flat(Geo.round(W / 2, -H / 2, W + 9f, H + 16f, 0f, 0), -0.05f); for (i in 0..5) { paint(c(listOf("#f2c75a", "#2f7a4a", "#d9402e")[i % 3])).surface(0.05f); val r = 3.3f - i * 0.5f; put(W / 2, -H / 2 - 0.2f, -0.045f + i * 0.004f).lathe(floatArrayOf(r, 0f, 0f, 0.001f), 40).home() }; keep() }
    private val body = Geo().run { paint(Color.WHITE, 1f).surface(0.4f).lathe(floatArrayOf(0.5f, 0f, 0.46f, 0.2f, 0.62f, 0.6f, 0.82f, 0.9f, 0.84f, 1f, 0.7f, 1f), 32); paint(c("#f6ecd6")).surface(0.2f); for (i in 0..11) { val a = i * 30f; put(Matrix4().rotate(Vector3.Z, a).translate(0.72f, 0f, 0.62f).rotate(Vector3.Y, 30f)).box(0f, 0f, -0.3f, 0.03f, 0.04f, 0.62f, 0f, 0f, 0).home() }; paint(c("#4a2a1a")).surface(0.5f).lathe(floatArrayOf(0.84f, 0.88f, 0.9f, 0.94f, 0.84f, 1.01f), 32); keep() }
    private val skin = Geo().run { paint(Color.WHITE, 1f).surface(0.3f).lathe(floatArrayOf(0.8f, -0.05f, 0.76f, 0.02f, 0f, 0.03f), 32); paint(Color.WHITE, 0.8f).lathe(floatArrayOf(0.36f, 0.028f, 0.32f, 0.034f, 0f, 0.034f), 26); keep() }
    private val wave = Geo().run { paint(Color.WHITE, 1f).surface(0.2f).lathe(floatArrayOf(0.88f, 0f, 0.84f, 0.02f, 0.78f, 0f), 32); keep() }
    companion object { private val TONE = listOf("#d9402e", "#2f86d9", "#e0a021", "#3fa35a", "#8a4fb8").map { Pal.hex(it) } }
}
