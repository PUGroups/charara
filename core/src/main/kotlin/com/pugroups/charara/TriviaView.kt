package com.pugroups.charara

import com.pugroups.charara.logic.Kept
import com.pugroups.charara.logic.Keep
import com.pugroups.charara.logic.J
import com.pugroups.charara.logic.Trivia
import com.pugroups.charara.logic.TriviaLevel
import com.pugroups.charara.logic.TriviaState
import kotlin.math.sin

/**
 * The contest levels: a few questions on one subject, each with four options. A wrong touch crosses the option out and the player tries
 * again; the right one turns green and a short note explains the answer. Mistakes and hints cost stars, and the second mistake
 * of a contest loses it, and a heart.
 */
class TriviaView(private val api: GameApi, private val cfg: TriviaLevel) : GameView() {
    private val st: TriviaState = Trivia.create(cfg, api.level.ref + 1)
    private val total = cfg.qs.size
    private var t = 0f
    private var over = false
    private var cardAt = 0f
    private var solvedAt = -10f
    /** When the contest was lost; the last wrong option is seen for a moment before the card comes. */
    private var lostAt = -1f
    private val badAt = FloatArray(Trivia.OPTIONS) { -10f }

    init {
        api.title(api.level.name)
        count()
        api.enableHint(true)
    }

    private fun count() = api.pill("الأخطاء ${st.wrong}/${Trivia.WRONG_MAX}")

    private fun pick(place: Int) {
        if (over) return
        val r = Trivia.pick(st, place)
        when (r.r) {
            "right" -> { api.sfx.right(); solvedAt = t }
            "wrong" -> {
                api.sfx.wrong()
                badAt[place] = t
                count()
                if (Trivia.lost(st)) { over = true; lostAt = t } else api.toast(if (api.level.id == "C") "انتبه: خطأ آخر ينهي المحاولة." else "انتبه: خطأ آخر وتخسر قلبًا.", 2.4f)
            }
        }
    }

    private fun advance() {
        if (over) return
        if (Trivia.next(st)) { cardAt = t; solvedAt = -10f; badAt.fill(-10f) } else finish()
    }

    private fun finish() {
        if (over) return
        over = true
        val m = st.mistakes()
        val stars = Trivia.potential(st)
        val parts = ArrayList<String>()
        parts.add("أجبتَ عن أسئلة المسابقة كلها.")
        parts.add(if (m == 0) "بلا أخطاء ولا تلميحات!" else "عدد الأخطاء والتلميحات: $m.")
        if (stars < 3) parts.add("للنجوم الثلاث: لا تزد على خطأ أو تلميح واحد.")
        api.win(stars, parts.joinToString(" "))
    }

    /** After a loss there are two mistakes to make again, but those made still count for the stars. */
    override fun keep(lost: Boolean): Kept {
        val k = Trivia.keep(st)
        return if (k.isEmpty() || !lost) k else k + mapOf("w" to 0, "h" to st.mistakes())
    }
    override fun resume(j: J) { Trivia.resume(st, j); st.wrong = st.wrong.coerceIn(0, Trivia.WRONG_MAX - 1); count() }

    override fun hint(): Boolean {
        if (over || st.solved) return false
        if (Trivia.hint(st) == 0) { api.toast("لم يبقَ ما يُحذف من خيارات هذا السؤال."); return false }
        api.sfx.lift()
        if (st.mistakes() == 2) api.toast("بعد خطأ أو تلميح واحد لن تنال النجوم الثلاث.", 2.4f)
        return true
    }

    override fun demo(stage: Int) {
        when (stage) {
            0 -> { val w = (0 until Trivia.OPTIONS).first { it != Trivia.rightPlace(st) && !st.out[it] }; pick(w) }
            1 -> pick(Trivia.rightPlace(st))
            2 -> advance()
            3 -> hint()
            else -> { if (!st.solved) pick(Trivia.rightPlace(st)); advance() }
        }
    }

    private fun optionBox(ui: Ui, x: Float, y: Float, w: Float, h: Float, lines: List<String>, badge: String, look: Int, flash: Float) {
        // look: 0 plain, 1 pressed, 2 crossed out, 3 right
        val fill = when (look) { 1 -> Pal.hex("#3d2a1a"); 2 -> Pal.hex("#26140f"); 3 -> Pal.hex("#1d4a2c"); else -> Pal.PANEL2 }
        val edge = when (look) { 2 -> Pal.hex("#6b2f26"); 3 -> Pal.hex("#3fcf72"); 1 -> Pal.GOLD; else -> Pal.hex("#46321f") }
        ui.rrect(x, y + 4f, w, h, 26f, Pal.BLACK, 0.28f)
        ui.card(x, y, w, h, 26f, fill, edge, if (look == 3) 4f else 2f)
        if (flash > 0f) ui.rrect(x, y, w, h, 26f, Pal.RED, 0.35f * flash)
        val bx = x + w - 52f
        val by = y + h / 2f
        val badgeCol = when (look) { 3 -> Pal.hex("#3fcf72"); 2 -> Pal.hex("#6b2f26"); else -> Pal.hex("#55402a") }
        ui.circle(bx, by, 27f, badgeCol)
        if (look == 3) ui.icon("check", bx, by, 34f, Pal.WHITE)
        else ui.text(badge, bx, by + 1f, 28f, if (look == 2) Pal.MUTED else Pal.INK, Al.C)
        val tx = x + w - 96f
        val lineH = 42f
        val top = by - lines.size * lineH / 2f + lineH / 2f
        val col = when (look) { 2 -> Pal.hex("#8a7650"); 3 -> Pal.WHITE; else -> Pal.INK }
        for ((i, ln) in lines.withIndex()) {
            val ly = top + i * lineH
            ui.text(ln, tx, ly, 32f, col, Al.R, Fonts.MED)
            if (look == 2) { val tw = ui.textW(ln, 32f, Fonts.MED); ui.line(tx - tw - 4f, ly + 2f, tx + 4f, ly + 2f, 3f, Pal.hex("#b0463a"), 0.9f) }
        }
    }

