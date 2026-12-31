package com.pugroups.charara

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.Mesh
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.glutils.FrameBuffer
import com.badlogic.gdx.graphics.glutils.ShaderProgram
import com.badlogic.gdx.math.Matrix3
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.Vector3
import com.badlogic.gdx.utils.Disposable
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/**
 * The solid pictures of the games: lit shapes with shine and shadows, drawn into a part of the screen between two pieces of flat drawing.
 *
 * World coordinates are the design units of the screen with y turned round, so a thing at the design point (x, y) stands at (x, -y); z rises
 * out of the board towards the player. [front] looks straight at the board (nothing gets smaller with distance, a finger is where it seems to
 * be); [board] looks down at a slant. [project] and [pick] go between the world and the screen.
 *
 * Use: `front(...)` or `board(...)`, then any number of [draw], then [flush].
 */
internal class Solid(private val ui: Ui) : Disposable {
    private class Cmd {
        lateinit var mesh: Mesh
        val m = Matrix4()
        val tint = Color()
        var alpha = 1f
        var glow = 0f
        var count = -1
        var shadow = true
        var clip = false
        val up = Vector3()
        var lo = 0f
        var hi = 0f
        var glass = false
    }
    private val pool = ArrayList<Cmd>()
    private var used = 0

    private val pv = Matrix4()
    private val inv = Matrix4()
    private val eye = Vector3()
    private var persp = false
    private var ax = 0f; private var ay = 0f; private var aw = 1f; private var ah = 1f
    private val light = Matrix4()
    private var shadowOn = false
    private var fb: FrameBuffer? = null
    private val a = Vector3()
    private val b = Vector3()
    private val n3 = Matrix3()
    private val tmp = Matrix4()

    // ---------- cameras ----------
    /** Looks straight at the part (x, y, w, h) of the screen. */
    fun front(x: Float, y: Float, w: Float, h: Float) {
        ax = x; ay = y; aw = w; ah = h; persp = false; used = 0; shadowOn = false
        pv.idt()
        val v = pv.`val`
        v[Matrix4.M00] = 2f / w; v[Matrix4.M03] = -(2f * x + w) / w
        v[Matrix4.M11] = 2f / h; v[Matrix4.M13] = (2f * y + h) / h
        v[Matrix4.M22] = -1f / 1500f; v[Matrix4.M23] = 0f
        eye.set(0f, 0f, 1f)
        inv.set(pv).inv()
    }

    /**
     * Looks down at the board from below its lower edge, `tilt` degrees away from straight down, so that the part (x0, y0)..(x1, y1) of the design plane,
     * up to `high` above it, just fits into the part (x, y, w, h) of the screen.
     */
    fun board(x: Float, y: Float, w: Float, h: Float, x0: Float, y0: Float, x1: Float, y1: Float, tilt: Float, high: Float = 0f, fov: Float = 15f, shadows: Boolean = true) {
        ax = x; ay = y; aw = w; ah = h; persp = true; used = 0
        val t = Math.toRadians(tilt.toDouble()).toFloat()
        val f = 1f / tan(Math.toRadians(fov / 2.0)).toFloat()
        var cx = (x0 + x1) / 2f
        var cy = -(y0 + y1) / 2f
        var dist = maxOf(x1 - x0, y1 - y0) * f
        repeat(14) {
            camera(cx, cy, dist, t, f)
            var lx = 9f; var hx = -9f; var ly = 9f; var hy = -9f
            for (i in 0 until 8) {
                a.set(if (i and 1 == 0) x0 else x1, -(if (i and 2 == 0) y0 else y1), if (i and 4 == 0) 0f else high).prj(pv)
                lx = minOf(lx, a.x); hx = maxOf(hx, a.x); ly = minOf(ly, a.y); hy = maxOf(hy, a.y)
            }
            dist *= maxOf((hx - lx) / 2f, (hy - ly) / 2f).coerceIn(0.5f, 2f)
            cx += (hx + lx) / 2f * dist / f * (if (w > h) w / h else 1f) * 0.9f
            cy += (hy + ly) / 2f * dist / f * (if (h > w) h / w else 1f) * 0.9f / cos(t)
        }
        camera(cx, cy, dist, t, f)
        inv.set(pv).inv()
        shadowOn = shadows
        if (shadows) {
            // the light sees the same part of the board
            val mx = (x0 + x1) / 2f; val my = -(y0 + y1) / 2f
            val rad = kotlin.math.hypot(x1 - x0, y1 - y0) / 2f + high
            tmp.setToLookAt(a.set(LIGHT).scl(rad * 2f).add(mx, my, 0f), b.set(mx, my, 0f), Vector3.Y)
            light.setToOrtho(-rad, rad, -rad, rad, 0.1f, rad * 4f).mul(tmp)
        }
    }

