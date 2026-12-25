package com.pugroups.charara

import com.badlogic.gdx.graphics.Color

/** A card above the game that takes all taps. */
abstract class Modal {
    abstract fun draw(app: CharaApp, ui: Ui, dt: Float)
    /** The system back button. */
    open fun back(app: CharaApp) { app.closeModal() }
}

/** Lays out rows (title, text, stars, buttons) in a centred card and draws them. */
class CardLayout(private val width: Float = 600f) {
    private class Row(val h: Float, val draw: (Ui, Float, Float, Float) -> Unit)
    private val rows = ArrayList<Row>()
    private var pad = 34f
    private var gap = 14f
    /** Where the card was drawn last: its top edge (design units). */
    var top = 0f
        private set

    fun title(ui: Ui, text: String, size: Float = 48f, c: Color = Pal.GOLD) {
        rows.add(Row(size * 1.35f) { u, x, y, w -> u.text(text, x + w / 2f, y + size * 0.65f, size, c, Al.C) })
    }

    fun para(ui: Ui, text: String, size: Float = 26f, c: Color = Pal.INK, weight: Int = Fonts.MED) {
        val n = ui.wrap(text, size, width - 2 * pad, weight).size
        rows.add(Row(n * size * 1.55f) { u, x, y, w -> u.paragraph(text, x + w / 2f, y + size * 0.78f, w, size, c, Al.C, weight, size * 1.55f) })
    }

    fun space(h: Float) { rows.add(Row(h) { _, _, _, _ -> }) }

    fun custom(h: Float, draw: (Ui, Float, Float, Float) -> Unit) { rows.add(Row(h, draw)) }

    fun button(label: String, main: Boolean = false, enabled: Boolean = true, onTap: () -> Unit) {
        rows.add(Row(72f) { u, x, y, w -> if (u.button(x, y, w, 72f, label, main, enabled)) onTap() })
    }

    fun buttons2(l1: String, a1: () -> Unit, l2: String, a2: () -> Unit) {
        rows.add(Row(72f) { u, x, y, w ->
            val bw = (w - 14f) / 2f
            if (u.button(x + bw + 14f, y, bw, 72f, l1)) a1()
            if (u.button(x, y, bw, 72f, l2)) a2()
        })
    }

    fun draw(ui: Ui) {
        var total = pad * 2
        for (r in rows) total += r.h + gap
        total -= gap
        val x = (Ui.DW - width) / 2f
        val y = maxOf(60f, (ui.h - total) / 2f - 20f)
        top = y
        ui.card(x, y, width, total, 30f, Pal.PANEL, Pal.hex("#6b4a2a"), 3f)
        var cy = y + pad
        for (r in rows) {
            r.draw(ui, x + pad, cy, width - 2 * pad)
            cy += r.h + gap
        }
    }
}

/** A ribbon across the top edge of a card, with a word on it (the "well done!" of the win card). */
object Ribbon {
    fun draw(ui: Ui, text: String, cx: Float, y: Float, w: Float, top: Color, bottom: Color, tail: Color) {
        val h = 74f
        val x = cx - w / 2f
        // folded tails behind the ribbon
        ui.quad(x - 30f, y - h / 2f + 20f, x + 24f, y - h / 2f + 20f, x + 24f, y + h / 2f + 22f, x - 30f, y + h / 2f + 22f, tail, tail, tail, tail)
        ui.quad(x + w - 24f, y - h / 2f + 20f, x + w + 30f, y - h / 2f + 20f, x + w + 30f, y + h / 2f + 22f, x + w - 24f, y + h / 2f + 22f, tail, tail, tail, tail)
        ui.quad(x + 24f, y + h / 2f + 22f, x + 24f, y + h / 2f - 2f, x + 52f, y + h / 2f - 2f, x + 24f, y + h / 2f + 22f, tail, tail, tail, tail)
        ui.quad(x + w - 24f, y + h / 2f + 22f, x + w - 24f, y + h / 2f - 2f, x + w - 52f, y + h / 2f - 2f, x + w - 24f, y + h / 2f + 22f, tail, tail, tail, tail)
        ui.rrect(x, y - h / 2f + 5f, w, h, 16f, Pal.BLACK, 0.28f)
        ui.rrect(x, y - h / 2f, w, h, 16f, tail)
        ui.rrectV(x + 3f, y - h / 2f + 3f, w - 6f, h - 8f, 13f, top, bottom)
        ui.text(text, cx, y - 3f, 46f, Pal.WHITE, Al.C)
    }
}

