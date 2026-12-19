package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.pugroups.charara.logic.LevelType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** What the map needs to know about the player's progress. */
class MapState(
    val type: Array<LevelType>,
    val stars: IntArray,
    val done: BooleanArray,
    /** The level to play next (0-based), -1 when all are finished. */
    val current: Int,
    val chapterStars: IntArray,
    val chapterOpen: BooleanArray,
    val chapterNames: Array<String>
)

private object K {
    private fun c(s: String): Color = Pal.hex(s)
    val BLACK = c("#000000")
    val WHITE = c("#ffffff")
    val SEA_TOP = c("#1f8fb6")
    val SEA_BOT = c("#38b8d2")
    val SEA_LIGHT = c("#8fe6ea")
    val SHALLOW_OUT = c("#7fdfe2")
    val SHALLOW_IN = c("#aaf1ee")
    val FOAM = c("#ffffff")
    val CLIFF_D = c("#b98348")
    val CLIFF_M = c("#d4a35f")
    val SAND = c("#f3dba0")
    val SAND_L = c("#fbeec8")
    val GRASS_D = c("#5fa646")
    val GRASS = c("#82c855")
    val GRASS_L = c("#a6e070")
    val PATH_EDGE = c("#d9b878")
    val PATH = c("#fdf0cb")
    val LEAF = c("#3f9f4a")
    val LEAF_L = c("#63bd57")
    val LEAF_D = c("#2e8040")
    val TRUNK = c("#8d5b2d")
    val TRUNK_D = c("#6f4521")
    val ROCK = c("#98a2a7")
    val ROCK_L = c("#c4ccd0")
    val CREAM = c("#f1e4c3")
    val CREAM_SH = c("#d8c598")
    val TRIM = c("#c9a45a")
    val GOLD = c("#e9b83e")
    val GOLD_D = c("#b9841d")
    val GOLD_L = c("#ffe08a")
    val TEAL = c("#2a9d8f")
    val TEAL_D = c("#1b7a73")
    val TEAL_L = c("#62cbbb")
    val DOOR = c("#6b3f1f")
    val WIN = c("#2a5a70")
    val WIN_GLOW = c("#ffd98a")
    val RED_ROOF = c("#b0472f")
    val RED_ROOF_L = c("#d0634a")
    val WOOD = c("#a9742f")
    val WOOD_D = c("#7b4f1f")
    val WOOD_L = c("#cf9a4d")
    val STONE = c("#d5dbdc")
    val STONE_D = c("#a9b2b5")
    val WATER = c("#59c6e6")
    val WATER_L = c("#a3e8f5")
    val BOOK_R = c("#c0392b")
    val BOOK_B = c("#2e86c1")
    val BOOK_Y = c("#f1c40f")
    val BOOK_G = c("#27ae60")
    val STONE_NODE = c("#a9b0b4")
    val STONE_RIM = c("#6f777c")
    val STONE_HI = c("#d3d8da")
    val STONE_TXT = c("#7d868b")
    val GREEN_B = c("#5fcb55"); val GREEN_R = c("#2b8a3a"); val GREEN_H = c("#9cf07c")
    val TEAL_B = c("#3ac6cb"); val TEAL_R = c("#17808f"); val TEAL_H = c("#86ebe6")
    val AMBER_B = c("#f6b73a"); val AMBER_R = c("#b9741a"); val AMBER_H = c("#ffdc7a")
    val CUR_B = c("#ffd23f"); val CUR_R = c("#c68a0c"); val CUR_H = c("#fff1a6")
    val TXT_DARK = c("#4a2c0f")
    val MATCH = c("#ff6f91")
    val WORDS = c("#3cc8f0")
    val RIDDLE = c("#b388ff")
    val HIDDEN = c("#ffa94d")
    val ATTIC = c("#ffd166")
    val CLOUD = c("#ffffff")
    val CLOUD_SH = c("#cfe3ec")
    val CLOUD_TXT = c("#5f8fa6")
    val WATER_SHADOW = c("#0e5f80")
}

/** Draws the map (see `MapLayout` for where things are). All drawing goes through a `Painter`, in map coordinates. */
class MapArt(private val L: MapLayout = MapLayout.shared) {
    private val pt = FloatArray(2)
    private val dr = FloatArray(2)

    private fun vis(p: Painter, y0: Float, y1: Float) = y1 + p.oy > -80f && y0 + p.oy < p.viewH + 80f

    fun draw(p: Painter, st: MapState) {
        sea(p)
        waves(p)
        cloudShadows(p)
        for (isl in L.islands) if (vis(p, isl.y0, isl.y1)) island(p, isl, st)
        trail(p, st)
        for (isl in L.islands) if (vis(p, isl.y0, isl.y1)) sign(p, isl, st)
        for (b in L.boats) if (vis(p, b.y - 90f, b.y + 40f)) boat(p, b)
        clouds(p)
        for (i in 0 until MapLayout.N) {
            if (i == st.current) continue
            val x = L.nodes[i][0]; val y = L.nodes[i][1]
            if (vis(p, y - 80f, y + 80f)) node(p, i, x, y, st)
        }
        // the level to play is drawn last, so that its glow and lantern are never hidden by a neighbour
        if (st.current >= 0) {
            val x = L.nodes[st.current][0]; val y = L.nodes[st.current][1]
            if (vis(p, y - 120f, y + 80f)) node(p, st.current, x, y, st)
        }
        cloudBank(p)
    }

    // ---------- sea ----------
    private fun lerp(a: Color, b: Color, t: Float, out: Color): Color =
        out.set(a.r + (b.r - a.r) * t, a.g + (b.g - a.g) * t, a.b + (b.b - a.b) * t, 1f)

    private val c0 = Color()
    private val c1 = Color()

