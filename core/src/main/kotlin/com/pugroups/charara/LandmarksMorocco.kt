package com.pugroups.charara

import com.badlogic.gdx.graphics.Color

/** The landmarks of the Morocco map: Ait Benhaddou, al-Qarawiyyin, the Koutoubia, the Hassan Tower and (the top) the Hassan II Mosque. */
internal object LandmarksMorocco {
    private val PK = Color.valueOf("#cf8a5e")
    private val PK_SH = Color.valueOf("#ab6c46")
    private val PK_L = Color.valueOf("#e2a67c")
    private val EARTH = Color.valueOf("#c98a5c")
    private val EARTH_SH = Color.valueOf("#a56c44")
    private val GRN = Color.valueOf("#1f7a4a")
    private val GRN_L = Color.valueOf("#3fa86e")
    private val CRM = Color.valueOf("#f3ead4")
    private val CRM_SH = Color.valueOf("#d6c9a8")
    private val ZB = Color.valueOf("#1f4e9a")

    /** A stepped earthen tower with diamond patterns at the top. */
    private fun ksar(p: Painter, cx: Float, base: Float, w: Float, h: Float, c: Color, sh: Color) {
        p.rect(cx - w / 2f, base - h, w, h, c)
        p.rect(cx + w * 0.2f, base - h, w * 0.3f, h, sh)
        p.rect(cx - w / 2f - 2f, base - h - 4f, w + 4f, 5f, sh)
        p.rect(cx - w / 2f - 2f, base - h - 12f, 9f, 9f, c); p.rect(cx + w / 2f - 7f, base - h - 12f, 9f, 9f, c)
        Arch.sebka(p, cx - w / 2f + 3f, base - h + 6f, w - 6f, 22f, sh, 0.75f)
        p.rect(cx - 3f, base - h * 0.45f, 6f, 12f, K.DARK, 0.85f)
    }

