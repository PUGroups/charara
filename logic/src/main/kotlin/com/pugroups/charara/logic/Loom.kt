package com.pugroups.charara.logic

/** The size of a loom level: `w` threads that hang down and `h` that lie across, of `colors` colours, whether the two halves mirror each other, and how many threads more than needed there are. */
class LoomCfg(val w: Int, val h: Int, val colors: Int, val mirror: Boolean, val spare: Int, val seed: Int) {
    companion object {
        val COUNT = GameBoards.LOOM.size
        fun of(ref: Int): LoomCfg { val r = ref.coerceIn(0, COUNT - 1); return plan(GameBoards.hard(r), GameBoards.LOOM[r]) }

        /** `k` is how hard, 0 to 47. */
        fun plan(k: Int, seed: Int): LoomCfg = LoomCfg(if (k < 3) 3 else if (k < 9) 4 else if (k < 20) 5 else if (k < 34) 6 else 7, if (k < 2) 3 else if (k < 7) 4 else if (k < 14) 5 else if (k < 26) 6 else if (k < 40) 7 else 8,
            if (k < 4) 3 else if (k < 14) 4 else if (k < 30) 5 else 6, k % 3 == 2, if (k < 6) 5 else if (k < 18) 4 else if (k < 34) 3 else 2, seed)
    }
}

/** Thread t is the t-th of the hanging ones, or the (t - w)-th of those across. `color[t]` is its colour, `cloth[y * w + x]` what the finished carpet shows. */
class LoomPuzzle(val cfg: LoomCfg, val color: IntArray, val cloth: IntArray, val solution: List<Int>) {
    val threads = solution.size + cfg.spare
    val n = cfg.w + cfg.h
}

/** A touched spool lays its thread over all that lie already (one that lies is taken up and laid anew). The carpet is done when it looks like the pattern. */
class LoomGame(val puzzle: LoomPuzzle) {
    private val w = puzzle.cfg.w
    private val h = puzzle.cfg.h
    /** The threads that lie, from the lowest to the highest. */
    val order = ArrayList<Int>()
    var used = 0
        private set
    val left get() = puzzle.threads - used
    fun shows(x: Int, y: Int): Int { val a = order.indexOf(x); val b = order.indexOf(w + y); return if (a < 0 && b < 0) -1 else puzzle.color[if (a > b) x else w + y] }
    val won: Boolean get() { for (y in 0 until h) for (x in 0 until w) if (shows(x, y) != puzzle.cloth[y * w + x]) return false; return true }
    val lost get() = left <= 0 && !won

    fun lay(t: Int): Boolean { if (left <= 0 || won || order.lastOrNull() == t) return false; order.remove(t); order.add(t); used++; return true }

    /** Must thread a lie over thread b (when both lie)? */
    fun over(a: Int, b: Int): Boolean {
        if ((a < w) == (b < w) || puzzle.color[a] == puzzle.color[b]) return false
        val x = minOf(a, b); val y = maxOf(a, b) - w
        return puzzle.cloth[y * w + x] == puzzle.color[a]
    }
    /** What still has to be laid, in a good order: as little as there can be. */
    fun rest(): List<Int> {
        // these may stay as they lie: none of them has to go over one that lies above it or that is still to be laid
        val stay = order.toMutableSet()
        val need = puzzle.solution.toSet()
        do {
            val out = stay.filter { a -> puzzle.color.indices.any { b -> over(a, b) && (if (b in stay) order.indexOf(b) > order.indexOf(a) else b in need || b in order) } }
            stay.removeAll(out.toSet())
        } while (out.isNotEmpty())
        val rank = puzzle.solution.withIndex().associate { it.value to it.index }
        // one that lies and is never seen belongs under the others
        return puzzle.color.indices.filter { it !in stay && (it in need || it in order) }.sortedBy { rank[it] ?: -1 }
    }
    fun keep(): Kept? = if (won || lost) null else mapOf("o" to order.toList(), "d" to used)
    fun resume(j: J) { order.clear(); for (x in j["o"].list) order.add(x.int); used = j["d"].int; require(order.toSet().size == order.size && order.all { it in 0 until puzzle.n } && !won && left > 0) }
    fun good(k: Kept): Boolean = LoomGame(puzzle).also { it.resume(J(k)) }.let { it.rest().size <= it.left }
}

object Loom {
    fun make(cfg: LoomCfg): LoomPuzzle {
        for (attempt in 0 until 400) return attempt(cfg, Rng(cfg.seed + attempt * 7919)) ?: continue
        error("no loom level for seed ${cfg.seed}")
    }

    fun attempt(cfg: LoomCfg, rng: Rng): LoomPuzzle? {
        val w = cfg.w; val h = cfg.h; val n = w + h
        val color = IntArray(n)
        for (t in 0 until n) { val o = if (t < w) w - 1 - t else w + (h - 1 - (t - w)); color[t] = if (cfg.mirror && o < t) color[o] else rng.int(cfg.colors) }
        if (color.toSet().size < minOf(cfg.colors, 3)) return null
        // not the same colour twice side by side more than once
        if ((0 until n - 1).count { it != w - 1 && color[it] == color[it + 1] } > 1 + (if (cfg.mirror) 2 else 0)) return null
        val order = rng.shuffle((0 until n).toMutableList())
        if (cfg.mirror) for (t in 0 until n) { val o = if (t < w) w - 1 - t else w + (h - 1 - (t - w)); if (o > t && rng.next() < 0.8) { order.remove(o); order.add(order.indexOf(t) + 1, o) } }
        val rank = IntArray(n); for ((i, t) in order.withIndex()) rank[t] = i
        val cloth = IntArray(w * h) { c -> val x = c % w; val y = w + c / w; color[if (rank[x] > rank[y]) x else y] }
        // a thread that no crossing needs is left out
        val need = order.toMutableList()
        for (t in order) {
            need.remove(t)
            val g = (0 until w * h).all { c -> val x = c % w; val y = w + c / w; val a = need.indexOf(x); val b = need.indexOf(y); (a >= 0 || b >= 0) && color[if (a > b) x else y] == cloth[c] }
            if (!g) { var i = need.indexOfFirst { rank[it] > rank[t] }; if (i < 0) i = need.size; need.add(i, t) }
        }
        if (need.size < n - (if (n < 9) 1 else 2)) return null
        // the order of the crossings must go to and fro between the two kinds
        val turns = (1 until need.size).count { (need[it] < w) != (need[it - 1] < w) }
        if (turns < n / 2 - 1) return null
        return LoomPuzzle(cfg, color, cloth, need)
    }
}
