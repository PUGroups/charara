package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Mesh
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.Vector3
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The solid look of the colour-sorting boards: glass tubes with water that stays level when they are tipped, and nuts that turn on their bolts. */
internal class StackSolid(private val ui: Ui, private val single: Boolean, private val cap: Int) {
    private val meshes = ArrayList<Mesh>()
    private fun Geo.keep(): Mesh = mesh().also { meshes.add(it) }
    private val m = Matrix4()
    private val up = Vector3()

    fun dispose() { for (x in meshes) x.dispose(); flow.dispose() }

    // ---------- nuts ----------
    // a nut of corner radius 1; the bolt stands on z = 0
    private val nuts: List<Mesh> = if (!single) emptyList() else (1..10).map { kind ->
        val g = Geo()
        g.paint(Color.WHITE, 1f).surface(0.62f)
        g.nut(Geo.split(Geo.poly(6, 1f), 5), HOLE, 0f, NUT * 0.985f, 0.075f)
        // its sign, raised on every side
        g.paint(Pal.hex("#8c8c8c"), 1f).surface(0.5f)
        for (side in 0 until 6) {
            g.put(Matrix4().setToRotation(Vector3.Z, side * 60f).translate(0f, -0.866f, NUT * 0.5f).rotate(Vector3.X, 90f))
            sign(g, kind, NUT * 0.27f)
        }
        g.home()
        g.keep()
    }

    private fun sign(g: Geo, kind: Int, r: Float) {
        val t = 0.03f
        fun block(x: Float, y: Float, w: Float, h: Float, round: Float) { g.box(x, y, -0.01f, w, h, t, round, 0.012f, 1) }
        when (kind) {
            1 -> g.slab(Geo.poly(18, r), -0.01f, t, 0.012f, 1)
            2 -> g.nut(Geo.poly(20, r * 1.1f), r * 0.55f, -0.01f, t, 0.01f, 1)
            3 -> g.slab(floatArrayOf(r, 0f, 0f, r * 1.2f, -r, 0f, 0f, -r * 1.2f), -0.01f, t, 0.012f, 1)
            4 -> g.slab(floatArrayOf(r * 1.1f, -r * 0.8f, 0f, r * 1.1f, -r * 1.1f, -r * 0.8f), -0.01f, t, 0.012f, 1)
            5 -> { block(0f, 0f, r * 0.7f, r * 2.1f, 0.03f); block(0f, 0f, r * 2.1f, r * 0.7f, 0.03f) }
            6 -> { val p = FloatArray(20); for (i in 0 until 10) { val a = PI / 2 + PI * i / 5; val q = if (i % 2 == 0) r * 1.25f else r * 0.56f; p[2 * i] = (cos(a) * q).toFloat(); p[2 * i + 1] = (sin(a) * q).toFloat() }
                g.slab(p, -0.01f, t, 0f, 0) }
            7 -> { block(0f, r * 0.5f, r * 2f, r * 0.55f, r * 0.27f); block(0f, -r * 0.5f, r * 2f, r * 0.55f, r * 0.27f) }
            8 -> for (i in -1..1) g.slab(Geo.poly(12, r * 0.36f).also { p -> for (k in 0 until 12) p[2 * k] += i * r * 0.85f }, -0.01f, t, 0.01f, 1)
            9 -> block(0f, 0f, r * 1.75f, r * 1.75f, r * 0.25f)
            else -> { val p = FloatArray(48); for (i in 0 until 24) { val a = 2 * PI * i / 24; val s = sin(a)
                p[2 * i] = (16 * s * s * s * r / 15).toFloat(); p[2 * i + 1] = ((13 * cos(a) - 5 * cos(2 * a) - 2 * cos(3 * a) - cos(4 * a) + 1.5) * r / 15).toFloat() }
                // the heart's outline runs the other way round
                val q = FloatArray(48); for (i in 0 until 24) { q[2 * i] = p[46 - 2 * i]; q[2 * i + 1] = p[47 - 2 * i] }
                g.slab(q, -0.01f, t, 0f, 0) }
        }
    }

    private val bolt: Mesh? = if (!single) null else Geo().run {
        paint(Pal.hex("#e3e6ea"), 1f).surface(0.55f, 0.35f)
        lathe(floatArrayOf(0f, -0.2f, 1.08f, -0.2f, 1.14f, -0.16f, 1.16f, -0.1f, 1.14f, -0.04f, 1.08f, 0f, ROD, 0f), 40)
        val p = ArrayList<Float>()
        val top = cap * NUT + 0.30f
        paint(Pal.hex("#d5d9de"), 1f).surface(0.6f, 0.55f)
        var z = 0f
        while (z < top - 0.24f) { p.add(ROD); p.add(z); p.add(ROD); p.add(z + 0.055f); p.add(ROD * 0.88f); p.add(z + 0.075f); p.add(ROD * 0.88f); p.add(z + 0.10f); z += 0.12f }
        for (i in 0..5) { val a = PI / 2 * i / 5; p.add((ROD * (0.72 + 0.28 * cos(a))).toFloat() * (if (i == 5) 1f else 1f)); p.add((z + 0.12 * sin(a)).toFloat()) }
        p.add(0f); p.add(z + 0.12f)
        lathe(p.toFloatArray(), 24)
        keep()
    }

