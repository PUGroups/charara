package com.pugroups.charara

import com.pugroups.charara.logic.Kept
import com.pugroups.charara.logic.Keep
import com.pugroups.charara.logic.J
import com.pugroups.charara.logic.Hidden
import com.pugroups.charara.logic.HiddenScene
import com.pugroups.charara.logic.HiddenState
import com.pugroups.charara.logic.Placed
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** "3 seconds" in Arabic (1: واحدة, 2: مثنى, 3-10: جمع قلة, then singular). */
fun secsAr(n: Int): String = when {
    n == 1 -> "ثانية واحدة"
    n == 2 -> "ثانيتين"
    n <= 10 -> "$n ثوانٍ"
    else -> "$n ثانية"
}

/**
 * The "lost things" levels. A themed room fills the screen, the tray below names the things to find (a silhouette until found).
 * A tap on a thing sends it flying to its chip; a wrong tap costs a point, and the tenth loses the level; the hint circles the next missing thing.
 */
class HiddenView(private val api: GameApi, private val cfg: HiddenScene) : GameView() {
    private val things = api.data.things
    private val st: HiddenState = Hidden.create(cfg)
    private val placed: List<Placed> = Hidden.place(cfg, things)
    private val total = placed.size
    private val landed = BooleanArray(total)
    private val landAt = FloatArray(total) { -10f }
    private var over = false
    private val wrong = Mistakes(api, 10, "عشر لمسات خاطئة. ابحث بعينيك أولًا ثم المس.", 5)
    private var finishAt = -1f
    private var lastP = 3
    private var t = 0f

    private class Fly(val i: Int, val t0: Float, val x0: Float, val y0: Float, val size0: Float)
    private class Burst(val x: Float, val y: Float, val t0: Float)
    private class Ripple(val x: Float, val y: Float, val t0: Float)
    private val flies = ArrayList<Fly>()
    private val bursts = ArrayList<Burst>()
    private val ripples = ArrayList<Ripple>()
    private var ringI = -1
    private var ringX = 0f
    private var ringY = 0f
    private var ringT = -10f

    private val back = "hs_" + cfg.theme + "_back"
    private val front = "hs_" + cfg.theme + "_front"

    init {
        api.title(cfg.name)
        api.pill(wrong.pill)
        api.enableHint(true)
    }

    override fun hintLeft(): Int {
        val left = (st.lastHint + Hidden.HINT_COOLDOWN - System.currentTimeMillis()) / 1000.0
        return if (left > 0) Math.ceil(left).toInt() else 0
    }

    override fun keep(lost: Boolean): Kept =
        if (Hidden.done(st) || (st.found.none { it } && st.misses == 0 && st.hints == 0)) emptyMap()
        else mapOf("f" to Keep.bits(st.found), "x" to st.misses, "hn" to st.hints, "w" to if (lost) 0 else wrong.n)
    override fun resume(j: J) {
        Keep.bits(j["f"], st.found)
        require(!Hidden.done(st))
        st.found.copyInto(landed)
        st.misses = j["x"].int; st.hints = j["hn"].int
        lastP = Hidden.potential(st)
        wrong.resume(j["w"].int)
        api.pill(wrong.pill)
    }

    override fun hint(): Boolean {
        if (over) return false
        val h = Hidden.hint(st, cfg, things, System.currentTimeMillis())
        if (h.r == "cool") { api.toast("التلميح التالي بعد " + secsAr(Math.ceil(h.left / 1000.0).toInt()) + ".", 1.8f); return false }
        if (h.r != "ok") return false
        api.sfx.lift()
        ringI = h.i; ringX = h.x.toFloat(); ringY = h.y.toFloat(); ringT = t
        noteStars()
        return true
    }

    /** Stage 4: finds the next thing. */
    override fun demo(stage: Int) { if (stage == 4) st.found.indexOfFirst { !it }.let { if (it >= 0) tap(placed[it].x, placed[it].y) } }

    private fun noteStars() {
        val p = Hidden.potential(st)
        if (p < lastP && !over) {
            lastP = p
            api.toast(if (p == 2) "لن تنال النجوم الثلاث الآن، والنجمتان ما زالتا ممكنتين." else "بقيت لك نجمة واحدة على الأقل. أكمل البحث.", 2.6f)
        }
    }

