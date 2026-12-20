package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import kotlin.math.sin

/** One kind of bird that crosses the maps: its colours and its proportions (in map units, before the bird's own scale). */
internal class BirdKind(
    val name: String,
    val body: Color, val belly: Color, val wing: Color, val tip: Color, val beak: Color, val legs: Color,
    /** Half the length of the body, the length of a wing, and the speed in map units a second. */
    val bl: Float, val wl: Float, val speed: Float,
    /** Flaps a second. */
    val flap: Float,
    /** Length of the neck, of the trailing legs and of the bill (0 = none). */
    val neck: Float, val legLen: Float, val bill: Float,
    /** 0 = short tail, 1 = forked tail, 2 = fan. */
    val tail: Int,
    val crest: Boolean,
    /** The wing has white bars (hoopoe). */
    val barred: Boolean,
    /** A big pouch under the bill (pelican). */
    val pouch: Boolean,
    /** How many fly together at most. */
    val flock: Int
)

/** The birds that cross the maps, drawn from the side with flapping wings. They are not characters: they are weather. */
internal object Birds {
    private fun c(s: String): Color = Pal.hex(s)

    val kinds: List<BirdKind> = listOf(
        // 0 gull
        BirdKind("gull", c("#f7f9fa"), c("#ffffff"), c("#c9d3d9"), c("#3b4650"), c("#f2b632"), c("#e8903a"),
            12f, 34f, 78f, 1.5f, 0f, 0f, 9f, 0, false, false, false, 3),
        // 1 swallow
        BirdKind("swallow", c("#26364f"), c("#f2e6d0"), c("#1f2d44"), c("#16213a"), c("#2a2a2a"), c("#2a2a2a"),
            7f, 19f, 128f, 3.2f, 0f, 0f, 4f, 1, false, false, false, 5),
        // 2 stork
        BirdKind("stork", c("#fbfbf8"), c("#ffffff"), c("#f4f4f0"), c("#262a31"), c("#e04a3a"), c("#e04a3a"),
            19f, 50f, 62f, 1.1f, 20f, 34f, 24f, 0, false, false, false, 2),
        // 3 dove
        BirdKind("dove", c("#e7e9ee"), c("#f7f7fa"), c("#cfd4dd"), c("#aeb6c4"), c("#e9a8a0"), c("#d98a86"),
            10f, 24f, 90f, 2.6f, 0f, 0f, 5f, 2, false, false, false, 4),
        // 4 flamingo
        BirdKind("flamingo", c("#f58aa6"), c("#f9b1c4"), c("#f58aa6"), c("#2b2630"), c("#2b2630"), c("#e86a8a"),
            16f, 40f, 66f, 1.2f, 32f, 36f, 14f, 0, false, false, false, 3),
        // 5 pelican
        BirdKind("pelican", c("#f6f4ee"), c("#ffffff"), c("#ebe8de"), c("#2a2d34"), c("#f0a23c"), c("#e9954a"),
            22f, 56f, 54f, 0.9f, 10f, 0f, 36f, 0, false, false, true, 2),
        // 6 falcon
        BirdKind("falcon", c("#8b6a4d"), c("#e9dcc7"), c("#6f523b"), c("#3a2c22"), c("#e5b53a"), c("#e5b53a"),
            12f, 30f, 118f, 2.4f, 0f, 0f, 6f, 2, false, false, false, 1),
        // 7 hoopoe
        BirdKind("hoopoe", c("#e8a15a"), c("#f4d9b0"), c("#26262c"), c("#26262c"), c("#4a3a33"), c("#4a3a33"),
            10f, 22f, 70f, 2.2f, 0f, 0f, 15f, 2, true, true, false, 1)
    )

