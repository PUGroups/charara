package com.pugroups.charara

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** An ellipse of land (or of grass on land). */
class Blob(val x: Float, val y: Float, val rx: Float, val ry: Float)

/** Something that stands on an island. `kind`: 0 palm, 1 round tree, 2 bush, 3 rock, 4 flowers, 5 reeds, 9 the landmark of the chapter. */
class Prop(val kind: Int, val x: Float, val y: Float, val s: Float, val seed: Int)

/** One island = one chapter = one room of the palace. */
class Island(val ch: Int, val blobs: List<Blob>, val grass: List<Blob>, val props: List<Prop>,
             val y0: Float, val y1: Float, val lx: Float, val ly: Float) {
    var signX = 0f
    var signY = 0f
}

class Cloud(val x: Float, val y: Float, val s: Float, val speed: Float, val seed: Int)
class Boat(val x: Float, val y: Float, val s: Float, val phase: Float, val dir: Float)
class Wave(val x: Float, val y: Float, val len: Float, val phase: Float)

/**
 * The shape of the level map: a winding route from the pier at the bottom (level 1) to the clouds at the top (level 32),
 * four islands (one per chapter) along it, with the sea, waves, clouds and boats around. Everything is made once from fixed
 * numbers (no randomness that changes between runs), so the map always looks the same.
 */
class MapLayout {
    val w = 720f
    val h = 3800f
    val nodes = Array(N) { FloatArray(2) }
    val nodeArc = FloatArray(N)

    // the route, one point every ~1.5 px
    private var rn = 0
    private var rx = FloatArray(4096)
    private var ry = FloatArray(4096)
    private var rs = FloatArray(4096)

    val islands = ArrayList<Island>()
    val waves = ArrayList<Wave>()
    val clouds = ArrayList<Cloud>()
    val boats = ArrayList<Boat>()
    val pier = FloatArray(2)

    /** The trail along the route (every 7 px of arc length): position, and whether it runs over land. */
    var trailX = FloatArray(0); private set
    var trailY = FloatArray(0); private set
    var trailLand = BooleanArray(0); private set

    /** The planks of the bridges: x, y and the unit normal (nx, ny) of the route there, 5 numbers each (the 5th is the plank's index). */
    var planks = FloatArray(0); private set

    /** For each sea gap between two islands: the arc range [from, to] of the route that crosses open water. */
    val gaps = ArrayList<FloatArray>()
    val routeLength: Float get() = rs[rn - 1]

    private class Rng(var s: Long) {
        fun next(): Float { s = (s * 6364136223846793005L + 1442695040888963407L); return ((s ushr 40) and 0xFFFFFF).toInt() / 16777216f }
        fun range(a: Float, b: Float) = a + (b - a) * next()
    }

    init {
        buildRoute()
        placeNodes()
        buildIslands()
        buildSea()
        placeSigns()
        buildTrail()
    }

    // ---------- the route ----------
    private fun routeX(y: Float): Float {
        val d = Y0 - y
        val x = 345f + 128f * sin(d * (2f * PI.toFloat() / 880f) + 0.35f) + 30f * sin(d * (2f * PI.toFloat() / 350f) + 1.7f)
        return x.coerceIn(168f, 552f)
    }

    private fun buildRoute() {
        var y = Y0
        var s = 0f
        var px = routeX(y)
        rn = 0
        while (y > 60f && rn < rx.size) {
            val x = routeX(y)
            if (rn > 0) s += hypot(x - px, 1.5f)
            rx[rn] = x; ry[rn] = y; rs[rn] = s
            rn++
            px = x
            y -= 1.5f
        }
    }

    /** The route point at arc length `s` (clamped to the ends). */
    fun at(s: Float, out: FloatArray) {
        val t = s.coerceIn(0f, rs[rn - 1])
        var lo = 0; var hi = rn - 1
        while (hi - lo > 1) { val m = (lo + hi) / 2; if (rs[m] <= t) lo = m else hi = m }
        val d = rs[hi] - rs[lo]
        val k = if (d <= 0f) 0f else (t - rs[lo]) / d
        out[0] = rx[lo] + (rx[hi] - rx[lo]) * k
        out[1] = ry[lo] + (ry[hi] - ry[lo]) * k
    }

