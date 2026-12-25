package com.pugroups.charara

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import com.badlogic.gdx.graphics.Color
import com.pugroups.charara.logic.FoundRoom
import com.pugroups.charara.logic.PartyFinder
import com.pugroups.charara.logic.PartyProto
import com.pugroups.charara.logic.LevelType
import com.pugroups.charara.logic.PartyRules
import com.pugroups.charara.logic.RoundKind

/** The names a player can take with one tap. */
object PartyNames {
    val PRESETS = listOf("نجم", "صقر", "بدر", "نور", "ريم", "ليث", "سلمى", "هلال", "غيث", "ورد", "فارس", "ياسمين")

    /** The short name of a game that a race may be played on. */
    fun raceLabel(t: LevelType): String = when (t) {
        LevelType.WATER -> "الأنابيب"
        LevelType.NUTS -> "الصواميل"
        LevelType.RECTS -> "المستطيلات"
        LevelType.ARROWS -> "الأسهم"
        LevelType.BLOCKS -> "المكعبات"
        LevelType.PICS -> "كلمات بالصور"
        LevelType.PROVERB -> "اكشف الحكمة"
        LevelType.WORDS -> "عجلة الكلمات"
        else -> t.key
    }
}

/** A question with two answers. */
class ConfirmModal(private val text: String, private val yes: String, private val no: String, private val onYes: () -> Unit) : Modal() {
    override fun draw(app: CharaApp, ui: Ui, dt: Float) {
        val card = CardLayout(580f)
        card.space(8f)
        card.para(ui, text, 28f, Pal.INK, Fonts.BOLD)
        card.space(6f)
        card.button(yes, true, icon = "check") { app.closeModal(); onYes() }
        card.button(no, icon = "close") { app.closeModal() }
        card.draw(ui)
    }
}

/** Takes the name that the player will have in the rooms: a tap on one of the names, or a name typed on the phone. */
class PartyNameModal : Modal() {
    @Volatile private var typed: String? = null

    override fun draw(app: CharaApp, ui: Ui, dt: Float) {
        typed?.let { t ->
            typed = null
            val clean = t.filter { !it.isISOControl() }.trim()
            if (clean.isNotEmpty()) app.setPartyName(clean)
        }
        val cur = app.partyName()
        val card = CardLayout(640f)
        card.title(ui, "اسمك في الغرفة", 40f)
        card.custom(64f) { u, x, y, w ->
            u.rrect(x, y, w, 64f, 20f, Pal.hex("#150d07"))
            u.text(PK.clip(u, cur, 36f, w - 40f), x + w / 2f, y + 32f, 36f, Pal.GOLD, Al.C)
        }
        card.custom(6 * 66f) { u, x, y, w ->
            val cols = 2
            val cw = (w - 12f) / cols
            for ((i, n) in PartyNames.PRESETS.withIndex()) {
                val cx = x + w - cw - (i % cols) * (cw + 12f)
                val cy = y + (i / cols) * 66f
                if (PK.chip(u, cx, cy, cw, 54f, n, n == cur, 26f)) { app.sfx.tick(); app.setPartyName(n) }
            }
        }
        card.button("اكتب اسمًا آخر", icon = "pencil") {
            try {
                Gdx.input.getTextInput(object : Input.TextInputListener {
                    override fun input(text: String?) { typed = text }
                    override fun canceled() {}
                }, "اسمك في الغرفة", cur, "")
            } catch (e: Exception) { app.toast("اختر اسمًا من القائمة.") }
        }
        card.button("تم", true, icon = "check") { app.closeModal() }
        card.draw(ui)
    }
}

