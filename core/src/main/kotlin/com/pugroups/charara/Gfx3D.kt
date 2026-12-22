package com.pugroups.charara

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Camera
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.Mesh
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.VertexAttribute
import com.badlogic.gdx.graphics.VertexAttributes
import com.badlogic.gdx.graphics.glutils.ShaderProgram
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.Vector3
import com.badlogic.gdx.utils.Disposable
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** sRGB -> linear, as the web version's lighting works in linear light. */
fun srgbToLinear(c: Float): Float = if (c <= 0.04045f) c / 12.92f else ((c + 0.055f) / 1.055f).pow(2.4f)

/**
 * Triangles with a normal, a colour, a specular colour, two material numbers (shininess, emissive strength) and a texture coordinate
 * per vertex. Shapes are the three the furniture data uses: box, cylinder (also a cone), sphere (or its upper half), plus a few extras.
 * The winding of every triangle is checked against its normals, so the shapes need not care.
 * The result is cut into several meshes so that no mesh needs more than 16-bit indices.
 */
class MeshBuf {
    private class Chunk {
        var v = FloatArray(512 * STRIDE)
        var n = 0
        var idx = ShortArray(1536)
        var ni = 0
    }

    private val chunks = ArrayList<Chunk>().also { it.add(Chunk()) }
    private var cur = chunks[0]

    private var cr = 1f; private var cg = 1f; private var cb = 1f; private var ca = 1f
    private var sr = 0f; private var sg = 0f; private var sb = 0f
    private var shin = 1f
    private var emi = 0f

    private val tp = Vector3()
    private val tn = Vector3()
    private val a = Vector3()
    private val b = Vector3()
    private val c = Vector3()
    private val na = Vector3()

    val vertexCount: Int get() = chunks.sumOf { it.n }

    /** The look of what is added next. `kind` is the furniture data's material name. */
    fun material(hex: String, kind: String, alpha: Float = 1f) {
        val col = Pal.hex(hex)
        cr = srgbToLinear(col.r); cg = srgbToLinear(col.g); cb = srgbToLinear(col.b)
        ca = alpha
        sr = 0f; sg = 0f; sb = 0f; shin = 1f; emi = 0f
        when (kind) {
            "gloss" -> { val s = srgbToLinear(0x44 / 255f); sr = s; sg = s; sb = s; shin = 70f }
            "metal" -> { sr = srgbToLinear(0xb8 / 255f); sg = srgbToLinear(0xa0 / 255f); sb = srgbToLinear(0x68 / 255f); shin = 90f }
            "glow" -> emi = 0.9f
            "water" -> { sr = 1f; sg = 1f; sb = 1f; shin = 120f; ca = 0.82f }
        }
    }

    /** Plain linear colour and no shine (for shadows and the like). */
    fun raw(r: Float, g: Float, b: Float, alpha: Float) { cr = r; cg = g; cb = b; ca = alpha; sr = 0f; sg = 0f; sb = 0f; shin = 1f; emi = 0f }

    private fun reserve(nv: Int, nt: Int) {
        if (cur.n + nv > LIMIT) { cur = Chunk(); chunks.add(cur) }
        val c = cur
        if ((c.n + nv) * STRIDE > c.v.size) c.v = c.v.copyOf(maxOf(c.v.size * 2, (c.n + nv) * STRIDE))
        if (c.ni + nt * 3 > c.idx.size) c.idx = c.idx.copyOf(maxOf(c.idx.size * 2, c.ni + nt * 3))
    }

    /** Adds a vertex (already in the final position); returns its index within the current mesh. */
    private fun vert(p: Vector3, nx: Float, ny: Float, nz: Float, u: Float = 0f, v: Float = 0f, alpha: Float = ca): Int {
        val ch = cur
        var o = ch.n * STRIDE
        val d = ch.v
        d[o++] = p.x; d[o++] = p.y; d[o++] = p.z
        d[o++] = nx; d[o++] = ny; d[o++] = nz
        d[o++] = cr; d[o++] = cg; d[o++] = cb; d[o++] = alpha
        d[o++] = sr; d[o++] = sg; d[o++] = sb
        d[o++] = shin; d[o++] = emi
        d[o++] = u; d[o] = v
        return ch.n++
    }

