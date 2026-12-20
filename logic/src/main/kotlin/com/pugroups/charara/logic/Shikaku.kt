package com.pugroups.charara.logic

/** A block of cells of a grid, corners included (row 0 is the top). */
class Box(val r0: Int, val c0: Int, val r1: Int, val c1: Int) {
    val h: Int get() = r1 - r0 + 1
    val w: Int get() = c1 - c0 + 1
    val area: Int get() = h * w
    fun has(r: Int, c: Int): Boolean = r in r0..r1 && c in c0..c1
    fun overlaps(o: Box): Boolean = r0 <= o.r1 && o.r0 <= r1 && c0 <= o.c1 && o.c0 <= c1
    override fun equals(other: Any?): Boolean = other is Box && r0 == other.r0 && c0 == other.c0 && r1 == other.r1 && c1 == other.c1
    override fun hashCode(): Int = ((r0 * 31 + c0) * 31 + r1) * 31 + c1
    override fun toString(): String = "Box($r0,$c0..$r1,$c1)"

    companion object {
        /** The block between two corners given in any order. */
        fun between(ra: Int, ca: Int, rb: Int, cb: Int) = Box(minOf(ra, rb), minOf(ca, cb), maxOf(ra, rb), maxOf(ca, cb))
    }
}

/** Why a block can or cannot be placed. */
enum class BoxCheck { OK, NO_NUMBER, TWO_NUMBERS, WRONG_SIZE }

/**
 * Number rectangles: the grid is to be covered by rectangles, each holding exactly one number, and its area is that number.
 * Only blocks that obey that are kept; a new block takes the place of any block it overlaps. `reference` is the way the
 * puzzle was made (the hint uses it).
 */
class Shikaku(val w: Int, val h: Int, val clue: IntArray, val reference: List<Box>) {
    private class Step(val added: Box?, val removed: List<Box>)

    private val placed = ArrayList<Box>()
    private val steps = ArrayList<Step>()

    val boxes: List<Box> get() = placed
    val canUndo: Boolean get() = steps.isNotEmpty()
    val moves: Int get() = steps.size

    fun clueAt(r: Int, c: Int): Int = clue[r * w + c]

    fun check(b: Box): BoxCheck {
        if (b.r0 < 0 || b.c0 < 0 || b.r1 >= h || b.c1 >= w) return BoxCheck.NO_NUMBER
        var n = 0
        var v = 0
        for (r in b.r0..b.r1) for (c in b.c0..b.c1) if (clue[r * w + c] > 0) { n++; v = clue[r * w + c] }
        if (n == 0) return BoxCheck.NO_NUMBER
        if (n > 1) return BoxCheck.TWO_NUMBERS
        return if (b.area == v) BoxCheck.OK else BoxCheck.WRONG_SIZE
    }

    /** The placed block that covers a cell, if any. */
    fun boxAt(r: Int, c: Int): Box? = placed.firstOrNull { it.has(r, c) }

    /** Places a block (when it is allowed); blocks it overlaps go away. Returns the blocks that were taken out, or null. */
    fun place(b: Box): List<Box>? {
        if (check(b) != BoxCheck.OK) return null
        if (placed.contains(b)) return null
        val gone = placed.filter { it.overlaps(b) }
        placed.removeAll(gone)
        placed.add(b)
        steps.add(Step(b, gone))
        return gone
    }

    /** Takes one placed block away. */
    fun remove(b: Box): Boolean {
        if (!placed.remove(b)) return false
        steps.add(Step(null, listOf(b)))
        return true
    }

    fun undo(): Boolean {
        val s = steps.removeLastOrNull() ?: return false
        if (s.added != null) placed.remove(s.added)
        placed.addAll(s.removed)
        return true
    }

    fun covered(): Int = placed.sumOf { it.area }
    val solved: Boolean get() = covered() == w * h

    /** A block of the original solution that is not placed yet (the one with the smallest area first, so it is a gentle help). */
    fun hint(): Box? = reference.filter { !placed.contains(it) }.minByOrNull { it.area }
}

object ShikakuGen {
    private fun weight(area: Int, maxArea: Int): Int = when {
        area > maxArea -> 0
        area == 1 -> 1
        area == 2 -> 5
        area == 3 -> 6
        area == 4 -> 6
        area == 5 -> 3
        area == 6 -> 5
        area == 7 -> 1
        area == 8 -> 3
        area == 9 -> 3
        else -> 1
    }

