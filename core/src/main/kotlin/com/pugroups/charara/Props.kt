package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The small things that stand on the ground of the maps: trees, bushes, rocks, flowers, houses. (x, y) is where it stands. */
internal object Props {
    const val PALM = 0
    const val ROUND = 1
    const val BUSH = 2
    const val ROCK = 3
    const val FLOWERS = 4
    const val REEDS = 5
    const val OLIVE = 6
    const val CYPRESS = 7
    const val CEDAR = 8
    const val PINE = 9
    const val AGAVE = 10
    const val HOUSES = 11
    const val MUD = 12
    const val ORANGE = 13
    const val COLUMN = 14
    const val OBELISK = 15

    fun draw(p: Painter, kind: Int, x: Float, y: Float, s: Float, seed: Int) {
        when (kind) {
            PALM -> palm(p, x, y, s, seed)
            ROUND -> roundTree(p, x, y, s)
            BUSH -> bush(p, x, y, s, seed)
            ROCK -> rock(p, x, y, s)
            FLOWERS -> flowers(p, x, y, s, seed)
            REEDS -> reeds(p, x, y, s, seed)
            OLIVE -> olive(p, x, y, s, seed)
            CYPRESS -> Arch.cypress(p, x, y, s)
            CEDAR -> cedar(p, x, y, s)
            PINE -> pine(p, x, y, s)
            AGAVE -> agave(p, x, y, s, seed)
            HOUSES -> houses(p, x, y, s, seed)
            MUD -> mudHouse(p, x, y, s, seed)
            ORANGE -> orange(p, x, y, s, seed)
            COLUMN -> brokenColumn(p, x, y, s, seed)
            OBELISK -> obelisk(p, x, y, s)
        }
    }

    fun palm(p: Painter, x: Float, y: Float, s: Float, seed: Int) {
        val lean = (((seed % 7) - 3) * 4f) * s
        p.ellipse(x + 8f * s, y + 2f * s, 24f * s, 7f * s, K.BLACK, 0.16f)
        val hgt = 78f * s
        var px = x; var py = y
        for (i in 1..5) {
            val u = i / 5f
            val nx = x + lean * u * u + 5f * s * sin(u * PI.toFloat())
            val ny = y - hgt * u
            p.line(px, py, nx, ny, (10f - 3.2f * u) * s, if (i % 2 == 0) K.TRUNK_D else K.TRUNK)
            px = nx; py = ny
        }
        val tx = px; val ty = py
        val angs = floatArrayOf(172f, 140f, 108f, 74f, 42f, 10f, 205f, -25f)
        for ((i, ang) in angs.withIndex()) {
            val r = ang * PI.toFloat() / 180f
            val mx = tx + cos(r) * 24f * s
            val my = ty - sin(r) * 15f * s
            val ex = tx + cos(r) * 46f * s
            val ey = ty - sin(r) * 12f * s + 15f * s
            val col = if (i % 2 == 0) K.LEAF else K.LEAF_L
            p.line(tx, ty, mx, my, 9f * s, col)
            p.line(mx, my, ex, ey, 6f * s, col)
            p.circle(ex, ey, 3f * s, col)
        }
        p.circle(tx - 4f * s, ty + 5f * s, 4.5f * s, K.TRUNK_D)
        p.circle(tx + 5f * s, ty + 6f * s, 4.5f * s, K.TRUNK_D)
    }

    fun roundTree(p: Painter, x: Float, y: Float, s: Float) {
        p.ellipse(x + 8f * s, y + 2f * s, 28f * s, 8f * s, K.BLACK, 0.16f)
        p.rect(x - 4.5f * s, y - 30f * s, 9f * s, 30f * s, K.TRUNK)
        p.circle(x, y - 48f * s, 27f * s, K.LEAF_D)
        p.circle(x - 6f * s, y - 52f * s, 22f * s, K.LEAF)
        p.circle(x - 10f * s, y - 57f * s, 12f * s, K.LEAF_L, 0.9f)
        p.circle(x + 12f * s, y - 40f * s, 14f * s, K.LEAF, 0.9f)
    }

    fun bush(p: Painter, x: Float, y: Float, s: Float, seed: Int) {
        p.ellipse(x + 3f * s, y + 1f * s, 26f * s, 7f * s, K.BLACK, 0.14f)
        p.circle(x - 11f * s, y - 7f * s, 12f * s, K.LEAF_D)
        p.circle(x + 10f * s, y - 8f * s, 13f * s, K.LEAF_D)
        p.circle(x, y - 14f * s, 15f * s, K.LEAF)
        p.circle(x - 4f * s, y - 18f * s, 8f * s, K.LEAF_L, 0.9f)
        if (seed % 2 == 0) {
            p.circle(x - 8f * s, y - 10f * s, 2.8f * s, K.MATCH)
            p.circle(x + 7f * s, y - 16f * s, 2.8f * s, K.MATCH)
            p.circle(x + 2f * s, y - 6f * s, 2.8f * s, K.MATCH)
        }
    }

