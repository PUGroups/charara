package com.pugroups.charara

import com.badlogic.gdx.graphics.Color

/** The landmarks of Libya, Sudan, Mauritania, Somalia, Djibouti and the Comoros. */
internal object LandmarksAfrica {
    private fun c(s: String) = Color.valueOf(s)
    private val ST = c("#e3c894"); private val ST_SH = c("#bf9f68"); private val ST_L = c("#f2dfb6")
    private val RD = c("#c4694a"); private val RD_SH = c("#9c4c32"); private val RD_L = c("#dd8d6c")
    private val WH = c("#fbf7ee"); private val WH_SH = c("#d9d3c6")
    private val MD = c("#d2a26c"); private val MD_SH = c("#a97c4b")
    private val DK = c("#5d4c43"); private val DK_L = c("#806a5c")
    private val GR = c("#3f8f55"); private val GR_L = c("#66b26b")

    private fun shore(p: Painter, bx: Float, by: Float, w: Float) {
        p.ellipse(bx, by + 10f, w, 16f, K.SHALLOW_IN, 0.5f)
        p.ellipse(bx, by + 6f, w * 0.93f, 10f, K.FOAM, 0.5f)
        p.ellipse(bx, by + 3f, w * 0.85f, 9f, K.CLIFF_M)
    }

    // ---------- Libya ----------
    fun tripoli(p: Painter, bx: Float, by: Float) {
        shore(p, bx, by, 195f)
        Arch.box(p, bx - 150f, by - 86f, 300f, 86f, RD, RD_SH, 80f)
        p.poly(floatArrayOf(bx - 168f, by, bx - 150f, by - 60f, bx - 150f, by), RD_SH)
        p.rect(bx - 154f, by - 92f, 308f, 7f, RD_L)
        Arch.merlons(p, bx - 152f, by - 92f, 304f, 15, 8f, RD, RD_SH)
        for ((x, w, h) in listOf(Triple(-128f, 54f, 122f), Triple(118f, 62f, 112f))) {
            p.rect(bx + x - w / 2f, by - h, w, h, RD); p.rect(bx + x + w * 0.16f, by - h, w * 0.34f, h, RD_SH)
            p.rect(bx + x - w / 2f - 3f, by - h - 5f, w + 6f, 7f, RD_L)
            Arch.merlons(p, bx + x - w / 2f, by - h - 5f, w, 5, 8f, RD, RD_SH)
        }
        for (i in 0..4) Arch.window(p, bx - 72f + i * 34f, by - 66f, 11f, 20f)
        Arch.horseshoe(p, bx - 4f, by, 34f, 46f, K.DARK, 0.92f)
        p.rect(bx + 2f, by - 176f, 3f, 86f, K.WOOD_D)
        p.quad(bx + 5f, by - 176f, bx + 44f, by - 170f, bx + 44f, by - 152f, bx + 5f, by - 154f, GR, GR, GR, GR)
        Props.draw(p, Props.PALM, bx - 192f, by + 12f, 0.95f, 1)
        Props.draw(p, Props.PALM, bx + 186f, by + 14f, 0.85f, 4)
    }

