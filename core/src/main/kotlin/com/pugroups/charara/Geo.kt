package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.Mesh
import com.badlogic.gdx.graphics.VertexAttribute
import com.badlogic.gdx.graphics.VertexAttributes.Usage
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.Vector3
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Builds solid shapes out of triangles. Every shape is made for a board that lies flat: x to the right, y away from the player,
 * z up towards him. The colour and the surface that are set when a shape is added go into its corners:
 * [paint] with `tint` 1 takes the colour the shape is drawn with, 0 keeps its own; [surface] says how shiny and how metallic it is.
 */
internal class Geo(verts: Int = 4096) {
    var v = FloatArray(verts * STRIDE)
    var idx = ShortArray(verts * 3)
    var vn = 0
    var ni = 0
    private var col = Color.WHITE.toFloatBits()
    private var mat = 0f
    private val at = Matrix4()
    private val nor = Matrix4()
    private var moved = false
    private val p = Vector3()
    private val n = Vector3()

    init { paint(Color.WHITE, 1f); surface(0.35f) }

    fun clear() = apply { vn = 0; ni = 0 }

    /** The colour of what is added next. */
    fun paint(c: Color, tint: Float = 0f) = apply { col = Color.toFloatBits(c.r, c.g, c.b, tint) }
    fun surface(gloss: Float, metal: Float = 0f, wood: Float = 0f, light: Float = 0f) = apply { mat = Color.toFloatBits(gloss, metal, wood, light) }

    /** Where what is added next goes. */
    fun put(m: Matrix4) = apply { at.set(m); nor.set(m).inv().tra(); nor.`val`[Matrix4.M30] = 0f; nor.`val`[Matrix4.M31] = 0f; nor.`val`[Matrix4.M32] = 0f; moved = true }
    fun put(x: Float, y: Float, z: Float) = put(Matrix4().setToTranslation(x, y, z))
    fun home() = apply { moved = false }

    fun vert(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float): Int {
        if ((vn + 1) * STRIDE > v.size) v = v.copyOf(v.size * 2)
        var i = vn * STRIDE
        if (moved) {
            p.set(x, y, z).mul(at); n.set(nx, ny, nz).rot(nor).nor()
            v[i++] = p.x; v[i++] = p.y; v[i++] = p.z; v[i++] = n.x; v[i++] = n.y; v[i++] = n.z
        } else { v[i++] = x; v[i++] = y; v[i++] = z; v[i++] = nx; v[i++] = ny; v[i++] = nz }
        v[i++] = col; v[i] = mat
        return vn++
    }

    fun tri(a: Int, b: Int, c: Int) {
        if (ni + 3 > idx.size) idx = idx.copyOf(idx.size * 2)
        idx[ni++] = a.toShort(); idx[ni++] = b.toShort(); idx[ni++] = c.toShort()
    }
    fun face(a: Int, b: Int, c: Int, d: Int) { tri(a, b, c); tri(a, c, d) }

    // ---------- shapes ----------
    /**
     * A round body about the z axis. `prof` holds r, z pairs from the bottom to the top (going round the outside). A corner sharper than
     * about 40 degrees stays an edge, the others are smooth.
     */
    fun lathe(prof: FloatArray, seg: Int = 28, from: Float = 0f, sweep: Float = 360f) = apply {
        val m = prof.size / 2
        fun dir(i: Int): FloatArray { val dr = prof[2 * i + 2] - prof[2 * i]; val dz = prof[2 * i + 3] - prof[2 * i + 1]; val l = maxOf(1e-6f, hypot(dr, dz)); return floatArrayOf(dz / l, -dr / l) }
        for (i in 0 until m - 1) {
            val d = dir(i)
            if (hypot(prof[2 * i + 2] - prof[2 * i], prof[2 * i + 3] - prof[2 * i + 1]) < 1e-5f) continue
            fun blend(o: Int): FloatArray {
                if (o < 0 || o >= m - 1) return d
                val e = dir(o)
                if (d[0] * e[0] + d[1] * e[1] < 0.76f) return d
                val x = d[0] + e[0]; val y = d[1] + e[1]; val l = hypot(x, y)
                return floatArrayOf(x / l, y / l)
            }
            val lo = blend(i - 1); val hi = blend(i + 1)
            var a0 = 0; var b0 = 0
            for (s in 0..seg) {
                val a = Math.toRadians((from + sweep * s / seg).toDouble())
                val c = cos(a).toFloat(); val si = sin(a).toFloat()
                val a1 = vert(prof[2 * i] * c, prof[2 * i] * si, prof[2 * i + 1], lo[0] * c, lo[0] * si, lo[1])
                val b1 = vert(prof[2 * i + 2] * c, prof[2 * i + 2] * si, prof[2 * i + 3], hi[0] * c, hi[0] * si, hi[1])
                if (s > 0) face(a0, a1, b1, b0)
                a0 = a1; b0 = b1
            }
        }
    }

