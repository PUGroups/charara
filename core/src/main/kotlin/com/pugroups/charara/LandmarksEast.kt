package com.pugroups.charara

import com.badlogic.gdx.graphics.Color

/** The landmarks of Turkey, Uzbekistan, Pakistan, Indonesia, Malaysia, Mali and Senegal. */
internal object LandmarksEast {
    private fun c(s: String) = Color.valueOf(s)
    private val ST = c("#e3c894"); private val ST_SH = c("#bf9f68"); private val ST_L = c("#f2dfb6")
    private val GY = c("#cfd3d6"); private val GY_SH = c("#a3aab0"); private val GY_L = c("#e9ecee")
    private val WH = c("#fbf7ee"); private val WH_SH = c("#d9d3c6")
    private val MD = c("#d9a66c"); private val MD_SH = c("#b07d47"); private val MD_L = c("#ecc592")
    private val BL = c("#2aa6b8"); private val BL_D = c("#1b7f95"); private val BL_L = c("#7fdbe0")
    private val BR = c("#b9673f"); private val BR_SH = c("#934c2c"); private val BR_L = c("#d58a5f")
    private val GR = c("#3f8f55"); private val GR_L = c("#66b26b")

    private fun shore(p: Painter, bx: Float, by: Float, w: Float) {
        p.ellipse(bx, by + 10f, w, 16f, K.SHALLOW_IN, 0.5f)
        p.ellipse(bx, by + 6f, w * 0.93f, 10f, K.FOAM, 0.5f)
        p.ellipse(bx, by + 3f, w * 0.85f, 9f, K.CLIFF_M)
    }
    /** A slender Ottoman minaret with its balconies and a lead cone. */
    private fun pencil(p: Painter, x: Float, base: Float, h: Float, w: Float = 11f, balconies: Int = 2) {
        p.rect(x - w / 2f - 2f, base - h * 0.2f, w + 4f, h * 0.2f, GY); p.rect(x - w / 2f, base - h, w, h, GY_L); p.rect(x + w * 0.14f, base - h, w * 0.36f, h, GY_SH)
        for (k in 0 until balconies) { val y = base - h * (0.66f + k * 0.2f); p.rect(x - w * 0.85f, y, w * 1.7f, 5f, GY); p.rect(x - w * 0.95f, y - 4f, w * 1.9f, 4f, GY_L) }
        Arch.cone(p, x, base - h, w + 3f, h * 0.24f, c("#6d7f92"), c("#93a5b6")); Arch.finial(p, x, base - h * 1.24f, 10f)
    }

    // ---------- Turkey ----------
    fun galata(p: Painter, bx: Float, by: Float) {
        shore(p, bx, by, 190f)
        val walls = listOf("#f2c77a", "#e88f6a", "#f6e3b4", "#9cc6d2", "#d9a0a8", "#f2c77a", "#b9d09a", "#e88f6a")
        for (i in 0..7) { val x = bx - 178f + i * 45f; if (i in 3..4) continue; val h = 46f + (i * 17) % 26; Arch.house(p, x, by, 42f, h, c(walls[i]), c(walls[i]).cpy().mul(0.84f, 0.84f, 0.84f, 1f), K.WOOD_D, K.RED_ROOF) }
        p.rect(bx - 42f, by - 168f, 84f, 168f, ST); p.rect(bx + 10f, by - 168f, 32f, 168f, ST_SH); p.rect(bx - 42f, by - 168f, 12f, 168f, ST_L, 0.6f)
        for (r in 0..8) p.rect(bx - 42f, by - 18f - r * 17f, 84f, 1.6f, ST_SH, 0.5f)
        for (r in 0..2) for (k in -1..1) Arch.window(p, bx + k * 24f, by - 60f - r * 36f, 9f, 18f)
        Arch.roundOpen(p, bx, by, 22f, 34f, K.WOOD_D)
        p.rect(bx - 48f, by - 176f, 96f, 9f, ST_L); p.rect(bx - 40f, by - 204f, 80f, 28f, ST); p.rect(bx + 10f, by - 204f, 30f, 28f, ST_SH)
        for (k in -2..2) Arch.roundOpen(p, bx + k * 15f, by - 178f, 9f, 21f, K.WIN)
        p.rect(bx - 45f, by - 210f, 90f, 7f, ST_L); Arch.cone(p, bx, by - 210f, 88f, 82f, c("#56687e"), c("#7f93a8")); Arch.finial(p, bx, by - 290f, 14f, false)
        Arch.cypress(p, bx - 62f, by + 4f, 0.8f); Arch.cypress(p, bx + 62f, by + 5f, 0.9f)
    }

