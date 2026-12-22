package com.pugroups.charara

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.Mesh
import com.badlogic.gdx.math.Matrix4
import com.pugroups.charara.logic.World
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * The landscape behind a palace: sky, sun, clouds, two ranges of mountains (the far one capped with snow), wooded hills and
 * the edge of the meadow. It is painted in screen space across the top of the view; y = 0 of its meshes is the foot of the hills.
 */
internal class Backdrop {
    private var meshes: List<Mesh> = emptyList()
    private val model = Matrix4()

    private fun mix(a: Color, b: Color, k: Float) = Color(a).lerp(b, k)

    /** A ridge: peaks and dips from left to right, filled down to `base`. */
    private fun range(mb: MeshBuf, base: Float, height: Float, step: Float, phase: Float, top: Color, foot: Color, snow: Color?) {
        var x = -WIDE
        var k = 0
        fun peak(k: Int) = height * (0.72f + 0.28f * abs(sin(k * 2.3f + phase)))
        fun dip(k: Int) = height * (0.28f + 0.18f * abs(sin(k * 1.7f + phase * 2f)))
        while (x < WIDE) {
            val a = base + dip(k)
            val p = base + peak(k)
            val b = base + dip(k + 1)
            val mx = x + step * (0.4f + 0.2f * abs(sin(k * 1.3f)))
            mb.flat(x, base, foot, mx, base, foot, mx, p, top)
            mb.flat(x, base, foot, mx, p, top, x, a, mix(foot, top, 0.5f))
            mb.flat(mx, base, foot, x + step, base, foot, x + step, b, mix(foot, top, 0.5f))
            mb.flat(mx, base, foot, x + step, b, mix(foot, top, 0.5f), mx, p, top)
            if (snow != null) {
                // the cap follows both slopes down from the summit, with a jagged lower edge
                val f = 0.34f
                val lx = mx - (mx - x) * f; val ly = p - (p - a) * f
                val rx = mx + (x + step - mx) * f; val ry = p - (p - b) * f
                val low = p - (p - maxOf(a, b)) * f * 0.45f
                mb.flat(mx, p, snow, lx, ly, snow, mx, low, snow)
                mb.flat(mx, p, snow, mx, low, snow, rx, ry, snow)
            }
            x += step
            k++
        }
    }

    /** A soft round: a hill, a cloud puff, the sun or the crown of a tree. */
    private fun oval(mb: MeshBuf, x: Float, y: Float, rx: Float, ry: Float, c: Color) {
        val n = 20
        for (i in 0 until n) {
            val a = i * 2f * PI.toFloat() / n
            val b = (i + 1) * 2f * PI.toFloat() / n
            mb.flat(x, y, c, x + rx * kotlin.math.cos(a), y + ry * sin(a), c, x + rx * kotlin.math.cos(b), y + ry * sin(b), c)
        }
    }

    fun build(w: World) {
        dispose()
        val mb = MeshBuf()
        val top = Pal.hex(w.skyTop)
        val horizon = Pal.hex(w.skyHorizon)
        val grass = Pal.hex(w.lawnA)
        // the sky
        mb.flat(-WIDE, 0f, horizon, WIDE, 0f, horizon, WIDE, 0.75f, top)
        mb.flat(-WIDE, 0f, horizon, WIDE, 0.75f, top, -WIDE, 0.75f, top)
        mb.flat(-WIDE, 0.75f, top, WIDE, 0.75f, top, WIDE, 2.2f, top)
        mb.flat(-WIDE, 0.75f, top, WIDE, 2.2f, top, -WIDE, 2.2f, top)
        oval(mb, 0.62f, 0.44f, 0.11f, 0.075f, mix(horizon, Pal.hex("#fff1b8"), 0.6f))
        oval(mb, 0.62f, 0.44f, 0.075f, 0.052f, Pal.hex("#fff4c4"))
        val cloud = mix(Color.WHITE, horizon, 0.25f)
        for ((cx, cy) in listOf(-1.5f to 0.4f, -0.55f to 0.48f, 0.15f to 0.39f, 1.25f to 0.46f)) {
            oval(mb, cx, cy, 0.14f, 0.028f, cloud)
            oval(mb, cx - 0.07f, cy + 0.015f, 0.08f, 0.032f, cloud)
            oval(mb, cx + 0.05f, cy + 0.022f, 0.09f, 0.042f, cloud)
        }
        val blue = Pal.hex("#6f8fb4")
        range(mb, 0f, 0.4f, 0.62f, 0.4f, mix(blue, horizon, 0.12f), mix(blue, horizon, 0.7f), Pal.hex("#f7fbff"))
        val teal = Pal.hex("#4f7d72")
        range(mb, -0.01f, 0.23f, 0.47f, 2.1f, teal, mix(teal, horizon, 0.45f), null)
        // wooded hills, then the meadow that runs down to the garden
        val hill = mix(grass, Pal.hex("#2f5e38"), 0.35f)
        var x = -WIDE
        var k = 0
        while (x < WIDE) {
            oval(mb, x, -0.035f, 0.34f, 0.1f + 0.04f * abs(sin(k * 1.9f)), mix(hill, horizon, 0.12f + 0.1f * (k % 2)))
            x += 0.42f
            k++
        }
        x = -WIDE
        k = 0
        while (x < WIDE) {
            val y = -0.035f + 0.04f * abs(sin(k * 2.7f))
            val tree = mix(hill, Pal.hex("#1e4a2c"), 0.3f + 0.4f * abs(sin(k * 1.1f)))
            oval(mb, x, y, 0.028f, 0.032f, tree)
            oval(mb, x + 0.035f, y - 0.012f, 0.022f, 0.026f, tree)
            x += 0.13f + 0.07f * abs(sin(k * 3.1f))
            k++
        }
        x = -WIDE
        k = 0
        while (x < WIDE) {
            oval(mb, x, -0.12f, 0.36f, 0.085f + 0.02f * (k % 3), mix(grass, horizon, 0.18f - 0.06f * (k % 2)))
            x += 0.45f
            k++
        }
        meshes = mb.build()
    }

    /** `az`, `el`: the turn and the tilt of the camera; the landscape slides a little with the first and rises with the second. */
    fun draw(g: Gfx3D, az: Float, el: Float) {
        g.beginFlat()
        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST)
        val foot = (0.56f + (el - 0.6f) * 0.55f).coerceIn(0.3f, 0.86f)
        model.setToTranslation((az - 0.72f) * 0.6f, foot, 0f)
        g.draw(meshes, model)
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST)
    }

    fun dispose() {
        meshes.forEach { it.dispose() }
        meshes = emptyList()
    }

    private companion object {
        /** Half the painted width: wider than the screen, so that turning never shows an end. */
        const val WIDE = 2.4f
    }
}
