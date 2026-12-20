package com.pugroups.charara

import com.badlogic.gdx.graphics.Color

/** Two kinds of minaret that the Palestine and Gaza landmarks share: the square Mamluk tower and the slender Ottoman "pencil". */
internal object Minarets {
    val LEAD_L = Color.valueOf("#c9d2d6")

    /** A Mamluk minaret: a square shaft in two tiers with bands, an octagonal lantern, a small dome and the crescent. */
    fun mamluk(p: Painter, x: Float, base: Float, w: Float, h: Float, c: Color, sh: Color, trim: Color, dome: Color, domeL: Color) {
        val tier = h * 0.58f
        p.rect(x - w / 2f, base - tier, w, tier, c)
        p.rect(x + w * 0.14f, base - tier, w * 0.36f, tier, sh)
        for (k in 1..3) p.rect(x - w / 2f, base - tier * (0.22f * k + 0.1f), w, 2.6f, sh, 0.8f)
        Arch.pointedOpen(p, x - 1f, base - 8f, w * 0.26f, w * 0.7f, K.DARK, 0.85f)
        Arch.pointedOpen(p, x - 1f, base - tier * 0.5f, w * 0.22f, w * 0.62f, K.DARK, 0.8f)
        p.rect(x - w / 2f - 3f, base - tier - 3f, w + 6f, 6f, trim)
        // the second tier: narrower, with a blind arch on each face
        val w2 = w * 0.78f
        val t2 = h * 0.24f
        p.rect(x - w2 / 2f, base - tier - t2, w2, t2, c)
        p.rect(x + w2 * 0.14f, base - tier - t2, w2 * 0.36f, t2, sh)
        Arch.pointedOpen(p, x - 1f, base - tier - 4f, w2 * 0.3f, t2 * 0.7f, K.DARK, 0.8f)
        p.rect(x - w2 / 2f - 3f, base - tier - t2 - 3f, w2 + 6f, 6f, trim)
        // the octagonal lantern, the dome and the crescent
        val w3 = w * 0.52f
        val t3 = h * 0.18f
        p.rect(x - w3 / 2f, base - tier - t2 - t3, w3, t3, c)
        p.rect(x + w3 * 0.1f, base - tier - t2 - t3, w3 * 0.4f, t3, sh)
        p.rrect(x - w3 * 0.16f, base - tier - t2 - t3 * 0.86f, w3 * 0.32f, t3 * 0.7f, w3 * 0.16f, K.WIN)
        Arch.dome(p, x, base - tier - t2 - t3, w3 * 0.62f, w3 * 0.6f, dome, domeL)
        Arch.finial(p, x, base - tier - t2 - t3 - w3 * 0.5f, 12f, true)
    }

    /** An Ottoman minaret: a round shaft, a balcony under a second, narrower shaft, and a pointed cone. */
    fun pencil(p: Painter, x: Float, base: Float, w: Float, h: Float, c: Color, sh: Color, trim: Color, roof: Color, roofL: Color) {
        val low = h * 0.62f
        p.rect(x - w * 0.62f, base - 16f, w * 1.24f, 16f, c)
        p.rect(x - w / 2f, base - low, w, low, c)
        p.rect(x + w * 0.08f, base - low, w * 0.42f, low, sh)
        p.rect(x - w * 0.92f, base - low - 3f, w * 1.84f, 7f, trim)
        p.rect(x - w * 0.82f, base - low - 9f, w * 1.64f, 4f, sh)
        val up = h * 0.26f
        p.rect(x - w * 0.36f, base - low - up, w * 0.72f, up, c)
        p.rect(x + w * 0.06f, base - low - up, w * 0.3f, up, sh)
        p.rect(x - w * 0.5f, base - low - up - 2f, w, 5f, trim)
        Arch.pointedOpen(p, x - 1f, base - 18f, w * 0.34f, w * 1.0f, K.DARK, 0.8f)
        Arch.cone(p, x, base - low - up - 2f, w * 0.78f, h * 0.2f, roof, roofL)
        Arch.finial(p, x, base - h - 2f, 10f, true)
    }
}

/** The landmarks of the Palestine map: Acre, Hisham's Palace at Jericho, the Ibrahimi Mosque of Hebron, the Damascus Gate of Jerusalem. */
internal object LandmarksPalestine {
    private val ST = Color.valueOf("#ecdcbc")
    private val ST_SH = Color.valueOf("#cdb88e")
    private val ST_D = Color.valueOf("#b39e74")
    private val SS = Color.valueOf("#e6cf9e")
    private val SS_SH = Color.valueOf("#c9ad76")

