package com.pugroups.charara.logic

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * A ring. Lengths are in steps between neighbours, angles in whole degrees clockwise from the right. `gap` is the middle of
 * its opening (NONE: a closed ring) and `rods` the directions of the rods fixed to it; each ends in a clip that just reaches
 * the rim of a neighbour.
 */
class Ring(val id: Int, val x: Double, val y: Double, val gap: Int, val rods: List<Int>) {
    companion object { const val NONE = 9999 }
}

/** `count` rings stand on a honeycomb of w x h places. `pick` is the layout RingGen.search chose (-1: not chosen yet). */
class RingCfg(val w: Int, val h: Int, val count: Int, val stubs: Int, val seed: Int, val pick: Int = -1) {
    companion object {
        private const val FIRST = 22
        val COUNT = FIRST + MoreBoards.RINGS.size / 3
        /** Found with RingGen.search, which is too slow to run on a phone; search again when the rules change (RingsTest fails then). */
        private val PICKS = intArrayOf(0, 0, 0, 0, 0, 0, 1, 10, 1, 0, 2, 0, 13, 8, 0, 1, 12, 5, 1, 0, 4, 8)
        fun of(ref: Int): RingCfg {
            val r = ref.coerceIn(0, COUNT - 1)
            val m = (r - FIRST) * 3
            return if (r < FIRST) plan(r, 9100 + r * 53, PICKS.getOrElse(r) { -1 }) else plan(MoreBoards.RINGS[m], MoreBoards.RINGS[m + 1], MoreBoards.RINGS[m + 2])
        }
        fun plan(k: Int, seed: Int, pick: Int): RingCfg {
            return RingCfg(if (k < 8) 3 else 4, if (k < 4) 3 else if (k < 12) 4 else 5, 4 + k * 8 / (FIRST - 1), if (k < 3) 0 else minOf(4, 1 + k / 6),
                seed, pick)
        }
    }
}

/** Turning ring `id` by `by` degrees (clockwise when positive) and letting go. */
data class Turn(val id: Int, val by: Int)

class RingPuzzle(val cfg: RingCfg, val rings: List<Ring>, val solution: List<Turn>)

/**
 * A ring turns freely under the finger, either way. The clips of other rings slide along its rim and in and out of its gap.
 * It cannot turn while one of its own clips holds another ring, and it stops where a rod hits something. When the finger is
 * lifted, every ring that no clip joins to another breaks: it was let go with all its clips in gaps.
 */
class RingGame(val puzzle: RingPuzzle) {
    private val rings = puzzle.rings
    private val n = rings.size
    /** How far each ring has been turned from its start. */
    val turned = IntArray(n)
    val gone = BooleanArray(n)
    /** Where the last turn was stopped. */
    var hitX = 0.0; private set
    var hitY = 0.0; private set
    private val near: List<List<Int>> = rings.map { a -> rings.filter { it.id != a.id && hypot(it.x - a.x, it.y - a.y) < 1.1 }.map { it.id } }

    val left get() = gone.count { !it }
    val won get() = left == 0
    fun present(id: Int) = !gone[id]
    fun gapOf(id: Int) = if (rings[id].gap == Ring.NONE) Ring.NONE else rings[id].gap + turned[id]

    private fun towards(from: Int, to: Int) = Math.toDegrees(atan2(rings[to].y - rings[from].y, rings[to].x - rings[from].x))

    /** The ring that rod `k` of ring `a` points straight at, or -1. */
    fun aimsAt(a: Int, k: Int): Int {
        val d = (rings[a].rods[k] + turned[a]).toDouble()
        return near[a].firstOrNull { !gone[it] && abs(diff(towards(a, it), d)) <= AIM } ?: -1
    }

    /** Is the clip of that rod closed round the rim of ring b (and not in its gap)? */
    fun grips(a: Int, k: Int, b: Int): Boolean =
        !gone[a] && !gone[b] && aimsAt(a, k) == b && (rings[b].gap == Ring.NONE || abs(diff(towards(b, a), gapOf(b).toDouble())) > CLEAR)

    fun holds(a: Int) = rings[a].rods.indices.any { k -> aimsAt(a, k).let { it >= 0 && grips(a, k, it) } }
    private fun joined(a: Int) = holds(a) || near[a].any { b -> rings[b].rods.indices.any { grips(b, it, a) } }

    /** The distance from a point to the rim of ring b, along the middle of its tube. */
    private fun toRim(b: Int, x: Double, y: Double): Double {
        val dx = x - rings[b].x
        val dy = y - rings[b].y
        val g = gapOf(b)
        if (g == Ring.NONE || abs(diff(Math.toDegrees(atan2(dy, dx)), g.toDouble())) >= OPEN) return abs(hypot(dx, dy) - RAD)
        var best = 9.0
        for (e in intArrayOf(-OPEN, OPEN)) {
            val r = (g + e) * PI / 180
            best = minOf(best, hypot(dx - RAD * cos(r), dy - RAD * sin(r)))
        }
        return best
    }

