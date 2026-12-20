package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The two holiest drawings of the game, made with more detail than any other landmark: al-Aqsa Mosque with the Dome of the Rock (the summit of
 * Palestine) and the Kaaba in the Sacred Mosque (the summit of Saudi Arabia). Flat shapes only: no people, no animals and no writing.
 */
internal object LandmarksHoly {
    private const val DEG = 0.017453292f
    private val ST = Color.valueOf("#eddcb8")
    private val ST_L = Color.valueOf("#f7ecd2")
    private val ST_SH = Color.valueOf("#d0ba90")
    private val ST_D = Color.valueOf("#b09a70")
    private val PAVE = Color.valueOf("#e4d6b4")
    private val PAVE_D = Color.valueOf("#c4b18b")
    private val LD = Color.valueOf("#a2abb1")
    private val LD_L = Color.valueOf("#d5dce0")
    private val LD_D = Color.valueOf("#7d888f")
    private val INK = Color.valueOf("#1f4f86")

    /** A slightly pointed arch standing on `base`, `w` wide and `h` tall: two arcs of one radius that meet at the top. */
    private fun ogive(p: Painter, cx: Float, base: Float, w: Float, h: Float, c: Color, a: Float = 1f, point: Float = 0.2f) {
        val d = w * point
        val r = w / 2f + d
        val headH = sqrt(r * r - d * d)
        val sy = base - (h - headH).coerceAtLeast(0f)
        val phiA = acos(-d / r)
        val n = 7
        val pts = ArrayList<Float>()
        pts.add(cx - w / 2f); pts.add(base)
        pts.add(cx - w / 2f); pts.add(sy)
        for (i in 1..n) {
            val phi = PI_F - (PI_F - phiA) * i / n
            pts.add(cx + d + r * cos(phi)); pts.add(sy - r * sin(phi))
        }
        for (i in 1..n) {
            val phi = (PI_F - phiA) * (1f - i.toFloat() / n)
            pts.add(cx - d + r * cos(phi)); pts.add(sy - r * sin(phi))
        }
        pts.add(cx + w / 2f); pts.add(base)
        p.poly(pts.toFloatArray(), c, a)
    }

    private const val PI_F = 3.1415927f

    /** Thin lines running down a dome like the seams of its sheets. */
    private fun ribs(p: Painter, cx: Float, base: Float, rx: Float, ry: Float, c: Color, width: Float, a: Float) {
        for (phi in floatArrayOf(-64f, -32f, 0f, 32f, 64f)) {
            val sp = sin(phi * DEG)
            var px = cx
            var py = base - ry
            for (i in 1..10) {
                val v = 1f - i / 10f
                val x = cx + rx * sqrt(1f - v * v) * sp
                val y = base - ry * v
                p.line(px, py, x, y, width, c, a)
                px = x; py = y
            }
        }
    }

    /** Courses of dressed stone: a line between the rows and joints that are staggered from row to row. */
    private fun courses(p: Painter, x: Float, y: Float, w: Float, h: Float, row: Float, cell: Float, c: Color, a: Float) {
        var yy = y + row
        while (yy < y + h - 1f) { p.line(x, yy, x + w, yy, 1f, c, a); yy += row }
        var r = 0
        var y0 = y
        while (y0 < y + h - 1f) {
            var xx = x + (if (r % 2 == 0) cell * 0.5f else cell)
            while (xx < x + w - 1f) { p.line(xx, y0, xx, minOf(y0 + row, y + h), 1f, c, a); xx += cell }
            r++; y0 += row
        }
    }

    /** A small hash in 0..1 so that the "random" things in a picture are always the same. */
    private fun hash(i: Int): Float {
        val v = sin(i * 12.9898f) * 43758.547f
        return v - kotlin.math.floor(v)
    }