    /** The sea wall of Acre with the Al-Jazzar Mosque behind it: a green dome, small domes and a slender minaret. */
    fun acre(p: Painter, bx: Float, by: Float) {
        // surf and rocks at the foot of the wall
        p.ellipse(bx, by + 9f, 182f, 18f, K.SHALLOW_IN, 0.5f)
        p.ellipse(bx, by + 6f, 168f, 12f, K.FOAM, 0.55f)
        p.ellipse(bx, by + 3f, 154f, 9f, K.CLIFF_M)
        // the mosque, behind the wall: domes first (the hall covers their lower halves)
        val mx = bx - 8f
        Arch.dome(p, mx + 56f, by - 126f, 42f, 46f, K.TEAL, K.TEAL_L)
        Arch.dome(p, mx - 2f, by - 118f, 17f, 19f, K.TEAL_D, K.TEAL_L)
        Arch.dome(p, mx + 116f, by - 118f, 17f, 19f, K.TEAL_D, K.TEAL_L)
        Arch.finial(p, mx + 56f, by - 170f, 12f, true)
        Arch.box(p, mx - 20f, by - 124f, 152f, 90f, K.WASH, K.WASH_SH, 44f)
        p.rect(mx - 22f, by - 128f, 156f, 6f, K.TRIM)
        for (i in 0..4) Arch.pointedOpen(p, mx - 2f + i * 30f, by - 62f, 9f, 30f, K.WIN, 0.9f)
        for (i in 0..4) Arch.pointedOpen(p, mx - 2f + i * 30f, by - 100f, 7f, 20f, K.WIN, 0.8f)
        // the minaret
        Minarets.pencil(p, mx + 150f, by - 30f, 17f, 160f, K.WASH, K.WASH_SH, K.TRIM, K.TEAL_D, K.TEAL_L)
        // the sea wall, a sloping foot and a battlement, with a round tower at the left end
        val wy = by - 38f
        p.quad(bx - 170f, by, bx + 56f, by, bx + 50f, wy, bx - 164f, wy, ST_SH, ST_SH, ST, ST)
        p.rect(bx - 164f, wy - 26f, 218f, 26f, ST)
        p.rect(bx - 30f, wy - 26f, 84f, 26f, ST_SH)
        Arch.merlons(p, bx - 166f, wy - 26f, 222f, 11, 9f, ST, ST_SH)
        for (i in 0..6) p.rect(bx - 148f + i * 31f, wy - 18f, 4f, 11f, K.DARK, 0.8f)
        p.rect(bx - 196f, by - 112f, 46f, 112f, ST)
        p.rect(bx - 172f, by - 112f, 22f, 112f, ST_SH)
        Arch.merlons(p, bx - 198f, by - 112f, 50f, 4, 10f, ST, ST_SH)
        Arch.window(p, bx - 176f, by - 90f, 7f, 16f, K.DARK, false)
        Arch.window(p, bx - 176f, by - 52f, 7f, 16f, K.DARK, false)
        // a small gate in the wall
        Arch.pointedOpen(p, bx + 10f, by, 24f, 34f, K.DARK, 0.9f)
    }

