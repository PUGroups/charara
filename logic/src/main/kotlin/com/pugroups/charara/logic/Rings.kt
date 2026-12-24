package com.pugroups.charara.logic

/** Directions: 0 up, 1 right, 2 down, 3 left. */
object RingDirs {
    val DX = intArrayOf(0, 1, 0, -1)
    val DY = intArrayOf(-1, 0, 1, 0)
}

/** A rod fixed to ring `holder`, clipped on the rim of ring `held` (a neighbour). `dir` looks from `held` to `holder`. */
class Link(val holder: Int, val held: Int, val dir: Int)

/** A ring on the grid. A hub is closed and only holds; the others have one gap. `stub` is a loose rod that turns with the ring (-1: none). */
class Ring(val id: Int, val x: Int, val y: Int, val hub: Boolean, val gap: Int, val stub: Int)

/** `count` rings stand on a w x h grid; the other places stay empty. */
class RingCfg(val w: Int, val h: Int, val count: Int, val stubs: Int, val seed: Int) {
    companion object {
        const val COUNT = 22
        fun of(ref: Int): RingCfg {
            val k = ref.coerceIn(0, COUNT - 1)
            return RingCfg(if (k < 6) 3 else 4, if (k < 4) 3 else if (k < 12) 4 else 5, 4 + k * 10 / (COUNT - 1), if (k < 3) 0 else minOf(3, 1 + k / 7), 9100 + k * 53)
        }
    }
}

/** A quarter turn of ring `id`: `by` is 1 clockwise, -1 the other way. */
data class Turn(val id: Int, val by: Int)

class RingPuzzle(val cfg: RingCfg, val rings: List<Ring>, val links: List<Link>, val solution: List<Turn>)

/**
 * A ring is turned a quarter at a time, either way. It cannot turn while it holds another, while one of its loose rods would
 * hit a neighbour, or while a neighbour's loose rod sits in its gap. A clip comes off when the gap reaches it; its rod stays
 * on the ring it belongs to and gets in the way from then on. A ring with no clip on either side falls off the board.
 */
class RingGame(val puzzle: RingPuzzle) {
    private val n = puzzle.rings.size
    val gap = IntArray(n) { puzzle.rings[it].gap }
    /** The loose rods of each ring, one bit for each direction. */
    val rods = IntArray(n) { val d = puzzle.rings[it].stub; if (d >= 0) 1 shl d else 0 }
    /** Those that still lie where their clip came off: the ring that got away slides past them. */
    private val resting = IntArray(n)
    val on = BooleanArray(puzzle.links.size) { true }
    private val at = IntArray(puzzle.cfg.w * puzzle.cfg.h) { -1 }.also { a -> for (r in puzzle.rings) a[r.y * puzzle.cfg.w + r.x] = r.id }

    val left get() = puzzle.rings.count { present(it.id) }
    val won get() = on.none { it }
    fun present(id: Int) = puzzle.links.indices.any { on[it] && (puzzle.links[it].holder == id || puzzle.links[it].held == id) }
    fun holds(id: Int) = puzzle.links.indices.any { on[it] && puzzle.links[it].holder == id }
    fun hasRod(id: Int, dir: Int) = rods[id] shr dir and 1 == 1

    private fun neighbour(id: Int, dir: Int): Int {
        val r = puzzle.rings[id]
        val x = r.x + RingDirs.DX[dir]
        val y = r.y + RingDirs.DY[dir]
        if (x < 0 || y < 0 || x >= puzzle.cfg.w || y >= puzzle.cfg.h) return -1
        val o = at[y * puzzle.cfg.w + x]
        return if (o >= 0 && present(o)) o else -1
    }

    fun canTurn(id: Int, by: Int): Boolean {
        if (!present(id) || puzzle.rings[id].hub || holds(id)) return false
        for (d in 0 until 4) {
            val o = neighbour(id, d)
            if (o < 0) continue
            val back = (d + 2) % 4
            if (hasRod(o, back) && resting[o] shr back and 1 == 0) return false
            // the rod that comes to point this way needs the neighbour's gap, and an empty one
            if (hasRod(id, (d - by + 4) % 4) && (puzzle.rings[o].hub || gap[o] != back || hasRod(o, back))) return false
        }
        return true
    }

    private fun turned(mask: Int, by: Int) = (if (by > 0) (mask shl 1) or (mask shr 3) else (mask shr 1) or (mask shl 3)) and 15

    /** Turns the ring; returns the clips that came off, or null when it cannot turn. */
    fun turn(id: Int, by: Int): List<Int>? {
        if (!canTurn(id, by)) return null
        gap[id] = (gap[id] + by + 4) % 4
        rods[id] = turned(rods[id], by)
        resting[id] = 0
        val off = puzzle.links.indices.filter { on[it] && puzzle.links[it].held == id && puzzle.links[it].dir == gap[id] }
        for (i in off) {
            on[i] = false
            val l = puzzle.links[i]
            val bit = 1 shl (l.dir + 2) % 4
            rods[l.holder] = rods[l.holder] or bit
            resting[l.holder] = resting[l.holder] or bit
        }
        return off
    }

