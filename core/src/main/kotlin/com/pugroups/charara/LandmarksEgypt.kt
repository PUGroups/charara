package com.pugroups.charara

import com.badlogic.gdx.graphics.Color

/** The landmarks of the Egypt map: Alexandria, Cairo of the mosques, the citadel, the pyramids. */
internal object LandmarksEgypt {
    private val STONE_W = Color.valueOf("#e9d6a8")
    private val STONE_W_SH = Color.valueOf("#cdb782")
    private val LEAD_DOME = Color.valueOf("#9da8ad")
    private val LEAD_DOME_L = Color.valueOf("#c7d0d4")

    /** The citadel of Qaitbay on the harbour of Alexandria, where the Pharos once stood: a keep, round towers and a sea wall. */
    fun qaitbay(p: Painter, bx: Float, by: Float) {
        // the rocks and the foam it stands in
        p.ellipse(bx, by + 6f, 150f, 22f, K.SHALLOW_IN, 0.55f)
        p.ellipse(bx, by + 4f, 138f, 16f, K.FOAM, 0.65f)
        p.ellipse(bx, by + 1f, 124f, 11f, K.SAND)
        // the keep behind
        val kx = bx; val kw = 76f; val kh = 126f
        Arch.box(p, kx - kw / 2f, by - kh - 40f, kw, kh, K.SANDST_L, K.SANDST, 20f)
        Arch.band(p, kx - kw / 2f - 4f, by - kh - 40f - 4f, kw + 8f, 8f, K.SANDST_L, K.SANDST_SH)
        Arch.merlons(p, kx - kw / 2f - 3f, by - kh - 40f - 4f, kw + 6f, 6, 10f, K.SANDST_L, K.SANDST)
        for (k in -1..1) Arch.pointedOpen(p, kx + k * 20f, by - kh - 40f + 52f, 10f, 28f, K.DARK, 0.85f)
        // a small domed mosque on its roof
        Arch.dome(p, kx + 8f, by - kh - 40f - 14f, 16f, 15f, K.WASH, K.WHITE)
        p.rect(kx - 8f, by - kh - 40f - 14f, 32f, 12f, K.WASH)
        Arch.squareMinaret(p, kx - 22f, by - kh - 40f - 6f, 11f, 30f, K.SANDST_L, K.SANDST, K.TRIM, false)
        Arch.finial(p, kx + 8f, by - kh - 40f - 28f, 9f, true)
        // the walls and the towers
        val wy = by - 56f
        Arch.box(p, bx - 116f, wy, 232f, 56f, K.SANDST, K.SANDST_SH, 50f)
        Arch.band(p, bx - 120f, wy - 4f, 240f, 7f, K.SANDST_L, K.SANDST_SH)
        Arch.merlons(p, bx - 118f, wy - 4f, 236f, 14, 9f, K.SANDST, K.SANDST_SH)
        for (i in 0..8) Arch.window(p, bx - 96f + i * 24f, wy + 14f, 6f, 16f, K.DARK, false)
        for (sx in floatArrayOf(-116f, 116f)) {
            val tw = 44f
            val tx = bx + sx
            p.rect(tx - tw / 2f, by - 96f, tw, 96f, K.SANDST_L)
            p.rect(tx + 4f, by - 96f, 18f, 96f, K.SANDST)
            Arch.band(p, tx - tw / 2f - 3f, by - 100f, tw + 6f, 7f, K.SANDST_L, K.SANDST_SH)
            Arch.merlons(p, tx - tw / 2f - 2f, by - 100f, tw + 4f, 4, 9f, K.SANDST_L, K.SANDST)
            Arch.window(p, tx - 3f, by - 70f, 7f, 18f, K.DARK, false)
        }
        Arch.pointedOpen(p, bx, by, 30f, 44f, K.DARK)
        p.rect(bx - 22f, by - 4f, 44f, 6f, K.SANDST_SH)
        // breakwater stones in the water
        for (i in 0..6) p.ellipse(bx - 150f + i * 50f, by + 14f + (i % 2) * 3f, 14f, 6f, K.ROCK, 0.95f)
    }