    fun ball(r: Float, cx: Float = 0f, cy: Float = 0f, cz: Float = 0f, seg: Int = 24) = apply {
        val rows = seg / 2
        val first = vn
        for (j in 0..rows) for (s in 0..seg) {
            val b = PI * j / rows - PI / 2; val a = 2 * PI * s / seg
            val x = (cos(b) * cos(a)).toFloat(); val y = (cos(b) * sin(a)).toFloat(); val z = sin(b).toFloat()
            vert(cx + x * r, cy + y * r, cz + z * r, x, y, z)
        }
        for (j in 0 until rows) for (s in 0 until seg) { val k = first + j * (seg + 1) + s; face(k, k + 1, k + seg + 2, k + seg + 1) }
    }

    /**
     * A slab standing on z = `z0`: the outline `pts` (x, y pairs, counter-clockwise), `h` high, with its upper edge rounded by `bevel`.
     * The outline must bulge everywhere as seen from its middle. `sharp`: the angle (as a cosine) from which a corner stays an edge.
     */
    fun slab(pts: FloatArray, z0: Float, h: Float, bevel: Float, steps: Int = 3, sharp: Float = 0.8f, bottom: Boolean = false, top: Boolean = true) = apply {
        val m = pts.size / 2
        val ex = FloatArray(m); val ey = FloatArray(m)          // the outward normal of each side
        for (i in 0 until m) {
            val j = (i + 1) % m
            val dx = pts[2 * j] - pts[2 * i]; val dy = pts[2 * j + 1] - pts[2 * i + 1]; val l = maxOf(1e-6f, hypot(dx, dy))
            ex[i] = dy / l; ey[i] = -dx / l
        }
        // where a corner goes when every side is pushed in by one unit
        val ix = FloatArray(m); val iy = FloatArray(m); val soft = BooleanArray(m)
        for (i in 0 until m) {
            val q = (i + m - 1) % m
            val c = ex[i] * ex[q] + ey[i] * ey[q]
            soft[i] = c > sharp
            val k = 1f / maxOf(0.2f, 1f + c)
            ix[i] = -(ex[i] + ex[q]) * k; iy[i] = -(ey[i] + ey[q]) * k
        }
        fun normal(i: Int, side: Int): FloatArray = if (!soft[i]) floatArrayOf(ex[side], ey[side]) else { val l = hypot(ix[i], iy[i]); floatArrayOf(-ix[i] / l, -iy[i] / l) }
        val rows = steps + 1
        for (i in 0 until m) {
            val j = (i + 1) % m
            val ni = normal(i, i); val nj = normal(j, i)
            var a0 = vert(pts[2 * i], pts[2 * i + 1], z0, ni[0], ni[1], 0f)
            var b0 = vert(pts[2 * j], pts[2 * j + 1], z0, nj[0], nj[1], 0f)
            for (r in 0 until rows) {
                val t = if (steps == 0) 0.0 else r * PI / 2 / steps
                val inn = bevel * (1f - cos(t).toFloat()); val z = z0 + h - bevel + bevel * sin(t).toFloat()
                val c = cos(t).toFloat(); val s = sin(t).toFloat()
                val a1 = vert(pts[2 * i] + ix[i] * inn, pts[2 * i + 1] + iy[i] * inn, z, ni[0] * c, ni[1] * c, s)
                val b1 = vert(pts[2 * j] + ix[j] * inn, pts[2 * j + 1] + iy[j] * inn, z, nj[0] * c, nj[1] * c, s)
                face(a0, b0, b1, a1)
                a0 = a1; b0 = b1
            }
        }
        if (top) {
            val c = vert(mid(pts, 0), mid(pts, 1), z0 + h, 0f, 0f, 1f)
            val f = vn
            for (i in 0 until m) vert(pts[2 * i] + ix[i] * bevel, pts[2 * i + 1] + iy[i] * bevel, z0 + h, 0f, 0f, 1f)
            for (i in 0 until m) tri(c, f + i, f + (i + 1) % m)
        }
        if (bottom) {
            val b = vert(mid(pts, 0), mid(pts, 1), z0, 0f, 0f, -1f); val g = vn
            for (i in 0 until m) vert(pts[2 * i], pts[2 * i + 1], z0, 0f, 0f, -1f)
            for (i in 0 until m) tri(b, g + (i + 1) % m, g + i)
        }
    }
    /** Like [slab] with a round hole of radius `hole` through the middle and all its edges rounded: a nut, a washer. The outline goes round (0, 0). */
    fun nut(pts: FloatArray, hole: Float, z0: Float, h: Float, bevel: Float, steps: Int = 3, sharp: Float = 0.8f) = apply {
        val m = pts.size / 2
        for (i in 0 until m) {
            val j = (i + 1) % m
            val dx = pts[2 * j] - pts[2 * i]; val dy = pts[2 * j + 1] - pts[2 * i + 1]; val l = maxOf(1e-6f, hypot(dx, dy))
            val sx = dy / l; val sy = -dx / l
            fun nrm(k: Int): FloatArray {
                val o = if (k == i) (i + m - 1) % m else j
                val q = (o + 1) % m
                val ex = pts[2 * q] - pts[2 * o]; val ey = pts[2 * q + 1] - pts[2 * o + 1]; val e = maxOf(1e-6f, hypot(ex, ey))
                val ox = ey / e; val oy = -ex / e
                if (sx * ox + sy * oy < sharp) return floatArrayOf(sx, sy)
                val a = sx + ox; val b = sy + oy; val g = hypot(a, b)
                return floatArrayOf(a / g, b / g)
            }
            val na = nrm(i); val nb = nrm(j)
            val ra = hypot(pts[2 * i], pts[2 * i + 1]); val rb = hypot(pts[2 * j], pts[2 * j + 1])
            val ax = pts[2 * i] / ra; val ay = pts[2 * i + 1] / ra; val bx = pts[2 * j] / rb; val by = pts[2 * j + 1] / rb
            var p0 = 0; var q0 = 0; var first = true
            fun row(r0: Float, r1: Float, z: Float, k: Float, nz: Float) {
                val p1 = vert(ax * r0, ay * r0, z, na[0] * k, na[1] * k, nz); val q1 = vert(bx * r1, by * r1, z, nb[0] * k, nb[1] * k, nz)
                if (!first) face(p0, q0, q1, p1)
                p0 = p1; q0 = q1; first = false
            }
            // round the outside from the lower edge to the upper one
            for (s in 0..steps) { val t = (PI / 2 * s / steps); val c = bevel * (1f - sin(t).toFloat()); row(ra - c, rb - c, z0 + bevel * (1f - cos(t).toFloat()), sin(t).toFloat(), -cos(t).toFloat()) }
            for (s in 0..steps) { val t = (PI / 2 * s / steps); val c = bevel * (1f - cos(t).toFloat()); row(ra - c, rb - c, z0 + h - bevel + bevel * sin(t).toFloat(), cos(t).toFloat(), sin(t).toFloat()) }
            // the upper side slopes a little towards the hole, then its wall
            val rim = hole + bevel * 0.9f
            row(rim, rim, z0 + h - bevel * 0.15f, 0f, 1f)
            first = true
            fun wall(r: Float, z: Float, k: Float, nz: Float) {
                val p1 = vert(ax * r, ay * r, z, -ax * k, -ay * k, nz); val q1 = vert(bx * r, by * r, z, -bx * k, -by * k, nz)
                if (!first) face(p0, q0, q1, p1)
                p0 = p1; q0 = q1; first = false
            }
            wall(rim, z0 + h - bevel * 0.15f, 0.2f, 0.98f); wall(hole, z0 + h - bevel, 0.8f, 0.6f); wall(hole, z0, 1f, 0f)
        }
    }

