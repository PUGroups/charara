package com.pugroups.charara

import com.pugroups.charara.logic.Level
import com.pugroups.charara.logic.LevelType

/**
 * All the games in one list, each at any of its levels. It opens for a player who has finished the whole journey; in a build made for trying the game out it
 * is always there. Nothing is won or lost here.
 */
class GamesScreen(private val app: CharaApp) : Screen {
    private val sc = Scroller()
    private val d = app.data
    /** The newest games first. */
    private val kinds = LevelType.entries.filter { t -> t != LevelType.ATTIC && d.levels.any { it.type == t } }.sortedByDescending { it.ordinal }

    override fun back(): Boolean { app.goMap(); return true }

    override fun draw(ui: Ui, dt: Float) {
        ui.gradV(-ui.ox, 0f, ui.w, ui.h, Pal.hex("#2c1b3d"), Pal.hex("#120b1a"))
        val list = 104f + 74f; val rowH = 168f; val cw = 328f
        val rows = (kinds.size + 1) / 2
        sc.update(ui, dt, rows * rowH + 30f, ui.h - list)
        for ((i, k) in kinds.withIndex()) {
            val y = list + 8f + i / 2 * rowH - sc.offset
            if (y > ui.h || y < list - rowH) continue
            val x = if (i % 2 == 0) Ui.DW / 2f + 8f else Ui.DW / 2f - 8f - cw
            val c = MapNodes.typeColor(k); val h = rowH - 18f
            val dy = if (ui.held(x, y, cw, h)) 3f else 0f
            ui.rrect(x, y + 6f, cw, h, 24f, Pal.BLACK, 0.35f)
            ui.card(x, y + dy, cw, h, 24f, Pal.hex("#3a2650"), mix(c, Pal.hex("#3a2650"), 0.25f), 3f)
            ui.rrect(x + cw - 84f, y + dy + 20f, 64f, 64f, 20f, mix(c, Pal.BLACK, 0.3f)); ui.rrect(x + cw - 84f, y + dy + 17f, 64f, 62f, 20f, c)
            ui.icon("play", x + cw - 52f, y + dy + 48f, 34f, Pal.WHITE)
            val name = app.typeLabel(k)
            ui.text(name, x + cw - 98f, y + dy + 48f, 27f * minOf(1f, (cw - 124f) / maxOf(1f, ui.textW(name, 27f))), Pal.WHITE, Al.R)
            ui.text("${d.levels.count { it.type == k }} مرحلة", x + cw - 24f, y + dy + 116f, 22f, Pal.hex("#c7b4dc"), Al.R, Fonts.MED)
            if (k.ordinal >= LevelType.GOODS.ordinal) { ui.rrect(x + 18f, y + dy + 98f, 84f, 34f, 17f, Pal.hex("#39b06a")); ui.text("جديدة", x + 60f, y + dy + 115f, 20f, Pal.WHITE, Al.C) }
            if (!sc.isDragging && ui.ptr.tapY > list && ui.tapped(x, y, cw, h)) { app.sfx.tick(); app.openModal(GameModal(k, 0)) }
        }
        ui.rect(-ui.ox, 104f, ui.w, 68f, Pal.hex("#2c1b3d"))
        pageHeader(ui, app, "صالة الألعاب", kinds.size.toString()) { back() }
        ui.text("العب أي لعبة في أي مرحلة، بلا قلوب ولا نجوم", Ui.DW / 2f, 138f, 24f, Pal.hex("#e6d6f5"), Al.C, Fonts.MED)
    }
}

/** Chooses one of the levels of a game. They are in the order of the journey, so they grow harder. */
class GameModal(private val kind: LevelType, private var k: Int, private val note: String = "") : Modal() {
    override fun draw(app: CharaApp, ui: Ui, dt: Float) {
        val all = app.data.levels.filter { it.type == kind }
        k = k.coerceIn(0, all.size - 1)
        val card = CardLayout(600f)
        card.title(ui, app.typeLabel(kind), 44f)
        if (note.isNotEmpty()) card.para(ui, note, 28f, Pal.GOLD)
        card.para(ui, "المرحلة ${k + 1} من ${all.size}", 32f, Pal.INK, Fonts.BOLD)
        card.para(ui, all[k].name + " · " + app.data.countries[all[k].ch].name, 24f, Pal.MUTED)
        card.space(8f)
        card.button("العب", true, icon = "play") { app.startFree(kind, k) }
        card.buttons2("التالية", { k = minOf(all.size - 1, k + 1) }, "السابقة", { k = maxOf(0, k - 1) })
        card.buttons2("+10", { k = minOf(all.size - 1, k + 10) }, "-10", { k = maxOf(0, k - 10) })
        card.buttons2("الأصعب", { k = all.size - 1 }, "الأسهل", { k = 0 })
        card.button("إغلاق", icon = "close") { app.closeModal() }
        card.draw(ui)
    }
}

/** Told once, when the last level of the journey is done. */
class GamesOpenModal : Modal() {
    override fun draw(app: CharaApp, ui: Ui, dt: Float) {
        val card = CardLayout(600f)
        card.title(ui, "أتممتَ الرحلة كلها!", 44f)
        card.para(ui, "مبارك! فُتحت لك صالة الألعاب: كل ألعاب القصر في قائمة واحدة، تلعب أيّها شئت متى شئت.", 27f)
        card.para(ui, "تجدها دائمًا في قائمة الإعدادات.", 23f, Pal.MUTED)
        card.space(8f)
        card.button("ادخل صالة الألعاب", true, icon = "play") { app.go(GamesScreen(app)) }
        card.button("لاحقًا", icon = "map") { app.closeModal() }
        card.draw(ui)
    }
}
