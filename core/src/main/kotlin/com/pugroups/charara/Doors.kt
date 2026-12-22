package com.pugroups.charara

import com.pugroups.charara.logic.Part
import com.pugroups.charara.logic.Room
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * The doors between the rooms of a palace and the passages that join them. A room has its walls on its back (-z) and left (-x)
 * sides, so a door is cut in such a wall when another room stands on the other side of it.
 */
internal object Doors {
    const val HALF = 0.7f
    const val HEIGHT = 2.35f
    private const val SPACING = 8.6f
    private const val EDGE = 2.3f
    private const val SLACK = 0.04f
    /** Middles to try along a wall, the preferred first. */
    private val PLACES = floatArrayOf(2.2f, -2.2f, 1.2f, -1.2f, 0f, 2.4f, -2.4f, 2.5f, -2.5f, 2f, -2f, 1.8f, -1.8f, 1.6f, -1.6f, 1.4f, -1.4f)

    /** `side` 0: in the left (-x) wall, `at` is the z of the middle; 1: in the back (-z) wall, `at` is the x. Room coordinates. */
    class Door(val side: Int, val at: Float)

    /** The room behind the given wall of room `i`, or null. */
    fun neighbour(rooms: List<Room>, i: Int, side: Int): Int? {
        val o = rooms[i].origin
        val j = rooms.indices.firstOrNull {
            val n = rooms[it].origin
            abs(o[side] - n[side] - SPACING) < 0.1f && abs(o[1 - side] - n[1 - side]) < 0.1f
        }
        return j
    }

    /**
     * The doors of room `i`. A door goes only where its opening and passage are clear of every look of every piece of furniture,
     * both in this room and along the open edge of the room behind. A wall with no such place gets no door; the rooms stay
     * joined through the other row or column.
     */
    fun of(rooms: List<Room>, i: Int): List<Door> = (0..1).mapNotNull { side ->
        val j = neighbour(rooms, i, side) ?: return@mapNotNull null
        // the stretches of the wall that furniture takes up: here near the wall, behind it near the open edge
        val taken = spans(rooms[i], side) { from, _ -> from < -EDGE } + spans(rooms[j], side) { _, to -> to > EDGE }
        // a rounded corner is at the negative end of both walls, and no door is cut in the curve
        val bend = if (rooms[i].round > 0f) -2.2f else -3.2f
        PLACES.firstOrNull { at -> at - HALF >= bend && taken.none { it.second > at - HALF + SLACK && it.first < at + HALF - SLACK } }?.let { Door(side, it) }
    }

    /** Where along the wall the things of a room stand, for those whose depth (from, to) through the wall passes `near`. */
    private fun spans(r: Room, side: Int, near: (Float, Float) -> Boolean): List<Pair<Float, Float>> = r.slots
        .filter { it.type != "walls" && it.type != "floor" && it.type != "shape" }
        .mapNotNull { s ->
            val a = Math.toRadians(s.rot)
            val c = cos(a).toFloat()
            val n = sin(a).toFloat()
            var x0 = Float.MAX_VALUE; var x1 = -Float.MAX_VALUE; var z0 = Float.MAX_VALUE; var z1 = -Float.MAX_VALUE
            for (q in (s.variants + listOfNotNull(s.base)).flatMap { it.parts }) {
                val radius = if (q.sh == "cyl") q.r.max() else if (q.sh == "box") 0f else q.r[0]
                val hx = if (q.sh == "box") q.s[0] / 2f else radius
                val hz = if (q.sh == "box") q.s[2] / 2f else radius
                val hy = if (q.sh == "box") q.s[1] / 2f else if (q.sh == "cyl") q.h / 2f else radius
                val y = (s.y ?: 0.0).toFloat() + q.p[1]
                if (y + hy < 0.15f || y - hy > HEIGHT) continue   // flat on the floor, or above the door
                val x = s.x.toFloat() + q.p[0] * c + q.p[2] * n
                val z = s.z.toFloat() - q.p[0] * n + q.p[2] * c
                val ex = hx * abs(c) + hz * abs(n)
                val ez = hx * abs(n) + hz * abs(c)
                x0 = min(x0, x - ex); x1 = max(x1, x + ex); z0 = min(z0, z - ez); z1 = max(z1, z + ez)
            }
            val from = if (side == 0) x0 else z0
            val to = if (side == 0) x1 else z1
            if (x0 > x1 || !near(from, to)) null else if (side == 0) z0 to z1 else x0 to x1
        }

