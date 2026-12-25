package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.pugroups.charara.logic.AtticData
import com.pugroups.charara.logic.AtticEvent
import com.pugroups.charara.logic.AtticGame
import com.pugroups.charara.logic.AtticIntent
import com.pugroups.charara.logic.AtticItem
import com.pugroups.charara.logic.AtticState
import com.pugroups.charara.logic.Text
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The attic level: find the lost things in a room that you drag sideways, put the three gears on the machine's board,
 * then answer the riddles on the door's letter lock. It keeps its own saved game (see CharaApp.loadAttic).
 */
class AtticView(private val api: GameApi, override val d: AtticData) : GameView(), AtticHost {
    override val sfx get() = api.sfx
    private var fresh = true
    override val s: AtticState = start()
    private val gears = GearSheet(this)
    private val lock = LockSheet(this)
    private val pan = HScroll()
    private val tray = HScroll()
    private var trayInit = false
    private var intro = fresh
    private var t = 0f

    // what the stage shows
    private var k = 1f
    private var px = 0f
    private var y0 = 0f
    private var spin = 0f
    private var leafP = if (s.open) 1f else 0f
    private var glowP = if (s.open) 1f else 0f

    private class Fly(val id: String, val t0: Float, val x0: Float, val y0: Float, val size: Float)
    private class Burst(val x: Float, val y: Float, val t0: Float)
    private class Ripple(val x: Float, val y: Float, val t0: Float)
    private class HRing(val x: Float, val y: Float, val t0: Float, val dur: Float)
    private class Later(val at: Float, val run: () -> Unit)
    private val flying = HashMap<String, Fly>()
    private val landAt = HashMap<String, Float>()
    private val plucked = HashMap<String, Float>()
    private val bursts = ArrayList<Burst>()
    private val ripples = ArrayList<Ripple>()
    private val hrings = ArrayList<HRing>()
    private val later = ArrayList<Later>()

    private val vig: Texture = run {
        val w = 128
        val h = 72
        val pm = Pixmap(w, h, Pixmap.Format.RGBA8888)
        pm.blending = Pixmap.Blending.None
        for (y in 0 until h) for (x in 0 until w) {
            val dx = ((x + 0.5f) / w - 0.5f) / 0.78f
            val dy = ((y + 0.5f) / h - 0.5f) / 0.78f
            val dd = sqrt(dx * dx + dy * dy)
            val a = if (dd <= 0.55f) 0f else (min(dd, 1f) - 0.55f) / 0.45f * 0.62f
            pm.setColor(0f, 0f, 0f, a)
            pm.drawPixel(x, y)
        }
        val tx = Texture(pm)
        tx.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
        pm.dispose()
        tx
    }

    init {
        api.title(api.level.name)
        api.pill("")
        api.enableHint(true)
    }

    private fun start(): AtticState {
        val saved = AtticGame.restore(d, api.app.loadAttic())
        if (saved != null && !saved.open) { fresh = saved.found.isEmpty() && !saved.machine; return saved }
        fresh = true
        val st = AtticGame.create(d, (nowMs() and 0x7fffffffL).toInt(), nowMs())
        api.app.saveAttic(AtticGame.toJson(st))
        return st
    }

    // ---------- the host the sheets talk to ----------
    override fun nowMs() = System.currentTimeMillis()

    override fun say(msg: String, sec: Float) = api.toast(msg, sec)

    override fun hintLeft(): Int {
        val left = (s.hintAt + AtticGame.HINT_COOLDOWN - nowMs()) / 1000.0
        return if (left > 0) ceil(left).toInt() else 0
    }

    override fun run(intent: AtticIntent): List<AtticEvent> {
        val ev = AtticGame.dispatch(d, s, intent)
        api.app.saveAttic(AtticGame.toJson(s))
        for (e in ev) handle(e)
        return ev
    }

    /** Asks the game for a hint; true when it gave one (and that is what costs coins). */
    private fun giveHint(scope: String, i: Int): Boolean =
        run(AtticIntent.Hint(scope, i, nowMs())).none { it is AtticEvent.Cool || it is AtticEvent.NoHint }

