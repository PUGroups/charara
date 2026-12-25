package com.pugroups.charara.logic

/**
 * A saying to reveal. `words` are its words in reading order; the pictures (`icons`) hint at it; the words listed in `reveal`
 * are given from the start (usually little words). The letters of all the other words fill the grid exactly, one letter to
 * a cell, every word lying on a path of side-by-side cells.
 */
class ProverbCfg(
    val name: String, val words: List<String>, val icons: List<String>, val reveal: List<Int>,
    val w: Int, val h: Int, val seed: Int, val note: String
)

class ProverbBoard(val cfg: ProverbCfg) {
    val w = cfg.w
    val h = cfg.h
    val letters = Array(w * h) { "" }
    /** The cells of each word that sits in the grid (empty for the words that are given). */
    val spots = ArrayList<IntArray>()
    val words: List<String> = cfg.words.map { PicsBoard.bare(it) }
    private val keys = words.map { Text.norm(it) }
    val found = BooleanArray(words.size)
    var wrong = 0
        private set
    var hints = 0
    /** The cells locked by the words found, with the index of the word. */
    val owner = IntArray(w * h) { -1 }
    /** How many ways the grid reads each word (1 everywhere = no room for a wrong turn); filled by the generator. */
    var ambiguity = 0
        private set

    val done: Boolean get() = found.all { it }
    fun foundCount(): Int = found.count { it }

    init {
        for (i in cfg.reveal) found[i] = true
        build()
    }

    private fun letterList(i: Int): List<String> = Text.chars(words[i])

    private fun build() {
        val inGrid = words.indices.filter { it !in cfg.reveal }
        val total = inGrid.sumOf { letterList(it).size }
        require(total == w * h) { "${cfg.name}: ${total} letters do not fill ${w}x${h}" }
        val rng = Rng(cfg.seed)
        var bestSpots: List<IntArray>? = null
        var bestAmb = Int.MAX_VALUE
        for (attempt in 0 until 200) {
            val order = ArrayList(inGrid)
            rng.shuffle(order)
            val spotsOf = arrayOfNulls<IntArray>(words.size)
            val used = BooleanArray(w * h)
            if (!partition(order, 0, used, spotsOf, rng)) continue
            val grid = Array(w * h) { "" }
            for (i in inGrid) { val ls = letterList(i); for ((k, cell) in spotsOf[i]!!.withIndex()) grid[cell] = ls[k] }
            val amb = inGrid.sumOf { paths(grid, letterList(it)) - 1 }
            if (amb < bestAmb) {
                bestAmb = amb
                bestSpots = words.indices.map { spotsOf[it] ?: IntArray(0) }
                for (k in grid.indices) letters[k] = grid[k]
            }
            if (amb == 0 || (amb <= 1 && attempt >= 60)) break
        }
        spots.clear()
        spots.addAll(bestSpots!!)
        ambiguity = bestAmb
    }

    /** Lays the words one after the other as paths on the free cells (backtracking). */
    private fun partition(order: List<Int>, k: Int, used: BooleanArray, out: Array<IntArray?>, rng: Rng): Boolean {
        if (k == order.size) return used.all { it }
        val len = letterList(order[k]).size
        // start from the first free cell for the first word, which keeps the search short; later words start anywhere free
        val starts = ArrayList<Int>()
        for (i in used.indices) if (!used[i]) starts.add(i)
        rng.shuffle(starts)
        var tries = 0
        for (s in starts) {
            if (tries++ > 12) break
            val path = IntArray(len)
            path[0] = s
            used[s] = true
            if (walk(path, 1, used, order, k, out, rng)) return true
            used[s] = false
        }
        return false
    }

    /** Whether every patch of free cells is as large as some of the words that are still to be laid. */
    private fun fillable(order: List<Int>, k: Int, used: BooleanArray): Boolean {
        var sums = 1L
        for (i in k until order.size) sums = sums or (sums shl letterList(order[i]).size)
        val seen = used.copyOf()
        val stack = IntArray(used.size)
        for (s in used.indices) {
            if (seen[s]) continue
            var n = 0
            var top = 0
            stack[top++] = s
            seen[s] = true
            while (top > 0) {
                val c = stack[--top]
                n++
                for (d in 0 until 4) {
                    val r = c / w + Dirs.DR[d]
                    val q = c % w + Dirs.DC[d]
                    if (r in 0 until h && q in 0 until w && !seen[r * w + q]) { seen[r * w + q] = true; stack[top++] = r * w + q }
                }
            }
            if (sums shr n and 1L == 0L) return false
        }
        return true
    }

