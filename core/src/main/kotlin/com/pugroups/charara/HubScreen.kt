package com.pugroups.charara

import com.pugroups.charara.logic.Palace
import com.pugroups.charara.logic.PalaceInfo
import com.pugroups.charara.logic.Room
import com.pugroups.charara.logic.Slot
import com.pugroups.charara.logic.Variant
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/**
 * A palace (one for each country): a garden with six rooms. The overview shows all of them (the ones not reached yet are grey and say so when
 * touched; an area that is for sale shows its price); touching an open room walks the camera in and lifts its walls, a row of buttons lists
 * its ten places, and a panel lets you choose a look and pay for it with stars. The rules (what is owned, what it costs, when a room opens)
 * live in `Store` and `Campaign`; this only shows them.
 */
class HubScreen(private val app: CharaApp, private val bump: Boolean) : Screen {
    private var palace: Palace3D? = null
    private lateinit var info: PalaceInfo
    private lateinit var pal: Palace
    /** -1 = the whole palace in view, otherwise the open room. */
    private var room = -1
    private var sel: String? = null
    private var pick: String? = null
    private var sheet = 0f
    private var bumpT = 0f
    private val swatches = HashMap<String, List<String>>()
    private val xy = FloatArray(2)

    private val store get() = app.store
    private val rooms get() = pal.rooms
    /** The chapter (country) whose levels open this palace. */
    private val ch get() = app.data.chapterOf(info)

    private fun bought(i: Int) = store.ownsArea(info.areaKey(info.rooms[i]))
    private fun roomOpen(i: Int) = app.campaign.roomOpen(store, ch, info.rooms[i], bought(i))
    private fun forSale(i: Int) = info.rooms[i].area && !bought(i)
    private fun countryName() = app.data.countries.getOrNull(ch)?.name ?: ""
    /** How many more levels of the country a story room still needs. */
    private fun remaining(i: Int) = maxOf(1, app.campaign.levelsNeeded(ch, info.rooms[i].unlock) - app.campaign.chapterDone(store, ch))
    private fun levelsNom(n: Int) = when { n == 1 -> "مرحلة واحدة"; n == 2 -> "مرحلتان"; n in 3..10 -> "$n مراحل"; else -> "$n مرحلة" }
    private fun unlockHint(i: Int) = if (info.rooms[i].area) "تُشترى بـ " + info.rooms[i].price + " نجمة" else "تُفتح بإنهاء " + remaining(i) + " من مراحل " + countryName()
    private fun lockedToast(i: Int) = "ما زالت «" + info.rooms[i].name + "» مقفلة. أمامك " + levelsNom(remaining(i)) + " من " + countryName() + " لتفتحها."
    private fun slotOf(id: String?): Slot? = if (room < 0) null else rooms[room].slots.firstOrNull { it.id == id }
    private fun ownedMap(r: Room): Map<String, String> {
        val m = HashMap<String, String>()
        for (s in r.slots) store.own[s.id]?.let { if (it.isNotEmpty()) m[s.id] = it }
        return m
    }

    private class Totals(val owned: Int, val total: Int, val open: Int)

    private fun totals(): Totals {
        var o = 0; var t = 0; var n = 0
        for ((i, r) in info.rooms.withIndex()) {
            val p = store.roomProgress(r)
            o += p.first; t += p.second
            if (roomOpen(i)) n++
        }
        return Totals(o, t, n)
    }

    // ---------- life ----------
    override fun show() {
        // the palace of the player's choice, if its country has been reached; else the first
        val want = app.data.palaceInfo(store.palace)
        info = if (want != null && app.campaign.roomOpen(store, app.data.chapterOf(want))) want else app.data.palaces.first()
        if (store.palace != info.id) { store.palace = info.id; store.room = 0 }
        app.data.keepOnly(info.id)
        pal = app.data.palace(info.id)
        val view = Palace3D()
        palace = view
        room = -1
        if (view.ok) {
            view.setup(pal)
            syncRooms()
            view.select(-1)
            view.focus(-1, null, true)
        }
        val now = app.openStoryRooms()
        val prev = lastOpen
        if (prev != null) {
            val fresh = now.firstOrNull { it !in prev }
            if (fresh != null) { app.sfx.win(); app.toast("فُتحت " + app.describeRoom(fresh) + "! ادخلها وجهّزها.", 3.6f) }
        }
        lastOpen = now
        if (bump) bumpT = 1f
        if (!welcomed && store.lv.isEmpty()) { welcomed = true; app.openModal(WelcomeModal()) }
    }

