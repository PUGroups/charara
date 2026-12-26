package com.pugroups.charara

import com.pugroups.charara.logic.Kept
import com.pugroups.charara.logic.Keep
import com.pugroups.charara.logic.J
import com.pugroups.charara.logic.Quiz
import com.pugroups.charara.logic.QuizLevel
import com.pugroups.charara.logic.QuizState
import com.pugroups.charara.logic.Text
import kotlin.math.sin

/**
 * The riddle levels. One riddle at a time: read the clue, form the answer on the letter wheel (swipe or tap). The slots above
 * the wheel show the letters as they are chosen; a full selection made by taps is checked at once. Hints reveal letters.
 */
class QuizView(private val api: GameApi, private val cfg: QuizLevel) : GameView() {
    private val st: QuizState = Quiz.create(cfg)
    private val total = cfg.riddles.size
    private var t = 0f
    private var over = false
    private val wrong = Mistakes(api, 5, "خمس إجابات خاطئة. اقرأ اللغز بتمهّل في المرة القادمة.")
    /** The wrong answers to the riddle on show: the same one again is not a new mistake. */
    private val tried = HashSet<String>()
    private var wheel: WheelWidget? = null
    private var typed = ""
    private var panel = false
    private var solvedAt = -1f
    private var autoAt = -1f
    private var badAt = -10f
    private var okAt = -10f
    private var cardAt = 0f

    init {
        api.title(api.level.name)
        api.pill(wrong.pill)
        api.enableHint(true)
        buildWheel()
    }

    private fun ans(): List<String> = Text.chars(Quiz.answer(cfg, st.at))

    private fun buildWheel() {
        val a = ans()
        val w = WheelWidget(Quiz.ring(cfg, st.at), api.level.ref * 17 + st.at, api.sfx, "") { judged(it) }
        w.showPreview = false
        w.wheel.max = a.size
        w.onChange = { word ->
            typed = word
            if (w.wheel.tap && w.wheel.sel.size == a.size) autoAt = t + 0.26f
        }
        wheel = w
        tried.clear()
        typed = ""
        panel = false
        solvedAt = -1f
        autoAt = -1f
        cardAt = t
    }

    private fun judged(word: String): String? {
        if (over) return null
        val r = Quiz.submit(st, cfg, word)
        if (r.r == "right") {
            api.sfx.right()
            wheel?.locked = true
            okAt = t
            solvedAt = t + 0.65f
            return null
        }
        if (r.r == "wrong" || r.r == "short") {
            api.sfx.wrong()
            badAt = t
            if (r.r == "wrong" && tried.add(Text.norm(word))) { if (wrong.add()) { over = true; wheel?.locked = true }; api.pill(wrong.pill) }
            return "bad"
        }
        return null
    }

    private fun finish() {
        if (over) return
        over = true
        val stars = Quiz.potential(st)
        val m = Quiz.mistakes(st)
        val parts = ArrayList<String>()
        parts.add("أجبتَ عن كل الألغاز.")
        parts.add(if (m == 0) "بلا أخطاء ولا تلميحات!" else "عدد الأخطاء والتلميحات: $m.")
        if (stars < 3) parts.add("للنجوم الثلاث: لا تزد على خطأ أو تلميح واحد.")
        api.win(stars, parts.joinToString(" "))
    }

    override fun demo(stage: Int) {
        val w = wheel ?: return
        val letters = ans()
        if (stage == 0) { for (ch in letters.take(2)) w.wheel.key(ch) }
        else { w.wheel.clear(); for (ch in letters) w.wheel.key(ch); w.submitNow() }
    }

    override fun keep(lost: Boolean): Kept =
        if (st.solved.all { it } || (st.solved.none { it } && Quiz.mistakes(st) == 0)) emptyMap()
        else mapOf("at" to st.at, "s" to Keep.bits(st.solved), "r" to st.reveal.toList(), "x" to st.wrong, "hn" to st.hints, "w" to if (lost) 0 else wrong.n)
    override fun resume(j: J) {
        Keep.bits(j["s"], st.solved); Keep.ints(j["r"], st.reveal)
        require(!st.solved.all { it })
        st.at = j["at"].int; st.wrong = j["x"].int; st.hints = j["hn"].int
        if (st.solved[st.at]) Quiz.next(st)
        wrong.resume(j["w"].int)
        api.pill(wrong.pill)
        buildWheel()
    }

    override fun hint(): Boolean {
        if (over || st.solved[st.at]) return false
        val h = Quiz.hint(st, cfg)
        if (h == null) { api.toast("لا مزيد من التلميحات لهذا اللغز."); return false }
        api.sfx.lift()
        if (Quiz.mistakes(st) == 2) api.toast("بعد خطأ أو تلميح واحد لن تنال النجوم الثلاث.", 2.6f)
        return true
    }