/** How the friends challenge is played. */
class PartyHowModal : Modal() {
    override fun draw(app: CharaApp, ui: Ui, dt: Float) {
        val card = CardLayout(640f)
        card.title(ui, "كيف يُلعب؟", 42f)
        card.para(ui, "١) يفتح أحدكم غرفة ويضبط القواعد: عدد اللاعبين (حتى ٨)، وسقف النقاط، وأنواع الجولات.", 23f)
        card.para(ui, "٢) يجد الباقون الغرفة في «انضمّ إلى غرفة» ويرسلون طلبهم، فيقبلهم صاحب الغرفة بعد مطابقة رقم التحقق الظاهر على هاتف كل صديق.", 23f)
        card.para(ui, "٣) كل جولة سؤال، أو لغز، أو ترتيب حروف، أو سباق على مرحلة من مراحل اللعبة. الأسرع في الإجابة الصحيحة يربح نقاطًا أكثر.", 23f)
        card.para(ui, "٤) كل إجابة صحيحة متتالية ترفع «سخونة الإجابة» فتتضاعف نقاطك، وأي خطأ يبرّدها.", 23f)
        card.para(ui, "٥) كل ثلاث إجابات متتالية تمنحك بطاقة قوّة: الدرع، الرهان، حذف خيارين، أخذ نقاط من صديق. والأخير يأخذ بطاقة تعويض.", 23f)
        card.para(ui, "٦) إن تعادل لاعبان في النهاية تُلعب جولات فاصلة بينهما.", 23f)
        card.space(4f)
        card.button("فهمت", true, icon = "check") { app.closeModal() }
        card.draw(ui)
    }
}

/** The page where a friendly game starts: the player's name and the three ways in. */
class PartyMenuScreen(private val app: CharaApp) : Screen {
    override fun back(): Boolean { app.goMap(); return true }

    override fun draw(ui: Ui, dt: Float) {
        PK.backdrop(ui)
        if (PK.header(ui, "تحدّي الأصدقاء")) { app.sfx.tick(); app.goMap() }
        // the picture
        PartyArt.podium(ui, Ui.DW / 2f, 270f, 150f)
        val intro = "العب مع أصدقائك على شبكة الواي‑فاي نفسها: أسئلة دينية وثقافية، ألغاز، سباق مراحل، وبطاقات قوّة."
        ui.paragraph(intro, Ui.DW / 2f, 410f, 600f, 26f, Pal.INK, Al.C, Fonts.MED, 40f)
        // the name
        val ny = 530f
        ui.card(24f, ny, 672f, 84f, 22f, Pal.PANEL, Pal.LINE, 2f)
        ui.text("اسمك في الغرفة", 696f - 24f, ny + 24f, 22f, Pal.MUTED, Al.R, Fonts.MED)
        val name = app.partyName()
        ui.text(PK.clip(ui, name, 36f, 360f), 696f - 24f, ny + 56f, 36f, Pal.GOLD, Al.R)
        if (PK.chip(ui, 40f, ny + 16f, 150f, 52f, "غيّر الاسم", false, 22f)) { app.sfx.tick(); app.openModal(PartyNameModal()) }
        // the ways in
        var y = 650f
        if (ui.button(24f, y, 672f, 92f, "افتح غرفة", true, true, 32f, icon = "house")) { app.sfx.tick(); app.go(PartySetupScreen(app, false)) }
        y += 110f
        if (ui.button(24f, y, 672f, 92f, "انضمّ إلى غرفة", false, true, 32f, icon = "search")) { app.sfx.tick(); app.go(PartyJoinScreen(app)) }
        y += 110f
        if (ui.button(24f, y, 672f, 80f, "تدرّب مع لاعبين آليين", false, true, 28f, icon = "gear")) { app.sfx.tick(); app.go(PartySetupScreen(app, true)) }
        y += 98f
        if (ui.button(24f, y, 672f, 72f, "كيف يُلعب؟", false, true, 26f, icon = "help")) { app.sfx.tick(); app.openModal(PartyHowModal()) }
        ui.paragraph(
            "يلزم أن تكون هواتف اللاعبين على شبكة الواي‑فاي نفسها، أو على نقطة اتصال يفتحها أحدكم. لا يلزم الإنترنت.",
            Ui.DW / 2f, y + 120f, 620f, 22f, Pal.MUTED, Al.C, Fonts.MED, 34f
        )
    }
}

/** Where the owner of a room chooses the rules. */
class PartySetupScreen(private val app: CharaApp, private val solo: Boolean) : Screen {
    private val rules = app.partyRules().also {
        if (solo) it.maxPlayers = it.maxPlayers.coerceIn(2, PartyRules.MAX_PLAYERS)
    }

