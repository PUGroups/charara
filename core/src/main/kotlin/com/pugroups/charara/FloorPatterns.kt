package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Pixmap
import com.pugroups.charara.logic.Floor

/**
 * The tile patterns of floors, terraces and paving. Every pattern fills a square pixmap with a design that repeats without a seam when
 * copies are laid side by side (the floor of a room shows it twice across). `a`, `b` and `c` are the three colours of the look.
 *  - star, diamond, check, zellige: a grid of 4 x 4 tiles with a design in each
 *  - planks: boards with staggered joints; herring: herringbone; marble: four slabs with veins; mosaic: small coloured squares
 */
object FloorPatterns {
    val names = listOf("star", "diamond", "check", "planks", "marble", "mosaic", "zellige", "herring")

    fun paint(pm: Pixmap, f: Floor) {
        val a = Pal.hex(f.a); val b = Pal.hex(f.b); val c = Pal.hex(f.c)
        val seed = (f.a + f.b + f.c + f.pat).hashCode()
        when (f.pat) {
            "planks" -> planks(pm, a, b, c, seed)
            "marble" -> marble(pm, a, b, c, seed)
            "mosaic" -> mosaic(pm, a, b, c, seed)
            "herring" -> herring(pm, a, b, c, seed)
            else -> tiles(pm, f.pat, a, b, c)
        }
    }

    private fun mix(x: Color, y: Color, t: Float) = Color(x.r + (y.r - x.r) * t, x.g + (y.g - x.g) * t, x.b + (y.b - x.b) * t, 1f)

    /** A small deterministic random source (the textures must look the same every time). */
    private class Rnd(seed: Int) {
        private var s = (seed.toLong() and 0x7fffffffL) % 2147483646L + 1L
        fun next(): Float { s = (s * 16807L) % 2147483647L; return s / 2147483647f }
        fun int(n: Int) = (next() * n).toInt().coerceIn(0, n - 1)
    }

    private fun grout(pm: Pixmap, x: Int, y: Int, w: Int, h: Int, t: Int, alpha: Float) {
        pm.setColor(60 / 255f, 36 / 255f, 16 / 255f, alpha)
        pm.fillRectangle(x, y, w, t); pm.fillRectangle(x, y + h - t, w, t)
        pm.fillRectangle(x, y + t, t, h - 2 * t); pm.fillRectangle(x + w - t, y + t, t, h - 2 * t)
    }

    private fun star(pm: Pixmap, cx: Int, cy: Int, h: Int) {
        pm.fillRectangle(cx - h, cy - h, 2 * h, 2 * h)
        val d = (h * 1.4142f).toInt()
        pm.fillTriangle(cx - d, cy, cx, cy - d, cx + d, cy)
        pm.fillTriangle(cx - d, cy, cx + d, cy, cx, cy + d)
    }

    private fun diamond(pm: Pixmap, cx: Int, cy: Int, d: Int) {
        pm.fillTriangle(cx - d, cy, cx, cy - d, cx + d, cy)
        pm.fillTriangle(cx - d, cy, cx + d, cy, cx, cy + d)
    }

