package com.pugroups.charara

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.Mesh
import com.badlogic.gdx.graphics.PerspectiveCamera
import com.badlogic.gdx.math.Matrix4
import com.pugroups.charara.logic.DaySky
import com.pugroups.charara.logic.Rng
import com.pugroups.charara.logic.World
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The land and sky behind a palace. The land is low-poly 3D (meadow, pine and round-tree woods, two rings of faceted mountains
 * with snow) seen by its own level camera that turns with the palace camera, so the horizon is always in view above the garden.
 * The sky follows the phone's clock: sun by day, warm sunrise and sunset, moon and stars at night.
 */
internal class Backdrop {
    private var land: List<Mesh> = emptyList()
    private var sky: List<Mesh> = emptyList()
    private val model = Matrix4()
    private val cam = PerspectiveCamera(32f, 720f, 800f)
    private val lights = Lights()
    private val haze = Color()
    private var top = Color()
    private var horizon = Color()
    private var minute = -1
    var time: DaySky = DaySky.at(12 * 60)
        private set

    /** Reads the clock; returns true when the minute has changed (the colours must be set again). */
    fun tick(w: World): Boolean {
        val c = Calendar.getInstance()
        val m = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
        if (m == minute) return false
        minute = m
        time = DaySky.at(m)
        val dusk = time.glow * 0.8f
        top = Pal.hex("#0b1533").lerp(Pal.hex(w.skyTop), time.day).lerp(Pal.hex("#5a5a9c"), dusk * 0.5f)
        horizon = Pal.hex("#27365f").lerp(Pal.hex(w.skyHorizon), time.day).lerp(Pal.hex("#f4a46a"), dusk)
        buildSky()
        return true
    }

    /** The colour of the air at the horizon: distant things fade into it. */
    fun air(): Color = horizon

    // ---------- the land ----------
    private fun tree(mb: MeshBuf, x: Float, z: Float, s: Float, pine: Boolean, leaf: String) {
        val m = Matrix4()
        mb.material("#6b4a2f", "matte")
        mb.cylinder(0.3f * s, 0.4f * s, 1.6f * s, 4, m.setToTranslation(x, 0.8f * s, z))
        mb.material(leaf, "matte")
        if (pine) {
            mb.cylinder(0f, 2.2f * s, 4f * s, 6, m.setToTranslation(x, 3.2f * s, z))
            mb.cylinder(0f, 1.6f * s, 3f * s, 6, m.setToTranslation(x, 5f * s, z))
        } else mb.sphere(2.1f * s, false, m.setToTranslation(x, 3.2f * s, z), 6)
    }

    private fun mountain(mb: MeshBuf, x: Float, z: Float, r: Float, h: Float, rock: String, turn: Float) {
        val m = Matrix4()
        mb.material(rock, "matte")
        mb.cylinder(0f, r, h, 7, m.setToTranslation(x, h / 2f, z).rotate(0f, 1f, 0f, turn))
        // the snow: a second point, a little wider than the rock under it
        mb.material("#f4f8ff", "matte")
        val cap = 0.3f
        mb.cylinder(0f, r * cap * 1.04f, h * cap, 7, m.setToTranslation(x, h - h * cap / 2f + 0.3f, z).rotate(0f, 1f, 0f, turn))
    }

