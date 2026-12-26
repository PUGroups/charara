package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.pugroups.charara.logic.Level
import com.pugroups.charara.logic.LevelType
import com.pugroups.charara.logic.Season
import kotlin.math.PI
import kotlin.math.sin

/** What the maps wear in Ramadan and on the two feasts: lanterns and crescents, or flags and balloons. No figures and no animals. */
internal object SeasonArt {
    private val COL = listOf(Pal.hex("#e5533f"), Pal.hex("#2f9fd6"), Pal.hex("#f6b81f"), Pal.hex("#43b85c"), Pal.hex("#a259e6"))
    private val BRASS = Pal.hex("#c88a22"); private val BRASS_D = Pal.hex("#7d5010"); private val LIGHT = Pal.hex("#ffe79a")

    /** A lantern hanging from (x, y); about 78 * s high. */
    fun lantern(p: Painter, x: Float, y: Float, s: Float, c: Color, lit: Float = 1f) {
        p.glow(x, y + 44f * s, 60f * s, LIGHT, 0.45f * lit)
        p.line(x, y, x, y + 10f * s, 2.5f * s, BRASS_D)
        p.quad(x - 5f * s, y + 9f * s, x + 5f * s, y + 9f * s, x + 17f * s, y + 24f * s, x - 17f * s, y + 24f * s, BRASS, BRASS, BRASS, BRASS)
        p.rrect(x - 19f * s, y + 23f * s, 38f * s, 6f * s, 3f * s, BRASS_D)
        p.quad(x - 16f * s, y + 28f * s, x + 16f * s, y + 28f * s, x + 12f * s, y + 60f * s, x - 12f * s, y + 60f * s, c, c, c, c)
        p.quad(x - 6f * s, y + 28f * s, x + 6f * s, y + 28f * s, x + 4f * s, y + 60f * s, x - 4f * s, y + 60f * s, LIGHT, LIGHT, LIGHT, LIGHT, 0.75f)
        p.line(x - 6f * s, y + 28f * s, x - 4f * s, y + 60f * s, 2f * s, BRASS_D); p.line(x + 6f * s, y + 28f * s, x + 4f * s, y + 60f * s, 2f * s, BRASS_D)
        p.rrect(x - 15f * s, y + 59f * s, 30f * s, 6f * s, 3f * s, BRASS_D)
        p.circle(x, y + 69f * s, 4f * s, BRASS)
    }

    /** A thin moon open to the right, made of dots so that what is behind it stays visible. */
    fun crescent(p: Painter, x: Float, y: Float, r: Float, c: Color = Pal.hex("#ffd34e")) {
        for (i in 0..24) {
            val a = Math.toRadians(50.0 + i * 260.0 / 24)
            val w = r * (0.07f + 0.17f * sin(i / 24f * PI.toFloat()))
            p.circle(x + kotlin.math.cos(a).toFloat() * (r - w), y + sin(a.toFloat()) * (r - w), w, c)
        }
    }

    fun balloon(p: Painter, x: Float, y: Float, s: Float, c: Color, t: Float) {
        val sway = sin(t * 1.6f + x) * 4f * s
        p.line(x, y + 30f * s, x + sway, y + 72f * s, 2f * s, Pal.hex("#8a7a66"))
        p.ellipse(x, y, 22f * s, 28f * s, c)
        p.quad(x - 5f * s, y + 33f * s, x + 5f * s, y + 33f * s, x, y + 25f * s, x, y + 25f * s, c, c, c, c)
        p.ellipse(x - 8f * s, y - 10f * s, 5f * s, 8f * s, Pal.WHITE, 0.55f)
    }

