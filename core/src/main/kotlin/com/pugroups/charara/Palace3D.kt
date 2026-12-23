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
import com.pugroups.charara.logic.Palace
import com.pugroups.charara.logic.Part
import com.pugroups.charara.logic.Room
import com.pugroups.charara.logic.Slot
import com.pugroups.charara.logic.Variant
import com.pugroups.charara.logic.World
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tan

/** What a tap landed on: a room and, inside the open room, one of its places (`slot` is null for the floor or the room as a whole). */
class PalaceHit(val room: Int, val slot: String?)

/**
 * One palace in real 3D: a garden with six rooms on a terrace.
 * Everything that stands in it comes from the data (parts: boxes, cylinders, spheres); this file turns it into meshes, lights and a camera.
 *  - A room is open (tall walls, wall pieces, gold markers) or closed (low walls); in the overview all rooms are closed.
 *  - A room the player has not reached yet (or an area that has not been bought) is drawn in grey, without markers.
 *  - Three places of a room are not furniture: the tiles of the floor, the walls, and the shape of the room seen from outside (towers, domes, merlons).
 */
class Palace3D : Disposable {
    private val g = Gfx3D()
    val ok: Boolean get() = g.ok
    private val cam = PerspectiveCamera(32f, 720f, 800f)
    private val lights = Lights()
    private val haze = Color(1f, 1f, 1f, 1f)
    private val ident = Matrix4()

    // ---------- camera ----------
    var az = 0.72f
    private var el = OVER_EL
    private var dist = 50f
    private val look = Vector3(0f, 0.6f, 0f)

    private class Goal(val x: Float, val y: Float, val z: Float, val dist: Float, val el: Float)

    private var target: Goal? = null
    private var snapNext = true
    private var aspect = 1f
    private var fitAspect = -1f
    private var pinchD = 0f
    private var dragging = false

    /** The open room, or -1 while the whole palace is in view. */
    var selected = -1
        private set
    private var viewRoom = -1
    private var focusSlot: String? = null
    private var ready = false

    // ---------- what is in the scene ----------
    private class Built(val opaque: List<Mesh>, val alpha: List<Mesh>, val boxes: List<BoundingBox>)

    private class Placed(val slot: Slot, val look: Variant, val b: Built) {
        val model = Matrix4()
        var popAt = -1f
    }

    /** The gold gem (and, on the floor, a disc) that says "this place is still empty". Positions are in the room's own coordinates. */
    private class Marker(val slot: Slot, val disc: List<Mesh>, val gem: List<Mesh>, val gx: Float, val gy: Float, val gz: Float, val box: BoundingBox)

    private class RV(val i: Int, val data: Room) {
        val origin = Vector3(data.origin[0], 0f, data.origin[1])
        val model = Matrix4().setToTranslation(origin)
        var owned: Map<String, String> = emptyMap()
        var locked = false
        var shell: List<Mesh> = emptyList()
        var doors: List<Doors.Door> = emptyList()
        var floor: List<Mesh> = emptyList()
        var floorTex: Texture? = null
        val walls = LinkedHashMap<String, Built>()
        val shape = LinkedHashMap<String, Built>()
        val slots = LinkedHashMap<String, Placed>()
        val markers = LinkedHashMap<String, Marker>()
        val cache = HashMap<String, Built>()
        val wallsSlot: Slot = data.slots.first { it.type == "walls" }
        val floorSlot: Slot? = data.slotOfType("floor")
        val shapeSlot: Slot? = data.slotOfType("shape")
    }

    private class Spark(val pos: Vector3, val vx: Float, val vy: Float, val vz: Float, val t0: Float)

    private var world: World? = null
    /** A passage between room `a` and the room `b` behind its wall; `tag` as for walls (null = always shown). */
    private class Passage(val a: Int, val b: Int, val tag: String?, val mesh: List<Mesh>)
    private val passages = ArrayList<Passage>()
    private val rooms = ArrayList<RV>()
    private var lawn: List<Mesh> = emptyList()
    private var lawnTex: Texture? = null
    private var rounded = false
    private val backdrop = Backdrop()
    private var terraceSlab: List<Mesh> = emptyList()
    private var terraceTop: List<Mesh> = emptyList()
    private var terraceTex: Texture? = null
    private val terraceModel = Matrix4()
    private var garden: Built? = null
    private var treeShadows: List<Mesh> = emptyList()
    private val floorTexCache = HashMap<String, Texture>()
    private val sparks = ArrayList<Spark>()
    private var t = 0f

    /** Set during `draw`: true on the frame a tap landed inside the view, and what was under the finger (null: the garden or the sky). */
    var tapped = false
        private set
    var tapHit: PalaceHit? = null
        private set

    // scratch objects
    private val v1 = Vector3()
    private val v2 = Vector3()
    private val ray = Ray()
    private val tmpBox = BoundingBox()
    private val m4 = Matrix4()
    private val m5 = Matrix4()
    private val hitV = Vector3()

    // ---------- building ----------
    private fun partMatrix(p: Part): Matrix4 {
        m4.setToTranslation(p.p[0], p.p[1], p.p[2])
        val ro = p.ro
        if (ro != null) m4.rotate(Vector3.X, ro[0]).rotate(Vector3.Y, ro[1]).rotate(Vector3.Z, ro[2])
        return m4
    }