    /** Looks straight at z = 0 round the middle of the part (x, y, w, h) from `dist` away: there a design unit is a design unit, nearer things are larger. */
    fun near(x: Float, y: Float, w: Float, h: Float, dist: Float, reach: Float) {
        ax = x; ay = y; aw = w; ah = h; persp = true; used = 0
        val cx = x + w / 2f; val cy = -(y + h / 2f)
        camera(cx, cy, dist, 0f, 2f * dist / minOf(w, h))
        inv.set(pv).inv()
        shadowOn = true
        tmp.setToLookAt(a.set(LIGHT).scl(reach * 2f).add(cx, cy, 0f), b.set(cx, cy, 0f), Vector3.Y)
        light.setToOrtho(-reach, reach, -reach, reach, 0.1f, reach * 4f).mul(tmp)
    }

    private fun camera(cx: Float, cy: Float, dist: Float, t: Float, f: Float) {
        eye.set(cx, cy - sin(t) * dist, cos(t) * dist)
        val near = dist * 0.2f; val far = dist * 3f
        pv.idt()
        val v = pv.`val`
        // the smaller side of the screen part decides how wide the view is
        val fx = if (aw > ah) f * ah / aw else f
        val fy = if (ah > aw) f * aw / ah else f
        v[Matrix4.M00] = fx; v[Matrix4.M11] = fy
        v[Matrix4.M22] = -(far + near) / (far - near); v[Matrix4.M23] = -2f * far * near / (far - near)
        v[Matrix4.M32] = -1f; v[Matrix4.M33] = 0f
        tmp.setToLookAt(eye, a.set(cx, cy, 0f), Vector3.Y)
        pv.mul(tmp)
    }

    /** Where the world point is seen, in design units; z of the result is only good for comparing depths. */
    fun project(x: Float, y: Float, z: Float = 0f, out: Vector3 = Vector3()): Vector3 {
        out.set(x, -y, z).prj(pv)
        return out.set(ax + (out.x + 1f) / 2f * aw, ay + (1f - out.y) / 2f * ah, out.z)
    }

    /** The design point at height z above the board that lies under the point (x, y) of the screen. */
    fun pick(x: Float, y: Float, z: Float = 0f, out: Vector3 = Vector3()): Vector3 {
        val nx = (x - ax) / aw * 2f - 1f; val ny = 1f - (y - ay) / ah * 2f
        a.set(nx, ny, -1f).prj(inv); b.set(nx, ny, 1f).prj(inv)
        val k = if (kotlin.math.abs(b.z - a.z) < 1e-5f) 0f else (z - a.z) / (b.z - a.z)
        return out.set(a.x + (b.x - a.x) * k, -(a.y + (b.y - a.y) * k), z)
    }

    // ---------- things ----------
    private fun cmd(mesh: Mesh, m: Matrix4, c: Color, alpha: Float): Cmd {
        if (used == pool.size) pool.add(Cmd())
        val d = pool[used++]
        d.mesh = mesh; d.m.set(m); d.tint.set(c); d.alpha = alpha; d.glow = 0f; d.count = -1; d.shadow = alpha > 0.6f; d.clip = false; d.glass = false
        return d
    }