    /** The gate of a rounded palace: round posts, a true half-round arch and rounded kerbs. Same place as the square one. */
    private fun roundGate(out: MutableList<Part>, r: Room, d: Door, stone: String, gold: String) {
        /** A point `u` through the wall and `v` along it, in palace coordinates. */
        fun at(u: Float, y: Float, v: Float) =
            if (d.side == 0) floatArrayOf(r.origin[0] + u, y, r.origin[1] + d.at + v) else floatArrayOf(r.origin[0] + d.at + v, y, r.origin[1] + u)
        fun post(radius: Float, height: Float, u: Float, y: Float, v: Float, c: String, m: String, t: String?) =
            out.add(Part("cyl", floatArrayOf(0f), floatArrayOf(radius, radius), height, 16, at(u, y, v), null, c, m, false, t))
        fun ball(radius: Float, u: Float, y: Float, v: Float, c: String, m: String, t: String?) =
            out.add(Part("sph", floatArrayOf(0f), floatArrayOf(radius), 0f, 0, at(u, y, v), null, c, m, false, t))
        for (k in intArrayOf(-1, 1)) {
            val v = k * (HALF + 0.08f)
            // the kerb: a low round rail with a ball at each end
            for (i in 0..10) ball(0.11f, -5.3f + i * 0.21f, 0.08f, v, stone, "matte", null)
            post(0.13f, 0.9f, -3.15f, 0.45f, v, stone, "matte", "low")
            ball(0.17f, -3.15f, 0.98f, v, gold, "metal", "low")
            post(0.13f, HEIGHT - HALF, -3.15f, (HEIGHT - HALF) / 2f, v, stone, "matte", "tall")
            ball(0.17f, -3.15f, HEIGHT - HALF, v, gold, "metal", "tall")
        }
        // the arch: short pieces round a half circle from one post to the other
        val n = 14
        val radius = HALF + 0.08f
        for (i in 0 until n) {
            val a = (i + 0.5f) * Math.PI.toFloat() / n
            val turn = Math.toDegrees(a.toDouble()).toFloat() + 90f
            val len = radius * Math.PI.toFloat() / n + 0.05f
            val p = at(-3.15f, HEIGHT - HALF + radius * sin(a), radius * cos(a))
            val size = if (d.side == 0) floatArrayOf(0.3f, 0.2f, len) else floatArrayOf(len, 0.2f, 0.3f)
            val rot = if (d.side == 0) floatArrayOf(-turn, 0f, 0f) else floatArrayOf(0f, 0f, turn)
            out.add(Part("box", size, floatArrayOf(0f), 0f, 0, p, rot, stone, "matte", false, "tall"))
        }
        ball(0.14f, -3.15f, HEIGHT - HALF + radius + 0.14f, 0f, gold, "metal", "tall")
    }

    private fun box(sx: Float, sy: Float, sz: Float, x: Float, y: Float, z: Float, c: String, m: String, t: String?) =
        Part("box", floatArrayOf(sx, sy, sz), floatArrayOf(0f), 0f, 0, floatArrayOf(x, y, z), null, c, m, false, t)

