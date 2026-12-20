package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.pugroups.charara.logic.PInfo
import com.pugroups.charara.logic.PartyAwards
import com.pugroups.charara.logic.PartyCard
import com.pugroups.charara.logic.PartyScoring
import com.pugroups.charara.logic.Text

/** The pieces that the screens of the friends challenge are drawn from. Nothing here shows a person: players are coloured badges. */
internal object PK {
    private val COLORS = arrayOf("#e9bb62", "#43bdae", "#e0644d", "#5db4ff", "#b58cf0", "#8fd36b", "#f08cc0", "#f0a24b")
    private val HEAT = arrayOf("#6f8fb0", "#e9bb62", "#f0a24b", "#e0644d", "#ff4d3a")
    val OK: Color = Pal.hex("#58c27a")
    val BAD: Color = Pal.hex("#e0644d")
    val DARK: Color = Pal.hex("#2b1a0f")

    /** The six short phrases a player can send to the room (no pictures of faces, only words). */
    val REACTIONS = listOf("أحسنت!", "ما شاء الله", "يا سلام!", "حظ أوفر", "هيّا بسرعة", "جولة ثانية؟")

    fun color(i: Int): Color = Pal.hex(COLORS[i.mod(COLORS.size)])
    fun heatColor(level: Int): Color = Pal.hex(HEAT[level.coerceIn(0, 4)])

    /** The letter that stands for a player: the first letter of the name (of the second word for the computer players). */
    fun initial(name: String): String {
        var n = name.trim()
        if (n.startsWith("آلي ")) n = n.substring(4).trim()
        return Text.chars(n).firstOrNull() ?: "؟"
    }

    /** The text size at which `s` fits in `maxW` (never below 60% of `size`). */
    fun fitSize(ui: Ui, s: String, size: Float, maxW: Float, weight: Int = Fonts.BOLD): Float {
        val w = ui.textW(s, size, weight)
        return if (w <= maxW) size else maxOf(size * 0.6f, size * maxW / w)
    }

    /** `s` cut short (with "...") until it fits in `maxW`. */
    fun clip(ui: Ui, s: String, size: Float, maxW: Float, weight: Int = Fonts.BOLD): String {
        if (ui.textW(s, size, weight) <= maxW) return s
        var t = s
        while (t.length > 1 && ui.textW("$t...", size, weight) > maxW) t = t.substring(0, t.length - 1)
        return "$t..."
    }

    // ---------- the page ----------
    fun backdrop(ui: Ui) {
        ui.gradV(-ui.ox, 0f, ui.w, ui.h, Pal.hex("#1c120a"), Pal.hex("#0f0905"))
        ui.glow(Ui.DW / 2f, 240f, 460f, Pal.hex("#c8952e"), 0.06f)
    }

    /** The bar at the top (a back button on the right, the title beside it). True when the back button is tapped. */
    fun header(ui: Ui, title: String, back: Boolean = true): Boolean {
        ui.rect(-ui.ox, 0f, ui.w, 96f, Pal.PANEL)
        ui.rect(-ui.ox, 94f, ui.w, 2f, Pal.LINE)
        var r = Ui.DW - 14f
        var tapped = false
        if (back) {
            tapped = ui.iconButton("back", r - 64f, 16f)
            r -= 64f + 18f
        }
        ui.text(clip(ui, title, 38f, r - 24f), r, 48f, 38f, Pal.GOLD, Al.R)
        return tapped
    }

    // ---------- small controls ----------
    /** A pill that is either lit (chosen) or plain. True when tapped. */
    fun chip(ui: Ui, x: Float, y: Float, w: Float, h: Float, label: String, on: Boolean, size: Float = 24f, enabled: Boolean = true): Boolean {
        val down = ui.held(x, y, w, h) && enabled
        val dy = if (down) 2f else 0f
        if (on) {
            ui.rrect(x, y + dy, w, h, h / 2f, Pal.hex("#f6dc94"))
            ui.rrectV(x + 2f, y + dy + 2f, w - 4f, h - 4f, h / 2f - 2f, Pal.hex("#f0cb78"), Pal.hex("#c8952e"))
            ui.text(label, x + w / 2f, y + h / 2f + dy, fitSize(ui, label, size, w - 16f), DARK, Al.C)
        } else {
            ui.card(x, y + dy, w, h, h / 2f, Pal.PANEL2, Pal.hex("#6b4a2a"), 2f)
            ui.text(label, x + w / 2f, y + h / 2f + dy, fitSize(ui, label, size, w - 16f, Fonts.MED), if (enabled) Pal.INK else Pal.MUTED, Al.C, Fonts.MED)
        }
        return enabled && ui.tapped(x, y, w, h)
    }

