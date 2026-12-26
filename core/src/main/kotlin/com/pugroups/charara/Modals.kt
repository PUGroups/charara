package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.pugroups.charara.logic.Notch

/** A card above the game that takes all taps. */
abstract class Modal {
    abstract fun draw(app: CharaApp, ui: Ui, dt: Float)
    /** The system back button. */
    open fun back(app: CharaApp) { app.closeModal() }
}

/** One entry of the main menu. */
class MenuItem(val label: String, val icon: String, val color: String, val onTap: () -> Unit) {
    /** `tall`: the sign stands over the label, else beside it. True when tapped. */
    fun draw(ui: Ui, x: Float, y: Float, w: Float, h: Float, tall: Boolean): Boolean {
        val dy = if (ui.held(x, y, w, h)) 5f else 0f
        val c = Pal.hex(color)
        ui.rrect(x, y + 6f, w, h - 6f, 22f, Pal.hex("#2a1a0e"))
        ui.rrectV(x, y + dy, w, h - 6f, 22f, Pal.hex("#5e4129"), Pal.hex("#46301d"))
        ui.rrect(x + 16f, y + dy + 3f, w - 32f, 3f, 1.5f, Pal.WHITE, 0.2f)
        val r = if (tall) 32f else 28f
        val s = 25f * minOf(1f, (w - 24f - (if (tall) 0f else 2f * r + 14f)) / ui.textW(label, 25f))
        val tw = ui.textW(label, s)
        val ix = if (tall) x + w / 2f else x + (w + tw + 2f * r + 14f) / 2f - r
        val iy = y + dy + (if (tall) 43f else (h - 6f) / 2f)
        ui.circle(ix, iy + 3f, r, mix(c, Pal.BLACK, 0.45f))
        ui.circle(ix, iy, r, c)
        ui.circle(ix, iy - r * 0.12f, r * 0.84f, mix(c, Pal.WHITE, 0.14f))
        BtnIcons.draw(ui, icon, ix, iy, r * 1.16f, Pal.WHITE, mix(c, Pal.WHITE, 0.14f))
        if (tall) ui.text(label, ix, y + dy + h - 30f, s, Pal.hex("#fff0d2"), Al.C) else ui.text(label, ix - r - 14f, iy, s, Pal.hex("#fff0d2"), Al.R)
        return ui.tapped(x, y, w, h)
    }
}

/**
 * Offers more places for coins: either because the player tapped a closed place, or because the places have run out (then the level
 * goes on when they are bought and is lost when they are not).
 */
