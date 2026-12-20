package com.pugroups.charara

import com.badlogic.gdx.graphics.Color

/**
 * The landmarks of the Iraq map: the spiral minaret of Samarra, the Mustansiriya school, the fortress of al-Ukhaidir and, at the top of the
 * map, the Round City of Baghdad (Madinat al-Salam). Baked brick, a little turquoise glaze, date palms.
 */
internal object LandmarksIraq {
    private val BR = Color.valueOf("#d8ad6e")
    private val BR_SH = Color.valueOf("#b98a50")
    private val BR_D = Color.valueOf("#8f6a3a")
    private val BR_L = Color.valueOf("#ecc994")
    private val TQ = Color.valueOf("#2aa7b5")
    private val TQ_D = Color.valueOf("#1b7f8c")
    private val TQ_L = Color.valueOf("#7fdce0")
    private val GRN = Color.valueOf("#2f9a6a")
    private val GRN_L = Color.valueOf("#7fdcb0")
    private val PLAZA = Color.valueOf("#e6d3a0")

    /** A square tapering tier: bottom width wb, top width wt, standing on y. */
    private fun tier(p: Painter, cx: Float, y: Float, wb: Float, wt: Float, h: Float, c: Color, sh: Color) {
        p.quad(cx - wt / 2f, y - h, cx + wt / 2f, y - h, cx + wb / 2f, y, cx - wb / 2f, y, c, c, c, c)
        p.quad(cx + wt * 0.12f, y - h, cx + wt / 2f, y - h, cx + wb / 2f, y, cx + wb * 0.12f, y, sh, sh, sh, sh)
    }

