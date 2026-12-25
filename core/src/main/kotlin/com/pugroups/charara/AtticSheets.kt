package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.pugroups.charara.logic.AtticData
import com.pugroups.charara.logic.AtticEvent
import com.pugroups.charara.logic.AtticGame
import com.pugroups.charara.logic.AtticIntent
import com.pugroups.charara.logic.AtticState
import com.pugroups.charara.logic.GearResult
import com.pugroups.charara.logic.Gears
import com.pugroups.charara.logic.Lock
import com.pugroups.charara.logic.Rng
import com.pugroups.charara.logic.Text
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** What the two sheets (gears, lock) need from the attic screen. */
interface AtticHost {
    val d: AtticData
    val s: AtticState
    val sfx: Sfx
    fun run(intent: AtticIntent): List<AtticEvent>
    fun hint(scope: String, i: Int)
    fun say(msg: String, sec: Float = 2.6f)
    fun hintLeft(): Int
    fun nowMs(): Long
}

private fun dashedRing(ui: Ui, cx: Float, cy: Float, r: Float, w: Float, c: Color, a: Float = 1f, dashes: Int = 12) {
    val step = (2 * PI / dashes).toFloat()
    for (i in 0 until dashes) {
        val a0 = i * step
        val a1 = a0 + step * 0.5f
        ui.line(cx + r * cos(a0), cy + r * sin(a0), cx + r * cos(a1), cy + r * sin(a1), w, c, a)
    }
}

/** The machine's gear board: put the gears you found on the pegs so that the motion reaches the door. Board units are 400 x 260. */
class GearSheet(private val h: AtticHost) {
    var open = false
        private set
    private var sel = 0
    private var hintPeg = -1
    private var t = 0f
    private var held: String? = null
    private var heldClass = ""
    private var heldUntil = 0f

    fun show() { open = true; sel = 0; hintPeg = -1; held = null }
    fun close() { open = false }

    /** The hint says which gear goes on which peg: select it and light the peg. */
    fun hint(peg: Int, r: Int) { sel = r; hintPeg = peg; say("", "ضع الترس المحدد على المسمار المضيء.") }

    private fun say(cls: String, msg: String) { held = msg; heldClass = cls; heldUntil = t + 2.2f }

    private fun status(res: GearResult): Pair<String, String> {
        val s = h.s
        val have = AtticGame.gearsFound(h.d, s).size
        val used = s.placed.count { it > 0 }
        if (s.machine) return Pair("good", "اشتغلت الآلة! الطاقة تسري الآن إلى الباب.")
        if (res.jam.any { it }) return Pair("bad", "ترسان يتصادمان لأن أسنانهما متداخلة. حرّك أحدهما إلى مسمار آخر.")
        if (used == 0) return Pair("", if (have < 3) "معك $have من 3 تروس. ابحث عن الباقي في الغرفة." else "صِل الترس الأيسر بالأيمن: اختر ترسًا ثم المسمار الذي تتلامس عنده الأسنان.")
        val pw = res.powered.count { it }
        return Pair("", if (pw > 0) "الحركة وصلت إلى $pw من التروس، ولم تصل إلى الترس الأيمن بعد." else "لم يلامس أي ترس الترس الأيسر بعد. قرّب ترسًا منه.")
    }

    private fun gear(ui: Ui, cx: Float, cy: Float, r: Int, ang: Float, tint: Color, kb: Float, a: Float = 1f) {
        val name = "gear_$r"
        val size = 2f * ui.art.half(name) * kb
        ui.sprite(name, cx, cy, size, size, ang, tint, a)
    }

    private fun spinAng(r: Float, depth: Int): Float {
        val period = 7f * r / 34f
        val dir = if (depth % 2 != 0) -1f else 1f
        return dir * (t / period) * 360f
    }

