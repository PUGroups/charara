package com.pugroups.charara

import com.badlogic.gdx.graphics.Color

/** The landmarks of the Tunisia map: the Ribat of Monastir, Sidi Bou Said, the Zaytuna Mosque and (the top) the Great Mosque of Kairouan. */
internal object LandmarksTunisia {
    private val OC = Color.valueOf("#e0c48e")
    private val OC_SH = Color.valueOf("#bfa26a")
    private val OC_L = Color.valueOf("#f0dcae")
    private val WH = Color.valueOf("#fbf8f1")
    private val WH_SH = Color.valueOf("#dcd8cf")
    private val BL = Color.valueOf("#2a6fb0")
    private val MG = Color.valueOf("#d6407a")

    fun ribat(p: Painter, bx: Float, by: Float) {
        p.ellipse(bx, by + 10f, 190f, 17f, K.SHALLOW_IN, 0.5f)
        p.ellipse(bx, by + 7f, 176f, 11f, K.FOAM, 0.5f)
        p.ellipse(bx, by + 3f, 160f, 9f, K.CLIFF_M)
        Arch.box(p, bx - 140f, by - 70f, 280f, 70f, OC, OC_SH, 70f)
        p.rect(bx - 144f, by - 76f, 288f, 7f, OC_L)
        Arch.merlons(p, bx - 142f, by - 76f, 284f, 14, 8f, OC, OC_SH)
        for (sx in floatArrayOf(-140f, 140f)) {
            p.rect(bx + sx - 20f, by - 100f, 40f, 100f, OC)
            p.rect(bx + sx + 2f, by - 100f, 18f, 100f, OC_SH)
            p.rect(bx + sx - 23f, by - 106f, 46f, 7f, OC_L)
            Arch.merlons(p, bx + sx - 22f, by - 106f, 44f, 4, 8f, OC, OC_SH)
        }
        // the watchtower
        p.rect(bx + 40f, by - 150f, 36f, 80f, OC); p.rect(bx + 60f, by - 150f, 16f, 80f, OC_SH)
        p.rect(bx + 36f, by - 156f, 44f, 7f, OC_L)
        p.rect(bx + 44f, by - 186f, 28f, 30f, OC); p.rect(bx + 60f, by - 186f, 12f, 30f, OC_SH)
        Arch.dome(p, bx + 58f, by - 186f, 15f, 12f, OC_SH, OC_L)
        Arch.pointedOpen(p, bx + 56f, by - 160f, 7f, 16f, K.DARK, 0.85f)
        Arch.horseshoe(p, bx - 30f, by, 32f, 48f, K.DARK, 0.92f)
        for (i in 0..2) Arch.pointedOpen(p, bx - 100f + i * 14f, by - 36f, 6f, 18f, K.DARK, 0.75f)
        Props.draw(p, Props.PALM, bx + 200f, by + 12f, 0.9f, 3)
    }

