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

    // ------------------------------------------------------------------------------------------------ the Kaaba
    private val KB = Color.valueOf("#2b2b32")
    private val KB_B = Color.valueOf("#18181d")
    private val KS = Color.valueOf("#1b1b21")
    private val KS_B = Color.valueOf("#0f0f13")
    private val KF = Color.valueOf("#5b5b68")
    private val GL = Color.valueOf("#dfae3a")
    private val GL_L = Color.valueOf("#f7d878")
    private val GL_D = Color.valueOf("#9c6d19")
    private val MB = Color.valueOf("#f3efe3")
    private val MB_SH = Color.valueOf("#d8d1bd")
    private val MB_D = Color.valueOf("#b8af98")
    private val SIL = Color.valueOf("#d3d7dc")
    private val SIL_D = Color.valueOf("#8d949c")
    private val CAP = Color.valueOf("#5a7c76")
    private val CAP_L = Color.valueOf("#8cafa7")

    /** One slanted wall of the Kaaba: `u` runs from its left edge to its right edge and `v` from the top to the foot, as the eye sees it. */
    private class Face(val xl: Float, val xr: Float, val tl: Float, val tr: Float, val bl: Float, val br: Float) {
        fun x(u: Float) = xl + (xr - xl) * u
        fun top(u: Float) = tl + (tr - tl) * u
        fun bot(u: Float) = bl + (br - bl) * u
        fun y(u: Float, v: Float) = top(u) + (bot(u) - top(u)) * v
    }

    private fun ellipseLine(p: Painter, cx: Float, cy: Float, rx: Float, ry: Float, w: Float, c: Color, a: Float) {
        var px = cx + rx
        var py = cy
        for (i in 1..56) {
            val t = i * 2f * PI_F / 56f
            val x = cx + rx * cos(t)
            val y = cy + ry * sin(t)
            p.line(px, py, x, y, w, c, a)
            px = x; py = y
        }
    }

    /** A slender minaret of the Sacred Mosque: a plinth, a fluted shaft, two balconies with balusters, and a slim lead cap with a crescent. */
    private fun haramMinaret(p: Painter, x: Float, base: Float, h: Float, w: Float, tone: Float) {
        val c = if (tone < 1f) MB_SH else MB
        val sh = if (tone < 1f) MB_D else MB_SH
        p.rect(x - w * 0.8f, base - 24f, w * 1.6f, 24f, c)
        p.rect(x + w * 0.12f, base - 24f, w * 0.68f, 24f, sh)
        p.rect(x - w * 0.88f, base - 28f, w * 1.76f, 6f, GL)
        val s1 = h * 0.5f
        val y1 = base - 28f - s1
        p.rect(x - w / 2f, y1, w, s1, c)
        p.rect(x + w * 0.06f, y1, w * 0.44f, s1, sh)
        for (k in 1..3) p.line(x - w / 2f + k * w / 4f, y1 + 4f, x - w / 2f + k * w / 4f, y1 + s1 - 2f, 1f, sh, 0.55f)
        balcony(p, x, y1, w * 1.7f, c, sh)
        val s2 = h * 0.17f
        val y2 = y1 - 17f - s2
        p.rect(x - w * 0.42f, y2, w * 0.84f, s2, c)
        p.rect(x + w * 0.04f, y2, w * 0.38f, s2, sh)
        Arch.pointedOpen(p, x - 1f, y2 + s2 - 3f, w * 0.26f, s2 * 0.62f, K.DARK, 0.8f)
        balcony(p, x, y2, w * 1.3f, c, sh)
        val s3 = h * 0.08f
        val y3 = y2 - 17f - s3
        p.rect(x - w * 0.3f, y3, w * 0.6f, s3, c)
        p.rect(x + w * 0.03f, y3, w * 0.27f, s3, sh)
        p.rect(x - w * 0.4f, y3 - 3f, w * 0.8f, 5f, GL)
        Arch.cone(p, x, y3 - 2f, w * 0.78f, h * 0.15f, CAP, CAP_L)
        Arch.finial(p, x, y3 - 2f - h * 0.15f, 12f, true)
    }

    private fun balcony(p: Painter, x: Float, y: Float, w: Float, c: Color, sh: Color) {
        p.rect(x - w / 2f, y - 4f, w, 7f, GL)
        p.rect(x - w / 2f + 2f, y + 3f, w - 4f, 3f, GL_D)
        p.rect(x - w * 0.44f, y - 14f, w * 0.88f, 11f, sh, 0.55f)
        var bxp = x - w * 0.44f + 1.5f
        while (bxp < x + w * 0.44f) { p.rect(bxp, y - 14f, 1.5f, 11f, c); bxp += w * 0.88f / 7f }
        p.rect(x - w / 2f, y - 17f, w, 4f, GL)
    }

    /**
     * The Kaaba in the middle of the white marble floor of the Sacred Mosque, seen from a corner: the black kiswa with its folds, the golden belt
     * with a geometric pattern, the golden door, the Black Stone in its silver frame at the corner, the low white wall of the Hijr, the Maqam
     * of Ibrahim in its cage, the arcades with their small domes and the slender minarets behind. The floor is empty: no people, and no writing.
     */
    fun kaaba(p: Painter, bx: Float, by: Float) {
        val cy = by - 18f
        // ---- the marble floor
        p.groundShadow(bx, by + 4f, 306f, 18f, 0.2f)
        p.ellipse(bx, cy + 6f, 306f, 32f, MB_D)
        p.ellipse(bx, cy + 3f, 302f, 29f, MB_SH)
        p.ellipse(bx, cy, 296f, 26f, MB)
        for (k in 1..6) ellipseLine(p, bx, cy, 296f - k * 34f, 26f - k * 3.3f, 1.2f, MB_SH, 0.9f)
        for (i in 0 until 40) {
            val t = i * 9f * DEG
            p.line(bx + cos(t) * 94f, cy + sin(t) * 7f, bx + cos(t) * 292f, cy + sin(t) * 25.5f, 1f, MB_SH, 0.5f)
        }
        // ---- the minarets, behind the arcades
        for (mx in floatArrayOf(-274f, 274f)) haramMinaret(p, bx + mx, cy - 20f, 286f, 21f, 1f)
        for (mx in floatArrayOf(-176f, 176f)) haramMinaret(p, bx + mx, cy - 24f, 262f, 19f, 0.9f)
        for (mx in floatArrayOf(-82f, 84f)) haramMinaret(p, bx + mx, cy - 26f, 236f, 17f, 0.8f)
        // ---- the arcades: two storeys of pointed arches, a gold cornice and a row of small domes on the roof
        val ab = cy - 22f
        val ah = 122f
        val left = bx - 298f
        val aw = 596f
        for (i in 0 until 10) {
            val dx = left + aw * (i + 0.5f) / 10f
            Arch.dome(p, dx, ab - ah - 2f, 24f, 20f, Color.valueOf("#e8e3d6"), Color.WHITE)
            p.circle(dx, ab - ah - 22f, 2.6f, GL)
        }
        p.rect(left, ab - ah, aw, ah, MB)
        p.rect(left, ab - ah, aw, 6f, MB_SH)
        p.rect(left - 2f, ab - ah - 4f, aw + 4f, 6f, GL)
        p.rect(left - 2f, ab - ah + 2f, aw + 4f, 2f, GL_D)
        val n = 19
        val bw = aw / n
        for (i in 0 until n) {
            val ax = left + bw * (i + 0.5f)
            // upper storey: small pointed windows with a lighter frame
            ogive(p, ax, ab - 70f, bw * 0.4f, 28f, MB_D, 0.9f)
            ogive(p, ax + 0.8f, ab - 70f, bw * 0.28f, 23f, Color.valueOf("#5d5240"), 0.85f)
            // lower storey: big pointed arches, deep and dark, with a thin lighter inner edge
            ogive(p, ax, ab, bw * 0.7f, 58f, Color.valueOf("#6e6049"), 0.95f)
            ogive(p, ax + 1.6f, ab, bw * 0.52f, 50f, Color.valueOf("#3f372b"), 0.75f)
            // the column between two arches
            p.rect(ax + bw * 0.35f, ab - 54f, bw * 0.3f, 54f, MB_SH, 0.6f)
            p.rect(ax + bw * 0.35f - 1f, ab - 56f, bw * 0.3f + 2f, 3f, GL, 0.9f)
        }
        p.rect(left, ab - 62f, aw, 5f, MB_SH)
        p.rect(left, ab - 63f, aw, 2f, GL, 0.8f)
        p.rect(left, ab, aw, 6f, MB_D)
        // ---- the Kaaba (the walls are measured from the near corner, the east one)
        val kb = cy + 4f
        val kt = kb - 208f
        // seen from in front of the door: the east corner (the Black Stone) is the near edge at the left, the door is close to it, the wall runs
        // away to the right; the second wall is to the left of the corner, and the Hijr stands beyond the far (north) corner on the right
        val cxn = bx - 34f
        val front = Face(cxn, cxn + 156f, kt, kt + 18f, kb, kb - 3f)
        val side = Face(cxn - 92f, cxn, kt + 28f, kt, kb - 7f, kb)
        // the Hijr: a low white wall in a half circle on the far side
        val hx = front.xr + 26f
        val hy = kb - 8f
        p.ellipse(hx, hy + 1f, 66f, 14f, MB_D)
        p.rect(hx - 66f, hy - 17f, 132f, 18f, MB_SH)
        p.ellipse(hx, hy - 17f, 66f, 14f, MB)
        p.ellipse(hx, hy - 16f, 52f, 9.5f, MB_SH)
        p.ellipse(hx + 2f, hy - 15f, 49f, 8f, Color.valueOf("#ece7d8"))
        // the two faces of the building, with the folds of the cloth
        p.quad(front.xl, front.tl, front.xr, front.tr, front.xr, front.br, front.xl, front.bl, KB, KB, KB_B, KB_B)
        p.quad(side.xl, side.tl, side.xr, side.tr, side.xr, side.br, side.xl, side.bl, KS, KS, KS_B, KS_B)
        val folds = floatArrayOf(0.05f, 0.11f, 0.19f, 0.26f, 0.33f, 0.42f, 0.49f, 0.58f, 0.66f, 0.74f, 0.82f, 0.9f, 0.95f)
        for ((i, u) in folds.withIndex()) {
            val a = 0.2f + 0.2f * hash(i + 3)
            p.line(front.x(u), front.top(u) + 3f, front.x(u) + 0.8f, front.bot(u) - 9f, 1.5f, KF, a)
            p.line(front.x(u) + 2.2f, front.top(u) + 3f, front.x(u) + 3f, front.bot(u) - 9f, 1.2f, Color.BLACK, a * 0.9f)
        }
        val foldsS = floatArrayOf(0.1f, 0.25f, 0.42f, 0.6f, 0.78f, 0.92f)
        for ((i, u) in foldsS.withIndex()) {
            val a = 0.14f + 0.12f * hash(i + 11)
            p.line(side.x(u), side.top(u) + 3f, side.x(u) + 0.6f, side.bot(u) - 9f, 1.4f, KF, a)
            p.line(side.x(u) + 2f, side.top(u) + 3f, side.x(u) + 2.6f, side.bot(u) - 9f, 1.1f, Color.BLACK, a)
        }
        // the roof edge and the gold rain spout (the mizab) over the Hijr
        p.line(front.xl, front.tl, front.xr, front.tr, 2.6f, KF, 0.75f)
        p.line(side.xl, side.tl, side.xr, side.tr, 2.6f, KF, 0.55f)
        p.poly(floatArrayOf(front.xr - 8f, front.tr - 1f, front.xr + 18f, front.tr + 7f, front.xr + 18f, front.tr + 13f, front.xr - 8f, front.tr + 7f), GL)
        p.line(front.xr - 8f, front.tr + 1f, front.xr + 18f, front.tr + 9f, 1.4f, GL_L, 0.8f)
        // the marble plinth at the foot
        for (f in arrayOf(front, side)) {
            p.quad(f.xl, f.bl - 8f, f.xr, f.br - 8f, f.xr, f.br + 1f, f.xl, f.bl + 1f, MB, MB, MB_SH, MB_SH)
            p.line(f.xl, f.bl - 8f, f.xr, f.br - 8f, 1.4f, MB_D, 0.9f)
        }
        // the golden belt: a band round the walls, with a repeated geometric pattern (no writing)
        val v1 = 0.30f
        val v2 = 0.43f
        for (f in arrayOf(front, side)) {
            p.quad(f.x(0f), f.y(0f, v1), f.x(1f), f.y(1f, v1), f.x(1f), f.y(1f, v2), f.x(0f), f.y(0f, v2), GL_L, GL_L, GL, GL)
            p.line(f.x(0f), f.y(0f, v1), f.x(1f), f.y(1f, v1), 1.8f, GL_D, 0.9f)
            p.line(f.x(0f), f.y(0f, v2), f.x(1f), f.y(1f, v2), 1.8f, GL_D, 0.9f)
            p.line(f.x(0f), f.y(0f, v1 + 0.018f), f.x(1f), f.y(1f, v1 + 0.018f), 1f, GL_L, 0.9f)
            p.line(f.x(0f), f.y(0f, v2 - 0.018f), f.x(1f), f.y(1f, v2 - 0.018f), 1f, GL_L, 0.9f)
            val cells = if (f === front) 9 else 5
            for (i in 0 until cells) {
                val ua = i.toFloat() / cells
                val ub = (i + 1f) / cells
                val um = (ua + ub) / 2f
                val vm = (v1 + v2) / 2f
                val cx = f.x(um)
                val cyy = f.y(um, vm)
                val hw = (f.x(ub) - f.x(ua)) * 0.3f
                val hh = (f.y(um, v2) - f.y(um, v1)) * 0.34f
                p.poly(floatArrayOf(cx - hw, cyy, cx, cyy - hh, cx + hw, cyy, cx, cyy + hh), GL_D)
                p.poly(floatArrayOf(cx - hw * 0.62f, cyy, cx, cyy - hh * 0.62f, cx + hw * 0.62f, cyy, cx, cyy + hh * 0.62f), GL_L)
                p.circle(cx, cyy, hh * 0.2f, GL_D)
                if (i > 0) p.line(f.x(ua), f.y(ua, v1 + 0.02f), f.x(ua), f.y(ua, v2 - 0.02f), 1.1f, GL_D, 0.8f)
            }
        }
        // small golden lamps hanging below the belt
        for (f in arrayOf(front, side)) {
            val us = if (f === front) floatArrayOf(0.5f, 0.68f, 0.86f) else floatArrayOf(0.3f, 0.7f)
            for (u in us) {
                val x = f.x(u)
                val y = f.y(u, 0.52f)
                p.line(x, y - 7f, x, y - 2f, 1f, GL, 0.9f)
                p.poly(floatArrayOf(x - 4f, y - 2f, x + 4f, y - 2f, x + 2.6f, y + 8f, x - 2.6f, y + 8f), GL)
                p.circle(x, y + 3f, 1.8f, GL_L)
            }
        }
        // the door: a golden frame, two leaves with panels and rosettes, a lintel and the lock
        val d0 = 0.15f
        val d1 = 0.35f
        val e0 = 0.50f
        val e1 = 0.885f
        p.quad(front.x(d0), front.y(d0, e0 - 0.03f), front.x(d1), front.y(d1, e0 - 0.03f), front.x(d1), front.y(d1, e1 + 0.012f), front.x(d0), front.y(d0, e1 + 0.012f), GL_D, GL_D, GL_D, GL_D)
        val i0 = d0 + 0.02f
        val i1 = d1 - 0.02f
        p.quad(front.x(i0), front.y(i0, e0), front.x(i1), front.y(i1, e0), front.x(i1), front.y(i1, e1), front.x(i0), front.y(i0, e1), GL, GL, GL_L, GL_L)
        val dm = (i0 + i1) / 2f
        p.line(front.x(dm), front.y(dm, e0), front.x(dm), front.y(dm, e1), 1.6f, GL_D)
        for (leaf in 0..1) {
            val ua = if (leaf == 0) i0 + 0.012f else dm + 0.012f
            val ub = if (leaf == 0) dm - 0.012f else i1 - 0.012f
            for (row in 0..1) {
                val va = if (row == 0) e0 + 0.03f else e0 + 0.22f
                val vb = if (row == 0) e0 + 0.19f else e1 - 0.025f
                p.quad(front.x(ua), front.y(ua, va), front.x(ub), front.y(ub, va), front.x(ub), front.y(ub, vb), front.x(ua), front.y(ua, vb), GL_D, GL_D, GL_D, GL_D)
                val um = (ua + ub) / 2f
                val vm = (va + vb) / 2f
                p.circle(front.x(um), front.y(um, vm), 3.2f, GL_L)
                p.circle(front.x(um), front.y(um, vm), 1.3f, GL_D)
            }
        }
        p.circle(front.x(dm) - 2.6f, front.y(dm, e0 + 0.2f), 1.8f, GL_D)
        p.circle(front.x(dm) + 2.6f, front.y(dm, e0 + 0.2f), 1.8f, GL_D)
        // above the door a golden lintel with three rosettes
        val l0 = d0 - 0.02f
        val l1 = d1 + 0.02f
        p.quad(front.x(l0), front.y(l0, e0 - 0.105f), front.x(l1), front.y(l1, e0 - 0.105f), front.x(l1), front.y(l1, e0 - 0.04f), front.x(l0), front.y(l0, e0 - 0.04f), GL_D, GL_D, GL_D, GL_D)
        p.quad(front.x(l0) + 1.5f, front.y(l0, e0 - 0.095f), front.x(l1) - 1.5f, front.y(l1, e0 - 0.095f), front.x(l1) - 1.5f, front.y(l1, e0 - 0.05f), front.x(l0) + 1.5f, front.y(l0, e0 - 0.05f), GL_L, GL_L, GL, GL)
        for (k in 0..2) {
            val um = l0 + (l1 - l0) * (k + 0.5f) / 3f
            p.circle(front.x(um), front.y(um, e0 - 0.072f), 2.1f, GL_D)
        }
        // the wooden stair that is set against the door: four steps and two rails
        run {
            val sx0 = front.x(dm)
            val sy0 = front.y(dm, e1) + 1f
            for (k in 0..3) {
                val w = 18f + k * 7f
                val y = sy0 + k * 6f
                p.rect(sx0 - w, y, w * 2f, 6f, Color.valueOf("#6e4f33"))
                p.rect(sx0 - w, y, w * 2f, 2.2f, Color.valueOf("#a88252"))
                p.line(sx0 - w + 2f, y + 3.6f, sx0 + w - 2f, y + 3.6f, 0.8f, Color.valueOf("#4a3421"), 0.5f)
            }
            p.rect(sx0 - 20f, sy0 - 12f, 3f, 14f, GL_D)
            p.rect(sx0 + 17f, sy0 - 12f, 3f, 14f, GL_D)
            p.line(sx0 - 19f, sy0 - 10f, sx0 - 46f, sy0 + 19f, 2f, GL, 0.9f)
            p.line(sx0 + 19f, sy0 - 10f, sx0 + 46f, sy0 + 19f, 2f, GL, 0.9f)
        }
        // the Black Stone in its silver frame at the east corner
        val sx = cxn
        val sy = kb - 26f
        p.ellipse(sx, sy, 10f, 12.5f, SIL_D)
        p.ellipse(sx, sy, 8.6f, 11f, SIL)
        p.ellipse(sx, sy, 6.4f, 8.6f, SIL_D)
        p.ellipse(sx - 0.4f, sy, 5.2f, 7.4f, Color.valueOf("#2a1f1b"))
        p.ellipse(sx - 1.6f, sy - 2.6f, 1.9f, 2.6f, Color.valueOf("#5a4a42"), 0.7f)
        for (k in 0 until 10) {
            val t = k * 36f * DEG
            p.circle(sx + cos(t) * 7.6f, sy + sin(t) * 9.8f, 0.9f, Color.WHITE, 0.85f)
        }
        // golden rings at the top edge where the cloth is fastened
        for (rx in floatArrayOf(front.x(0.06f), front.x(0.34f), front.x(0.62f), front.x(0.92f), side.x(0.5f))) {
            val ry = if (rx < cxn) side.top((rx - side.xl) / (side.xr - side.xl)) else front.top((rx - front.xl) / (front.xr - front.xl))
            p.ring(rx, ry + 7f, 2.6f, GL, 0.95f)
        }
        // ---- the Maqam of Ibrahim: a golden cage with glass, on a marble foot, in front of the door
        val mx = front.x(dm) + 92f
        val my = kb + 31f
        p.ellipse(mx, my + 2f, 20f, 5f, Color.BLACK, 0.22f)
        p.rect(mx - 15f, my - 7f, 30f, 8f, MB)
        p.rect(mx - 15f, my - 7f, 30f, 2f, MB_SH)
        p.rect(mx - 11f, my - 31f, 22f, 25f, Color.valueOf("#cfe6ea"), 0.55f)
        p.rect(mx - 12f, my - 32f, 3f, 26f, GL)
        p.rect(mx + 9f, my - 32f, 3f, 26f, GL)
        p.rect(mx - 12f, my - 19f, 24f, 2f, GL)
        p.poly(floatArrayOf(mx - 14f, my - 31f, mx + 14f, my - 31f, mx + 7f, my - 43f, mx - 7f, my - 43f), GL)
        p.poly(floatArrayOf(mx - 7f, my - 43f, mx + 7f, my - 43f, mx + 2f, my - 49f, mx - 2f, my - 49f), GL_L)
        p.circle(mx, my - 51f, 2f, GL_L)
        // ---- lamp posts round the floor
        for ((lx, ly) in listOf(-218f to 14f, 206f to 13f, -128f to 24f, 124f to 23f)) {
            val px = bx + lx
            val py = cy + ly
            p.ellipse(px, py + 2f, 8f, 2.6f, Color.BLACK, 0.2f)
            p.rect(px - 1.8f, py - 78f, 3.6f, 80f, Color.valueOf("#4b4a4f"))
            p.rect(px - 4f, py - 6f, 8f, 6f, Color.valueOf("#6b6a70"))
            p.glow(px, py - 84f, 17f, Color.valueOf("#ffe39a"), 0.45f)
            p.poly(floatArrayOf(px - 6f, py - 80f, px + 6f, py - 80f, px + 4.2f, py - 92f, px - 4.2f, py - 92f), Color.valueOf("#fff0bd"))
            p.rect(px - 7f, py - 94f, 14f, 3f, GL_D)
        }
    }
}
