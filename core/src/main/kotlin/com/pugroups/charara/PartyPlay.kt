package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.pugroups.charara.logic.CFx
import com.pugroups.charara.logic.CRound
import com.pugroups.charara.logic.CRow
import com.pugroups.charara.logic.Level
import com.pugroups.charara.logic.PartyScoring
import com.pugroups.charara.logic.RoundKind

/*
 * The screens of the rounds themselves (the question, the word, the race), of the result that follows each round and of the final
 * podium. They are written as extensions of PartyScreen, which keeps the state (what the player has picked, the race that is running).
 */

private val OPTION_LETTERS = listOf("أ", "ب", "ج", "د")
private const val LEFT = 24f
private const val RIGHT = 696f
private const val WIDE = 672f
private val GOLD_BAR = Pal.hex("#e9bb62")
private val SILVER_BAR = Pal.hex("#c9d2dc")
private val BRONZE_BAR = Pal.hex("#c98a56")
private val GREEN_FILL = Pal.hex("#1f4a31")
private val RED_FILL = Pal.hex("#4a1f1a")

// ---------- pieces shared by the screens ----------
internal fun PartyScreen.reacts(): List<Pair<Int, Int>> = client.reactions.map { it.id to it.k }

/** The six phrases a player can send, as two rows of three chips. */
internal fun PartyScreen.reactionsRow(ui: Ui, y: Float) {
    val w = (WIDE - 20f) / 3f
    for (k in PK.REACTIONS.indices) {
        val x = RIGHT - w - (k % 3) * (w + 10f)
        val yy = y + (k / 3) * 52f
        if (PK.chip(ui, x, yy, w, 44f, PK.REACTIONS[k], false, 21f)) { app.sfx.tick(); client.react(k) }
    }
}

/** What the friends have said in the last moments ("سامي: أحسنت!"), as two lines. */
internal fun PartyScreen.sayings(ui: Ui, y: Float) {
    val lines = client.reactions.takeLast(2).mapNotNull { r ->
        val p = client.info(r.id) ?: return@mapNotNull null
        p.name + ": " + (PK.REACTIONS.getOrNull(r.k) ?: "")
    }
    PK.news(ui, lines, y)
}

/** The panel at the bottom of the screens that scroll; returns its top. */
private fun bottomPanel(ui: Ui, h: Float): Float {
    val top = ui.h - h
    ui.rect(-ui.ox, top, ui.w, h, Pal.PANEL)
    ui.rect(-ui.ox, top, ui.w, 2f, Pal.LINE)
    return top
}

private fun clockDisc(ui: Ui, cx: Float, cy: Float, secs: Int) {
    val low = secs <= 5
    ui.circle(cx, cy + 3f, 34f, Pal.BLACK, 0.3f)
    ui.circle(cx, cy, 33f, if (low) PK.BAD else Pal.hex("#3a2a1c"))
    ui.ring(cx, cy, 33f, if (low) Pal.hex("#ffb4a8") else Pal.hex("#6b4a2a"))
    ui.text(secs.coerceAtLeast(0).toString(), cx, cy, 32f, if (low) Pal.WHITE else Pal.INK, Al.C)
}

/** One line of text, or two smaller ones when it is long, centred on `cy`. */
private fun optionLabel(ui: Ui, s: String, rightX: Float, cy: Float, maxW: Float, col: Color, a: Float) {
    if (ui.textW(s, 28f) <= maxW) { ui.text(s, rightX, cy, 28f, col, Al.R, Fonts.BOLD, a); return }
    val lines = ui.wrap(s, 24f, maxW, Fonts.BOLD).take(2)
    val top = cy - (lines.size - 1) * 15f
    for ((i, ln) in lines.withIndex()) ui.text(ln, rightX, top + i * 30f, 24f, col, Al.R, Fonts.BOLD, a)
}

