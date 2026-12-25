package com.pugroups.charara

import com.pugroups.charara.logic.CPhase
import com.pugroups.charara.logic.GameData
import com.pugroups.charara.logic.Level
import com.pugroups.charara.logic.PartyRules
import com.pugroups.charara.logic.RoundKind

/** A race in progress on this phone: the level the room chose, played by the same game views as the campaign. */
internal class RaceRun(val no: Int, private val screen: PartyScreen, override val level: Level, d: GameData, app: CharaApp) : GameHost {
    override var alive = true
    private var view: GameView? = null

    init {
        view = try { makeGameView(GameApi(app, this), level, d) } catch (e: Exception) { null }
    }

    val ready: Boolean get() = view != null

    override fun onWin(stars: Int, note: String?) { if (alive) screen.raceFinished(true) }
    override fun onLose(note: String?) { if (alive) screen.raceFinished(false) }
    override fun changeTitle(t: String) {}
    override fun changePill(t: String) {}
    override fun changeHint(on: Boolean) {}
    override val hintPrice: Int get() = 0

    fun draw(ui: Ui, dt: Float, top: Float) { view?.draw(ui, dt, top) }
    fun demo(stage: Int) { view?.demo(stage) }
    fun back(): Boolean = view?.onBack() == true

    fun dispose() {
        alive = false
        view?.dispose()
        view = null
    }
}

/**
 * The room of a friends challenge on one phone. What is drawn follows the phase the room is in: waiting for the owner to let
 * us in, the lobby, the introduction of a round, the question (or the race), the result, the podium.
 */
class PartyScreen(internal val app: CharaApp, internal val session: PartySession) : Screen {
    internal val client get() = session.client
    internal var now = 0L

    private var lastPhase = CPhase.JOINING
    /** Seconds since the phase changed. */
    internal var phaseT = 0f

    // the word game
    internal val picked = ArrayList<Int>()
    internal var shake = 0f
    internal var lastTries = 2
    internal var lastSecs = -1

    // the race
    internal var race: RaceRun? = null
    /** null while playing; true after finishing the level; false after losing it or giving up. */
    internal var raceResult: Boolean? = null

    private var seenReactions = 0

    /** The seconds that the last frame took (the sub-screens read it). */
    internal var dt = 0f
    /** The result and the final screens are taller than the phone: their content scrolls. */
    internal val scroll = Scroller()
    internal var contentH = 0f

    /** Screenshot runs only: leaving this screen does not close the room (the script shows another phone's screen meanwhile). */
    internal var keep = false

    override fun hide() {
        race?.dispose()
        race = null
        if (!keep) session.close()
    }

    internal fun leave() { app.go(PartyMenuScreen(app)) }

    override fun back(): Boolean {
        val c = client
        when (c.phase) {
            CPhase.JOINING, CPhase.WAITING, CPhase.ENDED, CPhase.CLOSED -> leave()
            CPhase.ACTIVE -> {
                val r = race
                if (r != null && raceResult == null && !r.back()) {
                    app.openModal(ConfirmModal("الانسحاب من السباق؟ تأخذ صفرًا في هذه الجولة.", "انسحب", "تابع السباق") { raceFinished(false) })
                } else if (r == null || raceResult != null) confirmLeave()
            }
            else -> confirmLeave()
        }
        return true
    }

    private fun confirmLeave() {
        val text = when (session.mode) {
            PartySession.Mode.HOST -> "إغلاق الغرفة؟ سيخرج كل اللاعبين منها."
            PartySession.Mode.SOLO -> "إنهاء التدريب؟"
            PartySession.Mode.GUEST -> "مغادرة الغرفة؟"
        }
        val yes = if (session.mode == PartySession.Mode.HOST) "أغلق الغرفة" else if (session.mode == PartySession.Mode.SOLO) "أنهِ" else "غادر"
        app.openModal(ConfirmModal(text, yes, "ابقَ") { leave() })
    }

    internal fun raceFinished(ok: Boolean) {
        if (raceResult != null) return
        raceResult = ok
        client.finishRace(ok)
        if (ok) { app.sfx.win() } else app.sfx.lose()
    }

