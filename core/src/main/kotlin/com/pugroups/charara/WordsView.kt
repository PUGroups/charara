package com.pugroups.charara

import com.pugroups.charara.logic.Kept
import com.pugroups.charara.logic.Keep
import com.pugroups.charara.logic.J
import com.pugroups.charara.logic.Words
import com.pugroups.charara.logic.WordsLevel
import com.pugroups.charara.logic.WordsState

/**
 * The word levels: a small crossword fills in as words are formed on the letter wheel (swipe or tap); extra words made of the
 * same letters count as bonus words. The fifth wrong word loses the level, and a heart. Grid columns are mirrored for right-to-left reading: x = (w - 1 - c) * cell.
 */
class WordsView(private val api: GameApi, private val cfg: WordsLevel) : GameView() {
    private val st: WordsState = Words.create(cfg)
    private val W = cfg.w
    private val H = cfg.h
    private val owners = HashMap<Int, MutableList<Int>>()
    private val cells = ArrayList<Int>()
    private val shownAt = HashMap<Int, Float>()
    private val glowAt = HashMap<Int, Float>()
    private var t = 0f
    private var over = false
    private var finishAt = -1f
    private var lostAt = -1f
    private var bumpAt = -10f
    private val wheel: WheelWidget

    init {
        api.title(api.level.name)
        count()
        api.enableHint(true)
        for ((i, _) in cfg.words.withIndex()) for (p in Words.cells(cfg, i)) {
            val k = Words.key(p.r, p.c)
            if (!owners.containsKey(k)) { owners[k] = ArrayList(); cells.add(k) }
            owners[k]!!.add(i)
        }
        wheel = WheelWidget(cfg.letters, api.level.ref * 31 + 5, api.sfx, "مرّر فوق الحروف أو المسها لتكوين كلمة") { judged(it) }
    }

    private fun count() = api.pill("الأخطاء ${st.wrong}/${Words.WRONG_MAX}")

    private fun plural(n: Int): String = when {
        n == 1 -> "كلمة إضافية واحدة"
        n == 2 -> "كلمتين إضافيتين"
        else -> n.toString() + (if (n <= 10) " كلمات إضافية" else " كلمة إضافية")
    }

    /** Lets every newly visible letter appear, one after another, first letter of each word first. */
    private fun sync(step: Float = 0.07f) {
        val sh = Words.shown(st, cfg)
        var n = 0
        for ((i, _) in cfg.words.withIndex()) for (p in Words.cells(cfg, i)) {
            val k = Words.key(p.r, p.c)
            if (sh[k] != null && !shownAt.containsKey(k)) shownAt[k] = t + (n++) * step
        }
    }

    private fun foundCount() = cfg.words.size - Words.left(st)

    private fun judged(word: String): String? {
        if (over) return null
        val r = Words.submit(st, cfg, word)
        when (r.r) {
            "word" -> {
                api.sfx.found()
                sync()
                if (Words.done(st)) finish()
                return "good"
            }
            "bonus" -> { api.sfx.chime(); bumpAt = t; wheel.flash("bonus", "كلمة إضافية!", 0.9f); return null }
            "again" -> { api.sfx.miss(); wheel.flash("again", "وجدتَها من قبل", 0.8f); return null }
            "known" -> { api.sfx.miss(); wheel.flash("again", "كلمة صحيحة، لكنها ليست هنا", 1f); return null }
            "short" -> { api.sfx.wrong(); wheel.flash("bad", "ثلاثة حروف على الأقل", 0.8f); return null }
        }
        api.sfx.wrong()
        // in a race among friends mistakes only cost time
        if (api.placePrice <= 0) return "bad"
        count()
        when (Words.WRONG_MAX - st.wrong) {
            0 -> { over = true; wheel.locked = true; lostAt = t }
            1 -> api.toast("ركّز! الخطأ التالي " + (if (api.level.id == "C") "ينهي المحاولة." else "يُفقدك قلبًا."), 2.6f)
            2 -> api.toast("ركّز! بقيت لك محاولتان.", 2.2f)
            else -> api.toast("ركّز! بقيت لك ${Words.WRONG_MAX - st.wrong} محاولات.", 2.2f)
        }
        return "bad"
    }