    private fun sea(p: Painter) {
        val step = 160f
        var y = 0f
        while (y < L.h) {
            if (vis(p, y, y + step)) {
                val t0 = 1f - y / L.h
                val t1 = 1f - min(L.h, y + step) / L.h
                // the water is deeper (darker) towards the top of the map
                lerp(K.SEA_BOT, K.SEA_TOP, t0, c0)
                lerp(K.SEA_BOT, K.SEA_TOP, t1, c1)
                p.gradV(0f, y, L.w, step + 1f, c0, c1)
            }
            y += step
        }
        // light patches on the water
        var i = 0
        while (i < 14) {
            val gy = 420f + i * 250f
            if (vis(p, gy - 200f, gy + 200f)) p.glow(if (i % 2 == 0) 130f else 590f, gy, 230f, K.SEA_LIGHT, 0.20f)
            i++
        }
    }

    private fun waves(p: Painter) {
        val t = p.time
        for (w in L.waves) {
            if (!vis(p, w.y - 8f, w.y + 8f)) continue
            val a = 0.20f + 0.12f * sin(t * 1.1f + w.phase)
            val l = w.len
            p.line(w.x, w.y, w.x + l * 0.3f, w.y - 3f, 2.4f, K.WHITE, a)
            p.line(w.x + l * 0.3f, w.y - 3f, w.x + l * 0.7f, w.y - 3f, 2.4f, K.WHITE, a)
            p.line(w.x + l * 0.7f, w.y - 3f, w.x + l, w.y, 2.4f, K.WHITE, a)
        }
    }

    // ---------- clouds ----------
    private fun cloudX(c: Cloud, t: Float): Float {
        val span = L.w + 560f
        var x = (c.x + t * c.speed) % span
        if (x < 0f) x += span
        return x - 280f
    }

    private fun cloudShadows(p: Painter) {
        for (c in L.clouds) {
            if (!vis(p, c.y - 40f, c.y + 160f)) continue
            val x = cloudX(c, p.time)
            p.ellipse(x + 46f * c.s, c.y + 104f * c.s, 96f * c.s, 20f * c.s, K.WATER_SHADOW, 0.13f)
            p.ellipse(x + 28f * c.s, c.y + 100f * c.s, 56f * c.s, 13f * c.s, K.WATER_SHADOW, 0.08f)
        }
    }

    private fun cloudPuffs(p: Painter, x: Float, y: Float, s: Float, a: Float) {
        p.ellipse(x + 10f * s, y + 18f * s, 98f * s, 24f * s, K.CLOUD_SH, 0.55f * a)
        p.circle(x - 46f * s, y + 4f * s, 26f * s, K.CLOUD, 0.95f * a)
        p.circle(x - 18f * s, y - 12f * s, 36f * s, K.CLOUD, 0.95f * a)
        p.circle(x + 18f * s, y - 20f * s, 40f * s, K.CLOUD, 0.95f * a)
        p.circle(x + 52f * s, y - 4f * s, 30f * s, K.CLOUD, 0.95f * a)
        p.circle(x + 76f * s, y + 8f * s, 21f * s, K.CLOUD, 0.95f * a)
        p.ellipse(x + 14f * s, y + 8f * s, 92f * s, 20f * s, K.CLOUD, 0.95f * a)
    }

    private fun clouds(p: Painter) {
        for (c in L.clouds) {
            if (!vis(p, c.y - 90f, c.y + 50f)) continue
            cloudPuffs(p, cloudX(c, p.time), c.y, c.s, 0.62f)
        }
    }

    /** The bank of cloud at the top of the map: what lies beyond is not there yet. */
    private fun cloudBank(p: Painter) {
        if (!vis(p, 0f, 560f)) return
        // rows of puffs from the front (low, bluish below) to the back (high, white); the top of the map is solid white
        for (r in 0 until 9) {
            val y = 500f - r * 62f
            var x = -70f + (r % 2) * 48f
            var j = 0
            while (x < L.w + 90f) {
                val rr = 64f + ((j * 37 + r * 53) % 29)
                val yy = y + sin((j + r * 1.3f) * 1.9f) * 12f
                p.ellipse(x + 6f, yy + rr * 0.62f, rr * 1.2f, rr * 0.6f, K.CLOUD_SH, if (r == 0) 0.7f else 0.5f)
                p.circle(x, yy, rr, K.CLOUD, 1f)
                x += rr * 1.15f
                j++
            }
        }
        p.rect(0f, 0f, L.w, 150f, K.CLOUD, 1f)
        p.glow(L.w / 2f, 150f, 260f, K.WHITE, 0.9f)
        p.text("المزيد من المراحل قريبًا", L.w / 2f, 214f, 36f, K.CLOUD_TXT, Al.C, Fonts.BOLD)
        // a little sparkle above the words
        val sx = L.w / 2f; val sy = 150f
        p.line(sx - 13f, sy, sx + 13f, sy, 4f, K.CLOUD_TXT, 0.8f)
        p.line(sx, sy - 13f, sx, sy + 13f, 4f, K.CLOUD_TXT, 0.8f)
        p.line(sx - 7f, sy - 7f, sx + 7f, sy + 7f, 2.6f, K.CLOUD_TXT, 0.6f)
        p.line(sx - 7f, sy + 7f, sx + 7f, sy - 7f, 2.6f, K.CLOUD_TXT, 0.6f)
    }