    // ---------- a grid of 4 x 4 tiles ----------
    private fun tiles(pm: Pixmap, pat: String, a: Color, b: Color, c: Color) {
        val n = pm.width
        val count = 4
        val s = n / count
        for (i in 0 until count) for (j in 0 until count) {
            val x = i * s; val y = j * s
            val cx = x + s / 2; val cy = y + s / 2
            val odd = (i + j) % 2 == 1
            pm.setColor(if (odd) b else a)
            pm.fillRectangle(x, y, s, s)
            grout(pm, x, y, s, s, 6, 0.35f)
            pm.setColor(c)
            when (pat) {
                "star" -> {
                    star(pm, cx, cy, (s * 0.26f).toInt())
                    pm.setColor(if (odd) a else b)
                    pm.fillCircle(cx, cy, (s * 0.14f).toInt())
                }
                "check" -> {
                    // a thin frame inside every square, so that the squares do not melt into one another
                    pm.setColor(c.r, c.g, c.b, 0.6f)
                    val m = (s * 0.14f).toInt()
                    pm.fillRectangle(x + m, y + m, s - 2 * m, 4); pm.fillRectangle(x + m, y + s - m - 4, s - 2 * m, 4)
                    pm.fillRectangle(x + m, y + m + 4, 4, s - 2 * m - 8); pm.fillRectangle(x + s - m - 4, y + m + 4, 4, s - 2 * m - 8)
                    pm.setColor(c.r, c.g, c.b, 0.9f)
                    pm.fillCircle(cx, cy, (s * 0.05f).toInt())
                }
                "zellige" -> {
                    // an eight-point star, a smaller one inside it, and a diamond at every corner (the neighbours complete it)
                    star(pm, cx, cy, (s * 0.27f).toInt())
                    pm.setColor(if (odd) a else b)
                    star(pm, cx, cy, (s * 0.14f).toInt())
                    pm.setColor(c)
                    pm.fillCircle(cx, cy, (s * 0.05f).toInt())
                    val k = (s * 0.11f).toInt()
                    diamond(pm, x, y, k); diamond(pm, x + s, y, k); diamond(pm, x, y + s, k); diamond(pm, x + s, y + s, k)
                }
                else -> diamond(pm, cx, cy, (s * 0.2f * 1.4142f).toInt())
            }
        }
    }

    // ---------- boards ----------
    /** A rectangle that may run over the right edge of the texture: the rest comes back in on the left. */
    private fun wrapRect(pm: Pixmap, x: Int, y: Int, w: Int, h: Int) {
        val n = pm.width
        val x0 = ((x % n) + n) % n
        pm.fillRectangle(x0, y, minOf(w, n - x0), h)
        if (x0 + w > n) pm.fillRectangle(0, y, x0 + w - n, h)
    }

    private fun planks(pm: Pixmap, a: Color, b: Color, c: Color, seed: Int) {
        val n = pm.width
        val rows = 16
        val h = n / rows
        val len = n / 2
        val rnd = Rnd(seed)
        for (r in 0 until rows) {
            val off = (r * 3 % 4) * (len / 4)          // the joints of one row sit a quarter board away from those of the next
            for (k in 0 until 2) {
                val x = off + k * len
                val t = when (rnd.int(4)) { 0 -> 0f; 1 -> 0.3f; 2 -> 0.65f; else -> 1f }
                val col = mix(a, b, t)
                pm.setColor(col); wrapRect(pm, x, r * h, len, h)
                // the grain: a few thin darker lines along the board, and a light edge on top
                pm.setColor(0f, 0f, 0f, 0.10f)
                for (g in 0 until 3) wrapRect(pm, x + rnd.int(len / 2), r * h + 8 + rnd.int(h - 16), len / 4 + rnd.int(len / 3), 2)
                pm.setColor(c.r, c.g, c.b, 0.30f); wrapRect(pm, x, r * h, len, 4)
                pm.setColor(0f, 0f, 0f, 0.30f); wrapRect(pm, x, r * h + h - 3, len, 3)
                pm.setColor(0f, 0f, 0f, 0.38f); wrapRect(pm, x, r * h, 4, h)
            }
        }
    }