    /** A coloured disc with the player's letter. `ring` is the colour of its rim. */
    fun badge(ui: Ui, cx: Float, cy: Float, r: Float, color: Color, name: String, a: Float = 1f, ring: Color = Pal.hex("#fff3c4")) {
        ui.circle(cx, cy + 3f, r + 2f, Pal.BLACK, 0.3f * a)
        ui.circle(cx, cy, r + 2f, ring, a)
        ui.circle(cx, cy, r - 1f, color, a)
        ui.text(initial(name), cx, cy, r * 1.05f, DARK, Al.C, Fonts.BOLD, a)
    }

    /** A small round tick (for "has answered"). */
    fun tick(ui: Ui, cx: Float, cy: Float, r: Float, a: Float = 1f) {
        ui.circle(cx, cy, r + 2f, Pal.hex("#143a24"), a)
        ui.circle(cx, cy, r, OK, a)
        ui.icon("check", cx, cy, r * 1.35f, Pal.WHITE, a)
    }

    /** A flame: a drop with a lighter heart. */
    fun flame(ui: Ui, cx: Float, cy: Float, s: Float, c: Color, a: Float = 1f) {
        ui.circle(cx, cy + s * 0.14f, s * 0.30f, c, a)
        ui.quad(cx - s * 0.29f, cy + s * 0.06f, cx + s * 0.02f, cy - s * 0.52f, cx + s * 0.29f, cy + s * 0.06f, cx, cy + s * 0.2f, c, c, c, c, a)
        val inner = Pal.hex("#fff3c4")
        ui.circle(cx, cy + s * 0.22f, s * 0.15f, inner, 0.85f * a)
    }

    /** The bar of the time left: it empties from the right. */
    fun timerBar(ui: Ui, x: Float, y: Float, w: Float, h: Float, frac: Float) {
        val f = frac.coerceIn(0f, 1f)
        ui.rrect(x, y, w, h, h / 2f, Pal.BLACK, 0.45f)
        if (f > 0f) {
            val c = if (f > 0.35f) Pal.hex("#43bdae") else if (f > 0.18f) Pal.hex("#e9bb62") else Pal.hex("#e0644d")
            val fw = maxOf(h, w * f)
            ui.rrect(x + w - fw, y, fw, h, h / 2f, c)
        }
    }

    // ---------- power cards ----------
    fun cardColor(c: PartyCard): Color = Pal.hex(
        when (c) {
            PartyCard.SHIELD -> "#43bdae"
            PartyCard.DOUBLE -> "#e0644d"
            PartyCard.FIFTY -> "#5db4ff"
            PartyCard.STEAL -> "#b58cf0"
        }
    )

    fun cardGlyph(ui: Ui, c: PartyCard, cx: Float, cy: Float, s: Float, col: Color, a: Float = 1f) {
        when (c) {
            PartyCard.SHIELD -> {
                ui.quad(cx - s * 0.36f, cy - s * 0.4f, cx + s * 0.36f, cy - s * 0.4f, cx + s * 0.36f, cy + s * 0.04f, cx - s * 0.36f, cy + s * 0.04f, col, col, col, col, a)
                ui.quad(cx - s * 0.36f, cy + s * 0.04f, cx + s * 0.36f, cy + s * 0.04f, cx, cy + s * 0.48f, cx, cy + s * 0.48f, col, col, col, col, a)
                val ink = Pal.hex("#102a26")
                ui.quad(cx - s * 0.2f, cy - s * 0.26f, cx + s * 0.2f, cy - s * 0.26f, cx + s * 0.2f, cy + s * 0.0f, cx - s * 0.2f, cy + s * 0.0f, ink, ink, ink, ink, 0.55f * a)
                ui.quad(cx - s * 0.2f, cy + s * 0.0f, cx + s * 0.2f, cy + s * 0.0f, cx, cy + s * 0.28f, cx, cy + s * 0.28f, ink, ink, ink, ink, 0.55f * a)
            }
            PartyCard.DOUBLE -> ui.text("×2", cx, cy, s * 0.8f, col, Al.C, Fonts.BOLD, a)
            PartyCard.FIFTY -> ui.text("50%", cx, cy, s * 0.56f, col, Al.C, Fonts.BOLD, a)
            PartyCard.STEAL -> ui.text("+40", cx, cy, s * 0.6f, col, Al.C, Fonts.BOLD, a)
        }
    }