    fun rock(p: Painter, x: Float, y: Float, s: Float) {
        p.ellipse(x + 3f * s, y + 1f * s, 24f * s, 7f * s, K.BLACK, 0.16f)
        p.ellipse(x, y - 8f * s, 19f * s, 12f * s, K.ROCK)
        p.ellipse(x - 3f * s, y - 11f * s, 14f * s, 8f * s, K.ROCK_L)
        p.ellipse(x + 17f * s, y - 4f * s, 9f * s, 6f * s, K.ROCK)
    }

    fun flowers(p: Painter, x: Float, y: Float, s: Float, seed: Int) {
        val cols = arrayOf(K.MATCH, K.ATTIC, K.WHITE, K.RIDDLE)
        for (i in 0 until 5) {
            val fx = x + ((i * 13 + seed) % 31 - 15) * s
            val fy = y + ((i * 7 + seed) % 15 - 7) * s
            p.line(fx, fy, fx, fy - 9f * s, 2.2f * s, K.LEAF_D)
            p.circle(fx, fy - 11f * s, 4.2f * s, cols[(i + seed) % cols.size])
            p.circle(fx, fy - 11f * s, 1.6f * s, K.GOLD)
        }
    }

    fun reeds(p: Painter, x: Float, y: Float, s: Float, seed: Int) {
        for (i in -2..2) {
            val h = (22f + ((i * 5 + seed) % 7) * 2f) * s
            p.line(x + i * 6f * s, y, x + i * 8f * s, y - h, 3f * s, if (i % 2 == 0) K.LEAF else K.LEAF_L)
        }
    }

    /** An old olive: a twisted trunk and a grey-green crown. */
    fun olive(p: Painter, x: Float, y: Float, s: Float, seed: Int) {
        p.ellipse(x + 6f * s, y + 2f * s, 26f * s, 7f * s, K.BLACK, 0.16f)
        val lean = (((seed % 5) - 2) * 3f) * s
        p.line(x, y, x + lean, y - 20f * s, 7f * s, K.TRUNK_D)
        p.line(x + lean, y - 20f * s, x + lean * 1.8f, y - 30f * s, 5f * s, K.TRUNK)
        p.circle(x - 12f * s + lean, y - 36f * s, 16f * s, K.OLIVE_D)
        p.circle(x + 13f * s + lean, y - 34f * s, 15f * s, K.OLIVE_D)
        p.circle(x + lean, y - 44f * s, 19f * s, K.OLIVE)
        p.circle(x - 6f * s + lean, y - 49f * s, 11f * s, K.OLIVE_L, 0.85f)
        p.circle(x + 12f * s + lean, y - 43f * s, 7f * s, K.OLIVE_L, 0.6f)
    }

    /** A cedar of Lebanon: flat tiers of dark green. */
    fun cedar(p: Painter, x: Float, y: Float, s: Float) {
        p.ellipse(x + 8f * s, y + 2f * s, 32f * s, 8f * s, K.BLACK, 0.16f)
        p.rect(x - 4f * s, y - 26f * s, 8f * s, 26f * s, K.TRUNK_D)
        val ws = floatArrayOf(40f, 33f, 26f, 18f)
        for ((i, w) in ws.withIndex()) {
            val yy = y - (22f + i * 15f) * s
            p.ellipse(x, yy, w * s, 11f * s, K.CEDAR)
            p.ellipse(x - 3f * s, yy - 4f * s, w * 0.75f * s, 7f * s, K.CEDAR_L, 0.85f)
        }
    }

    fun pine(p: Painter, x: Float, y: Float, s: Float) {
        p.ellipse(x + 6f * s, y + 2f * s, 24f * s, 6f * s, K.BLACK, 0.16f)
        p.rect(x - 3f * s, y - 24f * s, 6f * s, 24f * s, K.TRUNK_D)
        p.circle(x - 7f * s, y - 42f * s, 15f * s, K.LEAF_D)
        p.circle(x + 8f * s, y - 40f * s, 14f * s, K.LEAF_D)
        p.circle(x, y - 52f * s, 17f * s, K.LEAF)
        p.circle(x - 4f * s, y - 57f * s, 9f * s, K.LEAF_L, 0.8f)
    }