    fun draw(ui: Ui, dt: Float, top: Float) {
        t += dt
        val s = h.s
        val b = h.d.board
        val res = Gears.evaluate(b, s.placed)
        ui.gradV(-ui.ox, top, ui.w, ui.h - top, Pal.hex("#2b1d13"), Pal.hex("#1a110b"))
        ui.text("الآلة القديمة", Ui.DW - 22f, top + 42f, 38f, Pal.GOLD, Al.R)
        if (ui.iconButton("close", 14f, top + 10f, 64f)) { close(); return }
        ui.rect(-ui.ox, top + 84f, ui.w, 2f, Pal.LINE)

        // ---- the board ----
        val bx = 14f
        val by = top + 100f
        val bw = Ui.DW - 28f
        val kb = bw / b.w.toFloat()
        val bh = b.h.toFloat() * kb
        fun X(v: Double) = bx + v.toFloat() * kb
        fun Y(v: Double) = by + v.toFloat() * kb
        ui.card(bx, by, bw, bh, 22f, Pal.hex("#10161b"), Pal.hex("#26303a"), 4f)
        for (p in listOf(12.0 to 12.0, 388.0 to 12.0, 12.0 to 248.0, 388.0 to 248.0)) ui.circle(X(p.first), Y(p.second), 3.4f * kb, Pal.hex("#5d6a75"))

        // source gear (copper, always turning) and the gear that leads to the door
        gear(ui, X(b.src.x), Y(b.src.y), b.src.r.toInt(), spinAng(34f, 0), Pal.hex("#e8a878"), kb)
        val sx = X(b.src.x); val sy = Y(b.src.y)
        ui.line(sx - 1f * kb, sy - 13f * kb, sx - 5f * kb, sy - 1f * kb, 4.4f * kb, Pal.hex("#ffe08a"))
        ui.line(sx - 5f * kb, sy - 1f * kb, sx + 3f * kb, sy - 1f * kb, 4.4f * kb, Pal.hex("#ffe08a"))
        ui.line(sx + 3f * kb, sy - 1f * kb, sx - 3f * kb, sy + 13f * kb, 4.4f * kb, Pal.hex("#ffe08a"))
        val dx = X(b.dst.x); val dy = Y(b.dst.y)
        if (res.dstPowered) ui.ring(dx, dy, (b.dst.r.toFloat() + 2f) * kb, Pal.TEAL, 0.95f)
        gear(ui, dx, dy, b.dst.r.toInt(), if (res.dstPowered) spinAng(34f, res.dstDepth) else 0f, Pal.WHITE, kb)
        val arrow = Pal.hex("#ffe08a")
        ui.line(dx - 9f * kb, dy, dx + 9f * kb, dy, 3f * kb, arrow)
        ui.line(dx + 3f * kb, dy - 7f * kb, dx + 9f * kb, dy, 3f * kb, arrow)
        ui.line(dx + 3f * kb, dy + 7f * kb, dx + 9f * kb, dy, 3f * kb, arrow)
        ui.text("مصدر الحركة", sx, Y(b.src.y + 56), 12f * kb, Pal.hex("#8fa0ad"), Al.C, Fonts.MED)
        ui.text("إلى الباب", dx, Y(b.dst.y + 56), 12f * kb, Pal.hex("#8fa0ad"), Al.C, Fonts.MED)

        // gears on pegs
        for ((i, p) in b.pegs.withIndex()) {
            val r = s.placed[i]
            if (r <= 0) continue
            val jam = res.jam[i]
            val pw = res.powered[i]
            val ang = if (jam) 2.5f * sin(t * 2f * PI.toFloat() / 0.18f) else if (pw) spinAng(r.toFloat(), res.depth[i]) else 0f
            if (pw && !jam) ui.ring(X(p.x), Y(p.y), (r + 2f) * kb, Pal.TEAL, 0.95f)
            gear(ui, X(p.x), Y(p.y), r, ang, if (jam) Pal.hex("#ff8a78") else Pal.WHITE, kb)
        }
        // pegs
        for ((i, p) in b.pegs.withIndex()) {
            val hl = hintPeg == i
            val up = sel > 0 && s.placed[i] == 0
            if (s.placed[i] == 0) dashedRing(ui, X(p.x), Y(p.y), 11f * kb, (if (hl) 3f else 1.6f) * kb, if (hl) Pal.hex("#ffe08a") else if (up) Pal.hex("#e9bb62") else Pal.hex("#7b6532"))
            ui.circle(X(p.x), Y(p.y), 4.8f * kb, Pal.hex("#1a0e06"))
            ui.circle(X(p.x), Y(p.y), 3.8f * kb, if (hl) Pal.hex("#ffe08a") else Pal.hex("#d4a23c"))
            if (hl) for (n in 0 until 2) {
                val u = ((t + n * 0.55f) % 1.1f) / 1.1f
                ui.ring(X(p.x), Y(p.y), 20f * kb * (0.5f + 1.2f * u), Pal.hex("#ffe08a"), 1f - u)
            }
        }
        if (s.machine) for (c in listOf(b.src, b.dst)) {
            val u = (t % 1.2f) / 1.2f
            ui.ring(X(c.x), Y(c.y), 40f * kb * (0.5f + 1.2f * u), Pal.hex("#ffe08a"), 1f - u)
        }

        // taps on the board
        if (ui.tapped(bx, by, bw, bh)) {
            val x = (ui.ptr.tapX - bx) / kb
            val y = (ui.ptr.tapY - by) / kb
            var best = -1
            var bd = 1e9
            for ((i, p) in b.pegs.withIndex()) {
                val d = hypot(p.x - x, p.y - y)
                val lim = if (s.placed[i] > 0) s.placed[i].toDouble() else 26.0
                if (d < lim && d < bd) { bd = d; best = i }
            }
            if (best < 0) sel = 0
            else if (sel > 0) { val r = sel; sel = 0; hintPeg = -1; h.run(AtticIntent.Place(best, r)) }
            else if (s.placed[best] > 0) h.run(AtticIntent.Place(best, 0))
            else say("", "اختر ترسًا من الأسفل أولًا، ثم المسمار.")
        }

        // ---- the note ----
        var cls = ""
        var msg: String
        if (held != null && t < heldUntil) { msg = held!!; cls = heldClass } else { held = null; val st = status(res); cls = st.first; msg = st.second }
        val ny = by + bh + 16f
        val lines = ui.wrap(msg, 26f, Ui.DW - 60f, Fonts.MED)
        for ((i, ln) in lines.withIndex()) ui.text(ln, Ui.DW / 2f, ny + 24f + i * 38f, 26f, if (cls == "bad") Pal.RED else if (cls == "good") Pal.TEAL else Pal.INK, Al.C, Fonts.MED)

        // ---- the gears you hold ----
        val ty = ny + 92f
        val bs = 128f
        val gap = 18f
        val x0 = (Ui.DW - (3 * bs + 2 * gap)) / 2f
        val have = AtticGame.gearsFound(h.d, s)
        for ((idx, r) in b.radii.withIndex()) {
            val x = x0 + (b.radii.size - 1 - idx) * (bs + gap)
            val found = have.contains(r)
            val used = s.placed.contains(r)
            val on = sel == r
            ui.card(x, ty, bs, bs, 22f, Pal.PANEL2, if (on) Pal.GOLD else if (used) Pal.hex("#6b4a2a") else Pal.hex("#46321f"), if (on) 4f else 2f, if (found) 1f else 0.7f)
            if (on) ui.glow(x + bs / 2f, ty + bs / 2f, bs * 0.8f, Pal.GOLD, 0.25f)
            val name = "gear_$r"
            val size = 2f * ui.art.half(name) * 1.25f
            ui.sprite(name, x + bs / 2f, ty + bs / 2f, size, size, 0f, if (found) Pal.WHITE else Pal.BLACK, if (found) (if (used) 0.35f else 1f) else 0.3f)
            if (ui.tapped(x, ty, bs, bs)) {
                if (!found) say("", "لم تجد هذا الترس بعد. ابحث عنه في الغرفة.")
                else {
                    val peg = s.placed.indexOf(r)
                    if (peg >= 0) h.run(AtticIntent.Place(peg, 0))
                    else { sel = if (sel == r) 0 else r; hintPeg = -1; h.sfx.tick() }
                }
            }
        }

        // ---- buttons ----
        val ry = ty + bs + 18f
        val left = h.hintLeft()
        val hintLabel = if (left > 0) "تلميح ($left)" else "تلميح"
        if (ui.button(Ui.DW / 2f + 8f, ry, 330f, 80f, hintLabel, false, left == 0, 28f, icon = "hint")) h.hint("gears", -1)
        if (ui.button(Ui.DW / 2f - 8f - 330f, ry, 330f, 80f, "إزالة التروس", false, true, 28f, icon = "eraser")) {
            for ((i, r) in s.placed.copyOf().withIndex()) if (r > 0) h.run(AtticIntent.Place(i, 0))
            sel = 0; hintPeg = -1
        }
    }
}