    private fun addPart(mb: MeshBuf, p: Part) {
        mb.material(p.c, if (p.m == "glass") "glow" else p.m)
        val m = partMatrix(p)
        when (p.sh) {
            "box" -> mb.box(p.s[0], p.s[1], p.s[2], m)
            "cyl" -> mb.cylinder(p.r[0], if (p.r.size > 1) p.r[1] else p.r[0], p.h, if (p.seg <= 0) 20 else p.seg, m)
            else -> mb.sphere(p.r[0], p.cut, m, p.seg)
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

    /** Parts -> meshes (solid ones, and the see-through ones for water) plus, when asked, a box per part for picking and a soft floor shadow. */
    private fun buildParts(parts: List<Part>, shadow: Boolean, boxes: Boolean): Built {
        val solid = MeshBuf()
        val glass = MeshBuf()
        val bl = ArrayList<BoundingBox>()
        var x0 = 1e9f; var x1 = -1e9f; var z0 = 1e9f; var z1 = -1e9f; var low = false
        val b = BoundingBox()
        for (p in parts) {
            addPart(if (p.m == "water") glass else solid, p)
            if (boxes || shadow) {
                partBox(p, b)
                if (boxes) bl.add(BoundingBox(b))
                if (shadow && b.min.y < 0.25f) {
                    low = true
                    x0 = min(x0, b.min.x); x1 = max(x1, b.max.x); z0 = min(z0, b.min.z); z1 = max(z1, b.max.z)
                }
            }
        }
        if (shadow && low) {
            glass.blob((x0 + x1) / 2f, 0.085f, (z0 + z1) / 2f, (x1 - x0) / 2f * 1.18f + 0.1f, (z1 - z0) / 2f * 1.18f + 0.1f, 0.34f)
        }
        return Built(solid.build(), glass.build(), bl)
    }

    private fun built(rv: RV, key: String, parts: List<Part>, shadow: Boolean): Built =
        rv.cache.getOrPut(key) { buildParts(parts, shadow, true) }

    private fun free(b: Built) {
        b.opaque.forEach { it.dispose() }
        b.alpha.forEach { it.dispose() }
    }

    private fun slotMatrix(s: Slot, out: Matrix4, scale: Float = 1f): Matrix4 {
        out.setToTranslation(s.x.toFloat(), (s.y ?: 0.0).toFloat(), s.z.toFloat())
        out.rotate(Vector3.Y, s.rot.toFloat())
        if (scale != 1f) out.scale(scale, scale, scale)
        return out
    }

    /** Where a place stands in the world: the room's corner of the garden, then the place in the room. */
    private fun placeModel(rv: RV, s: Slot, out: Matrix4, scale: Float = 1f) {
        slotMatrix(s, m5, scale)
        out.set(rv.model).mul(m5)
    }

    // ---------- textures ----------
    private fun floorTexture(f: Floor): Texture {
        val key = f.a + f.b + f.c + f.pat
        floorTexCache[key]?.let { return it }
        val n = 1024
        val big = Pixmap(n, n, Pixmap.Format.RGBA8888)
        FloorPatterns.paint(big, f)
        val tex = downsample(big, n / 2)
        floorTexCache[key] = tex
        return tex
    }

    /** The floor tiles a look of the "floor" place stands for (its fields carry them), or null. */
    private fun floorOf(v: Variant?): Floor? {
        val f = v?.fields?.get("floor") as? Map<*, *> ?: return null
        val a = f["a"] as? String; val b = f["b"] as? String; val c = f["c"] as? String; val pat = f["pat"] as? String
        return if (a != null && b != null && c != null && pat != null) Floor(a, b, c, pat) else null
    }

    /** Shrinks a pixmap (and disposes it) into a mip-mapped, repeating texture. */
    private fun downsample(big: Pixmap, size: Int): Texture {
        val small = Pixmap(size, size, Pixmap.Format.RGBA8888)
        small.blending = Pixmap.Blending.None
        small.setFilter(Pixmap.Filter.BiLinear)
        small.drawPixmap(big, 0, 0, big.width, big.height, 0, 0, size, size)
        big.dispose()
        val tex = Texture(small, Pixmap.Format.RGBA8888, true)
        small.dispose()
        tex.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear)
        tex.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.Repeat)
        return tex
    }

    /** Two stripes of mown grass, with a little speckle. */
    private fun lawnTexture(w: World): Texture {
        val n = 256
        val pm = Pixmap(n, n, Pixmap.Format.RGBA8888)
        pm.setColor(Pal.hex(w.lawnA)); pm.fillRectangle(0, 0, n / 2, n)
        pm.setColor(Pal.hex(w.lawnB)); pm.fillRectangle(n / 2, 0, n / 2, n)
        var s = 7L
        fun rnd(): Float { s = (s * 16807L) % 2147483647L; return s / 2147483647f }
        for (i in 0 until 900) {
            if (rnd() < 0.5f) pm.setColor(1f, 1f, 0.86f, 0.05f) else pm.setColor(0f, 0.157f, 0f, 0.06f)
            pm.fillRectangle((rnd() * n).toInt(), (rnd() * n).toInt(), 2 + (rnd() * 3).toInt(), 2 + (rnd() * 3).toInt())
        }
        return downsample(pm, n)
    }