    private fun mid(pts: FloatArray, o: Int): Float { var s = 0f; for (i in 0 until pts.size / 2) s += pts[2 * i + o]; return s / (pts.size / 2) }

    /** A box with rounded upright edges (`r`) and a rounded upper edge (`bevel`), centred on (cx, cy). */
    fun box(cx: Float, cy: Float, z0: Float, w: Float, d: Float, h: Float, r: Float, bevel: Float = 0f, steps: Int = 3, bottom: Boolean = false) =
        slab(round(cx, cy, w, d, r, if (r > 0f) 5 else 0), z0, h, bevel, steps, bottom = bottom)

    /** A cube about the origin with all its edges rounded. */
    fun cube(half: Float, bevel: Float) = apply {
        val k = half - bevel
        val at = floatArrayOf(-half, -k - bevel * 0.62f, -k - bevel * 0.27f, -k, k, k + bevel * 0.27f, k + bevel * 0.62f, half)
        for (f in 0 until 6) {
            val first = vn
            for (b in at) for (a in at) {
                val g = if (f % 2 == 0) half else -half
                // the two directions along the face keep the outside in front
                val u = if (f % 2 == 0) a else -a
                val q = when (f / 2) { 0 -> floatArrayOf(g, u, b); 1 -> floatArrayOf(b, g, u); else -> floatArrayOf(u, b, g) }
                var nx = q[0] - q[0].coerceIn(-k, k); var ny = q[1] - q[1].coerceIn(-k, k); var nz = q[2] - q[2].coerceIn(-k, k)
                val l = sqrt(nx * nx + ny * ny + nz * nz); nx /= l; ny /= l; nz /= l
                vert(q[0].coerceIn(-k, k) + nx * bevel, q[1].coerceIn(-k, k) + ny * bevel, q[2].coerceIn(-k, k) + nz * bevel, nx, ny, nz)
            }
            for (j in 0 until 7) for (i in 0 until 7) { val c = first + j * 8 + i; face(c, c + 1, c + 9, c + 8) }
        }
    }

