package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** More small pictures for the sayings and the picture word searches: flat shapes, no people, no animals, no faces. */
internal object Icons2 {
    private fun c(s: String) = Pal.hex(s)
    private val SPRITES = setOf("basket", "chair", "mirror", "bucket", "spoon", "teapot", "telescope", "padlock", "shears", "wateringcan", "cup", "plate", "dallah", "glasses", "mortar", "inkwell")

    val ids = listOf("house", "door", "umbrella", "storm", "rainbow", "coin", "medicine", "bell", "shovel", "well", "suitcase", "envelope", "anvil", "fire", "sparkle",
        "ship", "wind", "bulb", "tools", "jar", "sword", "target", "arrow", "calendar", "sunrise", "wave", "bricks", "rope", "wheel", "tree", "signpost", "broom",
        "road", "tent", "shoe", "podium", "horseshoe", "bow", "ladder", "star", "cauldron", "palace", "cloud", "bridge", "flag", "drum", "pearl", "date")

    /** A shape with any number of corners, also a hollow one: it is cut into triangles, corner by corner. */
    private fun shape(p: Painter, q: FloatArray, k: Color, a: Float) {
        val left = (0 until q.size / 2).toMutableList()
        fun side(i: Int, j: Int, m: Int) = (q[2 * j] - q[2 * i]) * (q[2 * m + 1] - q[2 * i + 1]) - (q[2 * j + 1] - q[2 * i + 1]) * (q[2 * m] - q[2 * i])
        var area = 0f
        for (i in left) { val j = (i + 1) % left.size; area += q[2 * i] * q[2 * j + 1] - q[2 * j] * q[2 * i + 1] }
        val way = if (area > 0f) 1f else -1f
        var guard = 0
        while (left.size >= 3 && guard++ < 60) {
            val n = left.size
            val at = left.indices.firstOrNull { e ->
                val i = left[(e + n - 1) % n]; val j = left[e]; val m = left[(e + 1) % n]
                side(i, j, m) * way >= 0f && left.none { o -> o != i && o != j && o != m && side(i, j, o) * way > 0f && side(j, m, o) * way > 0f && side(m, i, o) * way > 0f }
            } ?: 0
            val i = left[(at + n - 1) % n]; val j = left[at]; val m = left[(at + 1) % n]
            p.poly(floatArrayOf(q[2 * i], q[2 * i + 1], q[2 * j], q[2 * j + 1], q[2 * m], q[2 * m + 1]), k, a)
            left.removeAt(at)
        }
    }

