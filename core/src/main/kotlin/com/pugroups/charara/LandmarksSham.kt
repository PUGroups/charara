package com.pugroups.charara

import com.badlogic.gdx.graphics.Color

/** The landmarks of the Levant map: the sea castle of Sidon, the Krak, Palmyra, the Umayyad mosque, the Dome of the Rock. */
internal object LandmarksSham {
    private val LS = Color.valueOf("#e4d9bd")
    private val LS_SH = Color.valueOf("#c3b595")
    private val PAL = Color.valueOf("#ecd3a8")
    private val PAL_SH = Color.valueOf("#cdb084")
    private val ROSE = Color.valueOf("#e6b9a0")

    /** The sea castle of Sidon: a fort on a rock in the harbour, joined to the shore by a causeway on arches. */
    fun seaCastle(p: Painter, bx: Float, by: Float) {
        // rocks and foam round the islet
        p.ellipse(bx + 20f, by + 8f, 108f, 20f, K.SHALLOW_IN, 0.5f)
        p.ellipse(bx + 20f, by + 6f, 96f, 14f, K.FOAM, 0.6f)
        p.ellipse(bx + 20f, by + 3f, 84f, 10f, K.CLIFF_M)
        // the causeway: a row of arches going to the left
        val y0 = by - 8f
        p.rect(bx - 182f, y0 - 14f, 120f, 14f, LS)
        p.rect(bx - 182f, y0 - 14f, 120f, 4f, K.STONE)
        for (i in 0..4) {
            Arch.roundOpen(p, bx - 168f + i * 24f, y0, 16f, 15f, K.RIVER_D)
            p.rect(bx - 176f + i * 24f - 3f, y0 - 3f, 22f, 3f, K.RIVER_D)
        }
        p.rect(bx - 182f, y0 - 20f, 120f, 5f, LS_SH)
        // the fort: two towers with a wall between them
        Arch.box(p, bx - 40f, by - 54f, 106f, 54f, LS, LS_SH, 26f)
        Arch.merlons(p, bx - 40f, by - 54f, 106f, 7, 9f, LS, LS_SH)
        Arch.horseshoe(p, bx + 12f, by, 20f, 28f, K.DARK, 0.9f)
        val tw = 44f
        p.rect(bx - 54f, by - 104f, tw, 104f, LS)
        p.rect(bx - 54f + tw - 15f, by - 104f, 15f, 104f, LS_SH)
        Arch.merlons(p, bx - 56f, by - 104f, tw + 4f, 4, 10f, LS, LS_SH)
        Arch.window(p, bx - 36f, by - 80f, 7f, 16f, K.DARK, false)
        Arch.window(p, bx - 36f, by - 42f, 7f, 16f, K.DARK, false)
        p.rect(bx + 50f, by - 80f, 40f, 80f, LS)
        p.rect(bx + 50f + 26f, by - 80f, 14f, 80f, LS_SH)
        Arch.merlons(p, bx + 48f, by - 80f, 44f, 4, 10f, LS, LS_SH)
        Arch.window(p, bx + 64f, by - 56f, 7f, 16f, K.DARK, false)
        // the flag of the harbour
        p.line(bx - 32f, by - 114f, bx - 32f, by - 148f, 2.4f, K.WOOD_D)
        p.quad(bx - 32f, by - 148f, bx - 8f, by - 142f, bx - 32f, by - 132f, bx - 32f, by - 132f, K.RED_ROOF, K.RED_ROOF_L, K.RED_ROOF, K.RED_ROOF)
    }