    fun aitBenhaddou(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 5f, 200f, 13f)
        p.ellipse(bx, by + 6f, 205f, 11f, Color.valueOf("#dfc58f"), 0.8f)
        p.poly(floatArrayOf(bx - 200f, by, bx - 150f, by - 40f, bx - 60f, by - 70f, bx + 60f, by - 70f, bx + 150f, by - 36f, bx + 200f, by), EARTH_SH, 0.6f)
        ksar(p, bx - 160f, by, 46f, 70f, EARTH, EARTH_SH)
        ksar(p, bx - 104f, by, 52f, 96f, PK, PK_SH)
        ksar(p, bx - 40f, by - 10f, 62f, 120f, EARTH, EARTH_SH)
        ksar(p, bx + 30f, by - 8f, 50f, 84f, PK_L, PK_SH)
        ksar(p, bx + 84f, by, 58f, 108f, PK, PK_SH)
        ksar(p, bx + 148f, by, 44f, 66f, EARTH, EARTH_SH)
        p.rect(bx - 190f, by - 20f, 380f, 20f, EARTH)
        p.rect(bx - 190f, by - 24f, 380f, 5f, EARTH_SH)
        Arch.horseshoe(p, bx, by, 26f, 36f, K.DARK, 0.9f)
        Props.draw(p, Props.PALM, bx - 215f, by + 12f, 0.95f, 2)
        Props.draw(p, Props.PALM, bx + 212f, by + 12f, 0.9f, 4)
    }

    fun qarawiyyin(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 5f, 190f, 13f)
        // the long green-tiled roof over the prayer hall
        Arch.box(p, bx - 170f, by - 70f, 340f, 70f, CRM, CRM_SH, 70f)
        p.quad(bx - 150f, by - 118f, bx + 150f, by - 118f, bx + 182f, by - 70f, bx - 182f, by - 70f, GRN_L, GRN_L, GRN, GRN)
        for (i in 0..16) p.line(bx - 150f + i * 18f, by - 118f, bx - 182f + i * 21.4f, by - 70f, 1.5f, GRN, 0.7f)
        p.rect(bx - 182f, by - 72f, 364f, 5f, Color.valueOf("#7b5a2f"))
        for (i in 0..7) {
            val x = bx - 140f + i * 40f
            if (i == 3 || i == 4) continue
            Arch.horseshoe(p, x, by, 22f, 42f, K.DARK, 0.85f)
        }
        // the gate with a band of zellige
        p.rect(bx - 40f, by - 94f, 80f, 94f, CRM)
        p.rect(bx + 16f, by - 94f, 24f, 94f, CRM_SH)
        p.rect(bx - 44f, by - 100f, 88f, 8f, GRN)
        p.rect(bx - 44f, by - 84f, 88f, 5f, ZB)
        Arch.voussoirs(p, bx, by, 40f, 64f, ZB, CRM, 5f)
        Arch.horseshoe(p, bx, by, 40f, 64f, K.DARK, 0.95f)
        // the minaret
        Arch.squareMinaret(p, bx + 130f, by - 70f, 36f, 100f, CRM, CRM_SH, GRN, true)
        Props.draw(p, Props.PALM, bx - 205f, by + 12f, 0.9f, 1)
        Arch.tree(p, bx + 204f, by + 6f, 0.8f, Color.valueOf("#e88a2e"), Color.valueOf("#f2a84a"), Color.valueOf("#2e8040"))
    }

    private fun spire(p: Painter, cx: Float, y: Float) {
        p.line(cx, y, cx, y - 30f, 2.4f, K.GOLD)
        p.circle(cx, y - 8f, 6f, K.GOLD); p.circle(cx, y - 18f, 4.6f, K.GOLD); p.circle(cx, y - 26f, 3.4f, K.GOLD)
        p.circle(cx, y - 33f, 2.6f, K.GOLD)
    }

    fun koutoubia(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 5f, 190f, 13f)
        Arch.box(p, bx - 180f, by - 50f, 360f, 50f, CRM, CRM_SH, 70f)
        p.rect(bx - 184f, by - 56f, 368f, 7f, PK_L)
        Arch.merlons(p, bx - 182f, by - 56f, 364f, 18, 8f, CRM, CRM_SH)
        for (i in 0..8) { val x = bx - 160f + i * 40f; if (kotlin.math.abs(x - bx) < 40f) continue; Arch.horseshoe(p, x, by, 20f, 32f, K.DARK, 0.8f) }
        Arch.squareMinaret(p, bx, by - 50f, 62f, 150f, PK, PK_SH, PK_L, true)
        p.rect(bx - 22f, by - 214f, 44f, 14f, GRN)
        spire(p, bx, by - 218f)
        Props.draw(p, Props.PALM, bx - 215f, by + 12f, 0.9f, 3)
        Props.draw(p, Props.PALM, bx + 215f, by + 12f, 0.95f, 5)
    }

    fun hassanTower(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 5f, 200f, 13f)
        // the field of columns
        for (i in 0..12) {
            val x = bx - 190f + i * 22f
            val h = 24f + ((i * 7) % 5) * 7f
            p.rect(x - 6f, by - h, 12f, h, PK_L)
            p.rect(x + 1f, by - h, 5f, h, PK_SH)
            p.rect(x - 8f, by - h - 3f, 16f, 4f, PK)
        }
        // the tower
        p.rect(bx + 46f, by - 168f, 66f, 168f, PK)
        p.rect(bx + 82f, by - 168f, 30f, 168f, PK_SH)
        for (k in 0..3) {
            val y = by - 150f + k * 34f
            p.rect(bx + 54f, y, 50f, 22f, PK_SH, 0.35f)
            Arch.pointedOpen(p, bx + 66f, y + 22f, 11f, 20f, PK_SH, 0.8f)
            Arch.pointedOpen(p, bx + 92f, y + 22f, 11f, 20f, PK_SH, 0.8f)
        }
        Arch.sebka(p, bx + 48f, by - 166f, 62f, 24f, PK_SH, 0.7f)
        p.rect(bx + 42f, by - 174f, 74f, 8f, PK_L)
        Arch.merlons(p, bx + 44f, by - 174f, 70f, 4, 8f, PK, PK_SH)
        // the mausoleum with its green roof
        p.rect(bx - 150f, by - 60f - 0f, 0f, 0f, PK)
        p.rect(bx + 140f, by - 58f, 80f, 58f, CRM)
        p.rect(bx + 190f, by - 58f, 30f, 58f, CRM_SH)
        p.tri(bx + 130f, by - 58f, bx + 230f, by - 58f, bx + 180f, by - 100f, GRN)
        p.tri(bx + 180f, by - 58f, bx + 230f, by - 58f, bx + 180f, by - 100f, GRN_L, GRN_L, GRN_L, 0.0f)
        Arch.horseshoe(p, bx + 168f, by, 22f, 36f, K.DARK, 0.9f)
        Props.draw(p, Props.PALM, bx - 215f, by + 12f, 0.9f, 2)
    }

    /** The Hassan II Mosque on the edge of the Atlantic: a great hall under a green roof and the tallest minaret in the world. The top of the map. */
    fun hassanII(p: Painter, bx: Float, by: Float) {
        p.ellipse(bx, by + 16f, 230f, 18f, K.SHALLOW_IN, 0.55f)
        p.ellipse(bx, by + 12f, 216f, 12f, K.FOAM, 0.6f)
        p.rect(bx - 210f, by - 14f, 420f, 22f, CRM_SH)
        p.rect(bx - 210f, by - 18f, 420f, 6f, CRM)
        // the hall with its green pyramid roof
        Arch.box(p, bx - 190f, by - 96f, 270f, 82f, CRM, CRM_SH, 70f)
        p.quad(bx - 150f, by - 146f, bx + 40f, by - 146f, bx + 90f, by - 96f, bx - 200f, by - 96f, GRN_L, GRN_L, GRN, GRN)
        for (i in 0..9) p.line(bx - 150f + i * 21f, by - 146f, bx - 200f + i * 32f, by - 96f, 1.4f, GRN, 0.7f)
        p.rect(bx - 202f, by - 100f, 294f, 6f, Color.valueOf("#c9a45a"))
        for (i in 0..5) {
            val x = bx - 160f + i * 44f
            Arch.voussoirs(p, x, by - 14f, 30f, 62f, ZB, CRM, 4f)
            Arch.horseshoe(p, x, by - 14f, 30f, 62f, K.DARK, 0.85f)
            Arch.horseshoe(p, x, by - 14f, 20f, 52f, K.WIN, 0.25f)
        }
        // the minaret
        val mx = bx + 140f
        p.rect(mx - 22f, by - 330f, 44f, 316f, CRM)
        p.rect(mx + 6f, by - 330f, 16f, 316f, CRM_SH)
        for (k in 0..10) { p.rect(mx - 22f, by - 40f - k * 28f, 44f, 5f, if (k % 2 == 0) GRN else ZB, 0.9f) }
        for (k in 0..8) Arch.pointedOpen(p, mx - 7f, by - 60f - k * 30f, 7f, 18f, K.DARK, 0.7f)
        Arch.sebka(p, mx - 20f, by - 326f, 40f, 40f, GRN, 0.6f)
        p.rect(mx - 27f, by - 338f, 54f, 10f, GRN)
        p.rect(mx - 17f, by - 364f, 34f, 28f, CRM); p.rect(mx + 3f, by - 364f, 14f, 28f, CRM_SH)
        Arch.cone(p, mx, by - 364f, 38f, 22f, GRN, GRN_L)
        spire(p, mx, by - 384f)
        Props.draw(p, Props.PALM, bx - 235f, by + 8f, 0.9f, 4)
    }
}