    /** The hint buttons inside the sheets pay for themselves. */
    override fun hint(scope: String, i: Int) { api.payHint { giveHint(scope, i) } }

    /** The hint button of the header (the screen takes the coins). */
    override fun hint(): Boolean {
        if (intro) return false
        return if (gears.open) giveHint("gears", -1)
        else if (lock.open) giveHint("lock", lock.active)
        else giveHint("scene", -1)
    }

    override fun onBack(): Boolean {
        if (gears.open) { gears.close(); return true }
        if (lock.open) { lock.close(); return true }
        return false
    }

    private fun after(sec: Float, f: () -> Unit) { later.add(Later(t + sec, f)) }

    private fun focus(sceneX: Float) { pan.focus(sceneX * k, ui().w, 1400f * k) }
    private fun ui() = api.ui

    private fun ringAt(x: Float, y: Float, sec: Float = 5f) { hrings.add(HRing(x, y, t, sec)); focus(x) }

    private fun traySlide(id: String) {
        val i = d.items.indexOfFirst { it.id == id }
        if (i < 0) return
        val cx = 12f + (d.items.size - 1 - i) * (CW + CG) + CW / 2f
        tray.focus(cx, Ui.DW, trayContent())
    }

    private fun handle(e: AtticEvent) {
        when (e) {
            is AtticEvent.Found -> {
                val it = AtticGame.item(d, e.id) ?: return
                sfx.found()
                plucked[e.id] = t
                bursts.add(Burst(it.x.toFloat(), it.y.toFloat(), t))
                flying[e.id] = Fly(e.id, t, it.x.toFloat(), it.y.toFloat(), maxOf(60f, 92f * k * it.s.toFloat()))
                traySlide(e.id)
                say(if (e.kind == "gear") it.name + "! سيفيد الآلة." else it.name + ": عليه حرف «" + e.letter + "»", 2.2f)
            }
            is AtticEvent.AllFound -> after(2.4f) {
                if (!gears.open && !lock.open && !intro) say(if (s.machine) "اكتملت الحروف! افتح الباب." else "وجدتَ كل شيء! اذهب إلى الآلة.", 3.2f)
            }
            is AtticEvent.Miss -> { ripples.add(Ripple(e.x.toFloat(), e.y.toFloat(), t)); sfx.miss() }
            is AtticEvent.Hot -> {
                sfx.tick()
                if (e.id == "machine") { if (e.ok) gears.show() else say("الآلة بلا تروس. ابحث عنها بين الأشياء.") }
                else if (e.ok) lock.show() else say("الباب لا يتحرك: الطاقة مقطوعة. شغّل الآلة بالتروس أولًا.")
            }
            is AtticEvent.Placed -> if (e.r > 0) { if (e.res.jam[e.peg]) sfx.jam() else sfx.snap() } else sfx.lift()
            is AtticEvent.Machine -> {
                sfx.power()
                after(1.8f) { gears.close(); focus(1230f); say("وصلت الطاقة إلى الباب. اضغط عليه.", 3.2f) }
            }
            is AtticEvent.Word -> lock.onWord(e)
            is AtticEvent.NoPower -> say("الباب بلا طاقة. شغّل الآلة أولًا.")
            is AtticEvent.Open -> {
                sfx.open()
                after(0.9f) { lock.close(); focus(1230f) }
                after(4.2f) { win() }
            }
            is AtticEvent.HintItem -> { ringAt(e.x.toFloat(), e.y.toFloat()); say("ابحث هنا.", 2f) }
            is AtticEvent.HintMachine -> { ringAt(1060f, 448f); say("الآلة تنتظر تروسك.", 2.2f) }
            is AtticEvent.HintDoor -> { ringAt(1295f, 484f); say("الباب ينتظرك.", 2.2f) }
            is AtticEvent.HintGear -> gears.hint(e.peg, e.r)
            is AtticEvent.HintLetter -> lock.onHint(e)
            is AtticEvent.Cool -> say("انتظر " + ceil(e.ms / 1000.0).toInt() + " ثانية للتلميح التالي.")
            is AtticEvent.NoHint -> say("لا يوجد تلميح الآن.")
        }
    }

