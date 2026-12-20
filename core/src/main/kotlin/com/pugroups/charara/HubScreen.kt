package com.pugroups.charara

import com.pugroups.charara.logic.Room
import com.pugroups.charara.logic.Slot
import com.pugroups.charara.logic.Variant
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/**
 * The palace: a garden with four rooms. The overview shows all of them (the ones not reached yet are grey and say so when touched);
 * touching an open room walks the camera in and lifts its walls, a row of buttons lists its places, and a panel lets you choose a look
 * and pay for it with stars. The rules (what is owned, what it costs) live in `Store`; this only shows them. Kotlin twin of hub.js.
 */
class HubScreen(private val app: CharaApp, private val bump: Boolean) : Screen {
    private var palace: Palace3D? = null
    /** -1 = the whole palace in view, otherwise the open room. */
    private var room = -1
    private var sel: String? = null
    private var pick: String? = null
    private var sheet = 0f
    private var bumpT = 0f
    private val swatches = HashMap<String, List<String>>()
    private val xy = FloatArray(2)

    private val store get() = app.store
    private val rooms get() = app.data.rooms

    private fun roomOpen(i: Int) = app.campaign.roomOpen(store, i)
    private fun unlockHint(i: Int) = "تُفتح بإنهاء المرحلة " + (app.campaign.chapterStart(i) + 1)
    private fun lockedToast(i: Int) = "ما زالت «" + rooms[i].name + "» مقفلة. أمامك مراحل لتفتحها: أكمل المرحلة " + (app.campaign.chapterStart(i)) + "."
    private fun slotOf(id: String?): Slot? = if (room < 0) null else rooms[room].slots.firstOrNull { it.id == id }
    private fun ownedMap(r: Room): Map<String, String> {
        val m = HashMap<String, String>()
        for (s in r.slots) store.own[s.id]?.let { if (it.isNotEmpty()) m[s.id] = it }
        return m
    }

    private class Totals(val owned: Int, val total: Int, val open: Int)

    private fun totals(): Totals {
        var o = 0; var t = 0; var n = 0
        for ((i, r) in rooms.withIndex()) {
            val p = store.roomProgress(r)
            o += p.first; t += p.second
            if (roomOpen(i)) n++
        }
        return Totals(o, t, n)
    }