    fun build(w: World) {
        dispose()
        minute = -1
        val mb = MeshBuf()
        val rng = Rng(41)
        fun rnd() = rng.next().toFloat()
        // the meadow, from the edge of the garden to the foot of the mountains
        mb.material(w.lawnA, "matte")
        mb.cylinder(520f, 520f, 1f, 48, Matrix4().setToTranslation(0f, -0.5f, 0f))
        val leaves = arrayOf("#2f6b3a", "#3f7f3f", "#56934a", "#2a5a40")
        for (i in 0 until 1100) {
            // woods in clumps, thinner nearby so that the meadow shows
            val a = (i % 90) * 4f + rnd() * 9f
            val d = 95f + rnd() * rnd() * 230f
            val r = a * PI.toFloat() / 180f
            tree(mb, cos(r) * d + rnd() * 7f, sin(r) * d + rnd() * 7f, 0.8f + rnd() * 0.8f, rnd() < 0.65f, leaves[(rnd() * 4).toInt().coerceIn(0, 3)])
        }
        for (i in 0 until 26) {
            val a = (i * 360f / 26f + rnd() * 9f) * PI.toFloat() / 180f
            val d = 350f + rnd() * 30f
            mountain(mb, cos(a) * d, sin(a) * d, 46f + rnd() * 26f, 24f + rnd() * 18f, if (i % 2 == 0) "#6d7f8f" else "#7b8a80", rnd() * 50f)
        }
        for (i in 0 until 20) {
            val a = (i * 360f / 20f + 7f + rnd() * 10f) * PI.toFloat() / 180f
            val d = 455f + rnd() * 30f
            mountain(mb, cos(a) * d, sin(a) * d, 75f + rnd() * 35f, 40f + rnd() * 26f, "#66789a", rnd() * 50f)
        }
        land = mb.build()
    }

    // ---------- the sky (screen space; y = 0 is the horizon) ----------
    private fun oval(mb: MeshBuf, x: Float, y: Float, rx: Float, ry: Float, c: Color) {
        val n = 20
        for (i in 0 until n) {
            val a = i * 2f * PI.toFloat() / n
            val b = (i + 1) * 2f * PI.toFloat() / n
            mb.flat(x, y, c, x + rx * cos(a), y + ry * sin(a), c, x + rx * cos(b), y + ry * sin(b), c)
        }
    }

    private fun buildSky() {
        sky.forEach { it.dispose() }
        val mb = MeshBuf()
        mb.flat(-WIDE, -STRIP, horizon, WIDE, -STRIP, horizon, WIDE, 0f, horizon)
        mb.flat(-WIDE, -STRIP, horizon, WIDE, 0f, horizon, -WIDE, 0f, horizon)
        mb.flat(-WIDE, 0f, horizon, WIDE, 0f, horizon, WIDE, 0.45f, top)
        mb.flat(-WIDE, 0f, horizon, WIDE, 0.45f, top, -WIDE, 0.45f, top)
        mb.flat(-WIDE, 0.45f, top, WIDE, 0.45f, top, WIDE, 2.2f, top)
        mb.flat(-WIDE, 0.45f, top, WIDE, 2.2f, top, -WIDE, 2.2f, top)
        if (time.day < 0.6f) {
            val rng = Rng(7)
            val star = Pal.hex("#eef3ff").lerp(top, (time.day / 0.6f))
            for (i in 0 until 90) {
                val x = (rng.next().toFloat() * 2f - 1f) * 1.4f
                val y = 0.08f + rng.next().toFloat() * 0.8f
                val s = 0.003f + rng.next().toFloat() * 0.004f
                mb.flat(x - s, y, star, x, y - s, star, x + s, y, star)
                mb.flat(x - s, y, star, x + s, y, star, x, y + s, star)
            }
        }
        // the sun or the moon on its arc, kept inside the view
        // to one side of the title that sits in the middle of the sky
        val x = if (time.arc < 0.5f) -0.84f + 0.8f * time.arc else 0.44f + 0.8f * (time.arc - 0.5f)
        val y = 0.3f + 0.08f * sin(PI.toFloat() * time.arc)
        if (time.sun) {
            val disc = Pal.hex("#ffb45c").lerp(Pal.hex("#fff4c4"), 1f - time.glow)
            oval(mb, x, y, 0.11f, 0.075f, Color(horizon).lerp(disc, 0.45f))
            oval(mb, x, y, 0.07f, 0.05f, disc)
        } else {
            oval(mb, x, y, 0.105f, 0.072f, Color(top).lerp(Pal.hex("#8fa4d8"), 0.35f))
            oval(mb, x, y, 0.066f, 0.047f, Pal.hex("#f3f6ff"))
            val dent = Pal.hex("#cfd8ee")
            oval(mb, x - 0.022f, y + 0.012f, 0.014f, 0.01f, dent)
            oval(mb, x + 0.018f, y - 0.014f, 0.018f, 0.013f, dent)
            oval(mb, x + 0.024f, y + 0.018f, 0.008f, 0.006f, dent)
        }
        val cloud = Color(horizon).lerp(Color.WHITE, 0.15f + 0.6f * time.day)
        for ((cx, cy) in listOf(-0.85f to 0.33f, -0.2f to 0.4f, 0.5f to 0.3f)) {
            oval(mb, cx, cy, 0.14f, 0.022f, cloud)
            oval(mb, cx - 0.07f, cy + 0.012f, 0.08f, 0.026f, cloud)
            oval(mb, cx + 0.05f, cy + 0.018f, 0.09f, 0.034f, cloud)
        }
        sky = mb.build()
    }