    /** Draws icon `id`; false when it is not one of these. */
    fun draw(p: Painter, id: String, cx: Float, cy: Float, size: Float, bg: Color, a: Float): Boolean {
        if (id in SPRITES) { p.sprite("item_$id", cx, cy, size * 1.08f, a); return true }
        if (id !in ids) return false
        val s = size * 1.14f
        fun x(v: Float) = cx + v * s
        fun y(v: Float) = cy + v * s
        fun rect(l: Float, t: Float, w: Float, h: Float, k: String) = p.rect(x(l), y(t), w * s, h * s, c(k), a)
        fun rr(l: Float, t: Float, w: Float, h: Float, r: Float, k: String) = p.rrect(x(l), y(t), w * s, h * s, r * s, c(k), a)
        fun dot(u: Float, v: Float, r: Float, k: String, al: Float = 1f) = p.circle(x(u), y(v), r * s, c(k), a * al)
        fun oval(u: Float, v: Float, rx: Float, ry: Float, k: String, al: Float = 1f) = p.ellipse(x(u), y(v), rx * s, ry * s, c(k), a * al)
        fun bar(u: Float, v: Float, u2: Float, v2: Float, w: Float, k: String) = Kit.capsule(p, x(u), y(v), x(u2), y(v2), w * s, c(k), a)
        fun poly(k: String, vararg q: Float) { val o = FloatArray(q.size) { if (it % 2 == 0) x(q[it]) else y(q[it]) }; shape(p, o, c(k), a) }
        fun arc(u: Float, v: Float, r: Float, from: Int, to: Int, w: Float, k: String) {
            var i = from
            while (i < to) {
                val g = i * PI.toFloat() / 180f; val h = minOf(to, i + 12) * PI.toFloat() / 180f
                bar(u + cos(g) * r, v + sin(g) * r, u + cos(h) * r, v + sin(h) * r, w, k); i += 12
            }
        }
        when (id) {
            "house" -> { rect(-0.3f, -0.05f, 0.6f, 0.4f, "#f2dfb8"); rect(0.12f, -0.05f, 0.18f, 0.4f, "#d9c291"); poly("#c2502f", -0.4f, -0.03f, 0f, -0.38f, 0.4f, -0.03f); rr(-0.08f, 0.1f, 0.17f, 0.25f, 0.06f, "#7a4a24"); rr(0.15f, 0.05f, 0.11f, 0.11f, 0.02f, "#5fb5dc"); rr(-0.26f, 0.05f, 0.11f, 0.11f, 0.02f, "#5fb5dc") }
            "door" -> { rr(-0.27f, -0.4f, 0.54f, 0.78f, 0.24f, "#cfa766"); rr(-0.21f, -0.34f, 0.42f, 0.72f, 0.19f, "#2b7fa8"); rect(-0.01f, -0.34f, 0.02f, 0.72f, "#1d5f80"); for (k in 0..2) for (e in intArrayOf(-1, 1)) dot(e * 0.11f, -0.14f + k * 0.18f, 0.028f, "#f3c13a"); arc(-0.05f, 0.06f, 0.035f, 0, 360, 0.018f, "#f3c13a") }
            "umbrella" -> { bar(0f, -0.3f, 0f, 0.32f, 0.045f, "#7a5230"); arc(0.07f, 0.32f, 0.07f, 0, 180, 0.045f, "#7a5230"); p.poly(Arch.arcPoly(cx, y(0.02f), 0.42f * s, 0.38f * s, 0f, 180f, 18), c("#e0503f"), a); p.poly(Arch.arcPoly(cx, y(0.02f), 0.16f * s, 0.38f * s, 0f, 180f, 12), c("#ffd27a"), a); for (k in -1..1) oval(k * 0.28f, 0.03f, 0.14f, 0.05f, "#fbf4e2") }
            "storm" -> { oval(-0.16f, -0.12f, 0.2f, 0.17f, "#6d7f92"); oval(0.08f, -0.2f, 0.23f, 0.2f, "#7f92a6"); oval(0.26f, -0.08f, 0.17f, 0.14f, "#6d7f92"); rr(-0.34f, -0.13f, 0.76f, 0.18f, 0.09f, "#7f92a6"); poly("#ffc52e", 0.04f, 0.06f, -0.14f, 0.26f, -0.01f, 0.26f, -0.07f, 0.42f, 0.14f, 0.19f, 0.02f, 0.19f, 0.12f, 0.06f); bar(-0.26f, 0.13f, -0.31f, 0.27f, 0.035f, "#3f9fe0"); bar(0.28f, 0.13f, 0.23f, 0.27f, 0.035f, "#3f9fe0") }
            "rainbow" -> { val k = listOf("#e0443a", "#f39a2d", "#f6d23c", "#4db45b", "#3f8fe0"); for (i in k.indices) arc(0f, 0.2f, 0.4f - i * 0.055f, 180, 360, 0.058f, k[i]); for (e in intArrayOf(-1, 1)) { oval(e * 0.3f, 0.23f, 0.15f, 0.09f, "#ffffff"); oval(e * 0.22f, 0.17f, 0.08f, 0.07f, "#eef5fa") } }
            "coin" -> { dot(0.03f, 0.04f, 0.36f, "#a96f12"); dot(0f, 0f, 0.36f, "#f3c13a"); arc(0f, 0f, 0.27f, 0, 360, 0.03f, "#c98f1d"); p.star(cx, cy, 0.34f * s, c("#c98f1d"), a); oval(-0.14f, -0.19f, 0.09f, 0.05f, "#fff1b0", 0.8f) }
            "medicine" -> { rr(-0.2f, -0.16f, 0.4f, 0.54f, 0.07f, "#8a4a1f"); rr(-0.13f, -0.38f, 0.26f, 0.13f, 0.03f, "#f1f4f6"); rect(-0.09f, -0.26f, 0.18f, 0.12f, "#a55d2a"); rr(-0.2f, -0.02f, 0.4f, 0.28f, 0.02f, "#fbfbf8"); rect(-0.03f, 0.02f, 0.06f, 0.2f, "#e0443a"); rect(-0.1f, 0.09f, 0.2f, 0.06f, "#e0443a") }
            "bell" -> { p.poly(Arch.arcPoly(cx, y(0f), 0.22f * s, 0.32f * s, 0f, 180f, 16), c("#f3c13a"), a); poly("#f3c13a", -0.22f, 0f, 0.22f, 0f, 0.31f, 0.2f, -0.31f, 0.2f); poly("#d19a20", 0.08f, -0.2f, 0.22f, 0f, 0.31f, 0.2f, 0.14f, 0.2f); rr(-0.34f, 0.18f, 0.68f, 0.07f, 0.035f, "#b97e14"); dot(0f, 0.3f, 0.07f, "#8a5a0d"); dot(0f, -0.34f, 0.05f, "#b97e14") }
            "shovel" -> { bar(0.26f, -0.36f, -0.08f, 0.08f, 0.055f, "#a5753c"); bar(0.17f, -0.41f, 0.35f, -0.27f, 0.055f, "#7a5230"); poly("#9aa6b2", -0.18f, 0f, 0.02f, 0.15f, -0.08f, 0.33f, -0.34f, 0.38f, -0.34f, 0.12f); poly("#c3ccd4", -0.18f, 0f, -0.08f, 0.08f, -0.3f, 0.34f, -0.34f, 0.12f) }
            "well" -> { rect(-0.29f, -0.24f, 0.05f, 0.4f, "#8d5b2d"); rect(0.24f, -0.24f, 0.05f, 0.4f, "#8d5b2d"); poly("#b0472f", -0.4f, -0.2f, 0f, -0.42f, 0.4f, -0.2f); bar(0f, -0.2f, 0f, 0.0f, 0.02f, "#c9a566"); rr(-0.07f, -0.02f, 0.14f, 0.12f, 0.02f, "#7a5230"); rr(-0.36f, 0.12f, 0.72f, 0.27f, 0.05f, "#9aa1a9"); oval(0f, 0.13f, 0.36f, 0.08f, "#c0c6cc"); oval(0f, 0.13f, 0.27f, 0.05f, "#2f6f95"); for (k in 0..3) rect(-0.33f + k * 0.18f, 0.27f, 0.1f, 0.02f, "#7e858d") }
            "suitcase" -> { arc(0f, -0.2f, 0.12f, 180, 360, 0.05f, "#6b4318"); rr(-0.38f, -0.2f, 0.76f, 0.54f, 0.07f, "#a8642e"); rect(-0.24f, -0.2f, 0.07f, 0.54f, "#7a4319"); rect(0.17f, -0.2f, 0.07f, 0.54f, "#7a4319"); rr(-0.24f, -0.02f, 0.07f, 0.09f, 0.02f, "#f3c13a"); rr(0.17f, -0.02f, 0.07f, 0.09f, 0.02f, "#f3c13a") }
            "envelope" -> { rr(-0.38f, -0.25f, 0.76f, 0.52f, 0.04f, "#f3e3bd"); poly("#dcc491", -0.38f, 0.25f, -0.06f, -0.01f, 0.06f, -0.01f, 0.38f, 0.25f); poly("#fff3d6", -0.37f, -0.24f, 0.37f, -0.24f, 0f, 0.07f); bar(-0.36f, -0.23f, 0f, 0.07f, 0.015f, "#c5a96f"); bar(0.36f, -0.23f, 0f, 0.07f, 0.015f, "#c5a96f"); dot(0f, 0.05f, 0.075f, "#c5302e") }
            "anvil" -> { poly("#59636d", -0.42f, -0.12f, 0.3f, -0.12f, 0.36f, 0.02f, 0.1f, 0.06f, -0.12f, 0.06f, -0.2f, 0f); rect(-0.1f, 0.04f, 0.2f, 0.18f, "#4a535c"); poly("#59636d", -0.12f, 0.2f, 0.12f, 0.2f, 0.27f, 0.36f, -0.27f, 0.36f); rect(-0.38f, -0.13f, 0.68f, 0.04f, "#8a959f"); rr(-0.2f, -0.2f, 0.36f, 0.08f, 0.02f, "#ff7a2d"); bar(0.32f, -0.42f, 0.08f, -0.28f, 0.045f, "#a5753c"); rr(-0.05f, -0.37f, 0.18f, 0.12f, 0.02f, "#3e464e") }
            "fire" -> { poly("#e8502c", 0f, -0.42f, 0.2f, -0.12f, 0.27f, 0.12f, 0.14f, 0.33f, -0.14f, 0.33f, -0.27f, 0.12f, -0.18f, -0.1f); poly("#e8502c", -0.24f, -0.2f, -0.1f, 0.05f, -0.26f, 0.14f); poly("#ff9a2e", 0.02f, -0.2f, 0.14f, 0.04f, 0.15f, 0.2f, 0f, 0.33f, -0.14f, 0.2f, -0.12f, 0.02f); oval(0f, 0.22f, 0.08f, 0.12f, "#ffe07a"); bar(-0.28f, 0.38f, 0.28f, 0.33f, 0.07f, "#7a5230"); bar(-0.28f, 0.33f, 0.28f, 0.38f, 0.07f, "#8d6238") }
            "sparkle" -> { fun st(u: Float, v: Float, r: Float, k: String) { poly(k, u, v - r, u + r * 0.2f, v - r * 0.2f, u + r, v, u + r * 0.2f, v + r * 0.2f, u, v + r, u - r * 0.2f, v + r * 0.2f, u - r, v, u - r * 0.2f, v - r * 0.2f) }; st(-0.06f, 0.04f, 0.33f, "#ffc52e"); st(0.26f, -0.25f, 0.16f, "#ffd96a"); st(0.24f, 0.28f, 0.12f, "#ffb020"); dot(-0.06f, 0.04f, 0.07f, "#fff6d0") }
            "ship" -> { bar(-0.02f, -0.4f, -0.02f, 0.14f, 0.035f, "#6b4318"); poly("#fbf1d8", 0.01f, -0.36f, 0.31f, 0.08f, 0.01f, 0.08f); poly("#e9d9b4", -0.05f, -0.28f, -0.05f, 0.08f, -0.27f, 0.08f); poly("#9a5b25", -0.4f, 0.13f, 0.41f, 0.13f, 0.27f, 0.32f, -0.27f, 0.32f); rect(-0.38f, 0.13f, 0.77f, 0.04f, "#c98a45"); for (k in -1..1) arc(k * 0.27f, 0.42f, 0.14f, 200, 340, 0.045f, "#3f9fe0") }
            "wind" -> { bar(-0.4f, -0.12f, 0.12f, -0.12f, 0.06f, "#7fb9d6"); arc(0.12f, -0.23f, 0.11f, -160, 90, 0.06f, "#7fb9d6"); bar(-0.32f, 0.03f, 0.26f, 0.03f, 0.06f, "#a5d2e6"); arc(0.26f, 0.14f, 0.11f, -90, 160, 0.06f, "#a5d2e6"); bar(-0.4f, 0.18f, 0.0f, 0.18f, 0.06f, "#7fb9d6"); arc(0f, 0.27f, 0.09f, -90, 150, 0.06f, "#7fb9d6") }
            "bulb" -> { p.glow(cx, y(-0.08f), 0.5f * s, c("#ffe27a"), 0.6f * a); dot(0f, -0.1f, 0.25f, "#ffd84d"); poly("#ffd84d", -0.2f, 0.04f, 0.2f, 0.04f, 0.11f, 0.2f, -0.11f, 0.2f); oval(-0.09f, -0.18f, 0.06f, 0.08f, "#fff6c9"); rr(-0.11f, 0.19f, 0.22f, 0.07f, 0.02f, "#98a4b0"); rr(-0.09f, 0.28f, 0.18f, 0.06f, 0.02f, "#7d8996"); bar(-0.06f, 0.18f, -0.06f, -0.04f, 0.02f, "#d08a12"); bar(0.06f, 0.18f, 0.06f, -0.04f, 0.02f, "#d08a12"); bar(-0.06f, -0.04f, 0.06f, -0.04f, 0.02f, "#d08a12") }
            "tools" -> { bar(-0.3f, 0.32f, 0.12f, -0.14f, 0.075f, "#a5753c"); poly("#6d7883", 0.0f, -0.24f, 0.16f, -0.38f, 0.36f, -0.16f, 0.22f, -0.03f); bar(0.3f, 0.32f, -0.13f, -0.15f, 0.075f, "#98a4b0"); arc(-0.21f, -0.24f, 0.1f, -20, 230, 0.07f, "#98a4b0") }
            "jar" -> { oval(0f, 0.12f, 0.29f, 0.27f, "#c67a42"); poly("#c67a42", -0.13f, -0.22f, 0.13f, -0.22f, 0.2f, 0f, -0.2f, 0f); rr(-0.17f, -0.32f, 0.34f, 0.1f, 0.03f, "#a55d2a"); arc(-0.2f, -0.12f, 0.12f, 90, 270, 0.045f, "#a55d2a"); arc(0.2f, -0.12f, 0.12f, -90, 90, 0.045f, "#a55d2a"); rect(-0.27f, 0.08f, 0.54f, 0.035f, "#f3dba0"); rect(-0.28f, 0.16f, 0.56f, 0.035f, "#f3dba0"); oval(-0.12f, 0f, 0.04f, 0.09f, "#e6a878", 0.8f) }
            "sword" -> { bar(-0.1f, 0.12f, 0.32f, -0.34f, 0.085f, "#b8c4ce"); bar(-0.1f, 0.12f, 0.32f, -0.34f, 0.025f, "#eef3f6"); bar(-0.25f, 0.02f, 0.02f, 0.27f, 0.065f, "#f3c13a"); bar(-0.14f, 0.17f, -0.28f, 0.33f, 0.075f, "#7a4a24"); dot(-0.31f, 0.36f, 0.055f, "#f3c13a") }
            "target" -> { dot(-0.03f, 0.03f, 0.36f, "#d8413a"); dot(-0.03f, 0.03f, 0.28f, "#fbf6ea"); dot(-0.03f, 0.03f, 0.2f, "#d8413a"); dot(-0.03f, 0.03f, 0.12f, "#fbf6ea"); dot(-0.03f, 0.03f, 0.055f, "#d8413a"); bar(-0.03f, 0.03f, 0.36f, -0.36f, 0.035f, "#6b4318"); poly("#3f8fe0", 0.28f, -0.32f, 0.3f, -0.46f, 0.44f, -0.44f, 0.4f, -0.3f) }
            "arrow" -> { bar(-0.32f, 0.32f, 0.24f, -0.24f, 0.045f, "#a5753c"); poly("#8a959f", 0.13f, -0.25f, 0.4f, -0.4f, 0.25f, -0.13f); poly("#e0503f", -0.38f, 0.2f, -0.24f, 0.1f, -0.2f, 0.2f, -0.32f, 0.32f); poly("#e0503f", -0.2f, 0.38f, -0.1f, 0.24f, -0.2f, 0.2f, -0.32f, 0.32f) }
            "calendar" -> { rr(-0.34f, -0.3f, 0.68f, 0.66f, 0.06f, "#fbfaf4"); rr(-0.34f, -0.3f, 0.68f, 0.2f, 0.06f, "#d8413a"); rect(-0.34f, -0.17f, 0.68f, 0.07f, "#d8413a"); bar(-0.18f, -0.38f, -0.18f, -0.25f, 0.05f, "#59636d"); bar(0.18f, -0.38f, 0.18f, -0.25f, 0.05f, "#59636d"); for (r in 0..2) for (k in 0..3) rr(-0.27f + k * 0.145f, -0.04f + r * 0.13f, 0.1f, 0.085f, 0.02f, if (r == 1 && k == 2) "#f3a02d" else "#cfd6dc") }
            "sunrise" -> { for (k in 0..6) { val g = PI.toFloat() * (1f + k / 6f); bar(cos(g) * 0.28f, 0.12f + sin(g) * 0.28f, cos(g) * 0.4f, 0.12f + sin(g) * 0.4f, 0.05f, "#ffb020") }; p.poly(Arch.arcPoly(cx, y(0.12f), 0.21f * s, 0.21f * s, 0f, 180f, 16), c("#ffc83d"), a); rr(-0.42f, 0.12f, 0.84f, 0.06f, 0.03f, "#3f9fe0"); rr(-0.32f, 0.22f, 0.64f, 0.05f, 0.025f, "#6fbbe8"); rr(-0.2f, 0.31f, 0.4f, 0.045f, 0.02f, "#3f9fe0") }
            "wave" -> { poly("#2f86c9", -0.42f, 0.36f, -0.42f, 0.08f, -0.2f, -0.2f, 0.1f, -0.32f, 0.02f, 0.0f, 0.2f, 0.16f, 0.42f, 0.16f, 0.42f, 0.36f); arc(0.1f, -0.1f, 0.2f, 160, 330, 0.09f, "#2f86c9"); arc(0.1f, -0.13f, 0.21f, 190, 330, 0.035f, "#eaf6fd"); for (k in 0..2) arc(-0.28f + k * 0.27f, 0.36f, 0.13f, 200, 340, 0.04f, "#9ad2f2") }
            "bricks" -> for (r in 0..3) { val o = if (r % 2 == 0) 0f else -0.12f; for (k in 0..3) { val l = maxOf(-0.38f, -0.38f + k * 0.26f + o); val e = minOf(0.38f, -0.38f + k * 0.26f + o + 0.235f); if (e - l > 0.03f) rr(l, -0.3f + r * 0.16f, e - l, 0.135f, 0.02f, if ((r + k) % 2 == 0) "#c2593a" else "#d3704c") } }
            "rope" -> { arc(0f, 0.02f, 0.27f, 0, 360, 0.12f, "#c9a05a"); for (k in 0 until 12) { val g = k * PI.toFloat() / 6f; bar(cos(g) * 0.22f, 0.02f + sin(g) * 0.22f, cos(g + 0.22f) * 0.32f, 0.02f + sin(g + 0.22f) * 0.32f, 0.02f, "#8f6a2c") }; bar(0.2f, 0.2f, 0.38f, 0.38f, 0.1f, "#c9a05a"); rr(-0.09f, 0.17f, 0.18f, 0.2f, 0.05f, "#a87f3d") }
            "wheel" -> { arc(0f, 0f, 0.34f, 0, 360, 0.09f, "#8d5b2d"); for (k in 0..3) { val g = k * PI.toFloat() / 4f; bar(-cos(g) * 0.3f, -sin(g) * 0.3f, cos(g) * 0.3f, sin(g) * 0.3f, 0.045f, "#b98348") }; dot(0f, 0f, 0.1f, "#6f4521"); dot(0f, 0f, 0.045f, "#f3c13a") }
            "tree" -> { poly("#8d5b2d", -0.06f, 0.38f, -0.04f, 0f, 0.04f, 0f, 0.07f, 0.38f); dot(0f, -0.12f, 0.27f, "#2e8040"); dot(-0.18f, 0.0f, 0.16f, "#3f9f4a"); dot(0.18f, 0.01f, 0.16f, "#2e8040"); dot(-0.07f, -0.2f, 0.17f, "#63bd57"); for ((u, v) in listOf(-0.15f to -0.02f, 0.1f to -0.18f, 0.18f to 0.04f, -0.02f to 0.02f)) dot(u, v, 0.035f, "#e8502c") }
            "signpost" -> { rect(-0.035f, -0.38f, 0.07f, 0.76f, "#7a5230"); poly("#e8b93f", -0.24f, -0.3f, 0.22f, -0.3f, 0.36f, -0.2f, 0.22f, -0.1f, -0.24f, -0.1f); poly("#5fb5dc", 0.24f, -0.02f, -0.22f, -0.02f, -0.36f, 0.08f, -0.22f, 0.18f, 0.24f, 0.18f); oval(0f, 0.38f, 0.2f, 0.05f, "#5fa646") }
            "broom" -> { bar(0.26f, -0.4f, -0.05f, 0.05f, 0.05f, "#a5753c"); poly("#e8b93f", -0.12f, 0f, 0.05f, 0.12f, -0.06f, 0.4f, -0.4f, 0.28f); for (k in 0..3) bar(-0.08f + k * 0.03f, 0.05f + k * 0.02f, -0.32f + k * 0.08f, 0.28f + k * 0.03f, 0.014f, "#b98a2e"); bar(-0.13f, 0.01f, 0.05f, 0.13f, 0.045f, "#c2302e") }
            "road" -> { p.rrect(x(-0.4f), y(-0.36f), 0.8f * s, 0.74f * s, 0.1f * s, c("#82c855"), a); poly("#7d868b", -0.07f, -0.36f, 0.07f, -0.36f, 0.32f, 0.38f, -0.32f, 0.38f); for (k in 0..3) { val v = -0.3f + k * 0.18f; val w = 0.012f + k * 0.008f; rect(-w, v, 2 * w, 0.08f + k * 0.012f, "#ffffff") } }
            "tent" -> { poly("#d9b47a", -0.44f, 0.32f, 0f, -0.32f, 0.44f, 0.32f); poly("#b98a4e", 0f, -0.32f, 0.44f, 0.32f, 0.18f, 0.32f); poly("#5b3a1c", -0.12f, 0.32f, 0f, -0.05f, 0.12f, 0.32f); poly("#c2302e", -0.29f, 0.1f, -0.22f, 0f, -0.05f, 0f, -0.08f, 0.1f); bar(0f, -0.4f, 0f, -0.3f, 0.03f, "#6b4318"); bar(-0.44f, 0.34f, 0.44f, 0.34f, 0.04f, "#d4a35f") }
            "shoe" -> { poly("#a8642e", -0.3f, -0.2f, -0.02f, -0.2f, 0.06f, 0f, 0.3f, 0.08f, 0.4f, 0.22f, -0.32f, 0.22f); rr(-0.34f, 0.2f, 0.76f, 0.08f, 0.03f, "#5b3a1c"); rr(-0.32f, -0.28f, 0.32f, 0.1f, 0.04f, "#c98a45"); for (k in 0..2) bar(0.0f + k * 0.07f, -0.1f + k * 0.055f, 0.08f + k * 0.07f, -0.15f + k * 0.055f, 0.025f, "#f3dba0") }
            "podium" -> { poly("#a8642e", -0.32f, -0.2f, 0.32f, -0.2f, 0.24f, 0.0f, -0.24f, 0.0f); rect(-0.18f, 0f, 0.36f, 0.32f, "#c98a45"); rect(0.06f, 0f, 0.12f, 0.32f, "#a8642e"); rr(-0.27f, 0.3f, 0.54f, 0.08f, 0.02f, "#7a4319"); bar(0.1f, -0.2f, 0.02f, -0.36f, 0.025f, "#59636d"); dot(0.01f, -0.38f, 0.055f, "#3e464e") }
            "horseshoe" -> { arc(0f, -0.04f, 0.27f, 150, 390, 0.13f, "#8a959f"); bar(-0.24f, 0.1f, -0.17f, 0.34f, 0.13f, "#8a959f"); bar(0.24f, 0.1f, 0.17f, 0.34f, 0.13f, "#8a959f"); for (k in 0..4) { val g = (180 + k * 45) * PI.toFloat() / 180f; dot(cos(g) * 0.27f, -0.04f + sin(g) * 0.27f, 0.025f, "#3e464e") } }
            "bow" -> { arc(-0.18f, 0f, 0.4f, -62, 62, 0.06f, "#8d5b2d"); bar(0.01f, -0.35f, 0.01f, 0.35f, 0.015f, "#efe4c6"); bar(-0.36f, 0f, 0.38f, 0f, 0.03f, "#c98a45"); poly("#8a959f", 0.32f, -0.07f, 0.46f, 0f, 0.32f, 0.07f); poly("#e0503f", -0.42f, -0.07f, -0.3f, 0f, -0.42f, 0.07f) }
            "ladder" -> { bar(-0.2f, 0.4f, -0.1f, -0.4f, 0.06f, "#a5753c"); bar(0.2f, 0.4f, 0.1f, -0.4f, 0.06f, "#8d5b2d"); for (k in 0..4) { val v = 0.28f - k * 0.15f; val w = 0.185f - k * 0.018f; bar(-w, v, w, v, 0.045f, "#c98a45") } }
            "star" -> { p.star(cx, y(0.02f), 0.92f * s, c("#c98f1d"), a); p.star(cx, cy, 0.8f * s, c("#ffd24a"), a) }
            "cauldron" -> { for (k in -1..1) arc(k * 0.15f, -0.32f, 0.05f, 90, 270, 0.025f, "#c0d2dc"); oval(0f, 0.1f, 0.34f, 0.24f, "#4a535c"); rect(-0.34f, -0.08f, 0.68f, 0.16f, "#4a535c"); rr(-0.4f, -0.16f, 0.8f, 0.1f, 0.05f, "#6d7883"); oval(0f, -0.14f, 0.32f, 0.04f, "#e8b04a"); bar(-0.2f, 0.28f, -0.25f, 0.38f, 0.06f, "#3e464e"); bar(0.2f, 0.28f, 0.25f, 0.38f, 0.06f, "#3e464e") }
            "palace" -> { rect(-0.4f, 0f, 0.8f, 0.36f, "#eadcbc"); rect(0.2f, 0f, 0.2f, 0.36f, "#cbb98f"); for (e in intArrayOf(-1, 1)) { rect(e * 0.33f - 0.08f, -0.18f, 0.16f, 0.54f, "#e0c48e"); p.poly(Arch.arcPoly(x(e * 0.33f), y(-0.18f), 0.09f * s, 0.12f * s, 0f, 180f, 10), c("#2fa59b"), a) }; p.poly(Arch.arcPoly(cx, y(0f), 0.19f * s, 0.24f * s, 0f, 180f, 14), c("#2fa59b"), a); rr(-0.09f, 0.12f, 0.18f, 0.24f, 0.09f, "#7a4a24"); bar(0f, -0.24f, 0f, -0.34f, 0.02f, "#e1a82a"); dot(0f, -0.36f, 0.03f, "#e1a82a") }
            "cloud" -> { oval(-0.2f, 0.06f, 0.2f, 0.16f, "#dfe9f0"); oval(0.04f, -0.06f, 0.25f, 0.22f, "#f4f9fc"); oval(0.25f, 0.07f, 0.17f, 0.14f, "#dfe9f0"); rr(-0.38f, 0.04f, 0.78f, 0.18f, 0.09f, "#eaf2f7") }
            "bridge" -> { rr(-0.44f, -0.12f, 0.88f, 0.12f, 0.02f, "#cbb98f"); for (k in -1..1) { arc(k * 0.29f, 0.2f, 0.13f, 180, 360, 0.05f, "#a88a54") }; for (k in 0..3) rect(-0.44f + k * 0.275f, 0f, 0.06f, 0.26f, "#b9a06c"); rr(-0.44f, 0.26f, 0.88f, 0.1f, 0.05f, "#3f9fe0"); for (k in 0..6) rect(-0.4f + k * 0.12f, -0.2f, 0.03f, 0.09f, "#a88a54"); rect(-0.42f, -0.22f, 0.84f, 0.03f, "#a88a54") }
            "flag" -> { bar(-0.24f, -0.4f, -0.24f, 0.4f, 0.05f, "#7a5230"); poly("#2fa59b", -0.21f, -0.36f, 0.02f, -0.3f, 0.3f, -0.36f, 0.3f, -0.04f, 0.02f, 0.02f, -0.21f, -0.04f); p.star(x(0.04f), y(-0.18f), 0.2f * s, c("#fbf4e2"), a) }
            "drum" -> { oval(0f, 0.24f, 0.32f, 0.1f, "#8a3a22"); rect(-0.32f, -0.14f, 0.64f, 0.38f, "#c2502f"); for (k in 0..4) { val u = -0.32f + k * 0.16f; if (k < 4) { bar(u, -0.12f, u + 0.08f, 0.28f, 0.018f, "#fbe7b4"); bar(u + 0.08f, 0.28f, u + 0.16f, -0.12f, 0.018f, "#fbe7b4") } }; oval(0f, -0.14f, 0.32f, 0.1f, "#f6ecd2"); oval(0f, -0.14f, 0.26f, 0.075f, "#fffaf0"); bar(0.02f, -0.17f, 0.3f, -0.42f, 0.035f, "#a5753c"); dot(0.02f, -0.17f, 0.045f, "#6b4318") }
            "pearl" -> { p.poly(Arch.arcPoly(cx, y(0.12f), 0.4f * s, 0.2f * s, 180f, 360f, 16), c("#b98aa0"), a); p.poly(Arch.arcPoly(cx, y(0.08f), 0.4f * s, 0.42f * s, 0f, 180f, 18), c("#e3b9c8"), a); for (k in -2..2) bar(0f, 0.1f, k * 0.15f, -0.24f + kotlin.math.abs(k) * 0.05f, 0.018f, "#c795aa"); oval(0f, 0.12f, 0.36f, 0.09f, "#8a5a70"); dot(0f, 0.06f, 0.13f, "#f7f3ee"); dot(-0.04f, 0.02f, 0.045f, "#ffffff") }
            "date" -> { bar(0f, -0.4f, 0f, 0.02f, 0.04f, "#b98a2e"); for ((u, v) in listOf(-0.16f to -0.12f, 0.16f to -0.1f, -0.2f to 0.1f, 0.2f to 0.12f, 0f to 0.02f, -0.09f to 0.26f, 0.1f to 0.27f)) { bar(0f, -0.26f, u, v - 0.08f, 0.02f, "#d3a544"); oval(u, v, 0.07f, 0.11f, "#8a4a1f"); oval(u - 0.02f, v - 0.03f, 0.02f, 0.045f, "#c98a55") } }
        }
        return true
    }
}