    fun ghadames(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 5f, 195f, 13f)
        val h = floatArrayOf(58f, 82f, 68f, 98f, 74f, 88f, 60f)
        for (i in 0..6) {
            val x = bx - 168f + i * 48f
            p.rect(x, by - h[i], 47f, h[i], WH); p.rect(x + 33f, by - h[i], 14f, h[i], WH_SH)
            // the pointed corners of the roofs
            for (e in floatArrayOf(0f, 40f)) p.tri(x + e, by - h[i] + 1f, x + e + 7f, by - h[i] + 1f, x + e + 3.5f, by - h[i] - 13f, WH)
            for (k in 0..1) p.tri(x + 9f + k * 15f, by - h[i] + 22f, x + 19f + k * 15f, by - h[i] + 22f, x + 14f + k * 15f, by - h[i] + 12f, c("#b5452f"))
            if (i % 2 == 1) Arch.roundOpen(p, x + 20f, by, 22f, 36f, K.DARK, 0.88f) else p.rect(x + 12f, by - 26f, 13f, 26f, K.WOOD_D)
        }
        p.rect(bx - 30f, by - 142f, 26f, 60f, WH); p.rect(bx - 13f, by - 142f, 9f, 60f, WH_SH)
        p.tri(bx - 32f, by - 141f, bx - 2f, by - 141f, bx - 17f, by - 164f, WH)
        Props.draw(p, Props.PALM, bx - 190f, by + 10f, 1f, 2); Props.draw(p, Props.PALM, bx + 190f, by + 12f, 1.1f, 5); Props.draw(p, Props.PALM, bx + 160f, by + 16f, 0.8f, 3)
    }

    /** The arch of Severus in Leptis Magna with a row of columns on each side. */
    fun leptis(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 6f, 225f, 14f)
        p.rect(bx - 212f, by - 8f, 424f, 9f, ST_SH)
        for (e in intArrayOf(-1, 1)) {
            for (k in 0..3) { val x = bx + e * (108f + k * 30f); Arch.column(p, x, by - 8f, 92f - (if (k == 3) 34f else 0f), 13f, ST_L, ST_SH) }
            p.rect(bx + (if (e < 0) -180f else 98f), by - 116f, 82f, 13f, ST); p.rect(bx + (if (e < 0) -180f else 98f), by - 106f, 82f, 4f, ST_SH)
        }
        p.rect(bx - 86f, by - 172f, 172f, 164f, ST); p.rect(bx + 42f, by - 172f, 44f, 164f, ST_SH)
        Arch.roundOpen(p, bx, by - 8f, 62f, 116f, K.SAND_L); Arch.roundOpen(p, bx + 5f, by - 8f, 50f, 108f, c("#a9d6e8"))
        for (x in floatArrayOf(-74f, -46f, 46f, 74f)) Arch.column(p, bx + x, by - 8f, 128f, 13f, ST_L, ST_SH)
        p.rect(bx - 92f, by - 154f, 184f, 10f, ST_L)
        for (i in 0..11) p.rect(bx - 84f + i * 14.6f, by - 170f, 8f, 12f, ST_SH, 0.6f)
        p.rect(bx - 96f, by - 184f, 192f, 13f, ST_L); p.rect(bx - 96f, by - 174f, 192f, 3f, ST_SH)
        // the broken gables
        p.tri(bx - 90f, by - 184f, bx - 24f, by - 184f, bx - 24f, by - 214f, ST); p.tri(bx + 90f, by - 184f, bx + 24f, by - 184f, bx + 24f, by - 214f, ST_SH)
        p.circle(bx - 226f, by - 3f, 9f, ST); p.rrect(bx + 216f, by - 12f, 30f, 12f, 5f, ST_SH)
        Props.draw(p, Props.OLIVE, bx - 236f, by + 8f, 0.9f, 2)
    }

    // ---------- Sudan ----------
    fun suakin(p: Painter, bx: Float, by: Float) {
        shore(p, bx, by, 190f)
        val hs = floatArrayOf(74f, 104f, 88f, 60f, 96f)
        for (i in 0..4) {
            val x = bx - 150f + i * 60f
            p.rect(x, by - hs[i], 56f, hs[i], WH); p.rect(x + 40f, by - hs[i], 16f, hs[i], WH_SH)
            p.rect(x - 2f, by - hs[i] - 5f, 60f, 6f, WH_SH)
            for (f in 1..(hs[i] / 34f).toInt()) { p.rrect(x + 12f, by - hs[i] + (f - 1) * 32f + 10f, 24f, 20f, 3f, K.WOOD); for (k in 0..2) p.line(x + 17f + k * 7f, by - hs[i] + (f - 1) * 32f + 11f, x + 17f + k * 7f, by - hs[i] + (f - 1) * 32f + 29f, 1.3f, K.WOOD_D) }
            Arch.roundOpen(p, x + 20f, by, 16f, 26f, K.WOOD_D)
        }
        p.rect(bx + 98f, by - 150f, 20f, 54f, WH); p.rect(bx + 109f, by - 150f, 9f, 54f, WH_SH); p.rect(bx + 94f, by - 122f, 28f, 5f, K.WOOD); Arch.cone(p, bx + 108f, by - 150f, 22f, 22f, GR, GR_L); Arch.finial(p, bx + 108f, by - 172f, 9f)
        p.quad(bx - 196f, by + 8f, bx - 150f, by + 8f, bx - 160f, by + 20f, bx - 188f, by + 20f, K.WOOD, K.WOOD, K.WOOD_D, K.WOOD_D)
        p.line(bx - 172f, by + 8f, bx - 172f, by - 34f, 2.4f, K.WOOD_D); p.tri(bx - 170f, by - 32f, bx - 170f, by + 2f, bx - 148f, by + 2f, K.WHITE)
    }

    fun barkal(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 5f, 200f, 13f)
        p.poly(floatArrayOf(bx - 170f, by, bx - 128f, by - 96f, bx - 104f, by - 126f, bx + 96f, by - 126f, bx + 128f, by - 88f, bx + 176f, by), c("#cf9a62"))
        p.poly(floatArrayOf(bx + 40f, by, bx + 60f, by - 126f, bx + 96f, by - 126f, bx + 128f, by - 88f, bx + 176f, by), c("#a8743f"))
        p.poly(floatArrayOf(bx - 128f, by - 10f, bx - 122f, by - 100f, bx - 112f, by - 128f, bx - 104f, by - 98f, bx - 100f, by - 10f), c("#dcab72"))
        for (k in 1..4) p.line(bx - 150f + k * 8f, by - 24f * k, bx + 150f - k * 10f, by - 24f * k - 4f, 1.6f, c("#a8743f"), 0.55f)
        for (k in 0..5) Arch.column(p, bx - 70f + k * 27f, by, 40f - (k * 7) % 16, 9f, ST_L, ST_SH)
        p.rect(bx - 76f, by - 48f, 64f, 7f, ST)
        for (e in floatArrayOf(-150f, 128f)) { p.rrect(bx + e, by - 16f, 36f, 14f, 6f, ST_SH); p.circle(bx + e + 32f, by - 19f, 8f, ST) }
        Props.draw(p, Props.PALM, bx + 196f, by + 12f, 1f, 3)
    }

    /** The steep pyramids of Meroe with their little chapels. */
    fun meroe(p: Painter, bx: Float, by: Float) {
        p.ellipse(bx, by + 6f, 235f, 15f, K.DUNE, 0.9f); p.ellipse(bx - 120f, by + 10f, 120f, 10f, K.DUNE_L, 0.8f)
        fun pyr(x: Float, base: Float, w: Float, h: Float, cut: Boolean) {
            val top = if (cut) 0.16f else 0.05f
            p.poly(floatArrayOf(x - w / 2f, base, x - w * top, base - h, x + w * top, base - h, x + w / 2f, base), c("#c98d55"))
            p.poly(floatArrayOf(x + w * 0.1f, base, x + w * 0.02f, base - h, x + w * top, base - h, x + w / 2f, base), c("#9c6638"))
            var k = 1
            while (k * 11f < h) { val u = k * 11f / h; val hw = w / 2f + (w * top - w / 2f) * u; p.line(x - hw, base - k * 11f, x + hw, base - k * 11f, 1.3f, c("#8a582f"), 0.5f); k++ }
            p.rect(x - w * 0.17f, base - h * 0.27f, w * 0.34f, h * 0.27f, ST); p.poly(floatArrayOf(x - w * 0.2f, base, x - w * 0.16f, base - h * 0.32f, x - w * 0.06f, base - h * 0.32f, x - w * 0.06f, base), ST_L); p.poly(floatArrayOf(x + w * 0.06f, base, x + w * 0.06f, base - h * 0.32f, x + w * 0.16f, base - h * 0.32f, x + w * 0.2f, base), ST_SH)
            p.rect(x - w * 0.055f, base - h * 0.2f, w * 0.11f, h * 0.2f, K.DARK)
        }
        pyr(bx - 170f, by - 10f, 74f, 98f, true); pyr(bx + 172f, by - 8f, 70f, 90f, false); pyr(bx - 92f, by - 4f, 96f, 142f, false); pyr(bx + 96f, by - 2f, 94f, 132f, true); pyr(bx + 2f, by + 4f, 118f, 186f, false)
        Props.draw(p, Props.AGAVE, bx - 222f, by + 10f, 0.8f, 2)
    }

    // ---------- Mauritania ----------
    fun pirogues(p: Painter, bx: Float, by: Float) {
        shore(p, bx, by, 180f)
        p.ellipse(bx, by - 34f, 150f, 12f, c("#ecd29c"))
        for (k in 0..2) { val x = bx - 90f + k * 80f; p.rect(x, by - 74f, 50f, 34f, c("#8fd0c4")); p.rect(x + 36f, by - 74f, 14f, 34f, c("#6aa89c")); p.rect(x - 4f, by - 80f, 58f, 7f, K.WHITE); p.rect(x + 8f, by - 62f, 12f, 22f, K.WOOD_D) }
        val cs = listOf("#d8413a", "#2f86c9", "#f3c13a", "#3f9e4d")
        for (k in 0..3) {
            val x = bx - 120f + k * 78f; val y = by - (k % 2) * 16f
            p.poly(floatArrayOf(x - 52f, y - 26f, x - 34f, y - 8f, x + 34f, y - 8f, x + 54f, y - 30f, x + 30f, y + 6f, x - 28f, y + 6f), K.WOOD)
            p.poly(floatArrayOf(x - 44f, y - 17f, x - 34f, y - 8f, x + 34f, y - 8f, x + 45f, y - 19f, x + 38f, y - 6f, x - 36f, y - 6f), c(cs[k]))
            p.line(x - 34f, y - 1f, x + 34f, y - 1f, 2.6f, K.WHITE, 0.9f)
            for (q in -1..1) p.circle(x + q * 16f, y - 4f, 2.6f, c(cs[(k + 1) % 4]))
        }
    }

    fun ouadane(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 5f, 195f, 13f)
        p.poly(floatArrayOf(bx - 196f, by, bx - 150f, by - 50f, bx - 60f, by - 82f, bx + 70f, by - 78f, bx + 150f, by - 44f, bx + 196f, by), c("#c08a55"))
        val r = intArrayOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11)
        for (i in r) { val x = bx - 160f + (i % 6) * 56f + (i / 6) * 22f; val y = by - 4f - (i / 6) * 42f - (if (i % 6 in 1..4) 10f else 0f); val h = 34f + (i * 13) % 20
            p.rect(x, y - h, 44f, h, MD); p.rect(x + 31f, y - h, 13f, h, MD_SH); p.rect(x - 1f, y - h - 3f, 46f, 4f, c("#e4bd8c")); p.rect(x + 8f, y - 20f, 10f, 20f, K.DARK, 0.85f); for (q in 0..2) p.line(x, y - h + 9f + q * 9f, x + 44f, y - h + 9f + q * 9f, 1f, MD_SH, 0.6f) }
        p.rect(bx - 14f, by - 176f, 32f, 92f, MD); p.rect(bx + 6f, by - 176f, 12f, 92f, MD_SH); for (e in floatArrayOf(-14f, 10f)) p.rect(bx + e, by - 188f, 8f, 13f, MD)
        Props.draw(p, Props.PALM, bx - 200f, by + 12f, 1f, 2); Props.draw(p, Props.PALM, bx + 204f, by + 14f, 1.05f, 6)
    }

    /** The old mosque of Chinguetti: dry stone, a square minaret with egg-shaped tips, sand at its foot. */
    fun chinguetti(p: Painter, bx: Float, by: Float) {
        p.ellipse(bx, by + 6f, 225f, 15f, K.DUNE, 0.9f)
        fun stone(x: Float, y: Float, w: Float, h: Float, sh: Float) {
            p.rect(x, y, w, h, c("#c9a070")); p.rect(x + w - sh, y, sh, h, c("#9b7446"))
            var q = 0; while (q * 9f < h - 4f) { p.line(x, y + 7f + q * 9f, x + w, y + 7f + q * 9f, 1f, c("#8a6539"), 0.5f); q++ }
        }
        stone(bx - 195f, by - 58f, 390f, 58f, 90f)
        for (i in 0..5) p.rect(bx - 178f + i * 34f, by - 30f, 12f, 30f, K.DARK, 0.85f)
        stone(bx - 60f, by - 86f, 120f, 86f, 34f)
        stone(bx + 26f, by - 232f, 66f, 232f, 24f)
        p.rect(bx + 20f, by - 238f, 78f, 8f, c("#e0bd8e"))
        for (e in floatArrayOf(24f, 84f)) { p.rect(bx + e, by - 254f, 10f, 17f, c("#c9a070")); p.ellipse(bx + e + 5f, by - 260f, 7f, 10f, WH) }
        p.rect(bx + 54f, by - 266f, 10f, 30f, c("#c9a070")); p.ellipse(bx + 59f, by - 274f, 8f, 12f, WH)
        for (k in 0..2) p.rect(bx + 48f, by - 214f + k * 46f, 12f, 20f, K.DARK, 0.85f)
        p.ellipse(bx - 130f, by + 2f, 110f, 15f, K.DUNE_L); p.ellipse(bx + 150f, by + 3f, 90f, 12f, K.DUNE_L)
        Props.draw(p, Props.PALM, bx - 214f, by + 12f, 1.05f, 1); Props.draw(p, Props.PALM, bx + 216f, by + 14f, 1f, 4)
    }

    // ---------- Somalia ----------
    fun lighthouse(p: Painter, bx: Float, by: Float) {
        shore(p, bx, by, 165f)
        p.poly(floatArrayOf(bx - 130f, by, bx - 112f, by - 30f, bx - 40f, by - 40f, bx + 80f, by - 34f, bx + 130f, by), c("#cdb58c"))
        for (i in 0..3) { val x = bx - 104f + i * 44f; if (i == 2) continue; Arch.box(p, x, by - 74f + (i % 2) * 10f, 40f, 48f, WH, WH_SH, 12f); Arch.roundOpen(p, x + 14f, by - 26f, 12f, 20f, K.DARK, 0.85f) }
        p.poly(floatArrayOf(bx - 26f, by - 34f, bx - 17f, by - 176f, bx + 17f, by - 176f, bx + 26f, by - 34f), WH)
        p.poly(floatArrayOf(bx + 8f, by - 34f, bx + 6f, by - 176f, bx + 17f, by - 176f, bx + 26f, by - 34f), WH_SH)
        for (k in 0..2) { val y = by - 66f - k * 44f; val w = 24f - k * 2.8f; p.quad(bx - w, y, bx + w, y, bx + w + 1f, y + 15f, bx - w - 1f, y + 15f, c("#3f7fc0"), c("#3f7fc0"), c("#3f7fc0"), c("#3f7fc0")) }
        p.rect(bx - 24f, by - 183f, 48f, 8f, DK); p.rect(bx - 12f, by - 206f, 24f, 24f, K.WIN_GLOW); p.glow(bx, by - 195f, 44f, K.GOLD_L, 0.55f); Arch.cone(p, bx, by - 205f, 34f, 18f, RD, RD_L)
        Props.draw(p, Props.PALM, bx + 140f, by + 10f, 0.95f, 2)
    }

    fun laasGeel(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 5f, 190f, 13f)
        p.poly(floatArrayOf(bx - 180f, by, bx - 164f, by - 60f, bx - 110f, by - 112f, bx - 30f, by - 136f, bx + 60f, by - 124f, bx + 130f, by - 82f, bx + 180f, by), c("#b8855c"))
        p.poly(floatArrayOf(bx + 60f, by, bx + 40f, by - 128f, bx + 60f, by - 124f, bx + 130f, by - 82f, bx + 180f, by), c("#93643f"))
        p.ellipse(bx - 30f, by - 30f, 104f, 46f, c("#e6c79c")); p.rect(bx - 134f, by - 28f, 208f, 28f, c("#e6c79c")); p.ellipse(bx - 30f, by - 62f, 110f, 20f, c("#80543a"), 0.55f)
        // signs painted in red and white: suns, hands of rays, rows of strokes
        for (k in 0..3) { val x = bx - 104f + k * 48f; val y = by - 30f - (k % 2) * 8f; p.circle(x, y, 9f, RD); p.circle(x, y, 5f, WH); for (q in 0..7) { val g = q * 0.785f; p.line(x + kotlin.math.cos(g) * 11f, y + kotlin.math.sin(g) * 11f, x + kotlin.math.cos(g) * 16f, y + kotlin.math.sin(g) * 16f, 2f, RD) } }
        for (k in 0..8) p.line(bx - 116f + k * 20f, by - 10f, bx - 112f + k * 20f, by - 2f, 2.4f, if (k % 2 == 0) RD_SH else WH)
        Props.draw(p, Props.AGAVE, bx - 196f, by + 8f, 1f, 3); Arch.tree(p, bx + 192f, by + 6f, 0.9f)
    }

    /** The Fakr ad-Din mosque in old Mogadishu. */
    fun fakrAdDin(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 6f, 210f, 14f)
        Arch.box(p, bx - 185f, by - 70f, 370f, 70f, WH, WH_SH, 84f)
        p.rect(bx - 189f, by - 77f, 378f, 8f, c("#e9e2d2")); Arch.merlons(p, bx - 187f, by - 77f, 374f, 19, 7f, WH, WH_SH)
        for (i in 0..8) { val x = bx - 160f + i * 40f; if (i == 4) continue; Arch.roundOpen(p, x, by, 20f, 46f, c("#2f6f95"), 0.85f) }
        Arch.cap(p, bx - 66f, by - 80f, 32f, 34f, c("#6fb7d8"), K.WHITE); Arch.finial(p, bx - 66f, by - 114f, 10f)
        Arch.cone(p, bx + 66f, by - 78f, 66f, 46f, c("#6fb7d8"), K.WHITE); Arch.finial(p, bx + 66f, by - 124f, 10f)
        p.rect(bx - 34f, by - 104f, 68f, 104f, c("#f3eddd")); p.rect(bx + 14f, by - 104f, 20f, 104f, WH_SH); p.rect(bx - 39f, by - 110f, 78f, 7f, c("#6fb7d8")); Arch.roundOpen(p, bx, by, 34f, 74f, K.WOOD_D); Arch.roundOpen(p, bx, by, 24f, 62f, K.DARK)
        p.rect(bx - 14f, by - 190f, 28f, 82f, WH); p.rect(bx + 4f, by - 190f, 10f, 82f, WH_SH); p.rect(bx - 18f, by - 158f, 36f, 5f, c("#6fb7d8")); p.rect(bx - 19f, by - 195f, 38f, 7f, c("#6fb7d8")); Arch.window(p, bx, by - 184f, 9f, 18f); Arch.cap(p, bx, by - 194f, 14f, 15f, c("#6fb7d8"), K.WHITE); Arch.finial(p, bx, by - 208f, 11f)
        Props.draw(p, Props.PALM, bx - 212f, by + 12f, 1.05f, 2); Props.draw(p, Props.PALM, bx + 212f, by + 12f, 1f, 5)
    }

    // ---------- Djibouti ----------
    fun assal(p: Painter, bx: Float, by: Float) {
        p.poly(floatArrayOf(bx - 190f, by - 20f, bx - 130f, by - 84f, bx - 70f, by - 46f, bx - 6f, by - 98f, bx + 64f, by - 48f, bx + 122f, by - 88f, bx + 190f, by - 20f), DK)
        p.poly(floatArrayOf(bx - 6f, by - 98f, bx + 64f, by - 48f, bx + 30f, by - 24f, bx + 6f, by - 60f), DK_L)
        p.poly(floatArrayOf(bx - 130f, by - 84f, bx - 70f, by - 46f, bx - 90f, by - 24f, bx - 116f, by - 56f), DK_L)
        p.ellipse(bx, by - 2f, 192f, 30f, K.WHITE); p.ellipse(bx, by - 4f, 172f, 23f, c("#bfeee6")); p.ellipse(bx, by - 5f, 146f, 17f, c("#3fc0c4")); p.ellipse(bx - 30f, by - 8f, 90f, 8f, c("#8fe6e4"), 0.7f)
        for ((x, s) in listOf(-160f to 14f, -120f to 9f, 132f to 16f, 162f to 10f, 40f to 8f)) { p.tri(bx + x - s, by + 14f, bx + x + s, by + 14f, bx + x, by + 14f - s * 1.5f, K.WHITE); p.tri(bx + x, by + 14f, bx + x + s, by + 14f, bx + x, by + 14f - s * 1.5f, c("#d5e4ea")) }
    }

    fun chimneys(p: Painter, bx: Float, by: Float) {
        p.ellipse(bx, by + 5f, 200f, 14f, c("#d9c08c")); p.ellipse(bx + 90f, by + 6f, 80f, 8f, c("#8fd0d8"))
        val q = listOf(floatArrayOf(-150f, 44f, 84f), floatArrayOf(-100f, 36f, 126f), floatArrayOf(-52f, 52f, 102f), floatArrayOf(4f, 46f, 160f), floatArrayOf(56f, 40f, 112f), floatArrayOf(104f, 50f, 138f), floatArrayOf(158f, 40f, 78f))
        for ((i, t) in q.withIndex()) {
            val x = bx + t[0]; val w = t[1]; val h = t[2]
            p.poly(floatArrayOf(x - w / 2f, by, x - w * 0.36f, by - h * 0.5f, x - w * 0.16f, by - h, x + w * 0.08f, by - h * 0.97f, x + w * 0.3f, by - h * 0.55f, x + w / 2f, by), c("#b99a72"))
            p.poly(floatArrayOf(x + w * 0.06f, by, x + w * 0.02f, by - h * 0.97f, x + w * 0.08f, by - h * 0.97f, x + w * 0.3f, by - h * 0.55f, x + w / 2f, by), c("#8f7250"))
            for (k in 1..4) p.line(x - w * (0.42f - 0.05f * k), by - h * 0.18f * k, x + w * (0.42f - 0.07f * k), by - h * 0.18f * k - 3f, 1.6f, c("#7d6244"), 0.5f)
            if (i % 2 == 1) for (k in 0..2) p.circle(x - 3f + k * 7f, by - h - 10f - k * 13f, 8f + k * 4f, K.WHITE, 0.5f - k * 0.12f)
        }
        Props.draw(p, Props.REEDS, bx + 60f, by + 12f, 1f, 1); Props.draw(p, Props.AGAVE, bx - 196f, by + 8f, 0.8f, 1)
    }

    /** The Hamoudi mosque: a white hall of arches and one heavy round minaret with a balcony. */
    fun hamoudi(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 6f, 210f, 14f)
        for (e in intArrayOf(-1, 1)) for (k in 0..1) { val x = bx + e * (150f + k * 48f) - 22f; Arch.house(p, x, by, 44f, 56f - k * 12f, if (k == 0) c("#f3dba0") else c("#bfe0e6"), if (k == 0) c("#d2b572") else c("#93bcc4"), K.WOOD_D) }
        Arch.box(p, bx - 126f, by - 92f, 252f, 92f, WH, WH_SH, 60f)
        p.rect(bx - 131f, by - 99f, 262f, 8f, GR_L)
        for (i in 0..6) { val x = bx - 105f + i * 35f; p.tri(x - 12f, by - 98f, x + 12f, by - 98f, x, by - 114f, WH); Arch.horseshoe(p, x, by, 23f, 60f, if (i == 3) K.WOOD_D else c("#2f6f95"), 0.88f); p.rect(x - 13f, by - 70f, 26f, 4f, GR_L) }
        p.poly(floatArrayOf(bx - 27f, by - 98f, bx - 22f, by - 210f, bx + 22f, by - 210f, bx + 27f, by - 98f), WH); p.poly(floatArrayOf(bx + 8f, by - 98f, bx + 7f, by - 210f, bx + 22f, by - 210f, bx + 27f, by - 98f), WH_SH)
        for (k in 0..2) Arch.window(p, bx - 3f, by - 196f + k * 34f, 9f, 18f)
        p.rect(bx - 34f, by - 217f, 68f, 8f, GR_L); for (k in 0..8) p.rect(bx - 32f + k * 8f, by - 229f, 2.6f, 12f, WH_SH); p.rect(bx - 34f, by - 231f, 68f, 3f, WH)
        p.rect(bx - 15f, by - 254f, 30f, 38f, WH); p.rect(bx + 4f, by - 254f, 11f, 38f, WH_SH); Arch.cap(p, bx, by - 254f, 17f, 18f, GR, GR_L); Arch.finial(p, bx, by - 271f, 12f)
        Props.draw(p, Props.PALM, bx - 138f, by + 14f, 0.9f, 3); Props.draw(p, Props.PALM, bx + 138f, by + 14f, 0.95f, 1)
    }

    // ---------- Comoros ----------
    fun moroni(p: Painter, bx: Float, by: Float) {
        shore(p, bx, by, 190f)
        p.rect(bx - 160f, by - 14f, 320f, 14f, DK_L)
        for (f in 0..1) { val y = by - 14f - f * 48f; Arch.box(p, bx - 130f + f * 10f, y - 48f, 220f - f * 20f, 48f, WH, WH_SH, 46f); for (i in 0..(6 - f)) Arch.roundOpen(p, bx - 112f + f * 12f + i * 30f, y, 20f, 36f, c("#4a6f86"), 0.88f); p.rect(bx - 134f + f * 10f, y - 52f, 228f - f * 20f, 5f, c("#e9e2d2")) }
        p.rect(bx + 100f, by - 162f, 34f, 148f, WH); p.rect(bx + 121f, by - 162f, 13f, 148f, WH_SH); for (k in 0..3) Arch.roundOpen(p, bx + 115f, by - 122f + k * 32f, 11f, 18f, c("#4a6f86"), 0.88f); p.rect(bx + 95f, by - 168f, 44f, 7f, GR_L); Arch.cap(p, bx + 117f, by - 168f, 17f, 18f, GR, GR_L); Arch.finial(p, bx + 117f, by - 186f, 11f)
        for (k in 0..1) { val x = bx - 120f + k * 90f; p.quad(x - 24f, by + 6f, x + 26f, by + 6f, x + 16f, by + 18f, x - 14f, by + 18f, if (k == 0) RD else c("#2f86c9"), if (k == 0) RD else c("#2f86c9"), K.WOOD_D, K.WOOD_D) }
        Props.draw(p, Props.PALM, bx - 176f, by + 8f, 1.15f, 2)
    }

    fun mutsamudu(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 5f, 190f, 13f)
        p.poly(floatArrayOf(bx - 190f, by, bx - 130f, by - 60f, bx - 40f, by - 92f, bx + 80f, by - 88f, bx + 140f, by - 50f, bx + 190f, by), GR)
        p.poly(floatArrayOf(bx - 130f, by - 60f, bx - 40f, by - 92f, bx + 10f, by - 90f, bx - 90f, by - 20f), GR_L, 0.6f)
        Arch.box(p, bx - 70f, by - 128f, 140f, 44f, DK_L, DK, 40f); Arch.merlons(p, bx - 72f, by - 128f, 144f, 9, 9f, DK_L, DK)
        for (e in floatArrayOf(-72f, 66f)) { p.rect(bx + e - 14f, by - 142f, 30f, 60f, DK_L); p.rect(bx + e + 6f, by - 142f, 10f, 60f, DK); Arch.merlons(p, bx + e - 14f, by - 142f, 30f, 3, 8f, DK_L, DK) }
        Arch.roundOpen(p, bx, by - 84f, 22f, 32f, K.DARK); for (k in 0..2) { p.rect(bx - 44f + k * 14f, by - 116f, 18f, 4f, K.DARK) }
        for (i in 0..6) Arch.house(p, bx - 164f + i * 48f, by, 42f, 34f + (i * 11) % 16, WH, WH_SH, K.WOOD_D, if (i % 2 == 0) c("#c46a4a") else null)
        for (k in 0..2) Props.draw(p, Props.PALM, bx - 190f + k * 186f, by + 13f, 0.95f, k)
    }

    /** Mount Karthala, with a plume over its crater and ylang-ylang gardens at its foot. */
    fun karthala(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 6f, 230f, 14f)
        for (k in 0..4) p.circle(bx + 6f + k * 17f, by - 246f - k * 21f, 16f + k * 7f, K.WHITE, 0.62f - k * 0.1f)
        p.poly(floatArrayOf(bx - 225f, by, bx - 150f, by - 72f, bx - 78f, by - 168f, bx - 38f, by - 226f, bx + 42f, by - 226f, bx + 86f, by - 160f, bx + 156f, by - 70f, bx + 225f, by), c("#5f6f5c"))
        p.poly(floatArrayOf(bx + 14f, by, bx + 10f, by - 226f, bx + 42f, by - 226f, bx + 86f, by - 160f, bx + 156f, by - 70f, bx + 225f, by), c("#47554a"))
        p.ellipse(bx + 2f, by - 226f, 41f, 11f, DK); p.ellipse(bx + 2f, by - 224f, 28f, 6f, c("#e8502c")); p.glow(bx + 2f, by - 228f, 46f, c("#ff8a3c"), 0.5f)
        for (k in 0..2) p.line(bx - 22f + k * 22f, by - 216f, bx - 58f + k * 46f, by - 128f - k * 12f, 4f, c("#37423a"), 0.7f)
        p.poly(floatArrayOf(bx - 225f, by, bx - 150f, by - 72f, bx - 120f, by - 60f, bx - 60f, by - 84f, bx + 20f, by - 58f, bx + 96f, by - 80f, bx + 156f, by - 70f, bx + 225f, by), GR)
        p.poly(floatArrayOf(bx - 205f, by, bx - 140f, by - 42f, bx - 50f, by - 50f, bx + 60f, by - 34f, bx + 150f, by - 42f, bx + 210f, by), GR_L)
        for (k in 0..8) { val x = bx - 170f + k * 42f; Props.draw(p, if (k % 2 == 0) Props.PALM else Props.ROUND, x, by - 2f + (k % 3) * 5f, 0.72f, k) }
        for (k in 0..13) p.circle(bx - 160f + k * 25f, by - 12f - (k * 7) % 22, 4f, K.GOLD_L)
    }
}
