package com.pugroups.charara.logic

class RopeCfg(val ropes: Int, val hooks: Int, val seed: Int) {
    val w = 4
    val h = 6

    companion object {
        private const val FIRST = 22
        val COUNT = FIRST + MoreBoards.ROPES.size / 2
        fun of(ref: Int): RopeCfg {
            val r = ref.coerceIn(0, COUNT - 1)
            return if (r < FIRST) plan(r, 6400 + r * 83) else plan(MoreBoards.ROPES[(r - FIRST) * 2], MoreBoards.ROPES[(r - FIRST) * 2 + 1])
        }
        fun plan(k: Int, seed: Int): RopeCfg {
            return RopeCfg(if (k < 2) 2 else if (k < 6) 3 else if (k < 11) 4 else if (k < 16) 5 else 6, if (k < 11) 1 else 2, seed)
        }
    }
}

/** At the start ropes `a` < `b` are wound round each other `turns` times; `top` is the one that lies on top beside peg 2a. */
class Twist(val a: Int, val b: Int, val turns: Int, val top: Int)

/** Peg 2i and 2i+1 are the ends of rope i; `pegs` holds the hole (y * w + x) each one stands in. */
class RopePuzzle(val cfg: RopeCfg, val pegs: List<Int>, val twists: List<Twist>, val solution: List<Pair<Int, Int>>)

/**
 * Real ropes: one lies over the other. A lifted peg is carried over everything, so a rope that lies on top comes away, while
 * a rope that lies underneath wraps round the other and hooks it. A rope wound round no other comes free and leaves the board.
 *
 * For each two ropes: `turns` = how often they are wound (1 = a plain crossing, 2 = a hook). It is odd exactly when the
 * straight lines between their pegs cross. A twist has two sides; peg 2a is on side 0 and peg 2a+1 on side 1, and `cross`
 * says that peg 2b is on side 1. Which rope is on top alternates from turn to turn.
 */
class RopeGame(val puzzle: RopePuzzle) {
    private val w = puzzle.cfg.w
    private val n = puzzle.cfg.ropes
    val holes = puzzle.cfg.w * puzzle.cfg.h
    val pegs = puzzle.pegs.toIntArray()
    val gone = BooleanArray(n)
    var moves = 0
    private val wound = IntArray(n * n)
    private val first = IntArray(n * n)               // the rope on top at side 0
    private val cross = BooleanArray(n * n)

    init {
        for (t in puzzle.twists) {
            val k = t.a * n + t.b
            wound[k] = t.turns; first[k] = t.top; cross[k] = pairing(t.a, t.b)
        }
    }

    private fun at(a: Int, b: Int) = minOf(a, b) * n + maxOf(a, b)
    val left get() = gone.count { !it }
    val won get() = left == 0
    fun empty(h: Int) = pegs.indices.none { !gone[it / 2] && pegs[it] == h }
    fun turns(a: Int, b: Int) = if (a == b || gone[a] || gone[b]) 0 else wound[at(a, b)]
    /** The rope on top at side 0 or 1 of the twist of a and b. */
    fun topAt(a: Int, b: Int, side: Int): Int {
        val k = at(a, b)
        return if (side == 0 || wound[k] % 2 == 1) first[k] else a + b - first[k]
    }
    /** Is peg 2b (b the higher rope) on side 1 of the twist? */
    fun crossed(a: Int, b: Int) = cross[at(a, b)]
    private val winding: Int get() { var s = 0; for (a in 0 until n) for (b in a + 1 until n) s += turns(a, b); return s }

    fun crosses(a: Int, b: Int) = crosses(pegs[2 * a], pegs[2 * a + 1], pegs[2 * b], pegs[2 * b + 1], w)
    fun tangled(r: Int) = gone.indices.any { turns(r, it) > 0 }

    /** The ends that lie together: true when peg 2b is nearer to peg 2a+1. */
    private fun pairing(a: Int, b: Int): Boolean {
        fun d(p: Int, q: Int) = kotlin.math.hypot((pegs[p] % w - pegs[q] % w).toDouble(), (pegs[p] / w - pegs[q] / w).toDouble())
        return d(2 * a, 2 * b) + d(2 * a + 1, 2 * b + 1) > d(2 * a, 2 * b + 1) + d(2 * a + 1, 2 * b)
    }

    /** Moves a peg; returns the ropes that came free, or null when the peg cannot go there. */
    fun move(peg: Int, hole: Int): List<Int>? {
        val r = peg / 2
        if (gone[r] || hole !in 0 until holes || !empty(hole)) return null
        val before = BooleanArray(n) { it != r && !gone[it] && crosses(r, it) }
        pegs[peg] = hole
        moves++
        for (o in 0 until n) if (o != r && !gone[o] && crosses(r, o) != before[o]) pass(peg, o)
        for (o in 0 until n) if (o != r && !gone[o]) turn(r, o)
        val free = gone.indices.filter { !gone[it] && !tangled(it) }
        for (x in free) gone[x] = true
        return free
    }

    /** The end `peg` went over rope `o`: it undoes a turn it lies on top of, and adds one when it lies underneath. */
    private fun pass(peg: Int, o: Int) {
        val r = peg / 2
        val a = minOf(r, o)
        val b = maxOf(r, o)
        val k = at(a, b)
        if (wound[k] == 0) { wound[k] = 1; first[k] = r; return }
        // with an odd number of turns both sides are alike; which ends lie together counts again from now on
        if (wound[k] % 2 == 1) cross[k] = pairing(a, b)
        val side = if (r == a) peg % 2 else if (cross[k]) 1 - peg % 2 else peg % 2
        if (topAt(a, b, side) == r) {
            if (side == 0) first[k] = a + b - first[k]                    // the next turn is now the one at this side
            wound[k]--
        } else {
            if (side == 0) first[k] = r
            wound[k]++
        }
    }