    override fun back(): Boolean { app.go(PartyMenuScreen(app)); return true }

    private fun open() {
        rules.normalize()
        app.savePartyRules(rules)
        val s = if (solo) PartySession.solo(app, rules, rules.maxPlayers - 1) else PartySession.host(app, rules)
        if (s == null) { app.toast("تعذّر فتح غرفة على هذا الجهاز. تأكد من اتصاله بالشبكة."); return }
        app.go(PartyScreen(app, s))
    }

    private fun label(ui: Ui, text: String, y: Float) { ui.text(text, 696f, y, 24f, Pal.GOLD, Al.R) }

    /** One row of choices across the page: the first on the right. Returns the index tapped, or -1. */
    private fun chips(ui: Ui, y: Float, labels: List<String>, on: (Int) -> Boolean, h: Float = 56f, size: Float = 24f): Int {
        val gap = 8f
        val w = (672f - gap * (labels.size - 1)) / labels.size
        var hit = -1
        for ((i, l) in labels.withIndex()) {
            val x = 696f - w - i * (w + gap)
            if (PK.chip(ui, x, y, w, h, l, on(i), size)) hit = i
        }
        if (hit >= 0) app.sfx.tick()
        return hit
    }

    val scroll = Scroller()
    private var contentH = 1500f

