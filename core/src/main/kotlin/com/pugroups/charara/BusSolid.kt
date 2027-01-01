package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Mesh
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.Vector3
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The solid shapes of the bus stop. One unit is a cell of the lot; a bus stands on z = 0 and drives towards +y. */
internal class BusSolid {
    private val all = ArrayList<Mesh>()
    private val m = Matrix4()
    private val bodies = HashMap<Int, Mesh>()
    private val roofs = HashMap<Int, Mesh>()
    private val cabins = HashMap<Int, Mesh>()
    private val hulls = HashMap<Int, Mesh>()
    /** What throws the shadow of a closed bus. */
    private fun hull(len: Int): Mesh = hulls.getOrPut(len) { Geo().run { slab(Geo.round(0f, 0f, 0.84f, len - 0.1f, 0.17f, 2), 0.06f, 0.46f, 0.05f, 1); keep() } }
    private fun Geo.keep(): Mesh = mesh().also { all.add(it) }
    fun dispose() { for (x in all) x.dispose(); ground?.dispose() }

    private val dark = Pal.hex("#23262e")
    private val pane = Pal.hex("#27405c")

    /** Everything but the roof: with the roof off the seats are seen. */
    private fun body(len: Int, seats: Int): Mesh = bodies.getOrPut(len * 100 + seats) {
        val l = len - 0.10f; val w = 0.84f; val r = 0.17f
        val g = Geo()
        val black = dark
        // under the floor, wheels with their hubs
        g.paint(black).surface(0.2f).box(0f, 0f, 0.05f, w - 0.1f, l - 0.12f, 0.08f, 0.1f)
        for (sx in intArrayOf(-1, 1)) for (y in floatArrayOf(-l / 2 + 0.36f, l / 2 - 0.38f)) {
            g.put(Matrix4().translate(sx * (w / 2 - 0.075f), y, 0.115f).rotate(Vector3.Y, 90f * sx))
            g.paint(black).surface(0.25f).lathe(floatArrayOf(0f, 0f, 0.105f, 0f, 0.115f, 0.015f, 0.115f, 0.075f, 0.1f, 0.095f, 0.068f, 0.095f), 12)
            g.paint(Pal.hex("#d5dae0")).surface(0.7f, 0.7f).lathe(floatArrayOf(0.068f, 0.085f, 0.05f, 0.1f, 0.02f, 0.09f, 0f, 0.105f), 12)
            g.home()
        }
        fun ol(inset: Float) = Geo.round(0f, 0f, w - 2 * inset, l - 2 * inset, r - inset * 0.8f)
        // the side below the windows, a pale stripe, the windows, and the beam over them
        val inn = ol(0.055f)
        g.paint(Color.WHITE, 1f).surface(0.65f).ring(ol(0f), inn, 0.11f, 0.27f)
        g.paint(Pal.hex("#f6f3ea")).ring(ol(-0.004f), inn, 0.215f, 0.24f)
        g.paint(pane).surface(0.95f, 0.15f).ring(ol(0.012f), inn, 0.27f, 0.42f)
        g.paint(Color.WHITE, 1f).surface(0.6f).ring(ol(0f), inn, 0.42f, 0.455f)
        // posts between the windows
        val posts = len * 2
        for (i in 0..posts) { val y = -l / 2 + 0.2f + (l - 0.55f) * i / posts
            for (sx in intArrayOf(-1, 1)) g.box(sx * (w / 2 - 0.016f), y, 0.26f, 0.034f, 0.05f, 0.17f, 0f, 0f, 0) }
        // the front: a wide pane, lights, a bumper and mirrors; red lights at the back
        g.paint(Pal.hex("#a9d8f2")).surface(0.98f, 0.1f).box(0f, l / 2 - 0.02f, 0.255f, w - 0.2f, 0.06f, 0.17f, 0.02f, 0.01f, 1)
        g.paint(Pal.hex("#fff6cf")).surface(0.8f, 0f, 0f, 0.5f)
        for (sx in intArrayOf(-1, 1)) g.box(sx * 0.26f, l / 2 - 0.005f, 0.135f, 0.13f, 0.04f, 0.06f, 0.015f, 0.008f, 1)
        g.paint(Pal.hex("#e8323c")).surface(0.8f, 0f, 0f, 0.3f)
        for (sx in intArrayOf(-1, 1)) g.box(sx * 0.29f, -l / 2 + 0.005f, 0.15f, 0.1f, 0.04f, 0.06f, 0.015f, 0.008f, 1)
        g.paint(black).surface(0.4f)
        g.box(0f, l / 2 - 0.02f, 0.075f, w - 0.16f, 0.1f, 0.045f, 0.03f, 0.01f, 1); g.box(0f, -l / 2 + 0.02f, 0.075f, w - 0.16f, 0.1f, 0.045f, 0.03f, 0.01f, 1)
        for (sx in intArrayOf(-1, 1)) g.box(sx * (w / 2 + 0.025f), l / 2 - 0.2f, 0.30f, 0.05f, 0.035f, 0.09f, 0.01f, 0.008f, 1)
        g.keep()
    }

    /** The inside, which is only seen when the roof is off: the floor and the seats. */
    private fun cabin(len: Int, seats: Int): Mesh = cabins.getOrPut(len * 100 + seats) {
        val l = len - 0.10f; val w = 0.84f; val r = 0.17f
        val g = Geo()
        val inn = Geo.round(0f, 0f, w - 0.11f, l - 0.11f, r - 0.044f)
        g.paint(Pal.hex("#8d8d96"), 1f).surface(0.15f).flat(inn, 0.13f)
        for (s in 0 until seats) {
            val (x, y) = seat(len, seats, s)
            g.paint(Pal.hex("#c9ced8")).surface(0.3f).box(x, y, 0.13f, 0.25f, 0.24f, 0.07f, 0.05f, 0.02f, 2)
            g.box(x, y - 0.12f, 0.13f, 0.25f, 0.055f, 0.25f, 0.02f, 0.015f, 1)
        }
        g.keep()
    }