    /** Cuts the grid into rectangles at random: always at the first free cell, so no cell is left alone by accident. */
    private fun partition(w: Int, h: Int, maxArea: Int, rng: Rng): List<Box> {
        val used = Array(h) { BooleanArray(w) }
        val out = ArrayList<Box>()
        for (r in 0 until h) for (c in 0 until w) {
            if (used[r][c]) continue
            val dims = ArrayList<IntArray>()
            val wts = ArrayList<Int>()
            var total = 0
            var rh = 1
            while (r + rh <= h) {
                var rw = 1
                while (c + rw <= w) {
                    val wt = weight(rh * rw, maxArea)
                    if (wt > 0) {
                        var free = true
                        loop@ for (y in r until r + rh) for (x in c until c + rw) if (used[y][x]) { free = false; break@loop }
                        if (free) { dims.add(intArrayOf(rh, rw)); wts.add(wt); total += wt }
                    }
                    rw++
                }
                rh++
            }
            var pick = rng.int(total)
            var k = 0
            while (k < wts.size - 1 && pick >= wts[k]) { pick -= wts[k]; k++ }
            val d = dims[k]
            val b = Box(r, c, r + d[0] - 1, c + d[1] - 1)
            for (y in b.r0..b.r1) for (x in b.c0..b.c1) used[y][x] = true
            out.add(b)
        }
        return out
    }

    /** How many ways the puzzle can be solved (counting stops at `limit`). */
    fun countSolutions(w: Int, h: Int, clue: IntArray, limit: Int = 2): Int {
        val cells = ArrayList<Int>()
        for (i in clue.indices) if (clue[i] > 0) cells.add(i)
        val cand = ArrayList<List<Box>>()
        for (i in cells) {
            val n = clue[i]
            val r = i / w
            val c = i % w
            val list = ArrayList<Box>()
            for (rh in 1..n) {
                if (n % rh != 0) continue
                val rw = n / rh
                for (r0 in (r - rh + 1)..r) for (c0 in (c - rw + 1)..c) {
                    if (r0 < 0 || c0 < 0 || r0 + rh > h || c0 + rw > w) continue
                    val b = Box(r0, c0, r0 + rh - 1, c0 + rw - 1)
                    var ok = true
                    loop@ for (y in b.r0..b.r1) for (x in b.c0..b.c1) if ((y != r || x != c) && clue[y * w + x] > 0) { ok = false; break@loop }
                    if (ok) list.add(b)
                }
            }
            cand.add(list)
        }
        val owner = IntArray(w * h) { -1 }
        var found = 0
        fun dfs(): Boolean {                       // true = stop (limit reached)
            var first = -1
            for (i in owner.indices) if (owner[i] < 0) { first = i; break }
            if (first < 0) { found++; return found >= limit }
            val fr = first / w
            val fc = first % w
            for (k in cells.indices) {
                if (owner.indices.any { owner[it] == k }) continue
                for (b in cand[k]) {
                    if (!b.has(fr, fc)) continue
                    var free = true
                    loop@ for (y in b.r0..b.r1) for (x in b.c0..b.c1) if (owner[y * w + x] >= 0) { free = false; break@loop }
                    if (!free) continue
                    for (y in b.r0..b.r1) for (x in b.c0..b.c1) owner[y * w + x] = k
                    val stop = dfs()
                    for (y in b.r0..b.r1) for (x in b.c0..b.c1) owner[y * w + x] = -1
                    if (stop) return true
                }
            }
            return false
        }
        dfs()
        return found
    }

    /** A puzzle of `w` x `h` cells. It tries a few cuts and keeps the first with one solution only (else the last). */
    fun make(w: Int, h: Int, seed: Int, maxArea: Int = 8): Shikaku {
        val rng = Rng(seed)
        var best: Shikaku? = null
        repeat(40) {
            val parts = partition(w, h, maxArea, rng)
            val clue = IntArray(w * h)
            for (b in parts) {
                val r = b.r0 + rng.int(b.h)
                val c = b.c0 + rng.int(b.w)
                clue[r * w + c] = b.area
            }
            best = Shikaku(w, h, clue, parts)
            if (countSolutions(w, h, clue, 2) == 1) return best!!
        }
        return best!!
    }
}