    override fun draw(ui: Ui, dt: Float) {
        PK.backdrop(ui)
        val barH = 112f
        val barTop = ui.h - barH
        val viewTop = 96f
        scroll.update(ui, dt, contentH, barTop - viewTop)
        // a tap on the bar or the header must not reach the rows that have scrolled under them
        val p = ui.ptr
        val blocked = (p.tap && p.tapY !in viewTop..barTop) || (p.down && p.downY !in viewTop..barTop)
        val enabledBefore = ui.enabled
        if (blocked) ui.enabled = false
        val startY = viewTop + 26f - scroll.offset
        var y = startY

        // the players
        label(ui, if (solo) "عدد اللاعبين (أنت والآليون)" else "عدد اللاعبين (مع صاحب الغرفة)", y + 22f)
        val sx = 40f
        if (PK.chip(ui, sx, y, 64f, 56f, "−", false, 34f)) { app.sfx.tick(); rules.maxPlayers = (rules.maxPlayers - 1).coerceAtLeast(2) }
        ui.text(rules.maxPlayers.toString(), sx + 64f + 40f, y + 28f, 40f, Pal.INK, Al.C)
        if (PK.chip(ui, sx + 64f + 80f, y, 64f, 56f, "+", false, 34f)) { app.sfx.tick(); rules.maxPlayers = (rules.maxPlayers + 1).coerceAtMost(PartyRules.MAX_PLAYERS) }
        y += 80f

        // the ceiling and the rounds
        label(ui, "سقف النقاط: يفوز من يبلغه أولًا", y)
        y += 24f
        val tl = PartyRules.TARGETS.map { if (it == 0) "بلا سقف" else it.toString() }
        chips(ui, y, tl, { PartyRules.TARGETS[it] == rules.target }).let { if (it >= 0) rules.target = PartyRules.TARGETS[it] }
        y += 78f
        label(ui, "عدد الجولات", y)
        y += 24f
        val rl = PartyRules.ROUNDS.map { if (it == 0) "حتى السقف" else it.toString() }
        chips(ui, y, rl, { PartyRules.ROUNDS[it] == rules.rounds }).let { if (it >= 0) rules.rounds = PartyRules.ROUNDS[it] }
        y += 78f
        label(ui, "زمن السؤال", y)
        y += 24f
        chips(ui, y, PartyRules.TIMES.map { "$it ثانية" }, { PartyRules.TIMES[it] == rules.timeSec }).let { if (it >= 0) rules.timeSec = PartyRules.TIMES[it] }
        y += 78f

        // the kinds of round
        label(ui, "أنواع الجولات (اختر ما تريد)", y)
        y += 24f
        val kinds = RoundKind.values().toList()
        chips(ui, y, kinds.map { it.label }, { kinds[it] in rules.kinds }).let {
            if (it >= 0) { val k = kinds[it]; if (k in rules.kinds) { if (rules.kinds.size > 1) rules.kinds.remove(k) } else rules.kinds.add(k) }
        }
        y += 78f
        if (RoundKind.RACE in rules.kinds) {
            label(ui, "زمن السباق على المرحلة", y)
            y += 24f
            chips(ui, y, PartyRules.RACE_TIMES.map { "$it ثانية" }, { PartyRules.RACE_TIMES[it] == rules.raceSec }).let { if (it >= 0) rules.raceSec = PartyRules.RACE_TIMES[it] }
            y += 78f
        }

        // the games that a race may be played on
        if (RoundKind.RACE in rules.kinds) {
            label(ui, "ألعاب السباق (اختر ما تريد)", y)
            y += 24f
            val types = PartyRules.RACE_CHOICES
            val perRow = 4
            val gap = 8f
            val cw = (672f - gap * (perRow - 1)) / perRow
            for ((i, t) in types.withIndex()) {
                val x = 696f - cw - (i % perRow) * (cw + gap)
                val on = t in rules.raceTypes
                if (PK.chip(ui, x, y + (i / perRow) * 64f, cw, 54f, PartyNames.raceLabel(t), on, 21f)) {
                    app.sfx.tick()
                    if (on) { if (rules.raceTypes.size > 1) rules.raceTypes.remove(t) } else rules.raceTypes.add(t)
                }
            }
            y += ((types.size + perRow - 1) / perRow) * 64f + 12f
        }

        // the categories
        label(ui, "تصنيفات الأسئلة", y)
        y += 24f
        val cats = app.partyBank().cats
        val names = listOf("الكل") + cats.map { it.name }
        val perRow = 4
        val gap = 8f
        val cw = (672f - gap * (perRow - 1)) / perRow
        for ((i, n) in names.withIndex()) {
            val col = i % perRow
            val row = i / perRow
            val x = 696f - cw - col * (cw + gap)
            val on = if (i == 0) rules.cats.isEmpty() else cats[i - 1].id in rules.cats
            if (PK.chip(ui, x, y + row * 64f, cw, 54f, n, on, 22f)) {
                app.sfx.tick()
                if (i == 0) rules.cats.clear()
                else {
                    val id = cats[i - 1].id
                    if (id in rules.cats) rules.cats.remove(id) else rules.cats.add(id)
                    if (rules.cats.size == cats.size) rules.cats.clear()
                }
            }
        }
        y += ((names.size + perRow - 1) / perRow) * 64f + 12f

        // the level
        label(ui, "مستوى الأسئلة", y)
        y += 24f
        chips(ui, y, listOf("الكل", "سهل", "متوسط", "صعب"), { it == rules.level }).let { if (it >= 0) rules.level = it }
        y += 78f

        // the heat and the cards
        val hw = (672f - 12f) / 2f
        if (PK.chip(ui, 696f - hw, y, hw, 56f, if (rules.heat) "سخونة الإجابة: مفعّلة" else "سخونة الإجابة: متوقفة", rules.heat, 22f)) { app.sfx.tick(); rules.heat = !rules.heat }
        if (PK.chip(ui, 696f - 2 * hw - 12f, y, hw, 56f, if (rules.powers) "بطاقات القوّة: مفعّلة" else "بطاقات القوّة: متوقفة", rules.powers, 22f)) { app.sfx.tick(); rules.powers = !rules.powers }
        y += 76f

        // what it comes to, and the button
        val end = StringBuilder()
        if (rules.target > 0 && rules.rounds > 0) end.append("تنتهي اللعبة عند بلوغ ").append(rules.target).append(" نقطة أو بعد ").append(rules.rounds).append(" جولة، أيهما أولًا.")
        else if (rules.target > 0) end.append("تنتهي اللعبة عند بلوغ ").append(rules.target).append(" نقطة.")
        else end.append("تنتهي اللعبة بعد ").append(rules.rounds).append(" جولة.")
        end.append(" ويُحسم التعادل بجولات فاصلة.")
        val used = ui.paragraph(end.toString(), Ui.DW / 2f, y + 10f, 640f, 22f, Pal.MUTED, Al.C, Fonts.MED, 32f)
        y += used + 24f
        contentH = (y - startY) + 26f + 20f
        ui.enabled = enabledBefore

        // the header and the button stay where they are while the rows scroll
        if (PK.header(ui, if (solo) "تدريب مع لاعبين آليين" else "قواعد الغرفة")) { app.sfx.tick(); back() }
        ui.rect(-ui.ox, barTop, ui.w, barH, Pal.PANEL)
        ui.rect(-ui.ox, barTop, ui.w, 2f, Pal.LINE)
        if (ui.button(24f, barTop + 12f, 672f, 88f, if (solo) "ابدأ التدريب" else "افتح الغرفة", true, true, 32f, icon = "play")) { app.sfx.tick(); open() }
    }
}