/** The door lock: a letter wheel (the letters you found, a question mark for the rest) answers the riddles. */
class LockSheet(private val h: AtticHost) {
    var open = false
        private set
    var active = 0
        private set
    private val wheel = WheelWidget(AtticGame.wheelLetters(h.d), 11, h.sfx, "") { onSubmit(it) }
    private var t = 0f
    private var shakeAt = -10f
    private var solvedAt = -10f

    init {
        wheel.showPreview = false
        wheel.showButtons = false
    }

    fun show() {
        open = true
        val next = Lock.nextOpen(h.s.lock, 0)
        if (h.s.lock.solved[active] && next >= 0) active = next
        wheel.clear()
    }

    fun close() { open = false; wheel.clear() }

    /** A letter was revealed in riddle e.i. */
    fun onHint(e: AtticEvent.HintLetter) { active = e.i; h.sfx.tick() }

    /** Reacts to a word result so the player sees why. */
    fun onWord(e: AtticEvent.Word) {
        when (e.r) {
            "solved" -> { active = e.i; solvedAt = t; h.sfx.right() }
            "again" -> { h.sfx.wrong(); shakeAt = t; wheel.flash("again", "وجدتَ هذه من قبل", 0.65f) }
            else -> { h.sfx.wrong(); shakeAt = t }
        }
    }