    // ---------- life ----------
    override fun show() {
        val pal = Palace3D()
        palace = pal
        room = -1
        if (pal.ok) {
            pal.setup(rooms, app.data.garden, app.data.world)
            syncRooms()
            pal.select(-1)
            pal.focus(-1, null, true)
        }
        val open = BooleanArray(rooms.size) { roomOpen(it) }
        val prev = lastOpen
        if (prev != null && prev.size == open.size) {
            var fresh = -1
            for (i in open.indices) if (open[i] && !prev[i]) fresh = i
            if (fresh >= 0) { app.sfx.win(); app.toast("فُتحت «" + rooms[fresh].name + "»! ادخلها وجهّزها.", 3.6f) }
        }
        lastOpen = open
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
        val pal = palace ?: return
        if (!pal.ok) return
        for ((i, r) in rooms.withIndex()) pal.setRoom(i, ownedMap(r), !roomOpen(i))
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
        if (!roomOpen(i)) { app.toast(lockedToast(i), 3.2f); app.sfx.miss(); return }
        if (i == room) return
        app.sfx.tick()
        enterRoom(i)
    }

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
        val p = store.roomProgress(rooms[room])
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
        val pal = palace
        val over = room < 0
        val slots = if (over) emptyList() else rooms[room].slots
        val cols = if (slots.isNotEmpty() && slots.size <= 6) 3 else 4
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
        if (pal != null && pal.ok) {
            val sx = -ui.ox
            val sh = regionB - HEAD
            pal.draw(ui, dt, sx, HEAD, ui.w, sh, true)
            var consumed = false
            if (over) consumed = roomLabels(ui, pal, sx, HEAD, ui.w, sh)
            else if (ui.iconButton("house", 14f, HEAD + 14f)) { app.sfx.tick(); toOverview(); consumed = true }
            if (pal.tapped && !consumed) tapAt(pal.tapHit)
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
    private fun roomLabels(ui: Ui, pal: Palace3D, rx: Float, ry: Float, rw: Float, rh: Float): Boolean {
        var touched = false
        for ((i, r) in rooms.withIndex()) {
            if (!pal.labelPos(i, rx, ry, rw, rh, xy)) continue
            val open = roomOpen(i)
            val p = store.roomProgress(r)
            val full = open && p.first == p.second
            val sub = if (open) p.first.toString() + "/" + p.second else "مقفلة"
            val w = maxOf(ui.textW(r.name, 28f), ui.textW(sub, 21f, Fonts.MED) + (if (open) 0f else 30f)) + 44f
            val h = 74f
            val x = xy[0] - w / 2f
            val y = xy[1] - h
            val border = if (full) Pal.TEAL else if (open) Pal.GOLD2 else Pal.hex("#8e969c")
            ui.card(x, y, w, h, 22f, if (open) Pal.hex("#1d120a") else Pal.hex("#3d4247"), border, 2f)
            ui.text(r.name, xy[0], y + 27f, 28f, if (open) Pal.GOLD else Pal.hex("#d5dadd"), Al.C)
            if (open) ui.text(sub, xy[0], y + 56f, 21f, if (full) Pal.TEAL else Pal.MUTED, Al.C, Fonts.MED)
            else {
                val tw = ui.textW(sub, 21f, Fonts.MED)
                ui.text(sub, xy[0] + 15f, y + 56f, 21f, Pal.hex("#c4cacf"), Al.C, Fonts.MED)
                ui.icon("lock", xy[0] - tw / 2f - 6f, y + 56f, 22f, Pal.hex("#c4cacf"))
            }
            if (ui.tapped(x, y, w, h)) { chooseRoom(i); touched = true }
        }
        return touched
    }

    /** In the overview: how much of the palace is furnished. */
    private fun progressCard(ui: Ui, y: Float, h: Float) {
        val t = totals()
        ui.card(16f, y, 688f, h, 20f, Pal.PANEL2, Pal.LINE, 2f)
        ui.text("المسّ غرفة لتجهّزها", Ui.DW / 2f, y + 36f, 30f, Pal.GOLD, Al.C)
        val bw = 560f
        val bx = (Ui.DW - bw) / 2f
        ui.rrect(bx, y + 70f, bw, 18f, 9f, Pal.hex("#14100b"))
        if (t.total > 0 && t.owned > 0) ui.rrect(bx, y + 70f, maxOf(18f, bw * t.owned / t.total), 18f, 9f, Pal.TEAL)
        ui.text("تجهيز القصر " + t.owned + " من " + t.total + " · الغرف المفتوحة " + t.open + " من " + rooms.size, Ui.DW / 2f, y + 122f, 23f, Pal.MUTED, Al.C, Fonts.MED)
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
        ui.text("قصر شرارة", Ui.DW / 2f, 48f, 40f, Pal.GOLD, Al.C)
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
            val p = store.roomProgress(r)
            title = r.name
            sub = r.sub + " · " + p.first + "/" + p.second
        }
        val w = maxOf(ui.textW(title, 32f), ui.textW(sub, 21f, Fonts.MED)) + 60f
        ui.rrect(Ui.DW / 2f - w / 2f, y, w, 76f, 24f, Pal.hex("#140c07"), 0.72f)
        ui.text(title, Ui.DW / 2f, y + 26f, 32f, Pal.GOLD, Al.C)
        ui.text(sub, Ui.DW / 2f, y + 58f, 21f, Pal.MUTED, Al.C, Fonts.MED)
    }

