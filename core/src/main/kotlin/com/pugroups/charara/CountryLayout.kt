package com.pugroups.charara

import com.pugroups.charara.logic.Rng
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** A landmark standing with its base point at (x, y), drawn at scale s. */
internal class Placed(val kind: String, val x: Float, val y: Float, val s: Float) {
    private val b = LandmarkBounds.of(kind)
    val left get() = x + b[0] * s
    val right get() = x + b[1] * s
    val top get() = y + b[2] * s
    val bottom get() = y + b[3] * s
}

internal class PropAt(val kind: Int, val x: Float, val y: Float, val s: Float, val seed: Int)

/** A bridge: centre, unit direction of the road, length of the deck. */
internal class Bridge(val x: Float, val y: Float, val tx: Float, val ty: Float, val len: Float)

/** A boat's home place; `river` boats stay on the river. kind: see `Theme.boat`. */
internal class BoatAt(val x: Float, val y: Float, val s: Float, val phase: Float, val kind: Int, val river: Boolean)

internal class CloudAt(val x: Float, val y: Float, val s: Float, val speed: Float)

/**
 * Where everything is on one country's map: the levels along a winding road, the river and its bridge, the landmarks, the
 * trees, the boats and the little clouds. It only does geometry (no drawing), from the country's `Theme` and a seed, so
 * the same map comes out every time. The map is `W` wide; level 1 is at the bottom, by the sea, and the last level, with
 * its trophy, is at the top in front of the country's best-known building.
 */
internal class CountryLayout(val th: Theme, val n: Int) {
    val h = TOP + (n - 1) * STEP + BOTTOM
    val shoreY = h - SEA_H
    val nodes: Array<FloatArray>
    var trailX = FloatArray(0); private set
    var trailY = FloatArray(0); private set
    /** True where the road is on a bridge (no road is drawn there). */
    var onBridge = BooleanArray(0); private set
    val nodeAt = IntArray(n)
    val bridges = ArrayList<Bridge>()
    val landmarks = ArrayList<Placed>()
    /** Buildings that wait to be restored: kind -> the stages done (absent = drawn whole). */
    var ruins: Map<String, Int> = emptyMap()
    val topLandmark: Placed
    val props = ArrayList<PropAt>()
    val seaBoats = ArrayList<BoatAt>()
    val riverBoats = ArrayList<BoatAt>()
    val clouds = ArrayList<CloudAt>()
    val riverY0: Float
    private val rng = Rng(th.seed * 31 + n)

    init {
        nodes = Array(n) { i ->
            val jit = ((rng.next() - 0.5) * 22.0).toFloat()
            val x = (W / 2f + AMP * sin(th.phase + i * 0.82f) + jit).coerceIn(130f, W - 130f)
            floatArrayOf(x, h - BOTTOM - i * STEP)
        }
        val rv = th.river
        // the themes say "after level k" for a country of REF_LEVELS levels: a longer road keeps the river in the same place along it
        riverY0 = if (rv != null) nodes[(rv.afterNode * n / REF_LEVELS).coerceIn(0, n - 2)][1] - 62f else -1000f
        route()
        val top = Placed(th.top, nodes[n - 1][0].coerceIn(-LandmarkBounds.of(th.top)[0], W + LandmarkBounds.of(th.top)[0]), nodes[n - 1][1] - 70f, 1f)
        topLandmark = top
        placeLandmarks()
        scatterProps()
        placeBoats()
        placeClouds()
    }

    fun shore(x: Float): Float = shoreY + 14f * sin(x * 0.016f + th.phase) + 9f * sin(x * 0.043f + th.phase * 1.3f)

    /** The middle line of the river at x (only when the map has one). */
    fun riverY(x: Float): Float = riverY0 + (th.river?.amp ?: 0f) * sin(x * 0.011f + (th.river?.phase ?: 0f))

    val hasRiver get() = th.river != null

