package com.pugroups.charara

import com.badlogic.gdx.graphics.Color

/** One run of the same colour inside a tube: colour number (1..) and how many units tall (a part of a unit while liquid pours). */
internal class Layer(val c: Int, val u: Float)

/** The look of the colour-sorting boards: glass tubes of coloured water, and nuts on bolts. */
internal object StackArt {
    private fun c(s: String) = Pal.hex(s)

    /** Colour 1..10 (index 0 is not used). */
    val COLORS: Array<Color> = arrayOf(
        c("#000000"), c("#e5483f"), c("#3b82f6"), c("#f7c61f"), c("#2fbf5b"), c("#ff8c1a"),
        c("#a855f7"), c("#ff6ea8"), c("#22d3c8"), c("#a0703c"), c("#b6e03a")
    )
    private val DARK: Array<Color> = Array(COLORS.size) { Kit.shade(COLORS[it], -0.30f) }
    private val LIGHT: Array<Color> = Array(COLORS.size) { Kit.shade(COLORS[it], 0.38f) }

    private val GLASS_EDGE = c("#6f8fb0")
    private val GLASS_FILL = c("#1b2838")
    private val GLASS_HI = c("#ffffff")

    /** Where the tubes (or bolts) stand: a block of rows centred in an area, scaled to fit. */
    class Layout(val n: Int, val cap: Int, val single: Boolean, areaTop: Float, areaH: Float, areaW: Float = 680f) {
        val rows: Int
        val cols: Int
        val k: Float
        val itemW: Float
        val itemH: Float
        val unit: Float
        val gapX: Float
        val gapY: Float
        private val left: Float
        private val top: Float

        init {
            val baseW = if (single) 124f else 84f
            val baseUnit = if (single) 48f else 60f
            val baseH = if (single) cap * baseUnit + 86f else cap * baseUnit + 26f
            val gx = if (single) 16f else 24f
            val lift = baseUnit * 1.15f
            val maxCols = ((areaW + gx) / (baseW + gx)).toInt().coerceAtLeast(1)
            var r = (n + maxCols - 1) / maxCols
            if (r < 1) r = 1
            rows = r
            cols = (n + rows - 1) / rows
            val baseGy = 40f
            val fitW = areaW / (cols * baseW + (cols - 1) * gx)
            val fitH = (areaH - 24f) / (rows * baseH + (rows - 1) * baseGy + lift)
            k = minOf(1.45f, fitW, fitH)
            itemW = baseW * k
            itemH = baseH * k
            unit = baseUnit * k
            gapX = if (cols > 1) minOf(gx * k * 1.8f, (areaW - cols * itemW) / (cols - 1)) else 0f
            gapY = baseGy * k
            val totalW = cols * itemW + (cols - 1) * gapX
            val totalH = rows * itemH + (rows - 1) * gapY
            left = (720f - totalW) / 2f
            top = areaTop + lift * k * 0.5f + (areaH - totalH - lift * k * 0.5f) / 2f
        }

        /** Rows are filled right to left, as the eye reads; the last row is centred. */
        fun x(i: Int): Float {
            val row = i / cols
            val inRow = minOf(cols, n - row * cols)
            val col = i % cols
            val rowW = inRow * itemW + (inRow - 1) * gapX
            val start = (720f - rowW) / 2f
            return start + rowW - itemW - col * (itemW + gapX)
        }
        fun y(i: Int): Float = top + (i / cols) * (itemH + gapY)
        fun cx(i: Int): Float = x(i) + itemW / 2f
        fun hit(px: Float, py: Float): Int {
            for (i in 0 until n) {
                val lx = x(i) - gapX * 0.45f
                if (px >= lx && px <= lx + itemW + gapX * 0.9f && py >= y(i) - unit * 1.3f && py <= y(i) + itemH + 14f) return i
            }
            return -1
        }
    }

    // ---------- tubes of water ----------
    /**
     * A glass tube at (x, y) of `w` x `h`; `unit` is the height of one unit of liquid; `layers` run bottom to top. `done` puts a cap and a glow on it.
     */
    fun tube(p: Painter, x: Float, y: Float, w: Float, h: Float, unit: Float, layers: List<Layer>, done: Boolean, glow: Color?, t: Float) {
        p.ellipse(x + w / 2f, y + h + 5f, w * 0.62f, 9f, Pal.BLACK, 0.35f)
        if (glow != null) p.glow(x + w / 2f, y + h / 2f, h * 0.75f, glow, 0.35f + 0.2f * kotlin.math.sin(t * 6f))
        val r = w * 0.22f
        p.rrect(x - 3f, y - 3f, w + 6f, h + 6f, r + 3f, GLASS_EDGE)
        p.rrect(x, y, w, h, r, GLASS_FILL)
        p.rect(x - 3f, y - 3f, w + 6f, r, GLASS_EDGE)
        p.rect(x, y, w, r, GLASS_FILL)
        val ix = x + 6f
        val iw = w - 12f
        var bottom = y + h - 6f
        var first = true
        for (l in layers) {
            if (l.u <= 0.001f) continue
            val lh = l.u * unit
            val col = COLORS[l.c]
            if (first) { p.rrect(ix, bottom - lh, iw, lh, minOf(r * 0.8f, lh / 2f), col); p.rect(ix, bottom - lh, iw, lh * 0.5f, col); first = false }
            else p.rect(ix, bottom - lh, iw, lh, col)
            p.rect(ix, bottom - lh, iw, 3f, LIGHT[l.c], 0.55f)
            p.rect(ix, bottom - 3f, iw, 3f, DARK[l.c], 0.5f)
            bottom -= lh
        }
        p.rrect(x + 9f, y + 12f, 6f, h - 40f, 3f, GLASS_HI, 0.16f)
        p.rrect(x - 7f, y - 8f, w + 14f, 15f, 7f, GLASS_EDGE)
        p.rrect(x - 5f, y - 6f, w + 10f, 7f, 3.5f, Kit.shade(GLASS_EDGE, 0.45f))
        if (done) {
            val col = layers.firstOrNull { it.u > 0.5f }?.c ?: 1
            p.rrect(x - 3f, y - 18f, w + 6f, 16f, 8f, DARK[col])
            p.rrect(x - 1f, y - 16f, w + 2f, 12f, 6f, COLORS[col])
            p.circle(x + w / 2f, y - 38f, 15f, Pal.hex("#2fbf5b"))
            Kit.check(p, x + w / 2f, y - 38f, 24f, Pal.WHITE)
        }
    }

