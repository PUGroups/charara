package com.pugroups.charara

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.Mesh
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureRegion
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
        var top = false
        val up = Vector3()
        var lo = 0f
        var hi = 0f
        var glass = false
        var flat = false
        var cast: Mesh? = null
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
        val near = maxOf(dist * 0.2f, dist - 1700f); val far = dist + 2600f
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
        if (used >= done.size) done = done.copyOf(done.size * 2)
        val d = pool[used++]
        d.mesh = mesh; d.m.set(m); d.tint.set(c); d.alpha = alpha; d.glow = 0f; d.count = -1; d.shadow = alpha > 0.6f; d.clip = false; d.glass = false; d.flat = false; d.cast = null
        return d
    }

    /**
     * `count`: how many corners of the mesh to use (-1: all); `glow` adds light of its own. `flat`: a large dull thing such as the ground, drawn without
     * reflections and after the rest, so that nothing is worked out twice. `cast`: a simpler shape that throws the shadow instead.
     */
    fun draw(mesh: Mesh, m: Matrix4, c: Color, alpha: Float = 1f, glow: Float = 0f, shadow: Boolean = true, count: Int = -1, flat: Boolean = false, cast: Mesh? = null) {
        val d = cmd(mesh, m, c, alpha); d.glow = glow; d.count = count; d.flat = flat; d.cast = cast; if (!shadow) d.shadow = false
    }

    /** A clear thing: only its shine and its edges are seen. Drawn after everything else. */
    fun glass(mesh: Mesh, m: Matrix4, c: Color, alpha: Float = 1f) { cmd(mesh, m, c, alpha).also { it.glass = true; it.shadow = false } }

    /** The part of a vessel's inside between the heights `lo` and `hi` over its foot, as level as the liquid lies: `up` is where up is for it. `top`: nothing lies on it, so its surface is seen. */
    fun liquid(mesh: Mesh, m: Matrix4, c: Color, lo: Float, hi: Float, up: Vector3, top: Boolean) {
        val d = cmd(mesh, m, c, 1f); d.clip = true; d.top = top; d.lo = lo; d.hi = hi; d.up.set(up); d.shadow = false
    }

    // ---------- drawing ----------
    fun flush() {
        watch()
        val gl = Gdx.gl
        ui.batch.end()
        gl.glEnable(GL20.GL_DEPTH_TEST); gl.glDepthFunc(GL20.GL_LEQUAL); gl.glDepthMask(true)
        gl.glEnable(GL20.GL_CULL_FACE); gl.glCullFace(GL20.GL_BACK); gl.glDisable(GL20.GL_BLEND)
        if (shadowOn) shadows(gl)
        val vp = ui.viewport
        val px = vp.screenWidth / ui.w
        val vx = vp.screenX + ((ui.ox + ax) * px).toInt(); val vy = vp.screenY + ((ui.h - ay - ah) * px).toInt()
        val vw = (aw * px).toInt(); val vh = (ah * px).toInt()
        // a slow phone draws fewer points and stretches them
        val small = if (level == 0) null else canvas((vw * SCALE[level]).toInt(), (vh * SCALE[level]).toInt())
        if (small != null) {
            small.begin()
            gl.glClearColor(0f, 0f, 0f, 0f)
            gl.glClear(GL20.GL_COLOR_BUFFER_BIT or GL20.GL_DEPTH_BUFFER_BIT)
        } else {
            gl.glViewport(vx, vy, vw, vh)
            gl.glEnable(GL20.GL_SCISSOR_TEST); gl.glScissor(vx, vy, vw, vh)
            gl.glClear(GL20.GL_DEPTH_BUFFER_BIT)
        }
        // solid things first, the ground under them after that: what is hidden costs nothing then
        val solid = use(0)
        pass(gl, solid) { !it.glass && !it.clip && !it.flat && it.alpha >= 0.999f }
        if (any { it.flat }) pass(gl, use(1)) { it.flat }
        if (any { it.clip }) { val c = use(2); pass(gl, c) { it.clip } }
        if (any { it.glass || (!it.clip && !it.flat && it.alpha < 0.999f) }) {
            gl.glEnable(GL20.GL_BLEND)
            gl.glBlendFunc(GL20.GL_ONE, GL20.GL_ONE_MINUS_SRC_ALPHA)
            val s = use(0)
            pass(gl, s) { !it.glass && !it.flat && !it.clip && it.alpha < 0.999f && it.alpha > 0.004f }
            gl.glDepthMask(false)
            if (any { it.glass }) pass(gl, use(3)) { it.glass }
            gl.glDepthMask(true)
        }
        gl.glDisable(GL20.GL_SCISSOR_TEST); gl.glDisable(GL20.GL_CULL_FACE); gl.glDisable(GL20.GL_DEPTH_TEST)
        used = 0
        small?.end()
        gl.glActiveTexture(GL20.GL_TEXTURE0)
        vp.apply()
        ui.batch.projectionMatrix = ui.camera.combined
        ui.batch.begin()
        if (small != null) {
            ui.batch.setColor(1f, 1f, 1f, 1f)
            ui.batch.setBlendFunction(GL20.GL_ONE, GL20.GL_ONE_MINUS_SRC_ALPHA)
            blit.setRegion(small.colorBufferTexture)
            // the batch counts y from the bottom
            blit.flip(false, true)
            ui.batch.draw(blit, ax, ui.h - ay - ah, aw, ah)
        }
        // what is drawn next must not trust the state that the batch remembers
        ui.batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)
    }

    private inline fun any(what: (Cmd) -> Boolean): Boolean { for (i in 0 until used) if (what(pool[i])) return true; return false }

    /** Draws all that fit `what`, those of one shape together: the shape is handed over once. */
    private inline fun pass(gl: GL20, s: ShaderProgram, what: (Cmd) -> Boolean) {
        for (i in 0 until used) done[i] = !what(pool[i])
        for (i in 0 until used) {
            if (done[i]) continue
            val mesh = pool[i].mesh
            mesh.bind(s)
            // glass keeps its order
            for (k in i until used) if (!done[k] && pool[k].mesh === mesh) { done[k] = true; one(gl, s, pool[k]) }
            mesh.unbind(s)
        }
    }
    private var done = BooleanArray(1024)

    // ---------- keeping up ----------
    /** 0: as fine as the screen; 1 and 2: coarser, for phones that cannot keep up. */
    internal var level = 0
    private var frames = 0
    private var spent = 0f
    private var canvas: FrameBuffer? = null
    private val blit = TextureRegion()

    /** Once pictures take too long for a while, the next ones are drawn coarser. */
    private fun watch() {
        val dt = Gdx.graphics.deltaTime
        if (dt > 0.25f) return
        // the first pictures of a game also build its shapes
        if (++frames <= 40) return
        spent += dt
        if (frames < 110) return
        val mean = spent / 70f
        frames = 0; spent = 0f
        if (mean > 1f / 48f && level < 2) level++
    }

    private fun canvas(w: Int, h: Int): FrameBuffer {
        val old = canvas
        if (old != null && old.width == w && old.height == h) return old
        old?.dispose()
        return FrameBuffer(Pixmap.Format.RGBA8888, maxOf(1, w), maxOf(1, h), true).also {
            it.colorBufferTexture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear); canvas = it }
    }

    /** One of the four programs, ready to draw: things, ground, liquid, glass. */
    private fun use(k: Int): ShaderProgram {
        val s = programs[k] ?: make(VERT, "#define " + arrayOf("THING", "GROUND", "LIQUID", "GLASS")[k] + "\n" + FRAG).also { programs[k] = it }
        s.bind()
        s.setUniformMatrix("u_pv", pv)
        s.setUniformf("u_eye", eye.x, eye.y, eye.z, if (persp) 1f else 0f)
        s.setUniformf("u_light", LIGHT.x, LIGHT.y, LIGHT.z)
        s.setUniformf("u_sh", if (shadowOn) 1f / MAP else 0f)
        grain().bind(1); s.setUniformi("u_noise", 1)
        if (shadowOn) { s.setUniformMatrix("u_lpv", light); fb!!.colorBufferTexture.bind(0) } else grain().bind(0)
        s.setUniformi("u_map", 0)
        return s
    }

    private var noise: Texture? = null
    /** Random greys, so that the shader need not work them out. */
    private fun grain() = noise ?: run {
        val p = Pixmap(64, 64, Pixmap.Format.RGBA8888)
        val rng = java.util.Random(7)
        for (y in 0 until 64) for (x in 0 until 64) { val g = rng.nextInt(256); p.drawPixel(x, y, (g shl 24) or (g shl 16) or (g shl 8) or 255) }
        Texture(p).also { p.dispose(); it.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear); it.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.Repeat); noise = it }
    }

    private fun one(gl: GL20, s: ShaderProgram, c: Cmd) {
        s.setUniformMatrix("u_model", c.m)
        s.setUniformMatrix("u_nor", n3.set(c.m).let { if (it.det() == 0f) it.idt() else it.inv().transpose() }) // a thing of no size has no normals
        s.setUniformf("u_tint", c.tint.r, c.tint.g, c.tint.b, c.alpha)
        s.setUniformf("u_fx", c.glow, if (c.glass) 1f else 0f, if (c.clip) 1f else 0f, 0f)
        if (c.clip) {
            // heights over the middle of the vessel's foot, in its own units
            val k = b.set(0f, 0f, 1f).rot(c.m).len()
            c.m.getTranslation(b)
            s.setUniformf("u_cut", c.up.x / k, c.up.y / k, c.up.z / k, -(c.up.x * b.x + c.up.y * b.y + c.up.z * b.z) / k)
            s.setUniformf("u_up", c.up)
            if (c.top) {
                // all of the far side that is seen through the cut is coloured as the surface
                s.setUniformf("u_span", -99f, c.hi)
                gl.glCullFace(GL20.GL_FRONT)
                c.mesh.render(s, GL20.GL_TRIANGLES, 0, c.mesh.numIndices, false)
                gl.glCullFace(GL20.GL_BACK)
            }
            s.setUniformf("u_span", c.lo, c.hi)
        }
        c.mesh.render(s, GL20.GL_TRIANGLES, 0, if (c.count >= 0) c.count else c.mesh.numIndices, false)
    }

    /** What the shadow map shows, as one number: as long as it stays the same the map does too. */
    private var shown = 0L
    private var skipped = false

    private fun shadows(gl: GL20) {
        var sum = Live.stamp * 31L + java.lang.Float.floatToIntBits(light.`val`[0]) + java.lang.Float.floatToIntBits(light.`val`[12])
        for (i in 0 until used) {
            val c = pool[i]
            if (!c.shadow) continue
            sum = sum * 31 + System.identityHashCode(c.cast ?: c.mesh)
            for (x in c.m.`val`) sum = sum * 31 + java.lang.Float.floatToIntBits(x)
        }
        val had = fb != null
        if (had && sum == shown) return
        // a slow phone moves the shadows every other time
        if (had && level > 0 && !skipped) { skipped = true; return }
        skipped = false
        shown = sum
        val f = fb ?: FrameBuffer(Pixmap.Format.RGBA8888, MAP, MAP, true).also { fb = it }
        f.begin()
        gl.glClearColor(1f, 1f, 1f, 1f)
        gl.glClear(GL20.GL_COLOR_BUFFER_BIT or GL20.GL_DEPTH_BUFFER_BIT)
        val s = depth()
        s.bind()
        s.setUniformMatrix("u_pv", light)
        for (i in 0 until used) done[i] = !pool[i].shadow
        for (i in 0 until used) {
            if (done[i]) continue
            val mesh = pool[i].cast ?: pool[i].mesh
            mesh.bind(s)
            for (k in i until used) {
                val c = pool[k]
                if (done[k] || (c.cast ?: c.mesh) !== mesh) continue
                done[k] = true
                s.setUniformMatrix("u_model", c.m)
                mesh.render(s, GL20.GL_TRIANGLES, 0, if (c.count >= 0) c.count else mesh.numIndices, false)
            }
            mesh.unbind(s)
        }
        f.end()
    }

    override fun dispose() {
        fb?.dispose(); fb = null; canvas?.dispose(); canvas = null; noise?.dispose(); noise = null; dark?.dispose(); dark = null
        for (i in programs.indices) { programs[i]?.dispose(); programs[i] = null }
    }

    private val programs = arrayOfNulls<ShaderProgram>(4)
    private var dark: ShaderProgram? = null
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
        private val SCALE = floatArrayOf(1f, 0.72f, 0.52f)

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
uniform vec4 u_eye; uniform vec3 u_light; uniform vec4 u_tint; uniform vec4 u_fx; uniform float u_sh; uniform sampler2D u_map; uniform sampler2D u_noise; uniform vec2 u_span; uniform vec3 u_up;
float dep(vec2 p) { return dot(texture2D(u_map, p).rgb, vec3(1.0, 1.0 / 255.0, 1.0 / 65025.0)); }
float shade(float ndl) {
  if (u_sh <= 0.0 || v_shp.x < 0.0 || v_shp.x > 1.0 || v_shp.y < 0.0 || v_shp.y > 1.0) return 1.0;
  float z = v_shp.z - (0.0026 + 0.004 * (1.0 - ndl));
  float s = 0.0;
  s += step(z, dep(v_shp.xy + vec2(-1.3, -0.5) * u_sh)); s += step(z, dep(v_shp.xy + vec2(0.5, -1.3) * u_sh));
  s += step(z, dep(v_shp.xy + vec2(1.3, 0.5) * u_sh)); s += step(z, dep(v_shp.xy + vec2(-0.5, 1.3) * u_sh));
  return s * 0.25;
}
float noise(vec2 p) { return texture2D(u_noise, p * 0.015625).r; }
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
#ifdef LIQUID
  {
    if (v_h < u_span.x || v_h > u_span.y) discard;
    if (!gl_FrontFacing) { n = u_up; base = mix(u_tint.rgb, vec3(1.0), 0.28); }
    else base = u_tint.rgb * (0.90 + 0.10 * smoothstep(u_span.y - 2.5, u_span.y, v_h)) + vec3(0.16) * smoothstep(u_span.y - 0.09, u_span.y - 0.02, v_h);
    gloss = 0.55; metal = 0.0; wood = 0.0;
  }
