package com.pugroups.charara

import com.badlogic.gdx.graphics.Color

/** The landmarks of the Yemen map: the Marib dam, the tower houses of Sana'a and Shibam, and Dar al-Hajar on its rock (the top). */
internal object LandmarksYemen {
    private val MUD = Color.valueOf("#c98f62")
    private val MUD_SH = Color.valueOf("#a56e46")
    private val MUD_L = Color.valueOf("#dba87c")
    private val WH = Color.valueOf("#f7f2e6")
    private val WH_SH = Color.valueOf("#ddd3bd")
    private val RED = Color.valueOf("#b5452f")
    private val FAN = arrayOf(Color.valueOf("#d6402f"), Color.valueOf("#2f8a4a"), Color.valueOf("#2a6fb0"), Color.valueOf("#f2c64a"))
    private val STONE = Color.valueOf("#dccaa0")
    private val STONE_SH = Color.valueOf("#bca878")
    private val ROCKC = Color.valueOf("#a9825a")
    private val ROCK_SH = Color.valueOf("#876541")

    /** A tower house: storeys with white bands, white-framed windows and coloured fan lights, a white top. */
    private fun tower(p: Painter, cx: Float, base: Float, w: Float, floors: Int, c: Color, sh: Color, fan: Boolean = true) {
        val fh = 26f
        val h = floors * fh
        p.rect(cx - w / 2f, base - h, w, h, c)
        p.rect(cx + w * 0.22f, base - h, w * 0.28f, h, sh)
        for (f in 0 until floors) {
            val y = base - (f + 1) * fh
            p.rect(cx - w / 2f - 1f, y, w + 2f, 3f, WH)
            val n = if (w > 46f) 2 else 1
            for (k in 0 until n) {
                val x = cx + (if (n == 1) 0f else (k - 0.5f) * w * 0.46f) - 1f
                if (f == 0 && k == 0 && n == 1) continue
                p.rect(x - 6f, y + 8f, 12f, 15f, WH)
                p.rect(x - 4f, y + 12f, 8f, 10f, K.DARK, 0.9f)
                if (fan) { p.circle(x, y + 12f, 4f, FAN[(f + k + floors) % 4]); p.rect(x - 4f, y + 12f, 8f, 1.5f, WH) }
            }
        }
        p.rect(cx - w / 2f - 2f, base - h - 6f, w + 4f, 7f, WH)
        for (i in 0 until (w / 12f).toInt()) p.rect(cx - w / 2f + 1f + i * 12f, base - h - 12f, 7f, 7f, WH)
    }

