package com.pugroups.charara.logic

/** The size of a shadow level: a yard of `w` by `d` fields, towers up to `h` cubes, `shut` fields where nothing can stand, and spare cubes. */
class ShadeCfg(val w: Int, val d: Int, val h: Int, val shut: Int, val spare: Int, val seed: Int) {
    companion object {
        val COUNT = GameBoards.SHADE.size
        fun of(ref: Int): ShadeCfg { val r = ref.coerceIn(0, COUNT - 1); return plan(GameBoards.hard(r), GameBoards.SHADE[r]) }

        /** `k` is how hard, 0 to 47. */
        fun plan(k: Int, seed: Int): ShadeCfg = ShadeCfg(if (k < 5) 3 else if (k < 20) 4 else if (k < 38) 5 else 6, if (k < 9) 3 else if (k < 28) 4 else 5, if (k < 4) 2 else if (k < 16) 3 else if (k < 34) 4 else 5,
            k * 11 / 47, if (k < 8) 5 else if (k < 20) 4 else if (k < 36) 3 else 2, seed)
    }
}

/**
 * Field (x, y) is y * w + x. The light from the front throws the height `back[x]` on the back wall, the one from the left throws `side[y]` on the right wall.
 * `tall` is one way to build it with `cubes` cubes, which is as few as there can be.
 */
class ShadePuzzle(val cfg: ShadeCfg, val shut: BooleanArray, val tall: IntArray) {
    val back = IntArray(cfg.w) { x -> (0 until cfg.d).maxOf { tall[it * cfg.w + x] } }
    val side = IntArray(cfg.d) { y -> (0 until cfg.w).maxOf { tall[y * cfg.w + it] } }
    val cubes = tall.sum()
    val moves = cubes + cfg.spare
}

/** Cubes are set down one by one; only `cubes` of them may stand at the end. Setting one is a move, taking one away is free. Both shadows must be right. */
class ShadeGame(val puzzle: ShadePuzzle) {
    private val w = puzzle.cfg.w
    private val d = puzzle.cfg.d
    val tall = IntArray(w * d)
    val pinned = BooleanArray(w * d)
    var moved = 0
        private set
    val left get() = puzzle.moves - moved
    val standing get() = tall.sum()
    fun back(x: Int) = (0 until d).maxOf { tall[it * w + x] }
    fun side(y: Int) = (0 until w).maxOf { tall[y * w + it] }
    val won get() = standing <= puzzle.cubes && (0 until w).all { back(it) == puzzle.back[it] } && (0 until d).all { side(it) == puzzle.side[it] }
    val lost get() = !won && left <= 0
    fun can(c: Int) = !won && left > 0 && !puzzle.shut[c] && !pinned[c] && tall[c] < puzzle.cfg.h && standing < puzzle.cubes
    fun add(c: Int): Boolean { if (!can(c)) return false; tall[c]++; moved++; return true }
    fun take(c: Int): Boolean { if (won || pinned[c] || tall[c] == 0) return false; tall[c]--; return true }

    /** Builds one more tower of the known way and fixes it; what is too much elsewhere goes. Costs no move. Returns the field, or -1. */
    fun help(): Int {
        val c = puzzle.tall.indices.filter { puzzle.tall[it] > 0 && !pinned[it] }.maxByOrNull { puzzle.tall[it] } ?: return -1
        tall[c] = puzzle.tall[c]; pinned[c] = true
        // what stands in the light, and then what is over the number
        for (o in tall.indices) if (!pinned[o]) tall[o] = minOf(tall[o], puzzle.back[o % w], puzzle.side[o / w])
        while (standing > puzzle.cubes) { val o = tall.indices.filter { !pinned[it] && tall[it] > 0 }.maxByOrNull { tall[it] - puzzle.tall[it] } ?: break; tall[o]-- }
        if (puzzle.tall.indices.all { puzzle.tall[it] == 0 || pinned[it] }) for (o in tall.indices) if (!pinned[o]) tall[o] = 0
        return c
    }
    fun keep(): Kept? = if (won || lost) null else mapOf("t" to tall.toList(), "d" to moved, "p" to Keep.bits(pinned))
    fun resume(j: J) { Keep.ints(j["t"], tall); Keep.bits(j["p"], pinned); moved = j["d"].int; require(tall.indices.all { tall[it] in 0..puzzle.cfg.h && (tall[it] == 0 || !puzzle.shut[it]) } && standing <= puzzle.cubes && !won && left > 0) }
    fun good(k: Kept): Boolean = ShadeGame(puzzle).also { it.resume(J(k)) }.let { g -> g.tall.indices.sumOf { maxOf(0, puzzle.tall[it] - g.tall[it]) } <= g.left }
}

object Shades {
    fun make(cfg: ShadeCfg): ShadePuzzle {
        for (attempt in 0 until 20000) return attempt(cfg, Rng(cfg.seed + attempt * 7919)) ?: continue
        error("no shadow level for seed ${cfg.seed}")
    }

    fun attempt(cfg: ShadeCfg, rng: Rng): ShadePuzzle? {
        val w = cfg.w; val d = cfg.d
        val shut = BooleanArray(w * d); var n = cfg.shut; var tries = 0
        while (n > 0 && tries++ < 200) { val c = rng.int(w * d); if (!shut[c] && (0 until d).count { !shut[it * w + c % w] } > 1 && (0 until w).count { !shut[c / w * w + it] } > 1) { shut[c] = true; n-- } }
        val tall = IntArray(w * d)
        // every row and every column gets its highest tower
        val xs = rng.shuffle((0 until w).toMutableList()); val ys = rng.shuffle((0 until d).toMutableList())
        for (i in 0 until maxOf(w, d)) {
            val x = if (i < w) xs[i] else xs[rng.int(w)]; val y = if (i < d) ys[i] else ys[rng.int(d)]
            if (shut[y * w + x]) return null
            tall[y * w + x] = 1 + rng.int(cfg.h)
        }
        val p = ShadePuzzle(cfg, shut, tall)
        if (p.back.max() < cfg.h || p.back.toSet().size < 2 || p.side.toSet().size < 2) return null
        // as few cubes as there can be: for each height as many towers as the wall that needs more of it
        val least = (1..cfg.h).sumOf { h -> h * maxOf(p.back.count { it == h }, p.side.count { it == h }) }
        return if (p.cubes != least) null else p
    }
}