    override fun hide() {
        palace?.dispose()
        palace = null
    }

    override fun back(): Boolean {
        if (sel != null) { closeDecor(false); return true }
        if (room >= 0) { toOverview(); return true }
        return false
    }

    /** Tells the 3D scene which rooms are open (coloured) and which are still locked (grey), and what is owned. */
    private fun syncRooms() {
        val view = palace ?: return
        if (!view.ok) return
        for ((i, r) in rooms.withIndex()) view.setRoom(i, ownedMap(r), !roomOpen(i))
    }

    // ---------- moving between the overview and the rooms ----------
    private fun enterRoom(i: Int) {
        if (sel != null) closeDecor(true)
        room = i
        store.room = i
        palace?.select(i)
        palace?.focus(i, null)
    }

    private fun toOverview() {
        if (sel != null) closeDecor(true)
        room = -1
        palace?.select(-1)
        palace?.focus(-1, null)
    }

    /** A room was chosen (tab, label or a touch in the garden): open rooms are entered, the others say that levels are still ahead. */
    private fun chooseRoom(i: Int) {
        if (!roomOpen(i)) {
            if (forSale(i)) { app.sfx.tick(); askArea(i) }
            else { app.toast(lockedToast(i), 3.2f); app.sfx.miss() }
            return
        }
        if (i == room) return
        app.sfx.tick()
        enterRoom(i)
    }

    /** An area that is for sale: a card with its price. */
    private fun askArea(i: Int) {
        if (sel != null) closeDecor(true)
        val r = info.rooms[i]
        app.openModal(AreaModal(r.name, r.sub, r.price) { buyArea(i) })
    }

    private fun buyArea(i: Int): Boolean {
        val r = info.rooms[i]
        val res = store.buyArea(info.areaKey(r), r.price)
        if (!res.ok) { app.toast("ينقصك " + res.need + " نجمة. العب مرحلة لتكسبها."); app.sfx.miss(); return false }
        app.save()
        app.sfx.win()
        bumpT = 1f
        palace?.setRoom(i, ownedMap(rooms[i]), false)
        app.toast("صارت «" + r.name + "» لك! جهّزها كما تشاء.", 3.4f)
        enterRoom(i)
        return true
    }

    /** The list of palaces: the ones whose country has been reached can be chosen. */
    private fun pickPalace() { app.openModal(PalacePickerModal()) }

    /** A tap in the garden: choose a room, or open the place under the finger. */
    private fun tapAt(hit: PalaceHit?) {
        if (room < 0) { if (hit != null) chooseRoom(hit.room); return }
        if (hit == null) { if (sel != null) closeDecor(false) else { app.sfx.tick(); toOverview() }; return }
        if (hit.room != room) { if (sel != null) closeDecor(true); chooseRoom(hit.room); return }
        val id = hit.slot
        if (id != null) { app.sfx.tick(); openDecor(id) } else if (sel != null) closeDecor(false)
    }

    // ---------- the panel of one place ----------
    private fun revert(id: String) { palace?.setSlot(room, id, store.own[id]?.takeIf { it.isNotEmpty() }, false, false) }

    private fun openDecor(id: String) {
        if (room < 0 || !roomOpen(room)) return
        val old = sel
        if (old != null && old != id) revert(old)
        val sl = slotOf(id) ?: return
        sel = id
        val p = store.own[id]?.takeIf { it.isNotEmpty() } ?: sl.variants[0].id
        pick = p
        palace?.setSlot(room, id, p, true, false)
        palace?.focus(room, id)
    }

    private fun closeDecor(leaving: Boolean) {
        val old = sel
        if (old != null) { revert(old); if (!leaving) palace?.focus(room, null) }
        sel = null
        pick = null
    }

    private fun commit() {
        val id = sel ?: return
        val sl = slotOf(id) ?: return
        val look = pick ?: return
        val first = !store.owns(id)
        if (!roomOpen(room)) { app.toast(unlockHint(room)); app.sfx.miss(); return }
        val r = store.buy(sl, look)
        if (!r.ok) {
            app.toast(if (r.reason == "stars") "ينقصك " + r.need + " نجمة. العب مرحلة لتكسبها." else "تعذّر ذلك.")
            app.sfx.miss()
            return
        }
        app.save()
        palace?.setSlot(room, id, look, true, first)
        app.sfx.chime()
        bumpT = 1f
        val p = store.roomProgress(info.rooms[room])
        if (first && p.first == p.second) { app.sfx.win(); app.toast("اكتمل تجهيز «" + rooms[room].name + "»! ما أجملها.", 3.2f) }
        else if (first) app.toast("جُهِّز: " + sl.name)
    }