    // ---------- the garden ----------
    private fun buildWorld(parts: List<Part>) {
        val w = world ?: return
        val lm = MeshBuf()
        lm.material("#ffffff", "matte")
        lm.quadUp(w.lawnR, w.lawnR, w.lawnY, w.lawnR / w.lawnStripe, w.lawnR / w.lawnStripe / 2f)
        lawn = lm.build()
        lawnTex = lawnTexture(w)

        // the terrace is a rectangle: x from -terraceX to terraceX, z from terraceZ0 to terraceZ1
        val hz = (w.terraceZ1 - w.terraceZ0) / 2f
        val zc = (w.terraceZ0 + w.terraceZ1) / 2f
        val th = w.terraceH - 0.004f
        val tm = MeshBuf()
        tm.material(w.terraceC, "matte")
        // a palace with rounded rooms stands on a rounded terrace
        val bend = if (rounded) 3f else 0f
        if (rounded) {
            for (dx in intArrayOf(-1, 1)) for (dz in intArrayOf(-1, 1)) tm.cylinder(bend, bend, th, 32, m4.setToTranslation(dx * (w.terraceX - bend), w.lawnY + th / 2f - 0.002f, zc + dz * (hz - bend)))
            tm.box((w.terraceX - bend) * 2f, th, hz * 2f, m4.setToTranslation(0f, w.lawnY + th / 2f, zc))
            tm.box(w.terraceX * 2f, th, (hz - bend) * 2f, m4.setToTranslation(0f, w.lawnY + th / 2f, zc))
        } else tm.box(w.terraceX * 2f, th, hz * 2f, m4.setToTranslation(0f, w.lawnY + th / 2f, zc))
        terraceSlab = tm.build()
        val tt = MeshBuf()
        tt.material("#ffffff", "matte")
        if (rounded) tt.roundedUp(w.terraceX, hz, bend, w.terraceY, w.terraceX * 2f / 3.2f, hz * 2f / 3.2f)
        else tt.quadUp(w.terraceX, hz, w.terraceY, w.terraceX * 2f / 3.2f, hz * 2f / 3.2f)
        terraceTop = tt.build()
        terraceModel.setToTranslation(0f, 0f, zc)
        terraceTex = floorTexture(Floor(w.terraceA, w.terraceB, w.terraceC, w.terracePat))

        garden = buildParts(parts, false, false)
        // soft shadows under the big round crowns of trees (the sun stands in the +x +z corner of the sky, so they fall to -x -z)
        val sh = MeshBuf()
        for (p in parts) {
            if (p.sh == "sph" && !p.cut && p.r[0] >= 0.7f && p.p[1] > 1f) {
                val h = p.p[1] - w.lawnY
                sh.blob(p.p[0] - h * 0.5f, w.lawnY + 0.015f, p.p[2] - h * 0.55f, p.r[0] * 1.05f, p.r[0] * 0.9f, 0.15f)
            }
        }
        treeShadows = sh.build()
    }

    // ---------- rooms ----------
    private fun lookOf(s: Slot, variantId: String?): Variant? =
        if (variantId != null) s.variants.firstOrNull { it.id == variantId } else s.base

    private fun clearRoom(rv: RV) {
        for (b in rv.cache.values) free(b)
        rv.cache.clear()
        rv.walls.clear()
        rv.shape.clear()
        rv.slots.clear()
        for (m in rv.markers.values) { m.disc.forEach { it.dispose() }; m.gem.forEach { it.dispose() } }
        rv.markers.clear()
        rv.shell.forEach { it.dispose() }
        rv.shell = emptyList()
        rv.floor.forEach { it.dispose() }
        rv.floor = emptyList()
    }

    private fun buildRoom(rv: RV) {
        clearRoom(rv)
        val r = rv.data
        val sm = MeshBuf()
        for (p in r.shell) addPart(sm, p)
        rv.shell = sm.build()
        val fm = MeshBuf()
        fm.material("#ffffff", "matte")
        if (r.round > 0f) fm.roundedUp(3.2f, 3.2f, r.round, 0f, 2f) else fm.quadUp(3.2f, 3.2f, 0f, 2f)
        rv.floor = fm.build()
        applyFloor(rv, rv.floorSlot?.let { rv.owned[it.id] })
        buildWalls(rv, rv.owned[rv.wallsSlot.id])
        buildShape(rv, rv.shapeSlot?.let { rv.owned[it.id] })
        for (s in r.slots) {
            if (isRoomPlace(s)) { if (rv.owned[s.id] == null && !rv.locked) addMarker(rv, s) }
            else buildSlot(rv, s, rv.owned[s.id], false, false)
        }
        assignLights()
    }

    /** The walls, the floor tiles and the shape of the room belong to the room itself and are drawn apart from the furniture. */
    private fun isRoomPlace(s: Slot) = s.type == "walls" || s.type == "floor" || s.type == "shape"