    private fun tabs(ui: Ui, y: Float) {
        val n = rooms.size
        val gap = 8f
        val tw = (680f - (n - 1) * gap) / n
        for (i in 0 until n) {
            val x = 20f + (n - 1 - i) * (tw + gap)
            val open = roomOpen(i)
            val p = store.roomProgress(rooms[i])
            val on = i == room
            val full = open && p.first == p.second
            val a = if (open) 1f else 0.6f
            val border = if (on) Pal.GOLD else if (full) Pal.TEAL else Pal.LINE
            ui.card(x, y, tw, TAB_H, 18f, if (on) Pal.hex("#34241a") else Pal.PANEL2, border, if (on) 3f else 2f, a)
            ui.text(rooms[i].name, x + tw / 2f, y + 26f, 24f, if (full) Pal.TEAL else Pal.INK, Al.C, Fonts.BOLD, a)
            if (open) ui.text(p.first.toString() + "/" + p.second, x + tw / 2f, y + 54f, 20f, Pal.MUTED, Al.C, Fonts.MED, a)
            else ui.icon("lock", x + tw / 2f, y + 54f, 24f, Pal.MUTED, a)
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
            var sz = 24f
            while (sz > 16f && ui.textW(s.name, sz) > bw - 18f) sz -= 1f
            ui.text(s.name, x + bw / 2f, yy + 29f, sz, Pal.INK, Al.C)
            if (own) {
                val tw = ui.textW("مجهّز", 20f, Fonts.MED)
                val left = x + bw / 2f - (tw + 30f) / 2f
                ui.text("مجهّز", left + tw / 2f, yy + 61f, 20f, Pal.TEAL, Al.C, Fonts.MED)
                ui.icon("check", left + tw + 19f, yy + 61f, 22f, Pal.TEAL)
            } else {
                val txt = s.cost.toString()
                val tw = ui.textW(txt, 22f)
                val left = x + bw / 2f - (tw + 30f) / 2f
                ui.text(txt, left + tw / 2f, yy + 61f, 22f, if (can) Pal.GOLD else Pal.MUTED, Al.C)
                ui.icon("star", left + tw + 19f, yy + 61f, 24f, if (can) Pal.GOLD else Pal.MUTED)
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
            for ((j, c) in sw.withIndex()) {
                val cx = x + lw / 2f + (1 - j) * 34f
                ui.circle(cx, ly + 40f, 17f, Pal.hex("#0d0805"))
                ui.circle(cx, ly + 40f, 14.5f, Pal.hex(c))
            }
            val fs = if (n >= 4) 20f else 22f
            val lines = ui.wrap(v.name, fs, lw - 14f, Fonts.BOLD)
            for ((i, ln) in lines.take(3).withIndex()) ui.text(ln, x + lw / 2f, ly + 86f + i * (fs + 6f), fs, Pal.INK, Al.C)
            if (cur) ui.icon("check", x + 24f, ly + 24f, 24f, Pal.TEAL)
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
        fun buy(r: Int, k: Int) {
            val s = rooms[r].slots[k]
            val v = s.variants[k % s.variants.size].id
            if (store.buy(s, v).ok) palace?.setSlot(r, s.id, v, true, true)
        }
        when (stage) {
            1 -> chooseRoom(0)
            2 -> for (k in intArrayOf(0, 1, 2, 5)) buy(0, k)
            3 -> openDecor(rooms[0].slots[0].id)
            4 -> { val s = slotOf(sel); if (s != null) { pick = s.variants[1].id; palace?.setSlot(room, s.id, pick, true, false) } }
            5 -> { closeDecor(false); openDecor(rooms[0].slots.first { it.type == "walls" }.id) }
            6 -> { closeDecor(true); chooseRoom(1); for (k in intArrayOf(0, 1, 3, 4)) buy(1, k) }
            7 -> toOverview()
            8 -> chooseRoom(rooms.size - 1)
            9 -> {
                for (k in 0 until app.data.levels.size - 1) store.record(app.data.levels[k].id, 3)
                syncRooms()
                chooseRoom(2)
                for (k in intArrayOf(0, 1, 3, 4, 7)) buy(2, k)
            }
            10 -> { closeDecor(true); chooseRoom(3); for (k in intArrayOf(0, 1, 4, 6)) buy(3, k) }
            11 -> openDecor(rooms[3].slots.first { it.type == "window" }.id)
            12 -> toOverview()
        }
    }

    companion object {
        const val HEAD = 96f
        const val BAR_H = 112f
        const val TAB_H = 76f
        const val SLOT_H = 84f
        const val LOOK_H = 150f
        const val SHEET_H = 430f
        private val SWATCH_KEYS = listOf("c1", "glass", "top", "wall", "wood", "frame", "field", "c2", "metal", "shade", "panel", "c3", "star", "band", "trim",
            "sky", "stone", "pot", "seat", "dome", "leaf", "iron", "wood2", "bloom", "stone2", "pot2", "trunk", "leaf2")
        private var welcomed = false
        /** Which rooms were open the last time the palace was shown, to tell the player about a new one. */
        private var lastOpen: BooleanArray? = null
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