    private fun swatch(v: Variant): List<String> = swatches.getOrPut(v.id + "@" + System.identityHashCode(v)) {
        val out = ArrayList<String>()
        for (k in SWATCH_KEYS) {
            val c = v.fields[k]
            if (c is String && c.startsWith("#") && (c.length == 7 || c.length == 9) && c !in out && out.size < 3) out.add(c)
        }
        if (out.isEmpty()) out.add("#888888")
        while (out.size < 3) out.add(out.last())
        out
    }

    // ---------- the frame ----------
    override fun draw(ui: Ui, dt: Float) {
        val view = palace
        val over = room < 0
        val slots = if (over) emptyList() else rooms[room].slots
        val cols = when { slots.isEmpty() -> 4; slots.size <= 6 -> 3; slots.size <= 8 -> 4; else -> 5 }
        val nRows = if (slots.isEmpty()) 2 else (slots.size + cols - 1) / cols
        val slotsH = nRows * SLOT_H + (nRows - 1) * 10f
        val barY = ui.h - BAR_H
        val slotsY = barY - 12f - slotsH
        val tabsY = slotsY - 8f - TAB_H

        sheet += ((if (sel != null) 1f else 0f) - sheet) * min(1f, dt * 13f)
        if (sheet < 0.002f) sheet = 0f
        if (sheet > 0.998f) sheet = 1f
        val sheetY = ui.h - SHEET_H * sheet
        val regionB = min(tabsY - 4f, sheetY)
        if (bumpT > 0f) bumpT = maxOf(0f, bumpT - dt * 2.2f)

        // the stage: the garden, in the haze of the horizon
        ui.rect(-ui.ox, HEAD, ui.w, regionB - HEAD, Pal.hex("#e3f0f3"))
        if (view != null && view.ok) {
            val sx = -ui.ox
            val sh = regionB - HEAD
            view.draw(ui, dt, sx, HEAD, ui.w, sh, true)
            var consumed = false
            if (over) consumed = roomLabels(ui, view, sx, HEAD, ui.w, sh)
            else if (ui.iconButton("house", 14f, HEAD + 14f)) { app.sfx.tick(); toOverview(); consumed = true }
            if (view.tapped && !consumed) tapAt(view.tapHit)
        } else {
            ui.rect(-ui.ox, HEAD, ui.w, regionB - HEAD, Pal.hex("#2a1c12"))
            ui.paragraph("تعذّر عرض القصر ثلاثي الأبعاد على هذا الجهاز. ما زال بإمكانك تجهيزه من الأزرار أدناه.", Ui.DW / 2f, HEAD + (regionB - HEAD) / 2f,
                560f, 26f, Pal.MUTED, Al.C, Fonts.MED)
        }
        if (!app.toasting) titleChip(ui, HEAD + 14f)

        // the lower panel
        ui.rect(-ui.ox, regionB, ui.w, ui.h - regionB, Pal.PANEL)
        ui.rect(-ui.ox, regionB, ui.w, 2f, Pal.LINE)
        val wasEnabled = ui.enabled
        ui.enabled = wasEnabled && sheet < 0.05f
        tabs(ui, tabsY)
        if (over) progressCard(ui, slotsY, slotsH) else slotButtons(ui, slots, cols, slotsY)
        bar(ui, barY)
        ui.enabled = wasEnabled
        if (sheet > 0f) decorSheet(ui, sheetY)
        header(ui)
    }