    // ---------- drawing ----------
    /**
     * Paints the sky and the land over the top of the view (the depth test must be on, and is cleared before and after).
     * `az`, `el`: the turn and the tilt of the palace camera; `scene` holds the light of the hour.
     */
    fun draw(g: Gfx3D, az: Float, el: Float, w: Float, h: Float, scene: Lights) {
        // where the horizon stands on the screen (-1 bottom, 1 top): it rises as the camera looks further down
        val line = (0.52f + (el - 0.78f) * 0.5f).coerceIn(0.45f, 0.8f)
        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST)
        g.beginFlat()
        model.setToTranslation(0f, line, 0f)
        g.draw(sky, model)
        Gdx.gl.glClear(GL20.GL_DEPTH_BUFFER_BIT)
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST)
        // the meadow's near edge falls below the horizon by (HEIGHT / NEAR), a little under the line above
        cam.viewportWidth = w
        cam.viewportHeight = h
        cam.position.set(sin(az) * BACK, HEIGHT, cos(az) * BACK)
        cam.up.set(0f, 1f, 0f)
        cam.direction.set(-sin(az), 0f, -cos(az))
        cam.near = 2f
        cam.far = 1200f
        cam.update()
        // shift the picture so that the level line of sight lands on `line`
        cam.projection.`val`[Matrix4.M12] = -line
        cam.combined.set(cam.projection).mul(cam.view)
        lights.sky.indices.forEach { lights.sky[it] = scene.sky[it]; lights.ground[it] = scene.ground[it]; lights.sunCol[it] = scene.sunCol[it] }
        lights.sunDir.set(scene.sunDir)
        haze.set(horizon)
        g.begin(cam, lights, 120f, 800f, haze)
        // only the strip around the horizon: below it the garden's own lawn is already on the screen
        val cut = line - STRIP
        val vp = java.nio.ByteBuffer.allocateDirect(64).order(java.nio.ByteOrder.nativeOrder()).asIntBuffer()
        Gdx.gl.glGetIntegerv(GL20.GL_VIEWPORT, vp)
        val px = vp.get(0); val py = vp.get(1); val pw = vp.get(2); val ph = vp.get(3)
        val from = py + Math.round((cut + 1f) / 2f * ph)
        Gdx.gl.glScissor(px, from, pw, (py + ph - from).coerceAtLeast(1))
        g.draw(land, model.idt())
        Gdx.gl.glScissor(px, py, pw, ph)
        Gdx.gl.glClear(GL20.GL_DEPTH_BUFFER_BIT)
    }

    fun dispose() {
        land.forEach { it.dispose() }
        land = emptyList()
        sky.forEach { it.dispose() }
        sky = emptyList()
    }

    private companion object {
        const val WIDE = 2.4f
        const val HEIGHT = 17f
        const val BACK = 40f
        /** How far below the horizon the far land is painted (screen units, the view is 2 high). */
        const val STRIP = 0.28f
    }
}
