package com.pugroups.charara

import com.pugroups.charara.logic.Box
import com.pugroups.charara.logic.BoxCheck
import com.pugroups.charara.logic.RectsCfg
import com.pugroups.charara.logic.Shikaku
import com.pugroups.charara.logic.ShikakuGen

/**
 * Number rectangles: drag from one cell to another to lay a rectangle over them. A rectangle must hold exactly one number and
 * its area must equal that number. Tap a block to lift it again.
 */
class RectsView(private val api: GameApi, private val cfg: RectsCfg) : GameView() {
    private val st: Shikaku = ShikakuGen.make(cfg.w, cfg.h, cfg.seed, cfg.maxArea)
    private val pp = UiPainter(api.ui)
    private var t = 0f
    private var from = -1
    private var cur = -1
    private var dragging = false
    private val appearAt = HashMap<Box, Float>()
    private var hints = 0
    private var hintBox: Box? = null
    private var hintAt = -10f
    private var over = false
    private var finishAt = -1f
    private var winAt = -1f
    private var lastToast = -10f

    init {
        api.title(api.level.name)
        api.enableHint(true)
    }

    private fun stars(): Int = if (hints == 0) 3 else if (hints <= 2) 2 else 1

    private fun progressText() = "مغطّى " + st.covered() + "/" + (cfg.w * cfg.h)

    private fun tryPlace(b: Box) {
        val chk = st.check(b)
        if (chk == BoxCheck.OK) {
            if (st.boxes.contains(b)) { api.sfx.tick(); return }
            val gone = st.place(b)
            if (gone != null) {
                appearAt[b] = t
                api.sfx.snap()
                hintBox = null
                if (st.solved) { over = true; winAt = t; finishAt = t + 1.4f; api.sfx.win() }
                else if (st.boxes.size > 0) api.sfx.found()
            }
            return
        }
        api.sfx.wrong()
        if (t - lastToast > 1.2f && b.area > 1) {
            lastToast = t
            when (chk) {
                BoxCheck.NO_NUMBER -> api.toast("لا رقم داخل هذا المستطيل.", 1.8f)
                BoxCheck.TWO_NUMBERS -> api.toast("في المستطيل رقمان: يجب أن يحمل رقمًا واحدًا.", 2.2f)
                BoxCheck.WRONG_SIZE -> api.toast("المساحة " + b.area + " ولا تساوي الرقم.", 2.0f)
                else -> {}
            }
        }
    }

    override fun hint(): Boolean {
        if (over) return false
        val b = st.hint()
        if (b == null) { api.toast("كل المستطيلات في أماكنها."); return false }
        hints++
        hintBox = b
        hintAt = t
        api.sfx.chime()
        tryPlace(b)
        if (hints == 3) api.toast("بعد تلميحين تنقص نجمة.", 2.4f)
        return true
    }

    override fun onBack(): Boolean { if (dragging) { dragging = false; from = -1; return true }; return false }

    override fun demo(stage: Int) {
        if (stage == 0) { val b = st.hint(); if (b != null) { from = b.r0 * cfg.w + b.c0; cur = b.r1 * cfg.w + b.c1; dragging = true } }
        else { dragging = false; from = -1; hint() }
    }

    override fun draw(ui: Ui, dt: Float, top: Float) {
        t += dt
        if (finishAt in 0f..t) { finishAt = -1f; api.win(stars(), "غطّيتَ الرقعة كلها بمستطيلات صحيحة" + (if (hints > 0) " ($hints تلميح)." else ".")) }
        api.pill(progressText())
        val barH = 112f
        val areaTop = top + 70f
        val areaH = ui.h - areaTop - barH - 20f
        val g = RectsArt.Geo(cfg.w, cfg.h, areaTop, areaH)

        ui.text("اسحب بين خليتين ليظهر مستطيل مساحته تساوي الرقم", 360f, top + 36f, 24f, Pal.MUTED, Al.C, Fonts.MED)

        // input
        val ptr = ui.ptr
        if (!ui.enabled) { dragging = false; from = -1 }
        if (!over && ui.enabled) {
            if (ptr.pressed) {
                val k = g.cell(ptr.x, ptr.y, 0.1f)
                if (k >= 0) { from = k; cur = k; dragging = true } else dragging = false
            }
            if (dragging && ptr.down) { val k = g.cell(ptr.x, ptr.y); if (k >= 0) cur = k }
            if (dragging && ptr.released) {
                dragging = false
                val a = from; val b = cur
                from = -1
                if (a >= 0 && b >= 0) {
                    if (a == b && ptr.travel < 24f) {
                        // a tap: lift the block under the finger, or place a 1x1 block on a "1"
                        val r = a / cfg.w; val c = a % cfg.w
                        val bx = st.boxAt(r, c)
                        if (bx != null) { st.remove(bx); api.sfx.swap() }
                        else tryPlace(Box(r, c, r, c))
                    } else {
                        tryPlace(Box.between(a / cfg.w, a % cfg.w, b / cfg.w, b % cfg.w))
                    }
                }
            }
        }
        var preview: Box? = null
        var pc: BoxCheck? = null
        if (dragging && from >= 0 && cur >= 0 && !(from == cur && ptr.travel < 24f)) {
            preview = Box.between(from / cfg.w, from % cfg.w, cur / cfg.w, cur % cfg.w)
            pc = st.check(preview)
        }
        if (hintBox != null && t - hintAt > 2.5f) hintBox = null

        val win = if (winAt >= 0f) ((t - winAt) / 1.4f).coerceIn(0f, 1f) else 0f
        RectsArt.draw(pp, g, st, t, { b -> ((t - (appearAt[b] ?: -10f)) / 0.22f).coerceIn(0f, 1f) }, preview, pc, hintBox, win)

        // bottom bar
        val by = ui.h - barH
        ui.rect(-ui.ox, by - 8f, ui.w, barH + 8f, Pal.PANEL)
        ui.rect(-ui.ox, by - 8f, ui.w, 2f, Pal.LINE)
        if (ui.button(24f, by + 14f, 190f, 80f, "تراجع", false, st.canUndo && !over, icon = "undo")) { st.undo(); api.sfx.swap() }
        if (ui.button(236f, by + 14f, 230f, 80f, "مسح الكل", false, st.boxes.isNotEmpty() && !over, icon = "eraser")) {
            while (st.canUndo) st.undo()
            api.sfx.swap()
        }
        ui.text("المس مستطيلًا لحذفه", 696f, by + 54f, 22f, Pal.MUTED, Al.R, Fonts.MED)
    }
}
