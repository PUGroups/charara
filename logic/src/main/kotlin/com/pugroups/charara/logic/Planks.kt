package com.pugroups.charara.logic

import kotlin.math.abs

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

class PlankPuzzle(val cfg: PlankCfg, val planks: List<Plank>, val solution: List<Int>) {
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
}

/**
 * Tapping a screw moves it to a free hole. A screw under a higher board cannot be reached; a board with no screw left
 * falls; an emptied hole can take a screw again only when no board lies over it.
 */
class PlankGame(val puzzle: PlankPuzzle) {
    /** The joints whose screws have been taken out, in order. */
    val pulled = LinkedHashSet<Int>()

    fun present(p: Int) = puzzle.planks[p].a !in pulled || puzzle.planks[p].b !in pulled
    val left get() = puzzle.planks.indices.count { present(it) }
    val won get() = left == 0
    fun covered(j: Int) = puzzle.planks.indices.any { present(it) && puzzle.lies(it, j) }
    val free get() = puzzle.cfg.spare - pulled.count { covered(it) }

    /** Does the screw at this joint still hold a board? */
    fun holds(j: Int) = j !in pulled && puzzle.planks.indices.any { present(it) && (puzzle.planks[it].a == j || puzzle.planks[it].b == j) }

    fun reachable(j: Int): Boolean {
        if (!holds(j)) return false
        var top = -1
        for (i in puzzle.planks.indices) {
            val p = puzzle.planks[i]
            if (p.a == j || p.b == j) top = maxOf(top, p.layer)
        }
        return puzzle.planks.indices.none {
            val p = puzzle.planks[it]
            p.a != j && p.b != j && p.layer > top && present(it) && puzzle.lies(it, j)
        }
    }

    fun tap(j: Int): Boolean {
        if (free <= 0 || !reachable(j)) return false
        pulled.add(j)
        return true
    }

    val lost get() = !won && (free <= 0 || puzzle.joints.none { reachable(it) })

    /** Screws to take, in order, that bring every board down from here; null when there is no way. */
    fun solve(limit: Int = 20000): List<Int>? {
        val dead = HashSet<Long>()
        val g = PlankGame(puzzle)
        g.pulled.addAll(pulled)
        val path = ArrayList<Int>()
        fun go(mask: Long): Boolean {
            if (g.won) return true
            if (dead.size > limit || mask in dead) return false
            for (j in puzzle.joints) {
                if (!g.tap(j)) continue
                path.add(j)
                if (go(mask or (1L shl j))) return true
                path.removeAt(path.lastIndex)
                g.pulled.remove(j)
            }
            dead.add(mask)
            return false
        }
        var start = 0L
        for (j in pulled) start = start or (1L shl j)
        return if (go(start)) path else null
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
