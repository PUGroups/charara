package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.pugroups.charara.logic.LevelType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Vertical drag-to-scroll with a little inertia. */
class Scroller {
    var offset = 0f
    private var vel = 0f
    private var dragging = false

    fun update(ui: Ui, dt: Float, content: Float, view: Float) {
        val max = maxOf(0f, content - view)
        val p = ui.ptr
        if (ui.enabled && p.down && (dragging || p.travel > 14f) && p.downY > 0f) {
            dragging = true
            offset -= p.dy
            vel = -p.dy / maxOf(dt, 0.001f)
        } else {
            dragging = false
            offset += vel * dt
            vel *= Math.pow(0.02, dt.toDouble()).toFloat()
            if (abs(vel) < 8f) vel = 0f
        }
        if (p.wheel != 0f && ui.enabled) offset += p.wheel * 60f
        if (offset < 0f) { offset = 0f; vel = 0f }
        if (offset > max) { offset = max; vel = 0f }
    }

    /** Stops any glide (before moving the view by hand). */
    fun stop() { vel = 0f }

    val isDragging get() = dragging
}

/**
 * The 32 levels as a winding road over a sea with four islands, one chapter (one room of the palace) each: the map of a casual
 * word game. Level 1 is at the bottom; a cloud bank hides what comes after level 32. The picture is `MapArt`.
 */
class MapScreen(private val app: CharaApp) : Screen {
    private val sc = Scroller()
    private val layout = MapLayout.shared
    private val art = MapArt(layout)
    private var painter: UiPainter? = null
    private var placed = false
    private var goal = -1f
    private lateinit var state: MapState

    override fun show() {
        val d = app.data
        val st = app.store
        val n = d.levels.size
        val chapters = d.chapters
        val done = BooleanArray(n) { st.done(d.levels[it].id) }
        val stars = IntArray(n) { st.stars(d.levels[it].id) }
        val chStars = IntArray(chapters)
        for (i in 0 until n) { val ch = d.levels[i].ch; if (ch in 0 until chapters) chStars[ch] += stars[i] }
        val open = BooleanArray(chapters) { c -> val i = app.campaign.chapterStart(c); i >= 0 && app.campaign.unlocked(st, i) }
        val names = Array(chapters) { d.rooms[it].name }
        state = MapState(Array(n) { d.levels[it].type }, stars, done, app.campaign.current(st), chStars, open, names)
    }

    override fun back(): Boolean { app.goHub(); return true }

    private fun nodeY(i: Int) = layout.nodes[i][1]

    private fun focusOn(i: Int, ui: Ui) = (nodeY(i) - ui.h * 0.58f).coerceIn(0f, maxOf(0f, layout.h - ui.h))

    /** Screenshot runs only: scrolls the map to a fixed place. */
    fun demo(stage: Int) {
        sc.stop()
        goal = -1f
        sc.offset = when (stage) { 1 -> 0f; 2 -> 900f; 3 -> 1700f; 4 -> 2600f; else -> sc.offset }
    }