    private fun applyFloor(rv: RV, variantId: String?) {
        val s = rv.floorSlot
        rv.floorTex = floorTexture((if (s != null) floorOf(lookOf(s, variantId)) else null) ?: rv.data.floor)
    }

    private fun buildShape(rv: RV, variantId: String?) {
        rv.shape.clear()
        val s = rv.shapeSlot ?: return
        val look = lookOf(s, variantId) ?: return
        for (tag in arrayOf("fixed", "tall", "low")) {
            val parts = look.parts.filter { (it.t ?: "fixed") == tag }
            if (parts.isNotEmpty()) rv.shape[tag] = built(rv, s.id + "/" + look.id + "/" + tag, parts, false)
        }
    }

    private fun buildWalls(rv: RV, variantId: String?) {
        rv.walls.clear()
        val s = rv.wallsSlot
        val look = lookOf(s, variantId) ?: return
        for (tag in arrayOf("fixed", "tall", "low")) {
            val parts = Doors.cut(look.parts.filter { (it.t ?: "fixed") == tag }, rv.doors)
            if (parts.isNotEmpty()) rv.walls[tag] = built(rv, s.id + "/" + look.id + "/" + tag, parts, false)
        }
    }

    private fun addMarker(rv: RV, s: Slot) {
        rv.markers.remove(s.id)?.let { m -> m.disc.forEach { it.dispose() }; m.gem.forEach { it.dispose() } }
        var gx = s.x.toFloat(); var gy = 0.95f; var gz = s.z.toFloat()
        var disc = false
        val mk = s.mk
        if (mk != null) { gx = mk[0]; gy = mk[1]; gz = mk[2] }
        else if (s.tall) { gy = (s.y ?: 0.0).toFloat() + 0.7f; gz += 0.55f }
        else disc = true
        val gm = MeshBuf()
        gm.material("#ffd666", "glow")
        gm.octahedron(0.2f, m4.idt())
        var dm: List<Mesh> = emptyList()
        if (disc) {
            val d = MeshBuf()
            d.material("#f3cf72", "glow")
            d.cylinder(0.32f, 0.32f, 0.03f, 28, m4.setToTranslation(s.x.toFloat(), 0.02f, s.z.toFloat()))
            dm = d.build()
        }
        val box = if (disc) BoundingBox(Vector3(gx - 0.42f, 0f, gz - 0.42f), Vector3(gx + 0.42f, 1.3f, gz + 0.42f))
        else BoundingBox(Vector3(gx - 0.45f, gy - 0.45f, gz - 0.45f), Vector3(gx + 0.45f, gy + 0.45f, gz + 0.45f))
        rv.markers[s.id] = Marker(s, dm, gm.build(), gx, gy, gz, box)
    }

    private fun buildSlot(rv: RV, s: Slot, variantId: String?, noMarker: Boolean, pop: Boolean) {
        rv.slots.remove(s.id)
        rv.markers.remove(s.id)?.let { m -> m.disc.forEach { it.dispose() }; m.gem.forEach { it.dispose() } }
        val look = lookOf(s, variantId)
        if (look != null) {
            val b = built(rv, s.id + "/" + look.id, look.parts, s.type != "rug" && s.y == null)
            val p = Placed(s, look, b)
            if (pop) { p.popAt = t; spark(rv, s) }
            placeModel(rv, s, p.model, if (pop) 0.01f else 1f)
            rv.slots[s.id] = p
        }
        if (variantId == null && !noMarker && !rv.locked) addMarker(rv, s)
    }

    private fun spark(rv: RV, s: Slot) = sparkAt(rv.origin.x + s.x.toFloat(), (s.y ?: 0.0).toFloat() + 0.4f, rv.origin.z + s.z.toFloat(), s.id.hashCode().toLong())

    private fun sparkAt(x: Float, y: Float, z: Float, seed: Long) {
        val rnd = java.util.Random(seed + (t * 1000).toLong())
        for (i in 0 until 36) {
            sparks.add(Spark(Vector3(x, y, z), (rnd.nextFloat() - 0.5f) * 2.2f, 1f + rnd.nextFloat() * 2.2f, (rnd.nextFloat() - 0.5f) * 2.2f, t))
        }
    }

    private fun assignLights() {
        var i = 0
        val rv = rooms.getOrNull(selected)
        if (rv != null) {
            for (p in rv.slots.values) {
                for (l in p.look.lights) {
                    if (i >= 3) break
                    placeModel(rv, p.slot, m4)
                    lights.pos[i].set(l.p[0], l.p[1], l.p[2]).mul(m4)
                    val c = Pal.hex(l.c)
                    lights.col[i][0] = srgbToLinear(c.r) * l.i
                    lights.col[i][1] = srgbToLinear(c.g) * l.i
                    lights.col[i][2] = srgbToLinear(c.b) * l.i
                    lights.col[i][3] = l.d
                    i++
                }
            }
        }
        while (i < 3) { lights.col[i][3] = 0f; lights.col[i][0] = 0f; lights.col[i][1] = 0f; lights.col[i][2] = 0f; i++ }
    }

