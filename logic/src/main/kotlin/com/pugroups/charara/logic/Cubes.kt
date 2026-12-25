package com.pugroups.charara.logic

/** Cubes in a block of w x h x d places cut to a shape. */
class CubeCfg(val w: Int, val h: Int, val d: Int, val shape: Char, val seed: Int) {
    companion object {
        private const val FIRST = 22
        val COUNT = FIRST + MoreBoards.CUBES.size / 2
        /** f full, r without its corners, s stairs, a an arch, o hollow from top to bottom, p a stepped pyramid, t a tower on a wide foot, c a cross seen from above, h an H. */
        private val PLAN = arrayOf("212f", "222f", "322f", "332s", "323f", "432a", "333r", "333f", "443s", "434o", "535p",
            "442f", "543a", "353f", "434f", "535o", "444r", "554a", "444f", "747p", "454f", "545r",
            // more shapes, for the levels of MoreBoards
            "434t", "535c", "533s", "353a", "443o", "454o", "535h", "545a", "343r", "555c", "545t", "544s", "454r", "555h")
        val PLANS get() = PLAN.size
        private val SEEDS = intArrayOf(6943, 5765, 1181, 4064, 1445, 7079, 137, 5116, 6165, 5511, 3154, 5906, 143, 3681, 4730, 4993, 4601, 4602, 542, 6831, 7749, 152)
        fun of(ref: Int): CubeCfg { val r = ref.coerceIn(0, COUNT - 1); return if (r < FIRST) plan(r, SEEDS[r]) else plan(MoreBoards.CUBES[(r - FIRST) * 2], MoreBoards.CUBES[(r - FIRST) * 2 + 1]) }
        fun plan(k: Int, seed: Int): CubeCfg { val p = PLAN[k]; return CubeCfg(p[0] - '0', p[1] - '0', p[2] - '0', p[3], seed) }
    }

    fun has(x: Int, y: Int, z: Int): Boolean {
        fun edge(v: Int, n: Int) = v == 0 || v == n - 1
        return when (shape) {
            'r' -> !(edge(x, w) && edge(y, h) && edge(z, d))
            's' -> y < h - x
            'a' -> edge(x, w) || y == h - 1
            'o' -> edge(x, w) || edge(z, d)
            't' -> y == 0 || (!edge(x, w) && !edge(z, d))
            'c' -> x == w / 2 || z == d / 2
            'h' -> edge(x, w) || y == h / 2
            'p' -> x >= y && x < w - y && z >= y && z < d - y
            else -> true
        }
    }
}

/** The six ways a cube can go: x right, y up, z towards the viewer. */
object CubeDirs {
    val X = intArrayOf(1, -1, 0, 0, 0, 0)
    val Y = intArrayOf(0, 0, 1, -1, 0, 0)
    val Z = intArrayOf(0, 0, 0, 0, 1, -1)
}

class Cube(val x: Int, val y: Int, val z: Int, val dir: Int)

class CubePuzzle(val cfg: CubeCfg, val cubes: List<Cube>, val solution: List<Int>)

/** A cube that is tapped slides the way its arrow points and leaves, unless another cube stands anywhere in its way. */
class CubeGame(val puzzle: CubePuzzle) {
    val gone = BooleanArray(puzzle.cubes.size)
    val left get() = gone.count { !it }
    val won get() = left == 0

    /** How many free places lie before the first cube in the way of cube i; -1 when nothing is in its way. */
    fun room(i: Int): Int {
        val a = puzzle.cubes[i]
        var best = -1
        for ((k, b) in puzzle.cubes.withIndex()) {
            if (k == i || gone[k]) continue
            val dx = b.x - a.x
            val dy = b.y - a.y
            val dz = b.z - a.z
            val along = dx * CubeDirs.X[a.dir] + dy * CubeDirs.Y[a.dir] + dz * CubeDirs.Z[a.dir]
            if (along <= 0 || kotlin.math.abs(dx) + kotlin.math.abs(dy) + kotlin.math.abs(dz) != along) continue
            if (best < 0 || along - 1 < best) best = along - 1
        }
        return best
    }

    fun tap(i: Int): Boolean {
        if (gone[i] || room(i) >= 0) return false
        gone[i] = true
        return true
    }

    /** A cube that can leave now; taking one away never blocks another, so any will do. */
    fun hint(): Int = gone.indices.firstOrNull { !gone[it] && room(it) < 0 } ?: -1
}

object CubeGen {
    /** The cubes are taken off a whole block one by one, each the way it can go then; so the block can always be cleared. */
    fun make(cfg: CubeCfg): CubePuzzle {
        val rng = Rng(cfg.seed)
        val places = ArrayList<IntArray>()
        for (y in 0 until cfg.h) for (z in 0 until cfg.d) for (x in 0 until cfg.w) if (cfg.has(x, y, z)) places.add(intArrayOf(x, y, z))
        val dirs = IntArray(places.size) { -1 }
        val order = ArrayList<Int>()
        fun clear(i: Int, d: Int) = places.indices.none { k ->
            val dx = places[k][0] - places[i][0]
            val dy = places[k][1] - places[i][1]
            val dz = places[k][2] - places[i][2]
            val along = dx * CubeDirs.X[d] + dy * CubeDirs.Y[d] + dz * CubeDirs.Z[d]
            dirs[k] < 0 && along > 0 && kotlin.math.abs(dx) + kotlin.math.abs(dy) + kotlin.math.abs(dz) == along
        }
        while (order.size < places.size) {
            val open = places.indices.filter { dirs[it] < 0 }.map { i -> i to (0 until 6).filter { clear(i, it) } }.filter { it.second.isNotEmpty() }
            val (i, ways) = open[rng.int(open.size)]
            // rather a way that leads past places where cubes stood: those have to go first
            val best = ways.maxByOrNull { d -> passed(places, i, d) + rng.next() * 1.5 }!!
            dirs[i] = best
            order.add(i)
        }
        return CubePuzzle(cfg, places.indices.map { Cube(places[it][0], places[it][1], places[it][2], dirs[it]) }, order)
    }

    private fun passed(places: List<IntArray>, i: Int, d: Int) = places.count { p ->
        val dx = p[0] - places[i][0]
        val dy = p[1] - places[i][1]
        val dz = p[2] - places[i][2]
        val along = dx * CubeDirs.X[d] + dy * CubeDirs.Y[d] + dz * CubeDirs.Z[d]
        along > 0 && kotlin.math.abs(dx) + kotlin.math.abs(dy) + kotlin.math.abs(dz) == along
    }
}