/** Where a friend looks for the rooms on the Wi-Fi, or types the address of one. */
class PartyJoinScreen(private val app: CharaApp) : Screen {
    private var finder: PartyFinder? = null
    private var fake: List<FoundRoom>? = null

    override fun show() {
        if (fake == null) {
            val f = PartyFinder(app.partyStamp())
            f.start()
            finder = f
            app.platform.wifiBroadcast(true)
        }
    }

    override fun hide() {
        finder?.stop()
        finder = null
        if (fake == null) app.platform.wifiBroadcast(false)
    }

    override fun back(): Boolean { app.go(PartyMenuScreen(app)); return true }

    /** Screenshot runs only: some rooms to show. */
    fun demo(rooms: List<FoundRoom>) { fake = rooms }

    private fun enter(host: String, port: Int, code: String) {
        val s = PartySession.guest(app, host, port, code)
        app.go(PartyScreen(app, s))
    }

    override fun draw(ui: Ui, dt: Float) {
        PK.backdrop(ui)
        if (PK.header(ui, "انضمّ إلى غرفة")) { app.sfx.tick(); back() }
        // the name
        val ny = 118f
        ui.card(24f, ny, 672f, 76f, 22f, Pal.PANEL, Pal.LINE, 2f)
        ui.text("اسمك:", 696f - 24f, ny + 38f, 24f, Pal.MUTED, Al.R, Fonts.MED)
        ui.text(PK.clip(ui, app.partyName(), 34f, 330f), 696f - 110f, ny + 36f, 34f, Pal.GOLD, Al.R)
        if (PK.chip(ui, 40f, ny + 12f, 150f, 52f, "غيّر الاسم", false, 22f)) { app.sfx.tick(); app.openModal(PartyNameModal()) }

        // the rooms
        ui.text("غرف قريبة منك", 696f, 236f, 30f, Pal.GOLD, Al.R)
        val dots = ".".repeat(1 + (ui.time * 2.5f).toInt() % 3)
        ui.text("يبحث$dots", 40f, 236f, 22f, Pal.MUTED, Al.L, Fonts.MED)
        val rooms = fake ?: finder?.rooms(System.currentTimeMillis()) ?: emptyList()
        var y = 272f
        if (rooms.isEmpty()) {
            val msg = if (finder?.failed == true) "تعذّر البحث التلقائي على هذا الجهاز. اطلب من صاحب الغرفة عنوانها وأدخله بنفسك."
            else "لا توجد غرف بعد. اطلب من صاحب الغرفة أن يفتحها، وتأكد أنكما على شبكة الواي‑فاي نفسها."
            ui.card(24f, y, 672f, 150f, 22f, Pal.PANEL, Pal.LINE, 2f)
            ui.paragraph(msg, Ui.DW / 2f, y + 48f, 600f, 24f, Pal.MUTED, Al.C, Fonts.MED, 38f)
        }
        for (r in rooms.take(6)) {
            ui.card(24f, y, 672f, 108f, 22f, Pal.PANEL, if (r.locked) Pal.LINE else Pal.hex("#6b4a2a"), 3f)
            ui.text(PK.clip(ui, r.name, 32f, 400f), 696f - 28f, y + 38f, 32f, Pal.INK, Al.R)
            ui.text(r.players.toString() + " من " + r.max + " لاعبين", 696f - 28f, y + 78f, 22f, Pal.MUTED, Al.R, Fonts.MED)
            if (r.locked) {
                ui.icon("lock", 70f, y + 54f, 44f, Pal.MUTED)
            } else if (ui.button(40f, y + 22f, 190f, 64f, "انضمّ", true, true, 28f, icon = "check")) {
                app.sfx.tick()
                enter(r.host, r.port, "")
            }
            y += 120f
        }
        // by hand
        val by = maxOf(y + 20f, ui.h - 210f)
        ui.paragraph(
            "إن لم تظهر الغرفة، اكتب العنوان والرمز الظاهرين على هاتف صاحب الغرفة.",
            Ui.DW / 2f, by, 620f, 22f, Pal.MUTED, Al.C, Fonts.MED, 34f
        )
        if (ui.button(24f, by + 76f, 672f, 84f, "إدخال عنوان الغرفة يدويًا", false, true, 28f, icon = "pencil")) { app.sfx.tick(); app.openModal(PartyAddressModal { h, p, c -> enter(h, p, c) }) }
    }
}