    // ---------- the frame ----------
    override fun draw(ui: Ui, dt: Float) {
        this.dt = dt
        session.pump()
        now = app.nowMs()
        val ph = client.phase
        if (ph != lastPhase) { onPhase(ph); lastPhase = ph; phaseT = 0f }
        phaseT += dt
        if (client.reactions.size > seenReactions) app.sfx.tick()
        seenReactions = client.reactions.size
        PK.backdrop(ui)
        when (ph) {
            CPhase.JOINING, CPhase.WAITING -> drawWaiting(ui)
            CPhase.LOBBY -> drawLobby(ui)
            CPhase.INTRO -> drawIntro(ui)
            CPhase.ACTIVE -> if (client.round?.kind == RoundKind.RACE) drawRace(ui, dt) else drawQuestion(ui)
            CPhase.REVEAL -> drawReveal(ui)
            CPhase.ENDED -> drawEnd(ui)
            CPhase.CLOSED -> drawClosed(ui)
        }
    }

    private fun onPhase(ph: CPhase) {
        scroll.offset = 0f
        scroll.stop()
        contentH = 0f
        when (ph) {
            CPhase.INTRO -> { app.sfx.chime(); race?.dispose(); race = null }
            CPhase.ACTIVE -> { picked.clear(); shake = 0f; lastTries = 2; lastSecs = -1; raceResult = null; race?.dispose(); race = null }
            CPhase.REVEAL -> {
                race?.dispose(); race = null
                val row = client.result?.row(client.myId)
                if (row != null && !row.spectator) { if (row.ok) app.sfx.right() else app.sfx.wrong() }
            }
            CPhase.ENDED -> {
                val me = client.end?.rows?.firstOrNull { it.id == client.myId }
                if (me != null && me.place == 1) app.sfx.win() else app.sfx.chime()
            }
            CPhase.LOBBY -> { race?.dispose(); race = null }
            else -> {}
        }
    }

    // ---------- waiting for the owner to let us in ----------
    private fun drawWaiting(ui: Ui) {
        if (PK.header(ui, "الانضمام إلى غرفة")) { app.sfx.tick(); back() }
        val joining = client.phase == CPhase.JOINING
        ui.card(24f, 150f, 672f, 520f, 28f, Pal.PANEL, Pal.hex("#6b4a2a"), 3f)
        val dots = ".".repeat(1 + (ui.time * 2.5f).toInt() % 3)
        if (joining) {
            ui.text("يتّصل بالغرفة$dots", Ui.DW / 2f, 230f, 34f, Pal.GOLD, Al.C)
            ui.paragraph("إن طال الانتظار فتأكد أنك على شبكة الواي‑فاي نفسها.", Ui.DW / 2f, 300f, 580f, 24f, Pal.MUTED, Al.C, Fonts.MED, 38f)
        } else {
            ui.text(PK.clip(ui, client.room, 34f, 580f), Ui.DW / 2f, 214f, 34f, Pal.GOLD, Al.C)
            ui.text("بانتظار موافقة صاحب الغرفة$dots", Ui.DW / 2f, 268f, 28f, Pal.INK, Al.C)
        }
        ui.text("رقم التحقق", Ui.DW / 2f, 360f, 26f, Pal.MUTED, Al.C, Fonts.MED)
        ui.rrect(Ui.DW / 2f - 150f, 392f, 300f, 130f, 28f, Pal.hex("#150d07"))
        ui.card(Ui.DW / 2f - 150f, 392f, 300f, 130f, 28f, Pal.hex("#150d07"), Pal.GOLD, 3f)
        ui.text(client.verify, Ui.DW / 2f, 458f, 84f, Pal.GOLD, Al.C)
        ui.paragraph(
            "اعرض هذا الرقم على صاحب الغرفة، فيطابقه مع الرقم الظاهر في طلبك قبل أن يقبلك.",
            Ui.DW / 2f, 568f, 580f, 24f, Pal.INK, Al.C, Fonts.MED, 38f
        )
        if (ui.button(24f, 700f, 672f, 84f, "إلغاء الطلب", false, true, 28f, icon = "close")) { app.sfx.tick(); leave() }
    }

    // ---------- the room that has closed ----------
    private fun drawClosed(ui: Ui) {
        if (PK.header(ui, "الغرفة")) { app.sfx.tick(); leave() }
        ui.card(24f, 200f, 672f, 360f, 28f, Pal.PANEL, Pal.hex("#6b4a2a"), 3f)
        ui.text("انتهت الجلسة", Ui.DW / 2f, 270f, 40f, Pal.GOLD, Al.C)
        ui.paragraph(reasonText(client.closedWhy), Ui.DW / 2f, 350f, 580f, 28f, Pal.INK, Al.C, Fonts.MED, 44f)
        if (ui.button(60f, 468f, 600f, 76f, "العودة", true, true, 30f, icon = "back")) { app.sfx.tick(); leave() }
    }