    override fun draw(ui: Ui, dt: Float) {
        val store = app.store
        val levels = app.data.levels
        val st = state
        val cur = st.current
        if (!placed) {
            placed = true
            sc.offset = focusOn(if (cur >= 0) cur else levels.size - 1, ui)
        }
        // the glide of the "where am I" button
        if (goal >= 0f) {
            if (sc.isDragging) goal = -1f
            else {
                sc.stop()
                sc.offset += (goal - sc.offset) * min(1f, dt * 6f)
                if (abs(goal - sc.offset) < 1.5f) { sc.offset = goal; goal = -1f }
            }
        }
        sc.update(ui, dt, layout.h, ui.h)

        // taps on the buttons are looked at first, so that a button over the map does not also touch a level under it
        val gearBox = floatArrayOf(14f, 14f, 78f, 78f)
        val palBox = floatArrayOf(14f, ui.h - 98f, 214f, 84f)
        val curY = if (cur >= 0) nodeY(cur) - sc.offset else -1000f
        val curOff = cur >= 0 && (curY < 120f || curY > ui.h - 120f)
        val locBox = floatArrayOf(Ui.DW - 14f - 82f, ui.h - 98f, 82f, 82f)
        val tapGear = ui.tapped(gearBox[0], gearBox[1], gearBox[2], gearBox[3])
        val tapPal = ui.tapped(palBox[0], palBox[1], palBox[2], palBox[3])
        val tapLoc = curOff && ui.tapped(locBox[0], locBox[1], locBox[2], locBox[3])

        // the map
        var pp = painter
        if (pp == null) { pp = UiPainter(ui); painter = pp }
        pp.oy = -sc.offset
        art.draw(pp, st)

        // level taps
        if (!tapGear && !tapPal && !tapLoc) for (i in levels.indices) {
            val y = nodeY(i) - sc.offset
            if (y < -60f || y > ui.h + 60f) continue
            val x = layout.nodes[i][0]
            if (ui.tapped(x - 46f, y - 46f, 92f, 92f)) {
                if (!app.campaign.unlocked(store, i)) { app.sfx.miss(); app.toast("أنهِ المرحلة السابقة أولًا.") }
                else { app.sfx.tick(); app.startLevel(i) }
                break
            }
        }

        hud(ui, dt, gearBox, palBox, locBox, curOff, curY)
        if (tapGear) { app.sfx.tick(); app.homeMenu() }
        if (tapPal) { app.sfx.tick(); app.goHub() }
        if (tapLoc) { app.sfx.tick(); goal = focusOn(cur, ui) }
    }

    // ---------- the buttons over the map ----------
    private fun hud(ui: Ui, dt: Float, gear: FloatArray, pal: FloatArray, loc: FloatArray, curOff: Boolean, curY: Float) {
        // a soft shade at the top and the bottom so that the buttons read on any sea
        ui.gradV(-ui.ox, 0f, ui.w, 150f, SHADE_TOP, SHADE_NONE)
        ui.gradV(-ui.ox, ui.h - 150f, ui.w, 150f, SHADE_NONE, SHADE_TOP)
        // the gear
        gear(ui, gear[0] + gear[2] / 2f, gear[1] + gear[3] / 2f, 36f, ui.held(gear[0], gear[1], gear[2], gear[3]))
        // the stars to spend
        val bal = app.store.balance().toString()
        val cw = ui.textW(bal, 32f) + 92f
        val cx = Ui.DW - 16f - cw
        ui.rrect(cx, 30f + 3f, cw, 54f, 27f, Pal.hex("#07384d"), 0.55f)
        ui.rrect(cx, 30f, cw, 54f, 27f, Pal.hex("#0d6b8c"))
        ui.rrect(cx + 3f, 33f, cw - 6f, 48f, 24f, Pal.hex("#0a5675"))
        ui.icon("star", cx + 36f, 57f, 36f, Pal.hex("#ffd34e"))
        ui.text(bal, cx + cw - 22f, 57f, 32f, Pal.WHITE, Al.R)
        // the palace ribbon
        palaceRibbon(ui, pal, ui.held(pal[0], pal[1], pal[2], pal[3]))
        // "where am I"
        if (curOff) {
            val down = ui.held(loc[0], loc[1], loc[2], loc[3])
            val cx2 = loc[0] + loc[2] / 2f
            val cy2 = loc[1] + loc[3] / 2f + (if (down) 3f else 0f)
            val up = curY < ui.h / 2f
            val bob = sin(ui.time * 5f) * 3f
            ui.circle(cx2, cy2 + 5f, 38f, Pal.BLACK, 0.25f)
            ui.circle(cx2, cy2, 39f, Pal.hex("#b9741a"))
            ui.circle(cx2, cy2, 35f, Pal.hex("#ffcf3f"))
            ui.ellipse(cx2, cy2 - 14f, 24f, 12f, Pal.hex("#fff1a6"), 0.5f)
            val d = if (up) -1f else 1f
            val ay = cy2 + bob * d
            ui.quad(cx2 - 15f, ay - 8f * d, cx2 + 15f, ay - 8f * d, cx2, ay + 11f * d, cx2, ay + 11f * d,
                Pal.hex("#6b3f12"), Pal.hex("#6b3f12"), Pal.hex("#6b3f12"), Pal.hex("#6b3f12"))
        }
    }