// ---------- the question ----------
internal fun PartyScreen.drawQuestion(ui: Ui) {
    val c = client
    val r = c.round ?: return
    val remaining = c.remainingMs(now)
    val secs = ((remaining + 999L) / 1000L).toInt()
    if (secs != lastSecs) {
        if (secs in 1..PartyScreen.TICK_FROM && !c.answered) app.sfx.tick()
        lastSecs = secs
    }
    if (c.triesLeft != lastTries) {
        if (c.triesLeft < lastTries) { shake = 0.6f; picked.clear(); app.sfx.wrong() }
        lastTries = c.triesLeft
    }
    shake = maxOf(0f, shake - dt)
    val spectating = c.spectating
    val me = c.me()

    PK.timerBar(ui, LEFT, 108f, WIDE, 12f, remaining.toFloat() / (r.sec * 1000f))
    PK.strip(ui, c.players, c.myId, 196f, true, reacts())
    PK.heatMeter(ui, LEFT, 268f, WIDE, me?.streak ?: 0, c.rules.heat)
    var y = cardsRow(ui, 338f, spectating)

    // the question
    val qLines = ui.wrap(r.text, 30f, 620f, Fonts.BOLD)
    val qH = 66f + qLines.size * 46f + 14f
    ui.card(LEFT, y, WIDE, qH, 24f, Pal.PANEL, Pal.hex("#6b4a2a"), 3f)
    val tw = ui.textW(r.title, 22f) + 32f
    ui.rrect(RIGHT - 16f - tw, y + 14f, tw, 36f, 18f, kindColor(r.kind))
    ui.text(r.title, RIGHT - 16f - tw / 2f, y + 32f, 22f, PK.DARK, Al.C)
    ui.text(PK.clip(ui, r.cat, 22f, 360f, Fonts.MED), LEFT + 20f, y + 32f, 22f, Pal.MUTED, Al.L, Fonts.MED)
    for ((i, ln) in qLines.withIndex()) ui.text(ln, Ui.DW / 2f, y + 82f + i * 46f, 30f, Pal.INK, Al.C)
    y += qH + 14f

    y = if (r.kind == RoundKind.SCRAMBLE) drawScramble(ui, y, r, spectating) else drawOptions(ui, y, r, spectating)

    // where things stand
    val sd = r.sudden
    val active = c.players.filter { it.online && (!sd || it.id in c.sudden) }
    val got = active.count { it.got }
    val status = when {
        spectating -> "جولة فاصلة: يلعبها المتعادلون وأنت تشاهد"
        c.answered -> "أُرسلت إجابتك. بانتظار الآخرين ($got من ${active.size})"
        shake > 0f -> "كلمة خاطئة! بقيت محاولة واحدة"
        else -> ""
    }
    if (status.isNotEmpty()) ui.text(status, Ui.DW / 2f, y + 12f, 25f, if (shake > 0f) PK.BAD else Pal.GOLD, Al.C)

    if (PK.header(ui, roundTitle(r.no, r.sudden))) { app.sfx.tick(); back() }
    clockDisc(ui, 62f, 48f, secs)
    PK.news(ui, c.feed.map { it.text } + sayingLines(), ui.h - 100f)
}

private fun PartyScreen.sayingLines(): List<String> = client.reactions.takeLast(1).mapNotNull { r ->
    val p = client.info(r.id) ?: return@mapNotNull null
    p.name + ": " + (PK.REACTIONS.getOrNull(r.k) ?: "")
}

/** The row of power cards in the hand (or a line that says how to win one). Returns where the next thing starts. */
private fun PartyScreen.cardsRow(ui: Ui, y: Float, spectating: Boolean): Float {
    val c = client
    val r = c.round
    if (!c.rules.powers || r == null || r.sudden) return y
    val can = !c.answered && !spectating && c.remainingMs(now) > 0
    if (c.cards.isEmpty()) {
        ui.card(LEFT, y, WIDE, 52f, 16f, Pal.hex("#1c120a"), Pal.LINE, 2f)
        ui.text("أجب 3 مرات متتالية بشكل صحيح لتربح بطاقة قوّة", Ui.DW / 2f, y + 26f, 21f, Pal.MUTED, Al.C, Fonts.MED)
        return y + 66f
    }
    val w = if (c.cards.size == 1) WIDE else (WIDE - 12f) / 2f
    for ((i, card) in c.cards.withIndex()) {
        val x = RIGHT - w - i * (w + 12f)
        if (PK.cardChip(ui, x, y, w, 72f, card, can)) { app.sfx.power(); c.useCard(card) }
    }
    return y + 86f
}

