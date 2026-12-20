package com.pugroups.charara

import com.badlogic.gdx.graphics.Color

/** The landmarks of the Gaza map: the fishing harbour, Qasr al-Basha, the Sayyid Hashim Mosque and the Great Omari Mosque. */
internal object LandmarksGaza {
    private val SD = Color.valueOf("#e5d0a2")
    private val SD_SH = Color.valueOf("#c6ab78")
    private val SD_D = Color.valueOf("#a98f5e")
    private val HULL_A = Color.valueOf("#2f7fb8")
    private val HULL_B = Color.valueOf("#e5483f")
    private val HULL_C = Color.valueOf("#f0b630")

    /** A small fishing boat seen from the side: a hull with a stripe, a mast and a triangular sail. */
    private fun boat(p: Painter, x: Float, y: Float, s: Float, hull: Color) {
        p.ellipse(x, y + 3f * s, 34f * s, 5f * s, K.SHALLOW_IN, 0.6f)
        p.quad(x - 30f * s, y - 12f * s, x + 34f * s, y - 12f * s, x + 22f * s, y + 3f * s, x - 20f * s, y + 3f * s, hull, hull, hull, hull)
        p.rect(x - 28f * s, y - 12f * s, 60f * s, 3f * s, K.WASH)
        p.line(x, y - 12f * s, x, y - 62f * s, 2.2f * s, K.WOOD_D)
        p.tri(x + 2f * s, y - 60f * s, x + 2f * s, y - 16f * s, x + 34f * s, y - 16f * s, K.WASH)
        p.tri(x + 2f * s, y - 60f * s, x + 2f * s, y - 16f * s, x + 16f * s, y - 16f * s, K.WASH_SH, K.WASH_SH, K.WASH_SH, 0.8f)
        p.tri(x - 2f * s, y - 52f * s, x - 2f * s, y - 16f * s, x - 22f * s, y - 16f * s, K.OCHRE_L)
    }

    /** The fishing harbour of Gaza: a quay of stone with a small beacon tower, nets on poles and three boats. */
    fun port(p: Painter, bx: Float, by: Float) {
        p.ellipse(bx, by + 10f, 192f, 18f, K.SHALLOW_IN, 0.5f)
        p.ellipse(bx, by + 7f, 178f, 12f, K.FOAM, 0.5f)
        // the breakwater and the quay
        p.ellipse(bx - 40f, by + 3f, 150f, 9f, K.CLIFF_M)
        p.rect(bx - 190f, by - 26f, 250f, 28f, SD)
        p.rect(bx - 190f, by - 26f, 250f, 6f, SD_SH)
        p.rect(bx + 14f, by - 20f, 46f, 22f, SD_SH, 0.7f)
        for (i in 0..5) p.rect(bx - 176f + i * 42f, by - 14f, 3f, 14f, SD_D, 0.5f)
        // the beacon tower at the end of the quay
        val tx = bx + 40f
        p.rect(tx - 14f, by - 118f, 28f, 94f, K.WASH)
        p.rect(tx + 2f, by - 118f, 12f, 94f, K.WASH_SH)
        p.rect(tx - 14f, by - 90f, 28f, 8f, K.BLUE_DOOR)
        p.rect(tx - 14f, by - 62f, 28f, 8f, K.BLUE_DOOR)
        p.rect(tx - 20f, by - 124f, 40f, 8f, K.TRIM)
        p.rrect(tx - 10f, by - 146f, 20f, 24f, 4f, K.WIN)
        p.glow(tx, by - 134f, 26f, K.WIN_GLOW, 0.55f)
        p.rrect(tx - 6f, by - 142f, 12f, 16f, 3f, K.WIN_GLOW, 0.9f)
        Arch.cone(p, tx, by - 146f, 28f, 22f, K.RED_ROOF, K.RED_ROOF_L)
        // nets drying on poles, and a small store
        for (sx in floatArrayOf(-150f, -96f)) {
            p.line(bx + sx, by - 26f, bx + sx, by - 76f, 3f, K.WOOD_D)
            p.line(bx + sx + 46f, by - 26f, bx + sx + 46f, by - 70f, 3f, K.WOOD_D)
            p.quad(bx + sx, by - 74f, bx + sx + 46f, by - 68f, bx + sx + 40f, by - 36f, bx + sx + 6f, by - 38f, K.OCHRE, K.OCHRE, K.OCHRE_SH, K.OCHRE_SH, 0.6f)
            for (k in 0..4) p.line(bx + sx + 6f + k * 8f, by - 72f, bx + sx + 8f + k * 8f, by - 38f, 1f, K.OCHRE_SH, 0.7f)
        }
        Arch.house(p, bx - 40f, by - 26f, 56f, 44f, K.WASH, K.WASH_SH, K.BLUE_DOOR)
        // the boats in the water
        boat(p, bx + 112f, by + 6f, 1.0f, HULL_A)
        boat(p, bx - 30f, by + 20f, 0.84f, HULL_B)
        boat(p, bx + 190f, by + 18f, 0.9f, HULL_C)
    }

