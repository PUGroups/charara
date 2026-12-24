package com.pugroups.charara.logic

import kotlin.math.abs
import kotlin.math.hypot

/** A board screwed at its two end points; `layer` is its height in the pile (higher lies on top). */
class Plank(val a: Int, val b: Int, val layer: Int)

class PlankCfg(val planks: Int, val spare: Int, val seed: Int) {
    val w = 4
    val h = 5

    companion object {
        const val COUNT = 22
        fun of(ref: Int): PlankCfg {
            val k = ref.coerceIn(0, COUNT - 1)
            return PlankCfg(5 + k * 8 / (COUNT - 1), if (k < 7) 3 else 2, 7300 + k * 61)
        }
    }
}

class PlankPuzzle(val cfg: PlankCfg, val planks: List<Plank>, val solution: List<Pair<Int, Int>>) {
    /** The grid points that have a screw at the start (point = y * w + x). */
    val joints: List<Int> = planks.flatMap { listOf(it.a, it.b) }.distinct().sorted()
    /** Does plank p lie over grid point j (its ends included)? */
    fun lies(p: Int, j: Int): Boolean {
        val pl = planks[p]
        val ax = pl.a % cfg.w; val ay = pl.a / cfg.w
        val bx = pl.b % cfg.w; val by = pl.b / cfg.w
        val x = j % cfg.w; val y = j / cfg.w
        return (bx - ax) * (y - ay) == (by - ay) * (x - ax) && x in minOf(ax, bx)..maxOf(ax, bx) && y in minOf(ay, by)..maxOf(ay, by)
    }
    /** How long plank p is, in grid steps. */
    fun length(p: Int): Double {
        val pl = planks[p]
        return hypot((pl.a % cfg.w - pl.b % cfg.w).toDouble(), (pl.a / cfg.w - pl.b / cfg.w).toDouble())
    }
}

/**
 * Tapping a screw lifts it, and it goes into a free hole. A screw under a higher board cannot be reached. A board left on one
 * screw swings down and hangs from it (and may then cover other holes); a board with no screw left falls. A hole takes a
 * screw only when it is empty and no board lies over it. A screw put away can be moved again to another free hole.
 */
class PlankGame(val puzzle: PlankPuzzle) {
    /** Screws taken out, in order: the grid point each came from -> the hole it went to (-1, -2, ... are the spare holes). */
    val moved = LinkedHashMap<Int, Int>()

    fun screwed(j: Int) = j !in moved
    fun present(p: Int) = screwed(puzzle.planks[p].a) || screwed(puzzle.planks[p].b)
    val left get() = puzzle.planks.indices.count { present(it) }
    val won get() = left == 0

    /** The one point a swinging board hangs from, or -1 when it is screwed at both ends (or has fallen). */
    fun pivot(p: Int): Int {
        val pl = puzzle.planks[p]
        return when {
            screwed(pl.a) == screwed(pl.b) -> -1
            screwed(pl.a) -> pl.a
            else -> pl.b
        }
    }

    /** Does board p, where it is now, lie over grid point j? */
    fun over(p: Int, j: Int): Boolean {
        if (!present(p)) return false
        val o = pivot(p)
        if (o < 0) return puzzle.lies(p, j)
        val w = puzzle.cfg.w
        val below = j / w - o / w
        return j % w == o % w && below >= 0 && below <= puzzle.length(p) + 0.2
    }

    fun covered(j: Int) = puzzle.planks.indices.any { over(it, j) }

    /** The holes a lifted screw may go to now. */
    fun freeHoles(): List<Int> {
        val taken = moved.values.toHashSet()
        return (1..puzzle.cfg.spare).map { -it }.filter { it !in taken } +
            puzzle.joints.filter { !screwed(it) && it !in taken && !covered(it) }
    }
    val free get() = freeHoles().size

    /** Does the screw at this joint still hold a board? */
    fun holds(j: Int) = screwed(j) && puzzle.planks.indices.any { present(it) && (puzzle.planks[it].a == j || puzzle.planks[it].b == j) }