/** "You won": stars, what was earned, and where to go next. */
class ResultModal(
    private val level: Int, private val next: Int, private val stars: Int, private val gain: Int, private val best: Int,
    private val note: String, private val extra: String, private val coins: Int = 0
) : Modal() {
    private var t = 0f
    private var sounded = 0

    override fun back(app: CharaApp) { app.goMap() }

    override fun draw(app: CharaApp, ui: Ui, dt: Float) {
        t += dt
        for (k in sounded until stars) if (t > 0.3f + k * 0.33f) { app.sfx.star(k); sounded = k + 1 }
        val card = CardLayout(600f)
        val head = if (stars >= 3) "ممتاز!" else if (stars == 2) "أحسنت!" else "نجحتَ!"
        card.space(30f)
        card.custom(40f) { u, x, y, w -> u.text("أنهيتَ المرحلة " + app.data.levels[level].let { l -> (level - app.data.levelsOf(l.ch).first + 1).toString() + " من " + app.data.levelsOf(l.ch).count() + " في " + app.data.countries[l.ch].name }, x + w / 2f, y + 22f, 32f, Pal.GOLD, Al.C) }
        if (note.isNotEmpty()) card.para(ui, note, 25f, Pal.MUTED)
        card.custom(96f) { u, x, y, w ->
            for (k in 0 until 3) {
                val s = ((t - 0.3f - k * 0.33f) / 0.3f).coerceIn(0f, 1f)
                val pop = if (s < 1f) 0.4f + 0.6f * Ease.outBack(s) else 1f
                val cx = x + w / 2f + (k - 1) * 104f
                u.icon("star", cx, y + 48f, 90f * pop, if (k < stars && s > 0f) Pal.GOLD else Pal.hex("#4a3a28"))
            }
        }
        if (gain > 0) card.custom(48f) { u, x, y, w ->
            val tw = u.textW("+$gain", 40f)
            u.text("+$gain", x + w / 2f + 22f, y + 24f, 40f, Pal.GOLD, Al.C)
            u.icon("star", x + w / 2f - tw / 2f - 14f, y + 24f, 36f, Pal.GOLD)
        } else card.para(ui, "لا نجوم جديدة. أفضل نتيجة لك: $best", 24f, Pal.MUTED)
        if (coins > 0) card.custom(44f) { u, x, y, w ->
            val s = "+$coins"
            val tw = u.textW(s, 34f)
            val tx = x + w / 2f + 20f
            u.text(s, tx, y + 22f, 34f, Pal.hex("#ffd34e"), Al.C)
            Kit.coin(UiPainter(u), tx - tw / 2f - 26f, y + 22f, 36f)
        }
        if (extra.isNotEmpty()) card.para(ui, extra, 24f, Pal.INK)
        card.space(4f)
        if (next >= 0) card.button("المرحلة التالية", true) { app.startLevel(next) }
        if (stars < 3) card.button("أعد المحاولة لنجوم أكثر") { app.startLevel(level) }
        card.button("الخارطة") { app.goMap() }
        card.draw(ui)
        val pop = Ease.outBack((t / 0.35f).coerceIn(0f, 1f))
        Ribbon.draw(ui, head, Ui.DW / 2f, card.top + 2f, 440f * (0.55f + 0.45f * pop), Pal.hex("#5db4ff"), Pal.hex("#2a78d6"), Pal.hex("#1b4f9c"))
    }
}