/** A keypad to type the address of a room and its code. */
class PartyAddressModal(private val onGo: (String, Int, String) -> Unit) : Modal() {
    private var ip = ""
    private var code = ""
    private var field = 0

    private fun valid(): Boolean = Regex("""\d{1,3}(\.\d{1,3}){3}(:\d{1,5})?""").matches(ip)

    override fun draw(app: CharaApp, ui: Ui, dt: Float) {
        val card = CardLayout(640f)
        card.title(ui, "عنوان الغرفة", 40f)
        card.custom(150f) { u, x, y, w ->
            fun box(by: Float, label: String, text: String, hint: String, on: Boolean, id: Int) {
                u.card(x, by, w, 68f, 18f, Pal.hex("#150d07"), if (on) Pal.GOLD else Pal.LINE, 3f)
                u.text(label, x + w - 18f, by + 34f, 22f, Pal.MUTED, Al.R, Fonts.MED)
                if (text.isEmpty()) u.text(hint, x + 24f, by + 34f, 24f, Pal.hex("#6f5c44"), Al.L, Fonts.MED)
                else u.text(text, x + 24f, by + 34f, 34f, Pal.INK, Al.L)
                if (on) u.rect(x + 24f + (if (text.isEmpty()) 0f else u.textW(text, 34f)) + 4f, by + 18f, 3f, 32f, Pal.GOLD, if ((u.time * 2f).toInt() % 2 == 0) 1f else 0.2f)
                if (u.tapped(x, by, w, 68f)) { app.sfx.tick(); field = id }
            }
            box(y, "العنوان", ip, "192.168.1.5", field == 0, 0)
            box(y + 80f, "الرمز", code, "اختياري", field == 1, 1)
        }
        card.custom(4 * 74f) { u, x, y, w ->
            val keys = listOf("1", "2", "3", "حذف", "4", "5", "6", ".", "7", "8", "9", ":")
            val kw = (w - 3 * 10f) / 4f
            for ((i, k) in keys.withIndex()) {
                val kx = x + w - kw - (i % 4) * (kw + 10f)
                val ky = y + (i / 4) * 74f
                if (u.button(kx, ky, kw, 64f, k, k == "حذف", true, if (k == "حذف") 22f else 30f)) {
                    app.sfx.tick()
                    if (field == 0) {
                        ip = if (k == "حذف") ip.dropLast(1) else if (ip.length < 21 && (k != ":" || (":" !in ip && ip.isNotEmpty()))) ip + k else ip
                    } else if (k == "حذف") code = code.dropLast(1)
                    else if (k[0].isDigit() && code.length < 4) code += k
                }
            }
            val ky = y + 3 * 74f
            if (u.button(x + w - kw - 0f * (kw + 10f), ky, kw, 64f, "0", false, true, 30f)) {
                app.sfx.tick()
                if (field == 0) { if (ip.length < 21) ip += "0" } else if (code.length < 4) code += "0"
            }
            if (u.button(x + w - 3 * kw - 2 * 10f, ky, 2 * kw + 10f, 64f, "مسح الكل", false, true, 24f, icon = "eraser")) { app.sfx.tick(); if (field == 0) ip = "" else code = "" }
        }
        card.buttons2("إلغاء", { app.closeModal() }, "اتصل", {
            if (valid()) {
                val parts = ip.split(":")
                val port = parts.getOrNull(1)?.toIntOrNull() ?: PartyProto.PORT
                app.closeModal()
                onGo(parts[0], port, code)
            } else app.toast("العنوان غير صحيح. مثال: 192.168.1.5")
        }, "close", "check")
        card.draw(ui)
    }
}

