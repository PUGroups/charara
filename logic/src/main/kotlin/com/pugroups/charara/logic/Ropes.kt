package com.pugroups.charara.logic

class RopeCfg(val ropes: Int, val seed: Int) {
    val w = 4
    val h = 6

    companion object {
        const val COUNT = 22
        fun of(ref: Int): RopeCfg {
            val k = ref.coerceIn(0, COUNT - 1)
            return RopeCfg(if (k < 2) 2 else if (k < 6) 3 else if (k < 11) 4 else if (k < 16) 5 else 6, 6400 + k * 83)
        }
    }
}

/** Peg 2i and 2i+1 are the ends of rope i; `pegs` holds the hole (y * w + x) each one stands in. */
class RopePuzzle(val cfg: RopeCfg, val pegs: List<Int>, val solution: List<Pair<Int, Int>>)

/** Moving a peg to an empty hole drags its rope. A rope that crosses no other rope comes free and leaves the board. */
class RopeGame(val puzzle: RopePuzzle) {
    private val w = puzzle.cfg.w
    val holes = puzzle.cfg.w * puzzle.cfg.h
    val pegs = puzzle.pegs.toIntArray()
    val gone = BooleanArray(puzzle.cfg.ropes)
    var moves = 0

    val left get() = gone.count { !it }
    val won get() = left == 0
    fun empty(h: Int) = pegs.indices.none { !gone[it / 2] && pegs[it] == h }

    fun crosses(a: Int, b: Int) = crosses(pegs[2 * a], pegs[2 * a + 1], pegs[2 * b], pegs[2 * b + 1], w)
    fun tangled(r: Int) = gone.indices.any { it != r && !gone[it] && crosses(r, it) }

    /** Moves a peg; returns the ropes that came free, or null when the peg cannot go there. */
    fun move(peg: Int, hole: Int): List<Int>? {
        if (gone[peg / 2] || hole !in 0 until holes || !empty(hole)) return null
        pegs[peg] = hole
        moves++
        val free = gone.indices.filter { !gone[it] && !tangled(it) }
        for (r in free) gone[r] = true
        return free
    }

    private fun copy(): RopeGame {
        val g = RopeGame(puzzle)
        pegs.copyInto(g.pegs); gone.copyInto(g.gone); g.moves = moves
        return g
    }

    private fun options(): List<Pair<Int, Int>> {
        val open = (0 until holes).filter { empty(it) }
        return pegs.indices.filter { !gone[it / 2] }.flatMap { p -> open.map { p to it } }
    }

    /** The next one or two moves that free a rope (the most ropes first); null when none does. */
    fun nextMoves(): List<Pair<Int, Int>>? {
        var best: Pair<Int, Int>? = null
        var most = 0
        val first = options()
        for (m in first) {
            val n = copy().move(m.first, m.second)!!.size
            if (n > most) { best = m; most = n }
        }
        best?.let { return listOf(it) }
        for (m in first) {
            val g = copy()
            g.move(m.first, m.second)
            for (n in g.options()) if (g.copy().move(n.first, n.second)!!.isNotEmpty()) return listOf(m, n)
        }
        return null
    }

    fun solve(): List<Pair<Int, Int>>? {
        val g = copy()
        val all = ArrayList<Pair<Int, Int>>()
        while (!g.won) {
            val step = g.nextMoves() ?: return null
            for ((p, h) in step) g.move(p, h)
            all.addAll(step)
        }
        return all
    }

    companion object {
        /** Do the straight ropes a-b and c-d (holes of a grid w wide) meet anywhere? */
        fun crosses(a: Int, b: Int, c: Int, d: Int, w: Int): Boolean {
            fun side(p: Int, q: Int, r: Int) = Integer.signum((q % w - p % w) * (r / w - p / w) - (q / w - p / w) * (r % w - p % w))
            fun within(p: Int, q: Int, r: Int) = r % w in minOf(p % w, q % w)..maxOf(p % w, q % w) && r / w in minOf(p / w, q / w)..maxOf(p / w, q / w)
            val s1 = side(a, b, c); val s2 = side(a, b, d); val s3 = side(c, d, a); val s4 = side(c, d, b)
            if (s1 * s2 < 0 && s3 * s4 < 0) return true
            return (s1 == 0 && within(a, b, c)) || (s2 == 0 && within(a, b, d)) || (s3 == 0 && within(c, d, a)) || (s4 == 0 && within(c, d, b))
        }
    }
}

object RopeGen {
    /** A tangle in which every rope crosses another; of a few, the one with the fewest quick ways out. */
    fun make(cfg: RopeCfg): RopePuzzle {
        val rng = Rng(cfg.seed)
        var best: RopePuzzle? = null
        var bestScore = Int.MIN_VALUE
        var found = 0
        var tries = 0
        while (found < 12 && tries++ < 20000) {
            val pegs = rng.shuffle(MutableList(cfg.w * cfg.h) { it }).take(cfg.ropes * 2)
            val p = RopePuzzle(cfg, pegs, emptyList())
            val g = RopeGame(p)
            if ((0 until cfg.ropes).any { !g.tangled(it) }) continue
            val solution = g.solve() ?: continue
            found++
            var crossings = 0
            for (i in 0 until cfg.ropes) for (j in i + 1 until cfg.ropes) if (g.crosses(i, j)) crossings++
            val score = solution.size * 10 + crossings
            if (score > bestScore) { bestScore = score; best = RopePuzzle(cfg, pegs, solution) }
        }
        return best ?: error("no rope level for seed ${cfg.seed}")
    }
}
