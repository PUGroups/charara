package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The colours of the maps. */
internal object K {
    private fun c(s: String): Color = Pal.hex(s)
    val BLACK = c("#000000")
    val WHITE = c("#ffffff")
    // water
    val SEA_TOP = c("#1f8fb6")
    val SEA_BOT = c("#38b8d2")
    val SEA_LIGHT = c("#8fe6ea")
    val SHALLOW_OUT = c("#7fdfe2")
    val SHALLOW_IN = c("#aaf1ee")
    val FOAM = c("#ffffff")
    val WATER = c("#59c6e6")
    val WATER_L = c("#a3e8f5")
    val WATER_SHADOW = c("#0e5f80")
    val RIVER = c("#4fb6d8")
    val RIVER_D = c("#2f93b8")
    val RIVER_L = c("#9fe0f0")
    // ground
    val SAND = c("#f3dba0")
    val SAND_L = c("#fbeec8")
    val CLIFF_D = c("#b98348")
    val CLIFF_M = c("#d4a35f")
    val GRASS_D = c("#5fa646")
    val GRASS = c("#82c855")
    val GRASS_L = c("#a6e070")
    val PATH_EDGE = c("#d9b878")
    val PATH = c("#fdf0cb")
    // plants
    val LEAF = c("#3f9f4a")
    val LEAF_L = c("#63bd57")
    val LEAF_D = c("#2e8040")
    val OLIVE = c("#8c9d62")
    val OLIVE_L = c("#b2bf80")
    val OLIVE_D = c("#6a7a48")
    val CYPRESS = c("#2c6b3e")
    val CYPRESS_L = c("#3f8a52")
    val CEDAR = c("#2f6f48")
    val CEDAR_L = c("#4a9060")
    val TRUNK = c("#8d5b2d")
    val TRUNK_D = c("#6f4521")
    val ORANGE = c("#f08a24")
    // stone and walls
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
    val DARK = c("#3a2a22")
    val RED_ROOF = c("#b0472f")
    val RED_ROOF_L = c("#d0634a")
    val WOOD = c("#a9742f")
    val WOOD_D = c("#7b4f1f")
    val WOOD_L = c("#cf9a4d")
    val STONE = c("#d5dbdc")
    val STONE_D = c("#a9b2b5")
    val ALH = c("#c8734a")
    val ALH_SH = c("#a55a38")
    val ALH_L = c("#e3926a")
    val OCHRE = c("#dcb27a")
    val OCHRE_SH = c("#bb8f58")
    val OCHRE_L = c("#ecc99a")
    val SANDST = c("#e6c487")
    val SANDST_SH = c("#c9a366")
    val SANDST_L = c("#f3d9a6")
    val WASH = c("#fbf8f1")
    val WASH_SH = c("#dcd8cf")
    val BLUE_DOOR = c("#2d6fa8")
    val BLUE_L = c("#5aa7d6")
    val LIME = c("#e6dcc6")
    val LIME_SH = c("#c5b99b")
    val KRAK = c("#cdbf9e")
    val KRAK_SH = c("#a99b7c")
    val BASALT = c("#5d5a5c")
    val BASALT_L = c("#85817f")
    val MARBLE = c("#eeece6")
    val MARBLE_SH = c("#cbc8bf")
    val GOLDEN = c("#f3c63f")
    val GOLDEN_D = c("#c18f1a")
    val GOLDEN_L = c("#ffe58a")
    val LEAD = c("#a8b0b5")
    val LEAD_D = c("#868f95")
    val TILE_B = c("#2f7fb8")
    val TILE_L = c("#5aa7d6")
    val PYR = c("#ecc983")
    val PYR_SH = c("#c99c52")
    val PINK = c("#e8a98f")
    val PINK_SH = c("#c98770")
    val SKY_A = c("#8fd0f0")
    val SKY_B = c("#dff3fb")
    val MOUNT = c("#a7b6d4")
    val MOUNT_D = c("#8294b8")
    val SNOW = c("#ffffff")
    val SNOW_SH = c("#d8e4f2")
    val DUNE = c("#e8c678")
    val DUNE_SH = c("#d1a85a")
    val DUNE_L = c("#f6dca0")
    // the level discs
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
    val PICS = c("#7ddc8a")
    val WATER_T = c("#4aa3ff")
    val NUTS = c("#b0b8c4")
    val RECTS = c("#ff9f68")
    val ARROWS = c("#9ad66b")
    val BUS = c("#ffb04a")
    val RINGS = c("#5fd0e0")
    val PLANKS = c("#d9984e")
    val DRAW_T = c("#ff7b86")
    val ROPES_T = c("#e58be0")
    val BANDS_T = c("#6fd05a")
    val CUBES_T = c("#e9b562")
    val WOOL_T = c("#ff9fb4")
    val TILES_T = c("#e8ecf2")
    val BLOCKS = c("#ff8a3d")
    val PROVERB = c("#e6c35c")
    val TRIVIA = c("#2fd0a0")
    val CLOUD = c("#ffffff")
    val CLOUD_SH = c("#cfe3ec")
    val CLOUD_TXT = c("#5f8fa6")
    val BOOK_R = c("#c0392b")
    val BOOK_B = c("#2e86c1")
    val BOOK_Y = c("#f1c40f")
    val BOOK_G = c("#27ae60")
}

private val DEG = (PI / 180.0).toFloat()

/** A triangle in one colour. */
internal fun Painter.tri(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float, c: Color, a: Float = 1f) =
    quad(x1, y1, x2, y2, x3, y3, x3, y3, c, c, c, c, a)

/** A triangle with a colour at each corner. */
internal fun Painter.tri(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float, c1: Color, c2: Color, c3: Color, a: Float = 1f) =
    quad(x1, y1, x2, y2, x3, y3, x3, y3, c1, c2, c3, c3, a)

/** A line of short segments along a circle (angles in degrees, 0 = right, counter-clockwise on the screen). */
internal fun Painter.arcLine(cx: Float, cy: Float, r: Float, a0: Float, a1: Float, width: Float, c: Color, a: Float = 1f, segs: Int = 14) {
    var px = cx + cos(a0 * DEG) * r
    var py = cy - sin(a0 * DEG) * r
    for (i in 1..segs) {
        val ang = (a0 + (a1 - a0) * i / segs) * DEG
        val x = cx + cos(ang) * r
        val y = cy - sin(ang) * r
        line(px, py, x, y, width, c, a)
        px = x; py = y
    }
}

/** The soft dark ellipse under a building. */
internal fun Painter.groundShadow(cx: Float, cy: Float, rx: Float, ry: Float = rx * 0.16f, a: Float = 0.2f) = ellipse(cx + rx * 0.1f, cy, rx, ry, K.BLACK, a)

/** `c` mixed with `to` by `t` (a new colour, so use it only while baking). */
internal fun mix(c: Color, to: Color, t: Float): Color = Color(c.r + (to.r - c.r) * t, c.g + (to.g - c.g) * t, c.b + (to.b - c.b) * t, 1f)
