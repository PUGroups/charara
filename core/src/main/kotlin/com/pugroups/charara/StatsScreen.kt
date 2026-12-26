package com.pugroups.charara

import com.badlogic.gdx.Gdx
import com.pugroups.charara.logic.LevelStat
import com.pugroups.charara.logic.Stats

/** How the levels went on this phone: the hardest ones, or the sums for each kind of game. The player may mail them to the maker. */
class StatsScreen(private val app: CharaApp) : Screen {
    private var byKind = false
    private val sc = Scroller()
    private val d = app.data
    private val hard = Stats.hardest(app.store, d).take(200)
    private val kinds = Stats.kinds(app.store, d)
    private val total = Stats.total(app.store)

    override fun back(): Boolean { app.goMap(); return true }

    private fun time(s: Int) = if (s < 60) "$s ث" else if (s < 3600) "${s / 60} د" else "${s / 3600} س ${s % 3600 / 60} د"

    fun demoTab() { byKind = true }

    private fun row(ui: Ui, y: Float, title: String, sub: String, s: LevelStat) {
        ui.card(20f, y, Ui.DW - 40f, 132f, 22f, Pal.PANEL2, Pal.hex("#46321f"), 2f)
        ui.text(title, Ui.DW - 44f, y + 32f, 28f, Pal.INK, Al.R)
        ui.text(sub, 44f, y + 32f, 21f, Pal.MUTED, Al.L, Fonts.MED)
        val cells = listOf("محاولات" to s.tries, "خسارات" to s.lost, "خروج" to s.left, "تلميحات" to s.hints, "مشتريات" to s.bought)
        val w = (Ui.DW - 80f) / 6f
        fun cell(i: Int, name: String, v: String, red: Boolean) {
            val x = Ui.DW - 40f - w * (i + 0.5f)
            ui.text(v, x, y + 74f, 28f, if (red) Pal.hex("#ff9a8a") else Pal.GOLD, Al.C)
            ui.text(name, x, y + 106f, 18f, Pal.MUTED, Al.C, Fonts.MED)
        }
        for ((i, c) in cells.withIndex()) cell(i, c.first, c.second.toString(), (i == 1 || i == 2) && c.second > 0)
        cell(5, "الوقت", time(s.secs), false)
    }

    override fun draw(ui: Ui, dt: Float) {
        ui.fillScreen(Pal.hex("#1b110a"))
        val list = 104f + 150f + 84f + 10f
        val foot = ui.h - 116f
        val n = if (byKind) kinds.size else hard.size
        sc.update(ui, dt, n * 144f + 10f, foot - list)
        for (i in 0 until n) {
            val y = list + i * 144f - sc.offset
            if (y > foot || y < list - 144f) continue
            if (byKind) row(ui, y, d.typeLabels[kinds[i].first] ?: "", "فوز " + kinds[i].second.won, kinds[i].second)
            else { val l = d.levels[hard[i]]; row(ui, y, l.name, d.countries[l.ch].name + " " + (hard[i] - d.levelsOf(l.ch).first + 1) + " · " + app.typeLabel(l.type), app.store.stat(l.id)) }
        }
        if (n == 0) ui.text(if (byKind) "العب بعض المراحل لتظهر الأرقام هنا." else "لم تتعثر في أي مرحلة بعد!", Ui.DW / 2f, (list + foot) / 2f, 28f, Pal.MUTED, Al.C, Fonts.MED)

        // what stays in place is drawn over the list
        ui.rect(-ui.ox, 104f, ui.w, list - 110f, Pal.hex("#1b110a"))
        pageHeader(ui, app, "إحصاءاتك", "") { back() }
        val done = d.levels.count { app.store.done(it.id) }
        val sums = listOf("مراحل منتهية" to done.toString(), "محاولات" to total.tries.toString(), "خسارات" to (total.lost + total.left).toString(), "تلميحات" to total.hints.toString(), "وقت اللعب" to time(total.secs))
        val w = (Ui.DW - 40f) / sums.size
        for ((i, s) in sums.withIndex()) {
            val x = Ui.DW - 20f - w * (i + 1)
            ui.card(x + 4f, 120f, w - 8f, 112f, 20f, Pal.PANEL2, Pal.GOLD2, 2f)
            ui.text(s.second, x + w / 2f, 162f, 32f * minOf(1f, (w - 24f) / maxOf(1f, ui.textW(s.second, 32f))), Pal.GOLD, Al.C)
            ui.text(s.first, x + w / 2f, 206f, 18f, Pal.MUTED, Al.C, Fonts.MED)
        }
        if (ui.button(Ui.DW / 2f + 6f, 250f, 334f, 72f, "الأصعب عليك", !byKind)) { byKind = false; sc.offset = 0f; app.sfx.tick() }
        if (ui.button(20f, 250f, 334f, 72f, "حسب اللعبة", byKind)) { byKind = true; sc.offset = 0f; app.sfx.tick() }

        ui.rect(-ui.ox, foot, ui.w, ui.h - foot, Pal.PANEL)
        ui.rect(-ui.ox, foot, ui.w, 2f, Pal.LINE)
        if (ui.button(40f, foot + 16f, Ui.DW - 80f, 84f, "أرسل الإحصاءات إلى صانع اللعبة", enabled = total.tries > 0, icon = "paste")) {
            app.sfx.tick()
            val body = Stats.letter(app.store, d, app.platform.about)
            if (!app.platform.writeMail(Report.MAIL, "قصر شرارة: إحصاءات", body)) {
                Gdx.app.clipboard.contents = Report.MAIL + "\n\n" + body
                app.toast("لا يوجد تطبيق بريد. نُسخت الإحصاءات، فأرسلها إلى " + Report.MAIL, 6f)
            }
        }
    }
}