    private fun herring(pm: Pixmap, a: Color, b: Color, c: Color, seed: Int) {
        val n = pm.width
        val cells = 16
        val u = n / cells
        // every cell belongs to a plank of two cells; the planks lie in staircases (a row is four cells, then the pattern moves one step)
        fun phase(i: Int, j: Int) = (i - 3 * j + 1).mod(4)
        fun plankOf(i: Int, j: Int): Int {
            val ai: Int; val aj: Int
            when (phase(i, j)) {
                1 -> { ai = i; aj = j }
                2 -> { ai = i - 1; aj = j }
                3 -> { ai = i; aj = j }
                else -> { ai = i; aj = j - 1 }
            }
            return aj.mod(cells) * cells + ai.mod(cells)
        }
        val rnd = Rnd(seed)
        val shade = FloatArray(cells * cells) { when (rnd.int(4)) { 0 -> 0f; 1 -> 0.3f; 2 -> 0.65f; else -> 0.95f } }
        for (j in 0 until cells) for (i in 0 until cells) {
            val id = plankOf(i, j)
            pm.setColor(mix(a, b, shade[id]))
            pm.fillRectangle(i * u, j * u, u, u)
        }
        // the seams between planks, and a light edge on the upper side of each plank
        val t = 4
        for (j in 0 until cells) for (i in 0 until cells) {
            val id = plankOf(i, j)
            val x = i * u; val y = j * u
            if (plankOf(i + 1, j) != id) { pm.setColor(0f, 0f, 0f, 0.38f); pm.fillRectangle(x + u - t, y, t, u) }
            if (plankOf(i - 1, j) != id) { pm.setColor(0f, 0f, 0f, 0.38f); pm.fillRectangle(x, y, t, u) }
            if (plankOf(i, j + 1) != id) { pm.setColor(0f, 0f, 0f, 0.38f); pm.fillRectangle(x, y + u - t, u, t) }
            if (plankOf(i, j - 1) != id) { pm.setColor(c.r, c.g, c.b, 0.35f); pm.fillRectangle(x, y, u, t) }
        }
    }

    // ---------- slabs and small squares ----------
    private fun marble(pm: Pixmap, a: Color, b: Color, c: Color, seed: Int) {
        val n = pm.width
        val slab = n / 2
        val rnd = Rnd(seed)
        for (i in 0 until 2) for (j in 0 until 2) {
            val x = i * slab; val y = j * slab
            pm.setColor(mix(a, b, if ((i + j) % 2 == 1) 0.7f else 0.1f))
            pm.fillRectangle(x, y, slab, slab)
            // soft clouds
            for (k in 0 until 26) {
                pm.setColor(c.r, c.g, c.b, 0.045f)
                pm.fillCircle(x + rnd.int(slab), y + rnd.int(slab), 18 + rnd.int(46))
            }
            // veins: a wandering line, with a thinner one beside it
            for (k in 0 until 5) {
                var px = x + rnd.int(slab).toFloat(); var py = y + rnd.int(slab).toFloat()
                var ang = rnd.next() * 6.2832f
                val w = 1 + rnd.int(2)
                for (step in 0 until 16) {
                    val nx = px + Math.cos(ang.toDouble()).toFloat() * 34f
                    val ny = py + Math.sin(ang.toDouble()).toFloat() * 34f
                    pm.setColor(c.r, c.g, c.b, 0.55f)
                    for (o in -w..w) pm.drawLine(px.toInt(), py.toInt() + o, nx.toInt(), ny.toInt() + o)
                    pm.setColor(c.r, c.g, c.b, 0.22f)
                    pm.drawLine(px.toInt() + 5, py.toInt() + 4, nx.toInt() + 5, ny.toInt() + 4)
                    px = nx; py = ny
                    ang += (rnd.next() - 0.5f) * 1.1f
                }
            }
            grout(pm, x, y, slab, slab, 7, 0.32f)
        }
    }

    private fun mosaic(pm: Pixmap, a: Color, b: Color, c: Color, seed: Int) {
        val n = pm.width
        val cells = 32
        val u = n / cells
        val rnd = Rnd(seed)
        val ab = mix(a, b, 0.5f); val ac = mix(a, c, 0.5f)
        val palette = listOf(a, a, a, b, b, c, ab, ac)
        for (j in 0 until cells) for (i in 0 until cells) {
            val col = palette[rnd.int(palette.size)]
            pm.setColor(col); pm.fillRectangle(i * u, j * u, u, u)
            pm.setColor(1f, 1f, 1f, 0.16f); pm.fillRectangle(i * u + 2, j * u + 2, u - 4, 2)
            grout(pm, i * u, j * u, u, u, 2, 0.45f)
        }
    }
}