    // ---------- the public side ----------
    /** Builds the garden and the (empty, closed) rooms of a palace. Called once. */
    fun setup(palace: Palace) {
        if (ready || !g.ok) return
        val w = palace.world
        world = w
        rounded = palace.rooms.any { it.round > 0f }
        buildWorld(palace.garden)
        backdrop.build(w)
        light(w)
        for ((i, r) in palace.rooms.withIndex()) {
            val rv = RV(i, r)
            rv.doors = Doors.of(palace.rooms, i)
            rooms.add(rv)
            buildRoom(rv)
        }
        buildPassages(palace)
        ready = true
        snapNext = true
        fitAspect = -1f
    }

    private fun buildPassages(palace: Palace) {
        for (rv in rooms) for (d in rv.doors) {
            val other = Doors.neighbour(palace.rooms, rv.i, d.side) ?: continue
            for ((tag, parts) in Doors.passage(rv.data, d).groupBy { it.t }) {
                val mb = MeshBuf()
                for (p in parts) addPart(mb, p)
                passages.add(Passage(rv.i, other, tag, mb.build()))
            }
        }
    }

    /** A room's state: `owned` = place id -> look id; `locked` = not reached yet (grey, no markers). */
    fun setRoom(i: Int, owned: Map<String, String>, locked: Boolean) {
        val rv = rooms.getOrNull(i) ?: return
        rv.owned = owned
        rv.locked = locked
        buildRoom(rv)
    }

    /** Puts a look on a place of a room, or the place's own (empty / base) state when `variantId` is null; `pop` = the little bounce of a purchase. */
    fun setSlot(i: Int, slotId: String, variantId: String?, noMarker: Boolean = false, pop: Boolean = false) {
        val rv = rooms.getOrNull(i) ?: return
        val s = rv.data.slots.firstOrNull { it.id == slotId } ?: return
        if (isRoomPlace(s)) {
            when (s.type) {
                "walls" -> buildWalls(rv, variantId)
                "floor" -> applyFloor(rv, variantId)
                else -> buildShape(rv, variantId)
            }
            rv.markers.remove(s.id)?.let { m -> m.disc.forEach { it.dispose() }; m.gem.forEach { it.dispose() } }
            if (variantId == null && !noMarker && !rv.locked) addMarker(rv, s)
            if (pop) {
                val mk = s.mk
                if (s.type == "floor") sparkAt(rv.origin.x, 0.3f, rv.origin.z, s.id.hashCode().toLong())
                else sparkAt(rv.origin.x + (mk?.get(0) ?: 0f), if (s.type == "shape") (mk?.get(1) ?: 2.4f) - 0.6f else 1.6f, rv.origin.z + (mk?.get(2) ?: -2.5f), s.id.hashCode().toLong())
            }
        } else buildSlot(rv, s, variantId, noMarker, pop)
        assignLights()
    }

    /** Opens a room (tall walls, markers) or, with -1, shows the whole palace again. */
    fun select(i: Int) {
        selected = if (i in rooms.indices) i else -1
        assignLights()
    }

    /** Moves the camera: to the whole palace (room -1), to a room, or close to one of its places. */
    fun focus(i: Int, slotId: String?, instant: Boolean = false) {
        viewRoom = i
        focusSlot = slotId
        snapNext = instant
        target = if (fitAspect > 0f && ready) goalFor(i, slotId) else null
        if (target == null) fitAspect = -1f   // computed at the next frame, when the shape of the view is known
    }

    /** Design-column position of a world point (valid after a draw); false when it is behind the camera. */
    fun project(v: Vector3, rx: Float, ry: Float, rw: Float, rh: Float, out: FloatArray): Boolean {
        v2.set(v).prj(cam.combined)
        out[0] = rx + (v2.x + 1f) / 2f * rw
        out[1] = ry + (1f - v2.y) / 2f * rh
        return v2.z in -1f..1f
    }

    /** Where the label of a room belongs (design column), or false when it is off the view. */
    fun labelPos(i: Int, rx: Float, ry: Float, rw: Float, rh: Float, out: FloatArray): Boolean {
        val rv = rooms.getOrNull(i) ?: return false
        if (!ready) return false
        v1.set(rv.origin.x, 2.2f, rv.origin.z)
        return project(v1, rx, ry, rw, rh, out)
    }

    // ---------- the camera ----------
    private fun hullPoints(i: Int, c: FloatArray): List<FloatArray> {
        val w = world!!
        if (i < 0) {
            val hx = w.terraceX + 0.3f
            val z0 = w.terraceZ0 - 0.3f
            val z1 = w.terraceZ1 + 0.3f
            c[0] = 0f; c[1] = 0.6f; c[2] = (z0 + z1) / 2f
            return listOf(
                floatArrayOf(-hx, -0.8f, z0), floatArrayOf(hx, -0.8f, z0), floatArrayOf(-hx, -0.8f, z1), floatArrayOf(hx, -0.8f, z1),
                floatArrayOf(-hx, 3.0f, z0), floatArrayOf(hx, 3.0f, z0), floatArrayOf(-hx, 3.0f, z1), floatArrayOf(hx, 3.0f, z1)
            )
        }
        val o = rooms[i].data.origin
        c[0] = o[0]; c[1] = 1.15f; c[2] = o[1]
        return listOf(
            floatArrayOf(-3.5f, -0.8f, -3.5f), floatArrayOf(3.5f, -0.8f, -3.5f), floatArrayOf(-3.5f, -0.8f, 3.5f), floatArrayOf(3.5f, -0.8f, 3.5f),
            floatArrayOf(-3.5f, 3.4f, -3.5f), floatArrayOf(3.5f, 3.4f, -3.5f), floatArrayOf(-3.5f, 3.4f, 3.5f)
        ).map { floatArrayOf(it[0] + o[0], it[1], it[2] + o[1]) }
    }

