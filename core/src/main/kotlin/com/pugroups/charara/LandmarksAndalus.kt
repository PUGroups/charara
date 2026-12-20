package com.pugroups.charara

/** The landmarks of the Andalus map (Seville, Cordoba, Granada). Each is drawn with its base centre at (bx, by). */
internal object LandmarksAndalus {
    /** The Golden Tower on the river at Seville: three tiers of a twelve-sided tower, the top with a golden cupola. */
    fun torreDelOro(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 3f, 58f, 9f)
        val w1 = 78f; val h1 = 62f
        val w2 = 56f; val h2 = 50f
        val w3 = 36f; val h3 = 36f
        val y1 = by - h1
        val y2 = y1 - 6f - h2
        val y3 = y2 - 6f - h3
        // the cupola first: the top tier covers its lower half
        Arch.dome(p, bx, y3, 23f, 24f, K.GOLDEN_D, K.GOLDEN_L)
        p.ellipse(bx, y3 - 12f, 17f, 10f, K.GOLDEN, 0.9f)
        Arch.finial(p, bx, y3 - 22f, 12f, false)
        // top tier: a round turret
        p.rect(bx - w3 / 2f, y3, w3, h3, K.OCHRE_L)
        p.rect(bx + w3 * 0.1f, y3, w3 * 0.4f, h3, K.OCHRE)
        Arch.window(p, bx, y3 + 8f, 9f, 18f)
        Arch.band(p, bx - w3 / 2f - 3f, y3 - 3f, w3 + 6f, 6f, K.SANDST_L, K.SANDST_SH)
        // middle tier
        Arch.box(p, bx - w2 / 2f, y2, w2, h2, K.SANDST_L, K.SANDST)
        Arch.window(p, bx - 13f, y2 + 12f, 9f, 22f); Arch.window(p, bx + 13f, y2 + 12f, 9f, 22f)
        Arch.band(p, bx - w2 / 2f - 4f, y2 - 4f, w2 + 8f, 7f, K.SANDST_L, K.SANDST_SH)
        Arch.merlons(p, bx - w2 / 2f - 3f, y2 - 4f, w2 + 6f, 5, 8f, K.SANDST_L, K.SANDST)
        // lower tier
        Arch.box(p, bx - w1 / 2f, y1, w1, h1, K.SANDST, K.SANDST_SH)
        Arch.band(p, bx - w1 / 2f - 4f, y1 - 5f, w1 + 8f, 8f, K.SANDST_L, K.SANDST_SH)
        Arch.merlons(p, bx - w1 / 2f - 3f, y1 - 5f, w1 + 6f, 6, 9f, K.SANDST, K.SANDST_SH)
        Arch.window(p, bx - 26f, y1 + 14f, 9f, 24f); Arch.window(p, bx + 26f, y1 + 14f, 9f, 24f)
        Arch.horseshoe(p, bx, by, 22f, 34f, K.DARK)
        p.rect(bx - w1 / 2f, by - 7f, w1, 7f, K.SANDST_SH, 0.7f)
    }

    /** The Giralda of Seville: the Almohad minaret with its lozenge panels and the later belfry. */
    fun giralda(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 3f, 46f, 8f)
        val w = 54f; val h = 168f
        val top = by - h
        // the old shaft
        Arch.box(p, bx - w / 2f, top, w, h, K.OCHRE, K.OCHRE_SH, 16f)
        // the panelled upper part: three bands of lozenges between plain pilasters
        val py = top + 14f
        val ph = 84f
        p.rect(bx - w / 2f + 5f, py, w - 10f, ph, K.OCHRE_SH, 0.28f)
        Arch.sebka(p, bx - w / 2f + 7f, py + 3f, w - 14f, 36f, K.OCHRE_SH, 0.75f)
        for (k in -1..1) {
            Arch.roundOpen(p, bx + k * 14f, py + ph - 6f, 10f, 28f, K.OCHRE_SH, 0.85f)
            Arch.roundOpen(p, bx + k * 14f, py + ph - 8f, 5f, 16f, K.WIN)
        }
        p.rect(bx - w / 2f, py + ph + 4f, w, 4f, K.TRIM)
        // slit windows lower down
        for (yy in floatArrayOf(by - 120f, by - 74f, by - 28f)) Arch.window(p, bx - 6f, yy, 6f, 18f, K.WIN, false)
        // the belfry of the 16th century
        val bw = 46f
        val b0 = top
        Arch.band(p, bx - w / 2f - 3f, b0 - 4f, w + 6f, 8f, K.TRIM, K.OCHRE_SH)
        Arch.box(p, bx - bw / 2f, b0 - 4f - 38f, bw, 38f, K.OCHRE_L, K.OCHRE, 12f)
        for (k in -1..1) Arch.roundOpen(p, bx + k * 13f, b0 - 8f, 10f, 26f, K.WIN)
        for (i in 0..7) p.rect(bx - bw / 2f - 2f + i * 6.4f, b0 - 4f - 38f - 9f, 3.4f, 9f, K.OCHRE_L)
        p.rect(bx - bw / 2f - 3f, b0 - 4f - 38f - 2f, bw + 6f, 4f, K.TRIM)
        val t2 = b0 - 4f - 38f - 3f
        Arch.box(p, bx - 17f, t2 - 24f, 34f, 24f, K.OCHRE_L, K.OCHRE, 9f)
        Arch.roundOpen(p, bx, t2 - 2f, 11f, 18f, K.WIN)
        Arch.band(p, bx - 20f, t2 - 27f, 40f, 5f, K.TRIM)
        val t3 = t2 - 27f
        Arch.dome(p, bx, t3 - 14f, 11f, 14f, K.OCHRE_SH, K.OCHRE_L)
        Arch.box(p, bx - 10f, t3 - 14f, 20f, 14f, K.OCHRE_L, K.OCHRE, 6f)
        Arch.finial(p, bx, t3 - 24f, 14f, false)
    }

    /** The Mosque-Cathedral of Cordoba: the long ochre wall with its horseshoe gate, the red and white arches, the bell tower. */
    fun mezquita(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 4f, 150f, 13f)
        val x0 = bx - 128f; val w = 250f; val h = 66f
        // the roof of the great hall rises behind the wall
        p.quad(bx - 96f, by - h - 4f, bx + 70f, by - h - 4f, bx + 56f, by - h - 30f, bx - 82f, by - h - 30f, K.RED_ROOF_L, K.RED_ROOF_L, K.RED_ROOF, K.RED_ROOF)
        for (i in 0..9) p.line(bx - 90f + i * 16f, by - h - 4f, bx - 78f + i * 14f, by - h - 30f, 1.6f, K.RED_ROOF, 0.55f)
        // the long wall
        Arch.box(p, x0, by - h, w, h, K.OCHRE, K.OCHRE_SH, 56f)
        Arch.band(p, x0 - 3f, by - h - 4f, w + 6f, 7f, K.OCHRE_L, K.OCHRE_SH)
        // stepped teeth along the top
        val n = 17
        val tw = (w + 4f) / n
        for (i in 0 until n) p.tri(x0 - 2f + i * tw, by - h - 4f, x0 - 2f + (i + 1) * tw, by - h - 4f, x0 - 2f + (i + 0.5f) * tw, by - h - 15f, K.OCHRE_L)
        // blind arches and buttresses
        for (k in intArrayOf(-3, -2, -1, 1, 2, 3)) {
            val ax = bx + k * 36f - (if (k > 0) 6f else 0f)
            Arch.horseshoe(p, ax, by - 6f, 22f, 40f, K.OCHRE_SH, 0.9f)
            Arch.horseshoe(p, ax, by - 6f, 15f, 32f, K.DARK, 0.85f)
            p.rect(ax - 16f, by - h + 2f, 3f, h - 8f, K.OCHRE_L, 0.55f)
        }
        // the great gate
        p.rect(bx - 31f, by - h + 6f, 62f, h - 6f, K.OCHRE_L)
        Arch.voussoirs(p, bx, by, 40f, 60f, K.RED_ROOF, K.CREAM, 7f)
        Arch.horseshoe(p, bx, by, 40f, 58f, K.DARK)
        Arch.horseshoe(p, bx, by, 28f, 44f, K.WIN, 0.55f)
        p.rect(bx - 31f, by - h + 6f, 62f, 4f, K.TRIM)
        // the bell tower on the right
        val tx = bx + 100f; val tw2 = 40f; val th = 138f
        Arch.box(p, tx - tw2 / 2f, by - th, tw2, th, K.OCHRE, K.OCHRE_SH, 12f)
        Arch.band(p, tx - tw2 / 2f - 3f, by - th * 0.6f, tw2 + 6f, 5f, K.TRIM)
        Arch.window(p, tx - 4f, by - th + 18f, 7f, 20f, K.WIN, false)
        Arch.window(p, tx - 4f, by - th * 0.6f + 16f, 7f, 20f, K.WIN, false)
        Arch.band(p, tx - tw2 / 2f - 3f, by - th - 3f, tw2 + 6f, 7f, K.OCHRE_L, K.OCHRE_SH)
        val bh = 34f
        Arch.box(p, tx - 15f, by - th - 3f - bh, 30f, bh, K.OCHRE_L, K.OCHRE, 9f)
        Arch.roundOpen(p, tx, by - th - 6f, 14f, 24f, K.WIN)
        Arch.band(p, tx - 18f, by - th - 6f - bh, 36f, 5f, K.TRIM)
        Arch.cone(p, tx, by - th - 3f - bh - 5f, 34f, 24f, K.RED_ROOF, K.RED_ROOF_L)
        Arch.finial(p, tx, by - th - 3f - bh - 29f, 12f, false)
        // the courtyard of orange trees in front
        for (i in 0..5) {
            val ox = bx - 112f + i * 40f
            Arch.tree(p, ox, by + 20f, 0.5f, K.LEAF, K.LEAF_L, K.LEAF_D)
            p.circle(ox - 4f, by + 20f - 24f, 2.2f, K.ORANGE); p.circle(ox + 5f, by + 20f - 19f, 2.2f, K.ORANGE); p.circle(ox - 1f, by + 20f - 31f, 2.2f, K.ORANGE)
        }
    }

    /** The Alhambra: the red fortress above Granada, with the Comares tower, the Court of the Lions arcade and the cypresses. */
    fun alhambra(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 5f, 168f, 14f)
        Arch.cypress(p, bx - 168f, by + 6f, 1.15f)
        Arch.cypress(p, bx - 148f, by + 12f, 0.9f)
        Arch.cypress(p, bx + 170f, by + 8f, 1.1f)
        // the long wall at the back with its towers
        Arch.box(p, bx - 150f, by - 74f, 300f, 74f, K.ALH, K.ALH_SH, 70f)
        Arch.merlons(p, bx - 152f, by - 74f, 304f, 16, 10f, K.ALH, K.ALH_SH)
        // the left tower
        Arch.box(p, bx - 150f, by - 116f, 46f, 116f, K.ALH_L, K.ALH, 14f)
        Arch.merlons(p, bx - 152f, by - 116f, 50f, 4, 10f, K.ALH_L, K.ALH)
        Arch.horseshoe(p, bx - 127f, by - 60f, 12f, 26f, K.DARK)
        Arch.window(p, bx - 130f, by - 100f, 8f, 18f, K.WIN, false)
        // the right tower with the Gate of Justice
        Arch.box(p, bx + 100f, by - 104f, 52f, 104f, K.ALH_L, K.ALH, 16f)
        Arch.merlons(p, bx + 98f, by - 104f, 56f, 4, 10f, K.ALH_L, K.ALH)
        p.rect(bx + 112f, by - 62f, 28f, 62f, K.ALH_SH)
        Arch.horseshoe(p, bx + 126f, by, 24f, 54f, K.DARK)
        Arch.voussoirs(p, bx + 126f, by, 24f, 54f, K.CREAM, K.ALH_SH, 4f)
        Arch.window(p, bx + 126f, by - 94f, 8f, 18f, K.WIN, false)
        // the palace: a pavilion roofed with tiles and the arcade of slender columns
        p.quad(bx - 104f, by - 74f, bx - 12f, by - 74f, bx - 18f, by - 100f, bx - 98f, by - 100f, K.RED_ROOF_L, K.RED_ROOF_L, K.RED_ROOF, K.RED_ROOF)
        for (i in 0..6) p.line(bx - 98f + i * 13f, by - 100f, bx - 104f + i * 14f, by - 74f, 1.4f, K.RED_ROOF, 0.6f)
        Arch.box(p, bx - 100f, by - 74f, 90f, 74f, K.CREAM, K.CREAM_SH, 22f)
        p.rect(bx - 100f, by - 76f, 90f, 7f, K.TILE_B)
        p.rect(bx - 100f, by - 70f, 90f, 2f, K.GOLD)
        for (i in 0..7) {
            val cx = bx - 92f + i * 11.4f
            p.rect(cx - 1.6f, by - 62f, 3.2f, 50f, K.WASH)
            Arch.horseshoe(p, cx + 5.7f, by - 10f, 9f, 38f, K.OCHRE_SH, 0.55f)
        }
        p.rect(bx - 100f, by - 14f, 90f, 14f, K.CREAM_SH)
        // the Comares tower: the tall square tower with the crenellation
        val cx = bx + 36f; val cw = 74f; val ch = 152f
        Arch.box(p, cx - cw / 2f, by - ch, cw, ch, K.ALH, K.ALH_SH, 22f)
        Arch.merlons(p, cx - cw / 2f - 2f, by - ch, cw + 4f, 6, 11f, K.ALH_L, K.ALH)
        Arch.band(p, cx - cw / 2f - 3f, by - ch + 4f, cw + 6f, 7f, K.ALH_L, K.ALH_SH)
        for (k in -1..1) {
            Arch.horseshoe(p, cx + k * 20f - 3f, by - ch + 62f, 14f, 36f, K.DARK)
            p.rect(cx + k * 20f - 10f, by - ch + 64f, 14f, 3f, K.CREAM)
        }
        p.rect(cx - cw / 2f, by - ch + 70f, cw - 22f, 4f, K.CREAM, 0.7f)
        Arch.horseshoe(p, cx - 4f, by, 22f, 38f, K.DARK)
        Arch.window(p, cx - 24f, by - ch + 26f, 8f, 18f, K.WIN, false)
        Arch.window(p, cx + 6f, by - ch + 26f, 8f, 18f, K.WIN, false)
        // the lawn in front
        p.ellipse(bx, by + 6f, 150f, 12f, K.GRASS_D, 0.9f)
        p.ellipse(bx, by + 4f, 138f, 9f, K.GRASS, 0.9f)
    }
}