    fun agave(p: Painter, x: Float, y: Float, s: Float, seed: Int) {
        p.ellipse(x + 3f * s, y + 1f * s, 22f * s, 6f * s, K.BLACK, 0.14f)
        val n = 7
        for (i in 0 until n) {
            val a = (200f + i * 140f / (n - 1)) * (PI / 180.0).toFloat()
            val ex = x + cos(a) * 24f * s
            val ey = y - 6f * s - sin(-a) * 26f * s
            p.tri(x - 3f * s, y - 2f * s, x + 3f * s, y - 2f * s, ex, ey, if (i % 2 == 0) K.OLIVE else K.OLIVE_L)
        }
        if (seed % 3 == 0) { p.line(x, y - 4f * s, x + 2f * s, y - 46f * s, 2.4f * s, K.TRUNK); p.circle(x + 2f * s, y - 48f * s, 3.5f * s, K.GOLD_L) }
    }

    /** A little group of whitewashed houses with terracotta or flat roofs. */
    fun houses(p: Painter, x: Float, y: Float, s: Float, seed: Int) {
        p.ellipse(x, y + 2f * s, 52f * s, 8f * s, K.BLACK, 0.15f)
        val tiled = seed % 2 == 0
        Arch.house(p, x - 44f * s, y - 2f * s, 30f * s, 24f * s, K.WASH, K.WASH_SH, K.BLUE_DOOR, if (tiled) K.RED_ROOF else null)
        Arch.house(p, x - 8f * s, y, 36f * s, 32f * s, K.WASH, K.WASH_SH, K.BLUE_DOOR, if (tiled) K.RED_ROOF else null)
        Arch.house(p, x + 24f * s, y - 3f * s, 26f * s, 22f * s, K.WASH, K.WASH_SH, K.BLUE_DOOR, if (tiled) K.RED_ROOF else null)
    }

    /** A flat-roofed mud-brick house of the desert. */
    fun mudHouse(p: Painter, x: Float, y: Float, s: Float, seed: Int) {
        p.ellipse(x + 4f * s, y + 2f * s, 40f * s, 8f * s, K.BLACK, 0.15f)
        Arch.box(p, x - 28f * s, y - 30f * s, 36f * s, 30f * s, K.SANDST, K.SANDST_SH, 10f * s)
        Arch.box(p, x + 4f * s, y - 22f * s, 30f * s, 22f * s, K.SANDST_L, K.SANDST, 9f * s)
        p.rect(x - 30f * s, y - 33f * s, 40f * s, 4f * s, K.SANDST_SH)
        Arch.roundOpen(p, x - 14f * s, y, 10f * s, 18f * s, K.DARK)
        Arch.roundOpen(p, x + 18f * s, y, 9f * s, 14f * s, K.DARK)
        if (seed % 2 == 0) p.rect(x - 8f * s, y - 40f * s, 10f * s, 8f * s, K.SANDST_SH)
    }

    fun orange(p: Painter, x: Float, y: Float, s: Float, seed: Int) {
        Arch.tree(p, x, y, 0.8f * s, K.LEAF, K.LEAF_L, K.LEAF_D)
        p.circle(x - 8f * s, y - 36f * s, 2.6f * s, K.ORANGE); p.circle(x + 9f * s, y - 30f * s, 2.6f * s, K.ORANGE)
        p.circle(x + 1f * s, y - 44f * s, 2.6f * s, K.ORANGE); p.circle(x - 2f * s, y - 28f * s, 2.6f * s, K.ORANGE)
    }

    /** A Roman column left standing, or a stump. */
    fun brokenColumn(p: Painter, x: Float, y: Float, s: Float, seed: Int) {
        p.ellipse(x + 4f * s, y + 1f * s, 20f * s, 5f * s, K.BLACK, 0.14f)
        val h = (26f + (seed % 4) * 10f) * s
        Arch.column(p, x, y, h, 8f * s, K.SANDST_L, K.SANDST_SH)
        p.ellipse(x + 20f * s, y - 3f * s, 8f * s, 4f * s, K.SANDST)
    }

    fun obelisk(p: Painter, x: Float, y: Float, s: Float) {
        p.ellipse(x + 5f * s, y + 1f * s, 20f * s, 5f * s, K.BLACK, 0.16f)
        p.rect(x - 13f * s, y - 8f * s, 26f * s, 8f * s, K.SANDST_SH)
        p.quad(x - 8f * s, y - 8f * s, x + 8f * s, y - 8f * s, x + 5f * s, y - 84f * s, x - 5f * s, y - 84f * s, K.ROCK_L, K.STONE_D, K.STONE_D, K.ROCK_L)
        p.tri(x - 5f * s, y - 84f * s, x + 5f * s, y - 84f * s, x, y - 96f * s, K.GOLD)
        for (i in 0..4) p.line(x, y - 18f * s - i * 12f * s, x, y - 24f * s - i * 12f * s, 1.6f * s, K.STONE_D, 0.8f)
    }
}