    private fun walk(path: IntArray, n: Int, used: BooleanArray, order: List<Int>, k: Int, out: Array<IntArray?>, rng: Rng): Boolean {
        if (n == path.size) {
            out[order[k]] = path.copyOf()
            if (fillable(order, k + 1, used) && partition(order, k + 1, used, out, rng)) return true
            out[order[k]] = null
            return false
        }
        val cur = path[n - 1]
        val dirs = arrayListOf(0, 1, 2, 3)
        rng.shuffle(dirs)
        for (d in dirs) {
            val r = cur / w + Dirs.DR[d]
            val c = cur % w + Dirs.DC[d]
            if (r !in 0 until h || c !in 0 until w) continue
            val nx = r * w + c
            if (used[nx]) continue
            used[nx] = true
            path[n] = nx
            if (walk(path, n + 1, used, order, k, out, rng)) return true
            used[nx] = false
        }
        return false
    }

    /** How many paths of side-by-side cells read `word` in the grid. */
    private fun paths(grid: Array<String>, word: List<String>): Int {
        var count = 0
        val seen = BooleanArray(w * h)
        val ws = word.map { Text.norm(it) }
        fun go(cell: Int, k: Int) {
            if (Text.norm(grid[cell]) != ws[k]) return
            if (k == ws.size - 1) { count++; return }
            seen[cell] = true
            for (d in 0 until 4) {
                val r = cell / w + Dirs.DR[d]
                val c = cell % w + Dirs.DC[d]
                if (r !in 0 until h || c !in 0 until w) continue
                if (!seen[r * w + c]) go(r * w + c, k + 1)
            }
            seen[cell] = false
        }
        for (i in grid.indices) go(i, 0)
        return count
    }

    /** True when the cells are side by side one after the other and none comes twice. */
    fun connected(path: IntArray): Boolean {
        for (i in path.indices) {
            for (j in 0 until i) if (path[j] == path[i]) return false
            if (i > 0) {
                val dr = Math.abs(path[i] / w - path[i - 1] / w)
                val dc = Math.abs(path[i] % w - path[i - 1] % w)
                if (dr + dc != 1) return false
            }
        }
        return true
    }

    /** True while the cells that are still free can be cut into the words that are still missing (it always is, by construction). */
    fun completable(): Boolean = canFinish(BooleanArray(w * h) { owner[it] >= 0 }, words.indices.filter { !found[it] })

    /** Can the cells that are still free be cut into the words that are still missing? */
    private fun canFinish(blocked: BooleanArray, missing: List<Int>): Boolean {
        if (missing.isEmpty()) return blocked.all { it }
        val used = blocked.copyOf()
        val ws = missing.map { letterList(it).map { l -> Text.norm(l) } }
        fun cover(m: Int): Boolean {
            if (m == missing.size) return used.all { it }
            fun walk(cell: Int, k: Int, trail: ArrayList<Int>): Boolean {
                if (Text.norm(letters[cell]) != ws[m][k]) return false
                used[cell] = true; trail.add(cell)
                try {
                    if (k == ws[m].size - 1) { if (cover(m + 1)) return true }
                    else for (d in 0 until 4) {
                        val r = cell / w + Dirs.DR[d]
                        val c = cell % w + Dirs.DC[d]
                        if (r in 0 until h && c in 0 until w && !used[r * w + c] && walk(r * w + c, k + 1, trail)) return true
                    }
                } finally { used[cell] = false; trail.removeAt(trail.size - 1) }
                return false
            }
            for (s in used.indices) if (!used[s] && walk(s, 0, ArrayList())) return true
            return false
        }
        return cover(0)
    }

    /**
     * Tries a swipe over cells. Returns the cells that are now locked for a word that was found (the swipe itself, or the cells the
     * grid was made with if the swipe would have left the rest without a way), or null when it is no word (counts a mistake
     * for a swipe of three cells or more). `lastWord` tells which word it was.
     */
    var lastWord = -1
        private set

    fun swipe(path: IntArray): IntArray? {
        lastWord = -1
        if (path.size < 2 || !connected(path) || path.any { owner[it] >= 0 }) return null
        val sb = StringBuilder()
        for (c in path) sb.append(letters[c])
        val s = Text.norm(sb.toString())
        val rev = s.reversed()
        for (i in keys.indices) {
            if (found[i]) continue
            if (keys[i] == s || keys[i] == rev) {
                val blocked = BooleanArray(w * h) { owner[it] >= 0 }
                for (c in path) blocked[c] = true
                val missing = words.indices.filter { !found[it] && it != i }
                val cells = if (canFinish(blocked, missing)) path else spots[i]
                for (c in cells) owner[c] = i
                found[i] = true
                lastWord = i
                return cells
            }
        }
        if (path.size >= 3) wrong++
        return null
    }

    /** The cells of a word that is not found yet (the next one to find). */
    fun hint(): Int? {
        for (i in words.indices) if (!found[i] && spots[i].isNotEmpty()) { hints++; return i }
        return null
    }

    fun stars(): Int = when {
        !done -> 0
        hints == 0 && wrong <= 3 -> 3
        hints <= 1 && wrong <= 8 -> 2
        else -> 1
    }
}