#endif
#ifdef THING
  if (wood > 0.45 && wood < 0.55) {
    // strands laid round each other: v_col.rg is the cosine and the sine of where we are across one
    vec2 k = normalize(v_col.rg * 2.0 - 1.0 + 1e-4);
    // a soft cord: each strand is round, bright along its back and only a deeper shade of its own colour where it meets the next one
    float back = 0.5 + 0.5 * k.x;
    vec3 deep = u_tint.rgb * u_tint.rgb * 0.45 + u_tint.rgb * 0.38;
    base = mix(deep, u_tint.rgb * 1.05 + vec3(0.07), smoothstep(0.0, 0.62, back));
    base *= 1.0 + 0.10 * k.y + 0.07 * (noise(vec2(k.y * 9.0, v_obj.x * 0.55 + v_obj.y * 0.55)) - 0.5);
  } else
#endif
#if defined(THING) || defined(GROUND)
  if (wood > 0.55) {
    vec2 q = v_obj.xy;
    float warp = noise(q * vec2(0.012, 0.06)) * 3.2;
    float ring = abs(fract(q.y * 0.055 + warp + noise(q * vec2(0.02, 0.3)) * 0.35) - 0.5) * 2.0;
    float fine = noise(q * vec2(0.05, 1.3));
    base *= mix(1.0, 0.70 + 0.30 * smoothstep(0.05, 0.75, ring) + 0.13 * (fine - 0.5), clamp((wood - 0.55) * 2.6, 0.0, 1.0));
    gloss *= 0.7 + 0.5 * fine;
  }