    /** One triangle; the order of the corners is turned round if it faces against the normals. */
    private fun tri(i0: Int, i1: Int, i2: Int) {
        val ch = cur
        val d = ch.v
        a.set(d[i0 * STRIDE], d[i0 * STRIDE + 1], d[i0 * STRIDE + 2])
        b.set(d[i1 * STRIDE], d[i1 * STRIDE + 1], d[i1 * STRIDE + 2])
        c.set(d[i2 * STRIDE], d[i2 * STRIDE + 1], d[i2 * STRIDE + 2])
        b.sub(a); c.sub(a)
        b.crs(c)                       // geometric normal (not normalised)
        na.set(0f, 0f, 0f)
        for (i in intArrayOf(i0, i1, i2)) na.add(d[i * STRIDE + 3], d[i * STRIDE + 4], d[i * STRIDE + 5])
        val flip = b.dot(na) < 0f
        if (b.len2() < 1e-14f) return  // degenerate
        val k = ch.ni
        ch.idx[k] = i0.toShort()
        ch.idx[k + 1] = (if (flip) i2 else i1).toShort()
        ch.idx[k + 2] = (if (flip) i1 else i2).toShort()
        ch.ni += 3
    }

    // ---------- shapes (`m` places the shape: rotation then translation) ----------
    fun box(w: Float, h: Float, d: Float, m: Matrix4, uvTop: Float = 0f) {
        reserve(24, 12)
        val hx = w / 2f; val hy = h / 2f; val hz = d / 2f
        // face: normal, then two tangents scaled to the half sizes
        val f = arrayOf(
            floatArrayOf(1f, 0f, 0f, 0f, 0f, hz, 0f, hy, 0f), floatArrayOf(-1f, 0f, 0f, 0f, 0f, -hz, 0f, hy, 0f),
            floatArrayOf(0f, 1f, 0f, hx, 0f, 0f, 0f, 0f, hz), floatArrayOf(0f, -1f, 0f, hx, 0f, 0f, 0f, 0f, -hz),
            floatArrayOf(0f, 0f, 1f, -hx, 0f, 0f, 0f, hy, 0f), floatArrayOf(0f, 0f, -1f, hx, 0f, 0f, 0f, hy, 0f)
        )
        for ((fi, q) in f.withIndex()) {
            val cx = q[0] * hx; val cy = q[1] * hy; val cz = q[2] * hz
            tn.set(q[0], q[1], q[2]).rot(m)
            val nx = tn.x; val ny = tn.y; val nz = tn.z
            val ids = IntArray(4)
            for (k in 0 until 4) {
                val su = if (k == 1 || k == 2) 1f else -1f
                val sv = if (k >= 2) 1f else -1f
                tp.set(cx + su * q[3] + sv * q[6], cy + su * q[4] + sv * q[7], cz + su * q[5] + sv * q[8]).mul(m)
                val top = fi == 2 && uvTop > 0f
                ids[k] = vert(tp, nx, ny, nz, if (top) (su + 1f) / 2f * uvTop else 0f, if (top) (sv + 1f) / 2f * uvTop else 0f)
            }
            tri(ids[0], ids[1], ids[2]); tri(ids[0], ids[2], ids[3])
        }
    }