    private fun tap(x: Double, y: Double) {
        if (over) return
        val r = Hidden.tap(st, cfg, things, x, y)
        when (r.r) {
            "found" -> {
                api.sfx.found()
                if (ringI == r.i) ringI = -1
                val p = placed[r.i]
                flies.add(Fly(r.i, t, p.x.toFloat(), p.y.toFloat(), 100f * p.s.toFloat()))
                bursts.add(Burst(p.x.toFloat(), p.y.toFloat(), t))
                if (Hidden.done(st)) finishAt = t + 1.15f
            }
            "miss" -> {
                api.sfx.miss()
                ripples.add(Ripple(x.toFloat(), y.toFloat(), t))
                val before = lastP
                if (wrong.add()) over = true else if (wrong.n < 5) noteStars() else lastP = minOf(before, Hidden.potential(st))
                api.pill(wrong.pill)
            }
            else -> api.sfx.tick()
        }
    }

    private fun finish() {
        if (over) return
        over = true
        ringI = -1
        val stars = Hidden.stars(st)
        val parts = ArrayList<String>()
        parts.add("وجدتَ كل الأشياء المطلوبة.")
        if (st.misses + st.hints == 0) parts.add("بلا لمسة خاطئة ولا تلميح!")
        else parts.add("اللمسات الخاطئة: " + st.misses + "، والتلميحات: " + st.hints + ".")
        if (stars < 3) parts.add("للنجوم الثلاث: لا تتجاوز 8 نقاط (اللمسة الخاطئة نقطة والتلميح ثلاث نقاط).")
        api.win(stars, parts.joinToString(" "))
    }

    override fun draw(ui: Ui, dt: Float, top: Float) {
        t += dt
        wrong.tick(dt)
        if (finishAt in 0f..t) { finishAt = -1f; finish() }
        ui.fillScreen(Pal.STAGE)

        // layout
        val goalY = top + 10f
        val trayH = 150f
        val trayY = ui.h - trayH - 8f
        val areaTop = goalY + 64f
        val areaH = trayY - 8f - areaTop
        val k = minOf(Ui.DW / cfg.w, areaH / cfg.h)
        val sw = cfg.w * k
        val sh = cfg.h * k
        val sx = (Ui.DW - sw) / 2f
        val sy = areaTop + (areaH - sh) / 2f

        // the room
        ui.image(ui.art.big(back), sx, sy, sw, sh)
        for ((i, p) in placed.withIndex()) {
            if (st.found[i]) continue
            ui.sprite("item_" + p.id, sx + p.x.toFloat() * k, sy + p.y.toFloat() * k, 100f * p.s.toFloat() * k, 100f * p.s.toFloat() * k, p.rot.toFloat())
        }
        ui.image(ui.art.big(front), sx, sy, sw, sh)

        // taps on the room
        if (ui.tapped(sx, sy, sw, sh) && !over) tap(((ui.ptr.tapX - sx) / k).toDouble(), ((ui.ptr.tapY - sy) / k).toDouble())

        // effects in the room
        for (b in bursts) {
            val u = (t - b.t0) / 0.65f
            if (u > 1f) continue
            for (n in 0 until 10) {
                val a = n * PI.toFloat() / 5f
                val d = (55f + (n % 3) * 18f) * Ease.outCubic(u) * k
                val r = (if (n % 2 == 1) 4f else 6f) * k * (1f - 0.8f * u)
                ui.circle(sx + b.x * k + cos(a) * d, sy + b.y * k + sin(a) * d, r, if (n % 2 == 1) Pal.hex("#fff3c4") else Pal.hex("#ffd45a"), 1f - u)
            }
        }
        bursts.removeAll { t - it.t0 > 0.7f }
        for (r in ripples) {
            val u = (t - r.t0) / 0.6f
            if (u > 1f) continue
            ui.ring(sx + r.x * k, sy + r.y * k, (14f + 36f * Ease.outCubic(u)) * k, Pal.RED, 0.85f * (1f - u))
        }
        ripples.removeAll { t - it.t0 > 0.65f }
        if (ringI >= 0) {
            val age = t - ringT
            if (age > 5.2f) ringI = -1
            else for (n in 0 until 2) {
                val u = ((age + n * 0.5f) % 1.0f)
                ui.ring(sx + ringX * k, sy + ringY * k, (30f + 34f * u) * k, Pal.GOLD, 0.95f * (1f - u))
            }
        }

        // goal chips
        val found = total - Hidden.left(st)
        ui.card(Ui.DW - 14f - 220f, goalY, 220f, 52f, 16f, Pal.hex("#1b110b"), Pal.LINE, 2f)
        ui.text("وجدتَ", Ui.DW - 14f - 16f, goalY + 26f, 22f, Pal.MUTED, Al.R, Fonts.MED)
        ui.text("$found/$total", Ui.DW - 14f - 220f + 18f, goalY + 26f, 28f, Pal.GOLD, Al.L)
        ui.card(14f, goalY, 250f, 52f, 16f, Pal.hex("#1b110b"), Pal.LINE, 2f)
        val pot = Hidden.potential(st)
        ui.text("النجوم", 14f + 250f - 16f, goalY + 26f, 22f, Pal.MUTED, Al.R, Fonts.MED)
        for (n in 0 until 3) ui.icon("star", 14f + 36f + n * 40f, goalY + 26f, 34f, if (n < pot) Pal.GOLD else Pal.hex("#4a3826"))

        // tray of wanted things
        drawTray(ui, trayY, trayH)

        // things flying to their chips
        val cw = chipW()
        for (f in flies) {
            val u = ((t - f.t0) / 0.76f).coerceIn(0f, 1f)
            val e = Ease.inOutCubic(u)
            val c = chipCenter(f.i, trayY, cw)
            val x0 = sx + f.x0 * k
            val y0 = sy + f.y0 * k
            val sz = (Ease.lerp(maxOf(54f, f.size0 * k), 54f, e)) * (1f + 0.3f * sin(PI.toFloat() * u))
            val x = Ease.lerp(x0, c.first, e)
            val y = Ease.lerp(y0, c.second, e) - 40f * sin(PI.toFloat() * u) * (1f - u)
            ui.sprite("item_" + placed[f.i].id, x, y, sz, sz, placed[f.i].rot.toFloat() * (1f - e), Pal.WHITE, 1f - 0.05f * u)
            if (u >= 1f && !landed[f.i]) { landed[f.i] = true; landAt[f.i] = t }
        }
        flies.removeAll { t - it.t0 > 0.78f }
    }