    private fun finish() {
        over = true
        wheel.locked = true
        val stars = Words.stars(st, cfg)
        val nb = st.bonus.size
        val parts = ArrayList<String>()
        parts.add("أتممتَ كل كلمات الشبكة.")
        if (nb > 0) parts.add("وعثرتَ على " + plural(nb) + ".")
        if (stars == 1) parts.add("لنجوم أكثر: أنهِ المرحلة بتلميح واحد على الأكثر.")
        else if (stars == 2) parts.add("للنجمة الثالثة: ابحث عن كلمتين إضافيتين من الحروف نفسها.")
        finishAt = t + 1.1f
        pendingNote = parts.joinToString(" ")
        pendingStars = stars
    }
    private var pendingNote = ""
    private var pendingStars = 0

    override fun demo(stage: Int) {
        val letters = com.pugroups.charara.logic.Text.chars(cfg.words[0].w)
        // stages 2 and 3: one wrong word, then all the others
        if (stage >= 2) {
            val all = cfg.letters
            for (a in all.indices) for (b in all.indices) for (c in all.indices) {
                if (over || (stage == 2 && st.wrong > 0) || a == b || b == c || a == c) continue
                val w = all[a] + all[b] + all[c]
                val n = com.pugroups.charara.logic.Text.norm(w)
                if (n !in cfg.known && (cfg.words.map { it.w } + cfg.accept).none { com.pugroups.charara.logic.Text.norm(it) == n }) judged(w)
            }
        } else if (stage == 0) { for (ch in letters.take(2)) wheel.wheel.key(ch) }
        else { wheel.wheel.clear(); for (ch in letters) wheel.wheel.key(ch); wheel.submitNow() }
    }

    override fun keep(lost: Boolean): Kept =
        if (Words.done(st) || (st.found.none { it } && st.bonus.isEmpty() && st.hints == 0 && st.wrong == 0)) emptyMap()
        else mapOf("f" to Keep.bits(st.found), "h" to st.hinted.toList(), "b" to st.bonus.toList(), "hn" to st.hints,
            "w" to if (lost) 0 else st.wrong, "x" to if (lost) emptyList<String>() else st.wrongWords.toList())
    override fun resume(j: J) {
        Keep.bits(j["f"], st.found)
        require(!Words.done(st))
        st.hinted.addAll(Keep.ints(j["h"]))
        st.bonus.addAll(j["b"].list.map { it.str })
        st.wrongWords.addAll(j["x"].list.map { it.str })
        st.hints = j["hn"].int; st.wrong = j["w"].int.coerceIn(0, Words.WRONG_MAX - 1)
        count()
        sync(0f)
    }

    override fun hint(): Boolean {
        if (over) return false
        val h = Words.hint(st, cfg)
        if (h == null) { api.toast("لا توجد حروف مخفية."); return false }
        api.sfx.lift()
        sync()
        glowAt[Words.key(h.r, h.c)] = t
        if (Words.done(st)) finish()
        else if (st.hints == 2) api.toast("بعد تلميحين لن تنال أكثر من نجمة واحدة.", 2.6f)
        return true
    }

