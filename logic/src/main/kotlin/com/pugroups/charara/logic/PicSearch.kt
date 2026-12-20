package com.pugroups.charara.logic

/** A word of a picture search: the word and the picture (an item of the atlas, `item_<pic>`) that stands for it. */
class PicWord(val word: String, val pic: String)

class PicsCfg(val name: String, val title: String, val w: Int, val h: Int, val seed: Int, val words: List<PicWord>)

/**
 * The picture word search: a grid of letters hides the words that the pictures stand for. A drag from one cell to another in a
 * straight line (any of the eight ways) is a try; the letters read either way make the word. Words are laid mostly the way
 * Arabic is read, right to left, then downwards and across.
 */
class PicsBoard(val cfg: PicsCfg) {
    val w = cfg.w
    val h = cfg.h
    val letters = ArrayList<String>()
    /** The cells of each word, in the order of its letters. */
    val spots = ArrayList<IntArray>()
    private val keys = cfg.words.map { Text.norm(bare(it.word)) }
    val found = BooleanArray(cfg.words.size)
    var wrong = 0
        private set
    var hints = 0

    val count: Int get() = cfg.words.size
    val done: Boolean get() = found.all { it }
    fun foundCount(): Int = found.count { it }

    init { build() }

    private fun build() {
        val rng = Rng(cfg.seed)
        val words = cfg.words.map { Text.chars(bare(it.word)) }
        val order = words.indices.sortedByDescending { words[it].size }
        val dirs = listOf(
            intArrayOf(0, -1) to 6, intArrayOf(1, 0) to 5, intArrayOf(1, -1) to 4, intArrayOf(1, 1) to 3,
            intArrayOf(0, 1) to 2, intArrayOf(-1, 0) to 1, intArrayOf(-1, -1) to 1, intArrayOf(-1, 1) to 1
        )
        val total = dirs.sumOf { it.second }
        var attempt = 0
        while (true) {
            attempt++
            val grid = arrayOfNulls<String>(w * h)
            val where = arrayOfNulls<IntArray>(words.size)
            var ok = true
            for (wi in order) {
                val ls = words[wi]
                var placed = false
                for (t in 0 until 500) {
                    var x = rng.int(total)
                    var d = dirs[0].first
                    for (dd in dirs) { if (x < dd.second) { d = dd.first; break }; x -= dd.second }
                    val r0 = rng.int(h)
                    val c0 = rng.int(w)
                    val r1 = r0 + d[0] * (ls.size - 1)
                    val c1 = c0 + d[1] * (ls.size - 1)
                    if (r1 !in 0 until h || c1 !in 0 until w) continue
                    var fits = true
                    var shared = 0
                    for (k in ls.indices) {
                        val cur = grid[(r0 + d[0] * k) * w + c0 + d[1] * k]
                        if (cur != null) { if (cur != ls[k]) { fits = false; break }; shared++ }
                    }
                    if (!fits || shared > 1) continue
                    val cells = IntArray(ls.size) { (r0 + d[0] * it) * w + c0 + d[1] * it }
                    for (k in ls.indices) grid[cells[k]] = ls[k]
                    where[wi] = cells
                    placed = true
                    break
                }
                if (!placed) { ok = false; break }
            }
            if (!ok && attempt < 80) continue
            // fill the rest
            for (i in grid.indices) if (grid[i] == null) grid[i] = FILL[rng.int(FILL.length)].toString()
            letters.clear()
            for (g in grid) letters.add(g!!)
            spots.clear()
            for (wi in words.indices) spots.add(where[wi] ?: IntArray(0))
            return
        }
    }

    /** The cells of the straight line from `a` to `b` (both included), or null when they do not lie on one of the eight lines. */
    fun line(a: Int, b: Int): IntArray? {
        val dr = b / w - a / w
        val dc = b % w - a % w
        if (dr != 0 && dc != 0 && Math.abs(dr) != Math.abs(dc)) return null
        val n = maxOf(Math.abs(dr), Math.abs(dc))
        val sr = Integer.signum(dr)
        val sc = Integer.signum(dc)
        return IntArray(n + 1) { (a / w + sr * it) * w + a % w + sc * it }
    }

    /** Tries a selection: the index of the word it makes, -1 when it makes none (counts as a mistake), -2 for a word found already. */
    fun select(a: Int, b: Int): Int {
        val cells = line(a, b) ?: return -1
        if (cells.size < 2) return -1
        val sb = StringBuilder()
        for (c in cells) sb.append(letters[c])
        val s = Text.norm(sb.toString())
        val rev = s.reversed()
        for (i in keys.indices) {
            if (keys[i] == s || keys[i] == rev) {
                if (found[i]) return -2
                found[i] = true
                return i
            }
        }
        wrong++
        return -1
    }

    /** The first cell of a word not found yet, and its index. */
    fun hint(): Pair<Int, Int>? {
        for (i in found.indices) if (!found[i] && spots[i].isNotEmpty()) { hints++; return Pair(i, spots[i][0]) }
        return null
    }

    fun stars(): Int = when {
        !done -> 0
        hints == 0 && wrong <= 2 -> 3
        hints <= 1 && wrong <= 6 -> 2
        else -> 1
    }

    companion object {
        /** Frequent Arabic letters appear more often in the filling, so the grid does not look made up. */
        const val FILL = "اااالللممنننوووييبببتتتررسسعععدددفقكهحجشصطخزثذضظغ"

        /** The word without marks and tatweel (the hamza forms of alef stay as they are). */
        fun bare(s: String): String {
            val sb = StringBuilder(s.length)
            for (ch in s) {
                val c = ch.code
                if (c in 0x064B..0x065F || c == 0x0670 || c == 0x0640 || ch == ' ') continue
                sb.append(ch)
            }
            return sb.toString()
        }
    }
}