    /** A flat shape at height z: the outline must bulge as seen from its middle. */
    fun flat(pts: FloatArray, z: Float) = apply {
        val m = pts.size / 2
        val c = vert(mid(pts, 0), mid(pts, 1), z, 0f, 0f, 1f); val f = vn
        for (i in 0 until m) vert(pts[2 * i], pts[2 * i + 1], z, 0f, 0f, 1f)
        for (i in 0 until m) tri(c, f + i, f + (i + 1) % m)
    }

    /**
     * A round tube of radius `r` along the points (xs, ys, zs); `open` ends are closed with a half ball when `caps`. `twist` > 0 lays it like a
     * rope: a new strand every `twist` units (use [surface] with wood = 0.5).
     */
    fun tube(xs: FloatArray, ys: FloatArray, zs: FloatArray, m: Int, r: Float, sides: Int = 10, closed: Boolean = false, caps: Boolean = true, twist: Float = 0f, start: Float = 0f) = apply {
        val first = vn
        var run = start
        var ux = 0f; var uy = 0f; var uz = 1f
        var lx = 0f; var ly = 0f; var lz = 0f
        val rows = if (closed) m + 1 else m
        val co = FloatArray(sides + 1) { cos(2f * PI.toFloat() * it / sides) }; val si = FloatArray(sides + 1) { sin(2f * PI.toFloat() * it / sides) }
        for (k in 0 until rows) {
            val i = k % m
            val a = if (closed) (i + m - 1) % m else maxOf(0, i - 1)
            val b = if (closed) (i + 1) % m else minOf(m - 1, i + 1)
            var tx = xs[b] - xs[a]; var ty = ys[b] - ys[a]; var tz = zs[b] - zs[a]
            val l = maxOf(1e-6f, sqrt(tx * tx + ty * ty + tz * tz)); tx /= l; ty /= l; tz /= l
            if (k > 0) run += sqrt((xs[i] - lx) * (xs[i] - lx) + (ys[i] - ly) * (ys[i] - ly) + (zs[i] - lz) * (zs[i] - lz))
            lx = xs[i]; ly = ys[i]; lz = zs[i]
            // the "up" of the ring: as near to z as the way allows, and never turning suddenly
            var px = (if (k == 0) 0f else ux) ; var py = (if (k == 0) 0f else uy); var pz = (if (k == 0) 1f else uz)
            if (k == 0 && abs(tz) > 0.95f) { px = 1f; pz = 0f }
            if (abs(tz) < 0.9f) { px *= 0.4f; py *= 0.4f; pz = pz * 0.4f + 0.6f }
            val d = px * tx + py * ty + pz * tz
            ux = px - tx * d; uy = py - ty * d; uz = pz - tz * d
            val q = maxOf(1e-6f, sqrt(ux * ux + uy * uy + uz * uz)); ux /= q; uy /= q; uz /= q
            val sx = ty * uz - tz * uy; val sy = tz * ux - tx * uz; val sz = tx * uy - ty * ux
            val pc = if (twist > 0f) cos(run / twist * 6.2832f) else 1f; val ps = if (twist > 0f) sin(run / twist * 6.2832f) else 0f
            for (s in 0..sides) {
                val c = co[s]; val e = si[s]
                val nx = ux * c + sx * e; val ny = uy * c + sy * e; val nz = uz * c + sz * e
                vert(xs[i] + nx * r, ys[i] + ny * r, zs[i] + nz * r, nx, ny, nz)
                // the phase of the strands as a cosine and a sine: that can be blended between corners
                if (twist > 0f) {
                    val c2 = c * c - e * e; val s2 = 2f * c * e
                    v[(vn - 1) * STRIDE + 6] = Color.toFloatBits((c2 * pc + s2 * ps) * 0.5f + 0.5f, (s2 * pc - c2 * ps) * 0.5f + 0.5f, 1f, 1f)
                }
            }
        }
        for (k in 0 until rows - 1) for (s in 0 until sides) { val i = first + k * (sides + 1) + s; face(i, i + 1, i + sides + 2, i + sides + 1) }
        if (!closed && caps) for (e in 0..1) ball(r, xs[if (e == 0) 0 else m - 1], ys[if (e == 0) 0 else m - 1], zs[if (e == 0) 0 else m - 1], maxOf(8, sides))
    }