/** Small drawings for the menus (no people: a podium, a star and some sparks). */
internal object PartyArt {
    /** The round button of the map: a small podium with a star over it and the word under it. No faces and no figures. */
    fun button(ui: Ui, cx: Float, cy: Float, down: Boolean) {
        val y = cy + (if (down) 3f else 0f)
        ui.circle(cx, y + 5f, 40f, Pal.BLACK, 0.3f)
        ui.circle(cx, y, 41f, Pal.hex("#7a4a12"))
        ui.circle(cx, y, 37f, Pal.hex("#f2b640"))
        ui.circle(cx, y, 32f, Pal.hex("#1d6f8c"))
        ui.ellipse(cx, y - 15f, 22f, 9f, Pal.hex("#8fdcf0"), 0.35f)
        val w = 15f
        val base = y + 19f
        fun bar(x: Float, h: Float, c: Color) {
            ui.rrect(x - w / 2f, base - h, w, h, 3f, c)
            ui.rect(x - w / 2f + 3f, base - h + 3f, 3f, h - 6f, Pal.WHITE, 0.3f)
        }
        bar(cx - w - 2f, 16f, Pal.hex("#c9d2dc"))
        bar(cx + w + 2f, 11f, Pal.hex("#c98a56"))
        bar(cx, 23f, Pal.hex("#f6c85a"))
        ui.icon("star", cx, base - 23f - 9f, 17f, Pal.hex("#fff3c4"))
        val label = "الأصدقاء"
        val tw = ui.textW(label, 20f, Fonts.MED) + 24f
        ui.rrect(cx - tw / 2f, y + 46f, tw, 30f, 15f, Pal.BLACK, 0.55f)
        ui.text(label, cx, y + 61f, 20f, Pal.WHITE, Al.C, Fonts.MED)
    }

    fun podium(ui: Ui, cx: Float, cy: Float, s: Float) {
        val w = s * 0.34f
        val gap = s * 0.04f
        val base = cy + s * 0.5f
        val gold = Pal.hex("#e9bb62")
        val silver = Pal.hex("#c9d2dc")
        val bronze = Pal.hex("#c98a56")
        ui.glow(cx, cy, s * 1.1f, Pal.hex("#e9bb62"), 0.18f)
        fun bar(x: Float, h: Float, c: Color, n: String) {
            ui.rrect(x - w / 2f, base - h + 4f, w, h, 12f, Pal.BLACK, 0.3f)
            ui.rrectV(x - w / 2f, base - h, w, h, 12f, c, Pal.hex("#8a5a0d"))
            ui.text(n, x, base - h + w * 0.5f, w * 0.55f, PK.DARK, Al.C)
        }
        bar(cx - w - gap, s * 0.5f, silver, "2")
        bar(cx + w + gap, s * 0.38f, bronze, "3")
        bar(cx, s * 0.72f, gold, "1")
        ui.icon("star", cx, base - s * 0.72f - s * 0.2f, s * 0.34f, Pal.hex("#fff3c4"))
        ui.icon("star", cx - s * 0.62f, base - s * 0.55f, s * 0.14f, Pal.GOLD, 0.8f)
        ui.icon("star", cx + s * 0.64f, base - s * 0.68f, s * 0.11f, Pal.GOLD, 0.7f)
    }
}