    /** The name chips that float over the rooms in the overview. Returns true when one of them was touched. */
    private fun roomLabels(ui: Ui, view: Palace3D, rx: Float, ry: Float, rw: Float, rh: Float): Boolean {
        var touched = false
        for ((i, r) in info.rooms.withIndex()) {
            if (!view.labelPos(i, rx, ry, rw, rh, xy)) continue
            val open = roomOpen(i)
            val sale = forSale(i)
            val p = store.roomProgress(r)
            val full = open && p.first == p.second
            val sub = when { open -> p.first.toString() + "/" + p.second; sale -> r.price.toString(); else -> "مقفلة" }
            val extra = if (open) 0f else 32f
            val w = maxOf(ui.textW(r.name, 26f), ui.textW(sub, 20f, Fonts.MED) + extra) + 36f
            val h = 68f
            val x = xy[0] - w / 2f
            val y = xy[1] - h
            val border = if (full) Pal.TEAL else if (open) Pal.GOLD2 else if (sale) Pal.GOLD2 else Pal.hex("#8e969c")
            ui.card(x, y, w, h, 20f, if (open) Pal.hex("#1d120a") else if (sale) Pal.hex("#34302a") else Pal.hex("#3d4247"), border, 2f)
            ui.text(r.name, xy[0], y + 24f, 26f, if (open) Pal.GOLD else if (sale) Pal.INK else Pal.hex("#d5dadd"), Al.C)
            if (open) ui.text(sub, xy[0], y + 51f, 20f, if (full) Pal.TEAL else Pal.MUTED, Al.C, Fonts.MED)
            else {
                val tw = ui.textW(sub, 20f, Fonts.MED)
                ui.text(sub, xy[0] - 14f, y + 51f, 20f, if (sale) Pal.GOLD else Pal.hex("#c4cacf"), Al.C, Fonts.MED)
                ui.icon(if (sale) "star" else "lock", xy[0] + tw / 2f - 2f, y + 51f, 22f, if (sale) Pal.GOLD else Pal.hex("#c4cacf"))
            }
            if (ui.tapped(x, y, w, h)) { chooseRoom(i); touched = true }
        }
        return touched
    }

    /** In the overview: how much of the palace is furnished, and the way to another palace. */
    private fun progressCard(ui: Ui, y: Float, h: Float) {
        val t = totals()
        ui.card(16f, y, 688f, h, 20f, Pal.PANEL2, Pal.LINE, 2f)
        ui.text("المسّ غرفة لتجهّزها", Ui.DW / 2f, y + 28f, 29f, Pal.GOLD, Al.C)
        val bw = 560f
        val bx = (Ui.DW - bw) / 2f
        ui.rrect(bx, y + 54f, bw, 16f, 8f, Pal.hex("#14100b"))
        if (t.total > 0 && t.owned > 0) ui.rrect(bx, y + 54f, maxOf(16f, bw * t.owned / t.total), 16f, 8f, Pal.TEAL)
        ui.text("تجهيز القصر " + t.owned + " من " + t.total + " · الغرف المفتوحة " + t.open + " من " + info.rooms.size, Ui.DW / 2f, y + 92f, 22f, Pal.MUTED, Al.C, Fonts.MED)
        if (ui.button(Ui.DW / 2f - 150f, y + h - 58f, 300f, 48f, "قصور الدول الأخرى", false, true, 23f)) pickPalace()
    }

    private fun header(ui: Ui) {
        ui.rect(-ui.ox, 0f, ui.w, HEAD, Pal.PANEL)
        ui.rect(-ui.ox, HEAD - 2f, ui.w, 2f, Pal.LINE)
        val bal = store.balance().toString()
        val cw = ui.textW(bal, 32f) + 84f
        val cx = Ui.DW - 16f - cw
        val k = 1f + 0.35f * sin(bumpT * PI.toFloat())
        ui.rrect(cx, 24f, cw, 48f, 24f, Pal.hex("#3a2a1c"))
        ui.icon("star", cx + cw - 30f, 48f, 30f * k, Pal.GOLD)
        ui.text(bal, cx + cw - 56f, 48f, 32f, Pal.INK, Al.R)
        // the name of the palace; touching it opens the list of palaces
        val nw = ui.textW(info.name, 38f)
        ui.text(info.name, Ui.DW / 2f - 12f, 48f, 38f, Pal.GOLD, Al.C)
        val ax = Ui.DW / 2f - 12f - nw / 2f - 20f
        ui.quad(ax - 9f, 43f, ax + 9f, 43f, ax, 56f, ax, 56f, Pal.GOLD, Pal.GOLD, Pal.GOLD, Pal.GOLD)
        if (ui.tapped(Ui.DW / 2f - nw / 2f - 50f, 6f, nw + 80f, HEAD - 12f)) { app.sfx.tick(); pickPalace() }
        if (ui.iconButton(if (app.sfx.muted) "mute" else "sound", 14f, 16f)) app.setMuted(!app.sfx.muted)
        if (ui.iconButton("menu", 88f, 16f)) app.homeMenu()
    }