    override fun draw(ui: Ui, dt: Float, top: Float) {
        t += dt
        wrong.tick(dt)
        if (solvedAt in 0f..t) { solvedAt = -1f; panel = true; wheel = null; cardAt = t }
        if (autoAt in 0f..t) { autoAt = -1f; val w = wheel; if (w != null && !w.locked && !over) w.submitNow() }

        // chips
        val gy = top + 12f
        ui.card(Ui.DW - 14f - 330f, gy, 330f, 54f, 27f, Pal.PANEL2, Pal.hex("#46321f"), 2f)
        ui.text("اللغز", Ui.DW - 14f - 28f, gy + 27f, 22f, Pal.MUTED, Al.R, Fonts.MED)
        ui.text((st.at + 1).toString() + "/" + total, Ui.DW - 14f - 330f + 24f, gy + 27f, 26f, Pal.INK, Al.L)
        ui.card(14f, gy, 330f, 54f, 27f, Pal.PANEL2, Pal.hex("#46321f"), 2f)
        ui.text("النجوم", 14f + 330f - 28f, gy + 27f, 22f, Pal.MUTED, Al.R, Fonts.MED)
        val pot = Quiz.potential(st)
        for (i in 0 until 3) ui.icon("star", 14f + 36f + i * 40f, gy + 27f, 32f, if (i < pot) Pal.GOLD else Pal.hex("#4a3a28"))

        // the riddle card
        val r = cfg.riddles[st.at]
        val cw = 640f
        val cx = (Ui.DW - cw) / 2f
        val qLines = ui.wrap(r.q, 34f, cw - 56f, Fonts.MED)
        val lineH = 56f
        val ch = 44f + qLines.size * lineH + 26f
        val cy = gy + 54f + 18f
        val u = Ease.outCubic(((t - cardAt) / 0.3f).coerceIn(0f, 1f))
        val rise = (1f - u) * 26f
        ui.card(cx, cy + rise, cw, ch, 30f, Pal.hex("#241810"), Pal.LINE, 2f, u)
        ui.text("اللغز " + (st.at + 1) + " من " + total, Ui.DW / 2f, cy + 30f + rise, 22f, Pal.MUTED, Al.C, Fonts.MED, u)
        for ((i, ln) in qLines.withIndex()) ui.text(ln, Ui.DW / 2f, cy + 44f + 30f + i * lineH + rise, 34f, Pal.INK, Al.C, Fonts.MED, u)

        // the slots
        val a = ans()
        val n = a.size
        val sw = minOf(80f, (Ui.DW - 60f - (n - 1) * 10f) / n)
        val sh = sw * 1.2f
        val sy = cy + ch + 24f
        val solved = st.solved[st.at]
        val tw = n * sw + (n - 1) * 10f
        val shake = sin((t - badAt) * 50f) * 8f * (1f - ((t - badAt) / 0.4f).coerceIn(0f, 1f))
        val tl = Text.chars(typed)
        for (k in 0 until n) {
            val x = Ui.DW / 2f + tw / 2f - (k + 1) * sw - k * 10f + (if (t - badAt < 0.4f) shake else 0f)
            val rad = sw * 0.27f
            val size = sw * 0.62f
            when {
                solved -> {
                    val pu = ((t - okAt - k * 0.07f) / 0.45f).coerceIn(0f, 1f)
                    val sc = 0.6f + 0.4f * Ease.outBack(pu)
                    val xx = x + sw * (1f - sc) / 2f
                    val yy = sy + sh * (1f - sc) / 2f
                    ui.rrect(xx, yy, sw * sc, sh * sc, rad, Pal.hex("#f6dc94"), pu.coerceAtLeast(0.01f))
                    ui.rrectV(xx + 2f, yy + 2f, sw * sc - 4f, sh * sc - 4f, rad, Pal.hex("#f6d98a"), Pal.hex("#cf9b33"), pu.coerceAtLeast(0.01f))
                    if (pu > 0f) ui.text(a[k], xx + sw * sc / 2f, yy + sh * sc / 2f + 1f, size * sc, Pal.hex("#2b1a0f"), Al.C, a = pu.coerceAtLeast(0.01f))
                }
                else -> {
                    val isTyped = k < tl.size
                    ui.rrect(x, sy, sw, sh, rad, if (isTyped) Pal.TEAL else Pal.hex("#55402a"))
                    ui.rrect(x + 2f, sy + 2f, sw - 4f, sh - 4f, rad, Pal.hex("#2b1d13"))
                    if (isTyped) ui.text(tl[k], x + sw / 2f, sy + sh / 2f + 1f, size, Pal.INK, Al.C)
                    else if (k < st.reveal[st.at]) ui.text(a[k], x + sw / 2f, sy + sh / 2f + 1f, size, Pal.hex("#8a7650"), Al.C)
                }
            }
        }

        // the wheel, or the note and the button once the riddle is solved
        val areaTop = sy + sh + 20f
        val areaH = ui.h - areaTop - 12f
        val w = wheel
        if (w != null) {
            var S = minOf(520f, Ui.DW - 80f)
            while (w.height(S) > areaH && S > 240f) S -= 4f
            val hh = w.height(S)
            w.draw(ui, areaTop + maxOf(0f, (areaH - hh) / 2f), S, dt)
        } else if (panel) {
            val last = Quiz.done(st)
            val pw = 600f
            val lines = ui.wrap(r.note, 32f, pw - 60f, Fonts.MED)
            val ph = 36f + lines.size * 54f + 30f + 90f + 30f
            val py = areaTop + maxOf(0f, (areaH - ph) / 2f)
            val pu = Ease.outCubic(((t - cardAt) / 0.3f).coerceIn(0f, 1f))
            val pr = (1f - pu) * 26f
            ui.card((Ui.DW - pw) / 2f, py + pr, pw, ph, 30f, Pal.hex("#1b110b"), Pal.LINE, 2f, pu)
            for ((i, ln) in lines.withIndex()) ui.text(ln, Ui.DW / 2f, py + 36f + 27f + i * 54f + pr, 32f, Pal.TEAL, Al.C, Fonts.MED, pu)
            if (ui.button((Ui.DW - 380f) / 2f, py + ph - 30f - 90f + pr, 380f, 90f, if (last) "عرض النتيجة" else "اللغز التالي", true, true, 30f, icon = if (last) "star" else "play")) {
                if (last) finish() else { Quiz.next(st); buildWheel() }
            }
        }
    }
}