    private fun win() {
        val st = AtticGame.stats(s)
        val secs = (st.ms / 1000).toInt()
        val time = (secs / 60).toString() + ":" + (if (secs % 60 < 10) "0" else "") + (secs % 60)
        api.app.saveAttic(null)
        api.win(st.stars, "خرجتَ من العلّية إلى النور، بعدما جمعتَ الأشياء وشغّلتَ الآلة وحللتَ الألغاز. الوقت: $time، التلميحات: ${st.hints}، الأخطاء: ${st.misses}.")
    }

    // ---------- drawing ----------
    override fun draw(ui: Ui, dt: Float, top: Float) {
        t += dt
        for (l in later.toList()) if (t >= l.at) { later.remove(l); l.run() }
        ui.fillScreen(Pal.STAGE)
        val blocked = intro || gears.open || lock.open

        val goalY = top + 10f
        val trayH = 150f
        val trayY = ui.h - trayH - 8f
        val areaTop = goalY + 66f
        val areaH = trayY - 8f - areaTop

        drawStage(ui, dt, areaTop, areaH, blocked)
        drawGoal(ui, goalY)
        drawTray(ui, dt, trayY, trayH, blocked)
        drawFlights(ui, trayY)
        if (gears.open) gears.draw(ui, dt, top)
        if (lock.open) lock.draw(ui, dt, top)
        if (intro) drawIntro(ui)
    }

    private fun sx(v: Float) = px + v * k
    private fun sy(v: Float) = y0 + v * k

    private fun itemSprite(ui: Ui, it: AtticItem, cx: Float, cy: Float, unit: Float, rot: Float, a: Float = 1f, tint: Color = Pal.WHITE) {
        if (it.kind == "gear") {
            val name = "gear_" + it.r
            val size = 2f * ui.art.half(name) * unit
            ui.sprite(name, cx, cy, size, size, rot, tint, a)
        } else {
            val size = 100f * unit
            ui.sprite("item_" + it.id, cx, cy, size, size, rot, tint, a)
        }
    }

