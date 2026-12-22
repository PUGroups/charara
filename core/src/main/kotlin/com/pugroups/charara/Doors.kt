package com.pugroups.charara

import com.pugroups.charara.logic.Part
import com.pugroups.charara.logic.Room
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * The doors between the rooms of a palace and the passages that join them. A room has its walls on its back (-z) and left (-x)
 * sides, so a door is cut in such a wall when another room stands on the other side of it.
 */
internal object Doors {
    const val HALF = 0.7f
    const val HEIGHT = 2.35f
    private const val SPACING = 8.6f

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

    /** The doors of room `i`, each put where it is farthest from the things that stand or hang on that wall. */
    fun of(rooms: List<Room>, i: Int): List<Door> = (0..1).filter { neighbour(rooms, i, it) != null }.map { side ->
        val taken = rooms[i].slots
            .filter { it.type != "walls" && it.type != "floor" && it.type != "shape" }
            .filter { (if (side == 0) it.x else it.z).toFloat() < -2.2f }
            .map { (if (side == 0) it.z else it.x).toFloat() }
        val places = floatArrayOf(2.2f, -2.2f, 1.2f, -1.2f, 0f)
        Door(side, places.maxByOrNull { p -> min(2.5f, taken.minOfOrNull { abs(it - p) } ?: 2.5f) }!!)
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