    // ---------- nuts on bolts ----------
    private val METAL = c("#aeb6bf")
    private val METAL_D = c("#6f7882")
    private val METAL_L = c("#e4e9ee")

    /** A bolt standing on a washer at (cx, baseY); `h` is the height of the rod. */
    fun bolt(p: Painter, cx: Float, baseY: Float, h: Float, w: Float, glow: Color?, t: Float) {
        p.ellipse(cx, baseY + 4f, w * 0.62f, 9f, Pal.BLACK, 0.35f)
        if (glow != null) p.glow(cx, baseY - h / 2f, h * 0.7f, glow, 0.3f + 0.18f * kotlin.math.sin(t * 6f))
        val rod = w * 0.13f
        p.rrect(cx - rod / 2f - 2f, baseY - h - 2f, rod + 4f, h + 2f, rod / 2f + 2f, METAL_D)
        p.rrect(cx - rod / 2f, baseY - h, rod, h, rod / 2f, METAL)
        p.rrect(cx - rod / 2f + 2f, baseY - h + 4f, rod * 0.28f, h - 8f, rod * 0.14f, METAL_L, 0.8f)
        var yy = baseY - 22f
        while (yy > baseY - h + 10f) { p.line(cx - rod / 2f, yy, cx + rod / 2f, yy - 5f, 2f, METAL_D, 0.55f); yy -= 11f }
        val ww = w * 0.92f
        p.rrect(cx - ww / 2f, baseY - 18f, ww, 18f, 9f, METAL_D)
        p.rrect(cx - ww / 2f + 2f, baseY - 17f, ww - 4f, 11f, 6f, METAL)
        p.rrect(cx - ww / 2f + 8f, baseY - 16f, ww - 16f, 3f, 1.5f, METAL_L, 0.8f)
    }

    /** One nut centred at (cx, cy): a hexagon seen from the side with the sign of its colour on the front. */
    fun nut(p: Painter, cx: Float, cy: Float, w: Float, h: Float, color: Int, a: Float = 1f) {
        val ch = h * 0.30f
        fun hex(ix: Float, iy: Float, col: Color, al: Float) {
            val x0 = cx - w / 2f + ix
            val x1 = cx + w / 2f - ix
            val y0 = cy - h / 2f + iy
            val y1 = cy + h / 2f - iy
            p.poly(floatArrayOf(x0, cy, x0 + ch, y0, x1 - ch, y0, x1, cy, x1 - ch, y1, x0 + ch, y1), col, al)
        }
        hex(0f, 0f, DARK[color], a)
        hex(2.5f, 2.5f, COLORS[color], a)
        p.rrect(cx - w / 2f + ch + 3f, cy - h / 2f + 4f, w - 2f * ch - 6f, h * 0.22f, h * 0.11f, LIGHT[color], 0.55f * a)
        symbol(p, cx, cy + 1f, h * 0.30f, color, Pal.WHITE, 0.92f * a)
    }

    /** The sign on a nut: ten simple shapes, one for each colour. */
    fun symbol(p: Painter, cx: Float, cy: Float, r: Float, kind: Int, c: Color, a: Float) {
        when ((kind - 1).mod(10)) {
            0 -> p.circle(cx, cy, r * 0.85f, c, a)
            1 -> { p.circle(cx, cy, r, c, a); p.circle(cx, cy, r * 0.55f, DARK[kind.coerceIn(1, 10)], a) }
            2 -> p.poly(floatArrayOf(cx, cy - r * 1.1f, cx + r, cy, cx, cy + r * 1.1f, cx - r, cy), c, a)
            3 -> p.poly(floatArrayOf(cx, cy - r, cx + r * 1.05f, cy + r * 0.8f, cx - r * 1.05f, cy + r * 0.8f), c, a)
            4 -> { p.rect(cx - r * 0.28f, cy - r, r * 0.56f, r * 2f, c, a); p.rect(cx - r, cy - r * 0.28f, r * 2f, r * 0.56f, c, a) }
            5 -> p.star(cx, cy, r * 2.3f, c, a)
            6 -> { p.rrect(cx - r, cy - r * 0.62f, r * 2f, r * 0.42f, r * 0.2f, c, a); p.rrect(cx - r, cy + r * 0.2f, r * 2f, r * 0.42f, r * 0.2f, c, a) }
            7 -> { p.circle(cx - r * 0.62f, cy, r * 0.32f, c, a); p.circle(cx, cy, r * 0.32f, c, a); p.circle(cx + r * 0.62f, cy, r * 0.32f, c, a) }
            8 -> p.rrect(cx - r * 0.85f, cy - r * 0.85f, r * 1.7f, r * 1.7f, r * 0.2f, c, a)
            else -> Kit.heart(p, cx, cy, r * 1.9f, c, a)
        }
    }
}