    override fun draw(ui: Ui, dt: Float, top: Float) {
        t += dt
        if (lostAt >= 0f && t - lostAt > 0.9f) { lostAt = -1f; api.lose("خمس كلمات خاطئة. ركّز أكثر في المرة القادمة.") }
        if (finishAt in 0f..t) { finishAt = -1f; api.win(pendingStars, pendingNote) }

        // goal chips
        val gy = top + 12f
        val done = foundCount() == cfg.words.size
        ui.card(Ui.DW - 14f - 330f, gy, 330f, 54f, 27f, Pal.PANEL2, if (done) Pal.TEAL else Pal.hex("#46321f"), 2f)
        ui.text("الكلمات", Ui.DW - 14f - 28f, gy + 27f, 22f, Pal.MUTED, Al.R, Fonts.MED)
        ui.text(foundCount().toString() + "/" + cfg.words.size, Ui.DW - 14f - 330f + 24f + (if (done) 34f else 0f), gy + 27f, 26f, Pal.INK, Al.L)
        if (done) { ui.circle(Ui.DW - 14f - 330f + 38f, gy + 27f, 13f, Pal.TEAL); ui.icon("check", Ui.DW - 14f - 330f + 38f, gy + 27f, 18f, Pal.hex("#0c2a26")) }
        val bump = 1f + 0.12f * Math.sin(Math.PI * ((t - bumpAt) / 0.4f).coerceIn(0f, 1f)).toFloat()
        val bx = 14f
        val bw = 330f
        ui.card(bx, gy, bw, 54f, 27f, Pal.PANEL2, Pal.hex("#46321f"), 2f)
        ui.text("كلمات إضافية", bx + bw - 24f, gy + 27f, 22f, Pal.MUTED, Al.R, Fonts.MED)
        ui.text(st.bonus.size.toString(), bx + 28f, gy + 27f, 26f * bump, Pal.INK, Al.L)
        if (ui.tapped(bx, gy, bw, 54f)) api.toast(if (st.bonus.isNotEmpty()) "الكلمات الإضافية: " + st.bonus.joinToString("، ") else "ابحث عن كلمات أخرى تُكوَّن من الحروف نفسها لتكسب كلمات إضافية.", 3.2f)

        // sizes: the grid and the wheel share the height that is left
        val areaTop = gy + 54f + 14f
        val areaH = ui.h - areaTop - 12f
        var cell = minOf(100f, Math.floor(((Ui.DW - 48f) / W).toDouble()).toFloat())
        var S = minOf(520f, Ui.DW - 80f)
        val smin = if (cfg.letters.size > 6) 400f else 360f
        val extra = WheelWidget.PREVIEW_H + 12f + 16f + WheelWidget.BTN_H
        fun need() = H * cell + 30f + S + extra
        while (need() > areaH && cell > 64f) cell -= 1f
        while (need() > areaH && S > smin) S -= 4f
        while (need() > areaH && cell > 48f) cell -= 1f
        while (need() > areaH && S > 280f) S -= 4f

        // the crossword
        val gh = H * cell
        val gw = W * cell
        val gx = (Ui.DW - gw) / 2f
        val gridTop = areaTop + (areaH - need()) / 2f + 4f
        for (k in cells) {
            val r = k / 32
            val c = k % 32
            val x = gx + (W - 1 - c) * cell + 2f
            val y = gridTop + r * cell + 2f
            val w = cell - 4f
            val isFound = owners[k]!!.any { st.found[it] }
            val hinted = !isFound && st.hinted.contains(k)
            val rad = cell * 0.2f
            val letter = Words.shown(st, cfg)[k]
            val at = shownAt[k]
            val visible = letter != null && at != null && t >= at
            var scale = 1f
            if (visible) { val u = ((t - at!!) / 0.45f).coerceIn(0f, 1f); scale = 0.6f + 0.4f * Ease.outBack(u) }
            val g = glowAt[k]
            if (isFound) { ui.rrect(x, y, w, w, rad, Pal.hex("#f6dc94")); ui.rrectV(x + 1.5f, y + 1.5f, w - 3f, w - 3f, rad, Pal.hex("#f6d98a"), Pal.hex("#cf9b33")) }
            else if (hinted) { ui.rrect(x, y, w, w, rad, Pal.hex("#9cefe0")); ui.rrectV(x + 1.5f, y + 1.5f, w - 3f, w - 3f, rad, Pal.hex("#8fe6d6"), Pal.hex("#37a595")) }
            else { ui.rrect(x, y, w, w, rad, Pal.hex("#55402a")); ui.rrect(x + 1.5f, y + 1.5f, w - 3f, w - 3f, rad, Pal.hex("#2b1d13")) }
            if (g != null && t - g < 0.9f) ui.ring(x + w / 2f, y + w / 2f, w * (0.6f + 0.5f * ((t - g) / 0.9f)), Pal.hex("#8fe6d6"), 1f - (t - g) / 0.9f)
            if (visible) ui.text(letter!!, x + w / 2f, y + w / 2f + 1f, cell * 0.56f * scale, if (hinted) Pal.hex("#0c2a26") else Pal.hex("#2b1a0f"), Al.C)
        }

        // the wheel
        wheel.draw(ui, gridTop + gh + 30f, S, dt)
    }
}