    private fun drawStage(ui: Ui, dt: Float, top: Float, h: Float, blocked: Boolean) {
        k = h / 800f
        y0 = top
        val content = 1400f * k
        pan.update(ui, dt, -ui.ox, top, ui.w, h, content, ui.w, !blocked)
        px = if (content <= ui.w) (ui.w - content) / 2f - ui.ox else -ui.ox - pan.pos
        val art = ui.art
        val on = s.machine

        // the room
        ui.image(art.big("at_back_0"), sx(0f), sy(0f), 700f * k + 0.8f, h)
        ui.image(art.big("at_back_1"), sx(700f), sy(0f), 700f * k, h)
        ui.image(art.big("at_mid"), sx(900f), sy(100f), 560f * k, 580f * k)

        // the machine: turning gears, needle, lamp
        if (on) spin += dt * 360f / 7f
        for (g in listOf(Triple(1040f to 458f, 30, 1f), Triple(1092f to 436f, 22, -1f), Triple(1078f to 480f, 16, 1f))) {
            val name = "mgear_" + g.second
            val size = 2f * art.half(name) * k
            ui.sprite(name, sx(g.first.first), sy(g.first.second), size, size, if (on) spin * g.third else 0f)
        }
        val ang = if (on) (5f + 35f * sin(t * 2f * PI.toFloat() / 2.8f - PI.toFloat() / 2f)) * PI.toFloat() / 180f else 0f
        val nx = -10f
        val ny = -12f
        ui.line(sx(1118f), sy(382f), sx(1118f + nx * cos(ang) - ny * sin(ang)), sy(382f + nx * sin(ang) + ny * cos(ang)), 2.6f * k, Pal.hex("#b02f25"))
        ui.circle(sx(1118f), sy(382f), 2.8f * k, Pal.hex("#1a0e06"))
        ui.circle(sx(1000f), sy(382f), 10.5f * k, Pal.hex("#1a0e06"))
        ui.circle(sx(1000f), sy(382f), 7.5f * k, if (on) Pal.hex("#7dffb2") else Pal.hex("#4a3a22"))
        if (on) drawFlow(ui)
        ui.circle(sx(1295f), sy(196f), 12.5f * k, Pal.hex("#1a0e06"))
        ui.circle(sx(1295f), sy(196f), 9.5f * k, if (on) Pal.hex("#ffd45a") else Pal.hex("#4a3a22"))

        // the door
        leafP += (if (s.open) dt / 1.8f else -dt / 1.8f)
        leafP = leafP.coerceIn(0f, 1f)
        glowP += (if (s.open) dt / 1.6f else -dt / 1.6f)
        glowP = glowP.coerceIn(0f, 1f)
        if (glowP > 0.002f) drawDoorGlow(ui, glowP)
        val ls = 1f - 0.88f * Ease.inOutCubic(leafP)
        ui.image(art.big("at_leaf"), sx(1219f - 9f * ls), sy(210f), 170f * ls * k, 440f * k)
        val have = AtticGame.wheelHave(d, s)
        for (i in 0 until 8) {
            if (!have.getOrElse(i) { false }) continue
            val a = -PI.toFloat() / 2f + i * PI.toFloat() / 4f
            val x = 1295f + 19f * cos(a)
            val y = 484f + 19f * sin(a)
            ui.ellipse(sx(1219f + (x - 1219f) * ls), sy(y), 3.9f * ls * k, 3.9f * k, Pal.hex("#f2c14e"))
        }

        // lost things
        for (it in d.items) {
            val pt = plucked[it.id]
            if (AtticGame.has(s, it.id) && pt == null) continue
            var sc = 1f
            var al = 1f
            if (pt != null) {
                val u = (t - pt) / 0.45f
                if (u >= 1f) continue
                if (u < 0.3f) sc = 1f + 0.35f * (u / 0.3f)
                else { val v = (u - 0.3f) / 0.7f; sc = 1.35f * (1f - v); al = 1f - v }
            }
            itemSprite(ui, it, sx(it.x.toFloat()), sy(it.y.toFloat()), it.s.toFloat() * k * sc, it.rot.toFloat(), al)
        }

        // the foreground and the light of the open door, then the shaded corners
        ui.image(art.big("at_front_0"), sx(0f), sy(0f), 700f * k + 0.8f, h)
        ui.image(art.big("at_front_1"), sx(700f), sy(0f), 700f * k, h)
        if (glowP > 0.002f) {
            val c1 = Pal.hex("#ffe9a8")
            val c2 = Pal.hex("#f0b95a")
            ui.quad(sx(1219f), sy(640f), sx(1371f), sy(640f), sx(1400f), sy(800f), sx(1190f), sy(800f), c1, c1, c2, c2, 0.9f * glowP)
        }
        ui.image(vig, sx(0f), sy(0f), 1400f * k, h)

        // things you can tap: the machine and the door
        if (!s.machine && AtticGame.gearsFound(d, s).isNotEmpty()) hotRing(ui, 1060f, 448f, 88f)
        if (s.machine && !s.open) hotRing(ui, 1295f, 484f, 54f)

        // effects
        for (b in bursts) {
            val u = (t - b.t0) / 0.65f
            if (u > 1f) continue
            for (n in 0 until 10) {
                val a = n * PI.toFloat() / 5f
                val dd = (55f + (n % 3) * 18f) * Ease.outCubic(u) * k
                val r = (if (n % 2 == 1) 4f else 6f) * k * (1f - 0.8f * u)
                ui.circle(sx(b.x) + cos(a) * dd, sy(b.y) + sin(a) * dd, r, if (n % 2 == 1) Pal.hex("#fff3c4") else Pal.hex("#ffd45a"), 1f - u)
            }
        }
        bursts.removeAll { t - it.t0 > 0.7f }
        for (r in ripples) {
            val u = (t - r.t0) / 0.55f
            if (u > 1f) continue
            ui.ring(sx(r.x), sy(r.y), 40f * k * (0.3f + 1.1f * u), Pal.WHITE, 0.7f * (1f - u))
        }
        ripples.removeAll { t - it.t0 > 0.6f }
        for (r in hrings) {
            val age = t - r.t0
            if (age > r.dur) continue
            for (n in 0 until 2) {
                val u = ((age + n * 0.55f) % 1.1f) / 1.1f
                ui.ring(sx(r.x), sy(r.y), 46f * k * (0.5f + 1.2f * u), Pal.hex("#ffe08a"), 1f - u)
            }
        }
        hrings.removeAll { t - it.t0 > it.dur }

        // a tap on the room
        if (!blocked && ui.tapped(-ui.ox, top, ui.w, h) && ui.ptr.travel < 12f) {
            val x = (ui.ptr.tapX - px) / k
            val y = (ui.ptr.tapY - top) / k
            run(AtticIntent.Tap(x.toDouble(), y.toDouble(), k.toDouble()))
        }
    }

