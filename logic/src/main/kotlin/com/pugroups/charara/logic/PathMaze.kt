package com.pugroups.charara.logic

import kotlin.math.hypot

class PathCfg(val w: Int, val h: Int, val seconds: Int, val seed: Int) {
    companion object {
        private const val FIRST = 22
        val COUNT = FIRST + MoreBoards.PATHS.size / 2
        fun of(ref: Int): PathCfg {
            val r = ref.coerceIn(0, COUNT - 1)
            return if (r < FIRST) plan(r, 5200 + r * 71) else plan(MoreBoards.PATHS[(r - FIRST) * 2], MoreBoards.PATHS[(r - FIRST) * 2 + 1])
        }
        fun plan(k: Int, seed: Int): PathCfg {
            val w = if (k < 4) 4 else if (k < 11) 5 else 6
            val h = if (k < 4) 5 else if (k < 11) 7 else 8
            return PathCfg(w, h, 30 + w * h / 2, seed)
        }
    }
}

/** A wall from (x1, y1) to (x2, y2), in cell units. */
class Wall(val x1: Double, val y1: Double, val x2: Double, val y2: Double)

/**
 * A maze drawn with slanted walls: a square grid maze whose corners are pushed about. Cells are numbered y * w + x; the
 * middle of a cell is the mean of its four corners.
 */
class PathMaze(val cfg: PathCfg) {
    val walls = ArrayList<Wall>()
    private val cx = Array(cfg.h + 1) { DoubleArray(cfg.w + 1) }
    private val cy = Array(cfg.h + 1) { DoubleArray(cfg.w + 1) }
    private val open = HashSet<Long>()
    val start: Int
    val goal: Int
    /** Where the coin lies: the dead end farthest from the start. */
    val coin: Int
    /** The cells from the start to the goal. */
    val solution: List<Int>

    private fun edge(a: Int, b: Int) = minOf(a, b) * 1000L + maxOf(a, b)
    private fun neighbours(c: Int): List<Int> {
        val x = c % cfg.w
        val y = c / cfg.w
        val out = ArrayList<Int>(4)
        if (x > 0) out.add(c - 1)
        if (x < cfg.w - 1) out.add(c + 1)
        if (y > 0) out.add(c - cfg.w)
        if (y < cfg.h - 1) out.add(c + cfg.w)
        return out
    }

    fun midX(c: Int): Double { val x = c % cfg.w; val y = c / cfg.w; return (cx[y][x] + cx[y][x + 1] + cx[y + 1][x] + cx[y + 1][x + 1]) / 4 }
    fun midY(c: Int): Double { val x = c % cfg.w; val y = c / cfg.w; return (cy[y][x] + cy[y][x + 1] + cy[y + 1][x] + cy[y + 1][x + 1]) / 4 }

    init {
        val rng = Rng(cfg.seed)
        for (y in 0..cfg.h) for (x in 0..cfg.w) {
            cx[y][x] = x + if (x == 0 || x == cfg.w) 0.0 else (rng.next() - 0.5) * 0.36
            // the outer walls zigzag a little, the inner corners move both ways
            cy[y][x] = y + if (y == 0 || y == cfg.h) 0.0 else (rng.next() - 0.5) * 0.36
            if ((x == 0 || x == cfg.w) && y % 2 == 1) cx[y][x] += if (x == 0) 0.2 else -0.2
        }
        start = rng.int(cfg.w)
        // carve: walk and back up until every cell has been visited
        val from = IntArray(cfg.w * cfg.h) { -1 }
        val stack = arrayListOf(start)
        from[start] = start
        while (stack.isNotEmpty()) {
            val c = stack.last()
            val next = neighbours(c).filter { from[it] < 0 }
            if (next.isEmpty()) { stack.removeAt(stack.lastIndex); continue }
            val n = next[rng.int(next.size)]
            from[n] = c
            open.add(edge(c, n))
            stack.add(n)
        }
        fun way(to: Int): List<Int> {
            val out = arrayListOf(to)
            while (out.last() != start) out.add(from[out.last()])
            return out.reversed()
        }
        val cells = (0 until cfg.w * cfg.h).toList()
        goal = cells.filter { it / cfg.w == cfg.h - 1 }.maxByOrNull { way(it).size }!!
        solution = way(goal)
        coin = cells.filter { c -> c != start && c != goal && neighbours(c).count { edge(c, it) in open } == 1 }
            .maxByOrNull { way(it).size } ?: solution[solution.size / 2]

        fun wall(ax: Int, ay: Int, bx: Int, by: Int) = walls.add(Wall(cx[ay][ax], cy[ay][ax], cx[by][bx], cy[by][bx]))
        for (x in 0 until cfg.w) { wall(x, 0, x + 1, 0); wall(x, cfg.h, x + 1, cfg.h) }
        for (y in 0 until cfg.h) { wall(0, y, 0, y + 1); wall(cfg.w, y, cfg.w, y + 1) }
        for (c in cells) {
            val x = c % cfg.w
            val y = c / cfg.w
            if (x < cfg.w - 1 && edge(c, c + 1) !in open) wall(x + 1, y, x + 1, y + 1)
            if (y < cfg.h - 1 && edge(c, c + cfg.w) !in open) wall(x, y + 1, x + 1, y + 1)
        }
    }

    /** Does the straight stroke from a to b stay at least `gap` away from every wall? */
    fun clear(ax: Double, ay: Double, bx: Double, by: Double, gap: Double): Boolean {
        val steps = 1 + (hypot(bx - ax, by - ay) / (gap / 2)).toInt()
        for (i in 0..steps) {
            val px = ax + (bx - ax) * i / steps
            val py = ay + (by - ay) * i / steps
            for (w in walls) if (distance(px, py, w) < gap) return false
        }
        return true
    }

    private fun distance(px: Double, py: Double, w: Wall): Double {
        val dx = w.x2 - w.x1
        val dy = w.y2 - w.y1
        val t = (((px - w.x1) * dx + (py - w.y1) * dy) / (dx * dx + dy * dy)).coerceIn(0.0, 1.0)
        return hypot(px - w.x1 - dx * t, py - w.y1 - dy * t)
    }

    companion object {
        /** How close to a wall a drawn line may come, in cells. */
        const val GAP = 0.09
    }
}