    // ---------- the road ----------
    private fun route() {
        val pts = ArrayList<FloatArray>()
        pts.add(floatArrayOf(nodes[0][0], nodes[0][1] + 150f))
        for (nd in nodes) pts.add(nd)
        pts.add(floatArrayOf(nodes[n - 1][0], nodes[n - 1][1] - 52f))
        val xs = ArrayList<Float>(); val ys = ArrayList<Float>()
        for (i in 0 until pts.size - 1) {
            val p0 = pts[max(i - 1, 0)]; val p1 = pts[i]; val p2 = pts[i + 1]; val p3 = pts[min(i + 2, pts.size - 1)]
            val m = max(2, ceil(hypot(p2[0] - p1[0], p2[1] - p1[1]) / 5f).toInt())
            for (k in 0 until m) {
                val t = k / m.toFloat(); val t2 = t * t; val t3 = t2 * t
                xs.add(0.5f * (2f * p1[0] + (-p0[0] + p2[0]) * t + (2f * p0[0] - 5f * p1[0] + 4f * p2[0] - p3[0]) * t2 + (-p0[0] + 3f * p1[0] - 3f * p2[0] + p3[0]) * t3))
                ys.add(0.5f * (2f * p1[1] + (-p0[1] + p2[1]) * t + (2f * p0[1] - 5f * p1[1] + 4f * p2[1] - p3[1]) * t2 + (-p0[1] + 3f * p1[1] - 3f * p2[1] + p3[1]) * t3))
            }
        }
        xs.add(pts.last()[0]); ys.add(pts.last()[1])
        trailX = xs.toFloatArray(); trailY = ys.toFloatArray()
        onBridge = BooleanArray(trailX.size)
        for (i in 0 until n) {
            var best = 0; var bd = 1e9f
            for (k in trailX.indices) { val d = hypot(trailX[k] - nodes[i][0], trailY[k] - nodes[i][1]); if (d < bd) { bd = d; best = k } }
            nodeAt[i] = best
        }
        val rv = th.river
        if (rv != null) {
            var a = -1
            for (k in trailX.indices) {
                val inside = abs(trailY[k] - riverY(trailX[k])) < rv.width / 2f + 4f
                if (inside && a < 0) a = k
                if ((!inside || k == trailX.size - 1) && a >= 0) {
                    val b = k - 1
                    val tx = trailX[b] - trailX[a]; val ty = trailY[b] - trailY[a]
                    val l = max(1f, hypot(tx, ty))
                    bridges.add(Bridge((trailX[a] + trailX[b]) / 2f, (trailY[a] + trailY[b]) / 2f, tx / l, ty / l, l + 34f))
                    for (q in max(0, a - 3)..min(trailX.size - 1, b + 3)) onBridge[q] = true
                    a = -1
                }
            }
        }
    }

    /** The distance from (x, y) to the road. */
    fun roadDist(x: Float, y: Float): Float {
        var d = 1e9f
        var k = 0
        while (k < trailX.size) { val dx = trailX[k] - x; val dy = trailY[k] - y; val q = dx * dx + dy * dy; if (q < d) d = q; k += 2 }
        return sqrt(d)
    }

    // ---------- the landmarks ----------
    /** The theme's landmarks; on a long road each one that is not on the coast is seen a second time further along, smaller, on the other side. */
    private fun specsFor(): List<LmSpec> {
        if (n < LONG_ROAD) return th.landmarks
        if (n >= VERY_LONG_ROAD) {
            // places along the way, the landmarks in turn; the first of each is the biggest, the wide ones are drawn smaller to leave the road free
            val mids = th.landmarks.filter { !it.coast }
            val places = if (mids.size == 1) 4 else 7
            return th.landmarks.filter { it.coast } + (0 until places).map { i ->
                val kind = mids[i % mids.size].kind
                val wide = LandmarkBounds.of(kind).let { it[1] - it[0] }
                val s = if (i < mids.size) min(1f, 350f / wide) else min(0.84f, 300f / wide)
                LmSpec(kind, 0.08f + 0.77f * i / (places - 1), if (i % 2 == 0) mids[0].side else -mids[0].side, false, s)
            }
        }
        val more = th.landmarks.filter { !it.coast }.map {
            val t2 = if (it.t < 0.5f) it.t + 0.27f else it.t - 0.21f
            LmSpec(it.kind, t2.coerceIn(0.08f, 0.88f), -it.side, false, 0.86f)
        }
        return th.landmarks + more
    }