    // ---------- islands ----------
    private fun island(p: Painter, isl: Island, st: MapState) {
        val bl = isl.blobs
        for (b in bl) p.ellipse(b.x, b.y + 8f, b.rx + 50f, b.ry + 42f, K.SHALLOW_OUT, 0.20f)
        for (b in bl) p.ellipse(b.x, b.y + 7f, b.rx + 30f, b.ry + 25f, K.SHALLOW_IN, 0.30f)
        for (b in bl) p.ellipse(b.x, b.y + 8f, b.rx + 11f, b.ry + 9f, K.FOAM, 0.62f)
        for (b in bl) p.ellipse(b.x, b.y + 24f, b.rx, b.ry, K.CLIFF_D)
        for (b in bl) p.ellipse(b.x, b.y + 14f, b.rx, b.ry, K.CLIFF_M)
        for (b in bl) p.ellipse(b.x, b.y, b.rx, b.ry, K.SAND)
        for (b in bl) p.ellipse(b.x - 5f, b.y - 6f, b.rx * 0.86f, b.ry * 0.80f, K.SAND_L, 0.55f)
        for (g in isl.grass) {
            p.ellipse(g.x, g.y + 6f, g.rx, g.ry, K.GRASS_D)
            p.ellipse(g.x, g.y, g.rx, g.ry, K.GRASS)
            p.ellipse(g.x - g.rx * 0.1f, g.y - g.ry * 0.18f, g.rx * 0.78f, g.ry * 0.62f, K.GRASS_L, 0.55f)
        }
        for (pr in isl.props) {
            if (!vis(p, pr.y - 260f, pr.y + 30f)) continue
            when (pr.kind) {
                0 -> palm(p, pr.x, pr.y, pr.s, pr.seed)
                1 -> roundTree(p, pr.x, pr.y, pr.s)
                2 -> bush(p, pr.x, pr.y, pr.s, pr.seed)
                3 -> rock(p, pr.x, pr.y, pr.s)
                4 -> flowers(p, pr.x, pr.y, pr.s, pr.seed)
                5 -> reeds(p, pr.x, pr.y, pr.s, pr.seed)
                else -> landmark(p, isl.ch, pr.x, pr.y)
            }
        }
    }

    private fun arcLine(p: Painter, cx: Float, cy: Float, r: Float, a0: Float, a1: Float, width: Float, c: Color, a: Float = 1f, segs: Int = 14) {
        var px = cx + cos(a0 * PI.toFloat() / 180f) * r
        var py = cy - sin(a0 * PI.toFloat() / 180f) * r
        for (i in 1..segs) {
            val ang = (a0 + (a1 - a0) * i / segs) * PI.toFloat() / 180f
            val x = cx + cos(ang) * r
            val y = cy - sin(ang) * r
            p.line(px, py, x, y, width, c, a)
            px = x; py = y
        }
    }