class OfferModal(private val title: String, private val text: String, private val buyLabel: String, private val icon: String, private val price: Int,
                 private val noLabel: String, private val onBuy: () -> Unit, private val onNo: () -> Unit) : Modal() {
    private var t = 0f
    /** Screenshot runs only: the green button. */
    fun demoBuy(app: CharaApp) { app.closeModal(); onBuy() }
    override fun back(app: CharaApp) { app.closeModal(); onNo() }
    override fun draw(app: CharaApp, ui: Ui, dt: Float) {
        t += dt
        val card = CardLayout(600f)
        card.space(4f)
        card.custom(112f) { u, x, y, w ->
            val cx = x + w / 2f; val k = 1f + 0.04f * kotlin.math.sin(t * 4f)
            u.glow(cx, y + 54f, 96f, Pal.GOLD, 0.35f)
            u.circle(cx, y + 57f, 50f * k, Pal.hex("#1d5c3c")); u.circle(cx, y + 53f, 50f * k, Pal.hex("#3fae70"))
            BtnIcons.draw(u, icon, cx, y + 53f, 60f * k, Pal.WHITE, Pal.hex("#3fae70"))
        }
        card.title(ui, title, 42f)
        card.para(ui, text, 26f, Pal.INK)
        card.custom(40f) { u, x, y, w ->
            val s = "معك " + coinsAr(app.store.coins)
            val tw = u.textW(s, 24f, Fonts.MED)
            u.text(s, x + w / 2f - 16f, y + 20f, 24f, Pal.MUTED, Al.C, Fonts.MED)
            Kit.coin(UiPainter(u), x + w / 2f - 16f + tw / 2f + 22f, y + 20f, 28f)
        }
        card.button(buyLabel, icon = icon, price = price, enabled = app.store.coins >= price && t > 0.3f) { app.closeModal(); onBuy() }
        card.button(noLabel, icon = "close", enabled = t > 0.3f) { app.closeModal(); onNo() }
        card.draw(ui)
    }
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

    fun button(label: String, main: Boolean = false, enabled: Boolean = true, icon: String = "", price: Int = 0, grave: Boolean = false, onTap: () -> Unit) {
        rows.add(Row(78f) { u, x, y, w -> if (u.button(x, y, w, 78f, label, main, enabled, 28f, icon, price, grave)) onTap() })
    }

    /** Square buttons two by two, each with its sign on a coloured disc; an odd last one gets the whole width. */
    fun tiles(items: List<MenuItem>) {
        for (pair in items.chunked(2)) rows.add(Row(if (pair.size == 2) 128f else 84f) { u, x, y, w ->
            if (pair.size == 1) { if (pair[0].draw(u, x, y, w, 84f, false)) pair[0].onTap() }
            else for ((i, it) in pair.withIndex()) {
                val bw = (w - 14f) / 2f
                if (it.draw(u, x + (1 - i) * (bw + 14f), y, bw, 128f, true)) it.onTap()
            }
        })
    }

    fun buttons2(l1: String, a1: () -> Unit, l2: String, a2: () -> Unit, i1: String = "", i2: String = "") {
        rows.add(Row(72f) { u, x, y, w ->
            val bw = (w - 14f) / 2f
            if (u.button(x + bw + 14f, y, bw, 72f, l1, icon = i1)) a1()
            if (u.button(x, y, bw, 72f, l2, icon = i2)) a2()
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
        if (next >= 0) card.button("المرحلة التالية", true, icon = "play") { app.startLevel(next) }
        if (stars < 3) card.button("أعد المحاولة لنجوم أكثر", icon = "star") { app.startLevel(level) }
        card.button("الخارطة", icon = "map") { app.goMap() }
        card.draw(ui)
        val pop = Ease.outBack((t / 0.35f).coerceIn(0f, 1f))
        Ribbon.draw(ui, head, Ui.DW / 2f, card.top + 2f, 440f * (0.55f + 0.45f * pop), Pal.hex("#5db4ff"), Pal.hex("#2a78d6"), Pal.hex("#1b4f9c"))
    }
}

/** `kept`: the level can be gone on with from where it was. */
class FailModal(private val level: Int, private val note: String, private val kept: Boolean = false) : Modal() {
    override fun back(app: CharaApp) { app.goMap() }
    override fun draw(app: CharaApp, ui: Ui, dt: Float) {
        val hearts = app.store.heartCount(System.currentTimeMillis())
        val card = CardLayout(600f)
        card.space(30f)
        card.para(ui, note, 26f, Pal.MUTED)
        card.custom(66f) { u, x, y, w -> RewardsHud.heartsRow(u, x + w / 2f, y + 33f, hearts, 50f) }
        card.para(ui, if (hearts == 0) "نفدت قلوبك." else "خسرتَ قلبًا. بقي لك " + hearts + ".", 24f, Pal.INK)
        if (kept) card.para(ui, "تقدّمك في هذه المرحلة محفوظ.", 24f, Pal.TEAL)
        card.space(2f)
        if (hearts > 0 && kept) {
            card.button("أكمل من حيث وصلت", true, icon = "play") { app.startLevel(level) }
            card.button("ابدأ من جديد", icon = "restart") { app.restartLevel(level) }
        } else if (hearts > 0) card.button("حاول مرة أخرى", true, icon = "restart") { app.startLevel(level) }
        else card.button("اكسب قلبًا", true, icon = "heart") { app.openModal(HeartsModal("نفدت قلوبك", level)) }
        card.button("الخارطة", icon = "map") { app.goMap() }
        card.draw(ui)
        Ribbon.draw(ui, "لم تنجح هذه المرة", Ui.DW / 2f, card.top + 2f, 500f, Pal.hex("#ff8a75"), Pal.hex("#d94a3a"), Pal.hex("#8f2a22"))
    }
}

/** The pause / home menu. The "start over" button asks twice, like the web version. */
class MenuModal(
    private val exitLabel: String?, private val onExit: (() -> Unit)?,
    private val newLabel: String, private val onNew: () -> Unit,
    private val confirmNew: Boolean = true,
    private val extras: List<MenuItem> = emptyList(),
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
        card.button("متابعة اللعب", true, icon = "play") { app.closeModal() }
        if (extras.isNotEmpty()) card.tiles(extras)
        if (exitLabel != null && onExit != null) {
            card.button(if (confirmExit && sureExit) "اضغط مرة أخرى للتأكيد" else exitLabel, icon = "map", grave = confirmExit && sureExit) { if (confirmExit && !sureExit) sureExit = true else onExit.invoke() }
        }
        card.button(if (sure) "اضغط مرة أخرى للتأكيد" else newLabel, icon = if (confirmNew && exitLabel == null) "trash" else "restart", grave = exitLabel == null || sure) { if (confirmNew && !sure) sure = true else onNew() }
        card.draw(ui)
    }
}

/** How much room to leave for the phone's camera. Every choice shows at once behind the card. */
class NotchModal : Modal() {
    override fun back(app: CharaApp) = app.homeMenu()
    override fun draw(app: CharaApp, ui: Ui, dt: Float) {
        val m = app.notch
        val card = CardLayout(600f)
        card.title(ui, "نوتش الكاميرا", 44f)
        card.para(ui, "إذا غطّت الكاميرا العملات أو الأزرار، فأنزل الشاشة قليلًا.", 25f, Pal.MUTED)
        card.space(6f)
        card.button("تلقائي حسب هاتفك", m == Notch.AUTO, icon = if (m == Notch.AUTO) "check" else "") { app.setNotch(Notch.AUTO) }
        card.button("ملء الشاشة كلها", m == Notch.FULL, icon = if (m == Notch.FULL) "check" else "") { app.setNotch(Notch.FULL) }
        card.para(ui, if (m > 0) "ضبط يدوي: $m من ${Notch.MAX}" else "أو اضبطه بيدك:", 26f, if (m > 0) Pal.GOLD else Pal.INK)
        card.buttons2("أنزل الشاشة", { app.stepNotch(1) }, "ارفع الشاشة", { app.stepNotch(-1) })
        card.space(4f)
        card.button("تم", icon = "check") { app.homeMenu() }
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
        card.button("هيا نبدأ", true, icon = "play") { app.closeModal(); app.playCurrent() }
        card.button("ألقِ نظرة على الخارطة", icon = "map") { app.closeModal() }
        card.draw(ui)
    }
}