    private fun titleChip(ui: Ui, y: Float) {
        val title: String
        val sub: String
        if (room < 0) {
            val t = totals()
            title = "حديقة القصر"
            sub = t.owned.toString() + " من " + t.total + " مجهّزة"
        } else {
            val r = rooms[room]
            val p = store.roomProgress(info.rooms[room])
            title = r.name
            sub = r.sub + " · " + p.first + "/" + p.second
        }
        val w = maxOf(ui.textW(title, 32f), ui.textW(sub, 21f, Fonts.MED)) + 60f
        ui.rrect(Ui.DW / 2f - w / 2f, y, w, 76f, 24f, Pal.hex("#140c07"), 0.72f)
        ui.text(title, Ui.DW / 2f, y + 26f, 32f, Pal.GOLD, Al.C)
        ui.text(sub, Ui.DW / 2f, y + 58f, 21f, Pal.MUTED, Al.C, Fonts.MED)
    }

    private fun tabs(ui: Ui, y: Float) {
        val n = info.rooms.size
        val gap = 8f
        val tw = (680f - (n - 1) * gap) / n
        for (i in 0 until n) {
            val x = 20f + (n - 1 - i) * (tw + gap)
            val r = info.rooms[i]
            val open = roomOpen(i)
            val sale = forSale(i)
            val p = store.roomProgress(r)
            val on = i == room
            val full = open && p.first == p.second
            val a = if (open || sale) 1f else 0.6f
            val border = if (on) Pal.GOLD else if (full) Pal.TEAL else if (sale) Pal.GOLD2 else Pal.LINE
            ui.card(x, y, tw, TAB_H, 18f, if (on) Pal.hex("#34241a") else Pal.PANEL2, border, if (on) 3f else 2f, a)
            var sz = 23f
            while (sz > 15f && ui.textW(r.name, sz) > tw - 10f) sz -= 1f
            ui.text(r.name, x + tw / 2f, y + 26f, sz, if (full) Pal.TEAL else Pal.INK, Al.C, Fonts.BOLD, a)
            if (open) ui.text(p.first.toString() + "/" + p.second, x + tw / 2f, y + 54f, 20f, Pal.MUTED, Al.C, Fonts.MED, a)
            else if (sale) {
                val txt = r.price.toString()
                val w2 = ui.textW(txt, 21f)
                ui.text(txt, x + tw / 2f - 14f, y + 54f, 21f, Pal.GOLD, Al.C)
                ui.icon("star", x + tw / 2f + w2 / 2f - 4f, y + 54f, 22f, Pal.GOLD)
            } else ui.icon("lock", x + tw / 2f, y + 54f, 24f, Pal.MUTED, a)
            if (ui.tapped(x, y, tw, TAB_H)) chooseRoom(i)
        }
    }

    private fun slotButtons(ui: Ui, slots: List<Slot>, cols: Int, y0: Float) {
        val gap = 10f
        val bw = (688f - (cols - 1) * gap) / cols
        val bal = store.balance()
        for ((k, s) in slots.withIndex()) {
            val col = k % cols
            val row = k / cols
            val x = 16f + (cols - 1 - col) * (bw + gap)
            val y = y0 + row * (SLOT_H + gap)
            val own = store.owns(s.id)
            val can = !own && bal >= s.cost
            val on = sel == s.id
            val down = ui.held(x, y, bw, SLOT_H)
            val yy = y + if (down) 2f else 0f
            val border = when { on -> Pal.GOLD; own -> Pal.hex("#3f8f84"); can -> Pal.GOLD2; else -> Pal.LINE }
            ui.card(x, yy, bw, SLOT_H, 16f, if (on) Pal.hex("#34241a") else Pal.PANEL2, border, if (on) 3f else 2f)
            // the name on one line when it fits, else on two (the text gets a little smaller until it does)
            var sz = 23f
            var lines = ui.wrap(s.name, sz, bw - 16f)
            while (sz > 16f && (lines.size > 1 && sz > 19f || lines.any { ui.textW(it, sz) > bw - 12f })) { sz -= 1f; lines = ui.wrap(s.name, sz, bw - 16f) }
            val two = lines.size > 1
            if (two) { ui.text(lines[0], x + bw / 2f, yy + 22f, sz, Pal.INK, Al.C); ui.text(lines[1], x + bw / 2f, yy + 42f, sz, Pal.INK, Al.C) }
            else ui.text(lines[0], x + bw / 2f, yy + 29f, sz, Pal.INK, Al.C)
            val sy = yy + (if (two) 67f else 61f)
            if (own) {
                val tw = ui.textW("مجهّز", 20f, Fonts.MED)
                val left = x + bw / 2f - (tw + 30f) / 2f
                ui.text("مجهّز", left + tw / 2f, sy, 20f, Pal.TEAL, Al.C, Fonts.MED)
                ui.icon("check", left + tw + 19f, sy, 22f, Pal.TEAL)
            } else {
                val txt = s.cost.toString()
                val tw = ui.textW(txt, 22f)
                val left = x + bw / 2f - (tw + 30f) / 2f
                ui.text(txt, left + tw / 2f, sy, 22f, if (can) Pal.GOLD else Pal.MUTED, Al.C)
                ui.icon("star", left + tw + 19f, sy, 24f, if (can) Pal.GOLD else Pal.MUTED)
            }
            if (ui.tapped(x, y, bw, SLOT_H)) { app.sfx.tick(); openDecor(s.id) }
        }
    }