    private fun hotRing(ui: Ui, x: Float, y: Float, r: Float) {
        val blink = 0.675f + 0.325f * cos(t * 2f * PI.toFloat() / 1.6f)
        val n = (2f * PI.toFloat() * r / 18f).toInt()
        val rot = t * 2f * PI.toFloat() / 14f
        val step = 2f * PI.toFloat() / n
        for (i in 0 until n) {
            val a0 = rot + i * step
            val a1 = a0 + step * 10f / 18f
            ui.line(sx(x + r * cos(a0)), sy(y + r * sin(a0)), sx(x + r * cos(a1)), sy(y + r * sin(a1)), 4f * k, Pal.hex("#ffe08a"), blink)
        }
    }

    /** Light travelling along the pipe from the machine to the door. */
    private fun drawFlow(ui: Ui) {
        val xs = floatArrayOf(1060f, 1060f, 1295f, 1295f)
        val ys = floatArrayOf(330f, 150f, 150f, 196f)
        val lens = floatArrayOf(180f, 235f, 46f)
        val total = 461f
        fun at(dist: Float): Pair<Float, Float> {
            var d0 = dist.coerceIn(0f, total)
            for (i in 0 until 3) {
                if (d0 <= lens[i] || i == 2) {
                    val u = (d0 / lens[i]).coerceIn(0f, 1f)
                    return Pair(xs[i] + (xs[i + 1] - xs[i]) * u, ys[i] + (ys[i + 1] - ys[i]) * u)
                }
                d0 -= lens[i]
            }
            return Pair(xs[3], ys[3])
        }
        val shift = (t * 76f) % 38f
        var start = -38f + shift
        val c = Pal.hex("#fff1b0")
        while (start < total) {
            val a = maxOf(0f, start)
            val b = minOf(total, start + 14f)
            if (b > a) {
                val p0 = at(a); val pm = at((a + b) / 2f); val p1 = at(b)
                ui.line(sx(p0.first), sy(p0.second), sx(pm.first), sy(pm.second), 5f * k, c)
                ui.line(sx(pm.first), sy(pm.second), sx(p1.first), sy(p1.second), 5f * k, c)
            }
            start += 38f
        }
    }

    /** The light behind the door as it opens: the leaf's shape (a rectangle with an arch) in warm colours. */
    private fun drawDoorGlow(ui: Ui, a: Float) {
        val c = Pal.hex("#ffe29a")
        ui.rect(sx(1219f), sy(352f), 152f * k, 288f * k, c, a)
        val n = 16
        for (i in 0 until n) {
            val yTop = 352f - 128f * (i + 1) / n
            val yMid = 352f - 128f * (i + 0.5f) / n
            val f = yMid.let { (352f - it) / 128f }
            val half = 76f * sqrt(1f - f * f)
            ui.rect(sx(1295f - half), sy(yTop), 2f * half * k, 128f / n * k + 0.5f, c, a)
        }
        ui.glow(sx(1295f), sy(450f), 100f * k, Pal.hex("#fffbe6"), 0.9f * a)
    }