    /** A card in the player's hand. True when tapped (and `enabled`). */
    fun cardChip(ui: Ui, x: Float, y: Float, w: Float, h: Float, c: PartyCard, enabled: Boolean): Boolean {
        val col = cardColor(c)
        val down = ui.held(x, y, w, h) && enabled
        val dy = if (down) 2f else 0f
        ui.card(x, y + dy, w, h, 18f, Pal.hex("#2a1c12"), if (enabled) col else Pal.LINE, 3f)
        cardGlyph(ui, c, x + w - 44f, y + h / 2f + dy, 52f, if (enabled) col else Pal.MUTED)
        val tw = w - 100f
        ui.text(clip(ui, c.label, 24f, tw), x + w - 84f, y + h * 0.33f + dy, fitSize(ui, c.label, 24f, tw), if (enabled) Pal.INK else Pal.MUTED, Al.R)
        val lines = ui.wrap(c.hint, 15f, tw, Fonts.MED)
        for ((i, ln) in lines.take(2).withIndex()) ui.text(ln, x + w - 84f, y + h * 0.58f + dy + i * 18f, 15f, Pal.MUTED, Al.R, Fonts.MED)
        return enabled && ui.tapped(x, y, w, h)
    }

    // ---------- heat ----------
    /** «سخونة الإجابة»: four lamps, the name of the level and the multiplier. */
    fun heatMeter(ui: Ui, x: Float, y: Float, w: Float, streak: Int, on: Boolean) {
        val level = PartyScoring.heatLevel(streak)
        ui.card(x, y, w, 56f, 18f, Pal.hex("#2a1c12"), Pal.LINE, 2f)
        if (!on) {
            ui.text("السخونة متوقفة في هذه الغرفة", x + w / 2f, y + 28f, 22f, Pal.MUTED, Al.C, Fonts.MED)
            return
        }
        val col = heatColor(level)
        flame(ui, x + w - 36f, y + 30f, 38f, if (level == 0) Pal.hex("#6f8fb0") else col)
        ui.text("السخونة: " + PartyScoring.HEAT_NAMES[level], x + w - 66f, y + 28f, 24f, if (level == 0) Pal.MUTED else col, Al.R)
        val pct = PartyScoring.heatPercent(streak)
        ui.text("×" + (pct / 100) + (if (pct % 100 == 0) "" else "." + (pct % 100 / 10) + (if (pct % 10 == 0) "" else (pct % 10).toString())), x + 26f, y + 28f, 28f, Pal.INK, Al.L)
        val lw = 46f
        var lx = x + 112f
        for (i in 0 until 4) {
            val lit = i < level
            ui.rrect(lx, y + 19f, lw, 18f, 9f, if (lit) heatColor(i + 1) else Pal.hex("#3a2a1c"))
            lx += lw + 10f
        }
    }