    /** The mosque of Ibn Tulun: the vast courtyard wall with its pointed arches and the minaret with the outer spiral stair. */
    fun ibnTulun(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 4f, 150f, 12f)
        // the wall of the courtyard
        val x0 = bx - 138f; val w = 214f; val h = 58f
        Arch.box(p, x0, by - h, w, h, K.SANDST, K.SANDST_SH, 56f)
        Arch.band(p, x0 - 2f, by - h - 3f, w + 4f, 6f, K.SANDST_L, K.SANDST_SH)
        // the paper-doll crest
        val n = 12
        val cw = (w + 2f) / n
        for (i in 0 until n) {
            val cx = x0 - 1f + (i + 0.5f) * cw
            p.rect(cx - cw * 0.32f, by - h - 15f, cw * 0.64f, 13f, K.SANDST_L)
            p.circle(cx, by - h - 15f, cw * 0.32f, K.SANDST_L)
            p.rrect(cx - 2f, by - h - 12f, 4f, 7f, 2f, K.SANDST_SH, 0.8f)
        }
        // the arcade
        for (i in 0..8) {
            val ax = x0 + 20f + i * 23.5f
            Arch.pointedOpen(p, ax, by - 5f, 15f, 34f, K.DARK, 0.9f)
            Arch.pointedOpen(p, ax, by - 7f, 9f, 28f, K.WIN, 0.45f)
            p.rrect(ax - 4f, by - h + 6f, 8f, 10f, 4f, K.SANDST_SH, 0.9f)
        }
        // the minaret with its spiral
        val mx = bx + 98f
        Arch.box(p, mx - 24f, by - 52f, 48f, 52f, K.SANDST_L, K.SANDST, 14f)
        Arch.pointedOpen(p, mx - 4f, by, 12f, 28f, K.DARK, 0.9f)
        Arch.band(p, mx - 27f, by - 56f, 54f, 6f, K.SANDST_L, K.SANDST_SH)
        val sy = by - 56f
        val sh = 76f
        p.rect(mx - 15f, sy - sh, 30f, sh, K.SANDST_L)
        p.rect(mx + 3f, sy - sh, 12f, sh, K.SANDST)
        // the ramp winds round the shaft
        for (i in 0..4) {
            val y = sy - 6f - i * 15f
            p.line(mx - 17f, y, mx + 17f, y - 11f, 6f, K.SANDST_SH)
            p.line(mx - 17f, y - 1.5f, mx + 17f, y - 12.5f, 2f, K.SANDST_L, 0.8f)
        }
        Arch.band(p, mx - 18f, sy - sh - 4f, 36f, 6f, K.SANDST_L, K.SANDST_SH)
        // the upper tiers
        val t2 = sy - sh - 4f
        Arch.dome(p, mx, t2 - 38f - 20f, 14f, 20f, K.WASH, K.WHITE)
        p.rect(mx - 11f, t2 - 38f, 22f, 36f, K.SANDST_L)
        p.rect(mx + 3f, t2 - 38f, 8f, 36f, K.SANDST)
        for (k in -1..1) Arch.pointedOpen(p, mx + k * 7f, t2 - 6f, 5f, 18f, K.DARK, 0.9f)
        p.rect(mx - 13f, t2 - 40f, 26f, 4f, K.SANDST_L)
        Arch.finial(p, mx, t2 - 38f - 36f, 12f, true)
        // a palm in the corner
        Props.palm(p, bx - 150f, by + 8f, 0.85f, 3)
    }

    /** Al-Azhar: the old university mosque of Cairo, a hall with a dome and three Mamluk minarets of different heights. */
    fun alAzhar(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 4f, 146f, 11f)
        val x0 = bx - 118f; val w = 236f; val h = 54f
        Arch.dome(p, bx + 6f, by - h - 18f, 34f, 34f, K.WASH, K.WHITE)
        Arch.box(p, x0, by - h, w, h, STONE_W, STONE_W_SH, 54f)
        Arch.band(p, x0 - 2f, by - h - 3f, w + 4f, 6f, K.WASH, STONE_W_SH)
        for (i in 0..8) p.rect(x0 + 2f + i * 26f, by - h - 11f, 14f, 9f, K.WASH)
        for (i in 0..7) {
            val ax = x0 + 21f + i * 27f
            Arch.pointedOpen(p, ax, by - 5f, 14f, 32f, K.DARK, 0.9f)
            p.rrect(ax - 4f, by - h + 6f, 8f, 12f, 4f, K.WIN, 0.85f)
        }
        // the drum and the ribbed dome above the hall
        Arch.box(p, bx - 26f, by - h - 22f, 64f, 22f, STONE_W, STONE_W_SH, 16f)
        for (k in 0..3) Arch.pointedOpen(p, bx - 15f + k * 14f, by - h - 2f, 7f, 16f, K.WIN, 0.9f)
        p.ellipse(bx + 6f, by - h - 22f, 34f, 28f, K.WASH)
        p.ellipse(bx - 6f, by - h - 30f, 14f, 12f, K.WHITE, 0.6f)
        for (k in -2..2) p.line(bx + 6f + k * 9f, by - h - 22f - 24f * (1f - (k * k) / 6f), bx + 6f + k * 13f, by - h - 22f, 1.6f, STONE_W_SH, 0.55f)
        Arch.finial(p, bx + 6f, by - h - 22f - 27f, 12f, true)
        // three minarets
        minaret(p, bx - 96f, by - h, 112f, 15f)
        minaret(p, bx - 54f, by - h, 70f, 14f)
        minaret(p, bx + 94f, by - h, 126f, 16f)
    }

    /** A Mamluk minaret: a square base, an octagonal shaft with two balconies, a pavilion and a small crowning bulb. */
    private fun minaret(p: Painter, x: Float, base: Float, h: Float, w: Float) {
        val b = 28f
        p.rect(x - w / 2f - 3f, base - b, w + 6f, b, K.SANDST_L)
        p.rect(x + w * 0.1f, base - b, w * 0.4f + 3f, b, K.SANDST)
        p.rect(x - w / 2f, base - h, w, h - b, K.SANDST_L)
        p.rect(x + w * 0.1f, base - h, w * 0.4f, h - b, K.SANDST)
        for (i in 0..1) {
            val y = base - b - (h - b) * (0.38f + i * 0.34f)
            p.rrect(x - w * 0.86f, y, w * 1.72f, 5f, 2.5f, K.SANDST_SH)
            p.rect(x - w * 0.86f, y - 5f, w * 1.72f, 2.5f, K.SANDST_L)
            for (k in 0..4) p.rect(x - w * 0.8f + k * w * 0.4f, y - 5f, 2f, 5f, K.SANDST_SH)
        }
        Arch.pointedOpen(p, x - 1f, base - b - 6f, 6f, 20f, K.DARK, 0.85f)
        // pavilion
        val py = base - h
        p.rect(x - w * 0.36f, py - 18f, w * 0.72f, 18f, K.SANDST_L)
        for (k in -1..1) p.rect(x + k * w * 0.2f - 1f, py - 18f, 2.4f, 18f, K.DARK, 0.7f)
        Arch.bulb(p, x, py - 18f, w * 0.78f, 26f, K.SANDST, K.SANDST_L)
        Arch.finial(p, x, py - 18f - 24f, 7f, true)
    }

    /** The Citadel of Saladin with the mosque of Muhammad Ali: a central dome, four half domes, two pencil minarets. */
    fun citadel(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 4f, 160f, 12f)
        // the fort wall below
        val wy = by - 44f
        Arch.box(p, bx - 140f, wy, 280f, 44f, K.SANDST, K.SANDST_SH, 70f)
        Arch.band(p, bx - 144f, wy - 4f, 288f, 7f, K.SANDST_L, K.SANDST_SH)
        Arch.merlons(p, bx - 142f, wy - 4f, 284f, 16, 9f, K.SANDST, K.SANDST_SH)
        for (i in 0..9) Arch.window(p, bx - 120f + i * 26.5f, wy + 12f, 6f, 16f, K.DARK, false)
        for (sx in floatArrayOf(-140f, 140f)) {
            p.rect(bx + sx - 17f, by - 78f, 34f, 78f, K.SANDST_L)
            p.rect(bx + sx + 3f, by - 78f, 14f, 78f, K.SANDST)
            Arch.merlons(p, bx + sx - 19f, by - 82f, 38f, 4, 8f, K.SANDST_L, K.SANDST)
        }
        // the mosque: domes first
        val my = wy - 4f
        val mh = 62f
        Arch.dome(p, bx, my - mh, 48f, 48f, LEAD_DOME, LEAD_DOME_L)
        for (sx in floatArrayOf(-52f, 52f)) Arch.dome(p, bx + sx, my - mh + 14f, 22f, 24f, LEAD_DOME, LEAD_DOME_L)
        for (sx in floatArrayOf(-26f, 26f)) Arch.dome(p, bx + sx, my - mh + 22f, 14f, 15f, LEAD_DOME, LEAD_DOME_L)
        // the alabaster walls
        Arch.box(p, bx - 80f, my - mh + 14f, 160f, mh - 14f, K.MARBLE, K.MARBLE_SH, 44f)
        Arch.box(p, bx - 54f, my - mh, 108f, 16f, K.MARBLE, K.MARBLE_SH, 30f)
        for (i in 0..5) Arch.pointedOpen(p, bx - 62f + i * 24.8f, my - 3f, 11f, 28f, K.TEAL_D, 0.9f)
        for (k in 0..4) Arch.pointedOpen(p, bx - 40f + k * 20f, my - mh + 12f, 8f, 14f, K.WIN, 0.9f)
        p.ellipse(bx, my - mh - 6f, 47f, 38f, LEAD_DOME)
        p.ellipse(bx - 13f, my - mh - 22f, 20f, 13f, LEAD_DOME_L, 0.55f)
        Arch.finial(p, bx, my - mh - 42f, 14f, true, K.GOLD)
        // two pencil minarets at the front corners
        for (sx in floatArrayOf(-78f, 78f)) {
            val mx = bx + sx
            p.rect(mx - 8f, my - 168f, 16f, 168f, K.MARBLE)
            p.rect(mx + 1f, my - 168f, 7f, 168f, K.MARBLE_SH)
            for (i in 0..1) {
                val y = my - 84f - i * 52f
                p.rrect(mx - 14f, y, 28f, 5f, 2.5f, K.MARBLE_SH)
                p.rrect(mx - 11f, y - 4f, 22f, 3f, 1.5f, K.MARBLE)
            }
            Arch.cone(p, mx, my - 168f, 20f, 38f, LEAD_DOME, LEAD_DOME_L)
            Arch.finial(p, mx, my - 168f - 37f, 12f, true)
        }
        // a pavilion of the fountain in the courtyard
        p.rect(bx - 15f, by - 14f, 30f, 12f, K.MARBLE)
        Arch.dome(p, bx, by - 14f, 18f, 12f, LEAD_DOME, LEAD_DOME_L)
        for (k in -1..1) p.rect(bx + k * 11f - 1f, by - 14f, 2.4f, 13f, K.MARBLE_SH)
    }

    /** The pyramids of Giza: three tombs of different sizes on the desert plateau. */
    fun pyramids(p: Painter, bx: Float, by: Float) {
        p.ellipse(bx, by + 4f, 230f, 22f, K.DUNE_SH, 0.5f)
        pyramid(p, bx - 122f, by, 132f, 88f)
        pyramid(p, bx + 112f, by + 2f, 150f, 104f)
        pyramid(p, bx - 4f, by + 6f, 214f, 150f)
        // small queens' pyramids and a mastaba in front
        pyramid(p, bx - 78f, by + 14f, 44f, 30f)
        pyramid(p, bx - 28f, by + 16f, 40f, 27f)
        p.rect(bx + 56f, by + 4f, 54f, 14f, K.SANDST_L)
        p.rect(bx + 56f, by + 4f, 54f, 4f, K.SANDST_SH, 0.8f)
        p.rect(bx + 100f, by + 4f, 10f, 14f, K.SANDST_SH)
    }

    private fun pyramid(p: Painter, cx: Float, base: Float, w: Float, h: Float) {
        p.ellipse(cx + w * 0.1f, base + 3f, w * 0.62f, 6f, K.BLACK, 0.14f)
        p.tri(cx - w / 2f, base, cx, base - h, cx + w * 0.12f, base, K.PYR)
        p.tri(cx, base - h, cx + w / 2f, base, cx + w * 0.12f, base, K.PYR_SH)
        p.tri(cx - w / 2f, base, cx - w * 0.12f, base, cx - w * 0.02f, base - h * 0.94f, K.PYR, K.PYR, K.WHITE, 0.0f)
        // the courses of stone, drawn as thin lines across the two faces
        val rows = (h / 11f).toInt()
        for (i in 1 until rows) {
            val t = i / rows.toFloat()
            val y = base - h * t
            val half = w / 2f * (1f - t)
            p.line(cx - half, y, cx + half, y, 1.1f, K.PYR_SH, 0.35f)
        }
        p.line(cx, base - h, cx + w * 0.12f, base, 1.4f, K.PYR_SH, 0.6f)
    }
}