    /** The camera distance and look target that put a whole hull inside the view, whatever its shape (phone, tablet, desktop). */
    private fun fit(i: Int, elv: Float): Goal {
        val c = FloatArray(3)
        val hull = hullPoints(i, c)
        val tv = tan(16f * PI.toFloat() / 180f)
        val th = tv * aspect
        val xb = 0.94f; val yt = if (i < 0) 0.3f else 0.74f; val yb = -0.93f   // yt leaves room for the sky and mountains above
        val ca = cos(elv)
        val f = floatArrayOf(-(ca * sin(az)), -sin(elv), -(ca * cos(az)))
        var rx = -f[2]; var rz = f[0]
        val rl = hypot(rx, rz); rx /= rl; rz /= rl
        val r = floatArrayOf(rx, 0f, rz)
        val u = floatArrayOf(r[1] * f[2] - r[2] * f[1], r[2] * f[0] - r[0] * f[2], r[0] * f[1] - r[1] * f[0])
        fun dot(a: FloatArray, b: FloatArray) = a[0] * b[0] + a[1] * b[1] + a[2] * b[2]
        val pts = hull.map { p -> val q = floatArrayOf(p[0] - c[0], p[1] - c[1], p[2] - c[2]); floatArrayOf(dot(q, r), dot(q, u), dot(q, f)) }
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
            var lo = 5f; var hi = 120f
            for (k in 0 until 30) {
                d = (lo + hi) / 2f
                val b = box(d, ox, oy)
                if (b[0] >= -xb && b[1] <= xb && b[2] >= yb && b[3] <= yt) hi = d else lo = d
            }
            d = hi
            val b = box(d, ox, oy)
            ox -= (0f - (b[0] + b[1]) / 2f) * d * th
            oy -= ((yt + yb) / 2f - (b[2] + b[3]) / 2f) * d * tv
        }
        if (i < 0) d *= 1.04f   // a border of garden around the palace
        return Goal(c[0] + r[0] * ox + u[0] * oy, c[1] + r[1] * ox + u[1] * oy, c[2] + r[2] * ox + u[2] * oy, d, elv)
    }

    private fun goalFor(i: Int, slotId: String?): Goal {
        val f = fit(i, if (i < 0) OVER_EL else ROOM_EL)
        val rv = rooms.getOrNull(i)
        val s = if (rv != null && slotId != null) rv.data.slots.firstOrNull { it.id == slotId } else null
        if (rv == null || s == null) return f
        val o = rv.data.origin
        // the walls, the floor and the shape are looked at as a whole room, not from close to one spot
        val whole = isRoomPlace(s)
        val ax = if (whole) 0f else s.x.toFloat()
        val az0 = if (whole) 0f else s.z.toFloat()
        val y = when (s.type) { "floor" -> 0.4f; "shape" -> 1.5f; else -> (s.y ?: 0.0).toFloat() + 0.9f }
        val d = if (s.type == "floor" || s.type == "shape") max(8.4f, f.dist * 0.82f) else max(7.2f, f.dist * 0.66f)
        return Goal(o[0] + ax * 0.8f, y, o[1] + az0 * 0.8f, d, ROOM_EL)
    }

    private fun stepCamera(dt: Float) {
        val tg = target ?: return
        if (snapNext) {
            look.set(tg.x, tg.y, tg.z); dist = tg.dist; el = tg.el
            snapNext = false
            return
        }
        val k = 1f - 0.86f.pow(dt * 33f)
        look.x += (tg.x - look.x) * k
        look.y += (tg.y - look.y) * k
        look.z += (tg.z - look.z) * k
        dist += (tg.dist - dist) * k
        el += (tg.el - el) * k
    }

    private fun placeCamera(w: Float, h: Float) {
        cam.viewportWidth = w
        cam.viewportHeight = h
        cam.position.set(look.x + dist * cos(el) * sin(az), look.y + dist * sin(el), look.z + dist * cos(el) * cos(az))
        cam.up.set(0f, 1f, 0f)
        cam.lookAt(look)
        cam.near = max(0.4f, 0.4f * (dist - 8f))
        cam.far = dist + 120f
        cam.update()
    }

    // ---------- touching ----------
    private fun pickAt(x: Float, y: Float, rx: Float, ry: Float, rw: Float, rh: Float): PalaceHit? {
        val nx = (x - rx) / rw * 2f - 1f
        val ny = 1f - (y - ry) / rh * 2f
        v1.set(nx, ny, -1f).prj(cam.invProjectionView)
        v2.set(nx, ny, 1f).prj(cam.invProjectionView)
        ray.origin.set(v1)
        ray.direction.set(v2).sub(v1).nor()
        var best: PalaceHit? = null
        var bestD = Float.MAX_VALUE
        fun consider(b: BoundingBox, hit: PalaceHit) {
            if (Intersector.intersectRayBounds(ray, b, hitV)) {
                val d = ray.origin.dst2(hitV)
                if (d < bestD) { bestD = d; best = hit }
            }
        }
        for (rv in rooms) {
            val o = rv.origin
            val open = rv.i == selected && !rv.locked
            if (open) {
                consider(tmpBox.set(Vector3(o.x - 3.5f, -0.8f, o.z - 3.5f), Vector3(o.x + 3.5f, 0.05f, o.z + 3.5f)), PalaceHit(rv.i, rv.floorSlot?.id))
                if (rv.data.outdoor) {
                    val hh = (rv.data.wallH ?: 1.25).toFloat()
                    consider(tmpBox.set(Vector3(o.x - 3.5f, -0.8f, o.z - 3.5f), Vector3(o.x + 3.5f, hh, o.z - 2.8f)), PalaceHit(rv.i, rv.wallsSlot.id))
                    consider(tmpBox.set(Vector3(o.x - 3.5f, -0.8f, o.z - 3.5f), Vector3(o.x - 2.8f, hh, o.z + 3.5f)), PalaceHit(rv.i, rv.wallsSlot.id))
                } else {
                    consider(tmpBox.set(Vector3(o.x - 3.5f, -0.8f, o.z - 3.5f), Vector3(o.x + 3.5f, 3.4f, o.z - 2.8f)), PalaceHit(rv.i, rv.wallsSlot.id))
                    consider(tmpBox.set(Vector3(o.x - 3.5f, -0.8f, o.z - 3.5f), Vector3(o.x - 2.8f, 3.4f, o.z + 3.5f)), PalaceHit(rv.i, rv.wallsSlot.id))
                }
                for (p in rv.slots.values) for (b in p.b.boxes) {
                    tmpBox.set(b)
                    tmpBox.mul(p.model)
                    consider(tmpBox, PalaceHit(rv.i, p.slot.id))
                }
                for ((id, m) in rv.markers) {
                    tmpBox.set(m.box)
                    tmpBox.mul(rv.model)
                    consider(tmpBox, PalaceHit(rv.i, id))
                }
            } else {
                consider(tmpBox.set(Vector3(o.x - 3.5f, -0.8f, o.z - 3.5f), Vector3(o.x + 3.5f, 0.9f, o.z + 3.5f)), PalaceHit(rv.i, null))
            }
        }
        return best
    }

    private fun input(ui: Ui, x: Float, y: Float, w: Float, h: Float, active: Boolean) {
        val p = ui.ptr
        tapped = false
        tapHit = null
        if (!active) { dragging = false; pinchD = 0f; return }
        val lo = if (selected < 0) 26f else 6.5f
        val hi = if (selected < 0) 80f else 18f
        if (p.down && p.down2) {
            val d = hypot(p.x - p.x2, p.y - p.y2)
            if (pinchD > 0f && d > 1f) { dist = (dist * pinchD / d).coerceIn(lo, hi); target = null }
            pinchD = d
            dragging = false
            return
        }
        pinchD = 0f
        if (p.pressed && ui.inside(p.x, p.y, x, y, w, h)) dragging = true
        if (!p.down) dragging = false
        if (dragging && p.travel > 8f) {
            az = (az - p.dx * 0.0033f).coerceIn(0.12f, 1.3f)
            el = (el + p.dy * 0.0022f).coerceIn(0.3f, 1.25f)
            target = null
        }
        if (p.wheel != 0f && ui.inside(p.x, p.y, x, y, w, h)) { dist = (dist * (1f + p.wheel * 0.1f)).coerceIn(lo, hi); target = null }
        if (p.tap && p.travel < 14f && ui.inside(p.tapX, p.tapY, x, y, w, h)) {
            tapped = true
            placeCamera(w, h)
            tapHit = pickAt(p.tapX, p.tapY, x, y, w, h)
        }
    }

    // ---------- the frame ----------
    /** Updates and draws the view in the given rectangle of the design column. `active` = may react to fingers. */
    fun draw(ui: Ui, dt: Float, x: Float, y: Float, w: Float, h: Float, active: Boolean) {
        t += dt
        aspect = w / h
        tapped = false
        tapHit = null
        if (!ready || !g.ok) return
        if (abs(fitAspect - aspect) > 0.002f) {
            val first = fitAspect < 0f
            fitAspect = aspect
            if (target != null || first) target = goalFor(viewRoom, focusSlot)
        }
        stepCamera(dt)
        input(ui, x, y, w, h, active && ui.enabled)
        // the bounce of a new purchase, and the sparks
        for (rv in rooms) for (p in rv.slots.values) {
            if (p.popAt >= 0f) {
                val u = ((t - p.popAt) / 0.52f).coerceIn(0f, 1f)
                val c = 1.70158f; val q = u - 1f
                val sc = max(0.01f, 1f + (c + 1f) * q * q * q + c * q * q)
                placeModel(rv, p.slot, p.model, sc)
                if (u >= 1f) { p.popAt = -1f; placeModel(rv, p.slot, p.model) }
            }
        }
        val iter = sparks.iterator()
        while (iter.hasNext()) {
            val s = iter.next()
            val age = t - s.t0
            if (age > 1.1f) { iter.remove(); continue }
            val u = age / 1.1f
            s.pos.x += s.vx * 0.53f * dt
            s.pos.y += (s.vy - u * 3f) * 0.53f * dt
            s.pos.z += s.vz * 0.53f * dt
        }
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

    /** Sets the light of the palace for the time on the phone's clock: warm at sunrise and sunset, blue moonlight at night. */
    private fun light(w: World) {
        if (!backdrop.tick(w)) return
        val t = backdrop.time
        haze.set(backdrop.air())
        fun mix(night: String, noon: String, warm: String?): Color {
            val c = Pal.hex(night).lerp(Pal.hex(noon), t.day)
            return if (warm != null) c.lerp(Pal.hex(warm), t.glow * 0.5f) else c
        }
        val sky = mix("#6f82bd", w.lightSky, "#ffd2b0")
        val gr = mix("#333a55", w.lightGround, null)
        // by night the "sun" of the shader is the moon: dim and blue
        val sn = mix("#46598a", w.lightSun, "#ff9a50")
        for ((i, c) in floatArrayOf(sky.r, sky.g, sky.b).withIndex()) lights.sky[i] = srgbToLinear(c) * 0.9f
        for ((i, c) in floatArrayOf(gr.r, gr.g, gr.b).withIndex()) lights.ground[i] = srgbToLinear(c) * 0.9f
        for ((i, c) in floatArrayOf(sn.r, sn.g, sn.b).withIndex()) lights.sunCol[i] = srgbToLinear(c)
        lights.sunDir.set(11f, 19f, 13f).nor()
    }

    private fun render() {
        world?.let { light(it) }
        g.begin(cam, lights, dist + 10f, dist + 62f, haze)
        g.draw(lawn, ident, 0f, lawnTex)
        garden?.let { g.draw(it.opaque, ident) }
        g.beginAlpha()
        g.draw(treeShadows, ident)
        garden?.let { g.draw(it.alpha, ident) }
        g.endAlpha()
        // sky and mountains are painted over the far end of the garden, then the palace is drawn in front of them
        backdrop.draw(g, az, el, cam.viewportWidth, cam.viewportHeight, lights)
        g.begin(cam, lights, dist + 10f, dist + 62f, haze)
        g.draw(terraceSlab, ident)
        g.draw(terraceTop, terraceModel, 0f, terraceTex)
        for (rv in rooms) {
            val open = rv.i == selected
            val gray = if (rv.locked) 1f else 0f
            g.draw(rv.shell, rv.model, gray)
            g.draw(rv.floor, rv.model, gray, rv.floorTex)
            for ((k, b) in rv.walls) if (k == "fixed" || (k == "tall") == open) g.draw(b.opaque, rv.model, gray)
            for ((k, b) in rv.shape) if (k == "fixed" || (k == "tall") == open) g.draw(b.opaque, rv.model, gray)
            for (p in rv.slots.values) if (open || !p.slot.tall) g.draw(p.b.opaque, p.model, gray)
            if (open && !rv.locked) for ((id, m) in rv.markers) {
                if (m.disc.isNotEmpty()) g.draw(m.disc, rv.model)
                val bob = sin(t / 0.42f + id.length) * 0.1f
                m5.set(rv.model).translate(m.gx, m.gy + bob, m.gz).rotate(Vector3.Y, t / 0.7f * 180f / PI.toFloat())
                g.draw(m.gem, m5)
            }
        }
        for (q in passages) {
            val open = q.a == selected || q.b == selected
            if (q.tag != null && (q.tag == "tall") != open) continue
            val gray = if (rooms[q.a].locked || rooms[q.b].locked) 1f else 0f
            g.draw(q.mesh, ident, gray)
        }
        g.beginAlpha()
        for (rv in rooms) {
            val open = rv.i == selected
            val gray = if (rv.locked) 1f else 0f
            for (p in rv.slots.values) if (open || !p.slot.tall) g.draw(p.b.alpha, p.model, gray)
        }
        g.endAlpha()
    }

    override fun dispose() {
        for (rv in rooms) clearRoom(rv)
        rooms.clear()
        for (q in passages) q.mesh.forEach { it.dispose() }
        passages.clear()
        backdrop.dispose()
        lawn.forEach { it.dispose() }
        terraceSlab.forEach { it.dispose() }
        terraceTop.forEach { it.dispose() }
        treeShadows.forEach { it.dispose() }
        garden?.let { free(it) }
        garden = null
        lawnTex?.dispose()
        for (tx in floorTexCache.values) tx.dispose()
        floorTexCache.clear()
        g.dispose()
    }

    companion object {
        private const val OVER_EL = 0.78f
        private const val ROOM_EL = 0.6f
    }
}