    /** The wall parts with the openings taken out: boxes are split around a door, small ornaments in the way are left out. */
    fun cut(parts: List<Part>, doors: List<Door>): List<Part> {
        var list = parts
        for (d in doors) {
            val across = d.side          // the axis through the wall: 0 = x, 2 = z
            val wall = if (across == 0) 0 else 2
            val along = 2 - wall
            val lo = d.at - HALF
            val hi = d.at + HALF
            val out = ArrayList<Part>()
            for (q in list) {
                val onWall = q.p[wall] < -2.6f
                if (!onWall) { out.add(q); continue }
                if (q.sh != "box" || q.ro != null) {
                    if (!(q.p[along] > lo && q.p[along] < hi && q.p[1] < HEIGHT)) out.add(q)
                    continue
                }
                val a0 = q.p[along] - q.s[along] / 2f
                val a1 = q.p[along] + q.s[along] / 2f
                val y0 = q.p[1] - q.s[1] / 2f
                val y1 = q.p[1] + q.s[1] / 2f
                if (a1 <= lo || a0 >= hi || y0 >= HEIGHT) { out.add(q); continue }
                fun piece(from: Float, to: Float, bottom: Float, top: Float) {
                    if (to - from < 0.02f || top - bottom < 0.02f) return
                    val s = q.s.copyOf()
                    val p = q.p.copyOf()
                    s[along] = to - from
                    p[along] = (from + to) / 2f
                    s[1] = top - bottom
                    p[1] = (bottom + top) / 2f
                    out.add(Part("box", s, q.r, q.h, q.seg, p, null, q.c, q.m, q.cut, q.t))
                }
                piece(a0, min(a1, lo), y0, y1)
                piece(max(a0, hi), a1, y0, y1)
                piece(max(a0, lo), min(a1, hi), HEIGHT, y1)
            }
            list = out
        }
        return list
    }

    /**
     * The passage through a door of room `r`, in palace coordinates: a paved deck with kerbs to the room behind (tag null),
     * low gate posts for the overview ("low") and a tall arched gate for an open room ("tall").
     */
    fun passage(r: Room, d: Door): List<Part> {
        val ox = r.origin[0]
        val oz = r.origin[1]
        val out = ArrayList<Part>()
        // u runs through the wall (negative is towards the other room), v runs along it
        fun add(su: Float, sy: Float, sv: Float, u: Float, y: Float, v: Float, c: String, m: String, t: String?) {
            if (d.side == 0) out.add(box(su, sy, sv, ox + u, y, oz + d.at + v, c, m, t))
            else out.add(box(sv, sy, su, ox + d.at + v, y, oz + u, c, m, t))
        }
        val stone = r.band
        val gold = r.trim
        if (r.round > 0f) {
            // the deck reaches under both floors, so that it fills the notches that their rounded corners leave
            add(4.4f, 0.5f, 2f * HALF, -4.3f, -0.262f, 0f, r.wall, "matte", null)
            roundGate(out, r, d, stone, gold)
            return out
        }
        add(2.7f, 0.5f, 2f * HALF, -4.25f, -0.26f, 0f, r.wall, "matte", null)
        for (k in intArrayOf(-1, 1)) {
            val v = k * (HALF + 0.08f)
            add(2.3f, 0.22f, 0.14f, -4.3f, 0.1f, v, stone, "matte", null)
            add(0.4f, 0.9f, 0.22f, -3.15f, 0.45f, v, stone, "matte", "low")
            add(0.5f, 0.12f, 0.32f, -3.15f, 0.96f, v, gold, "metal", "low")
            add(0.44f, HEIGHT, 0.22f, -3.15f, HEIGHT / 2f, v, stone, "matte", "tall")
            // the shoulders of the arch
            add(0.44f, 0.16f, 0.3f, -3.15f, HEIGHT - 0.3f, k * (HALF - 0.1f), stone, "matte", "tall")
            add(0.44f, 0.16f, 0.22f, -3.15f, HEIGHT - 0.14f, k * (HALF - 0.3f), stone, "matte", "tall")
        }
        add(0.52f, 0.2f, 2f * HALF + 0.5f, -3.15f, HEIGHT + 0.08f, 0f, gold, "metal", "tall")
        return out
    }
}
