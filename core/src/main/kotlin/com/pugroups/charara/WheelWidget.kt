package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.pugroups.charara.logic.Rng
import com.pugroups.charara.logic.Wheel
import kotlin.math.PI
import kotlin.math.sin

/**
 * The letter wheel as a reusable piece (word levels, riddle levels, the attic lock): a preview of the letters being formed,
 * a disc of letter tiles you swipe across or tap one by one, and the buttons confirm / shuffle / delete.
 * onSubmit returns how the word was judged ("good", "bad", "again", "bonus") or null to just clear.
 */
class WheelWidget(
    letters: List<String>, seed: Int, private val sfx: Sfx,
    private val placeholder: String, private val onSubmit: (String) -> String?
) {
    val wheel = Wheel(letters)
    private val rng = Rng(seed)
    var locked = false
    private var active = false
    private var t = 0f
    var flashKind: String? = null
        private set
    var flashText: String? = null
        private set
    private var flashUntil = 0f
    private var flashFrom = 0f
    /** Tiles whose letter is not known yet (the attic lock): drawn dimmed with a question mark and not selectable. */
    var dim: BooleanArray? = null
    var showButtons = true
    /** The row of chosen letters above the disc (riddles show them in their own slots instead). */
    var showPreview = true
    /** Called whenever the chosen word changes. */
    var onChange: ((String) -> Unit)? = null
    private var lastWord = ""

    fun height(size: Float) = (if (showPreview) PREVIEW_H + 12f else 0f) + size + 16f + (if (showButtons) BTN_H else 0f)

    fun submitNow() = submit()

    fun flash(kind: String, text: String? = null, sec: Float = 0f) {
        locked = true
        flashKind = kind; flashText = text; flashFrom = t
        flashUntil = t + if (sec > 0f) sec else if (kind == "good" || kind == "bonus") 0.75f else 0.65f
    }

    fun clear() { wheel.clear() }

    private fun submit() {
        if (locked) return
        val w = wheel.word()
        if (w.isEmpty()) return
        val kind = onSubmit(w)
        if (kind != null) flash(kind) else clear()
    }

    /** Draws the widget with its top at y, centred in the 720 column; returns nothing, height() says how tall it is. */
    fun draw(ui: Ui, y: Float, size: Float, dt: Float) {
        t += dt
        if (flashKind != null && t >= flashUntil) { flashKind = null; flashText = null; locked = false; wheel.clear() }
        val cx = Ui.DW / 2f

        val fk = flashKind
        val preview = showPreview
        // ---- preview ----
        val shake = if (fk == "bad") sin((t - flashFrom) * 50f) * 8f * (1f - ((t - flashFrom) / 0.4f).coerceIn(0f, 1f)) else 0f
        val py = y + PREVIEW_H / 2f
        val ft = flashText
        if (!preview) {
            // nothing: the caller shows the letters
        } else if (ft != null) {
            ui.text(ft, cx + shake, py, 30f, when (fk) { "bad" -> Pal.RED; "good", "bonus" -> Pal.GOLD; else -> Pal.MUTED }, Al.C)
        } else if (wheel.sel.isEmpty()) {
            if (placeholder.isNotEmpty()) ui.text(placeholder, cx, py, 24f, Pal.hex("#8f7f63"), Al.C, Fonts.MED)
        } else {
            val n = wheel.sel.size
            val cw = 58f
            val gap = 8f
            val total = n * cw + (n - 1) * gap
            val (lo, hi) = chipColors(fk)
            for ((k, li) in wheel.sel.withIndex()) {
                val x = cx + shake + total / 2f - (k + 1) * cw - k * gap   // the first letter is on the right
                ui.rrectV(x, py - 33f, cw, 66f, 14f, hi, lo)
                ui.text(wheel.letters[li], x + cw / 2f, py + 1f, 40f, if (fk == "bad") Pal.WHITE else if (fk == "good") Pal.hex("#0c2a26") else Pal.hex("#2b1a0f"), Al.C)
            }
        }

        // ---- the disc ----
        val wx = cx - size / 2f
        val wy = y + (if (preview) PREVIEW_H + 12f else 0f)
        ui.circle(cx, wy + size / 2f, size / 2f, Pal.hex("#55402a"))
        ui.circle(cx, wy + size / 2f, size / 2f - 3f, Pal.hex("#241810"))
        ui.glow(cx, wy + size / 2f, size / 2f - 3f, Pal.hex("#5a4028"), 0.8f)
        val centers = wheel.centers(size.toDouble())
        val ts = wheel.tileSize(size.toDouble()).toFloat()
        input(ui, wx, wy, size, centers)
        val wordNow = wheel.word()
        if (wordNow != lastWord) { lastWord = wordNow; onChange?.invoke(wordNow) }
        // the line through the selected tiles
        if (wheel.sel.size > 1) {
            for (k in 0 until wheel.sel.size - 1) {
                val a = centers[wheel.sel[k]]; val b = centers[wheel.sel[k + 1]]
                ui.line(wx + a.x.toFloat(), wy + a.y.toFloat(), wx + b.x.toFloat(), wy + b.y.toFloat(), size * 0.045f, Pal.TEAL, 0.55f)
            }
        }
        for (li in wheel.letters.indices) {
            val c = centers[li]
            val sel = wheel.sel.contains(li)
            val d = dim?.get(li) == true
            val wrong = sel && fk == "bad"
            var sc = if (sel) 1.12f else 1f
            if (sel && fk != null && fk != "bad") sc += 0.12f * sin(PI.toFloat() * ((t - flashFrom) / 0.6f).coerceIn(0f, 1f))
            val x = wx + c.x.toFloat()
            val yy = wy + c.y.toFloat()
            val r = ts / 2f * sc
            val (dark, mid, lite) = when {
                d -> Triple(Pal.hex("#2a1e14"), Pal.hex("#33261a"), Pal.hex("#33261a"))
                wrong -> Triple(Pal.hex("#7a2417"), Pal.hex("#e0644d"), Pal.hex("#ffd2c8"))
                sel -> Triple(Pal.hex("#1d6b62"), Pal.hex("#43bdae"), Pal.WHITE)
                else -> Triple(Pal.hex("#6b4511"), Pal.hex("#d5a23d"), Pal.hex("#fff0b8"))
            }
            ui.circle(x + 1f, yy + 4f, r, Pal.BLACK, 0.45f)
            ui.circle(x, yy, r, dark)
            ui.circle(x, yy, r * 0.93f, mid)
            if (!d) ui.glow(x - r * 0.28f, yy - r * 0.34f, r * 0.62f, lite, 0.9f)
            ui.text(if (d) "؟" else wheel.letters[li], x, yy + 1f, if (d) ts * 0.42f else ts * 0.52f, if (d) Pal.hex("#7f6c52") else if (sel || wrong) Pal.WHITE else Pal.hex("#2b1a0f"), Al.C)
        }

        // ---- buttons ----
        if (showButtons) {
            val by = wy + size + 16f
            val bw = 200f
            val gap = 12f
            val x0 = cx - (3 * bw + 2 * gap) / 2f
            if (btn(ui, x0 + 2 * (bw + gap), by, bw, "تأكيد", "check", true)) submit()
            if (btn(ui, x0 + (bw + gap), by, bw, "خلط", "shuffle", false)) { if (!locked) { wheel.shuffle(rng); sfx.tick() } }
            if (btn(ui, x0, by, bw, "حذف", "redo", false)) { if (!locked) { wheel.backspace(); sfx.tick() } }
        }
    }

    private fun btn(ui: Ui, x: Float, y: Float, w: Float, label: String, icon: String, main: Boolean): Boolean {
        val hit = ui.button(x, y, w, BTN_H - 8f, "", main)
        val ink = if (main) Pal.hex("#2b1a0f") else Pal.INK
        val dy = if (ui.held(x, y, w, BTN_H - 8f)) 2f else 0f
        val tw = ui.textW(label, 26f)
        val total = 34f + 10f + tw
        val sx = x + w / 2f + total / 2f
        ui.icon(icon, sx - 17f, y + (BTN_H - 8f) / 2f + dy, 34f, ink)
        ui.text(label, sx - 44f, y + (BTN_H - 8f) / 2f + dy, 26f, ink, Al.R)
        return hit
    }

    private fun chipColors(kind: String?): Pair<Color, Color> = when (kind) {
        "good" -> Pair(Pal.hex("#37a595"), Pal.hex("#8fe6d6"))
        "bonus" -> Pair(Pal.hex("#e2a93a"), Pal.hex("#ffe9a8"))
        "bad" -> Pair(Pal.hex("#b3402c"), Pal.hex("#f4998a"))
        "again" -> Pair(Pal.hex("#8f8266"), Pal.hex("#d9ccae"))
        else -> Pair(Pal.hex("#cf9b33"), Pal.hex("#f6d98a"))
    }

    private fun input(ui: Ui, wx: Float, wy: Float, size: Float, centers: List<com.pugroups.charara.logic.Pt>) {
        val p = ui.ptr
        if (!ui.enabled) return
        fun hit(px: Float, py: Float): Int? {
            val id = wheel.tileAt(centers, size.toDouble(), (px - wx).toDouble(), (py - wy).toDouble())
            return if (id != null && dim?.get(id) == true) null else id
        }
        if (p.pressed && !locked && ui.inside(p.x, p.y, wx - 20f, wy - 20f, size + 40f, size + 40f)) {
            active = true
            val n = wheel.sel.size
            val started = wheel.down(hit(p.x, p.y))
            if (started || wheel.sel.size != n) sfx.letter()
        } else if (active && p.down && !locked) {
            if (wheel.move(hit(p.x, p.y))) sfx.letter()
        }
        if (active && p.released) {
            active = false
            if (!locked && wheel.up()) submit()
        }
        if (locked) active = false
    }

    companion object {
        const val PREVIEW_H = 78f
        const val BTN_H = 88f
    }
}