    /** The unit direction of the route at arc `s` (pointing up the map). */
    fun dirAt(s: Float, out: FloatArray) {
        val a = FloatArray(2); val b = FloatArray(2)
        at(s - 6f, a); at(s + 6f, b)
        val dx = b[0] - a[0]; val dy = b[1] - a[1]
        val l = max(0.001f, hypot(dx, dy))
        out[0] = dx / l; out[1] = dy / l
    }

    /** Samples of the route for drawing a trail: every `step` of arc length between two arcs. */
    fun forEachPoint(from: Float, to: Float, step: Float, f: (Float, Float, Float) -> Unit) {
        val p = FloatArray(2)
        var s = from
        while (s <= to) { at(s, p); f(p[0], p[1], s); s += step }
    }

    private fun placeNodes() {
        val p = FloatArray(2)
        for (k in 0 until CH) for (j in 0 until PER) {
            val i = k * PER + j
            val s = k * (PER_ARC + GAP_ARC) + j * STEP
            nodeArc[i] = s
            at(s, p)
            nodes[i][0] = p[0]; nodes[i][1] = p[1]
        }
        at(-40f, p)
        pier[0] = nodes[0][0]; pier[1] = nodes[0][1]
        for (k in 0 until CH - 1) {
            val a = nodeArc[k * PER + PER - 1]
            val b = nodeArc[(k + 1) * PER]
            gaps.add(floatArrayOf(a + 52f, b - 52f))
        }
    }

    // ---------- the islands ----------
    private fun inside(blobs: List<Blob>, x: Float, y: Float, k: Float): Boolean {
        for (b in blobs) { val dx = (x - b.x) / (b.rx * k); val dy = (y - b.y) / (b.ry * k); if (dx * dx + dy * dy <= 1f) return true }
        return false
    }

    private fun routeDistance(x: Float, y: Float, from: Float, to: Float): Float {
        var best = 1e9f
        val p = FloatArray(2)
        var s = from
        while (s <= to) { at(s, p); best = min(best, hypot(p[0] - x, p[1] - y)); s += 8f }
        return best
    }

    private fun buildIslands() {
        for (k in 0 until CH) {
            val rng = Rng(1000L + k * 77)
            val a0 = k * (PER_ARC + GAP_ARC) - (if (k == 0) 120f else 70f)
            val a1 = k * (PER_ARC + GAP_ARC) + PER_ARC + (if (k == CH - 1) 110f else 70f)
            val blobs = ArrayList<Blob>()
            val p = FloatArray(2)
            var s = a0
            var n = 0
            while (s <= a1) {
                at(s, p)
                val end = s - a0 < 70f || a1 - s < 70f
                blobs.add(Blob(p[0] + rng.range(-26f, 26f), p[1] + rng.range(-8f, 8f), rng.range(122f, 160f), if (end) rng.range(54f, 66f) else rng.range(76f, 106f)))
                s += 52f; n++
            }
            // the landmark: the spot near the middle of the island that keeps clear of the route
            val mid = k * (PER_ARC + GAP_ARC) + PER_ARC / 2f
            at(mid, p)
            var lx = p[0]; var ly = p[1]
            var bestScore = -1e9f
            // the chapters alternate: the landmark of the first stands to the left, of the second to the right, and so on
            val wantLeft = k % 2 == 0
            var cy = p[1] - 190f
            while (cy <= p[1] + 190f) {
                var cx = 150f
                while (cx <= 575f) {
                    val d = routeDistance(cx, cy - 70f, a0 + 40f, a1 - 40f)
                    val d2 = routeDistance(cx - 110f, cy - 20f, a0 + 40f, a1 - 40f)
                    val d3 = routeDistance(cx + 110f, cy - 20f, a0 + 40f, a1 - 40f)
                    val d4 = routeDistance(cx, cy, a0 + 40f, a1 - 40f)
                    val dm = min(min(d, d4), min(d2, d3))
                    val side = if ((cx < 360f) == wantLeft) 0f else 80f
                    val score = dm - abs(cy - p[1]) * 0.35f - side
                    if (score > bestScore) { bestScore = score; lx = cx; ly = cy }
                    cx += 15f
                }
                cy += 15f
            }
            // land under the landmark
            blobs.add(Blob(lx, ly - 18f, 150f, 78f))
            blobs.add(Blob(lx - 92f, ly + 6f, 96f, 52f))
            blobs.add(Blob(lx + 92f, ly + 6f, 96f, 52f))
            blobs.add(Blob(lx, ly + 24f, 130f, 44f))
            // grass
            val grass = ArrayList<Blob>()
            grass.add(Blob(lx, ly + 8f, 150f, 46f))
            var tries = 0
            while (grass.size < 7 && tries < 200) {
                tries++
                val g = Blob(rng.range(100f, 620f), rng.range(p[1] - 330f, p[1] + 330f), rng.range(44f, 80f), rng.range(24f, 40f))
                if (inside(blobs, g.x, g.y, 0.62f) && inside(blobs, g.x - g.rx * 0.8f, g.y, 0.8f) && inside(blobs, g.x + g.rx * 0.8f, g.y, 0.8f)) grass.add(g)
            }
            // props
            val props = ArrayList<Prop>()
            tries = 0
            while (props.size < 20 && tries < 600) {
                tries++
                val x = rng.range(70f, 650f)
                val y = rng.range(p[1] - 360f, p[1] + 360f)
                if (!inside(blobs, x, y, 0.74f)) continue
                if (routeDistance(x, y, a0 + 30f, a1 - 30f) < 50f) continue
                if (abs(x - lx) < 150f && y < ly + 40f && y > ly - 200f) continue
                var near = false
                for (q in props) if (hypot(q.x - x, q.y - y) < 46f) near = true
                if (near) continue
                val r = rng.next()
                val kind = if (r < 0.34f) 0 else if (r < 0.50f) 1 else if (r < 0.68f) 2 else if (r < 0.80f) 3 else if (r < 0.92f) 4 else 5
                props.add(Prop(kind, x, y, rng.range(0.85f, 1.15f), (rng.next() * 1000f).toInt()))
            }
            props.add(Prop(9, lx, ly, 1f, k))
            props.sortBy { it.y }
            var y0 = 1e9f; var y1 = -1e9f
            for (b in blobs) { y0 = min(y0, b.y - b.ry - 60f); y1 = max(y1, b.y + b.ry + 70f) }
            y0 = min(y0, ly - 260f)
            islands.add(Island(k, blobs, grass, props, y0, y1, lx, ly))
        }
    }