    // ------------------------------------------------------------------------------------------------ the Dome of the Rock
    /** The Dome of the Rock seen from the front: the octagon (one face in front, two at 45 degrees), the roof, the drum and the golden dome. */
    private fun rock(p: Painter, cx: Float, y0: Float) {
        val dr = 52f
        val dh = 68f
        val db = y0 - 150f
        // the golden dome: the drum hides its lower half
        p.ellipse(cx, db, dr, dh, K.GOLDEN_D)
        p.ellipse(cx - 4f, db - 2f, dr - 5f, dh - 3f, K.GOLDEN)
        p.ellipse(cx - 22f, db - 38f, 14f, 25f, K.GOLDEN_L, 0.5f)
        ribs(p, cx - 4f, db - 2f, dr - 5f, dh - 3f, K.GOLDEN_D, 1.2f, 0.4f)
        Arch.finial(p, cx, db - dh + 2f, 18f, true)
        // the lead roof between the walls and the drum, with the seams of its sheets
        p.quad(cx - 62f, y0 - 122f, cx + 62f, y0 - 122f, cx + 126f, y0 - 104f, cx - 126f, y0 - 104f, LD_L, LD_L, LD_D, LD_D)
        for (k in -5..5) p.line(cx + k * 12f, y0 - 122f, cx + k * 24.8f, y0 - 104f, 1f, LD_D, 0.5f)
        // the drum with its windows
        p.rect(cx - 60f, y0 - 150f, 120f, 34f, K.TILE_B)
        p.rect(cx + 26f, y0 - 150f, 34f, 34f, K.BLACK, 0.12f)
        for (i in 0..7) {
            val x = cx - 52.5f + i * 15f
            ogive(p, x, y0 - 120f, 8f, 22f, K.MARBLE, 0.95f)
            ogive(p, x, y0 - 121f, 4.6f, 17f, K.WIN, 0.95f)
        }
        p.rect(cx - 63f, y0 - 154f, 126f, 6f, K.TRIM)
        p.rect(cx - 63f, y0 - 154f, 126f, 2f, K.GOLD_L, 0.55f)
        p.rect(cx - 63f, y0 - 120f, 126f, 4f, K.TRIM)
        // the walls: marble below, blue tiles above; the faces beside the front one are narrower because they are turned away
        p.rect(cx - 120f, y0 - 58f, 240f, 58f, K.MARBLE)
        courses(p, cx - 120f, y0 - 58f, 240f, 52f, 13f, 30f, K.MARBLE_SH, 0.4f)
        p.rect(cx - 120f, y0 - 58f, 70f, 58f, K.BLACK, 0.05f)
        p.rect(cx + 50f, y0 - 58f, 70f, 58f, K.BLACK, 0.14f)
        p.rect(cx - 124f, y0 - 6f, 248f, 6f, K.MARBLE_SH)
        for (sx in floatArrayOf(-32f, 32f, -103f, -67f, 67f, 103f)) {
            val w = if (kotlin.math.abs(sx) < 50f) 22f else 15f
            ogive(p, cx + sx, y0 - 6f, w + 4f, 42f, K.MARBLE_SH)
            ogive(p, cx + sx, y0 - 6f, w, 38f, Color.valueOf("#b9b6ab"))
            ogive(p, cx + sx, y0 - 6f, w * 0.55f, 30f, Color.valueOf("#a3a096"), 0.8f)
        }
        ogive(p, cx, y0, 30f, 46f, K.GOLD_D)
        ogive(p, cx, y0, 24f, 42f, K.DARK, 0.95f)
        ogive(p, cx, y0, 17f, 36f, K.WIN_GLOW, 0.22f)
        p.rect(cx - 120f, y0 - 62f, 240f, 4f, K.TRIM)
        p.gradV(cx - 120f, y0 - 104f, 240f, 42f, K.TILE_L, K.TILE_B)
        p.rect(cx + 50f, y0 - 104f, 70f, 42f, K.BLACK, 0.16f)
        p.rect(cx - 120f, y0 - 104f, 70f, 42f, K.BLACK, 0.05f)
        for (sx in floatArrayOf(-30f, 0f, 30f, -104f, -70f, 70f, 104f)) {
            val w = if (kotlin.math.abs(sx) < 50f) 16f else 11f
            ogive(p, cx + sx, y0 - 66f, w + 4f, 30f, K.MARBLE, 0.95f)
            ogive(p, cx + sx, y0 - 67f, w, 25f, K.WIN, 0.95f)
            ogive(p, cx + sx, y0 - 67f, w * 0.5f, 22f, K.TILE_L, 0.45f)
        }
        // the tiles: rosettes in the spaces between the windows
        for (i in 0..22) {
            val x = cx - 116f + i * 10.4f
            p.circle(x, y0 - 62f - 4f, 1.8f, K.GOLD_L, 0.8f)
            p.circle(x + 5f, y0 - 99f, 1.8f, Color.WHITE, 0.7f)
        }
        // the band of writing under the roof (only the rhythm of it: dashes of gold on dark blue) and the little merlons above it
        p.rect(cx - 120f, y0 - 104f, 240f, 10f, INK)
        for (i in 0..44) {
            val w = 1.6f + hash(i + 5) * 2.6f
            p.rect(cx - 118f + i * 5.3f, y0 - 102f, w, 6f, K.GOLD_L, 0.85f)
        }
        p.rect(cx - 124f, y0 - 108f, 248f, 5f, K.TRIM)
        Arch.merlons(p, cx - 122f, y0 - 108f, 244f, 31, 4f, K.MARBLE, K.MARBLE_SH)
        p.line(cx - 50f, y0 - 104f, cx - 50f, y0, 1.4f, K.MARBLE_SH, 0.9f)
        p.line(cx + 50f, y0 - 104f, cx + 50f, y0, 1.4f, K.MARBLE_SH, 0.9f)
    }