    private fun placeLandmarks() {
        val rv = th.river
        val m = trailX.size
        for (sp in specsFor()) {
            val b = LandmarkBounds.of(sp.kind)
            if (sp.coast) {
                // on the shore, on the side away from the pier
                val x = if (nodes[0][0] < W / 2f) min(W - b[1] - 24f, 520f) else max(-b[0] + 24f, 200f)
                landmarks.add(Placed(sp.kind, x, shore(x) + 2f, 1f))
                continue
            }
            var best: Placed? = null; var bestScore = 1e9f
            val t0 = sp.t
            var t = 0.05f
            while (t <= 0.92f) {
                val k = (t * (m - 1)).toInt()
                val px = trailX[k]; val py = trailY[k]
                val wantX = px + sp.side * (70f + (if (sp.side > 0) -b[0] else b[1]))
                var cx = -b[0] + 8f
                while (cx <= W - b[1] - 8f) {
                    val cand = Placed(sp.kind, cx, py - 44f, sp.scale)
                    val score = collide(cand, rv) + 90f * abs(t - t0) + 0.03f * abs(cx - wantX) + (if ((cx - px) * sp.side < 0f) 10f else 0f)
                    if (score < bestScore) { bestScore = score; best = cand }
                    cx += 24f
                }
                t += 0.01f
            }
            landmarks.add(best ?: Placed(sp.kind, W / 2f, nodes[n / 2][1] - 60f, 1f))
        }
    }

    /** How badly a landmark stands in the way of the road, the levels, the river, the other landmarks. 0 is perfect. */
    private fun collide(c: Placed, rv: RiverSpec?): Float {
        var score = 0f
        val bandTop = c.y - 96f; val bandBottom = c.y + 16f
        val coreL = c.x - (c.x - c.left) * 0.32f; val coreR = c.x + (c.right - c.x) * 0.32f
        var k = 0
        while (k < trailX.size) {
            val x = trailX[k]; val y = trailY[k]
            if (y in bandTop..bandBottom && x in (c.left - 34f)..(c.right + 34f)) score += 3f
            else if (y in (c.top - 6f)..bandTop && x in (coreL - 30f)..(coreR + 30f)) score += 3f
            k += 3
        }
        for (nd in nodes) {
            if (nd[0] in (c.left - 52f)..(c.right + 52f) && nd[1] in (c.top - 40f)..(c.bottom + 52f)) score += 90f
        }
        if (rv != null) {
            var x = c.left
            while (x <= c.right) {
                val ry = riverY(x)
                if (ry + rv.width / 2f + 14f > c.top && ry - rv.width / 2f - 14f < c.bottom) score += if (ry in (c.y - 80f)..(c.y + 40f)) 14f else 5f
                x += 20f
            }
        }
        for (o in landmarks) if (c.left < o.right + 16f && c.right > o.left - 16f && c.top < o.bottom + 8f && c.bottom > o.top - 8f) score += 400f
        if (c.left < topLandmark.right + 10f && c.right > topLandmark.left - 10f && c.bottom > topLandmark.top && c.top < topLandmark.bottom + 120f) score += 400f
        if (c.bottom > shoreY - 100f) score += 300f
        return score
    }