    // ---------- the lobby ----------
    internal fun rulesText(r: PartyRules): String {
        val sb = StringBuilder()
        sb.append("حتى ").append(r.maxPlayers).append(" لاعبين")
        if (r.target > 0) sb.append("، السقف ").append(r.target).append(" نقطة")
        if (r.rounds > 0) sb.append("، ").append(r.rounds).append(" جولة")
        sb.append("، ").append(r.timeSec).append(" ثانية للسؤال.")
        sb.append(" الجولات: ").append(r.kinds.joinToString("، ") { it.label }).append(".")
        if (RoundKind.RACE in r.kinds) {
            val all = PartyRules.RACE_CHOICES.all { it in r.raceTypes }
            sb.append(" ألعاب السباق: ")
            sb.append(if (all) "كلها" else PartyRules.RACE_CHOICES.filter { it in r.raceTypes }.joinToString("، ") { PartyNames.raceLabel(it) }).append(".")
        }
        val bank = app.partyBank()
        sb.append(" التصنيفات: ").append(if (r.cats.isEmpty()) "الكل" else r.cats.joinToString("، ") { bank.catName(it) }).append(".")
        if (r.level != 0) sb.append(" المستوى: ").append(listOf("", "سهل", "متوسط", "صعب")[r.level]).append(".")
        sb.append(if (r.heat) " السخونة مفعّلة" else " السخونة متوقفة").append(if (r.powers) "، والبطاقات مفعّلة." else "، والبطاقات متوقفة.")
        return sb.toString()
    }