#endif
  base *= base;
  float ndl = dot(n, u_light);
  float sh = ndl > 0.0 ? shade(ndl) : 0.0;
#ifdef GROUND
  vec3 am = mix(vec3(0.24, 0.21, 0.22), vec3(0.42, 0.45, 0.52), n.z * 0.35 + n.y * 0.25 + 0.5);
  vec3 gr = base * (am + vec3(1.0, 0.95, 0.86) * max(ndl, 0.0) * sh * 0.80 + vec3(0.05, 0.06, 0.08) + v_mat.w + u_fx.x);
  gl_FragColor = vec4(sqrt(clamp(gr, 0.0, 1.0)), 1.0);
#else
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
#ifdef GLASS
  {
    // glass
    float edge = pow(1.0 - ndv, 2.2);
    float al = clamp(edge * 0.75 + 0.05, 0.0, 0.85) * u_tint.a;
    vec3 g = u_tint.rgb * al * (0.6 + 0.4 * n.y) + env * env * (0.05 + 0.40 * fres) * u_tint.a + vec3(1.0) * spec * 0.9 * u_tint.a;
    gl_FragColor = vec4(sqrt(max(g, 0.0)) * (al * 0.4 + 0.6) * min(1.0, al * 2.2 + spec + 0.12), min(1.0, al * 0.55));
  }
#else
  gl_FragColor = vec4(sqrt(clamp(col, 0.0, 1.0)) * u_tint.a, u_tint.a);
#endif
#endif
}"""
    }
}
