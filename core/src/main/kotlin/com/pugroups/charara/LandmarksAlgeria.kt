package com.pugroups.charara

import com.badlogic.gdx.graphics.Color

/** The landmarks of the Algeria map: the bay of Algiers, the Roman towns, Tlemcen, Constantine, the M'zab. */
internal object LandmarksAlgeria {
    private val RUST = Color.valueOf("#c98a5e")
    private val RUST_SH = Color.valueOf("#a86c45")
    private val RUST_L = Color.valueOf("#dca67c")
    private val GREY_DOME = Color.valueOf("#aab9c0")
    private val GREY_DOME_L = Color.valueOf("#d2dde2")
    private val GLASS = Color.valueOf("#5fb0b6")
    private val BAND = Color.valueOf("#9aa3a6")

    /** The Casbah of Algiers: white houses piled on the hill above the bay, a domed shrine and the old mosque tower. */
    fun casbah(p: Painter, bx: Float, by: Float) {
        p.ellipse(bx, by + 4f, 150f, 20f, K.GRASS_D, 0.7f)
        p.groundShadow(bx, by + 5f, 140f, 12f, 0.16f)
        val rows = 6
        val win = arrayOf(K.BLUE_DOOR, K.TEAL, K.BLUE_L)
        for (r in rows - 1 downTo 0) {
            val y = by - r * 21f
            val n = 8 - r
            val total = n * 31f
            for (i in 0 until n) {
                val jit = ((i * 7 + r * 13) % 9) - 4f
                val hh = 22f + ((i * 5 + r * 3) % 4) * 4f
                val x = bx - total / 2f + i * 31f + jit * 0.6f
                p.rect(x, y - hh, 29f, hh, if ((i + r) % 3 == 0) K.WASH_SH else K.WASH)
                p.rect(x + 20f, y - hh, 9f, hh, K.WASH_SH)
                p.rect(x - 1.5f, y - hh - 3f, 32f, 4f, K.WASH_SH)
                val wc = win[(i + r) % win.size]
                if ((i + r) % 2 == 0) Arch.roundOpen(p, x + 9f, y, 8f, 15f, wc) else p.rrect(x + 7f, y - hh + 6f, 8f, 9f, 3f, wc)
                if ((i * 3 + r) % 4 == 0) p.rrect(x + 21f, y - hh + 8f, 5f, 8f, 2f, wc, 0.9f)
            }
        }
        // a domed shrine and a mosque tower at the top
        val ty = by - rows * 21f + 8f
        Arch.dome(p, bx - 44f, ty - 18f, 15f, 16f, K.WASH, K.WHITE)
        p.rect(bx - 56f, ty - 18f, 24f, 18f, K.WASH)
        p.rect(bx - 40f, ty - 18f, 8f, 18f, K.WASH_SH)
        Arch.roundOpen(p, bx - 48f, ty, 8f, 12f, K.WIN)
        Arch.squareMinaret(p, bx + 38f, ty + 4f, 20f, 70f, K.WASH, K.WASH_SH, K.TRIM, false)
        Arch.roundOpen(p, bx + 38f, ty - 22f, 7f, 16f, K.WIN)
        Arch.finial(p, bx + 38f, ty - 76f, 10f, true)
        // palms at the sides
        Props.palm(p, bx - 138f, by + 8f, 0.8f, 2)
        Props.palm(p, bx + 142f, by + 10f, 0.9f, 5)
    }