    private fun drawLobby(ui: Ui) {
        if (PK.header(ui, "غرفة اللعب")) { app.sfx.tick(); back() }
        val c = client
        val room = session.room
        var y = 110f
        val host = session.mode != PartySession.Mode.GUEST

        // the room: its name, its code and what the rules are
        val summary = rulesText(c.rules)
        val lines = ui.wrap(summary, 21f, 420f, Fonts.MED)
        val cardH = maxOf(176f, 74f + lines.size * 30f + (if (session.addresses.isNotEmpty()) 36f else 0f))
        ui.card(24f, y, 672f, cardH, 24f, Pal.PANEL, Pal.hex("#6b4a2a"), 3f)
        ui.text(PK.clip(ui, c.room, 34f, 420f), 696f - 26f, y + 36f, 34f, Pal.GOLD, Al.R)
        ui.paragraph(summary, 696f - 26f, y + 76f, 420f, 21f, Pal.MUTED, Al.R, Fonts.MED, 30f)
        // the code
        ui.rrect(40f, y + 22f, 190f, 112f, 22f, Pal.hex("#150d07"))
        ui.text("رمز الغرفة", 40f + 95f, y + 46f, 20f, Pal.MUTED, Al.C, Fonts.MED)
        ui.text(c.code, 40f + 95f, y + 92f, 50f, Pal.INK, Al.C)
        if (session.addresses.isNotEmpty()) {
            val addr = session.addresses[0] + (if (session.port != 0 && session.port != com.pugroups.charara.logic.PartyProto.PORT) ":" + session.port else "")
            ui.text("العنوان: $addr", 696f - 26f, y + cardH - 26f, 24f, Pal.INK, Al.R, Fonts.MED)
        }
        if (c.locked) ui.text("الغرفة مقفلة", 40f + 95f, y + 156f, 22f, Pal.RED, Al.C, Fonts.MED)
        y += cardH + 14f

        // those who ask to come in (the owner decides, after matching the number that the friend sees on their own phone)
        val pend = room?.pending() ?: emptyList()
        if (host && pend.isNotEmpty()) {
            ui.text("طلبات الانضمام (" + pend.size + ")", 696f, y + 14f, 26f, Pal.GOLD, Al.R)
            ui.text("طابق الرقم مع ما يظهر على هاتف صديقك", 24f, y + 15f, 20f, Pal.MUTED, Al.L, Fonts.MED)
            y += 36f
            for (p in pend.take(2)) {
                ui.card(24f, y, 672f, 88f, 22f, Pal.hex("#2a2210"), Pal.GOLD2, 3f)
                PK.badge(ui, 696f - 52f, y + 44f, 26f, PK.color(p.id), p.name)
                ui.text(PK.clip(ui, p.name, 30f, 250f), 696f - 96f, y + 28f, 30f, Pal.INK, Al.R)
                ui.text("رقم التحقق: " + p.verify, 696f - 96f, y + 64f, 28f, Pal.GOLD, Al.R)
                if (ui.button(40f, y + 16f, 130f, 56f, "قبول", true, true, 26f, icon = "check")) {
                    app.sfx.tick()
                    if (!room!!.accept(p.id, now)) app.toast("لا يمكن قبوله الآن: الغرفة ممتلئة.")
                }
                if (ui.button(180f, y + 16f, 110f, 56f, "رفض", false, true, 24f, icon = "close")) { app.sfx.tick(); room!!.reject(p.id) }
                y += 98f
            }
            if (pend.size > 2) { ui.text("وطلبات أخرى بالانتظار: " + (pend.size - 2), Ui.DW / 2f, y + 6f, 22f, Pal.MUTED, Al.C, Fonts.MED); y += 28f }
            y += 6f
        }

        // those who are in
        ui.text("اللاعبون (" + c.players.size + " من " + c.rules.maxPlayers + ")", 696f, y + 14f, 26f, Pal.GOLD, Al.R)
        y += 36f
        for (p in c.players) {
            ui.card(24f, y, 672f, 62f, 18f, Pal.PANEL, if (p.id == c.myId) Pal.GOLD2 else Pal.LINE, 2f)
            PK.badge(ui, 696f - 38f, y + 31f, 21f, PK.color(p.color), p.name, if (p.online) 1f else 0.4f)
            ui.text(PK.clip(ui, p.name, 28f, 300f), 696f - 76f, y + 31f, 28f, if (p.online) Pal.INK else Pal.MUTED, Al.R)
            var tx = 696f - 76f - minOf(300f, ui.textW(p.name, 28f)) - 14f
            fun tag(t: String, col: com.badlogic.gdx.graphics.Color) {
                val tw = ui.textW(t, 18f, Fonts.MED) + 20f
                ui.rrect(tx - tw, y + 18f, tw, 26f, 13f, col, 0.9f)
                ui.text(t, tx - tw / 2f, y + 31f, 18f, PK.DARK, Al.C, Fonts.BOLD)
                tx -= tw + 8f
            }
            if (p.id == 0) tag("صاحب الغرفة", Pal.GOLD)
            if (p.id == c.myId) tag("أنت", Pal.TEAL)
            if (p.bot) tag("آلي", Pal.hex("#8a97a8"))
            if (host && p.id != 0) {
                if (PK.chip(ui, 40f, y + 8f, 120f, 46f, if (p.bot) "إزالة" else "إخراج", false, 20f)) {
                    app.sfx.tick()
                    if (p.bot) room!!.removeBot(p.id) else room!!.kick(p.id)
                }
            }
            y += 70f
        }

        // the buttons at the bottom
        if (host) {
            val joined = c.players.count { it.online }
            val canStart = joined >= 2
            var by = maxOf(y + 10f, ui.h - 232f)
            if (ui.button(24f, by, 672f, 88f, if (canStart) "ابدأ اللعب" else "بانتظار لاعب آخر على الأقل", true, canStart, 32f, icon = "play")) {
                app.sfx.tick()
                if (!room!!.start(now)) app.toast("لا يمكن البدء الآن.")
            }
            by += 100f
            val full = c.players.size >= c.rules.maxPlayers
            val hw = (672f - 12f) / 2f
            if (ui.button(24f + hw + 12f, by, hw, 68f, "أضف لاعبًا آليًا", false, !full, 24f, icon = "gear")) { app.sfx.tick(); room!!.addBot(now) }
            if (session.mode == PartySession.Mode.HOST) {
                if (ui.button(24f, by, hw, 68f, if (c.locked) "افتح الغرفة" else "اقفل الغرفة", false, true, 24f, icon = "lock")) { app.sfx.tick(); room!!.lock(!c.locked) }
            } else {
                if (ui.button(24f, by, hw, 68f, "إنهاء التدريب", false, true, 24f, icon = "door")) { app.sfx.tick(); confirmLeave() }
            }
        } else {
            val by = maxOf(y + 10f, ui.h - 190f)
            ui.paragraph("بانتظار صاحب الغرفة ليبدأ اللعب...", Ui.DW / 2f, by, 620f, 28f, Pal.INK, Al.C, Fonts.BOLD, 40f)
            if (ui.button(24f, by + 60f, 672f, 80f, "غادر الغرفة", false, true, 28f, icon = "door")) { app.sfx.tick(); confirmLeave() }
        }
    }