    private fun roof(len: Int): Mesh = roofs.getOrPut(len) {
        val l = len - 0.10f; val w = 0.84f
        val g = Geo()
        g.paint(Color.WHITE, 1f).surface(0.7f).box(0f, 0f, 0.45f, w + 0.01f, l + 0.01f, 0.085f, 0.175f, 0.06f, 4, bottom = true)
        // a lighter field with the arrow, and a hatch behind it
        g.paint(Pal.hex("#e9e9ee"), 1f).surface(0.4f).box(0f, 0.02f, 0.53f, w - 0.26f, l - 0.42f, 0.012f, 0.1f, 0.008f, 1)
        g.paint(Pal.WHITE).surface(0.3f, 0f, 0f, 0.25f)
        g.put(0f, 0f, 0f).arrow(0.72f, 0.5445f).home()
        if (len > 2) for (sy in intArrayOf(-1, 1)) { g.paint(Pal.hex("#d9d9de"), 1f).surface(0.5f).box(0f, sy * (l / 2 - 0.42f), 0.54f, 0.3f, 0.26f, 0.045f, 0.05f, 0.02f, 2)
            g.paint(dark).surface(0.3f); for (k in -1..1) g.box(k * 0.075f, sy * (l / 2 - 0.42f), 0.58f, 0.03f, 0.17f, 0.008f, 0f, 0f, 0) }
        g.keep()
    }

    /** Where a seat is: the first ones at the front. */
    fun seat(len: Int, seats: Int, s: Int): Pair<Float, Float> {
        val rows = (seats + 1) / 2
        val room = len - 0.10f - 0.42f
        return Pair(if (s % 2 == 0) -0.18f else 0.18f, room / 2 - 0.10f - room * (s / 2 + 0.35f) / rows + 0.02f)
    }

    /** One rounded body from top to foot, radius 1 and 3.4 high, with a paler belt. */
    private val pill: Mesh = Geo().run {
        paint(Color.WHITE, 1f).surface(0.8f)
        val p = ArrayList<Float>()
        for (i in 0..3) { val a = -PI / 2 + PI / 2 * i / 3; p.add((cos(a) * 1.0).toFloat()); p.add((0.85 + sin(a) * 0.85).toFloat()) }
        for (i in 0..5) { val a = PI / 2 * i / 5; p.add((cos(a) * 1.0).toFloat()); p.add((2.4 + sin(a)).toFloat()) }
        lathe(p.toFloatArray(), 16)
        paint(Pal.hex("#fdfdfd"), 0.25f).surface(0.6f)
        lathe(floatArrayOf(1f, 1.37f, 1.035f, 1.42f, 1.035f, 1.72f, 1f, 1.77f), 16)
        keep()
    }
    fun pill(s: Solid, x: Float, y: Float, z: Float, r: Float, c: Color, squash: Float = 1f) =
        s.draw(pill, m.idt().translate(x, -y, z).scale(r / kotlin.math.sqrt(squash), r / kotlin.math.sqrt(squash), r * squash), c)

    /**
     * A bus with its middle at the design point (x, y), turned `turn` degrees to the left of "up", `u` design units to the cell. `open`: how far the roof is
     * off (0..1). `lean` tips it a little forward and back.
     */
    fun bus(s: Solid, x: Float, y: Float, u: Float, turn: Float, len: Int, seats: Int, c: Color, taken: Int, open: Float, glow: Float = 0f, lean: Float = 0f, late: Float = 1f, up: Float = 0f) {
        m.idt().translate(x, -y, up).rotate(Vector3.Z, turn).rotate(Vector3.X, lean).scale(u, u, u)
        val shut = open < 0.02f
        s.draw(body(len, seats), m, c, glow = glow, cast = if (shut) hull(len) else null)
        if (!shut) s.draw(cabin(len, seats), m, c, glow = glow)
        val base = Matrix4(m)
        if (open < 0.99f) s.draw(roof(len), m.translate(0f, 0f, open * 0.9f), c, alpha = if (open < 0.02f) 1f else 1f - open, glow = glow, shadow = !shut)
        for (i in 0 until taken) {
            val (sx, sy) = seat(len, seats, i)
            val k = if (i == taken - 1) late else 1f
            s.draw(pill, m.set(base).translate(sx, sy, 0.19f).scale(0.115f, 0.115f, 0.115f * k), c)
        }
    }

    // ---------- the ground ----------
    private var ground: Mesh? = null
    private var key = ""
    fun ground(s: Solid, id: String, build: Geo.() -> Unit) {
        if (id != key) { ground?.dispose(); ground = Geo().apply(build).mesh(); key = id }
        s.draw(ground!!, m.idt(), Pal.WHITE, shadow = false, flat = true)
    }
    private var pads = HashMap<String, Mesh>()
    fun pad(s: Solid, x: Float, y: Float, w: Float, h: Float, c: Color, glow: Float) {
        val g = pads.getOrPut("$w $h") { Geo().run {
            paint(Pal.hex("#e9e4d6")).surface(0.2f).box(0f, 0f, 0f, w, h, 2.5f, 14f, 1f, 1)
            paint(Color.WHITE, 1f).box(0f, 0f, 0f, w - 9f, h - 9f, 3f, 11f, 0.5f, 1)
            keep() } }
        s.draw(g, m.idt().translate(x, -y, 0f), c, glow = glow, shadow = false, flat = true)
    }
}