    /** How much room ring `id` has where it is now; below 0 something is in its way. Remembers the tightest place. */
    private fun room(id: Int): Double {
        val a = rings[id]
        var best = 9.0
        fun see(d: Double, x: Double, y: Double) { if (d < best) { best = d; hitX = x; hitY = y } }
        for (rod in a.rods) {
            val r = (rod + turned[id]) * PI / 180
            for (s in 0..2) {
                val l = RAD + 0.08 + (TIP - RAD - 0.08) * s / 2
                val x = a.x + l * cos(r); val y = a.y + l * sin(r)
                val fat = if (s == 2) CLIP else ROD
                for (b in near[id]) {
                    if (gone[b]) continue
                    see(toRim(b, x, y) - fat - TUBE, x, y)
                    for (other in rings[b].rods) {
                        val q = (other + turned[b]) * PI / 180
                        for (z in 0..2) {
                            val m = RAD + 0.08 + (TIP - RAD - 0.08) * z / 2
                            see(hypot(rings[b].x + m * cos(q) - x, rings[b].y + m * sin(q) - y) - fat - (if (z == 2) CLIP else ROD), x, y)
                        }
                    }
                }
            }
        }
        // the ends of its rim against the rods of others; a clip that aims at its middle slides on instead
        for (b in near[id]) {
            if (gone[b]) continue
            for ((k, rod) in rings[b].rods.withIndex()) {
                if (aimsAt(b, k) == id) continue
                val q = (rod + turned[b]) * PI / 180
                for (s in 1..2) {
                    val m = RAD + 0.08 + (TIP - RAD - 0.08) * s / 2
                    val x = rings[b].x + m * cos(q); val y = rings[b].y + m * sin(q)
                    see(toRim(id, x, y) - (if (s == 2) CLIP else ROD) - TUBE, x, y)
                }
            }
        }
        return best
    }

    fun canTurn(id: Int) = !gone[id] && !holds(id)

    /** Turns a ring one degree; false when something stops it (see hitX, hitY). */
    fun step(id: Int, by: Int): Boolean {
        if (!canTurn(id)) return false
        val before = room(id)
        turned[id] += by
        val after = room(id)
        if (after >= 0 || after > before) return true
        turned[id] -= by
        return false
    }

    /** The finger is lifted: the rings that are joined to nothing break. Returns them. */
    fun release(): List<Int> {
        val out = (0 until n).filter { !gone[it] && !joined(it) }
        for (r in out) gone[r] = true
        return out
    }

    /** Turns ring `id` as far as it goes towards `by` degrees and lets go. */
    fun play(m: Turn): List<Int> {
        repeat(abs(m.by)) { if (!step(m.id, if (m.by > 0) 1 else -1)) return@repeat }
        return release()
    }

    fun copy(): RingGame {
        val g = RingGame(puzzle)
        turned.copyInto(g.turned); gone.copyInto(g.gone)
        return g
    }

    /** The places worth letting ring `id` go at: every 30 degrees and where it is stopped, with the way there. */
    private fun stops(id: Int): List<Int> {
        if (!canTurn(id)) return emptyList()
        val out = ArrayList<Int>()
        val from = turned[id]
        var round = false
        for (by in intArrayOf(1, -1)) {
            if (round) break
            var d = 0
            while (abs(d) < 360) {
                if (!step(id, by)) { if (d != 0) out.add(d); break }
                d += by
                if (((rings[id].gap + turned[id]) % 30 + 30) % 30 == 0) out.add(d)
            }
            if (abs(d) >= 360) round = true
            turned[id] = from
        }
        return out.map { if (it > 180 && round) it - 360 else it }.sortedBy { abs(it) }
    }

    /** The fewest turns after which one more ring breaks, or null when none were found. */
    fun nextBreak(limit: Int = 300): List<Turn>? {
        val seen = HashSet<String>()
        val queue = ArrayDeque<Pair<RingGame, List<Turn>>>()
        queue.add(copy() to emptyList())
        seen.add(turned.joinToString(","))
        while (queue.isNotEmpty() && seen.size < limit) {
            val (g, path) = queue.removeFirst()
            for (r in 0 until n) for (d in g.stops(r)) {
                val c = g.copy()
                c.turned[r] += d
                if (c.release().isNotEmpty()) return path + Turn(r, d)
                if (seen.add(c.turned.joinToString(",") { ((it % 360 + 360) % 360).toString() })) queue.add(c to path + Turn(r, d))
            }
        }
        return null
    }

    /** Turns that clear the board from here. Breaking a ring never closes a way, so one can be broken after the other. */
    fun solve(limit: Int = 300): List<Turn>? {
        val g = copy()
        val all = ArrayList<Turn>()
        while (!g.won) {
            val step = g.nextBreak(limit) ?: return null
            for (m in step) { g.turned[m.id] += m.by; g.release() }
            all.addAll(step)
        }
        return all
    }