    /** Turns the shapes so that they stand on the screen, seen from `PITCH` degrees above. */
    private fun stand(x: Float, y: Float, s: Float, pitch: Float): Matrix4 = m.idt().translate(x, -y, 0f).rotate(Vector3.X, -(90f - pitch)).scale(s, s, s)

    /** The y of the screen for the height `h` (in design units) over a foot at `foot`. */
    fun rise(foot: Float, h: Float) = foot - h * cos(Math.toRadians(PITCH.toDouble())).toFloat()

    class Nut(val c: Int, val h: Float, val turn: Float, val x: Float = 0f)

    fun drawBolt(s: Solid, x: Float, foot: Float, r: Float, list: List<Nut>, glow: Float) {
        s.draw(bolt!!, stand(x, foot, r, PITCH), Pal.WHITE, glow = glow)
        for (n in list) nut(s, x + n.x, foot, r, n.c, n.h, n.turn, glow * 0.4f)
    }
    fun nut(s: Solid, x: Float, foot: Float, r: Float, c: Int, h: Float, turn: Float, glow: Float = 0f) {
        s.draw(nuts[c - 1], stand(x, foot, r, PITCH).translate(0f, 0f, h / r).rotate(Vector3.Z, turn), StackArt.COLORS[c], glow = glow)
    }

    // ---------- tubes ----------
    // radius 1, the inside starts at z = 0 and is `deep` high
    val deep = cap * UNIT + 0.55f
    private val glass: Mesh? = if (single) null else Geo().run {
        paint(Color.WHITE, 1f).surface(0.95f)
        val p = ArrayList<Float>()
        for (i in 0..8) { val a = PI / 2 * i / 8; p.add((1.08 * sin(a)).toFloat()); p.add((0.62 - 0.72 * cos(a)).toFloat()) }
        p.add(1.08f); p.add(deep - 0.12f)
        for (i in 0..6) { val a = -PI / 2 + PI * i / 6; p.add((1.10 + 0.10 * cos(a)).toFloat()); p.add((deep + 0.02 + 0.10 * sin(a)).toFloat()) }
        p.add(0.98f); p.add(deep + 0.12f); p.add(0.97f); p.add(deep - 0.1f)
        lathe(p.toFloatArray(), 36)
        keep()
    }
    private val rim: Mesh? = if (single) null else Geo().run {
        paint(Pal.hex("#dfeaf5"), 1f).surface(0.9f, 0.25f)
        val xs = FloatArray(36) { cos(2 * PI * it / 36).toFloat() * 1.09f }; val ys = FloatArray(36) { sin(2 * PI * it / 36).toFloat() * 1.09f }
        tube(xs, ys, FloatArray(36) { deep }, 36, 0.085f, 8, closed = true)
        keep()
    }
    private val inside: Mesh? = if (single) null else Geo().run {
        val p = ArrayList<Float>()
        for (i in 0..8) { val a = PI / 2 * i / 8; p.add((0.96 * sin(a)).toFloat()); p.add((0.58 - 0.58 * cos(a)).toFloat()) }
        p.add(0.96f); p.add(deep); p.add(0f); p.add(deep)
        lathe(p.toFloatArray(), 32)
        keep()
    }
    private val cork: Mesh? = if (single) null else Geo().run {
        paint(Color.WHITE, 1f).surface(0.6f)
        lathe(floatArrayOf(0f, deep - 0.35f, 0.94f, deep - 0.35f, 0.94f, deep + 0.1f, 1.16f, deep + 0.1f, 1.2f, deep + 0.16f, 1.2f, deep + 0.42f, 1.14f, deep + 0.5f, 0f, deep + 0.54f), 32)
        keep()
    }
    private val drop: Mesh? = if (single) null else Geo().run { paint(Color.WHITE, 1f).surface(0.8f).ball(1f, seg = 10); keep() }
    private val flow = Live()

    /** The tube's own frame: its foot at (x, foot), leaning `lean` degrees to the right about the middle of its foot. */
    private fun frame(x: Float, foot: Float, r: Float, lean: Float, front: Float): Matrix4 =
        m.idt().translate(x, -foot, front).rotate(Vector3.X, -(90f - TILT)).rotate(Vector3.Y, lean).scale(r, r, r)

