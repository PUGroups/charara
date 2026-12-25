package com.pugroups.charara

import com.badlogic.gdx.graphics.Color

/** The landmarks of Lebanon, Jordan, Kuwait, Bahrain, Qatar, the Emirates and Oman. */
internal object LandmarksGulf {
    private fun c(s: String) = Color.valueOf(s)
    private val ST = c("#e3c894"); private val ST_SH = c("#bf9f68"); private val ST_L = c("#f2dfb6")
    private val WH = c("#fbf9f4"); private val WH_SH = c("#d6d8d9")
    private val PK = c("#d98a68"); private val PK_SH = c("#ad6146"); private val PK_L = c("#efb08e"); private val PK_D = c("#7c3f2c")
    private val GL = c("#8fc4dc"); private val GL_SH = c("#5f95b4"); private val GL_L = c("#c9e8f3")
    private val MD = c("#dcb887"); private val MD_SH = c("#b48d5b")
    private val DK = c("#5d4c43")

    private fun shore(p: Painter, bx: Float, by: Float, w: Float) {
        p.ellipse(bx, by + 10f, w, 16f, K.SHALLOW_IN, 0.5f); p.ellipse(bx, by + 6f, w * 0.93f, 10f, K.FOAM, 0.5f); p.ellipse(bx, by + 3f, w * 0.85f, 9f, K.CLIFF_M)
    }

    /** A round fort tower. */
    private fun drum(p: Painter, x: Float, base: Float, w: Float, h: Float, a: Color = MD, b: Color = MD_SH) {
        p.poly(floatArrayOf(x - w * 0.54f, base, x - w / 2f, base - h, x + w / 2f, base - h, x + w * 0.54f, base), a)
        p.poly(floatArrayOf(x + w * 0.2f, base, x + w * 0.18f, base - h, x + w / 2f, base - h, x + w * 0.54f, base), b)
        p.rect(x - w * 0.55f, base - h - 5f, w * 1.1f, 7f, a); Arch.merlons(p, x - w * 0.53f, base - h - 5f, w * 1.06f, (w / 11f).toInt().coerceAtLeast(3), 8f, a, b)
        for (k in 0..1) p.rect(x - w * 0.24f + k * w * 0.26f, base - h * 0.7f, 5f, 12f, K.DARK, 0.8f)
    }

    /** A wooden ship with a slanting sail. */
    private fun dhow(p: Painter, x: Float, y: Float, s: Float) {
        p.poly(floatArrayOf(x - 92f * s, y - 42f * s, x - 66f * s, y - 16f * s, x + 62f * s, y - 16f * s, x + 104f * s, y - 52f * s, x + 62f * s, y + 14f * s, x - 54f * s, y + 14f * s), K.WOOD)
        p.poly(floatArrayOf(x - 58f * s, y, x + 74f * s, y, x + 62f * s, y + 14f * s, x - 54f * s, y + 14f * s), K.WOOD_D)
        p.line(x - 80f * s, y - 28f * s, x + 82f * s, y - 28f * s + 10f * s, 3f * s, K.WOOD_L)
        p.rect(x - 84f * s, y - 54f * s, 34f * s, 20f * s, K.WOOD_L); for (k in 0..2) p.rect(x - 79f * s + k * 10f * s, y - 49f * s, 5f * s, 9f * s, K.DARK)
        p.line(x + 6f * s, y - 16f * s, x + 14f * s, y - 150f * s, 5f * s, K.WOOD_D)
        p.poly(floatArrayOf(x - 44f * s, y - 40f * s, x + 58f * s, y - 178f * s, x + 74f * s, y - 32f * s), WH)
        p.poly(floatArrayOf(x + 30f * s, y - 36f * s, x + 58f * s, y - 178f * s, x + 74f * s, y - 32f * s), WH_SH)
        p.line(x - 50f * s, y - 32f * s, x + 62f * s, y - 184f * s, 4f * s, K.WOOD_D)
    }

    // ---------- Lebanon ----------
    fun raouche(p: Painter, bx: Float, by: Float) {
        p.ellipse(bx, by + 9f, 180f, 17f, K.SHALLOW_IN, 0.6f)
        p.poly(floatArrayOf(bx - 126f, by, bx - 122f, by - 100f, bx - 96f, by - 128f, bx + 20f, by - 134f, bx + 52f, by - 112f, bx + 58f, by), c("#d8b98a"))
        p.poly(floatArrayOf(bx + 16f, by, bx + 10f, by - 134f, bx + 20f, by - 134f, bx + 52f, by - 112f, bx + 58f, by), c("#a98757"))
        for (k in 1..5) p.line(bx - 122f, by - 20f * k, bx + 54f, by - 20f * k - 5f, 1.6f, c("#a98757"), 0.6f)
        Arch.roundOpen(p, bx - 34f, by + 3f, 58f, 62f, c("#3fa9cf")); Arch.roundOpen(p, bx - 30f, by + 3f, 44f, 50f, c("#8fdcee"))
        p.ellipse(bx - 40f, by - 131f, 74f, 10f, c("#7fae5a"))
        p.poly(floatArrayOf(bx + 92f, by, bx + 98f, by - 78f, bx + 114f, by - 104f, bx + 132f, by - 74f, bx + 140f, by), c("#d8b98a")); p.poly(floatArrayOf(bx + 116f, by, bx + 114f, by - 104f, bx + 132f, by - 74f, bx + 140f, by), c("#a98757"))
        p.ellipse(bx - 34f, by + 4f, 118f, 8f, K.FOAM, 0.75f); p.ellipse(bx + 116f, by + 4f, 40f, 6f, K.FOAM, 0.75f)
    }