    // ---------- the introduction of a round ----------
    internal fun roundTitle(no: Int, sudden: Boolean): String {
        if (sudden) return "جولة فاصلة"
        val total = client.rules.rounds
        return "الجولة " + no + (if (total > 0) " من $total" else "")
    }

    private fun drawIntro(ui: Ui) {
        val c = client
        val sudden = c.sudden.isNotEmpty()
        if (PK.header(ui, roundTitle(c.introNo, sudden))) { app.sfx.tick(); back() }
        val kind = c.introKind ?: RoundKind.QUIZ
        val pop = Ease.outBack((phaseT / 0.4f).coerceIn(0f, 1f))
        val cx = Ui.DW / 2f
        val cy = 300f
        val col = kindColor(kind)
        ui.glow(cx, cy, 250f * pop, col, 0.22f)
        ui.circle(cx, cy, 110f * pop, Pal.BLACK, 0.35f)
        ui.circle(cx, cy, 104f * pop, col)
        ui.circle(cx, cy, 90f * pop, Pal.hex("#1a110a"))
        ui.ring(cx, cy, (104f + (phaseT * 40f) % 26f) * pop, col, 1f - ((phaseT * 40f) % 26f) / 26f)
        kindGlyph(ui, kind, cx, cy, 120f * pop, col)
        ui.text(kind.label, cx, 470f, 58f * pop.coerceAtLeast(0.2f), Pal.GOLD, Al.C)
        if (c.introCat.isNotEmpty()) {
            val tw = ui.textW(c.introCat, 26f, Fonts.MED) + 44f
            ui.rrect(cx - tw / 2f, 516f, tw, 46f, 23f, Pal.PANEL2)
            ui.text(c.introCat, cx, 539f, 26f, Pal.INK, Al.C, Fonts.MED)
        }
        if (kind == RoundKind.RACE) {
            ui.paragraph("المرحلة: " + (c.introRace ?: "") + ". أنهِها قبل الآخرين؛ لديك " + c.rules.raceSec + " ثانية.", cx, 600f, 600f, 26f, Pal.INK, Al.C, Fonts.MED, 40f)
        }
        var y = 650f
        if (sudden) {
            val names = c.sudden.mapNotNull { c.info(it)?.name }.joinToString(" و ")
            ui.card(24f, y, 672f, 100f, 22f, Pal.hex("#3a1a14"), Pal.RED, 3f)
            ui.text("تعادل! جولة فاصلة بين:", cx, y + 30f, 26f, Pal.hex("#ffd0c8"), Al.C)
            ui.text(PK.clip(ui, names, 30f, 620f), cx, y + 68f, 30f, Pal.INK, Al.C)
            y += 114f
            if (c.myId !in c.sudden) { ui.text("تشاهد هذه الجولة، ولا تجيب فيها.", cx, y + 12f, 24f, Pal.MUTED, Al.C, Fonts.MED); y += 34f }
        }
        standingsMini(ui, y + 10f)
    }

    /** The players by score, as a list of small rows (the scores before the round that is about to start). */
    internal fun standingsMini(ui: Ui, top: Float) {
        val all = PK.ranked(client.players)
        val fit = maxOf(2, ((ui.h - 24f - top - 34f) / 60f).toInt())
        val list = if (all.size <= fit) all else all.take(fit - 1) + all.filter { it.id == client.myId && all.indexOf(it) >= fit - 1 }
        ui.text("الترتيب", 696f, top + 12f, 24f, Pal.GOLD, Al.R)
        var y = top + 34f
        for (p in list) {
            val i = all.indexOf(p)
            val me = p.id == client.myId
            ui.card(24f, y, 672f, 54f, 16f, Pal.PANEL, if (me) Pal.GOLD2 else Pal.LINE, 2f)
            ui.text((i + 1).toString(), 696f - 30f, y + 27f, 24f, Pal.MUTED, Al.C)
            PK.badge(ui, 696f - 76f, y + 27f, 18f, PK.color(p.color), p.name, if (p.online) 1f else 0.4f)
            ui.text(PK.clip(ui, p.name, 26f, 340f), 696f - 108f, y + 27f, 26f, if (p.online) Pal.INK else Pal.MUTED, Al.R)
            ui.text(p.score.toString(), 56f, y + 27f, 28f, Pal.GOLD, Al.L)
            if (p.heat >= 2) PK.flame(ui, 150f, y + 27f, 30f, PK.heatColor(p.heat))
            y += 60f
        }
    }