private fun PartyScreen.drawOptions(ui: Ui, y0: Float, r: CRound, spectating: Boolean): Float {
    val c = client
    var y = y0
    val canTap = !c.answered && !spectating && c.remainingMs(now) > 0
    for (i in r.opts.indices) {
        val hidden = i in c.hidden
        val chosen = c.answered && c.choice == i
        val a = if (hidden) 0.32f else 1f
        val down = canTap && !hidden && ui.held(LEFT, y, WIDE, 80f)
        val dy = if (down) 2f else 0f
        ui.card(LEFT, y + dy, WIDE, 80f, 20f, if (chosen) Pal.hex("#3a2f14") else Pal.PANEL2, if (chosen) Pal.GOLD else Pal.hex("#6b4a2a"), if (chosen) 4f else 2f, a)
        ui.circle(RIGHT - 46f, y + 40f + dy, 26f, if (chosen) Pal.GOLD else Pal.hex("#3a2a1c"), a)
        ui.text(OPTION_LETTERS[i], RIGHT - 46f, y + 40f + dy, 28f, if (chosen) PK.DARK else Pal.INK, Al.C, Fonts.BOLD, a)
        optionLabel(ui, r.opts[i], RIGHT - 90f, y + 40f + dy, 540f, Pal.INK, a)
        if (hidden) ui.line(LEFT + 60f, y + 40f, RIGHT - 100f, y + 40f, 3f, Pal.MUTED, 0.6f)
        if (canTap && !hidden && ui.tapped(LEFT, y, WIDE, 80f)) { c.answerChoice(i); app.sfx.tick() }
        y += 92f
    }
    return y
}

private fun PartyScreen.drawScramble(ui: Ui, y0: Float, r: CRound, spectating: Boolean): Float {
    val c = client
    val len = r.len.coerceAtLeast(1)
    var y = y0
    val canEdit = !c.answered && !spectating && c.remainingMs(now) > 0
    ui.text("رتّب الحروف لتكوّن الإجابة ($len حروف)", Ui.DW / 2f, y + 10f, 24f, Pal.MUTED, Al.C, Fonts.MED)
    y += 34f
    if (c.hintLetter.isNotEmpty()) {
        val t = "الحرف الأول: " + c.hintLetter
        val tw = ui.textW(t, 24f) + 40f
        ui.rrect(Ui.DW / 2f - tw / 2f, y, tw, 40f, 20f, Pal.hex("#3a2f14"))
        ui.text(t, Ui.DW / 2f, y + 20f, 24f, Pal.GOLD, Al.C)
        y += 52f
    } else y += 8f

    // the slots that the answer is built in (the first letter on the right)
    val sw = 64f
    val sh = 76f
    val gap = 10f
    val rowW = len * sw + (len - 1) * gap
    val right = Ui.DW / 2f + rowW / 2f
    val off = if (shake > 0f) Math.sin(shake * 60.0).toFloat() * 10f * (shake / 0.6f) else 0f
    var remove = -1
    for (i in 0 until len) {
        val x = right - sw - i * (sw + gap) + off
        val has = i < picked.size
        val border = if (shake > 0f) PK.BAD else if (has) Pal.GOLD else Pal.LINE
        ui.card(x, y, sw, sh, 16f, if (has) Pal.hex("#3a2f14") else Pal.hex("#1c120a"), border, if (has) 3f else 2f)
        if (has) ui.text(r.opts[picked[i]], x + sw / 2f, y + sh / 2f, 44f, Pal.INK, Al.C)
        if (has && canEdit && ui.tapped(x, y, sw, sh)) remove = i
    }
    if (remove >= 0) { picked.removeAt(remove); app.sfx.tick() }
    y += sh + 34f

    // the letters
    val n = r.opts.size
    val tw = 76f
    val th = 86f
    var idx = 0
    while (idx < n) {
        val cnt = minOf(7, n - idx)
        val rw = cnt * tw + (cnt - 1) * gap
        val right2 = Ui.DW / 2f + rw / 2f
        for (k in 0 until cnt) {
            val i = idx + k
            val x = right2 - tw - k * (tw + gap)
            val used = i in picked
            val can = !used && canEdit && picked.size < len
            val dy = if (can && ui.held(x, y, tw, th)) 3f else 0f
            if (used) ui.card(x, y + 6f, tw, th - 6f, 18f, Pal.hex("#1c120a"), Pal.LINE, 2f)
            else {
                ui.rrect(x, y + 6f + dy, tw, th, 18f, Pal.hex("#8a5a0d"))
                ui.rrectV(x, y + dy, tw, th, 18f, Pal.hex("#f6dc94"), Pal.hex("#e0b04e"))
                ui.text(r.opts[i], x + tw / 2f, y + th / 2f + dy, 46f, PK.DARK, Al.C)
            }
            if (can && ui.tapped(x, y, tw, th)) { picked.add(i); app.sfx.letter() }
        }
        idx += cnt
        y += th + 20f
    }
    y += 6f

    val full = picked.size == len
    if (ui.button(RIGHT - 440f, y, 440f, 76f, "تحقّق", true, full && canEdit, 30f, icon = "check")) {
        c.answerWord(picked.joinToString("") { r.opts[it] })
        app.sfx.tick()
    }
    if (ui.button(LEFT, y, 220f, 76f, "مسح", false, picked.isNotEmpty() && canEdit, 26f, icon = "eraser")) { picked.clear(); app.sfx.tick() }
    return y + 76f + 16f
}

