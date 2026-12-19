package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Mesh
import com.badlogic.gdx.graphics.PerspectiveCamera
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.math.Intersector
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.Vector3
import com.badlogic.gdx.math.collision.BoundingBox
import com.badlogic.gdx.math.collision.Ray
import com.badlogic.gdx.utils.Disposable
import com.pugroups.charara.logic.Floor
import com.pugroups.charara.logic.Light
import com.pugroups.charara.logic.Part
import com.pugroups.charara.logic.Room
import com.pugroups.charara.logic.Slot
import com.pugroups.charara.logic.Variant
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * The palace in real 3D: one room at a time, cut away like a diorama (the Kotlin twin of the web version's palace3d.js).
 * What stands in the room comes from the data (parts: boxes, cylinders, spheres); this file turns it into meshes, lights and a camera.
 */
class Palace3D : Disposable {
    private val g = Gfx3D()
    val ok: Boolean get() = g.ok
    private val cam = PerspectiveCamera(32f, 720f, 800f)
    private val lights = Lights()
    private val none = Color(0f, 0f, 0f, 1f)

    // ---------- camera ----------
    var az = 0.72f
    var el = 0.58f
    var dist = 12f
    private val look = Vector3(0f, 1.15f, 0f)
    private val home = Vector3()
    private val goalLook = Vector3()
    private var goalDist = 12f
    private var mode = Mode.HOME
    private var focusId: String? = null
    private var aspect = 1f
    private var goalAspect = -1f
    private var snap = true
    private var pinchD = 0f
    private var dragging = false

    private enum class Mode { NONE, HOME, SLOT }

    // ---------- what is in the scene ----------
    private var room: Room? = null
    private var shell: List<Mesh> = emptyList()
    private var floorTop: List<Mesh> = emptyList()
    private var floorTex: Texture? = null
    private val ident = Matrix4()

    private class Placed(
        val slot: Slot, val variant: Variant, val opaque: List<Mesh>, val alpha: List<Mesh>,
        val boxes: List<BoundingBox>, val lights: List<Light>
    ) {
        val model = Matrix4()
        var popAt = -1f
    }

    private class Marker(val slot: Slot, val disc: List<Mesh>, val gem: List<Mesh>, val box: BoundingBox)

    private val placed = LinkedHashMap<String, Placed>()
    private val markers = LinkedHashMap<String, Marker>()
    private val cache = HashMap<String, Built>()
    private var t = 0f

    private class Built(val opaque: List<Mesh>, val alpha: List<Mesh>, val boxes: List<BoundingBox>)

    private class Spark(val pos: Vector3, val vx: Float, val vy: Float, val vz: Float, val t0: Float)

    private val sparks = ArrayList<Spark>()

    /** Set during `draw`: the place under the finger that tapped inside the view (null: the tap landed on nothing). */
    var tapSlot: String? = null
        private set
    var tapped = false
        private set

    // scratch objects
    private val v1 = Vector3()
    private val v2 = Vector3()
    private val ray = Ray()
    private val tmpBox = BoundingBox()
    private val m4 = Matrix4()
    private val hit = Vector3()

    init {
        lights.sky[0] = srgbToLinear(1f) * 0.95f
        lights.sky[1] = srgbToLinear(0xf1 / 255f) * 0.95f
        lights.sky[2] = srgbToLinear(0xd6 / 255f) * 0.95f
        lights.ground[0] = srgbToLinear(0x8a / 255f) * 0.95f
        lights.ground[1] = srgbToLinear(0x6a / 255f) * 0.95f
        lights.ground[2] = srgbToLinear(0x46 / 255f) * 0.95f
        lights.sunDir.set(5f, 9f, 6f).nor()
        lights.sunCol[0] = 1.05f
        lights.sunCol[1] = srgbToLinear(0xe3 / 255f) * 1.05f
        lights.sunCol[2] = srgbToLinear(0xb8 / 255f) * 1.05f
    }

    // ---------- building ----------
    private fun partMatrix(p: Part): Matrix4 {
        m4.setToTranslation(p.p[0], p.p[1], p.p[2])
        val ro = p.ro
        if (ro != null) m4.rotate(Vector3.X, ro[0]).rotate(Vector3.Y, ro[1]).rotate(Vector3.Z, ro[2])
        return m4
    }

    private fun addPart(mb: MeshBuf, p: Part) {
        mb.material(p.c, p.m)
        val m = partMatrix(p)
        when (p.sh) {
            "box" -> mb.box(p.s[0], p.s[1], p.s[2], m)
            "cyl" -> mb.cylinder(p.r[0], if (p.r.size > 1) p.r[1] else p.r[0], p.h, if (p.seg <= 0) 20 else p.seg, m)
            else -> mb.sphere(p.r[0], p.cut, m)
        }
    }

    /** The box around one part, in the coordinates of the place it belongs to. */
    private fun partBox(p: Part, out: BoundingBox) {
        val hx: Float; val hy0: Float; val hy1: Float; val hz: Float
        when (p.sh) {
            "box" -> { hx = p.s[0] / 2f; hy0 = -p.s[1] / 2f; hy1 = p.s[1] / 2f; hz = p.s[2] / 2f }
            "cyl" -> { val r = max(p.r[0], if (p.r.size > 1) p.r[1] else p.r[0]); hx = r; hz = r; hy0 = -p.h / 2f; hy1 = p.h / 2f }
            else -> { hx = p.r[0]; hz = p.r[0]; hy0 = if (p.cut) 0f else -p.r[0]; hy1 = p.r[0] }
        }
        out.inf()
        val m = partMatrix(p)
        for (ix in 0..1) for (iy in 0..1) for (iz in 0..1) {
            v1.set(if (ix == 0) -hx else hx, if (iy == 0) hy0 else hy1, if (iz == 0) -hz else hz).mul(m)
            out.ext(v1)
        }
    }

    private fun build(key: String, parts: List<Part>, shadow: Boolean): Built {
        cache[key]?.let { return it }
        val solid = MeshBuf()
        val glass = MeshBuf()
        val boxes = ArrayList<BoundingBox>()
        var x0 = 1e9f; var x1 = -1e9f; var z0 = 1e9f; var z1 = -1e9f; var low = false
        for (p in parts) {
            addPart(if (p.m == "water") glass else solid, p)
            val b = BoundingBox()
            partBox(p, b)
            boxes.add(b)
            if (b.min.y < 0.25f) {
                low = true
                x0 = min(x0, b.min.x); x1 = max(x1, b.max.x); z0 = min(z0, b.min.z); z1 = max(z1, b.max.z)
            }
        }
        if (shadow && low) {
            // a soft shadow on the floor, a little larger than the footprint
            glass.blob((x0 + x1) / 2f, 0.085f, (z0 + z1) / 2f, (x1 - x0) / 2f * 1.18f + 0.1f, (z1 - z0) / 2f * 1.18f + 0.1f, 0.34f)
        }
        val b = Built(solid.build(), glass.build(), boxes)
        cache[key] = b
        return b
    }

    private fun slotMatrix(s: Slot, out: Matrix4, scale: Float = 1f): Matrix4 {
        out.setToTranslation(s.x.toFloat(), (s.y ?: 0.0).toFloat(), s.z.toFloat())
        out.rotate(Vector3.Y, s.rot.toFloat())
        if (scale != 1f) out.scale(scale, scale, scale)
        return out
    }

    private fun floorTexture(f: Floor): Texture {
        val n = 1024
        val big = Pixmap(n, n, Pixmap.Format.RGBA8888)
        val tiles = 4
        val s = n / tiles
        val a = Pal.hex(f.a); val b = Pal.hex(f.b); val c = Pal.hex(f.c)
        for (i in 0 until tiles) for (j in 0 until tiles) {
            val x = i * s; val y = j * s
            val cx = x + s / 2; val cy = y + s / 2
            val odd = (i + j) % 2 == 1
            big.setColor(if (odd) b else a)
            big.fillRectangle(x, y, s, s)
            big.setColor(60 / 255f, 36 / 255f, 16 / 255f, 0.35f)
            big.fillRectangle(x, y, s, 6); big.fillRectangle(x, y + s - 6, s, 6)
            big.fillRectangle(x, y + 6, 6, s - 12); big.fillRectangle(x + s - 6, y + 6, 6, s - 12)
            big.setColor(c)
            if (f.pat == "star") {
                val h = (s * 0.26f).toInt()
                big.fillRectangle(cx - h, cy - h, 2 * h, 2 * h)
                val d = (h * 1.4142f).toInt()
                big.fillTriangle(cx - d, cy, cx, cy - d, cx + d, cy)
                big.fillTriangle(cx - d, cy, cx + d, cy, cx, cy + d)
                big.setColor(if (odd) a else b)
                big.fillCircle(cx, cy, (s * 0.14f).toInt())
            } else {
                val d = (s * 0.2f * 1.4142f).toInt()
                big.fillTriangle(cx - d, cy, cx, cy - d, cx + d, cy)
                big.fillTriangle(cx - d, cy, cx + d, cy, cx, cy + d)
            }
        }
        val small = Pixmap(n / 2, n / 2, Pixmap.Format.RGBA8888)
        small.blending = Pixmap.Blending.None
        small.setFilter(Pixmap.Filter.BiLinear)
        small.drawPixmap(big, 0, 0, n, n, 0, 0, n / 2, n / 2)
        big.dispose()
        val tex = Texture(small, Pixmap.Format.RGBA8888, true)
        small.dispose()
        tex.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear)
        tex.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.Repeat)
        return tex
    }

    private fun bx(mb: MeshBuf, w: Float, h: Float, d: Float, x: Float, y: Float, z: Float, c: String, m: String = "matte") {
        mb.material(c, m)
        mb.box(w, h, d, m4.setToTranslation(x, y + h / 2f, z))
    }

    private fun cy(mb: MeshBuf, rt: Float, rb: Float, h: Float, x: Float, y: Float, z: Float, c: String, m: String, seg: Int, rx: Float = 0f) {
        mb.material(c, m)
        m4.setToTranslation(x, y, z)
        if (rx != 0f) m4.rotate(Vector3.X, rx)
        mb.cylinder(rt, rb, h, seg, m4)
    }

    /** Floor, base, walls and window: the cut-away box the room stands in. */
    private fun buildShell(r: Room) {
        val mb = MeshBuf()
        val h = if (r.outdoor) (r.wallH ?: 1.25).toFloat() else 3.2f
        mb.material("#6b4a2a", "matte")
        mb.box(6.4f, 0.297f, 6.4f, m4.setToTranslation(0f, -0.1515f, 0f))
        bx(mb, 7.0f, 0.32f, 7.0f, 0f, -0.62f, 0f, "#3a2616")
        bx(mb, 6.8f, 0.06f, 6.8f, 0f, -0.32f, 0f, r.trim, "metal")
        bx(mb, 6.4f, h, 0.3f, 0f, 0f, -3.15f, r.wall)
        bx(mb, 0.3f, h, 6.4f, -3.15f, 0f, 0f, r.wall)
        bx(mb, 6.0f, 0.95f, 0.06f, 0f, 0f, -2.98f, r.band)
        bx(mb, 0.06f, 0.95f, 6.0f, -2.98f, 0f, 0f, r.band)
        bx(mb, 6.0f, 0.05f, 0.08f, 0f, 0.95f, -2.97f, r.trim, "metal")
        bx(mb, 0.08f, 0.05f, 6.0f, -2.97f, 0.95f, 0f, r.trim, "metal")
        bx(mb, 6.5f, 0.1f, 0.38f, 0f, h, -3.15f, r.trim, "metal")
        bx(mb, 0.38f, 0.1f, 6.5f, -3.15f, h, 0f, r.trim, "metal")
        val w = r.window
        if (r.outdoor) {
            for (i in -3..3) {
                bx(mb, 0.34f, 0.26f, 0.34f, i * 0.95f, h + 0.1f, -3.15f, r.wall)
                bx(mb, 0.34f, 0.26f, 0.34f, -3.15f, h + 0.1f, i * 0.95f, r.wall)
            }
            for (sg in intArrayOf(-1, 1)) bx(mb, 0.7f, 1.6f, 0.7f, sg * 3.15f, 0f, -3.15f, r.trim)
        } else if (w != null) {
            val wx = w.x.toFloat(); val ww = w.w.toFloat(); val y0 = w.y.toFloat(); val wh = w.h.toFloat(); val cz = -2.96f
            bx(mb, ww + 0.3f, wh + 0.3f, 0.08f, wx, y0 - 0.15f, cz, r.trim, "metal")
            cy(mb, (ww + 0.3f) / 2f, (ww + 0.3f) / 2f, 0.08f, wx, y0 + wh - 0.15f, cz, r.trim, "metal", 24, 90f)
            bx(mb, ww, wh, 0.1f, wx, y0, cz + 0.01f, r.sky, "glow")
            cy(mb, ww / 2f, ww / 2f, 0.1f, wx, y0 + wh, cz + 0.01f, r.sky, "glow", 24, 90f)
            bx(mb, 0.05f, wh + ww / 2f, 0.12f, wx, y0, cz + 0.03f, r.trim, "metal")
            bx(mb, ww, 0.05f, 0.12f, wx, y0 + wh * 0.45f, cz + 0.03f, r.trim, "metal")
        }
        shell.forEach { it.dispose() }
        shell = mb.build()
        val top = MeshBuf()
        top.material("#ffffff", "matte")
        top.quadUp(3.2f, 3.2f, 0f, 2f)
        floorTop.forEach { it.dispose() }
        floorTop = top.build()
        floorTex?.dispose()
        floorTex = floorTexture(r.floor)
    }

    private fun clearSlots() {
        placed.clear()
        markers.values.forEach { m -> m.disc.forEach { it.dispose() }; m.gem.forEach { it.dispose() } }
        markers.clear()
        for (b in cache.values) { b.opaque.forEach { it.dispose() }; b.alpha.forEach { it.dispose() } }
        cache.clear()
    }

    private fun makeMarker(s: Slot): Marker {
        val d = MeshBuf()
        d.material("#f3cf72", "glow")
        d.cylinder(0.32f, 0.32f, 0.03f, 28, m4.setToTranslation(0f, 0.02f, 0f))
        val gm = MeshBuf()
        gm.material("#ffd666", "glow")
        gm.octahedron(0.2f, m4.idt())
        val y = (s.y ?: 0.0).toFloat()
        val bb = BoundingBox(Vector3(s.x.toFloat() - 0.42f, y, s.z.toFloat() - 0.42f), Vector3(s.x.toFloat() + 0.42f, y + 1.3f, s.z.toFloat() + 0.42f))
        return Marker(s, d.build(), gm.build(), bb)
    }

    // ---------- the public side ----------
    /** Builds a room. `owned` = slot id -> look id. */
    fun showRoom(r: Room, owned: Map<String, String>) {
        clearSlots()
        room = r
        buildShell(r)
        for (s in r.slots) setSlot(s.id, owned[s.id], false, false)
        focusId = null
        mode = Mode.HOME
        goalAspect = -1f
        snap = true
    }

    /** Puts a look on a place (or the gold marker when `variantId` is null and `noMarker` is false). */
    fun setSlot(slotId: String, variantId: String?, noMarker: Boolean = false, pop: Boolean = false) {
        val r = room ?: return
        val s = r.slots.firstOrNull { it.id == slotId } ?: return
        placed.remove(slotId)
        markers.remove(slotId)?.let { m -> m.disc.forEach { it.dispose() }; m.gem.forEach { it.dispose() } }
        val v = if (variantId != null) s.variants.firstOrNull { it.id == variantId } else null
        if (v != null) {
            val b = build(s.id + "/" + v.id, v.parts, s.type != "rug" && s.y == null)
            val p = Placed(s, v, b.opaque, b.alpha, b.boxes, v.lights)
            if (pop) {
                p.popAt = t
                spark(s)
            }
            slotMatrix(s, p.model, if (pop) 0.01f else 1f)
            placed[slotId] = p
        } else if (!noMarker) {
            markers[slotId] = makeMarker(s)
        }
        assignLights()
    }

    private fun spark(s: Slot) {
        val rnd = java.util.Random(s.id.hashCode().toLong() + (t * 1000).toLong())
        for (i in 0 until 36) {
            sparks.add(Spark(Vector3(s.x.toFloat(), (s.y ?: 0.0).toFloat() + 0.4f, s.z.toFloat()),
                (rnd.nextFloat() - 0.5f) * 2.2f, 1f + rnd.nextFloat() * 2.2f, (rnd.nextFloat() - 0.5f) * 2.2f, t))
        }
    }

    private fun assignLights() {
        var i = 0
        for (p in placed.values) {
            for (l in p.lights) {
                if (i >= 3) break
                slotMatrix(p.slot, m4)
                lights.pos[i].set(l.p[0], l.p[1], l.p[2]).mul(m4)
                val c = Pal.hex(l.c)
                lights.col[i][0] = srgbToLinear(c.r) * l.i
                lights.col[i][1] = srgbToLinear(c.g) * l.i
                lights.col[i][2] = srgbToLinear(c.b) * l.i
                lights.col[i][3] = l.d
                i++
            }
        }
        while (i < 3) { lights.col[i][3] = 0f; lights.col[i][0] = 0f; lights.col[i][1] = 0f; lights.col[i][2] = 0f; i++ }
    }

    /** Moves the camera close to a place (or back to the whole room when `slotId` is null). */
    fun focus(slotId: String?) {
        focusId = slotId
        mode = Mode.HOME
        if (slotId != null && room?.slots?.any { it.id == slotId } == true) mode = Mode.SLOT
        goalAspect = -1f
    }

    // ---------- the camera ----------
    // The cut-away room seen from outside: a 7 x 7 base slab and walls 3.4 high at the back and on the left.
    private val hull = arrayOf(
        floatArrayOf(-3.5f, -0.8f, -3.5f), floatArrayOf(3.5f, -0.8f, -3.5f), floatArrayOf(-3.5f, -0.8f, 3.5f), floatArrayOf(3.5f, -0.8f, 3.5f),
        floatArrayOf(-3.5f, 3.4f, -3.5f), floatArrayOf(3.5f, 3.4f, -3.5f), floatArrayOf(-3.5f, 3.4f, 3.5f)
    )

    /**
     * Camera distance and look target that put the whole room inside the view, whatever its shape (phone, tablet, desktop).
     * Leaves a little more room at the top for the room's name label. Sets `home` (the look target) as a side effect.
     */
    private fun fit(): Float {
        val tv = tan(16f * PI.toFloat() / 180f)
        val th = tv * aspect
        val xb = 0.96f; val yt = 0.80f; val yb = -0.95f
        val ca = cos(el)
        val f = floatArrayOf(-(ca * sin(az)), -sin(el), -(ca * cos(az)))
        var rx = -f[2]; var rz = f[0]
        val rl = hypot(rx, rz); rx /= rl; rz /= rl
        val r = floatArrayOf(rx, 0f, rz)
        val u = floatArrayOf(r[1] * f[2] - r[2] * f[1], r[2] * f[0] - r[0] * f[2], r[0] * f[1] - r[1] * f[0])
        val l0 = floatArrayOf(0f, 1.15f, 0f)
        fun dot(a: FloatArray, b: FloatArray) = a[0] * b[0] + a[1] * b[1] + a[2] * b[2]
        val pts = hull.map { p -> val q = floatArrayOf(p[0] - l0[0], p[1] - l0[1], p[2] - l0[2]); floatArrayOf(dot(q, r), dot(q, u), dot(q, f)) }
        fun box(d: Float, ox: Float, oy: Float): FloatArray {
            var x0 = 9f; var x1 = -9f; var y0 = 9f; var y1 = -9f
            for (p in pts) {
                val w = p[2] + d
                val x = (p[0] - ox) / (w * th); val y = (p[1] - oy) / (w * tv)
                x0 = min(x0, x); x1 = max(x1, x); y0 = min(y0, y); y1 = max(y1, y)
            }
            return floatArrayOf(x0, x1, y0, y1)
        }
        var d = 12f; var ox = 0f; var oy = 0f
        for (it in 0 until 5) {
            var lo = 5f; var hi = 40f
            for (k in 0 until 28) {
                d = (lo + hi) / 2f
                val b = box(d, ox, oy)
                if (b[0] >= -xb && b[1] <= xb && b[2] >= yb && b[3] <= yt) hi = d else lo = d
            }
            d = hi
            val b = box(d, ox, oy)
            ox -= (0f - (b[0] + b[1]) / 2f) * d * th
            oy -= ((yt + yb) / 2f - (b[2] + b[3]) / 2f) * d * tv
        }
        home.set(l0[0] + r[0] * ox + u[0] * oy, l0[1] + r[1] * ox + u[1] * oy, l0[2] + r[2] * ox + u[2] * oy)
        return d
    }

    private fun computeGoal() {
        goalAspect = aspect
        val fd = fit()
        val s = focusId?.let { id -> room?.slots?.firstOrNull { it.id == id } }
        if (mode == Mode.SLOT && s != null) {
            goalLook.set(s.x.toFloat() * 0.8f, (s.y ?: 0.0).toFloat() + 0.9f, s.z.toFloat() * 0.8f)
            goalDist = max(7.2f, fd * 0.66f)
        } else {
            goalLook.set(home)
            goalDist = fd
        }
    }

    private fun placeCamera(w: Float, h: Float) {
        cam.viewportWidth = w
        cam.viewportHeight = h
        cam.position.set(look.x + dist * cos(el) * sin(az), look.y + dist * sin(el), look.z + dist * cos(el) * cos(az))
        cam.up.set(0f, 1f, 0f)
        cam.lookAt(look)
        cam.near = max(0.5f, dist - 7f)
        cam.far = dist + 14f
        cam.update()
    }

    // ---------- frame ----------
    /** Which place is under a point of the design column (a marker or a piece of furniture), or null. */
    private fun pickAt(x: Float, y: Float, rx: Float, ry: Float, rw: Float, rh: Float): String? {
        val nx = (x - rx) / rw * 2f - 1f
        val ny = 1f - (y - ry) / rh * 2f
        v1.set(nx, ny, -1f).prj(cam.invProjectionView)
        v2.set(nx, ny, 1f).prj(cam.invProjectionView)
        ray.origin.set(v1)
        ray.direction.set(v2).sub(v1).nor()
        var best: String? = null
        var bestD = Float.MAX_VALUE
        for ((id, p) in placed) {
            slotMatrix(p.slot, m4)
            for (b in p.boxes) {
                tmpBox.set(b)
                tmpBox.mul(m4)
                if (Intersector.intersectRayBounds(ray, tmpBox, hit)) {
                    val d = ray.origin.dst2(hit)
                    if (d < bestD) { bestD = d; best = id }
                }
            }
        }
        for ((id, m) in markers) {
            if (Intersector.intersectRayBounds(ray, m.box, hit)) {
                val d = ray.origin.dst2(hit)
                if (d < bestD) { bestD = d; best = id }
            }
        }
        return best
    }

    /** Design-column position of a world point (valid after a draw). */
    fun project(v: Vector3, rx: Float, ry: Float, rw: Float, rh: Float, out: FloatArray) {
        v2.set(v).prj(cam.combined)
        out[0] = rx + (v2.x + 1f) / 2f * rw
        out[1] = ry + (1f - v2.y) / 2f * rh
    }

    private fun input(ui: Ui, x: Float, y: Float, w: Float, h: Float, active: Boolean) {
        val p = ui.ptr
        tapped = false
        tapSlot = null
        if (!active) { dragging = false; pinchD = 0f; return }
        if (p.down && p.down2) {
            val d = hypot(p.x - p.x2, p.y - p.y2)
            if (pinchD > 0f && d > 1f) { dist = (dist * pinchD / d).coerceIn(6.5f, 18f); mode = Mode.NONE }
            pinchD = d
            dragging = false
            return
        }
        pinchD = 0f
        if (p.pressed && ui.inside(p.x, p.y, x, y, w, h)) dragging = true
        if (!p.down) dragging = false
        if (dragging && p.travel > 8f) {
            az = (az - p.dx * 0.0033f).coerceIn(0.12f, 1.3f)
            el = (el + p.dy * 0.0022f).coerceIn(0.3f, 1.0f)
        }
        if (p.wheel != 0f && ui.inside(p.x, p.y, x, y, w, h)) { dist = (dist * (1f + p.wheel * 0.1f)).coerceIn(6.5f, 18f); mode = Mode.NONE }
        if (p.tap && p.travel < 14f && ui.inside(p.tapX, p.tapY, x, y, w, h)) {
            tapped = true
            placeCamera(w, h)
            tapSlot = pickAt(p.tapX, p.tapY, x, y, w, h)
        }
    }

    /** Updates and draws the view in the given rectangle of the design column. `active` = may react to fingers. */
    fun draw(ui: Ui, dt: Float, x: Float, y: Float, w: Float, h: Float, active: Boolean) {
        t += dt
        aspect = w / h
        if (mode != Mode.NONE && abs(goalAspect - aspect) > 0.002f) computeGoal()
        if (mode != Mode.NONE) {
            if (snap) { look.set(goalLook); dist = goalDist; snap = false }
            else {
                val k = 1f - Math.pow(0.86, (dt * 33f).toDouble()).toFloat()
                look.lerp(goalLook, k)
                dist += (goalDist - dist) * k
            }
        }
        input(ui, x, y, w, h, active && ui.enabled)
        // pop animation and sparks
        for (p in placed.values) {
            if (p.popAt >= 0f) {
                val u = ((t - p.popAt) / 0.52f).coerceIn(0f, 1f)
                val c = 1.70158f; val q = u - 1f
                val sc = max(0.01f, 1f + (c + 1f) * q * q * q + c * q * q)
                slotMatrix(p.slot, p.model, sc)
                if (u >= 1f) { p.popAt = -1f; slotMatrix(p.slot, p.model) }
            }
        }
        val it = sparks.iterator()
        while (it.hasNext()) {
            val s = it.next()
            val age = t - s.t0
            if (age > 1.1f) { it.remove(); continue }
            val u = age / 1.1f
            s.pos.x += s.vx * 0.53f * dt
            s.pos.y += (s.vy - u * 3f) * 0.53f * dt
            s.pos.z += s.vz * 0.53f * dt
        }
        if (!g.ok) return
        placeCamera(w, h)
        ui.scene3d(x, y, w, h) { render() }
        // sparks are drawn flat on top of the scene
        val o = FloatArray(2)
        val tanH = tan(16f * PI.toFloat() / 180f)
        for (s in sparks) {
            val u = (t - s.t0) / 1.1f
            project(s.pos, x, y, w, h, o)
            val depth = v1.set(s.pos).sub(cam.position).dot(cam.direction)
            val rad = max(1.5f, 0.07f * (h / 2f) / (tanH * max(depth, 0.5f)))
            ui.circle(o[0], o[1], rad, Pal.hex("#ffd666"), (1f - u).coerceIn(0f, 1f))
        }
    }

    private fun render() {
        val fogFar = 2000f
        g.begin(cam, lights, fogFar, fogFar + 1f, none)
        g.draw(shell, ident)
        g.draw(floorTop, ident, 0f, floorTex)
        for (p in placed.values) g.draw(p.opaque, p.model)
        for ((id, m) in markers) {
            slotMatrix(m.slot, m4)
            g.draw(m.disc, m4)
            val bob = 0.95f + sin(t / 0.42f + id.length) * 0.1f
            m4.translate(0f, bob, 0f).rotate(Vector3.Y, t / 0.7f * 180f / PI.toFloat())
            g.draw(m.gem, m4)
        }
        g.beginAlpha()
        for (p in placed.values) g.draw(p.alpha, p.model)
        g.endAlpha()
    }

    override fun dispose() {
        clearSlots()
        shell.forEach { it.dispose() }
        floorTop.forEach { it.dispose() }
        floorTex?.dispose()
        g.dispose()
    }
}
