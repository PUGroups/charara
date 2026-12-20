package com.pugroups.charara.logic

/** A shape of the block game: its filled cells (row, column) counted from the top left corner of its box. */
class Shape(val id: Int, val rows: List<String>, val weight: Int) {
    val cells: List<IntArray>
    val h: Int = rows.size
    val w: Int = rows.maxOf { it.length }
    val color: Int get() = id % 7 + 1

    init {
        val l = ArrayList<IntArray>()
        for ((r, line) in rows.withIndex()) for ((c, ch) in line.withIndex()) if (ch == 'X') l.add(intArrayOf(r, c))
        cells = l
    }

    val size: Int get() = cells.size
}

object Shapes {
    private val defs: List<Pair<List<String>, Int>> = listOf(
        listOf("X") to 2,
        listOf("XX") to 4, listOf("X", "X") to 4,
        listOf("XXX") to 5, listOf("X", "X", "X") to 5,
        listOf("XXXX") to 3, listOf("X", "X", "X", "X") to 3,
        listOf("XXXXX") to 2, listOf("X", "X", "X", "X", "X") to 2,
        listOf("XX", "XX") to 6,
        listOf("XXX", "XXX") to 3, listOf("XX", "XX", "XX") to 3,
        listOf("XXX", "XXX", "XXX") to 2,
        listOf("XX", "X.") to 4, listOf("XX", ".X") to 4, listOf("X.", "XX") to 4, listOf(".X", "XX") to 4,
        listOf("X.", "X.", "XX") to 3, listOf(".X", ".X", "XX") to 3, listOf("XX", "X.", "X.") to 3, listOf("XX", ".X", ".X") to 3,
        listOf("XXX", "X..") to 3, listOf("XXX", "..X") to 3, listOf("X..", "XXX") to 3, listOf("..X", "XXX") to 3,
        listOf(".X.", "XXX") to 3, listOf("XXX", ".X.") to 3, listOf("X.", "XX", "X.") to 3, listOf(".X", "XX", ".X") to 3,
        listOf(".XX", "XX.") to 3, listOf("XX.", ".XX") to 3, listOf("X.", "XX", ".X") to 3, listOf(".X", "XX", "X.") to 3,
        listOf("X..", "X..", "XXX") to 2, listOf("..X", "..X", "XXX") to 2, listOf("XXX", "X..", "X..") to 2, listOf("XXX", "..X", "..X") to 2
    )

    val all: List<Shape> = defs.mapIndexed { i, d -> Shape(i, d.first, d.second) }
    val totalWeight: Int = all.sumOf { it.weight }

    fun pick(rng: Rng): Shape {
        var x = rng.int(totalWeight)
        for (s in all) { if (x < s.weight) return s; x -= s.weight }
        return all[0]
    }
}

/** A piece in the tray: a shape that has been dealt. */
class Piece(val shape: Shape) {
    val cells: List<IntArray> get() = shape.cells
    val color: Int get() = shape.color
}

class BlockBoard(val n: Int = 8) {
    val g = Array(n) { IntArray(n) }

    fun fits(p: Piece, r: Int, c: Int): Boolean {
        for (cell in p.cells) {
            val y = r + cell[0]
            val x = c + cell[1]
            if (y < 0 || x < 0 || y >= n || x >= n || g[y][x] != 0) return false
        }
        return true
    }

    fun fitsAnywhere(p: Piece): Boolean {
        for (r in 0..(n - p.shape.h)) for (c in 0..(n - p.shape.w)) if (fits(p, r, c)) return true
        return false
    }

    fun filled(): Int { var k = 0; for (row in g) for (v in row) if (v != 0) k++; return k }

    /** Puts a piece down (it must fit) and clears the full lines; returns the lines that went. */
    fun put(p: Piece, r: Int, c: Int): Cleared2 {
        for (cell in p.cells) g[r + cell[0]][c + cell[1]] = p.color
        val rows = ArrayList<Int>()
        val cols = ArrayList<Int>()
        for (y in 0 until n) if (g[y].all { it != 0 }) rows.add(y)
        for (x in 0 until n) if ((0 until n).all { g[it][x] != 0 }) cols.add(x)
        val gone = ArrayList<IntArray>()
        val mark = Array(n) { BooleanArray(n) }
        for (y in rows) for (x in 0 until n) mark[y][x] = true
        for (x in cols) for (y in 0 until n) mark[y][x] = true
        for (y in 0 until n) for (x in 0 until n) if (mark[y][x]) { gone.add(intArrayOf(y, x, g[y][x])); g[y][x] = 0 }
        return Cleared2(rows, cols, gone)
    }

    /** Pairs of neighbours of which one is filled and the other empty (the edge of the board counts as filled): less is tidier. */
    fun roughness(): Int {
        var k = 0
        for (y in 0 until n) for (x in 0 until n) {
            val f = g[y][x] != 0
            if (x + 1 < n) { if (f != (g[y][x + 1] != 0)) k++ } else if (!f) k++
            if (y + 1 < n) { if (f != (g[y + 1][x] != 0)) k++ } else if (!f) k++
            if (x == 0 && !f) k++
            if (y == 0 && !f) k++
        }
        return k
    }