    /** Krak des Chevaliers: the great crusader castle on its hill, two rings of walls and the round towers of the keep. */
    fun krak(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 5f, 160f, 13f)
        // the hill
        p.ellipse(bx, by - 8f, 156f, 30f, K.CLIFF_D)
        p.ellipse(bx, by - 14f, 146f, 24f, K.OLIVE)
        // the outer wall with the sloping foot (the talus) and round towers
        val wy = by - 40f
        p.quad(bx - 140f, by - 6f, bx + 140f, by - 6f, bx + 128f, wy, bx - 128f, wy, K.KRAK_SH, K.KRAK_SH, K.KRAK, K.KRAK)
        p.rect(bx - 128f, wy - 34f, 256f, 34f, K.KRAK)
        p.rect(bx + 70f, wy - 34f, 58f, 34f, K.KRAK_SH)
        Arch.merlons(p, bx - 130f, wy - 34f, 260f, 15, 9f, K.KRAK, K.KRAK_SH)
        for (i in 0..8) p.rect(bx - 108f + i * 27f, wy - 22f, 3.4f, 14f, K.DARK, 0.85f)
        for (sx in floatArrayOf(-132f, 132f)) {
            p.quad(bx + sx - 26f, by - 6f, bx + sx + 26f, by - 6f, bx + sx + 22f, wy, bx + sx - 22f, wy, K.KRAK_SH, K.KRAK_SH, K.KRAK, K.KRAK)
            p.rect(bx + sx - 22f, wy - 66f, 44f, 66f, K.KRAK)
            p.rect(bx + sx + 4f, wy - 66f, 18f, 66f, K.KRAK_SH)
            Arch.merlons(p, bx + sx - 24f, wy - 66f, 48f, 4, 10f, K.KRAK, K.KRAK_SH)
            Arch.window(p, bx + sx - 3f, wy - 48f, 6f, 16f, K.DARK, false)
        }
        // the inner ward: the high wall and the keep towers
        val iy = wy - 34f
        p.rect(bx - 90f, iy - 50f, 180f, 50f, K.KRAK)
        p.rect(bx + 44f, iy - 50f, 46f, 50f, K.KRAK_SH)
        Arch.merlons(p, bx - 92f, iy - 50f, 184f, 10, 9f, K.KRAK, K.KRAK_SH)
        for (i in 0..6) Arch.pointedOpen(p, bx - 72f + i * 24f, iy, 9f, 24f, K.DARK, 0.85f)
        // three round towers on top
        for ((k, sx) in floatArrayOf(-62f, 6f, 70f).withIndex()) {
            val h = floatArrayOf(86f, 112f, 78f)[k]
            val tw = if (k == 1) 46f else 38f
            val tx = bx + sx
            p.rect(tx - tw / 2f, iy - 50f - h, tw, h + 2f, K.KRAK)
            p.rect(tx + tw * 0.12f, iy - 50f - h, tw * 0.38f, h + 2f, K.KRAK_SH)
            Arch.merlons(p, tx - tw / 2f - 2f, iy - 50f - h, tw + 4f, 4, 10f, K.KRAK, K.KRAK_SH)
            Arch.window(p, tx - 2f, iy - 50f - h + 20f, 6f, 16f, K.DARK, false)
            Arch.window(p, tx - 2f, iy - 50f - h + 52f, 6f, 16f, K.DARK, false)
        }
        p.line(bx + 6f, iy - 50f - 112f - 10f, bx + 6f, iy - 50f - 112f - 40f, 2.4f, K.WOOD_D)
        p.quad(bx + 6f, iy - 50f - 112f - 40f, bx + 30f, iy - 50f - 112f - 34f, bx + 6f, iy - 50f - 112f - 24f, bx + 6f, iy - 50f - 112f - 24f, K.TEAL_D, K.TEAL, K.TEAL_D, K.TEAL_D)
        // the gate
        Arch.pointedOpen(p, bx, by - 6f, 26f, 38f, K.DARK)
        Props.draw(p, Props.CYPRESS, bx - 152f, by + 8f, 0.9f, 1)
        Props.draw(p, Props.OLIVE, bx + 154f, by + 10f, 0.8f, 2)
    }

    /** Palmyra: the colonnade of the great street with its triumphal arch, in rose-coloured stone. */
    fun palmyra(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 4f, 170f, 12f, 0.16f)
        val hs = floatArrayOf(112f, 104f, 112f, 96f, 112f)
        // left row, then the arch, then the right row
        for ((i, h) in hs.withIndex()) column(p, bx - 168f + i * 30f, by, h, 11f)
        for ((i, h) in floatArrayOf(112f, 70f, 112f, 100f, 40f).withIndex()) column(p, bx + 66f + i * 30f, by, h, 11f)
        // beams resting on the columns
        for (i in 0..3) if (i != 3) p.rect(bx - 172f + i * 30f, by - hs[i] - 18f, 36f, 8f, PAL)
        p.rect(bx + 62f, by - 130f, 38f, 8f, PAL)
        p.rect(bx + 62f + 60f, by - 130f, 38f, 8f, PAL)
        // the arch: a wide central opening between slanted wings
        val aw = 92f; val ah = 112f
        p.quad(bx - 14f - aw / 2f, by, bx - 14f - aw / 2f + 6f, by - ah, bx - 14f + aw / 2f - 6f, by - ah, bx - 14f + aw / 2f, by, PAL, PAL, PAL, PAL)
        p.quad(bx - 14f + 4f, by, bx - 14f + 4f, by - ah, bx - 14f + aw / 2f - 6f, by - ah, bx - 14f + aw / 2f, by, PAL_SH, PAL_SH, PAL_SH, PAL_SH)
        Arch.roundOpen(p, bx - 14f, by, 40f, 84f, K.DARK)
        Arch.roundOpen(p, bx - 14f, by, 28f, 70f, K.WIN, 0.4f)
        for (sx in floatArrayOf(-34f, 34f)) {
            Arch.roundOpen(p, bx - 14f + sx, by, 14f, 38f, K.DARK, 0.9f)
            p.rrect(bx - 14f + sx - 5f, by - 76f, 10f, 14f, 5f, PAL_SH, 0.9f)
        }
        p.rect(bx - 14f - aw / 2f - 2f, by - ah - 6f, aw + 4f, 9f, PAL)
        p.rect(bx - 14f - aw / 2f - 2f, by - ah, aw + 4f, 3f, PAL_SH)
        // fallen drums
        for (i in 0..5) p.ellipse(bx - 130f + i * 54f, by + 3f + (i % 2) * 3f, 11f, 5f, PAL_SH, 0.95f)
        Props.draw(p, Props.PALM, bx + 196f, by + 10f, 0.8f, 3)
    }

    private fun column(p: Painter, x: Float, base: Float, h: Float, w: Float) {
        p.rect(x - w / 2f, base - h, w, h, PAL)
        p.rect(x + w * 0.1f, base - h, w * 0.4f, h, PAL_SH)
        p.rect(x - w * 0.8f, base - 7f, w * 1.6f, 7f, PAL)
        // a Corinthian capital: a flared top
        p.quad(x - w * 0.5f, base - h, x + w * 0.5f, base - h, x + w * 0.95f, base - h - 13f, x - w * 0.95f, base - h - 13f, PAL, PAL, PAL, PAL)
        p.quad(x, base - h, x + w * 0.5f, base - h, x + w * 0.95f, base - h - 13f, x, base - h - 13f, PAL_SH, PAL_SH, PAL_SH, PAL_SH)
        p.rect(x - w * 0.98f, base - h - 17f, w * 1.96f, 4f, PAL_SH)
    }

    /** The Umayyad Mosque of Damascus: the old courtyard arcade, the great hall with the Dome of the Eagle, three minarets. */
    fun umayyad(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 4f, 160f, 12f)
        // the central dome stands behind the hall
        Arch.dome(p, bx + 4f, by - 94f, 36f, 40f, LEAD_FIX, LEAD_FIX_L)
        // the hall with its gable
        val hx = bx - 92f; val hw = 184f; val hh = 66f
        Arch.box(p, hx, by - hh, hw, hh, LS, LS_SH, 50f)
        p.tri(bx - 44f, by - hh, bx + 52f, by - hh, bx + 4f, by - hh - 38f, LS)
        p.tri(bx + 4f, by - hh, bx + 52f, by - hh, bx + 4f, by - hh - 38f, LS_SH)
        p.line(bx - 44f, by - hh, bx + 4f, by - hh - 38f, 4f, K.TRIM)
        p.line(bx + 4f, by - hh - 38f, bx + 52f, by - hh, 4f, K.TRIM)
        Arch.band(p, hx - 3f, by - hh - 3f, hw + 6f, 6f, K.TRIM)
        // golden mosaic frieze
        p.rect(hx, by - hh + 8f, hw, 7f, K.GOLD_D, 0.9f)
        for (i in 0..8) p.rect(hx + 6f + i * 20f, by - hh + 9f, 8f, 5f, K.TEAL, 0.9f)
        for (i in 0..8) {
            val ax = hx + 18f + i * 18.5f
            Arch.pointedOpen(p, ax, by - 4f, 10f, 34f, K.DARK, 0.88f)
        }
        for (i in 0..3) p.rect(hx + 24f + i * 45f, by - hh + 20f, 4f, 10f, K.WIN, 0.9f)
        // the minarets: the Bride on the left, Jesus on the right, Qaitbay's at the front corner
        squareMinaret(p, bx - 112f, by, 24f, 142f)
        roundMinaret(p, bx + 118f, by, 14f, 150f)
        squareMinaret(p, bx + 74f, by - 4f, 20f, 104f)
        // the arcade of the courtyard in front: a low cream wall with a row of arches
        p.rect(bx - 156f, by - 2f, 312f, 22f, LS)
        p.rect(bx - 156f, by + 14f, 312f, 6f, LS_SH)
        p.rect(bx - 158f, by - 5f, 316f, 5f, K.TRIM)
        for (i in 0..11) Arch.pointedOpen(p, bx - 143f + i * 26f, by + 14f, 9f, 14f, K.DARK, 0.8f)
    }

    private val LEAD_FIX = Color.valueOf("#9ba6ac")
    private val LEAD_FIX_L = Color.valueOf("#c9d2d6")

    private fun squareMinaret(p: Painter, x: Float, base: Float, w: Float, h: Float) {
        p.rect(x - w / 2f, base - h, w, h, LS)
        p.rect(x + w * 0.12f, base - h, w * 0.38f, h, LS_SH)
        for (i in 1..2) p.rect(x - w / 2f - 2f, base - h * (0.3f + 0.25f * i), w + 4f, 4f, K.TRIM)
        Arch.pointedOpen(p, x - 1f, base - 6f, 6f, 20f, K.DARK, 0.85f)
        Arch.pointedOpen(p, x - 1f, base - h * 0.56f, 6f, 18f, K.DARK, 0.85f)
        p.rect(x - w / 2f - 3f, base - h - 4f, w + 6f, 7f, K.TRIM)
        p.rect(x - w * 0.34f, base - h - 4f - 20f, w * 0.68f, 20f, LS)
        for (k in -1..1) p.rect(x + k * w * 0.2f - 1f, base - h - 4f - 18f, 2.4f, 16f, K.DARK, 0.7f)
        Arch.cone(p, x, base - h - 24f, w * 0.9f, 22f, K.TEAL_D, K.TEAL_L)
        Arch.finial(p, x, base - h - 44f, 10f, true)
    }

    private fun roundMinaret(p: Painter, x: Float, base: Float, w: Float, h: Float) {
        p.rect(x - w / 2f - 4f, base - 40f, w + 8f, 40f, K.WASH)
        p.rect(x + 1f, base - 40f, w / 2f + 3f, 40f, K.WASH_SH)
        p.rect(x - w / 2f, base - h, w, h - 38f, K.WASH)
        p.rect(x + w * 0.1f, base - h, w * 0.4f, h - 38f, K.WASH_SH)
        for (i in 0..1) {
            val y = base - 40f - (h - 40f) * (0.45f + i * 0.4f)
            p.rrect(x - w * 0.95f, y, w * 1.9f, 5f, 2.5f, K.TRIM)
        }
        Arch.cone(p, x, base - h, w * 1.1f, 36f, LEAD_FIX, LEAD_FIX_L)
        Arch.finial(p, x, base - h - 35f, 12f, true)
    }

    /** The Dome of the Rock with the grey dome of Al-Aqsa behind it, on the stone platform with its cypresses. */
    fun domeOfTheRock(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 6f, 190f, 14f)
        // the platform
        p.rect(bx - 180f, by - 10f, 360f, 14f, LS)
        p.rect(bx - 180f, by - 2f, 360f, 6f, LS_SH)
        for (i in 0..8) Arch.roundOpen(p, bx - 168f + i * 42f, by + 4f, 9f, 8f, K.DARK, 0.5f)
        // Al-Aqsa behind and to the right: a long hall with a grey dome
        val ax = bx + 82f
        Arch.dome(p, ax + 18f, by - 70f, 26f, 28f, LEAD_FIX, LEAD_FIX_L)
        Arch.box(p, ax - 64f, by - 62f, 150f, 52f, K.LIME, K.LIME_SH, 40f)
        for (i in 0..6) Arch.pointedOpen(p, ax - 52f + i * 21f, by - 10f, 9f, 28f, K.DARK, 0.85f)
        p.rect(ax - 66f, by - 66f, 154f, 5f, K.TRIM)
        Arch.box(p, ax + 2f, by - 82f, 34f, 22f, K.LIME, K.LIME_SH, 10f)
        p.ellipse(ax + 19f, by - 82f, 24f, 24f, LEAD_FIX)
        p.ellipse(ax + 11f, by - 92f, 10f, 9f, LEAD_FIX_L, 0.6f)
        Arch.finial(p, ax + 19f, by - 104f, 10f, true, K.STONE_D)
        // the Dome of the Rock: the octagon with blue tiles over white marble, the golden dome on its drum
        val cx = bx - 46f
        val ow = 190f
        // the golden dome first: the drum and the walls are drawn over its lower half
        p.ellipse(cx, by - 114f, 50f, 66f, K.GOLDEN_D)
        p.ellipse(cx - 2f, by - 116f, 47f, 63f, K.GOLDEN)
        p.ellipse(cx - 18f, by - 148f, 16f, 24f, K.GOLDEN_L, 0.55f)
        Arch.finial(p, cx, by - 178f, 14f, true)
        // the octagon: a front face and two angled faces
        p.quad(cx - ow / 2f - 22f, by - 10f, cx - ow / 2f, by - 10f, cx - ow / 2f, by - 84f, cx - ow / 2f - 22f, by - 84f, K.MARBLE_SH, K.MARBLE_SH, K.MARBLE_SH, K.MARBLE_SH)
        p.quad(cx + ow / 2f, by - 10f, cx + ow / 2f + 22f, by - 10f, cx + ow / 2f + 22f, by - 84f, cx + ow / 2f, by - 84f, K.MARBLE_SH, K.MARBLE_SH, K.MARBLE_SH, K.MARBLE_SH)
        p.rect(cx - ow / 2f, by - 84f, ow, 74f, K.MARBLE)
        p.rect(cx - ow / 2f, by - 84f, ow, 34f, K.TILE_B)
        p.rect(cx - ow / 2f, by - 50f, ow, 3f, K.TILE_L)
        // the tiled upper wall: blind arches in rows
        for (i in 0..8) {
            val x = cx - ow / 2f + 12f + i * 21.2f
            Arch.pointedOpen(p, x, by - 52f, 12f, 28f, K.TILE_L, 0.95f)
            Arch.pointedOpen(p, x, by - 54f, 6f, 20f, K.WIN, 0.9f)
        }
        for (i in 0..8) {
            val x = cx - ow / 2f + 12f + i * 21.2f
            Arch.pointedOpen(p, x, by - 10f, 12f, 34f, K.TILE_B, 0.95f)
            Arch.pointedOpen(p, x, by - 11f, 7f, 28f, K.DARK, 0.85f)
        }
        p.rect(cx - ow / 2f - 3f, by - 88f, ow + 6f, 6f, K.TRIM)
        // the drum and the golden dome
        p.rect(cx - 52f, by - 118f, 104f, 34f, K.TILE_B)
        p.rect(cx + 26f, by - 118f, 26f, 34f, K.TILE_L, 0.35f)
        for (i in 0..5) Arch.pointedOpen(p, cx - 40f + i * 16f, by - 86f, 7f, 22f, K.TILE_L, 0.95f)
        p.rect(cx - 54f, by - 122f, 108f, 6f, K.TRIM)
        // cypresses and a small domed kiosk
        Arch.cypress(p, bx - 190f, by + 14f, 1.1f)
        Arch.cypress(p, bx - 170f, by + 18f, 0.9f)
        Arch.cypress(p, bx + 190f, by + 14f, 1.05f)
    }
}