    companion object {
        /** The radius of a ring, half the thickness of its tube, how far a clip reaches from the middle of its ring, and half its width. */
        const val RAD = 0.385
        const val TUBE = 0.045
        const val TIP = 1 - RAD
        const val CLIP = 0.05
        const val ROD = 0.03
        /** Half the opening in degrees; how near its middle a clip must be to be out; how straight a clip must aim to close. */
        const val OPEN = 50
        const val CLEAR = 35
        const val AIM = 3

        /** The turn from b to a, -180..180. */
        fun diff(a: Double, b: Double): Double { var d = (a - b) % 360; if (d > 180) d -= 360; if (d < -180) d += 360; return d }
    }
}

object RingGen {
    /** The level of this config; it can always be cleared. */
    fun make(cfg: RingCfg): RingPuzzle {
        val rings = build(cfg, Rng(cfg.seed + (if (cfg.pick >= 0) cfg.pick else search(cfg)) * 7919)) ?: error("no ring level for seed ${cfg.seed}")
        val solution = RingGame(RingPuzzle(cfg, rings, emptyList())).solve() ?: error("ring level ${cfg.seed} cannot be cleared")
        return RingPuzzle(cfg, rings, solution)
    }

    /** The number of a layout that can be cleared; of a few, the one that takes the most turns for its rings. */
    fun search(cfg: RingCfg): Int {
        var best = -1
        var most = -1
        var found = 0
        for (attempt in 0 until 4000) {
            val rings = build(cfg, Rng(cfg.seed + attempt * 7919)) ?: continue
            val s = RingGame(RingPuzzle(cfg, rings, emptyList())).solve(120) ?: continue
            if (s.size > most) { most = s.size; best = attempt }
            if (++found >= (if (cfg.stubs == 0) 1 else 10)) break
        }
        return best
    }

    private fun build(cfg: RingCfg, rng: Rng): List<Ring>? {
        // a connected patch of a honeycomb: every other row is moved half a step
        fun px(c: Int) = c % cfg.w + (if (c / cfg.w % 2 == 1) 0.5 else 0.0)
        fun py(c: Int) = c / cfg.w * SQRT3_2
        fun near(a: Int, b: Int) = a != b && hypot(px(a) - px(b), py(a) - py(b)) < 1.1
        val all = 0 until cfg.w * cfg.h
        val cells = arrayListOf(rng.int(cfg.w * cfg.h))
        while (cells.size < cfg.count) {
            // rather places with few neighbours, so that the patch is open and rods have room to turn
            val next = all.filter { c -> c !in cells && cells.any { near(it, c) } }.sortedBy { c -> cells.count { near(it, c) } * 10 + rng.int(12) }
            if (next.isEmpty()) return null
            cells.add(next[0])
        }
        val n = cells.size
        fun dir(a: Int, b: Int) = Math.round(Math.toDegrees(atan2(py(cells[b]) - py(cells[a]), px(cells[b]) - px(cells[a])))).toInt()
        val rank = rng.shuffle(MutableList(n) { it })
        val pairs = ArrayList<Pair<Int, Int>>()
        for (a in 0 until n) for (b in a + 1 until n) if (near(cells[a], cells[b])) pairs.add(a to b)
        rng.shuffle(pairs)
        val group = IntArray(n) { it }
        val rods = Array(n) { ArrayList<Int>() }
        val clips = Array(n) { ArrayList<Int>() }
        for ((a, b) in pairs) {
            // all hang together; now and then one link more
            val same = group[a] == group[b]
            if (same && rng.next() > 0.15) continue
            val old = group[b]
            for (i in 0 until n) if (group[i] == old) group[i] = group[a]
            // the one with the lower rank is held and comes free first
            val holder = if (rank[a] < rank[b]) b else a
            val held = a + b - holder
            rods[holder].add(dir(holder, held)); clips[held].add(dir(held, holder))
        }
        val gaps = IntArray(n)
        for (i in 0 until n) {
            val busy = rods[i] + clips[i]
            val free = (0 until 12).map { it * 30 }.filter { g -> busy.all { abs(RingGame.diff(it.toDouble(), g.toDouble())) >= 59 } }
            if (free.isEmpty()) { if (clips[i].isEmpty()) gaps[i] = Ring.NONE else return null }
            else gaps[i] = free[rng.int(free.size)]
        }
        // loose rods, on rings that can turn, where they are in nobody's way yet
        var left = cfg.stubs
        for (i in rng.shuffle((0 until n).filter { clips[it].isNotEmpty() }.toMutableList())) {
            if (left == 0) break
            val busy = rods[i] + clips[i]
            val free = (0 until 12).map { it * 30 }.filter { g ->
                busy.all { abs(RingGame.diff(it.toDouble(), g.toDouble())) >= 45 } && abs(RingGame.diff(gaps[i].toDouble(), g.toDouble())) >= 59 &&
                    (0 until n).none { it != i && near(cells[i], cells[it]) && abs(RingGame.diff(dir(i, it).toDouble(), g.toDouble())) < 45 }
            }
            if (free.isEmpty()) continue
            rods[i].add(free[rng.int(free.size)]); left--
        }
        if (left > 0) return null
        return (0 until n).map { Ring(it, px(cells[it]), py(cells[it]), gaps[it], rods[it]) }
    }

    private const val SQRT3_2 = 0.8660254037844386
}