    fun reachable(j: Int): Boolean {
        if (!holds(j)) return false
        var top = -1
        for (p in puzzle.planks) if (p.a == j || p.b == j) top = maxOf(top, p.layer)
        return puzzle.planks.indices.none {
            val p = puzzle.planks[it]
            p.a != j && p.b != j && p.layer > top && over(it, j)
        }
    }

    /** Is there a screw put away in this hole that can be taken out again? */
    fun parked(hole: Int) = moved.containsValue(hole) && (hole < 0 || !covered(hole))

    /** Moves the screw of joint j, or the one put away in hole j, to a free hole. */
    fun tap(j: Int, hole: Int): Boolean {
        if (hole !in freeHoles()) return false
        if (j >= 0 && reachable(j)) { moved[j] = hole; return true }
        if (!parked(j)) return false
        val from = moved.entries.first { it.value == j }.key
        moved[from] = hole
        return true
    }

    val lost get() = !won && (free <= 0 || puzzle.joints.none { reachable(it) })

    /** Moves (screw, hole) that bring every board down from here; null when there is no way. */
    fun solve(limit: Int = 20000): List<Pair<Int, Int>>? {
        val dead = HashSet<String>()
        val g = PlankGame(puzzle)
        g.moved.putAll(moved)
        val path = ArrayList<Pair<Int, Int>>()
        fun go(): Boolean {
            if (g.won) return true
            var from = 0L
            var to = 0L
            for ((j, h) in g.moved) { from = from or (1L shl j); to = to or (1L shl (if (h < 0) 40 - h else h)) }
            val key = "$from:$to"
            if (dead.size > limit || key in dead) return false
            dead.add(key)
            val holes = g.freeHoles()
            // the spare holes are all alike: one of them is enough to try
            val choices = holes.filter { it >= 0 } + listOfNotNull(holes.firstOrNull { it < 0 })
            fun visit(j: Int): Boolean {
                val before = LinkedHashMap(g.moved)
                for (h in choices) {
                    if (!g.tap(j, h)) continue
                    path.add(j to h)
                    if (go()) return true
                    path.removeAt(path.lastIndex)
                    g.moved.clear(); g.moved.putAll(before)
                }
                return false
            }
            for (j in puzzle.joints) if (g.reachable(j) && visit(j)) return true
            // then the screws put away, which may make room
            for (h in g.moved.values.toList()) if (g.parked(h) && visit(h)) return true
            return false
        }
        return if (go()) path else null
    }
}

object PlankGen {
    /** A level that can always be cleared: the same config gives the same level. */
    fun make(cfg: PlankCfg): PlankPuzzle {
        for (attempt in 0 until 600) {
            val p = build(cfg, Rng(cfg.seed + attempt * 7919)) ?: continue
            val g = PlankGame(p)
            // some screws start out under a board, so the order matters
            if (p.joints.count { !g.reachable(it) } < minOf(4, cfg.planks / 3)) continue
            val solution = g.solve() ?: continue
            return PlankPuzzle(cfg, p.planks, solution)
        }
        error("no plank level for seed ${cfg.seed}")
    }

    private fun build(cfg: PlankCfg, rng: Rng): PlankPuzzle? {
        val planks = ArrayList<Plank>()
        val used = HashSet<Int>()
        var tries = 0
        while (planks.size < cfg.planks && tries++ < 500) {
            val a = rng.int(cfg.w * cfg.h)
            val b = rng.int(cfg.w * cfg.h)
            val dx = abs(a % cfg.w - b % cfg.w)
            val dy = abs(a / cfg.w - b / cfg.w)
            if (a == b || !(dx == 0 || dy == 0 || dx == dy) || maxOf(dx, dy) > 3) continue
            val key = minOf(a, b) * 100 + maxOf(a, b)
            if (!used.add(key)) continue
            planks.add(Plank(a, b, planks.size))
        }
        return if (planks.size == cfg.planks) PlankPuzzle(cfg, planks, emptyList()) else null
    }
}