    /** `count`: how many corners of the mesh to use (-1: all); `glow` adds light of its own. */
    fun draw(mesh: Mesh, m: Matrix4, c: Color, alpha: Float = 1f, glow: Float = 0f, shadow: Boolean = true, count: Int = -1) {
        val d = cmd(mesh, m, c, alpha); d.glow = glow; d.count = count; if (!shadow) d.shadow = false
    }

    /** A clear thing: only its shine and its edges are seen. Drawn after everything else. */
    fun glass(mesh: Mesh, m: Matrix4, c: Color, alpha: Float = 1f) { cmd(mesh, m, c, alpha).also { it.glass = true; it.shadow = false } }

    /** The part of a vessel's inside between the heights `lo` and `hi` along its own axis, with a level surface: `up` is where up is for the liquid. */
    fun liquid(mesh: Mesh, m: Matrix4, c: Color, lo: Float, hi: Float, up: Vector3) {
        val d = cmd(mesh, m, c, 1f); d.clip = true; d.lo = lo; d.hi = hi; d.up.set(up); d.shadow = false
    }

    // ---------- drawing ----------
    fun flush() {
        val gl = Gdx.gl
        ui.batch.end()
        val s = shader()
        gl.glEnable(GL20.GL_DEPTH_TEST); gl.glDepthFunc(GL20.GL_LEQUAL); gl.glDepthMask(true)
        gl.glEnable(GL20.GL_CULL_FACE); gl.glCullFace(GL20.GL_BACK); gl.glDisable(GL20.GL_BLEND)
        if (shadowOn) shadows(gl)
        val vp = ui.viewport
        val px = vp.screenWidth / ui.w
        val vx = vp.screenX + ((ui.ox + ax) * px).toInt(); val vy = vp.screenY + ((ui.h - ay - ah) * px).toInt()
        val vw = (aw * px).toInt(); val vh = (ah * px).toInt()
        gl.glViewport(vx, vy, vw, vh)
        gl.glEnable(GL20.GL_SCISSOR_TEST); gl.glScissor(vx, vy, vw, vh)
        gl.glClear(GL20.GL_DEPTH_BUFFER_BIT)
        s.bind()
        s.setUniformMatrix("u_pv", pv)
        s.setUniformf("u_eye", eye.x, eye.y, eye.z, if (persp) 1f else 0f)
        s.setUniformf("u_light", LIGHT.x, LIGHT.y, LIGHT.z)
        s.setUniformf("u_sh", if (shadowOn) 1f / MAP else 0f)
        if (shadowOn) { s.setUniformMatrix("u_lpv", light); fb!!.colorBufferTexture.bind(0); s.setUniformi("u_map", 0) } else s.setUniformi("u_map", 0)
        for (i in 0 until used) { val c = pool[i]; if (!c.glass && c.alpha >= 0.999f) one(gl, s, c) }
        gl.glEnable(GL20.GL_BLEND)
        gl.glBlendFunc(GL20.GL_ONE, GL20.GL_ONE_MINUS_SRC_ALPHA)
        for (i in 0 until used) { val c = pool[i]; if (!c.glass && c.alpha < 0.999f && c.alpha > 0.004f) one(gl, s, c) }
        gl.glDepthMask(false)
        for (i in 0 until used) { val c = pool[i]; if (c.glass) one(gl, s, c) }
        gl.glDepthMask(true)
        gl.glDisable(GL20.GL_SCISSOR_TEST); gl.glDisable(GL20.GL_CULL_FACE); gl.glDisable(GL20.GL_DEPTH_TEST)
        used = 0
        vp.apply()
        ui.batch.projectionMatrix = ui.camera.combined
        ui.batch.begin()
        // what is drawn next must not trust the state that the batch remembers
        ui.batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)
    }

    private fun one(gl: GL20, s: ShaderProgram, c: Cmd) {
        s.setUniformMatrix("u_model", c.m)
        s.setUniformMatrix("u_nor", n3.set(c.m).inv().transpose())
        s.setUniformf("u_tint", c.tint.r, c.tint.g, c.tint.b, c.alpha)
        s.setUniformf("u_fx", c.glow, if (c.glass) 1f else 0f, if (c.clip) 1f else 0f, 0f)
        if (c.clip) {
            // heights along the vessel's axis, measured level
            a.set(0f, 0f, 1f).rot(c.m).nor()
            val scale = b.set(0f, 0f, 1f).rot(c.m).len()
            c.m.getTranslation(b)
            val k = maxOf(0.12f, a.dot(c.up)) * scale
            s.setUniformf("u_cut", c.up.x / k, c.up.y / k, c.up.z / k, -(c.up.x * b.x + c.up.y * b.y + c.up.z * b.z) / k)
            s.setUniformf("u_span", c.lo, c.hi)
            s.setUniformf("u_up", c.up)
            // the far side of the inside is seen through the cut: it is coloured as the surface
            gl.glCullFace(GL20.GL_FRONT)
            c.mesh.render(s, GL20.GL_TRIANGLES)
            gl.glCullFace(GL20.GL_BACK)
        }
        if (c.count >= 0) c.mesh.render(s, GL20.GL_TRIANGLES, 0, c.count) else c.mesh.render(s, GL20.GL_TRIANGLES)
    }

    private fun shadows(gl: GL20) {
        val f = fb ?: FrameBuffer(Pixmap.Format.RGBA8888, MAP, MAP, true).also { fb = it }
        f.begin()
        gl.glClearColor(1f, 1f, 1f, 1f)
        gl.glClear(GL20.GL_COLOR_BUFFER_BIT or GL20.GL_DEPTH_BUFFER_BIT)
        val s = depth()
        s.bind()
        s.setUniformMatrix("u_pv", light)
        for (i in 0 until used) {
            val c = pool[i]
            if (!c.shadow) continue
            s.setUniformMatrix("u_model", c.m)
            if (c.count >= 0) c.mesh.render(s, GL20.GL_TRIANGLES, 0, c.count) else c.mesh.render(s, GL20.GL_TRIANGLES)
        }
        f.end()
    }

    override fun dispose() { fb?.dispose(); fb = null; main?.dispose(); main = null; dark?.dispose(); dark = null }

    private var main: ShaderProgram? = null
    private var dark: ShaderProgram? = null
    private fun shader() = main ?: make(VERT, FRAG).also { main = it }
    private fun depth() = dark ?: make(DVERT, DFRAG).also { dark = it }
    private fun make(v: String, f: String): ShaderProgram {
        ShaderProgram.pedantic = false
        val s = ShaderProgram(v, f)
        check(s.isCompiled) { "shader: " + s.log }
        return s
    }

    companion object {
        /** Where the light comes from: the upper left, over the player's shoulder. */
        val LIGHT: Vector3 = Vector3(-0.42f, 0.5f, 1f).nor()
        private const val MAP = 1024

        private const val PREC = "#ifdef GL_ES\n#ifdef GL_FRAGMENT_PRECISION_HIGH\nprecision highp float;\n#else\nprecision mediump float;\n#endif\n#endif\n"

        private const val DVERT = "attribute vec3 a_position; uniform mat4 u_pv; uniform mat4 u_model; varying float v_d;\n" +
            "void main() { gl_Position = u_pv * (u_model * vec4(a_position, 1.0)); v_d = gl_Position.z * 0.5 + 0.5; }"
        private const val DFRAG = PREC + "varying float v_d;\nvoid main() { float d = clamp(v_d, 0.0, 0.9999); vec3 e = fract(d * vec3(1.0, 255.0, 65025.0)); e.xy -= e.yz / 255.0; gl_FragColor = vec4(e, 1.0); }"

        private const val VERT = """
attribute vec3 a_position; attribute vec3 a_normal; attribute vec4 a_color; attribute vec4 a_mat;
uniform mat4 u_pv; uniform mat4 u_model; uniform mat3 u_nor; uniform mat4 u_lpv; uniform vec4 u_cut;
varying vec3 v_pos; varying vec3 v_nor; varying vec4 v_col; varying vec4 v_mat; varying vec3 v_obj; varying vec3 v_shp; varying float v_h;
void main() {
  vec4 w = u_model * vec4(a_position, 1.0);
  v_pos = w.xyz; v_nor = u_nor * a_normal; v_col = a_color; v_mat = a_mat; v_obj = a_position;
  v_shp = (u_lpv * w).xyz * 0.5 + 0.5;
  v_h = dot(u_cut.xyz, w.xyz) + u_cut.w;
  gl_Position = u_pv * w;
}"""

        private const val FRAG = PREC + """
varying vec3 v_pos; varying vec3 v_nor; varying vec4 v_col; varying vec4 v_mat; varying vec3 v_obj; varying vec3 v_shp; varying float v_h;
uniform vec4 u_eye; uniform vec3 u_light; uniform vec4 u_tint; uniform vec4 u_fx; uniform float u_sh; uniform sampler2D u_map; uniform vec2 u_span; uniform vec3 u_up;
float dep(vec2 p) { return dot(texture2D(u_map, p).rgb, vec3(1.0, 1.0 / 255.0, 1.0 / 65025.0)); }
float shade(float ndl) {
  if (u_sh <= 0.0 || v_shp.x < 0.0 || v_shp.x > 1.0 || v_shp.y < 0.0 || v_shp.y > 1.0) return 1.0;
  float z = v_shp.z - (0.0026 + 0.004 * (1.0 - ndl));
  float s = 0.0;
  s += step(z, dep(v_shp.xy + vec2(-0.9, -0.4) * u_sh)); s += step(z, dep(v_shp.xy + vec2(0.4, -0.9) * u_sh));
  s += step(z, dep(v_shp.xy + vec2(0.9, 0.4) * u_sh)); s += step(z, dep(v_shp.xy + vec2(-0.4, 0.9) * u_sh));
  s += step(z, dep(v_shp.xy + vec2(-2.0, 0.8) * u_sh)); s += step(z, dep(v_shp.xy + vec2(2.0, -0.8) * u_sh));
  s += step(z, dep(v_shp.xy + vec2(0.8, 2.0) * u_sh)); s += step(z, dep(v_shp.xy + vec2(-0.8, -2.0) * u_sh));
  return s / 8.0;
}
float hash(vec2 p) { return fract(sin(dot(p, vec2(12.9898, 78.233))) * 43758.5453); }
float noise(vec2 p) { vec2 i = floor(p); vec2 f = fract(p); f = f * f * (3.0 - 2.0 * f);
  return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x), mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), f.x), f.y); }
vec3 around(vec3 r) {
  // a room: a pale floor, a bright ceiling and one large lamp
  float up = r.y * 0.55 + r.z * 0.6;
  vec3 e = mix(vec3(0.20, 0.17, 0.16), vec3(0.62, 0.68, 0.78), smoothstep(-0.6, 0.9, up));
  float l = smoothstep(0.80, 0.93, dot(r, u_light));
  float side = smoothstep(0.80, 0.90, dot(r, vec3(0.86, 0.10, 0.50)));
  return e + vec3(1.0, 0.97, 0.9) * l * 1.5 + vec3(0.5, 0.6, 0.75) * side * 0.6;
}
void main() {
  vec3 n = normalize(v_nor);
  vec3 v = u_eye.w > 0.5 ? normalize(u_eye.xyz - v_pos) : u_eye.xyz;
  float gloss = v_mat.x; float metal = v_mat.y; float wood = v_mat.z;
  vec3 base = mix(v_col.rgb, v_col.rgb * u_tint.rgb, v_col.a);
  if (u_fx.z > 0.5) {
    if (v_h < u_span.x || v_h > u_span.y) discard;
    if (!gl_FrontFacing) { n = u_up; base = mix(u_tint.rgb, vec3(1.0), 0.28); }
    else base = u_tint.rgb * (0.80 + 0.20 * smoothstep(u_span.x, u_span.x + 14.0, v_h)) + vec3(0.10) * smoothstep(u_span.y - 3.0, u_span.y, v_h);
    gloss = 0.55; metal = 0.0; wood = 0.0;
  }
  if (wood > 0.45 && wood < 0.55) {
    // strands laid round each other: v_col.rg is the cosine and the sine of where we are across one
    vec2 k = normalize(v_col.rg * 2.0 - 1.0 + 1e-4);
    float groove = smoothstep(0.35, 1.0, -k.x);
    base = u_tint.rgb * mix(1.04, 0.42, groove) * (1.0 + 0.13 * k.y);
    base *= 0.94 + 0.12 * noise(v_obj.xy * 1.1);
  } else if (wood > 0.55) {
    vec2 q = v_obj.xy;
    float warp = noise(q * vec2(0.012, 0.06)) * 3.2;
    float ring = abs(fract(q.y * 0.055 + warp + noise(q * vec2(0.02, 0.3)) * 0.35) - 0.5) * 2.0;
    float fine = noise(q * vec2(0.05, 1.3));
    base *= mix(1.0, 0.70 + 0.30 * smoothstep(0.05, 0.75, ring) + 0.13 * (fine - 0.5), clamp((wood - 0.55) * 2.6, 0.0, 1.0));
    gloss *= 0.7 + 0.5 * fine;
  }
  base *= base;
  float ndl = dot(n, u_light);
  float sh = ndl > 0.0 ? shade(ndl) : 0.0;
  float ndv = max(dot(n, v), 0.0);
  vec3 r = reflect(-v, n);
  vec3 env = around(r);
  float fres = 0.04 + 0.96 * pow(1.0 - ndv, 5.0);
  vec3 h = normalize(u_light + v);
  float spec = pow(max(dot(n, h), 0.0), mix(10.0, 260.0, gloss * gloss)) * gloss * (0.4 + gloss) * sh;
  vec3 amb = mix(vec3(0.24, 0.21, 0.22), vec3(0.42, 0.45, 0.52), n.z * 0.35 + n.y * 0.25 + 0.5);
  vec3 dif = base * (amb + vec3(1.0, 0.95, 0.86) * max(ndl, 0.0) * sh * 0.80 + vec3(0.10, 0.12, 0.16) * max(dot(n, vec3(0.8, -0.2, 0.55)), 0.0));
  vec3 met = base * env * (0.55 + 0.45 * sh) * 1.25 + base * vec3(1.0, 0.95, 0.88) * max(ndl, 0.0) * sh * 0.28;
  vec3 col = mix(dif + env * env * fres * gloss * 0.55, met, metal) + vec3(1.0, 0.97, 0.9) * spec * mix(0.9, 1.6, metal);
  col += base * (v_mat.w + u_fx.x);
  if (u_fx.y > 0.5) {
    // glass
    float edge = pow(1.0 - ndv, 2.2);
    float al = clamp(edge * 0.75 + 0.05, 0.0, 0.85) * u_tint.a;
    vec3 g = u_tint.rgb * al * (0.6 + 0.4 * n.y) + env * env * (0.05 + 0.40 * fres) * u_tint.a + vec3(1.0) * spec * 0.9 * u_tint.a;
    gl_FragColor = vec4(sqrt(max(g, 0.0)) * (al * 0.4 + 0.6) * min(1.0, al * 2.2 + spec + 0.12), min(1.0, al * 0.55));
    return;
  }
  gl_FragColor = vec4(sqrt(clamp(col, 0.0, 1.0)) * u_tint.a, u_tint.a);
}"""
    }
}