    /** Cylinder along y; radii at the top and at the bottom (a cone when one is 0). */
    fun cylinder(rt: Float, rb: Float, h: Float, seg: Int, m: Matrix4) {
        val n = maxOf(3, seg)
        reserve(n * 2 + (n + 1) * 2, n * 4)
        val slope = (rb - rt) / h
        val topIds = IntArray(n)
        val botIds = IntArray(n)
        for (i in 0 until n) {
            val th = i.toFloat() / n * 2f * PI.toFloat()
            val s = sin(th); val cs = cos(th)
            val l = sqrt(s * s + slope * slope + cs * cs)
            tn.set(s / l, slope / l, cs / l).rot(m)
            val nx = tn.x; val ny = tn.y; val nz = tn.z
            tp.set(rt * s, h / 2f, rt * cs).mul(m); topIds[i] = vert(tp, nx, ny, nz)
            tp.set(rb * s, -h / 2f, rb * cs).mul(m); botIds[i] = vert(tp, nx, ny, nz)
        }
        for (i in 0 until n) {
            val j = (i + 1) % n
            tri(topIds[i], botIds[i], botIds[j]); tri(topIds[i], botIds[j], topIds[j])
        }
        for (cap in 0 until 2) {
            val up = cap == 0
            val r = if (up) rt else rb
            if (r <= 0f) continue
            val y = if (up) h / 2f else -h / 2f
            tn.set(0f, if (up) 1f else -1f, 0f).rot(m)
            val nx = tn.x; val ny = tn.y; val nz = tn.z
            tp.set(0f, y, 0f).mul(m)
            val centre = vert(tp, nx, ny, nz)
            val ring = IntArray(n)
            for (i in 0 until n) {
                val th = i.toFloat() / n * 2f * PI.toFloat()
                tp.set(r * sin(th), y, r * cos(th)).mul(m)
                ring[i] = vert(tp, nx, ny, nz)
            }
            for (i in 0 until n) tri(centre, ring[i], ring[(i + 1) % n])
        }
    }

    /** Sphere, or its upper half (a dome) when `cut`. `seg` = segments round the equator (0: chosen from the size). */
    fun sphere(r: Float, cut: Boolean, m: Matrix4, seg: Int = 0) {
        val ws = if (seg > 0) maxOf(5, seg) else if (r < 0.08f) 8 else if (r < 0.25f) 12 else 20
        val hs = if (seg > 0) maxOf(4, Math.round(seg * 0.7f)) else if (r < 0.08f) 6 else if (r < 0.25f) 8 else 14
        reserve((ws + 1) * (hs + 1), ws * hs * 2)
        val thetaLen = if (cut) PI.toFloat() / 2f else PI.toFloat()
        val ids = Array(hs + 1) { IntArray(ws + 1) }
        for (iy in 0..hs) {
            val th = iy.toFloat() / hs * thetaLen
            for (ix in 0..ws) {
                val ph = ix.toFloat() / ws * 2f * PI.toFloat()
                val px = -cos(ph) * sin(th); val py = cos(th); val pz = sin(ph) * sin(th)
                tn.set(px, py, pz).rot(m)
                tp.set(px * r, py * r, pz * r).mul(m)
                ids[iy][ix] = vert(tp, tn.x, tn.y, tn.z)
            }
        }
        for (iy in 0 until hs) for (ix in 0 until ws) {
            val p0 = ids[iy][ix + 1]; val p1 = ids[iy][ix]; val p2 = ids[iy + 1][ix]; val p3 = ids[iy + 1][ix + 1]
            if (iy != 0) tri(p0, p1, p3)
            if (iy != hs - 1 || cut) tri(p1, p2, p3)
        }
    }

    /** A four-sided double pyramid (the gold gems that mark empty places). */
    fun octahedron(r: Float, m: Matrix4) {
        reserve(24, 8)
        val pts = arrayOf(floatArrayOf(r, 0f, 0f), floatArrayOf(-r, 0f, 0f), floatArrayOf(0f, r, 0f), floatArrayOf(0f, -r, 0f), floatArrayOf(0f, 0f, r), floatArrayOf(0f, 0f, -r))
        for (sx in intArrayOf(0, 1)) for (sy in intArrayOf(2, 3)) for (sz in intArrayOf(4, 5)) {
            val p0 = pts[sx]; val p1 = pts[sy]; val p2 = pts[sz]
            na.set(p0[0] + p1[0] + p2[0], p0[1] + p1[1] + p2[1], p0[2] + p2[2] + p1[2]).nor()
            tn.set(na).rot(m)
            val ids = IntArray(3)
            for ((k, p) in arrayOf(p0, p1, p2).withIndex()) { tp.set(p[0], p[1], p[2]).mul(m); ids[k] = vert(tp, tn.x, tn.y, tn.z) }
            tri(ids[0], ids[1], ids[2])
        }
    }