    /** The Malwiya of Samarra: a great brick cone with a ramp that winds round it, a small kiosk on top, and the wall of the mosque behind. */
    fun malwiya(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 5f, 196f, 14f)
        // the great wall of the mosque with its round buttresses
        p.rect(bx - 190f, by - 58f, 380f, 58f, BR)
        p.rect(bx + 110f, by - 58f, 80f, 58f, BR_SH)
        p.rect(bx - 190f, by - 62f, 380f, 6f, BR_L)
        for (i in 0..9) {
            val x = bx - 172f + i * 38f
            p.rect(x - 7f, by - 62f, 14f, 62f, BR_SH, 0.9f)
            p.circle(x, by - 62f, 7f, BR_SH, 0.9f)
            p.rect(x - 3f, by - 62f, 4f, 62f, BR_L, 0.5f)
        }
        // the tower: a platform, then five tiers narrowing upwards, each with the ramp climbing across it
        p.rect(bx - 66f, by - 20f, 132f, 20f, BR_D)
        p.rect(bx - 62f, by - 24f, 124f, 6f, BR)
        val wb = floatArrayOf(88f, 76f, 64f, 52f, 40f)
        var y = by - 24f
        for (k in 0..4) {
            val wt = wb[k] - 10f
            tier(p, bx, y, wb[k], wt, 28f, if (k % 2 == 0) BR else BR_L, BR_SH)
            p.line(bx - wb[k] / 2f + 2f, y - 2f, bx + wt / 2f - 2f, y - 26f, 6f, BR_D, 0.9f)
            p.line(bx - wb[k] / 2f + 2f, y - 7f, bx + wt / 2f - 2f, y - 31f, 1.8f, BR_L, 0.9f)
            p.rect(bx - wb[k] / 2f - 1f, y - 2f, wb[k] + 2f, 3f, BR_D, 0.6f)
            y -= 28f
        }
        // the little kiosk at the top
        p.rect(bx - 12f, y - 26f, 24f, 26f, BR)
        p.rect(bx + 3f, y - 26f, 9f, 26f, BR_SH)
        Arch.pointedOpen(p, bx - 2f, y - 2f, 9f, 18f, K.DARK, 0.9f)
        p.rect(bx - 16f, y - 30f, 32f, 5f, BR_L)
        Arch.dome(p, bx, y - 30f, 14f, 13f, BR_SH, BR_L)
        Arch.finial(p, bx, y - 42f, 10f, true)
        Props.draw(p, Props.PALM, bx - 205f, by + 12f, 0.9f, 2)
        Props.draw(p, Props.PALM, bx + 205f, by + 12f, 0.85f, 5)
    }

    /** The Mustansiriya school of Baghdad: a long brick front of two storeys with a tall portal framed in turquoise. */
    fun mustansiriya(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 5f, 190f, 13f)
        Arch.box(p, bx - 170f, by - 104f, 340f, 104f, BR, BR_SH, 90f)
        p.rect(bx - 174f, by - 110f, 348f, 8f, BR_L)
        Arch.merlons(p, bx - 172f, by - 110f, 344f, 17, 8f, BR, BR_SH)
        p.rect(bx - 170f, by - 96f, 340f, 5f, TQ)
        p.rect(bx - 170f, by - 46f, 340f, 3f, BR_D, 0.5f)
        for (i in 0..11) {
            val x = bx - 150f + i * 27.3f
            if (kotlin.math.abs(x - bx) < 58f) continue
            Arch.pointedOpen(p, x, by - 12f, 11f, 28f, K.DARK, 0.85f)
            Arch.pointedOpen(p, x, by - 58f, 10f, 26f, K.DARK, 0.8f)
        }
        // the portal
        p.rect(bx - 46f, by - 134f, 92f, 134f, BR_L)
        p.rect(bx + 26f, by - 134f, 20f, 134f, BR, 0.9f)
        p.rect(bx - 50f, by - 140f, 100f, 8f, TQ)
        p.rect(bx - 50f, by - 132f, 100f, 3f, TQ_D)
        Arch.pointedOpen(p, bx, by, 70f, 112f, TQ_D)
        Arch.pointedOpen(p, bx, by, 60f, 106f, BR_D)
        for (r in 0..2) for (i in -2..2) {
            val x = bx + i * 11f + (if (r % 2 == 0) 0f else 5.5f)
            if (kotlin.math.abs(x - bx) > 24f) continue
            p.circle(x, by - 82f - r * 9f, 5.4f, if ((i + r) % 2 == 0) BR_SH else BR_L)
        }
        Arch.roundOpen(p, bx, by, 28f, 52f, K.DARK, 0.95f)
        Arch.roundOpen(p, bx, by, 18f, 44f, K.WIN, 0.3f)
        for (x in floatArrayOf(-34f, 34f)) p.rect(bx + x - 2f, by - 100f, 4f, 100f, TQ, 0.8f)
        Props.draw(p, Props.PALM, bx - 205f, by + 12f, 0.95f, 1)
        Props.draw(p, Props.PALM, bx + 205f, by + 12f, 0.9f, 4)
    }

    /** The fortress of al-Ukhaidir in the desert: a long brick wall with round towers, a blind arcade and a tall gate. */
    fun ukhaidir(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 5f, 205f, 13f)
        p.ellipse(bx - 150f, by + 4f, 90f, 10f, K.DUNE, 0.8f)
        p.ellipse(bx + 170f, by + 5f, 70f, 8f, K.DUNE_L, 0.8f)
        Arch.box(p, bx - 180f, by - 88f, 360f, 88f, BR, BR_SH, 80f)
        p.rect(bx - 184f, by - 94f, 368f, 7f, BR_L)
        for (i in 0..19) Arch.pointedOpen(p, bx - 171f + i * 18f, by - 52f, 8f, 26f, BR_SH, 0.8f)
        p.rect(bx - 180f, by - 54f, 360f, 3f, BR_D, 0.5f)
        for (i in 0..10) p.rect(bx - 170f + i * 33f, by - 26f, 3f, 14f, BR_D, 0.7f)
        for (sx in floatArrayOf(-186f, -104f, 104f, 186f)) {
            p.rect(bx + sx - 16f, by - 114f, 32f, 114f, BR)
            p.rect(bx + sx + 2f, by - 114f, 14f, 114f, BR_SH)
            p.rect(bx + sx - 19f, by - 120f, 38f, 7f, BR_L)
            Arch.merlons(p, bx + sx - 18f, by - 120f, 36f, 3, 8f, BR, BR_SH)
            Arch.pointedOpen(p, bx + sx, by - 70f, 7f, 20f, K.DARK, 0.8f)
        }
        // the gate
        p.rect(bx - 36f, by - 126f, 72f, 126f, BR_L)
        p.rect(bx + 14f, by - 126f, 22f, 126f, BR)
        Arch.merlons(p, bx - 38f, by - 132f, 76f, 4, 9f, BR_L, BR)
        p.rect(bx - 40f, by - 134f, 80f, 6f, BR_D, 0.5f)
        Arch.pointedOpen(p, bx, by, 38f, 76f, K.DARK, 0.95f)
        Arch.pointedOpen(p, bx, by - 84f, 12f, 28f, K.DARK, 0.85f)
        Props.draw(p, Props.PALM, bx - 230f, by + 12f, 0.8f, 3)
    }

    /**
     * The Round City of Baghdad, built by al-Mansur: a circular wall inside a moat with four gates and, in the middle, the palace under its
     * green dome beside the great mosque. The top of the map.
     */
    fun roundCity(p: Painter, bx: Float, by: Float) {
        val cy = by - 22f
        val rx = 208f
        val ry = 34f
        // the moat, the edge of the disc and the plaza inside the wall
        p.ellipse(bx, cy + 12f, rx + 22f, ry + 13f, K.SHALLOW_IN, 0.6f)
        p.ellipse(bx, cy + 9f, rx + 14f, ry + 8f, K.WATER, 0.95f)
        p.ellipse(bx - 40f, cy + 12f, rx - 40f, ry - 8f, K.WATER_L, 0.35f)
        p.ellipse(bx, cy + 16f, rx, ry, BR_D)
        p.rect(bx - rx, cy, rx * 2f, 16f, BR_D)
        p.ellipse(bx, cy, rx, ry, BR_SH)
        p.ellipse(bx, cy - 1f, rx - 4f, ry - 2f, BR_L)
        p.ellipse(bx, cy - 2f, rx - 12f, ry - 6f, PLAZA)
        p.ellipse(bx, cy - 2f, rx - 74f, ry - 18f, BR_SH, 0.55f)
        p.ellipse(bx, cy - 2f, rx - 78f, ry - 20f, PLAZA)
        for (i in -5..5) {
            val x = bx + i * 30f
            p.line(bx + i * 8f, cy - 2f, x, cy - 2f + (if (i < 0) -ry + 6f else ry - 6f) * 0.0f + ry * 0.7f, 1.4f, BR_SH, 0.45f)
            p.line(bx + i * 8f, cy - 2f, x, cy - 2f - ry * 0.7f, 1.4f, BR_SH, 0.45f)
        }
        // the houses of the quarters
        for (s in intArrayOf(-1, 1)) for (k in 0..3) {
            val hx = bx + s * (96f + k * 24f)
            p.rect(hx - 6f, cy - 12f - (k % 2) * 4f, 12f, 8f, BR, 0.95f)
            p.rect(hx - 6f, cy + 8f, 12f, 8f, BR, 0.95f)
            p.rect(hx + 1f, cy - 12f - (k % 2) * 4f, 5f, 8f, BR_SH, 0.9f)
        }
        // the four gates on the wall
        for (g in listOf(-rx + 12f to 0f, rx - 12f to 0f, 0f to ry - 4f)) {
            val gx = bx + g.first
            val gy = cy + g.second
            p.rect(gx - 11f, gy - 26f, 22f, 30f, BR_L)
            p.rect(gx + 2f, gy - 26f, 9f, 30f, BR)
            Arch.dome(p, gx, gy - 26f, 12f, 10f, TQ, TQ_L)
            Arch.pointedOpen(p, gx, gy + 4f, 10f, 18f, K.DARK, 0.9f)
            p.rect(gx - 13f, gy - 28f, 26f, 4f, TQ_D)
        }
        // the palace under the green dome and the great mosque next to it
        val px = bx - 6f
        Arch.dome(p, px, cy - 74f, 40f, 44f, GRN, GRN_L)
        Arch.finial(p, px, cy - 118f, 14f, false)
        p.rect(px - 26f, cy - 74f, 52f, 14f, BR_L)
        p.rect(px - 52f, cy - 62f, 104f, 62f, BR_L)
        p.rect(px + 20f, cy - 62f, 32f, 62f, BR)
        p.rect(px - 56f, cy - 66f, 112f, 6f, TQ)
        Arch.pointedOpen(p, px, cy, 40f, 54f, TQ_D)
        Arch.pointedOpen(p, px, cy, 30f, 48f, K.DARK, 0.92f)
        for (sx in floatArrayOf(-38f, 38f)) Arch.pointedOpen(p, px + sx, cy - 12f, 9f, 26f, K.DARK, 0.8f)
        val mx = bx + 112f
        p.rect(mx - 36f, cy - 36f, 72f, 36f, BR_L)
        p.rect(mx + 14f, cy - 36f, 22f, 36f, BR)
        for (i in 0..3) Arch.pointedOpen(p, mx - 27f + i * 18f, cy, 9f, 22f, K.DARK, 0.85f)
        Arch.dome(p, mx - 10f, cy - 36f, 18f, 14f, TQ, TQ_L)
        Minarets.mamluk(p, mx + 52f, cy - 4f, 16f, 96f, BR, BR_SH, TQ_D, TQ, TQ_L)
        Props.draw(p, Props.PALM, bx - 232f, by + 14f, 0.95f, 2)
        Props.draw(p, Props.PALM, bx + 236f, by + 14f, 0.9f, 4)
    }
}