class FailModal(private val level: Int, private val note: String) : Modal() {
    override fun back(app: CharaApp) { app.goMap() }
    override fun draw(app: CharaApp, ui: Ui, dt: Float) {
        val hearts = app.store.heartCount(System.currentTimeMillis())
        val card = CardLayout(600f)
        card.space(30f)
        card.para(ui, note, 26f, Pal.MUTED)
        card.custom(66f) { u, x, y, w -> RewardsHud.heartsRow(u, x + w / 2f, y + 33f, hearts, 50f) }
        card.para(ui, if (hearts == 0) "نفدت قلوبك." else "خسرتَ قلبًا. بقي لك " + hearts + ".", 24f, Pal.INK)
        card.space(2f)
        if (hearts > 0) card.button("حاول مرة أخرى", true) { app.startLevel(level) }
        else card.button("اكسب قلبًا", true) { app.openModal(HeartsModal("نفدت قلوبك", level)) }
        card.button("الخارطة") { app.goMap() }
        card.draw(ui)
        Ribbon.draw(ui, "لم تنجح هذه المرة", Ui.DW / 2f, card.top + 2f, 500f, Pal.hex("#ff8a75"), Pal.hex("#d94a3a"), Pal.hex("#8f2a22"))
    }
}

/** The pause / home menu. The "start over" button asks twice, like the web version. */
class MenuModal(
    private val exitLabel: String?, private val onExit: (() -> Unit)?,
    private val newLabel: String, private val onNew: () -> Unit,
    private val confirmNew: Boolean = true,
    private val extras: List<Pair<String, () -> Unit>> = emptyList(),
    /** A warning under the first line (leaving costs a heart), and whether leaving then asks twice. */
    private val warn: String? = null,
    private val confirmExit: Boolean = false
) : Modal() {
    private var sure = false
    private var sureExit = false
    override fun draw(app: CharaApp, ui: Ui, dt: Float) {
        val card = CardLayout(600f)
        card.title(ui, "القائمة", 44f)
        card.para(ui, "يُحفظ تقدّمك تلقائيًا على هذا الجهاز.", 24f, Pal.MUTED)
        if (warn != null) card.para(ui, warn, 24f, Pal.hex("#ff9a8a"))
        card.space(6f)
        card.button("متابعة اللعب", true) { app.closeModal() }
        for (e in extras) card.button(e.first) { e.second.invoke() }
        if (exitLabel != null && onExit != null) {
            card.button(if (confirmExit && sureExit) "اضغط مرة أخرى للتأكيد" else exitLabel) { if (confirmExit && !sureExit) sureExit = true else onExit.invoke() }
        }
        card.button(if (sure) "اضغط مرة أخرى للتأكيد" else newLabel) { if (confirmNew && !sure) sure = true else onNew() }
        card.draw(ui)
    }
}

object Ease {
    fun outCubic(t: Float): Float { val u = 1f - t; return 1f - u * u * u }
    fun inOutCubic(t: Float): Float = if (t < 0.5f) 4f * t * t * t else 1f - Math.pow((-2.0 * t + 2.0), 3.0).toFloat() / 2f
    fun outBack(t: Float): Float { val c = 1.70158f; val u = t - 1f; return 1f + (c + 1f) * u * u * u + c * u * u }
    fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t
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
        card.para(ui, "رحلةٌ على الخارطة، دولةً بعد دولة.", 26f, Pal.MUTED)
        val steps = listOf(
            "العب مراحل متنوعة: جواهر، كلمات، ألغاز، وأشياء ضائعة.",
            "كل مرحلة تمنحك حتى ثلاث نجمات وتفتح المرحلة التي بعدها.",
            "تقدّم على الخارطة حتى آخر دولة."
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
        card.button("ألقِ نظرة على الخارطة") { app.closeModal() }
        card.draw(ui)
    }
}