// ---------- the race ----------
internal fun PartyScreen.drawRace(ui: Ui, dt: Float) {
    val c = client
    val r = c.round ?: return
    val spec = r.race
    if (race == null && raceResult == null && spec != null) {
        val run = RaceRun(r.no, this, Level("P", 0, spec.type, spec.ref, spec.name), app.data, app)
        race = run
        if (!run.ready) { app.toast("تعذّر تحميل مرحلة السباق"); raceFinished(false) }
    }
    val remaining = c.remainingMs(now)
    val secs = ((remaining + 999L) / 1000L).toInt()
    if (secs != lastSecs) {
        if (secs in 1..PartyScreen.TICK_FROM && raceResult == null) app.sfx.tick()
        lastSecs = secs
    }
    val top = 168f
    val run = race
    if (raceResult == null && run != null && run.ready) run.draw(ui, dt, top)
    else raceWaiting(ui, top)

    // the bar at the top: back, the name of the race and the clock
    ui.rect(-ui.ox, 0f, ui.w, 96f, Pal.PANEL)
    ui.rect(-ui.ox, 94f, ui.w, 2f, Pal.LINE)
    val bx = Ui.DW - 14f - 64f
    if (ui.iconButton("back", bx, 16f)) { app.sfx.tick(); back() }
    ui.text(PK.clip(ui, spec?.name ?: "سباق", 34f, 420f), bx - 18f, 36f, 34f, Pal.GOLD, Al.R)
    ui.text(roundTitle(r.no, false), bx - 18f, 72f, 20f, Pal.MUTED, Al.R, Fonts.MED)
    clockDisc(ui, 62f, 48f, secs)
    PK.timerBar(ui, LEFT, 104f, WIDE, 10f, remaining.toFloat() / (r.sec * 1000f))
    miniStrip(ui, 142f)
}

/** Everybody in the race in a small row: a tick shows who has finished. */
private fun PartyScreen.miniStrip(ui: Ui, y: Float) {
    val ps = client.players
    if (ps.isEmpty()) return
    val cell = minOf(84f, WIDE / ps.size)
    val left = Ui.DW / 2f + (ps.size * cell) / 2f - cell / 2f
    for ((i, p) in ps.withIndex()) {
        val cx = left - i * cell
        val al = if (p.online) 1f else 0.35f
        PK.badge(ui, cx, y, 19f, PK.color(p.color), p.name, al, if (p.id == client.myId) Pal.GOLD else Pal.hex("#fff3c4"))
        if (p.got && p.online) PK.tick(ui, cx + 16f, y - 16f, 9f)
    }
}

private fun PartyScreen.raceWaiting(ui: Ui, top: Float) {
    val c = client
    val ok = raceResult == true
    val h = 300f
    val y = top + 60f
    ui.card(LEFT + 20f, y, WIDE - 40f, h, 28f, if (ok) GREEN_FILL else Pal.PANEL, if (ok) PK.OK else Pal.hex("#6b4a2a"), 3f)
    val title = if (raceResult == null) "جارٍ تحميل المرحلة" else if (ok) "أنهيت المرحلة!" else "انتهت محاولتك"
    ui.text(title, Ui.DW / 2f, y + 56f, 38f, Pal.GOLD, Al.C)
    val done = c.players.count { it.online && it.got }
    val all = c.players.count { it.online }
    ui.text("أنهى السباق $done من $all", Ui.DW / 2f, y + 120f, 28f, Pal.INK, Al.C)
    ui.paragraph("بانتظار بقية اللاعبين. تُحسب النقاط حسب ترتيب الوصول.", Ui.DW / 2f, y + 190f, 540f, 24f, Pal.MUTED, Al.C, Fonts.MED, 38f)
    val dots = ".".repeat(1 + (ui.time * 2.5f).toInt() % 3)
    ui.text(dots, Ui.DW / 2f, y + 262f, 40f, Pal.GOLD, Al.C)
}