    private fun onSubmit(word: String): String? {
        val ev = h.run(AtticIntent.Word(word, h.nowMs()))
        val e = ev.firstOrNull { it is AtticEvent.Word } as? AtticEvent.Word ?: return null
        return when (e.r) { "solved" -> "good"; "again" -> null; else -> "bad" }
    }

    fun draw(ui: Ui, dt: Float, top: Float) {
        t += dt
        val s = h.s
        val d = h.d
        val R = d.riddles
        ui.gradV(-ui.ox, top, ui.w, ui.h - top, Pal.hex("#2b1d13"), Pal.hex("#1a110b"))
        ui.text("قفل الباب", Ui.DW - 22f, top + 42f, 38f, Pal.GOLD, Al.R)
        if (ui.iconButton("close", 14f, top + 10f, 64f)) { close(); return }
        ui.rect(-ui.ox, top + 84f, ui.w, 2f, Pal.LINE)

        val have = AtticGame.wheelHave(d, s)
        wheel.dim = BooleanArray(have.size) { !have[it] }

        // tabs
        val tabY = top + 100f
        val ts = 64f
        val tg = 12f
        val tw = R.size * ts + (R.size - 1) * tg
        for (i in R.indices) {
            val x = Ui.DW / 2f + tw / 2f - (i + 1) * ts - i * tg
            val on = i == active
            val done = s.lock.solved[i]
            ui.card(x, tabY, ts, ts, 16f, Pal.PANEL2, if (on) Pal.GOLD else if (done) Pal.TEAL else Pal.hex("#46321f"), if (on) 3f else 2f)
            ui.text((i + 1).toString(), x + ts / 2f, tabY + ts / 2f + 1f, 30f, if (on) Pal.GOLD else if (done) Pal.TEAL else Pal.MUTED, Al.C)
            if (ui.tapped(x, tabY, ts, ts)) { active = i; h.sfx.tick() }
        }

        // the riddle
        val r = R[active]
        val ans = Text.chars(Text.norm(r.a))
        val solved = s.lock.solved[active]
        val cw = Ui.DW - 28f
        val qLines = ui.wrap(r.q, 30f, cw - 56f, Fonts.MED)
        val known = HashSet<String>()
        for ((i, c) in wheel.wheel.letters.withIndex()) if (have[i]) known.add(Text.norm(c))
        val miss = ans.count { !known.contains(it) }
        val note = if (solved) r.note else if (miss > 0) "ينقصك $miss " + (if (miss == 1) "حرف" else "حروف") + " لهذا اللغز. ابحث عن بقية الأشياء في الغرفة." else ""
        val nLines = if (note.isEmpty()) emptyList() else ui.wrap(note, 24f, cw - 56f, Fonts.MED)
        val n = ans.size
        val sw = minOf(64f, (cw - 56f - (n - 1) * 8f) / n)
        val sh = sw * 1.2f
        val cy = tabY + ts + 14f
        val ch = 22f + qLines.size * 44f + 14f + sh + 12f + (if (nLines.isEmpty()) 0f else nLines.size * 34f + 6f) + 16f
        ui.card(14f, cy, cw, ch, 26f, Pal.hex("#241810"), Pal.LINE, 2f)
        for ((i, ln) in qLines.withIndex()) ui.text(ln, Ui.DW / 2f, cy + 22f + 22f + i * 44f, 30f, Pal.INK, Al.C, Fonts.MED)
        val sy = cy + 22f + qLines.size * 44f + 14f
        val tw2 = n * sw + (n - 1) * 8f
        val reveal = s.lock.reveal[active]
        for (k in 0 until n) {
            val x = Ui.DW / 2f + tw2 / 2f - (k + 1) * sw - k * 8f
            val rad = sw * 0.25f
            if (solved) {
                val pu = ((t - solvedAt - k * 0.05f) / 0.5f).coerceIn(0f, 1f)
                val bump = if (solvedAt > 0f && t - solvedAt < 0.8f) 1f + 0.16f * sin(PI.toFloat() * pu) else 1f
                val xx = x + sw * (1f - bump) / 2f
                val yy = sy + sh * (1f - bump) / 2f
                ui.rrect(xx, yy, sw * bump, sh * bump, rad, Pal.hex("#f6dc94"))
                ui.rrectV(xx + 2f, yy + 2f, sw * bump - 4f, sh * bump - 4f, rad, Pal.hex("#f0cb78"), Pal.hex("#c8952e"))
                ui.text(ans[k], xx + sw * bump / 2f, yy + sh * bump / 2f + 1f, sw * 0.62f * bump, Pal.hex("#2b1a0f"), Al.C)
            } else {
                ui.rrect(x, sy, sw, sh, rad, Pal.hex("#55402a"))
                ui.rrect(x + 1.5f, sy + 1.5f, sw - 3f, sh - 3f, rad, Pal.hex("#2b1d13"))
                if (k < reveal) ui.text(ans[k], x + sw / 2f, sy + sh / 2f + 1f, sw * 0.62f, Pal.hex("#8a7650"), Al.C)
            }
        }
        for ((i, ln) in nLines.withIndex()) ui.text(ln, Ui.DW / 2f, sy + sh + 12f + 17f + i * 34f, 24f, Pal.TEAL, Al.C, Fonts.MED)

        // what is being formed
        val py = cy + ch + 14f
        val fk = wheel.flashKind
        val shake = if (t - shakeAt < 0.4f) sin((t - shakeAt) * 50f) * 8f * (1f - (t - shakeAt) / 0.4f) else 0f
        val shown = wheel.flashText ?: wheel.wheel.word()
        ui.text(shown, Ui.DW / 2f + shake, py + 30f, 52f, if (fk == "good") Pal.TEAL else if (fk == "bad" || fk == "again") Pal.RED else Pal.INK, Al.C)

        // the wheel
        val btnH = 84f
        val avail = ui.h - (py + 64f) - (btnH + 28f) - 8f
        val S = avail.coerceIn(240f, 520f)
        val wy = py + 64f + maxOf(0f, (avail - S) / 2f)
        wheel.draw(ui, wy, S, dt)

        // buttons
        val by = ui.h - btnH - 20f
        val bw = (Ui.DW - 28f - 3 * 10f) / 4f
        val labels = listOf("تأكيد", "خلط", "تلميح", "حذف")
        val icons = listOf("check", "shuffle", "hint", "redo")
        val left = h.hintLeft()
        for (i in 0 until 4) {
            val x = Ui.DW - 14f - (i + 1) * bw - i * 10f
            val main = i == 0
            val enabled = i != 2 || left == 0
            val label = if (i == 2 && left > 0) "$left" else labels[i]
            val tap = ui.button(x, by, bw, btnH, "", main, enabled)
            val ink = if (main) Pal.hex("#2b1a0f") else if (enabled) Pal.INK else Pal.MUTED
            val tw3 = ui.textW(label, 24f)
            val total = 30f + 8f + tw3
            val rx = x + bw / 2f + total / 2f
            ui.icon(icons[i], rx - 15f, by + btnH / 2f, 30f, ink)
            ui.text(label, rx - 38f, by + btnH / 2f, 24f, ink, Al.R)
            if (tap) when (i) {
                0 -> wheel.submitNow()
                1 -> if (!wheel.locked) { wheel.wheel.shuffle(Rng((h.nowMs() and 0xffff).toInt())); h.sfx.tick() }
                2 -> h.hint("lock", active)
                else -> if (!wheel.locked) wheel.wheel.backspace()
            }
        }
    }
}