    private fun drawGoal(ui: Ui, y: Float) {
        val o = AtticGame.objective(d, s)
        val text = when (o.t) {
            "done" -> "انفتح الباب!"
            "machine" -> "وجدتَ كل التروس. اضغط على الآلة وركّبها."
            "lock" -> "الآلة تعمل. اضغط على الباب وحلّ الألغاز (تبقّى " + o.left + ")."
            else -> if (s.machine) "ابحث عن بقية الأشياء لتكتمل حروف القفل (تبقّى " + o.left + ")." else "ابحث عن الأشياء الضائعة في الغرفة (تبقّى " + o.left + ")."
        }
        val cw = Ui.DW - 28f - 130f
        ui.card(Ui.DW - 14f - cw, y, cw, 56f, 18f, Pal.hex("#1b110b"), Pal.LINE, 2f)
        val pulse = 0.65f + 0.35f * sin(t * 4f)
        ui.circle(Ui.DW - 14f - 24f, y + 28f, 7f, Pal.TEAL, pulse)
        val lines = ui.wrap(text, 23f, cw - 78f, Fonts.MED)
        val ly = y + 28f - (lines.size - 1) * 14f
        for ((i, ln) in lines.withIndex()) ui.text(ln, Ui.DW - 14f - 44f, ly + i * 28f, 23f, Pal.INK, Al.R, Fonts.MED)
        ui.card(14f, y, 118f, 56f, 18f, Pal.hex("#1b110b"), Pal.LINE, 2f)
        ui.text(s.found.size.toString() + "/" + d.items.size, 14f + 59f, y + 28f, 28f, Pal.GOLD, Al.C)
    }

    private fun trayContent() = d.items.size * (CW + CG) - CG + 24f

    private fun drawTray(ui: Ui, dt: Float, y: Float, h: Float, blocked: Boolean) {
        val content = trayContent()
        if (!trayInit) { trayInit = true; tray.pos = maxOf(0f, content - Ui.DW) }
        tray.update(ui, dt, 0f, y - 8f, Ui.DW, h + 8f, content, Ui.DW, !blocked)
        ui.rect(-ui.ox, y - 8f, ui.w, h + 16f + ui.h, Pal.PANEL)
        ui.rect(-ui.ox, y - 8f, ui.w, 2f, Pal.LINE)
        for ((i, it) in d.items.withIndex()) {
            val x = 12f + (d.items.size - 1 - i) * (CW + CG) - tray.pos
            if (x > Ui.DW + ui.ox || x + CW < -ui.ox) continue
            val on = AtticGame.has(s, it.id) && !flying.containsKey(it.id)
            val pop = if (on && landAt.containsKey(it.id)) 1f + 0.22f * sin(PI.toFloat() * ((t - landAt[it.id]!!) / 0.7f).coerceIn(0f, 1f)) else 1f
            ui.card(x, y, CW, h - 14f, 14f, Pal.PANEL2, if (on) Pal.GOLD2 else Pal.hex("#46321f"), 2f)
            val cx = x + CW / 2f
            val cy = y + 14f + 34f
            if (on) itemSprite(ui, it, cx, cy, 0.62f * pop, 0f)
            else itemSprite(ui, it, cx, cy, 0.62f, 0f, 0.38f, Pal.BLACK)
            if (it.kind == "tag" && on) {
                ui.circle(x + 20f, y + 20f, 17f, Pal.GOLD)
                ui.text(it.letter ?: "", x + 20f, y + 21f, 24f, Pal.hex("#2b1a0f"), Al.C)
            }
            val lines = ui.wrap(it.name, 19f, CW - 6f, Fonts.MED)
            for ((li, line) in lines.withIndex()) ui.text(line, cx, y + 98f + li * 22f, 19f, if (on) Pal.INK else Pal.MUTED, Al.C, Fonts.MED)
        }
    }

    private fun drawFlights(ui: Ui, trayY: Float) {
        val done = ArrayList<String>()
        for (f in flying.values) {
            val it = AtticGame.item(d, f.id) ?: continue
            val u = ((t - f.t0) / 0.78f).coerceIn(0f, 1f)
            val i = d.items.indexOf(it)
            val cx = (12f + (d.items.size - 1 - i) * (CW + CG) - tray.pos + CW / 2f).coerceIn(40f, Ui.DW - 40f)
            val cy = trayY + 14f + 34f
            val x0 = sx(f.x0)
            val y0 = sy(f.y0)
            val x: Float
            val y: Float
            val sc: Float
            if (u < 0.28f) {
                val e = Ease.outCubic(u / 0.28f)
                x = x0; y = y0 - 34f * e; sc = 1f + 0.3f * e
            } else {
                val e = Ease.inOutCubic((u - 0.28f) / 0.72f)
                x = Ease.lerp(x0, cx, e); y = Ease.lerp(y0 - 34f, cy, e); sc = Ease.lerp(1.3f, 0.42f, e)
            }
            itemSprite(ui, it, x, y, f.size / 100f * sc, it.rot.toFloat() * (1f - u), 1f - 0.05f * u)
            if (u >= 1f) done.add(f.id)
        }
        for (id in done) { flying.remove(id); landAt[id] = t }
    }