    private fun copy(): RingGame {
        val g = RingGame(puzzle)
        gap.copyInto(g.gap); rods.copyInto(g.rods); resting.copyInto(g.resting); on.copyInto(g.on)
        return g
    }

    private fun key(): String = buildString { for (i in 0 until n) { append((gap[i] + 48).toChar()); append((rods[i] + 48).toChar()); append((resting[i] + 48).toChar()) } }

    /** The shortest turns that take one more clip off, or null when there are none. */
    fun nextRelease(limit: Int = 4000): List<Turn>? {
        val seen = hashSetOf(key())
        val queue = ArrayDeque<Pair<RingGame, List<Turn>>>()
        queue.add(copy() to emptyList())
        while (queue.isNotEmpty() && seen.size < limit) {
            val (g, path) = queue.removeFirst()
            for (r in puzzle.rings) for (by in intArrayOf(1, -1)) {
                if (!g.canTurn(r.id, by)) continue
                val c = g.copy()
                val off = c.turn(r.id, by) ?: continue
                if (off.isNotEmpty()) return path + Turn(r.id, by)
                if (seen.add(c.key())) queue.add(c to path + Turn(r.id, by))
            }
        }
        return null
    }

    /** Turns that clear the board from here, taking one clip off at a time; null when stuck. */
    fun solve(): List<Turn>? {
        val g = copy()
        val all = ArrayList<Turn>()
        while (!g.won) {
            val step = g.nextRelease() ?: return null
            for (m in step) g.turn(m.id, m.by)
            all.addAll(step)
        }
        return all
    }
}

object RingGen {
    /** A level that can always be cleared: the same config gives the same level. */
    fun make(cfg: RingCfg): RingPuzzle {
        for (attempt in 0 until 1500) {
            val p = build(cfg, Rng(cfg.seed + attempt * 7919)) ?: continue
            val solution = RingGame(p).solve() ?: continue
            return RingPuzzle(cfg, p.rings, p.links, solution)
        }
        error("no ring level for seed ${cfg.seed}")
    }

    private fun build(cfg: RingCfg, rng: Rng): RingPuzzle? {
        // a connected patch of places
        val cells = ArrayList<Int>()
        fun beside(c: Int): List<Int> = (0 until 4).mapNotNull { d ->
            val x = c % cfg.w + RingDirs.DX[d]
            val y = c / cfg.w + RingDirs.DY[d]
            if (x in 0 until cfg.w && y in 0 until cfg.h) y * cfg.w + x else null
        }
        cells.add(rng.int(cfg.w * cfg.h))
        while (cells.size < cfg.count) {
            val next = cells.flatMap { beside(it) }.filter { it !in cells }.distinct()
            cells.add(next[rng.int(next.size)])
        }
        val n = cells.size
        fun ringAt(i: Int, d: Int): Int {
            val x = cells[i] % cfg.w + RingDirs.DX[d]
            val y = cells[i] / cfg.w + RingDirs.DY[d]
            return if (x in 0 until cfg.w && y in 0 until cfg.h) cells.indexOf(y * cfg.w + x) else -1
        }
        val rank = rng.shuffle(MutableList(n) { it })
        val links = ArrayList<Link>()
        val pairs = ArrayList<IntArray>()
        for (i in 0 until n) for (d in 1..2) { val o = ringAt(i, d); if (o >= 0) pairs.add(intArrayOf(i, o, d)) }
        rng.shuffle(pairs)
        val linked = BooleanArray(n)
        for ((a, b, d) in pairs) if (!linked[a] || !linked[b] || rng.next() < 0.3) {
            // the one with the lower rank is held and comes free first
            if (rank[a] < rank[b]) links.add(Link(b, a, d)) else links.add(Link(a, b, (d + 2) % 4))
            linked[a] = true; linked[b] = true
        }
        val gaps = IntArray(n)
        val hub = BooleanArray(n)
        for (i in 0 until n) {
            val clips = links.filter { it.held == i }.map { it.dir }
            hub[i] = clips.isEmpty()
            val free = (0 until 4).filter { it !in clips }
            if (free.isEmpty()) return null
            gaps[i] = free[rng.int(free.size)]
        }
        val stubs = IntArray(n) { -1 }
        // loose rods start by pointing at an empty place, on rings that do not touch
        var left = cfg.stubs
        for (i in rng.shuffle((0 until n).filter { !hub[it] }.toMutableList())) {
            val out = (0 until 4).filter { ringAt(i, it) < 0 }
            if (left == 0 || out.isEmpty() || (0 until 4).any { d -> ringAt(i, d).let { it >= 0 && stubs[it] >= 0 } }) continue
            stubs[i] = out[rng.int(out.size)]
            left--
        }
        if (left > 0) return null
        val rings = (0 until n).map { Ring(it, cells[it] % cfg.w, cells[it] / cfg.w, hub[it], gaps[it], stubs[it]) }
        return RingPuzzle(cfg, rings, links, emptyList())
    }
}