    /** A flat soft ellipse on the floor (alpha `a0` in the middle, 0 at the rim), for the shadow under a piece of furniture. */
    fun blob(cx: Float, y: Float, cz: Float, rx: Float, rz: Float, a0: Float) {
        val n = 20
        reserve(n + 1, n)
        raw(0f, 0f, 0f, a0)
        tp.set(cx, y, cz)
        val centre = vert(tp, 0f, 1f, 0f, alpha = a0)
        val ring = IntArray(n)
        for (i in 0 until n) {
            val th = i.toFloat() / n * 2f * PI.toFloat()
            tp.set(cx + rx * cos(th), y, cz + rz * sin(th))
            ring[i] = vert(tp, 0f, 1f, 0f, alpha = 0f)
        }
        for (i in 0 until n) tri(centre, ring[i], ring[(i + 1) % n])
    }

    /** One upward-facing rectangle centred on the origin at height `y`; its texture coordinates run from 0 to `uv` (along x) and `uvV` (along z). */
    fun quadUp(hx: Float, hz: Float, y: Float, uv: Float, uvV: Float = uv) {
        reserve(4, 2)
        val ids = IntArray(4)
        val xs = floatArrayOf(-hx, hx, hx, -hx)
        val zs = floatArrayOf(-hz, -hz, hz, hz)
        for (k in 0 until 4) {
            tp.set(xs[k], y, zs[k])
            ids[k] = vert(tp, 0f, 1f, 0f, if (k == 1 || k == 2) uv else 0f, if (k >= 2) uvV else 0f)
        }
        tri(ids[0], ids[1], ids[2]); tri(ids[0], ids[2], ids[3])
    }

    /** A floor like `quadUp` but with its four corners rounded by `r`. */
    fun roundedUp(hx: Float, hz: Float, r: Float, y: Float, uv: Float, uvV: Float = uv) {
        val n = 8
        reserve(4 * (n + 1) + 1, 4 * (n + 1))
        fun at(x: Float, z: Float): Int { tp.set(x, y, z); return vert(tp, 0f, 1f, 0f, (x + hx) / (2f * hx) * uv, (z + hz) / (2f * hz) * uvV) }
        val centre = at(0f, 0f)
        val ring = ArrayList<Int>()
        for (q in 0 until 4) {
            val cx = if (q == 0 || q == 3) hx - r else r - hx
            val cz = if (q < 2) hz - r else r - hz
            for (k in 0..n) {
                val a = (q + k.toFloat() / n) * PI.toFloat() / 2f
                ring.add(at(cx + r * cos(a), cz + r * sin(a)))
            }
        }
        for (i in ring.indices) tri(centre, ring[i], ring[(i + 1) % ring.size])
    }

    /** A triangle of the painted backdrop: corners in screen space (-1..1), each with its own colour. */
    fun flat(x0: Float, y0: Float, c0: Color, x1: Float, y1: Float, c1: Color, x2: Float, y2: Float, c2: Color) {
        reserve(3, 1)
        fun at(x: Float, y: Float, c: Color): Int {
            cr = srgbToLinear(c.r); cg = srgbToLinear(c.g); cb = srgbToLinear(c.b); ca = 1f; sr = 0f; sg = 0f; sb = 0f; shin = 1f; emi = 0f
            tp.set(x, y, 0f)
            return vert(tp, 0f, 0f, 1f)
        }
        tri(at(x0, y0, c0), at(x1, y1, c1), at(x2, y2, c2))
    }

    fun isEmpty() = chunks.all { it.ni == 0 }

    fun build(): List<Mesh> {
        val out = ArrayList<Mesh>()
        for (ch in chunks) {
            if (ch.ni == 0) continue
            val mesh = Mesh(true, ch.n, ch.ni, ATTRS)
            mesh.setVertices(ch.v, 0, ch.n * STRIDE)
            mesh.setIndices(ch.idx, 0, ch.ni)
            out.add(mesh)
        }
        return out
    }

    companion object {
        const val STRIDE = 17
        private const val LIMIT = 60000
        val ATTRS = VertexAttributes(
            VertexAttribute(VertexAttributes.Usage.Generic, 3, "a_pos"),
            VertexAttribute(VertexAttributes.Usage.Generic, 3, "a_nor"),
            VertexAttribute(VertexAttributes.Usage.Generic, 4, "a_col"),
            VertexAttribute(VertexAttributes.Usage.Generic, 3, "a_spec"),
            VertexAttribute(VertexAttributes.Usage.Generic, 2, "a_mat"),
            VertexAttribute(VertexAttributes.Usage.Generic, 2, "a_uv")
        )
    }
}

