package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The small pictures that stand for the words of a saying. Some are items of the atlas (`item_...`); the rest are drawn with
 * flat shapes (no people, no animals, no faces). `bg` is the colour of the tile behind, used where a shape needs a hole.
 */
internal object Icons {
    private fun c(s: String) = Pal.hex(s)
    private val SPRITES = setOf("book", "pen", "globe", "hourglass", "key", "lamp", "lantern", "compass", "map", "clock", "scale", "crescent", "candle")

    val ids: List<String> = listOf(
        "book", "pen", "globe", "hourglass", "key", "sun", "trophy", "sprout", "stone", "mountain", "wheat", "chest", "gem",
        "infinity", "shield", "cross", "heart", "speech", "gear", "search"
    )

    fun draw(p: Painter, id: String, cx: Float, cy: Float, size: Float, bg: Color, a: Float = 1f) {
        if (id in SPRITES) { p.sprite("item_$id", cx, cy, size * 1.08f, a); return }
        val s = size * 1.14f
        when (id) {
            "sun" -> {
                p.circle(cx, cy, s * 0.22f, c("#ffc83d"), a)
                p.circle(cx - s * 0.05f, cy - s * 0.06f, s * 0.1f, c("#ffe38a"), a)
                for (k in 0 until 8) {
                    val ang = k * PI / 4
                    val ca = cos(ang).toFloat()
                    val sa = sin(ang).toFloat()
                    Kit.capsule(p, cx + ca * s * 0.33f, cy + sa * s * 0.33f, cx + ca * s * 0.45f, cy + sa * s * 0.45f, s * 0.07f, c("#ffb020"), a)
                }
            }
            "trophy" -> MapNodes.cup(p, cx, cy - s * 0.02f, s / 50f, c("#f3c13a"), c("#b8821b"), a)
            "sprout" -> {
                p.ellipse(cx, cy + s * 0.3f, s * 0.3f, s * 0.09f, c("#8a5a2c"), a)
                Kit.capsule(p, cx, cy + s * 0.28f, cx, cy - s * 0.02f, s * 0.07f, c("#3f9e4d"), a)
                p.poly(floatArrayOf(cx, cy + s * 0.03f, cx - s * 0.16f, cy - s * 0.2f, cx - s * 0.36f, cy - s * 0.2f, cx - s * 0.26f, cy + s * 0.02f), c("#56c26a"), a)
                p.poly(floatArrayOf(cx, cy - s * 0.04f, cx + s * 0.16f, cy - s * 0.3f, cx + s * 0.38f, cy - s * 0.3f, cx + s * 0.28f, cy - s * 0.06f), c("#6fd681"), a)
            }
            "stone" -> {
                Kit.ngon(p, cx, cy + s * 0.07f, s * 0.36f, s * 0.26f, 8, 0.2f, c("#7e858d"), a)
                Kit.ngon(p, cx - s * 0.04f, cy + s * 0.02f, s * 0.3f, s * 0.2f, 8, 0.2f, c("#9aa1a9"), a)
                Kit.ngon(p, cx - s * 0.1f, cy - s * 0.04f, s * 0.12f, s * 0.07f, 6, 0f, c("#c0c6cc"), a)
            }
            "mountain" -> {
                p.poly(floatArrayOf(cx - s * 0.46f, cy + s * 0.3f, cx - s * 0.12f, cy - s * 0.26f, cx + s * 0.22f, cy + s * 0.3f), c("#6f8190"), a)
                p.poly(floatArrayOf(cx - s * 0.02f, cy + s * 0.3f, cx + s * 0.24f, cy - s * 0.1f, cx + s * 0.5f, cy + s * 0.3f), c("#8fa2b0"), a)
                p.poly(floatArrayOf(cx - s * 0.12f, cy - s * 0.26f, cx - s * 0.2f, cy - s * 0.12f, cx - s * 0.04f, cy - s * 0.12f), Pal.WHITE, a)
                p.poly(floatArrayOf(cx + s * 0.24f, cy - s * 0.1f, cx + s * 0.17f, cy + s * 0.02f, cx + s * 0.31f, cy + s * 0.02f), Pal.WHITE, a)
            }
            "wheat" -> {
                Kit.capsule(p, cx, cy + s * 0.38f, cx, cy - s * 0.3f, s * 0.05f, c("#b98a2e"), a)
                for (k in 0 until 4) {
                    val y = cy - s * 0.3f + k * s * 0.12f
                    p.ellipse(cx - s * 0.08f, y + s * 0.03f, s * 0.05f, s * 0.085f, c("#e8b93f"), a)
                    p.ellipse(cx + s * 0.08f, y + s * 0.03f, s * 0.05f, s * 0.085f, c("#f0c957"), a)
                }
                p.ellipse(cx, cy - s * 0.38f, s * 0.045f, s * 0.08f, c("#e8b93f"), a)
            }
            "chest" -> {
                p.rrect(cx - s * 0.36f, cy - s * 0.02f, s * 0.72f, s * 0.36f, s * 0.05f, c("#9a5b25"), a)
                p.rrect(cx - s * 0.36f, cy - s * 0.3f, s * 0.72f, s * 0.3f, s * 0.12f, c("#bd7632"), a)
                p.rect(cx - s * 0.36f, cy - s * 0.04f, s * 0.72f, s * 0.05f, c("#f3c13a"), a)
                p.rect(cx - s * 0.22f, cy - s * 0.3f, s * 0.05f, s * 0.64f, c("#f3c13a"), a)
                p.rect(cx + s * 0.17f, cy - s * 0.3f, s * 0.05f, s * 0.64f, c("#f3c13a"), a)
                p.rrect(cx - s * 0.07f, cy - s * 0.08f, s * 0.14f, s * 0.17f, s * 0.03f, c("#f3c13a"), a)
                p.circle(cx, cy, s * 0.025f, c("#6b4318"), a)
            }
            "gem" -> {
                p.poly(floatArrayOf(cx - s * 0.34f, cy - s * 0.1f, cx - s * 0.2f, cy - s * 0.3f, cx + s * 0.2f, cy - s * 0.3f, cx + s * 0.34f, cy - s * 0.1f, cx, cy + s * 0.34f), c("#39b6f0"), a)
                p.poly(floatArrayOf(cx - s * 0.34f, cy - s * 0.1f, cx - s * 0.2f, cy - s * 0.3f, cx, cy - s * 0.1f), c("#8fdcff"), a)
                p.poly(floatArrayOf(cx + s * 0.34f, cy - s * 0.1f, cx + s * 0.2f, cy - s * 0.3f, cx, cy - s * 0.1f), c("#1f8fc9"), a)
                p.poly(floatArrayOf(cx - s * 0.34f, cy - s * 0.1f, cx, cy - s * 0.1f, cx, cy + s * 0.34f), c("#5ccaf7"), a)
            }
            "infinity" -> {
                var px = 0f
                var py = 0f
                for (k in 0..48) {
                    val t = k * 2.0 * PI / 48.0
                    val den = 1.0 + sin(t) * sin(t)
                    val x = cx + (s * 0.42 * cos(t) / den).toFloat()
                    val y = cy + (s * 0.42 * sin(t) * cos(t) / den).toFloat()
                    if (k > 0) Kit.capsule(p, px, py, x, y, s * 0.09f, c("#8e5ad6"), a)
                    px = x; py = y
                }
            }
            "shield" -> {
                p.poly(floatArrayOf(cx - s * 0.32f, cy - s * 0.3f, cx + s * 0.32f, cy - s * 0.3f, cx + s * 0.32f, cy + s * 0.05f, cx, cy + s * 0.4f, cx - s * 0.32f, cy + s * 0.05f), c("#3b6fd8"), a)
                p.poly(floatArrayOf(cx - s * 0.24f, cy - s * 0.22f, cx + s * 0.24f, cy - s * 0.22f, cx + s * 0.24f, cy + s * 0.02f, cx, cy + s * 0.31f, cx - s * 0.24f, cy + s * 0.02f), c("#6b9bf0"), a)
                Kit.check(p, cx, cy - s * 0.02f, s * 0.62f, Pal.WHITE, a)
            }
            "cross" -> Kit.cross(p, cx, cy, s * 1.25f, c("#e0443a"), a)
            "heart" -> Kit.heart(p, cx, cy - s * 0.04f, s * 0.82f, c("#e8505b"), a)
            "speech" -> {
                p.rrect(cx - s * 0.36f, cy - s * 0.28f, s * 0.72f, s * 0.46f, s * 0.14f, c("#43bdae"), a)
                p.poly(floatArrayOf(cx - s * 0.16f, cy + s * 0.15f, cx + s * 0.04f, cy + s * 0.15f, cx - s * 0.2f, cy + s * 0.36f), c("#43bdae"), a)
                for (k in -1..1) p.circle(cx + k * s * 0.15f, cy - s * 0.05f, s * 0.045f, Pal.WHITE, a)
            }
            "gear" -> {
                for (k in 0 until 8) {
                    val ang = k * PI / 4
                    val ca = cos(ang).toFloat()
                    val sa = sin(ang).toFloat()
                    Kit.capsule(p, cx + ca * s * 0.2f, cy + sa * s * 0.2f, cx + ca * s * 0.32f, cy + sa * s * 0.32f, s * 0.11f, c("#7d8996"), a)
                }
                p.circle(cx, cy, s * 0.26f, c("#98a4b0"), a)
                p.circle(cx, cy, s * 0.1f, bg, a)
            }
            "search" -> {
                Kit.capsule(p, cx + s * 0.15f, cy + s * 0.15f, cx + s * 0.38f, cy + s * 0.38f, s * 0.1f, c("#8a5a2c"), a)
                p.circle(cx - s * 0.08f, cy - s * 0.08f, s * 0.27f, c("#4f6f8f"), a)
                p.circle(cx - s * 0.08f, cy - s * 0.08f, s * 0.19f, c("#d9eefc"), a)
                p.ellipse(cx - s * 0.15f, cy - s * 0.15f, s * 0.06f, s * 0.04f, Pal.WHITE, a * 0.8f)
            }
            else -> p.circle(cx, cy, s * 0.2f, c("#b0a58a"), a)
        }
    }
}