    // ---------- the players ----------
    /**
     * The players in a row across the screen: a badge each, the score under it, and a tick when they have answered. `me` has a gold
     * rim. The phrases that players have sent float above their badges.
     */
    fun strip(ui: Ui, players: List<PInfo>, me: Int, y: Float, showGot: Boolean, reactions: List<Pair<Int, Int>>, a: Float = 1f) {
        if (players.isEmpty()) return
        val total = Ui.DW - 32f
        val cell = minOf(92f, total / players.size)
        val left = Ui.DW / 2f + (players.size * cell) / 2f - cell / 2f
        for ((i, p) in players.withIndex()) {
            val cx = left - i * cell
            val off = !p.online
            val al = (if (off) 0.35f else 1f) * a
            badge(ui, cx, y, 27f, color(p.color), p.name, al, if (p.id == me) Pal.GOLD else Pal.hex("#fff3c4"))
            ui.text(p.score.toString(), cx, y + 46f, 22f, if (off) Pal.MUTED else Pal.INK, Al.C, Fonts.MED, al)
            if (showGot && p.got && !off) tick(ui, cx + 22f, y - 22f, 11f, a)
            if (p.heat >= 2 && !off) flame(ui, cx - 24f, y - 24f, 24f, heatColor(p.heat), a)
        }
        // the phrases, above the badges
        for ((idx, r) in reactions.withIndex()) {
            val pi = players.indexOfFirst { it.id == r.first }
            if (pi < 0) continue
            val phrase = REACTIONS.getOrNull(r.second) ?: continue
            val tw = ui.textW(phrase, 22f) + 28f
            val cx = (left - pi * cell).coerceIn(tw / 2f + 8f, Ui.DW - tw / 2f - 8f)
            val by = y - 62f - (idx % 2) * 4f
            ui.rrect(cx - tw / 2f, by - 18f, tw, 36f, 18f, Pal.hex("#fff3c4"), 0.96f * a)
            ui.text(phrase, cx, by, 22f, DARK, Al.C, Fonts.BOLD, a)
        }
    }

    /** Who is first: the players by score, then by id. */
    fun ranked(players: List<PInfo>): List<PInfo> = players.sortedWith(compareByDescending<PInfo> { it.score }.thenBy { it.id })

    /** A line of small text at the bottom of the screen for the news ("سامي استخدم الرهان"). */
    fun news(ui: Ui, lines: List<String>, y: Float) {
        for ((i, l) in lines.takeLast(2).withIndex()) {
            val tw = ui.textW(l, 22f, Fonts.MED) + 36f
            ui.rrect(Ui.DW / 2f - tw / 2f, y + i * 44f - 20f, tw, 38f, 19f, Pal.BLACK, 0.5f)
            ui.text(l, Ui.DW / 2f, y + i * 44f, 22f, Pal.INK, Al.C, Fonts.MED)
        }
    }

    /** Ordinal words for the places on the end screen. */
    val PLACES = listOf("الأول", "الثاني", "الثالث", "الرابع", "الخامس", "السادس", "السابع", "الثامن")

    /** What each award is called, and what it says. */
    fun awardTitle(key: String): String = PartyAwards.TITLES[key] ?: key

    fun awardText(key: String, n: Int): String = when (key) {
        "fast" -> "متوسط إجابته " + ((n / 100) / 10f) + " ثانية"
        "sharp" -> "أصاب " + n + "% من أسئلته"
        "streak" -> "أطول سلسلة: " + n + " إجابات متتالية"
        "bold" -> "لعب " + n + " بطاقات قوّة"
        "comeback" -> "صعد " + n + " مراكز في النهاية"
        else -> ""
    }

    /** The multiplier of the heat as text: 125 -> "×1.25", 150 -> "×1.5", 200 -> "×2". */
    fun mult(pct: Int): String {
        val whole = pct / 100
        val frac = pct % 100
        return "×" + whole + (if (frac == 0) "" else if (frac % 10 == 0) "." + (frac / 10) else "." + frac.toString().padStart(2, '0'))
    }

    /** Milliseconds as seconds with one decimal ("4.2"). */
    fun tenths(ms: Int): String {
        val t = (ms.coerceAtLeast(0) + 50) / 100
        return (t / 10).toString() + "." + (t % 10)
    }

    /** A change of score as text: "+175", "-50" or "0". */
    fun delta(d: Int): String = if (d > 0) "+$d" else d.toString()

    fun deltaColor(d: Int): Color = if (d > 0) OK else if (d < 0) BAD else Pal.MUTED

    /** Seconds as a plain number for the clock on the question (digits written by hand). */
    fun secs(ms: Long): String = ((ms + 999L) / 1000L).coerceAtLeast(0L).toString()
}