    override fun draw(ui: Ui, dt: Float, top: Float) {
        t += dt
        if (lostAt >= 0f && t - lostAt > 0.9f) { lostAt = -1f; api.lose("أخطأتَ مرتين في هذه المسابقة.") }
        val q = cfg.qs[st.at]
        val gy = top + 12f

        // chips: the number of the question and the stars still in reach
        ui.card(Ui.DW - 14f - 330f, gy, 330f, 54f, 27f, Pal.PANEL2, Pal.hex("#46321f"), 2f)
        ui.text("السؤال", Ui.DW - 14f - 28f, gy + 27f, 22f, Pal.MUTED, Al.R, Fonts.MED)
        ui.text((st.at + 1).toString() + "/" + total, Ui.DW - 14f - 330f + 24f, gy + 27f, 26f, Pal.INK, Al.L)
        ui.card(14f, gy, 330f, 54f, 27f, Pal.PANEL2, Pal.hex("#46321f"), 2f)
        ui.text("النجوم", 14f + 330f - 28f, gy + 27f, 22f, Pal.MUTED, Al.R, Fonts.MED)
        val pot = Trivia.potential(st)
        for (i in 0 until 3) ui.icon("star", 14f + 36f + i * 40f, gy + 27f, 32f, if (i < pot) Pal.GOLD else Pal.hex("#4a3a28"))

        // the subject and a dot for each question
        val sy = gy + 54f + 26f
        ui.text(cfg.topic, Ui.DW / 2f, sy, 24f, Pal.TEAL, Al.C, Fonts.MED)
        val dots = total
        val gap = 26f
        val d0 = Ui.DW / 2f + (dots - 1) * gap / 2f
        for (k in 0 until dots) {
            val x = d0 - k * gap
            val cur = k == st.at
            ui.circle(x, sy + 30f, if (cur) 8f else 6f, if (k < st.at || (cur && st.solved)) Pal.hex("#3fcf72") else if (cur) Pal.GOLD else Pal.hex("#5a4630"))
        }

        // the question
        val cw = 664f
        val cx = (Ui.DW - cw) / 2f
        val qLines = ui.wrap(q.q, 34f, cw - 56f, Fonts.MED)
        val lineH = 54f
        val ch = 36f + qLines.size * lineH + 20f
        val cy = sy + 58f
        val u = Ease.outCubic(((t - cardAt) / 0.3f).coerceIn(0f, 1f))
        val rise = (1f - u) * 24f
        ui.card(cx, cy + rise, cw, ch, 30f, Pal.hex("#241810"), Pal.LINE, 2f, u)
        for ((i, ln) in qLines.withIndex()) ui.text(ln, Ui.DW / 2f, cy + 36f + 27f + i * lineH + rise, 34f, Pal.INK, Al.C, Fonts.MED, u)

        val badges = arrayOf("أ", "ب", "ج", "د")
        val ow = cw
        val ox = cx
        if (!st.solved) {
            // the four options, in their fixed order for this question
            var oy = cy + ch + 22f
            for (k in 0 until Trivia.OPTIONS) {
                val lines = ui.wrap(q.opts[st.order[k]], 32f, ow - 120f, Fonts.MED)
                val oh = maxOf(88f, 36f + lines.size * 42f)
                val out = st.out[k]
                val flash = (1f - (t - badAt[k]) / 0.5f).coerceIn(0f, 1f)
                val look = if (out) 2 else if (u >= 1f && ui.held(ox, oy, ow, oh)) 1 else 0
                val shake = if (flash > 0f) sin((t - badAt[k]) * 60f) * 7f * flash else 0f
                optionBox(ui, ox + shake, oy + rise * (0.4f + 0.15f * k), ow, oh, lines, badges[k], look, flash)
                if (!out && u >= 1f && !over && ui.tapped(ox, oy, ow, oh)) pick(k)
                oy += oh + 14f
            }
        } else {
            // the right answer, then the note and the button
            val k = Trivia.rightPlace(st)
            val lines = ui.wrap(q.opts[0], 32f, ow - 120f, Fonts.MED)
            val oh = maxOf(88f, 36f + lines.size * 42f)
            val oy = cy + ch + 22f
            val pu = Ease.outCubic(((t - solvedAt) / 0.3f).coerceIn(0f, 1f))
            optionBox(ui, ox, oy, ow, oh, lines, badges[k], 3, 0f)
            val nl = ui.wrap(q.note, 30f, ow - 60f, Fonts.MED)
            val nh = 30f + nl.size * 46f + 22f
            val ny = oy + oh + 22f + (1f - pu) * 20f
            ui.card(ox, ny, ow, nh, 28f, Pal.hex("#1b110b"), Pal.LINE, 2f, pu)
            for ((i, ln) in nl.withIndex()) ui.text(ln, Ui.DW / 2f, ny + 30f + 23f + i * 46f, 30f, Pal.TEAL, Al.C, Fonts.MED, pu)
            val by = ny + nh + 24f
            val last = st.at + 1 >= total
            if (pu >= 1f && ui.button((Ui.DW - 400f) / 2f, by, 400f, 90f, if (last) "عرض النتيجة" else "السؤال التالي", true, !over, 30f, icon = if (last) "star" else "play")) advance()
        }
    }
}