// ---------- the result of a round ----------
private fun fxLines(c: com.pugroups.charara.logic.PartyClient, fx: List<CFx>): List<Pair<String, Color>> {
    val out = ArrayList<Pair<String, Color>>()
    fun nm(id: Int) = c.info(id)?.name ?: "لاعب"
    for (f in fx) {
        when (f.kind) {
            "steal" -> out.add(nm(f.a) + " أخذ " + f.n + " نقطة من " + nm(f.b) to PK.cardColor(com.pugroups.charara.logic.PartyCard.STEAL))
            "bet" -> out.add((if (f.n == 1) nm(f.a) + " ربح رهانه فتضاعفت نقاطه" else nm(f.a) + " خسر رهانه") to (if (f.n == 1) PK.OK else PK.BAD))
            "shield" -> out.add("درع " + nm(f.a) + " حمى سلسلته من الانقطاع" to PK.cardColor(com.pugroups.charara.logic.PartyCard.SHIELD))
            "card" -> {
                val cd = f.card
                out.add((if (f.a == c.myId && cd != null) "ربحتَ بطاقة «" + cd.label + "»" else nm(f.a) + " ربح بطاقة قوّة") to Pal.GOLD)
            }
        }
    }
    return out
}

internal fun PartyScreen.drawReveal(ui: Ui) {
    val c = client
    val res = c.result ?: return
    val round = c.round?.takeIf { it.no == res.round }
    val meRow = res.row(c.myId)
    val barH = if (session.isHost) 196f else 128f
    val viewTop = 96f
    val viewH = ui.h - barH - viewTop
    scroll.update(ui, dt, contentH, viewH)
    var y = viewTop + 14f - scroll.offset
    val startY = y

    // how this phone did
    val spectator = meRow == null || meRow.spectator
    val ok = meRow?.ok == true
    ui.card(LEFT, y, WIDE, 76f, 22f, if (spectator) Pal.PANEL else if (ok) GREEN_FILL else RED_FILL, if (spectator) Pal.LINE else if (ok) PK.OK else PK.BAD, 3f)
    val headline = when {
        spectator -> "تشاهد هذه الجولة"
        res.kind == RoundKind.RACE -> if (ok) "أنهيت المرحلة!" else "لم تُنهِ المرحلة"
        res.kind == RoundKind.SCRAMBLE -> if (ok) "أصبتَ الكلمة!" else "لم تُصب الكلمة"
        meRow!!.choice < 0 -> "انتهى الوقت قبل أن تجيب"
        ok -> "إجابة صحيحة!"
        else -> "إجابة خاطئة"
    }
    ui.text(headline, RIGHT - 24f, y + 28f, 32f, Pal.INK, Al.R)
    if (!spectator) {
        if (ok) ui.text("في " + PK.tenths(meRow.ms) + " ثانية", RIGHT - 24f, y + 58f, 21f, Pal.MUTED, Al.R, Fonts.MED)
        ui.text(PK.delta(meRow.delta), LEFT + 26f, y + 38f, 44f, PK.deltaColor(meRow.delta), Al.L)
    }
    y += 90f

    if (res.tie) {
        ui.card(LEFT, y, WIDE, 60f, 18f, Pal.hex("#3a2f14"), Pal.GOLD, 3f)
        ui.text("تعادل على الصدارة! جولة فاصلة بين المتصدّرين", Ui.DW / 2f, y + 30f, 24f, Pal.GOLD, Al.C)
        y += 72f
    } else if (res.last) {
        ui.card(LEFT, y, WIDE, 60f, 18f, Pal.hex("#3a2f14"), Pal.GOLD, 3f)
        ui.text("كانت هذه الجولة الأخيرة، والنتيجة النهائية بعد قليل", Ui.DW / 2f, y + 30f, 24f, Pal.GOLD, Al.C)
        y += 72f
    }

    // the answer
    if ((res.kind == RoundKind.QUIZ || res.kind == RoundKind.RIDDLE) && round != null) {
        val ql = ui.wrap(round.text, 23f, 630f, Fonts.MED).take(3)
        for ((i, ln) in ql.withIndex()) ui.text(ln, Ui.DW / 2f, y + 14f + i * 32f, 23f, Pal.MUTED, Al.C, Fonts.MED)
        y += ql.size * 32f + 8f
        for (i in round.opts.indices) {
            val right = i == res.answer
            val mine = meRow?.choice == i
            ui.card(LEFT, y, WIDE, 52f, 16f, if (right) GREEN_FILL else Pal.PANEL2, if (right) PK.OK else if (mine) PK.BAD else Pal.LINE, if (right || mine) 3f else 2f)
            ui.circle(RIGHT - 30f, y + 26f, 17f, if (right) PK.OK else Pal.hex("#3a2a1c"))
            ui.text(OPTION_LETTERS[i], RIGHT - 30f, y + 26f, 20f, if (right) PK.DARK else Pal.INK, Al.C)
            ui.text(PK.clip(ui, round.opts[i], 25f, 380f, if (right) Fonts.BOLD else Fonts.MED), RIGHT - 60f, y + 26f, 25f, Pal.INK, Al.R, if (right) Fonts.BOLD else Fonts.MED)
            // who chose it
            var bx = LEFT + 26f
            var shown = 0
            var more = 0
            for (row in res.rows) {
                if (row.choice != i || row.spectator) continue
                val p = c.info(row.id) ?: continue
                if (shown < 6) { PK.badge(ui, bx, y + 26f, 14f, PK.color(p.color), p.name); bx += 31f; shown++ } else more++
            }
            if (more > 0) ui.text("+$more", bx, y + 26f, 18f, Pal.MUTED, Al.L, Fonts.MED)
            y += 58f
        }
    } else if (res.kind == RoundKind.SCRAMBLE) {
        ui.card(LEFT, y, WIDE, 128f, 22f, GREEN_FILL, PK.OK, 3f)
        ui.text("الكلمة الصحيحة", Ui.DW / 2f, y + 30f, 22f, Pal.MUTED, Al.C, Fonts.MED)
        ui.text(res.word, Ui.DW / 2f, y + 80f, 56f, Pal.GOLD, Al.C)
        y += 142f
    } else if (res.kind == RoundKind.RACE) {
        ui.card(LEFT, y, WIDE, 80f, 20f, Pal.PANEL, Pal.hex("#6b4a2a"), 3f)
        ui.text(round?.race?.name ?: "سباق", Ui.DW / 2f, y + 28f, 28f, Pal.GOLD, Al.C)
        val first = c.info(res.first)
        ui.text(if (first != null) "أسرع من أنهى المرحلة: " + first.name else "لم يُنهِ أحد المرحلة", Ui.DW / 2f, y + 58f, 23f, Pal.INK, Al.C, Fonts.MED)
        y += 94f
    }

    // the points
    ui.text("النقاط", RIGHT, y + 14f, 24f, Pal.GOLD, Al.R)
    y += 36f
    val order = res.rows.sortedWith(compareByDescending<CRow> { it.total }.thenBy { it.id })
    for ((rank, row) in order.withIndex()) {
        val p = c.info(row.id) ?: continue
        val me = row.id == c.myId
        val a = if (row.online) 1f else 0.45f
        ui.card(LEFT, y, WIDE, 60f, 16f, Pal.PANEL, if (me) Pal.GOLD2 else Pal.LINE, 2f, a)
        ui.text((rank + 1).toString(), RIGHT - 24f, y + 30f, 22f, Pal.MUTED, Al.C, Fonts.MED, a)
        PK.badge(ui, RIGHT - 68f, y + 30f, 20f, PK.color(p.color), p.name, a)
        ui.text(PK.clip(ui, p.name, 24f, 230f), RIGHT - 100f, y + 21f, 24f, Pal.INK, Al.R, Fonts.BOLD, a)
        val sub = when {
            row.spectator -> "يشاهد"
            row.ok -> PK.tenths(row.ms) + " ثانية"
            res.kind == RoundKind.RACE -> "لم يُنهِ"
            res.kind == RoundKind.SCRAMBLE -> "لم يُصب"
            row.choice < 0 -> "لم يُجب"
            else -> "أخطأ"
        }
        ui.text(sub, RIGHT - 100f, y + 44f, 18f, Pal.MUTED, Al.R, Fonts.MED, a)
        ui.text(row.total.toString(), LEFT + 26f, y + 30f, 28f, Pal.GOLD, Al.L, Fonts.BOLD, a)
        if (!row.spectator) ui.text(PK.delta(row.delta), 214f, y + 30f, 30f, PK.deltaColor(row.delta), Al.C, Fonts.BOLD, a)
        if (row.ok && c.rules.heat && row.streak >= 2) {
            PK.flame(ui, 330f, y + 30f, 30f, PK.heatColor(row.heat), a)
            ui.text(PK.mult(PartyScoring.heatPercent(row.streak)), 300f, y + 31f, 19f, Pal.MUTED, Al.R, Fonts.MED, a)
        }
        y += 66f
    }

    // what the powers did
    val fx = fxLines(c, res.fx)
    if (fx.isNotEmpty()) {
        y += 6f
        for ((text, col) in fx.take(6)) {
            ui.card(LEFT, y, WIDE, 42f, 14f, Pal.hex("#1c120a"), col, 2f)
            ui.text(PK.clip(ui, text, 22f, 620f, Fonts.MED), RIGHT - 18f, y + 21f, 22f, Pal.INK, Al.R, Fonts.MED)
            y += 48f
        }
    }

    // a fact about the question
    if (res.note.isNotEmpty()) {
        y += 8f
        val nl = ui.wrap(res.note, 22f, 610f, Fonts.MED)
        val nh = 58f + nl.size * 32f
        ui.card(LEFT, y, WIDE, nh, 18f, Pal.hex("#1c120a"), Pal.hex("#6b4a2a"), 2f)
        ui.text("معلومة", RIGHT - 20f, y + 28f, 23f, Pal.GOLD, Al.R)
        for ((i, ln) in nl.withIndex()) ui.text(ln, RIGHT - 20f, y + 64f + i * 32f, 22f, Pal.INK, Al.R, Fonts.MED)
        y += nh
    }
    contentH = (y + scroll.offset) - startY + 28f

    // fixed parts: the header, the sayings and the bottom bar
    if (PK.header(ui, "نتيجة الجولة " + res.round)) { app.sfx.tick(); back() }
    val top = bottomPanel(ui, barH)
    sayings(ui, top - 70f)
    reactionsRow(ui, top + 12f)
    if (session.isHost) {
        if (ui.button(LEFT, top + 12f + 104f, WIDE, 64f, "تخطَّ الانتظار", false, true, 24f, icon = "play")) { app.sfx.tick(); session.room?.skip() }
    }
}

