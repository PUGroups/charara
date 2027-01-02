package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.pugroups.charara.logic.LevelType
import kotlin.math.abs
import kotlin.math.sin

/** What a country's map needs to know about the player's progress. Indexes are local: 0 is the country's first level. */
class MapState(
    val type: Array<LevelType>,
    val stars: IntArray,
    val done: BooleanArray,
    /** The level to play next (local, 0-based) when it is in this country, else -1. */
    val current: Int
)

/** The level discs on the road: they change with the player's progress, so they are drawn on top of the cached picture. */
internal object MapNodes {
    fun draw(p: Painter, L: CountryLayout, st: MapState) {
        for (i in 0 until L.n) {
            val y = L.nodes[i][1]
            if (y + p.oy < -90f || y + p.oy > p.viewH + 120f) continue
            node(p, i, L.nodes[i][0], y, st)
        }
    }

    fun typeColor(t: LevelType): Color = when (t) {
        LevelType.MATCH3 -> K.MATCH
        LevelType.WORDS -> K.WORDS
        LevelType.RIDDLE -> K.RIDDLE
        LevelType.HIDDEN -> K.HIDDEN
        LevelType.ATTIC -> K.ATTIC
        LevelType.WATER -> K.WATER_T
        LevelType.NUTS -> K.NUTS
        LevelType.RECTS -> K.RECTS
        LevelType.ARROWS -> K.ARROWS
        LevelType.BLOCKS -> K.BLOCKS
        LevelType.PICS -> K.PICS
        LevelType.PROVERB -> K.PROVERB
        LevelType.TRIVIA -> K.TRIVIA
        LevelType.BUS -> K.BUS
        LevelType.RINGS -> K.RINGS
        LevelType.PLANKS -> K.PLANKS
        LevelType.PATH -> K.DRAW_T
        LevelType.ROPES -> K.ROPES_T
        LevelType.BANDS -> K.BANDS_T
        LevelType.CUBES -> K.CUBES_T
        LevelType.WOOL -> K.WOOL_T
        LevelType.TILES -> K.TILES_T
        LevelType.GOODS -> K.GOODS_T
        LevelType.LIGHT -> K.LIGHT_T
        LevelType.CANAL -> K.CANAL_T
        LevelType.LOOM -> K.LOOM_T
        LevelType.LOCK -> K.LOCK_T
        LevelType.COGS -> K.COGS_T
        LevelType.FLOOR -> K.FLOOR_T
        LevelType.POT -> K.POT_T
        LevelType.TOWER -> K.TOWER_T
        LevelType.SAND -> K.SAND_T
        LevelType.PORT -> K.PORT_T
        LevelType.HEAP -> K.HEAP_T
        LevelType.TILT -> K.TILT_T
        LevelType.BRIDGE -> K.BRIDGE_T
        LevelType.SHADE -> K.SHADE_T
        else -> Pal.hex(LandHow.of(t).color)
    }

    fun cup(p: Painter, cx: Float, cy: Float, s: Float, body: Color, rim: Color, a: Float) {
        p.ring(cx - 15f * s, cy - 3f * s, 9f * s, rim, a)
        p.ring(cx + 15f * s, cy - 3f * s, 9f * s, rim, a)
        p.quad(cx - 14f * s, cy - 14f * s, cx + 14f * s, cy - 14f * s, cx + 8f * s, cy + 7f * s, cx - 8f * s, cy + 7f * s, body, body, rim, rim, a)
        p.ellipse(cx, cy - 14f * s, 14f * s, 4f * s, body, a)
        p.rect(cx - 3f * s, cy + 6f * s, 6f * s, 8f * s, rim, a)
        p.rrect(cx - 11f * s, cy + 13f * s, 22f * s, 6f * s, 2f * s, rim, a)
    }

    private fun lantern(p: Painter, cx: Float, cy: Float, s: Float) {
        val t = p.time
        p.glow(cx, cy, 36f * s, K.GOLD_L, 0.5f + 0.2f * sin(t * 4f))
        p.line(cx, cy - 22f * s, cx, cy - 30f * s, 2.5f * s, K.GOLD_D)
        p.rrect(cx - 9f * s, cy - 22f * s, 18f * s, 6f * s, 3f * s, K.GOLD_D)
        p.rrect(cx - 11f * s, cy - 17f * s, 22f * s, 28f * s, 9f * s, K.GOLD)
        p.rrect(cx - 7f * s, cy - 13f * s, 14f * s, 20f * s, 6f * s, K.WIN_GLOW)
        p.circle(cx, cy - 2f * s, 4.5f * s, K.WHITE, 0.9f)
        p.rrect(cx - 9f * s, cy + 9f * s, 18f * s, 6f * s, 3f * s, K.GOLD_D)
    }