    /**
     * One bird. (x, y) is the middle of the body in map units, `dir` is 1 for flying to the right and -1 to the left,
     * `s` the size, `phase` the wing phase in radians.
     */
    fun draw(p: Painter, k: BirdKind, x: Float, y: Float, dir: Float, s: Float, phase: Float) {
        fun fx(u: Float) = x + dir * u * s
        fun fy(v: Float) = y + v * s
        val bl = k.bl
        // a faint shadow far below, so that the bird looks high above the ground
        p.ellipse(x, y + 56f * s, bl * 1.3f * s, 3.6f * s, K.BLACK, 0.10f)
        val f1 = sin(phase)
        val f2 = sin(phase + 0.55f)
        wing(p, k, ::fx, ::fy, f2, true)
        // tail
        val tl = bl * 0.9f
        when (k.tail) {
            1 -> {
                p.tri(fx(-bl * 0.8f), fy(-bl * 0.1f), fx(-bl - tl), fy(-bl * 0.62f), fx(-bl - tl * 0.45f), fy(bl * 0.02f), k.wing)
                p.tri(fx(-bl * 0.8f), fy(bl * 0.1f), fx(-bl - tl), fy(bl * 0.7f), fx(-bl - tl * 0.45f), fy(bl * 0.04f), k.wing)
            }
            2 -> {
                p.tri(fx(-bl * 0.8f), fy(-bl * 0.2f), fx(-bl - tl * 0.9f), fy(-bl * 0.4f), fx(-bl - tl * 0.9f), fy(bl * 0.5f), k.wing)
                p.tri(fx(-bl * 0.8f), fy(bl * 0.2f), fx(-bl - tl * 0.9f), fy(bl * 0.5f), fx(-bl * 0.9f), fy(bl * 0.38f), k.tip, 0.9f)
            }
            else -> p.tri(fx(-bl * 0.8f), fy(-bl * 0.18f), fx(-bl - tl * 0.55f), fy(0f), fx(-bl * 0.8f), fy(bl * 0.2f), k.wing)
        }
        // legs trail behind (storks, flamingos)
        if (k.legLen > 0f) {
            p.line(fx(-bl * 0.1f), fy(bl * 0.3f), fx(-bl - k.legLen), fy(bl * 0.3f + k.legLen * 0.12f), 1.7f * s, k.legs)
            p.line(fx(bl * 0.05f), fy(bl * 0.32f), fx(-bl * 0.9f - k.legLen), fy(bl * 0.32f + k.legLen * 0.2f), 1.7f * s, k.legs, 0.85f)
        }
        // the body
        p.ellipse(x, fy(0f), bl * s, bl * 0.42f * s, k.body)
        p.ellipse(fx(bl * 0.06f), fy(bl * 0.15f), bl * 0.8f * s, bl * 0.25f * s, k.belly, 0.95f)
        // the neck and the head
        val hr = bl * 0.3f
        val hu: Float; val hv: Float
        if (k.neck > 0f) {
            val nu = bl * 0.78f + k.neck * 0.85f; val nv = -bl * 0.05f - k.neck * (if (k.bill > 20f && k.legLen > 0f) 0.35f else 0.5f)
            p.line(fx(bl * 0.7f), fy(-bl * 0.05f), fx(nu), fy(nv), bl * 0.27f * s, k.body)
            hu = nu; hv = nv
        } else { hu = bl * 0.98f; hv = -bl * 0.2f }
        p.circle(fx(hu), fy(hv), hr * s, k.body)
        if (k.crest) {
            for (q in 0..2) p.line(fx(hu - hr * 0.3f), fy(hv - hr * 0.6f), fx(hu - hr * 1.9f - q * 2f), fy(hv - hr * 1.5f + q * 3.2f), 2.6f * s, if (q == 1) K.RED_ROOF else k.body)
            for (q in 0..2) p.circle(fx(hu - hr * 1.9f - q * 2f), fy(hv - hr * 1.5f + q * 3.2f), 1.6f * s, k.wing)
        }
        // the bill
        if (k.bill > 0f) {
            val bu = hu + hr * 0.6f
            val len = k.bill
            if (k.pouch) {
                p.tri(fx(bu), fy(hv - hr * 0.2f), fx(bu + len), fy(hv + hr * 0.2f), fx(bu), fy(hv + hr * 0.45f), k.beak)
                p.tri(fx(bu), fy(hv + hr * 0.25f), fx(bu + len * 0.8f), fy(hv + hr * 0.5f), fx(bu + len * 0.1f), fy(hv + hr * 1.5f), mix(k.beak, K.WHITE, 0.25f), 0.95f)
            } else if (k.name == "flamingo") {
                p.tri(fx(bu), fy(hv - hr * 0.35f), fx(bu + len * 0.9f), fy(hv + hr * 0.7f), fx(bu), fy(hv + hr * 0.4f), k.beak, 0.4f)
                p.tri(fx(bu), fy(hv - hr * 0.3f), fx(bu + len * 0.55f), fy(hv + hr * 0.25f), fx(bu), fy(hv + hr * 0.4f), K.WHITE)
                p.tri(fx(bu + len * 0.3f), fy(hv + hr * 0.1f), fx(bu + len * 0.9f), fy(hv + hr * 0.7f), fx(bu + len * 0.4f), fy(hv + hr * 0.4f), k.beak)
            } else {
                p.tri(fx(bu), fy(hv - hr * 0.3f), fx(bu + len), fy(hv + hr * (if (k.name == "hoopoe") 0.5f else 0.15f)), fx(bu), fy(hv + hr * 0.35f), k.beak)
            }
        }
        p.circle(fx(hu + hr * 0.28f), fy(hv - hr * 0.2f), hr * 0.2f * s, K.BLACK, 0.9f)
        wing(p, k, ::fx, ::fy, f1, false)
    }

    private fun wing(p: Painter, k: BirdKind, fx: (Float) -> Float, fy: (Float) -> Float, f: Float, far: Boolean) {
        val bl = k.bl; val wl = k.wl
        val su = bl * 0.05f; val sv = -bl * 0.22f
        val fU = su + bl * 0.4f; val fV = sv
        val bU = su - bl * 0.6f; val bV = sv + bl * 0.1f
        val tU = su - wl * 0.34f; val tV = sv - wl * f * 0.95f
        val mU = su + bl * 0.1f; val mV = sv - wl * f * 0.5f - bl * 0.06f
        val col = if (far) mix(k.wing, K.BLACK, 0.16f) else k.wing
        val pts = floatArrayOf(fx(fU), fy(fV), fx(mU), fy(mV), fx(tU), fy(tV), fx(bU), fy(bV))
        p.poly(pts, col)
        // the dark tip: the outer third of the wing
        val tipCol = if (far) mix(k.tip, K.BLACK, 0.12f) else k.tip
        val aU = tU + (mU - tU) * 0.42f; val aV = tV + (mV - tV) * 0.42f
        val bU2 = tU + (bU - tU) * 0.42f; val bV2 = tV + (bV - tV) * 0.42f
        p.poly(floatArrayOf(fx(tU), fy(tV), fx(aU), fy(aV), fx(bU2), fy(bV2)), tipCol)
        if (k.barred) {
            for (q in intArrayOf(1, 2)) {
                val sg = 0.22f + 0.2f * q
                val lu = mU + (tU - mU) * sg; val lv = mV + (tV - mV) * sg
                val ru = bU + (tU - bU) * sg; val rv = bV + (tV - bV) * sg
                p.line(fx(lu), fy(lv), fx(ru), fy(rv), 3f, K.WHITE, 0.95f)
            }
        }
    }
}