    // ---------- signboards ----------
    private fun rectDistance(px: Float, py: Float, x0: Float, y0: Float, x1: Float, y1: Float): Float {
        val dx = max(max(x0 - px, px - x1), 0f)
        val dy = max(max(y0 - py, py - y1), 0f)
        return hypot(dx, dy)
    }

    /**
     * Each chapter's sign stands on its island near the first level, clear of the route, the landmark and the boats.
     * The sign is 150 wide and about 100 tall (posts included); if no clear spot is found on the sand it stands in the shallows.
     */
    private fun placeSigns() {
        val p = FloatArray(2)
        for (isl in islands) {
            val k = isl.ch
            val first = nodes[k * PER]
            val a0 = k * (PER_ARC + GAP_ARC) - 20f
            val a1 = k * (PER_ARC + GAP_ARC) + PER_ARC + 20f
            var best = -1e9f
            var bx = first[0]; var by = first[1]
            for (pass in 0..1) {
                var cy = first[1] - 200f
                while (cy <= first[1] + 320f) {
                    var cx = 90f
                    while (cx <= 630f) {
                        val x0 = cx - 78f; val x1 = cx + 78f; val y0 = cy - 46f; val y1 = cy + 56f
                        var ok: Boolean
                        if (pass == 0) {
                            ok = inside(isl.blobs, x0 + 8f, y1 - 4f, 0.92f) && inside(isl.blobs, x1 - 8f, y1 - 4f, 0.92f) && inside(isl.blobs, cx, y1 - 4f, 0.92f)
                        } else {
                            // in the shallows: the feet of the posts in water close to the coast
                            ok = !inside(isl.blobs, cx, y1, 1.04f) && !inside(isl.blobs, x0, y1, 1.04f) && !inside(isl.blobs, x1, y1, 1.04f) && !inside(isl.blobs, cx, y0, 1.0f) && inside(isl.blobs, cx, y1, 2.4f)
                        }
                        if (ok) {
                            var s = a0
                            var dmin = 1e9f
                            while (s <= a1) { at(s, p); dmin = min(dmin, rectDistance(p[0], p[1], x0, y0, x1, y1)); s += 8f }
                            if (dmin < 46f) ok = false
                        }
                        if (ok && pass == 0 && x1 > isl.lx - 150f && x0 < isl.lx + 150f && y1 > isl.ly - 290f && y0 < isl.ly + 14f) ok = false
                        // a boat is about 120 wide and 140 tall (mast included) around its anchor point
                        if (ok) for (b in boats) {
                            val bx0 = b.x - 62f * b.s; val bx1 = b.x + 62f * b.s; val by0 = b.y - 112f * b.s; val by1 = b.y + 30f * b.s
                            if (x1 + 12f > bx0 && x0 - 12f < bx1 && y1 + 12f > by0 && y0 - 12f < by1) { ok = false; break }
                        }
                        if (ok) {
                            val score = -hypot(cx - first[0], cy - first[1])
                            if (score > best) { best = score; bx = cx; by = cy }
                        }
                        cx += 10f
                    }
                    cy += 10f
                }
                if (best > -1e8f) break
            }
            isl.signX = bx; isl.signY = by
        }
    }