    private fun drawIntro(ui: Ui) {
        ui.scrim(0.82f)
        val cw = 620f
        val steps = listOf("اسحب الغرفة وابحث عن الأشياء الضائعة: مفتاح، كرسي، مصباح... وعلى كلٍّ منها حرف.", "ركّب التروس لتشغّل الآلة القديمة.", "اجمع الحروف على العجلة وحلّ الألغاز لتفتح الباب.")
        val rows = steps.map { ui.wrap(it, 26f, cw - 130f, Fonts.MED) }
        val body = rows.sumOf { maxOf(1, it.size) * 38 + 22 }.toFloat()
        val ch = 40f + 70f + 18f + 2 * 40f + 24f + body + 24f + 90f + 36f
        val x = (Ui.DW - cw) / 2f
        var y = (ui.h - ch) / 2f
        ui.card(x, y, cw, ch, 30f, Pal.hex("#241810"), Pal.hex("#6b4a2a"), 3f)
        y += 40f
        ui.text("العلّية", Ui.DW / 2f, y + 35f, 64f, Pal.GOLD, Al.C)
        y += 70f + 18f
        ui.text("غرفة منسيّة فوق البيت، وبابٌ موصد.", Ui.DW / 2f, y + 14f, 26f, Pal.MUTED, Al.C, Fonts.MED)
        ui.text("ابحث، شغّل، ثم افتح.", Ui.DW / 2f, y + 54f, 26f, Pal.MUTED, Al.C, Fonts.MED)
        y += 80f + 24f
        for ((n, lines) in rows.withIndex()) {
            ui.circle(x + cw - 50f, y + 19f, 21f, Pal.TEAL)
            ui.text("" + (n + 1), x + cw - 50f, y + 20f, 26f, Pal.hex("#0c2a26"), Al.C)
            for ((li, ln) in lines.withIndex()) ui.text(ln, x + cw - 90f, y + 19f + li * 38f, 26f, Pal.INK, Al.R, Fonts.MED)
            y += maxOf(1, lines.size) * 38f + 22f
        }
        y += 24f
        if (ui.button(x + 60f, y, cw - 120f, 90f, "ابدأ", true, true, 32f, icon = "play")) intro = false
    }

    override fun demo(stage: Int) {
        when (stage) {
            0 -> intro = false
            1 -> { val it = AtticGame.item(d, "key")!!; run(AtticIntent.Tap(it.x, it.y, k.toDouble())) }
            2 -> { // everything but the last tag
                for (it in d.items) if (it.id != "dallah" && !AtticGame.has(s, it.id)) s.found.add(it.id)
                for (it in d.items) landAt[it.id] = t - 5f
                flying.clear()
            }
            3 -> gears.show()
            4 -> {
                val sol = d.board.solution
                for ((peg, r) in sol.withIndex()) run(AtticIntent.Place(peg, r))
            }
            5 -> { gears.close(); lock.show() }
            6 -> { val r = d.riddles[0]; run(AtticIntent.Word(Text.norm(r.a), nowMs())) }
            7 -> {
                lock.close()
                for (it in d.items) if (!AtticGame.has(s, it.id)) s.found.add(it.id)
                for (i in d.riddles.indices) if (!s.lock.solved[i]) run(AtticIntent.Word(Text.norm(d.riddles[i].a), nowMs()))
            }
        }
    }

    override fun dispose() {
        vig.dispose()
        api.ui.art.free("at_")
    }

    companion object {
        private const val CW = 100f
        private const val CG = 8f
    }
}