    /** A board along the x axis from -len/2 to len/2 (the middles of its two real holes), `half` wide to each side and past the holes. */
    fun plank(len: Float, half: Float, hole: Float, h: Float, bevel: Float, round: Float) = apply {
        val lx = len / 2f
        slab(round(0f, 0f, len + 2 * half, 2 * half, round, 5), 0f, h, bevel, 3, top = false)
        val q = half - bevel; val r = maxOf(0f, round - bevel * 0.6f)
        for (e in intArrayOf(-1, 1)) {
            var a0 = 0; var b0 = 0
            for (i in 0..40) {
                val a = 2 * PI * i / 40; val c = cos(a).toFloat(); val s = sin(a).toFloat()
                var d = q / maxOf(abs(c), abs(s))
                // the outer corners are round
                if (c * e > 0f && r > 0f) { val k = q - r
                    if (abs(c) * d > k && abs(s) * d > k) { val p = (abs(c) + abs(s)) * k; d = p + sqrt(maxOf(0f, p * p - 2 * k * k + r * r)) } }
                val a1 = vert(e * lx + c * hole * 1.1f, s * hole * 1.1f, h, 0f, 0f, 1f); val b1 = vert(e * lx + c * d, s * d, h, 0f, 0f, 1f)
                if (i > 0) face(a0, b0, b1, a1)
                a0 = a1; b0 = b1
            }
        }
        if (len > 2 * q) face(vert(-lx + q, -q, h, 0f, 0f, 1f), vert(lx - q, -q, h, 0f, 0f, 1f), vert(lx - q, q, h, 0f, 0f, 1f), vert(-lx + q, q, h, 0f, 0f, 1f))
        for (e in intArrayOf(-1, 1)) { put(e * lx, 0f, 0f); lathe(floatArrayOf(hole * 1.1f, h, hole, h - hole * 0.1f, hole, 0f), 24); home() }
    }

