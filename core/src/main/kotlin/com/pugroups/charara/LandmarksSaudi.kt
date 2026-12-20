package com.pugroups.charara

import com.badlogic.gdx.graphics.Color

/** The side landmarks of the Saudi map: historic Jeddah, the tombs of Hegra and Diriyah. (The Kaaba, the top, is in LandmarksHoly.) */
internal object LandmarksSaudi {
    private val CR = Color.valueOf("#eadcbc")
    private val CR_SH = Color.valueOf("#cbb98f")
    private val WD = Color.valueOf("#7a5230")
    private val WD_D = Color.valueOf("#573719")
    private val GR = Color.valueOf("#2f6a4a")
    private val SS = Color.valueOf("#d99a6c")
    private val SS_SH = Color.valueOf("#b87a4e")
    private val SS_L = Color.valueOf("#ecb88e")
    private val MB = Color.valueOf("#d2a577")
    private val MB_SH = Color.valueOf("#a87a52")
    private val WH = Color.valueOf("#f4efe0")

    /** A coral-stone house with wooden bays (roshan). */
    private fun roshan(p: Painter, cx: Float, base: Float, w: Float, floors: Int) {
        val fh = 30f; val h = floors * fh
        p.rect(cx - w / 2f, base - h, w, h, CR)
        p.rect(cx + w * 0.25f, base - h, w * 0.25f, h, CR_SH)
        for (f in 0 until floors) {
            val y = base - (f + 1) * fh
            if (f == 0) { Arch.roundOpen(p, cx, base, w * 0.3f, 26f, WD_D); continue }
            p.rrect(cx - w * 0.34f, y + 4f, w * 0.68f, 24f, 3f, if (f % 2 == 0) WD else GR)
            for (k in 1..4) p.line(cx - w * 0.34f + k * w * 0.136f, y + 5f, cx - w * 0.34f + k * w * 0.136f, y + 27f, 1.2f, WD_D, 0.8f)
            p.line(cx - w * 0.34f, y + 16f, cx + w * 0.34f, y + 16f, 1.2f, WD_D, 0.8f)
            p.rect(cx - w * 0.38f, y + 1f, w * 0.76f, 4f, WD_D)
        }
        p.rect(cx - w / 2f - 2f, base - h - 4f, w + 4f, 6f, WD)
    }

    fun jeddah(p: Painter, bx: Float, by: Float) {
        p.ellipse(bx, by + 10f, 190f, 16f, K.SHALLOW_IN, 0.5f)
        p.ellipse(bx, by + 6f, 176f, 10f, K.FOAM, 0.5f)
        p.groundShadow(bx, by + 5f, 180f, 12f)
        roshan(p, bx - 130f, by, 62f, 4)
        roshan(p, bx - 64f, by, 54f, 5)
        roshan(p, bx + 4f, by, 66f, 6)
        // the minaret of the old mosque
        p.rect(bx + 56f, by - 150f, 20f, 150f, CR); p.rect(bx + 66f, by - 150f, 10f, 150f, CR_SH)
        p.rect(bx + 53f, by - 154f, 26f, 6f, WD)
        Arch.cone(p, bx + 66f, by - 154f, 24f, 24f, GR, Color.valueOf("#4a9a6a"))
        Arch.finial(p, bx + 66f, by - 178f, 8f, true)
        roshan(p, bx + 112f, by, 58f, 4)
        roshan(p, bx + 170f, by, 48f, 3)
        Props.draw(p, Props.PALM, bx - 205f, by + 14f, 0.9f, 2)
    }