    fun sidiBouSaid(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 5f, 190f, 13f)
        p.poly(floatArrayOf(bx - 200f, by, bx - 170f, by - 40f, bx + 170f, by - 40f, bx + 200f, by), K.CLIFF_M)
        p.rect(bx - 200f, by - 6f, 400f, 6f, K.CLIFF_D)
        val xs = floatArrayOf(-150f, -96f, -42f, 14f, 66f, 120f)
        val hs = floatArrayOf(64f, 92f, 70f, 104f, 78f, 60f)
        for (i in 0..5) {
            val x = bx + xs[i]; val h = hs[i]
            Arch.house(p, x - 26f, by - 22f, 52f, h, WH, WH_SH, BL)
            p.rect(x - 14f, by - 22f - h + 14f, 10f, 14f, BL); p.rect(x + 6f, by - 22f - h + 14f, 10f, 14f, BL)
            if (i % 2 == 0) Arch.dome(p, x, by - 22f - h - 2f, 17f, 14f, BL, K.BLUE_L)
            if (i == 3) { p.rect(x + 10f, by - 22f - h - 60f, 18f, 60f, WH); p.rect(x + 20f, by - 22f - h - 60f, 8f, 60f, WH_SH); Arch.dome(p, x + 19f, by - 22f - h - 60f, 12f, 10f, BL, K.BLUE_L); Arch.finial(p, x + 19f, by - 22f - h - 70f, 8f, true) }
            p.circle(x + 20f, by - 22f - h * 0.5f, 9f, MG); p.circle(x + 28f, by - 22f - h * 0.4f, 7f, MG, 0.9f)
        }
        p.rect(bx - 190f, by - 24f, 380f, 3f, BL)
        Arch.cypress(p, bx - 205f, by + 12f, 1.0f)
        Arch.cypress(p, bx + 205f, by + 12f, 0.9f)
    }

    fun zaytuna(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 5f, 190f, 13f)
        Arch.box(p, bx - 170f, by - 72f, 250f, 72f, OC_L, OC_SH, 60f)
        p.rect(bx - 174f, by - 78f, 258f, 7f, OC)
        Arch.merlons(p, bx - 172f, by - 78f, 254f, 12, 7f, OC_L, OC_SH)
        for (i in 0..6) {
            val x = bx - 140f + i * 36f
            Arch.horseshoe(p, x, by, 26f, 52f, K.DARK, 0.88f)
            Arch.horseshoe(p, x, by, 16f, 44f, K.WIN, 0.2f)
        }
        p.rect(bx - 170f, by - 56f, 250f, 3f, OC_SH, 0.6f)
        Arch.squareMinaret(p, bx + 130f, by, 56f, 170f, OC, OC_SH, OC_L, true)
        p.rect(bx + 112f, by - 120f, 36f, 8f, Color.valueOf("#2f8a70"), 0.8f)
        Props.draw(p, Props.PALM, bx - 205f, by + 12f, 0.9f, 2)
        Arch.tree(p, bx + 208f, by + 6f, 0.8f, K.OLIVE, K.OLIVE_L, K.OLIVE_D)
    }

    /** The Great Mosque of Kairouan: the strong walls with buttresses, the three-tiered minaret and the ribbed dome. The top of the map. */
    fun kairouan(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 6f, 215f, 14f)
        Arch.box(p, bx - 200f, by - 74f, 400f, 74f, OC, OC_SH, 90f)
        p.rect(bx - 204f, by - 80f, 408f, 7f, OC_L)
        Arch.merlons(p, bx - 202f, by - 80f, 404f, 20, 8f, OC, OC_SH)
        for (i in 0..12) { val x = bx - 190f + i * 31.6f; p.rect(x - 5f, by - 74f, 10f, 74f, OC_SH, 0.75f); p.rect(x - 6f, by - 78f, 12f, 5f, OC_L) }
        for (i in 0..11) { val x = bx - 174f + i * 31.6f; if (kotlin.math.abs(x - bx) < 60f) continue; Arch.horseshoe(p, x, by, 14f, 28f, K.DARK, 0.8f) }
        // the ribbed dome over the entrance of the prayer hall
        val dx = bx - 120f
        p.rect(dx - 32f, by - 114f, 64f, 36f, OC); p.rect(dx + 14f, by - 114f, 18f, 36f, OC_SH)
        Arch.dome(p, dx, by - 114f, 34f, 34f, OC_L, Color.WHITE)
        for (k in -3..3) p.line(dx, by - 148f, dx + k * 10f, by - 114f, 1.6f, OC_SH, 0.85f)
        Arch.finial(p, dx, by - 148f, 10f, true)
        // the minaret of three tiers
        val mx = bx + 40f
        p.rect(mx - 38f, by - 190f, 76f, 116f, OC); p.rect(mx + 14f, by - 190f, 24f, 116f, OC_SH)
        p.rect(mx - 42f, by - 196f, 84f, 8f, OC_L)
        Arch.pointedOpen(p, mx - 6f, by - 74f, 16f, 34f, K.DARK, 0.85f)
        for (k in -1..1) Arch.horseshoe(p, mx + k * 22f, by - 120f, 11f, 22f, OC_SH, 0.85f)
        p.rect(mx - 28f, by - 232f, 56f, 36f, OC); p.rect(mx + 10f, by - 232f, 18f, 36f, OC_SH)
        Arch.sebka(p, mx - 24f, by - 228f, 48f, 28f, OC_SH, 0.6f)
        p.rect(mx - 32f, by - 238f, 64f, 7f, OC_L)
        p.rect(mx - 18f, by - 264f, 36f, 28f, OC); p.rect(mx + 5f, by - 264f, 13f, 28f, OC_SH)
        Arch.pointedOpen(p, mx - 2f, by - 238f, 9f, 18f, K.DARK, 0.85f)
        Arch.dome(p, mx, by - 264f, 20f, 16f, OC_L, Color.WHITE)
        Arch.finial(p, mx, by - 278f, 10f, true)
        Props.draw(p, Props.PALM, bx - 236f, by + 12f, 0.95f, 3)
        Arch.tree(p, bx + 236f, by + 8f, 0.9f, K.OLIVE, K.OLIVE_L, K.OLIVE_D)
    }
}