    private fun bar(ui: Ui, y: Float) {
        val cur = app.campaign.current(store)
        val pw = 436f
        val px = Ui.DW - 16f - pw
        if (ui.button(px, y + 12f, pw, 88f, "", true)) app.playCurrent()
        val ink = Pal.hex("#2b1a0f")
        if (cur < 0) {
            ui.text("أكملتَ كل المراحل", px + pw / 2f, y + 56f, 32f, ink, Al.C)
        } else {
            ui.text("العب المرحلة " + (cur + 1), px + pw / 2f, y + 44f, 32f, ink, Al.C)
            ui.text(app.typeLabel(app.data.levels[cur].type), px + pw / 2f, y + 76f, 21f, Pal.hex("#5b3d1c"), Al.C, Fonts.MED)
        }
        val mw = Ui.DW - 32f - pw - 12f
        if (ui.button(16f, y + 12f, mw, 88f, "المراحل")) app.goMap()
        ui.icon("map", 16f + 38f, y + 56f, 34f, Pal.GOLD)
    }

    // ---------- the panel ----------
    private fun decorSheet(ui: Ui, y: Float) {
        val sl = slotOf(sel) ?: return
        val own = store.own[sl.id]?.takeIf { it.isNotEmpty() }
        val bal = store.balance()
        val op = roomOpen(room)
        ui.card(8f, y, 704f, ui.h - y + 60f, 30f, Pal.PANEL, Pal.hex("#6b4a2a"), 3f)

        // title row
        val ty = y + 20f
        ui.text(sl.name, 696f, ty + 32f, 36f, Pal.GOLD, Al.R)
        if (own == null) {
            val nw = ui.textW(sl.name, 36f)
            val cost = sl.cost.toString()
            val cw = ui.textW(cost, 28f) + 70f
            val cx = 696f - nw - 22f - cw
            ui.rrect(cx, ty + 8f, cw, 48f, 24f, Pal.hex("#3a2a1c"))
            ui.icon("star", cx + cw - 28f, ty + 32f, 28f, Pal.GOLD)
            ui.text(cost, cx + cw - 52f, ty + 32f, 28f, Pal.INK, Al.R)
        }
        if (ui.iconButton("close", 24f, ty, 64f)) { app.sfx.tick(); closeDecor(false) }

        // the looks
        val ly = ty + 80f
        val n = sl.variants.size
        val gap = 10f
        val lw = (672f - (n - 1) * gap) / n
        for ((k, v) in sl.variants.withIndex()) {
            val x = 696f - (k + 1) * lw - k * gap
            val on = v.id == pick
            val cur = v.id == own
            ui.card(x, ly, lw, LOOK_H, 18f, if (on) Pal.hex("#34241a") else Pal.PANEL2, if (on) Pal.GOLD else Pal.LINE, if (on) 3f else 2f)
            val sw = swatch(v)
            val gapC = if (n >= 6) 29f else 34f
            val rc = if (n >= 6) 13.5f else 17f
            for ((j, c) in sw.withIndex()) {
                val cx = x + lw / 2f + (1 - j) * gapC
                ui.circle(cx, ly + 40f, rc, Pal.hex("#0d0805"))
                ui.circle(cx, ly + 40f, rc - 2.5f, Pal.hex(c))
            }
            val fs = if (n >= 6) 17f else if (n >= 4) 20f else 22f
            val lines = ui.wrap(v.name, fs, lw - 14f, Fonts.BOLD)
            for ((i, ln) in lines.take(3).withIndex()) ui.text(ln, x + lw / 2f, ly + 86f + i * (fs + 6f), fs, Pal.INK, Al.C)
            if (cur) ui.icon("check", x + 20f, ly + 20f, 22f, Pal.TEAL)
            if (ui.tapped(x, ly, lw, LOOK_H)) {
                pick = v.id
                palace?.setSlot(room, sl.id, v.id, true, false)
                app.sfx.tick()
            }
        }

        // the main button and the reason it may be off
        var label: String
        var star = false
        var enabled = true
        var why = ""
        if (!op) { label = "الغرفة مقفلة"; enabled = false; why = unlockHint(room) + "." }
        else if (own == null) {
            if (bal >= sl.cost) { label = "اشترِ بـ " + sl.cost; star = true }
            else { label = "تحتاج " + sl.cost; star = true; enabled = false; why = "ينقصك " + (sl.cost - bal) + " نجمة. العب مرحلة لتكسبها." }
        } else if (pick == own) { label = "مُثبَّت"; enabled = false; why = "اختر شكلًا آخر لتبدّله مجانًا." }
        else label = "ثبّت هذا الشكل مجانًا"
        val wy = ly + LOOK_H + 14f
        if (why.isNotEmpty()) ui.paragraph(why, Ui.DW / 2f, wy + 14f, 640f, 23f, Pal.MUTED, Al.C, Fonts.MED, 30f)
        val by = wy + 62f
        ui.button(24f, by, 672f, 76f, "", true, enabled)
        val ink = Pal.hex(if (enabled) "#2b1a0f" else "#33261a")
        val tw = ui.textW(label, 30f)
        if (star) {
            val left = Ui.DW / 2f - (tw + 40f) / 2f
            ui.text(label, left + tw / 2f + 40f, by + 38f, 30f, ink, Al.C)
            ui.icon("star", left + 18f, by + 38f, 34f, ink)
        } else ui.text(label, Ui.DW / 2f, by + 38f, 30f, ink, Al.C)
        if (ui.tapped(24f, by, 672f, 76f)) {
            if (enabled) commit()
            else { if (why.isNotEmpty()) app.toast(why); app.sfx.miss() }
        }
    }

