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

class RingCfg(val w: Int, val h: Int, val stubs: Int, val seed: Int) {
    companion object {
        const val COUNT = 22
        fun of(ref: Int): RingCfg {
            val k = ref.coerceIn(0, COUNT - 1)
            return RingCfg(if (k < 6) 3 else 4, if (k < 4) 3 else if (k < 12) 4 else 5, if (k < 3) 0 else minOf(4, 1 + k / 5), 9100 + k * 53)
        }
    }
}

class RingPuzzle(val cfg: RingCfg, val rings: List<Ring>, val links: List<Link>, val solution: List<Int>)

/**
 * Tapping a ring turns it a quarter clockwise. A ring cannot turn while it holds another, while its loose rod would hit a
 * neighbour, or while a neighbour's loose rod sits in its gap. A clip comes off when the gap reaches it; a ring with no
 * clip on either side falls off the board.
 */
class RingGame(val puzzle: RingPuzzle) {
    private val n = puzzle.rings.size
    val gap = IntArray(n) { puzzle.rings[it].gap }
    val stub = IntArray(n) { puzzle.rings[it].stub }
    val on = BooleanArray(puzzle.links.size) { true }
    private val at = IntArray(puzzle.cfg.w * puzzle.cfg.h) { -1 }.also { a -> for (r in puzzle.rings) a[r.y * puzzle.cfg.w + r.x] = r.id }

    val left get() = puzzle.rings.count { present(it.id) }
    val won get() = on.none { it }
    fun present(id: Int) = puzzle.links.indices.any { on[it] && (puzzle.links[it].holder == id || puzzle.links[it].held == id) }
    fun holds(id: Int) = puzzle.links.indices.any { on[it] && puzzle.links[it].holder == id }

    private fun neighbour(id: Int, dir: Int): Int {
        val r = puzzle.rings[id]
        val x = r.x + RingDirs.DX[dir]
        val y = r.y + RingDirs.DY[dir]
        if (x < 0 || y < 0 || x >= puzzle.cfg.w || y >= puzzle.cfg.h) return -1
        val o = at[y * puzzle.cfg.w + x]
        return if (o >= 0 && present(o)) o else -1
    }

    fun canTurn(id: Int): Boolean {
        if (!present(id) || puzzle.rings[id].hub || holds(id)) return false
        if (stub[id] >= 0) {
            val d = (stub[id] + 1) % 4
            val o = neighbour(id, d)
            if (o >= 0 && (puzzle.rings[o].hub || gap[o] != (d + 2) % 4 || stub[o] == (d + 2) % 4)) return false
        }
        for (d in 0 until 4) {
            val o = neighbour(id, d)
            if (o >= 0 && stub[o] == (d + 2) % 4) return false
        }
        return true
    }

    /** Turns the ring; returns the clips that came off, or null when it cannot turn. */
    fun tap(id: Int): List<Int>? {
        if (!canTurn(id)) return null
        gap[id] = (gap[id] + 1) % 4
        if (stub[id] >= 0) stub[id] = (stub[id] + 1) % 4
        val off = puzzle.links.indices.filter { on[it] && puzzle.links[it].held == id && puzzle.links[it].dir == gap[id] }
        for (i in off) on[i] = false
        return off
    }

    private fun copy(): RingGame {
        val g = RingGame(puzzle)
        gap.copyInto(g.gap); stub.copyInto(g.stub); on.copyInto(g.on)
        return g
    }

    private fun key(): String = buildString { for (i in 0 until n) { append(gap[i]); append(stub[i] + 1) } }

    /** The shortest taps that take one more clip off, or null when there are none. */
    fun nextRelease(limit: Int = 4000): List<Int>? {
        val seen = hashSetOf(key())
        val queue = ArrayDeque<Pair<RingGame, List<Int>>>()
        queue.add(copy() to emptyList())
        while (queue.isNotEmpty() && seen.size < limit) {
            val (g, path) = queue.removeFirst()
            for (r in puzzle.rings) {
                if (!g.canTurn(r.id)) continue
                val c = g.copy()
                val off = c.tap(r.id) ?: continue
                if (off.isNotEmpty()) return path + r.id
                if (seen.add(c.key())) queue.add(c to path + r.id)
            }
        }
        return null
    }

    /** Taps that clear the board from here, taking one clip off at a time; null when stuck. */
    fun solve(): List<Int>? {
        val g = copy()
        val all = ArrayList<Int>()
        while (!g.won) {
            val step = g.nextRelease() ?: return null
            for (id in step) g.tap(id)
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
        val n = cfg.w * cfg.h
        val rank = rng.shuffle(MutableList(n) { it })
        val links = ArrayList<Link>()
        fun join(a: Int, b: Int, dirAB: Int) {
            // the one with the lower rank is held and comes free first
            if (rank[a] < rank[b]) links.add(Link(b, a, dirAB)) else links.add(Link(a, b, (dirAB + 2) % 4))
        }
        val pairs = ArrayList<IntArray>()
        for (i in 0 until n) {
            if (i % cfg.w < cfg.w - 1) pairs.add(intArrayOf(i, i + 1, 1))
            if (i + cfg.w < n) pairs.add(intArrayOf(i, i + cfg.w, 2))
        }
        rng.shuffle(pairs)
        val linked = BooleanArray(n)
        for (p in pairs) if (!linked[p[0]] || !linked[p[1]] || rng.next() < 0.3) {
            join(p[0], p[1], p[2]); linked[p[0]] = true; linked[p[1]] = true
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
        // loose rods start by pointing out of the board
        val edge = rng.shuffle((0 until n).filter { !hub[it] && (it % cfg.w == 0 || it % cfg.w == cfg.w - 1 || it < cfg.w || it >= n - cfg.w) }.toMutableList())
        val apart = ArrayList<Int>()
        for (i in edge) if (apart.size < cfg.stubs && apart.none { kotlin.math.abs(it % cfg.w - i % cfg.w) + kotlin.math.abs(it / cfg.w - i / cfg.w) < 2 }) apart.add(i)
        if (apart.size < cfg.stubs) return null
        for (i in apart) {
            val x = i % cfg.w
            val y = i / cfg.w
            val out = (0 until 4).filter { d -> x + RingDirs.DX[d] !in 0 until cfg.w || y + RingDirs.DY[d] !in 0 until cfg.h }
            stubs[i] = out[rng.int(out.size)]
        }
        val rings = (0 until n).map { Ring(it, it % cfg.w, it / cfg.w, hub[it], gaps[it], stubs[it]) }
        return RingPuzzle(cfg, rings, links, emptyList())
    }
}