    /** Hisham's Palace near Jericho: the carved gateway with its rosette, a ruined arcade, the bath dome, fallen drums and palms. */
    fun hisham(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 5f, 190f, 13f)
        p.rect(bx - 200f, by - 8f, 400f, 10f, SS_SH)
        // the arcade on the left, more broken towards the end
        val hs = floatArrayOf(84f, 82f, 80f, 62f, 40f)
        for (i in 0..4) {
            val x = bx - 196f + i * 40f
            p.rect(x, by - 8f - hs[i], 40f, hs[i], SS)
            p.rect(x + 28f, by - 8f - hs[i], 12f, hs[i], SS_SH)
            Arch.roundOpen(p, x + 20f, by - 8f, 22f, minOf(52f, hs[i] - 14f), K.DARK, 0.88f)
        }
        p.rect(bx - 198f, by - 8f - hs[0] - 4f, 124f, 5f, K.TRIM)
        // the gateway: a tall square portal, a round arch and a rosette
        val gx = bx + 12f
        p.rect(gx - 42f, by - 132f, 84f, 124f, SS)
        p.rect(gx + 14f, by - 132f, 28f, 124f, SS_SH)
        p.rect(gx - 46f, by - 138f, 92f, 8f, K.TRIM)
        Arch.roundOpen(p, gx, by - 8f, 44f, 82f, K.DARK, 0.92f)
        Arch.roundOpen(p, gx, by - 8f, 32f, 70f, K.WIN, 0.35f)
        p.circle(gx, by - 108f, 17f, SS_SH)
        p.circle(gx, by - 108f, 13f, SS)
        for (k in 0 until 8) {
            val a = k * 0.7854f
            p.circle(gx + kotlin.math.cos(a) * 9f, by - 108f + kotlin.math.sin(a) * 9f, 3.4f, SS_SH)
        }
        p.circle(gx, by - 108f, 4f, K.GOLD)
        // the bath: a low hall with a dome, to the right
        Arch.dome(p, bx + 128f, by - 52f, 34f, 34f, SS, K.SANDST_L)
        Arch.box(p, bx + 90f, by - 52f, 80f, 44f, SS, SS_SH, 28f)
        Arch.roundOpen(p, bx + 118f, by - 8f, 16f, 28f, K.DARK, 0.85f)
        p.rect(bx + 88f, by - 55f, 84f, 5f, K.TRIM)
        // a broken column and drums in front
        Arch.column(p, bx - 60f, by + 6f, 44f, 12f, SS, SS_SH)
        for (i in 0..4) p.ellipse(bx - 110f + i * 54f, by + 8f + (i % 2) * 3f, 11f, 5f, SS_SH, 0.95f)
        Props.draw(p, Props.PALM, bx - 214f, by + 10f, 0.85f, 1)
        Props.draw(p, Props.PALM, bx + 212f, by + 12f, 0.8f, 4)
    }

    /** The Ibrahimi Mosque of Hebron: the great wall of big stones with its pilasters, the hall with a low dome, two minarets. */
    fun ibrahimi(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 5f, 186f, 13f)
        val h = 84f
        // the hall and its low dome behind the wall
        Arch.dome(p, bx, by - h - 54f, 50f, 36f, Minarets.LEAD_L, Color.WHITE)
        Arch.box(p, bx - 78f, by - h - 54f, 156f, 56f, ST, ST_SH, 50f)
        for (i in 0..4) Arch.pointedOpen(p, bx - 54f + i * 27f, by - h - 4f, 8f, 24f, K.DARK, 0.8f)
        // the two minarets rise behind the corners of the wall
        Minarets.mamluk(p, bx - 138f, by - h + 4f, 26f, 126f, ST, ST_SH, K.TRIM, K.LEAD, Minarets.LEAD_L)
        Minarets.mamluk(p, bx + 138f, by - h + 4f, 26f, 104f, ST, ST_SH, K.TRIM, K.LEAD, Minarets.LEAD_L)
        // the great wall
        p.rect(bx - 168f, by - h, 336f, h, ST)
        p.rect(bx + 80f, by - h, 88f, h, ST_SH)
        for (r in 1..3) p.rect(bx - 168f, by - h + r * 20f, 336f, 2f, ST_D, 0.55f)
        for (i in 0..12) p.rect(bx - 162f + i * 27f, by - h, 4f, h, ST_D, 0.5f)
        p.rect(bx - 172f, by - h - 6f, 344f, 8f, K.TRIM)
        Arch.merlons(p, bx - 168f, by - h - 6f, 336f, 14, 8f, ST, ST_SH)
        Arch.pointedOpen(p, bx, by, 30f, 46f, K.DARK, 0.92f)
        Arch.pointedOpen(p, bx, by, 20f, 38f, K.WIN, 0.35f)
        Arch.cypress(p, bx - 190f, by + 12f, 1.0f)
        Arch.cypress(p, bx + 190f, by + 14f, 0.95f)
    }

    /** The Damascus Gate of Jerusalem: the wall with its two towers, the golden dome and the minaret of the Citadel behind. */
    fun damascusGate(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 6f, 200f, 14f)
        // behind the wall: the golden dome (over the middle of the gate) and the minaret
        p.ellipse(bx, by - 112f, 46f, 52f, K.GOLDEN_D)
        p.ellipse(bx - 2f, by - 114f, 43f, 49f, K.GOLDEN)
        p.ellipse(bx - 18f, by - 138f, 13f, 17f, K.GOLDEN_L, 0.55f)
        Arch.finial(p, bx, by - 166f, 12f, true)
        Minarets.pencil(p, bx + 128f, by - 60f, 17f, 150f, ST, ST_SH, K.TRIM, K.LEAD, Minarets.LEAD_L)
        // the wall: long, with a walkway and merlons
        p.rect(bx - 214f, by - 70f, 428f, 70f, ST)
        p.rect(bx + 108f, by - 70f, 106f, 70f, ST_SH)
        for (r in 1..2) p.rect(bx - 214f, by - 70f + r * 22f, 428f, 2f, ST_D, 0.5f)
        Arch.merlons(p, bx - 216f, by - 70f, 432f, 18, 9f, ST, ST_SH)
        // the gate: two square towers and the pointed arch between them
        for (sx in floatArrayOf(-110f, 58f)) {
            p.rect(bx + sx, by - 126f, 52f, 126f, ST)
            p.rect(bx + sx + 30f, by - 126f, 22f, 126f, ST_SH)
            Arch.merlons(p, bx + sx - 3f, by - 126f, 58f, 4, 10f, ST, ST_SH)
            Arch.window(p, bx + sx + 22f, by - 98f, 7f, 18f, K.DARK, false)
            Arch.window(p, bx + sx + 22f, by - 60f, 7f, 18f, K.DARK, false)
        }
        p.rect(bx - 58f, by - 100f, 116f, 100f, ST)
        p.rect(bx + 20f, by - 100f, 38f, 100f, ST_SH)
        Arch.merlons(p, bx - 60f, by - 100f, 120f, 5, 10f, ST, ST_SH)
        p.rect(bx - 60f, by - 92f, 120f, 5f, K.TRIM)
        Arch.roundOpen(p, bx, by, 64f, 84f, ST_D)
        Arch.roundOpen(p, bx, by, 52f, 78f, K.DARK, 0.95f)
        Arch.roundOpen(p, bx, by, 38f, 66f, K.WIN, 0.3f)
        Arch.cypress(p, bx - 234f, by + 14f, 1.1f)
        Arch.cypress(p, bx + 234f, by + 14f, 1.0f)
    }
}