// ---------- the end ----------
internal fun PartyScreen.drawEnd(ui: Ui) {
    val c = client
    val end = c.end ?: return
    val barH = 196f
    val viewTop = 96f
    val viewH = ui.h - barH - viewTop
    scroll.update(ui, dt, contentH, viewH)
    var y = viewTop + 12f - scroll.offset
    val startY = y

    val why = when (end.why) {
        "target" -> "وصل أحد اللاعبين إلى سقف النقاط"
        "rounds" -> "انتهت الجولات المقرّرة"
        "sudden" -> "حُسمت الجولة الفاصلة"
        "tie" -> "بقي التعادل بعد جولات فاصلة"
        "left" -> "غادر اللاعبون الآخرون"
        else -> ""
    }
    if (why.isNotEmpty()) { ui.text(why, Ui.DW / 2f, y + 18f, 24f, Pal.MUTED, Al.C, Fonts.MED); y += 40f }

    // the podium
    val top3 = end.rows.take(3)
    val baseY = y + 340f
    val bw = 150f
    val cx = Ui.DW / 2f
    val xs = floatArrayOf(cx, cx - bw - 14f, cx + bw + 14f)
    val hs = floatArrayOf(170f, 124f, 90f)
    val cols = arrayOf(GOLD_BAR, SILVER_BAR, BRONZE_BAR)
    ui.glow(cx, baseY - 150f, 330f, GOLD_BAR, 0.14f)
    for (k in top3.indices) {
        val row = top3[k]
        val p = c.info(row.id) ?: continue
        val x = xs[k]
        val h = hs[k]
        ui.rrect(x - bw / 2f, baseY - h + 5f, bw, h, 14f, Pal.BLACK, 0.3f)
        ui.rrectV(x - bw / 2f, baseY - h, bw, h, 14f, cols[k], Pal.hex("#8a5a0d"))
        ui.text(row.place.toString(), x, baseY - h + 30f, 40f, PK.DARK, Al.C)
        ui.text(row.score.toString(), x, baseY - h + 68f, 26f, PK.DARK, Al.C)
        PK.badge(ui, x, baseY - h - 48f, 38f, PK.color(p.color), p.name, 1f, if (p.id == c.myId) Pal.GOLD else Pal.hex("#fff3c4"))
        ui.text(PK.clip(ui, p.name, 24f, 160f), x, baseY - h - 104f, 24f, Pal.INK, Al.C)
        if (k == 0) {
            val bob = Math.sin(ui.time * 3.0).toFloat() * 4f
            ui.icon("star", x, baseY - h - 142f + bob, 46f, Pal.hex("#fff3c4"))
        }
    }
    y = baseY + 26f

    // everybody, in order
    ui.text("الترتيب النهائي", RIGHT, y + 14f, 26f, Pal.GOLD, Al.R)
    y += 40f
    for (row in end.rows) {
        val p = c.info(row.id) ?: continue
        val me = row.id == c.myId
        val a = if (p.online) 1f else 0.5f
        ui.card(LEFT, y, WIDE, 70f, 18f, Pal.PANEL, if (me) Pal.GOLD2 else Pal.LINE, 2f, a)
        ui.text(row.place.toString(), RIGHT - 26f, y + 35f, 28f, Pal.GOLD, Al.C, Fonts.BOLD, a)
        PK.badge(ui, RIGHT - 78f, y + 35f, 23f, PK.color(p.color), p.name, a)
        ui.text(PK.clip(ui, p.name, 26f, 250f), RIGHT - 114f, y + 24f, 26f, Pal.INK, Al.R, Fonts.BOLD, a)
        val stats = if (row.answered == 0) "لم يُجب عن شيء"
        else "أصاب " + row.correct + " من " + row.answered + (if (row.bestStreak >= 2) "  ·  أطول سلسلة " + row.bestStreak else "")
        ui.text(PK.clip(ui, stats, 19f, 330f, Fonts.MED), RIGHT - 114f, y + 52f, 19f, Pal.MUTED, Al.R, Fonts.MED, a)
        ui.text(row.score.toString(), LEFT + 28f, y + 35f, 32f, Pal.GOLD, Al.L, Fonts.BOLD, a)
        y += 78f
    }

    // the awards
    if (end.awards.isNotEmpty()) {
        y += 8f
        ui.text("جوائز اللعبة", RIGHT, y + 14f, 26f, Pal.GOLD, Al.R)
        y += 40f
        for (aw in end.awards) {
            val p = c.info(aw.id) ?: continue
            ui.card(LEFT, y, WIDE, 74f, 18f, Pal.hex("#2a2210"), Pal.GOLD2, 2f)
            PK.badge(ui, RIGHT - 44f, y + 37f, 24f, PK.color(p.color), p.name)
            ui.text(PK.awardTitle(aw.key), RIGHT - 86f, y + 25f, 27f, Pal.GOLD, Al.R)
            ui.text(PK.clip(ui, p.name + ": " + PK.awardText(aw.key, aw.n), 21f, 520f, Fonts.MED), RIGHT - 86f, y + 53f, 21f, Pal.INK, Al.R, Fonts.MED)
            y += 82f
        }
    }
    if (session.mode == PartySession.Mode.GUEST) {
        y += 8f
        ui.text("بانتظار صاحب الغرفة إن أراد جولة جديدة", Ui.DW / 2f, y + 14f, 23f, Pal.MUTED, Al.C, Fonts.MED)
        y += 36f
    }
    contentH = (y + scroll.offset) - startY + 28f

    if (PK.header(ui, "انتهت اللعبة")) { app.sfx.tick(); back() }
    val barTop = bottomPanel(ui, barH)
    sayings(ui, barTop - 70f)
    reactionsRow(ui, barTop + 12f)
    val by = barTop + 12f + 106f
    if (session.isHost) {
        val exit = if (session.mode == PartySession.Mode.HOST) "أغلق الغرفة" else "إنهاء"
        if (ui.button(RIGHT - 400f, by, 400f, 66f, "جولة جديدة", true, true, 28f, icon = "restart")) { app.sfx.tick(); session.room?.rematch(now) }
        if (ui.button(LEFT, by, 260f, 66f, exit, false, true, 24f, icon = "door")) { app.sfx.tick(); leave() }
    } else {
        if (ui.button(LEFT, by, WIDE, 66f, "غادر الغرفة", false, true, 26f, icon = "door")) { app.sfx.tick(); leave() }
    }
}
