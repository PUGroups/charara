package com.pugroups.charara

import com.pugroups.charara.logic.Heritage
import kotlin.math.min
import kotlin.math.sin

/**
 * The album: a page for each country with a card for each of its places. A building stands grey until it is restored; a mosque or a work of
 * nature is always whole, and its card counts the stories that were read. A full page pays once.
 */
class AlbumScreen(private val app: CharaApp, private var at: Int) : Screen {
    private var t = 0f
    private var slide = 1f
    private var dir = 1f

    override fun back(): Boolean { app.goMap(); return true }

    private fun turn(by: Int) {
        val n = app.data.countries.size
        at = (at + by + n) % n
        dir = if (by > 0) 1f else -1f; slide = 0f
        app.sfx.tick()
    }

    override fun draw(ui: Ui, dt: Float) {
        t += dt
        slide = min(1f, slide + dt / 0.25f)
        val store = app.store
        val country = app.data.countries[at]
        val sites = Heritage.of(country.theme)
        ui.fillScreen(Pal.hex("#1b110a"))
        val top = pageHeader(ui, app, "ألبوم المعالم", Heritage.sites.count { Heritage.complete(store, it) }.toString() + "/" + Heritage.sites.size) { back() }

        // the country, and the way to the others (the next one is on the left, as a book in Arabic is turned)
        val cy = top + 62f
        ui.text(country.name, Ui.DW / 2f, cy - 8f, 44f, Pal.GOLD, Al.C)
        val whole = sites.count { Heritage.complete(store, it) }
        ui.text("$whole من ${sites.size}", Ui.DW / 2f, cy + 32f, 24f, Pal.MUTED, Al.C, Fonts.MED)
        if (ui.button(24f, cy - 38f, 150f, 74f, "التالي")) turn(1)
        if (ui.button(Ui.DW - 174f, cy - 38f, 150f, 74f, "السابق")) turn(-1)

        val ry = ui.h - 116f
        val gridTop = cy + 66f
        val rows = (sites.size + 1) / 2
        val ch = min(330f, (ry - gridTop - 14f) / maxOf(2, rows) - 14f)
        val cw = 328f
        val ox = (1f - Ease.outCubic(slide)) * -dir * 260f
        for ((i, s) in sites.withIndex()) {
            val alone = i == sites.size - 1 && sites.size % 2 == 1
            val x = (if (alone) (Ui.DW - cw) / 2f else if (i % 2 == 0) Ui.DW / 2f + 8f else Ui.DW / 2f - 8f - cw) + ox
            val y = gridTop + i / 2 * (ch + 14f)
            val level = Heritage.level(store, s)
            val done = level >= s.steps
            val bright = done || s.mosque
            val dy = if (ui.held(x, y, cw, ch)) 3f else 0f
            ui.rrect(x, y + 6f, cw, ch, 24f, Pal.BLACK, 0.4f)
            ui.card(x, y + dy, cw, ch, 24f, Pal.hex(if (bright) "#fff3da" else "#cdbfa6"), if (done) Pal.GOLD else Pal.hex("#8a7450"), 4f)
            // the picture: sky, ground and the place itself, as large as fits
            val ph = ch - 84f
            ui.gradV(x + 12f, y + dy + 14f, cw - 24f, ph * 0.8f, Pal.hex(if (bright) "#8fd0ee" else "#aab4b6"), Pal.hex(if (bright) "#e8f6fb" else "#d6d6cc"))
            ui.rect(x + 12f, y + dy + 14f + ph * 0.8f, cw - 24f, ph * 0.2f, Pal.hex(if (bright) "#e4cc92" else "#c0b496"))
            val b = LandmarkBounds.of(s.id)
            val k = min((cw - 48f) / (b[1] - b[0]), (ph - 26f) / (b[3] - b[2]))
            val bx = x + cw / 2f - (b[0] + b[1]) / 2f * k
            val by = y + dy + 14f + ph - 10f - b[3] * k
            var p: Painter = UiPainter(ui)
            if (!s.mosque && !done) p = FadedPainter(p, 0.95f - 0.3f * level)
            Landmarks.all[s.id]?.invoke(Scaled(p, bx, by, k), bx, by)
            val name = s.name
            val ns = 27f * min(1f, (cw - 36f) / ui.textW(name, 27f))
            ui.text(name, x + cw / 2f, y + dy + ch - 48f, ns, Pal.hex("#3a2412"), Al.C)
            val state = when {
                done -> if (s.mosque) "كل القصص" else "مرمَّم"
                s.mosque -> "القصص $level من ${s.steps}"
                else -> "الترميم $level من ${s.steps}"
            }
            ui.text(state, x + cw / 2f, y + dy + ch - 20f, 20f, Pal.hex(if (done) "#2f7d3c" else "#6b5436"), Al.C, Fonts.MED)
            if (done) { ui.circle(x + 36f, y + dy + 38f, 23f, Pal.hex("#8a5a0d")); ui.circle(x + 36f, y + dy + 38f, 20f, Pal.GOLD); ui.icon("star", x + 36f, y + dy + 37f, 26f, Pal.WHITE) }
            if (slide >= 1f && ui.tapped(x, y, cw, ch)) { app.sfx.tick(); app.openModal(HeritageModal(s.id)) }
        }

        // what the page pays
        val full = Heritage.complete(store, country.theme)
        val paid = country.theme in store.album
        val label = if (paid) "اكتملت صفحة «${country.name}»" else if (full) "خذ مكافأة الصفحة" else "أكمل الصفحة: " + coinsAr(Heritage.ALBUM_COINS) + " ونجمتان"
        val grow = if (full && !paid) 3f * sin(t * 5f) else 0f
        if (ui.button(40f - grow, ry - grow, Ui.DW - 80f + 2f * grow, 84f + 2f * grow, label, full && !paid, full && !paid, icon = if (paid) "check" else "gift") && store.claimAlbum(country.theme)) {
            app.save(); app.sfx.wheelWin()
            app.toast("أكملت صفحة «${country.name}»! ربحت " + coinsAr(Heritage.ALBUM_COINS) + " ونجمتين.", 3.4f)
        }
    }
}

/** The bar of a page that was opened from the map: back, its name, and a count. Returns where it ends. */
internal fun pageHeader(ui: Ui, app: CharaApp, title: String, count: String, back: () -> Unit): Float {
    val h = 104f
    ui.rect(-ui.ox, 0f, ui.w, h, Pal.PANEL)
    ui.rect(-ui.ox, h - 2f, ui.w, 2f, Pal.LINE)
    if (ui.iconButton("back", Ui.DW - 14f - 64f, 20f)) { app.sfx.tick(); back() }
    ui.text(title, Ui.DW - 96f, h / 2f, 38f, Pal.GOLD, Al.R)
    if (count.isNotEmpty()) ui.text(count, 26f, h / 2f, 30f, Pal.INK, Al.L)
    return h
}