/** Light of one frame: a sky/ground pair, a sun and up to three point lights; colours already in linear light. */
class Lights {
    val sky = floatArrayOf(1f, 1f, 1f)
    val ground = floatArrayOf(0.5f, 0.5f, 0.5f)
    val sunDir = Vector3(0.4f, 0.8f, 0.5f)
    val sunCol = floatArrayOf(1f, 1f, 1f)
    val pos = Array(3) { Vector3() }
    /** rgb already multiplied by the intensity, then the distance where the light ends */
    val col = Array(3) { floatArrayOf(0f, 0f, 0f, 0f) }
}

/** The shader and the draw calls of the 3D palace: lighting like the web version's THREE scene (hemisphere + sun + point lights, linear light, sRGB out). */
class Gfx3D : Disposable {
    val shader: ShaderProgram
    val ok: Boolean
    private val white: Texture
    private val tmp = Matrix4()

    init {
        ShaderProgram.pedantic = false
        shader = ShaderProgram(VS, FS)
        ok = shader.isCompiled
        if (!ok) Gdx.app.error("Gfx3D", "shader: " + shader.log)
        val pm = Pixmap(1, 1, Pixmap.Format.RGBA8888)
        pm.setColor(Color.WHITE)
        pm.fill()
        white = Texture(pm)
        pm.dispose()
    }

    fun begin(cam: Camera, l: Lights, fogNear: Float, fogFar: Float, fog: Color) {
        shader.bind()
        shader.setUniformMatrix("u_proj", cam.combined)
        shader.setUniformf("u_eye", cam.position.x, cam.position.y, cam.position.z)
        shader.setUniformf("u_sky", l.sky[0], l.sky[1], l.sky[2])
        shader.setUniformf("u_ground", l.ground[0], l.ground[1], l.ground[2])
        shader.setUniformf("u_sunDir", l.sunDir.x, l.sunDir.y, l.sunDir.z)
        shader.setUniformf("u_sunCol", l.sunCol[0], l.sunCol[1], l.sunCol[2])
        for (i in 0 until 3) {
            shader.setUniformf("u_p$i", l.pos[i].x, l.pos[i].y, l.pos[i].z)
            val c = l.col[i]
            shader.setUniformf("u_c$i", c[0], c[1], c[2], c[3])
        }
        shader.setUniformf("u_fog", fogNear, fogFar)
        shader.setUniformf("u_fogCol", srgbToLinear(fog.r), srgbToLinear(fog.g), srgbToLinear(fog.b))
    }

    /** For the painted backdrop: screen coordinates, the colours as they are, no light, no fog. */
    fun beginFlat() {
        shader.bind()
        shader.setUniformMatrix("u_proj", tmp.idt())
        shader.setUniformf("u_eye", 0f, 0f, 1f)
        shader.setUniformf("u_sky", 1f, 1f, 1f)
        shader.setUniformf("u_ground", 1f, 1f, 1f)
        shader.setUniformf("u_sunCol", 0f, 0f, 0f)
        for (i in 0 until 3) shader.setUniformf("u_c$i", 0f, 0f, 0f, 0f)
        shader.setUniformf("u_fog", 1000f, 1001f)
    }

    fun draw(meshes: List<Mesh>, model: Matrix4, gray: Float = 0f, tex: Texture? = null) {
        (tex ?: white).bind(0)
        shader.setUniformi("u_tex", 0)
        shader.setUniformMatrix("u_model", model)
        shader.setUniformf("u_gray", gray)
        for (m in meshes) m.render(shader, GL20.GL_TRIANGLES)
    }

    fun drawAt(meshes: List<Mesh>, x: Float, y: Float, z: Float, gray: Float = 0f) {
        tmp.setToTranslation(x, y, z)
        draw(meshes, tmp, gray)
    }