    /** The string across the top of the map, from x0 to x0 + w. */
    fun garland(p: Painter, kind: Season.Kind, x0: Float, w: Float, y: Float, t: Float) {
        val n = maxOf(2, Math.round(w / 240f))
        val span = w / n
        for (k in 0 until n) {
            fun gx(u: Float) = x0 + span * (k + u)
            fun gy(u: Float) = y + 34f * 4f * u * (1f - u)
            for (i in 0 until 12) p.line(gx(i / 12f), gy(i / 12f), gx((i + 1) / 12f), gy((i + 1) / 12f), 3f, Pal.hex("#6b4a2a"))
            if (kind == Season.Kind.RAMADAN) for ((j, u) in listOf(0.2f, 0.5f, 0.8f).withIndex()) {
                val sw = sin(t * 1.3f + k * 2f + j) * 3f
                if (j == 1) lantern(p, gx(u) + sw, gy(u), 0.95f, COL[(k * 2) % 5], 0.8f + 0.2f * sin(t * 3f + k))
                else if ((k + j) % 2 == 0) { p.line(gx(u), gy(u), gx(u) + sw, gy(u) + 14f, 2f, BRASS_D); crescent(p, gx(u) + sw, gy(u) + 28f, 14f) }
                else { p.line(gx(u), gy(u), gx(u) + sw, gy(u) + 14f, 2f, BRASS_D); p.star(gx(u) + sw, gy(u) + 26f, 26f, Pal.hex("#ffd34e")) }
            } else for (i in 0 until 6) {
                val u = (i + 0.5f) / 6f; val c = COL[(k * 6 + i) % 5]; val sw = sin(t * 2f + k * 6 + i) * 3f
                p.quad(gx(u) - 14f, gy(u) - 1f, gx(u) + 14f, gy(u) - 1f, gx(u) + sw, gy(u) + 32f, gx(u) + sw, gy(u) + 32f, c, c, c, c)
            }
        }
    }

    /** Beside the road: a lantern on a post, or balloons tied to one. */
    fun roadside(p: Painter, kind: Season.Kind, x: Float, y: Float, i: Int, t: Float) {
        p.ellipse(x, y + 2f, 16f, 5f, Pal.BLACK, 0.18f)
        if (kind == Season.Kind.RAMADAN) {
            p.line(x, y, x, y - 78f, 5f, Pal.hex("#5b3a1c")); p.line(x - 1f, y - 76f, x + 20f, y - 76f, 4f, Pal.hex("#5b3a1c"))
            lantern(p, x + 18f, y - 76f, 0.7f, COL[i % 5], 0.8f + 0.2f * sin(t * 3f + i))
        } else {
            for (k in -1..1) balloon(p, x + k * 15f, y - 62f - (if (k == 0) 14f else 0f) + sin(t * 1.4f + k + i) * 3f, 0.62f, COL[(i + k + 5) % 5], t)
            p.rrect(x - 7f, y - 8f, 14f, 10f, 3f, Pal.hex("#8a5a2a"))
        }
    }

    fun sign(p: Painter, kind: Season.Kind, cx: Float, cy: Float, s: Float, t: Float) {
        if (kind == Season.Kind.RAMADAN) { crescent(p, cx - 6f * s, cy, 24f * s); lantern(p, cx + 9f * s, cy - 14f * s, 0.42f * s, COL[0]) }
        else { balloon(p, cx - 12f * s, cy - 6f * s, 0.6f * s, COL[1], t); balloon(p, cx + 12f * s, cy - 6f * s, 0.6f * s, COL[0], t); p.star(cx, cy - 6f * s, 22f * s, Pal.hex("#ffd34e")) }
    }
}

/** A round button of the map with a word under it, like the one of the friends. */
internal fun mapButton(ui: Ui, cx: Float, cy: Float, label: String, face: String, down: Boolean, dot: Boolean, sign: (Float) -> Unit) {
    val y = cy + (if (down) 3f else 0f)
    ui.circle(cx, y + 5f, 40f, Pal.BLACK, 0.3f)
    ui.circle(cx, y, 41f, Pal.hex("#7a4a12"))
    ui.circle(cx, y, 37f, Pal.hex("#f2b640"))
    ui.circle(cx, y, 32f, Pal.hex(face))
    ui.ellipse(cx, y - 15f, 22f, 9f, Pal.WHITE, 0.18f)
    sign(y)
    if (dot) { ui.circle(cx + 28f, y - 28f, 13f, Pal.hex("#7a1010")); ui.circle(cx + 28f, y - 28f, 10f, Pal.RED) }
    val tw = ui.textW(label, 20f, Fonts.MED) + 24f
    ui.rrect(cx - tw / 2f, y + 46f, tw, 30f, 15f, Pal.BLACK, 0.55f)
    ui.text(label, cx, y + 61f, 20f, Pal.WHITE, Al.C, Fonts.MED)
}