    /** The Dome of the Chain: a small open arcade of columns with a grey dome. */
    private fun chain(p: Painter, cx: Float, y0: Float) {
        p.ellipse(cx, y0 - 38f, 27f, 25f, LD_D)
        p.ellipse(cx - 1f, y0 - 39f, 25.5f, 23.5f, LD)
        p.ellipse(cx - 10f, y0 - 50f, 8f, 9f, LD_L, 0.6f)
        Arch.finial(p, cx, y0 - 61f, 10f, true)
        p.rect(cx - 28f, y0 - 36f, 56f, 32f, Color.valueOf("#5c503e"))
        p.rect(cx - 30f, y0 - 40f, 60f, 6f, ST)
        p.rect(cx - 31f, y0 - 36f, 62f, 3f, K.TRIM)
        for (i in 0..5) {
            val x = cx - 25f + i * 10f
            p.rect(x - 2.2f, y0 - 33f, 4.4f, 33f, ST)
            p.rect(x + 0.4f, y0 - 33f, 1.8f, 33f, ST_SH, 0.85f)
            p.rect(x - 3.4f, y0 - 35f, 6.8f, 3f, ST_SH)
        }
        p.rect(cx - 33f, y0 - 4f, 66f, 4f, ST_SH)
    }

    // ------------------------------------------------------------------------------------------------ al-Aqsa
    /**
     * Al-Aqsa Mosque in the foreground at the right, with its porch of seven arches, the gable over the nave, the lead dome and a Mamluk minaret
     * behind it; at the left, on its raised platform with the stairs and a free-standing arch, the Dome of the Rock with the Dome of the Chain.
     */
    fun aqsa(p: Painter, bx: Float, by: Float) {
        // the stone court
        p.ellipse(bx + 6f, by + 12f, 322f, 22f, PAVE_D)
        p.ellipse(bx, by + 8f, 314f, 17f, PAVE)
        for (i in -15..15) p.line(bx + i * 20f, by - 1f, bx + i * 20.8f, by + 15f, 1f, PAVE_D, 0.5f)
        p.line(bx - 300f, by + 7f, bx + 300f, by + 7f, 1f, PAVE_D, 0.45f)

        val ptop = by - 36f
        val rx = bx - 168f
        // the minaret at the left, behind the Dome of the Rock
        Minarets.mamluk(p, bx - 286f, ptop, 28f, 150f, ST, ST_SH, K.TRIM, LD, LD_L)
        // the Dome of the Rock a little smaller, because it stands further back
        rock(Scaled(p, rx, ptop, 0.8f), rx, ptop)
        chain(p, bx - 60f, ptop)
        Arch.cypress(p, bx - 290f, ptop + 2f, 1.2f)
        Arch.cypress(p, bx - 262f, ptop + 4f, 0.95f)
        Arch.cypress(p, bx - 32f, ptop + 3f, 1.05f)

        // the platform: dressed stone with niches, a cornice, and the stairs with a free-standing arch at their head
        val pw = 276f
        p.gradV(bx - 300f, ptop, pw, 36f, ST_L, ST)
        courses(p, bx - 300f, ptop, pw, 36f, 9f, 24f, ST_D, 0.4f)
        p.rect(bx - 300f, ptop + 30f, pw, 6f, ST_SH)
        for (i in 0..11) {
            val x = bx - 288f + i * 22f
            if (kotlin.math.abs(x - rx) < 44f) continue
            ogive(p, x, ptop + 28f, 11f, 19f, ST_D, 0.55f)
        }
        p.rect(bx - 304f, ptop - 5f, pw + 8f, 7f, K.TRIM)
        p.rect(bx - 304f, ptop - 5f, pw + 8f, 2.5f, K.GOLD_L, 0.45f)
        p.rect(bx - 304f, ptop + 2f, pw + 8f, 2f, ST_D, 0.6f)
        val sx = rx
        p.rect(sx - 31f, ptop, 62f, 36f, ST_L)
        for (k in 0..5) {
            val y = ptop + k * 6f
            p.rect(sx - 31f, y, 62f, 2.4f, Color.WHITE, 0.4f)
            p.line(sx - 31f, y + 3f, sx + 31f, y + 3f, 1.4f, ST_D, 0.75f)
        }
        for (side in floatArrayOf(-1f, 1f)) {
            val x = sx + side * 38f
            p.rect(x - 5f, ptop - 12f, 10f, 48f, ST)
            p.rect(x + (if (side > 0) 0f else -1f), ptop - 12f, 5f, 48f, ST_SH, 0.7f)
            p.rect(x - 7f, ptop - 16f, 14f, 6f, ST_SH)
            p.circle(x, ptop - 21f, 4f, K.WIN_GLOW, 0.85f)
            p.glow(x, ptop - 21f, 14f, K.WIN_GLOW, 0.25f)
        }
        // the free-standing arch
        for (side in floatArrayOf(-1f, 1f)) {
            val x = sx + side * 36f
            p.rect(x - 4f, ptop - 52f, 8f, 52f, ST)
            p.rect(x + (if (side > 0) 0.5f else -3.5f), ptop - 52f, 3.5f, 52f, ST_SH, 0.8f)
            p.rect(x - 5.5f, ptop - 4f, 11f, 4f, ST_SH)
        }
        p.arcLine(sx, ptop - 52f, 36f, 0f, 180f, 8f, ST, 1f, 18)
        p.arcLine(sx, ptop - 52f, 32f, 0f, 180f, 2.2f, ST_SH, 1f, 18)
        p.arcLine(sx, ptop - 52f, 40f, 0f, 180f, 2f, ST_D, 0.7f, 18)
        p.quad(sx - 6f, ptop - 94f, sx + 6f, ptop - 94f, sx + 4.5f, ptop - 84f, sx - 4.5f, ptop - 84f, ST_SH, ST_SH, ST_SH, ST_SH)
        p.circle(sx, ptop - 98f, 3.2f, K.GOLD)

        // low shrubs with flowers along the foot of the platform
        for (i in 0..9) {
            val x = bx - 292f + i * 25.5f
            if (kotlin.math.abs(x - rx) < 46f) continue
            p.ellipse(x, by + 3f, 9f, 5.5f, K.LEAF_D)
            p.ellipse(x - 1.5f, by + 1.5f, 7f, 4.5f, K.LEAF)
            p.circle(x - 3f, by, 1.7f, if (i % 2 == 0) K.BOOK_R else K.BOOK_Y)
            p.circle(x + 3f, by + 1f, 1.7f, if (i % 2 == 0) K.BOOK_Y else Color.WHITE)
        }
        // al-Aqsa: the minaret behind at the right end, on a corner of the wall of the court
        val ax = bx + 146f
        p.rect(bx + 276f, by - 30f, 54f, 30f, ST)
        p.rect(bx + 304f, by - 30f, 26f, 30f, ST_SH, 0.7f)
        courses(p, bx + 276f, by - 30f, 54f, 30f, 8f, 18f, ST_D, 0.4f)
        Minarets.mamluk(p, bx + 303f, by - 30f, 34f, 232f, ST, ST_SH, K.TRIM, LD, LD_L)
        // the dome and its drum
        val db = by - 126f
        p.ellipse(ax, db, 43f, 54f, LD_D)
        p.ellipse(ax - 3.5f, db - 1.5f, 39.5f, 52.5f, LD)
        p.ellipse(ax - 17f, db - 32f, 12f, 22f, LD_L, 0.55f)
        ribs(p, ax - 3.5f, db - 1.5f, 39.5f, 52.5f, LD_D, 1f, 0.35f)
        Arch.finial(p, ax, db - 52f, 17f, true)
        p.rect(ax - 44f, db, 88f, 46f, ST)
        p.rect(ax + 14f, db, 30f, 46f, ST_SH, 0.8f)
        for (i in 0..7) {
            val x = ax - 38.5f + i * 11f
            ogive(p, x, db + 36f, 8f, 25f, ST_D, 0.9f)
            ogive(p, x, db + 36f, 5.2f, 21f, K.DARK, 0.9f)
        }
        p.rect(ax - 47f, db - 3f, 94f, 6f, K.TRIM)
        p.rect(ax - 47f, db + 36f, 94f, 4f, ST_SH)
        // the lead roofs: a gable over the nave and the lower roofs of the aisles at both sides
        for (side in floatArrayOf(-1f, 1f)) {
            val x0 = ax + side * 146f
            val x1 = ax + side * 70f
            p.quad(minOf(x0, x1), by - 72f, maxOf(x0, x1), by - 72f, maxOf(x0, x1), by - 88f, minOf(x0, x1), by - 84f, LD_L, LD_L, LD, LD)
            var x = minOf(x0, x1) + 6f
            while (x < maxOf(x0, x1)) { p.line(x, by - 72f, x, by - 86f, 1f, LD_D, 0.5f); x += 7f }
            p.line(minOf(x0, x1), by - 84f, maxOf(x0, x1), by - 88f, 2.2f, LD_D, 0.8f)
        }
        p.poly(floatArrayOf(ax - 74f, by - 72f, ax + 74f, by - 72f, ax, by - 114f), LD)
        p.poly(floatArrayOf(ax - 74f, by - 72f, ax, by - 72f, ax, by - 114f), LD_L, 0.45f)
        p.line(ax - 74f, by - 72f, ax, by - 114f, 3f, LD_D)
        p.line(ax + 74f, by - 72f, ax, by - 114f, 3f, LD_D)
        p.poly(floatArrayOf(ax - 62f, by - 74f, ax + 62f, by - 74f, ax, by - 103f), ST_L)
        p.poly(floatArrayOf(ax, by - 74f, ax + 62f, by - 74f, ax, by - 103f), ST_SH, 0.5f)
        p.circle(ax, by - 85f, 9.5f, ST_D)
        p.circle(ax, by - 85f, 7.5f, K.DARK, 0.85f)
        for (k in 0 until 8) {
            val ang = k * 0.7854f
            p.line(ax, by - 85f, ax + cos(ang) * 7.5f, by - 85f + sin(ang) * 7.5f, 1f, ST, 0.7f)
        }
        p.circle(ax, by - 85f, 2f, K.GOLD)
        // the facade: seven arches, the middle one wider and taller, with doors inside, pilasters between, and a cornice
        p.gradV(ax - 142f, by - 64f, 284f, 64f, ST_L, ST)
        p.rect(ax + 100f, by - 64f, 42f, 64f, K.BLACK, 0.07f)
        courses(p, ax - 142f, by - 64f, 284f, 64f, 8f, 20f, ST_D, 0.22f)
        p.rect(ax - 148f, by - 6f, 296f, 6f, ST_SH)
        p.rect(ax - 148f, by - 6f, 296f, 2f, Color.WHITE, 0.4f)
        val centres = floatArrayOf(-122f, -84f, -46f, 0f, 46f, 84f, 122f)
        for (c in centres) {
            val mid = kotlin.math.abs(c) < 1f
            val w = if (mid) 46f else 28f
            val h = if (mid) 52f else 40f
            ogive(p, ax + c, by - 6f, w + 8f, h + 5f, ST_D)
            ogive(p, ax + c, by - 6f, w, h, Color.valueOf("#6d5b45"))
            ogive(p, ax + c, by - 6f, w * 0.72f, h * 0.74f, K.DOOR)
            p.line(ax + c, by - 6f, ax + c, by - 6f - h * 0.55f, 1f, K.DARK, 0.7f)
            ogive(p, ax + c, by - 6f - h * 0.74f, w * 0.4f, h * 0.16f, K.WIN_GLOW, 0.4f)
            if (mid) for (k in 0..3) { p.circle(ax - 9f, by - 14f - k * 7f, 1.2f, K.GOLD, 0.9f); p.circle(ax + 9f, by - 14f - k * 7f, 1.2f, K.GOLD, 0.9f) }
            if (!mid) p.circle(ax + c, by - 6f - h - 8f, 3.2f, ST_D, 0.8f)
        }
        for (px in floatArrayOf(-139f, -103f, -65f, -27.5f, 27.5f, 65f, 103f, 139f)) {
            p.rect(ax + px - 2.5f, by - 54f, 5f, 48f, ST_L)
            p.rect(ax + px + 0.5f, by - 54f, 2f, 48f, ST_SH, 0.85f)
            p.rect(ax + px - 3.6f, by - 56f, 7.2f, 3f, ST_SH)
        }
        p.rect(ax - 148f, by - 72f, 296f, 8f, K.TRIM)
        p.rect(ax - 148f, by - 72f, 296f, 2.5f, K.GOLD_L, 0.5f)
        for (i in 0..41) p.rect(ax - 144f + i * 6.9f, by - 64f, 3f, 3f, ST_D, 0.8f)
        // the trees of the court
        Arch.cypress(p, bx - 12f, by + 8f, 1.0f)
        Props.draw(p, Props.OLIVE, bx + 318f, by + 12f, 0.95f, 3)
        Props.draw(p, Props.OLIVE, bx + 252f, by + 18f, 0.7f, 7)
    }
}