    /** Qasr al-Basha: the Mamluk palace of stone, with corner towers, a battlement and a portal of striped stone. */
    fun qasrAlBasha(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 5f, 178f, 13f)
        // the main block and its upper storey
        Arch.box(p, bx - 120f, by - 98f, 240f, 98f, SD, SD_SH, 70f)
        p.rect(bx - 124f, by - 104f, 248f, 8f, K.TRIM)
        Arch.merlons(p, bx - 122f, by - 104f, 244f, 11, 9f, SD, SD_SH)
        // the corner towers
        for (sx in floatArrayOf(-150f, 108f)) {
            p.rect(bx + sx, by - 126f, 42f, 126f, SD)
            p.rect(bx + sx + 24f, by - 126f, 18f, 126f, SD_SH)
            Arch.merlons(p, bx + sx - 3f, by - 126f, 48f, 4, 10f, SD, SD_SH)
            Arch.window(p, bx + sx + 17f, by - 100f, 7f, 18f, K.DARK, false)
            Arch.window(p, bx + sx + 17f, by - 56f, 7f, 18f, K.DARK, false)
        }
        // windows
        for (i in 0..5) {
            val x = bx - 96f + i * 40f
            if (i == 2 || i == 3) continue
            Arch.pointedOpen(p, x, by - 52f, 9f, 24f, K.DARK, 0.85f)
            Arch.pointedOpen(p, x, by - 92f, 8f, 20f, K.DARK, 0.8f)
        }
        // the portal: stripes of basalt and limestone round a pointed arch
        val px = bx
        val bandW = floatArrayOf(78f, 68f, 58f, 48f)
        val bandH = floatArrayOf(94f, 88f, 82f, 76f)
        for (k in 0..3) Arch.roundOpen(p, px, by, bandW[k], bandH[k], if (k % 2 == 0) K.BASALT else SD)
        Arch.roundOpen(p, px, by, 38f, 68f, K.DARK, 0.95f)
        Arch.roundOpen(p, px, by, 26f, 60f, K.WIN, 0.3f)
        p.rect(px - 40f, by - 108f, 80f, 6f, K.TRIM)
        // palms
        Props.draw(p, Props.PALM, bx - 196f, by + 12f, 0.9f, 2)
        Props.draw(p, Props.PALM, bx + 196f, by + 12f, 0.85f, 5)
    }

    /** The Sayyid Hashim Mosque: a whitewashed hall with a lead dome, a row of small domes over the arcade, and a slender minaret. */
    fun sayyidHashim(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 5f, 170f, 12f)
        val lead = K.LEAD
        // the great dome on its drum
        Arch.dome(p, bx - 20f, by - 128f, 46f, 48f, lead, Minarets.LEAD_L)
        Arch.finial(p, bx - 20f, by - 174f, 12f, true)
        p.rect(bx - 62f, by - 128f, 84f, 22f, K.WASH)
        p.rect(bx - 10f, by - 128f, 32f, 22f, K.WASH_SH)
        for (i in 0..3) Arch.pointedOpen(p, bx - 50f + i * 20f, by - 106f, 7f, 18f, K.WIN, 0.8f)
        // the hall
        Arch.box(p, bx - 112f, by - 106f, 224f, 106f, K.WASH, K.WASH_SH, 74f)
        p.rect(bx - 116f, by - 110f, 232f, 6f, K.TRIM)
        // the arcade with its small domes
        for (i in 0..4) Arch.dome(p, bx - 88f + i * 44f, by - 62f, 18f, 16f, K.TEAL_D, K.TEAL_L)
        p.rect(bx - 112f, by - 62f, 224f, 62f, K.CREAM)
        p.rect(bx + 40f, by - 62f, 72f, 62f, K.CREAM_SH)
        p.rect(bx - 114f, by - 66f, 228f, 5f, K.TRIM)
        for (i in 0..4) {
            Arch.pointedOpen(p, bx - 88f + i * 44f, by, 26f, 48f, K.DARK, 0.88f)
            Arch.pointedOpen(p, bx - 88f + i * 44f, by, 17f, 40f, K.WIN, 0.25f)
        }
        // the minaret
        Minarets.pencil(p, bx + 138f, by, 18f, 190f, K.WASH, K.WASH_SH, K.TRIM, lead, Minarets.LEAD_L)
        Arch.cypress(p, bx - 150f, by + 14f, 1.0f)
    }

    /** The Great Omari Mosque: the big stone hall with its deep arcade and the tall square Mamluk minaret. */
    fun omari(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 6f, 200f, 14f)
        // the dome behind the hall
        Arch.dome(p, bx + 64f, by - 92f, 40f, 34f, K.LEAD, Minarets.LEAD_L)
        Arch.finial(p, bx + 64f, by - 124f, 10f, true)
        // the hall and its arcade
        Arch.box(p, bx - 156f, by - 92f, 312f, 92f, SD, SD_SH, 100f)
        p.rect(bx - 160f, by - 98f, 320f, 8f, K.TRIM)
        Arch.merlons(p, bx - 158f, by - 98f, 316f, 14, 9f, SD, SD_SH)
        p.rect(bx - 156f, by - 44f, 312f, 5f, SD_D, 0.5f)
        for (i in 0..7) {
            val x = bx - 130f + i * 37f
            Arch.pointedOpen(p, x, by, 24f, 56f, K.DARK, 0.9f)
            Arch.pointedOpen(p, x, by, 15f, 48f, K.WIN, 0.22f)
            Arch.pointedOpen(p, x, by - 60f, 8f, 20f, K.DARK, 0.8f)
        }
        // the tall minaret at the left corner
        Minarets.mamluk(p, bx - 112f, by - 90f, 38f, 190f, SD, SD_SH, K.TRIM, K.LEAD, Minarets.LEAD_L)
        Props.draw(p, Props.PALM, bx + 196f, by + 12f, 0.9f, 3)
        Props.draw(p, Props.PALM, bx - 200f, by + 12f, 0.85f, 6)
    }
}