internal object SeasonLevels {
    fun make(app: CharaApp, s: Season, k: Int): Challenge {
        val l: Level = s.level(k, app.data)
        return Challenge(l) { api ->
            when (l.type) {
                LevelType.TRIVIA -> TriviaView(api, s.trivia(l.ref))
                LevelType.RIDDLE -> QuizView(api, s.riddles(l.ref))
                else -> makeGameView(api, l, app.data)!!
            }
        }
    }
}

/** The levels of the season: one more opens every day. */
class SeasonModal(private val s: Season) : Modal() {
    private var t = 0f
    override fun draw(app: CharaApp, ui: Ui, dt: Float) {
        t += dt
        val day = localDay()
        val open = s.open(day)
        val done = app.store.seasonDone(s)
        val card = CardLayout(650f)
        card.custom(96f) { u, x, y, w -> u.glow(x + w / 2f, y + 48f, 100f, Pal.GOLD, 0.3f); SeasonArt.sign(UiPainter(u), s.kind, x + w / 2f, y + 48f, 1.5f, t) }
        card.title(ui, s.kind.title, 46f)
        val left = s.daysLeft(day)
        card.para(ui, "تُفتح مرحلة كل يوم، ولا تكلّفك قلبًا. " + (if (left <= 0) "اليوم آخر يوم." else "تبقى حتى آخر المناسبة."), 24f, Pal.INK)
        val per = if (s.kind.levels > 10) 6 else 5
        for (row in 0 until (s.kind.levels + per - 1) / per) card.custom(82f) { u, x, y, w ->
            val step = w / per
            for (c in 0 until per) {
                val k = row * per + c
                if (k >= s.kind.levels) break
                val cx = x + w - step * (c + 0.5f); val cy = y + 41f
                val on = k < open
                val now = on && !done[k]
                val r = 37f + (if (now && k == open - 1) 2f * sin(t * 4f) else 0f)
                u.circle(cx, cy + 4f, r, Pal.BLACK, 0.3f)
                u.circle(cx, cy, r, Pal.hex(if (done[k]) "#1f6b3c" else if (on) "#8a5a0d" else "#33261a"))
                u.circle(cx, cy, r - 4f, Pal.hex(if (done[k]) "#3fae70" else if (on) "#f4b520" else "#46362a"))
                if (done[k]) Kit.check(UiPainter(u), cx, cy, 34f, Pal.WHITE)
                else if (on) u.text((k + 1).toString(), cx, cy + 1f, 34f, Pal.hex("#4a2c0f"), Al.C)
                else u.icon("lock", cx, cy, 34f, Pal.MUTED, 0.7f)
                if (u.tapped(cx - step / 2f, y, step, 82f)) {
                    if (on) { app.sfx.tick(); app.startSeason(s, k) }
                    else { app.sfx.miss(); app.toast(if (k == open) "تُفتح غدًا." else "تُفتح بعد " + (k - open + 1) + " أيام.") }
                }
            }
        }
        card.para(ui, "لكل مرحلة: نجمة و" + coinsAr(Season.COINS) + ". ولإكمالها كلها: " + Season.ALL_STARS + " نجوم.", 23f, Pal.GOLD)
        card.para(ui, "الموعد حسب تقويم أم القرى، وقد يختلف يومًا عن رؤية الهلال.", 20f, Pal.MUTED)
        card.button("إغلاق", icon = "close") { app.closeModal() }
        card.draw(ui)
    }
}
