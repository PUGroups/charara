package com.pugroups.charara.logic

/** The size of a lock level: `rings` with `steps` places each, `links` by which a ring turns another one with it, the fewest turns it takes, and how many more there are. */
class LockCfg(val rings: Int, val steps: Int, val links: Int, val least: Int, val spare: Int, val seed: Int) {
    companion object {
        val COUNT = GameBoards.LOCK.size
        fun of(ref: Int): LockCfg { val r = ref.coerceIn(0, COUNT - 1); return plan(GameBoards.hard(r), GameBoards.LOCK[r]) }

        /** `k` is how hard, 0 to 47. */
        fun plan(k: Int, seed: Int): LockCfg = LockCfg(if (k < 6) 3 else if (k < 26) 4 else 5, if (k < 14) 6 else 8,
            if (k < 2) 1 else if (k < 6) 2 else if (k < 16) 3 else if (k < 26) 4 else if (k < 36) 5 else 6, 4 + k * 10 / 47, if (k < 8) 8 else if (k < 20) 6 else if (k < 36) 4 else 3, seed)
    }
}

/**
 * `link[a * rings + b]`: how ring b turns when ring a is turned one place to the right (1: along, -1: against it, 0: not at all). A ring is right when it stands at 0.
 * `far[s]` is the fewest turns from state s to the open lock.
 */
class LockPuzzle(val cfg: LockCfg, val link: IntArray, val start: IntArray, val far: IntArray) {
    val least = far[code(start)]
    val turns = least + cfg.spare
    fun code(at: IntArray): Int { var s = 0; for (x in at) s = s * cfg.steps + x; return s }
}

class LockGame(val puzzle: LockPuzzle) {
    private val n = puzzle.cfg.steps
    val rings = puzzle.cfg.rings
    val at = puzzle.start.copyOf()
    var turned = 0
        private set
    val left get() = puzzle.turns - turned
    val won get() = at.all { it == 0 }
    val lost get() = !won && left <= 0
    fun pull(a: Int, b: Int) = if (a == b) 1 else puzzle.link[a * rings + b]

    /** Turns ring `r` one place to the right (by = 1) or to the left (by = -1), and with it the rings that hang on it. */
    fun turn(r: Int, by: Int): Boolean {
        if (won || left <= 0) return false
        for (b in 0 until rings) at[b] = Math.floorMod(at[b] + by * pull(r, b), n)
        turned++
        return true
    }
    /** The best next turn: the ring, and which way; null when it is open. */
    fun next(): Pair<Int, Int>? {
        val here = puzzle.far[puzzle.code(at)]
        if (here == 0) return null
        for (r in 0 until rings) for (by in intArrayOf(1, -1)) {
            val to = IntArray(rings) { Math.floorMod(at[it] + by * pull(r, it), n) }
            if (puzzle.far[puzzle.code(to)] == here - 1) return r to by
        }
        return null
    }
    fun keep(): Kept? = if (won || lost) null else mapOf("a" to at.toList(), "d" to turned)
    fun resume(j: J) { Keep.ints(j["a"], at); turned = j["d"].int; require(at.all { it in 0 until n } && !won && left > 0) }
    fun good(k: Kept): Boolean = LockGame(puzzle).also { it.resume(J(k)) }.let { it.puzzle.far[it.puzzle.code(it.at)] <= it.left }
}

object Locks {
    fun make(cfg: LockCfg): LockPuzzle {
        for (attempt in 0 until 400) return attempt(cfg, Rng(cfg.seed + attempt * 7919)) ?: continue
        error("no lock level for seed ${cfg.seed}")
    }

    fun attempt(cfg: LockCfg, rng: Rng): LockPuzzle? {
        val r = cfg.rings; val n = cfg.steps
        val link = IntArray(r * r)
        var left = cfg.links
        while (left > 0) { val a = rng.int(r); val b = rng.int(r); if (a == b || link[a * r + b] != 0) continue; link[a * r + b] = if (rng.next() < 0.6) 1 else -1; left-- }
        // from the open lock outwards, turn by turn: every turn can be taken back
        var size = 1; repeat(r) { size *= n }
        val far = IntArray(size) { -1 }; val q = IntArray(size); var head = 0; var tail = 1
        far[0] = 0
        val at = IntArray(r)
        while (head < tail) {
            val s = q[head++]
            var x = s; for (i in r - 1 downTo 0) { at[i] = x % n; x /= n }
            for (a in 0 until r) for (by in intArrayOf(1, -1)) {
                var t = 0
                for (b in 0 until r) t = t * n + Math.floorMod(at[b] + by * (if (a == b) 1 else link[a * r + b]), n)
                if (far[t] < 0) { far[t] = far[s] + 1; q[tail++] = t }
            }
        }
        val fit = (0 until tail).filter { far[q[it]] == cfg.least }
        if (fit.isEmpty()) return null
        // every ring should have to move
        for (i in 0 until 40) {
            var x = q[fit[rng.int(fit.size)]]
            val start = IntArray(r); for (k in r - 1 downTo 0) { start[k] = x % n; x /= n }
            if (start.count { it == 0 } <= (if (r > 3) 1 else 0)) return LockPuzzle(cfg, link, start, far)
        }
        return null
    }
}
