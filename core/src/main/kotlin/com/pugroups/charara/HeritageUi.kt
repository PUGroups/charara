package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.pugroups.charara.logic.Heritage

/** A painter that greys what is drawn through it: a building that waits to be restored. `f` = how faded, 0..1. */
internal class FadedPainter(private val p: Painter, private val f: Float) : Painter by p {
    private fun t(c: Color): Color {
        val grey = c.r * 0.3f + c.g * 0.55f + c.b * 0.15f
        return Color(c.r + (grey * 0.92f + 0.06f - c.r) * f, c.g + (grey * 0.88f + 0.05f - c.g) * f, c.b + (grey * 0.8f + 0.04f - c.b) * f, c.a)
    }
    override fun rect(x: Float, y: Float, w: Float, h: Float, c: Color, a: Float) = p.rect(x, y, w, h, t(c), a)
    override fun rrect(x: Float, y: Float, w: Float, h: Float, r: Float, c: Color, a: Float) = p.rrect(x, y, w, h, r, t(c), a)
    override fun circle(cx: Float, cy: Float, r: Float, c: Color, a: Float) = p.circle(cx, cy, r, t(c), a)
    override fun ellipse(cx: Float, cy: Float, rx: Float, ry: Float, c: Color, a: Float) = p.ellipse(cx, cy, rx, ry, t(c), a)
    override fun ring(cx: Float, cy: Float, r: Float, c: Color, a: Float) = p.ring(cx, cy, r, t(c), a)
    override fun glow(cx: Float, cy: Float, r: Float, c: Color, a: Float) = p.glow(cx, cy, r, t(c), a * (1f - f))
    override fun line(x1: Float, y1: Float, x2: Float, y2: Float, width: Float, c: Color, a: Float) = p.line(x1, y1, x2, y2, width, t(c), a)
    override fun quad(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float, x4: Float, y4: Float,
                      c1: Color, c2: Color, c3: Color, c4: Color, a: Float) = p.quad(x1, y1, x2, y2, x3, y3, x4, y4, t(c1), t(c2), t(c3), t(c4), a)
    override fun gradV(x: Float, y: Float, w: Float, h: Float, top: Color, bottom: Color, a: Float) = p.gradV(x, y, w, h, t(top), t(bottom), a)
    override fun poly(pts: FloatArray, c: Color, a: Float) = p.poly(pts, t(c), a)
}

/** The scaffolding in front of a building under restoration; less of it after each stage. */
internal fun scaffold(p: Painter, l: Placed, stage: Int) {
    val h = (l.y - l.top) * (0.62f - 0.16f * stage)
    val x0 = l.left * 0.7f + l.right * 0.3f
    val x1 = l.right - (l.right - l.left) * 0.08f
    val wood = K.WOOD_L
    for (i in 0..3) {
        val x = x0 + (x1 - x0) * i / 3f
        p.line(x, l.y + 2f, x, l.y - h, 4f, K.WOOD_D)
    }
    var y = l.y - 30f
    while (y > l.y - h) {
        p.rect(x0 - 6f, y, x1 - x0 + 12f, 5f, wood)
        p.line(x0, y + 30f, x0 + (x1 - x0) / 3f, y, 2.5f, K.WOOD_D)
        y -= 34f
    }
}

/** The card of one place: restore it, or buy and read the stories of a mosque. */
class HeritageModal(private val id: String) : Modal() {
    private var reading = -1

    override fun back(app: CharaApp) { if (reading >= 0) reading = -1 else app.closeModal() }

    override fun draw(app: CharaApp, ui: Ui, dt: Float) {
        val site = Heritage.site(id) ?: run { app.closeModal(); return }
        val store = app.store
        val level = Heritage.level(store, site)
        val card = CardLayout(640f)
        card.space(8f)
        card.title(ui, site.name, 44f)
        fun buy(done: () -> Unit) {
            if (!Heritage.buy(store, site)) return
            app.save()
            app.sfx.win()
            done()
        }
        fun price() = if (store.balance() >= site.price) "" else " (تنقصك " + (site.price - store.balance()) + ")"
        if (reading >= 0) {
            val c = site.cards[reading]
            card.para(ui, c.title, 30f, Pal.GOLD, Fonts.BOLD)
            card.para(ui, c.body, 27f, Pal.INK)
            card.button("حسنًا", true, icon = "check") { if (site.mosque) reading = -1 else app.closeModal() }
        } else {
            card.para(ui, "رصيدك من النجوم: " + store.balance(), 24f, Pal.MUTED)
            if (site.mosque) {
                for ((i, c) in site.cards.withIndex()) {
                    if (i < level) card.button("اقرأ: " + c.title, icon = "book") { reading = i }
                    else {
                        card.para(ui, c.teaser, 24f, if (i == level) Pal.INK else Pal.MUTED)
                        if (i == level) card.button("اكشف القصة: " + site.price + " نجوم" + price(), true, Heritage.canBuy(store, site), icon = "star") { buy { reading = i } }
                    }
                }
            } else {
                val c = site.cards[0]
                if (level < site.steps) {
                    card.para(ui, c.teaser, 26f)
                    card.para(ui, "رمّمه لتعرف الجواب. المرحلة " + level + " من " + site.steps, 24f, Pal.MUTED)
                    card.button("رمّم: " + site.price + " نجوم" + price(), true, Heritage.canBuy(store, site), icon = "hammer") {
                        buy { if (Heritage.level(store, site) == site.steps) reading = 0 }
                    }
                } else {
                    card.para(ui, "اكتمل الترميم!", 28f, Pal.GOLD, Fonts.BOLD)
                    card.button("اقرأ: " + c.title, true, icon = "book") { reading = 0 }
                }
            }
            card.button("إغلاق", icon = "close") { app.closeModal() }
        }
        card.draw(ui)
    }
}