    // ---------- how the water lies ----------
    // the inside cut into small columns: how far from the middle, how high, and how much water each holds
    private val cellX: FloatArray; private val cellZ: FloatArray; private val cellV: FloatArray
    init {
        val x = ArrayList<Float>(); val z = ArrayList<Float>(); val v = ArrayList<Float>()
        if (!single) { val dz = 0.07f; val dx = 0.08f
            var h = dz / 2
            while (h < deep) {
                val wall = if (h < 0.58f) 0.96f * kotlin.math.sqrt(maxOf(0f, 1f - (1f - h / 0.58f) * (1f - h / 0.58f))) else 0.96f
                var a = -0.96f + dx / 2
                while (a < 0.96f) { if (kotlin.math.abs(a) < wall) { x.add(a); z.add(h); v.add(2f * kotlin.math.sqrt(wall * wall - a * a) * dx * dz) }; a += dx }
                h += dz
            }
        }
        cellX = x.toFloatArray(); cellZ = z.toFloatArray(); cellV = v.toFloatArray()
    }
    private val sumBelow = FloatArray(BINS + 1)

    /** The water in a tube that stands upright and is filled `h` high. */
    private fun volume(h: Float): Float { var s = 0f; for (i in cellZ.indices) if (cellZ[i] < h) s += cellV[i] * 1f else if (cellZ[i] < h + 0.07f) s += cellV[i] * ((h + 0.035f - cellZ[i]) / 0.07f).coerceIn(0f, 1f); return s }

    /** Prepares [level] for a tube that leans by `deg` (either side is alike). */
    private fun lie(deg: Float) {
        val a = Math.toRadians(kotlin.math.abs(deg).toDouble()); val c = cos(a).toFloat(); val s = sin(a).toFloat()
        java.util.Arrays.fill(sumBelow, 0f)
        for (i in cellX.indices) sumBelow[1 + ((cellZ[i] * c - cellX[i] * s - LOW) / (HIGH - LOW) * BINS).toInt().coerceIn(0, BINS - 1)] += cellV[i]
        for (i in 1..BINS) sumBelow[i] += sumBelow[i - 1]
    }
    /** How high over the middle of the foot the water stands that fills the volume `v`. */
    private fun level(v: Float): Float {
        if (v <= 0f) return LOW
        var i = 1
        while (i < BINS && sumBelow[i] < v) i++
        val d = sumBelow[i] - sumBelow[i - 1]
        return LOW + (HIGH - LOW) * (i - 1 + (if (d < 1e-6f) 1f else ((v - sumBelow[i - 1]) / d).coerceIn(0f, 1f))) / BINS
    }

    /** How far a tube that is filled `h` high must lean for its water to run over the lip. */
    fun spill(h: Float): Float {
        val v = volume(h)
        var lo = 0f; var hi = 100f
        repeat(11) {
            val g = (lo + hi) / 2f
            val a = Math.toRadians(g.toDouble())
            lie(g)
            if (v > 0.02f && level(v) >= deep * cos(a).toFloat() - 0.96f * sin(a).toFloat()) hi = g else lo = g
        }
        return hi
    }

    /** `levels`: the layers, bottom first; `slosh` tips the surface (degrees). */
    fun tube(s: Solid, x: Float, foot: Float, r: Float, layers: List<Layer>, lean: Float, slosh: Float, done: Color?, glow: Color?, front: Float = 0f) {
        val f = frame(x, foot, r, lean, front)
        // "up" for the water: the screen's up, seen from a little above
        val a = Math.toRadians(slosh.toDouble()); val p = Math.toRadians(TILT.toDouble())
        up.set(sin(a).toFloat(), (cos(p) * cos(a)).toFloat(), sin(p).toFloat()).nor()
        val tipped = kotlin.math.abs(lean) > 0.3f
        if (tipped) lie(lean)
        var h = 0f
        var from = -9f
        val top = layers.indexOfLast { it.u > 0.001f }
        for ((i, l) in layers.withIndex()) {
            if (l.u <= 0.001f) continue
            h += l.u * UNIT + (if (i == 0) BASE else 0f)
            // a leaning tube: the same water, wherever it now lies
            val to = if (tipped) level(volume(h)) else h
            s.liquid(inside!!, f, StackArt.COLORS[l.c], from, to, up, i == top)
            from = to
        }
        if (done != null) s.draw(cork!!, f, done)
        s.glass(glass!!, f, if (glow != null) mix(GLASS, glow, 0.7f) else GLASS, if (glow != null) 1.5f else 1f)
        s.draw(rim!!, f, if (glow != null) glow else RIM)
    }

