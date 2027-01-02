package com.pugroups.charara

import com.badlogic.gdx.graphics.Color

/** The landmarks of the Levant map: the island of Arwad, the Krak, Palmyra, the Umayyad mosque, the Dome of the Rock. */
internal object LandmarksSham {
    private val LS = Color.valueOf("#e4d9bd")
    private val LS_SH = Color.valueOf("#c3b595")
    private val PAL = Color.valueOf("#ecd3a8")
    private val PAL_SH = Color.valueOf("#cdb084")

    /** Arwad, the island off Tartus: a fort over the white houses of fishermen, with boats lying round it. */
    fun arwad(p: Painter, bx: Float, by: Float) {
        // the island in its foam
        p.ellipse(bx - 10f, by + 8f, 168f, 22f, K.SHALLOW_IN, 0.5f)
        p.ellipse(bx - 10f, by + 6f, 152f, 16f, K.FOAM, 0.6f)
        p.ellipse(bx - 10f, by + 3f, 140f, 12f, K.CLIFF_M)
        // houses in two rows, the far ones higher
        for (i in 0..8) { val x = bx - 138f + i * 29f; val h = 24f + (i * 7 % 4) * 5f
            p.rect(x, by - 12f - h, 25f, h, LS); p.rect(x + 17f, by - 12f - h, 8f, h, LS_SH); p.rect(x - 1f, by - 14f - h, 27f, 3.5f, K.STONE)
            Arch.window(p, x + 6f, by - h + 2f, 5f, 9f, K.DARK, false) }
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
        for (i in 0..7) { val x = bx - 142f + i * 35f; if (i == 4) continue; val h = 15f + (i * 5 % 3) * 5f
            p.rect(x, by - h, 30f, h, LS); p.rect(x + 21f, by - h, 9f, h, LS_SH); p.rect(x - 1f, by - h - 2f, 32f, 3.5f, K.STONE)
            p.rect(x + 7f, by - h + 6f, 6f, h - 6f, K.WOOD_D) }
        for ((dx, dy, d) in listOf(Triple(-150f, 15f, 1f), Triple(118f, 17f, -1f))) {
            val x = bx + dx; val y = by + dy
            p.quad(x - 20f, y - 7f, x + 20f, y - 7f, x + 12f, y + 3f, x - 12f, y + 3f, K.WOOD_D, K.WOOD_D, K.WOOD_D, K.WOOD_D)
            p.line(x, y - 7f, x, y - 42f, 2.2f, K.WOOD_D)
            p.quad(x + 2f * d, y - 41f, x + 20f * d, y - 13f, x + 2f * d, y - 11f, x + 2f * d, y - 11f, K.WHITE, K.STONE, K.WHITE, K.WHITE)
        }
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

    /** The Citadel of Aleppo: a steep mound faced with stone in its moat, walls and towers on top, the great gate tower at the end of a long bridge on arches. */
    fun aleppo(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 8f, 222f, 14f)
        p.ellipse(bx, by + 6f, 232f, 15f, K.RIVER_D)
        p.ellipse(bx, by + 3f, 222f, 11f, K.RIVER)
        val topY = by - 72f
        val ls = Color.valueOf("#d9ccae")
        // inside the walls: the minaret and the dome of a small mosque
        Minarets.mamluk(p, bx - 112f, topY - 30f, 22f, 118f, ls, LS_SH, K.TRIM, LEAD_FIX, LEAD_FIX_L)
        Arch.dome(p, bx - 6f, topY - 80f, 30f, 28f, LEAD_FIX, LEAD_FIX_L)
        Arch.finial(p, bx - 6f, topY - 106f, 12f, true)
        p.rect(bx - 30f, topY - 80f, 48f, 38f, ls)
        p.rect(bx - 2f, topY - 80f, 20f, 38f, LS_SH)
        p.rect(bx - 33f, topY - 82f, 54f, 4f, K.TRIM)
        for (wx in floatArrayOf(-22f, -8f, 6f)) Arch.window(p, bx + wx, topY - 72f, 5f, 12f, K.DARK, false)
        // the mound with its courses of stone
        p.quad(bx - 158f, topY, bx + 158f, topY, bx + 216f, by, bx - 216f, by, ls, ls, LS_SH, LS_SH)
        for (k in 1..5) {
            val y = topY + k * 12f
            val half = 158f + 58f * (k * 12f / 72f)
            p.line(bx - half, y, bx + half, y, 1f, LS_SH, 0.55f)
            var x = -half + (if (k % 2 == 0) 14f else 28f)
            while (x < half) { p.line(bx + x, y, bx + x, y + 12f, 1f, LS_SH, 0.35f); x += 28f }
        }
        // the curtain wall with its slits and merlons, and the towers
        p.rect(bx - 164f, topY - 44f, 328f, 44f, ls)
        p.rect(bx + 80f, topY - 44f, 84f, 44f, LS_SH, 0.7f)
        Arch.merlons(p, bx - 166f, topY - 44f, 332f, 22, 9f, ls, LS_SH)
        for (i in 0..12) Arch.window(p, bx - 150f + i * 25f, topY - 34f, 5f, 14f, K.DARK, false)
        for (tx in floatArrayOf(-178f, -66f)) {
            val h = if (tx < -100f) 90f else 74f
            p.rect(bx + tx - 24f, topY - h, 48f, h, ls)
            p.rect(bx + tx + 6f, topY - h, 18f, h, LS_SH)
            Arch.merlons(p, bx + tx - 27f, topY - h, 54f, 4, 10f, ls, LS_SH)
            Arch.window(p, bx + tx - 3f, topY - h + 22f, 7f, 18f, K.DARK, false)
        }
        // the great gate tower
        val gx = bx + 100f
        p.rect(gx - 38f, topY - 108f, 76f, 108f, ls)
        p.rect(gx + 12f, topY - 108f, 26f, 108f, LS_SH)
        p.rect(gx - 42f, topY - 112f, 84f, 8f, K.TRIM)
        for (i in 0..6) p.rect(gx - 36f + i * 11.5f, topY - 104f, 6f, 8f, LS_SH)
        Arch.merlons(p, gx - 42f, topY - 112f, 84f, 6, 11f, ls, LS_SH)
        Arch.pointedOpen(p, gx, topY + 4f, 30f, 56f, K.DARK, 0.92f)
        Arch.pointedOpen(p, gx, topY + 4f, 20f, 46f, K.WIN_GLOW, 0.25f)
        Arch.window(p, gx - 20f, topY - 86f, 7f, 18f, K.DARK, false)
        Arch.window(p, gx + 13f, topY - 86f, 7f, 18f, K.DARK, false)
        // the long bridge rising to the gate on seven arches
        val x0 = bx - 222f
        val x1 = gx - 4f
        val y0 = by - 14f
        val y1 = topY + 4f
        fun deckY(x: Float) = y0 + (x - x0) / (x1 - x0) * (y1 - y0)
        for (i in 0..6) {
            val xa = x0 + i * 40f
            val xb = xa + 40f
            val ya = deckY(xa)
            val yb = deckY(xb)
            p.poly(floatArrayOf(xa, ya, xb, yb, xb, by, xa, by), ls)
            val xm = (xa + xb) / 2f
            val hh = by - deckY(xm) - 14f
            if (hh > 20f) {
                Arch.roundOpen(p, xm, by, 26f, hh, Color.valueOf("#5e5340"))
                Arch.roundOpen(p, xm + 1.5f, by, 21f, hh - 4f, Color.valueOf("#463d2e"), 0.55f)
            }
            p.poly(floatArrayOf(xa, ya - 7f, xb, yb - 7f, xb, yb + 2f, xa, ya + 2f), LS_SH)
            p.line(xa, ya - 7f, xb, yb - 7f, 2f, K.TRIM)
        }
        p.rect(x0 - 6f, y0 - 10f, 10f, 22f, ls)
    }
}