    fun cappadocia(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 6f, 205f, 13f)
        val t = listOf(floatArrayOf(-160f, 88f, 50f), floatArrayOf(-104f, 128f, 60f), floatArrayOf(-38f, 104f, 54f), floatArrayOf(24f, 148f, 66f), floatArrayOf(92f, 112f, 56f), floatArrayOf(152f, 82f, 48f))
        for ((i, q) in t.withIndex()) { val x = bx + q[0]; val h = q[1]; val w = q[2]
            p.poly(floatArrayOf(x - w / 2f, by, x - w * 0.34f, by - h * 0.5f, x - w * 0.17f, by - h, x + w * 0.17f, by - h, x + w * 0.34f, by - h * 0.5f, x + w / 2f, by), c("#ecd3ae"))
            p.poly(floatArrayOf(x + w * 0.06f, by, x + w * 0.05f, by - h, x + w * 0.17f, by - h, x + w * 0.34f, by - h * 0.5f, x + w / 2f, by), c("#cba980"))
            for (k in 0..2) p.rect(x - w * (0.4f - k * 0.07f), by - h * (0.2f + k * 0.24f), w * (0.8f - k * 0.14f), 2.4f, c("#c49a72"), 0.55f)
            p.poly(floatArrayOf(x - w * 0.28f, by - h + 2f, x - w * 0.2f, by - h - 15f, x + w * 0.02f, by - h - 24f, x + w * 0.22f, by - h - 14f, x + w * 0.29f, by - h + 2f), c("#8c6a55")); p.ellipse(x - w * 0.06f, by - h - 13f, w * 0.13f, 4f, c("#b08c74"), 0.8f)
            if (i % 2 == 1) { Arch.roundOpen(p, x - 5f, by, 15f, 25f, K.DARK); Arch.roundOpen(p, x - 4f, by - h * 0.46f, 9f, 13f, K.DARK); Arch.roundOpen(p, x + 5f, by - h * 0.7f, 7f, 10f, K.DARK) } }
        // balloons
        for ((i, q) in listOf(floatArrayOf(-138f, 196f, 24f), floatArrayOf(-30f, 232f, 32f), floatArrayOf(112f, 208f, 27f)).withIndex()) { val x = bx + q[0]; val y = by - q[1]; val r = q[2]; val a = c(listOf("#e8503c", "#f2b431", "#3d8fe0")[i]); val b = c(listOf("#ffe0b0", "#e05aa0", "#ffffff")[i])
            p.tri(x - r * 0.84f, y + r * 0.5f, x + r * 0.84f, y + r * 0.5f, x, y + r * 1.62f, a); p.circle(x, y, r, a); p.ellipse(x, y, r * 0.55f, r, b); p.ellipse(x, y, r * 0.2f, r, a); p.tri(x - r * 0.4f, y + r * 0.8f, x + r * 0.4f, y + r * 0.8f, x, y + r * 1.55f, b)
            p.line(x - 4f, y + r * 1.5f, x - 4f, y + r * 1.8f, 1.4f, K.WOOD_D); p.line(x + 4f, y + r * 1.5f, x + 4f, y + r * 1.8f, 1.4f, K.WOOD_D); p.rrect(x - 6f, y + r * 1.78f, 12f, 9f, 2f, K.WOOD) }
    }

    /** The mosque of Sultan Ahmed: a cascade of domes between six minarets. */
    fun blueMosque(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 6f, 222f, 14f)
        for (e in intArrayOf(-1, 1)) { pencil(p, bx + e * 196f, by, 172f, 10f, 2); pencil(p, bx + e * 142f, by, 216f, 12f, 3) }
        val lead = c("#8396ab"); val leadL = c("#b9c8d6")
        Arch.dome(p, bx, by - 138f, 62f, 58f, lead, leadL); Arch.finial(p, bx, by - 195f, 18f)
        p.rect(bx - 62f, by - 140f, 124f, 16f, GY); for (k in -4..4) Arch.window(p, bx + k * 13f, by - 137f, 6f, 11f)
        for (e in intArrayOf(-1, 1)) { Arch.dome(p, bx + e * 62f, by - 106f, 44f, 34f, lead, leadL); p.rect(bx + e * 62f - 44f, by - 108f, 88f, 12f, GY); Arch.dome(p, bx + e * 106f, by - 84f, 24f, 22f, lead, leadL); Arch.finial(p, bx + e * 106f, by - 105f, 9f) }
        Arch.dome(p, bx, by - 106f, 50f, 34f, lead, leadL); p.rect(bx - 50f, by - 108f, 100f, 12f, GY_L)
        Arch.box(p, bx - 132f, by - 96f, 264f, 96f, GY_L, GY, 66f); p.rect(bx - 136f, by - 86f, 272f, 5f, GY_SH)
        for (k in -4..4) { Arch.pointedOpen(p, bx + k * 28f, by - 52f, 14f, 26f, K.WIN, 0.85f) }
        for (k in -5..5) { Arch.dome(p, bx + k * 23f, by - 40f, 11f, 8f, lead, leadL) }
        p.rect(bx - 136f, by - 42f, 272f, 5f, GY); for (k in -5..5) Arch.pointedOpen(p, bx + k * 23f, by, 14f, 32f, if (k == 0) K.WOOD_D else c("#54708a"), 0.9f)
        pencil(p, bx - 88f, by + 2f, 190f, 11f, 3); pencil(p, bx + 88f, by + 2f, 190f, 11f, 3)
        Arch.cypress(p, bx - 166f, by + 8f, 0.8f); Arch.cypress(p, bx + 168f, by + 8f, 0.85f)
    }

    // ---------- Uzbekistan ----------
    /** A great portal covered in blue tiles. */
    private fun pishtaq(p: Painter, x: Float, by: Float, w: Float, h: Float, tone: Color) {
        p.rect(x - w / 2f, by - h, w, h, ST); p.rect(x - w / 2f + 5f, by - h + 5f, w - 10f, h - 5f, BL_D); p.rect(x - w / 2f + 9f, by - h + 9f, w - 18f, h - 9f, tone)
        for (k in 0..((h - 24f) / 13f).toInt()) for (e in intArrayOf(-1, 1)) p.quad(x + e * (w / 2f - 16f), by - h + 15f + k * 13f, x + e * (w / 2f - 16f) + 5f, by - h + 21f + k * 13f, x + e * (w / 2f - 16f), by - h + 27f + k * 13f, x + e * (w / 2f - 16f) - 5f, by - h + 21f + k * 13f, K.GOLD_L, K.GOLD_L, K.GOLD_L, K.GOLD_L)
        Arch.pointedOpen(p, x, by, w - 46f, h - 30f, ST_L); Arch.pointedOpen(p, x, by, w - 56f, h - 38f, c("#2c5f78")); Arch.pointedOpen(p, x, by, w * 0.2f, h * 0.36f, K.WOOD_D)
    }
    private fun ribbed(p: Painter, x: Float, base: Float, r: Float) {
        Arch.bulb(p, x, base, r * 2f, r * 2.3f, BL, BL_L)
        for (k in -2..2) p.line(x + k * r * 0.34f, base - r * 0.3f, x + k * r * 0.2f, base - r * 1.7f, 2f, BL_D, 0.5f)
        Arch.finial(p, x, base - r * 2.3f, 11f)
    }
    private fun tileTower(p: Painter, x: Float, by: Float, w: Float, h: Float) {
        p.poly(floatArrayOf(x - w / 2f, by, x - w * 0.4f, by - h, x + w * 0.4f, by - h, x + w / 2f, by), ST); p.poly(floatArrayOf(x + w * 0.14f, by, x + w * 0.1f, by - h, x + w * 0.4f, by - h, x + w / 2f, by), ST_SH)
        for (k in 0..(h / 16f).toInt() - 1) { val y = by - 12f - k * 16f; for (i in 0..1) p.quad(x - w * 0.18f + i * w * 0.36f, y - 5f, x - w * 0.18f + i * w * 0.36f + 5f, y, x - w * 0.18f + i * w * 0.36f, y + 5f, x - w * 0.18f + i * w * 0.36f - 5f, y, if (k % 2 == 0) BL else BL_D, if (k % 2 == 0) BL else BL_D, if (k % 2 == 0) BL else BL_D, if (k % 2 == 0) BL else BL_D) }
        p.rect(x - w * 0.56f, by - h - 8f, w * 1.12f, 9f, BL); p.rect(x - w * 0.5f, by - h - 13f, w, 6f, ST_L)
    }

    fun kalyan(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 6f, 190f, 13f)
        Arch.box(p, bx - 172f, by - 62f, 300f, 62f, ST, ST_SH, 54f); for (i in 0..6) Arch.pointedOpen(p, bx - 152f + i * 34f, by, 20f, 44f, ST_SH)
        ribbed(p, bx - 130f, by - 62f, 25f); p.rect(bx - 152f, by - 72f, 44f, 11f, BL_D); ribbed(p, bx - 20f, by - 62f, 25f); p.rect(bx - 42f, by - 72f, 44f, 11f, BL_D)
        pishtaq(p, bx - 76f, by, 78f, 104f, BL)
        val x = bx + 92f
        p.poly(floatArrayOf(x - 30f, by, x - 19f, by - 214f, x + 19f, by - 214f, x + 30f, by), ST); p.poly(floatArrayOf(x + 9f, by, x + 6f, by - 214f, x + 19f, by - 214f, x + 30f, by), ST_SH)
        for (k in 0..11) { val y = by - 10f - k * 17f; val w = 29f - k * 0.9f; p.rect(x - w, y - 4f, w * 2f, 3.4f, if (k == 9) BL else ST_SH, if (k == 9) 1f else 0.75f); if (k % 2 == 0) for (i in -2..2) p.quad(x + i * w * 0.36f, y - 16f, x + i * w * 0.36f + 4f, y - 11f, x + i * w * 0.36f, y - 6f, x + i * w * 0.36f - 4f, y - 11f, ST_L, ST_L, ST_L, ST_L) }
        p.rect(x - 24f, by - 222f, 48f, 9f, ST_L); p.rect(x - 21f, by - 246f, 42f, 25f, ST); for (i in -2..2) Arch.pointedOpen(p, x + i * 8f, by - 222f, 5f, 18f, K.DARK); p.rect(x - 27f, by - 254f, 54f, 9f, ST_L); Arch.cap(p, x, by - 254f, 12f, 12f, ST_SH, ST)
        Arch.tree(p, bx + 158f, by + 6f, 0.9f)
    }

    /** The walled inner town of Khiva with the broad blue stump of the Kalta Minor. */
    fun khiva(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 6f, 205f, 13f)
        tileTower(p, bx + 128f, by - 50f, 26f, 138f); Arch.cap(p, bx + 128f, by - 200f, 9f, 9f, BL, BL_L)
        val x = bx - 26f
        p.poly(floatArrayOf(x - 52f, by, x - 42f, by - 140f, x + 42f, by - 140f, x + 52f, by), BL); p.poly(floatArrayOf(x + 16f, by, x + 12f, by - 140f, x + 42f, by - 140f, x + 52f, by), BL_D)
        for (k in 0..6) { val y = by - 24f - k * 18f; val w = 50f - k * 1.5f; p.rect(x - w, y, w * 2f, 6f, if (k % 2 == 0) c("#f4efe2") else c("#2f6fb0")); for (i in -3..3) p.circle(x + i * w * 0.28f, y + 3f, 2f, if (k % 2 == 0) BL_D else c("#f4efe2")) }
        p.rect(x - 46f, by - 146f, 92f, 8f, ST_L)
        ribbed(p, bx + 70f, by - 50f, 22f)
        // mud walls with round towers
        for (e in intArrayOf(-1, 1)) { val a = if (e < 0) bx - 196f else bx + 28f; p.poly(floatArrayOf(a, by, a + 5f, by - 54f, a + 117f, by - 54f, a + 122f, by), MD); Arch.merlons(p, a + 5f, by - 54f, 112f, 8, 9f, MD_L, MD_SH)
            for (k in 0..2) { val q = a + 14f + k * 47f; p.poly(floatArrayOf(q - 14f, by, q - 10f, by - 66f, q + 10f, by - 66f, q + 14f, by), MD_L); p.poly(floatArrayOf(q + 3f, by, q + 2f, by - 66f, q + 10f, by - 66f, q + 14f, by), MD_SH); p.ellipse(q, by - 66f, 10f, 4f, MD) } }
        pishtaq(p, bx - 8f, by, 58f, 76f, BL)
    }

    /** The Registan of Samarkand: three madrasas round a square. */
    fun registan(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 7f, 232f, 15f)
        // the one in the middle, with its dome
        Arch.box(p, bx - 96f, by - 84f, 192f, 76f, ST, ST_SH, 0f); for (r in 0..1) for (i in 0..7) { if (i in 3..4) continue; Arch.pointedOpen(p, bx - 82f + i * 23.4f, by - 10f - r * 35f, 15f, 28f, if (r == 0) BL_D else c("#2c5f78")) }
        ribbed(p, bx - 66f, by - 84f, 27f); p.rect(bx - 88f, by - 98f, 44f, 15f, BL_D); pishtaq(p, bx, by - 8f, 84f, 128f, BL)
        for (e in intArrayOf(-1, 1)) { val x = bx + e * 158f
            tileTower(p, x + e * 62f, by, 22f, 166f); tileTower(p, x - e * 58f, by, 20f, 148f)
            if (e > 0) { ribbed(p, x - 34f, by - 78f, 20f); ribbed(p, x + 40f, by - 78f, 20f) }
            p.rect(x - 54f, by - 80f, 108f, 80f, ST); pishtaq(p, x, by, 92f, 146f, if (e < 0) c("#3b86c8") else BL) }
        p.poly(floatArrayOf(bx - 214f, by + 10f, bx - 92f, by - 8f, bx + 92f, by - 8f, bx + 214f, by + 10f), ST_L); for (k in 1..5) p.line(bx - 92f + k * 30.6f, by - 8f, bx - 214f + k * 71f, by + 10f, 1.6f, ST_SH, 0.6f)
        Arch.tree(p, bx - 78f, by + 10f, 0.55f); Arch.tree(p, bx + 80f, by + 10f, 0.55f)
    }

    // ---------- Pakistan ----------
    fun minar(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 6f, 165f, 13f)
        p.ellipse(bx, by, 150f, 18f, c("#c9a27c")); p.ellipse(bx, by - 8f, 122f, 15f, c("#e6ccab")); p.ellipse(bx, by - 17f, 92f, 12f, c("#c9a27c")); p.ellipse(bx, by - 24f, 70f, 10f, c("#f3e4ca"))
        // petals of stone hold the tower
        for (k in intArrayOf(-2, 2, -1, 1, 0)) { val x = bx + k * 21f; val h = 74f - abs(k) * 9f; p.poly(floatArrayOf(x - 15f, by - 22f, x - 17f, by - 22f - h * 0.6f, x + k * 5f, by - 22f - h, x + 17f, by - 22f - h * 0.6f, x + 15f, by - 22f), if (k % 2 == 0) WH else c("#e9dcc4")); Arch.pointedOpen(p, x, by - 22f, 15f, h * 0.55f, c("#a88c70"), 0.85f) }
        p.poly(floatArrayOf(bx - 19f, by - 88f, bx - 12f, by - 236f, bx + 12f, by - 236f, bx + 19f, by - 88f), WH); p.poly(floatArrayOf(bx + 5f, by - 88f, bx + 3f, by - 236f, bx + 12f, by - 236f, bx + 19f, by - 88f), WH_SH)
        for (k in 0..6) p.rect(bx - 17f + k * 0.9f, by - 104f - k * 19f, 34f - k * 1.8f, 3f, c("#c9b594"), 0.8f)
        for (k in 0..1) { val y = by - 150f - k * 52f; p.rect(bx - 24f + k * 3f, y, 48f - k * 6f, 7f, c("#e0cba6")) }
        p.rect(bx - 19f, by - 244f, 38f, 9f, c("#e0cba6")); p.rect(bx - 11f, by - 260f, 22f, 17f, WH); Arch.cap(p, bx, by - 260f, 13f, 14f, K.GOLD, K.GOLD_L); Arch.finial(p, bx, by - 274f, 14f)
        for (e in intArrayOf(-1, 1)) { Arch.tree(p, bx + e * 128f, by + 4f, 0.9f); Props.draw(p, Props.FLOWERS, bx + e * 86f, by + 14f, 1f, 3 + e) }
    }

    fun mohenjo(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 6f, 205f, 13f)
        fun wall(x: Float, y: Float, w: Float, h: Float, tone: Int) { p.rect(x, y - h, w, h, if (tone == 0) BR else BR_L); p.rect(x, y - h - 4f, w, 5f, c("#e6a67c")); var r = 0; while (r * 8f < h - 4f) { p.rect(x, y - h + 4f + r * 8f, w, 1.3f, BR_SH, 0.5f); var q = x + (if (r % 2 == 0) 8f else 16f); while (q < x + w - 2f) { p.rect(q, y - h + 4f + r * 8f, 1.3f, 8f, BR_SH, 0.4f); q += 17f }; r++ } }
        // the round stupa mound on top of the old town
        p.ellipse(bx + 60f, by - 62f, 98f, 24f, MD); wall(bx + 6f, by - 62f, 110f, 26f, 1); p.ellipse(bx + 61f, by - 92f, 46f, 9f, BR_L); p.rect(bx + 21f, by - 128f, 80f, 38f, BR); p.rect(bx + 76f, by - 128f, 25f, 38f, BR_SH); p.ellipse(bx + 61f, by - 128f, 40f, 9f, c("#e6a67c")); p.ellipse(bx + 61f, by - 129f, 24f, 5f, BR_SH)
        wall(bx - 186f, by - 34f, 130f, 40f, 0); wall(bx - 50f, by - 42f, 60f, 26f, 0); wall(bx + 118f, by - 30f, 70f, 34f, 1)
        // the great bath
        p.poly(floatArrayOf(bx - 150f, by - 8f, bx - 126f, by - 38f, bx + 30f, by - 38f, bx + 54f, by - 8f), BR_SH); p.poly(floatArrayOf(bx - 132f, by - 12f, bx - 114f, by - 32f, bx + 18f, by - 32f, bx + 36f, by - 12f), c("#3a9fc0")); p.poly(floatArrayOf(bx - 126f, by - 16f, bx - 114f, by - 30f, bx - 40f, by - 30f, bx - 60f, by - 16f), K.WATER_L, 0.5f)
        for (k in 0..3) p.rect(bx - 72f + k * 2f, by - 35f + k * 4f, 44f - k * 4f, 4f, if (k % 2 == 0) c("#e6a67c") else BR_L)
        wall(bx - 196f, by, 388f, 9f, 1); for (k in 0..2) wall(bx - 190f + k * 20f, by, 14f, 22f + k * 7f, 0); for (k in 0..2) wall(bx + 176f - k * 24f, by, 17f, 30f - k * 8f, 0)
    }

    /** Faisal mosque: a tent of concrete between four thin minarets, in front of the Margalla hills. */
    fun faisal(p: Painter, bx: Float, by: Float) {
        p.poly(floatArrayOf(bx - 225f, by, bx - 170f, by - 62f, bx - 118f, by - 88f, bx - 60f, by - 70f, bx, by - 102f, bx + 62f, by - 74f, bx + 120f, by - 96f, bx + 176f, by - 58f, bx + 225f, by), c("#7fae7c")); p.poly(floatArrayOf(bx - 225f, by, bx - 150f, by - 38f, bx - 70f, by - 50f, bx + 20f, by - 40f, bx + 130f, by - 56f, bx + 225f, by), c("#5f9560"))
        p.groundShadow(bx, by + 6f, 215f, 13f)
        for (e in intArrayOf(-1, 1)) for (k in 0..1) { val x = bx + e * (if (k == 0) 128f else 158f); val h = if (k == 0) 262f else 240f; p.poly(floatArrayOf(x - 7f, by - 10f, x - 5f, by - h * 0.82f, x, by - h, x + 5f, by - h * 0.82f, x + 7f, by - 10f), WH); p.poly(floatArrayOf(x + 1.5f, by - 10f, x + 1f, by - h * 0.82f, x, by - h, x + 5f, by - h * 0.82f, x + 7f, by - 10f), WH_SH); for (q in 0..1) p.rect(x - 7.5f, by - h * (0.6f + q * 0.16f), 15f, 4f, GY_SH); Arch.finial(p, x, by - h + 2f, 8f) }
        // the folded shell
        p.poly(floatArrayOf(bx - 122f, by - 14f, bx, by - 176f, bx + 122f, by - 14f), WH)
        p.poly(floatArrayOf(bx + 30f, by - 14f, bx, by - 176f, bx + 122f, by - 14f), WH_SH)
        p.poly(floatArrayOf(bx - 74f, by - 14f, bx, by - 158f, bx - 14f, by - 14f), c("#e9e4d8")); p.poly(floatArrayOf(bx - 52f, by - 14f, bx, by - 122f, bx + 52f, by - 14f), c("#4c6f86")); for (k in -4..4) p.line(bx, by - 120f, bx + k * 11f, by - 14f, 1.8f, WH, 0.85f); for (k in 1..4) p.rect(bx - 11f * k, by - 120f + k * 22f, 22f * k, 1.8f, WH, 0.7f)
        p.line(bx - 122f, by - 14f, bx, by - 176f, 5f, c("#ffffff")); p.line(bx, by - 176f, bx + 122f, by - 14f, 4f, GY); Arch.finial(p, bx, by - 176f, 17f)
        p.rect(bx - 184f, by - 14f, 368f, 8f, WH); p.rect(bx - 196f, by - 6f, 392f, 7f, WH_SH); for (k in -7..7) Arch.roundOpen(p, bx + k * 24f, by - 6f, 10f, 7f, GY_SH)
        for (k in 0..5) Arch.cypress(p, bx - 190f + k * 76f, by + 9f, 0.5f)
    }

    // ---------- Indonesia ----------
    fun terraces(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 6f, 212f, 13f)
        val green = listOf("#4f9a42", "#62ad4b", "#79bf55", "#8fce62", "#a6da72", "#bfe585")
        for (k in 0..6) { val y = by - k * 23f; val w = 208f - k * 24f; val x = bx + k * 7f
            p.poly(floatArrayOf(x - w, y, x - w * 0.8f, y - 30f, x - w * 0.3f, y - 37f, x + w * 0.25f, y - 32f, x + w * 0.78f, y - 27f, x + w, y), c(green[k % 6])); p.poly(floatArrayOf(x - w * 0.84f, y - 24f, x - w * 0.3f, y - 32f, x + w * 0.25f, y - 27f, x + w * 0.76f, y - 22f, x + w * 0.5f, y - 17f, x - w * 0.5f, y - 18f), c("#9fdcec"), 0.75f)
            for (i in 0..(w / 10f).toInt()) { val q = x - w * 0.72f + i * 14f; if (q > x + w * 0.7f) break; p.line(q, y - 15f - (i * 5) % 9, q, y - 22f - (i * 5) % 9, 2.2f, c("#3f8a38"), 0.85f) } }
        for (k in 0..3) Props.draw(p, Props.PALM, bx - 176f + k * 120f, by - 12f - (k % 2) * 70f, 0.8f, k + 1)
        // a little store for the rice
        val x = bx + 44f; val y = by - 172f; for (e in intArrayOf(-1, 1)) p.rect(x + e * 15f - 2f, y - 22f, 4f, 22f, K.WOOD_D); p.rect(x - 20f, y - 42f, 40f, 21f, K.WOOD); p.poly(floatArrayOf(x - 30f, y - 40f, x - 20f, y - 62f, x, y - 76f, x + 20f, y - 62f, x + 30f, y - 40f), c("#8a6a3c")); p.poly(floatArrayOf(x + 4f, y - 40f, x, y - 76f, x + 20f, y - 62f, x + 30f, y - 40f), c("#6c5029"))
    }

    /** The great house of the Minangkabau with its roof like horns. */
    fun rumahGadang(p: Painter, bx: Float, by: Float) {
        shore(p, bx, by, 205f)
        for (k in 0..8) p.rect(bx - 138f + k * 34f, by - 30f, 6f, 30f, K.WOOD_D)
        p.poly(floatArrayOf(bx - 152f, by - 92f, bx - 140f, by - 28f, bx + 140f, by - 28f, bx + 152f, by - 92f), c("#a5532d"))
        for (k in 0..11) { p.rect(bx - 138f + k * 24f, by - 82f, 17f, 32f, if (k % 2 == 0) c("#c9452f") else c("#e0a030")); p.rect(bx - 135f + k * 24f, by - 78f, 11f, 24f, if (k % 3 == 0) K.WIN else c("#5a2c18")); p.circle(bx - 129.5f + k * 24f, by - 40f, 5f, K.GOLD); p.circle(bx - 129.5f + k * 24f, by - 40f, 2.4f, c("#3f8f55")) }
        val dark = c("#4f4038"); val light = c("#6f5b4f")
        fun horn(cx: Float, w: Float, base: Float, h: Float) {
            val n = 14; val pts = ArrayList<Float>(); for (i in 0..n) { val u = i / n.toFloat() * 2f - 1f; pts.add(cx + u * w); pts.add(base - h * 0.34f - h * 0.66f * u * u * u * u * 0.9f - h * 0.1f * u * u) }
            for (i in 0 until n) { val x0 = pts[2 * i]; val y0 = pts[2 * i + 1]; val x1 = pts[2 * i + 2]; val y1 = pts[2 * i + 3]; val b0 = base - 4f * abs(x0 - cx) / w; val b1 = base - 4f * abs(x1 - cx) / w; val t = if (i % 2 == 0) dark else light; p.quad(x0, y0, x1, y1, x1 - (x1 - cx) * 0.1f, b1, x0 - (x0 - cx) * 0.1f, b0, t, t, t, t) }
            for (e in intArrayOf(-1, 1)) Arch.finial(p, cx + e * w, base - h * 1.02f, 14f, false)
        }
        horn(bx, 176f, by - 88f, 112f); horn(bx, 112f, by - 108f, 104f); horn(bx, 52f, by - 130f, 92f)
        p.rect(bx - 24f, by - 92f, 48f, 64f, c("#8d4324")); Arch.roundOpen(p, bx, by - 28f, 22f, 46f, K.DARK); for (k in 0..4) p.rect(bx - 17f - k * 2f, by - 28f + k * 6f, 34f + k * 4f, 6f, if (k % 2 == 0) K.WOOD_L else K.WOOD)
    }

    fun baiturrahman(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 6f, 222f, 14f)
        val bk = c("#3c3f4a"); val bkL = c("#6f7685")
        for (e in intArrayOf(-1, 1)) { val x = bx + e * 184f; p.rect(x - 11f, by - 200f, 22f, 200f, WH); p.rect(x + 3f, by - 200f, 8f, 200f, WH_SH); for (k in 0..2) { p.rect(x - 15f, by - 76f - k * 52f, 30f, 6f, GY); Arch.roundOpen(p, x, by - 90f - k * 52f + 46f, 9f, 24f, K.WIN) }; Arch.bulb(p, x, by - 200f, 26f, 34f, bk, bkL); Arch.finial(p, x, by - 234f, 10f) }
        Arch.bulb(p, bx, by - 122f, 92f, 112f, bk, bkL); Arch.finial(p, bx, by - 232f, 18f); p.rect(bx - 38f, by - 130f, 76f, 26f, WH); for (k in -2..2) Arch.roundOpen(p, bx + k * 14f, by - 108f, 8f, 17f, K.WIN)
        for (e in intArrayOf(-1, 1)) { Arch.bulb(p, bx + e * 78f, by - 92f, 60f, 74f, bk, bkL); Arch.finial(p, bx + e * 78f, by - 165f, 12f); p.rect(bx + e * 78f - 24f, by - 98f, 48f, 18f, WH); Arch.bulb(p, bx + e * 134f, by - 72f, 42f, 52f, bk, bkL); Arch.finial(p, bx + e * 134f, by - 123f, 9f); p.rect(bx + e * 134f - 17f, by - 77f, 34f, 12f, WH) }
        Arch.box(p, bx - 156f, by - 72f, 312f, 72f, WH, WH_SH, 78f); p.rect(bx - 160f, by - 78f, 320f, 7f, GY_L); Arch.box(p, bx - 106f, by - 88f, 212f, 88f, WH, WH_SH, 50f); p.rect(bx - 110f, by - 94f, 220f, 7f, GY_L)
        p.rect(bx - 40f, by - 112f, 80f, 112f, WH); p.rect(bx - 44f, by - 117f, 88f, 7f, GY_L)
        for (k in -6..6) { if (abs(k) < 2) continue; Arch.pointedOpen(p, bx + k * 23.5f, by, 15f, 52f, c("#57707f"), 0.9f) }; for (k in -1..1) Arch.pointedOpen(p, bx + k * 23f, by, 17f, if (k == 0) 84f else 66f, c("#3e5765"), 0.92f)
        p.rect(bx - 104f, by + 2f, 208f, 8f, c("#4fb8de")); p.rect(bx - 96f, by + 4f, 192f, 2f, K.WATER_L)
        for (k in 0..3) Props.draw(p, Props.PALM, bx - 158f + k * 105f, by + 12f, 0.62f, k)
    }

    // ---------- Malaysia ----------
    fun putra(p: Painter, bx: Float, by: Float) {
        shore(p, bx, by, 198f)
        val pk = c("#e69a92"); val pkL = c("#f8cbc2"); val pkD = c("#c27871")
        p.ellipse(bx, by + 10f, 196f, 17f, c("#4fb8de"))
        val x = bx + 128f; for ((k, w) in floatArrayOf(28f, 24f, 20f, 16f, 11f).withIndex()) { val y = by - 10f - k * 52f; p.rect(x - w / 2f, y - 52f, w, 52f, pkL); p.rect(x + w * 0.14f, y - 52f, w * 0.36f, 52f, pk); p.rect(x - w / 2f - 4f, y - 54f, w + 8f, 5f, WH); Arch.pointedOpen(p, x, y - 10f, w * 0.36f, 26f, pkD) }; Arch.cone(p, x, by - 272f, 14f, 24f, pkD, pkL); Arch.finial(p, x, by - 295f, 11f)
        for (e in intArrayOf(-1, 1)) { Arch.dome(p, bx - 30f + e * 82f, by - 92f, 24f, 26f, pk, pkL); Arch.finial(p, bx - 30f + e * 82f, by - 117f, 9f) }
        Arch.dome(p, bx - 30f, by - 122f, 66f, 72f, pk, pkL); for (k in -3..3) p.arcLine(bx - 30f, by - 122f, 66f * abs(k) / 3.4f + 2f, if (k < 0) 90f else 0f, if (k < 0) 180f else 90f, 1.8f, WH, 0.55f, 12); for (r in 0..3) for (k in -3..3) p.quad(bx - 30f + k * (17f - r * 3f), by - 142f - r * 13f, bx - 26f + k * (17f - r * 3f), by - 137f - r * 13f, bx - 30f + k * (17f - r * 3f), by - 132f - r * 13f, bx - 34f + k * (17f - r * 3f), by - 137f - r * 13f, WH, WH, WH, WH, 0.75f); Arch.finial(p, bx - 30f, by - 193f, 18f)
        p.rect(bx - 98f, by - 124f, 136f, 20f, pkL); for (k in -5..5) Arch.pointedOpen(p, bx - 30f + k * 12f, by - 105f, 7f, 15f, pkD)
        Arch.box(p, bx - 142f, by - 104f, 224f, 94f, pkL, pk, 58f); p.rect(bx - 147f, by - 108f, 234f, 6f, WH); for (k in 0..8) Arch.pointedOpen(p, bx - 128f + k * 24.5f, by - 14f, 16f, 54f, if (k == 4) K.WOOD_D else c("#8c4f4b"), 0.9f); for (k in 0..8) p.quad(bx - 128f + k * 24.5f, by - 96f, bx - 121f + k * 24.5f, by - 87f, bx - 128f + k * 24.5f, by - 78f, bx - 135f + k * 24.5f, by - 87f, WH, WH, WH, WH, 0.8f)
        p.rect(bx - 160f, by - 12f, 306f, 14f, WH); for (k in 0..18) Arch.roundOpen(p, bx - 150f + k * 16.2f, by + 1f, 8f, 9f, GY_SH)
    }

    fun melaka(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 6f, 205f, 13f)
        val rf = c("#6a4a34"); val rfL = c("#8a6448"); val wd = c("#a8643a")
        fun roof(x: Float, y: Float, w: Float, h: Float) { p.poly(floatArrayOf(x - w, y, x - w * 0.8f, y - h * 0.55f, x - w * 0.62f, y - h, x + w * 0.62f, y - h, x + w * 0.8f, y - h * 0.55f, x + w, y), rf); for (k in 1..4) p.rect(x - w * (1f - k * 0.075f), y - h * k / 5f, w * 2f * (1f - k * 0.075f), 2f, rfL, 0.8f); p.rect(x - w * 0.64f, y - h - 4f, w * 1.28f, 5f, K.GOLD_D); for (e in intArrayOf(-1, 1)) p.line(x + e * w * 0.62f, y - h, x + e * w * 0.74f, y - h - 15f, 4f, K.GOLD) }
        for (k in 0..14) p.rect(bx - 176f + k * 25f, by - 28f, 5f, 28f, K.WOOD_D)
        p.rect(bx - 184f, by - 34f, 368f, 8f, K.WOOD_L); p.rect(bx - 176f, by - 78f, 352f, 45f, wd); for (k in 0..16) { p.rect(bx - 172f + k * 21f, by - 70f, 13f, 30f, if (k % 2 == 0) c("#5c2f18") else c("#d99a4e")); p.rect(bx - 176f + k * 21f, by - 78f, 3f, 45f, K.WOOD_D) }
        roof(bx, by - 76f, 196f, 40f); p.rect(bx - 102f, by - 134f, 204f, 22f, wd); for (k in 0..11) p.rect(bx - 96f + k * 16.6f, by - 130f, 9f, 14f, K.WIN); roof(bx, by - 132f, 118f, 34f); p.rect(bx - 48f, by - 180f, 96f, 16f, wd); for (k in 0..5) p.rect(bx - 42f + k * 15f, by - 177f, 8f, 10f, K.WIN); roof(bx, by - 178f, 60f, 30f)
        p.rect(bx - 30f, by - 84f, 60f, 56f, c("#8d4f2a")); p.tri(bx - 42f, by - 82f, bx + 42f, by - 82f, bx, by - 116f, rf); p.line(bx - 42f, by - 82f, bx, by - 116f, 4f, K.GOLD_D); p.line(bx, by - 116f, bx + 42f, by - 82f, 4f, K.GOLD_D); Arch.pointedOpen(p, bx, by - 28f, 24f, 44f, K.DARK); for (k in 0..4) p.rect(bx - 20f - k * 2f, by - 28f + k * 5.6f, 40f + k * 4f, 5.6f, if (k % 2 == 0) K.WOOD_L else K.WOOD)
        Props.draw(p, Props.PALM, bx - 196f, by + 10f, 1f, 1); Props.draw(p, Props.PALM, bx + 198f, by + 10f, 1.05f, 4)
    }

    fun petronas(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 6f, 190f, 14f)
        val gl = c("#a9c3d2"); val glL = c("#dcebf2"); val glD = c("#7393a6")
        for ((i, q) in listOf(-168f to 92f, -132f to 66f, 134f to 78f, 166f to 104f).withIndex()) { p.rect(bx + q.first - 16f, by - q.second, 32f, q.second, if (i % 2 == 0) c("#b9cbb8") else c("#c9c0b0")); for (r in 0..(q.second / 14f).toInt() - 1) p.rect(bx + q.first - 12f, by - q.second + 6f + r * 14f, 24f, 6f, c("#6f8f9c"), 0.7f) }
        for (e in intArrayOf(-1, 1)) { val x = bx + e * 56f
            val parts = listOf(Triple(38f, 0f, 168f), Triple(33f, 168f, 206f), Triple(27f, 206f, 236f), Triple(20f, 236f, 260f), Triple(12f, 260f, 278f))
            for ((w, a, b) in parts) { p.rect(x - w, by - b, w * 2f, b - a, gl); p.rect(x - w * 0.55f, by - b, w * 0.42f, b - a, glL); p.rect(x + w * 0.3f, by - b, w * 0.7f, b - a, glD); var y = a + 5f; while (y < b - 2f) { p.rect(x - w, by - y, w * 2f, 2f, glD, 0.75f); y += 7f }; p.rect(x - w - 2f, by - b - 2f, w * 2f + 4f, 4f, glL) }
            p.tri(x - 9f, by - 279f, x + 9f, by - 279f, x, by - 316f, gl); p.circle(x, by - 314f, 4.5f, glL); p.line(x, by - 316f, x, by - 338f, 2.4f, GY_L) }
        // the bridge between them with its two legs
        p.rect(bx - 20f, by - 132f, 40f, 13f, glL); p.rect(bx - 20f, by - 127f, 40f, 3f, glD); p.line(bx, by - 119f, bx - 19f, by - 84f, 3.4f, GY_L); p.line(bx, by - 119f, bx + 19f, by - 84f, 3.4f, GY_L)
        p.rect(bx - 116f, by - 26f, 232f, 26f, c("#d9cdb6")); for (k in 0..14) Arch.roundOpen(p, bx - 107f + k * 15.3f, by, 9f, 19f, K.WIN)
        for (k in 0..4) Arch.tree(p, bx - 150f + k * 75f, by + 9f, 0.62f); p.ellipse(bx, by + 12f, 74f, 7f, K.WATER); p.line(bx - 20f, by + 10f, bx - 24f, by - 8f, 2f, K.WATER_L); p.line(bx + 20f, by + 10f, bx + 24f, by - 8f, 2f, K.WATER_L)
    }

    // ---------- Mali ----------
    /** A tapering mud tower with the wooden spars sticking out. */
    private fun mudTower(p: Painter, x: Float, by: Float, w: Float, h: Float, egg: Boolean = true) {
        p.poly(floatArrayOf(x - w / 2f, by, x - w * 0.42f, by - h * 0.8f, x - w * 0.24f, by - h, x + w * 0.24f, by - h, x + w * 0.42f, by - h * 0.8f, x + w / 2f, by), MD); p.poly(floatArrayOf(x + w * 0.16f, by, x + w * 0.14f, by - h * 0.8f, x + w * 0.08f, by - h, x + w * 0.24f, by - h, x + w * 0.42f, by - h * 0.8f, x + w / 2f, by), MD_SH)
        for (r in 1..(h / 22f).toInt() - 1) for (k in -1..1) { val y = by - r * 22f; val q = x + k * w * 0.26f; p.line(q, y, q + 5f, y + 2.5f, 3f, K.WOOD_D) }
        p.tri(x - w * 0.2f, by - h + 1f, x + w * 0.2f, by - h + 1f, x, by - h - w * 0.5f, MD); if (egg) p.ellipse(x, by - h - w * 0.5f - 3f, 3.6f, 5f, WH)
    }
    fun sankore(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 5f, 190f, 12f)
        p.poly(floatArrayOf(bx - 172f, by, bx - 166f, by - 48f, bx + 166f, by - 48f, bx + 172f, by), MD); p.rect(bx + 60f, by - 48f, 106f, 48f, MD_SH, 0.6f); for (k in 0..14) p.tri(bx - 166f + k * 23.7f - 7f, by - 47f, bx - 166f + k * 23.7f + 7f, by - 47f, bx - 166f + k * 23.7f, by - 62f, MD_L)
        for (k in 0..6) if (k != 2) Arch.pointedOpen(p, bx - 138f + k * 46f, by, 16f, 30f, K.DARK, 0.85f)
        val x = bx - 46f; p.poly(floatArrayOf(x - 46f, by, x - 20f, by - 148f, x + 20f, by - 148f, x + 46f, by), MD_L); p.poly(floatArrayOf(x + 14f, by, x + 6f, by - 148f, x + 20f, by - 148f, x + 46f, by), MD_SH); for (r in 0..6) for (k in -1..1) { val w = 40f - r * 3.6f; p.line(x + k * w * 0.62f, by - 26f - r * 18f, x + k * w * 0.62f + 8f, by - 23f - r * 18f, 3.2f, K.WOOD_D) }; p.tri(x - 21f, by - 147f, x + 21f, by - 147f, x, by - 172f, MD_L); Arch.pointedOpen(p, x, by, 18f, 34f, K.DARK)
        Props.draw(p, Props.PALM, bx + 176f, by + 10f, 0.9f, 3); Props.draw(p, Props.AGAVE, bx - 184f, by + 10f, 0.9f, 2)
    }
    fun askia(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 6f, 185f, 12f)
        for (k in 0..2) { val w = 118f - k * 34f; val y = by - k * 50f; p.poly(floatArrayOf(bx - w, y, bx - w + 25f, y - 52f, bx + w - 25f, y - 52f, bx + w, y), if (k % 2 == 0) MD else MD_L); p.poly(floatArrayOf(bx + w * 0.24f, y, bx + w * 0.2f, y - 52f, bx + w - 25f, y - 52f, bx + w, y), MD_SH); for (r in 0..1) for (i in 0..(w / 15f).toInt()) { val q = bx - w + 26f + i * 26f; if (q > bx + w - 30f) break; p.line(q, y - 15f - r * 19f, q + 7f, y - 21f - r * 19f, 3.6f, K.WOOD_D) } }
        p.rect(bx - 24f, by - 166f, 48f, 17f, MD_L); p.tri(bx - 15f, by - 165f, bx + 15f, by - 165f, bx, by - 183f, MD)
        for (k in 0..4) p.poly(floatArrayOf(bx - 92f + k * 11f, by - k * 9f, bx - 92f + k * 11f, by - 9f - k * 9f, bx - 64f + k * 11f, by - 9f - k * 9f, bx - 64f + k * 11f, by - k * 9f), MD_L, 0.9f)
        for (e in intArrayOf(-1, 1)) { val a = if (e < 0) bx - 186f else bx + 112f; p.rect(a, by - 24f, 74f, 24f, MD); p.rect(a, by - 28f, 74f, 5f, MD_L); for (k in 0..2) p.tri(a + 8f + k * 24f, by - 27f, a + 22f + k * 24f, by - 27f, a + 15f + k * 24f, by - 40f, MD_L) }
        Props.draw(p, Props.ROUND, bx - 160f, by + 14f, 0.7f, 1)
    }
    /** The great mosque of Djenné. */
    fun djenne(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 7f, 228f, 14f)
        p.rect(bx - 214f, by - 16f, 428f, 17f, MD_SH); p.rect(bx - 214f, by - 20f, 428f, 6f, MD_L)
        val b = by - 18f
        p.poly(floatArrayOf(bx - 196f, b, bx - 190f, b - 92f, bx + 190f, b - 92f, bx + 196f, b), MD); p.rect(bx + 88f, b - 92f, 102f, 92f, MD_SH, 0.55f)
        for (k in 0..18) { if (k in listOf(4, 5, 8, 9, 10, 13, 14)) continue; val x = bx - 184f + k * 20.4f; p.poly(floatArrayOf(x - 7f, b, x - 5f, b - 96f, x + 5f, b - 96f, x + 7f, b), MD_L); p.tri(x - 6f, b - 95f, x + 6f, b - 95f, x, b - 116f, MD_L) }
        for (r in 0..2) for (k in 0..11) { val x = bx - 174f + k * 31.6f; p.line(x, b - 26f - r * 25f, x + 7f, b - 23f - r * 25f, 3.2f, K.WOOD_D) }
        mudTower(p, bx - 92f, b, 54f, 158f); mudTower(p, bx + 92f, b, 54f, 158f); mudTower(p, bx, b, 66f, 192f)
        for (x in floatArrayOf(-92f, 0f, 92f)) { Arch.pointedOpen(p, bx + x, b, 20f, 58f, MD_SH); Arch.pointedOpen(p, bx + x, b, 13f, 34f, K.DARK) }
        for (k in 0..3) p.rect(bx - 34f - k * 5f, by - 18f + k * 5f, 68f + k * 10f, 5f, if (k % 2 == 0) MD_L else MD)
        Props.draw(p, Props.PALM, bx - 206f, by + 12f, 1f, 2); Props.draw(p, Props.PALM, bx + 208f, by + 12f, 0.9f, 6)
    }

    // ---------- Senegal ----------
    fun goree(p: Painter, bx: Float, by: Float) {
        shore(p, bx, by, 208f)
        val tone = listOf("#e88f6a", "#f2c77a", "#d9776a", "#f0b48a", "#e6c08a", "#d98a5c")
        for (i in 0..5) { val x = bx - 182f + i * 61f; val h = 66f + (i * 23) % 30; val w = 58f; val col = c(tone[i]); p.rect(x, by - h, w, h, col); p.rect(x + 42f, by - h, 16f, h, K.BLACK, 0.12f); p.rect(x - 2f, by - h - 5f, w + 4f, 6f, WH)
            p.quad(x - 3f, by - h - 4f, x + w + 3f, by - h - 4f, x + w - 7f, by - h - 24f, x + 7f, by - h - 24f, K.RED_ROOF, K.RED_ROOF, K.RED_ROOF_L, K.RED_ROOF_L)
            for (k in 0..2) { val q = x + 11f + k * 18f; p.rrect(q - 5f, by - h + 12f, 10f, 20f, 5f, c("#3d7f8f")); p.rect(q - 7f, by - h + 31f, 14f, 2.6f, WH) }; p.rect(x + 2f, by - h + 36f, w - 4f, 3f, WH, 0.8f); Arch.roundOpen(p, x + 16f, by, 14f, 28f, if (i % 2 == 0) K.BLUE_DOOR else K.WOOD_D); Arch.roundOpen(p, x + 42f, by - 7f, 11f, 18f, c("#3d7f8f")) }
        p.ellipse(bx - 90f, by - 110f, 20f, 12f, c("#e0468a"), 0.95f); p.ellipse(bx - 76f, by - 101f, 15f, 10f, c("#f06aa6"), 0.95f)
        for ((i, q) in listOf(-130f, 20f, 128f).withIndex()) { val x = bx + q; val col = c(listOf("#2f86c9", "#f2b431", "#3fa35a")[i]); p.poly(floatArrayOf(x - 48f, by + 2f, x - 30f, by + 14f, x + 30f, by + 14f, x + 50f, by, x + 30f, by + 7f, x - 30f, by + 7f), col); p.line(x - 30f, by + 9f, x + 32f, by + 9f, 2.4f, if (i == 1) c("#d9483a") else K.GOLD_L) }
    }
    private fun baobab(p: Painter, x: Float, by: Float, s: Float) {
        p.ellipse(x + 8f * s, by + 2f, 62f * s, 9f * s, K.BLACK, 0.16f); val tr = c("#a98468"); val sh = c("#866349")
        for ((a, h) in listOf(-62f to 128f, -36f to 150f, -8f to 158f, 22f to 154f, 50f to 138f, 70f to 120f)) { p.line(x + a * 0.25f * s, by - 92f * s, x + a * s, by - h * s, 9f * s, tr); p.line(x + a * 0.7f * s, by - (h - 18f) * s, x + (a + 14f) * s, by - (h - 2f) * s, 5f * s, tr) }
        p.poly(floatArrayOf(x - 40f * s, by, x - 31f * s, by - 50f * s, x - 27f * s, by - 102f * s, x + 27f * s, by - 102f * s, x + 32f * s, by - 50f * s, x + 42f * s, by), tr); p.poly(floatArrayOf(x + 10f * s, by, x + 8f * s, by - 102f * s, x + 27f * s, by - 102f * s, x + 32f * s, by - 50f * s, x + 42f * s, by), sh); for (k in 0..2) p.line(x - 18f * s + k * 9f * s, by - 8f * s, x - 15f * s + k * 8f * s, by - 88f * s, 2f, sh, 0.6f)
        for ((i, q) in listOf(-66f to 134f, -38f to 160f, -8f to 168f, 24f to 164f, 54f to 148f, 78f to 126f).withIndex()) { p.ellipse(x + q.first * s, by - q.second * s, 22f * s, 12f * s, if (i % 2 == 0) K.LEAF else K.LEAF_L); p.ellipse(x + (q.first - 6f) * s, by - (q.second + 4f) * s, 11f * s, 5f * s, c("#8fd06a"), 0.8f) }
    }
    /** Old stone circles under baobabs. */
    fun circles(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 6f, 205f, 13f); baobab(p, bx - 120f, by - 24f, 1f); baobab(p, bx + 142f, by - 30f, 0.82f)
        p.ellipse(bx + 8f, by - 14f, 118f, 26f, c("#d9a06a"), 0.9f); val a = c("#b06a4a"); val sh = c("#874a31"); val l = c("#cf8c68")
        fun stone(x: Float, y: Float, h: Float, w: Float) { p.ellipse(x + 5f, y + 1f, w * 0.8f, 4f, K.BLACK, 0.18f); p.rect(x - w / 2f, y - h, w, h, a); p.rect(x + w * 0.14f, y - h, w * 0.36f, h, sh); p.ellipse(x, y, w / 2f, 3.4f, a); p.ellipse(x, y - h, w / 2f, 4f, l) }
        for (k in 0..6) { val g = Math.toRadians(200.0 + k * 23.3); stone(bx + 8f + (kotlin.math.cos(g) * 104).toFloat(), by - 14f + (kotlin.math.sin(g) * 21).toFloat(), 50f + (k * 13) % 15, 17f) }
        for (k in 0..6) { val g = Math.toRadians(164.0 - k * 24.6); stone(bx + 8f + (kotlin.math.cos(g) * 106).toFloat(), by - 14f + (kotlin.math.sin(g) * 22).toFloat(), 56f + (k * 17) % 17, 19f) }
    }
    /** The great mosque of Touba with its tall middle minaret. */
    fun touba(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 6f, 222f, 14f)
        val g = c("#7fa88a"); val gL = c("#b9d6bd"); val cr = c("#f3ead6"); val crS = c("#d6c8aa")
        fun tower(x: Float, h: Float, w: Float) { p.rect(x - w / 2f, by - h, w, h, cr); p.rect(x + w * 0.14f, by - h, w * 0.36f, h, crS); var y = 0.34f; while (y < 0.95f) { p.rect(x - w * 0.68f, by - h * y, w * 1.36f, 6f, c("#e4d4b0")); Arch.pointedOpen(p, x, by - h * y - 6f + h * 0.0f, w * 0.32f, h * 0.12f, K.WIN, 0.85f); y += 0.22f }; p.rect(x - w * 0.7f, by - h - 4f, w * 1.4f, 6f, c("#e4d4b0")); p.rect(x - w * 0.32f, by - h - 24f, w * 0.64f, 21f, cr); Arch.bulb(p, x, by - h - 22f, w * 0.9f, w * 1.1f, g, gL); Arch.finial(p, x, by - h - 22f - w * 1.1f, 11f) }
        tower(bx - 186f, 168f, 20f); tower(bx + 186f, 168f, 20f); tower(bx - 120f, 190f, 20f); tower(bx + 120f, 190f, 20f)
        tower(bx + 46f, 262f, 27f)
        for (e in intArrayOf(-1, 1)) { Arch.dome(p, bx + e * 84f, by - 82f, 34f, 32f, g, gL); Arch.finial(p, bx + e * 84f, by - 113f, 11f) }
        Arch.dome(p, bx - 18f, by - 92f, 50f, 48f, g, gL); Arch.finial(p, bx - 18f, by - 139f, 15f)
        Arch.box(p, bx - 168f, by - 82f, 336f, 82f, cr, crS, 84f); p.rect(bx - 172f, by - 88f, 344f, 7f, c("#e4d4b0")); p.rect(bx - 72f, by - 96f, 108f, 96f, cr); p.rect(bx - 76f, by - 101f, 116f, 7f, c("#e4d4b0"))
        for (k in 0..12) { val x = bx - 154f + k * 25.6f; val mid = x > bx - 72f && x < bx + 36f; Arch.horseshoe(p, x, by, 15f, if (mid) 62f else 48f, if (k == 5) K.WOOD_D else c("#6d8f86"), 0.9f); p.rect(x - 9f, by - (if (mid) 76f else 62f), 18f, 4f, c("#c98a6a")) }
        for (k in 0..3) Props.draw(p, Props.PALM, bx - 150f + k * 100f, by + 13f, 0.62f, k)
    }
    private fun abs(k: Int) = kotlin.math.abs(k)
    private fun abs(k: Float) = kotlin.math.abs(k)
}
