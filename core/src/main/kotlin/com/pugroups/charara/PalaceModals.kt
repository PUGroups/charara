package com.pugroups.charara

/** The card that offers an area (a room that is bought with stars): its name, what it is, and the price. */
class AreaModal(private val title: String, private val sub: String, private val price: Int, private val onBuy: () -> Boolean) : Modal() {
    fun demoBuy(app: CharaApp) { if (onBuy()) app.closeModal() }

    override fun draw(app: CharaApp, ui: Ui, dt: Float) {
        val bal = app.store.balance()
        val can = bal >= price
        val card = CardLayout(600f)
        card.title(ui, title, 46f)
        card.para(ui, sub + ". مساحة جديدة تضيفها إلى قصرك وتجهّزها كما تشاء.", 25f, Pal.MUTED)
        card.custom(64f) { u, x, y, w ->
            val txt = price.toString()
            val tw = u.textW(txt, 46f)
            u.text(txt, x + w / 2f + 26f, y + 32f, 46f, if (can) Pal.GOLD else Pal.MUTED, Al.C)
            u.icon("star", x + w / 2f - tw / 2f - 8f, y + 32f, 46f, if (can) Pal.GOLD else Pal.MUTED)
        }
        card.para(ui, if (can) "رصيدك " + bal + " نجمة." else "ينقصك " + (price - bal) + " نجمة. العب مراحل لتكسبها.", 24f, Pal.INK)
        card.space(2f)
        card.button(if (can) "اشترِ هذه المساحة" else "تحتاج " + price + " نجمة", true, can) { if (onBuy()) app.closeModal() }
        card.button("ليس الآن") { app.closeModal() }
        card.draw(ui)
    }
}

/** The list of palaces, one for each country: the ones whose country has been reached can be chosen. */
class PalacePickerModal : Modal() {
    /** The page being shown (the list is paged when it is too long for the screen); -1 until the first draw. */
    private var page = -1

    override fun draw(app: CharaApp, ui: Ui, dt: Float) {
        val data = app.data
        val store = app.store
        val card = CardLayout(640f)
        card.title(ui, "قصور الدول", 44f)
        card.para(ui, "لكل دولة قصرها وحديقتها وغرفها. تُفتح قصور الدول بإنهاء مراحل الدولة التي قبلها.", 23f, Pal.MUTED)
        val pages = if (data.palaces.size <= PER_PAGE + 1) 1 else (data.palaces.size + PER_PAGE - 1) / PER_PAGE
        if (page < 0) page = maxOf(0, data.palaces.indexOfFirst { it.id == store.palace }) / PER_PAGE
        page = page.coerceIn(0, pages - 1)
        val from = if (pages == 1) 0 else page * PER_PAGE
        val to = if (pages == 1) data.palaces.size else minOf(data.palaces.size, from + PER_PAGE)
        for (pi in from until to) {
            val p = data.palaces[pi]
            val ch = data.chapterOf(p)
            val reached = app.campaign.roomOpen(store, ch)
            val here = p.id == store.palace
            card.custom(104f) { u, x, y, w ->
                val h = 104f
                val a = if (reached) 1f else 0.62f
                u.card(x, y, w, h, 20f, if (here) Pal.hex("#34241a") else Pal.PANEL2, if (here) Pal.GOLD else Pal.LINE, if (here) 3f else 2f, a)
                u.text(p.name, x + w - 22f, y + 32f, 33f, if (reached) Pal.GOLD else Pal.MUTED, Al.R, Fonts.BOLD, a)
                val pr = store.palaceProgress(p)
                val line = if (reached) p.sub + " · " + pr.first + "/" + pr.second
                else "تُفتح بإنهاء مراحل " + (data.countries.getOrNull(ch - 1)?.name ?: "")
                u.text(line, x + w - 22f, y + 72f, 22f, Pal.MUTED, Al.R, Fonts.MED, a)
                if (!reached) u.icon("lock", x + 38f, y + h / 2f, 40f, Pal.MUTED, a)
                else if (here) u.icon("check", x + 38f, y + h / 2f, 38f, Pal.TEAL)
                if (u.tapped(x, y, w, h)) {
                    if (!reached) { app.toast("ما زال أمامك مراحل في " + (data.countries.getOrNull(ch - 1)?.name ?: "") + " لتفتح هذا القصر.", 3.0f); app.sfx.miss() }
                    else {
                        app.sfx.tick()
                        if (here) app.closeModal()
                        else { store.palace = p.id; store.room = 0; app.save(); app.goHub() }
                    }
                }
            }
        }
        if (pages > 1) {
            // the first button is on the right: "back" there, "next" on the left, as the eye moves in Arabic
            card.buttons2(
                "السابق", { if (page > 0) { page--; app.sfx.tick() } },
                "التالي  " + (page + 1) + "/" + pages, { if (page < pages - 1) { page++; app.sfx.tick() } }
            )
        }
        card.space(2f)
        card.button("إغلاق") { app.closeModal() }
        card.draw(ui)
    }

    private companion object { const val PER_PAGE = 6 }
}