    /** The Great Mosque of Algiers on the seafront: the wide hall, the grey dome and the very tall minaret. */
    fun greatMosque(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 4f, 150f, 12f)
        // the hall
        val hx = bx - 128f; val hw = 210f; val hh = 56f
        // domes before the walls that carry them
        Arch.dome(p, bx - 24f, by - hh, 52f, 46f, GREY_DOME, GREY_DOME_L)
        for (sx in floatArrayOf(-112f, 62f)) Arch.dome(p, bx + sx + 6f, by - hh, 16f, 14f, GREY_DOME, GREY_DOME_L)
        Arch.box(p, hx, by - hh, hw, hh, K.WASH, K.WASH_SH, 52f)
        p.rect(hx, by - 9f, hw, 9f, K.STONE_D)
        for (i in 0..7) {
            val x = hx + 18f + i * 25.5f
            Arch.pointedOpen(p, x, by - 10f, 12f, 34f, K.TEAL_D, 0.9f)
            Arch.pointedOpen(p, x, by - 12f, 7f, 26f, GLASS, 0.9f)
        }
        Arch.band(p, hx - 2f, by - hh - 3f, hw + 4f, 6f, K.STONE, BAND)
        // the drum under the great dome
        Arch.box(p, bx - 52f, by - hh - 24f, 56f, 24f, K.WASH, K.WASH_SH, 14f)
        for (k in 0..3) Arch.roundOpen(p, bx - 42f + k * 13f, by - hh - 2f, 7f, 16f, K.TEAL_D)
        p.ellipse(bx - 24f, by - hh - 24f - 12f, 46f, 20f, GREY_DOME, 1f)
        p.ellipse(bx - 35f, by - hh - 24f - 20f, 22f, 10f, GREY_DOME_L, 0.5f)
        Arch.finial(p, bx - 24f, by - hh - 24f - 30f, 14f, true, K.STONE_D)
        // the minaret: a tall shaft with dark bands, a glass lantern, a pyramid cap
        val mx = bx + 112f
        Arch.box(p, mx - 21f, by - 70f, 42f, 70f, K.WASH, K.WASH_SH, 12f)
        Arch.pointedOpen(p, mx - 4f, by - 4f, 12f, 30f, K.TEAL_D)
        val sh = 204f
        p.rect(mx - 14f, by - 70f - sh, 28f, sh, K.WASH)
        p.rect(mx + 3f, by - 70f - sh, 11f, sh, K.WASH_SH)
        for (i in 0..4) p.rect(mx - 16f, by - 70f - 22f - i * 42f, 32f, 6f, BAND)
        for (i in 0..4) Arch.window(p, mx - 3f, by - 70f - 46f - i * 42f, 6f, 16f, K.WIN, false)
        val ly = by - 70f - sh
        p.rect(mx - 11f, ly - 34f, 22f, 34f, GLASS)
        p.rect(mx + 2f, ly - 34f, 9f, 34f, K.TEAL_D)
        for (i in 0..2) p.rect(mx - 12f, ly - 34f + i * 11f, 24f, 3f, BAND)
        p.rect(mx - 15f, ly - 38f, 30f, 6f, BAND)
        Arch.cone(p, mx, ly - 36f, 22f, 22f, K.STONE_D, K.STONE)
        Arch.finial(p, mx, ly - 56f, 14f, true)
    }

    /** The arch of Trajan at Timgad and the columns that still stand around it. */
    fun timgad(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 4f, 150f, 11f)
        // loose columns of the colonnade
        val hs = floatArrayOf(62f, 50f, 36f, 58f)
        for ((i, h) in hs.withIndex()) {
            val cx = bx - 142f + i * 21f
            Arch.column(p, cx, by + 3f, h, 8f, K.SANDST_L, K.SANDST_SH)
        }
        for ((i, h) in floatArrayOf(54f, 30f).withIndex()) Arch.column(p, bx + 112f + i * 24f, by + 5f, h, 8f, K.SANDST_L, K.SANDST_SH)
        // the arch
        val aw = 128f; val ah = 92f
        val x0 = bx - aw / 2f
        Arch.box(p, x0, by - ah, aw, ah, K.SANDST, K.SANDST_SH, 30f)
        p.rect(x0 - 4f, by - 6f, aw + 8f, 6f, K.SANDST_SH)
        Arch.roundOpen(p, bx, by - 6f, 40f, 70f, K.DARK)
        Arch.roundOpen(p, bx, by - 6f, 28f, 58f, K.WIN, 0.5f)
        for (sx in floatArrayOf(-48f, 48f)) {
            Arch.roundOpen(p, bx + sx, by - 6f, 16f, 40f, K.DARK)
            // a niche above each side door
            p.rrect(bx + sx - 6f, by - ah + 12f, 12f, 20f, 6f, K.SANDST_SH, 0.9f)
        }
        for (cx in floatArrayOf(-27f, -26f + 52f, -68f, 68f)) {
            Arch.column(p, bx + cx, by - 6f, 66f, 8f, K.SANDST_L, K.SANDST_SH)
        }
        Arch.band(p, x0 - 6f, by - ah - 10f, aw + 12f, 11f, K.SANDST_L, K.SANDST_SH)
        // the attic, broken at the right
        Arch.box(p, bx - 46f, by - ah - 10f - 28f, 70f, 28f, K.SANDST_L, K.SANDST, 18f)
        for (i in 0..2) p.line(bx - 34f, by - ah - 10f - 8f - i * 7f, bx + 10f, by - ah - 10f - 8f - i * 7f, 1.6f, K.SANDST_SH, 0.8f)
        p.tri(bx + 24f, by - ah - 10f - 28f, bx + 24f, by - ah - 10f, bx + 8f, by - ah - 10f - 28f, K.SANDST)
        p.tri(bx + 24f, by - ah - 10f - 28f, bx + 36f, by - ah - 10f - 14f, bx + 24f, by - ah - 10f - 10f, K.SANDST_L)
        p.tri(bx + 58f, by - ah - 10f, bx + 40f, by - ah - 10f - 11f, bx + 40f, by - ah - 10f, K.SANDST_L)
        // fallen blocks
        for (i in 0..5) p.rect(bx - 90f + i * 36f + (i % 2) * 8f, by - 3f + (i % 3) * 3f, 14f, 8f, if (i % 2 == 0) K.SANDST_L else K.SANDST_SH)
    }

    /** The Mansourah minaret at Tlemcen, what is left of the great Marinid mosque: a tall rammed-earth tower and a gate in the wall. */
    fun mansourah(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 4f, 130f, 10f)
        // the wall with the gate
        Arch.box(p, bx - 150f, by - 62f, 150f, 62f, RUST, RUST_SH, 40f)
        for (i in 0..8) p.tri(bx - 150f + i * 16.5f, by - 62f, bx - 150f + (i + 1) * 16.5f, by - 62f, bx - 150f + (i + 0.5f) * 16.5f, by - 74f, RUST_L)
        Arch.horseshoe(p, bx - 80f, by, 38f, 52f, K.DARK)
        Arch.voussoirs(p, bx - 80f, by, 38f, 52f, RUST_L, RUST_SH, 4f)
        for (sx in floatArrayOf(-128f, -28f)) Arch.horseshoe(p, bx + sx, by - 10f, 12f, 28f, RUST_SH, 0.8f)
        // the tower
        val tx = bx + 52f; val tw = 54f; val th = 178f
        Arch.box(p, tx - tw / 2f, by - th, tw, th, RUST, RUST_SH, 16f)
        // the broken crown
        val tp = by - th
        p.tri(tx - tw / 2f, tp, tx - tw / 2f + 18f, tp, tx - tw / 2f + 8f, tp - 14f, RUST)
        p.tri(tx - 6f, tp, tx + 14f, tp, tx + 4f, tp - 22f, RUST)
        p.tri(tx + 14f, tp, tx + tw / 2f, tp, tx + 24f, tp - 8f, RUST_SH)
        // the panels
        p.rect(tx - tw / 2f + 5f, tp + 10f, tw - 10f, 86f, RUST_SH, 0.3f)
        Arch.sebka(p, tx - tw / 2f + 8f, tp + 14f, tw - 16f, 44f, RUST_SH, 0.8f)
        for (k in -1..1) {
            Arch.horseshoe(p, tx + k * 14f, tp + 94f, 11f, 30f, RUST_SH, 0.85f)
            Arch.horseshoe(p, tx + k * 14f, tp + 94f, 6f, 20f, K.DARK, 0.75f)
        }
        p.rect(tx - tw / 2f - 2f, tp + 100f, tw + 4f, 5f, RUST_L)
        for (yy in floatArrayOf(by - 90f, by - 50f, by - 14f)) Arch.horseshoe(p, tx - 6f, yy + 18f, 8f, 24f, K.DARK, 0.9f)
        // the stumps of the columns of the lost mosque
        for ((i, h) in floatArrayOf(18f, 30f, 12f).withIndex()) Arch.column(p, bx - 20f + i * 20f, by + 8f, h, 7f, RUST_L, RUST_SH)
    }

    /** Constantine, the city of bridges: the two cliffs of the gorge, the suspension bridge between them and houses along the edge. */
    fun constantine(p: Painter, bx: Float, by: Float) {
        // the gorge and the river far below
        p.ellipse(bx, by + 4f, 120f, 14f, K.WATER_SHADOW, 0.3f)
        p.rect(bx - 70f, by - 70f, 140f, 74f, K.RIVER_D, 0.35f)
        p.ellipse(bx, by + 2f, 70f, 8f, K.RIVER, 0.9f)
        // the cliffs
        val left = floatArrayOf(bx - 168f, by, bx - 164f, by - 96f, bx - 128f, by - 112f, bx - 78f, by - 112f, bx - 66f, by - 84f, bx - 58f, by - 40f, bx - 66f, by)
        val right = floatArrayOf(bx + 66f, by, bx + 58f, by - 46f, bx + 68f, by - 92f, bx + 80f, by - 112f, bx + 132f, by - 112f, bx + 170f, by - 94f, bx + 170f, by)
        p.poly(left, K.CLIFF_D); p.poly(right, K.CLIFF_D)
        p.poly(floatArrayOf(bx - 160f, by, bx - 158f, by - 92f, bx - 126f, by - 108f, bx - 88f, by - 108f, bx - 76f, by - 80f, bx - 74f, by - 30f, bx - 82f, by), K.CLIFF_M)
        p.poly(floatArrayOf(bx + 76f, by, bx + 74f, by - 44f, bx + 82f, by - 88f, bx + 92f, by - 108f, bx + 130f, by - 108f, bx + 162f, by - 92f, bx + 162f, by), K.CLIFF_M)
        for (i in 0..4) { p.line(bx - 150f + i * 14f, by - 6f, bx - 146f + i * 14f, by - 70f - (i % 2) * 10f, 2f, K.CLIFF_D, 0.5f) }
        for (i in 0..4) { p.line(bx + 84f + i * 14f, by - 6f, bx + 88f + i * 14f, by - 70f - (i % 2) * 10f, 2f, K.CLIFF_D, 0.5f) }
        // the town on the cliff tops
        val cols = arrayOf(K.WASH, K.OCHRE_L, K.WASH, K.PINK)
        for (i in 0..5) {
            val x = bx - 160f + i * 14f
            val h = 20f + (i * 7 % 5) * 4f
            p.rect(x, by - 108f - h + 3f, 13f, h, cols[i % 4]); p.rect(x + 9f, by - 108f - h + 3f, 4f, h, K.WASH_SH)
            p.rect(x - 1f, by - 108f - h + 1f, 15f, 3f, K.RED_ROOF)
        }
        for (i in 0..6) {
            val x = bx + 96f + i * 12f
            val h = 18f + (i * 5 % 4) * 5f
            p.rect(x, by - 108f - h + 3f, 11f, h, cols[(i + 1) % 4]); p.rect(x + 8f, by - 108f - h + 3f, 3f, h, K.WASH_SH)
            p.rect(x - 1f, by - 108f - h + 1f, 13f, 3f, K.RED_ROOF)
        }
        // the suspension bridge of Sidi M'Cid
        val dy = by - 112f
        for (sx in floatArrayOf(-80f, 84f)) {
            p.rect(bx + sx - 7f, dy - 62f, 14f, 66f, K.STONE_D)
            p.rect(bx + sx + 1f, dy - 62f, 6f, 66f, K.STONE)
            p.rrect(bx + sx - 9f, dy - 66f, 18f, 8f, 3f, K.STONE_D)
            Arch.pointedOpen(p, bx + sx, dy + 2f, 7f, 22f, K.DARK, 0.8f)
        }
        // the cables hang in a curve from tower to tower, the hangers drop to the deck
        var px = bx - 80f; var py = dy - 62f
        for (i in 1..16) {
            val t = i / 16f
            val x = bx - 80f + 164f * t
            val y = dy - 62f + 46f * 4f * t * (1f - t)
            p.line(px, py, x, y, 3f, K.DARK)
            if (i % 2 == 0 && i < 16) p.line(x, y, x, dy, 1.4f, K.STONE_D)
            px = x; py = y
        }
        p.rect(bx - 94f, dy - 1f, 190f, 7f, K.STONE_D)
        p.rect(bx - 94f, dy - 1f, 190f, 3f, K.STONE)
    }

    /** A town of the M'zab (Ghardaia): a pyramid of coloured houses climbing to the mosque and its tapering minaret, in a palm grove. */
    fun mzab(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 6f, 170f, 16f, 0.18f)
        val pal = arrayOf(Color.valueOf("#eab38e"), Color.valueOf("#f2d3a8"), Color.valueOf("#f8e8cc"), Color.valueOf("#d9bf98"), Color.valueOf("#e6a98a"), Color.valueOf("#c4dce4"))
        val shs = arrayOf(Color.valueOf("#c98f6c"), Color.valueOf("#d3b080"), Color.valueOf("#d9c8a6"), Color.valueOf("#b99d78"), Color.valueOf("#c78767"), Color.valueOf("#9fbcc6"))
        val rows = 8
        // the hill
        p.ellipse(bx, by - 18f, 158f, 32f, K.DUNE_SH, 0.65f)
        for (r in rows - 1 downTo 0) {
            val y = by - r * 17f
            val n = 12 - r + (if (r > 5) -1 else 0)
            val total = n * 25f
            for (i in 0 until n) {
                val k = (i * 5 + r * 3) % pal.size
                val x = bx - total / 2f + i * 25f + ((i * 3 + r) % 5) - 2f
                val hh = 17f + ((i * 7 + r * 5) % 4) * 3f
                p.rect(x, y - hh, 24f, hh, pal[k])
                p.rect(x + 16f, y - hh, 8f, hh, shs[k])
                p.rect(x - 1f, y - hh - 2f, 26f, 3f, shs[k])
                if ((i + r) % 2 == 0) Arch.roundOpen(p, x + 8f, y, 6f, 10f, K.DARK, 0.85f) else p.rect(x + 6f, y - hh + 5f, 5f, 5f, K.DARK, 0.75f)
            }
        }
        // the mosque on top, the minaret rising from it
        val my = by - rows * 17f + 6f
        p.rect(bx - 22f, my - 26f, 44f, 26f, K.OCHRE_L)
        p.rect(bx + 8f, my - 26f, 14f, 26f, K.OCHRE)
        Arch.roundOpen(p, bx - 6f, my, 9f, 14f, K.DARK, 0.85f)
        val base = my - 26f
        val h = 118f
        p.quad(bx - 17f, base, bx + 17f, base, bx + 7f, base - h, bx - 7f, base - h, K.OCHRE_L, K.OCHRE, K.OCHRE, K.OCHRE_L)
        p.quad(bx + 2f, base, bx + 17f, base, bx + 7f, base - h, bx + 1f, base - h, K.OCHRE, K.OCHRE_SH, K.OCHRE_SH, K.OCHRE)
        for (i in 1..4) { val yy = base - h * i / 5.2f; val ww = 17f - 10f * (i / 5.2f); p.rect(bx - ww - 2f, yy, ww * 2f + 4f, 4f, K.OCHRE_L) }
        Arch.window(p, bx - 1f, base - 40f, 6f, 16f, K.DARK, false)
        Arch.window(p, bx - 1f, base - 80f, 5f, 14f, K.DARK, false)
        // the horns at the top and the cap
        for (sx in floatArrayOf(-9f, 9f)) p.tri(bx + sx - 3f, base - h, bx + sx + 3f, base - h, bx + sx * 1.15f, base - h - 12f, K.OCHRE_SH)
        p.tri(bx - 6f, base - h, bx + 6f, base - h, bx, base - h - 18f, K.OCHRE_L)
        p.line(bx, base - h - 16f, bx, base - h - 30f, 2.4f, K.GOLD_D)
        p.circle(bx, base - h - 32f, 3.6f, K.GOLD_D)
        // the oasis around
        Props.palm(p, bx - 166f, by + 10f, 0.95f, 1)
        Props.palm(p, bx - 140f, by + 18f, 0.8f, 4)
        Props.palm(p, bx + 150f, by + 14f, 1.0f, 2)
        Props.palm(p, bx + 174f, by + 8f, 0.85f, 6)
    }
}