    private val SHADE_TOP = Color(0.04f, 0.30f, 0.40f, 0.55f)
    private val SHADE_NONE = Color(0.04f, 0.30f, 0.40f, 0f)

    private fun gear(ui: Ui, cx: Float, cy: Float, r: Float, down: Boolean) {
        val y = cy + (if (down) 3f else 0f)
        val gold = Pal.hex("#ffc531"); val dark = Pal.hex("#b9741a"); val light = Pal.hex("#ffe58a")
        ui.circle(cx, y + 5f, r, Pal.BLACK, 0.25f)
        for (k in 0 until 8) {
            val a = k * PI.toFloat() / 4f
            ui.line(cx + cos(a) * r * 0.6f, y + sin(a) * r * 0.6f, cx + cos(a) * r * 1.0f, y + sin(a) * r * 1.0f, r * 0.36f, dark)
        }
        ui.circle(cx, y + 2f, r * 0.82f, dark)
        for (k in 0 until 8) {
            val a = k * PI.toFloat() / 4f
            ui.line(cx + cos(a) * r * 0.6f, y + sin(a) * r * 0.6f, cx + cos(a) * r * 0.94f, y + sin(a) * r * 0.94f, r * 0.28f, gold)
        }
        ui.circle(cx, y, r * 0.8f, gold)
        ui.ellipse(cx - 2f, y - r * 0.32f, r * 0.55f, r * 0.26f, light, 0.55f)
        ui.circle(cx, y, r * 0.40f, dark)
        ui.circle(cx, y, r * 0.32f, Pal.hex("#0d6b8c"))
    }

    private fun palaceRibbon(ui: Ui, b: FloatArray, down: Boolean) {
        val x = b[0]; val y = b[1] + (if (down) 3f else 0f); val w = b[2]; val h = 64f
        val red = Pal.hex("#e0453a"); val redD = Pal.hex("#a82a26"); val redL = Pal.hex("#ff7a63")
        // the folded tails of the ribbon
        ui.quad(x + 6f, y + 18f, x + 36f, y + 18f, x + 36f, y + h + 8f, x + 6f, y + h + 8f, redD, redD, redD, redD)
        ui.quad(x + w - 36f, y + 18f, x + w - 6f, y + 18f, x + w - 6f, y + h + 8f, x + w - 36f, y + h + 8f, redD, redD, redD, redD)
        ui.rrect(x, y + 4f, w, h, 14f, Pal.BLACK, 0.25f)
        ui.rrect(x, y, w, h, 14f, redD)
        ui.rrectV(x + 2f, y + 2f, w - 4f, h - 6f, 12f, redL, red)
        // a little house and the word
        ui.icon("house", x + 44f, y + h / 2f - 3f, 40f, Pal.WHITE)
        ui.text("القصر", x + w - 28f, y + h / 2f - 3f, 32f, Pal.WHITE, Al.R)
        if (app.affordable()) {
            val pulse = 0.5f + 0.5f * sin(ui.time * 4f)
            ui.circle(x + w - 8f, y + 4f, 16f + 2f * pulse, Pal.hex("#ffd34e"))
            ui.circle(x + w - 8f, y + 4f, 13f, Pal.hex("#e8a010"))
            ui.text("!", x + w - 8f, y + 4f, 20f, Pal.WHITE, Al.C)
        }
    }
}