    private fun chipW(): Float = (Ui.DW - 24f - (total - 1) * 8f) / total
    private fun chipCenter(i: Int, trayY: Float, cw: Float): Pair<Float, Float> {
        val x = Ui.DW - 12f - cw / 2f - i * (cw + 8f)
        return Pair(x, trayY + 14f + 34f)
    }

    private fun drawTray(ui: Ui, y: Float, h: Float) {
        ui.rect(-ui.ox, y - 8f, ui.w, h + 16f + ui.h, Pal.PANEL)
        ui.rect(-ui.ox, y - 8f, ui.w, 2f, Pal.LINE)
        val cw = chipW()
        for ((i, p) in placed.withIndex()) {
            val x = Ui.DW - 12f - cw - i * (cw + 8f)
            val on = landed[i]
            val pop = if (on) (1f + 0.22f * sin(PI.toFloat() * ((t - landAt[i]) / 0.7f).coerceIn(0f, 1f))) else 1f
            val hl = ringI == i
            ui.card(x, y, cw, h - 14f, 14f, Pal.PANEL2, if (hl) Pal.GOLD else if (on) Pal.GOLD2 else Pal.hex("#46321f"), if (hl) 4f else 2f)
            val cx = x + cw / 2f
            if (on) ui.sprite("item_" + p.id, cx, y + 14f + 34f, 62f * pop, 62f * pop, 0f)
            else ui.sprite("item_" + p.id, cx, y + 14f + 34f, 62f, 62f, 0f, Pal.BLACK, 0.38f)
            val n = ui.wrap(p.name, 19f, cw - 6f, Fonts.MED)
            for ((li, line) in n.withIndex()) ui.text(line, cx, y + 98f + li * 22f, 19f, if (on) Pal.INK else Pal.MUTED, Al.C, Fonts.MED)
        }
    }

    override fun dispose() { api.ui.art.free("hs_") }
}