    /** Scripted states for the CI screenshots. */
    fun demo(stage: Int) {
        fun buy(r: Int, k: Int, v: Int = k) {
            val s = rooms[r].slots[k]
            val id = s.variants[v % s.variants.size].id
            if (store.buy(s, id).ok) palace?.setSlot(r, s.id, id, true, true)
        }
        fun idx(r: Int, type: String) = rooms[r].slots.indexOfFirst { it.type == type }
        fun pickLook(v: Int) {
            val s = slotOf(sel) ?: return
            pick = s.variants[v % s.variants.size].id
            palace?.setSlot(room, s.id, pick, true, false)
        }
        fun dress(r: Int, floor: Int, shape: Int, ks: IntArray) {
            for (k in ks) buy(r, k, k + floor)
            buy(r, idx(r, "floor"), floor)
            buy(r, idx(r, "shape"), shape)
        }
        when (stage) {
            1 -> { store.bonus += 300; chooseRoom(0) }
            2 -> { for (k in intArrayOf(0, 1, 2, 6)) buy(0, k); buy(0, idx(0, "floor"), 2); buy(0, idx(0, "shape"), 1) }
            3 -> openDecor(rooms[0].slots[idx(0, "floor")].id)
            4 -> pickLook(3)
            5 -> { closeDecor(false); openDecor(rooms[0].slots[idx(0, "shape")].id); pickLook(2) }
            6 -> { closeDecor(false); openDecor(rooms[0].slots[idx(0, "walls")].id); pickLook(4) }
            7 -> { closeDecor(true); toOverview() }
            8 -> chooseRoom(1)
            9 -> chooseRoom(4)
            10 -> (app.modal as? AreaModal)?.demoBuy(app)
            11 -> { for (k in intArrayOf(0, 1, 2, 3, 4, 5, 6)) buy(4, k); buy(4, idx(4, "floor"), 3); buy(4, idx(4, "shape"), 0) }
            12 -> { toOverview(); for (k in 0 until app.data.levels.size - 1) store.record(app.data.levels[k].id, 3); app.openModal(PalacePickerModal()) }
            13 -> { app.closeModal(); store.palace = "algeria"; store.room = 0; app.goHub() }
            14 -> { chooseRoom(0); dress(0, 4, 2, intArrayOf(0, 1, 2, 3, 4, 5, 6)) }
            15 -> { toOverview(); dress(1, 1, 0, intArrayOf(0, 2, 5)); dress(2, 2, 3, intArrayOf(0, 1, 4)); dress(3, 3, 1, intArrayOf(1, 3, 6)) }
            16 -> { store.palace = "egypt"; store.room = 0; app.goHub() }
            17 -> { chooseRoom(2); dress(2, 0, 1, intArrayOf(0, 1, 2, 3, 4, 5, 7)) }
            18 -> { toOverview(); dress(0, 3, 0, intArrayOf(0, 1, 2)); dress(1, 5, 2, intArrayOf(0, 1, 4)); dress(3, 4, 3, intArrayOf(1, 3, 6)) }
            19 -> { store.palace = "sham"; store.room = 0; app.goHub() }
            20 -> { chooseRoom(0); dress(0, 4, 2, intArrayOf(0, 1, 2, 3, 4, 5, 6)) }
            21 -> { toOverview(); dress(1, 3, 1, intArrayOf(0, 1, 4)); dress(2, 1, 0, intArrayOf(0, 1, 2, 4)); dress(3, 5, 3, intArrayOf(1, 3, 6)) }
            22 -> { store.palace = "gaza"; store.room = 0; app.goHub() }
            23 -> { toOverview(); dress(0, 2, 1, intArrayOf(0, 1, 2, 3, 5)); dress(1, 4, 0, intArrayOf(0, 1, 4)); dress(2, 1, 2, intArrayOf(0, 2, 6)) }
            24 -> { store.palace = "palestine"; store.room = 0; app.goHub() }
            25 -> { toOverview(); dress(0, 3, 2, intArrayOf(0, 1, 2, 3, 4)); dress(1, 5, 1, intArrayOf(0, 3, 5)); dress(2, 0, 3, intArrayOf(1, 2, 6)) }
        }
    }