    fun hegra(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 5f, 200f, 13f)
        p.ellipse(bx - 120f, by + 4f, 90f, 9f, K.DUNE, 0.85f)
        p.ellipse(bx + 150f, by + 5f, 80f, 8f, K.DUNE_L, 0.85f)
        fun rock(x: Float, w: Float, h: Float) {
            p.poly(floatArrayOf(x - w / 2f, by, x - w * 0.46f, by - h * 0.6f, x - w * 0.3f, by - h * 0.94f, x + w * 0.3f, by - h * 0.94f, x + w * 0.46f, by - h * 0.6f, x + w / 2f, by), SS)
            p.poly(floatArrayOf(x + w * 0.12f, by, x + w * 0.14f, by - h * 0.94f, x + w * 0.3f, by - h * 0.94f, x + w * 0.46f, by - h * 0.6f, x + w / 2f, by), SS_SH)
            for (k in 1..4) p.line(x - w * 0.45f, by - h * 0.2f * k, x + w * 0.45f, by - h * 0.2f * k - 3f, 1.4f, SS_SH, 0.55f)
        }
        fun tomb(x: Float, by0: Float, w: Float, h: Float) {
            p.rect(x - w / 2f, by0 - h, w, h, SS_L)
            p.rect(x + w * 0.2f, by0 - h, w * 0.3f, h, SS)
            for (k in 0..2) { p.rect(x - w / 2f - 4f + k * w * 0.5f, by0 - h - 12f - k * 0f, 8f, 12f, SS_L); }
            for (k in 0..2) { p.rect(x - w * 0.34f + k * w * 0.34f, by0 - h - 22f, 6f, 10f, SS_L) }
            p.rect(x - w / 2f - 3f, by0 - h * 0.68f, w + 6f, 5f, SS)
            p.rect(x - w * 0.46f, by0 - h * 0.62f, 5f, h * 0.62f, SS_SH, 0.5f); p.rect(x + w * 0.42f, by0 - h * 0.62f, 5f, h * 0.62f, SS_SH, 0.5f)
            p.rect(x - w * 0.18f, by0 - h * 0.46f, w * 0.36f, h * 0.46f, K.DARK, 0.88f)
            p.tri(x - w * 0.26f, by0 - h * 0.46f, x + w * 0.26f, by0 - h * 0.46f, x, by0 - h * 0.6f, SS_SH)
        }
        rock(bx - 110f, 170f, 150f)
        tomb(bx - 110f, by - 2f, 62f, 74f)
        rock(bx + 100f, 190f, 128f)
        tomb(bx + 80f, by - 2f, 56f, 62f)
        tomb(bx + 144f, by - 2f, 46f, 50f)
        Props.draw(p, Props.ROUND, bx - 215f, by + 10f, 0.8f, 2)
        Props.draw(p, Props.BUSH, bx + 214f, by + 12f, 0.9f, 3)
    }

    fun diriyah(p: Painter, bx: Float, by: Float) {
        p.groundShadow(bx, by + 5f, 200f, 13f)
        fun battle(x: Float, y: Float, w: Float) {
            val n = (w / 16f).toInt()
            for (i in 0 until n) { val tx = x + 3f + i * 16f; p.rect(tx, y - 8f, 10f, 8f, WH); p.rect(tx + 2.5f, y - 14f, 5f, 7f, WH) }
        }
        p.rect(bx - 190f, by - 54f, 380f, 54f, MB); p.rect(bx + 110f, by - 54f, 80f, 54f, MB_SH)
        battle(bx - 190f, by - 54f, 380f)
        for (sx in floatArrayOf(-190f, 190f)) {
            p.quad(bx + sx - 22f, by - 108f, bx + sx + 22f, by - 108f, bx + sx + 30f, by, bx + sx - 30f, by, MB, MB, MB, MB)
            p.quad(bx + sx + 4f, by - 108f, bx + sx + 22f, by - 108f, bx + sx + 30f, by, bx + sx + 6f, by, MB_SH, MB_SH, MB_SH, MB_SH)
            battle(bx + sx - 22f, by - 108f, 44f)
        }
        // the palace: two tapering storeys with triangular windows
        p.quad(bx - 70f, by - 120f, bx + 70f, by - 120f, bx + 80f, by - 54f, bx - 80f, by - 54f, MB, MB, MB, MB)
        p.quad(bx + 20f, by - 120f, bx + 70f, by - 120f, bx + 80f, by - 54f, bx + 28f, by - 54f, MB_SH, MB_SH, MB_SH, MB_SH)
        battle(bx - 70f, by - 120f, 140f)
        for (i in 0..4) { val x = bx - 52f + i * 26f; p.tri(x - 5f, by - 86f, x + 5f, by - 86f, x, by - 100f, K.DARK, 0.85f); p.rect(x - 5f, by - 86f, 10f, 10f, K.DARK, 0.85f) }
        p.rect(bx - 16f, by - 50f, 32f, 50f, WH); p.rect(bx - 11f, by - 44f, 22f, 44f, Color.valueOf("#5a3a1f"))
        for (k in 0..4) p.line(bx - 11f, by - 44f + k * 9f, bx + 11f, by - 44f + k * 9f, 1f, K.DARK, 0.5f)
        for (i in -4..4) { if (i == 0) continue; p.tri(bx + i * 30f - 5f, by - 24f, bx + i * 30f + 5f, by - 24f, bx + i * 30f, by - 38f, K.DARK, 0.7f) }
        Props.draw(p, Props.PALM, bx - 228f, by + 12f, 0.95f, 2)
        Props.draw(p, Props.PALM, bx + 226f, by + 12f, 0.9f, 5)
        Props.draw(p, Props.PALM, bx + 250f, by + 16f, 0.7f, 3)
    }
}