    internal fun kindColor(k: RoundKind) = when (k) {
        RoundKind.QUIZ -> Pal.hex("#43bdae")
        RoundKind.RIDDLE -> Pal.hex("#b58cf0")
        RoundKind.SCRAMBLE -> Pal.hex("#f0a24b")
        RoundKind.RACE -> Pal.hex("#5db4ff")
    }

    internal fun kindGlyph(ui: Ui, k: RoundKind, cx: Float, cy: Float, s: Float, col: com.badlogic.gdx.graphics.Color) {
        when (k) {
            RoundKind.QUIZ -> ui.text("؟", cx, cy + s * 0.02f, s * 0.8f, col, Al.C)
            RoundKind.RIDDLE -> ui.icon("search", cx, cy, s * 0.5f, col)
            RoundKind.SCRAMBLE -> ui.icon("shuffle", cx, cy, s * 0.5f, col)
            RoundKind.RACE -> ui.icon("play", cx, cy, s * 0.5f, col)
        }
    }

    internal fun reasonText(why: String): String = when (why) {
        "rejected" -> "لم يقبل صاحب الغرفة طلبك."
        "kicked" -> "أخرجك صاحب الغرفة."
        "full" -> "الغرفة ممتلئة."
        "locked" -> "الغرفة مقفلة، لا تستقبل لاعبين جددًا."
        "started" -> "بدأت اللعبة قبل وصولك."
        "version" -> "إصدار اللعبة عندك يختلف عن إصدار صاحب الغرفة. حدّثا اللعبة إلى النسخة نفسها."
        "code" -> "رمز الغرفة غير صحيح."
        "busy" -> "طلبات كثيرة الآن. حاول بعد قليل."
        "closed" -> "أغلق صاحب الغرفة الغرفة."
        "lost" -> "انقطع الاتصال بالغرفة."
        "unreachable" -> "تعذّر الوصول إلى الغرفة. تأكد أنكما على شبكة الواي‑فاي نفسها وأن العنوان صحيح."
        "left" -> "غادرتَ الغرفة."
        else -> "أغلق صاحب الغرفة الغرفة بعد انتهاء اللعبة. إلى لقاء في جولة أخرى!"
    }

    // ---------- for the screenshot runs ----------
    /** Scripted moves: 0 = the owner answers the round that is open as a right answer; 1 = as a wrong one. */
    fun demo(stage: Int) {
        val room = session.room ?: return
        val s = room.spec ?: return
        val c = client
        when (stage) {
            0, 1 -> {
                if (c.round?.kind == RoundKind.RACE) { race?.demo(0); return }
                val right = stage == 0
                when (c.round?.kind) {
                    RoundKind.QUIZ, RoundKind.RIDDLE -> c.answerChoice(if (right) s.answer else (s.answer + 1) % s.opts.size)
                    RoundKind.SCRAMBLE -> c.answerWord(if (right) s.word else "")
                    else -> {}
                }
            }
            2 -> if (c.cards.isNotEmpty()) c.useCard(c.cards[0])
            3 -> { if (c.round?.kind == RoundKind.RACE) raceFinished(true) }
            4 -> room.skip()
            5 -> for (k in 0 until 6) if (k == 2) c.react(k)
        }
    }

    /** Screenshot runs only: puts the first `n` letters of the word into the slots, as a player would by tapping. */
    fun demoPick(n: Int) {
        val word = session.room?.spec?.word ?: return
        val opts = client.round?.opts ?: return
        val letters = com.pugroups.charara.logic.Text.chars(word)
        picked.clear()
        for (k in 0 until minOf(n, letters.size)) {
            val i = opts.indices.firstOrNull { opts[it] == letters[k] && it !in picked } ?: break
            picked.add(i)
        }
    }

    companion object {
        /** Seconds of the time left at which the clock begins to tick. */
        const val TICK_FROM = 3
    }
}