    // ---------- the trail ----------
    private fun onLand(x: Float, y: Float): Boolean {
        for (isl in islands) {
            if (y < isl.y0 || y > isl.y1) continue
            if (inside(isl.blobs, x, y, 1f)) return true
        }
        return false
    }

    private fun buildTrail() {
        val end = nodeArc[N - 1]
        val n = (end / 7f).toInt() + 1
        trailX = FloatArray(n); trailY = FloatArray(n); trailLand = BooleanArray(n)
        val p = FloatArray(2)
        for (i in 0 until n) { at(i * 7f, p); trailX[i] = p[0]; trailY[i] = p[1]; trailLand[i] = onLand(p[0], p[1]) }
        val list = ArrayList<Float>()
        val d = FloatArray(2)
        var idx = 0
        for (g in gaps) {
            var s = g[0] - 26f
            while (s <= g[1] + 26f) {
                at(s, p); dirAt(s, d)
                list.add(p[0]); list.add(p[1]); list.add(-d[1]); list.add(d[0]); list.add((idx++).toFloat())
                s += 11f
            }
        }
        planks = list.toFloatArray()
    }

    // ---------- the sea ----------
    private fun nearIsland(x: Float, y: Float, m: Float): Boolean {
        for (isl in islands) {
            if (y < isl.y0 - 40f || y > isl.y1 + 40f) continue
            for (b in isl.blobs) { val dx = (x - b.x) / (b.rx + m); val dy = (y - b.y) / (b.ry + m); if (dx * dx + dy * dy <= 1f) return true }
        }
        return false
    }

    private fun buildSea() {
        val rng = Rng(4242L)
        var tries = 0
        while (waves.size < 340 && tries < 4000) {
            tries++
            val x = rng.range(-10f, 700f)
            val y = rng.range(500f, h - 40f)
            if (nearIsland(x, y, 42f)) continue
            waves.add(Wave(x, y, rng.range(20f, 38f), rng.range(0f, 6.28f)))
        }
        // clouds: a long drift across the map, thinner towards the top where the cloud bank takes over
        val cr = Rng(99L)
        for (i in 0 until 9) clouds.add(Cloud(cr.range(0f, 900f), 700f + i * 330f + cr.range(-90f, 90f), cr.range(0.8f, 1.35f), cr.range(5f, 11f) * (if (i % 2 == 0) 1f else -1f), i))
        // boats in the open water of the gaps, and near the pier
        val p = FloatArray(2)
        for ((i, g) in gaps.withIndex()) {
            at((g[0] + g[1]) / 2f, p)
            val side = if (p[0] > 360f) -1f else 1f
            boats.add(Boat(p[0] + side * 200f, p[1] + 20f, 1f, i * 1.7f, side))
        }
        boats.add(Boat(560f, h - 150f, 1.1f, 0.4f, -1f))
        boats.add(Boat(120f, 1080f, 0.9f, 2.2f, 1f))
    }

    /** The island whose chapter is `ch`. */
    fun island(ch: Int) = islands[ch]

    companion object {
        const val N = 32
        const val CH = 4
        const val PER = 8
        const val STEP = 100f
        const val PER_ARC = (PER - 1) * STEP
        const val GAP_ARC = 212f
        const val Y0 = 3520f
        val shared: MapLayout by lazy { MapLayout() }
    }
}