    companion object {
        const val HEAD = 96f
        const val BAR_H = 112f
        const val TAB_H = 76f
        const val SLOT_H = 84f
        const val LOOK_H = 150f
        const val SHEET_H = 430f
        private val SWATCH_KEYS = listOf("fa", "fb", "fc", "c1", "glass", "top", "wall", "wood", "frame", "field", "c2", "metal", "shade", "panel", "c3", "star", "band", "trim",
            "sky", "stone", "pot", "seat", "dome", "leaf", "iron", "wood2", "bloom", "stone2", "pot2", "trunk", "leaf2")
        private var welcomed = false
        /** Which story rooms were open the last time a palace was shown, to tell the player about a new one. */
        private var lastOpen: Set<String>? = null
    }
}

/** The first screen of a new game: three steps, then play or look around. */
class WelcomeModal : Modal() {
    override fun draw(app: CharaApp, ui: Ui, dt: Float) {
        val card = CardLayout(640f)
        val logo = app.logo
        if (logo != null) card.custom(150f) { u, x, y, w ->
            u.ellipse(x + w / 2f, y + 138f, 54f, 9f, Pal.BLACK, 0.35f)
            u.image(logo, x + w / 2f - 66f, y + 4f, 132f, 132f)
        }
        card.title(ui, "قصر شرارة", 54f)
        card.para(ui, "قصرٌ فارغ في حديقة، ينتظر من يجهّزه.", 26f, Pal.MUTED)
        val steps = listOf(
            "العب مراحل متنوعة: جواهر، كلمات، ألغاز، وأشياء ضائعة.",
            "كل مرحلة تمنحك حتى ثلاث نجمات وتفتح غرفة جديدة.",
            "اشترِ بالنجوم أثاثًا ثلاثي الأبعاد وجهّز غرف القصر."
        )
        val digits = listOf("١", "٢", "٣")
        for ((i, t) in steps.withIndex()) {
            val n = ui.wrap(t, 25f, 640f - 68f - 80f, Fonts.MED).size
            card.custom(maxOf(52f, n * 36f + 8f)) { u, x, y, w ->
                u.circle(x + w - 26f, y + 26f, 26f, Pal.GOLD2)
                u.text(digits[i], x + w - 26f, y + 26f, 28f, Pal.hex("#2b1a0f"), Al.C)
                u.paragraph(t, x + w - 70f, y + 22f, w - 70f, 25f, Pal.INK, Al.R, Fonts.MED, 36f)
            }
        }
        card.space(4f)
        card.button("هيا نبدأ", true) { app.closeModal(); app.playCurrent() }
        card.button("ألقِ نظرة على القصر") { app.closeModal() }
        card.draw(ui)
    }
}