    fun node(p: Painter, i: Int, cx: Float, cy: Float, st: MapState) {
        val done = st.done[i]
        val cur = i == st.current
        val locked = !done && !cur
        val trophy = i == st.type.size - 1
        val r = if (cur) 40f else if (trophy) 37f else 32f
        val t = p.time
        p.ellipse(cx + 2f, cy + r + 2f, r * 0.95f, 9f, K.BLACK, 0.22f)
        val rim: Color; val body: Color; val hi: Color
        if (cur) { rim = K.CUR_R; body = K.CUR_B; hi = K.CUR_H }
        else if (locked) { rim = K.STONE_RIM; body = K.STONE_NODE; hi = K.STONE_HI }
        else when (st.stars[i]) {
            3 -> { rim = K.GREEN_R; body = K.GREEN_B; hi = K.GREEN_H }
            2 -> { rim = K.TEAL_R; body = K.TEAL_B; hi = K.TEAL_H }
            else -> { rim = K.AMBER_R; body = K.AMBER_B; hi = K.AMBER_H }
        }
        if (cur) {
            val pulse = 0.5f + 0.5f * sin(t * 3.2f)
            p.glow(cx, cy, 84f + 12f * pulse, K.GOLD_L, 0.55f + 0.2f * pulse)
            p.ring(cx, cy, r + 9f + 3f * pulse, K.WHITE, 0.55f)
        }
        p.circle(cx, cy + 3f, r + 1f, rim)
        p.circle(cx, cy, r + 1f, if (trophy && !locked) K.GOLD_D else rim)
        if (trophy && !locked) p.circle(cx, cy, r - 2.5f, K.GOLD)
        p.circle(cx, cy, r - (if (trophy) 6f else 3.2f), body)
        p.ellipse(cx, cy - r * 0.42f, r * 0.68f, r * 0.34f, hi, if (locked) 0.55f else 0.5f)
        val label = (i + 1).toString()
        if (trophy) {
            val cupBody = if (locked) K.STONE_TXT else if (cur) K.GOLD_D else K.GOLD_L
            val cupRim = if (locked) K.STONE_RIM else K.GOLD_D
            cup(p, cx, cy - 4f, 1.15f, cupBody, cupRim, 1f)
            p.circle(cx + r * 0.72f, cy - r * 0.72f, 13f, if (locked) K.STONE_RIM else rim)
            p.text(label, cx + r * 0.72f, cy - r * 0.72f, 17f, K.WHITE, Al.C, Fonts.BOLD)
        } else if (locked) {
            p.text(label, cx, cy + 3f, 28f, K.STONE_HI, Al.C, Fonts.BOLD, 0.9f)
            p.text(label, cx, cy + 1f, 28f, K.STONE_TXT, Al.C, Fonts.BOLD)
        } else if (cur) {
            p.text(label, cx, cy + 1f, 34f, K.TXT_DARK, Al.C, Fonts.BOLD)
        } else {
            p.text(label, cx, cy + 2.5f, 28f, rim, Al.C, Fonts.BOLD, 0.9f)
            p.text(label, cx, cy, 28f, K.WHITE, Al.C, Fonts.BOLD)
        }
        val tc = typeColor(st.type[i])
        val bw = if (cur) 40f else 32f
        p.rrect(cx - bw / 2f - 1.5f, cy + r + 3f, bw + 3f, 10f, 5f, K.WHITE, if (locked) 0.55f else 0.9f)
        p.rrect(cx - bw / 2f, cy + r + 4.5f, bw, 7f, 3.5f, tc, if (locked) 0.45f else 1f)
        if (done) {
            for (k in 0 until 3) {
                val sx = cx + (k - 1) * 17f
                val sy = cy + r + 26f - (if (k == 1) 3f else 0f)
                p.star(sx, sy, 16f, if (k < st.stars[i]) K.GOLD_L else K.STONE_RIM, if (k < st.stars[i]) 1f else 0.5f)
            }
        }
        if (cur) lantern(p, cx + r * 0.95f, cy - r * 1.25f - 6f * abs(sin(t * 3.2f)), 1f)
    }
}
