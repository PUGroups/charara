package com.pugroups.charara.logic

/** The size of a canal level: `springs` springs (each with water of its own colour), `holes` cells of grass, `fixed` stones that lie right and cannot be turned, and spare turns in hundredths. */
class CanalCfg(val w: Int, val h: Int, val springs: Int, val holes: Int, val fixed: Int, val spare: Int, val seed: Int) {
    companion object {
        const val COUNT = 69
        fun of(ref: Int): CanalCfg { val r = ref.coerceIn(0, COUNT - 1); return plan(GameBoards.hard(r), 6100 + r * 97) }

        /** `k` is how hard, 0 to 47. */
        fun plan(k: Int, seed: Int): CanalCfg {
            val w = if (k < 3) 3 else if (k < 10) 4 else if (k < 28) 5 else 6
            val h = if (k < 3) 4 else if (k < 10) 5 else if (k < 18) 6 else if (k < 28) 7 else if (k < 40) 8 else 9
            return CanalCfg(w, h, if (k < 15) 1 else if (k < 36) 2 else 3, w * h / (if (k % 3 == 0) 7 else 10), if (k < 6) 1 else maxOf(0, 4 - k / 12), 45 - k * 30 / 47, seed)
        }
    }
}

/**
 * Stones with channels on a grid. `arms[c]` are the sides to which the channel of cell c goes when it lies right (bit 0 up, 1 right, 2 down, 3 left; 0: grass),
 * `turn[c]` how many quarter turns to the right it is away from that, `spring[c]` the number of the spring in it (or -1), `owner[c]` whose water it gets in the end.
 */
class CanalPuzzle(val cfg: CanalCfg, val arms: IntArray, val turn: IntArray, val fixed: BooleanArray, val spring: IntArray, val owner: IntArray) {
    val n = arms.size
    /** The beds: where a channel ends. */
    val beds = (0 until n).filter { arms[it] != 0 && spring[it] < 0 && Integer.bitCount(arms[it]) == 1 }
    val least = (0 until n).sumOf { Canals.need(arms[it], turn[it]) }
    val turns = least + maxOf(3, least * cfg.spare / 100)
}

object Canals {
    fun turned(arms: Int, by: Int): Int { val b = by and 3; return ((arms shl b) or (arms shr (4 - b))) and 15 }
    /** How many quarter turns to the right until the stone lies right. */
    fun need(arms: Int, turn: Int): Int = (0..3).first { turned(arms, turn + it) == arms }

    fun make(cfg: CanalCfg): CanalPuzzle {
        for (attempt in 0 until 500) return attempt(cfg, Rng(cfg.seed + attempt * 7919)) ?: continue
        error("no canal level for seed ${cfg.seed}")
    }

    private fun attempt(cfg: CanalCfg, rng: Rng): CanalPuzzle? {
        val w = cfg.w; val n = w * cfg.h
        val owner = IntArray(n) { -1 }; val arms = IntArray(n); val spring = IntArray(n) { -1 }
        val grass = BooleanArray(n)
        repeat(cfg.holes) { grass[rng.int(n)] = true }
        val free = (0 until n).filter { !grass[it] }
        val from = rng.shuffle(free.toMutableList()).take(cfg.springs)
        if (from.size < cfg.springs) return null
        val open = List(cfg.springs) { arrayListOf(from[it]) }
        for ((i, c) in from.withIndex()) { owner[c] = i; spring[c] = i }
        // the waters grow in turn, each like a tree with long arms
        var left = free.size - cfg.springs
        var idle = 0
        while (left > 0 && idle < cfg.springs * 2) {
            for (i in 0 until cfg.springs) {
                val o = open[i]
                var grown = false
                while (o.isNotEmpty() && !grown) {
                    val k = if (rng.next() < 0.6) o.lastIndex else rng.int(o.size)
                    val c = o[k]
                    val ways = (0..3).filter { d -> val t = step(c, d, w, cfg.h); t >= 0 && !grass[t] && owner[t] < 0 }
                    if (ways.isEmpty() || Integer.bitCount(arms[c]) >= 3) { o.removeAt(k); continue }
                    val d = ways[rng.int(ways.size)]; val t = step(c, d, w, cfg.h)
                    arms[c] = arms[c] or (1 shl d); arms[t] = arms[t] or (1 shl (d xor 2)); owner[t] = i
                    o.add(t); left--; grown = true
                }
                idle = if (grown) 0 else idle + 1
            }
        }
        // what no water reached becomes grass; a spring of almost nothing is no puzzle
        if (left > n / 8) return null
        for (i in 0 until cfg.springs) if (owner.count { it == i } < n / (cfg.springs * 2)) return null
        val turn = IntArray(n); val fixed = BooleanArray(n)
        for (c in 0 until n) if (arms[c] != 0) turn[c] = if (rng.next() < 0.12) 0 else 1 + rng.int(3)
        for (c in rng.shuffle((0 until n).filter { Integer.bitCount(arms[it]) >= 2 }.toMutableList()).take(cfg.fixed)) { turn[c] = 0; fixed[c] = true }
        val p = CanalPuzzle(cfg, arms, turn, fixed, spring, owner)
        return if (CanalGame(p).won) null else p
    }