    /** An upright wall between two outlines with as many corners: outside, inside and its upper edge. */
    fun ring(out: FloatArray, inn: FloatArray, z0: Float, z1: Float) = apply {
        val m = out.size / 2
        for (i in 0 until m) {
            val j = (i + 1) % m
            fun side(p: FloatArray, s: Float) {
                val n = FloatArray(4)
                for (e in 0..1) { val k = if (e == 0) i else j; val a = (k + m - 1) % m; val b = (k + 1) % m
                    val dx = p[2 * b] - p[2 * a]; val dy = p[2 * b + 1] - p[2 * a + 1]; val l = maxOf(1e-6f, hypot(dx, dy)); n[2 * e] = dy / l * s; n[2 * e + 1] = -dx / l * s }
                val a = vert(p[2 * i], p[2 * i + 1], z0, n[0], n[1], 0f); val b = vert(p[2 * j], p[2 * j + 1], z0, n[2], n[3], 0f)
                val c = vert(p[2 * j], p[2 * j + 1], z1, n[2], n[3], 0f); val d = vert(p[2 * i], p[2 * i + 1], z1, n[0], n[1], 0f)
                if (s > 0) face(a, b, c, d) else face(b, a, d, c)
            }
            side(out, 1f); side(inn, -1f)
            face(vert(out[2 * i], out[2 * i + 1], z1, 0f, 0f, 1f), vert(out[2 * j], out[2 * j + 1], z1, 0f, 0f, 1f),
                vert(inn[2 * j], inn[2 * j + 1], z1, 0f, 0f, 1f), vert(inn[2 * i], inn[2 * i + 1], z1, 0f, 0f, 1f))
        }
    }

    /** A round body along the points, each with its own radius: a stream of water. Both ends are closed. */
    fun hose(xs: FloatArray, ys: FloatArray, zs: FloatArray, rs: FloatArray, m: Int, sides: Int) = apply {
        val first = vn
        for (k in 0 until m) {
            val a = maxOf(0, k - 1); val b = minOf(m - 1, k + 1)
            val tx = xs[b] - xs[a]; val ty = ys[b] - ys[a]; val l = maxOf(1e-5f, hypot(tx, ty))
            val nx = ty / l; val ny = -tx / l
            for (s in 0..sides) {
                val g = 2f * PI.toFloat() * s / sides; val c = cos(g); val e = sin(g)
                vert(xs[k] + nx * c * rs[k], ys[k] + ny * c * rs[k], zs[k] + e * rs[k], nx * c, ny * c, e)
            }
        }
        for (k in 0 until m - 1) for (s in 0 until sides) { val i = first + k * (sides + 1) + s; face(i, i + sides + 1, i + sides + 2, i + 1) }
        ball(rs[0], xs[0], ys[0], zs[0], sides); ball(rs[m - 1], xs[m - 1], ys[m - 1], zs[m - 1], sides)
    }

    /** One triangle with its own flat normal. */
    fun flatTri(ax: Float, ay: Float, az: Float, bx: Float, by: Float, bz: Float, cx: Float, cy: Float, cz: Float) {
        val ux = bx - ax; val uy = by - ay; val uz = bz - az; val wx = cx - ax; val wy = cy - ay; val wz = cz - az
        var nx = uy * wz - uz * wy; var ny = uz * wx - ux * wz; var nz = ux * wy - uy * wx
        val l = maxOf(1e-9f, sqrt(nx * nx + ny * ny + nz * nz)); nx /= l; ny /= l; nz /= l
        tri(vert(ax, ay, az, nx, ny, nz), vert(bx, by, bz, nx, ny, nz), vert(cx, cy, cz, nx, ny, nz))
    }

    /** A star with five points and sharp ridges on both sides, lying about the origin; `deep`: half its thickness. */
    fun star(r: Float, deep: Float, inner: Float = 0.5f) = apply {
        for (i in 0 until 10) {
            val a = PI / 2 + PI * i / 5; val b = PI / 2 + PI * (i + 1) / 5
            val p = if (i % 2 == 0) r else r * inner; val q = if (i % 2 == 0) r * inner else r
            val ax = (cos(a) * p).toFloat(); val ay = (sin(a) * p).toFloat(); val bx = (cos(b) * q).toFloat(); val by = (sin(b) * q).toFloat()
            flatTri(ax, ay, 0f, bx, by, 0f, 0f, 0f, deep); flatTri(bx, by, 0f, ax, ay, 0f, 0f, 0f, -deep)
        }
    }