    /** Where the lip of a tube is that leans by `lean`: on the side it leans to. */
    fun lip(x: Float, foot: Float, r: Float, lean: Float, out: FloatArray) {
        val a = Math.toRadians(kotlin.math.abs(lean).toDouble()); val side = if (lean >= 0f) 1f else -1f
        out[0] = x + side * r * (1.05 * cos(a) + deep * sin(a)).toFloat()
        out[1] = foot - r * (deep * cos(a) - 1.05 * sin(a)).toFloat() * COST
    }

    fun height(units: Float) = if (units <= 0f) 0f else units * UNIT + BASE

    /**
     * Water that runs over a lip at (x, y) towards `side` and falls to the height `bottom`. `first` and `last` are how long ago (in seconds) the first and the last
     * of it left the lip; `rate` is how much runs just now (0..1). It speeds up as it falls and grows thinner.
     */
    fun pour(s: Solid, x: Float, y: Float, side: Float, bottom: Float, r: Float, first: Float, last: Float, rate: Float, c: Color, front: Float, t: Float) {
        val down = falls(bottom - y, r)
        val a0 = maxOf(0f, last); val a1 = minOf(down, first)
        if (a1 <= a0 + 0.004f) return
        val n = 22
        val xs = FloatArray(n + 2); val ys = FloatArray(n + 2); val zs = FloatArray(n + 2); val rs = FloatArray(n + 2)
        var k = 0
        val wide = r * (0.12f + 0.16f * rate)
        // while it still runs it comes from inside, over the lip
        if (last <= 0f) { xs[k] = x - side * r * 0.42f; ys[k] = -(y - r * 0.10f); rs[k] = wide * 0.55f; zs[k++] = front * 0.6f }
        for (i in 0..n) {
            val a = a0 + (a1 - a0) * i / n
            val d = G * r * a * a / 2f
            val sway = sin(t * 23f - a * 46f) * r * 0.018f * minOf(1f, d / r)
            xs[k] = x + side * SPEED * r * a + sway; ys[k] = -(y + d)
            zs[k] = front * 0.6f * (1f - a / down)
            // as much passes everywhere, so where it is faster it is thinner; its two ends are drops
            var w = wide / kotlin.math.sqrt(kotlin.math.sqrt(1f + d / (r * 0.35f))) * (1f + 0.07f * sin(t * 31f - a * 70f))
            if (last > 0f) w *= kotlin.math.sqrt(minOf(1f, i / 5f) * 0.9f + 0.1f)
            if (first < down) w *= 1f + 0.35f * maxOf(0f, 1f - (n - i) / 3f)
            rs[k++] = w
        }
        flow.geo.clear().paint(Color.WHITE, 1f).surface(0.85f).hose(xs, ys, zs, rs, k, 12)
        s.draw(flow.send(), NONE, c, shadow = false)
        // where it meets the water, drops jump up
        if (first >= down && last < down) for (i in 0 until 7) {
            val p = Geo.fract(t * 2.6f + i * 0.377f)
            val out = (Geo.fract(i * 0.618f) - 0.5f) * 1.15f * r
            val e = r * 0.055f * (1f - p * 0.6f) * (0.6f + 0.4f * rate)
            s.draw(drop!!, m.idt().translate(x + side * SPEED * r * down + out * p, -(bottom - (p - p * p) * r * (1.5f + 0.9f * Geo.fract(i * 0.37f))), r * 0.3f).scale(e, e, e), c, glow = 0.1f, shadow = false)
        }
    }
    /** How long water falls for the height `h`. */
    fun falls(h: Float, r: Float) = kotlin.math.sqrt(maxOf(0.01f, 2f * h / (G * r)))
    /** How far it gets away from the lip on its way. */
    fun reach(h: Float, r: Float) = SPEED * r * falls(h, r)

    companion object {
        private const val BINS = 260
        private const val LOW = -2f
        private const val HIGH = 9f
        private val COST = cos(Math.toRadians(17.0)).toFloat()
        /** How fast water falls and how fast it leaves the lip, in radii of a tube. */
        private const val G = 150f
        private const val SPEED = 1.7f
        private val NONE = Matrix4()
        /** How high a nut is, how wide its hole and the rod, for a corner radius of 1. */
        const val NUT = 1.12f
        private const val HOLE = 0.44f
        private const val ROD = 0.39f
        const val PITCH = 33f
        const val TILT = 17f
        /** The height of one unit of water for a tube of radius 1, and what fills the round foot. */
        const val UNIT = 1.42f
        const val BASE = 0.2f
        private val GLASS = Pal.hex("#c9e2f7")
        private val RIM = Pal.hex("#b9cfe4")
    }
}