    fun copy(): BlockBoard {
        val b = BlockBoard(n)
        for (y in 0 until n) for (x in 0 until n) b.g[y][x] = g[y][x]
        return b
    }

    /** Empty cells that have no empty neighbour: they can only be filled by a single block. */
    fun holes(): Int {
        var k = 0
        for (y in 0 until n) for (x in 0 until n) {
            if (g[y][x] != 0) continue
            var open = false
            if (y > 0 && g[y - 1][x] == 0) open = true
            if (y < n - 1 && g[y + 1][x] == 0) open = true
            if (x > 0 && g[y][x - 1] == 0) open = true
            if (x < n - 1 && g[y][x + 1] == 0) open = true
            if (!open) k++
        }
        return k
    }
}

class Cleared2(val rows: List<Int>, val cols: List<Int>, val cells: List<IntArray>) {
    val lines: Int get() = rows.size + cols.size
}

class BlockPlay(val slot: Int, val r: Int, val c: Int, val gained: Int, val lines: Int, val streak: Int, val clear: Cleared2, val praise: String?)
class BlockHint(val slot: Int, val r: Int, val c: Int)

/**
 * The block game: three pieces at a time, put on an 8 x 8 board; full rows and columns clear. A level asks for a score; it is
 * lost when none of the pieces left can be put anywhere. `par` is the number of pieces after which the goal gives three stars.
 */
class BlocksGame(val target: Int, seed: Int, prefill: Int = 0, val par: Int = 20) {
    val board = BlockBoard(8)
    val tray = arrayOfNulls<Piece>(3)
    private val rng = Rng(seed)
    var score = 0
        private set
    var streak = 0
        private set
    var placements = 0
        private set
    var bestStreak = 0
        private set
    var hints = 0

    init {
        var k = 0
        while (k < prefill) {
            val r = rng.int(8)
            val c = rng.int(8)
            if (board.g[r][c] == 0) { board.g[r][c] = 1 + rng.int(7); k++ }
        }
        deal()
    }

    val won: Boolean get() = score >= target
    val over: Boolean get() = !won && tray.none { it != null && board.fitsAnywhere(it) }

    private fun deal() {
        var tries = 0
        while (true) {
            for (i in 0 until 3) tray[i] = Piece(Shapes.pick(rng))
            tries++
            if (tray.any { it != null && board.fitsAnywhere(it) } || tries > 40) break
        }
    }

    private fun praise(lines: Int, streak: Int): String? = when {
        lines >= 4 -> "مذهل!"
        lines == 3 -> "ممتاز!"
        lines == 2 -> "رائع!"
        streak >= 3 -> "سلسلة ×$streak"
        lines == 1 -> "جيد!"
        else -> null
    }

    fun place(slot: Int, r: Int, c: Int): BlockPlay? {
        val p = tray[slot] ?: return null
        if (!board.fits(p, r, c)) return null
        val clear = board.put(p, r, c)
        placements++
        var gained = p.shape.size
        if (clear.lines > 0) {
            streak++
            bestStreak = maxOf(bestStreak, streak)
            gained += 20 * clear.lines * clear.lines * streak
        } else streak = 0
        score += gained
        tray[slot] = null
        if (tray.all { it == null }) deal()
        return BlockPlay(slot, r, c, gained, clear.lines, streak, clear, praise(clear.lines, streak))
    }

    private class Cand(val slot: Int, val r: Int, val c: Int, val board: BlockBoard, val score: Int)

    private fun tidy(b: BlockBoard): Int = -b.roughness() * 3 - b.holes() * 14

    /**
     * A good place for one of the pieces, looking at all three: it tries the pieces in every order (the best few places for each)
     * and keeps the first move of the order that clears most lines and leaves the board tidiest.
     */
    fun hint(): BlockHint? = search(board, (0 until 3).filter { tray[it] != null }, 0).second

    private fun search(b: BlockBoard, left: List<Int>, depth: Int): Pair<Int, BlockHint?> {
        if (left.isEmpty()) return Pair(tidy(b), null)
        var bestScore = Int.MIN_VALUE
        var bestHint: BlockHint? = null
        var any = false
        for (slot in left) {
            val p = tray[slot] ?: continue
            val cands = ArrayList<Cand>()
            for (r in 0..(8 - p.shape.h)) for (c in 0..(8 - p.shape.w)) {
                if (!b.fits(p, r, c)) continue
                val nb = b.copy()
                val cl = nb.put(p, r, c)
                cands.add(Cand(slot, r, c, nb, cl.lines * 120 + tidy(nb)))
            }
            if (cands.isEmpty()) continue
            any = true
            cands.sortByDescending { it.score }
            val rest = left.filter { it != slot }
            for (cd in cands.take(if (depth == 0) 6 else 4)) {
                val bonus = (cd.score - tidy(cd.board))
                val total = bonus + search(cd.board, rest, depth + 1).first
                if (total > bestScore) { bestScore = total; bestHint = BlockHint(cd.slot, cd.r, cd.c) }
            }
        }
        if (!any) return Pair(tidy(b) - 400, null)
        return Pair(bestScore, bestHint)
    }

    fun stars(): Int = when {
        !won -> 0
        placements <= par && hints == 0 -> 3
        placements <= par * 3 / 2 -> 2
        else -> 1
    }
}
