package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import kotlin.math.cos
import kotlin.math.sin

/** The small signs on the buttons and in the menus, drawn in one colour. Names that are not here are pictures of the sprite atlas. */
internal object BtnIcons {
    /** Draws sign `name` in a square of `size` about (x, y). `under` is the colour of what lies beneath (for cut-outs). */
    fun draw(ui: Ui, name: String, x: Float, y: Float, size: Float, c: Color, under: Color = Pal.PANEL2, a: Float = 1f) {
        val r = size / 2f
        val w = size * 0.115f
        fun l(x1: Float, y1: Float, x2: Float, y2: Float, k: Float = 1f, col: Color = c) {
            ui.line(x + x1 * r, y + y1 * r, x + x2 * r, y + y2 * r, w * k, col, a)
            if (a >= 1f) { ui.circle(x + x1 * r, y + y1 * r, w * k / 2f, col); ui.circle(x + x2 * r, y + y2 * r, w * k / 2f, col) }
        }
        fun box(x1: Float, y1: Float, x2: Float, y2: Float, round: Float = 0.15f, col: Color = c) = ui.rrect(x + x1 * r, y + y1 * r, (x2 - x1) * r, (y2 - y1) * r, round * r, col, a)
        fun dot(dx: Float, dy: Float, k: Float, col: Color = c) = ui.circle(x + dx * r, y + dy * r, k * r, col, a)
        fun tri(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) =
            ui.quad(x + x1 * r, y + y1 * r, x + x2 * r, y + y2 * r, x + x3 * r, y + y3 * r, x + x3 * r, y + y3 * r, c, c, c, c, a)
        /** Part of a circle, in degrees (0 right, 90 down). */
        fun arc(cx: Float, cy: Float, k: Float, from: Float, to: Float, n: Int = 14) {
            for (i in 0 until n) {
                val p = Math.toRadians((from + (to - from) * i / n).toDouble()); val q = Math.toRadians((from + (to - from) * (i + 1) / n).toDouble())
                l(cx + cos(p).toFloat() * k, cy + sin(p).toFloat() * k, cx + cos(q).toFloat() * k, cy + sin(q).toFloat() * k)
            }
        }
        fun plus(cx: Float, cy: Float, k: Float) { l(cx - k, cy, cx + k, cy); l(cx, cy - k, cx, cy + k) }
        when (name) {
            "restart" -> { arc(0f, 0.05f, 0.62f, -50f, 235f); tri(0.18f, -0.86f, 0.82f, -0.52f, 0.2f, -0.12f) }
            "undo" -> { arc(0.05f, 0.18f, 0.55f, -90f, 90f, 10); l(0.05f, -0.37f, -0.4f, -0.37f); l(0.05f, 0.73f, -0.4f, 0.73f); tri(-0.86f, -0.37f, -0.32f, -0.8f, -0.32f, 0.06f) }
            "eraser" -> {
                ui.quad(x - 0.12f * r, y - 0.78f * r, x + 0.78f * r, y - 0.12f * r, x + 0.14f * r, y + 0.62f * r, x - 0.76f * r, y - 0.04f * r, c, c, c, c, a)
                l(-0.42f, -0.4f, 0.48f, 0.26f, 0.7f, under); l(-0.7f, 0.76f, 0.8f, 0.76f)
            }
            "tube" -> { box(-0.62f, -0.82f, 0.12f, -0.6f, 0.1f); box(-0.52f, -0.7f, 0.02f, 0.88f, 0.26f); box(-0.36f, -0.56f, -0.14f, 0.08f, 0.02f, under); plus(0.56f, 0.12f, 0.3f) }
            "bolt" -> { box(-0.34f, -0.88f, -0.14f, 0.7f, 0.08f); box(-0.72f, 0.62f, 0.24f, 0.86f, 0.1f); box(-0.62f, 0.12f, 0.14f, 0.5f, 0.1f); plus(0.56f, -0.2f, 0.3f) }
            "place" -> { box(-0.8f, -0.8f, 0.8f, 0.8f, 0.34f); box(-0.62f, -0.62f, 0.62f, 0.62f, 0.22f, under); plus(0f, 0f, 0.32f) }
            "gift" -> { box(-0.78f, -0.4f, 0.78f, -0.06f, 0.08f); box(-0.66f, 0.04f, 0.66f, 0.82f, 0.1f); box(-0.1f, -0.4f, 0.1f, 0.82f, 0f, under); arc(-0.3f, -0.6f, 0.22f, 20f, 340f, 10); arc(0.3f, -0.6f, 0.22f, 200f, 520f, 10) }
            "wheel" -> { ui.ring(x, y, r * 0.86f, c, a); for (i in 0 until 4) { val g = i * 0.7854f; l(cos(g) * 0.72f, sin(g) * 0.72f, -cos(g) * 0.72f, -sin(g) * 0.72f, 0.7f) }; dot(0f, 0f, 0.24f) }
            "heart" -> Kit.heart(UiPainter(ui), x, y, size * 0.95f, c, a)
            "podium" -> { box(-0.28f, -0.3f, 0.28f, 0.8f, 0.06f); box(-0.86f, 0.1f, -0.34f, 0.8f, 0.06f); box(0.34f, 0.3f, 0.86f, 0.8f, 0.06f); ui.icon("star", x, y - r * 0.62f, size * 0.32f, c, a) }
            "copy" -> { box(-0.7f, -0.78f, 0.3f, 0.4f, 0.14f); box(-0.36f, -0.46f, 0.78f, 0.86f, 0.18f, under); box(-0.26f, -0.36f, 0.7f, 0.78f, 0.14f) }
            "paste" -> { box(-0.66f, -0.66f, 0.66f, 0.84f, 0.16f); box(-0.3f, -0.88f, 0.3f, -0.48f, 0.12f, under); box(-0.22f, -0.84f, 0.22f, -0.52f, 0.1f); l(0f, -0.2f, 0f, 0.44f, 1f, under); l(-0.26f, 0.2f, 0f, 0.46f, 1f, under); l(0.26f, 0.2f, 0f, 0.46f, 1f, under) }
            "save" -> { l(0f, -0.8f, 0f, 0.2f); tri(-0.42f, 0f, 0.42f, 0f, 0f, 0.46f); l(-0.76f, 0.3f, -0.76f, 0.78f); l(-0.76f, 0.78f, 0.76f, 0.78f); l(0.76f, 0.78f, 0.76f, 0.3f) }
            "trash" -> { box(-0.72f, -0.62f, 0.72f, -0.4f, 0.08f); box(-0.24f, -0.84f, 0.24f, -0.6f, 0.08f); box(-0.56f, -0.28f, 0.56f, 0.86f, 0.14f); for (i in -1..1) l(i * 0.27f, -0.02f, i * 0.27f, 0.6f, 0.7f, under) }
            "book" -> { box(-0.84f, -0.62f, -0.05f, 0.66f, 0.12f); box(0.05f, -0.62f, 0.84f, 0.66f, 0.12f); for (i in 0..2) { l(-0.62f, -0.3f + i * 0.28f, -0.26f, -0.3f + i * 0.28f, 0.6f, under); l(0.26f, -0.3f + i * 0.28f, 0.62f, -0.3f + i * 0.28f, 0.6f, under) } }
            "hammer" -> { l(0.12f, -0.12f, -0.62f, 0.68f, 1.7f); ui.line(x - 0.22f * r, y - 0.62f * r, x + 0.66f * r, y + 0.22f * r, r * 0.5f, c, a) }
            "clock" -> { ui.ring(x, y, r * 0.88f, c, a); l(0f, 0f, 0f, -0.46f); l(0f, 0f, 0.34f, 0.2f) }
            "door" -> { box(-0.66f, -0.84f, 0.3f, 0.84f, 0.08f); dot(0.08f, 0.04f, 0.1f, under); l(0.44f, 0f, 0.82f, 0f); tri(0.62f, -0.3f, 0.96f, 0f, 0.62f, 0.3f) }
            "pencil" -> { ui.line(x + 0.62f * r, y - 0.62f * r, x - 0.42f * r, y + 0.42f * r, r * 0.42f, c, a); tri(-0.56f, 0.24f, -0.24f, 0.56f, -0.8f, 0.8f) }
            "gear" -> { for (i in 0 until 8) { val g = i * 0.7854f; l(0f, 0f, cos(g) * 0.78f, sin(g) * 0.78f, 1.8f) }; dot(0f, 0f, 0.6f); dot(0f, 0f, 0.26f, under) }
            "flag" -> { l(-0.56f, -0.8f, -0.56f, 0.84f, 1.2f); ui.quad(x - 0.5f * r, y - 0.76f * r, x + 0.76f * r, y - 0.6f * r, x + 0.44f * r, y - 0.2f * r, x - 0.5f * r, y + 0.18f * r, c, c, c, c, a); tri(0.44f, -0.2f, 0.76f, 0.16f, -0.5f, 0.18f) }
            "notch" -> { box(-0.54f, -0.92f, 0.54f, 0.92f, 0.22f); box(-0.38f, -0.76f, 0.38f, 0.76f, 0.1f, under); dot(0f, -0.52f, 0.15f) }
            "plus" -> plus(0f, 0f, 0.6f)
            "wifi" -> { arc(0f, 0.5f, 0.95f, 220f, 320f, 10); arc(0f, 0.5f, 0.55f, 220f, 320f, 8); dot(0f, 0.5f, 0.16f) }
            "bomb" -> { dot(-0.08f, 0.18f, 0.62f); l(0.3f, -0.3f, 0.5f, -0.52f); l(0.5f, -0.52f, 0.76f, -0.5f, 0.7f); dot(0.82f, -0.62f, 0.13f); dot(-0.3f, -0.02f, 0.13f, under) }
            "drops" -> for ((dx, dy) in listOf(0f to -0.42f, -0.46f to 0.36f, 0.46f to 0.36f)) { dot(dx, dy, 0.36f); dot(dx - 0.1f, dy - 0.1f, 0.1f, under) }
            "puzzle" -> { box(-0.7f, -0.36f, 0.52f, 0.82f, 0.12f); dot(-0.09f, -0.46f, 0.25f); dot(0.6f, 0.22f, 0.25f); dot(-0.62f, 0.22f, 0.2f, under) }
            "help" -> { arc(0f, -0.32f, 0.38f, 180f, 400f, 12); l(0.28f, -0.06f, 0f, 0.2f); l(0f, 0.2f, 0f, 0.32f); dot(0f, 0.72f, 0.13f) }
            else -> ui.icon(name, x, y, size, c, a)
        }
    }
}