    /** An arrow lying flat that points to +y: its middle at (0, 0), as long as `s`. */
    fun arrow(s: Float, z: Float) = apply {
        val h = s / 2; val k = s * 0.13f; val w = s * 0.36f; val n = h - s * 0.42f
        face(vert(-k, -h, z, 0f, 0f, 1f), vert(k, -h, z, 0f, 0f, 1f), vert(k, n, z, 0f, 0f, 1f), vert(-k, n, z, 0f, 0f, 1f))
        tri(vert(-w, n, z, 0f, 0f, 1f), vert(w, n, z, 0f, 0f, 1f), vert(0f, h, z, 0f, 0f, 1f))
    }

    fun mesh(): Mesh {
        val m = Mesh(true, vn, ni, *ATTR)
        m.setVertices(v, 0, vn * STRIDE); m.setIndices(idx, 0, ni)
        return m
    }

    companion object {
        const val STRIDE = 8
        val ATTR = arrayOf(VertexAttribute(Usage.Position, 3, "a_position"), VertexAttribute(Usage.Normal, 3, "a_normal"),
            VertexAttribute(Usage.ColorPacked, 4, GL20.GL_UNSIGNED_BYTE, true, "a_color"), VertexAttribute(Usage.Generic, 4, GL20.GL_UNSIGNED_BYTE, true, "a_mat"))

        fun fract(x: Float): Float { val f = x - kotlin.math.floor(x); return f }

        /** The outline of a rectangle with round corners. */
        fun round(cx: Float, cy: Float, w: Float, d: Float, r: Float, steps: Int = 5): FloatArray {
            if (steps <= 0) return floatArrayOf(cx - w / 2, cy - d / 2, cx + w / 2, cy - d / 2, cx + w / 2, cy + d / 2, cx - w / 2, cy + d / 2)
            val rr = minOf(r, minOf(w, d) / 2f - 1e-3f)
            val out = FloatArray(8 * (steps + 1))
            var k = 0
            for (q in 0 until 4) {
                val ox = cx + (if (q == 0 || q == 3) w / 2 - rr else -w / 2 + rr)
                val oy = cy + (if (q < 2) d / 2 - rr else -d / 2 + rr)
                for (i in 0..steps) { val a = (q + i.toFloat() / steps) * PI.toFloat() / 2f; out[k++] = ox + cos(a) * rr; out[k++] = oy + sin(a) * rr }
            }
            return out
        }

        /** The outline with every side cut into `k` pieces. */
        fun split(pts: FloatArray, k: Int): FloatArray {
            val m = pts.size / 2
            val out = FloatArray(pts.size * k)
            for (i in 0 until m) for (j in 0 until k) for (o in 0..1) out[2 * (i * k + j) + o] = pts[2 * i + o] + (pts[2 * ((i + 1) % m) + o] - pts[2 * i + o]) * j / k
            return out
        }

        /** The outline of a regular shape with `n` corners; the first lies at `turn` degrees. */
        fun poly(n: Int, r: Float, turn: Float = 0f): FloatArray {
            val out = FloatArray(2 * n)
            for (i in 0 until n) { val a = Math.toRadians((turn + 360f * i / n).toDouble()); out[2 * i] = (cos(a) * r).toFloat(); out[2 * i + 1] = (sin(a) * r).toFloat() }
            return out
        }
    }
}

/** A shape that is built anew while the game runs: keeps its room on the graphics chip and only sends the changed corners. */
internal class Live {
    val geo = Geo(512)
    private var mesh: Mesh? = null
    private var room = 0
    /** Sends what [geo] holds now. */
    fun send(): Mesh {
        stamp++
        val old = mesh
        val m = if (old == null || geo.vn > room || geo.ni > room * 6) {
            old?.dispose()
            room = maxOf(256, geo.vn * 3 / 2, geo.ni / 4)
            Mesh(false, room, room * 6, *Geo.ATTR).also { mesh = it }
        } else old
        m.setVertices(geo.v, 0, geo.vn * Geo.STRIDE); m.setIndices(geo.idx, 0, geo.ni)
        return m
    }
    fun dispose() { mesh?.dispose(); mesh = null }
    /** Counts the changes of all of them, so that the shadows know. */
    companion object { var stamp = 0L }
}