    fun shibam(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 5f, 200f, 13f)
        p.ellipse(bx, by - 6f, 190f, 16f, MUD_SH, 0.7f)
        val xs = floatArrayOf(-150f, -108f, -66f, -24f, 18f, 60f, 102f, 144f)
        val fl = intArrayOf(5, 7, 6, 8, 7, 5, 7, 6)
        for (i in 0..7) tower(p, bx + xs[i], by - 4f - (if (i % 2 == 0) 6f else 0f), 36f, fl[i], if (i % 2 == 0) MUD else MUD_L, MUD_SH, false)
        p.rect(bx - 190f, by - 20f, 380f, 20f, MUD_SH)
        p.rect(bx - 190f, by - 22f, 380f, 3f, WH)
        Props.draw(p, Props.PALM, bx - 215f, by + 12f, 0.95f, 2)
        Props.draw(p, Props.PALM, bx + 205f, by + 12f, 0.9f, 6)
        Props.draw(p, Props.PALM, bx + 175f, by + 14f, 0.7f, 3)
    }

    fun sanaa(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 5f, 190f, 13f)
        tower(p, bx - 120f, by, 58f, 6, RED, Color.valueOf("#8e3624"))
        tower(p, bx - 50f, by, 52f, 5, MUD, MUD_SH)
        tower(p, bx + 22f, by, 62f, 7, Color.valueOf("#b8502e"), Color.valueOf("#93402a"))
        // the minaret of the great mosque
        p.rect(bx + 80f, by - 150f, 22f, 150f, WH)
        p.rect(bx + 92f, by - 150f, 10f, 150f, WH_SH)
        for (k in 0..4) p.rect(bx + 80f, by - 30f - k * 26f, 22f, 4f, MUD)
        Arch.pointedOpen(p, bx + 90f, by - 54f, 7f, 18f, K.DARK, 0.8f)
        p.rect(bx + 76f, by - 156f, 30f, 7f, MUD)
        Arch.dome(p, bx + 91f, by - 156f, 12f, 12f, WH, WH_SH)
        Arch.finial(p, bx + 91f, by - 167f, 10f, true)
        tower(p, bx + 132f, by, 50f, 4, MUD_L, MUD_SH)
        Props.draw(p, Props.PALM, bx - 190f, by + 12f, 0.9f, 3)
        Arch.tree(p, bx + 186f, by + 6f, 0.8f)
    }

    fun marib(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 5f, 200f, 13f)
        // the dam wall with its sluice gates and the water running through
        p.quad(bx - 150f, by - 70f, bx + 40f, by - 70f, bx + 60f, by, bx - 170f, by, STONE, STONE, STONE, STONE)
        p.quad(bx + 0f, by - 70f, bx + 40f, by - 70f, bx + 60f, by, bx + 20f, by, STONE_SH, STONE_SH, STONE_SH, STONE_SH)
        p.rect(bx - 156f, by - 78f, 202f, 9f, STONE_SH)
        for (i in 0..3) Arch.roundOpen(p, bx - 120f + i * 38f, by, 22f, 40f, K.DARK, 0.85f)
        for (i in 0..3) p.rect(bx - 131f + i * 38f, by - 4f, 22f, 6f, K.WATER, 0.95f)
        p.ellipse(bx - 20f, by + 8f, 150f, 9f, K.WATER_L, 0.7f)
        p.rect(bx - 150f, by - 96f, 30f, 28f, STONE); p.rect(bx - 136f, by - 96f, 14f, 28f, STONE_SH)
        // the pillars of the temple of Arsh Bilqis
        for (i in 0..5) {
            val x = bx + 100f + i * 22f
            p.rect(x - 7f, by - 92f - (i % 2) * 6f, 14f, 92f + (i % 2) * 6f, STONE)
            p.rect(x + 1f, by - 92f - (i % 2) * 6f, 6f, 92f + (i % 2) * 6f, STONE_SH)
            p.rect(x - 9f, by - 96f - (i % 2) * 6f, 18f, 5f, STONE_SH)
        }
        p.rect(bx + 90f, by - 6f, 140f, 6f, STONE_SH)
        Props.draw(p, Props.PALM, bx + 250f, by + 12f, 0.85f, 1)
        Props.draw(p, Props.ROCK, bx - 205f, by + 10f, 1f, 2)
    }

    /** Dar al-Hajar, the rock palace of Wadi Dhahr: seven storeys of tower house rising from a pinnacle of rock. The top of the map. */
    fun darAlHajar(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 6f, 180f, 13f)
        p.rect(bx - 150f, by - 36f, 300f, 36f, Color.valueOf("#8fbf5a"), 0.9f)
        for (r in 0..2) p.rect(bx - 190f + r * 8f, by - 16f - r * 14f, 380f - r * 16f, 4f, Color.valueOf("#6ea543"), 0.8f)
        // the rock
        p.poly(floatArrayOf(bx - 92f, by, bx - 80f, by - 64f, bx - 60f, by - 96f, bx + 60f, by - 96f, bx + 84f, by - 60f, bx + 96f, by), ROCKC)
        p.poly(floatArrayOf(bx + 18f, by, bx + 24f, by - 96f, bx + 60f, by - 96f, bx + 84f, by - 60f, bx + 96f, by), ROCK_SH)
        p.line(bx - 60f, by - 70f, bx - 40f, by - 20f, 2f, ROCK_SH, 0.7f)
        p.line(bx + 40f, by - 80f, bx + 60f, by - 30f, 2f, ROCKC, 0.7f)
        // the palace in stages that each lean out a little
        val ws = floatArrayOf(100f, 92f, 84f, 76f, 68f, 60f, 52f)
        var y = by - 92f
        for (i in 0..6) {
            val w = ws[i]
            p.rect(bx - w / 2f, y - 30f, w, 30f, if (i % 2 == 0) MUD_L else MUD)
            p.rect(bx + w * 0.2f, y - 30f, w * 0.3f, 30f, MUD_SH)
            p.rect(bx - w / 2f - 2f, y - 4f, w + 4f, 4f, WH)
            val n = if (w > 70f) 4 else if (w > 56f) 3 else 2
            for (k in 0 until n) {
                val x = bx - w / 2f + (k + 0.5f) * w / n - 2f
                p.rect(x - 5f, y - 25f, 10f, 17f, WH)
                p.rect(x - 3.5f, y - 20f, 7f, 11f, K.DARK, 0.9f)
                p.circle(x, y - 21f, 3.6f, FAN[(i + k) % 4])
            }
            y -= 30f
        }
        p.rect(bx - 32f, y - 4f, 64f, 5f, WH)
        for (i in 0..5) p.rect(bx - 31f + i * 11f, y - 11f, 7f, 7f, WH)
        p.rect(bx - 14f, y - 34f, 28f, 30f, MUD_L); p.rect(bx + 4f, y - 34f, 10f, 30f, MUD_SH)
        p.rect(bx - 17f, y - 38f, 34f, 5f, WH)
        p.circle(bx, y - 20f, 6f, FAN[1]); p.circle(bx, y - 20f, 3f, FAN[3])
        Props.draw(p, Props.PALM, bx - 150f, by + 12f, 1.0f, 2)
        Props.draw(p, Props.PALM, bx + 150f, by + 12f, 0.9f, 5)
        Props.draw(p, Props.PALM, bx + 180f, by + 16f, 0.7f, 3)
    }
}