    fun beiteddine(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 5f, 200f, 13f)
        Arch.box(p, bx - 180f, by - 62f, 360f, 62f, ST_L, ST_SH, 84f)
        for (i in 0..9) { val x = bx - 158f + i * 35f; Arch.roundOpen(p, x, by, 24f, 46f, K.DARK, 0.8f); Arch.voussoirs(p, x, by, 22f, 44f, c("#c4694a"), WH, 4f) }
        p.rect(bx - 184f, by - 68f, 368f, 7f, ST)
        Arch.box(p, bx - 150f, by - 112f, 300f, 46f, ST_L, ST_SH, 70f)
        for (i in 0..9) Arch.window(p, bx - 130f + i * 28f, by - 104f, 12f, 26f)
        p.quad(bx - 158f, by - 112f, bx + 158f, by - 112f, bx + 140f, by - 134f, bx - 140f, by - 134f, K.RED_ROOF, K.RED_ROOF, K.RED_ROOF_L, K.RED_ROOF_L)
        for (e in floatArrayOf(-70f, 0f, 70f)) { Arch.cap(p, bx + e, by - 132f, 19f, 17f, c("#b9c3c9"), K.WHITE); p.line(bx + e, by - 149f, bx + e, by - 158f, 2.4f, K.GOLD) }
        for (e in floatArrayOf(-206f, -186f, 188f, 208f)) Arch.cypress(p, bx + e, by + 10f, 1.05f)
    }

    /** The six great columns of Jupiter in Baalbek, and the temple beside them. */
    fun baalbek(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 6f, 225f, 14f)
        for (k in 0..2) p.rect(bx - 215f + k * 5f, by - 10f - k * 9f, 430f - k * 10f, 10f, if (k % 2 == 0) ST_SH else ST)
        val g = by - 28f
        for (k in 0..5) Arch.column(p, bx - 176f + k * 32f, g, 170f, 17f, ST_L, ST_SH)
        p.rect(bx - 192f, g - 198f, 194f, 19f, ST); p.rect(bx - 196f, g - 204f, 202f, 7f, ST_L); p.rect(bx - 192f, g - 184f, 194f, 5f, ST_SH)
        for (k in 0..12) p.rect(bx - 188f + k * 15f, g - 196f, 7f, 8f, ST_SH, 0.7f)
        p.rect(bx + 56f, g - 92f, 128f, 92f, ST); p.rect(bx + 150f, g - 92f, 34f, 92f, ST_SH)
        for (k in 0..5) Arch.column(p, bx + 48f + k * 28f, g, 92f, 12f, ST_L, ST_SH)
        p.rect(bx + 34f, g - 114f, 168f, 14f, ST_L); p.tri(bx + 32f, g - 114f, bx + 204f, g - 114f, bx + 118f, g - 152f, ST); p.tri(bx + 118f, g - 114f, bx + 204f, g - 114f, bx + 118f, g - 152f, ST_SH); p.rect(bx + 106f, g - 60f, 26f, 60f, K.DARK, 0.85f)
        p.rrect(bx - 238f, by - 16f, 34f, 14f, 6f, ST_SH); Props.draw(p, Props.CEDAR, bx + 236f, by + 10f, 0.95f, 1)
    }

    // ---------- Jordan ----------
    fun jerash(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 5f, 205f, 13f)
        p.ellipse(bx, by - 2f, 200f, 24f, ST); p.ellipse(bx, by - 3f, 160f, 16f, ST_L); p.ellipse(bx, by - 4f, 90f, 8f, ST_SH, 0.4f)
        for (k in 0..14) { val a = Math.PI.toFloat() * (1f + k / 14f); val x = bx + kotlin.math.cos(a) * 186f; val y = by - 6f + kotlin.math.sin(a) * 30f; Arch.column(p, x, y, 74f, 9f, ST_L, ST_SH) }
        for (k in 0..13) { val a = Math.PI.toFloat() * (1f + k / 14f); val b = Math.PI.toFloat() * (1f + (k + 1) / 14f); p.line(bx + kotlin.math.cos(a) * 186f, by - 84f + kotlin.math.sin(a) * 30f, bx + kotlin.math.cos(b) * 186f, by - 84f + kotlin.math.sin(b) * 30f, 8f, ST) }
        Arch.column(p, bx, by - 2f, 96f, 14f, ST_L, ST_SH); p.circle(bx, by - 112f, 7f, K.GOLD)
        Props.draw(p, Props.OLIVE, bx - 206f, by + 12f, 0.9f, 1); Props.draw(p, Props.OLIVE, bx + 206f, by + 12f, 0.85f, 2)
    }

    fun wadiRum(p: Painter, bx: Float, by: Float) {
        p.ellipse(bx, by + 5f, 220f, 15f, c("#e0905e"))
        fun rock(x: Float, w: Float, h: Float) {
            p.poly(floatArrayOf(x - w / 2f, by, x - w * 0.44f, by - h * 0.7f, x - w * 0.3f, by - h, x + w * 0.1f, by - h * 0.94f, x + w * 0.34f, by - h * 0.78f, x + w / 2f, by), c("#cf7a4c"))
            p.poly(floatArrayOf(x + w * 0.1f, by, x + w * 0.06f, by - h * 0.95f, x + w * 0.1f, by - h * 0.94f, x + w * 0.34f, by - h * 0.78f, x + w / 2f, by), c("#9c4f2e"))
            for (k in 0..4) p.line(x - w * 0.34f + k * w * 0.16f, by - h * 0.82f, x - w * 0.36f + k * w * 0.18f, by - h * 0.1f, 2f, c("#9c4f2e"), 0.5f)
        }
        rock(bx - 120f, 130f, 124f); rock(bx + 128f, 118f, 104f); rock(bx + 14f, 170f, 158f)
        p.ellipse(bx - 60f, by + 4f, 130f, 14f, c("#eba673")); p.ellipse(bx + 130f, by + 6f, 90f, 10f, c("#eba673"))
        p.poly(floatArrayOf(bx - 176f, by + 8f, bx - 146f, by - 24f, bx - 96f, by - 24f, bx - 70f, by + 8f), c("#3f3430")); for (k in 0..3) p.line(bx - 150f + k * 16f, by - 22f, bx - 164f + k * 26f, by + 7f, 2f, WH, 0.7f)
        p.quad(bx - 132f, by - 14f, bx - 112f, by - 14f, bx - 108f, by + 8f, bx - 138f, by + 8f, K.GOLD_L, K.GOLD_L, K.GOLD, K.GOLD, 0.9f)
    }

    /** The Treasury of Petra, cut in the rose-red rock. */
    fun petra(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 6f, 220f, 14f)
        p.poly(floatArrayOf(bx - 215f, by, bx - 200f, by - 150f, bx - 150f, by - 236f, bx - 60f, by - 276f, bx + 70f, by - 270f, bx + 156f, by - 226f, bx + 200f, by - 140f, bx + 215f, by), PK_SH)
        p.poly(floatArrayOf(bx - 215f, by, bx - 200f, by - 150f, bx - 150f, by - 236f, bx - 118f, by - 250f, bx - 128f, by), PK)
        for (k in 1..7) { p.line(bx - 212f + k * 3f + (if (k > 5) (k - 5) * 26f else 0f), by - 30f * k, bx - 110f, by - 30f * k - 6f, 2f, PK_D, 0.35f); p.line(bx + 110f, by - 30f * k - 4f, bx + 208f - k * 5f - (if (k > 4) (k - 4) * 12f else 0f), by - 30f * k, 2f, PK_D, 0.4f) }
        p.rect(bx - 108f, by - 236f, 216f, 236f, PK_D, 0.8f)
        // below: six columns, a gable, the door
        p.rect(bx - 98f, by - 112f, 196f, 112f, PK); p.rect(bx + 62f, by - 112f, 36f, 112f, PK_SH)
        p.rect(bx - 20f, by - 78f, 40f, 78f, K.DARK, 0.92f)
        for (x in floatArrayOf(-86f, -58f, -32f, 32f, 58f, 86f)) Arch.column(p, bx + x, by, 96f, 14f, PK_L, PK_SH)
        p.rect(bx - 104f, by - 124f, 208f, 14f, PK_L); p.rect(bx - 104f, by - 114f, 208f, 4f, PK_D, 0.6f)
        p.tri(bx - 62f, by - 124f, bx + 62f, by - 124f, bx, by - 150f, PK_L); p.tri(bx, by - 124f, bx + 62f, by - 124f, bx, by - 150f, PK)
        // above: the round temple with its urn between two half gables
        for (e in intArrayOf(-1, 1)) { p.rect(bx + e * 78f - 24f, by - 208f, 48f, 58f, if (e < 0) PK else PK_SH); for (q in intArrayOf(-1, 1)) Arch.column(p, bx + e * 78f + q * 16f, by - 150f, 50f, 9f, PK_L, PK_SH); p.rect(bx + e * 78f - 28f, by - 214f, 56f, 9f, PK_L); if (e < 0) p.tri(bx - 106f, by - 214f, bx - 50f, by - 214f, bx - 50f, by - 236f, PK_L) else p.tri(bx + 106f, by - 214f, bx + 50f, by - 214f, bx + 50f, by - 236f, PK) }
        p.rect(bx - 28f, by - 206f, 56f, 58f, PK); p.rect(bx + 10f, by - 206f, 18f, 58f, PK_SH); for (q in -1..1) Arch.column(p, bx + q * 21f, by - 150f, 50f, 9f, PK_L, PK_SH)
        p.rect(bx - 33f, by - 213f, 66f, 9f, PK_L); p.tri(bx - 33f, by - 213f, bx + 33f, by - 213f, bx, by - 244f, PK); p.ellipse(bx, by - 248f, 10f, 9f, PK_L); p.rect(bx - 4f, by - 262f, 8f, 8f, PK_L)
    }

    // ---------- Kuwait ----------
    fun boom(p: Painter, bx: Float, by: Float) { shore(p, bx, by, 175f); dhow(p, bx, by - 6f, 1.12f); for (k in 0..3) { p.rrect(bx - 158f + k * 20f, by - 10f, 18f, 14f, 6f, c("#c9a566")); p.rect(bx - 156f + k * 20f, by - 5f, 14f, 2f, K.WOOD_D) } }

    fun redFort(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 5f, 195f, 13f)
        val a = c("#c98a62"); val b = c("#9d6240")
        Arch.box(p, bx - 150f, by - 62f, 300f, 62f, a, b, 70f); Arch.merlons(p, bx - 150f, by - 62f, 300f, 17, 8f, a, b)
        for (e in floatArrayOf(-158f, 158f)) drum(p, bx + e, by, 52f, 92f, a, b)
        p.rect(bx - 34f, by - 84f, 68f, 84f, a); p.rect(bx + 14f, by - 84f, 20f, 84f, b); Arch.merlons(p, bx - 34f, by - 84f, 68f, 5, 8f, a, b); p.rect(bx - 17f, by - 46f, 34f, 46f, K.WOOD_D); for (q in 0..2) for (r in 0..2) p.circle(bx - 10f + q * 10f, by - 38f + r * 13f, 1.8f, K.GOLD)
        for (i in 0..7) if (i !in 3..4) p.tri(bx - 132f + i * 38f, by - 22f, bx - 124f + i * 38f, by - 22f, bx - 128f + i * 38f, by - 36f, K.DARK, 0.8f)
        Props.draw(p, Props.PALM, bx - 206f, by + 12f, 1f, 2); Props.draw(p, Props.PALM, bx + 208f, by + 12f, 1.05f, 5)
    }

    /** The Kuwait Towers. */
    fun kuwaitTowers(p: Painter, bx: Float, by: Float) {
        p.ellipse(bx, by + 4f, 215f, 15f, c("#d7ccb4")); p.ellipse(bx, by + 1f, 190f, 10f, c("#8fbf6a"))
        fun ball(x: Float, y: Float, r: Float) {
            p.circle(x, y, r, c("#2d8fb5")); p.circle(x - r * 0.18f, y - r * 0.2f, r * 0.72f, c("#49b3d0")); 
            var j = -3; while (j <= 3) { val yy = y + j * r * 0.26f; val w = kotlin.math.sqrt(kotlin.math.max(0f, r * r - (yy - y) * (yy - y))); var i = -4; while (i <= 4) { val xx = x + i * r * 0.22f + (if (j % 2 == 0) 0f else r * 0.11f); if (kotlin.math.abs(xx - x) < w - r * 0.1f) p.circle(xx, yy, r * 0.068f, if ((i + j) % 2 == 0) c("#bfeaf2") else c("#1d6f97")); i++ }; j++ }
        }
        fun spire(x: Float, w: Float, h: Float) { p.poly(floatArrayOf(x - w / 2f, by, x - w * 0.34f, by - h * 0.6f, x - 1.4f, by - h, x + 1.4f, by - h, x + w * 0.34f, by - h * 0.6f, x + w / 2f, by), WH); p.poly(floatArrayOf(x + w * 0.12f, by, x + w * 0.1f, by - h * 0.6f, x, by - h, x + 1.4f, by - h, x + w * 0.34f, by - h * 0.6f, x + w / 2f, by), WH_SH) }
        spire(bx - 20f, 40f, 330f); ball(bx - 20f, by - 128f, 43f); ball(bx - 20f, by - 206f, 24f)
        spire(bx + 92f, 34f, 262f); ball(bx + 92f, by - 112f, 37f)
        spire(bx - 118f, 26f, 226f)
        for (e in floatArrayOf(-190f, -160f, 158f, 192f)) Props.draw(p, Props.PALM, bx + e, by + 10f, 0.85f, e.toInt() and 3)
    }

    // ---------- Bahrain ----------
    fun pearlBoat(p: Painter, bx: Float, by: Float) {
        shore(p, bx, by, 180f); dhow(p, bx - 30f, by - 6f, 0.95f)
        val x = bx + 118f; p.poly(Arch.arcPoly(x, by - 6f, 46f, 22f, 180f, 360f, 14), c("#c79ab0")); p.poly(Arch.arcPoly(x, by - 10f, 46f, 52f, 0f, 180f, 16), c("#efc9d6"))
        for (k in -3..3) p.line(x, by - 8f, x + k * 13f, by - 52f + kotlin.math.abs(k) * 6f, 2f, c("#c795aa")); p.ellipse(x, by - 6f, 40f, 9f, c("#8a5a70")); p.circle(x, by - 14f, 14f, WH); p.circle(x - 4f, by - 18f, 5f, K.WHITE)
    }

    fun fateh(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 5f, 205f, 13f)
        val a = c("#eee3cc"); val b = c("#c9b893")
        Arch.box(p, bx - 170f, by - 70f, 340f, 70f, a, b, 80f); p.rect(bx - 174f, by - 77f, 348f, 8f, ST_L)
        for (i in 0..8) if (i != 4) Arch.roundOpen(p, bx - 152f + i * 38f, by, 22f, 48f, c("#6b5a48"), 0.85f)
        p.rect(bx - 60f, by - 104f, 120f, 30f, a); p.rect(bx + 24f, by - 104f, 36f, 30f, b); for (k in 0..7) Arch.window(p, bx - 50f + k * 14.4f, by - 99f, 7f, 18f)
        Arch.cap(p, bx, by - 104f, 58f, 62f, ST_L, WH); Arch.finial(p, bx, by - 166f, 15f)
        p.rect(bx - 28f, by - 88f, 56f, 88f, a); p.rect(bx + 10f, by - 88f, 18f, 88f, b); Arch.roundOpen(p, bx, by, 34f, 70f, K.WOOD_D)
        for (e in floatArrayOf(-136f, 136f)) { p.rect(bx + e - 13f, by - 196f, 26f, 124f, a); p.rect(bx + e + 3f, by - 196f, 10f, 124f, b); p.rect(bx + e - 18f, by - 164f, 36f, 6f, ST_L); p.rect(bx + e - 18f, by - 200f, 36f, 6f, ST_L); Arch.window(p, bx + e, by - 190f, 8f, 20f); Arch.cap(p, bx + e, by - 200f, 13f, 14f, ST_L, WH); Arch.finial(p, bx + e, by - 214f, 10f) }
        Props.draw(p, Props.PALM, bx - 206f, by + 12f, 1f, 1); Props.draw(p, Props.PALM, bx + 206f, by + 12f, 0.95f, 4)
    }

    /** Qal'at al-Bahrain on its mound of older towns. */
    fun qalatBahrain(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 6f, 230f, 14f)
        p.poly(floatArrayOf(bx - 225f, by, bx - 180f, by - 34f, bx + 180f, by - 34f, bx + 225f, by), c("#c7a46c")); for (k in 0..2) p.line(bx - 214f + k * 14f, by - 8f - k * 10f, bx + 214f - k * 14f, by - 8f - k * 10f, 2f, c("#9f7e49"), 0.7f)
        val g = by - 34f
        Arch.box(p, bx - 160f, g - 60f, 320f, 60f, MD, MD_SH, 78f); Arch.merlons(p, bx - 160f, g - 60f, 320f, 18, 8f, MD, MD_SH)
        Arch.box(p, bx - 76f, g - 104f, 152f, 50f, c("#e8c99b"), MD_SH, 42f); Arch.merlons(p, bx - 76f, g - 104f, 152f, 9, 8f, MD, MD_SH)
        for (k in 0..4) Arch.roundOpen(p, bx - 54f + k * 27f, g - 60f, 13f, 28f, K.DARK, 0.8f)
        for (e in floatArrayOf(-166f, 166f)) drum(p, bx + e, g, 60f, 96f); drum(p, bx + 44f, g - 44f, 46f, 92f)
        Arch.roundOpen(p, bx - 20f, g, 34f, 48f, K.DARK, 0.92f)
        p.line(bx + 44f, g - 144f, bx + 44f, g - 186f, 3f, K.WOOD_D); p.quad(bx + 46f, g - 186f, bx + 84f, g - 182f, bx + 84f, g - 164f, bx + 46f, g - 166f, c("#cf3040"), c("#cf3040"), c("#cf3040"), c("#cf3040"))
        for (k in 0..4) Props.draw(p, Props.PALM, bx - 216f + k * 108f, by + 12f, 0.9f + 0.05f * (k % 3), k)
    }

    // ---------- Qatar ----------
    fun corniche(p: Painter, bx: Float, by: Float) {
        shore(p, bx, by, 190f)
        val t = listOf(floatArrayOf(-140f, 34f, 110f), floatArrayOf(-98f, 28f, 158f), floatArrayOf(-60f, 36f, 128f), floatArrayOf(-14f, 30f, 194f), floatArrayOf(30f, 40f, 146f), floatArrayOf(80f, 30f, 176f), floatArrayOf(122f, 36f, 116f))
        for ((i, b) in t.withIndex()) {
            val x = bx + b[0]; val w = b[1]; val h = b[2]
            if (i == 3) { p.poly(floatArrayOf(x - w / 2f, by - 8f, x - w / 2f, by - h * 0.85f, x, by - h, x + w / 2f, by - h * 0.85f, x + w / 2f, by - 8f), c("#c9a063")) } else p.rrect(x - w / 2f, by - h, w, h - 6f, if (i % 2 == 1) w * 0.45f else 3f, if (i % 3 == 0) GL else c("#a9c9d8"))
            p.rect(x + w * 0.16f, by - h + w * 0.4f, w * 0.34f, h - 10f - w * 0.4f, GL_SH, 0.6f)
            var y = by - h + w * 0.55f; while (y < by - 16f) { p.line(x - w * 0.46f, y, x + w * 0.46f, y, 1.5f, GL_L, 0.6f); y += 11f }
        }
        p.rect(bx - 166f, by - 10f, 330f, 9f, c("#d7ccb4")); for (k in 0..6) Props.draw(p, Props.PALM, bx - 158f + k * 53f, by, 0.5f, k)
    }

    fun zubarah(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 5f, 195f, 13f); p.ellipse(bx, by + 4f, 200f, 11f, K.DUNE_L, 0.8f)
        Arch.box(p, bx - 132f, by - 76f, 264f, 76f, c("#ecd2a4"), MD_SH, 66f); Arch.merlons(p, bx - 132f, by - 76f, 264f, 15, 8f, c("#ecd2a4"), MD_SH)
        for (e in floatArrayOf(-140f, 140f)) drum(p, bx + e, by, 56f, 104f, c("#ecd2a4"), MD_SH)
        p.rect(bx - 28f, by - 100f, 56f, 100f, c("#f3dfb8")); p.rect(bx + 10f, by - 100f, 18f, 100f, MD_SH); Arch.merlons(p, bx - 28f, by - 100f, 56f, 4, 8f, c("#ecd2a4"), MD_SH); p.rect(bx - 16f, by - 48f, 32f, 48f, K.WOOD_D); p.line(bx, by - 48f, bx, by, 2f, K.DARK)
        for (e in intArrayOf(-1, 1)) for (k in 0..1) p.rect(bx + e * (62f + k * 30f) - 4f, by - 52f, 8f, 14f, K.DARK, 0.75f)
        p.line(bx, by - 108f, bx, by - 150f, 3f, K.WOOD_D); p.quad(bx + 2f, by - 150f, bx + 42f, by - 147f, bx + 42f, by - 127f, bx + 2f, by - 130f, c("#8a1f3c"), c("#8a1f3c"), c("#8a1f3c"), c("#8a1f3c"))
        Props.draw(p, Props.AGAVE, bx - 204f, by + 8f, 0.9f, 2)
    }

    /** The Museum of Islamic Art in Doha: blocks turned one upon the other, rising from the water. */
    fun museum(p: Painter, bx: Float, by: Float) {
        p.ellipse(bx, by + 8f, 225f, 17f, K.SHALLOW_IN, 0.7f); p.ellipse(bx, by + 4f, 205f, 10f, K.WHITE, 0.7f)
        val a = c("#f0e3c8"); val b = c("#cdb98f"); val d = c("#a99468")
        fun block(x: Float, y: Float, w: Float, h: Float) { p.rect(bx + x - w / 2f, by - y - h, w * 0.6f, h, a); p.rect(bx + x + w * 0.1f, by - y - h, w * 0.4f, h, b) }
        block(0f, 0f, 340f, 44f); block(-6f, 44f, 250f, 50f); block(4f, 94f, 170f, 44f)
        p.poly(floatArrayOf(bx - 66f, by - 138f, bx - 40f, by - 176f, bx + 50f, by - 176f, bx + 74f, by - 138f), a); p.poly(floatArrayOf(bx + 16f, by - 138f, bx + 12f, by - 176f, bx + 50f, by - 176f, bx + 74f, by - 138f), b)
        block(4f, 176f, 74f, 40f); p.rect(bx - 24f, by - 204f, 22f, 13f, K.DARK); p.rect(bx + 10f, by - 204f, 20f, 13f, K.DARK); p.rect(bx - 36f, by - 220f, 80f, 5f, d)
        for (k in 0..4) Arch.roundOpen(p, bx - 40f + k * 20f, by - 44f, 15f, 82f, GL_SH, 0.9f); for (k in 0..6) { Arch.roundOpen(p, bx - 150f + k * 22f, by, 14f, 28f, d, 0.8f); Arch.roundOpen(p, bx + 20f + k * 22f, by, 14f, 28f, d, 0.95f) }
        p.rect(bx - 176f, by - 47f, 352f, 5f, d, 0.7f); p.rect(bx - 132f, by - 97f, 252f, 5f, d, 0.7f)
        for (k in 0..3) { Props.draw(p, Props.PALM, bx - 226f + k * 26f, by + 10f, 0.8f, k); Props.draw(p, Props.PALM, bx + 150f + k * 26f, by + 10f, 0.8f, k + 2) }
    }

    // ---------- the Emirates ----------
    fun fahidi(p: Painter, bx: Float, by: Float) {
        shore(p, bx, by, 190f)
        for (i in 0..3) { val x = bx - 160f + i * 82f; val h = 58f + (i * 17) % 22
            Arch.box(p, x, by - h, 66f, h, c("#e6caa0"), MD_SH, 20f); p.rect(x - 2f, by - h - 4f, 70f, 6f, c("#f3dfb8")); Arch.roundOpen(p, x + 18f, by, 16f, 30f, K.WOOD_D); p.rect(x + 34f, by - h + 14f, 12f, 16f, c("#4a8fa8"))
            // a wind tower
            val w = 34f; val tx = x + 16f; val th = h + 66f
            p.rect(tx, by - th, w, th - h, c("#e6caa0")); p.rect(tx + 24f, by - th, 10f, th - h, MD_SH); for (k in 0..3) p.rect(tx + 4f + k * 7.4f, by - th + 8f, 4f, 40f, K.DARK, 0.8f); p.line(tx - 6f, by - th + 26f, tx + w + 6f, by - th + 26f, 3f, K.WOOD_D); p.rect(tx - 3f, by - th - 5f, w + 6f, 6f, c("#f3dfb8")) }
        dhow(p, bx + 150f, by + 8f, 0.42f)
    }

    fun zayedMosque(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 5f, 220f, 14f); p.ellipse(bx, by + 5f, 200f, 9f, c("#9fdcec"), 0.8f)
        Arch.box(p, bx - 190f, by - 56f, 380f, 56f, WH, WH_SH, 86f); p.rect(bx - 194f, by - 62f, 388f, 7f, K.WHITE)
        for (i in 0..12) Arch.roundOpen(p, bx - 174f + i * 29f, by, 17f, 40f, c("#a9c4d6"), 0.9f)
        for (e in floatArrayOf(-150f, -112f, 112f, 150f)) { Arch.bulb(p, bx + e, by - 60f, 32f, 38f, WH, K.WHITE); Arch.finial(p, bx + e, by - 98f, 8f, true) }
        p.rect(bx - 88f, by - 84f, 176f, 26f, WH); p.rect(bx + 40f, by - 84f, 48f, 26f, WH_SH)
        for (e in floatArrayOf(-62f, 62f)) { Arch.bulb(p, bx + e, by - 82f, 52f, 62f, WH, K.WHITE); Arch.finial(p, bx + e, by - 144f, 11f) }
        p.rect(bx - 34f, by - 104f, 68f, 24f, WH_SH); Arch.bulb(p, bx, by - 100f, 76f, 92f, WH, K.WHITE); Arch.finial(p, bx, by - 192f, 15f)
        for (e in floatArrayOf(-196f, 196f)) { p.rect(bx + e - 9f, by - 120f, 18f, 120f, WH); p.rect(bx + e + 2f, by - 120f, 7f, 120f, WH_SH); p.rect(bx + e - 13f, by - 124f, 26f, 5f, K.GOLD_L); p.rect(bx + e - 7f, by - 172f, 14f, 50f, WH); p.rect(bx + e + 1f, by - 172f, 6f, 50f, WH_SH); p.rect(bx + e - 10f, by - 176f, 20f, 5f, K.GOLD_L); p.rect(bx + e - 5f, by - 200f, 10f, 26f, WH); Arch.bulb(p, bx + e, by - 198f, 13f, 16f, K.GOLD, K.GOLD_L); Arch.finial(p, bx + e, by - 214f, 9f) }
    }

    /** Burj Khalifa among the towers of Dubai. */
    fun burjKhalifa(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 6f, 205f, 14f); p.ellipse(bx, by + 5f, 196f, 12f, c("#7fd0e4"))
        for ((k, t) in listOf(floatArrayOf(-160f, 40f, 104f), floatArrayOf(-112f, 34f, 142f), floatArrayOf(116f, 40f, 128f), floatArrayOf(162f, 34f, 92f)).withIndex()) { val x = bx + t[0]; p.rect(x - t[1] / 2f, by - t[2], t[1], t[2], if (k % 2 == 0) GL else c("#b9cfd9")); p.rect(x + t[1] * 0.14f, by - t[2], t[1] * 0.36f, t[2], GL_SH, 0.7f); if (k == 1) p.tri(x - 17f, by - 142f, x + 17f, by - 142f, x + 17f, by - 172f, c("#b9cfd9")); var y = by - t[2] + 10f; while (y < by - 6f) { p.line(x - t[1] * 0.44f, y, x + t[1] * 0.44f, y, 1.5f, GL_L, 0.6f); y += 12f } }
        // set back step by step, the three wings in turn
        val w = floatArrayOf(108f, 92f, 78f, 66f, 54f, 44f, 34f, 25f, 17f, 10f); val h = floatArrayOf(54f, 92f, 132f, 170f, 206f, 242f, 276f, 308f, 338f, 362f)
        for (k in w.indices) { val o = if (k % 3 == 0) -3f else if (k % 3 == 1) 3f else 0f; p.rrect(bx + o - w[k] / 2f, by - h[k], w[k], h[k], 5f, if (k % 2 == 0) c("#b7cedb") else c("#c9dce6")); p.rect(bx + o + w[k] * 0.16f, by - h[k] + 3f, w[k] * 0.34f - 1f, h[k] - 3f, c("#7f9fb2"), 0.75f) }
        for (k in 0..28) p.line(bx - 50f + k * 1.5f, by - 8f - k * 12f, bx + 50f - k * 1.5f, by - 8f - k * 12f, 1.3f, K.WHITE, 0.4f)
        p.line(bx, by - 360f, bx, by - 408f, 3.4f, c("#9fb4c1")); p.circle(bx, by - 408f, 2.6f, K.WHITE)
        for (k in -3..3) { p.line(bx + k * 26f, by + 6f, bx + k * 30f, by - 26f - (3 - kotlin.math.abs(k)) * 7f, 3f, K.WHITE, 0.75f) }
        for (e in floatArrayOf(-196f, -140f, 142f, 196f)) Props.draw(p, Props.PALM, bx + e, by + 12f, 0.8f, e.toInt() and 3)
    }

    // ---------- Oman ----------
    fun sur(p: Painter, bx: Float, by: Float) {
        shore(p, bx, by, 190f)
        for (i in 0..3) Arch.house(p, bx + 12f + i * 40f, by, 38f, 40f + (i * 13) % 20, WH, WH_SH, c("#7a4a24"))
        p.poly(floatArrayOf(bx - 162f, by, bx - 150f, by - 30f, bx - 84f, by - 30f, bx - 70f, by), c("#bf9f68")); drum(p, bx - 117f, by - 26f, 40f, 82f, WH, WH_SH); p.rect(bx - 126f, by - 130f, 18f, 18f, K.WIN_GLOW); Arch.cap(p, bx - 117f, by - 130f, 13f, 12f, c("#3f7fc0"), K.WHITE); p.glow(bx - 117f, by - 122f, 36f, K.GOLD_L, 0.5f)
        dhow(p, bx + 30f, by + 6f, 0.62f)
    }

    fun nizwa(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 5f, 200f, 13f)
        Arch.box(p, bx - 176f, by - 54f, 352f, 54f, MD, MD_SH, 84f); Arch.merlons(p, bx - 176f, by - 54f, 352f, 20, 8f, MD, MD_SH)
        drum(p, bx - 36f, by, 136f, 124f, c("#e2bd8c"), MD_SH); p.line(bx - 36f, by - 132f, bx - 36f, by - 172f, 3f, K.WOOD_D); p.quad(bx - 34f, by - 172f, bx + 4f, by - 169f, bx + 4f, by - 151f, bx - 34f, by - 153f, c("#d8413a"), c("#d8413a"), GRN, GRN)
        // the mosque beside the fort: a brown dome
        Arch.box(p, bx + 66f, by - 70f, 84f, 70f, c("#efe0c0"), ST_SH, 24f); for (k in 0..2) Arch.roundOpen(p, bx + 82f + k * 24f, by, 14f, 34f, K.DARK, 0.8f); Arch.cap(p, bx + 106f, by - 70f, 30f, 32f, c("#a9713c"), c("#e0b070")); Arch.finial(p, bx + 106f, by - 102f, 10f); p.rect(bx + 152f, by - 128f, 18f, 128f, c("#efe0c0")); p.rect(bx + 162f, by - 128f, 8f, 128f, ST_SH); Arch.cap(p, bx + 161f, by - 128f, 11f, 13f, c("#a9713c"), c("#e0b070")); Arch.finial(p, bx + 161f, by - 141f, 8f)
        Arch.roundOpen(p, bx - 140f, by, 24f, 38f, K.WOOD_D)
        for (e in floatArrayOf(-200f, -176f, 192f, 212f)) Props.draw(p, Props.PALM, bx + e, by + 12f, 1f, e.toInt() and 3)
    }
    private val GRN = Color.valueOf("#2f8f4e")

    /** The Sultan Qaboos Grand Mosque in Muscat: five minarets and the golden lattice over the dome. */
    fun qaboos(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 6f, 225f, 14f)
        val a = c("#f1e4cb"); val b = c("#cdb991")
        Arch.box(p, bx - 200f, by - 58f, 400f, 58f, a, b, 90f); p.rect(bx - 204f, by - 64f, 408f, 7f, ST_L); Arch.merlons(p, bx - 202f, by - 64f, 404f, 27, 6f, a, b)
        for (i in 0..13) Arch.roundOpen(p, bx - 182f + i * 28f, by, 17f, 40f, c("#8f7a58"), 0.8f)
        Arch.box(p, bx - 78f, by - 114f, 156f, 60f, a, b, 42f); p.rect(bx - 82f, by - 119f, 164f, 6f, ST_L); for (k in 0..6) Arch.window(p, bx - 60f + k * 20f, by - 106f, 9f, 28f)
        p.rect(bx - 36f, by - 134f, 72f, 18f, a); p.rect(bx + 12f, by - 134f, 24f, 18f, b)
        Arch.bulb(p, bx, by - 128f, 80f, 88f, c("#e9d3a0"), WH); for (k in -3..3) p.line(bx, by - 214f, bx + k * 12f, by - 132f, 1.8f, K.GOLD, 0.9f); for (k in 1..4) p.line(bx - 38f + k * 3f, by - 128f - k * 16f, bx + 38f - k * 3f, by - 128f - k * 16f, 1.6f, K.GOLD, 0.9f); Arch.finial(p, bx, by - 214f, 13f)
        fun min(x: Float, base: Float, h: Float, w: Float) { p.rect(x - w / 2f, base - h, w, h, a); p.rect(x + w * 0.12f, base - h, w * 0.38f, h, b); for (k in 1..2) { p.rect(x - w * 0.8f, base - h * (0.45f + 0.27f * k), w * 1.6f, 5f, ST_L) }; p.rect(x - w * 0.36f, base - h - 24f, w * 0.72f, 25f, a); p.rect(x + w * 0.06f, base - h - 24f, w * 0.3f, 25f, b); Arch.bulb(p, x, base - h - 22f, w * 0.8f, w, K.GOLD, K.GOLD_L); Arch.finial(p, x, base - h - 22f - w, 9f) }
        for (e in floatArrayOf(-190f, 190f)) min(bx + e, by, 146f, 18f); for (e in floatArrayOf(-112f, 112f)) min(bx + e, by - 50f, 104f, 15f); min(bx + 150f, by - 40f, 210f, 20f)
        for (e in floatArrayOf(-224f, 226f)) Props.draw(p, Props.PALM, bx + e, by + 12f, 1f, 2)
    }
}