    // ---------- the small things on the ground ----------
    private fun scatterProps() {
        val total = th.props.sumOf { it.w }
        fun pick(): Int { var r = rng.int(total); for (p in th.props) { if (r < p.w) return p.kind; r -= p.w }; return th.props[0].kind }
        val rv = th.river
        val lands = landmarks + topLandmark
        var tries = 0
        val cap = min(520, 120 * n / REF_LEVELS)
        while (props.size < cap && tries < cap * 15) {
            tries++
            val x = 22f + rng.next().toFloat() * (W - 44f)
            val y = HORIZON + 40f + rng.next().toFloat() * (shoreY - 40f - HORIZON - 40f)
            val kind = pick()
            val big = kind == Props.HOUSES || kind == Props.MUD
            val need = if (big) 74f else 42f
            if (roadDist(x, y) < (if (big) 84f else 58f)) continue
            var bad = false
            for (nd in nodes) if (hypot(nd[0] - x, nd[1] - y) < 92f) { bad = true; break }
            if (bad) continue
            for (l in lands) if (x > l.left - 40f && x < l.right + 40f && y > l.top - 30f && y < l.bottom + 46f) { bad = true; break }
            if (bad) continue
            if (rv != null && abs(y - riverY(x)) < rv.width / 2f + (if (big) 64f else 34f)) continue
            for (p in props) if (hypot(p.x - x, p.y - y) < need) { bad = true; break }
            if (bad) continue
            val depth = (y - HORIZON) / (shoreY - HORIZON)
            val s = (0.7f + 0.42f * depth) * (0.88f + 0.28f * rng.next().toFloat())
            props.add(PropAt(kind, x, y, s, rng.int(1000)))
        }
        // reeds and palms along the river banks
        if (rv != null) {
            var x = 10f
            while (x < W) {
                for (side in intArrayOf(-1, 1)) {
                    val y = riverY(x) + side * (rv.width / 2f + 6f)
                    if (rng.next() < 0.55 && roadDist(x, y) > 54f) props.add(PropAt(Props.REEDS, x, y + (if (side > 0) 14f else 0f), 0.9f, rng.int(1000)))
                }
                x += 34f
            }
        }
        props.sortBy { it.y }
    }

    // ---------- boats and clouds ----------
    private fun placeBoats() {
        val x0 = nodes[0][0]
        var k = 0
        while (seaBoats.size < 2 && k < 40) {
            k++
            val x = 90f + rng.next().toFloat() * (W - 180f)
            val y = shoreY + 80f + rng.next().toFloat() * (SEA_H - 150f)
            if (abs(x - x0) < 120f && y < shoreY + 220f) continue
            if (seaBoats.any { hypot(it.x - x, it.y - y) < 190f }) continue
            seaBoats.add(BoatAt(x, y, 0.9f + 0.25f * rng.next().toFloat(), rng.next().toFloat() * 6.28f, th.boat, false))
        }
        val rv = th.river
        if (rv != null) {
            val bx = if (bridges.isEmpty()) W / 2f else bridges[0].x
            var q = 0
            while (riverBoats.size < 2 && q < 40) {
                q++
                val x = 90f + rng.next().toFloat() * (W - 180f)
                if (abs(x - bx) < 130f) continue
                if (riverBoats.any { abs(it.x - x) < 200f }) continue
                riverBoats.add(BoatAt(x, riverY(x), 0.62f + 0.12f * rng.next().toFloat(), rng.next().toFloat() * 6.28f, if (th.boat == 2) 2 else 1, true))
            }
        }
    }

    private fun placeClouds() {
        val cnt = max(7, 7 * n / REF_LEVELS)
        for (i in 0 until cnt) {
            val y = 90f + (h - 260f) * (i + 0.2f + 0.6f * rng.next().toFloat()) / cnt
            val x = rng.next().toFloat() * (W + 200f) - 100f
            val dir = if (rng.next() < 0.7) 1f else -1f
            clouds.add(CloudAt(x, y, 0.62f + 0.3f * rng.next().toFloat(), dir * (5f + 7f * rng.next().toFloat())))
        }
    }

    companion object {
        const val W = 720f
        /** The number of levels the themes were drawn for (the river's place, how many trees and clouds), and from where a road counts as long. */
        const val REF_LEVELS = 14
        const val LONG_ROAD = 20
        const val VERY_LONG_ROAD = 60
        const val STEP = 156f
        const val TOP = 420f
        const val BOTTOM = 470f
        const val HORIZON = 300f
        const val SEA_H = 340f
        const val AMP = 150f
    }
}