    fun step(c: Int, d: Int, w: Int, h: Int): Int = when (d) {
        0 -> if (c >= w) c - w else -1
        1 -> if (c % w < w - 1) c + 1 else -1
        2 -> if (c / w < h - 1) c + w else -1
        else -> if (c % w > 0) c - 1 else -1
    }
}

/** A tap turns a stone a quarter to the right. Every bed must get water from one spring only, before the turns are used up. */
class CanalGame(val puzzle: CanalPuzzle) {
    private val w = puzzle.cfg.w
    private val h = puzzle.cfg.h
    val turn = puzzle.turn.copyOf()
    val pinned = puzzle.fixed.copyOf()
    var turned = 0
        private set
    /** The waters in each cell (bit i: spring i), and how many stones lie between it and the spring (-1: dry). */
    val water = IntArray(puzzle.n)
    val far = IntArray(puzzle.n)
    val left get() = puzzle.turns - turned
    val won get() = puzzle.beds.all { blooms(it) }
    val lost get() = !won && left <= 0

    init { flow() }

    /** A bed wants the water it was planned for: one colour, unmixed. */
    fun blooms(c: Int) = water[c] == 1 shl puzzle.owner[c]
    fun arms(c: Int) = Canals.turned(puzzle.arms[c], turn[c])

    private fun flow() {
        water.fill(0); far.fill(-1)
        for (s in 0 until puzzle.n) {
            val i = puzzle.spring[s]
            if (i < 0) continue
            val seen = BooleanArray(puzzle.n)
            val q = ArrayDeque<Int>()
            q.add(s); seen[s] = true
            val d = IntArray(puzzle.n)
            while (q.isNotEmpty()) {
                val c = q.removeFirst()
                water[c] = water[c] or (1 shl i)
                if (far[c] < 0 || d[c] < far[c]) far[c] = d[c]
                for (k in 0..3) if (arms(c) shr k and 1 == 1) {
                    val t = Canals.step(c, k, w, h)
                    if (t >= 0 && !seen[t] && arms(t) shr (k xor 2) and 1 == 1) { seen[t] = true; d[t] = d[c] + 1; q.add(t) }
                }
            }
        }
    }

    fun tap(c: Int): Boolean {
        if (puzzle.arms[c] == 0 || pinned[c] || won || left <= 0) return false
        turn[c] = (turn[c] + 1) and 3; turned++
        flow()
        return true
    }

    /** Lays the next stone right that still lies wrong, as seen from the springs, and fixes it. Costs no turn. Returns the cell, or -1. */
    fun help(): Int {
        val q = ArrayDeque<Int>(); val seen = BooleanArray(puzzle.n)
        for (c in 0 until puzzle.n) if (puzzle.spring[c] >= 0) { q.add(c); seen[c] = true }
        while (q.isNotEmpty()) {
            val c = q.removeFirst()
            if (Canals.need(puzzle.arms[c], turn[c]) > 0) { turn[c] = (turn[c] + Canals.need(puzzle.arms[c], turn[c])) and 3; pinned[c] = true; flow(); return c }
            for (k in 0..3) if (puzzle.arms[c] shr k and 1 == 1) { val t = Canals.step(c, k, w, h); if (!seen[t]) { seen[t] = true; q.add(t) } }
        }
        return -1
    }
    /** The turns still needed the way the level was made. */
    val need get() = (0 until puzzle.n).sumOf { Canals.need(puzzle.arms[it], turn[it]) }

    fun keep(): Kept? = if (won || lost) null else mapOf("d" to turned, "t" to turn.toList(), "p" to Keep.bits(pinned))
    fun resume(j: J) { Keep.ints(j["t"], turn); Keep.bits(j["p"], pinned); turned = j["d"].int; flow(); require(!won && left > 0) }
    fun good(k: Kept): Boolean = CanalGame(puzzle).also { it.resume(J(k)) }.let { it.need <= it.left }
}
