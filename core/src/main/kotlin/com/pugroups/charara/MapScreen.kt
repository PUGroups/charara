package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.pugroups.charara.logic.LevelType
import kotlin.math.abs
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

    val isDragging get() = dragging
}

/** The 32 levels in four chapters, one per room of the palace. */
class MapScreen(private val app: CharaApp) : Screen {
    private val sc = Scroller()
    private var placed = false

    private fun chapterIndexes(ch: Int) = app.data.levels.withIndex().filter { it.value.ch == ch }.map { it.index }

    override fun draw(ui: Ui, dt: Float) {
        val store = app.store
        val levels = app.data.levels
        val cur = app.campaign.current(store)
        val chapters = app.data.chapters
        val blockH = HEAD_H + 2 * (NODE_H + GAP) + 30f
        val content = TOP + chapters * blockH + 40f
        if (!placed) {
            placed = true
            if (cur >= 0) {
                val ch = levels[cur].ch
                val idx = chapterIndexes(ch).indexOf(cur)
                val y = TOP + ch * blockH + HEAD_H + (idx / 4) * (NODE_H + GAP) + NODE_H / 2f
                sc.offset = (y - ui.h / 2f).coerceAtLeast(0f)
            }
        }
        sc.update(ui, dt, content, ui.h)

        // chapters
        for (ch in 0 until chapters) {
            val y0 = TOP + ch * blockH - sc.offset
            if (y0 > ui.h || y0 + blockH < 0f) continue
            val idx = chapterIndexes(ch)
            val got = idx.sumOf { store.stars(levels[it].id) }
            val open = app.campaign.unlocked(store, idx[0])
            val a = if (open) 1f else 0.55f
            ui.card(20f, y0, 680f, blockH - 16f, 26f, Pal.hex("#1f140d"), Pal.LINE, 2f)
            ui.text(app.data.rooms[ch].name, 690f, y0 + 40f, 34f, Pal.GOLD, Al.R, Fonts.BOLD, a)
            val tw = ui.textW("$got/${idx.size * 3}", 24f, Fonts.MED)
            ui.text("$got/${idx.size * 3}", 56f + tw, y0 + 40f, 24f, Pal.MUTED, Al.R, Fonts.MED, a)
            ui.icon("star", 44f, y0 + 40f, 26f, Pal.GOLD, a)
            for ((k, i) in idx.withIndex()) {
                val col = k % 4
                val row = k / 4
                val x = 36f + (3 - col) * (NODE_W + GAP)
                val y = y0 + HEAD_H + row * (NODE_H + GAP)
                if (node(ui, i, x, y, cur)) {
                    if (!app.campaign.unlocked(store, i)) { app.sfx.miss(); app.toast("أنهِ المرحلة السابقة أولًا.") }
                    else { app.sfx.tick(); app.startLevel(i) }
                }
            }
        }

        // header
        ui.rect(-ui.ox, 0f, ui.w, TOP, Pal.PANEL)
        ui.rect(-ui.ox, TOP - 2f, ui.w, 2f, Pal.LINE)
        if (ui.iconButton("back", Ui.DW - 14f - 64f, 16f)) app.goHub()
        ui.text("المراحل", Ui.DW - 14f - 64f - 18f, TOP / 2f, 38f, Pal.GOLD, Al.R)
        val bal = store.earned().toString()
        val bw = ui.textW(bal, 30f) + 78f
        ui.rrect(16f, 24f, bw, 48f, 24f, Pal.hex("#3a2a1c"))
        ui.icon("star", 16f + 28f, 48f, 30f, Pal.GOLD)
        ui.text(bal, 16f + 50f, 48f, 30f, Pal.INK, Al.L)
    }

    /** One level node. Returns true when tapped. */
    private fun node(ui: Ui, i: Int, x: Float, y: Float, cur: Int): Boolean {
        val lv = app.data.levels[i]
        val st = app.store.stars(lv.id)
        val un = app.campaign.unlocked(app.store, i)
        val a = if (un) 1f else 0.45f
        val down = ui.held(x, y, NODE_W, NODE_H)
        val yy = y + if (down) 2f else 0f
        val border: Color = when {
            i == cur -> Pal.TEAL
            st > 0 -> Pal.GOLD2
            else -> Pal.hex("#46321f")
        }
        if (i == cur) {
            val pulse = 0.5f + 0.5f * sin(ui.time * 3.4f)
            ui.rrect(x - 7f, yy - 7f, NODE_W + 14f, NODE_H + 14f, 26f, Pal.TEAL, 0.18f + 0.16f * pulse)
        }
        ui.card(x, yy, NODE_W, NODE_H, 20f, if (st > 0) Pal.hex("#34241a") else Pal.PANEL2, border, 3f, a)
        if (un) ui.text((i + 1).toString(), x + NODE_W - 14f, yy + 26f, 26f, if (st > 0) Pal.GOLD else Pal.MUTED, Al.R)
        else ui.icon("lock", x + NODE_W / 2f, yy + NODE_H / 2f - 6f, 40f, Pal.MUTED, a)
        if (un) glyph(ui, lv.type, x + NODE_W / 2f, yy + NODE_H / 2f - 2f)
        for (k in 0 until 3) ui.icon("star", x + NODE_W / 2f + (k - 1) * 30f, yy + NODE_H - 24f, 26f, if (k < st) Pal.GOLD else Pal.hex("#4a3826"), a)
        return ui.tapped(x, y, NODE_W, NODE_H)
    }

    private fun glyph(ui: Ui, type: LevelType, cx: Float, cy: Float) {
        when (type) {
            LevelType.MATCH3 -> ui.sprite("gem0", cx, cy, 56f, 56f, 0f, Pal.WHITE, 0.9f)
            LevelType.WORDS -> ui.text("أ", cx, cy, 54f, Pal.TEAL, Al.C)
            LevelType.RIDDLE -> ui.text("؟", cx, cy, 54f, Pal.hex("#c9a0f0"), Al.C)
            LevelType.HIDDEN -> ui.icon("search", cx, cy, 52f, Pal.INK, 0.85f)
            LevelType.ATTIC -> ui.icon("house", cx, cy, 52f, Pal.INK, 0.85f)
        }
    }

    companion object {
        const val TOP = 96f
        const val HEAD_H = 76f
        const val NODE_W = 152f
        const val NODE_H = 160f
        const val GAP = 14f
    }
}