    /**
     * Two hooked ropes whose ends lie together the other way now: rope `r` was carried half round and its loop turned with it. At each side of the hook the
     * same ends of the other rope are on top or underneath as before, but the two ends of r have changed places.
     */
    private fun turn(r: Int, o: Int) {
        val a = minOf(r, o)
        val b = maxOf(r, o)
        val k = at(a, b)
        if (wound[k] == 0 || wound[k] % 2 == 1) return
        val now = pairing(a, b)
        if (now == cross[k]) return
        cross[k] = now
        if (r == a) first[k] = a + b - first[k]
    }

    private fun copy(): RopeGame {
        val g = RopeGame(puzzle)
        pegs.copyInto(g.pegs); gone.copyInto(g.gone); g.moves = moves
        wound.copyInto(g.wound); first.copyInto(g.first); cross.copyInto(g.cross)
        return g
    }

    /** What the ropes would do if `peg` went to `hole` (the game itself does not change). */
    fun preview(peg: Int, hole: Int): RopeGame = copy().also { it.move(peg, hole) }

    private fun options(): List<Pair<Int, Int>> {
        val open = (0 until holes).filter { empty(it) }
        return pegs.indices.filter { !gone[it / 2] }.flatMap { p -> open.map { p to it } }
    }

    /** The next one or two moves that free a rope (the most ropes first), else those that unwind the most; null when none does. */
    fun nextMoves(): List<Pair<Int, Int>>? {
        val start = winding
        val open = options()
        val after = open.map { m -> copy().also { it.move(m.first, m.second) } }
        fun gain(g: RopeGame) = (left - g.left) * 100 + start - g.winding
        val one = open.indices.maxByOrNull { gain(after[it]) } ?: return null
        if (after[one].left < left) return listOf(open[one])
        var best: List<Pair<Int, Int>>? = if (gain(after[one]) > 0) listOf(open[one]) else null
        var most = gain(after[one])
        for (i in open.indices) for (m in after[i].options()) {
            val g = after[i].copy()
            if (g.move(m.first, m.second)!!.isNotEmpty()) return listOf(open[i], m)
            if (gain(g) > most) { most = gain(g); best = listOf(open[i], m) }
        }
        return best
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
    /**
     * A tangle in which every rope is caught in another; of a few, the one that takes the longest. The ropes lie in a random
     * order from the lowest to the highest, and in the later levels some start out hooked.
     */
    fun make(cfg: RopeCfg): RopePuzzle {
        val rng = Rng(cfg.seed)
        var best: RopePuzzle? = null
        var bestScore = Int.MIN_VALUE
        var found = 0
        var tries = 0
        while (found < 5 && tries++ < 20000) {
            val pegs = rng.shuffle(MutableList(cfg.w * cfg.h) { it }).take(cfg.ropes * 2)
            // no peg stands on another rope: it would be hard to see what is wound round what
            if (pegs.indices.any { p -> (0 until cfg.ropes).any { it != p / 2 && RopeGame.crosses(pegs[p], pegs[p], pegs[2 * it], pegs[2 * it + 1], cfg.w) } }) continue
            val height = rng.shuffle(MutableList(cfg.ropes) { it })
            val twists = ArrayList<Twist>()
            var hooks = 0
            for (a in 0 until cfg.ropes) for (b in a + 1 until cfg.ropes) {
                val top = if (height[a] > height[b]) a else b
                if (RopeGame.crosses(pegs[2 * a], pegs[2 * a + 1], pegs[2 * b], pegs[2 * b + 1], cfg.w)) twists.add(Twist(a, b, 1, top))
                else if (hooks < cfg.hooks && near(pegs, a, b, cfg.w)) { twists.add(Twist(a, b, 2, top)); hooks++ }
            }
            if (hooks < cfg.hooks) continue
            val p = RopePuzzle(cfg, pegs, twists, emptyList())
            val g = RopeGame(p)
            if ((0 until cfg.ropes).any { !g.tangled(it) }) continue
            val solution = g.solve() ?: continue
            found++
            val score = solution.size * 10 + twists.size
            if (score > bestScore) { bestScore = score; best = RopePuzzle(cfg, pegs, twists, solution) }
        }
        return best ?: error("no rope level for seed ${cfg.seed}")
    }

    /** Side by side, so that a hook between them looks natural: their middles are close and neither is tiny. */
    private fun near(pegs: List<Int>, a: Int, b: Int, w: Int): Boolean {
        fun x(p: Int) = pegs[p] % w
        fun y(p: Int) = pegs[p] / w
        val dx = x(2 * a) + x(2 * a + 1) - x(2 * b) - x(2 * b + 1)
        val dy = y(2 * a) + y(2 * a + 1) - y(2 * b) - y(2 * b + 1)
        fun long(r: Int) = kotlin.math.abs(x(2 * r) - x(2 * r + 1)) + kotlin.math.abs(y(2 * r) - y(2 * r + 1)) >= 2
        return dx * dx + dy * dy in 1..13 && long(a) && long(b)
    }
}