    // ---------- things that stand on the islands ----------
    private fun palm(p: Painter, x: Float, y: Float, s: Float, seed: Int) {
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

    private fun roundTree(p: Painter, x: Float, y: Float, s: Float) {
        p.ellipse(x + 8f * s, y + 2f * s, 28f * s, 8f * s, K.BLACK, 0.16f)
        p.rect(x - 4.5f * s, y - 30f * s, 9f * s, 30f * s, K.TRUNK)
        p.circle(x, y - 48f * s, 27f * s, K.LEAF_D)
        p.circle(x - 6f * s, y - 52f * s, 22f * s, K.LEAF)
        p.circle(x - 10f * s, y - 57f * s, 12f * s, K.LEAF_L, 0.9f)
        p.circle(x + 12f * s, y - 40f * s, 14f * s, K.LEAF, 0.9f)
    }

    private fun bush(p: Painter, x: Float, y: Float, s: Float, seed: Int) {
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

    private fun rock(p: Painter, x: Float, y: Float, s: Float) {
        p.ellipse(x + 3f * s, y + 1f * s, 24f * s, 7f * s, K.BLACK, 0.16f)
        p.ellipse(x, y - 8f * s, 19f * s, 12f * s, K.ROCK)
        p.ellipse(x - 3f * s, y - 11f * s, 14f * s, 8f * s, K.ROCK_L)
        p.ellipse(x + 17f * s, y - 4f * s, 9f * s, 6f * s, K.ROCK)
    }

    private fun flowers(p: Painter, x: Float, y: Float, s: Float, seed: Int) {
        val cols = arrayOf(K.MATCH, K.ATTIC, K.WHITE, K.RIDDLE)
        for (i in 0 until 5) {
            val fx = x + ((i * 13 + seed) % 31 - 15) * s
            val fy = y + ((i * 7 + seed) % 15 - 7) * s
            p.line(fx, fy, fx, fy - 9f * s, 2.2f * s, K.LEAF_D)
            p.circle(fx, fy - 11f * s, 4.2f * s, cols[(i + seed) % cols.size])
            p.circle(fx, fy - 11f * s, 1.6f * s, K.GOLD)
        }
    }

    private fun reeds(p: Painter, x: Float, y: Float, s: Float, seed: Int) {
        for (i in -2..2) {
            val h = (22f + ((i * 5 + seed) % 7) * 2f) * s
            p.line(x + i * 6f * s, y, x + i * 8f * s, y - h, 3f * s, if (i % 2 == 0) K.LEAF else K.LEAF_L)
        }
    }

    // ---------- the four landmarks ----------
    private fun landmark(p: Painter, ch: Int, bx: Float, by: Float) {
        when (ch) {
            0 -> majlis(p, bx, by)
            1 -> library(p, bx, by)
            2 -> court(p, bx, by)
            else -> palace(p, bx, by)
        }
    }

    private fun minaret(p: Painter, x: Float, by: Float, h: Float, roof: Color, roofL: Color) {
        p.rect(x - 13f, by - h, 26f, h, K.CREAM)
        p.rect(x + 4f, by - h, 9f, h, K.CREAM_SH)
        p.rect(x - 17f, by - h * 0.74f, 34f, 8f, K.TRIM)
        p.rect(x - 15f, by - h, 30f, 7f, K.TRIM)
        p.rrect(x - 4f, by - h * 0.9f, 8f, 18f, 4f, K.WIN)
        p.rrect(x - 4f, by - h * 0.55f, 8f, 18f, 4f, K.WIN)
        p.quad(x - 17f, by - h, x + 17f, by - h, x, by - h - 46f, x, by - h - 46f, roof, roof, roofL, roofL)
        p.quad(x - 17f, by - h, x, by - h, x, by - h - 46f, x, by - h - 46f, roofL, roofL, roofL, roofL, 0.55f)
        p.line(x, by - h - 44f, x, by - h - 56f, 3f, K.GOLD)
        p.circle(x, by - h - 58f, 5f, K.GOLD)
    }

    private fun majlis(p: Painter, bx: Float, by: Float) {
        p.ellipse(bx + 14f, by + 6f, 132f, 21f, K.BLACK, 0.18f)
        minaret(p, bx - 96f, by, 168f, K.TEAL_D, K.TEAL)
        minaret(p, bx + 96f, by, 168f, K.TEAL_D, K.TEAL)
        // dome
        p.circle(bx, by - 132f, 55f, K.TEAL_D)
        p.circle(bx - 5f, by - 136f, 49f, K.TEAL)
        p.glow(bx - 20f, by - 158f, 28f, K.WHITE, 0.4f)
        p.rect(bx - 58f, by - 132f, 116f, 46f, K.CREAM)
        p.rect(bx + 26f, by - 132f, 32f, 46f, K.CREAM_SH)
        p.rect(bx - 62f, by - 90f, 124f, 7f, K.TRIM)
        p.line(bx, by - 184f, bx, by - 208f, 4f, K.GOLD)
        p.circle(bx, by - 211f, 6.5f, K.GOLD)
        // the hall
        p.rect(bx - 106f, by - 84f, 212f, 84f, K.CREAM)
        p.rect(bx - 106f, by - 84f, 212f, 9f, K.TRIM)
        p.rect(bx - 106f, by - 13f, 212f, 13f, K.CREAM_SH)
        for (sx in floatArrayOf(-78f, -46f, 46f, 78f)) {
            p.rrect(bx + sx - 9f, by - 62f, 18f, 42f, 9f, K.WIN)
            p.rrect(bx + sx - 6f, by - 38f, 12f, 18f, 6f, K.WIN_GLOW, 0.8f)
        }
        p.rrect(bx - 25f, by - 70f, 50f, 70f, 25f, K.GOLD)
        p.rrect(bx - 21f, by - 66f, 42f, 66f, 21f, K.DOOR)
        p.rrect(bx - 15f, by - 56f, 30f, 56f, 15f, K.WIN_GLOW, 0.35f)
        p.rect(bx - 1.5f, by - 56f, 3f, 56f, K.TRIM, 0.7f)
    }

    private fun library(p: Painter, bx: Float, by: Float) {
        p.ellipse(bx + 12f, by + 6f, 138f, 21f, K.BLACK, 0.18f)
        for (s in intArrayOf(-1, 1)) {
            val wx = bx + s * 92f
            p.rect(wx - 46f, by - 96f, 92f, 96f, K.CREAM)
            p.rect(wx - 46f, by - 96f, 92f, 9f, K.TRIM)
            p.rect(wx - 52f, by - 104f, 104f, 9f, K.CREAM_SH)
            p.rect(wx - 46f, by - 13f, 92f, 13f, K.CREAM_SH)
            for (j in -1..1) {
                p.rrect(wx + j * 27f - 8f, by - 78f, 16f, 46f, 8f, K.WIN)
                p.rrect(wx + j * 27f - 5f, by - 54f, 10f, 22f, 5f, K.WIN_GLOW, 0.85f)
            }
        }
        // tower
        p.rect(bx - 40f, by - 196f, 80f, 196f, K.CREAM)
        p.rect(bx + 20f, by - 196f, 20f, 196f, K.CREAM_SH)
        p.rect(bx - 44f, by - 124f, 88f, 8f, K.TRIM)
        p.rect(bx - 44f, by - 198f, 88f, 9f, K.TRIM)
        p.quad(bx - 50f, by - 198f, bx + 50f, by - 198f, bx, by - 258f, bx, by - 258f, K.RED_ROOF, K.RED_ROOF, K.RED_ROOF_L, K.RED_ROOF_L)
        p.quad(bx - 50f, by - 198f, bx, by - 198f, bx, by - 258f, bx, by - 258f, K.RED_ROOF_L, K.RED_ROOF_L, K.RED_ROOF_L, K.RED_ROOF_L, 0.45f)
        p.line(bx, by - 256f, bx, by - 276f, 3f, K.GOLD)
        p.circle(bx, by - 279f, 6f, K.GOLD)
        // clock
        p.circle(bx, by - 160f, 21f, K.GOLD)
        p.circle(bx, by - 160f, 17f, K.CREAM)
        p.line(bx, by - 160f, bx, by - 173f, 2.6f, K.DOOR)
        p.line(bx, by - 160f, bx + 9f, by - 156f, 2.6f, K.DOOR)
        p.rrect(bx - 9f, by - 112f, 18f, 44f, 9f, K.WIN)
        p.rrect(bx - 6f, by - 88f, 12f, 20f, 6f, K.WIN_GLOW, 0.85f)
        // door and steps
        p.rrect(bx - 20f, by - 56f, 40f, 56f, 20f, K.GOLD)
        p.rrect(bx - 16f, by - 52f, 32f, 52f, 16f, K.DOOR)
        p.rect(bx - 36f, by - 7f, 72f, 7f, K.CREAM_SH)
        p.rect(bx - 46f, by, 92f, 7f, K.STONE_D)
        // a stack of books at the foot of the tower
        p.rrect(bx + 140f, by - 12f, 56f, 14f, 4f, K.BOOK_R)
        p.rrect(bx + 144f, by - 26f, 48f, 14f, 4f, K.BOOK_B)
        p.rrect(bx + 138f, by - 40f, 54f, 14f, 4f, K.BOOK_Y)
        p.rrect(bx + 146f, by - 54f, 44f, 14f, 4f, K.BOOK_G)
        p.rect(bx + 146f, by - 9f, 46f, 3f, K.CREAM, 0.7f)
        p.rect(bx + 150f, by - 23f, 38f, 3f, K.CREAM, 0.7f)
    }

    private fun archPergola(p: Painter, x: Float, by: Float, w: Float, h: Float, seed: Int) {
        val hw = w / 2f
        p.rect(x - hw, by - h + hw, 12f, h - hw, K.CREAM)
        p.rect(x + hw - 12f, by - h + hw, 12f, h - hw, K.CREAM)
        p.rect(x + hw - 5f, by - h + hw, 5f, h - hw, K.CREAM_SH)
        arcLine(p, x, by - h + hw, hw - 6f, 0f, 180f, 12f, K.CREAM, 1f, 12)
        for (i in 0..9) {
            val a = (i * 18f + seed % 7) * PI.toFloat() / 180f
            val vx = x + cos(a) * (hw - 5f)
            val vy = by - h + hw - sin(a) * (hw - 5f)
            p.circle(vx, vy, 6.5f, if (i % 2 == 0) K.LEAF else K.LEAF_L)
            if (i % 3 == 0) p.circle(vx + 2f, vy - 2f, 3f, K.MATCH)
        }
        for (i in 0..3) p.circle(x - hw + 6f, by - 20f - i * 22f, 5f, K.LEAF, 0.95f)
    }

    private fun court(p: Painter, bx: Float, by: Float) {
        val t = p.time
        archPergola(p, bx - 122f, by + 2f, 76f, 132f, 1)
        archPergola(p, bx + 122f, by + 2f, 76f, 132f, 4)
        p.ellipse(bx, by - 2f, 158f, 42f, K.CLIFF_M)
        p.ellipse(bx, by - 7f, 152f, 38f, K.CREAM)
        p.ellipse(bx, by - 9f, 118f, 28f, K.CREAM_SH)
        p.ellipse(bx, by - 11f, 112f, 25f, K.TRIM, 0.6f)
        // fountain
        p.ellipse(bx, by - 12f, 62f, 21f, K.STONE_D)
        p.ellipse(bx, by - 17f, 58f, 19f, K.STONE)
        p.ellipse(bx, by - 19f, 48f, 14f, K.WATER)
        p.ellipse(bx - 6f, by - 21f, 30f, 8f, K.WATER_L, 0.7f)
        p.rect(bx - 7f, by - 74f, 14f, 56f, K.STONE)
        p.rect(bx + 2f, by - 74f, 5f, 56f, K.STONE_D)
        p.ellipse(bx, by - 76f, 33f, 11f, K.STONE_D)
        p.ellipse(bx, by - 79f, 30f, 10f, K.STONE)
        p.ellipse(bx, by - 81f, 24f, 7f, K.WATER_L)
        p.circle(bx, by - 86f, 7f, K.GOLD)
        // water jets
        val sh = 0.6f + 0.25f * sin(t * 5f)
        for (side in intArrayOf(-1, 1)) {
            p.line(bx, by - 88f, bx + side * 14f, by - 100f, 3.4f, K.WATER_L, sh)
            p.line(bx + side * 14f, by - 100f, bx + side * 30f, by - 90f, 3.4f, K.WATER_L, sh)
            p.line(bx + side * 30f, by - 90f, bx + side * 40f, by - 72f, 3f, K.WATER_L, sh * 0.8f)
        }
        p.line(bx, by - 88f, bx, by - 112f, 3.6f, K.WATER_L, sh)
        for (i in 0 until 6) {
            val u = ((t * 0.9f + i / 6f) % 1f)
            p.circle(bx + (i - 2.5f) * 9f, by - 112f + u * 30f, 2.4f, K.WHITE, 0.9f * (1f - u))
        }
        // seats and pots
        p.rrect(bx - 150f, by + 4f, 40f, 12f, 4f, K.WOOD)
        p.rrect(bx + 110f, by + 4f, 40f, 12f, 4f, K.WOOD)
        for (sx in floatArrayOf(-84f, 84f)) {
            p.rrect(bx + sx - 10f, by - 22f, 20f, 18f, 4f, K.RED_ROOF)
            p.circle(bx + sx, by - 30f, 10f, K.LEAF)
            p.circle(bx + sx - 3f, by - 33f, 4f, K.MATCH)
            p.circle(bx + sx + 5f, by - 29f, 4f, K.ATTIC)
        }
    }

    private fun palace(p: Painter, bx: Float, by: Float) {
        val t = p.time
        p.ellipse(bx + 12f, by + 7f, 150f, 23f, K.BLACK, 0.18f)
        // corner towers
        for (s in intArrayOf(-1, 1)) minaret(p, bx + s * 126f, by, 150f, K.GOLD_D, K.GOLD)
        // side domes
        for (s in intArrayOf(-1, 1)) {
            p.circle(bx + s * 66f, by - 100f, 36f, K.TEAL_D)
            p.circle(bx + s * 66f - 3f, by - 103f, 32f, K.TEAL)
            p.line(bx + s * 66f, by - 134f, bx + s * 66f, by - 152f, 3f, K.GOLD)
            p.circle(bx + s * 66f, by - 154f, 4.5f, K.GOLD)
        }
        // big dome
        p.rect(bx - 60f, by - 150f, 120f, 70f, K.CREAM)
        p.rect(bx + 30f, by - 150f, 30f, 70f, K.CREAM_SH)
        p.circle(bx, by - 150f, 64f, K.GOLD_D)
        p.circle(bx - 5f, by - 154f, 58f, K.GOLD)
        p.glow(bx - 22f, by - 180f, 30f, K.GOLD_L, 0.7f)
        p.rect(bx - 66f, by - 90f, 132f, 8f, K.TRIM)
        // crescent finial
        p.line(bx, by - 212f, bx, by - 236f, 4f, K.GOLD)
        arcLine(p, bx, by - 252f, 15f, 55f, 325f, 6f, K.GOLD, 1f, 16)
        p.circle(bx + 8f, by - 252f, 4f, K.GOLD_L)
        // body
        p.rect(bx - 140f, by - 82f, 280f, 82f, K.CREAM)
        p.rect(bx - 140f, by - 82f, 280f, 9f, K.TRIM)
        p.rect(bx - 140f, by - 13f, 280f, 13f, K.CREAM_SH)
        for (sx in floatArrayOf(-108f, -76f, -44f, 44f, 76f, 108f)) {
            p.rrect(bx + sx - 8f, by - 62f, 16f, 40f, 8f, K.WIN)
            p.rrect(bx + sx - 5f, by - 40f, 10f, 18f, 5f, K.WIN_GLOW, 0.85f)
        }
        p.rrect(bx - 30f, by - 78f, 60f, 78f, 30f, K.GOLD)
        p.rrect(bx - 25f, by - 73f, 50f, 73f, 25f, K.DOOR)
        p.rrect(bx - 18f, by - 62f, 36f, 62f, 18f, K.WIN_GLOW, 0.4f)
        p.rect(bx - 40f, by - 7f, 80f, 7f, K.CREAM_SH)
        p.rect(bx - 52f, by, 104f, 7f, K.STONE_D)
        // a few stars that twinkle above the palace
        for (i in 0 until 4) {
            val sx = bx + (i - 1.5f) * 70f
            val sy = by - 270f - (i % 2) * 20f
            val a = 0.5f + 0.5f * sin(t * 2.2f + i * 1.7f)
            p.line(sx - 7f, sy, sx + 7f, sy, 2.4f, K.WHITE, a)
            p.line(sx, sy - 7f, sx, sy + 7f, 2.4f, K.WHITE, a)
        }
    }

    // ---------- the route: path on the islands, bridges over the sea ----------
    private fun trail(p: Painter, st: MapState) {
        val n = L.trailX.size
        // land path (edge first, then the lighter middle)
        for (i in 0 until n) if (L.trailLand[i] && vis(p, L.trailY[i] - 20f, L.trailY[i] + 20f)) p.circle(L.trailX[i], L.trailY[i], 15.5f, K.PATH_EDGE, 0.75f)
        for (i in 0 until n) if (L.trailLand[i] && vis(p, L.trailY[i] - 20f, L.trailY[i] + 20f)) p.circle(L.trailX[i], L.trailY[i], 11.5f, K.PATH, 0.95f)
        // dots over the water
        var i = 0
        while (i < n) {
            if (!L.trailLand[i] && vis(p, L.trailY[i] - 8f, L.trailY[i] + 8f)) p.circle(L.trailX[i], L.trailY[i], 3.4f, K.WHITE, 0.78f)
            i += 2
        }
        // the bridges between islands: posts, planks, then the post heads
        val pl = L.planks
        val m = pl.size / 5
        for (k in 0 until m) {
            val x = pl[k * 5]; val y = pl[k * 5 + 1]; val nx = pl[k * 5 + 2]; val ny = pl[k * 5 + 3]
            if (!vis(p, y - 30f, y + 30f)) continue
            if (k % 4 == 0) {
                p.line(x + nx * 17f, y + ny * 17f, x + nx * 17f, y + ny * 17f - 16f, 4f, K.WOOD_D)
                p.line(x - nx * 17f, y - ny * 17f, x - nx * 17f, y - ny * 17f - 16f, 4f, K.WOOD_D)
            }
        }
        for (k in 0 until m) {
            val x = pl[k * 5]; val y = pl[k * 5 + 1]; val nx = pl[k * 5 + 2]; val ny = pl[k * 5 + 3]
            if (!vis(p, y - 24f, y + 24f)) continue
            p.line(x + nx * 18f, y + ny * 18f + 3f, x - nx * 18f, y - ny * 18f + 3f, 9.5f, K.WOOD_D)
            p.line(x + nx * 18f, y + ny * 18f, x - nx * 18f, y - ny * 18f, 8.5f, if (k % 2 == 0) K.WOOD else K.WOOD_L)
        }
        for (k in 0 until m) {
            if (k % 4 != 0) continue
            val x = pl[k * 5]; val y = pl[k * 5 + 1]; val nx = pl[k * 5 + 2]; val ny = pl[k * 5 + 3]
            if (!vis(p, y - 30f, y + 30f)) continue
            p.circle(x + nx * 18f, y + ny * 18f - 16f, 4.2f, K.WOOD_D)
            p.circle(x - nx * 18f, y - ny * 18f - 16f, 4.2f, K.WOOD_D)
        }
        pier(p)
    }

    private fun pier(p: Painter) {
        val x = L.nodes[0][0]; val y = L.nodes[0][1]
        if (!vis(p, y - 40f, y + 220f)) return
        p.ellipse(x, y + 80f, 120f, 32f, K.WATER_SHADOW, 0.12f)
        for (i in 0..5) {
            val yy = y + 30f + i * 20f
            p.rect(x - 46f, yy + 2f, 92f, 17f, K.WOOD_D)
            p.rect(x - 46f, yy, 92f, 16f, if (i % 2 == 0) K.WOOD else K.WOOD_L)
        }
        for (s in intArrayOf(-1, 1)) for (i in 0..2) {
            p.rect(x + s * 50f - 4f, y + 40f + i * 40f - 8f, 8f, 26f, K.WOOD_D)
            p.circle(x + s * 50f, y + 40f + i * 40f - 8f, 5f, K.WOOD)
        }
        p.ellipse(x, y + 160f, 56f, 9f, K.WHITE, 0.4f)
    }

    // ---------- signboards ----------
    private fun sign(p: Painter, isl: Island, st: MapState) {
        val x = isl.signX; val y = isl.signY
        if (!vis(p, y - 60f, y + 70f)) return
        val name = st.chapterNames[isl.ch]
        val open = st.chapterOpen[isl.ch]
        val w = 150f
        val shallow = !onLandPoint(isl, x, y + 52f)
        if (shallow) {
            p.ellipse(x - w / 4f, y + 54f, 22f, 7f, K.WHITE, 0.55f)
            p.ellipse(x + w / 4f, y + 54f, 22f, 7f, K.WHITE, 0.55f)
        } else p.ellipse(x + 4f, y + 54f, w / 2f * 0.9f, 9f, K.BLACK, 0.16f)
        p.rect(x - w / 4f - 5f, y + 14f, 10f, 40f, K.WOOD_D)
        p.rect(x + w / 4f - 5f, y + 14f, 10f, 40f, K.WOOD_D)
        p.rrect(x - w / 2f, y - 44f, w, 66f, 14f, K.WOOD_D)
        p.rrect(x - w / 2f + 3f, y - 46f, w - 6f, 62f, 12f, if (open) K.WOOD_L else K.STONE_D)
        p.rrect(x - w / 2f + 8f, y - 41f, w - 16f, 52f, 9f, if (open) K.WOOD else K.STONE_NODE)
        p.text(name, x, y - 24f, 28f, if (open) K.CREAM else K.WHITE, Al.C, Fonts.BOLD)
        val got = st.chapterStars[isl.ch]
        val s = "$got/$PER_STARS"
        val tw = p.textW(s, 21f, Fonts.MED)
        p.star(x - tw / 2f - 13f, y + 1f, 21f, K.GOLD_L)
        p.text(s, x + 11f, y + 1f, 21f, if (open) K.CREAM else K.WHITE, Al.C, Fonts.MED)
    }

    private fun onLandPoint(isl: Island, x: Float, y: Float): Boolean {
        for (b in isl.blobs) { val dx = (x - b.x) / b.rx; val dy = (y - b.y) / b.ry; if (dx * dx + dy * dy <= 1f) return true }
        return false
    }

    // ---------- boats ----------
    private fun boat(p: Painter, b: Boat) {
        val t = p.time
        val x = b.x + sin(t * 0.14f + b.phase) * 34f * b.dir
        val y = b.y + sin(t * 1.3f + b.phase) * 3f
        val s = b.s
        p.ellipse(x, y + 12f * s, 40f * s, 6f * s, K.WHITE, 0.45f)
        p.ellipse(x + 6f * s, y + 16f * s, 52f * s, 6f * s, K.WATER_SHADOW, 0.10f)
        p.quad(x - 26f * s, y - 4f * s, x + 26f * s, y - 4f * s, x + 18f * s, y + 10f * s, x - 18f * s, y + 10f * s, K.WOOD_L, K.WOOD_L, K.WOOD_D, K.WOOD_D)
        p.rect(x - 26f * s, y - 6f * s, 52f * s, 4f * s, K.CREAM)
        p.line(x, y - 5f * s, x, y - 58f * s, 3.2f * s, K.WOOD_D)
        p.quad(x + 3f * s, y - 56f * s, x + 3f * s, y - 56f * s, x + 34f * s, y - 9f * s, x + 3f * s, y - 9f * s, K.WHITE, K.WHITE, K.CLOUD_SH, K.WHITE)
        p.quad(x - 3f * s, y - 46f * s, x - 3f * s, y - 46f * s, x - 3f * s, y - 9f * s, x - 26f * s, y - 9f * s, K.CREAM, K.CREAM, K.CREAM, K.CLOUD_SH)
        p.quad(x, y - 58f * s, x + 14f * s, y - 54f * s, x + 14f * s, y - 54f * s, x, y - 50f * s, K.RED_ROOF, K.RED_ROOF, K.RED_ROOF, K.RED_ROOF)
    }

    // ---------- the level discs ----------
    private fun typeColor(t: LevelType): Color = when (t) {
        LevelType.MATCH3 -> K.MATCH
        LevelType.WORDS -> K.WORDS
        LevelType.RIDDLE -> K.RIDDLE
        LevelType.HIDDEN -> K.HIDDEN
        LevelType.ATTIC -> K.ATTIC
    }

    private fun cup(p: Painter, cx: Float, cy: Float, s: Float, body: Color, rim: Color, a: Float) {
        // handles
        p.ring(cx - 15f * s, cy - 3f * s, 9f * s, rim, a)
        p.ring(cx + 15f * s, cy - 3f * s, 9f * s, rim, a)
        // bowl
        p.quad(cx - 14f * s, cy - 14f * s, cx + 14f * s, cy - 14f * s, cx + 8f * s, cy + 7f * s, cx - 8f * s, cy + 7f * s, body, body, rim, rim, a)
        p.ellipse(cx, cy - 14f * s, 14f * s, 4f * s, body, a)
        p.rect(cx - 3f * s, cy + 6f * s, 6f * s, 8f * s, rim, a)
        p.rrect(cx - 11f * s, cy + 13f * s, 22f * s, 6f * s, 2f * s, rim, a)
    }

    private fun lantern(p: Painter, cx: Float, cy: Float, s: Float) {
        val t = p.time
        p.glow(cx, cy, 36f * s, K.GOLD_L, 0.5f + 0.2f * sin(t * 4f))
        p.line(cx, cy - 22f * s, cx, cy - 30f * s, 2.5f * s, K.GOLD_D)
        p.rrect(cx - 9f * s, cy - 22f * s, 18f * s, 6f * s, 3f * s, K.GOLD_D)
        p.rrect(cx - 11f * s, cy - 17f * s, 22f * s, 28f * s, 9f * s, K.GOLD)
        p.rrect(cx - 7f * s, cy - 13f * s, 14f * s, 20f * s, 6f * s, K.WIN_GLOW)
        p.circle(cx, cy - 2f * s, 4.5f * s, K.WHITE, 0.9f)
        p.rrect(cx - 9f * s, cy + 9f * s, 18f * s, 6f * s, 3f * s, K.GOLD_D)
    }

    private fun node(p: Painter, i: Int, cx: Float, cy: Float, st: MapState) {
        val done = st.done[i]
        val cur = i == st.current
        val locked = !done && !cur
        val trophy = (i + 1) % MapLayout.PER == 0
        val r = if (cur) 40f else if (trophy) 37f else 32f
        val t = p.time
        // soft shadow under the disc
        p.ellipse(cx + 2f, cy + r + 2f, r * 0.95f, 9f, K.BLACK, 0.22f)
        val rim: Color; val body: Color; val hi: Color
        if (cur) { rim = K.CUR_R; body = K.CUR_B; hi = K.CUR_H }
        else if (locked) { rim = K.STONE_RIM; body = K.STONE_NODE; hi = K.STONE_HI }
        else when (st.stars[i]) {
            3 -> { rim = K.GREEN_R; body = K.GREEN_B; hi = K.GREEN_H }
            2 -> { rim = K.TEAL_R; body = K.TEAL_B; hi = K.TEAL_H }
            else -> { rim = K.AMBER_R; body = K.AMBER_B; hi = K.AMBER_H }
        }
        if (cur) {
            val pulse = 0.5f + 0.5f * sin(t * 3.2f)
            p.glow(cx, cy, 84f + 12f * pulse, K.GOLD_L, 0.55f + 0.2f * pulse)
            p.ring(cx, cy, r + 9f + 3f * pulse, K.WHITE, 0.55f)
        }
        p.circle(cx, cy + 3f, r + 1f, rim)
        p.circle(cx, cy, r + 1f, if (trophy && !locked) K.GOLD_D else rim)
        if (trophy && !locked) p.circle(cx, cy, r - 2.5f, K.GOLD)
        p.circle(cx, cy, r - (if (trophy) 6f else 3.2f), body)
        p.ellipse(cx, cy - r * 0.42f, r * 0.68f, r * 0.34f, hi, if (locked) 0.55f else 0.5f)
        // the number (trophies show a cup and keep the number small)
        val label = (i + 1).toString()
        if (trophy) {
            val cupBody = if (locked) K.STONE_TXT else if (cur) K.GOLD_D else K.GOLD_L
            val cupRim = if (locked) K.STONE_RIM else K.GOLD_D
            cup(p, cx, cy - 4f, 1.15f, cupBody, cupRim, 1f)
            p.circle(cx + r * 0.72f, cy - r * 0.72f, 13f, if (locked) K.STONE_RIM else rim)
            p.text(label, cx + r * 0.72f, cy - r * 0.72f, 17f, K.WHITE, Al.C, Fonts.BOLD)
        } else if (locked) {
            p.text(label, cx, cy + 3f, 28f, K.STONE_HI, Al.C, Fonts.BOLD, 0.9f)
            p.text(label, cx, cy + 1f, 28f, K.STONE_TXT, Al.C, Fonts.BOLD)
        } else if (cur) {
            p.text(label, cx, cy + 1f, 34f, K.TXT_DARK, Al.C, Fonts.BOLD)
        } else {
            p.text(label, cx, cy + 2.5f, 28f, rim, Al.C, Fonts.BOLD, 0.9f)
            p.text(label, cx, cy, 28f, K.WHITE, Al.C, Fonts.BOLD)
        }
        // a small bar under the disc in the colour of the kind of level
        val tc = typeColor(st.type[i])
        val bw = if (cur) 40f else 32f
        p.rrect(cx - bw / 2f - 1.5f, cy + r + 3f, bw + 3f, 10f, 5f, K.WHITE, if (locked) 0.55f else 0.9f)
        p.rrect(cx - bw / 2f, cy + r + 4.5f, bw, 7f, 3.5f, tc, if (locked) 0.45f else 1f)
        // stars won
        if (done) {
            val sz = 16f
            for (k in 0 until 3) {
                val sx = cx + (k - 1) * 17f
                val sy = cy + r + 26f - (if (k == 1) 3f else 0f)
                p.star(sx, sy, sz, if (k < st.stars[i]) K.GOLD_L else K.STONE_RIM, if (k < st.stars[i]) 1f else 0.5f)
            }
        }
        if (cur) lantern(p, cx + r * 0.95f, cy - r * 1.25f - 6f * sin(t * 3.2f).let { abs(it) }, 1f)
    }

    companion object {
        /** Stars a chapter can give: 8 levels, 3 each. */
        const val PER_STARS = 24
        fun floorOf(v: Float) = floor(v).toInt()
        fun dist(ax: Float, ay: Float, bx: Float, by: Float) = hypot(ax - bx, ay - by)
    }
}