    /** Alpha pass: blending on, depth writes off. */
    fun beginAlpha() {
        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)
        Gdx.gl.glDepthMask(false)
    }

    fun endAlpha() {
        Gdx.gl.glDepthMask(true)
        Gdx.gl.glDisable(GL20.GL_BLEND)
    }

    override fun dispose() {
        shader.dispose()
        white.dispose()
    }

    companion object {
        const val VS = """
attribute vec3 a_pos;
attribute vec3 a_nor;
attribute vec4 a_col;
attribute vec3 a_spec;
attribute vec2 a_mat;
attribute vec2 a_uv;
uniform mat4 u_proj;
uniform mat4 u_model;
varying vec3 v_pos;
varying vec3 v_nor;
varying vec4 v_col;
varying vec3 v_spec;
varying vec2 v_mat;
varying vec2 v_uv;
void main() {
  vec4 wp = u_model * vec4(a_pos, 1.0);
  v_pos = wp.xyz;
  v_nor = (u_model * vec4(a_nor, 0.0)).xyz;
  v_col = a_col;
  v_spec = a_spec;
  v_mat = a_mat;
  v_uv = a_uv;
  gl_Position = u_proj * wp;
}
"""
        const val FS = """
#ifdef GL_ES
#ifdef GL_FRAGMENT_PRECISION_HIGH
precision highp float;
#else
precision mediump float;
#endif
#endif
varying vec3 v_pos;
varying vec3 v_nor;
varying vec4 v_col;
varying vec3 v_spec;
varying vec2 v_mat;
varying vec2 v_uv;
uniform sampler2D u_tex;
uniform vec3 u_eye;
uniform vec3 u_sky;
uniform vec3 u_ground;
uniform vec3 u_sunDir;
uniform vec3 u_sunCol;
uniform vec3 u_p0;
uniform vec3 u_p1;
uniform vec3 u_p2;
uniform vec4 u_c0;
uniform vec4 u_c1;
uniform vec4 u_c2;
uniform float u_gray;
uniform vec2 u_fog;
uniform vec3 u_fogCol;

void light(vec3 L, vec3 lc, vec3 n, vec3 v, float shin, inout vec3 diff, inout vec3 spec) {
  float nl = max(dot(n, L), 0.0);
  if (nl <= 0.0) return;
  diff += lc * nl;
  vec3 h = normalize(L + v);
  float nh = max(dot(n, h), 0.0);
  spec += lc * nl * (0.25 * (shin * 0.5 + 1.0) * pow(nh, shin));
}

void plight(vec3 p, vec4 c, vec3 n, vec3 v, float shin, inout vec3 diff, inout vec3 spec) {
  if (c.w <= 0.0) return;
  vec3 d = p - v_pos;
  float dist = length(d);
  if (dist >= c.w || dist < 0.0001) return;
  float att = 1.0 - dist / c.w;
  light(d / dist, c.rgb * att * att, n, v, shin, diff, spec);
}

void main() {
  vec3 n = normalize(v_nor);
  vec3 tex = texture2D(u_tex, v_uv).rgb;
  vec3 alb = v_col.rgb * pow(tex, vec3(2.2));
  vec3 emi = v_col.rgb * v_mat.y;
  if (u_gray > 0.0) {
    float ls = dot(pow(alb, vec3(1.0 / 2.2)), vec3(0.3, 0.59, 0.11));
    float gs = 0.149 + 0.66 * ls;
    alb = mix(alb, vec3(pow(gs, 2.2)), u_gray);
    emi = mix(emi, vec3(0.0), u_gray);
  }
  vec3 v = normalize(u_eye - v_pos);
  vec3 diff = mix(u_ground, u_sky, 0.5 * n.y + 0.5);
  vec3 spec = vec3(0.0);
  light(normalize(u_sunDir), u_sunCol, n, v, v_mat.x, diff, spec);
  plight(u_p0, u_c0, n, v, v_mat.x, diff, spec);
  plight(u_p1, u_c1, n, v, v_mat.x, diff, spec);
  plight(u_p2, u_c2, n, v, v_mat.x, diff, spec);
  vec3 col = alb * diff + spec * v_spec + emi;
  float fd = length(u_eye - v_pos);
  float f = clamp((fd - u_fog.x) / max(u_fog.y - u_fog.x, 0.001), 0.0, 1.0);
  col = mix(col, u_fogCol, f);
  gl_FragColor = vec4(pow(max(col, vec3(0.0)), vec3(1.0 / 2.2)), v_col.a);
}
"""
    }
}
